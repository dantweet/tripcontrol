# Plano — Nova área "Milhas e Pontos" (Trip Control)

> **Status: pausado a pedido do usuário em 2026-10-31, antes de qualquer implementação.** Nenhum código foi escrito. Este arquivo consolida o plano já discutido e aprovado em conversa, pronto para retomar quando o usuário quiser seguir. Baseado em [analise-oktoplus.md](analise-oktoplus.md) e [design-milhas-e-pontos-trip-control.md](design-milhas-e-pontos-trip-control.md).

## Contexto

Nova área do app pra o usuário acompanhar saldos de milhas/pontos (Smiles, LATAM Pass, TudoAzul, Livelo etc.). Restrição não negociável, baseada na engenharia reversa autorizada do Oktoplus (`analise-oktoplus.md`): **nenhuma automação de login nos sites/apps de terceiros, nenhum scraping, nenhuma credencial de terceiro armazenada/repassada**. O Oktoplus resolve isso com um backend próprio fazendo login automatizado (inclusive MFA) nos programas — prática que viola os Termos de Uso desses programas e que não deve ser copiada aqui.

**Como a consulta de saldo funciona no primeiro incremento (não há automação nenhuma):**
1. O usuário consulta o saldo dele **por fora do Trip Control**, no site/app oficial do programa, como já faz hoje.
2. Dentro do Trip Control, ele digita esse número manualmente numa tela "Atualizar saldo" (valor + data de referência).
3. O app guarda o snapshot atual + histórico, mostra "atualizado há X dias" e lembra o usuário via notificação local quando estiver desatualizado.

Nenhuma chamada de rede do Trip Control para Smiles/LATAM/Azul/Livelo nesta fase. A interface `LoyaltyProvider` deixa a porta aberta para, no futuro, se algum programa abrir uma API oficial via parceria formal, encaixar isso sem redesenhar nada — mas isso não existe hoje para nenhum deles (`analise-oktoplus.md`, seção 22) e **não é implementado agora**.

## Decisões de ajuste ao rascunho original (e por quê)

1. **4 entidades no primeiro incremento, não 5** — removida `LoyaltySyncStatus` como tabela própria. Só faz sentido quando existir uma fonte que pode "falhar" tecnicamente (API oficial); no incremento manual, "desatualizado há X dias" é derivado direto de `LoyaltyBalanceEntity.referenceDate`/`recordedAt` na UI. Fácil adicionar depois, sem quebrar nada, quando `OfficialApiProvider` existir.
2. **Nomes com prefixo `Loyalty`/`loyalty_`** — o nome `programs`/`ProgramEntity` já existe no projeto para outra coisa (programas de **acesso a salas VIP**, ex. Priority Pass/Dragon Pass — `data/local/entity/ProgramEntity.kt`, tabela `programs`). Os dois conceitos não podem colidir nem se confundir na UI.
3. **`LoyaltyProvider` mapeado 1:1 no padrão já existente `FlightLookupProvider`** (`data/flight/FlightLookupProvider.kt`) — interface simples com um método suspend, um enum de tipos de provider (`LoyaltyProviderType.MANUAL`/`OFFICIAL_API`), resolução do provider ativo igual a `FlightApiPreferences.resolveProvider()`.
4. **Sem módulo Hilt novo** — o projeto usa um único `AppModule.kt` para todos os DAOs/repos via `@Provides` (ex. `provideProgramDao`, `provideCardDao`), nunca um módulo por feature. As novas entidades/DAOs entram nesse mesmo módulo.
5. **Catálogo de programas seedado em Kotlin, não JSON** — mesmo padrão de `SeedData.programs`/`SeedData.airlines`, inseridos uma vez por `DatabaseSeeder.seedIfNeeded()`. Replicar para `LoyaltyProgramEntity` via `SeedData.loyaltyPrograms`.
6. **Backup**: nova entrada no enum `BackupSection` (`LOYALTY`) — `BackupSectionDialog` já itera `BackupSection.entries` genericamente, então o checkbox aparece sozinho, sem código de UI novo.
7. **Entrada na navegação — decidido pelo usuário**: um botão simples na tela de **Voos Ativos** (`FlightsScreen.kt`), ao lado do botão "+" existente no topo. Não é nova aba na bottom nav (já tem 5 abas ocupando a largura toda), não fica em Configurações, não é card na Home.

## Entidades Room (incremento 1)

Todas em `data/local/entity/`, seguindo o padrão `@Serializable @Entity` já usado (ex. `CardEntity.kt`, `BeneficioEntity.kt`):

