# Diagnóstico dos acoplamentos — Etapa 1 (PT2)

> **Leitura:** este documento registra a análise feita na Etapa 1 e foi atualizado ao longo das etapas seguintes.
> Onde ele cita `NoOpAprovacaoPublisher`, UUID na carga inicial ou malha via JPA, descreve o estado **da Etapa 1**.
> Estado final: a malha vem do `cadastro-rede` por HTTP (Etapa 3, [migracao-referencias-rede.md](migracao-referencias-rede.md)),
> a publicação usa outbox + RabbitMQ (Etapa 4, [recuperacao-publicacao.md](recuperacao-publicacao.md)) e a carga inicial
> usa `eventId` estável `carga-inicial-aprovacao-{planoId}`. O mapeamento das etapas está no [README](../../README.md#evolução-por-etapas).

Documento exigido pelo enunciado da Parte 2, §4 Etapa 1, e pela especificação §2.3.
Base: código atual em `servicos/gestao` (monólito PT1, aplicação `gestao-planos`, porta 8081).
Entrada da demo após Eureka/Gateway: `http://localhost:8080/gestao/api` (8081 continua acesso direto).
Tarefa 1: este diagnóstico. Tarefa 2: isolador `AprovacaoPublisher` + `NoOpAprovacaoPublisher` + chamada em `PlanoDeVooService.aprovar`. Tarefa 3: suíte de testes e atualização desta seção de mudanças — sem tag.

---

## 1. Pontos que consultam aeroportos, vagas e aerovias

A malha aérea **não** vive mais no banco da gestão (Tarefa 9). As consultas passam pelas portas `AeroportoRepository` e `AeroviaRepository` (HTTP para `cadastro-rede` em runtime; InMemory nos testes) ou por `RedeAereaService` (fachada de consulta). Cadastro HTTP da malha: `cadastro-rede` (`docs/pt2/contrato-cadastro.md`). Migração: `docs/pt2/migracao-referencias-rede.md`.

### 1.1 API HTTP de cadastro (fora da gestão)

`RedeAereaController` foi removido. Inclusão/consulta de aeroportos e aerovias é do serviço `cadastro-rede`.

Não há tabela de vagas na gestão: o número de vagas vem de `Aeroporto.quantidadeVagas` obtido via porta. O rótulo (`POA-07`) é `Aeroporto.rotuloVaga`. A ocupação da vaga **não** é cadastro; é reserva (`reserva_vaga`).

### 1.2 Disponibilidade

`DisponibilidadeController` → `DisponibilidadeService`:

- `GET /api/disponibilidade/aerovias/{id}/altitudes` chama `rede.buscarAerovia(aeroviaId)` e depois `ReservaRepository.altitudesOcupadas`.
- `GET /api/disponibilidade/aeroportos/{codigo}/vagas` chama `rede.buscarAeroporto(codigoAeroporto)` para obter `quantidadeVagas` e depois `ReservaRepository.vagasOcupadas`.

A existência da aerovia/aeroporto vem do cadastro; a ocupação vem das reservas da gestão.

### 1.3 Casos de uso de plano (`PlanoDeVooService`)

| Método | Uso da malha |
|---|---|
| `criar` / `alterarDados` | `exigirReferencias`: `rede.buscarAeroporto` na origem e no destino |
| `definirPercurso` / `adicionarTrecho` / `substituirTrecho` | `converter`: `aerovias.buscarTodas(ids)` — aerovia inexistente → `RecursoNaoEncontradoException` |
| `listar` | `aerovias.listar()` para calcular `Trajetoria` de todos os planos |
| `buscar` / `validar` / `aprovar` (via `detalhar`) | `aeroviasDo` → `aerovias.buscarTodas` dos ids dos trechos |
| `validar` (privado) | `aeroportos.listar()` monta o mapa passado a `ValidadorPlano` |

`Trajetoria.calcular` precisa de `Map<String, Aerovia>` (distância → duração). Sem a malha, horários, autonomia e reservas necessárias não existem.

### 1.4 Regras de validação que leem a malha

`ValidadorPlano.padrao()` recebe `ContextoValidacao` com `Map<String, Aerovia> aerovias` e `Map<String, Aeroporto> aeroportos` (e `ConsultaOcupacao` para reservas). Regras que dependem desses dados:

| Classe | O que consulta |
|---|---|
| `ContinuidadePercurso` | origem/destino de cada `Aerovia` vs origem/destino do plano |
| `HorariosConsistentes` | chegada calculada a partir da duração da aerovia |
| `PousoFinalObrigatorio` | último trecho (vaga/permanência no destino) |
| `VagaExistente` | `Aeroporto.possuiVaga(numero)` no destino da aerovia do pouso |
| `Autonomia` | `Aerovia.distanciaKm()` |
| `DisponibilidadeAltitude` | ocupação por `aeroviaId` + altitude (`ConsultaOcupacao`) |
| `DisponibilidadeVaga` | ocupação por código de aeroporto + número de vaga |

As regras **não** chamam repositório: recebem o contexto já preenchido. O acoplamento de I/O está em `PlanoDeVooService.validar` / `detalhar`.

### 1.5 Carga inicial

`CargaInicialPlanos` não lê SQL da malha: cria e aprova planos via `PlanoDeVooService`. Em runtime a malha vem do `cadastro-rede` (HTTP). Nos testes, fakes InMemory com POA/FLN/CWB/GRU e R1–R8.

---

## 2. Dependências: entidades, repositórios, tabelas e FKs

### 2.1 Domínio e persistência

| Camada | Aeroporto | Aerovia | Vaga (cadastro) | Reserva de vaga (ocupação) |
|---|---|---|---|---|
| Domínio | `domain.rede.Aeroporto` | `domain.rede.Aerovia` | números 1…`quantidadeVagas` no próprio `Aeroporto` | `domain.reserva.ReservaVaga` |
| Porta | `application.port.out.AeroportoRepository` | `application.port.out.AeroviaRepository` | (não há porta própria) | `ReservaRepository` / `ConsultaOcupacao` |
| Adaptador | HTTP `CadastroAeroportoHttpAdapter` / InMemory | HTTP `CadastroAeroviaHttpAdapter` / InMemory | — | `ReservaPersistenceAdapter` |
| JPA | — (tabelas dropadas em V4) | — | — | `ReservaVagaJpaRepository` + `ReservaVagaEntity` |
| Tabela | identificadores em `plano_voo` / `reserva_vaga` | identificadores em `trecho` / `reserva_altitude` | `quantidadeVagas` no cadastro | `reserva_vaga` |

Planos: `PlanoDeVoo` / `PlanoVooEntity` / `PlanoDeVooRepository` / `PlanoDeVooPersistenceAdapter`. Trechos: `Trecho` / `TrechoEmbeddable` na collection table `trecho`.

### 2.2 Tabelas e FKs (`V1__esquema.sql`)

Cadastro mestre (após Tarefa 9 / V4: **não** está na gestão):

- `aeroporto` / `aerovia` existem só em `cadastro-rede`
- gestão: `V4__remover_fk_e_tabelas_rede.sql`

Referências **de planos e reservas** (colunas sem FK após V4):

| Tabela | Coluna | FK |
|---|---|---|
| `plano_voo` | `origem`, `destino` | nenhuma (após V4) |
| `trecho` | `aerovia_id` | nenhuma (após V4) |
| `reserva_altitude` | `aerovia_id` | nenhuma (após V4) |
| `reserva_vaga` | `codigo_aeroporto` | nenhuma (após V4) |

`trecho.numero_vaga` e `trecho.permanencia_minutos` **não** são FK: a existência da vaga é regra de domínio (`VagaExistente`), não constraint SQL.

Ocupação (permanece na gestão):

- `reserva_altitude`: UNIQUE `(aerovia_id, altitude, slot_inicio)`
- `reserva_vaga`: UNIQUE `(codigo_aeroporto, numero_vaga, slot_inicio)`

Pilotos e aeronaves (`piloto`, `aeronave`, FKs em `plano_voo`) **não** são extraídos nesta parte: continuam na gestão.

### 2.3 Implicação para a extração

FKs para `aeroporto` / `aerovia` saíram na Tarefa 9. A gestão guarda identificadores (código, id de aerovia, número de vaga) sem cadastro mestre local. Distinção do enunciado §3: **existência da vaga** = cadastro; **ocupação** = `reserva_vaga` na gestão.

---

## 3. Onde a aprovação é confirmada

Ponto único de efetivação: **`PlanoDeVooService.aprovar(long id)`**.

Entrada HTTP: `PlanoDeVooController` `POST /api/planos/{id}/aprovacao` → `servico.aprovar(id)`.

Sequência atual (tudo na mesma transação Spring, inclusive o `publicar` no-op):

1. `planos.buscarParaAtualizacao(id)` — `SELECT … FOR UPDATE` (`PlanoDeVooRepository`).
2. `plano.exigirEmEdicao()` — só `EM_EDICAO` pode ser aprovado.
3. `detalhar` — frota + `aeroviasDo` + `Trajetoria.calcular`.
4. Revalidação completa (`ValidadorPlano`). Falha → `PlanoReprovadoException` (HTTP 422); nada é persistido como aprovado e o publisher **não** é chamado.
5. `reservas.salvar(trajetoria.reservasNecessarias(id))` — insert em `reserva_altitude` e `reserva_vaga`. Violação UNIQUE → `ConflitoReservaException` (HTTP 409).
6. `plano.aprovar()` — domínio: `PlanoDeVoo.aprovar()` transita para `SituacaoPlano.APROVADO`.
7. `planos.salvar(plano)` — persiste a situação.
8. `publisher.publicar(AprovacaoEfetivada.de(…))` — **depois** de persistir plano e reservas. Hoje o bean é `NoOpAprovacaoPublisher` (log debug; sem broker). `eventId` é `UUID.randomUUID()` (também na carga inicial; o prefixo `carga-inicial-aprovacao-{planoId}` do spec §6.4 ainda não é aplicado). `aprovadoEm` vem de `Clock` (`LocalDateTime.now(relogio)`). `criadorId` = `pilotoId`.

Rascunho, validação isolada (`POST …/validacao`) e aprovação recusada **não** confirmam aprovação e **não** publicam (`PlanoDeVooServiceAprovacaoPublisherTest`).

A carga inicial também confirma só por esse método: `CargaInicialPlanos` chama `servico.aprovar(id)` para cada plano que deve nascer aprovado.

---

## 4. Limites transacionais de aprovação e cancelamento

A classe documenta: operações que alteram um plano usam bloqueio pessimista; **aprovação e cancelamento são uma única transação (tudo ou nada)**.

### 4.1 `aprovar` — `@Transactional`

Unidade: bloqueio do plano + revalidação + inserts das reservas + mudança de situação para `APROVADO`.

- `ReservaPersistenceAdapter.salvar` faz `saveAllAndFlush` e captura `DataIntegrityViolationException`. A exceção aborta a TX da aplicação: nenhuma reserva da tentativa permanece e o plano continua `EM_EDICAO`.
- `AprovacaoAtomicaIntegracaoTest` cobre o conflito concorrente.

`AprovacaoPublisher.publicar` corre **nesta mesma** TX, depois do `salvar`. O no-op não I/O externo; se um adaptador futuro lançar, a TX de aplicação aborta. O registro de aprovações **não** persiste ainda (enunciado §2.1). Na Etapa 4 a linha de outbox entra **nesta mesma** transação; RabbitMQ fica fora dela.

### 4.2 `cancelar` — `@Transactional`

`PlanoDeVooService.cancelar(long id)`:

1. `buscarParaAtualizacao`
2. `plano.cancelar(agora)` — só `APROVADO` cuja `partidaPrevista` ainda não ocorreu (`PlanoDeVoo.cancelar`); senão `OperacaoNaoPermitidaException`
3. `reservas.removerDoPlano(id)` — apaga linhas de `reserva_altitude` e `reserva_vaga` daquele plano
4. `planos.salvar` com situação `CANCELADO`

Liberação de reservas e situação `CANCELADO` são atômicas. Não há evento de cancelamento (fora de escopo). O histórico no futuro serviço de registro **não** é apagado por este método.

### 4.3 Fora desses limites

- `validar` é `@Transactional(readOnly = true)`: não reserva e não muda situação.
- `abandonar` muda situação sem tocar reservas (plano em edição não tem reservas).
- Criar/editar trechos persiste só o plano; reservas só na aprovação.

---

## 5. Contratos necessários

Dois contratos externos, ainda não implementados como integração:

### 5.1 Consulta da rede aérea (síncrono, HTTP — Etapa 3)

Consumidor: gestão. Provedor futuro: `cadastro-rede`.

Operações que a gestão já precisa (espelham `RedeAereaService` + o que as regras usam):

- obter aeroporto por código (existência, nome, `quantidadeVagas`);
- listar aeroportos (validação monta mapa completo hoje);
- obter aerovia por id e obter várias por ids (`buscarTodas` — usado em todo cálculo de trajetória);
- listar aerovias, com filtro origem/destino (API e `listar` de planos).

Cadastro/alteração de malha está em `cadastro-rede`; a gestão não expõe `POST /api/aeroportos` nem `POST /api/aerovias`.

Esboço de API (spec §6.2): `GET/POST /api/aeroportos`, `GET /api/aeroportos/{codigo}`, `GET /api/aeroportos/{codigo}/vagas`, `GET/POST /api/aerovias`, `GET /api/aerovias/{id}`. Detalhamento em `docs/pt2/contrato-cadastro.md` na Etapa 3.

Falha / cadastro indisponível: a gestão deve falhar de forma observável na elaboração e na validação/aprovação que dependem da malha — sem consultar o banco do outro serviço.

### 5.2 Comunicação de aprovação efetivada (assíncrono — Etapa 4)

Produtor: gestão, **somente após** o passo 7 de `aprovar` ter persistido (passo 8). Consumidor futuro: `registro-aprovacoes`. Transporte futuro: RabbitMQ. Sem 2PC. Hoje o snapshot já existe em memória (`AprovacaoEfetivada`); o adaptador não envia.

Payload (record `application.port.out.AprovacaoEfetivada`, `contractVersion` `"1"` = `VERSAO_CONTRATO`):

- `eventId` (UUID por efetivação; carga inicial **não** usa ainda `carga-inicial-aprovacao-{planoId}`)
- `planoId`, `aprovadoEm`
- `criadorId` = `pilotoId` (não há criador separado na PT1)
- snapshot de piloto (`pilotoNome`), aeronave (`AeronaveAprovada`), origem, destino, `partidaPrevista`
- `trechos[]` (`TrechoAprovado`: aerovia, altitude, entrada/chegada, tipo passagem, vaga, permanência)
- derivados: `pousos`, `sobrevoos`, `vagas`, `permanencias`

Contrato detalhado: `docs/pt2/contrato-mensagem-aprovacao.md` na Etapa 4. Cancelamento **não** gera mensagem.

---

## 6. Isolamento proposto (portas hexagonais já existentes)

A PT1 já é hexagonal: regras em `domain`, casos de uso em `application.service`, persistência em `adapters.out.persistence` atrás de `application.port.out.*`. HTTP de entrada em `adapters.in.web`. **Não se troca o estilo arquitetural.**

### 6.1 Consulta da rede — reusar as portas atuais

`AeroportoRepository` e `AeroviaRepository` isolam I/O. `PlanoDeVooService` e `RedeAereaService` não conhecem HTTP nem JPA da malha.

Evolução:

- **Etapa 1:** adaptadores JPA da malha (removidos na Tarefa 9).
- **Etapa 3:** adaptador HTTP (`lb://cadastro-rede`) nas **mesmas** portas; testes usam InMemory. `ValidadorPlano`, `Trajetoria` e `PlanoDeVoo` não mudam por causa de HTTP.
- FKs e tabelas `aeroporto`/`aerovia` na base `gestao` removidas em `V4`.

### 6.2 Publicação da aprovação — porta existente (Tarefa 2)

```text
application.port.out.AprovacaoPublisher
    void publicar(AprovacaoEfetivada aprovacao)
```

No código:

- Porta: `application.port.out.AprovacaoPublisher`.
- Snapshot: record `AprovacaoEfetivada` (nested `AeronaveAprovada`, `TrechoAprovado`, `PousoAprovado`, `SobrevooAprovado`, `VagaAprovada`, `PermanenciaAprovada`); fábrica `de(eventId, aprovadoEm, plano, trajetoria, piloto, aeronave)`. Sem tipos de Rabbit/HTTP.
- Adaptador: `adapters.out.messaging.NoOpAprovacaoPublisher` (`@Component`, package-private) — só `LOG.debug`.
- Wiring: `PlanoDeVooService` injeta `AprovacaoPublisher` e chama `publicar` no fim de `aprovar`, ainda na `@Transactional`.
- Cobertura: `PlanoDeVooServiceAprovacaoPublisherTest` (publica uma vez após sucesso; não publica em `validar` nem em `PlanoReprovadoException`).

Etapa 4: substituir o no-op por outbox (insert na mesma TX) + publisher AMQP. `PlanoDeVoo.aprovar` e UNIQUE das reservas não conhecem RabbitMQ.

Assim, HTTP da malha e AMQP das aprovações ficam em adaptadores; o domínio não se espalha.

---

## 7. O que mudou, por que mudou, e mudanças futuras

| | Conteúdo |
|---|---|
| **O que mudou (Tarefas 1–3)** | **Tarefa 1:** este diagnóstico. **Tarefa 2:** porta `AprovacaoPublisher`, record `AprovacaoEfetivada`, `NoOpAprovacaoPublisher`, chamada em `PlanoDeVooService.aprovar` após persistir plano e reservas, teste `PlanoDeVooServiceAprovacaoPublisherTest`. Malha continua JPA no mesmo processo. **Tarefa 3:** `.\mvnw.cmd test` em `servicos/gestao` (101 testes, 0 falhas) e esta atualização do diagnóstico. Demo: Gateway `http://localhost:8080/gestao/api`; 8081 permanece direto. Tag `pt2-etapa-1` **não** criada. |
| **Por que** | Isolar a efetivação da aprovação atrás de uma porta hexagonal **antes** do broker, para a Etapa 4 trocar só o adaptador. O no-op mantém o monólito local e a demo na 8081. Atualizar o diagnóstico depois do código evita documentar um plano que já foi implementado. |
| **Mudanças futuras concentradas nos contratos** | **Etapa 2:** Eureka/Gateway. **Etapa 3 (Tarefas 8–9):** HTTP `cadastro-rede` + V4 sem FKs/tabelas de malha; testes InMemory. **Etapa 4:** outbox + RabbitMQ no adaptador de `AprovacaoPublisher`; `docs/pt2/contrato-mensagem-aprovacao.md`. |

Funcionamento local da PT1 permanece o critério de regressão até a extração real (testes em `servicos/gestao`; demo pelo Gateway em `http://localhost:8080/gestao/api`, 8081 ainda direto).
