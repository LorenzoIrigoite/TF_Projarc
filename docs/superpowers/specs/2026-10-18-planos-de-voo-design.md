# Sistema de Gestão de Planos de Voo — Design

- **Data:** 2026-10-18
- **Equipe:** Paulo Renato Kertész de Oliveira, Lorenzo Irigoite
- **Prazo de entrega:** 2026-10-19 17:00
- **Enunciado:** [PAS_TF_2026_2_PlanosDeVoo.md](../../../PAS_TF_2026_2_PlanosDeVoo.md)

## 1. Objetivo

Backend Java/Spring Boot, exposto por API REST, para criar, validar, aprovar,
cancelar e abandonar planos de voo. O sistema controla as reservas de altitudes
em aerovias e de vagas em aeroportos usando slots de uma hora. Também é preciso
entregar um modelo de domínio em UML, os diagramas C4 (níveis 1–3), o registro
das decisões, a documentação OpenAPI, a carga inicial reproduzível e o README.

## 2. Stack

| Item | Escolha |
|---|---|
| Linguagem | Java 21 (Temurin) |
| Framework | Spring Boot 3.5.16 (Web, Validation, Data JPA). A linha 4.x foi descartada: ela traz Jackson 3 e starters modularizados, e o ecossistema (springdoc 2.8.17) é mais maduro na 3.5 |
| Build | Maven Wrapper (`mvnw`), sem Maven instalado |
| Banco | PostgreSQL. Em produção e na demonstração, Supabase; alternativa local por `docker-compose.yml` |
| Migrações | Flyway |
| Documentação da API | springdoc-openapi (Swagger UI em `/swagger-ui.html`) |
| Testes | JUnit 5 + AssertJ. Testes de integração com H2 em modo PostgreSQL, porque não há Docker para Testcontainers |
| Diagramas | PlantUML e C4-PlantUML. Fontes `.puml` e SVG gerados ficam versionados, renderizados com `plantuml.jar` usando o layout Smetana, que dispensa Graphviz |

A conexão com o banco vem de variáveis de ambiente (`DB_URL`, `DB_USERNAME`,
`DB_PASSWORD`), e nenhuma credencial vai para o repositório. No Supabase, use
o **Session pooler** (porta 5432). A conexão direta é só IPv6 no plano gratuito,
e o Transaction pooler (6543) atrapalha os prepared statements do JDBC.

## 3. Estilo arquitetural: hexagonal (Ports & Adapters)

### Decisão
Monólito com arquitetura hexagonal em três anéis:

```
adapters.in.web  ──>  application  ──>  domain
adapters.out.persistence ──implementa──> application.port.out
```

- **domain**: Java puro, sem Spring nem JPA. Contém as entidades, os value
  objects, as regras de operação, as regras de validação, o cálculo de trajetória
  e os slots.
- **application**: casos de uso (serviços de aplicação), portas de saída
  (interfaces de repositório) e a demarcação de transações (`@Transactional`).
- **adapters.in.web**: controllers REST, DTOs, tradução de erros para
  `ProblemDetail` (RFC 7807) e OpenAPI.
- **adapters.out.persistence**: entidades JPA *separadas* do domínio,
  repositórios Spring Data, mapeadores, Flyway e carga inicial.
- **config**: wiring do Spring (beans do domínio, `Clock`).

### Alternativas consideradas
- **Camadas tradicionais (Controller/Service/Repository com entidades JPA
  anêmicas):** é mais rápida de escrever, mas mistura regra de negócio com
  persistência, dificulta testar as regras isoladamente e espalha as regras
  pelos services.
- **Clean Architecture completa (um use case por classe, presenters):**
  produz mais cerimônia e não traz ganho proporcional neste escopo.
- **Monólito modular por contexto (rede, frota, planos):** dá para combinar com
  o hexagonal, mas o domínio é pequeno e fortemente acoplado (o plano depende de
  rede e frota), então a divisão em módulos traria pouco benefício.

### Justificativa
O enunciado prevê novas categorias e regras, pede facilidade para verificar o
comportamento e separação da persistência. Com o domínio isolado, as regras são
testadas sem banco. As portas permitem trocar a persistência, e a demarcação
transacional fica explícita na camada de aplicação.

Concessão pragmática: a camada de aplicação usa `@Transactional` do Spring.
O domínio continua puro.

Organização de pacotes (base `br.com.planosdevoo`):

