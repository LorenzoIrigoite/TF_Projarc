# Sistema de Gestão de Planos de Voo — Plano de Implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Backend Spring Boot com API REST para criar, validar, aprovar, cancelar e abandonar planos de voo, com reserva atômica de altitudes e vagas em slots de 1 h, persistido em PostgreSQL.

**Architecture:** Hexagonal. O domínio é Java puro (regras, trajetória, validação). A aplicação contém os serviços transacionais e as portas de saída. Os adaptadores são o web (REST + ProblemDetail + OpenAPI) e a persistência (JPA separada, Flyway). Restrições UNIQUE no banco garantem as reservas.

**Tech Stack:** Java 21, Spring Boot 3.5.16, Maven Wrapper, PostgreSQL (Supabase) / H2 (testes), Flyway, springdoc-openapi 2.8.17, JUnit 5, AssertJ, Mockito, PlantUML 1.2026.9.

**Spec:** [docs/superpowers/specs/2026-10-18-planos-de-voo-design.md](../specs/2026-10-18-planos-de-voo-design.md)

> **Nota de formato (prazo de 27 h):** os passos de domínio trazem os casos de teste exatos (entrada → saída esperada) e as assinaturas completas. Os passos de adaptadores especificam campos e rotas exatos, sem reproduzir o boilerplate linha a linha.

## Global Constraints

- Pacote base `br.com.planosdevoo`; código, identificadores e mensagens em português.
- `domain/` não importa nada de `org.springframework`, `jakarta.persistence` nem `com.fasterxml`.
- Distâncias, velocidades e autonomias são `int` (km, km/h). Durações em minutos: `Math.ceilDiv(distanciaKm * 60, velocidadeKmh)`.
- Intervalos semiabertos `[inicio, fim)`. Datas e horas são `LocalDateTime` com fuso único `America/Sao_Paulo`.
- Altitudes de 25.000 a 35.000 em passos de 1.000.
- Autonomia: `distanciaAcumulada * 100 <= autonomiaKm * 85`.
- Credenciais só por variáveis de ambiente `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`; nunca commitadas.
- Data de referência **2026-12-01**.
- Testes de integração: H2 `jdbc:h2:mem:${random.uuid};MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH`, sem `@Transactional` na classe de teste. Cada teste usa uma data própria para não colidir.
- Comando de testes: `./mvnw -q test` (no PowerShell: `.\mvnw.cmd -q test`).
- Commits terminam com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. **Fronteiras de slot:** saída exatamente na hora cheia (17:00) não ocupa o slot das 17h; uma permanência que cruza a meia-noite gera slots no dia seguinte. Testados nas Tasks 2 e 5.
2. **Carga chegando exatamente às 06:00:** é aceito; às 06:01 é rejeitado; partida às 23:30 que entraria em 00:xx é rejeitada (a janela é do mesmo dia). Testado na Task 3.
3. **Conflito interno do próprio plano** (dois trechos com mesma aerovia, altitude e slot, ou duas permanências na mesma vaga e slot): é detectado pela validação, e não estoura como UNIQUE no INSERT. Testado na Task 6.
4. **Modificar ou validar um plano fora de `EM_EDICAO`** (inclusive aprovar duas vezes): responde 409 e não muda nada. Testado nas Tasks 4 e 9.
5. **Requisição malformada** (altitude 25500, `passagem` POUSO sem vaga, data inválida, categoria desconhecida): responde 400 com ProblemDetail, nunca 500. Testado na Task 10.

---

## Mapa de arquivos

```
pom.xml, mvnw, mvnw.cmd, .mvn/, .gitignore, docker-compose.yml, .env.example
src/main/java/br/com/planosdevoo/
  PlanosDeVooApplication.java
  config/  DominioConfig.java (Clock, ValidadorPlano), OpenApiConfig.java
  domain/
    DadosInvalidosException.java, OperacaoNaoPermitidaException.java, Altitude.java
    tempo/       Intervalo.java, Slot.java
    rede/        Aeroporto.java, Aerovia.java
    frota/       Piloto.java, Aeronave.java, AeronaveParticular.java, AeronaveComercialPassageiros.java,
                 AeronaveComercialCarga.java, CategoriaAeronave.java, RestricaoOperacao.java,
                 AltitudesPermitidas.java, AltitudeMinima.java, JanelaHoraria.java
    plano/       PlanoDeVoo.java, Trecho.java, Passagem.java, Sobrevoo.java, Pouso.java, SituacaoPlano.java
    trajetoria/  Trajetoria.java, TrechoCalculado.java
    reserva/     ReservaAltitude.java, ReservaVaga.java, ReservasPlano.java, ConsultaOcupacao.java
    validacao/   RegraValidacao.java, ContextoValidacao.java, ResultadoValidacao.java, Violacao.java,
                 ValidadorPlano.java, regras/*.java (10 regras)
  application/
    RecursoNaoEncontradoException.java, RecursoDuplicadoException.java,
    PlanoReprovadoException.java, ConflitoReservaException.java
    port/out/    AeroportoRepository, AeroviaRepository, PilotoRepository, AeronaveRepository,
                 PlanoDeVooRepository, ReservaRepository
    service/     RedeAereaService, FrotaService, DisponibilidadeService, PlanoDeVooService,
                 comandos (NovoPlano, DadosTrecho), resultados (DisponibilidadeAltitudes, DisponibilidadeVagas)
  adapters/
    in/web/      *Controller.java, dto/*.java, ApiExceptionHandler.java
    out/persistence/ entity/*.java, jpa/*JpaRepository.java, *PersistenceAdapter.java, CargaInicialPlanos.java
src/main/resources/ application.yml, db/migration/V1__esquema.sql, V2__rede_frota_inicial.sql
src/test/... espelhando os pacotes; src/test/resources/application-test.yml
docs/ dominio/, arquitetura/c4/, arquitetura/decisoes.md, demo/demo.http
README.md
```

---

### Task 1: Scaffold do projeto

**Files:** Create `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/wrapper/*`, `.gitignore`, `PlanosDeVooApplication.java`, `application.yml`, `src/test/resources/application-test.yml`, `docker-compose.yml`, `.env.example`, `PlanosDeVooApplicationTests.java`.

**Interfaces:** Produces: o profile `test` com H2 e o Flyway ativo; as propriedades `app.carga-inicial.habilitada` (padrão `true`; `false` em teste) e `app.relogio.instante-fixo` (opcional).

