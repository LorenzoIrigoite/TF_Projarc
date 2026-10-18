# Pendências — Trabalho Final (Planos de Voo)

**Prazo de entrega:** 19/10/2026, 17:00
**PR:** [#1 — Backend do Sistema de Gestão de Planos de Voo](https://github.com/LorenzoIrigoite/TF_Projarc/pull/1)
**Data de referência da demonstração:** 2026-12-01

O backend, os testes (98, todos passando), a documentação e o roteiro de demonstração estão prontos na branch
`feat/backend-planos-de-voo`. Os itens abaixo são o que falta antes da entrega e da apresentação.

---

## 1. Antes da entrega (bloqueantes)

| # | Pendência | Responsável | Como fazer |
|---|---|---|---|
| 1.1 | **Revisar e aprovar o PR #1** | Lorenzo | Ler o resumo do PR e conferir principalmente a [documentação](arquitetura/decisoes.md), os [diagramas C4](arquitetura/c4/) e o [modelo de domínio](dominio/README.md). Aprovar e fazer o merge na `main` |
| 1.2 | **Rodar a aplicação contra o Supabase** | Paulo | Até agora os testes e a demonstração rodaram só com H2. Criar o arquivo `.env` na raiz com `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` (modelo em [.env.example](../.env.example)) e rodar `.\mvnw.cmd spring-boot:run` |
| 1.3 | **Executar o [demo.http](demo/demo.http) inteiro contra o Supabase** | Paulo | Na extensão REST Client do VS Code, executar as requisições em ordem e conferir cada linha `# Esperado:`. Medir o tempo de resposta: se ficar lento, usar o plano B (item 3.1) |
| 1.4 | **Recriar o esquema do Supabase depois do teste** | Paulo | O roteiro altera os dados (aprova, cancela, cria planos). Para a apresentação começar do estado inicial, rodar no SQL Editor do Supabase: `drop schema public cascade; create schema public; grant all on schema public to postgres, anon, authenticated, service_role;` e reiniciar a aplicação, que recria tudo pelo Flyway e pela carga inicial |
| 1.5 | **Conferir que o `.env` não foi commitado** | Paulo | `git status` não pode listar o `.env` (ele está no `.gitignore`) |

## 2. Ambiente de quem vai apresentar

| # | Pendência | Como fazer |
|---|---|---|
| 2.1 | **Porta 8080 ocupada** pelo Apache (`httpd`, provavelmente do XAMPP) na máquina do Paulo | Parar o Apache **ou** rodar com `$env:PORT="8081"` e trocar a linha `@base` do `demo.http` para `http://localhost:8081/api` |
| 2.2 | **Reiniciar o VS Code** para ele usar o JDK 21 | Os erros vermelhos no editor vêm do Java 8; o build com o JDK 21 funciona |
| 2.3 | **Instalar a extensão REST Client** no VS Code (`humao.rest-client`) | Necessária para executar o `demo.http`. Alternativa: Swagger UI em `/swagger-ui.html` |
| 2.4 | **JDK 21 na máquina do Lorenzo** (se ele também for rodar) | `winget install EclipseAdoptium.Temurin.21.JDK` |

## 3. Preparação da apresentação

| # | Pendência | Como fazer |
|---|---|---|
| 3.1 | **Plano B, caso o Supabase falhe ou fique lento** | Com Docker: `docker compose up -d` e rodar a aplicação sem `.env`. Sem Docker: há um PostgreSQL instalado na máquina do Paulo (porta 5432); criar o banco `planosdevoo` com usuário e senha `planosdevoo`, ou apontar o `.env` para ele |
| 3.2 | **Ensaiar o roteiro** ([demo.http](demo/demo.http)) | São 8 seções que cobrem todos os cenários do item 8.3 do enunciado. A tabela de cenários está no [README](../README.md#4-demonstração) |
| 3.3 | **Preparar-se para requisições pedidas pelo professor** | Ter à mão a [tabela de ocupação da data de referência](../README.md#dados-iniciais-e-ocupação-na-data-de-referência), para saber de cabeça onde há conflito e onde há recurso livre |
| 3.4 | **Revisar as decisões de arquitetura para a arguição** | [decisoes.md](arquitetura/decisoes.md): estilo hexagonal (D1), Strategy nas restrições (D3), validação acumulativa (D4), atomicidade com UNIQUE (D5), intervalos semiabertos e arredondamento (D7) |
| 3.5 | **IDs dos planos iniciais** | O roteiro assume a base recém-criada: os planos iniciais têm IDs de 1 a 10. Se a base não for recriada (item 1.4), os IDs do roteiro não batem |

## 4. Melhorias opcionais (não bloqueiam a entrega)

Apontadas na revisão de código e deixadas para decisão da equipe:

| # | Melhoria | Impacto se não for feita |
|---|---|---|
| 4.1 | Avisar no README que, se o projeto for executado **depois de 01/12/2026**, é preciso fixar `app.relogio.instante-fixo=2026-11-30T12:00:00` | Depois dessa data, os planos da data de referência não poderiam mais ser cancelados e o roteiro deixaria de bater |
| 4.2 | `CargaInicialPlanos` chama `PlanoDeVooRepository.existeAlgum()` diretamente; o ideal seria um método em `PlanoDeVooService` | Pequeno desvio da arquitetura hexagonal (adaptador de entrada usando porta de saída); pode virar pergunta na arguição |
| 4.3 | Em `PlanoDeVooService`, chamar `exigirEmEdicao()` antes de converter os trechos | Um trecho inválido enviado a um plano **aprovado** retorna 400 ou 404 em vez de 409 |
| 4.4 | Teste para conflito de **vaga** dentro do mesmo plano | O código já trata o caso; falta só o teste (o de altitude existe) |
| 4.5 | Ordem das seções em `decisoes.md`: a D16 aparece antes da D15 | Só estética |
