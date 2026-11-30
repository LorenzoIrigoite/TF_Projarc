# Contrato HTTP — microsserviço de registro (`registro-aprovacoes`)

Histórico das **aprovações efetivadas**. Porta direta `8083`. Via Gateway: prefixo `/registro` (StripPrefix=1), por exemplo `GET http://localhost:8080/registro/api/aprovacoes`.

Não há autenticação. Não há POST/PUT/DELETE: a escrita vem só da fila RabbitMQ. Independente do código da gestão e do cadastro; a consulta reconstrói o conteúdo a partir da cópia local (`payload_json`).

## Consumo

Mesma topologia da gestão:

| Recurso | Nome |
|---|---|
| Exchange | `aprovacoes.exchange` (topic, durable) |
| Queue | `aprovacoes` (durable) |
| Routing key | `aprovacao.efetivada` |
| Dead letter | `aprovacoes.dlx` (direct) → `aprovacoes.dlq` (durable) |

Payload: JSON de `docs/pt2/contrato-mensagem-aprovacao.md`. O serviço grava o JSON integral em `payload_json`, extrai `event_id` e `plano_id`.

**ACK:** o listener usa acknowledge automático. O ACK só ocorre depois de `registrar` retornar (gravação concluída).

| Falha no processamento | Resultado |
|---|---|
| Falha de banco (gravação não concluída) | Sem ACK; a mensagem volta à fila e é reprocessada até gravar |
| Mensagem inválida (JSON malformado, sem `eventId` ou `planoId`) | Rejeitada **sem requeue** (`AmqpRejectAndDontRequeueException`) e encaminhada a `aprovacoes.dlq`; log `ERROR` com o motivo. Não entra em loop |

Recuperação de uma mensagem na DLQ: inspecionar pelo RabbitMQ management (`http://localhost:15672`, fila `aprovacoes.dlq`), corrigir a causa e, se for o caso, movê-la de volta para `aprovacoes` (*Move messages*).

> Gestão e registro declaram a fila `aprovacoes` com os mesmos argumentos de dead letter. Se o broker já tiver uma fila `aprovacoes` antiga (sem esses argumentos), apague-a ou recrie o contêiner (`docker compose down && docker compose up -d`); senão a declaração falha com `PRECONDITION_FAILED`.

**Idempotência:** `UNIQUE (event_id)`. O mesmo `eventId` reentregue (reenvio, restart, carga inicial) não cria segunda linha: se a linha já existe, o método retorna sem erro e o ACK segue. Corrida concorrente cai na restrição única e é tratada como já registrado.

Cancelamento na gestão **não** apaga nem altera este histórico.

## `GET /api/aprovacoes`

Lista todas as cópias, ordem de recebimento.

```json
[
  {
    "eventId": "carga-inicial-aprovacao-1",
    "planoId": 1,
    "recebidoEm": "2026-11-29T15:00:00",
    "payload": {
      "eventId": "carga-inicial-aprovacao-1",
      "planoId": 1,
      "aprovadoEm": "2026-11-01T00:00:00",
      "contractVersion": "1"
    }
  }
]
```

`payload` é o JSON original recebido (cópia completa da aprovação).

## `GET /api/aprovacoes/plano/{planoId}`

Mesmo formato, filtrado pelo plano. `200` com array vazio se não houver registro (atraso eventual ou plano nunca aprovado).

## Banco

Base `registro` (Docker local). Flyway `V1`: tabela `aprovacao_registrada` (`event_id` UNIQUE, `plano_id`, `payload_json`, `recebido_em`).