- [ ] **Step 1:** Gerar o wrapper: baixar `https://start.spring.io/starter.zip?type=maven-project&javaVersion=21&groupId=br.com&artifactId=planosdevoo&packageName=br.com.planosdevoo&name=planosdevoo` para o scratchpad, extrair e copiar `mvnw`, `mvnw.cmd` e `.mvn/` para a raiz.
- [ ] **Step 2:** Escrever o `pom.xml` com parent `spring-boot-starter-parent:3.5.16`, `java.version=21` e as dependências: `spring-boot-starter-web`, `-validation`, `-data-jpa`, `flyway-core`, `flyway-database-postgresql`, `postgresql` (runtime), `springdoc-openapi-starter-webmvc-ui:2.8.17`, `h2` (test), `spring-boot-starter-test` (test).
- [ ] **Step 3:** Escrever o `application.yml`:
  - `spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/planosdevoo}`, com `username` e `password` vindos de `DB_USERNAME`/`DB_PASSWORD` (padrões `planosdevoo`);
  - `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`;
  - `spring.mvc.problemdetails.enabled=true`;
  - `app.carga-inicial.habilitada=true`, `app.data-referencia=2026-12-01`;
  - `springdoc.swagger-ui.path=/swagger-ui.html`.

  O `application-test.yml` usa a URL H2 das Global Constraints, `sa`/vazio e `app.carga-inicial.habilitada=false`.
- [ ] **Step 4:** Escrever o `docker-compose.yml` com `postgres:16`, db/usuário/senha `planosdevoo` e porta 5432. Escrever o `.env.example` com `DB_URL=jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require`, `DB_USERNAME=postgres.ntahnvawsxgbyxwcgwaw`, `DB_PASSWORD=`. Escrever o `.gitignore` com `target/`, `.env`, `tools/`, `.idea/`, `*.iml` e `.vscode/`.
- [ ] **Step 5:** Teste `PlanosDeVooApplicationTests` com `@SpringBootTest @ActiveProfiles("test")` e `contextLoads()`. Rodar `./mvnw -q test`. Esperado: PASS (o Flyway sem migrações é aceito).
- [ ] **Step 6:** Commit `chore: scaffold Spring Boot 3.5 com Flyway, H2 de teste e docker-compose`.

### Task 2: Tempo (Intervalo, Slot)

**Files:** `domain/tempo/Intervalo.java`, `domain/tempo/Slot.java`, `domain/DadosInvalidosException.java`, `domain/OperacaoNaoPermitidaException.java`; tests `IntervaloTest`, `SlotTest`.

**Interfaces (Produces):**
```java
public class DadosInvalidosException extends RuntimeException { public DadosInvalidosException(String msg) }
public class OperacaoNaoPermitidaException extends RuntimeException { public OperacaoNaoPermitidaException(String msg) }
public record Intervalo(LocalDateTime inicio, LocalDateTime fim) {
  // construtor exige inicio < fim, senão DadosInvalidosException
  boolean contidoEm(Intervalo outro);       // outro.inicio <= inicio && fim <= outro.fim
  boolean intersecta(Intervalo outro);      // inicio < outro.fim && outro.inicio < fim
}
public record Slot(LocalDateTime inicio) implements Comparable<Slot> {
  // construtor exige minutos/segundos/nanos == 0
  LocalDateTime fim();                       // inicio + 1h
  static List<Slot> cobrindo(Intervalo i);   // de truncatedTo(HOURS) do inicio até o slot que contém fim-1ns
}
```

- [ ] **Step 1: Testes que falham.** `SlotTest`:
  - `[15:52, 17:07)` → slots 15:00, 16:00, 17:00;
  - `[15:50, 16:10)` → 15:00, 16:00;
  - `[15:00, 17:00)` → 15:00, 16:00 (a saída na hora cheia não ocupa o slot das 17h);
  - `[23:30 de 01/12, 00:30 de 02/12)` → 23:00 de 01/12 e 00:00 de 02/12;
  - `new Slot(15:30)` → `DadosInvalidosException`.

  `IntervaloTest`:
  - `inicio == fim` → exceção;
  - `[01:00, 06:00)` contido em `[00:00, 06:00)` → true;
  - `[05:30, 06:01)` → false;
  - intersecta: `[10, 11)` com `[11, 12)` → false.
- [ ] **Step 2:** Rodar `./mvnw -q test -Dtest='SlotTest,IntervaloTest'`. Esperado: falha de compilação.
- [ ] **Step 3:** Implementar. `cobrindo`: `var s = i.inicio().truncatedTo(HOURS); while (s.isBefore(i.fim())) { add(new Slot(s)); s = s.plusHours(1); }`.
- [ ] **Step 4:** Rodar os testes. Esperado: PASS.
- [ ] **Step 5:** Commit `feat(domain): intervalos semiabertos e slots de uma hora`.

### Task 3: Rede, altitude e frota com restrições de operação

**Files:** `domain/Altitude.java`, `domain/rede/{Aeroporto,Aerovia}.java`, `domain/frota/*`; tests `AltitudeTest`, `AeroviaTest`, `AeroportoTest`, `RestricoesOperacaoTest`, `AeronaveTest`.

**Interfaces (Produces):**
```java
public record Altitude(int pes) implements Comparable<Altitude> {
  static final int MINIMA = 25000, MAXIMA = 35000, PASSO = 1000;
  static List<Altitude> todas();            // 25000..35000 (11 itens)
}
public record Aeroporto(String codigo, String nome, int quantidadeVagas) {
  // codigo: ^[A-Z]{3,4}$; nome não vazio; quantidadeVagas >= 1
  boolean possuiVaga(int numero);           // 1 <= numero <= quantidadeVagas
  String rotuloVaga(int numero);            // "POA-07" (String.format("%s-%02d"))
}
public record Aerovia(String id, String origem, String destino, int distanciaKm) {
  // id não vazio; origem != destino; distanciaKm > 0
  int duracaoMinutos(int velocidadeKmh);    // Math.ceilDiv(distanciaKm*60, velocidadeKmh)
}
public record Piloto(Long id, String nome) {}       // id nulo antes de persistir
public enum CategoriaAeronave { PARTICULAR, COMERCIAL_PASSAGEIROS, COMERCIAL_CARGA }
public interface RestricaoOperacao { Optional<String> verificar(Altitude altitude, Intervalo usoAerovia); }
public record AltitudesPermitidas(Set<Altitude> permitidas) implements RestricaoOperacao {}
public record AltitudeMinima(Altitude minima) implements RestricaoOperacao {}
public record JanelaHoraria(LocalTime inicio, LocalTime fim) implements RestricaoOperacao {}
  // a janela é [data(uso.inicio) + inicio, data(uso.inicio) + fim); viola se !uso.contidoEm(janela)
public abstract class Aeronave {
  protected Aeronave(String prefixo, int velocidadeCruzeiroKmh, int autonomiaKm) // prefixo ^[A-Z]{2}-[A-Z]{3}$; >0
  String prefixo(); int velocidadeCruzeiroKmh(); int autonomiaKm();
  abstract CategoriaAeronave categoria();
  abstract List<RestricaoOperacao> restricoes();
  List<String> verificarOperacao(Altitude a, Intervalo uso);   // junta as violações de todas as restrições
  int alcanceSeguroKm();                                       // autonomiaKm * 85 / 100 (informativo)
  boolean dentroDaAutonomia(int distanciaKm);                  // distanciaKm*100 <= autonomiaKm*85
}
AeronaveParticular(prefixo, vel, aut, String empresaManutencao)
AeronaveComercialPassageiros(prefixo, vel, aut, String companhiaAerea, int capacidadePassageiros)
AeronaveComercialCarga(prefixo, vel, aut, String companhiaAerea, int capacidadeToneladas)
```
Todas as violações de invariantes lançam `DadosInvalidosException` com uma mensagem clara.

