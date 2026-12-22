
# Costa Azul — Frontend Desktop (`desktop-operacional`)

Sistema de gestão operacional e administrativa para companhias de cruzeiros, centralizando embarcações, tripulação, viagens, financeiro e relatórios em uma única plataforma.

## Tecnologias

- **React 19** + **TypeScript 6**
- **Vite 8** (bundler e dev server)
- **React Router DOM v7** (roteamento)
- **CSS Nativo** + **Tailwind CSS v4** (tokens do Design System em `src/index.css`)
- **PrimeReact v10** + **Lucide React** (componentes auxiliares e ícones)
- **Axios** (comunicação HTTP com autenticação JWT)

## Pré-requisitos

- [Node.js](https://nodejs.org) (versão LTS recomendada — 20 ou superior)
- npm (instalado junto com o Node.js)

Para verificar as versões instaladas:
```bash
node -v
npm -v

```

## Instalação e Execução

**1. Clone o repositório e acesse a pasta do frontend**

```bash
git clone [https://github.com/costa-azul-2026/Costa-Azul.git](https://github.com/costa-azul-2026/Costa-Azul.git)
cd Costa-Azul/frontend/desktop-operacional

```

**2. Instale as dependências**

```bash
npm install

```

**3. Inicie o servidor de desenvolvimento**

```bash
npm run dev

```

Acesse no navegador: `http://localhost:5173`

> **Nota:** Por padrão, a aplicação se comunica com o backend local em `http://localhost:8080` (configurado em `src/services/api.ts`).

## Scripts Disponíveis

* `npm run dev` — Inicia o ambiente de desenvolvimento
* `npm run build` — Executa a checagem de tipos (`tsc -b`) e gera o build de produção
* `npm run lint` — Executa a verificação de lint do projeto

## Estrutura do Projeto

```text
src/
├── components/           # Design System próprio (ui/, layout/, domain/vessel/)
├── features/
│   ├── login/            # Fluxo de autenticação
│   └── company/          # Área logada operacional/administrativa
│       ├── dashboard/    # Visão geral operacional
│       ├── vessel/       # Gestão e cadastro de embarcações
│       ├── trips/        # Gestão de viagens
│       ├── crew/         # Gestão de tripulação
│       ├── financial/    # Módulo financeiro
│       ├── relatorios/   # Relatórios operacionais
│       └── settings/     # Configurações
├── routes/               # Definição central de rotas (AppRoutes.tsx)
├── services/             # Instância Axios, interceptors JWT e DTOs
├── App.tsx               # Configuração global da aplicação
├── main.tsx              # Ponto de entrada
└── index.css             # Tokens globais do Design System (@theme) e reset CSS

```

```

```