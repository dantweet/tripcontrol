# Rascunho de Design — Área "Milhas e Pontos" do Trip Control

> Documento conceitual (sem código). Baseado nas conclusões de [analise-oktoplus.md](analise-oktoplus.md). Preserva integralmente a arquitetura atual do Trip Control: Kotlin, Jetpack Compose, MVVM, Repository, Room, DataStore, Hilt, Coroutines, Navigation Compose, Cloud Run, Google Drive App Folder, autenticação Google, notificações locais.
>
> Premissa de segurança adotada (ver seção 21 do relatório anterior): **nenhuma automação de login nos sites/apps dos programas de fidelidade**. O usuário é sempre quem informa o saldo ou autoriza a origem do dado (entrada manual hoje; API oficial no futuro, se/quando houver parceria).

---

## 1. Visão geral da arquitetura

```
UI (Compose)
  ↓
LoyaltyViewModel
  ↓
LoyaltyRepository
  ├── Room (fonte de verdade local: LoyaltyProgramEntity, LoyaltyAccountEntity, LoyaltyBalanceEntity, LoyaltyTransactionEntity)
  ├── DataStore (preferências leves: ordenação favorita, última sincronização geral, flags de onboarding)
  ├── LoyaltyProvider (interface)
  │     ├── ManualEntryProvider        → usuário digita o saldo (1º incremento, sempre disponível)
  │     └── OfficialApiProvider        → quando houver API/parceria oficial de um programa (via Cloud Run)
  └── Google Drive App Folder (backup/sincronização entre dispositivos do próprio usuário, como já ocorre com os demais dados do Trip Control)
```

Esse desenho segue o mesmo padrão Repository + fonte local (Room) + fonte remota opcional que o Trip Control já usa em outras áreas, apenas introduzindo a abstração `LoyaltyProvider` para isolar "como o saldo chegou" da "forma como o saldo é mostrado".

---

## 2. Entidades (modelo de dados)

### 2.1 `LoyaltyProgram` — catálogo de programas conhecidos
Representa um programa de fidelidade que o Trip Control conhece (Smiles, LATAM Pass, TudoAzul, Livelo, etc.), independente de o usuário tê-lo conectado ou não.

| Campo | Tipo (conceitual) | Descrição |
|---|---|---|
| `id` | identificador estável (ex.: `"smiles"`, `"latam_pass"`, `"tudoazul"`, `"livelo"`) | Chave interna do Trip Control — **não** depende de nenhum ID externo de terceiro |
| `nome` | texto | Nome de exibição ("Smiles", "LATAM Pass"...) |
| `categoria` | enum | `AEREO`, `CARTAO`, `VAREJO`, `BANCARIO`, `OUTRO` |
| `corPrimaria` / `logoResource` | cor / referência de recurso local | Identidade visual — **ícones/logos próprios do Trip Control**, nunca extraídos de apps de terceiros (ver seção "O que não pode ser reproduzido" do relatório anterior) |
| `unidadeMoeda` | enum | `MILHAS`, `PONTOS` |
| `fonteSuportada` | enum | `MANUAL`, `API_OFICIAL` (indica quais `LoyaltyProvider` aquele programa aceita) |
| `urlConsultaOficial` | texto (opcional) | Link para o app/site oficial do programa, para o usuário abrir e consultar manualmente |

### 2.2 `LoyaltyAccount` — conta do usuário vinculada a um programa
Representa a ligação do usuário a um `LoyaltyProgram` específico (ele pode ter várias contas no mesmo programa, ex.: titular + dependente).

| Campo | Tipo | Descrição |
|---|---|---|
| `id` | identificador local | Chave primária Room |
| `programaId` | referência a `LoyaltyProgram.id` | — |
| `apelido` | texto (opcional) | Ex.: "Minha conta", "Conta da esposa" |
| `numeroConta` / `identificadorMascarado` | texto (opcional, mascarado) | Apenas para exibição (ex.: últimos 4 dígitos); **nunca** senha ou credencial |
| `origemDados` | enum | `MANUAL` ou `API_OFICIAL` |
| `statusConexao` | enum | `ATIVA`, `DESATUALIZADA`, `ERRO`, `AGUARDANDO_ATUALIZACAO` |
| `criadoEm` / `atualizadoEm` | timestamp | — |

### 2.3 `LoyaltyBalance` — saldo (o "estado atual")
Um snapshot do saldo mais recente conhecido para uma `LoyaltyAccount`. É normal manter **apenas o mais recente** em uma tabela e o histórico em `LoyaltyTransaction`/`LoyaltyBalanceHistory`.

| Campo | Tipo | Descrição |
|---|---|---|
| `contaId` | referência a `LoyaltyAccount.id` | — |
| `quantidade` | número | Saldo atual em milhas/pontos |
| `saldoPotencial` | número (opcional) | Valor "a confirmar" (ex.: milhas em processamento) — conceito observado no Oktoplus (`/saldo-potencial`) |
| `dataReferencia` | data | Data que o próprio usuário/fonte informou como "saldo válido em" |
| `dataRegistradoApp` | timestamp | Quando o Trip Control registrou esse valor |
| `fonte` | enum | `MANUAL`, `API_OFICIAL` |
| `observacao` | texto (opcional) | Nota livre do usuário |

### 2.4 `LoyaltySyncStatus` — status operacional por conta
Separado do saldo para refletir fielmente o padrão observado no Oktoplus (status de conexão ≠ valor do saldo):