- [ ] **Step 1: Testes que falham.**
  - **Altitude:** 25000 e 35000 ok; 24000, 36000 e 25500 → exceção; `todas().size() == 11`.
  - **Aerovia:** R1 (363 km) a 500 km/h → 44 min; a 850 → 26; R6 (360) a 600 → 36 (divisão exata); `origem == destino` → exceção.
  - **Aeroporto:** `rotuloVaga(7)` → `"POA-07"`; `possuiVaga(0)` → false, `possuiVaga(41)` → true, `possuiVaga(42)` → false.
  - **Particular:** 26000 → sem violação; 28000 → uma violação.
  - **Passageiros:** 27000 → violação; 28000 → ok.
  - **Carga:**
    - `[02:00, 03:10)` → ok;
    - `[05:00, 06:00)` → ok;
    - `[05:00, 06:01)` → violação;
    - `[23:30, 00:20 do dia seguinte)` → violação.
  - **Autonomia** com `aut = 400`: `dentroDaAutonomia(340)` → true; `dentroDaAutonomia(341)` → false.
- [ ] **Step 2:** Rodar os testes. Esperado: falha de compilação.
- [ ] **Step 3:** Implementar. Restrições de cada categoria:
  - particular → `List.of(new AltitudesPermitidas(Set.of(25000, 26000, 27000)))`;
  - passageiros → `List.of(new AltitudeMinima(new Altitude(28000)))`;
  - carga → `List.of(new JanelaHoraria(LocalTime.MIDNIGHT, LocalTime.of(6, 0)))`.

  Mensagens no formato `"Aeronave particular opera somente em 25000, 26000 e 27000 pés"`.
- [ ] **Step 4:** Rodar os testes. Esperado: PASS.
- [ ] **Step 5:** Commit `feat(domain): rede aérea, altitude e categorias de aeronave com restrições plugáveis`.

### Task 4: Agregado PlanoDeVoo

**Files:** `domain/plano/*`; test `PlanoDeVooTest`.

**Interfaces (Produces):**
```java
public sealed interface Passagem permits Sobrevoo, Pouso {}
public record Sobrevoo() implements Passagem {}
public record Pouso(int numeroVaga, int permanenciaMinutos) implements Passagem {}  // vaga >= 1, permanencia >= 1
public record Trecho(String aeroviaId, Altitude altitude, LocalDateTime entradaPrevista, Passagem passagem) {} // não nulos
public enum SituacaoPlano { EM_EDICAO, APROVADO, CANCELADO, ABANDONADO }
public class PlanoDeVoo {
  static PlanoDeVoo novo(long pilotoId, String prefixoAeronave, String origem, String destino, LocalDateTime partida);
  static PlanoDeVoo reconstituir(Long id, long pilotoId, String prefixo, String origem, String destino,
                                 LocalDateTime partida, SituacaoPlano situacao, List<Trecho> trechos);
  Long id(); long pilotoId(); String prefixoAeronave(); String origem(); String destino();
  LocalDateTime partidaPrevista(); SituacaoPlano situacao(); List<Trecho> trechos(); // cópia imutável
  void alterarDados(long pilotoId, String prefixo, String origem, String destino, LocalDateTime partida);
  void definirPercurso(List<Trecho> trechos);
  void adicionarTrecho(Trecho t);
  void substituirTrecho(int ordem, Trecho t);   // ordem começa em 1; inválida → DadosInvalidosException
  void removerTrecho(int ordem);
  void exigirEmEdicao();                        // OperacaoNaoPermitidaException se != EM_EDICAO
  void aprovar();                               // EM_EDICAO → APROVADO
  void abandonar();                             // EM_EDICAO → ABANDONADO
  void cancelar(LocalDateTime agora);           // APROVADO e partida > agora → CANCELADO; senão 409
}
```
Todas as modificações chamam `exigirEmEdicao()` primeiro.

- [ ] **Step 1: Testes que falham.**
  - `novo` nasce `EM_EDICAO` com 0 trechos.
  - `adicionarTrecho` duas vezes, depois `removerTrecho(1)`: sobra o antigo trecho 2.
  - `substituirTrecho(3)` com 2 trechos → `DadosInvalidosException`.
  - `aprovar` → `APROVADO`; depois `adicionarTrecho` → `OperacaoNaoPermitidaException`, e `aprovar` de novo → `OperacaoNaoPermitidaException`.
  - `abandonar` de `APROVADO` → exceção; `abandonar` de `EM_EDICAO` → `ABANDONADO`; depois `alterarDados` → exceção.
  - Cancelamento com partida 2026-12-01T08:00:
    - `cancelar(2026-11-30T23:00)` → `CANCELADO`;
    - `cancelar(2026-12-01T08:00)` → exceção (já ocorreu);
    - `cancelar` de `EM_EDICAO` → exceção.
  - `trechos()` devolvida não é modificável.
- [ ] **Step 2:** Rodar os testes. Esperado: falha.
- [ ] **Step 3:** Implementar. A lista de trechos é um `ArrayList` interno e `trechos()` devolve `List.copyOf`.
- [ ] **Step 4:** Rodar os testes. Esperado: PASS.
- [ ] **Step 5:** Commit `feat(domain): agregado PlanoDeVoo com ciclo de vida`.

### Task 5: Trajetória e reservas necessárias

**Files:** `domain/trajetoria/{Trajetoria,TrechoCalculado}.java`, `domain/reserva/{ReservaAltitude,ReservaVaga,ReservasPlano,ConsultaOcupacao}.java`; test `TrajetoriaTest`.

