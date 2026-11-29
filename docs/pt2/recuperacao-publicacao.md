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

`OutboxAprovacaoWorker` relê `PENDENTE` e chama `BrokerAprovacao`. `BrokerAprovacaoRabbit` publica com `RabbitTemplate` (mensagem persistente + publisher confirms). Se o broker confirmar (ack), o worker marca `PUBLICADO`; nack/timeout ou exceção no envio **mantêm `PENDENTE`** (com `ultimoErro` observável) para a próxima rodada do poll — assim a demo §7.8 recupera após o broker voltar.

Com `app.rabbit.enabled=false` (perfil `test`) usa-se `BrokerAprovacaoNaoLigado`: não envia e devolve `false`. Os testes também excluem `RabbitAutoConfiguration` para não exigir broker vivo.

Propriedades: `app.rabbit.enabled` (padrão `true`; `false` nos testes), `app.outbox.worker.enabled` (padrão `true`; `false` nos testes), `app.outbox.poll-ms` (padrão `5000`).

## Topologia RabbitMQ

| Recurso | Nome | Notas |
|---|---|---|
| Exchange | `aprovacoes.exchange` | topic, durable |
| Queue | `aprovacoes` | durable |
| Routing key | `aprovacao.efetivada` | binding exchange → queue |
| Mensagens | persistentes | `deliveryMode=PERSISTENT` |
| Confirms | `spring.rabbitmq.publisher-confirm-type=correlated` | ack → `PUBLICADO` |

Conexão local: `localhost:5672`, usuário/senha `guest`/`guest` (docker-compose `rabbitmq`). Consumidor: `registro-aprovacoes` (`servicos/registro`, contrato em `contrato-registro.md`).
