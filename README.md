# Sistema de Gestão de Planos de Voo

Trabalho final de **Projeto e Arquitetura de Software** (2026/2). É o backend em **Java 21 + Spring Boot 3.5**, com
API REST, para criar, validar, aprovar, cancelar e abandonar planos de voo. O sistema controla a ocupação
de **altitudes em aerovias** e de **vagas em aeroportos** em slots de uma hora.

**Equipe:** Paulo Renato Kertész de Oliveira, Lorenzo Irigoite

> ## 📅 Data de referência: **2026-12-01**
> Os dados iniciais trazem planos aprovados e reservas nessa data, ocupando as **8 aerovias** da malha
> inicial em horários conhecidos. Use-a nos testes de validação, disponibilidade, reserva e conflito
> (veja a [tabela de ocupação](#dados-iniciais-e-ocupação-na-data-de-referência)).

## Documentação

| Documento | Conteúdo |
|---|---|
| [docs/dominio/](docs/dominio/README.md) | Modelo de domínio em **UML** (classes e estados) e notas de modelagem |
| [docs/arquitetura/c4/](docs/arquitetura/c4/) | Diagramas **C4**: [contexto](docs/arquitetura/c4/1-contexto.svg), [contêineres](docs/arquitetura/c4/2-conteineres.svg), [componentes](docs/arquitetura/c4/3-componentes.svg) |
| [docs/arquitetura/decisoes.md](docs/arquitetura/decisoes.md) | Decisões de projeto (PT1) e seção **PT2** apontando para `docs/pt2/` |
| [docs/pt2/](docs/pt2/) | Contratos, diagnóstico, migração da malha e recuperação da publicação |
| [docs/demo/demo.http](docs/demo/demo.http) | Roteiro de demonstração (entrada pelo **Gateway** em `8080`) |
| Swagger (direto) | Gestão `8081`, cadastro `8082`, registro `8083` — `/swagger-ui.html` |

## Arquitetura em resumo

Parte 2: três serviços de negócio + Eureka + Gateway + RabbitMQ. O cliente HTTP da demonstração entra só pelo
Gateway. A **gestão** (`gestao-planos`) permanece hexagonal:

```
adapters.in.web / adapters.in.carga  ──▶  application (casos de uso, portas, transações)  ──▶  domain (Java puro)
adapters.out.persistence / messaging / http ── implementa ──▶ application.port.out
```

- **Gestão** (`servicos/gestao`, porta `8081`): planos, reservas, frota, outbox de aprovação. Consulta a malha
  por HTTP (`lb://cadastro-rede`) quando `app.cadastro.http.enabled=true` (padrão).
- **Cadastro** (`servicos/cadastro`, porta `8082`): aeroportos, vagas cadastradas e aerovias.
- **Registro** (`servicos/registro`, porta `8083`): histórico das aprovações efetivadas (consumo RabbitMQ).
- **Eureka** (`infra/eureka`, `8761`) e **Gateway** (`infra/gateway`, `8080`): descoberta e rotas
  `/gestao/**`, `/cadastro/**`, `/registro/**` (`StripPrefix=1`, `lb://` pelo nome Eureka).
- **Consistência local:** cada aprovação na gestão é uma transação única (plano + reservas + linha de outbox).
  O envio ao RabbitMQ e a gravação no registro são **eventuais**. Cancelamento não apaga o histórico remoto.

Contratos e recuperação: [docs/pt2/](docs/pt2/).

## Evolução por etapas

A Parte 2 foi desenvolvida em sequência, numa única sessão de trabalho, e entregue em um commit. Os pontos de
evolução das quatro etapas ficam identificados pelo que cada uma acrescentou:

| Etapa | O que acrescentou | Código | Evidências (testes e docs) |
|---|---|---|---|
| **1. Preparar o monólito** | Portas para a malha e para a publicação da aprovação; snapshot `AprovacaoEfetivada`; publicação chamada só no fim de `aprovar`, na mesma transação | `application.port.out.AeroportoRepository`, `AeroviaRepository`, `AprovacaoPublisher`, `AprovacaoEfetivada`; `PlanoDeVooService.aprovar` | `PlanoDeVooServiceAprovacaoPublisherTest` + toda a suíte da PT1 (domínio, `AprovacaoAtomicaIntegracaoTest`, `ApiIntegracaoTest`); [diagnóstico](docs/pt2/diagnostico-etapa-1.md) |
| **2. Gateway e Eureka** | Servidor de nomes, Gateway com rotas `lb://` e `StripPrefix`, registro da gestão no Eureka, `503` para destino indisponível | `infra/eureka`, `infra/gateway` (`application.yml`, `DestinoIndisponivelFilter`); bloco `eureka:` dos serviços | Demonstração §7.2 ([demo.http](docs/demo/demo.http), seção 2); [C4 contêineres](docs/arquitetura/c4/2-conteineres.svg) |
| **3. Extrair o cadastro** | Serviço `cadastro-rede` com API e banco próprios; adaptadores HTTP nas mesmas portas da Etapa 1; FKs e tabelas da malha removidas da gestão | `servicos/cadastro`; `servicos/gestao/.../adapters/out/http`; migração `V4__remover_fk_e_tabelas_rede.sql` | `CadastroApiTest`, `CadastroRedeHttpAdapterTest`, `CadastroIndisponivelApiTest`, `CargaInicialTentativasTest`; [contrato](docs/pt2/contrato-cadastro.md), [migração](docs/pt2/migracao-referencias-rede.md) |
| **4. Registro assíncrono** | Outbox transacional, worker com publisher confirms, topologia RabbitMQ com DLQ, serviço `registro-aprovacoes` idempotente | `V5__outbox_aprovacao.sql`, `adapters/out/messaging`; `servicos/registro` | `OutboxAprovacaoIntegracaoTest`, `BrokerAprovacaoRabbitTest`, `RabbitHabilitadoContextoTest`, `RegistroAprovacaoServiceTest`, `AprovacaoListenerTest`, `AprovacaoApiTest`; [mensagem](docs/pt2/contrato-mensagem-aprovacao.md), [recuperação](docs/pt2/recuperacao-publicacao.md), [registro](docs/pt2/contrato-registro.md) |

Em cada etapa a regra foi a mesma: o domínio (`domain`) e as regras de validação não mudaram; HTTP, descoberta e
AMQP entraram apenas em adaptadores atrás das portas criadas na Etapa 1.

## Estrutura

```
servicos/gestao/     gestao-planos (8081) — planos, reservas, frota, outbox
servicos/cadastro/   cadastro-rede (8082) — aeroportos e aerovias
servicos/registro/   registro-aprovacoes (8083) — histórico de aprovações
infra/eureka/        eureka-server (8761)
infra/gateway/       api-gateway (8080)
docs/pt2/            diagnóstico, contratos HTTP/mensagem, migração, recovery
docs/demo/demo.http  roteiro §7 via Gateway
docs/arquitetura/    C4 e decisões
docker-compose.yml   PostgreSQL (bases gestao, cadastro, registro) + RabbitMQ
```

## Pré-requisitos

- **JDK 21**. O Maven não precisa ser instalado: use o wrapper (`mvnw` / `mvnw.cmd`) em cada módulo
  (`servicos/gestao`, `servicos/cadastro`, `servicos/registro`, `infra/eureka`, `infra/gateway`). No Windows:
  `winget install EclipseAdoptium.Temurin.21.JDK`.
- **PostgreSQL** (Supabase da equipe ou Docker) e **RabbitMQ** (Docker, necessário para drenar a outbox).

## 1. Preparar o banco

O esquema, a malha aérea, os pilotos e as aeronaves são criados **automaticamente pelo Flyway** na primeira
inicialização. Os planos e as reservas iniciais são criados em seguida pela carga inicial. Não é preciso nenhum
passo manual.

### Opção A — Supabase (PostgreSQL gerenciado)

Use a string do **Session pooler** (porta 5432), que fica em *Connect* no painel do Supabase. Crie um arquivo
`.env` na raiz; ele não é versionado e é lido automaticamente pelos três serviços. Como todos usam a mesma base,
cada serviço tem o **próprio schema**: gestão em `public`, cadastro em `cadastro` e registro em `registro`
(criados pelo Flyway na primeira inicialização, cada um com o seu histórico de migrações). Nenhum serviço lê
tabelas de outro schema.

```properties
DB_URL=jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require
DB_USERNAME=postgres.<ref-do-projeto>
DB_PASSWORD=<senha>
```

Há um modelo em [.env.example](.env.example). As mesmas variáveis também podem ser exportadas no terminal:

```powershell
# PowerShell
$env:DB_URL="jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require"
$env:DB_USERNAME="postgres.<ref-do-projeto>"
$env:DB_PASSWORD="<senha>"
```

```bash
# bash
export DB_URL="jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require"
export DB_USERNAME="postgres.<ref-do-projeto>" DB_PASSWORD="<senha>"
```

### Opção B — PostgreSQL local com Docker

```bash
docker compose up -d
```

Sem variáveis definidas, cada serviço usa o banco local homônimo (`gestao`, `cadastro`, `registro`) em
`localhost:5432`, usuário e senha `planosdevoo`. O `docker-compose.yml` cria as três bases no mesmo Postgres
e sobe o RabbitMQ (`5672`, management `15672`). **RabbitMQ é necessário** para o worker da outbox da gestão
publicar (`app.rabbit.enabled=true` e `app.outbox.worker.enabled=true` por padrão). Sem o broker, a aprovação
local continua, mas as linhas da outbox ficam `PENDENTE`/`ERRO` até o broker voltar.

### Recriar os dados iniciais

A carga inicial de planos só roda quando **não há nenhum plano** na base. Para voltar ao estado inicial:

- **Docker:** `docker compose down -v && docker compose up -d`.
- **Supabase:** no SQL Editor, execute
  `drop schema public cascade; create schema public; grant all on schema public to postgres, anon, authenticated, service_role; drop schema if exists cadastro cascade; drop schema if exists registro cascade;`

Depois, reinicie os serviços. Recrie as três bases juntas: se só a gestão for zerada, o registro já terá os
`eventId` estáveis da carga inicial (`carga-inicial-aprovacao-{id}`) e manterá as cópias antigas, sem duplicar.

## 2. Compilar e testar

Cada módulo tem o próprio wrapper Maven. A gestão cobre domínio e integração (H2 + Flyway); cadastro e registro
têm testes de API/idempotência. Nenhum desses testes exige Postgres ou Rabbit externos.

```bash
cd servicos/gestao && ./mvnw clean verify     # Windows: .\mvnw.cmd clean verify
cd servicos/cadastro && ./mvnw clean verify
cd servicos/registro && ./mvnw clean verify
cd infra/eureka && ./mvnw clean verify
cd infra/gateway && ./mvnw clean verify
```

## 3. Executar (sequência completa)

Ordem do plano: **docker compose → Eureka → Gateway → gestão → cadastro → registro**.

Com `app.cadastro.http.enabled=true` (padrão), a **carga inicial da gestão** consulta a malha no cadastro.
Suba o cadastro **antes** da gestão. Se o cadastro ainda não estiver registrado no Eureka, a carga é desfeita e
repetida a cada 5 s por até ~2 min (`app.carga-inicial.tentativas`), com log `WARN`; só depois disso a gestão
desiste e não sobe.

> **Porta 8080 ocupada?** (por exemplo, Apache/XAMPP no Windows) Suba o Gateway com `PORT=8090` e troque
> `8080` por `8090` no topo do [demo.http](docs/demo/demo.http).
>
> **RabbitMQ reaproveitado:** a fila `aprovacoes` agora tem dead letter (`aprovacoes.dlq`). Se o broker já tiver a
> fila antiga, apague-a no management ou recrie o contêiner (`docker compose down && docker compose up -d`);
> senão os serviços registram `PRECONDITION_FAILED` ao declará-la.

RabbitMQ (compose) precisa estar no ar para o worker da outbox drenar `PENDENTE` até `PUBLICADO` e o
registro gravar o histórico.

```bash
# 0. Postgres (bases gestao, cadastro, registro) + RabbitMQ
docker compose up -d

# 1. Eureka
cd infra/eureka
./mvnw spring-boot:run     # Windows: .\mvnw.cmd spring-boot:run

# 2. Gateway
cd infra/gateway
./mvnw spring-boot:run

# 3. Cadastro da rede (antes da carga da gestão, se HTTP estiver ligado)
cd servicos/cadastro
./mvnw spring-boot:run

# 4. Gestão de planos
cd servicos/gestao
./mvnw spring-boot:run

# 5. Registro de aprovações
cd servicos/registro
./mvnw spring-boot:run
```

Também é possível gerar o JAR de cada módulo (`./mvnw -DskipTests package`) e executá-lo com `java -jar`.

| O quê | Porta | URL |
|---|---|---|
| PostgreSQL | `5432` | bases `gestao`, `cadastro`, `registro` |
| RabbitMQ AMQP | `5672` | publicação da outbox / consumo do registro |
| RabbitMQ management | `15672` | `http://localhost:15672` (guest/guest) |
| Eureka (`eureka-server`) | `8761` | `http://localhost:8761` |
| Gateway (`api-gateway`) | `8080` | entrada da demo |
| Gestão (`gestao-planos`) | `8081` | direto só para debug: `http://localhost:8081/api` |
| Cadastro (`cadastro-rede`) | `8082` | `http://localhost:8082/api` |
| Registro (`registro-aprovacoes`) | `8083` | `http://localhost:8083/api` |

Rotas do Gateway (`StripPrefix=1`):

| Prefixo | Destino Eureka |
|---|---|
| `/gestao/**` | `lb://gestao-planos` → `http://localhost:8080/gestao/api/...` |
| `/cadastro/**` | `lb://cadastro-rede` → `http://localhost:8080/cadastro/api/...` |
| `/registro/**` | `lb://registro-aprovacoes` → `http://localhost:8080/registro/api/...` |

Se o destino estiver fora do ar (ou ainda não registrado no Eureka), o Gateway responde **503**, inclusive no
intervalo em que uma instância caída ainda aparece no Eureka (heartbeat de 5 s, expiração em 15 s).
Se o cadastro estiver fora do ar e a gestão tentar consultar, validar ou aprovar um plano, a gestão responde **503**
`CADASTRO_INDISPONIVEL` (não confundir com **404** de aeroporto/aerovia inexistente) e nada é reservado.

**Portas publicadas.** Todos os processos escutam em `localhost`. O cliente da demonstração usa só o Gateway
(`8080`); as portas `8081`–`8083` continuam acessíveis para depuração e para o "cliente HTTP independente" do
cadastro (o Gateway não impede acesso direto). Eureka (`8761`) e RabbitMQ management (`15672`) são para observação.

### Cenários de falha e o que observar

| Cenário (enunciado §7) | Como provocar | Resultado esperado |
|---|---|---|
| 4 — cadastro indisponível | Parar o `cadastro-rede` e validar/aprovar um plano | `503 CADASTRO_INDISPONIVEL`; plano continua `EM_EDICAO`; volta a funcionar segundos após o cadastro subir |
| 2 — destino do Gateway fora | Parar qualquer serviço e chamar sua rota | `503` do Gateway; a instância some do dashboard do Eureka em ~15–30 s |
| 7 — consumidor parado | Parar o `registro-aprovacoes`, aprovar um plano | Aprovação `200`; mensagem acumula na fila `aprovacoes`; ao religar o registro, ela é gravada |
| 8 — broker fora | Parar o RabbitMQ (`docker stop planosdevoo-rabbit`), aprovar | Aprovação `200`; outbox `PENDENTE` com `ultimo_erro` e `WARN` no log; ao religar (`docker start ...`), vira `PUBLICADO` |
| 8 — produtor interrompido | Aprovar e matar a gestão antes do próximo poll (5 s) | Ao reiniciar, o worker publica a linha `PENDENTE` |
| 9 — reentrega | Reabrir uma linha já publicada: `update outbox_aprovacao set status='PENDENTE' where event_id='carga-inicial-aprovacao-1';` (ou reenviar o payload pelo management) | O worker publica de novo; log `Aprovação já registrada` no registro e nenhuma linha nova |
| Mensagem inválida | Publicar `{"x":1}` na fila `aprovacoes` | Log `ERROR`; mensagem vai para `aprovacoes.dlq`, sem loop |

Consulta da outbox (base da gestão): `select event_id, status, publicado_em, ultimo_erro from outbox_aprovacao order by id;`

As alterações feitas pela API ficam no banco de cada serviço e sobrevivem à reinicialização.

**Propriedades úteis** (variável de ambiente ou `--propriedade=valor`):

| Propriedade | Padrão | Uso |
|---|---|---|
| `PORT` | 8080 / 8081 / 8082 / 8083 conforme o serviço | Porta HTTP do processo (Gateway: 8080) |
| `app.carga-inicial.habilitada` | `true` (gestão) | Cria os planos iniciais se a base de gestão não tiver planos |
| `app.carga-inicial.tentativas` | `24` (gestão) | Repetições da carga (a cada 5 s) enquanto o cadastro não responde |
| `app.cadastro.http.enabled` | `true` (gestão) | Malha via `cadastro-rede`; exige cadastro no ar na carga |
| `app.rabbit.enabled` | `true` | Publicação AMQP; `false` nos testes |
| `app.outbox.worker.enabled` | `true` | Drena a outbox; exige Rabbit para concluir o envio |
| `app.relogio.instante-fixo` | vazio | Fixa o "agora", por exemplo `2026-11-30T12:00:00` |

## 4. Demonstração

Abra [docs/demo/demo.http](docs/demo/demo.http) no VS Code, com a extensão **REST Client**, ou no IntelliJ, e
execute as requisições em ordem. O roteiro usa o Gateway como caminho principal:

- `http://localhost:8080/gestao/api`
- `http://localhost:8080/cadastro/api`
- `http://localhost:8080/registro/api`

Há comentários do checklist do enunciado §7 (itens 1–11). Acesso direto (`8081`/`8082`/`8083`) fica só para
debug. Cada requisição traz o resultado esperado.

| Cenário do enunciado | Seção do roteiro |
|---|---|
| Ciclo criação → percurso → validação → aprovação | 3 (plano 8) |
| Percurso inconsistente / horário incompatível | 4.1 / 4.2 |
| Restrições da aeronave (particular; carga fora da madrugada) | 4.3 / 4.4 |
| Autonomia insuficiente; aprovação malsucedida sem reservas | 4.5 |
| Conflito em aerovia / vaga indisponível | 4.6 / 4.7 |
| Validação não reserva; aprovação usa a disponibilidade do momento | 3 e 5 |
| Cancelar plano futuro (libera) / plano já executado (409) | 6 |
| Abandono; planos finalizados consultáveis; só se edita em edição | 6 e 7 |

### Dados iniciais e ocupação na data de referência

**Malha:**
- aeroportos POA (41 vagas), FLN (16), CWB (26) e GRU (115);
- aerovias R1 POA→FLN 363 km, R2 POA→GRU 865, R3 GRU→POA 865, R4 FLN→CWB 245, R5 CWB→FLN 245,
  R6 CWB→GRU 360, R7 GRU→CWB 360 e R8 FLN→POA 363.

**Pilotos:** 1 Ana Souza, 2 Bruno Lima, 3 Carla Mendes, 4 Diego Rocha.

**Aeronaves:**

| Prefixo | Categoria | Velocidade (km/h) | Autonomia (km), com 85% utilizável |
|---|---|---|---|
| PT-PAR | Particular | 500 | 1500 (1275) |
| PT-CUR | Particular | 400 | 400 (340) — para demonstrar autonomia |
| PR-PAX | Passageiros | 850 | 3000 |
| PR-PAS | Passageiros | 800 | 1200 |
| PR-CRG | Carga | 750 | 2500 |
| PR-CAR | Carga | 600 | 1800 |

**Planos iniciais** (os IDs valem para uma base recém-criada):

| ID | Situação | Aeronave | Percurso (2026-12-01) | Ocupação gerada |
|---|---|---|---|---|
| 1 | APROVADO | PR-PAX | POA ─R2/30000 08:00→09:02─▶ GRU (pouso, 60 min) | R2/30000 nos slots 08h e 09h; GRU-01 nos slots 09h e 10h |
| 2 | APROVADO | PR-PAS | GRU ─R7/32000 10:00→10:27─▶ CWB (sobrevoo) ─R5/32000 →10:46─▶ FLN (45 min) | R7/32000 e R5/32000 no slot 10h; FLN-01 nos slots 10h e 11h |
| 3 | APROVADO | PT-PAR | POA ─R1/26000 14:00→14:44─▶ FLN (30 min) ─R4/26000 15:14→15:44─▶ CWB (120 min) | R1/26000 no slot 14h; FLN-02 nos slots 14h e 15h; R4/26000 no slot 15h; CWB-01 de 15h a 17h |
| 4 | APROVADO | PR-CRG | GRU ─R3/25000 02:00→03:10─▶ POA (240 min) | R3/25000 nos slots 02h e 03h; POA-01 de 03h a 07h |
| 5 | APROVADO | PR-CAR | CWB ─R6/34000 01:00→01:36─▶ GRU (60 min) | R6/34000 no slot 01h; GRU-02 nos slots 01h e 02h |
| 6 | APROVADO | PR-PAX | FLN ─R8/29000 18:30→18:56─▶ POA (600 min) | R8/29000 no slot 18h; POA-02 de 18h do dia 01/12 até 04h do dia 02/12 |
| 7 | APROVADO | PT-PAR | POA ─R1/25000─▶ FLN em **2026-10-10** 09:00 | Voo já executado: não pode ser cancelado |
| 8 | EM_EDICAO | PR-PAS | POA ─R1/30000 12:00─▶ FLN (sobrevoo) ─R4/30000 12:28─▶ CWB (60 min) | Nenhuma (válido, pronto para aprovar) |
| 9 | ABANDONADO | PT-PAR | POA → FLN, sem percurso | — |
| 10 | CANCELADO | PR-CRG | GRU ─R3/26000 03:00─▶ POA | Reservas liberadas no cancelamento |

Todas as outras altitudes e vagas estão livres. Por exemplo, R1 está livre em todas as altitudes, exceto 26000
no slot das 14h.

## Regras e interpretações adotadas

Os detalhes e as justificativas estão em [decisoes.md](docs/arquitetura/decisoes.md).

- **Intervalos semiabertos `[início, fim)`.** Uma saída exatamente às 17:00 não ocupa o slot das 17h. Um voo de
  carga que chega às 06:00 é aceito (janela `[00:00, 06:00)`).
- **Duração do trecho:** `⌈distância × 60 / velocidade⌉` minutos, arredondada para cima. A entrada informada em
  cada trecho deve coincidir exatamente com a esperada:
  - no primeiro trecho, com a partida;
  - depois de um sobrevoo, com a chegada calculada;
  - depois de um pouso, com a chegada calculada mais a permanência.
- **Autonomia:** a distância desde o último pouso deve ser ≤ 85% da autonomia nominal. O sobrevoo acumula; o pouso
  reabastece.
- **Restrições por categoria:**
  - particular: só 25, 26 e 27 mil pés;
  - passageiros: de 28 mil a 35 mil pés;
  - carga: qualquer altitude, com todo o uso da aerovia entre 00:00 e 06:00.
- **Vagas numeradas** de 1 a N por aeroporto (exibidas como `POA-07`). Indicar uma vaga não a reserva.
- **Mesmo dia:** a chegada ao destino final deve ocorrer na data da partida. A permanência final pode avançar para
  o dia seguinte.
- **Imutabilidade:** aerovias (e também aeronaves e pilotos) não são alteradas nem excluídas. Planos aprovados,
  cancelados e abandonados preservam suas informações.
- **Fora do escopo:** sobreposição da mesma aeronave ou piloto entre planos, definição automática de rota e
  autenticação.

## Códigos de resposta da API

Todas as respostas de erro são `application/problem+json` (RFC 7807) e trazem a propriedade `codigo`.

| Status | Quando |
|---|---|
| 200 / 201 | Sucesso. A validação sempre responde 200, com `valido` e `violacoes` |
| 400 `DADOS_INVALIDOS` | JSON malformado, campo obrigatório ausente ou longo demais, data fora do formato ISO, altitude fora da faixa, pouso sem vaga, parâmetro inválido |
| 404 `RECURSO_NAO_ENCONTRADO` | Plano, aeroporto, aerovia, piloto ou aeronave inexistente; rota inexistente |
| 405 `METODO_NAO_SUPORTADO` | Método HTTP não suportado. Por exemplo, `DELETE` em aerovia, que é imutável |
| 409 `OPERACAO_NAO_PERMITIDA` | Operação incompatível com a situação: editar ou validar fora de edição, cancelar plano já executado |
| 409 `RECURSO_DUPLICADO` | Código de aeroporto, id de aerovia ou prefixo já cadastrado |
| 409 `CONFLITO_RESERVA` | Recurso reservado por outra aprovação concorrente. Nada é reservado |
| 409 `CONFLITO_CONCORRENTE` | Outra alteração simultânea conflitou com a operação. Tente novamente |
| 422 `PLANO_REPROVADO` | A aprovação falhou nas regras. Traz a lista `violacoes`, e o plano continua em edição, sem reservas |
| 500 `ERRO_INTERNO` | Erro inesperado. Os detalhes vão só para o log |
| 503 `CADASTRO_INDISPONIVEL` | Gestão não conseguiu consultar o `cadastro-rede` (fora do ar, sem instância no Eureka, timeout). Nada é reservado |