**Interfaces (Produces):**
```java
public record TrechoCalculado(int ordem, Trecho trecho, Aerovia aerovia, int duracaoMinutos,
    LocalDateTime entradaEsperada, LocalDateTime chegadaCalculada,
    Intervalo usoAerovia,                 // [trecho.entradaPrevista, entradaPrevista + duracao)
    Optional<Intervalo> permanencia) {    // pouso: [chegada, chegada + permanenciaMinutos)
  LocalDateTime saida();                  // fim da permanência, ou chegada se sobrevoo
  boolean pouso();
}
public final class Trajetoria {
  static Trajetoria calcular(PlanoDeVoo plano, Aeronave aeronave, Map<String, Aerovia> aerovias);
  // entradaEsperada: 1º = partida; demais = saida() do anterior.
  // chegadaCalculada usa a entradaPrevista informada (a divergência é detectada por HorariosConsistentes)
  List<TrechoCalculado> trechos();
  ReservasPlano reservasNecessarias(long planoId);
}
public record ReservaAltitude(long planoId, String aeroviaId, Altitude altitude, Slot slot) {}
public record ReservaVaga(long planoId, String codigoAeroporto, int numeroVaga, Slot slot) {}
public record ReservasPlano(List<ReservaAltitude> altitudes, List<ReservaVaga> vagas) {}
public interface ConsultaOcupacao {
  boolean altitudeOcupada(String aeroviaId, Altitude altitude, Slot slot);
  boolean vagaOcupada(String codigoAeroporto, int numeroVaga, Slot slot);
}
```

- [ ] **Step 1: Testes que falham** (usar PR-PAS: 800 km/h, autonomia 1200).
  - **POA→FLN→CWB.** Trecho 1: R1 a 30000, entrada 12:00, sobrevoo. Trecho 2: R4 a 30000, entrada 12:28, pouso na vaga 2 com 60 min.
    - Trecho 1: duração 28, chegada 12:28.
    - Trecho 2: entradaEsperada 12:28, chegada 12:47, permanência `[12:47, 13:47)`.
    - Reservas: R1/30000 @12:00; R4/30000 @12:00; CWB vaga 2 @12:00 e @13:00.
  - **Permanência que cruza a meia-noite.** FLN→POA, R8 a 29000 com PR-PAX (850 km/h), entrada 18:30, pouso na vaga 2 com 600 min.
    - Chegada 18:56, saída 04:56 do dia 02/12.
    - Reservas de vaga: 11 slots, de 18:00 do dia 01/12 a 04:00 do dia 02/12.
- [ ] **Step 2:** Rodar os testes. Esperado: falha.
- [ ] **Step 3:** Implementar.
- [ ] **Step 4:** Rodar os testes. Esperado: PASS.
- [ ] **Step 5:** Commit `feat(domain): cálculo de trajetória e reservas necessárias`.

### Task 6: Validação (regras acumulativas)

**Files:** `domain/validacao/*`, `domain/validacao/regras/*`; test `ValidadorPlanoTest` (com um `ConsultaOcupacao` falso em memória).

**Interfaces (Produces):**
```java
public record Violacao(String codigo, String mensagem, Integer trecho) {}   // trecho nulo = plano todo
public final class ResultadoValidacao { void adicionar(String codigo, String msg, Integer trecho);
  boolean valido(); List<Violacao> violacoes(); }
public record ContextoValidacao(PlanoDeVoo plano, Aeronave aeronave, Map<String, Aerovia> aerovias,
    Map<String, Aeroporto> aeroportos, Trajetoria trajetoria, ConsultaOcupacao ocupacao) {}
public interface RegraValidacao { void verificar(ContextoValidacao ctx, ResultadoValidacao r); }
public final class ValidadorPlano {
  ValidadorPlano(List<RegraValidacao> regras);
  ResultadoValidacao validar(ContextoValidacao ctx);
  // se não houver trechos: só PERCURSO_VAZIO é reportado (as demais regras ficam puladas)
}
```

As regras ficam em `regras/` e os códigos são os da spec 4.7:
- `PercursoNaoVazio`;
- `ContinuidadePercurso` (`ORIGEM_INCOMPATIVEL`, `DESTINO_INCOMPATIVEL`, `PERCURSO_DESCONTINUO`);
- `HorariosConsistentes` (`HORARIO_INCOMPATIVEL`, com a mensagem `"Entrada prevista 12:30 no trecho 2 difere da esperada 12:28"`);
- `PousoFinalObrigatorio`;
- `VagaExistente`;
- `MesmoDia`;
- `RestricoesAeronave`;
- `Autonomia`;
- `DisponibilidadeAltitude`;
- `DisponibilidadeVaga`.

As duas regras de disponibilidade usam um `Set` para detectar conflitos internos antes de consultar `ConsultaOcupacao`. `ValidadorPlano.padrao()` é a fábrica estática com as 10 regras, nessa ordem.

- [ ] **Step 1: Testes que falham.** Usar o plano válido POA→FLN→CWB da Task 5 como base; cada teste altera uma coisa só.
  - Plano válido → `valido()`.
  - Sem trechos → só `PERCURSO_VAZIO`.
  - Primeira aerovia R2 (POA→GRU) com destino CWB → `DESTINO_INCOMPATIVEL` (e `PERCURSO_DESCONTINUO` se for o caso).
  - Trecho 2 com entrada 12:30 → `HORARIO_INCOMPATIVEL` no trecho 2.
  - Primeira entrada 12:05 → `HORARIO_INCOMPATIVEL` no trecho 1.
  - Último trecho em sobrevoo → `POUSO_FINAL_OBRIGATORIO`.
  - Vaga 27 em CWB (26 vagas) → `VAGA_INEXISTENTE`.
  - Partida 23:40, R2 com PR-PAS (65 min) → `DATA_DIFERENTE`.
  - Particular a 30000 → `RESTRICAO_AERONAVE`.
  - PT-CUR (autonomia 400) em R1 (363 > 340) → `AUTONOMIA_EXCEDIDA`.
  - PT-CUR em POA→FLN com pouso e depois FLN→CWB → válido (o pouso zera a contagem).
  - Ocupação falsa com R1/30000 @12:00 → `ALTITUDE_INDISPONIVEL`.
  - Ocupação falsa com CWB vaga 2 @13:00 → `VAGA_INDISPONIVEL`.
  - Conflito interno: POA→FLN (R1, pouso na vaga 1 com 5 min), FLN→POA (R8), POA→FLN (R1 na mesma altitude e no mesmo slot) → `ALTITUDE_INDISPONIVEL`.
  - Várias falhas juntas → todas as violações listadas.
- [ ] **Step 2:** Rodar os testes. Esperado: falha.
- [ ] **Step 3:** Implementar cada regra (uma classe pequena cada).
- [ ] **Step 4:** Rodar os testes. Esperado: PASS.
- [ ] **Step 5:** Commit `feat(domain): validação de planos por regras acumulativas`.

### Task 7: Persistência (Flyway, JPA, adaptadores)

**Files:** `db/migration/V1__esquema.sql`, `V2__rede_frota_inicial.sql`, `adapters/out/persistence/**`, `application/port/out/*`; test `PersistenceAdapterIT` (`@SpringBootTest @ActiveProfiles("test")`).