| Campo | Tipo | Descrição |
|---|---|---|
| `contaId` | referência | — |
| `estado` | enum | `OK`, `PENDENTE_ATUALIZACAO`, `ERRO_GENERICO`, `FONTE_INDISPONIVEL` |
| `mensagem` | texto (opcional) | Mensagem amigável para a UI |
| `ultimaTentativaEm` | timestamp | — |

### 2.5 `LoyaltyBalanceHistory` (opcional, para gráficos/evolução)
Histórico de valores ao longo do tempo, útil para mostrar "evolução do saldo" — recurso que nem o Oktoplus expôs claramente, mas que é um diferencial natural para o Trip Control (já guarda histórico de viagens).

| Campo | Tipo |
|---|---|
| `contaId` | referência |
| `quantidade` | número |
| `dataReferencia` | data |

---

## 3. `LoyaltyRepository` — responsabilidades (conceitual, sem assinatura de código)

1. **Ler** programas disponíveis (catálogo local, embutido no app — não depende de backend próprio no primeiro incremento).
2. **Ler/observar** contas conectadas do usuário e seus saldos (fluxo reativo, como já é padrão no Trip Control com Room + Coroutines/Flow).
3. **Criar/editar/remover** uma `LoyaltyAccount`.
4. **Registrar um novo saldo** para uma conta — delega ao `LoyaltyProvider` apropriado conforme `origemDados`:
   - Se `MANUAL`: grava diretamente o valor informado pelo usuário.
   - Se `API_OFICIAL`: chama o provider correspondente (que por sua vez chama o Cloud Run do Trip Control, nunca diretamente uma API de terceiro a partir do app, para poder guardar segredo de API com segurança).
5. **Atualizar `LoyaltySyncStatus`** a cada tentativa de atualização de saldo.
6. **Disparar lembrete** (via o módulo de notificações locais já existente no Trip Control) quando um saldo estiver "desatualizado" há N dias — substituindo, de forma honesta e manual, a ideia de "sincronização" que no Oktoplus é automatizada.
7. **Sincronizar com o Google Drive App Folder** os dados de milhas/pontos, do mesmo jeito que o restante dos dados do Trip Control já é sincronizado — sem exigir backend próprio para isso.

---

## 4. `LoyaltyProvider` — interface conceitual

Papel: abstrair **de onde vem o número do saldo**, para a UI e o Repository não precisarem saber a diferença.

- **`ManualEntryProvider`**
  - Entrada: valor digitado pelo usuário + data de referência.
  - Saída: um `LoyaltyBalance` pronto para salvar.
  - Sem rede, sem credenciais de terceiros.
- **`OfficialApiProvider`** (futuro, condicional a parceria real)
  - Entrada: identificador da conta + token/credencial fornecida pelo próprio fluxo oficial do programa (ex.: OAuth do programa, se eles oferecerem).
  - Saída: `LoyaltyBalance` + `LoyaltySyncStatus`.
  - Implementação passaria por Cloud Run (para não embutir segredo de API no app), **nunca por login automatizado**.
- **Não incluir**: qualquer `ScrapingProvider`/`AutomatedLoginProvider` — deliberadamente fora do design, pelos motivos legais/segurança já documentados.

---

## 5. Tratamento de erro e estado (UX)

Seguindo o padrão observado (saldo separado de status de conexão), a tela de um programa conectado deve conseguir expressar, de forma honesta:

- `OK` + saldo com data de referência.
- `PENDENTE_ATUALIZACAO` — "você não atualiza esse saldo há X dias" (CTA: atualizar manualmente).
- `ERRO_GENERICO` / `FONTE_INDISPONIVEL` — reservado para quando houver `API_OFICIAL` e ela falhar.

Não há "senha incorreta" nem "MFA" no fluxo manual — esses estados do Oktoplus só existiriam se o Trip Control um dia implementasse `OfficialApiProvider` com OAuth oficial do próprio programa (nunca com usuário/senha repassados).

---

## 6. Onde isso se encaixa no projeto atual

- **Room**: novas entidades/DAOs (`LoyaltyProgramDao`, `LoyaltyAccountDao`, `LoyaltyBalanceDao`, `LoyaltySyncStatusDao`), mesmo padrão das tabelas já existentes.
- **DataStore**: preferências leves (ordem de exibição, lembrete habilitado/desabilitado, intervalo de lembrete).
- **Hilt**: módulo `LoyaltyModule` fornecendo `LoyaltyRepository` e os `LoyaltyProvider`s disponíveis.
- **Navigation Compose**: uma nova seção "Milhas e Pontos" com telas de lista de programas, detalhe de conta, histórico e tela de atualização manual de saldo.
- **Notificações locais**: reaproveita o mecanismo existente para lembrar o usuário de atualizar saldos antigos.
- **Google Drive App Folder**: os dados de milhas entram no mesmo backup que o restante dos dados do app.
- **Cloud Run**: fica reservado e sem uso obrigatório até que exista uma `API_OFICIAL` real para implementar.

---

## 7. Primeiro incremento sugerido (fatia vertical mínima)

1. Catálogo estático local de programas (`LoyaltyProgram`) com 4–6 programas mais comuns.
2. CRUD de `LoyaltyAccount` (usuário adiciona "minha conta Smiles", por exemplo).
3. Entrada manual de saldo (`ManualEntryProvider`) com data de referência.
4. Tela de listagem com cards de saldo + "atualizado há X dias".
5. Lembrete local opcional para atualizar saldos antigos.

Nenhuma etapa desse primeiro incremento depende de backend, de credenciais de terceiros ou de automação — é 100% viável diretamente no Android, como já indicado na seção 22 do relatório de análise do Oktoplus.
