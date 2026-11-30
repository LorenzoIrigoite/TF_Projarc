# Migração das referências à rede aérea (gestão)

A gestão **não** persiste mais o cadastro mestre de aeroportos e aerovias. A malha vive no microsserviço `cadastro-rede`. Planos, trechos e reservas guardam só identificadores; ocupação continua na gestão.

## Banco (`servicos/gestao`)

| Migração | Efeito |
|---|---|
| `V1__esquema.sql` | Cria `aeroporto` / `aerovia` e FKs a partir de `plano_voo`, `trecho`, `reserva_altitude`, `reserva_vaga`. **Não alterada** (histórico de produção). |
| `V2__rede_frota_inicial.sql` | Ainda insere POA/FLN/CWB/GRU, R1–R8, **pilotos e aeronaves**. Os inserts de malha ficam irrelevantes depois de V4; **pilotos/aeronaves permanecem**. |
| `V3__sequencias_reservas.sql` | Sem mudança. |
| `V4__remover_fk_e_tabelas_rede.sql` | Remove FKs para `aeroporto`/`aerovia` e **dropa** as duas tabelas. Colunas `origem`, `destino`, `aerovia_id`, `codigo_aeroporto` ficam sem FK. |

Em bases novas (H2 de teste), Flyway corre V1→V4: a seed de malha de V2 é descartada por V4.

## Código

Removidos da gestão:

- `RedeAereaController` e DTOs HTTP de cadastro da malha (`POST/GET /api/aeroportos`, `/api/aerovias`)
- JPA: `AeroportoEntity`, `AeroviaEntity`, `AeroportoJpaRepository`, `AeroviaJpaRepository`, `AeroportoPersistenceAdapter`, `AeroviaPersistenceAdapter`

Mantidos:

- Portas `AeroportoRepository` / `AeroviaRepository`
- `RedeAereaService` só como fachada de **consulta** (e inclusão via portas, sem API HTTP)
- `DisponibilidadeController` (ocupação)
- Tabelas `reserva_altitude` / `reserva_vaga`

## Runtime vs testes

| `app.cadastro.http.enabled` | Adaptadores |
|---|---|
| `true` (default em `application.yml`) | HTTP Task 8: `CadastroAeroportoHttpAdapter` / `CadastroAeroviaHttpAdapter` (`http://cadastro-rede`, Eureka) |
| `false` (`application-test.yml`) | `InMemoryAeroportoRepository` / `InMemoryAeroviaRepository` com POA/FLN/CWB/GRU e R1–R8. **Sem HTTP.** |

Os adaptadores em memória (`adapters.out.memory`, com `MalhaInicial`) só são carregados com `app.cadastro.http.enabled=false`, usado pelos testes automatizados. Não são um segundo cadastro mestre: não persistem, não têm API e não estão ativos na execução normal, em que a única origem da malha é o `cadastro-rede`.

## Falhas na consulta

| Situação | Resposta da gestão |
|---|---|
| Aeroporto/aerovia inexistente (`404` do cadastro) | `404 RECURSO_NAO_ENCONTRADO` |
| Cadastro sem instância no Eureka, conexão recusada, timeout (connect 2 s, read 3 s) ou `5xx` | `503 CADASTRO_INDISPONIVEL` |

Como a trajetória (horários, reservas) é recalculada a partir da malha, **consultar, validar e aprovar** planos exige o cadastro no ar; sem ele, essas operações respondem `503` e nada é reservado. Pilotos e aeronaves não dependem do cadastro. A disponibilidade (`/api/disponibilidade`) consulta o cadastro para confirmar a aerovia/aeroporto (e o total de vagas) antes de ler a ocupação local.

## Carga inicial de planos

`CargaInicialPlanos` continua aprovando via `PlanoDeVooService` (portas de aerovia/aeroporto).

- **Testes:** fakes em memória bastam (`app.cadastro.http.enabled=false`).
- **Produção / demo:** o serviço `cadastro-rede` precisa estar no Eureka e responder a `/api/aeroportos` e `/api/aerovias` **antes** da carga; senão a aprovação falha com `CADASTRO_INDISPONIVEL` (503).