**Interfaces (Produces, `application.port.out`):**
```java
interface AeroportoRepository { List<Aeroporto> listar(); Optional<Aeroporto> buscar(String codigo);
  boolean existe(String codigo); Aeroporto salvar(Aeroporto a); }
interface AeroviaRepository { List<Aerovia> listar(); Optional<Aerovia> buscar(String id);
  boolean existe(String id); Aerovia salvar(Aerovia a); Map<String, Aerovia> buscarTodas(Collection<String> ids); }
interface PilotoRepository { List<Piloto> listar(); Optional<Piloto> buscar(long id); Piloto salvar(Piloto p); }
interface AeronaveRepository { List<Aeronave> listar(); Optional<Aeronave> buscar(String prefixo);
  boolean existe(String prefixo); Aeronave salvar(Aeronave a); }
interface PlanoDeVooRepository { PlanoDeVoo salvar(PlanoDeVoo p); Optional<PlanoDeVoo> buscar(long id);
  Optional<PlanoDeVoo> buscarParaAtualizacao(long id);   // PESSIMISTIC_WRITE
  List<PlanoDeVoo> listar(Optional<SituacaoPlano> situacao); boolean existeAlgum(); }
interface ReservaRepository extends ConsultaOcupacao {
  void salvar(ReservasPlano r);                 // saveAllAndFlush; DataIntegrityViolationException → ConflitoReservaException
  void removerDoPlano(long planoId);
  ReservasPlano doPlano(long planoId);
  List<ReservaAltitude> altitudesOcupadas(String aeroviaId, LocalDateTime de, LocalDateTime ate);  // slot_inicio em [de, ate)
  List<ReservaVaga> vagasOcupadas(String codigoAeroporto, LocalDateTime de, LocalDateTime ate);
}
```
As exceções de aplicação desta task são `RecursoNaoEncontradoException(String)`, `RecursoDuplicadoException(String)`, `ConflitoReservaException(String)` e `PlanoReprovadoException(ResultadoValidacao)`, todas `RuntimeException`.

**V1 (SQL compatível com PostgreSQL e com H2 em modo PG):**
```sql
create table aeroporto (codigo varchar(4) primary key, nome varchar(200) not null, quantidade_vagas int not null check (quantidade_vagas > 0));
create table aerovia (id varchar(20) primary key, origem varchar(4) not null references aeroporto, destino varchar(4) not null references aeroporto,
  distancia_km int not null check (distancia_km > 0), check (origem <> destino));
create table piloto (id bigint generated by default as identity primary key, nome varchar(200) not null);
create table aeronave (prefixo varchar(10) primary key, categoria varchar(40) not null, velocidade_cruzeiro_kmh int not null,
  autonomia_km int not null, empresa_manutencao varchar(200), companhia_aerea varchar(200),
  capacidade_passageiros int, capacidade_toneladas int);
create table plano_voo (id bigint generated by default as identity primary key, piloto_id bigint not null references piloto,
  prefixo_aeronave varchar(10) not null references aeronave, origem varchar(4) not null references aeroporto,
  destino varchar(4) not null references aeroporto, partida_prevista timestamp not null, situacao varchar(20) not null);
create index ix_plano_situacao on plano_voo(situacao);
create table trecho (plano_id bigint not null references plano_voo, ordem int not null, aerovia_id varchar(20) not null references aerovia,
  altitude int not null, entrada_prevista timestamp not null, tipo_passagem varchar(10) not null, numero_vaga int,
  permanencia_minutos int, primary key (plano_id, ordem));
create table reserva_altitude (id bigint generated by default as identity primary key, plano_id bigint not null references plano_voo,
  aerovia_id varchar(20) not null references aerovia, altitude int not null, slot_inicio timestamp not null,
  constraint ux_reserva_altitude unique (aerovia_id, altitude, slot_inicio));
create table reserva_vaga (id bigint generated by default as identity primary key, plano_id bigint not null references plano_voo,
  codigo_aeroporto varchar(4) not null references aeroporto, numero_vaga int not null, slot_inicio timestamp not null,
  constraint ux_reserva_vaga unique (codigo_aeroporto, numero_vaga, slot_inicio));
create index ix_reserva_altitude_plano on reserva_altitude(plano_id);
create index ix_reserva_vaga_plano on reserva_vaga(plano_id);
```

**V2:**
- Os 4 aeroportos e as 8 aerovias do enunciado.
- Pilotos (ids explícitos 1–4): Ana Souza, Bruno Lima, Carla Mendes, Diego Rocha. Depois, `alter table piloto alter column id restart with 100`.
- Aeronaves:

  | Prefixo | Categoria | km/h | Autonomia (km) | Dados |
  |---|---|---|---|---|
  | `PT-PAR` | PARTICULAR | 500 | 1500 | AeroManutenção Sul |
  | `PT-CUR` | PARTICULAR | 400 | 400 | Oficina Curta |
  | `PR-PAX` | COMERCIAL_PASSAGEIROS | 850 | 3000 | Voa Sul, 180 passageiros |
  | `PR-PAS` | COMERCIAL_PASSAGEIROS | 800 | 1200 | Céu Azul, 120 passageiros |
  | `PR-CRG` | COMERCIAL_CARGA | 750 | 2500 | TransCarga, 20 t |
  | `PR-CAR` | COMERCIAL_CARGA | 600 | 1800 | Rota Cargas, 12 t |

**JPA:**
- Entidades `AeroportoEntity`, `AeroviaEntity`, `PilotoEntity` e `AeronaveEntity` (tabela única com `categoria` como `String`; o mapper faz `switch` por `CategoriaAeronave`).
- `PlanoVooEntity` com `@ElementCollection @CollectionTable(name="trecho", joinColumns=@JoinColumn(name="plano_id")) @OrderColumn(name="ordem", base=0)` de `TrechoEmbeddable`. O domínio usa ordem 1..n e a coluna guarda 0..n-1; isso fica documentado no mapper.
- `ReservaAltitudeEntity` e `ReservaVagaEntity`.
- Cada `XxxJpaRepository extends JpaRepository`. `PlanoVooJpaRepository` tem `@Lock(PESSIMISTIC_WRITE) @Query("select p from PlanoVooEntity p where p.id = :id") Optional<PlanoVooEntity> buscarComLock(long id)`.
- Os adapters `@Component` implementam as portas.

- [ ] **Step 1: Testes que falham** (`PersistenceAdapterIT`).
  - Flyway carrega 4 aeroportos, 8 aerovias e 6 aeronaves, e cada aeronave volta com a subclasse certa.
  - Um plano com 2 trechos (sobrevoo e pouso) faz o ciclo salvar/buscar com tudo igual. Remover um trecho e salvar → 1 trecho.
  - `salvar` de reservas duplicadas do mesmo slot → `ConflitoReservaException`.
  - `altitudesOcupadas` com faixa `[de, ate)` exclui `ate`.
  - `removerDoPlano` apaga só as reservas daquele plano.
