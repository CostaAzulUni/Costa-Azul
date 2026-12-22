
# Diretrizes do Projeto — Costa Azul (`desktop-operacional`)

Este documento define as regras arquiteturais, convenções de código e padrões do Design System para o frontend administrativo/operacional **Costa Azul (`desktop-operacional`)**.

---

## 1. Stack Tecnológica

- **Runtime & Bundler:** Vite 8 + TypeScript 6 (`type: "module"`)
- **Framework UI:** React 19 (`react`, `react-dom`)
- **Roteamento:** React Router DOM v7 (`react-router-dom`)
- **Estilização:**
  - **CSS Nativo (Padrão):** Arquivos `.css` dedicados por feature/componente (ex: `SideBar.css`, `CompanyLayout.css`, `VesselCreate.css`, `Login.css`) consumindo as variáveis globais (`var(--...)`) de `src/index.css`.
  - **Tailwind CSS v4:** Configurado em `src/index.css` via `@import "tailwindcss"` e `@theme`. Use apenas para utilitários pontuais de layout/espaçamento; não estilize componentes complexos acumulando classes utilitárias no JSX.
- **Componentes e Ícones:**
  - **Design System Próprio (`src/components/`):** Prioridade absoluta para UI base e domínio naval.
  - **PrimeReact v10 (`primereact`):** Uso restrito a componentes complexos ainda não cobertos pelo Design System próprio (ex: `Calendar`, `FileUpload`, `InputNumber`).
  - **Ícones:** **`lucide-react`** (ou via componente `Icon` de `src/components/ui`).
- **Tipografia (Figma Design System):**
  - **`Manrope`** (`--font-display` / `--font-heading`): Display e Headings (`h1`, `h2`, `h3`, títulos de páginas, seções e cards).
  - **`Inter`** (`--font-sans` / `--font-body`): Body, Labels (botões, inputs, abas, badges) e Data (números tabulares em tabelas, horários e valores).
- **Cliente HTTP:** Axios (`src/services/api.ts`)

---

## 2. Arquitetura e Estrutura de Pastas

Arquitetura orientada a **features** dentro de `src/`:

```text
src/
├── components/                 # Biblioteca global do Design System Costa Azul (barrel export em index.ts)
│   ├── ui/                     # Componentes base (Button, Input, Select, Alert, KPI, Badge, IconButton, Checkbox, Switch, FilterChip, Tabs, SectionCard, Modal, Toast, Pagination, DataTable, EmptyState, Avatar, Icon)
│   ├── layout/                 # Estrutura da aplicação (Sidebar, Topbar, Breadcrumb, WizardStepper)
│   ├── domain/
│   │   └── vessel/             # Componentes reutilizáveis do domínio naval (VesselHeader, VesselCard, AreaCard, DeckItem)
│   └── index.ts                # Exportação central do Design System
├── features/
│   ├── login/                  # Fluxo de autenticação (Login.tsx, Login.css, components/)
│   └── company/                # Área logada operacional/administrativa
│       ├── CompanyLayout.tsx   # Layout base com SideBar, TopBar e <Outlet/>
│       ├── CompanyLayout.css   # Estilos nativos do layout
│       ├── components/         # Componentes compartilhados do escopo da empresa (bars/, cards/)
│       ├── crew/               # Gestão de tripulação
│       ├── dashboard/          # Visão geral operacional
│       ├── financial/          # Módulo financeiro
│       ├── relatorios/         # Relatórios operacionais
│       ├── settings/           # Configurações
│       ├── trips/              # Gestão de viagens
│       └── vessel/             # Gestão e cadastro de embarcações (pages/, components/)
├── routes/
│   └── AppRoutes.tsx           # Definição central de rotas
├── services/
│   ├── api.ts                  # Instância base do Axios e interceptors JWT
│   ├── auth.ts                 # Serviços de autenticação
│   └── vesselcreate.ts         # Serviços e DTOs de embarcações
├── App.tsx
├── main.tsx
└── index.css                   # Tokens globais (@theme / CSS Variables) e reset CSS

```

### Regras de Organização

