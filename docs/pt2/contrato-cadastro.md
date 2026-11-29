# Contrato HTTP — microsserviço de cadastro (`cadastro-rede`)

Serviço independente de aeroportos, vagas cadastradas e aerovias. Porta direta `8082`. Via Gateway: prefixo `/cadastro` (StripPrefix=1), por exemplo `GET http://localhost:8080/cadastro/api/aeroportos`.

Não há autenticação (mesmo baseline da PT1). Não há PUT/DELETE de aerovias. Identificadores duplicados **não** substituem o registro existente.

Carga inicial (Flyway `V2`): POA, FLN, CWB, GRU e aerovias R1–R8, com os mesmos números da PT1. A seed corre uma vez; `POST` só acrescenta.

## Aeroportos

### `GET /api/aeroportos`

Lista todos.

```json
[
  {
    "codigo": "POA",
    "nome": "Aeroporto Internacional Salgado Filho - Porto Alegre",
    "quantidadeVagas": 41
  }
]
```

### `GET /api/aeroportos/{codigo}`

`200` com o objeto acima. `404` se o código não existir.

### `GET /api/aeroportos/{codigo}/vagas`

Vagas **cadastradas** (existência), não ocupação. Rótulos no padrão PT1 `Aeroporto.rotuloVaga` (`{CODIGO}-{nn}`).

```json
{
  "codigo": "POA",
  "quantidadeVagas": 41,
  "vagas": ["POA-01", "POA-02"]
}
```

`404` se o aeroporto não existir.

### `POST /api/aeroportos`

```json
{
  "codigo": "BSB",
  "nome": "Aeroporto Internacional de Brasília",
  "quantidadeVagas": 30
}
```

- `201` + `Location: /api/aeroportos/BSB` e o corpo cadastrado.
- `409` se o código já existir (o registro original permanece).
- `400` se código, nome ou quantidade forem inválidos (código: 3 ou 4 letras maiúsculas; quantidade ≥ 1).

## Aerovias

### `GET /api/aerovias`

Filtros opcionais `origem` e `destino` (query). Sem filtro: lista completa.

`GET /api/aerovias?origem=POA` → R1 (POA→FLN) e R2 (POA→GRU).

```json
[
  {
    "id": "R1",
    "origem": "POA",
    "destino": "FLN",
    "distanciaKm": 363
  }
]
```

### `GET /api/aerovias/{id}`

`200` com o objeto. `404` se inexistente.

### `POST /api/aerovias`

```json
{
  "id": "R9",
  "origem": "GRU",
  "destino": "BSB",
  "distanciaKm": 870
}
```

- `201` + `Location: /api/aerovias/R9`.
- Origem e destino devem existir no próprio serviço (`404` `RECURSO_NAO_ENCONTRADO` se faltarem).
- `409` se o `id` já existir (não altera distância nem extremos).
- `400` se origem = destino ou distância ≤ 0.

## Erros (RFC 7807)

`Content-Type: application/problem+json`. Propriedade extra `codigo`, no mesmo estilo da gestão.

| HTTP | `codigo` | Quando |
|---|---|---|
| 400 | `DADOS_INVALIDOS` | Validação de campos, JSON inválido |
| 404 | `RECURSO_NAO_ENCONTRADO` | Aeroporto/aerovia inexistente |
| 409 | `RECURSO_DUPLICADO` | Código/id já cadastrado |
| 405 | `METODO_NAO_SUPORTADO` | PUT/DELETE (aerovias imutáveis) |
| 500 | `ERRO_INTERNO` | Falha inesperada |

Exemplo 409:

```json
{
  "type": "about:blank",
  "title": "Recurso já cadastrado",
  "status": 409,
  "detail": "Aeroporto POA já cadastrado",
  "codigo": "RECURSO_DUPLICADO"
}
```