- **`LoyaltyProgramEntity`** — tabela `loyalty_programs`. `id: String` (chave estável interna, ex. `"smiles"`), `name`, `category` (enum: `AEREO`/`CARTAO`/`VAREJO`/`BANCARIO`/`OUTRO`), `currencyUnit` (enum: `MILHAS`/`PONTOS`), `colorHex`, `officialUrl: String?` (link do site/app oficial pra consulta manual — usado no botão "Consultar no app/site oficial" da tela de detalhe). Seedada por `DatabaseSeeder` a partir de `SeedData.loyaltyPrograms` (lista Kotlin), igual a `SeedData.programs` hoje.
- **`LoyaltyAccountEntity`** — tabela `loyalty_accounts`, FK `programId → loyalty_programs.id`. `id`, `programId`, `nickname: String?` (ex. "Conta da esposa"), `maskedIdentifier: String?` (só exibição, nunca senha), `source` (enum `MANUAL`/`OFFICIAL_API`, hoje sempre `MANUAL`), `createdAt`, `updatedAt`.
- **`LoyaltyBalanceEntity`** — tabela `loyalty_balances`, PK = `accountId` (FK, 1:1 com a conta — é o "snapshot atual"). `accountId`, `amount: Long`, `referenceDate` (data que o usuário informou como "saldo válido em"), `recordedAt` (timestamp de quando o app registrou), `source`, `note: String?`.
- **`LoyaltyBalanceHistoryEntity`** — tabela `loyalty_balance_history`, FK `accountId → loyalty_accounts.id` (`ON DELETE CASCADE`). `id`, `accountId`, `amount`, `referenceDate`, `recordedAt`. Cada atualização manual insere uma linha aqui e faz upsert na `LoyaltyBalanceEntity` correspondente — mesmo padrão "snapshot atual + log" já usado em `UtilizacaoEntity` (histórico de uso de sala).

**Migração**: `AppDatabase.version` 40 → 41, nova `MIGRATION_40_41` em `AppMigrations.kt` criando as 4 tabelas + índices (`programId`, `accountId`), registrada em `ALL_MIGRATIONS`. `AppDatabase.ENTITY_COUNT` 23 → 27.

## DAOs + Repository

- `LoyaltyProgramDao`, `LoyaltyAccountDao`, `LoyaltyBalanceDao`, `LoyaltyBalanceHistoryDao` — mesmo padrão enxuto de `ProgramDao.kt` (`getAll()`/`getAllList()`/`insert`/`update`/`deleteById`, tudo com `Flow` pra leitura reativa).
- **`LoyaltyRepository`** (`data/repository/LoyaltyRepository.kt`) — fino, igual a `ProgramRepository.kt`/`CardRepository.kt`: expõe `getPrograms()`, `getAccountsWithBalance()` (join programa+conta+saldo atual, um `data class LoyaltyAccountWithBalance` de UI), `upsertAccount()`, `deleteAccount()`, `recordBalance(accountId, amount, referenceDate, note)` — delega ao `LoyaltyProvider` ativo (hoje só `ManualEntryProvider`) e grava snapshot + histórico.

## `LoyaltyProvider` (interface)

`data/loyalty/LoyaltyProvider.kt`, mesmo molde de `FlightLookupProvider.kt`:

```kotlin
interface LoyaltyProvider {
    suspend fun recordBalance(accountId: String, amount: Long, referenceDate: LocalDate, note: String?): LoyaltyBalanceEntity
}

enum class LoyaltyProviderType { MANUAL, OFFICIAL_API }
```

- `ManualEntryProvider` — implementação única hoje, sem rede: grava direto o valor informado.
- `OfficialApiProvider` — **não implementado agora**, só documentado como próximo passo condicional a parceria real, via Cloud Run (nunca embutindo segredo de API no app).

## Hilt

Tudo entra no `AppModule.kt` existente: `@Provides fun provideLoyaltyProgramDao(db: AppDatabase)` etc. (4 funções, mesmo padrão das ~15 já existentes), mais `@Provides fun provideLoyaltyProvider(): LoyaltyProvider = ManualEntryProvider()`.

## Backup

- Novo `BackupSection.LOYALTY("loyalty", R.string.backup_section_loyalty)` no enum existente (`BackupModels.kt`) — aparece automaticamente nos diálogos de export/import.
- `BackupData` ganha `loyaltyAccounts: List<LoyaltyAccountEntity>`, `loyaltyBalances: List<LoyaltyBalanceEntity>`, `loyaltyBalanceHistory: List<LoyaltyBalanceHistoryEntity>` (o catálogo `LoyaltyProgramEntity` **não** entra no backup — é seed fixo, igual `ProgramEntity`/`AirlineEntity` hoje).
- `BackupManager.exportToJson()`/`importFromJson()` ganham os blocos condicionados a `BackupSection.LOYALTY in sections`, mesmo padrão já usado pras seções existentes.