* **Novas páginas/módulos:** Crie em `src/features/company/<nome-da-feature>/` (ou em uma nova feature de primeiro nível fora do escopo `company`).
* **Rotas autenticadas:** Devem ser aninhadas dentro de `<Route element={<CompanyLayout />}>` em `src/routes/AppRoutes.tsx`.
* **Serviços e DTOs:** Centralize chamadas HTTP e interfaces (`*RequestDTO`, `*ResponseDTO`) em `src/services/` usando a instância `api` de `src/services/api.ts`.

---

## 3. Design System e Tokens (`src/index.css`)

> **Fonte da verdade:** Em caso de divergência, `src/index.css` é a fonte da verdade dos tokens. Todos estão disponíveis via `var(--nome-do-token)`.

### 3.1. Fontes e Escala Tipográfica

| Categoria | Token | Família | Size / Line-Height | Weight | Extras | Uso Recomendado |
| --- | --- | --- | --- | --- | --- | --- |
| **Display** | `display-lg` | `Manrope` (`var(--font-display)`) | `48px` / `56px` | `800` | `tracking: -0.02em` | Headline principal de página |
| **Display** | `display-md` | `Manrope` (`var(--font-display)`) | `36px` / `44px` | `700` | `tracking: -0.02em` | Títulos de cards em destaque |
| **Heading** | `h1` | `Manrope` (`var(--font-heading)`) | `28px` / `36px` | `700` | `tracking: -0.01em` | Título de tela e de seção |
| **Heading** | `h2` | `Manrope` (`var(--font-heading)`) | `22px` / `32px` | `700` | — | Subseções e títulos de modais |
| **Heading** | `h3` | `Manrope` (`var(--font-heading)`) | `18px` / `28px` | `600` | — | Títulos de cards e grupos |
| **Body** | `body-lg` | `Inter` (`var(--font-sans)`) | `16px` / `24px` | `400` | — | Texto de leitura e descrições |
| **Body** | `body-md` | `Inter` (`var(--font-sans)`) | `14px` / `20px` | `400` | — | Corpo padrão da interface |
| **Body** | `body-sm` | `Inter` (`var(--font-sans)`) | `13px` / `20px` | `400` | — | Texto de apoio e ajuda |
| **Label** | `label-md` | `Inter` (`var(--font-sans)`) | `14px` / `20px` | `500` | — | Botões, inputs e abas |
| **Label** | `label-sm` | `Inter` (`var(--font-sans)`) | `12px` / `16px` | `500` | — | Badges, chips e alerts |
| **Data** | `num-md` | `Inter` (`var(--font-sans)`) | `14px` / `20px` | `600` | `tabular-nums` | Horários, valores e tabelas |
| **Data** | `caption` | `Inter` (`var(--font-sans)`) | `12px` / `16px` | `400` | `tabular-nums` | Metadados, dicas e placeholders |

### 3.2. Paleta de Cores (Códigos HEX Exatos)

#### Primary (Ações principais, links e estados selecionados)

* `--color-primary-900`: `#02142E` | `--color-primary-800`: `#04285C` | `--color-primary-700`: `#073B89` | `--color-primary-600`: `#094FB7` | `--color-primary-500`: `#0B63E5`
* `--color-primary-400`: `#3C82EA` | `--color-primary-300`: `#6DA1EF` | `--color-primary-200`: `#9DC1F5` | `--color-primary-100`: `#CEE0FA` | `--color-primary-50`: `#F0F5FF`

#### Secondary (Ações secundárias, destaques e containers complementares)

* `--color-secondary-900`: `#073642` | `--color-secondary-800`: `#0A4B59` | `--color-secondary-700`: `#0D5F70` | `--color-secondary-600`: `#107589` | `--color-secondary-500`: `#1590A8`
* `--color-secondary-400`: `#3EABC0` | `--color-secondary-300`: `#70C1D1` | `--color-secondary-200`: `#A5DCE5` | `--color-secondary-100`: `#D0EEF2` | `--color-secondary-50`: `#EFFBFC`

#### Gray Scale (Fundos, superfícies, textos e bordas)

* `--color-gray-900`: `#061C3D` | `--color-gray-800`: `#243752` | `--color-gray-700`: `#42526B` | `--color-gray-600`: `#6A778B` | `--color-gray-500`: `#838E9E`
* `--color-gray-400`: `#9BA4B1` | `--color-gray-300`: `#B4BBC5` | `--color-gray-200`: `#CDD2D8` | `--color-gray-100`: `#E6E8EC` | `--color-gray-50`: `#F5F6F7`
* `--color-white`: `#FFFFFF`

