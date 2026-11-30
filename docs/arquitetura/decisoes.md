# Registro de decisões de projeto e arquitetura

Cada decisão segue o formato **Contexto → Decisão → Alternativas consideradas → Justificativa**.
Os diagramas C4 estão em [c4/](c4/), e o modelo de domínio em [../dominio/](../dominio/).
A Parte 2 (microsserviços) está resumida na seção **PT2** abaixo; os artefatos detalhados ficam em [../pt2/](../pt2/).

---

## D1. Estilo arquitetural: hexagonal (Ports & Adapters) em um monólito

**Contexto.** O enunciado pede separação de responsabilidades, regras de negócio organizadas, facilidade
de verificar o comportamento e capacidade de incorporar novas categorias, regras, aeroportos e aerovias.

**Decisão.** Um único contêiner Spring Boot, organizado em anéis:

- `domain`: Java puro, sem dependência de Spring, JPA ou Jackson. Contém entidades, value objects, restrições de operação, cálculo da trajetória e regras de validação.
- `application`: casos de uso (serviços), **portas de saída** (interfaces de repositório) e demarcação de transações.
- `adapters.in`: entradas do sistema, ou seja, a API REST (`web`) e a carga inicial (`carga`).
- `adapters.out.persistence`: implementação das portas com Spring Data JPA, entidades JPA, mapeadores e migrações Flyway.
- `config`: montagem dos beans (por exemplo, `Clock` e `ValidadorPlano`).

As dependências apontam sempre para dentro: os adaptadores conhecem a aplicação, a aplicação conhece o domínio, e o domínio não conhece nada externo.

**Alternativas.**
- *Camadas tradicionais* (Controller → Service → Repository com entidades JPA anêmicas): é mais rápida de escrever, mas as regras ficam espalhadas pelos services e acopladas ao JPA, e não dá para testá-las sem banco.
- *Clean Architecture completa* (uma classe por caso de uso, presenters, modelos por camada): exige mais cerimônia, sem ganho proporcional num domínio deste tamanho.
- *Microsserviços ou monólito modular por contexto* (rede, frota, planos): o plano depende de rede e de frota em toda validação, e a aprovação precisa de atomicidade entre reservas. Separar os módulos traria transações distribuídas ou acoplamento artificial.

**Justificativa.**
- As regras ficam no domínio e são testadas sem Spring nem banco: os testes de unidade rodam em menos de 1 s.
- Trocar a persistência ou o protocolo de entrada não toca o domínio.
- As transações ficam explícitas na camada de aplicação.
- *Concessão pragmática:* os serviços de aplicação usam `@Service` e `@Transactional` do Spring. Isolar até isso exigiria uma camada de fachada sem benefício concreto.

## D2. Modelo de domínio separado das entidades JPA

**Contexto.** O domínio precisa de invariantes (construtores validados, coleções imutáveis, hierarquias)
que conflitam com as exigências do JPA (construtor vazio, setters, proxies).

**Decisão.** As entidades JPA (`*Entity`) ficam no adaptador de persistência, e mapeadores convertem
de e para o domínio. `PlanoDeVoo` é persistido como raiz, com os trechos em uma `@ElementCollection`
ordenada pela coluna `ordem`.

**Alternativas.** Anotar o próprio domínio com JPA dá menos código, mas acopla o domínio ao framework
e enfraquece as invariantes.

**Justificativa.** Mantém o domínio puro e testável. O custo, alguns mapeadores, é baixo e localizado.

## D3. Categorias de aeronave e regras de operação: herança + Strategy

**Contexto.** O enunciado prevê novas categorias e novas regras de operação "sem modificações extensas".

**Decisão.** `Aeronave` é abstrata, e cada categoria é uma subclasse com seus atributos próprios. Cada categoria
declara uma lista de `RestricaoOperacao`, que são estratégias reutilizáveis:

| Restrição | Usada por |
|---|---|
| `AltitudesPermitidas` | Particular (25, 26 e 27 mil pés) |
| `AltitudeMinima` | Passageiros (28 mil pés ou mais) |
| `JanelaHoraria` | Carga (de 00:00 a 06:00) |

A regra de validação `RestricoesAeronave` aplica as restrições sem saber qual é a categoria.

**Alternativas.**
- *`switch` por categoria dentro da validação:* cada nova categoria alteraria o validador.
- *Regras configuradas em banco:* mais flexível, porém complexo e difícil de testar para o porte do trabalho.

**Justificativa.**
- Uma regra nova é uma nova `RestricaoOperacao`.
- Uma categoria nova é uma subclasse, um subtipo de DTO e um caso no mapeador de persistência.
- O restante do sistema, incluindo validação, trajetória e reservas, não muda.