- [ ] **Step 2:** Rodar `./mvnw -q test -Dtest=PersistenceAdapterIT`. Esperado: falha.
- [ ] **Step 3:** Implementar as migrações, as entidades, os repositórios e os adapters.
- [ ] **Step 4:** Rodar todos os testes. Esperado: PASS (o `ddl-auto=validate` confirma que o mapeamento bate com o esquema).
- [ ] **Step 5:** Commit `feat(persistence): esquema Flyway, rede/frota inicial e adaptadores JPA`.

### Task 8: Serviços de rede, frota e disponibilidade

**Files:** `application/service/{RedeAereaService,FrotaService,DisponibilidadeService}.java` e os resultados; `config/DominioConfig.java`; test `ServicosCadastroIT`.

**Interfaces (Produces):**
```java
RedeAereaService: List<Aeroporto> listarAeroportos(); Aeroporto buscarAeroporto(String codigo);
  Aeroporto cadastrarAeroporto(Aeroporto a);        // duplicado → RecursoDuplicadoException
  List<Aerovia> listarAerovias(String origem, String destino);  // filtros opcionais (nulos)
  Aerovia buscarAerovia(String id);
  Aerovia cadastrarAerovia(Aerovia a);              // id duplicado → 409; aeroporto inexistente → 404
FrotaService: listarPilotos(), buscarPiloto(long), cadastrarPiloto(String nome),
  listarAeronaves(), buscarAeronave(String), cadastrarAeronave(Aeronave)  // prefixo duplicado → 409
record OcupacaoAltitude(Altitude altitude, List<Slot> slots, List<Long> planos) {}
record DisponibilidadeAltitudes(String aeroviaId, Intervalo periodo, List<Slot> slots,
    List<Altitude> altitudesLivres, List<OcupacaoAltitude> ocupadas) {}
record OcupacaoVaga(int numeroVaga, String rotulo, List<Slot> slots, List<Long> planos) {}
record DisponibilidadeVagas(String codigoAeroporto, Intervalo periodo, List<Slot> slots, int totalVagas,
    List<Integer> vagasLivres, List<OcupacaoVaga> ocupadas) {}
DisponibilidadeService: DisponibilidadeAltitudes altitudes(String aeroviaId, LocalDateTime inicio, LocalDateTime fim);
  DisponibilidadeVagas vagas(String codigoAeroporto, LocalDateTime inicio, LocalDateTime fim);
```
`DominioConfig` define o `@Bean Clock`: `Clock.fixed(...)` se `app.relogio.instante-fixo` estiver definido; senão, `Clock.system(ZoneId.of("America/Sao_Paulo"))`. Também define o `@Bean ValidadorPlano` com `ValidadorPlano.padrao()`.

- [ ] **Step 1: Testes que falham.**
  - Cadastrar aeroporto `BSB` e aerovia `R9 GRU→BSB 870` → aparecem nas listagens.
  - `R9` de novo → `RecursoDuplicadoException`.
  - Aerovia com aeroporto `XXX` → `RecursoNaoEncontradoException`.
  - Cadastrar aeronave duplicada → 409.
  - Disponibilidade: inserir uma reserva R1/30000 @2027-01-05T10:00 e consultar `[10:30, 11:30)` → 30000 fora de `altitudesLivres` e 10 livres. Para vagas, o mesmo raciocínio com POA vaga 3.
- [ ] **Step 2:** Rodar os testes. Esperado: falha.
- [ ] **Step 3:** Implementar.
- [ ] **Step 4:** Rodar os testes. Esperado: PASS.
- [ ] **Step 5:** Commit `feat(application): serviços de rede, frota e disponibilidade`.

### Task 9: PlanoDeVooService (ciclo completo e atomicidade)

**Files:** `application/service/{PlanoDeVooService,NovoPlano,DadosTrecho,PlanoDetalhado,ResultadoValidacaoPlano}.java`; test `PlanoDeVooServiceIT`.

**Interfaces (Produces):**
```java
record NovoPlano(long pilotoId, String prefixoAeronave, String origem, String destino, LocalDateTime partida) {}
record DadosTrecho(String aeroviaId, int altitude, LocalDateTime entrada, boolean pouso,
                   Integer numeroVaga, Integer permanenciaMinutos) { Trecho paraTrecho(); }  // pouso sem vaga/permanência → DadosInvalidosException
record PlanoDetalhado(PlanoDeVoo plano, Trajetoria trajetoria) {}
record ResultadoValidacaoPlano(PlanoDetalhado detalhe, ResultadoValidacao resultado) {}
@Service class PlanoDeVooService {
  PlanoDetalhado criar(NovoPlano n);                         // valida piloto/aeronave/aeroportos (404)
  PlanoDetalhado buscar(long id);
  List<PlanoDetalhado> listar(Optional<SituacaoPlano> s);
  PlanoDetalhado alterarDados(long id, NovoPlano n);
  PlanoDetalhado definirPercurso(long id, List<DadosTrecho> t);  // aerovia inexistente → 404
  PlanoDetalhado adicionarTrecho(long id, DadosTrecho t);
  PlanoDetalhado substituirTrecho(long id, int ordem, DadosTrecho t);
  PlanoDetalhado removerTrecho(long id, int ordem);
  ResultadoValidacaoPlano validar(long id);                  // readOnly; exige EM_EDICAO (409)
  PlanoDetalhado aprovar(long id);   // @Transactional: lock, validar, salvar reservas, aprovar, salvar
                                     // reprovado → PlanoReprovadoException (422)
  PlanoDetalhado cancelar(long id);  // @Transactional: lock, cancelar(LocalDateTime.now(clock)), removerDoPlano, salvar
  PlanoDetalhado abandonar(long id);
  ReservasPlano reservas(long id);
}
```
Os métodos de escrita são `@Transactional`, carregam o plano com `buscarParaAtualizacao` e montam o `ContextoValidacao` com `aeroviaRepo.buscarTodas(ids dos trechos)` e `aeroportoRepo.listar()` convertido em mapa.