```
domain/
  rede/        Aeroporto, Aerovia, CodigoAeroporto
  frota/       Aeronave (abstrata), AeronaveParticular, AeronaveComercialPassageiros,
               AeronaveComercialCarga, RestricaoOperacao (+ implementações), Piloto
  plano/       PlanoDeVoo, Trecho, Passagem (Sobrevoo | Pouso), SituacaoPlano
  tempo/       Intervalo, Slot
  trajetoria/  CalculadoraTrajetoria, Trajetoria, TrechoCalculado
  validacao/   RegraValidacao, ContextoValidacao, ResultadoValidacao, Violacao, regras/*
  reserva/     ReservaAltitude, ReservaVaga, ConsultaOcupacao (porta usada pelas regras)
  Altitude, exceções de domínio
application/
  port/out/    repositórios
  service/     RedeAereaService, FrotaService, PlanoDeVooService, DisponibilidadeService
adapters/in/web/          controllers, dto, ApiExceptionHandler
adapters/out/persistence/ entity, repository, mapper, adapter, CargaInicialPlanos
config/
```

## 4. Modelo de domínio

### 4.1 Rede aérea
- **Aeroporto**: `codigo` (identificador único, 3–4 letras maiúsculas), `nome` e
  `quantidadeVagas`. Distâncias, velocidades e autonomias são inteiros (km, km/h), o que torna a aritmética exata. As **vagas são numeradas de 1 a N** e exibidas como
  `POA-07`. Não há entidade Vaga: uma vaga é válida se `1 ≤ número ≤ N`.
- **Aerovia**: `id` (único, informado pelo usuário, como `R9`), `origem`,
  `destino` e `distanciaKm > 0`, com `origem ≠ destino`. **É imutável**: não há
  endpoint de alteração nem de exclusão. Um id repetido é rejeitado com 409.
- Novos aeroportos e aerovias são apenas dados. A lógica não muda.

### 4.2 Altitude
Value object `Altitude(pes)`, válida de 25.000 a 35.000 em passos de 1.000.

### 4.3 Frota
- **Piloto**: `id` (gerado) e `nome`.
- **Aeronave** (abstrata): `prefixo` (único, como `PR-ABC`),
  `velocidadeCruzeiroKmh > 0` e `autonomiaKm > 0`. Cada subclasse declara
  `List<RestricaoOperacao> restricoes()`.
  - `AeronaveParticular(empresaManutencao)` → `AltitudesPermitidas{25000, 26000, 27000}`
  - `AeronaveComercialPassageiros(companhiaAerea, capacidadePassageiros)` → `AltitudeMinima(28000)`
  - `AeronaveComercialCarga(companhiaAerea, capacidadeToneladas)` → `JanelaHoraria(00:00, 06:00)`
- **RestricaoOperacao** (Strategy): `Optional<String> verificar(Altitude, Intervalo usoAerovia)`.
  Uma nova categoria se resume a uma subclasse e a um discriminador (JPA e JSON).
  Uma nova regra se resume a uma nova `RestricaoOperacao`, ligada às
  categorias que a usam.
- Aeronaves e pilotos são **apenas criados e consultados, nunca alterados**.
  Isso garante que os horários calculados de um plano aprovado não mudem
  (veja 4.6).

### 4.4 Plano de voo (raiz de agregado)
- Campos: `id` (gerado), `pilotoId`, `prefixoAeronave`, `origem`, `destino`,
  `partidaPrevista` (`LocalDateTime`), `situacao` e `List<Trecho>` ordenada.
- **Trecho**: `aeroviaId`, `altitude`, `entradaPrevista` (informada pelo
  usuário) e `passagem`.
- **Passagem** (sealed interface): `Sobrevoo` ou `Pouso(numeroVaga, permanenciaMinutos > 0)`.
  Indicar uma vaga não cria reserva.
- **SituacaoPlano** (enum com transições): `EM_EDICAO → APROVADO | ABANDONADO`,
  `APROVADO → CANCELADO`. Cancelado e abandonado são estados finais. Um enum com
  métodos de transição no agregado basta, porque os estados não têm
  comportamento próprio; o padrão State seria excessivo.
- Toda operação de modificação (dados básicos, percurso, trechos) exige
  `EM_EDICAO`. Caso contrário, lança `OperacaoNaoPermitidaException` (HTTP 409).
- Edição do percurso: substituir o percurso inteiro, acrescentar um trecho ao
  final, substituir o trecho N ou remover o trecho N. Isso permite construir o
  percurso progressivamente.

### 4.5 Tempo e slots
- **Intervalo** semiaberto `[inicio, fim)`, a convenção padrão do `java.time`
  e da ISO 8601.