## D4. Validação por regras independentes que acumulam violações (Specification)

**Contexto.** A validação tem mais de dez verificações distintas, e o enunciado pede demonstrar cada falha
separadamente. A lista de regras também pode crescer.

**Decisão.** `RegraValidacao.verificar(contexto, resultado)` tem uma implementação por regra (10 classes).
`ValidadorPlano` executa todas e acumula `Violacao(codigo, mensagem, trecho)`. Se não houver trechos,
só `PERCURSO_VAZIO` é reportada.

**Alternativas.**
- *Lançar exceção na primeira falha:* esconde as demais e piora a usabilidade da API.
- *Método único com todos os `if`s:* difícil de testar e de estender.

**Justificativa.**
- Cada regra é pequena e testada isoladamente.
- A API devolve todas as violações de uma vez, com códigos estáveis (por exemplo, `AUTONOMIA_EXCEDIDA`).
- Uma regra nova é uma classe registrada em `ValidadorPlano.padrao()`.

## D5. Consistência da aprovação: transação única + restrições UNIQUE no banco

**Contexto.** A aprovação deve ser integral: todas as reservas são feitas ou nenhuma permanece. Ela também deve
considerar a disponibilidade no momento da operação, inclusive diante de aprovações concorrentes.

**Decisão.** `PlanoDeVooService.aprovar` executa numa única transação:
1. carrega o plano com lock;
2. revalida todas as regras com a ocupação atual;
3. grava todas as reservas (uma linha por slot);
4. muda a situação para `APROVADO`.

O banco tem `UNIQUE (aerovia_id, altitude, slot_inicio)` e `UNIQUE (codigo_aeroporto, numero_vaga, slot_inicio)`.
Se outra transação reservar o mesmo recurso entre a validação e a gravação, o INSERT falha, o adaptador
lança `ConflitoReservaException` (HTTP 409) e a transação inteira é desfeita. O cancelamento também é uma
transação única: remove as reservas e muda a situação para `CANCELADO`.

**Alternativas.**
- *Verificar só na aplicação:* sujeito a condição de corrida entre validar e gravar.
- *Lock pessimista em uma tabela de recursos ou lock global:* serializa todas as aprovações e é mais complexo.
- *Nível SERIALIZABLE:* depende do SGBD e gera falhas de serialização difíceis de explicar ao cliente.

**Justificativa.** O banco garante a regra "uma altitude/vaga por slot" de forma declarativa. A atomicidade
vem da transação ACID. Há um teste dedicado (`AprovacaoAtomicaIntegracaoTest`) que simula a corrida e confirma
que nenhuma reserva parcial permanece.

## D6. Lock pessimista no plano em vez de versão otimista

**Contexto.** Duas operações simultâneas sobre o mesmo plano (por exemplo, editar e aprovar) não podem se sobrepor.

**Decisão.** As operações que alteram um plano o carregam com `PESSIMISTIC_WRITE` (`SELECT … FOR UPDATE`).

**Alternativas.** `@Version` (lock otimista) exigiria propagar a versão pelo domínio, que é separado das entidades, e expô-la na API.

**Justificativa.** O lock é curto, afeta só a linha do plano e não exige mudanças no domínio nem na API.

## D7. Tempo: intervalos semiabertos, slots de 1 h e duração arredondada para cima

**Contexto.** O enunciado não define o comportamento nas fronteiras, como uma saída exatamente na hora cheia ou um voo de
carga que termina às 06:00, nem o arredondamento de distância ÷ velocidade.

**Decisão.**
- Todos os intervalos são **semiabertos `[início, fim)`**, a convenção do `java.time` e da ISO 8601:
  - uma saída às 17:00 não ocupa o slot das 17h;
  - um voo de carga com `[05:00, 06:00)` é aceito.
- **Slots** são horas cheias. Um intervalo ocupa todo slot que intersecta, o que bate com os dois exemplos do enunciado.
- **Duração** = `⌈distância × 60 ÷ velocidade⌉` minutos, com aritmética inteira (distâncias, velocidades e autonomias em inteiros).
  O arredondamento para cima nunca subestima a ocupação.
- A **autonomia** é verificada como `distância × 100 ≤ autonomia × 85`: a distância acumula no sobrevoo e zera no pouso.
- O **mesmo dia** é exigido para a *chegada* ao destino final. A permanência final pode avançar para o dia seguinte.
- Fuso único `America/Sao_Paulo` com `LocalDateTime`. "Agora" vem de um `Clock` injetável. A propriedade
  `app.relogio.instante-fixo` fixa o relógio para testes e demonstrações.

