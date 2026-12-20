
# Costa-Azul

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

## Estrutura

```text
Costa-Azul/
├── backend/
│   └── api/
├── frontend/
│   ├── mobile/
│   └── desktop-operacional/
├── database/
│   └── scripts/
├── docs/
│   └── imagens/
├── .env.example
├── docker-compose.yaml
└── README.md
```

- `backend/api`: API e regras de negócio.
- `frontend/mobile`: aplicativo dos passageiros.
- `frontend/desktop-operacional`: aplicação dos módulos de Tripulação e Companhia.

- `database/scripts`: scripts SQL que criam as tabelas do banco.
- `docs`: documentação e recursos do projeto.
- `.env.example`: modelo das configurações locais (senhas e chaves). Veja a seção 3.
- `docker-compose.yaml`: sobe o banco de dados.

---

# Como executar o projeto

## 1. Pré-requisitos

- Git
- Node.js
- Java 25
- Flutter
- Docker Desktop

O backend utiliza o Maven Wrapper, portanto não é necessário instalar o Maven separadamente.

## 2. Clonar o projeto

```bash
git clone https://github.com/CostaAzulUni/Costa-Azul.git
cd Costa-Azul
```

## 3. Configuração local (`.env`)


As senhas e chaves do projeto **não ficam no código**. Cada integrante cria o próprio arquivo `.env`, na raiz do projeto, a partir do modelo `.env.example`.

Git Bash, Linux ou macOS:

```bash
cp .env.example .env
```

Windows PowerShell:

```powershell
copy .env.example .env
```

Abra o `.env` e preencha os valores. Cada linha do arquivo explica o que colocar:

| Variável | O que é |
| --- | --- |
| `DB_PASSWORD` | Senha do banco local. Invente uma; só vale na sua máquina |
| `JWT_SECRET` | Chave que assina os logins. Gere no Git Bash com `openssl rand -base64 48` |
| `ADMIN_SEED_ENABLED` | `true` para o backend criar o usuário administrador de desenvolvimento |
| `ADMIN_EMAIL` | E-mail do administrador de desenvolvimento |
| `ADMIN_PASSWORD` | Senha do administrador (mínimo 12 caracteres). É com ela que você entra no sistema |

> **Importante:** o `.env` nunca vai para o GitHub (ele está no `.gitignore`). Não compartilhe o seu `.env` nem coloque senhas no código ou neste README.

## 4. Banco de dados

Com o `.env` preenchido, suba o banco a partir da raiz do projeto:

```bash
docker compose up -d
```

- Na primeira vez, as tabelas são criadas automaticamente a partir dos scripts em `database/scripts`.
- O banco só aceita conexões do próprio computador (`127.0.0.1:5432`).
- Os dados ficam salvos no volume `costaazul-pgdata`, mesmo se o contêiner for recriado.

Para conferir se o banco está ligado:

```bash
docker ps --filter name=costaazul-postgres
```

A coluna `STATUS` deve mostrar `Up`.

> Se a porta `5432` já estiver ocupada por outro projeto, pare o outro contêiner com `docker stop <nome>` antes de subir este.


> Os scripts só rodam quando o banco é criado pela primeira vez. Para recriar o banco do zero (**apaga os dados locais**): `docker compose down -v` e depois `docker compose up -d`.

### Já tinha o banco de desenvolvimento antes desta mudança?

A conta admin criada antes deste PR ainda usa a senha antiga, que estava
publicada no repositório. O seed não altera contas que já existem.
Antes de usar a API, faça UMA destas opções:

- Recriar o banco local (apaga os dados de desenvolvimento):
  `docker compose down -v` e depois `docker compose up -d`;
- ou trocar a senha do admin pela tela/endpoint de troca de senha.

## 5. Backend

```bash
cd backend/api
```

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
./mvnw spring-boot:run
```

Backend:

`http://localhost:8080`

Swagger:

`http://localhost:8080/swagger-ui/index.html`

> Rode o backend de dentro da pasta `backend/api`, para ele encontrar o `.env` da raiz. Se faltar alguma variável no `.env`, o backend não liga e mostra qual está faltando.

## 6. Usuário de desenvolvimento

Com `ADMIN_SEED_ENABLED=true` no `.env`, o backend cria automaticamente um usuário administrador na primeira vez que liga, caso ele ainda não exista:

- **E-mail:** o valor de `ADMIN_EMAIL`
- **Senha:** o valor de `ADMIN_PASSWORD`
- **Perfil:** `SUPER_ADMIN`

Cada integrante escolhe a sua própria senha. Essa conta é destinada apenas ao ambiente de desenvolvimento e testes.

## 7. Desktop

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
PostgreSQL (docker compose up -d)
    ↓
Backend — http://localhost:8080
    ↓
Desktop — http://localhost:5173
```

---

## Status

O **Costa Azul encontra-se em desenvolvimento**.

O projeto já possui integração entre frontend, backend e banco de dados, autenticação JWT e funcionalidades relacionadas ao gerenciamento das operações da companhia.

Novas funcionalidades e regras de negócio serão implementadas conforme a evolução do projeto.
