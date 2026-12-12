
# Costa Azul — Plataforma de Gestão de Frotas e Cruzeiros

![Java](https://img.shields.io/badge/Java-Spring%20Boot-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-TypeScript-61DAFB?style=for-the-badge&logo=react&logoColor=black)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Container-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Swagger](https://img.shields.io/badge/OpenAPI-Swagger-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)

<p align="center">
    <img alt="Logo Costa Azul" src="docs/imagens/logo-costa-azul.svg">
</p>

<p align="center">
    <strong>Digitalizando sua jornada marítima.</strong>
</p>

---

## Descrição

O **Costa Azul** é uma plataforma digital desenvolvida para integrar as principais entidades do ecossistema de um cruzeiro: passageiros, tripulação e companhia.

O projeto é dividido em duas plataformas:

- **Aplicativo Mobile:** destinado aos passageiros;
- **Aplicativo Desktop:** destinado às operações internas, dividido entre os módulos de Tripulação e Companhia.

A solução busca centralizar informações, automatizar processos e facilitar a gestão das operações de um cruzeiro.

---

## Tecnologias

### Mobile
- Flutter
- Dart

### Desktop
- React
- TypeScript
- Vite
- PrimeReact
- Tailwind CSS
- Axios

### Backend
- Java
- Spring Boot
- Spring Security
- JWT
- Spring Data JPA
- Hibernate
- Maven

### Banco e infraestrutura
- PostgreSQL
- Docker

### Ferramentas
- Git
- GitHub
- Figma
- Visual Studio Code
- IntelliJ IDEA

---

### Estrutura do Monorepo

```text
Costa-Azul/
├── frontend/
│   └── desktop-operacional/   # ERP da Companhia (React + TypeScript + Axios)
├── backend/
│   └── api/                   # API RESTful (Java + Spring Boot)
├── database/
│   └── scripts/               # Scripts SQL versionados (V1 e V2)
├── docs/                      # Documentação, diagramas arquiteturais e identidade visual
└── infra/                     # Configurações de containers e infraestrutura
```

### Estrutura Interna do Back-end (`com.costaazul.api`)

```text
com.costaazul.api
├── config/                    # Configuração OpenAPI / Swagger
├── exception/                 # @RestControllerAdvice e exceções semânticas (400, 404, 409)
├── security/                  # Spring Security, Filtro JWT, BCrypt, RBAC e CORS
├── usuarios/                  # Domínio de contas, perfis e credenciais
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── domain/
│   └── dto/
└── vessel/                    # Domínio de frota, embarcações e documentação técnica
    ├── controller/
    ├── service/
    ├── repository/
    ├── domain/
    └── dto/

```

- `backend/api`: API e regras de negócio.
- `frontend/mobile`: aplicativo dos passageiros.
- `frontend/desktop-operacional`: aplicação dos módulos de Tripulação e Companhia.
- `database/scripts`: scripts SQL.
- `docs`: documentação e recursos do projeto.

---

## Funcionalidades Implementadas

### Autenticação & Usuários
*  Login com validação BCrypt e geração de token JWT com roles (`POST /api/auth/login`).
*  Migração completa do schema `users` para PostgreSQL com chaves `UUID`.
*  Política de CORS liberada para `GET`, `POST`, `PUT`, `PATCH`, `DELETE` e `OPTIONS`.

### Gestão de Embarcações (`/api/erp/vessels`)
*  **Cadastro:** Registro completo das 5 seções técnicas e metadados de documentos, com Bean Validation (`@Valid`), checagem de unicidade de IMO/Registro Nacional e validação de existência do gerente (`idManager`) em `users.employee`.
*  **Listagem Paginada e Filtros:** Paginação no servidor (`page`, `limit`) com `VesselSummaryDTO` enxuto, cálculo automático do status de conformidade de certificados e filtros dinâmicos no PostgreSQL por:
  * `nome` (busca parcial por nome do navio ou código IMO)
  * `status` (`ACTIVE`, `MAINTENANCE`, `INACTIVE`, `DRY_DOCK` — com tradução de termos em português)
  * `porto` / `idPorto` (terminal atual ou UUID do porto base)
  * `conformidade` (situação dos certificados)
*  **Detalhes Completos**
*  **Edição Completa e Parcial**
*  **Remoção Segura**
*  **Tratamento Global de Erros**
---




# Como executar o projeto

## 1. Pré-requisitos

* **Java 25+** e **Maven**
* **Node.js 18+** e **npm**
* **Docker Desktop**
* **DBeaver** (ou cliente PostgreSQL de sua preferência)

O backend utiliza o Maven Wrapper, portanto não é necessário instalar o Maven separadamente.

## 2. Clonar o projeto

```bash
git clone [https://github.com/CostaAzulUni/Costa-Azul.git](https://github.com/CostaAzulUni/Costa-Azul.git)
cd Costa-Azul
```

## 3. Banco de dados

### Subir o PostgreSQL via Docker
```bash
docker run --name postgres-costaazul \
  -e POSTGRES_DB=costa_azul \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 \
  -d postgres:15
```
Criar os schemas e tabelas
Conecte-se ao banco `costa_azul` no DBeaver e execute os scripts da pasta `database/scripts/` nesta ordem:
1. `V1__users_and_rbac.sql` (schema `users` padronizado em `UUID`)
2. `V2__vessel.sql` (schema `vessel`)

O PostgreSQL será executado na porta `5432`.

Os scripts SQL serão adicionados posteriormente em `database/scripts`.

## 4. Backend

Verifique as credenciais do banco em `backend/api/src/main/resources/application.properties` e inicie a aplicação:
```bash
cd backend/api
./mvnw spring-boot:run
```
* **Documentação Swagger UI:** `http://localhost:8080/swagger-ui/index.html`

Backend:

`http://localhost:8080`

Swagger:

`http://localhost:8080/swagger-ui/index.html`

## 5. Usuário de desenvolvimento

O backend cria automaticamente o usuário administrativo caso ele ainda não exista.

```text
E-mail: admin@costaazul.com
Senha: CostaAzul@2026
Perfil: SUPER_ADMIN
```

Essa conta é destinada ao ambiente de desenvolvimento e testes.

## 6. Desktop

Em outro terminal:

```bash
cd frontend/desktop-operacional
npm install
npm run dev
```

Aplicação:

`http://localhost:5173`


## 8. Ordem de execução

```text
PostgreSQL
    ↓
Backend — http://localhost:8080
    ↓
Desktop — http://localhost:5173
    ↓
```

---

## Fluxo de Trabalho Git

Nenhuma alteração é enviada diretamente para a `main`. O fluxo adotado pela equipe segue o padrão:

1. Criar uma branch a partir da `main` atualizada (`feature/nome-da-tarefa` ou `fix/nome-da-correcao`).
2. Utilizar commits semânticos (`feat(...)`, `fix(...)`, `merge: ...`).
3. Abrir **Pull Request** para revisão de código e validação antes do merge na `main`.

---

## Status

O **Costa Azul encontra-se em desenvolvimento**.

O projeto já possui integração entre frontend, backend e banco de dados, autenticação JWT e funcionalidades relacionadas ao gerenciamento das operações da companhia.

Novas funcionalidades e regras de negócio serão implementadas conforme a evolução do projeto.


## Próximos Passos (Roadmap)

* [ ] CRUD de **Conveses (`deck`)**, **Cabines (`cabin`)** e **Áreas Comuns (`area`)**.
* [ ] Módulo de **Viagens, Rotas e Escalas**.
* [ ] Integração completa das telas de listagem, detalhes, edição e remoção no ERP Web.
* [ ] Evolução do **App da Tripulação** e sincronização offline do **App do Passageiro** (Flutter + SQLite).