## Lembrete de saldo desatualizado (notificação local)

- Nova preferência DataStore `LoyaltyPreferences.kt` (mesmo molde de `CloudBackupPreferences.kt`/`FlightApiPreferences.kt`): `reminderEnabled: Flow<Boolean>` (default true), `reminderIntervalDays: Flow<Int>` (default, ex. 90).
- Novo `LoyaltyReminderWorker` (Hilt Worker periódico, mesmo molde de `AlarmReconciliationWorker.kt`) — verifica contas com `LoyaltyBalanceEntity.recordedAt` mais antigo que o intervalo configurado e dispara notificação local.

## Navegação

**Ponto de entrada: botão simples na tela de Voos Ativos (`FlightsScreen.kt`), ao lado do "+" existente no topo.** Hoje o "+" vive dentro do slot `actions` do `AppTopBar(...)` (por volta da linha 113-136 de `FlightsScreen.kt`): um `Box` com `clickable` + `Icon(AppIcons.Add, ...)`. O botão novo entra no mesmo `actions = { ... }`, como um segundo `Box`/`Icon` igual em estilo (`Icon40`/`ShapeM`/`Icon20`, mesmo `tint = MaterialTheme.colorScheme.primary`), ícone novo, `onClick = { onOpenLoyalty() }` — callback novo que `FlightsScreen` recebe por parâmetro (igual `onOpenFlightForm`), ligado em `AppNavGraph.kt` a `navController.navigate(Screen.Loyalty.route)`.

**Rotas novas em `Screen.kt`** (mesmo padrão de `CardEdit`/`LoungeDetail`):
- `Loyalty` — lista de contas conectadas (ponto de entrada da área).
- `LoyaltyAccountEdit?accountId={accountId}` — criar/editar conta (escolher programa do catálogo, apelido, identificador mascarado opcional).
- `LoyaltyAccountDetail/{accountId}` — saldo atual + histórico + botão "Atualizar saldo" (abre bottom sheet/tela de atualização manual).

**`AppNavGraph.kt`**: 3 novos blocos `composable(...)`, mais o novo `onOpenLoyalty` passado pro bloco de `Screen.Flights.route`.

## Telas (Compose)

Pacote `ui/screens/loyalty/`, nomenclatura espelhando `ui/screens/cards/`:
- `LoyaltyScreen.kt` + `LoyaltyViewModel.kt` — lista de contas (card por conta: logo/cor do programa, apelido, saldo atual, "atualizado há X dias"), FAB "+" pra `LoyaltyAccountEdit`, mesmo visual de `CardsScreen.kt`.
- `LoyaltyAccountEditScreen.kt` + `LoyaltyAccountEditViewModel.kt` — formulário: escolher programa (lista do catálogo), apelido, identificador mascarado opcional.
- `LoyaltyAccountDetailScreen.kt` + `LoyaltyAccountDetailViewModel.kt` — saldo atual, data de referência, link "Consultar no app/site oficial" (abre `officialUrl` via Intent/browser — nunca WebView simulando login), histórico (lista simples por ora, gráfico fica para depois), botão "Atualizar saldo" → `LoyaltyBalanceUpdateSheet`.
- `LoyaltyAccountDeleteDialog.kt` — mesmo padrão de `CardDeleteDialog.kt`.

**Strings**: novas chaves em `values/`, `values-en/`, `values-es/strings.xml` (`loyalty_*`, `backup_section_loyalty`), 3 locales como sempre.

**Ícone**: `AppIcons.kt` ganha um ícone novo pra "Milhas e Pontos" (ex. `Icons.Rounded.CardMembership` ou similar) — `AppIcons.Star` já existe mas está ligado a favoritos, não deve ser reaproveitado.

## O que fica explicitamente fora deste primeiro incremento

- `OfficialApiProvider`/Cloud Run — só a interface fica pronta; nenhuma chamada de rede de milhas é implementada agora.
- Gráfico de evolução do saldo — a tabela de histórico já existe (`LoyaltyBalanceHistoryEntity`), mas a visualização em gráfico é adiada; a tela de detalhe mostra o histórico como lista.
- `LoyaltySyncStatus` como tabela própria (ver decisão 1 acima).
- Qualquer automação/scraping/login nos programas — fora de escopo permanentemente.

## Verificação (quando for implementado)

Abrir Voos Ativos → tocar no novo botão ao lado do "+" → tela de lista de Milhas e Pontos (vazia na primeira vez) → adicionar uma conta (escolher programa do catálogo seed) → abrir a conta → "Atualizar saldo" → informar valor + data → confirmar que aparece na lista e no histórico → confirmar que a seção "Milhas e Pontos" aparece no diálogo de backup (local e nuvem) e que exportar/importar preserva os dados.
