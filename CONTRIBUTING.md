# Guia de Contribuição — Costa Azul ERP

Este documento reúne os padrões de código, fluxo de Pull Requests e ferramentas de qualidade definidos pela equipe.

## 1. Padrão de Branches
Sempre crie uma branch a partir da `main` antes de começar uma tarefa (pode usar o botão **Create a branch** dentro da própria Issue):

* `feat/nome-da-tarefa` — Nova funcionalidade ou tela (ex: `feat/tela-cabines`)
* `fix/nome-do-erro` — Correção de bug (ex: `fix/erro-login`)
* `docs/nome-do-ajuste` — Alteração apenas em documentação/README
* `refactor/nome-da-melhoria` — Melhoria interna de código sem mudar comportamento
* `style/nome-do-ajuste` — Ajustes visuais/formatação sem alterar lógica

## 2. Padrão de Commits
Use mensagens curtas e objetivas no imperativo com um dos prefixos abaixo:

* `feat:` nova funcionalidade (ex: `feat: cria listagem de navios`)
* `fix:` correção de problema (ex: `fix: corrige validação de status inativo`)
* `docs:` documentação (ex: `docs: atualiza guia de contribuição`)
* `style:` formatação, CSS, ícones ou espaçamento (ex: `style: ajusta alinhamento da sidebar`)
* `refactor:` refatoração de código (ex: `refactor: simplifica filtro de transações`)

## 3. Fluxo de Trabalho e Revisão (Pull Request)
1. **Desenvolvimento:** Codifique na sua branch e teste localmente.
2. **Pull Request (PR):** Abra o PR apontando para a `main`, preenchendo o modelo padrão e vinculando a Issue (`Closes #numero`).
3. **Validação Automática:** Aguarde a análise do **CodeRabbit** e as verificações do **GitHub Actions**.
4. **QA Cruzado:** Mova a Issue para **Em Teste (QA)** no Kanban. O QA valida funcionalmente e visualmente com base no Figma e nos requisitos.
   * Se houver erro: o PR volta para ajuste.
   * Se estiver tudo certo: o **QA aprova e realiza o merge** na `main`.

## 4. Ferramentas de Teste e Apoio
* **Back-end:** JUnit 5 + Mockito (testes automatizados) e Swagger / Postman (testes manuais de rotas).
* **Front-end e QA Manual:** Teste funcional e visual no navegador guiado pelo checklist da Issue.
* **Testes E2E (a partir da Sprint 1):** Playwright nos fluxos críticos, executado via GitHub Actions.
* **Apoio de IA:** CodeRabbit para pré-revisão de PRs; Gemini, ChatGPT ou Claude para geração de cenários de teste e casos de borda.
