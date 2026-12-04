# Guia de Contribuição — Costa Azul ERP

Este documento define os padrões de código, o fluxo de Pull Requests, o contrato de bugs e as ferramentas de qualidade da equipe.

---

## 1. Padrão de Branches
* **Idioma:** Prefixo em inglês, nome da tarefa em português (tudo em minúsculas e separado por hífen).
* **Regra:** Nunca desenvolva direto na `main`. Sempre crie uma branch nova a partir dela (de preferência usando o botão **Create a branch** dentro da própria Issue).

* `feat/nome-da-tarefa` — Nova funcionalidade ou tela (ex: `feat/tela-cabines`)
* `fix/nome-do-erro` — Correção de bug (ex: `fix/erro-login`)
* `docs/nome-do-ajuste` — Alteração apenas em documentação/README
* `refactor/nome-da-melhoria` — Melhoria interna de código sem mudar comportamento
* `style/nome-do-ajuste` — Ajustes visuais/formatação sem alterar lógica

---

## 2. Padrão de Commits
Use mensagens curtas no imperativo com um dos prefixos abaixo:

* `feat:` nova funcionalidade (ex: `feat: cria listagem de navios`)
* `fix:` correção de problema (ex: `fix: corrige validação de status inativo`)
* `docs:` documentação (ex: `docs: atualiza guia de contribuição`)
* `style:` formatação, CSS, ícones ou espaçamento (ex: `style: ajusta alinhamento da sidebar`)
* `refactor:` refatoração de código (ex: `refactor: simplifica filtro de transações`)

---

## 3. Fluxo de Trabalho e Revisão (Pull Request)
1. **Início da tarefa:** Puxe a Issue no Kanban para **Em Andamento** e crie a branch correspondente.
2. **Desenvolvimento:** Faça o código na sua branch, teste localmente e suba as alterações (`git push`).
3. **Abertura do Pull Request (PR):**
   * Na aba **Pull requests**, crie um novo PR apontando **`base: main` $\leftarrow$ `compare: sua-branch`**.
   * Preencha o checklist automático do PR e vincule a Issue escrevendo `Closes #numero` (assim ela fecha sozinha quando o PR for aprovado).
4. **Validação Automática:** Aguarde os comentários do **CodeRabbit** e as verificações do **GitHub Actions**. Corrija os apontamentos relevantes na mesma branch.
5. **QA Cruzado:** Mova a Issue para **Em Teste (QA)** no Kanban. O QA valida funcionalmente e visualmente com base no Figma e nos requisitos.
   * **Se encontrar erro no PR:** o QA comenta no PR/Issue e o card volta para **Em Andamento** para ajuste (não abre Issue nova).
   * **Se passar:** o **QA aprova e faz o Merge** na `main`.

---

## 4. Contrato de Bugs e Issues

### Quando abrir uma Issue nova?
| Situação | Abre Issue nova? | Onde vai no Kanban | Como vincular |
| :--- | :--- | :--- | :--- |
| **Erro encontrado durante o QA** *(código ainda no PR, fora da `main`)* | **Não** | O card original volta de *Em Teste (QA)* para *Em Andamento*. | O QA comenta o ajuste direto no PR ou na Issue original. |
| **Bug simples já na `main`** *(quebrou algo que já estava pronto)* | **Sim** *(usar modelo Reporte de Bug)* | Entra na **sprint atual** (meta de correção em 24h a 48h). | Citar `#numero` da tarefa relacionada (se houver) e fechar com `Closes #numero-do-bug` no PR. |
| **Bug pesado já na `main`** *(exige mudança maior)* | **Sim** *(usar modelo Reporte de Bug)* | Vai para o backlog e entra na **próxima sprint**. | Citar `#numero` da tarefa relacionada (se houver) e fechar com `Closes #numero-do-bug` no PR. |

*(Para tarefas comuns que não são bugs, use **New Issue > Open a blank issue**.)*

### Critério: Bug Simples vs. Bug Pesado
* **Bug Simples (24h–48h na sprint atual):**
  * Tempo estimado de até **2 a 3 horas**.
  * Isolado em uma camada (só front **ou** só back), sem mexer no banco de dados (Flyway) e sem alterar regra de negócio.
  * *Exemplos:* botão sem ação, filtro falhando, texto/ícone errado, validação simples faltando.
* **Bug Pesado (Backlog / próxima sprint):**
  * Passa de meio dia de trabalho ou exige investigação longa.
  * Cruza camadas (exige *migration* no Flyway, muda contrato da API e impacta o front) ou revelou falha de requisito/arquitetura.
  * *Exemplos:* falha de permissão (RBAC) entre módulos, erro de regra de negócio, necessidade de criar colunas/tabelas novas.
* **Exceção — Bug Bloqueante:** Se o erro for pesado mas **travar o sistema ou o time** (ex: login quebrado ou `main` não compila), ele entra na sprint atual com prioridade máxima, deslocando outra tarefa menos urgente se necessário.
* **Quem decide:** Quem encontra o erro abre a Issue; o dev da área estima rapidamente o esforço, e o **PO + Scrum Master** confirmam se entra na sprint atual ou vai para a próxima.

---

## 5. Ferramentas de Teste e Apoio
* **Back-end:** JUnit 5 + Mockito (automatizados); Swagger e Postman (manuais).
* **Front-end e QA Manual:** Teste funcional e visual no navegador guiado pelo checklist do card.
* **Testes E2E (a partir da Sprint 1):** Playwright nos fluxos críticos, rodando no GitHub Actions.
* **Apoio de IA:** CodeRabbit na pré-revisão de PRs; Gemini, ChatGPT ou Claude para cenários de teste e casos de borda. *(TestSprite, QA.tech e Keploy ficam fora do padrão.)*
