# Dicionário de dados — Costa Azul

Modelo **v2.5**: 11 schemas e 58 tabelas, no PostgreSQL 17.
A fonte oficial do diagrama é o [quadro FigJam diagrama-costa-azul](https://www.figma.com/board/P850Un5SoyzDmt3BIWR07Q/diagrama-costa-azul). Se este arquivo e o quadro divergirem, vale o quadro; corrija este arquivo no mesmo PR.

## Como ler este dicionário

Cada tabela tem uma linha dizendo o que guarda e uma tabela de colunas:

| Coluna da tabela | Significado |
| --- | --- |
| **Coluna** | Nome da coluna no banco |
| **Tipo** | Tipo do PostgreSQL |
| **Chave** | **PK** = chave primária · **FK** = chave estrangeira (→ tabela referenciada) · **UK** = valor único na tabela inteira · **UQ** = único dentro de um grupo (ex.: por empresa) |
| **Regra / observação** | Valores aceitos, restrições (CHECK) e para que a coluna serve |

Convenções:
- **(opcional)** numa FK quer dizer que a coluna aceita nulo. As demais FKs são obrigatórias.
- Valores separados por `|` são os únicos aceitos pela regra CHECK, por exemplo `ACTIVE | INACTIVE`.
- **sensível**: a API devolve o valor mascarado para quem não tem a ação `_SENSITIVE_READ`.
- **Colunas de controle**: para não repetir em toda tabela, `created_at`, `updated_at` (ambas `timestamptz`) e `version` (`int`) aparecem só na linha **Controle** de cada tabela. `version` é o controle de concorrência: se duas pessoas editam o mesmo registro, a segunda gravação é recusada (409).
- Toda PK é `uuid` com `DEFAULT gen_random_uuid()`.

## Índice

- [companies](#companies--empresa) — company · company_setting · department · job_position
- [users](#users--pessoas-e-acessos) — account · app_role · permission · role_permission · user_role · preferences · notification_preference · employee · employment_contract · employee_leave · employee_certification · employee_file · passenger · contact_phone · user_session · password_reset_token
- [vessels](#vessels--frota) — vessel · deck · cabin_category · cabin · area · vessel_certificate · vessel_file · vessel_position
- [navigations](#navigations--navegação) — port · route · route_stop · voyage · voyage_cabin_rate
- [operations](#operations--operações-a-bordo) — event · service · reservation · reservation_guest · cancellation_policy · maintenance · crew_assignment
- [communications](#communications--comunicação) — announcement · notification
- [finances](#finances--financeiro) — financial_partner · financial_category · financial_account · financial_entry · entry_file · financial_payment · payment_allocation · onboard_account · onboard_account_entry
- [payrolls](#payrolls--folha-de-pagamento) — pay_code · payroll_period · payroll_event · payroll_result
- [files, audits, reports](#files-audits-e-reports--apoio) — file_object · audit_log · generated_report

---

## companies — empresa

Guarda a companhia cliente do sistema e sua estrutura interna. Os principais cadastros apontam para `company`, e é essa ligação que impede uma companhia de ver os dados de outra.

### companies.company
Dados cadastrais da companhia: razão social, CNPJ, endereço, moeda, fuso horário, idioma padrão e situação.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_company | uuid | PK | |
| company_name | varchar(150) | | Razão social |
| tax_id | varchar(30) | UK | CNPJ |
| postal_code | varchar(20) | | CEP |
| street | varchar(200) | | |
| address_number | varchar(20) | | |
| address_complement | varchar(100) | | |
| neighborhood | varchar(100) | | |
| city | varchar(100) | | |
| state | varchar(100) | | |
| country | varchar(100) | | |
| default_currency | char(3) | | Moeda padrão, código ISO 4217 (ex.: BRL) |
| timezone | varchar(60) | | Fuso padrão (ex.: America/Sao_Paulo) |
| default_locale | varchar(20) | | Idioma padrão (ex.: pt-BR) |
| email | varchar(150) | | |
| phone | varchar(30) | | |
| website_url | varchar(500) | | |
| status | varchar(30) | | `ACTIVE \| INACTIVE` |

Controle: created_at, updated_at, version.

### companies.company_setting
Identidade visual e políticas de segurança da empresa. Uma linha por empresa.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_setting | uuid | PK | |
| id_company | uuid | UK, FK → companies.company | Uma configuração por empresa |
| brand_name | varchar(100) | | Nome exibido no sistema |
| id_logo_file | uuid | FK → files.file_object (opcional) | Logotipo |
| id_favicon_file | uuid | FK → files.file_object (opcional) | Ícone da aba do navegador |
| id_login_background_file | uuid | FK → files.file_object (opcional) | Fundo da tela de login |
| primary_color | char(7) | | Cor em hexadecimal (ex.: #1F4E79) |
| secondary_color | char(7) | | |
| accent_color | char(7) | | |
| font_family | varchar(100) | | |
| password_min_length | int | | Política de segurança: tamanho mínimo da senha |
| max_login_attempts | int | | Tentativas erradas antes de bloquear a conta |
| session_timeout_minutes | int | | Tempo de sessão sem uso |

Controle: created_at, updated_at, version.

### companies.department
Departamentos da empresa, como Hotelaria ou Máquinas.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_department | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| department_name | varchar(100) | UQ por empresa | |
| description | varchar(255) | | |

Controle: created_at, updated_at, version.

### companies.job_position
Cargos da empresa, como Comandante ou Camareiro. O cargo descreve a profissão e não libera nenhum acesso.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_position | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| position_name | varchar(100) | UQ por empresa | |

Controle: created_at, updated_at, version.

---

## users — pessoas e acessos

Separa três conceitos: **funcionário** (`employee`), quem trabalha na empresa, inclusive a tripulação; **passageiro** (`passenger`), quem viaja; e **conta** (`account`), o login. Só funcionário tem conta; nesta versão o passageiro não acessa o ERP. O que cada conta pode fazer vem dos perfis (`app_role`) e das ações (`permission`).

### users.account
Conta de acesso de um funcionário.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_user | uuid | PK | |
| id_employee | uuid | UK, FK → users.employee | Uma conta por funcionário; a empresa vem do funcionário |
| email | varchar(150) | UK | Único sem diferenciar maiúsculas (índice em `lower(email)`) |
| password_hash | varchar(255) | | Senha criptografada com BCrypt |
| status | varchar(30) | | `ACTIVE \| INACTIVE` |
| last_login_at | timestamptz | | Último acesso |
| failed_login_attempts | int | | Tentativas erradas seguidas; bloqueia ao atingir `max_login_attempts` |
| locked_until | timestamptz | | Conta bloqueada até este instante |
| password_changed_at | timestamptz | | Última troca de senha |

Controle: created_at, updated_at, version.

### users.app_role
Os 6 perfis de acesso do ERP: COMPANY_ADMIN, FLEET_TRIP_MANAGER, HR_MANAGER, FINANCE_MANAGER, OPERATIONS_MANAGER e AUDITOR.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_role | uuid | PK | |
| role_name | varchar(50) | UK | Nome do perfil |
| description | varchar(255) | | |

Controle: created_at, updated_at, version.

### users.permission
As 46 ações do sistema, no formato RECURSO_VERBO.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_permission | uuid | PK | |
| permission_name | varchar(60) | UK | Ex.: `VESSEL_WRITE`; igual ao enum `Permission` do back-end |
| description | varchar(200) | | |

Controle: created_at, updated_at, version.

### users.role_permission
Quais ações fazem parte de cada perfil. Preenchida por migration.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_role | uuid | PK, FK → users.app_role | |
| id_permission | uuid | PK, FK → users.permission | |

Controle: created_at.

### users.user_role
Quais perfis cada conta tem e quem os deu.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_user_role | uuid | PK | |
| id_user | uuid | FK → users.account | Quem recebe o perfil |
| id_role | uuid | FK → users.app_role | |
| assigned_by | uuid | FK → users.account (opcional) | Quem deu o perfil; CHECK `assigned_by <> id_user` (ninguém se dá perfil) |
| assigned_at | timestamptz | | |

### users.preferences
Preferências de tela de cada usuário. Uma linha por conta.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_preferences | uuid | PK | |
| id_user | uuid | UK, FK → users.account | |
| language | varchar(10) | | `pt-BR \| en-US \| es-ES` |
| theme | varchar(10) | | `LIGHT \| DARK \| SYSTEM` |
| timezone | varchar(60) | | Nulo = usa o fuso da empresa |
| font_scale | numeric(3,2) | | Tamanho da fonte (ex.: 1.00, 1.25) |
| reduce_motion | boolean | | Reduz animações |
| start_page | varchar(50) | | Tela que abre após o login |
| table_density | varchar(20) | | `COMPACT \| COMFORTABLE` |
| page_size | int | | Itens por página nas tabelas |

Controle: created_at, updated_at, version.

### users.notification_preference
Quais tipos de aviso o usuário quer receber, e por qual canal.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_user | uuid | PK, FK → users.account | |
| event_type | varchar(50) | PK | Tipo de aviso |
| channel | varchar(20) | PK | `IN_APP \| EMAIL` |
| is_enabled | boolean | | |

Controle: updated_at.

### users.employee
Funcionário da empresa. **Tripulante também é funcionário**: o que o torna tripulante é estar escalado numa viagem (`operations.crew_assignment`).

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_employee | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| id_department | uuid | FK → companies.department | |
| id_position | uuid | FK → companies.job_position | Cargo |
| employee_code | varchar(50) | UQ por empresa | Matrícula |
| full_name | varchar(150) | | |
| document_type | varchar(30) | | Ex.: CPF, passaporte |
| document_number | varchar(50) | | **sensível** |
| birth_date | date | | |
| nationality | varchar(80) | | |
| professional_email | varchar(150) | | |
| emergency_contact_name | varchar(150) | | **sensível** |
| emergency_contact_phone | varchar(30) | | **sensível** |
| status | varchar(30) | | Situação do funcionário |
| hired_on | date | | Admissão |
| terminated_on | date | | Desligamento |

Controle: created_at, updated_at, version.

### users.employment_contract
Contratos de trabalho do funcionário.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_contract | uuid | PK | |
| id_employee | uuid | FK → users.employee | |
| contract_type | varchar(30) | | `CLT \| TEMPORARY \| FOREIGN \| AGENCY` |
| base_salary | numeric(15,2) | | **sensível** |
| currency_code | char(3) | | ISO 4217 |
| weekly_hours | int | | Carga horária semanal |
| starts_on | date | | Início da vigência |
| ends_on | date | | Nulo = contrato vigente |

Controle: created_at, updated_at, version.

### users.employee_leave
Férias, licenças e afastamentos.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_leave | uuid | PK | |
| id_employee | uuid | FK → users.employee | |
| leave_type | varchar(30) | | `VACATION \| SICK \| OTHER` |
| starts_on | date | | |
| ends_on | date | | CHECK `ends_on >= starts_on` |
| status | varchar(20) | | |
| approved_by | uuid | FK → users.account (opcional) | Quem aprovou |
| notes | text | | |

Controle: created_at, updated_at, version.

### users.employee_certification
Certificações obrigatórias da tripulação.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_certification | uuid | PK | |
| id_employee | uuid | FK → users.employee | |
| id_file | uuid | FK → files.file_object (opcional) | Cópia digitalizada |
| certification_type | varchar(50) | | Ex.: STCW, exame médico |
| certification_number | varchar(100) | | |
| issued_on | date | | Emissão |
| expires_on | date | | Validade |

Controle: created_at, updated_at, version.

### users.employee_file
Liga documentos digitalizados ao funcionário.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_employee_file | uuid | PK | |
| id_file | uuid | UK, FK → files.file_object | Cada arquivo pertence a um só vínculo |
| id_employee | uuid | FK → users.employee | |
| document_type | varchar(50) | | |

Controle: created_at.

### users.passenger
Passageiro. Não tem login; a equipe do ERP cadastra e gerencia os dados.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_passenger | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| full_name | varchar(150) | | |
| document_type | varchar(30) | | |
| document_number | varchar(50) | | **sensível** |
| document_country | char(2) | | País emissor (ISO 3166, ex.: BR) |
| document_expires_on | date | | Validade do documento, conferida no embarque |
| gender | varchar(20) | | Exigido no manifesto de embarque |
| birth_date | date | | |
| nationality | varchar(80) | | |
| email | varchar(150) | | |
| dietary_restrictions | varchar(255) | | **sensível** |
| emergency_contact_name | varchar(150) | | **sensível** |
| emergency_contact_phone | varchar(30) | | **sensível** |
| emergency_contact_relationship | varchar(50) | | Parentesco |
| status | varchar(30) | | |
| privacy_consent_at | timestamptz | | Quando deu o consentimento (LGPD) |
| anonymized_at | timestamptz | | Quando os dados pessoais foram apagados a pedido (LGPD) |

Controle: created_at, updated_at, version.

### users.contact_phone
Telefones de funcionários ou passageiros.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_contact_phone | uuid | PK | |
| id_employee | uuid | FK → users.employee (opcional) | |
| id_passenger | uuid | FK → users.passenger (opcional) | CHECK: exatamente um dono (funcionário **ou** passageiro) |
| phone_number | varchar(30) | | |
| phone_type | varchar(30) | | Ex.: celular, residencial |
| is_primary | boolean | | Telefone principal |

Controle: created_at, updated_at, version.

### users.user_session (opcional)
Sessões abertas, para encerrar um acesso antes do prazo.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_session | uuid | PK | |
| id_user | uuid | FK → users.account | |
| refresh_token_hash | varchar(255) | UK | Guarda só o hash, nunca o token |
| ip_address | inet | | |
| user_agent | text | | Navegador usado |
| created_at | timestamptz | | |
| expires_at | timestamptz | | |
| revoked_at | timestamptz | | Quando a sessão foi encerrada |

### users.password_reset_token (opcional)
Pedidos de redefinição de senha.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_reset | uuid | PK | |
| id_user | uuid | FK → users.account | |
| token_hash | varchar(255) | UK | Guarda só o hash do código |
| expires_at | timestamptz | | |
| used_at | timestamptz | | Código só vale uma vez |
| created_at | timestamptz | | |

---

## vessels — frota

Descreve cada navio e sua estrutura física: o navio tem conveses, e cada convés tem cabines e áreas. A categoria de cabine agrupa cabines equivalentes e é a base do preço. Navio, convés, cabine e área usam `operational_status`, e `UNAVAILABLE` exige `status_reason`.

### vessels.vessel
O navio.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_vessel | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| id_home_port | uuid | FK → navigations.port (opcional) | Porto base |
| id_manager | uuid | FK → users.employee (opcional) | Gestor responsável |
| vessel_name | varchar(150) | | |
| imo_number | varchar(7) | UK | Número IMO (identificação internacional do navio) |
| national_registration_number | varchar(150) | UK | Registro nacional |
| flag | varchar(150) | | Bandeira |
| year_built | smallint | | Ano de construção |
| shipyard | varchar(150) | | Estaleiro |
| gross_tonnage | numeric(10,2) | | Arqueação bruta |
| deadweight_tonnage | numeric(10,2) | | Porte bruto |
| length_overall | numeric(7,2) | | Comprimento total (m) |
| max_beam | numeric(6,2) | | Boca máxima (m) |
| operating_draft | numeric(5,2) | | Calado operacional (m) |
| max_service_speed | numeric(4,1) | | Velocidade máxima (nós) |
| main_propulsion | varchar(150) | | Propulsão principal |
| max_passenger_capacity | int | | |
| max_crew_capacity | int | | |
| lifeboat_total_capacity | int | | Capacidade dos botes salva-vidas |
| classification_society | varchar(150) | | Sociedade classificadora |
| operational_email | varchar(255) | | |
| operational_status | varchar(30) | | `ACTIVE \| INACTIVE \| MAINTENANCE \| DRY_DOCK \| UNAVAILABLE` |
| status_reason | text | | Obrigatório se `UNAVAILABLE` |

Controle: created_at, updated_at, version.
Exclusão: com conveses ligados, o navio não pode ser apagado (`RESTRICT`); ele passa para `INACTIVE`.

### vessels.deck
Conveses do navio.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_deck | uuid | PK | |
| id_vessel | uuid | FK → vessels.vessel | `ON DELETE RESTRICT` |
| deck_number | int | UQ por navio | |
| deck_name | varchar(100) | | |
| deck_category | varchar(30) | | `PASSENGER \| CREW \| TECHNICAL \| MIXED` |
| description | text | | |
| operational_status | varchar(30) | | `ACTIVE \| INACTIVE \| MAINTENANCE \| UNAVAILABLE` |
| status_reason | text | | Obrigatório se `UNAVAILABLE` |

Controle: created_at, updated_at, version.

### vessels.cabin_category
Categorias de cabine da empresa, como interna, varanda ou suíte.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_cabin_category | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| category_code | varchar(30) | UQ por empresa | |
| category_name | varchar(100) | | |
| description | text | | |
| status | varchar(20) | | |

Controle: created_at, updated_at, version.

### vessels.cabin
Cabines de cada convés. O preço não fica aqui: vem da categoria em cada viagem (`navigations.voyage_cabin_rate`).

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_cabin | uuid | PK | |
| id_deck | uuid | FK → vessels.deck | `ON DELETE RESTRICT` |
| id_cabin_category | uuid | FK → vessels.cabin_category | |
| cabin_number | varchar(50) | UQ por convés | |
| guest_capacity | int | | Número de hóspedes |
| area_m2 | numeric(8,2) | | |
| balcony_area_m2 | numeric(8,2) | | |
| is_accessible | boolean | | Adaptada para acessibilidade |
| is_bookable | boolean | | Pode ser vendida |
| operational_status | varchar(30) | | `ACTIVE \| INACTIVE \| MAINTENANCE \| UNAVAILABLE` |
| status_reason | text | | Obrigatório se `UNAVAILABLE` |

Controle: created_at, updated_at, version.

### vessels.area
Espaços do navio, como restaurantes, teatros e piscinas.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_area | uuid | PK | |
| id_deck | uuid | FK → vessels.deck | `ON DELETE RESTRICT` |
| area_name | varchar(150) | | |
| area_category | varchar(50) | | |
| description | text | | |
| capacity | int | | |
| opening_time | time | | Hora local do navio |
| closing_time | time | | |
| min_age | int | | Idade mínima |
| max_age | int | | Idade máxima |
| dress_code | varchar(100) | | Traje exigido |
| operational_status | varchar(30) | | `ACTIVE \| INACTIVE \| MAINTENANCE \| UNAVAILABLE` |
| status_reason | text | | Obrigatório se `UNAVAILABLE` |

Controle: created_at, updated_at, version.

### vessels.vessel_certificate
Certificados do navio.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_certificate | uuid | PK | |
| id_vessel | uuid | FK → vessels.vessel | |
| id_file | uuid | FK → files.file_object (opcional) | Cópia digitalizada |
| certificate_type | varchar(50) | | Ex.: ISM, SOLAS, MLC |
| certificate_number | varchar(100) | | |
| issuing_authority | varchar(150) | | Órgão emissor |
| issued_on | date | | |
| expires_on | date | | |

Controle: created_at, updated_at, version.

### vessels.vessel_file
Liga fotos e documentos ao navio, a uma cabine ou a uma área.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_vessel_file | uuid | PK | |
| id_file | uuid | UK, FK → files.file_object | |
| id_vessel | uuid | FK → vessels.vessel | |
| id_cabin | uuid | FK → vessels.cabin (opcional) | Preenchido quando a foto é de uma cabine |
| id_area | uuid | FK → vessels.area (opcional) | Preenchido quando a foto é de uma área |
| file_category | varchar(20) | | `DOCUMENT \| PHOTO` |
| document_type | varchar(50) | | |
| is_primary | boolean | | Foto principal |

Controle: created_at.

### vessels.vessel_position
Histórico de posição do navio, usado no mapa em tempo real. A fonte ainda será definida.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_position | uuid | PK | |
| id_vessel | uuid | FK → vessels.vessel | |
| recorded_at | timestamptz | | Quando a posição foi medida; índice em `(id_vessel, recorded_at)` |
| latitude | numeric(9,6) | | |
| longitude | numeric(9,6) | | |
| speed_knots | numeric(5,2) | | Velocidade (nós) |
| course_degrees | numeric(5,2) | | Rumo |
| heading_degrees | numeric(5,2) | | Proa |
| source | varchar(20) | | `AIS \| GPS \| MANUAL` |
| received_at | timestamptz | | Quando o sistema recebeu |

---

## navigations — navegação

A **rota** é o roteiro reutilizável, com as paradas em ordem em cada porto. A **viagem** é uma saída real dessa rota, num navio, com datas, capacidade e preço por categoria de cabine. A viagem não guarda a empresa: ela vem do navio.

### navigations.port
Portos usados pela empresa.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_port | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| port_name | varchar(150) | UQ por empresa | |
| city | varchar(100) | | |
| country_code | char(2) | | ISO 3166 (ex.: BR) |
| timezone | varchar(60) | | Fuso do porto |
| latitude | numeric(9,6) | | |
| longitude | numeric(9,6) | | |
| status | varchar(30) | | |

Controle: created_at, updated_at, version.

### navigations.route
Roteiro reutilizável, como "Mediterrâneo 7 noites".

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_route | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| route_code | varchar(50) | UQ por empresa | |
| route_name | varchar(150) | | |
| description | text | | |
| duration_days | int | | |
| cruise_type | varchar(80) | | |
| status | varchar(30) | | |

Controle: created_at, updated_at, version.

### navigations.route_stop
Paradas da rota, em ordem.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_route_stop | uuid | PK | |
| id_route | uuid | FK → navigations.route | |
| id_port | uuid | FK → navigations.port | |
| stop_sequence | int | UQ por rota | Ordem da parada |
| arrival_day_offset | int | | Dia da chegada contado do início (0 = primeiro dia) |
| arrival_time | time | | Hora local do porto |
| departure_day_offset | int | | |
| departure_time | time | | |
| notes | text | | |

Controle: created_at, updated_at, version.

### navigations.voyage
Uma saída real de uma rota, num navio.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_voyage | uuid | PK | |
| id_route | uuid | FK → navigations.route | |
| id_vessel | uuid | FK → vessels.vessel | A empresa da viagem vem do navio |
| voyage_code | varchar(50) | UQ por navio | |
| voyage_name | varchar(150) | | |
| starts_at | timestamptz | | |
| ends_at | timestamptz | | CHECK `ends_at > starts_at` |
| passenger_capacity | int | | CHECK `> 0` |
| status | varchar(30) | | `PLANNED \| IN_PROGRESS \| CLOSED \| CANCELLED` |
| cancellation_reason | text | | Obrigatório se `CANCELLED` |
| cancelled_at | timestamptz | | |

Controle: created_at, updated_at, version.

### navigations.voyage_cabin_rate
Preço de cada categoria de cabine numa viagem. Há um único preço por categoria em cada viagem.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_rate | uuid | PK | |
| id_voyage | uuid | FK → navigations.voyage | |
| id_cabin_category | uuid | FK → vessels.cabin_category | UQ `(id_voyage, id_cabin_category)` |
| price | numeric(15,2) | | |
| currency_code | char(3) | | ISO 4217 |

---

## operations — operações a bordo

A **reserva** pertence a um passageiro titular, numa viagem, e se refere a exatamente um item: cabine, evento ou serviço. O schema também controla manutenções e a escala da tripulação.

### operations.event
Atividades a bordo (numa área) ou em terra (numa parada da rota).

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_event | uuid | PK | |
| id_voyage | uuid | FK → navigations.voyage | |
| id_area | uuid | FK → vessels.area (opcional) | Evento a bordo |
| id_route_stop | uuid | FK → navigations.route_stop (opcional) | Evento em terra (excursão) |
| event_title | varchar(150) | | |
| description | text | | |
| event_category | varchar(80) | | |
| capacity | int | | |
| starts_at | timestamptz | | |
| ends_at | timestamptz | | |
| price | numeric(15,2) | | |
| currency_code | char(3) | | |
| status | varchar(30) | | |
| cancellation_reason | text | | Obrigatório se `CANCELLED` |
| cancelled_at | timestamptz | | |

Controle: created_at, updated_at, version.

### operations.service
Serviços oferecidos numa área, como spa.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_service | uuid | PK | |
| id_area | uuid | FK → vessels.area | |
| service_name | varchar(150) | | |
| description | text | | |
| unit_price | numeric(15,2) | | |
| currency_code | char(3) | | |
| duration_minutes | int | | |
| capacity | int | | |
| status | varchar(30) | | |

Controle: created_at, updated_at, version.

### operations.reservation
Reserva feita por um passageiro titular.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_reservation | uuid | PK | |
| id_passenger | uuid | FK → users.passenger | Titular |
| id_voyage | uuid | FK → navigations.voyage | |
| id_event | uuid | FK → operations.event (opcional) | |
| id_service | uuid | FK → operations.service (opcional) | |
| id_cabin | uuid | FK → vessels.cabin (opcional) | CHECK: exatamente um item (cabine, evento ou serviço). Único parcial: uma reserva não cancelada por cabine em cada viagem |
| id_cancellation_policy | uuid | FK → operations.cancellation_policy (opcional) | |
| id_agency | uuid | FK → finances.financial_partner (opcional) | Agência que vendeu |
| commission_percent | numeric(5,2) | | Comissão da agência |
| starts_at | timestamptz | | |
| ends_at | timestamptz | | |
| reserved_at | timestamptz | | |
| guest_count | int | | Vagas reservadas; em cabine, igual ao número de `reservation_guest` |
| unit_price | numeric(15,2) | | Preço no momento da reserva |
| total_amount | numeric(15,2) | | |
| currency_code | char(3) | | |
| status | varchar(30) | | `CONFIRMED \| WAITLIST \| CANCELLED \| COMPLETED` |
| waitlist_position | int | | Posição na lista de espera |
| cancellation_reason | text | | Obrigatório se `CANCELLED` |
| cancelled_at | timestamptz | | |

Controle: created_at, updated_at, version.

### operations.reservation_guest
Quem ocupa a reserva: o titular e os acompanhantes.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_reservation | uuid | PK, FK → operations.reservation | |
| id_passenger | uuid | PK, FK → users.passenger | |
| is_primary | boolean | | Titular |

Controle: created_at.

### operations.cancellation_policy
Multa de cancelamento por antecedência.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_policy | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| policy_name | varchar(100) | | |
| applies_to | varchar(20) | | `CABIN \| EVENT \| SERVICE` |
| days_before_from | int | | Início da faixa (dias antes) |
| days_before_to | int | | Fim da faixa |
| penalty_percent | numeric(5,2) | | Percentual de multa |
| status | varchar(20) | | |

Controle: created_at, updated_at, version.

### operations.maintenance
Manutenções preventivas e corretivas.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_maintenance | uuid | PK | |
| id_vessel | uuid | FK → vessels.vessel | Obrigatório |
| id_deck | uuid | FK → vessels.deck (opcional) | |
| id_cabin | uuid | FK → vessels.cabin (opcional) | |
| id_area | uuid | FK → vessels.area (opcional) | |
| title | varchar(150) | | |
| description | text | | |
| maintenance_type | varchar(50) | | `PREVENTIVE \| CORRECTIVE` |
| priority | varchar(20) | | |
| status | varchar(30) | | |
| scheduled_start_at | timestamptz | | |
| scheduled_end_at | timestamptz | | |
| completed_at | timestamptz | | |
| reported_by | uuid | FK → users.account | Quem abriu |
| assigned_to | uuid | FK → users.employee (opcional) | Responsável |
| cost_amount | numeric(15,2) | | |
| currency_code | char(3) | | |

Controle: created_at, updated_at, version.

### operations.crew_assignment
Escala da tripulação: qual funcionário vai em qual viagem, em qual função.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_crew_assignment | uuid | PK | |
| id_voyage | uuid | FK → navigations.voyage | |
| id_employee | uuid | FK → users.employee | |
| id_cabin | uuid | FK → vessels.cabin (opcional) | Cabine do tripulante; lotação conferida no service |
| assignment_role | varchar(80) | | Função a bordo |
| embarkation_at | timestamptz | | |
| disembarkation_at | timestamptz | | CHECK `> embarkation_at` |
| status | varchar(30) | | |

Controle: created_at, updated_at, version.

---

## communications — comunicação

O **aviso** é geral ou de uma viagem; a **notificação** vai para um único destinatário.

### communications.announcement
Avisos da empresa.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_announcement | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| id_voyage | uuid | FK → navigations.voyage (opcional) | Nulo = aviso geral |
| title | varchar(200) | | |
| message | text | | |
| announcement_type | varchar(50) | | |
| target_audience | varchar(50) | | Público-alvo |
| priority | varchar(20) | | |
| status | varchar(30) | | |
| published_at | timestamptz | | |
| expires_at | timestamptz | | |
| created_by | uuid | FK → users.account | |

Controle: created_at, updated_at, version.

### communications.notification
Mensagem para um único destinatário.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_notification | uuid | PK | |
| id_user | uuid | FK → users.account (opcional) | |
| id_passenger | uuid | FK → users.passenger (opcional) | Para os apps futuros. CHECK: exatamente um destinatário |
| id_announcement | uuid | FK → communications.announcement (opcional) | Origem |
| id_voyage | uuid | FK → navigations.voyage (opcional) | Origem |
| id_area | uuid | FK → vessels.area (opcional) | Origem |
| notification_type | varchar(30) | | |
| title | varchar(200) | | |
| message | text | | |
| severity_level | varchar(20) | | |
| channel | varchar(30) | | |
| delivery_status | varchar(30) | | |
| sent_at | timestamptz | | |
| read_at | timestamptz | | |
| resolved_at | timestamptz | | |
| created_by | uuid | FK → users.account | |

Controle: created_at, updated_at, version.

---

## finances — financeiro

Três ideias: o **lançamento** (`financial_entry`) é cada parcela a pagar ou a receber; o **pagamento** (`financial_payment`) é o dinheiro que entrou ou saiu; a **alocação** (`payment_allocation`) diz quanto de cada pagamento quitou cada lançamento. A **conta de bordo** registra o consumo na viagem e, ao fechar, vira lançamento. O fluxo de caixa é calculado dos pagamentos, sem tabela própria.

### finances.financial_partner
Clientes, fornecedores e agências.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_partner | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| id_passenger | uuid | UK, FK → users.passenger (opcional) | Quando o cliente é um passageiro |
| partner_type | varchar(20) | | `CUSTOMER \| SUPPLIER \| AGENCY \| BOTH` |
| legal_name | varchar(150) | | Razão social ou nome |
| trade_name | varchar(150) | | Nome fantasia |
| tax_id | varchar(30) | | CPF ou CNPJ |
| email | varchar(150) | | |
| phone | varchar(30) | | |
| status | varchar(20) | | |

Controle: created_at, updated_at, version.

### finances.financial_category
Categorias de receita e despesa, em níveis.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_category | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| id_parent_category | uuid | FK → finances.financial_category (opcional) | Categoria-mãe |
| name | varchar(100) | | |
| category_type | varchar(20) | | `REVENUE \| EXPENSE` |
| description | text | | |
| status | varchar(20) | | |

Controle: created_at, updated_at, version.

### finances.financial_account
Caixas, contas bancárias e meios de pagamento on-line.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_financial_account | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| name | varchar(100) | | |
| account_type | varchar(20) | | `CASH \| BANK \| GATEWAY` |
| currency_code | char(3) | | |
| bank_name | varchar(100) | | |
| branch_number | varchar(20) | | Agência |
| account_number | varchar(30) | | **sensível** |
| opening_balance | numeric(15,2) | | Saldo inicial |
| status | varchar(20) | | |

Controle: created_at, updated_at, version.

### finances.financial_entry
Cada parcela a receber ou a pagar.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_entry | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| id_partner | uuid | FK → finances.financial_partner (opcional) | Cliente ou fornecedor |
| id_category | uuid | FK → finances.financial_category | |
| id_voyage | uuid | FK → navigations.voyage (opcional) | Centro de resultado |
| id_vessel | uuid | FK → vessels.vessel (opcional) | Centro de custo |
| id_department | uuid | FK → companies.department (opcional) | Centro de custo |
| id_reservation | uuid | FK → operations.reservation (opcional) | Origem: reserva |
| id_onboard_account | uuid | FK → finances.onboard_account (opcional) | Origem: conta de bordo |
| id_payroll_period | uuid | FK → payrolls.payroll_period (opcional) | Origem: encargos da folha |
| direction | varchar(20) | | `RECEIVABLE \| PAYABLE` |
| document_number | varchar(50) | | Agrupa as parcelas da mesma nota |
| installment_number | int | | Número da parcela. UQ `(id_company, id_partner, direction, document_number, installment_number)` |
| description | varchar(255) | | |
| amount | numeric(15,2) | | CHECK `> 0` |
| currency_code | char(3) | | |
| exchange_rate | numeric(18,8) | | Câmbio para a moeda da empresa |
| competence_date | date | | Mês de competência (DRE) |
| due_on | date | | Vencimento |
| status | varchar(20) | | `OPEN \| PARTIAL \| PAID \| CANCELLED`; calculado a partir das alocações |
| cancellation_reason | text | | Obrigatório se `CANCELLED` |
| approved_by | uuid | FK → users.account (opcional) | CHECK `approved_by <> created_by` (ninguém aprova o próprio) |
| approved_at | timestamptz | | |
| created_by | uuid | FK → users.account | |

Controle: created_at, updated_at, version.

### finances.entry_file
Liga notas fiscais e comprovantes ao lançamento.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_entry_file | uuid | PK | |
| id_file | uuid | UK, FK → files.file_object | |
| id_entry | uuid | FK → finances.financial_entry | |
| attachment_type | varchar(30) | | `INVOICE \| RECEIPT \| OTHER` |

Controle: created_at.

### finances.financial_payment
Cada entrada ou saída de dinheiro numa conta. Um estorno é um novo pagamento que aponta para o original; uma transferência são dois pagamentos (saída e entrada) com o mesmo `transfer_group`.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_payment | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| id_financial_account | uuid | FK → finances.financial_account | Conta movimentada |
| id_reversed_payment | uuid | FK → finances.financial_payment (opcional) | Preenchido no estorno |
| payment_type | varchar(10) | | `IN \| OUT` |
| payment_method | varchar(30) | | `PIX \| CARD \| BOLETO \| CASH \| TRANSFER` |
| paid_at | timestamptz | | |
| amount | numeric(15,2) | | |
| interest_amount | numeric(15,2) | | Juros |
| fine_amount | numeric(15,2) | | Multa |
| discount_amount | numeric(15,2) | | Desconto |
| currency_code | char(3) | | |
| reference | varchar(100) | | Código do banco ou gateway |
| transfer_group | uuid | | Liga a saída e a entrada de uma transferência |
| reversal_reason | text | | Obrigatório no estorno |
| reconciled_at | timestamptz | | Conciliação manual com o extrato |
| created_by | uuid | FK → users.account | |

Controle: created_at.

### finances.payment_allocation
Quanto de cada pagamento quitou cada lançamento. Permite pagar uma parcela aos poucos ou várias de uma vez.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_allocation | uuid | PK | |
| id_payment | uuid | FK → finances.financial_payment | |
| id_entry | uuid | FK → finances.financial_entry | |
| allocated_amount | numeric(15,2) | | CHECK `> 0` |

Controle: created_at.

### finances.onboard_account
Conta de consumo de um passageiro ou tripulante durante a viagem.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_onboard_account | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| id_passenger | uuid | FK → users.passenger (opcional) | |
| id_employee | uuid | FK → users.employee (opcional) | CHECK: exatamente um titular (passageiro **ou** tripulante) |
| id_voyage | uuid | FK → navigations.voyage | |
| opened_at | timestamptz | | |
| closed_at | timestamptz | | |
| status | varchar(20) | | `OPEN \| CLOSED` |

Controle: created_at, updated_at, version.

### finances.onboard_account_entry
Cada consumo ou crédito lançado na conta de bordo.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_account_entry | uuid | PK | |
| id_onboard_account | uuid | FK → finances.onboard_account | |
| id_service | uuid | FK → operations.service (opcional) | Serviço consumido |
| id_reservation | uuid | FK → operations.reservation (opcional) | Reserva cobrada |
| entry_type | varchar(20) | | `CHARGE \| CREDIT` |
| description | varchar(255) | | |
| amount | numeric(15,2) | | |
| currency_code | char(3) | | |
| occurred_at | timestamptz | | |
| status | varchar(20) | | |

---

## payrolls — folha de pagamento

O ERP prepara a folha: o RH lança os eventos do mês e fecha a competência. O cálculo de impostos e encargos é feito por um sistema externo, e o resultado vira contas a pagar no financeiro.

### payrolls.pay_code
Rubricas da folha.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_pay_code | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| id_category | uuid | FK → finances.financial_category (opcional) | Categoria contábil |
| code | varchar(20) | UQ por empresa | |
| description | varchar(150) | | |
| nature | varchar(20) | | `EARNING \| DEDUCTION` (provento ou desconto) |
| is_active | boolean | | |

Controle: created_at, updated_at, version.

### payrolls.payroll_period
Competência mensal da folha.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_period | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| competence_month | date | UQ por empresa | Sempre o 1º dia do mês |
| status | varchar(20) | | `OPEN \| SENT \| CLOSED`; fechada não aceita eventos novos |
| closed_by | uuid | FK → users.account (opcional) | |
| closed_at | timestamptz | | |

Controle: created_at, updated_at, version.

### payrolls.payroll_event
Horas extras, adicionais, faltas e descontos lançados pelo RH.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_payroll_event | uuid | PK | |
| id_period | uuid | FK → payrolls.payroll_period | |
| id_employee | uuid | FK → users.employee | |
| id_pay_code | uuid | FK → payrolls.pay_code | |
| id_voyage | uuid | FK → navigations.voyage (opcional) | Viagem que originou o evento |
| id_onboard_account | uuid | FK → finances.onboard_account (opcional) | Desconto de consumo a bordo |
| quantity | numeric(10,2) | | Ex.: horas |
| amount | numeric(15,2) | | |
| notes | text | | |
| created_by | uuid | FK → users.account | |

Controle: created_at.

### payrolls.payroll_result
Resultado de cada funcionário na competência, vindo do sistema de cálculo.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_payroll_result | uuid | PK | |
| id_period | uuid | FK → payrolls.payroll_period | |
| id_employee | uuid | FK → users.employee | UQ com `id_period` (um resultado por pessoa no mês) |
| id_entry | uuid | FK → finances.financial_entry (opcional) | Conta a pagar gerada |
| gross_amount | numeric(15,2) | | Bruto; **sensível** |
| deductions_amount | numeric(15,2) | | Descontos |
| net_amount | numeric(15,2) | | Líquido |
| employer_charges_amount | numeric(15,2) | | Encargos da empresa |
| currency_code | char(3) | | |
| imported_at | timestamptz | | Quando veio do sistema de folha |

---

## files, audits e reports — apoio

Tabelas usadas por todos os módulos.

### files.file_object
Metadados de cada arquivo. O arquivo em si fica no armazenamento de objetos (MinIO ou S3).

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_file | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| storage_key | varchar(500) | UK | Caminho do arquivo no MinIO/S3 |
| original_name | varchar(255) | | Nome do arquivo enviado |
| mime_type | varchar(150) | | Ex.: image/png, application/pdf |
| file_size_bytes | bigint | | |
| checksum_sha256 | char(64) | | Confere se o arquivo não foi alterado |
| uploaded_by | uuid | FK → users.account | |
| uploaded_at | timestamptz | | |
| deleted_at | timestamptz | | Exclusão lógica |

### audits.audit_log
Registro de cada ação. Só recebe inclusões: nada aqui é alterado ou apagado.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_audit_log | uuid | PK | |
| id_company | uuid | FK → companies.company (opcional) | |
| id_user | uuid | FK → users.account (opcional) | Nulo em ação do sistema |
| action | varchar(80) | | Ex.: `VESSEL_WRITE` |
| entity_schema | varchar(60) | | Schema do registro afetado |
| entity_name | varchar(100) | | Tabela do registro afetado |
| entity_id | uuid | | Id do registro afetado |
| old_values | jsonb | | Valores antes |
| new_values | jsonb | | Valores depois |
| ip_address | inet | | |
| user_agent | text | | |
| occurred_at | timestamptz | | |

### reports.generated_report
Relatórios pedidos pelos usuários.

| Coluna | Tipo | Chave | Regra / observação |
| --- | --- | --- | --- |
| id_generated_report | uuid | PK | |
| id_company | uuid | FK → companies.company | |
| requested_by | uuid | FK → users.account | |
| id_file | uuid | FK → files.file_object (opcional) | Arquivo gerado |
| report_type | varchar(80) | | |
| parameters | jsonb | | Filtros usados |
| status | varchar(30) | | Situação da geração |
| generated_at | timestamptz | | |
| expires_at | timestamptz | | Até quando o arquivo fica disponível |

Controle: created_at, updated_at, version.
