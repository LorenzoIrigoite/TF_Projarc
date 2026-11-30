# Modelo de domínio

![Modelo de domínio](modelo-dominio.svg)

![Ciclo de vida do plano](estados-plano.svg)

As fontes PlantUML estão nesta pasta: [modelo-dominio.puml](modelo-dominio.puml) e [estados-plano.puml](estados-plano.puml).
Para renderizar, use `java -jar plantuml.jar -tsvg docs/dominio/*.puml`.

## Principais conceitos

| Conceito | Papel | Decisões de modelagem |
|---|---|---|
| `Aeroporto` | Código único, nome e quantidade de vagas | Vagas numeradas de 1..N, sem entidade própria ([D8](../arquitetura/decisoes.md#d8-vagas-numeradas-por-aeroporto)). **PT2:** cadastro mestre no `cadastro-rede`; a gestão recebe o objeto por HTTP e guarda só o código |
| `Aerovia` | Ligação **orientada** origem → destino com distância | Imutável; R1 (POA→FLN) e R8 (FLN→POA) são aerovias distintas. **PT2:** cadastro mestre no `cadastro-rede`; planos e reservas guardam só o `aeroviaId` |
| `Altitude` | Value object de 25.000 a 35.000 pés, de 1.000 em 1.000 | Invariante garantida no construtor |
| `Aeronave` (abstrata) | Prefixo, velocidade de cruzeiro e autonomia | Subclasses por categoria, com atributos próprios ([D3](../arquitetura/decisoes.md#d3-categorias-de-aeronave-e-regras-de-operação-herança--strategy)) |
| `RestricaoOperacao` | Strategy de regra de operação | `AltitudesPermitidas`, `AltitudeMinima` e `JanelaHoraria`, combináveis por categoria |
| `Piloto` | Identificador e nome | Sem habilitações nem jornadas (fora do escopo) |
| `PlanoDeVoo` | **Raiz de agregado**: dados básicos, situação e percurso | Só pode ser modificado em `EM_EDICAO`; as transições ficam encapsuladas |
| `Trecho` | Aerovia, altitude, entrada prevista e passagem | Value object; a ordem é a posição no percurso |
| `Passagem` | `Sobrevoo` ou `Pouso(vaga, permanência)` | Interface *sealed*: o compilador garante que todo caso é tratado |
| `Intervalo` / `Slot` | Tempo `[início, fim)` e hora cheia | Fronteiras determinísticas ([D7](../arquitetura/decisoes.md#d7-tempo-intervalos-semiabertos-slots-de-1-h-e-duração-arredondada-para-cima)) |
| `Trajetoria` / `TrechoCalculado` | Horários determinados pelo sistema | Recalculada sempre a partir de dados imutáveis; gera as reservas necessárias |
| `ReservaAltitude` / `ReservaVaga` | Ocupação de um recurso em um slot | Uma linha por slot; UNIQUE no banco ([D5](../arquitetura/decisoes.md#d5-consistência-da-aprovação-transação-única--restrições-unique-no-banco)) |
| `ConsultaOcupacao` | Porta para a ocupação atual | Implementada pela persistência; permite testar as regras com dados em memória |
| `AprovacaoEfetivada` (PT2) | Cópia do plano aprovado: dados, aeronave, trechos e horários calculados | Snapshot imutável gerado em `aprovar`, publicado pela porta `AprovacaoPublisher` (outbox + RabbitMQ). O domínio não conhece o transporte |
| `ValidadorPlano` / `RegraValidacao` | Regras independentes (Specification) | Acumulam `Violacao(codigo, mensagem, trecho)` ([D4](../arquitetura/decisoes.md#d4-validação-por-regras-independentes-que-acumulam-violações-specification)) |

## Regras e onde estão implementadas

| Regra do enunciado | Código da violação | Classe |
|---|---|---|
| Ao menos um trecho | `PERCURSO_VAZIO` | `PercursoNaoVazio` |
| Origem da 1ª aerovia = origem do plano | `ORIGEM_INCOMPATIVEL` | `ContinuidadePercurso` |
| Continuidade entre aerovias | `PERCURSO_DESCONTINUO` | `ContinuidadePercurso` |
| Destino da última aerovia = destino do plano | `DESTINO_INCOMPATIVEL` | `ContinuidadePercurso` |
| Entradas = partida / chegada / chegada + permanência | `HORARIO_INCOMPATIVEL` | `HorariosConsistentes` |
| Pouso obrigatório no destino final | `POUSO_FINAL_OBRIGATORIO` | `PousoFinalObrigatorio` |
| Vaga existente no aeroporto | `VAGA_INEXISTENTE` | `VagaExistente` |
| Chegada final na data da partida | `DATA_DIFERENTE` | `MesmoDia` |
| Restrições da categoria (altitude e janela horária) | `RESTRICAO_AERONAVE` | `RestricoesAeronave` + `RestricaoOperacao` |
| Distância desde o último pouso ≤ 85% da autonomia | `AUTONOMIA_EXCEDIDA` | `Autonomia` |
| Altitude livre em todos os slots do trecho | `ALTITUDE_INDISPONIVEL` | `DisponibilidadeAltitude` |
| Vaga livre em todos os slots da permanência | `VAGA_INDISPONIVEL` | `DisponibilidadeVaga` |

As duas regras de disponibilidade também detectam conflitos **dentro do próprio plano**, como dois trechos que usam a mesma
altitude da mesma aerovia no mesmo slot.
