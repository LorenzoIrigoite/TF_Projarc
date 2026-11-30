# Publicação recuperável da aprovação (outbox)

A efetivação da aprovação (plano `APROVADO` + reservas) e a intenção de avisar o registro de aprovações precisam sobreviver a queda da aplicação ou do broker. Não há 2PC: a gestão grava um **outbox transacional**; o envio ao RabbitMQ fica **fora** dessa transação.

## Mesma transação

`PlanoDeVooService.aprovar` persiste plano e reservas e chama `AprovacaoPublisher.publicar`. A implementação `OutboxAprovacaoPublisher` **insere** uma linha em `outbox_aprovacao` com status `PENDENTE` nesse mesmo TX.

Se a validação recusa a aprovação (`PlanoReprovadoException`) ou a TX aborta, **não** fica linha de outbox. `validar` não publica.

## Tabela `outbox_aprovacao` (Flyway `V5`)

| Coluna | Papel |
|---|---|
| `id` | PK |
| `event_id` | UNIQUE; UUID em runtime; `carga-inicial-aprovacao-{planoId}` na seed |
| `payload_json` | snapshot `AprovacaoEfetivada` (contrato em `contrato-mensagem-aprovacao.md`) |
| `status` | `PENDENTE` / `PUBLICADO` / `ERRO` |
| `criado_em` | instante da efetivação |
| `publicado_em` | preenchido quando o broker aceitar |
| `ultimo_erro` | última falha de envio |

## Worker e broker

`OutboxAprovacaoWorker` relê `PENDENTE` e chama `BrokerAprovacao`. `BrokerAprovacaoRabbit` publica com `RabbitTemplate` (mensagem persistente + publisher confirms + `mandatory`). Se o broker confirmar (ack) **e** a mensagem tiver chegado a uma fila, o worker marca `PUBLICADO`; nack/timeout, exceção no envio ou mensagem devolvida por falta de fila (`NO_ROUTE`) **mantêm `PENDENTE`** (com `ultimoErro`/log observável) para a próxima rodada do poll — assim a demo §7.8 recupera após o broker voltar. No caso `NO_ROUTE` (fila apagada), a topologia é redeclarada antes da nova tentativa.

`PUBLICADO` significa "confirmado pelo broker", não "gravado no registro": a gravação é posterior e idempotente (`contrato-registro.md`).

Para observar na demonstração: `select event_id, status, publicado_em, ultimo_erro from outbox_aprovacao order by id;` na base da gestão, os logs `WARN` do worker e a fila `aprovacoes` no management do RabbitMQ.

Com `app.rabbit.enabled=false` (perfil `test`) usa-se `BrokerAprovacaoNaoLigado`: não envia e devolve `false`. Os testes também excluem `RabbitAutoConfiguration` para não exigir broker vivo.

Propriedades: `app.rabbit.enabled` (padrão `true`; `false` nos testes), `app.outbox.worker.enabled` (padrão `true`; `false` nos testes), `app.outbox.poll-ms` (padrão `5000`).

## Topologia RabbitMQ

| Recurso | Nome | Notas |
|---|---|---|
| Exchange | `aprovacoes.exchange` | topic, durable |
| Queue | `aprovacoes` | durable |
| Routing key | `aprovacao.efetivada` | binding exchange → queue |
| Dead letter | `aprovacoes.dlx` → `aprovacoes.dlq` | mensagens inválidas rejeitadas pelo registro |
| Mensagens | persistentes | `deliveryMode=PERSISTENT` |
| Confirms | `spring.rabbitmq.publisher-confirm-type=correlated` | ack → `PUBLICADO` |
| Returns | `spring.rabbitmq.template.mandatory=true` | sem fila de destino → continua `PENDENTE` |

Conexão local: `localhost:5672`, usuário/senha `guest`/`guest` (docker-compose `rabbitmq`). Consumidor: `registro-aprovacoes` (`servicos/registro`, contrato em `contrato-registro.md`).