- **Slot**: hora cheia `[hh:00, hh+1:00)`. `Slot.cobrindo(intervalo)` devolve
  os slots que o intervalo intersecta, do `truncatedTo(HOURS)` do início até o
  slot que contém `fim − 1ns`.
  - Entrada 15:52 e saída 17:07 → 15h, 16h, 17h ✔ (exemplo do enunciado).
  - Chegada 15:50 com permanência de 20 min (saída 16:10) → 15h, 16h ✔.
  - Saída exatamente às 17:00 **não** ocupa o slot das 17h.
- Fuso: um fuso único (`America/Sao_Paulo`), modelado com `LocalDateTime`.
  "Agora" vem de um `Clock` injetado. A propriedade opcional `app.relogio.instante-fixo` fixa o relógio em testes e em demonstrações.

### 4.6 Cálculo da trajetória (`CalculadoraTrajetoria`)
Para cada trecho:
- `duracao = ⌈distância / velocidade × 60⌉` minutos, **arredondada para cima
  ao minuto**. É conservador, porque nunca subestima a ocupação, e os horários
  da API têm precisão de minuto.
- `chegadaCalculada = entradaPrevista + duracao`; `usoAerovia = [entrada, chegada)`.
- No pouso: `permanencia = [chegada, chegada + permanenciaMinutos)`.
- `entradaEsperada` do trecho seguinte é a chegada (sobrevoo) ou a chegada mais
  a permanência (pouso). A entrada do primeiro trecho deve ser igual a
  `partidaPrevista`.

A trajetória é sempre recalculada a partir dos dados imutáveis (aerovia e
aeronave), e por isso planos finalizados preservam suas informações.

### 4.7 Validação (Specification / cadeia de regras)
`RegraValidacao.verificar(ContextoValidacao, ResultadoValidacao)`. Todas as
regras rodam e **todas as violações são acumuladas**, cada uma com `codigo`,
`mensagem` e o `trecho` envolvido, quando houver. Novas regras são novos beans
na lista. As regras dependentes do percurso são puladas se o percurso estiver
estruturalmente quebrado (por exemplo, sem trechos). Uma aerovia, aeronave, piloto ou aeroporto inexistente é rejeitado já na edição (404) e protegido por FK, porque é integridade referencial e não regra de validação do plano.

| Código | Regra |
|---|---|
| `PERCURSO_VAZIO` | Pelo menos um trecho |
| `ORIGEM_INCOMPATIVEL` | A origem da 1ª aerovia é igual à origem do plano |
| `DESTINO_INCOMPATIVEL` | O destino da última aerovia é igual ao destino do plano |
| `PERCURSO_DESCONTINUO` | O destino da aerovia *i* é igual à origem da *i+1* |
| `HORARIO_INCOMPATIVEL` | As entradas são iguais às esperadas (4.6): partida, chegada após sobrevoo, chegada + permanência após pouso |
| `POUSO_FINAL_OBRIGATORIO` | O último trecho termina em pouso |
| `VAGA_INEXISTENTE` | `1 ≤ vaga ≤ quantidadeVagas` do aeroporto de destino do trecho |
| `DATA_DIFERENTE` | A data da chegada ao destino final é igual à data da partida. A permanência final pode avançar pelo dia seguinte |
| `RESTRICAO_AERONAVE` | Cada `RestricaoOperacao` da aeronave é satisfeita em cada trecho |
| `AUTONOMIA_EXCEDIDA` | A distância acumulada desde a partida ou o último pouso é ≤ 85% da autonomia (inclusive). O sobrevoo acumula e o pouso zera |
| `ALTITUDE_INDISPONIVEL` | A (aerovia, altitude) está livre em todos os slots de uso, incluindo conflitos internos do próprio plano |
| `VAGA_INDISPONIVEL` | A (aeroporto, vaga) está livre em todos os slots de permanência, incluindo conflitos internos do próprio plano |

Interpretações registradas:
- **Carga**: `[entrada, chegada)` precisa estar contido em `[00:00, 06:00)` do
  mesmo dia, então uma chegada exatamente às 06:00 é aceita. A restrição vale
  para o uso da aerovia, não para a permanência em solo.
