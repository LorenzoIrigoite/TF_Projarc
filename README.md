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
| [docs/arquitetura/decisoes.md](docs/arquitetura/decisoes.md) | Decisões de projeto e arquitetura (alternativas e justificativas) |
| [docs/demo/demo.http](docs/demo/demo.http) | Roteiro de demonstração com todos os cenários do enunciado |
| `http://localhost:8080/swagger-ui.html` | Documentação **OpenAPI** interativa (com a aplicação rodando) |

## Arquitetura em resumo

A arquitetura é **hexagonal (Ports & Adapters)**, num monólito Spring Boot com PostgreSQL:

```
adapters.in.web / adapters.in.carga  ──▶  application (casos de uso, portas, transações)  ──▶  domain (Java puro)
adapters.out.persistence ── implementa ──▶ application.port.out
```

- **`domain`**: regras sem dependência de framework.
  - Agregado `PlanoDeVoo`.
  - Categorias de `Aeronave` com `RestricaoOperacao` (Strategy).
  - `Trajetoria`, para calcular horários e reservas.
  - `ValidadorPlano`, com 10 regras independentes que acumulam violações.
  - `Intervalo` e `Slot`.
- **`application`**: serviços com as transações.
  - A aprovação revalida e grava **todas** as reservas, ou nenhuma.
  - O cancelamento libera as reservas.
- **`adapters`**:
  - REST com erros RFC 7807 e OpenAPI;
  - persistência JPA separada do domínio;
  - Flyway;
  - carga inicial.
- **Consistência:** cada aprovação é uma transação única. Restrições `UNIQUE` no banco impedem que uma mesma
  altitude, aerovia ou vaga seja reservada duas vezes no mesmo slot, mesmo com aprovações concorrentes.

## Estrutura

```
src/main/java/br/com/planosdevoo/
  domain/        rede, frota, plano, tempo, trajetoria, reserva, validacao (+ regras)
  application/   port/out (repositórios), service (casos de uso), exceções
  adapters/in/   web (controllers, dto, ApiExceptionHandler), carga (CargaInicialPlanos)
  adapters/out/  persistence (entidades JPA, repositórios Spring Data, adaptadores)
  config/        Clock, ValidadorPlano, OpenAPI
src/main/resources/
  application.yml
  db/migration/  V1__esquema.sql, V2__rede_frota_inicial.sql, V3__sequencias_reservas.sql
docs/            UML, C4, decisões, roteiro de demonstração
docker-compose.yml  PostgreSQL local (alternativa ao Supabase)
```

## Pré-requisitos

- **JDK 21**. O Maven não precisa ser instalado, porque o projeto usa o wrapper `mvnw`.
  No Windows: `winget install EclipseAdoptium.Temurin.21.JDK`.
- Um **PostgreSQL**: o Supabase da equipe (opção A) **ou** um local via Docker (opção B).

## 1. Preparar o banco

O esquema, a malha aérea, os pilotos e as aeronaves são criados **automaticamente pelo Flyway** na primeira
inicialização. Os planos e as reservas iniciais são criados em seguida pela carga inicial. Não é preciso nenhum
passo manual.

### Opção A — Supabase (PostgreSQL gerenciado)

Use a string do **Session pooler** (porta 5432), que fica em *Connect* no painel do Supabase. Crie um arquivo
`.env` na raiz; ele não é versionado e é lido automaticamente pela aplicação:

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

Sem variáveis definidas, a aplicação usa `jdbc:postgresql://localhost:5432/planosdevoo`, com usuário e senha
`planosdevoo`, que é exatamente o banco do `docker-compose.yml`.

### Recriar os dados iniciais

A carga inicial de planos só roda quando **não há nenhum plano** na base. Para voltar ao estado inicial:

- **Docker:** `docker compose down -v && docker compose up -d`.
- **Supabase:** no SQL Editor, execute
  `drop schema public cascade; create schema public; grant all on schema public to postgres, anon, authenticated, service_role;`

Depois, reinicie a aplicação.

## 2. Compilar e testar

```bash
./mvnw clean verify        # Windows: .\mvnw.cmd clean verify
```

São **98 testes** e nenhum precisa de banco externo:

- testes de **domínio** (slots, trajetória, restrições e cada regra de validação);
- testes de **integração** com H2 em modo PostgreSQL, rodando as mesmas migrações Flyway: persistência, casos de uso,
  atomicidade da aprovação, cancelamento, API REST via MockMvc, carga inicial e número de consultas SQL.

## 3. Executar

```bash
./mvnw spring-boot:run     # Windows: .\mvnw.cmd spring-boot:run
```

Também é possível gerar o JAR e executá-lo:

```bash
./mvnw -DskipTests package && java -jar target/planosdevoo-1.0.0.jar
```

| O quê | Onde |
|---|---|
| API | `http://localhost:8080/api` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI (JSON) | `http://localhost:8080/v3/api-docs` |

As alterações feitas pela API ficam persistidas no banco e sobrevivem à reinicialização.

**Propriedades úteis** (como variável de ambiente ou `--propriedade=valor`):

| Propriedade | Padrão | Uso |
|---|---|---|
| `PORT` (variável de ambiente) | `8080` | Porta HTTP. Use outra, por exemplo `PORT=8081`, se a 8080 estiver ocupada (XAMPP/Apache costuma usá-la); ajuste também `@base` no `demo.http` |
| `app.carga-inicial.habilitada` | `true` | Cria os planos iniciais se a base não tiver planos |
| `app.relogio.instante-fixo` | vazio (relógio real) | Fixa o "agora", por exemplo `2026-11-30T12:00:00`, para simular datas |

## 4. Demonstração

Abra [docs/demo/demo.http](docs/demo/demo.http) no VS Code, com a extensão **REST Client**, ou no IntelliJ, e
execute as requisições em ordem. Cada uma traz o resultado esperado. Também dá para usar o Swagger UI, curl ou
Postman.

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