#### Semantic (Sucesso, atenção, erro e informação)

* **Success:** `--color-success-900` (`#064E3B`), `--color-success-500` (`#10B981`), `--color-success-100` (`#D1FAE5`), `--color-success-50` (`#ECFDF5`)
* **Warning:** `--color-warning-900` (`#78350F`), `--color-warning-500` (`#F59E0B`), `--color-warning-100` (`#FEF3C7`)
* **Error:** `--color-error-900` (`#7F1D1D`), `--color-error-500` (`#EF4444`), `--color-error-100` (`#FEE2E2`)
* **Info:** `--color-info-900` (`#172554`), `--color-info-500` (`#3B82F6`), `--color-info-100` (`#DBEAFE`)

#### Outlines / Contornos

* `--color-outline-variant`: `#E2E8F0` (Divisores, cards nível 1)
* `--color-outline`: `#CBD5E1` (Controles, níveis 2 e 3)

### 3.3. Espaçamento, Raios de Borda e Elevação

* **Spacing (base 8pt / micro-step 4pt):** `--space-1` (`4px`) | `--space-2` (`8px`) | `--space-3` (`12px`) | `--space-4` (`16px`) | `--space-6` (`24px`) | `--space-8` (`32px`) | `--space-12` (`48px`) | `--container-max` (`1200px`)
* **Border Radius:** `--radius-xs` (`4px`) | `--radius-sm` (`8px`) | `--radius-md` (`12px`) | `--radius-lg` (`16px`) | `--radius-xl` (`24px`) | `--radius-pill` (`999px`)
* **Shadows / Elevação:**
* `--shadow-elev-0`: `none` (Página e cards em repouso)
* `--shadow-elev-1`: `0px 1px 2px 0px rgba(15, 23, 42, 0.06)` (Cards interativos e inputs em foco)
* `--shadow-elev-2`: `0px 4px 12px 0px rgba(15, 23, 42, 0.08)` (Menus, popovers e dropdowns)
* `--shadow-elev-3`: `0px 12px 28px 0px rgba(15, 23, 42, 0.12)` (Modais e drawers)



---

## 4. Convenções de Código

1. **Exports:** Use **Named Exports** (`export function NomeDoComponente()`) para páginas e componentes de features.
2. **CSS e Nomenclatura:** Importe o `.css` dedicado no `.tsx` (`import "./NomeDoComponente.css"`) usando classes semânticas/BEM (ex: `.vessel-header`, `.sidebar__item`) e Custom Properties (`var(--...)`).
3. **TypeScript:** Declare interfaces explícitas para props (`interface NomeDoComponenteProps { ... }`). Para campos numéricos controlados (`number | null`), converta `""` para `null`.
4. **Acessibilidade em Formulários:** Associe sempre `<label htmlFor="...">` ao `id` do controle (`Input` e `Select` do Design System já fazem isso via `id` ou `useId()`).
5. **Autenticação e API:** O JWT fica em `localStorage` sob `@costaazul-token` e é injetado pelo interceptor de `src/services/api.ts`. Backend local padrão: `http://localhost:8080`.
6. **Idioma:** Textos de UI, labels, placeholders e erros ao usuário em **Português (pt-BR)**. Propriedades de DTOs da API em **inglês** (ex: `vesselName`, `grossTonnage`, `idCompany`), respeitando o contrato do backend.

---

## 5. Restrições (Nunca faça)

* **Nunca** use `primeicons` ou classes `pi pi-*` (use `lucide-react` ou o componente `Icon` de `src/components`).
* **Nunca** instancie primitivos do PrimeReact quando já existir equivalente em `src/components/`.
* **Nunca** use cores, fontes ou espaçamentos hardcoded no CSS (use `var(--...)` de `src/index.css`).
* **Nunca** faça chamadas `axios` ou `fetch` diretamente dentro de componentes.
* **Nunca** use `any` no TypeScript.

---

## 6. Comandos de Verificação

* **Desenvolvimento:** `npm run dev`
* **Checagem de tipos e Build:** `npm run build` (`tsc -b && vite build`)
* **Linting:** `npm run lint`

```

```