**Alternativas.**
- Intervalos fechados (ambíguos nas fronteiras).
- Arredondamento ao minuto mais próximo (pode subestimar a ocupação).
- Segundos ou `double` (erros de ponto flutuante e horários pouco legíveis).

**Justificativa.** As fronteiras ficam determinísticas e testadas, e as regras coincidem com os exemplos do enunciado.

## D8. Vagas numeradas por aeroporto

**Contexto.** O enunciado pede indicar a "vaga pretendida" e diz que qualquer vaga recebe qualquer aeronave.

**Decisão.** As vagas são numeradas de 1 a `quantidadeVagas` (exibidas como `POA-07`). Não existe entidade `Vaga`: a validade é
`1 ≤ número ≤ quantidade` (`VAGA_INEXISTENTE`).

**Alternativas.**
- Tabela de vagas: mais linhas e cadastro, sem atributos que a justifiquem.
- Controle só por contagem: contradiz a indicação de uma vaga específica.

**Justificativa.** É o modelo mais simples que satisfaz o enunciado. Um aeroporto novo só precisa informar a quantidade.

## D9. Aerovias, aeronaves e pilotos imutáveis após o cadastro

**Contexto.** O enunciado proíbe alterar ou excluir aerovias. Planos aprovados, cancelados ou abandonados devem preservar suas informações.

**Decisão.** Não há endpoints de alteração ou exclusão para aerovias, aeronaves e pilotos.
A trajetória de um plano é sempre recalculada a partir desses dados imutáveis, então os horários exibidos para
um plano finalizado nunca mudam. Um identificador duplicado retorna 409.
*PT2:* as aerovias passaram para o `cadastro-rede`, que mantém a mesma regra (só `POST`; `409` para id repetido).
A gestão as obtém por HTTP; a imutabilidade no cadastro é o que garante que o recálculo continue estável.

**Alternativas.** Gravar uma cópia (snapshot) dos horários calculados em cada plano: é redundante se as fontes são imutáveis.

**Justificativa.** Preserva a integridade histórica sem duplicar dados.

## D10. Referências inexistentes são rejeitadas na edição (404)

**Decisão.** Piloto, aeronave, aeroportos e aerovias informados em um plano precisam existir, senão a resposta é `404`.
Piloto e aeronave continuam garantidos por chaves estrangeiras na base da gestão. *PT2:* aeroportos e aerovias são
verificados por HTTP no `cadastro-rede` (as FKs saíram em `V4`); se o cadastro não responde, a resposta é
`503 CADASTRO_INDISPONIVEL`, distinta do `404`. A validação do plano trata apenas das regras de negócio.

**Justificativa.** Integridade referencial não é uma "regra de validação do plano". Rejeitar na entrada evita estados inconsistentes.

## D11. Persistência: PostgreSQL (Supabase) com Flyway; H2 nos testes

**Contexto.** Os dados devem ser persistidos em banco e a solução deve ser reproduzível a partir do repositório.

**Decisão.**
- PostgreSQL. Na demonstração, um Supabase gerenciado (Session pooler, porta 5432, TLS).
- Alternativa local documentada com `docker-compose.yml`.
- O esquema e os dados de rede e frota são versionados por **Flyway** (`V1__esquema.sql`, `V2__rede_frota_inicial.sql`, `V3__sequencias_reservas.sql`).
  *PT2:* a gestão ganhou `V4` (remove FKs e tabelas da malha) e `V5` (outbox). Cada serviço tem as próprias migrações
  e base: no Docker, as bases `gestao`, `cadastro` e `registro`; num único Postgres (Supabase), a gestão fica no schema
  `public` e cadastro e registro nos schemas `cadastro` e `registro` (`spring.flyway.schemas` +
  `hibernate.default_schema`), com histórico do Flyway separado.