- [ ] **Step 1: Testes que falham** (`app.relogio.instante-fixo=2026-11-01T00:00:00`, datas distintas por teste).
  - **Ciclo feliz:** criar → definir percurso → validar (válido) → `reservas(id)` vazia → aprovar → `APROVADO` com as reservas esperadas.
  - **Aprovação reprovada:** autonomia insuficiente → `PlanoReprovadoException`; o plano continua `EM_EDICAO` e sem reservas.
  - **Disponibilidade atual:** dois planos com o mesmo recurso, ambos válidos enquanto em edição. Aprovar o A; o B passa a reprovar com `ALTITUDE_INDISPONIVEL`.
  - **Rollback total:** com `@MockitoSpyBean ReservaRepository`, fazer `altitudeOcupada` e `vagaOcupada` devolverem false e pré-inserir uma reserva de *vaga* conflitante de outro plano. O plano tem reservas de altitude válidas e uma vaga conflitante. Aprovar → `ConflitoReservaException`; depois, `reservas(id)` vazia (nenhuma altitude ficou) e a situação continua `EM_EDICAO`.
  - **Cancelamento:** cancelar um plano futuro aprovado → `CANCELADO` e as reservas somem; a disponibilidade volta a mostrar o recurso livre.
  - **Cancelamento passado:** um plano aprovado com partida 2026-10-10 → `cancelar` dá `OperacaoNaoPermitidaException`, e as reservas continuam.
  - **Abandono:** abandonar → `ABANDONADO`; depois `adicionarTrecho` e `validar` dão `OperacaoNaoPermitidaException`. `listar(ABANDONADO)` o contém.
- [ ] **Step 2:** Rodar os testes. Esperado: falha.
- [ ] **Step 3:** Implementar.
- [ ] **Step 4:** Rodar os testes. Esperado: PASS.
- [ ] **Step 5:** Commit `feat(application): ciclo de vida do plano com aprovação e cancelamento atômicos`.

### Task 10: API REST, erros e OpenAPI

**Files:** `adapters/in/web/{AeroportoController,AeroviaController,PilotoController,AeronaveController,PlanoDeVooController,DisponibilidadeController,ApiExceptionHandler}.java`, `adapters/in/web/dto/*`, `config/OpenApiConfig.java`; test `ApiIT` (`@SpringBootTest @AutoConfigureMockMvc`).

**Contrato:**
- Rotas exatamente como na tabela da spec 6, com prefixo `/api`.
- `TrechoRequest { aeroviaId, altitude, entrada, passagem: "SOBREVOO"|"POUSO", vaga?, permanenciaMinutos? }`, com `@NotNull` e `@NotBlank`.
- `PlanoRequest { pilotoId, aeronave, origem, destino, partida }`.
- `AeronaveRequest` é uma sealed interface com `@JsonTypeInfo(use = NAME, property = "categoria")` e os subtipos `PARTICULAR`, `COMERCIAL_PASSAGEIROS` e `COMERCIAL_CARGA`.
- `PlanoResponse { id, pilotoId, aeronave, origem, destino, partida, chegadaPrevista (chegada do último trecho, ou null), situacao, trechos: [ { ordem, aeroviaId, origem, destino, distanciaKm, altitude, entrada, entradaEsperada, duracaoMinutos, chegada, passagem, vaga (rótulo "CWB-02"), numeroVaga, permanenciaMinutos, saida } ] }`.
- `ValidacaoResponse { planoId, valido, violacoes: [ { codigo, mensagem, trecho } ], plano: PlanoResponse }`.
- `ReservasResponse { altitudes: [ { aeroviaId, altitude, slotInicio, slotFim } ], vagas: [ { aeroporto, vaga, slotInicio, slotFim } ] }`.
- O `POST` de criação devolve 201 com `Location`.

**`ApiExceptionHandler extends ResponseEntityExceptionHandler`:** cada exceção vira um ProblemDetail com `title`, `detail` e a propriedade `codigo`.

| Exceção | Status | `codigo` |
|---|---|---|
| `RecursoNaoEncontradoException` | 404 | `RECURSO_NAO_ENCONTRADO` |
| `RecursoDuplicadoException` | 409 | `RECURSO_DUPLICADO` |
| `OperacaoNaoPermitidaException` | 409 | `OPERACAO_NAO_PERMITIDA` |
| `ConflitoReservaException` | 409 | `CONFLITO_RESERVA` |
| `PlanoReprovadoException` | 422 | `PLANO_REPROVADO` (com a propriedade `violacoes`) |
| `DadosInvalidosException` | 400 | `DADOS_INVALIDOS` |
| Bean Validation / `HttpMessageNotReadable` | 400 | — (sobrescrever `handleMethodArgumentNotValid` para listar `erros` por campo) |

**`OpenApiConfig`:** título "API de Planos de Voo" e uma descrição que menciona a data de referência 2026-12-01. Anotar os controllers com `@Tag` e `@Operation(summary = ...)`.

- [ ] **Step 1: Testes que falham (MockMvc).**
  - `GET /api/aeroportos` → 200 com 4 itens.
  - `POST /api/aerovias` com `R1` → 409 e `codigo=RECURSO_DUPLICADO`.
  - Fluxo `POST /api/planos` → 201; `PUT .../trechos` → 200; `POST .../validacao` → 200 com `valido=true`; `POST .../aprovacao` → 200 com `situacao=APROVADO`; `PUT .../trechos` → 409.
  - Aprovação reprovada → 422 com `violacoes[0].codigo`.
  - Requisições malformadas → 400:
    - altitude 25500;
    - `"passagem":"POUSO"` sem `vaga`;
    - `"partida":"amanhã"`;
    - `"categoria":"BALAO"`.
  - `GET /api/planos/999999` → 404.
  - `GET /api/disponibilidade/aerovias/R1/altitudes?inicio=2026-12-01T10:00&fim=2026-12-01T12:00` → 200.
  - `GET /v3/api-docs` → 200.
- [ ] **Step 2:** Rodar os testes. Esperado: falha.
- [ ] **Step 3:** Implementar.
- [ ] **Step 4:** Rodar todos os testes. Esperado: PASS.
- [ ] **Step 5:** Commit `feat(api): endpoints REST, ProblemDetail e OpenAPI`.

### Task 11: Carga inicial de planos (data de referência)

**Files:** `adapters/out/persistence/CargaInicialPlanos.java` (`ApplicationRunner`, `@ConditionalOnProperty(app.carga-inicial.habilitada)`); test `CargaInicialPlanosIT` (com `app.carga-inicial.habilitada=true`).

Ele só roda se `!planoRepo.existeAlgum()` e usa exclusivamente o `PlanoDeVooService`.

**Planos de 2026-12-01** (todos aprovados):

| # | Aeronave | Piloto | Percurso | Ocupa |
|---|---|---|---|---|
| P1 | PR-PAX | 1 | POA→GRU: R2 a 30000, 08:00, pouso GRU v1 60 min | R2/30000 08h, 09h; GRU v1 09h, 10h |
| P2 | PR-PAS | 2 | GRU→CWB→FLN: R7 a 32000, 10:00, sobrevoo; R5 a 32000, 10:27, pouso FLN v1 45 min | R7/32000 10h; R5/32000 10h; FLN v1 10h, 11h |
| P3 | PT-PAR | 3 | POA→FLN→CWB: R1 a 26000, 14:00, pouso FLN v2 30 min; R4 a 26000, 15:14, pouso CWB v1 120 min | R1/26000 14h; FLN v2 14h, 15h; R4/26000 15h; CWB v1 15h–17h |
| P4 | PR-CRG | 4 | GRU→POA: R3 a 25000, 02:00, pouso POA v1 240 min | R3/25000 02h, 03h; POA v1 03h–07h |
| P5 | PR-CAR | 1 | CWB→GRU: R6 a 34000, 01:00, pouso GRU v2 60 min | R6/34000 01h; GRU v2 01h, 02h |
| P6 | PR-PAX | 2 | FLN→POA: R8 a 29000, 18:30, pouso POA v2 600 min | R8/29000 18h; POA v2 18h–04h do dia 02/12 |

