# Contrato da mensagem `AprovacaoEfetivada`

Produtor: **gestão** (`gestao-planos`), somente depois de persistir plano aprovado e reservas.
Consumidor: **registro-aprovacoes**. Transporte: **RabbitMQ** (`aprovacoes.exchange` → `aprovacoes`, routing key `aprovacao.efetivada`). Sem 2PC.

`contractVersion` é `"1"`. `criadorId` = `pilotoId` (não há criador separado). Cancelamento **não** gera mensagem.

## `eventId`

| Origem | Valor |
|---|---|
| Aprovação em runtime (`POST` / `PlanoDeVooService.aprovar(id)`) | UUID gerado na efetivação |
| Carga inicial (`CargaInicialPlanos`) | estável: `carga-inicial-aprovacao-{planoId}` |

## Payload (JSON)

Espelha o record `application.port.out.AprovacaoEfetivada`. Datas em ISO-8601 (`LocalDateTime`, sem offset). Enums como nome (`CategoriaAeronave`).

```json
{
  "eventId": "carga-inicial-aprovacao-1",
  "planoId": 1,
  "aprovadoEm": "2026-11-01T00:00:00",
  "contractVersion": "1",
  "criadorId": 1,
  "pilotoId": 1,
  "pilotoNome": "Ana Souza",
  "aeronave": {
    "prefixo": "PR-PAS",
    "categoria": "COMERCIAL_PASSAGEIROS",
    "velocidadeCruzeiroKmh": 800,
    "autonomiaKm": 1200,
    "empresaManutencao": null,
    "companhiaAerea": "Céu Azul",
    "capacidadePassageiros": 120,
    "capacidadeToneladas": null
  },
  "origem": "POA",
  "destino": "CWB",
  "partidaPrevista": "2027-02-20T12:00:00",
  "trechos": [
    {
      "ordem": 1,
      "aeroviaId": "R1",
      "origem": "POA",
      "destino": "FLN",
      "altitudePes": 30000,
      "entradaPrevista": "2027-02-20T12:00:00",
      "chegadaCalculada": "2027-02-20T12:28:00",
      "tipoPassagem": "SOBREVOO",
      "numeroVaga": null,
      "permanenciaMinutos": null
    }
  ],
  "pousos": [],
  "sobrevoos": [{ "aeroporto": "FLN", "ordemTrecho": 1 }],
  "vagas": [],
  "permanencias": []
}
```

Campos aninhados: `AeronaveAprovada`, `TrechoAprovado`, `PousoAprovado`, `SobrevooAprovado`, `VagaAprovada`, `PermanenciaAprovada`.

Publicação recuperável: ver `docs/pt2/recuperacao-publicacao.md`.