- O Hibernate só valida o mapeamento (`ddl-auto=validate`).
- As credenciais vêm de variáveis de ambiente (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
- Os testes de integração usam H2 em modo PostgreSQL, com as mesmas migrações.

**Alternativas.**
- `ddl-auto=update`: não versionado e não reproduzível.
- Testcontainers: mais fiel, mas exige Docker, que não estava disponível no ambiente da equipe.
- H2 em arquivo como banco principal: é um banco embarcado, menos representativo.

**Justificativa.**
- O esquema versionado torna a solução reproduzível.
- O PostgreSQL gerenciado dispensa infraestrutura local na apresentação.
- O H2 dá testes rápidos e sem dependências externas.

## D12. Carga inicial pelos próprios casos de uso

**Contexto.** A primeira inicialização deve ter planos aprovados cujas reservas ocupem pelo menos 60% das aerovias na data
de referência. As ocupações devem ser *consequência* dos planos aprovados.

**Decisão.**
- `CargaInicialPlanos` (um `ApplicationRunner`, desligável por `app.carga-inicial.habilitada`) roda só se não houver
  plano algum, e cria, monta o percurso e **aprova** cada plano chamando `PlanoDeVooService`, numa única transação.
- Data de referência: **2026-12-01**. Os planos aprovados ocupam as 8 aerovias.
- Também são criados: um plano já executado (2026-10-10), um em edição, um abandonado e um cancelado.

**Alternativas.** Inserir as reservas por SQL: sujeito a inconsistências com as regras e com os horários calculados.

**Justificativa.** Os dados iniciais passam pelas mesmas validações que a API aplica, e a carga é reproduzível e idempotente.

## D13. Spring Boot 3.5 (e não 4.x)

**Decisão.** Spring Boot 3.5.16, springdoc-openapi 2.8.17 e Java 21.

**Alternativas.** Boot 4.x: traz Jackson 3 e starters modularizados, e o ecossistema ainda estava em transição.

**Justificativa.** É uma linha estável e madura, com documentação ampla, o que reduz o risco no prazo do trabalho.

## D14. Design da API REST

**Decisão.**
- **Recursos:** `/api/aeroportos`, `/api/aerovias`, `/api/pilotos`, `/api/aeronaves`, `/api/planos` e `/api/disponibilidade`.
  *PT2:* `/api/aeroportos` e `/api/aerovias` saíram da gestão e são do `cadastro-rede` (via Gateway: `/cadastro/api/...`);
  o histórico de aprovações é `/api/aprovacoes` no `registro-aprovacoes` (`/registro/api/...`).
- **Percurso:**
  - `PUT /planos/{id}/trechos` substitui todo o percurso;
  - `POST` acrescenta um trecho;
  - `PUT` e `DELETE` em `/trechos/{ordem}` alteram ou removem um trecho, o que permite construção progressiva.
- **Transições de estado** são sub-recursos de ação acionados por `POST`: `/validacao`, `/aprovacao`, `/cancelamento` e `/abandono`.
- **Validação** responde `200` com `valido` e `violacoes`, porque não é erro: é uma consulta.
- **Erros** são `application/problem+json` (RFC 7807) com a propriedade `codigo`:

  | Status | Situações |
  |---|---|
  | `400` | Dados inválidos ou malformados |
  | `404` | Recurso inexistente |
  | `409` | Estado incompatível, identificador duplicado ou conflito de reserva concorrente |
  | `422` | Plano reprovado na aprovação, com a lista `violacoes` |

- **Documentação** OpenAPI em `/v3/api-docs` e Swagger UI em `/swagger-ui.html`.

**Alternativas.**
- `PATCH /planos/{id}` com `{"situacao": "APROVADO"}`: esconde que a aprovação tem efeitos (reservas) e regras próprias.
- Verbos na URL (`/aprovar`): menos RESTful.

**Justificativa.** Cada transição fica explícita, documentada e com respostas de erro específicas, o que facilita
verificar o comportamento pela API.

## D16. Desempenho com banco remoto

**Contexto.** Na demonstração o banco é remoto (Supabase em us-east-1). Cada ida e volta leva cerca de 100 ms, então
uma consulta por slot ou por plano tornaria lentas a aprovação e a listagem.

**Decisão.**
- A porta `ConsultaOcupacao` consulta **por período**, com uma consulta por recurso e por trecho, em vez de uma por slot.
- As reservas usam sequências com incremento 50 (`V3`) e *JDBC batch*, o que dá poucas idas ao banco por aprovação.
- A listagem de planos carrega a frota e a malha uma única vez, e os trechos com `FetchMode.SUBSELECT`.
- `ConsultasEficientesIntegracaoTest` limita o número de comandos SQL gerados.

**Alternativas.** Cache de segundo nível: mais complexidade e risco de servir dados desatualizados.

**Justificativa.** O custo deixa de crescer com o tamanho da permanência ou com o número de planos.

## PT2. Microsserviços (Parte 2)

**Contexto.** O enunciado da Parte 2 pede três serviços de negócio, Eureka, Gateway, RabbitMQ, bancos de
propriedade separada, HTTP síncrono para a malha e publicação assíncrona das aprovações, sem 2PC e sem frontend.

**Decisão (limites).**
- `gestao-planos`: planos, reservas, frota, outbox; não persiste o cadastro mestre de aeroportos/aerovias.
- `cadastro-rede`: aeroportos, vagas cadastradas e aerovias; sem ocupação.
- `registro-aprovacoes`: histórico das aprovações efetivadas; escrita só via fila.
- Cliente externo só pelo Gateway (`8080`). Eureka (`8761`) só para descoberta.

**Integração e transações.** Aprovação na gestão permanece atômica localmente (plano + reservas + outbox).
HTTP para o cadastro é síncrono (`lb://cadastro-rede`). Envio AMQP e persistência no registro são eventuais.
Cancelamento não publica nem apaga o histórico remoto. `criadorId` = `pilotoId`.

**Autenticação e propriedade dos planos.** O enunciado da PT1 não define usuários, login nem dono de plano, e a
solução da PT1 não adotou autenticação (D15). A PT2 pede manter "as regras de autenticação e autorização já
adotadas": o Gateway apenas encaminha, sem acrescentar nem remover controle de acesso, e as restrições de estado
dos planos (só `EM_EDICAO` se edita, só `APROVADO` futuro se cancela) continuam na gestão. O piloto do plano é
quem o identifica (`criadorId` = `pilotoId` na mensagem). Um provedor de identidade não é exigido.

**Tratamento de falhas (decisões tomadas para a demonstração de falha e recuperação).**

| Falha | Comportamento | Onde |
|---|---|---|
| Cadastro fora do ar ou fora do Eureka | Gestão responde `503 CADASTRO_INDISPONIVEL` (não `500`, não `404`); validação e aprovação não prosseguem | `CadastroHttpSupport.chamar` converte erros de conexão e "sem instância" do LoadBalancer |
| Cadastro ainda não registrado quando a gestão sobe | A carga inicial (uma transação) é desfeita e repetida a cada 5 s, até 24 vezes, em vez de derrubar a aplicação | `CargaInicialPlanos` |
| Serviço caído sem se desregistrar | Gateway responde `503` (conexão recusada vira 503); Eureka remove a instância em ~15–30 s | `DestinoIndisponivelFilter`; heartbeat 5 s, expiração 15 s, self-preservation desligada |
| Broker fora do ar | A aprovação é confirmada; a linha da outbox fica `PENDENTE` com `ultimo_erro` e é reenviada quando o broker volta | `OutboxAprovacaoWorker` |
| Broker aceita mas não há fila (ex.: fila apagada) | `mandatory=true`: a mensagem volta, não conta como publicada; a topologia é redeclarada e o envio repetido | `BrokerAprovacaoRabbit` |
| Gestão interrompida após aprovar | A intenção de envio está na outbox, na mesma transação; o worker a publica ao reiniciar | `OutboxAprovacaoPublisher` |
| Registro fora do ar | Mensagens ficam na fila durável e são consumidas na volta | fila `aprovacoes` |
| Falha ao gravar no registro | Sem ACK: a mensagem volta à fila e é reprocessada | `AprovacaoListener` |
| Mensagem inválida (JSON quebrado, sem `eventId`) | Rejeitada sem requeue → `aprovacoes.dlq` (não entra em loop) | `AprovacaoListener` + DLX `aprovacoes.dlx` |
| Reentrega / reenvio | Idempotente por `eventId` (`UNIQUE`) | `RegistroAprovacaoService` |

**Documentos PT2** (não repetir o contrato aqui):

| Arquivo | Papel |
|---|---|
| [diagnostico-etapa-1.md](../pt2/diagnostico-etapa-1.md) | Acoplamentos e portas |
| [contrato-cadastro.md](../pt2/contrato-cadastro.md) | HTTP do cadastro |
| [migracao-referencias-rede.md](../pt2/migracao-referencias-rede.md) | FKs/tabelas de malha na gestão |
| [contrato-mensagem-aprovacao.md](../pt2/contrato-mensagem-aprovacao.md) | Payload AMQP |
| [recuperacao-publicacao.md](../pt2/recuperacao-publicacao.md) | Outbox e falha do broker |
| [contrato-registro.md](../pt2/contrato-registro.md) | HTTP e idempotência do registro |

C4 atualizado em [c4/](c4/). Sequência de subida e portas no [README](../../README.md).

## D15. Fora do escopo (decisão consciente)

- Impedir que a mesma aeronave ou o mesmo piloto estejam em planos sobrepostos (não exigido pelo enunciado).
- Exigir partida futura na aprovação (não exigido; permite registrar um voo já executado).
- Determinação automática de rota, autenticação, frontend e gestão de desuso de aerovias. A autenticação não é exigida
  pelo enunciado da PT1; na PT2 a ausência é preservada (ver seção PT2).
