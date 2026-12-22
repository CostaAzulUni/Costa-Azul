# Banco de dados — Costa Azul

Banco do ERP Costa Azul: PostgreSQL 17, versionado com Flyway.
Modelo atual: **v2.5**, com **11 schemas** e **58 tabelas**.
O diagrama completo (fonte oficial) está no [quadro FigJam diagrama-costa-azul](https://www.figma.com/board/P850Un5SoyzDmt3BIWR07Q/diagrama-costa-azul).

---

## Como o modelo funciona, em 5 ideias

1. **Um schema por módulo do ERP.** As tabelas são agrupadas pelo assunto: `vessels` (frota), `finances` (financeiro), e assim por diante.
2. **Tudo pertence a uma empresa.** Várias companhias de cruzeiro usam o mesmo banco. Os registros principais têm `id_company`; os outros herdam a empresa do registro "pai" (o convés pelo navio, a viagem pelo navio). Uma empresa nunca vê os dados de outra.
3. **Pessoa é uma coisa; login é outra.**
   - `employee` = quem trabalha na empresa. **Tripulante é um funcionário** escalado numa viagem (`crew_assignment`); não existe tabela de tripulação separada.
   - `passenger` = quem viaja. O passageiro **não faz login**; a equipe do ERP cadastra e gerencia os dados dele.
   - `account` = o login, e só funcionário tem um.
4. **Permissão é por ação, não por cargo.** Um perfil (`app_role`) é um pacote de ações (`permission`), como `VESSEL_WRITE`. O cargo (`job_position`) não libera nada.
5. **Arquivo não fica no banco.** Fotos e documentos vão para o armazenamento (MinIO ou S3). O banco guarda só os metadados em `files.file_object`, e cada módulo liga seus arquivos por uma tabela própria (`vessel_file`, `employee_file`, `entry_file`).

---

## Os schemas e suas tabelas

### `companies` — empresa (4)
| Tabela | O que guarda |
| --- | --- |
| `company` | A companhia cliente: razão social, CNPJ, endereço, moeda, fuso e idioma |
| `company_setting` | Logotipo, cores e políticas de segurança (senha mínima, tentativas de login, tempo de sessão) |
| `department` | Departamentos (Hotelaria, Máquinas…) |
| `job_position` | Cargos (Comandante, Camareiro…) |

### `users` — pessoas e acessos (16)
| Tabela | O que guarda |
| --- | --- |
| `employee` | Funcionário ou tripulante: documento, cargo, departamento, admissão, contato de emergência |
| `employment_contract` | Contrato, salário e carga horária |
| `employee_certification` | Certificações do mar (STCW, exame médico) e validade |
| `employee_leave` | Férias e afastamentos |
| `employee_file` | Documentos digitalizados do funcionário |
| `passenger` | Passageiro: documento, nascimento, restrições alimentares, contato de emergência, LGPD |
| `contact_phone` | Telefones de funcionário ou passageiro |
| `account` | Login do funcionário: e-mail, senha (BCrypt), bloqueio por tentativas |
| `app_role` | Os 6 perfis (COMPANY_ADMIN, FLEET_TRIP_MANAGER, HR_MANAGER…) |
| `permission` | As 46 ações (`VESSEL_READ`, `TRANSACTION_REFUND`…) |
| `role_permission` | Quais ações cada perfil tem |
| `user_role` | Quais perfis cada conta tem e quem os deu |
| `preferences` | Idioma, tema, fuso e opções de tela do usuário |
| `notification_preference` | Quais avisos o usuário quer receber, e por qual canal |
| `user_session` | (opcional) Sessões abertas |
| `password_reset_token` | (opcional) Pedidos de troca de senha |

### `vessels` — frota (8)
| Tabela | O que guarda |
| --- | --- |
| `vessel` | O navio: IMO, bandeira, dimensões, capacidades, porto base, situação |
| `deck` | Conveses do navio |
| `cabin_category` | Categorias de cabine (interna, varanda, suíte); é a base do preço |
| `cabin` | Cabines de cada convés |
| `area` | Espaços do navio (restaurante, teatro, piscina) |
| `vessel_certificate` | Certificados do navio (ISM, SOLAS, MLC) |
| `vessel_file` | Fotos e documentos do navio, cabine ou área |
| `vessel_position` | Histórico de posição para o mapa (fonte AIS ou GPS a definir) |

### `navigations` — navegação (5)
| Tabela | O que guarda |
| --- | --- |
| `port` | Portos usados pela empresa |
| `route` | Roteiro reutilizável (ex.: "Mediterrâneo 7 noites") |
| `route_stop` | Paradas da rota, em ordem, com dia e horário |
| `voyage` | Uma saída real da rota, num navio, com datas |
| `voyage_cabin_rate` | Preço de cada categoria de cabine naquela viagem |

### `operations` — operações a bordo (7)
| Tabela | O que guarda |
| --- | --- |
| `reservation` | Reserva de um passageiro: **exatamente um** item (cabine, evento ou serviço) |
| `reservation_guest` | Quem ocupa a reserva (titular e acompanhantes) |
| `cancellation_policy` | Multa de cancelamento por antecedência |
| `event` | Atividades a bordo ou em terra |
| `service` | Serviços de uma área (spa, restaurante especial) |
| `maintenance` | Manutenções do navio, convés, cabine ou área |
| `crew_assignment` | **Escala da tripulação:** funcionário, viagem, função, embarque e cabine |

### `communications` — comunicação (2)
| Tabela | O que guarda |
| --- | --- |
| `announcement` | Avisos da empresa, gerais ou de uma viagem |
| `notification` | Mensagem para um único destinatário |

### `finances` — financeiro (9)
| Tabela | O que guarda |
| --- | --- |
| `financial_entry` | **Lançamento:** cada parcela a pagar ou a receber |
| `financial_payment` | **Pagamento:** dinheiro que entrou ou saiu (estorno e transferência também) |
| `payment_allocation` | Quanto de cada pagamento quitou cada lançamento |
| `financial_account` | Caixas, contas bancárias e meios de pagamento |
| `financial_category` | Categorias de receita e despesa |
| `financial_partner` | Clientes, fornecedores e agências |
| `entry_file` | Notas e comprovantes do lançamento |
| `onboard_account` | Conta de consumo de um passageiro ou tripulante na viagem |
| `onboard_account_entry` | Cada consumo ou crédito na conta de bordo |

### `payrolls` — folha de pagamento (4)
| Tabela | O que guarda |
| --- | --- |
| `pay_code` | Rubricas (proventos e descontos) |
| `payroll_period` | Competência mensal (aberta, enviada, fechada) |
| `payroll_event` | Horas extras, faltas e descontos lançados pelo RH |
| `payroll_result` | Resultado vindo do sistema de cálculo externo; vira conta a pagar |

### Apoio (3)
| Tabela | O que guarda |
| --- | --- |
| `files.file_object` | Metadados de cada arquivo (nome, tipo, tamanho, caminho no armazenamento) |
| `audits.audit_log` | Quem fez cada ação e o que mudou; só recebe inclusões |
| `reports.generated_report` | Relatórios gerados |

---

## Padrões que toda tabela segue

| Item | Padrão | Exemplo |
| --- | --- | --- |
| Nomes | Inglês, minúsculas com `_`; schema no plural, tabela no singular | `vessels.cabin` |
| Chave primária | `uuid` com `DEFAULT gen_random_uuid()` | `id_cabin` |
| Chave estrangeira | `id_` + tabela referenciada | `id_vessel` |
| Instante | `timestamptz`, colunas `*_at` | `created_at`, `starts_at` |
| Data de calendário | `date`, colunas `*_on` | `due_on`, `birth_date` |
| Horário local | `time` | `opening_time` |
| Dinheiro | `numeric(15,2)` + `currency_code` | `amount`, `BRL` |
| Lista de valores | `varchar` + `CHECK`, sem `ENUM` | `status IN ('ACTIVE','INACTIVE')` |
| Situação | `status` (ciclo de vida); `operational_status` só em navio, convés, cabine e área | `UNAVAILABLE` exige `status_reason` |
| Controle | `created_at`, `updated_at`, `version` nas tabelas de cadastro | `version` evita edição sobrescrita |
| Exclusão | `ON DELETE RESTRICT`; o que tem histórico é inativado, não apagado | navio com conveses → `INACTIVE` |

Regras importantes garantidas pelo próprio banco:
- e-mail de login único, sem diferenciar maiúsculas;
- uma reserva ativa por cabine em cada viagem;
- ninguém aprova o próprio lançamento (`approved_by <> created_by`);
- motivo obrigatório quando algo fica indisponível ou é cancelado.

---

## Pastas

```
database/
├── README.md
├── migrations/     scripts do Flyway (rodam em todos os ambientes)
├── seeds/          dados fictícios, só no perfil dev
├── diagrams/       PNG exportado do FigJam, com versão no nome
│   └── schemas/    um diagrama por schema
└── docs/           data-dictionary.md (especificação da modelagem de dados)
```

Os scripts de backup ficam em `infra/backup/`.

---
### Ordem das migrations

| Versão | Cria |
| --- | --- |
| V001 | Os 11 schemas |
| V002 | `companies` (company, department, job_position) |
| V003 | `users` |
| V004 | `files` + `company_setting` |
| V005 | `navigations.port` |
| V006 | `vessels` |
| V007 | O restante de `navigations` |
| V008 | `operations` |
| V009 | `communications` |
| V010 | `finances` |
| V011 | `payrolls` + chaves que se cruzam com `finances` |
| V012 | `audits` e `reports` |
| V013 | Carga das 46 ações e dos 6 perfis |

A ordem segue as chaves estrangeiras: uma tabela só é criada depois das que ela referencia.

### Como o back-end lê as migrations

O `pom.xml` (`backend/api`) copia as pastas para dentro do `.jar`:

```xml
<resource>
  <directory>../../database/migrations</directory>
  <targetPath>db/migration</targetPath>
</resource>
<resource>
  <directory>../../database/seeds</directory>
  <targetPath>db/seed</targetPath>
</resource>
```

Em desenvolvimento, os seeds entram pelo `application-dev.properties`:

```properties
spring.flyway.locations=classpath:db/migration,classpath:db/seed
```