- **Passageiros**: 28.000 a 35.000 pés (o limite superior vem de `Altitude`).
- Um trecho cujo comprimento sozinho excede 85% da autonomia é rejeitado.
- Fora do escopo: impedir que a mesma aeronave ou o mesmo piloto estejam em
  planos sobrepostos (o enunciado não exige) e exigir partida futura na
  aprovação (o enunciado não exige, e isso permite semear um voo "já
  executado").

### 4.8 Reservas
- `ReservaAltitude(planoId, aeroviaId, altitude, slotInicio)` e
  `ReservaVaga(planoId, codigoAeroporto, numeroVaga, slotInicio)`, com uma linha
  por slot.
- Geradas pelo domínio a partir da trajetória (`Trajetoria.reservasNecessarias(planoId)`).
- Planos em edição não têm reservas.

## 5. Casos de uso e consistência

### Validar (`POST /planos/{id}/validacao`)
É só leitura: não altera o estado nem reserva nada. Devolve `ResultadoValidacao`
e a trajetória calculada.

### Aprovar (`POST /planos/{id}/aprovacao`) — transação única
1. Carrega o plano. Ele precisa estar em `EM_EDICAO`, senão a resposta é 409.
2. Executa a validação completa com a disponibilidade **atual**. Se houver
   violações, responde 422 com elas, e o plano continua em edição.
3. Insere todas as reservas e muda a situação para `APROVADO`.
4. Commit.

Garantia contra condição de corrida: o banco tem **restrições UNIQUE**
`(aerovia_id, altitude, slot_inicio)` e `(codigo_aeroporto, numero_vaga, slot_inicio)`.
Se outra aprovação concorrente reservou o mesmo recurso entre o passo 2 e o 3,
o INSERT falha, a transação inteira sofre **rollback** (nenhuma reserva parcial,
plano em edição) e a API responde 409 `CONFLITO_RESERVA`. As operações que
alteram um plano o carregam com **lock pessimista** (`SELECT … FOR UPDATE`), o
que serializa edições, aprovações e cancelamentos concorrentes do mesmo plano.
O lock otimista com `@Version` foi descartado, porque exigiria propagar a versão
pelo domínio, que é separado das entidades JPA.

Alternativas: um lock pessimista em tabela de recursos serializa tudo e é
complexo; a verificação só na aplicação está sujeita a condição de corrida. A
UNIQUE é simples, declarativa e garantida pelo banco.

### Cancelar (`POST /planos/{id}/cancelamento`) — transação única
Exige `APROVADO` e `partidaPrevista > agora(Clock)`. Caso contrário, 409. Apaga
as reservas do plano e muda a situação para `CANCELADO`, tudo no mesmo commit.

### Abandonar (`POST /planos/{id}/abandono`)
Exige `EM_EDICAO` e muda a situação para `ABANDONADO`. Não há recursos a liberar.

### Disponibilidade
Mostra a situação naquele momento e não reserva nada.
- Altitudes de uma aerovia num período `[inicio, fim)`: lista de altitudes
  livres em **todos** os slots do período e, para cada altitude ocupada, os
  slots ocupados.
- Vagas de um aeroporto num período: lista de vagas livres em todos os slots,
  total livre e as vagas ocupadas com seus slots.

## 6. API REST (prefixo `/api`)

| Método e rota | Descrição | Sucesso |
|---|---|---|
| `GET /aeroportos`, `GET /aeroportos/{codigo}` | Consulta | 200 |
| `POST /aeroportos` | Cadastro | 201 |
| `GET /aerovias`, `GET /aerovias/{id}` | Consulta (filtros opcionais `origem` e `destino`) | 200 |
| `POST /aerovias` | Cadastro (imutável) | 201 |
| `GET /pilotos`, `GET /pilotos/{id}`, `POST /pilotos` | Pilotos | 200/201 |
| `GET /aeronaves`, `GET /aeronaves/{prefixo}`, `POST /aeronaves` | JSON polimórfico com `categoria`: `PARTICULAR`, `COMERCIAL_PASSAGEIROS`, `COMERCIAL_CARGA` | 200/201 |
| `POST /planos` | Cria (piloto, aeronave, origem, destino, partida) | 201 |
| `GET /planos?situacao=` , `GET /planos/{id}` | Consulta, incluindo trechos com os horários calculados | 200 |
| `PUT /planos/{id}` | Altera os dados básicos | 200 |
| `PUT /planos/{id}/trechos` | Substitui o percurso | 200 |
| `POST /planos/{id}/trechos` | Acrescenta um trecho ao final | 200 |
| `PUT /planos/{id}/trechos/{ordem}`, `DELETE /planos/{id}/trechos/{ordem}` | Altera ou remove um trecho | 200 |
| `POST /planos/{id}/validacao` | Valida (sem efeitos) | 200 |
| `POST /planos/{id}/aprovacao` | Aprova e reserva | 200 |
| `POST /planos/{id}/cancelamento` | Cancela e libera | 200 |
| `POST /planos/{id}/abandono` | Abandona | 200 |
| `GET /planos/{id}/reservas` | Reservas do plano | 200 |
| `GET /disponibilidade/aerovias/{id}/altitudes?inicio=&fim=` | Altitudes livres | 200 |
| `GET /disponibilidade/aeroportos/{codigo}/vagas?inicio=&fim=` | Vagas livres | 200 |

Erros em `application/problem+json`:
- **400**: entrada malformada ou Bean Validation.
- **404**: recurso inexistente.
- **409**: transição de estado inválida, id duplicado ou `CONFLITO_RESERVA`.
- **422**: plano reprovado na aprovação, com a lista de violações.

Ações de estado são sub-recursos substantivos (`/aprovacao`), e não verbos na
URL nem `PATCH situacao`. Assim, cada transição fica explícita e documentada.

## 7. Persistência
- Tabelas: `aeroporto`, `aerovia`, `piloto`, `aeronave` (SINGLE_TABLE com
  coluna `categoria` e colunas específicas anuláveis; alternativa considerada:
  JOINED), `plano_voo`, `trecho` (`@ElementCollection` com `@OrderColumn ordem`, FK do
  plano, `tipo_passagem`, vaga e permanência anuláveis), `reserva_altitude` e
  `reserva_vaga` (FK do plano, UNIQUE conforme a seção 5).
- **Entidades JPA separadas do domínio**, com mapeadores no adaptador.
  Alternativa considerada: anotar o domínio com JPA, que daria menos código mas
  acoplaria o domínio ao framework.
- Flyway: `V1__esquema.sql`, `V2__rede_frota_inicial.sql` (aeroportos,
  aerovias, pilotos e aeronaves do enunciado e da demonstração).

## 8. Carga inicial e data de referência
- **Data de referência: 2026-12-01.** Ela é futura em relação à apresentação, o
  que permite cancelar planos dessa data.
- Os planos iniciais são criados por `CargaInicialPlanos` (um `ApplicationRunner`
  ativado pela propriedade `app.carga-inicial.habilitada=true`). Ele só executa
  quando não existe nenhum plano e, **por meio dos próprios casos de uso**, cria,
  monta o percurso e aprova cada plano. Assim, as reservas são consequência dos
  planos aprovados e passam pelas mesmas validações. A rede e a frota vêm do
  Flyway.
- Conteúdo: planos aprovados em 2026-12-01 que ocupem **pelo menos 6 das 8
  aerovias**, das três categorias e com pousos intermediários e finais.
  Algumas altitudes e vagas ficam ocupadas em horários conhecidos (para
  demonstrar conflitos), e a maior parte fica livre. Além disso:
  - um plano aprovado com partida passada (2026-10-10), que não pode ser cancelado;
  - um plano em edição;
  - um plano abandonado;
  - um plano cancelado.
- A frota inclui uma aeronave de autonomia baixa, para demonstrar
  `AUTONOMIA_EXCEDIDA`.
- O README terá uma tabela de ocupações da data de referência.

## 9. Testes
- **Domínio (unitários, sem Spring):** slots (os exemplos do enunciado), cálculo
  de trajetória, cada restrição de operação, cada regra de validação,
  transições de estado e geração de reservas.
- **Integração (`@SpringBootTest` + H2 em modo PostgreSQL, com o Flyway real):**
  - aprovação feliz;
  - aprovação reprovada sem reservas;
  - conflito de UNIQUE com rollback sem reservas parciais;
  - validação que não reserva;
  - cancelamento futuro que libera reservas;
  - cancelamento de plano passado → 409;
  - abandono;
  - modificação fora de edição → 409;
  - carga inicial com cobertura ≥ 5 aerovias.
- Demonstração: `docs/demo/demo.http` (REST Client do VS Code / IntelliJ), com
  cada cenário do item 8.3.

## 10. Documentação entregue
- `docs/arquitetura/decisoes.md`: registros de decisão (contexto, decisão,
  alternativas, justificativa), extraídos deste documento.
- `docs/arquitetura/c4/`: contexto, contêineres e componentes (`.puml` + `.svg`).
- `docs/dominio/`: diagrama de classes UML (`.puml` + `.svg`) e notas de modelagem.
- `README.md`: pré-requisitos, banco (Supabase ou docker-compose), variáveis de
  ambiente, build, execução, Swagger UI, data de referência e tabela de ocupação.
- `docker-compose.yml`: PostgreSQL local, alternativa ao Supabase.

## 11. Fora do escopo
Frontend, autenticação, determinação automática de rota, gestão do desuso de
aerovias, restrições de piloto, sobreposição de aeronave/piloto entre planos e
edição ou exclusão de aeroportos, aeronaves e pilotos.