**Outros planos:**
- **P7:** aprovado em 2026-10-10 (já executado). PT-PAR, piloto 3, POA→FLN: R1 a 25000, 09:00, pouso FLN v3 60 min.
- **P8:** em edição em 2026-12-01. PR-PAS, piloto 4, POA→CWB: R1 a 30000, 12:00, sobrevoo; R4 a 30000, 12:28, pouso CWB v2 60 min. É válido e pode ser aprovado ao vivo.
- **P9:** abandonado. PT-PAR, POA→FLN, em 2026-12-01 às 20:00, sem percurso, abandonado em seguida.
- **P10:** cancelado. PR-CRG, GRU→POA: R3 a 26000, 2026-12-01 03:00, pouso POA v5 30 min; aprovado e depois cancelado.

Cada passo registra log `INFO`. Um erro aborta a inicialização com mensagem clara.

- [ ] **Step 1: Teste que falha.** Depois do boot:
  - 10 planos (7 aprovados, 1 em edição, 1 abandonado, 1 cancelado);
  - as reservas aprovadas cobrem pelo menos 5 aerovias distintas em 2026-12-01 (esperado: 8);
  - P10 não tem reservas;
  - reiniciar o runner não duplica nada.
- [ ] **Step 2:** Rodar os testes. Esperado: falha.
- [ ] **Step 3:** Implementar.
- [ ] **Step 4:** Rodar todos os testes. Esperado: PASS.
- [ ] **Step 5:** Commit `feat: carga inicial de planos e reservas para a data de referência 2026-12-01`.

### Task 12: Documentação (UML, C4, decisões)

**Files:**
- `docs/dominio/modelo-dominio.puml` + `.svg` e `docs/dominio/README.md` (notas de modelagem);
- `docs/arquitetura/c4/{1-contexto,2-conteineres,3-componentes}.puml` + `.svg`;
- `docs/arquitetura/decisoes.md`.

- [ ] **Step 1:** Baixar `https://repo1.maven.org/maven2/net/sourceforge/plantuml/plantuml/1.2026.9/plantuml-1.2026.9.jar` para `tools/plantuml.jar` (ignorado pelo git).
- [ ] **Step 2:** Diagrama de classes UML (`!pragma layout smetana`) com:
  - todas as classes de `domain`, com atributos e métodos principais;
  - multiplicidades `PlanoDeVoo "1" *-- "1..*" Trecho`;
  - herança de `Aeronave`; `Passagem` <|.. `Sobrevoo`, `Pouso`; `RestricaoOperacao` <|.. três implementações;
  - `RegraValidacao` <|.. regras;
  - estados de `SituacaoPlano`, mais um diagrama de estados `modelo-estados-plano.puml`.
- [ ] **Step 3:** Diagramas C4 com `!include <C4/C4_Context>`, `<C4/C4_Container>` e `<C4/C4_Component>`.
  - **Contexto:** usuário de planejamento, professor/cliente HTTP e o Sistema.
  - **Contêineres:** API Spring Boot (Java 21) e PostgreSQL (Supabase), com JDBC/TLS. O Swagger UI fica embutido na API.
  - **Componentes da API:** controllers, ApiExceptionHandler, serviços de aplicação, domínio (validador, trajetória, regras), portas e adapters de persistência e a carga inicial.
- [ ] **Step 4:** Renderizar com `java -jar tools/plantuml.jar -tsvg docs/**/*.puml`. Conferir que os SVGs abrem e não mostram erro de sintaxe.
- [ ] **Step 5:** Escrever `decisoes.md` com uma seção por decisão, cada uma com contexto, decisão, alternativas e justificativa:
  - estilo hexagonal;
  - domínio separado do JPA;
  - restrições por Strategy;
  - validação acumulativa;
  - UNIQUE + transação na aprovação;
  - lock pessimista no plano;
  - intervalos semiabertos e arredondamento;
  - vagas numeradas;
  - carga inicial via casos de uso;
  - Boot 3.5;
  - Supabase/PostgreSQL + Flyway;
  - H2 nos testes;
  - `Clock` injetado;
  - design da API (sub-recursos de ação, ProblemDetail, 409 vs 422).
- [ ] **Step 6:** Commit `docs: modelo de domínio UML, C4 níveis 1-3 e registro de decisões`.

### Task 13: README, roteiro de demonstração e verificação final

**Files:** `README.md`, `docs/demo/demo.http`.

- [ ] **Step 1:** Escrever o `README.md`:
  - visão geral e estrutura de pastas;
  - pré-requisitos (JDK 21);
  - banco: opção A Supabase (variáveis, Session pooler) e opção B `docker compose up -d`;
  - como compilar e testar: `mvnw test`;
  - como executar: `mvnw spring-boot:run`, com as variáveis no PowerShell e no bash;
  - Swagger UI;
  - a **data de referência 2026-12-01** e a tabela de ocupações da Task 11;
  - planos iniciais e o que cada um demonstra;
  - regras e interpretações;
  - links para a documentação.
- [ ] **Step 2:** Escrever o `demo.http` com uma seção por cenário do enunciado 8.3:
  - ciclo feliz com P8;
  - percurso inconsistente;
  - horário incompatível;
  - restrição de aeronave (particular a 30000; carga às 07:00);
  - autonomia (PT-CUR em R1);
  - conflito de aerovia (R2/30000 às 08:30);
  - vaga indisponível (FLN v1 às 10:50);
  - validação não reserva;
  - aprovação reprovada sem reservas;
  - aprovação concorrente (dois planos e a ordem de aprovação);
  - cancelar futuro (P1) e ver a disponibilidade liberada;
  - cancelar passado (P7) → 409;
  - abandonar;
  - consultar por situação;
  - modificar aprovado → 409.
- [ ] **Step 3:** Rodar `./mvnw clean verify`. Esperado: BUILD SUCCESS.
- [ ] **Step 4:** Rodar a aplicação contra o Supabase (`DB_PASSWORD` informado pelo usuário no terminal dele) e executar o `demo.http` de ponta a ponta. Conferir cada status esperado e a persistência depois de reiniciar.
- [ ] **Step 5:** Commit `docs: README e roteiro de demonstração`.
