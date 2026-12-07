# HANDOFF TÉCNICO — Trip Control

> Documento de referência completo para continuação do projeto por outro desenvolvedor ou IA.
> Baseado exclusivamente no código real do repositório. Última atualização: 2026-09-07 (v3.1.3, `versionCode` 96).
>
> **Estado atual confirmado nesta auditoria (versão 3.3.14, `versionCode` 118 — verificado em `app/build.gradle.kts`):** as seções abaixo (1–66) continuam corretas quanto à arquitetura de base, mas param de narrar versão a versão em algum ponto entre a v3.1.3 e hoje — ver `CHANGELOG.md` para as notas de lacuna documental cobrindo v3.1.4–v3.3.14. Fatos verificados diretamente no código atual, independentemente de qual seção os cita:
> - **Schema do Room:** `AppDatabase.version = 37` (`data/local/db/AppDatabase.kt`), com migrações incrementais `MIGRATION_1_2` até `MIGRATION_36_37` em `AppMigrations.kt` — nenhuma migração destrutiva (`fallbackToDestructiveMigration`) em uso.
> - **Entidades Room atuais (22):** `AirlineEntity`, `AmenityEntity`, `AutocompleteEntryEntity`, `BeneficioEntity`, `CardEntity`, `CityEntity`, `ExpenseClosureEntity`, `ExpenseEntity`, `ExpenseShareEntity`, `FlightEntity`, `ProgramEntity`, `SalaVipEntity`, `SalaVipProgramaCrossRef`, `SettlementEntity`, `TravelCarRentalEntity`, `TravelDestinationEntity`, `TravelEntity`, `TravelFlightCrossRef`, `TravelGuideEntryEntity`, `TravelLodgingEntity`, `TravelOtherTransportEntity`, `TripParticipantEntity`, `UtilizacaoEntity`.
> - **Busca de voo:** `AeroDataBoxProvider.kt` (chamada direta à RapidAPI) foi **removida do código-fonte** — o único `FlightLookupProvider` ativo é `CloudRunFlightProvider`, que sempre chama o backend Cloud Run próprio (`FlightApiPreferences.resolveProvider()` só resolve para `CloudRunFlightProvider` ou `null`, nunca instancia mais nada além disso). O enum `FlightProvider` continua com o valor `AERODATABOX` (nome de exibição "AeroDataBox") como identificador do provider salvo em preferências — isso é só um nome legado da opção, não uma chamada direta à API de terceiros.
> - **Chave RapidAPI (`SEC-002` em `KNOWN_ISSUES.md`):** o caminho de código que a usava (`AeroDataBoxProvider`) foi removido, então nenhum código-fonte em `app/src/main/java` lê mais `BuildConfig.DEFAULT_RAPID_API_KEY`. Porém `app/build.gradle.kts` (linhas ~34–38) **continua** lendo `RAPID_API_KEY` de `local.properties`/`gradleProperty` e gravando-a em `BuildConfig.DEFAULT_RAPID_API_KEY` — a chave ainda é compilada para dentro do APK (campo morto, não lido por nenhum código, mas presente e extraível). A recomendação original de `SEC-002` (remover o campo do `BuildConfig`) **não foi aplicada**.
> - **Despesas vinculadas (Hospedagem/Aluguel de Carro/Outro Transporte):** o campo `linkedExpenseId` (adicionado às três entidades na migração 36→37) agora suporta reeditar o Valor Pago de um registro já vinculado oferecendo **atualizar** a despesa existente (em vez de duplicar) e excluir a despesa vinculada junto com o registro de origem, com diálogo de 3 opções — ver `TravelDetailViewModel`/`TravelDetailScreen.kt` (`resolveExpenseAction`, `pendingDeleteRecord`).
> - **Indicadores de status no resumo financeiro de Despesas:** `PaymentStatus` (`PAID`/`PARTIAL`/`PENDING`) e `paymentStatusFor()` em `domain/usecase/UserExpenseSpendCalculator.kt`, exibidos como ✓/!/? em `ExpensesScreen.kt` — puramente visuais, não alteram os valores de "Devem a você"/"Você deve"/"Gasto por você" (`expenseSummaryAmounts()`).
> - **Componente de valor monetário compartilhado:** `ui/components/MoneyAmountField.kt` — usado por Voos, Hospedagem, Aluguel de Carro, Outro Transporte e Despesas; os componentes `AppLogo.kt` e `StarRating.kt` foram removidos do projeto (não referenciados em nenhuma tela atual).
> - **Backup:** `BackupData.version = 10` (`data/backup/BackupModels.kt`) — ver seção correspondente abaixo para a lista de seções; `AutocompleteEntryEntity` (histórico de sugestões de autocomplete) **não faz parte do backup** — perdido numa reinstalação, sem impacto funcional além de o usuário perder o histórico de sugestões já digitadas.
> - **Estado atual (v3.3.22, `versionCode` 126):** app travado em orientação retrato (`android:screenOrientation="portrait"` em `MainActivity`). Nova preferência **"Backup no Modo Viagem"** (`CloudBackupPreferences.travelModeBackupEnabled`, DataStore `cloud_backup`, default `true`, tela Configurações → Backup em Nuvem) — quando ativada, salvar uma despesa cuja viagem está em andamento hoje (data atual dentro de `startDate`/`endDate`, inclusive) agenda o backup automático via `WorkManager` (ver bullet da v3.3.24 abaixo para o mecanismo atual — a versão v3.3.22 chamava `CloudBackupManager.backupNow()` diretamente e de forma síncrona, o que causava o atraso corrigido na v3.3.24). Independente do Backup Automático Semanal (`autoBackupEnabled`), que não foi alterado. O Easter Egg de 7 toques no ícone de Voos (`BottomNavBar`/`AppNavGraph.showFlightsEasterEgg`) agora abre o minigame **FlightRunner** (`app/src/main/java/com/dantweet/minigameflight/` — `Game.kt`/`GameScreen.kt`/`ui/theme/*`, copiados sem alteração de `flightrunner/` na raiz do repo, mais um `R.kt` de integração que só resolve os 2 recursos `raw` usados pelo jogo, já que o módulo `app` gera um único `R` no pacote `com.dantweet.loungeflightcontrol`) em vez do antigo `PlaneLaunchAnimation` (arquivo preservado, inativo). Saída do jogo via `BackHandler` (código de integração em `AppNavGraph.kt`, não no jogo). Recorde do jogo (`SharedPreferences("game")`, chave `"hi"`) é o único dado do minigame no backup — campo `flightRunnerHighScore: Int?` em `BackupData`, gated pela seção `BackupSection.SETTINGS` (segue "Configurações", como todo outro dado sem seção própria), lido/gravado em `BackupManager.exportToJson()`/`importFromJson()`.
> - **Lock de backup em nuvem (tela "Gerenciar backups em nuvem"):** cada backup pode ser marcado/desmarcado como travado — persistido como Drive custom file property (`"lock"`, mesmo mecanismo de `deviceModel`, ver `DriveBackupService.kt`). O limite de retenção automática (10 backups, `MAX_BACKUPS` em `DriveBackupService.kt`) considera só os NÃO travados — `pruneOldBackups()` mantém todos os travados (sem limite) + os 10 mais recentes não travados, removendo o restante; um backup travado só é removido por exclusão manual. `CloudBackupManager.setLocked()`/`ManageCloudBackupsViewModel.setLocked()` expõem essa ação na UI.
> - **Estado atual (v3.3.24, `versionCode` 128):** 4 correções pontuais. (1) `ManageCloudBackupsScreen.kt`: `contentPadding` da `LazyColumn` passou a somar `WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()` ao `Space40` já existente — corrige o último card ficando atrás da barra de navegação do sistema. (2) Ícone do Lock trocado de `AppIcons.AcUnit` (removido do projeto) para `AppIcons.Lock` — só o símbolo, `setLocked()`/persistência/retenção intocados. (3) **Backup no Modo Viagem com debounce de 30s**: causa raiz do atraso relatado ao salvar despesas — `ExpenseFormViewModel.save()` chamava `runCatching { triggerTravelModeBackupIfNeeded() }` (que por sua vez chamava `cloudBackupManager.backupNow()`, uma chamada de rede suspensa) ANTES de `onSaved()`, atrasando a navegação de volta. Corrigido: `onSaved()` agora roda imediatamente após `expenseRepository.save()`; a elegibilidade (preferência + período da viagem) e o agendamento do backup rodam em um `launch{}` separado, fire-and-forget. `triggerTravelModeBackupIfNeeded()` não chama mais `backupNow()` diretamente — agenda um `WorkManager` único (`TravelModeBackupWorker`, novo arquivo em `data/cloud/`) via `WorkManager.getInstance(appContext).enqueueUniqueWork(TravelModeBackupWorker.WORK_NAME, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<TravelModeBackupWorker>().setInitialDelay(30, TimeUnit.SECONDS).build())` — cada despesa elegível reagenda (REPLACE) o mesmo trabalho único, reiniciando a janela de 30s; só dispara de verdade 30s após a última despesa. `TravelModeBackupWorker.doWork()` chama `CloudBackupManager.backupNow()` sem alteração (mesmo `pendingBackup` interno de sempre). `ExpenseFormViewModel` perdeu a dependência direta de `CloudBackupManager` (não usa mais) e ganhou `@ApplicationContext Context` para acessar o `WorkManager`. (4) `ExpensesScreen.kt`: painel de resumo (`ExpensesSummaryCard`) agora é sempre renderizado, incondicionalmente — a antiga mensagem "Não há despesas registradas nesta viagem." foi removida; `ExpensesViewModel.buildUiState` já produzia (de uma rodada anterior) uma única entrada zerada em `totalsByCurrency`/`owedToYouByCurrency`/`youOweByCurrency`/`userSpendByCurrency` quando não há despesas, então nenhuma mudança de cálculo foi necessária. `EXPENSE_VALUES_HIDDEN` confirmado como preferência global (`UserPreferences`, sem `tripId`), sem alteração.
> - **Estado atual (v3.3.44, `versionCode` 148):** 3 ajustes pontuais na tela Despesas e no seletor de cidade compartilhado. (1) `CitySelector.kt` (usado em Origem/Destino de Meios Próprios/Outro Transporte, e também nos demais campos de cidade do app — Hospedagem, Guia de Viagens, Sala VIP, destinos de Viagem): o ícone de limpar o campo trocou de `AppIcons.Close` (X) para `AppIcons.Delete` (lixeira vermelha, `MaterialTheme.colorScheme.error` — mesmo padrão já usado em `FlightsScreen`/`CardsScreen`/etc.), e o `Row` que o contém passou de `Alignment.CenterVertically` para `Alignment.Bottom`, já que o ícone era centralizado em relação à Column inteira do `AppTextField` (rótulo + caixa), não só à caixa. (2) `ExpensesScreen.kt`: o painel de resumo (card + botões Adicionar despesa/Quitar em Lote/Ver Resumo) e uma nova versão compacta (total + Devem a você/Você deve, em `ExpensesCompactSummary`) agora ficam sobrepostos num único `Box` (`ExpensesCollapsingSummary`) cuja altura interpola entre as duas (medidas via `onSizeChanged`) conforme uma `collapseFraction` derivada diretamente do scroll real da `LazyColumn` da lista (`listState.firstVisibleItemScrollOffset`, limiar de 96dp) — sem nenhuma área de rolagem própria nem nova. Os totais/cálculos (`totalsByCurrency`, etc.) continuam vindo de `ExpensesViewModel` sem alteração. (3) `ExpensesViewModel.kt`: novo enum `ExpenseSortMode` (`REGISTRATION`/`ALPHABETICAL`) e `MutableStateFlow` local `sortMode` (não persistido, sempre volta a `REGISTRATION` — a ordem de registro, mais recentes primeiro, já existente) combinados no `uiState`; `ALPHABETICAL` reordena `items` em memória por `expense.description.normalizeForSearch()`, sem tocar a query do Room (`ExpenseDao.getByTrip` continua `ORDER BY date DESC, createdAt DESC`) nem os valores do resumo. Seletor na UI: dois `AppChip` (`Outlined`, já usado para Ida/Volta em `TravelTransportFormSheet`) acima da `LazyColumn`.
> - **Estado atual (v3.3.45, `versionCode` 149):** reversão do recolhimento progressivo do resumo de Despesas introduzido na v3.3.44 — o usuário relatou problemas visuais/funcionais e pediu o retorno ao comportamento anterior, só que com o resumo participando da mesma rolagem da lista (em vez de ficar fixo, como era antes até a v3.3.43). Em `ExpensesScreen.kt`: `ExpensesCollapsingSummary`/`ExpensesCompactSummary` (Box com alturas interpoladas via `lerp`, `collapseFraction` derivada de `listState.firstVisibleItemScrollOffset`) foram **removidos** — não usar esse padrão aqui de novo. O bloco de resumo (`ExpensesSummaryCard` + os três botões, sem alteração em nenhum deles) e o `HorizontalDivider` agora são o primeiro `item { }` da própria `LazyColumn` que já exibia a lista de despesas; cada `ExpenseCard` passou a ser envolvido num `Box(Modifier.padding(horizontal = Space16))` porque o `contentPadding` da `LazyColumn` perdeu o `start`/`end` (só restou `top`/`bottom`) — isso é necessário para o item do resumo conseguir se estender de ponta a ponta (fundo `colorScheme.surface` igual a antes), com seu próprio `padding(horizontal = Space16, vertical = Space12)` interno fazendo o inset, em vez do antigo `contentPadding` global. O seletor de ordenação (`AppChip` Mais recentes/A–Z, v3.3.44) permanece fora da `LazyColumn`, fixo entre o topo e a lista, sem nenhuma alteração — não fazia parte do problema relatado. `ExpensesViewModel.kt` (sortMode, ExpenseSortMode) e `CitySelector.kt` (ícone de lixeira) da v3.3.44 também não foram tocados nesta rodada.
> - **Estado atual (v3.3.46, `versionCode` 150):** o seletor de ordenação de Despesas (`ExpenseSortMode`, v3.3.44) ganhou uma terceira opção. Enum agora é `REGISTRATION`/`ALPHABETICAL`/`VALUE_DESC`/`VALUE_ASC` (`ExpensesViewModel.kt`); `sortedItems()` ordena por `ExpenseEntity.amountMinor` (o inteiro em unidade mínima da moeda, nunca o texto formatado) — `sortedByDescending`/`sortedBy` conforme a direção. Na UI (`ExpensesScreen.kt`), o terceiro `AppChip` ("Valor") usa o próprio rótulo para indicar a direção ativa (`expenses_sort_value_desc` = "Valor ↓" / `expenses_sort_value_asc` = "Valor ↑" / `expenses_sort_value` = "Valor" quando nenhuma das duas está selecionada) — a variante `AppChipVariant.Outlined` do `AppChip` compartilhado não renderiza `icon`, então usar um ícone de direção exigiria alterar esse componente; o texto evita essa alteração. Tocar no chip quando não selecionado entra em `VALUE_DESC`; tocar de novo alterna `VALUE_DESC`↔`VALUE_ASC`. `REGISTRATION` continua sendo o padrão ao abrir a tela e não há persistência de `sortMode` (mesmo comportamento desde a v3.3.44).
> - **Estado atual (v3.3.47, `versionCode` 151; Room `version` 40):** Voos vinculados a uma viagem ganharam a mesma integração com Despesas que Hospedagem/Aluguel de Carro/Outro Transporte já tinham desde a v3.3.7+. `FlightEntity.kt` ganhou `linkedExpenseId: String?` (mesma convenção, sem FK); `MIGRATION_39_40` (`AppMigrations.kt`) faz `ALTER TABLE flights ADD COLUMN linkedExpenseId TEXT`, registrada em `AppModule.kt` (`addMigrations(...)`) e `AppDatabase.version` subiu de 39 para 40 (`app/schemas/.../40.json` gerado automaticamente pelo KSP no build, `room.schemaLocation` já configurado em `app/build.gradle.kts`). `BackupData.version` (`BackupModels.kt`) **não** mudou — `FlightEntity` é serializado inteiro via kotlinx.serialization, então o campo novo (opcional, default `null`) é compatível com backups antigos sem nenhuma migração de dados.
>   - **Arquitetura da confirmação, adaptada para Voos:** `PendingExpenseAction` (sealed class) e `pendingExpenseAction`/`resolveExpenseAction` **saíram de estado local (`remember`) em `TravelDetailScreen.kt` e foram para `TravelDetailViewModel.kt`** (agora um `StateFlow<PendingExpenseAction?>` + `resolveExpenseAction()`/`clearPendingExpenseAction()`), porque o formulário de voo é aberto por uma rota de navegação independente (`Screen.FlightForm`) e não por um bottom sheet desta tela — o estado precisa sobreviver à navegação até `FlightFormScreen` e de volta. Os 6 pontos de Hospedagem/Aluguel/Transporte em `TravelDetailScreen.kt` continuam com o mesmo comportamento, só chamando `viewModel.resolveExpenseAction(...)` em vez da função local de antes.
>   - **Novo método `TravelDetailViewModel.resolveFlightExpenseAction(context, flightId)`**: busca o `FlightEntity`, monta o prefill (`flightExpensePrefill`, privado, mesmo padrão de `lodgingExpensePrefill`/`carRentalExpensePrefill`/`transportExpensePrefill` em `TravelDetailScreen.kt` — retorna `null`, nenhuma pergunta, quando `cashAmountMinor` é nulo/≤0; descrição = `"Voo {companhia ou IATA} {flightNumber}"`, nova string `expense_desc_flight_prefix`; moeda = `cashCurrency`; categoria = `ExpenseCategory.FLIGHTS` já existente, "Passagens"; nunca usa `milesAmount`) e decide Create/Update com o mesmo `decideExpenseAction()` privado reaproveitado por `resolveExpenseAction()`.
>   - **`AppNavGraph.kt` (rota `Screen.FlightForm`)**: o `onSaved` do `FlightFormScreen` agora também chama `travelDetailViewModel?.resolveFlightExpenseAction(context, id)` logo após `linkFlight(id)` — só quando `travelDetailViewModel` não é nulo (ou seja, só para voo vinculado a uma viagem; voo da aba Voos sem vínculo nunca aciona isso). O diálogo de confirmação (`PendingExpenseActionDialogs`, extraído de dentro de `TravelDetailScreen.kt` para um `@Composable` público reaproveitável) é renderizado **tanto em `TravelDetailScreen.kt` quanto dentro do próprio bloco `composable(Screen.FlightForm.route)`** — necessário porque `savedFlightIdEvents` dispara mesmo quando o usuário continua em `FlightFormScreen` (ex. "Adicionar Volta"/"Adicionar Conexão", que não voltam para `TravelDetailScreen`), então a confirmação precisa poder aparecer sem depender de o usuário voltar à tela da viagem.
>   - Cenários cobertos (todos reaproveitando o mecanismo já existente, sem fluxo paralelo): primeiro cadastro de voo com valor, edição com/sem despesa vinculada, despesa vinculada excluída manualmente (vínculo tratado como órfão, mesma `linkedExpenseExists()`), recusa/cancelamento (nunca altera o voo nem a despesa), voo sem vínculo com viagem (comportamento 100% inalterado).
> - **Estado atual (v3.3.48, `versionCode` 152):** revisão da integração Voos ↔ Despesas da v3.3.47 — a pergunta por trecho individual (uma possível despesa por voo, disparada a cada `saveFlight()`) foi substituída por uma única despesa global por operação de cadastro, e o momento de perguntar mudou de "a cada voo salvo" para "só em Salvar e sair".
>   - **`ExpenseFormViewModel.kt`:** `ExpensePrefill.amountMinor` passou de `Long` para `Long?` — `null` significa "não sugerir nenhum valor" (usado pela despesa global de voos, cujo valor da compra é sempre digitado manualmente). No `init`, `prefill?.amountMinor?.let { MoneyInput.fromMinor(it) } ?: ...` cai no valor já existente (edição) ou deixa o campo vazio (criação) quando `null` — os outros três prefills (Hospedagem/Aluguel/Transporte) continuam passando um `Long` não-nulo, comportamento inalterado.
>   - **`FlightsViewModel.kt`:** nova `private val operationFlights = mutableListOf<FlightEntity>()`, limpa em `openAddForm()`/`openEditForm()` (início de uma operação) e preenchida a cada `saveFlight()` bem-sucedido (ida, volta e conexões inclusive) — `openNextForm()` (Adicionar Volta/Conexão) nunca a limpa. Novo `_flightOperationFinishedEvents: MutableSharedFlow<List<FlightEntity>>` (exposto como `flightOperationFinishedEvents`) só emite quando `action == SaveFlightAction.EXIT` ("Salvar e sair"), com o snapshot completo da operação — nunca em `ADD_RETURN`/`ADD_CONNECTION`. `savedFlightIdEvents` (usado para `linkFlight`) continua emitindo a cada salvamento, sem alteração — o vínculo do trecho com a viagem não é afetado por este ajuste, só a pergunta sobre despesa.
>   - **`TravelDetailViewModel.kt`:** `resolveFlightExpenseAction(context, flightId: String)` foi substituído por `resolveFlightExpenseAction(context, flights: List<FlightEntity>)`. `flightExpensePrefill()` (descrição "Voo {companhia} {número}", por trecho) foi substituído por `flightsExpensePrefill()`: retorna `null` (nenhuma pergunta) quando `flights.none { (it.cashAmountMinor ?: 0L) > 0L }`; senão monta `ExpensePrefill(description = "Voos Viagem {nome ou destinationCity da viagem}", amountMinor = null, currencyCode = moeda do primeiro voo com valor positivo (fallback BRL), date = a data mais antiga entre os voos da operação, category = ExpenseCategory.FLIGHTS)`. A prevenção de duplicidade usa `flights.firstNotNullOfOrNull { it.linkedExpenseId }` — se qualquer voo da operação já tiver um `linkedExpenseId`, reaproveita esse id (`Update`); senão `Create`, e ao confirmar, **todos** os voos da operação recebem o mesmo novo `linkedExpenseId` (`flights.forEach { flightRepository.update(it.copy(linkedExpenseId = newId)) }`).
>   - **`AppNavGraph.kt` (rota `Screen.FlightForm`):** `onSaved` voltou a só chamar `linkFlight(id)` (removida a chamada por trecho a `resolveFlightExpenseAction`); um novo `LaunchedEffect(flightsViewModel, travelDetailViewModel)` coleta `flightsViewModel.flightOperationFinishedEvents` e chama `travelDetailViewModel?.resolveFlightExpenseAction(context, flights)` — só dispara quando a operação é concluída via "Salvar e sair", independentemente de o usuário estar saindo da tela ou não (cobre o caso de editar um voo isolado, que já salva com `EXIT` direto, sem o popup de opções).
>   - String `expense_desc_flight_prefix` (v3.3.47, "Voo") foi **removida** — substituída por `expense_desc_flights_trip_prefix` ("Voos Viagem %1$s").
> - **Estado atual (v3.3.49, `versionCode` 153):** correção pontual da v3.3.48 — a despesa global dos voos abria com o campo de valor vazio. Causa raiz: `ExpensePrefill.amountMinor` havia sido tornado `Long?` na v3.3.48 e `TravelDetailViewModel.flightsExpensePrefill()` passava `amountMinor = null` deliberadamente (a intenção original era o usuário digitar o valor manualmente). Corrigido revertendo `ExpensePrefill.amountMinor` para `Long` não-nulo (as duas leituras em `ExpenseFormViewModel.init` voltaram à forma original, sem `?.let` extra) e trocando, em `flightsExpensePrefill()`, `amountMinor = null` por `amountMinor = flights.sumOf { it.cashAmountMinor ?: 0L }` — soma de todos os voos da operação concluída (`flights`, o mesmo parâmetro já recebido de `resolveFlightExpenseAction`), tratando ausência de valor como zero. A verificação de "pelo menos um voo com valor positivo" (que decide se a pergunta aparece) continua uma função separada e inalterada — só o cálculo do valor preenchido no formulário mudou.
> - **Estado atual (v3.3.50, `versionCode` 154):** reorganização da linha superior do cartão de resumo financeiro de Despesas (`ExpensesScreen.kt`/`ExpensesViewModel.kt`). O indicador único "TOTAL DE DESPESAS REGISTRADAS" (texto encurtado para "TOTAL DE DESPESAS", mesmo valor/cálculo) virou a metade esquerda de uma `Row` com duas colunas de peso igual (`Modifier.weight(1f)`); a metade direita é o novo indicador **"VOCÊ GASTOU"**. O valor de "VOCÊ GASTOU" **não** reaproveita `userSpendByCurrency` ("Pago por Você" — valor bruto de despesas pagas pelo usuário, de `UserExpenseSpendCalculator.expenseSummaryAmounts().yourSpendMinor`), que representaria o total pago mesmo quando dividido com outros; em vez disso, reaproveita a mesma fonte/regra já usada na tela "Ver Resumo" (`ParticipantSummaryBuilder.buildParticipantSummaries()` — soma bruta das parcelas do participante em `ExpenseShareEntity`, ignorando `isPaid`). `ExpensesViewModel.buildUiState()` agora chama `buildParticipantSummaries(participants, expenses, shares, defaultCurrencyCode)` e localiza a entrada do participante com `isOwner`, expondo o resultado por moeda em `ExpensesUiState.yourShareByCurrency` (novo campo). Nenhuma mudança em `ParticipantSummaryBuilder.kt`/`SettlementsViewModel.kt`/schema do Room — reaproveitamento puro de função já existente.
> - **Estado atual (v3.3.54, `versionCode` 158):** substituição do pacote de ícones do launcher. Pacote ativo agora: "2026_02" (origem `Dados/Icones/Pacote de ícones 2026_02.zip`), aplicado 1:1 sobre a mesma estrutura já existente — `app/src/main/res/mipmap-{hdpi,mdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png`/`ic_launcher_round.png` + as 3 camadas do ícone adaptativo (`ic_launcher_background`/`ic_launcher_foreground`/`ic_launcher_monochrome`, 432×432) em `mipmap-xxxhdpi/`. Mesmos nomes e dimensões de arquivo do pacote anterior, confirmados por `diff` antes da substituição — nenhuma referência de código (`AndroidManifest.xml`, `mipmap-anydpi-v26/ic_launcher*.xml`) mudou. **Pacote anterior ("2026_01", ativo desde 20/08/2026) preservado em `app/icon_backups/pacote_2026_01_ativo_ate_2026-10-17/`** — pasta fora de `app/src/` (nenhum source set do Gradle a alcança, nunca compilada, sobrevive a `clean`), com os 14 arquivos originais + `README.md` com o procedimento de reversão (copiar os PNGs de volta para `app/src/main/res/mipmap-*`, sem precisar recriar nada). Este é o primeiro backup de pacote de ícone do projeto — convenção `app/icon_backups/<nome_do_pacote>_ativo_ate_<data>/` estabelecida nesta rodada para eventuais trocas futuras.
> - **Estado atual (v3.3.62, `versionCode` 166):** 4 ajustes na Retrospectiva. **(1) Causa raiz real do corte na imagem compartilhada:** em `RetrospectiveImageGenerator.kt`, `Bitmap.createBitmap(WIDTH, ...)` usava `WIDTH` em pixels brutos (1080), mas `colWidth`/`chipWidth`/os textos alinhados à direita (badge, rodapé) já eram calculados assumindo um canvas de `WIDTH * density` px — em qualquer densidade > 1, a 2ª coluna/textos à direita ficavam desenhados além da borda real do bitmap. Corrigido para `Bitmap.createBitmap((WIDTH * density).toInt(), ...)`. Também corrigido o cálculo de `totalHeight` (tinha um termo `overline.textSize` sem avanço correspondente no desenho real, e reservava `60f*density + pad` de rodapé quando só ~`20f*density + footer.textSize` é de fato desenhado — sobrava ~68dp de espaço vazio); e adicionado `ellipsize(...)` no título de cada grupo (`wg.group.title`), que antes não tinha nenhuma proteção contra estourar a largura do card. **(2) "Mês com mais viagens":** em `AdventuresPage` (`RetrospectiveDialog.kt`), a Row com `Arrangement.SpaceBetween` (mês numa ponta, contagem na outra) virou uma única linha "Agosto · 2 viagens" (mês em destaque, contagem em `colors.p`) — título "MÊS COM MAIS VIAGENS" acima inalterado. **(3) Título "Destaques da sua jornada":** `retrospective_card_records_title` renomeado de "Recordes e curiosidades"/"Records and highlights"/"Récords y curiosidades" para "Destaques da sua jornada"/"Highlights of your journey"/"Destacados de tu viaje" (nas 3 locales) — esse mesmo recurso também é usado pelo grupo F do resumo consolidado (`ClosingPage`), então o novo nome aparece nos dois lugares automaticamente. Espaçamento do primeiro card de `RecordsPage` aumentado de 14dp para 18dp. **(4) Notificação anual (nova):** `FlightNotificationManager.scheduleRetrospectiveNotification()` — alarme único (`requestCode` fixo `743_219_001`, nunca um por ano) para 1º de janeiro às 12h, reaproveitando 100% `scheduleAlert()`/`FlightAlarmReceiver`/canal `flight_alerts` já existentes (nenhum mecanismo novo). Chamado de dentro de `AlarmReconciler.rescheduleAll()` — como o `requestCode` é sempre o mesmo, cada chamada SUBSTITUI o alarme anterior, recalculando o próximo 1º de janeiro; isso já cobre boot (`BootReceiver`→`AlarmReconciliationWorker`), toda abertura do app (`LoungeFlightControlApp.onCreate()` chama `rescheduleAll()` direto) e a cada 12h (`PeriodicWorkRequest` já existente) — nenhum agendamento especial precisou ser adicionado a `FlightAlarmReceiver`. Novo host de deep link `loungeflightcontrol://retrospective` no Manifest, registrado como mais um `navDeepLink` na MESMA rota `Screen.Home` (nenhuma rota nova); novo `RetrospectiveNotificationSignal` (objeto com `mutableStateOf`, mesmo espírito do padrão "flag estático consumido uma vez" já usado em `pendingPrefill`/`pendingNextTripFilter`, mas reativo ao Compose) — setado por `AppNavGraph.kt` (cold start via `activity.intent` + warm start via o `addOnNewIntentListener` já existente) e lido por `HomeScreen.kt`, que abre a Retrospectiva automaticamente assim que ela terminar de carregar. Não toca em nenhuma regra de disponibilidade existente (Home 1-15/jan, Perfil do Viajante ano inteiro). Novas strings `notif_retrospective_title`/`notif_retrospective_body` nas 3 locales — nenhuma permissão nova solicitada (reaproveita o `POST_NOTIFICATIONS` já pedido na Home).
> - **Estado atual (v3.3.61, `versionCode` 165):** causa raiz REAL do botão Compartilhar da Retrospectiva encontrada (duas rodadas anteriores haviam corrigido o fluxo de geração/compartilhamento em si, que já estava certo, mas não este problema) + resumo final reformulado em infográfico. **(1) Causa raiz — sobreposição de toque:** em `RetrospectiveDialog.kt`, dentro do `Box` de cada página do `HorizontalPager`, as duas `Box` de zona de toque (avançar/voltar) eram declaradas **depois** do conteúdo da página no mesmo `Box` — em Compose, ordem de declaração = ordem de desenho (z-order), então as zonas de navegação, cobrindo a tela inteira, ficavam **por cima** de tudo, inclusive dos botões "Compartilhar"/"Fechar" da tela final (que ocupam `fillMaxWidth()`). Qualquer toque neles era capturado pela zona de navegação por baixo — nunca chegava ao `pointerInput` do próprio botão. Corrigido invertendo a ordem: zonas de navegação primeiro (atrás), conteúdo da página depois (na frente) — elementos com `pointerInput` próprio (como os botões) agora interceptam o toque antes da zona de navegação; áreas sem controle próprio continuam repassando para avançar/voltar/fechar, sem alterar esse comportamento. **(2) Resumo final em infográfico:** novo modelo `RetrospectiveSummaryGroup`/`RetrospectiveStatChip` + `buildRetrospectiveSummaryGroups()` (substituiu `RetrospectiveSummarySection`/`buildRetrospectiveSummarySections()` da rodada anterior) — 6 grupos fixos (Minhas viagens/Destinos/Experiência aérea/Rotas/Despesas/Recordes e destaques, por pedido explícito do usuário — Salas VIP e Outros Transportes ficam só em seus cartões dedicados #6/#7, fora deste resumo), renderizados em grade de 2 colunas (`StatChipGrid`) com números grandes + rótulo pequeno por chip. `ClosingPage` e `RetrospectiveImageGenerator.kt` (altura dinâmica, sem limite fixo de 1080×1920) consomem a mesma função, garantindo paridade tela↔imagem. Nenhum indicador, cálculo, dado ou regra de negócio foi alterado.
> - **Estado atual (v3.3.60, `versionCode` 164):** correções de apresentação da Retrospectiva + tela final consolidada + compartilhamento definitivamente corrigido. **(1) Bug raiz dos placeholders brutos:** todas as chamadas a `pluralStringResource(...)` em `RetrospectiveDialog.kt` (10 cartões) usavam a sobrecarga de **2 argumentos** do Compose (`pluralStringResource(id, quantidade)`), que só resolve singular/plural mas **não substitui** `%d`/`%1$d` pelo valor — por isso `"%d dias"` aparecia literalmente na tela. Corrigidas as 19 ocorrências para a sobrecarga de **3 argumentos** (`pluralStringResource(id, quantidade, quantidade)`), mesmo padrão já usado corretamente em `TravelerProfileScreen.kt`/`TravelsScreen.kt`/`RegistrarUtilizacaoScreen.kt` em outros pontos (um uso 2-arg residual, pré-existente e fora do escopo da Retrospectiva, permanece em `TravelerProfileScreen.kt:203`, `SummaryChip` — registrado como pendência, não corrigido). **(2) Gráfico de voos corrigido:** novo `FlightPathGraphic` (dentro de `RetrospectiveDialog.kt`) substitui a reta (`drawLine`) + ícone posicionado por `Alignment.TopEnd` (dois sistemas de coordenadas diferentes) por uma curva `Path.quadraticBezierTo` com o avião ancorado via `Modifier.offset` nas mesmas coordenadas em pixels do Canvas (`BoxWithConstraints`), rotacionado pelo ângulo real da tangente da curva (`atan2`). **(3) Tela final consolidada:** nova função compartilhada `buildRetrospectiveSummarySections()` (não-`@Composable`, usa `context.getString`/`getQuantityString`) monta, em texto puro, os mesmos indicadores já exibidos nos 8 cartões de dados, agrupados em seções — usada tanto por `ClosingPage` (agora rolável, `verticalScroll`) quanto por `RetrospectiveImageGenerator.generate()`, garantindo que a tela e a imagem compartilhada nunca divirjam. **(4) Botão Compartilhar — causa raiz corrigida:** antes existia uma corrida entre a geração automática (ao chegar no último cartão) e o toque do usuário — tocar durante `Generating` caía num `else -> Unit` silencioso. Novo fluxo em `RetrospectiveDialog.kt`: `generateImage()` + flag `autoShareOnReady` — tocar durante a geração marca "compartilhar assim que pronta" (nunca mais um toque sem efeito); `onShareTap` cobre todos os estados (`Ready` compartilha na hora, `Generating` só marca o flag, qualquer outro gera e marca o flag). `RetrospectiveImageGenerator.kt` foi reescrito para altura dinâmica (calculada a partir do conteúdo real de `buildRetrospectiveSummarySections`, sem limite fixo de 1080×1920) — nunca uma captura da área visível, sempre o resumo completo. Nenhum indicador, cálculo, dado, sequência de cartões ou regra de negócio foi alterado nesta rodada.
> - **Estado atual (v3.3.59, `versionCode` 163):** redesign completo da Retrospectiva Anual + correção do compartilhamento + acesso permanente no Perfil do Viajante — três ajustes consolidados, seguindo rigorosamente a referência de design `dados/Referencias/Redesign retrospectiva Trip Control.zip`. **(1) Identidade visual:** novo `RetrospectiveTheme.kt` — paleta exclusiva da Retrospectiva (`RetrospectiveColors`: bg/s0/s1/s2/s3/on/onv/ol/olv/p/pc/onp/warn), derivada das mesmas constantes de `Colors.kt`, com uma diferença deliberada: a cor Accent é ajustada automaticamente (mistura iterativa com branco/preto) até atingir contraste ≥ 4,5:1 contra o fundo — correção especificada na referência, exclusiva desta tela (`Theme.kt` global do app não foi tocado). `RetrospectiveDialog.kt` foi reescrito do zero com os 10 cartões em layout "cartão de embarque" (numerais heróis W800, graticule de fundo via `Canvas`, linha de voo tracejada com progresso, bilhetes com borda/gradiente), e cada página do `HorizontalPager` agora aplica opacidade proporcional à distância do cartão atual (`pagerState.currentPageOffsetFraction`) para uma transição Fade suave ao avançar/voltar — navegação por toque/deslize/zonas internas de cada página inalterada. `RetrospectiveImageGenerator.kt` foi reescrito para a mesma identidade visual (1080×1920, `RetrospectiveColors`), com layout adaptativo (indicadores de salas VIP/gastos somem quando ausentes). **(2) Compartilhamento corrigido:** `RetrospectiveDialog.kt` ganhou uma máquina de estados (`ShareState`: Idle/Generating/Ready/Failed) — a imagem começa a ser gerada automaticamente ao alcançar o último cartão (nunca por um botão), e o botão Compartilhar reage de verdade: abre o `Intent.ACTION_SEND` quando pronta, mostra "Gerando imagem…" enquanto gera, e oferece "Tentar novamente" + mensagem de erro em caso de falha — nunca mais fica sem resposta. **(3) Card permanente no Perfil do Viajante:** `RetrospectiveLoader.kt` (novo, `domain/usecase/`) extrai o carregamento que antes era exclusivo de `HomeViewModel.init{}` para ser compartilhado — `TravelerProfileViewModel.kt` agora também o injeta e carrega sempre a retrospectiva de "ano atual − 1" (sem janela de datas, diferente da Home, que continua restrita a 1-15/jan — nenhuma das duas regras foi alterada pela outra). `RetrospectiveEntryCard` (antes `private` em `HomeScreen.kt`) virou `internal` para ser reaproveitado por `TravelerProfileScreen.kt`, que o insere antes do primeiro `SummaryChip` ("XX viagens acumuladas"); ambas as telas abrem o mesmo `RetrospectiveDialog.kt`, nenhuma implementação duplicada. Mudança de modelo: `RetrospectiveUiState` passou a carregar `data: RetrospectiveData` (números puros) + `busiestMonthName: String?` em vez da antiga lista de `RetrospectiveCard`/`ProfileStatLine` genérica (removida — `buildRetrospectiveCards()` não existe mais); os cartões agora são compostos sob medida por categoria diretamente a partir de `RetrospectiveData`. **Nenhum indicador, cálculo, dado, sequência de cartões ou regra de negócio foi alterado nesta rodada** — `buildRetrospectiveData()` (a agregação em si) está intocada.
> - **Estado atual (v3.3.58, `versionCode` 162):** três ajustes. **(1) Destaque de viagem em andamento:** `TravelsScreen.kt` — `TravelCard` agora calcula `isTravelOngoing(startDate, endDate)` (comparação simples com `LocalDate.now()`, inclusiva nas duas pontas, recalculada a cada composição — nada persistido) e, quando verdadeiro, troca a borda do card de `BorderThin`/`outlineVariant` para `BorderMedium`/`colorScheme.primary` (cor Accent). Nenhuma outra propriedade do card mudou. **(2) Retrospectiva Anual (nova funcionalidade):** novo modelo `domain/model/RetrospectiveData.kt` (`RetrospectiveData` — números puros por ano; `RetrospectiveCard`/`RetrospectiveUiState` — já no formato `ProfileStatLine`/`StatArg`, o mesmo mecanismo de frases do Perfil do Viajante); `domain/util/RetrospectiveCalculator.kt` com `buildRetrospectiveData(...)` (agregação pura, sem Context, filtrando cada entidade pelo ano de referência — viagens por `startDate`, voos/outros-transportes/despesas por `date`, acessos de sala VIP por `dataHora` convertido para o fuso local) e `buildRetrospectiveCards(...)` (monta as frases finais, cartão a cartão, omitindo qualquer cartão sem nenhuma linha aplicável). `TravelerProfileCalculator.kt` teve `MIN_FOR_COMPARISON`/`singleMostCommonOrNull`/`transportTypeLabel` promovidos de `private` para `internal` (mesma assinatura/comportamento) só para serem reaproveitados pelo novo calculador, sem duplicar a regra de "mais comum sem empate". `AirportUtils.kt` ganhou `airportByIata()`/`haversineDistanceKm()` (distância estimada por Haversine sobre o catálogo `airports_tripcontrol.json` já existente, nunca um novo cálculo de duração/horas de voo). `HomeViewModel.kt` passou a injetar também `UtilizacaoRepository`/`ProgramRepository`/`ExpenseRepository`/`@ApplicationContext Context`, calculando a retrospectiva uma única vez em `init{}` (mesmo padrão "snapshot" já usado por `travelerCuriosity`) só quando a data local está entre 1º e 15/janeiro (ano de referência = ano atual − 1); `RetrospectiveUiState` fica `null` fora dessa janela ou quando o ano não tem nenhum dado. Novo card na Home (`RetrospectiveEntryCard`, mesmo estilo visual do `InfoRow` com borda Accent, nunca reaproveita nem altera o card Déjà Vu) abre `RetrospectiveDialog.kt` (novo arquivo) — primeiro uso de `HorizontalPager` no projeto; as zonas de toque de avançar/voltar ficam dentro do conteúdo de cada página (não como uma camada por cima do Pager inteiro) para não brigar com o gesto nativo de arrastar. Ao alcançar o último cartão, `RetrospectiveImageGenerator.kt` (novo arquivo) desenha uma imagem PNG via `Canvas`/`Bitmap` nativos (sem IA, sem serviço externo, funciona offline) com os principais indicadores, salva em `context.cacheDir/retrospective/`, compartilhada via `Intent.ACTION_SEND` + novo `FileProvider` (`AndroidManifest.xml`, autoridade `${applicationId}.fileprovider`, só expõe essa subpasta do cache via `res/xml/retrospective_file_paths.xml`). Novos ícones `AppIcons.AutoAwesome`/`AppIcons.Share`. Novas strings/plurals `retrospective_*` em `values`/`values-en`/`values-es` (as 3 locales do projeto, mesma convenção de sempre). **(3) Categorização automática — mais palavras-chave:** `ExpenseCategoryKeywordMatcher.kt` ganhou uma lista bem mais ampla de sinônimos para as 8 categorias já existentes (nenhuma nova, nenhuma despesa antiga reclassificada).
> - **Estado atual (v3.3.57, `versionCode` 161):** dois ajustes pontuais no formulário de despesas (`ExpenseFormViewModel.kt`). **(1) Proprietário como padrão na divisão:** o bloco de inicialização de despesa nova (`existing == null`) foi unificado — tanto o caminho manual quanto o de vínculo (Hospedagem/Aluguel de Carro/Outro Transporte) agora sempre partem de `selectedParticipantIds = setOfNotNull(owner?.id)` (antes, o caminho manual selecionava todos os participantes por padrão). `payerId` já era sempre o proprietário; `resolvedShares()`/`ExpenseSplitCalculator` não mudaram — já tratam qualquer conjunto concreto de ids, inclusive um único id. Edição de despesa existente carrega sempre de `ExpenseShareEntity`, não passa por esse bloco. **(2) Categorização automática pela descrição:** novo `domain/util/ExpenseCategoryKeywordMatcher.kt` — objeto sem estado, local/determinístico (sem IA/API externa), que casa a descrição normalizada (`normalizeForSearch()`, já usado por `AutocompleteRepository`) palavra a palavra contra um mapa fixo de palavras-chave → `ExpenseCategory` (água/comida/almoço/janta → `FOOD`; uber/táxi → `TRANSPORT`; show/ingresso/entrada → `EVENTS`; parque → `LEISURE`). Novo campo `ExpenseFormUiState.categoryManuallySet: Boolean` — `setCategory()` (chamada pelos chips) sempre marca `true`; a partir daí `setDescription()` para de aplicar sugestões automáticas na mesma sessão de formulário. Despesa existente com `category` já salva nasce com `categoryManuallySet = true` (nunca recategoriza uma despesa antiga ao só editar a descrição). Sem correspondência de palavra-chave, a categoria atual é preservada sem alteração. Nenhuma categoria nova foi criada; nenhuma mudança de schema Room/Hilt.
> - **Estado atual (v3.3.56, `versionCode` 160):** correções de segurança derivadas da auditoria completa `SECURITY_AUDIT_2026-10-18.md` (ver também `KNOWN_ISSUES.md` seção 5.8). **(1)** Diretórios de worktree Git órfãos (`.claude/worktrees/agent-a1548b8fad2145e81/`, `.../agent-ab6efc0d1ec80ea2d/`) continham 3 arquivos `client_secret_*.json` (Google OAuth, tipos Android/Upload/Web) e 3 `.txt` descritivos — verificado que não eram worktrees ativas (`git worktree list` não as listava) e que todo seu conteúdo era estritamente mais antigo que a árvore atual; ambos excluídos por completo. **(2)** O bloco que lia `RAPID_API_KEY` de `local.properties` e gravava `BuildConfig.DEFAULT_RAPID_API_KEY` foi removido de `app/build.gradle.kts` — nenhum build mais compila essa chave. **(3)** `BackupData.contentChecksum` (novo campo, `BackupModels.kt`) — SHA-256 do conteúdo (sem chave secreta, não é uma assinatura criptográfica), calculado em `BackupManager.exportToJson()` e reconferido em `importFromJson()` antes de qualquer gravação no banco; um backup com conteúdo alterado sem recalcular o checksum é rejeitado; backups anteriores a esta versão (`contentChecksum == null`) continuam aceitos sem a verificação. Testado em `BackupIntegrityChecksumRobolectricTest.kt` (round-trip, adulteração detectada, compatibilidade com backup legado). **(4)** `android:allowBackup` → `"false"` em `AndroidManifest.xml`; `android:dataExtractionRules`/`android:fullBackupContent` removidos; `res/xml/data_extraction_rules.xml`/`backup_rules.xml` excluídos (sem mais referência) — o backup/restore próprio do app (Drive App Data + local via SAF) é um mecanismo totalmente independente, não afetado. **(5)** `GoogleAuthManager.kt`: `Log.i(TAG, "Signed in as $email")` → `Log.i(TAG, "Signed in")` (e-mail nunca mais vai para o Logcat, nem em builds Release). **(6)** `app/build.gradle.kts`: `gradle.taskGraph.whenReady` agora lança `GradleException` se uma task de Release for solicitada sem `KEYSTORE_PATH` válido — nunca mais cai silenciosamente para a keystore de Debug; não afeta `assembleDebug`/outras tasks. **Pendências externas, não executáveis a partir deste repositório:** rotação da chave RapidAPI (SEC-002, requer acesso à conta RapidAPI) e autenticação do backend Cloud Run de voos (SEC-001, requer mudança no serviço Cloud Run, código fora deste repositório) — ambas continuam abertas, documentadas em `KNOWN_ISSUES.md`.
> - **Estado atual (v3.3.55, `versionCode` 159):** quatro ajustes pontuais. **(1) Reversão do pacote de ícones:** o pacote "2026_02" (ativo desde a v3.3.54) foi revertido para o "2026_01" — mesmos arquivos binários de volta em `app/src/main/res/mipmap-*`, nenhuma referência de código alterada. O pacote "2026_02" foi preservado em `app/icon_backups/pacote_2026_02_ativo_ate_2026-10-18/` (mesmo padrão de backup inerte já usado para o "2026_01", que permanece intacto em sua própria pasta). **(2) Curiosidade histórica em "Estatísticas para nerds":** nova seção/`StatSection` fixa com a primeira versão já publicada do app (`v1.0.0`, 13/06/2026, literal em `NerdStatsScreen.kt` — não deriva de `BuildConfig`/`versionCode`, nunca muda com a versão instalada). **(3) Bloqueio de exclusão individual de backup travado:** `ManageCloudBackupsScreen.kt` passou a checar `backup.locked` antes de abrir a confirmação de exclusão — se travado, chama `ManageCloudBackupsViewModel.notifyDeleteBlockedByLock()` (emite a mensagem "Backup protegido contra exclusão. Desbloqueie este backup antes de excluí-lo." pelo mesmo canal `_message`/snackbar já existente) em vez de abrir o `AppDeleteDialog`; o fluxo de exclusão de backup destravado e o de "Excluir todos os backups" (que já preservava travados) não foram alterados. **(4) Auditoria das Licenças de código aberto:** comparado `LicensesScreen.kt` com as dependências reais de `app/build.gradle.kts` — removida "Android Image Cropper" (nunca foi uma dependência do projeto, confirmado por busca no código e no Gradle); adicionadas três dependências reais que não apareciam: **Kotlin Coroutines** (`kotlinx-coroutines-android`/`-play-services`, Apache 2.0), **Google Play Core** (`app-update-ktx`, usada por `InAppUpdateChecker.kt`, Termos Google) e **Google libphonenumber** (usada por `PhoneFormat.kt`, Apache 2.0).
> - **Estado atual (v3.3.53, `versionCode` 157):** correção de Force Close na tela "Estatísticas para nerds" (introduzida na v3.3.52). Causa raiz, confirmada por inspeção de bytecode: `androidx.room.Database` tem `@Retention(RetentionPolicy.CLASS)` (`kotlin.annotation.Retention` = `BINARY`) — portanto `AppDatabase::class.java.getAnnotation(Database::class.java)` sempre retorna `null` em runtime, e o `!!` usado em `AppDiagnosticsRepository.get()` (`data/repository/AppDiagnosticsRepository.kt`) para ler `schemaVersion`/`declaredEntityCount` disparava `NullPointerException` assim que a tela era aberta. Corrigido: `schemaVersion` passou a vir de `database.openHelper.readableDatabase.version` (o `PRAGMA user_version` real do banco já aberto, sem reflexão); `declaredEntityCount` passou a vir de uma nova constante `AppDatabase.ENTITY_COUNT = 23` (`data/local/db/AppDatabase.kt`, companion object, ao lado de `DB_NAME`), com comentário explicando que deve ser mantida manualmente em sincronia com a lista `entities = [...]` da anotação — nenhuma outra métrica, tela ou arquivo foi alterado.
> - **Estado atual (v3.3.76, `versionCode` 180; Room `version` 43):** portão inativado por `GateFeature.ENABLED = false` (`notifications/GateFeature.kt`) — a AeroDataBox não tem portão de aeroportos brasileiros. Com a chave desligada: `FlightFormScreen`/`FlightViewScreen` usam o layout anterior (sem campo Portão); `FlightNotificationManager` (construtor `@Inject` passa `GateFeature.ENABLED`; construtor `internal` com `gateEnabled` para testes) não agenda as consultas e monta "Embarque aberto" sem portão; `GateRefreshReceiver` retorna logo no início. `cancelAlertsForFlight` continua cancelando os 6 PendingIntents (limpa consultas agendadas pela v3.3.75). Dados (`flights.gate`, `originGate`, `N/A` ao salvar) seguem ativos. Para religar: chave `true`.
> - **Estado anterior (v3.3.75, `versionCode` 179; Room `version` 43):** portão de embarque. `FlightEntity.gate: String?` (`MIGRATION_42_43`), `GATE_NOT_AVAILABLE = "N/A"` e `normalizeGate()` (vazio/"N/A" → null) em `FlightEntity.kt`; `FlightDao.updateGate` (UPDATE direto, nunca REPLACE). `FlightLookupResult.gate` lê `originGate` do backend. `FlightsViewModel`: `setGate`, busca preenche portão ou "N/A", salvar vazio → "N/A". UI: `FlightFormScreen` (linha Assento|Portão), `FlightViewScreen` (Número 50% | Assento 25% | Portão 25%). Notificações: `FlightNotificationManager` ganhou `enum BoardingAlert` (OPEN +2/+4, CLOSING +3/+5 — offset do alerta / da consulta), `rescheduleBoardingAlert`, `boardingAlertBody`; `scheduleAlertsForFlight` agenda também 2 alarmes de consulta 1 min antes (`GATE_REFRESH_LEAD_MS`) para `GateRefreshReceiver` (manifesto, `goAsync` com prazo de 9s, Hilt via `EntryPoint`) → `GateRefresher.refresh` (API → `decideGate` → `updateGate` → regrava o alerta no mesmo requestCode/horário). `cancelAlertsForFlight` cancela os 6.
> - **Estado anterior (v3.3.74, `versionCode` 178; Room `version` 42):** exportação de despesas para o Split2U. `domain/usecase/Split2UExportBuilder.kt` (puro, testável em JVM) monta o JSON do formato de intercâmbio v1 e valida (sem despesas / moedas misturadas / `PESO` sem ISO / valor ≤ 0 / soma das partes ≠ valor → `Split2UExportError`). `data/export/Split2UExporter.kt` (`@Singleton`) lê a viagem pelos repositórios, grava em `cache/split2u/` (`writeToCache` apaga os anteriores) e devolve a URI do `FileProvider` (`${applicationId}.fileprovider`, `res/xml/file_paths.xml` expõe só `cache/split2u/`); o companion tem `buildSplit2UIntent` (explícito, `setPackage("com.split2u.app")`) e `buildShareIntent` (chooser). `ui/screens/expenses/Split2UExportViewModel.kt` é um ViewModel separado (o `ExpensesViewModel` não foi tocado) com `busy` e `events` (`Deliver`/`Message`). `ExpensesScreen.kt`: botão após "Ver Resumo", `ActivityNotFoundException` → diálogo Salvar arquivo (`CreateDocument`) / Compartilhar / Cancelar; mensagens por `Toast`. Manifesto: `<queries><package android:name="com.split2u.app"/></queries>` + provider. `ExpenseCurrency.PESO` não tem código ISO e bloqueia a exportação.
> - **Estado atual (v3.3.73, `versionCode` 177; Room `version` 42):** LIM-019 resolvido — `ExpenseFormViewModel.save()` lê o `createdAt` do registro com o mesmo id (`expenseRepository.getById(id)`) e o repassa ao `ExpenseEntity`; sem registro (despesa nova), usa a hora atual. Editar uma despesa não muda mais sua posição na ordem por registro nem o grupo recorrente. Despesas editadas antes desta versão mantêm a data da última edição (irrecuperável).
> - **Estado atual (v3.3.72, `versionCode` 176; Room `version` 42):** três ajustes no formulário de despesas, todos em `ExpenseFormViewModel` (sem mudança de schema/backup). **(1) Execução única do salvamento:** `saveInProgress` (`AtomicBoolean`) com `compareAndSet` antes de lançar a corrotina; só é liberado em caso de falha (exceção de `expenseRepository.save`, que é transacional — `CancellationException` é relançada). Despesa nova usa `newExpenseId`, sorteado uma vez por ViewModel (antes era um UUID novo por chamada — a causa dos duplicados). `ExpenseFormUiState.isSaving` desabilita o botão e `saveFailed` mostra `expense_save_error`; o formulário não é limpo. **Consequência:** um mesmo `ExpenseFormViewModel` grava só uma vez — testes que precisem de várias despesas devem abrir um ViewModel por despesa. **(2) `setPayer`** acrescenta o pagador a `selectedParticipantIds` (via `resetToEqualOnParticipantChange`, então CUSTOM volta para EQUAL) se ele ainda não estiver; nunca remove ninguém. **(3) Grupo recorrente:** `domain/usecase/RecurringParticipantGroup.find` (função pura): as `REQUIRED_CONSECUTIVE = 3` despesas mais recentes da viagem (por `createdAt` desc) com o mesmo conjunto exato de participantes das parcelas, tamanho ≥ 2 e todos ainda viajantes → seleção inicial de toda despesa nova (manual ou vinda de "Valor Pago"); senão, o padrão de antes (só o proprietário). Calculado no `init`, nada persistido. Atenção (LIM-019): editar uma despesa regrava o `createdAt` dela, então uma despesa antiga editada passa a contar como "a mais recente" para o padrão.
> - **Estado atual (v3.3.71, `versionCode` 175; Room `version` 42):** o pequeno ícone das notificações (`res/drawable/ic_flight_notif.xml`, único `smallIcon` do app, usado só em `FlightAlarmReceiver`) passou a apontar para a direita: o `path` original foi envolvido num `<group android:pivotX="12" android:pivotY="12" android:rotation="90">`, sem redesenhar a silhueta. Motivo: apontando para cima, confundia-se com o ícone de modo avião do sistema. Nada mais nas notificações mudou. Coberto por `FlightNotificationIconRobolectricTest` (renderização nativa do Robolectric, `@GraphicsMode(NATIVE)`). Aparência na barra de status de um aparelho real **não foi validada** nesta rodada.
> - **Estado atual (v3.3.70, `versionCode` 174; Room `version` 42):** **(1) Excluir cartão preserva o histórico.** `utilizacoes.beneficioId` agora é anulável com FK `ON DELETE SET NULL` (era `CASCADE`) e a entidade ganhou `cardNome`/`cardBanco`/`cardLast4`/`programaNome` (anuláveis) — `MIGRATION_41_42` recria a tabela, copia tudo e preenche esses campos a partir de `cards`/`programs`. `CardRepository.delete` chama `CardDao.deletePreservingHistory` (`@Transaction`: grava a identificação nas utilizações do cartão e só então apaga o cartão; benefícios saem por CASCADE). `RegistrarUtilizacaoViewModel` já grava os campos no registro. `HistoryViewModel` usa cadastro atual → campos históricos → "Cartão removido". `utilizacoes.cardId` continua sem FK (referência histórica). **Atenção:** remover um programa na edição do cartão continua apagando o histórico dele, agora via `utilizacaoRepository.deleteByBeneficio` explícito em `CardEditViewModel.performSave` — não remover essa chamada sem rever o aviso `card_edit_remove_program_body`. Em `BackupManager`, utilizações com `beneficioId` nulo são válidas na importação e o retrato do histórico é regravado após um `clear()` (a FK não apaga mais as linhas sozinha). **(2)** Meus Cartões ordena por `createdAt` desc em `CardsViewModel` (o DAO segue ASC porque `getActiveCards()` alimenta outras telas). **(3)** `AccessOptionUi` tem `cardName` ("Nome Banco") + `cardLast4`; `AccessSheetContent` desenha os dígitos num `Text` próprio que não quebra. **(4)(5)** `PeoplePickerSheet`: coluna sem rolagem externa, `LazyColumn` com `weight(1f, fill = false).heightIn(max = 320.dp)` e rodapé (formulário + botões) numa coluna própria com `verticalScroll` — não voltar a envolver a `LazyColumn` num `verticalScroll` (era a causa da rolagem em blocos). O `ModalBottomSheet` do Material 3 1.3 já aplica `imePadding()` no próprio contêiner. `TravelEditScreen` tem `managingPeople` (`rememberSaveable`): vira `true` ao tocar em "Gerenciar pessoas" (a folha sai da composição antes da navegação) e volta a `false` no `ON_RESUME` da entrada da viagem. Teclado/rolagem/navegação **não foram validados em dispositivo** (a gravação de tela citada no pedido não estava acessível à sessão).
> - **Estado atual (v3.3.69, `versionCode` 173):** `PeoplePickerSheet` (Selecionar pessoas) passou a aplicar `imePadding()` + `navigationBarsPadding()` + `verticalScroll` no conteúdo da folha — o `ModalBottomSheet` roda em janela própria e não repassa o IME ao conteúdo, então o formulário "Cadastrar nova pessoa" ficava atrás do teclado. Ordem importa: `imePadding()` antes de `navigationBarsPadding()`. Mudança só visual/de layout; validar manualmente no aparelho (Robolectric não reproduz IME de forma confiável).
> - **Estado atual (v3.3.68, `versionCode` 172):** `buildCompanionStats` (e portanto total de companheiros, viagens compartilhadas, dias juntos, mais frequente e ranking) agora recebe **todas** as viagens (`travels`), não só as concluídas — viagens futuras e em andamento já cadastradas contam na hora. Não existe estado "cancelada" em `TravelEntity` e excluir uma viagem a remove de verdade (CASCADE nos vínculos), então só as existentes entram; não criar um critério de cancelamento sem um campo de estado no modelo. `personTripCounts` (`PersonTripCounts.kt`) passou a devolver só `Map<personId, total de viagens vinculadas>` e é o mesmo conjunto usado por Pessoas e pelo Perfil — `PersonWithTrips.tripCount`; o "· N concluídas" da v3.3.67 foi removido. As demais categorias do Perfil continuam usando só viagens concluídas (`isCompletedTrip`, que segue em `PersonTripCounts.kt` por ser usado por `buildTravelerProfile`). Ranking denso, top-5 posições com empatados, regra do proprietário e ids globais inalterados. Testes não executados.
> - **Estado atual (v3.3.67, `versionCode` 171):** três blocos, sem mudança de schema (banco 41). **(1) Estatísticas de companheiros:** a divergência entre Pessoas (11) e Perfil (9) vinha de critérios diferentes — Pessoas contava todos os vínculos, o Perfil só viagens concluídas e uma única vez. Agora `domain/util/PersonTripCounts.kt` (`personTripCounts`, `isCompletedTrip`) é a única fonte; `PeopleViewModel` observa pessoas+viagens+vínculos (`TripParticipantDao.observeAll`) e mostra "N viagens · M concluídas" quando diferem; `TravelerProfileViewModel` recalcula quando viagens/vínculos/pessoas mudam. O `COUNT(*)` da `PersonDao` foi removido de propósito — não reintroduzir uma segunda contagem. **(2) Ranking:** `buildCompanionStats` seleciona `position <= 5` (ranking denso, todos os empatados) — sem `take(5)`. **(3) Backup em 11 categorias:** `BackupSection` = settings, lounges, cards, programs, history, flights, airlines, travels (chaves antigas) + `people`, `expenses`, `guide` (`sinceVersion = 12`); `FORMAT_VERSION = 12`. Posse dos dados: Viagens = travels, travel_flight, lodging, car_rental, other_transport, destination, trip_participants; Pessoas = people; Despesas e Acertos = expenses, expense_shares, settlements, expense_closures; Guia = travel_guide_entries. Campos dos módulos novos são **anuláveis** em `BackupData` (null = o arquivo não traz o módulo; lista vazia = existia e estava vazio) e `BackupData.availableSections()` decide o que um arquivo oferece (arquivos < v12 carregam Pessoas/Despesas/Guia dentro de Viagens). `BackupSection.requires`: Histórico → Cartões+Programas+Salas; Despesas → Viagens (UI via `BackupSection.toggled`; motor lança `BackupDependencyException`). Viagens sem Despesas devolve as despesas das viagens que sobrevivem (snapshot, pois o CASCADE as apagaria); Pessoas sozinha usa `PersonDao.deleteUnreferencedNonOwner`; Guia é independente. `BackupManager.inspect` + `SettingsViewModel.inspectBackup/inspectCloudBackup` alimentam o diálogo (só categorias presentes). Preferências novas no backup (todas opcionais): `themePreferenceSet` (corrige "Seguir o sistema"), `autoBackupEnabled`, `travelModeBackupEnabled`, filtros de Salas VIP, `expenseValuesHidden`. `AutoBackupScheduler` observa essas preferências. `importBackup` local usa `suppressAutoBackup`. **Atenção:** nova categoria de dados = decidir dono (qual `BackupSection`), campo anulável em `BackupData`, `TRACKED_TABLES`/observador, e dependências. **Testes não foram executados nem atualizados** (instrução do usuário): os testes que constroem `BackupManager` (parâmetro `cloudBackupPreferences`) ou leem `BackupData.expenses/travelGuideEntries` (anuláveis) precisam de ajuste mecânico para voltar a compilar.
> - **Estado atual (v3.3.66, `versionCode` 170):** cinco ajustes pontuais sobre o Cadastro Global de Pessoas, sem mudança de schema (banco 41) nem de formato de backup. (1) `PeopleScreen`: inativar passa por `AlertDialog` de confirmação (`inactivateTarget`); reativar segue direto. (2) `TravelEditScreen`: a lista de "Viajantes" é **ordenada só na apresentação** (proprietário primeiro, depois nome atual da pessoa por `normalizeForSearch`); `participants` do rascunho e os ids de vínculo não são reordenados. (3) `PersonName.kt`: `formatPersonName` capitaliza também depois de `(`; `personInitials` usa 1ª letra do primeiro nome + 1ª do último (partículas ignoradas) e, com parêntese final, a 1ª letra do conteúdo dele. `PersonRepository.normalizeStoredNames()` (chamado em `DatabaseSeeder.ensureTripOwnersIfNeeded`) reaplica a regra aos nomes já gravados — idempotente, só nome da pessoa e nome exibido dos vínculos, nunca snapshots de Despesas. (4) `TravelerProfileScreen`: o `contentPadding` inferior da `LazyColumn` soma `WindowInsets.navigationBars` (o NavHost não consome esse inset em telas fora da barra inferior; mesmo padrão de `ManageCloudBackupsScreen`). (5) `buildCompanionStats`: `CompanionRank.position` agora é **ranking denso** (índice do valor distinto + 1); a seleção do top 5 (empatados na 5ª pessoa), o "mais frequente" e os totais não mudaram. **Testes não foram executados nem criados nesta versão** (instrução do usuário).
> - **Estado atual (v3.3.65, `versionCode` 169):** **Cadastro Global de Pessoas** + seleção de pessoas nas viagens + estatísticas de companheiros no Perfil do Viajante. **Banco 40 → 41** (`MIGRATION_40_41`), backup `CURRENT_VERSION` 11. Modelo: `PersonEntity` (`people`) é a pessoa global; `TripParticipantEntity` continua sendo o **vínculo** viagem↔pessoa e ganhou `personId` + índice único `(tripId, personId)` — o **id do vínculo é o id histórico de viajante que Despesas referencia (sem FK, com snapshots de nome) e nunca pode ser reescrito**. O proprietário é a pessoa de id fixo `PersonEntity.OWNER_ID`, com nome sempre vindo de Configurações via `PersonRepository.syncOwnerName` (chamado em `SettingsViewModel.setNome`, `DatabaseSeeder.ensureTripOwnersIfNeeded`, `PeopleViewModel`, `TravelEditViewModel` e após restaurar viagens/configurações). Regras de nome em um único lugar: `domain/util/PersonName.kt` (`formatPersonName`, `personNameKey`, `personInitials`); agrupamento de viajantes antigos em pessoas em `PersonLinkPlanner` (migration e restauração de backup antigo). Exclusão definitiva só sem vínculos (`PersonDao.deleteIfUnused`, guarda na própria query); com histórico só inativação. UI: `Screen.People` (Configurações → Cadastros → Pessoas, logo após Aparência), `PeopleScreen/ViewModel`, `PeoplePickerSheet` (folha de seleção da edição de viagem; `peoplePickerOpen`/`pickerSelection` ficam no `TravelEditViewModel` para sobreviver à ida a "Pessoas"). Perfil: `buildCompanionStats` em `TravelerProfileCalculator` (só viagens concluídas, dias inclusivos, proprietário fora, empates compartilham posição). **Atenção ao evoluir:** (1) não reescrever ids de `trip_participants`; (2) toda tabela nova que entre no backup entra em `AutoBackupScheduler.TRACKED_TABLES`; (3) `TripParticipantEntity.personId` nulo = viajante legado (nome repetido na mesma viagem ou em branco), preservado só por causa de Despesas e ignorado nas estatísticas — salvar a viagem pela edição o remove do rascunho se o usuário o excluir. **Testes não foram executados nesta versão** (instrução do usuário); só os fontes de teste foram ajustados para compilar.
> - **Estado atual (v3.3.64, `versionCode` 168):** rodada de melhorias incrementais após análise completa do projeto — sem mudança de schema (`AppDatabase.version` continua 40), de formato de backup (`CURRENT_VERSION` 10) ou de arquitetura. (1) `FlightsViewModel.saveFlight()` agora lê o voo existente ao editar e preserva os campos que o formulário não edita (`linkedExpenseId`, `createdAt`, `hiddenFromActive`) — **qualquer campo novo em `FlightEntity` que não esteja no formulário precisa ser preservado ali**, senão a edição o zera. (2) Voo com `hiddenFromActive` não recebe alertas: `AlarmReconciler.rescheduleAll()` cancela e pula, `saveFlight()` não agenda. (3) `AutoBackupScheduler.TRACKED_TABLES` é a lista de tabelas que marcam "alterações pendentes" — toda tabela nova que entre no backup precisa entrar nela (`AutoBackupTrackedTablesRobolectricTest` falha se faltar; fora, de propósito, só `cities` e `autocomplete_entries`). (4) `BackupManager.checksumMatches()` aceita o checksum pela reserialização com o modelo atual **ou** pelo hash da árvore JSON do próprio arquivo — é o que permite acrescentar campos a `BackupData`/entidades sem invalidar backups antigos; não remover a segunda checagem. (5) `FlightNotificationManager`: alarme exato quando `SDK < S || canScheduleExactAlarms()`. (6) `CloudRunFlightProvider`: parsing extraído para `parseFlightLookupResult()` (JSON `null` nunca vira o texto "null"). (7) `FlightSettingsViewModel` ganhou `AlarmReconciler` e reagenda alertas ao salvar uma companhia; horas de check-in `0` voltam a 48. (8) **Decisão de produto:** o selo "Acesso" (`AccessChecker.isCoberta`) significa cobertura por programa, não saldo — ISSUE-003 encerrada, não "corrigir". **Testes:** `./gradlew testDebugUnitTest` voltou a completar; antes travava em `HomeLastDayMessageRobolectricTest`. 313 testes em 53 classes. Ponto conhecido: `ExpensesEmptyStateRobolectricTest` (testes de "ocultar valores") falha de forma intermitente por instabilidade do ambiente de teste — ver `KNOWN_ISSUES.md` DEBT-005; rodar de novo antes de concluir que algo quebrou.
> - **Estado atual (v3.3.63, `versionCode` 167):** o módulo **Retrospectiva Anual** foi **removido por completo do aplicativo**, a pedido explícito do usuário ("não estou satisfeito com o módulo de retrospectiva"). Tudo que existia dele — card de entrada na Home e no Perfil do Viajante, diálogo de apresentação com os cartões e o compartilhamento de imagem-resumo, notificação anual de 1º de janeiro, e o deep link `loungeflightcontrol://retrospective` — deixou de existir. Nenhuma outra funcionalidade foi afetada: a infraestrutura de alarmes/notificações (`AlarmManager`/`FlightNotificationManager`/`AlarmReconciler`), a navegação (`AppNavGraph`), o Perfil do Viajante e as três funções de `TravelerProfileCalculator.kt`/`TravelDetailScreen.kt` cuja visibilidade havia sido ampliada de `private` para `internal` só para o módulo reaproveitar (revertidas a `private`) continuam funcionando exatamente como antes da Retrospectiva ter existido. O `FileProvider` do `AndroidManifest.xml` também foi removido — existia apenas para compartilhar a imagem-resumo da Retrospectiva e não tinha nenhum outro uso no app. Nenhuma migração de schema do Room foi necessária (o módulo nunca teve tabela própria). Ver `CHANGELOG.md` v3.3.63 para a lista completa de arquivos excluídos/editados. **Qualquer seção abaixo (histórico) que ainda descreva a Retrospectiva Anual como existente reflete apenas o registro histórico de quando ela foi implementada — não representa mais o estado atual do app.**
> - **Estado atual (v3.3.52, `versionCode` 156):** remoção completa da antiga tela de créditos e do gesto de 7 toques em "Sobre" (`SettingsScreen.kt`) — `aboutTapCount`/`lastAboutTapAt`/`consumingExtraTaps` e `CreditsScreen.kt`/rota `credits` (`Screen.kt`/`AppNavGraph.kt`) excluídos. A seção Sobre agora tem 3 blocos fixos, nesta ordem: **Licenças de código aberto** → nova `LicensesScreen.kt` (`ui/screens/licenses/`), sem ViewModel, tema/cor de destaque normais (nunca a paleta fixa/rolagem automática da antiga tela), com o mesmo conteúdo de bibliotecas/fontes de dados/APIs/aviso legal/copyright de antes (recursos `credits_*` renomeados para `licenses_*`; a antiga seção "Licenças", sempre vazia, deixou de existir); **Estatísticas para nerds** → nova `NerdStatsScreen.kt`/`NerdStatsViewModel.kt` (`ui/screens/nerd_stats/`), só números/rótulos (sem gráficos), exclusivamente fatos técnicos do app/infraestrutura — nunca dados de viagens/voos/despesas/Salas VIP do usuário (isso já é o Perfil do Viajante). Fonte dos números: novo `AppDiagnosticsRepository.kt` (`data/repository/`) — `schemaVersion`/`declaredEntityCount` via reflexão na anotação `@Database` de `AppDatabase` (nunca duplicados como literal), `realTableCount` via `sqlite_master` (deliberadamente distinto de `declaredEntityCount` — nem toda entidade Room é uma tabela 1:1), tamanho do banco via `context.getDatabasePath(AppDatabase.DB_NAME)`, espaço total do app via soma recursiva de `context.dataDir`, `definedMigrationsCount` via `ALL_MIGRATIONS.size` (novo array em `AppMigrations.kt`, extraído do `.addMigrations(...)` de `AppModule.kt` — mesma lista, mesma ordem, sem duplicar o número em outro lugar), `backupFormatVersion` via novo `BackupManager.currentBackupFormatVersion()` (expõe a constante privada já existente), `lastCloudBackupAtMillis` via `CloudBackupPreferences.lastBackupAt` (já existente). Catálogos embarcados: `CityRepository.count()` e `SalaVipRepository.countStandard()` (nova query `SalaVipDao.countStandard()`, filtra `isCustom = 0` — nunca conta salas do próprio usuário) e `airportsCatalogCount()` (novo wrapper público em `AirportUtils.kt`, reaproveita o cache em memória já existente de `loadAirports()`). Ambiente via `android.os.Build.*`. `minSdk`/`targetSdk` lidos em runtime via `context.applicationInfo` — nunca duplicados como literais do `build.gradle.kts`.
> - **Estado atual (v3.3.51, `versionCode` 155):** reformulação completa da paleta de cores de destaque. `AccentOption.kt`/`Colors.kt` (`ui/theme/`) substituíram os 7 esquemas anteriores pelos 8 definitivos — ver seção 12 ("Cores de destaque") para a tabela completa; `PETROLEUM` continua o padrão, inalterado. Os 3 esquemas descontinuados (`SKY_BLUE`/`#009CDE`, `ORANGE_GOL`/`#FF6A13`, `CHERRY_LATAM`/`#D7195B`) foram removidos do enum, do seletor em `SettingsScreen.kt` (que já itera `AccentOption.entries` genericamente, sem mudança de código necessária ali) e dos recursos de string correspondentes. Nova validação em `UserPreferences.accentColor` (`VALID_ACCENT_HEXES`, lista duplicada deliberadamente dos hexes de `AccentOption` para não inverter a dependência data→domain) substitui automaticamente por `DEFAULT_ACCENT` (`#4A94D0`) qualquer hex salvo que não pertença mais à paleta — cobre tanto a leitura normal pós-atualização do app quanto a restauração de um backup antigo (`BackupManager.importFromJson()` chama `setAccentColor(data.accentColor)` sem validar; é a leitura subsequente de `accentColor` que corrige o valor), sem exigir ação do usuário e sem alterar o formato do backup. Cores semânticas (sucesso/alerta/erro) e o esquema isolado do minigame `com.dantweet.minigameflight` (easter egg de Voos, paleta própria não ligada à preferência do usuário) não foram tocados.
> - **Restauração de backup em nuvem unificada:** a opção separada "Restaurar Backup da Nuvem" (com picker próprio) foi **removida** da tela "Backup em Nuvem" (`BackupCloudScreen.kt`) — a tela agora só tem Conectado como / Backup na Nuvem / Backup Automático Semanal / Backup no Modo Viagem / Gerenciar Backups em Nuvem / Sair da Conta Google. Cada backup em "Gerenciar backups em nuvem" (`ManageCloudBackupsScreen.kt`) ganhou uma ação **Restaurar** (ordem `Restaurar | Lock | Excluir`), que chama diretamente `SettingsViewModel.restoreSelectedBackup(fileId)` — mesmo mecanismo de restauração de sempre (`CloudBackupManager.restoreBackup()`, mesma confirmação destrutiva `DestructiveRestoreConfirmDialog`), sem picker intermediário, já operando sobre o arquivo exato daquela linha. `SettingsViewModel` perdeu o picker antigo (`openRestorePicker`/`showBackupPicker`/`availableBackups`), que ficou órfão após a remoção da opção da tela principal.
> **Lacuna documental conhecida:** as seções 1–53 abaixo foram escritas incrementalmente até a v2.5.0 (`versionCode` 48) e ainda descrevem corretamente a arquitetura de base daquele momento. Entre a v2.5.0 e a v2.9.5 (`versionCode` 80, primeira entrada hoje presente em `CHANGELOG.md`) não há registro narrativo disponível nesta sessão de auditoria/atualização para reconstruir o que mudou — não foi inventado conteúdo para esse intervalo; ele fica marcado como pendente de reconstrução caso o histórico de commits/CI permita recuperá-lo depois. **A seção 54 documenta a auditoria de segurança de 2026-08-31; as seções 55–57 consolidam o que é possível confirmar hoje pelo código para os módulos Viajantes e Despesas/Acertos (v3.1.0/v3.1.1) e para os ajustes de filtros de Salas VIP (v2.10.9/v2.10.10); a seção 58 documenta a mensagem de último dia da viagem e a animação ao favoritar Sala VIP (v3.1.2); a seção 59 documenta o botão Salvar em Idioma e Região (v3.1.3)** — sem tentar reconstruir a numeração de versão exata de tudo que aconteceu entre a v2.5.0 e essas entregas.
> As seções 1–39 foram escritas incrementalmente até a v2.2.1 e ainda descrevem corretamente a arquitetura de base — algumas datas/números de versão citados inline (ex.: "Room v23", "histórico de 3 backups") ficaram desatualizados por mudanças posteriores; onde isso acontece, a seção mais recente relevante (40+) tem a correção. A seção 40 consolida tudo que mudou entre a v2.2.2 e a v2.3.1; a seção 41 consolida tudo que mudou entre a v2.3.1 e a v2.3.4; a seção 42 consolida tudo que mudou entre a v2.3.4 e a v2.3.5; a seção 43 consolida tudo que mudou entre a v2.3.5 e a v2.3.6; a seção 44 consolida tudo que mudou entre a v2.3.6 e a v2.3.7; a seção 45 consolida tudo que mudou entre a v2.3.7 e a v2.3.8; a seção 46 consolida tudo que mudou entre a v2.3.8 e a v2.3.9; a seção 47 consolida tudo que mudou entre a v2.3.9 e a v2.3.10; a seção 48 consolida tudo que mudou entre a v2.3.10 e a v2.3.11; a seção 49 consolida tudo que mudou entre a v2.3.11 e a v2.4.7 — regra unificada de voo ativo, animação de saída do app com toque duplo, causa raiz e correção definitiva do bug de posição da lista de Viagens, e um Easter Egg novo; a seção 50 consolida o que mudou entre a v2.4.7 e a v2.4.11 — o recurso de gate nas notificações de embarque foi implementado, preparado como v2.4.10 (nunca publicada) e depois revertido integralmente por limitação de dados da fonte externa; os novos valores de exemplo no formulário de voo foram preservados; a seção 51 consolida o que mudou entre a v2.4.11 e a v2.4.14 — origem STANDARD/USER das Salas VIP com filtro "Minhas Salas", aviso de voo fora do período da viagem ao tentar vincular, e remoção do card automático "Complete sua viagem" da Home; a seção 52 consolida o que mudou entre a v2.4.14 e a v2.4.15 — correção do bug de origem de sala custom na restauração de backup, filtros de Salas VIP reorganizados em duas linhas com Todos/Nacionais/Internacionais/Minhas Salas mutuamente exclusivos, e formatação de data localizada nos cards de "Vincular voo existente"; e **a seção 53 consolida o que mudou entre a v2.4.15 e a v2.5.0** — nova base de cidades local (IBGE + GeoNames) com o componente `CitySelector`, substituindo os campos de texto livre de cidade/país em Viagens e Hospedagem, com migração automática de dados antigos. As versões 2.4.8/2.4.9 (versionCode 40/41) e 2.4.12/2.4.13 (versionCode 44/45) não têm seção própria: cada uma foi entregue com instrução explícita de não atualizar esta documentação naquele momento, e não há registro suficiente para reconstruir o conteúdo aqui.

---

## 1. Visão Geral do Projeto

**Nome do app:** Trip Control (renomeado de "Lounge Flight Control" na v2.0.0 — ver seção 27; diretório local do repositório continua se chamando `Lounge Control`, sem efeito no app)
**Package:** `com.dantweet.loungeflightcontrol` (renomeado de `com.salasvip` — ver seção 23; **não alterado** na renomeação para Trip Control)
**Application ID:** `com.dantweet.loungeflightcontrol`
**Versão:** 3.1.3 — `versionCode = 96` (ver seção 54 para a auditoria de segurança de 2026-08-31, seção 55 para o módulo Viajantes v3.1.0, seção 56 para o módulo Despesas e Acertos v3.1.0/v3.1.1, seção 57 para os ajustes de filtros de Salas VIP/Home v2.10.9–v2.10.10, seção 58 para a mensagem de último dia da viagem e a animação ao favoritar Sala VIP (v3.1.2), e seção 59 para o botão Salvar em Idioma e Região (v3.1.3); veja seção 22+ para mudanças pós-release v1.1.2, seção 23 para status de publicação na Play Store, seção 24 para arquitetura do backend/cloud, seção 26 para o módulo Minhas Viagens, seção 27 para a renomeação, seção 34 para o fix de indicador de progresso da v2.1.0, seção 36 para as melhorias de v2.1.1/v2.1.2, seção 37 para as melhorias/correções de v2.1.3, seção 38 para o Perfil do Viajante (v2.2.0), seção 40 para tudo que mudou entre a v2.2.2 e a v2.3.1, seção 41 para tudo que mudou entre a v2.3.1 e a v2.3.4, seção 42 para tudo que mudou entre a v2.3.4 e a v2.3.5, seção 43 para tudo que mudou entre a v2.3.5 e a v2.3.6, seção 44 para tudo que mudou entre a v2.3.6 e a v2.3.7, seção 45 para tudo que mudou entre a v2.3.7 e a v2.3.8, seção 46 para tudo que mudou entre a v2.3.8 e a v2.3.9, seção 47 para tudo que mudou entre a v2.3.9 e a v2.3.10, seção 48 para tudo que mudou entre a v2.3.10 e a v2.3.11, seção 49 para tudo que mudou entre a v2.3.11 e a v2.4.7 — regra unificada de voo ativo, animação de saída do app, correção definitiva do bug de posição da lista de Viagens e novo Easter Egg — seção 50 para tudo que mudou entre a v2.4.7 e a v2.4.11 — implementação e reversão do gate nas notificações de embarque, e novos valores de exemplo no formulário de voo — seção 51 para tudo que mudou entre a v2.4.11 e a v2.4.14 — origem de Salas VIP, aviso de voo fora do período, remoção do card "Complete sua viagem" — seção 52 para tudo que mudou entre a v2.4.14 e a v2.4.15 — fix de origem de sala custom no restore, filtros de Salas VIP em duas linhas, data localizada em "Vincular voo existente" — e **seção 53 para tudo que mudou entre a v2.4.15 e a v2.5.0** — base de cidades local (IBGE + GeoNames) e o componente `CitySelector`)

O app deixou de ser exclusivamente voltado a voos e salas VIP: agora gerencia a viagem inteira. Permite ao usuário:
- Cadastrar e visualizar salas VIP com os programas de acesso aceitos
- Gerenciar cartões de crédito e seus benefícios de sala VIP
- Registrar histórico de utilizações
- Acompanhar voos (busca via backend Cloud Run) com notificações automáticas de check-in e embarque, usando autocomplete de aeroportos contra uma base de 6.086 aeroportos (v2.3.0, ver seção 16 e seção 40)
- **Organizar viagens completas** no módulo "Viagens" (v2.0.0, chamado "Minhas Viagens" até uma renomeação): voos vinculados, outros transportes (ônibus/trem/embarcação/outro), **meios próprios** (carro/moto/bicicleta/outro — v2.2.x, seção 40), hospedagens e aluguéis de carro, tudo em uma timeline cronológica única (ver seção 26), com suporte a múltiplos destinos por viagem (v2.1.3, ver seção 37)
- **Consultar o Perfil do Viajante** (v2.2.0, ver seção 38): estatísticas históricas somente-leitura calculadas a partir dos dados já cadastrados, sem nenhuma tabela ou coleta de dado novo
- Fazer backup/restore seletivo de todos os dados em JSON, localmente ou na nuvem (Google Drive, histórico de 7 backups desde v2.2.2, agendamento automático diário desde v2.2.3 — ver seção 10 e seção 40)
- Escolher o tema do app (Claro/Escuro/Seguir o sistema — v2.2.2, ver seção 40)
- Receber aviso de nova versão disponível via Google Play In-App Update

---

## 2. Stack Técnica

| Camada | Tecnologia | Versão |
|--------|-----------|--------|
| Linguagem | Kotlin | Android |
| UI | Jetpack Compose + Material Design 3 | Compose BOM 2024.10.01 |
| Injeção de dependência | Hilt | 2.52 |
| Banco de dados | Room | 2.6.1 |
| Preferências | DataStore Preferences | 1.1.1 |
| Serialização JSON | kotlinx-serialization-json | 1.7.3 |
| Navegação | Navigation Compose | 2.8.4 |
| Coroutines | kotlinx-coroutines-android | 1.8.1 |
| Animações | lottie-compose | 6.5.2 |
| API HTTP | HttpURLConnection nativo | — |
| Android Gradle Plugin (AGP) | com.android.application | 8.10.0 (v1.5.1+) |
| Gradle Wrapper | Gradle | 8.11.1 (v1.5.1+) |
| compileSdk / targetSdk | 36 — Android 16 (v1.5.1+) | — |
| minSdk | 26 (Android 8.0) | — |
| Java compatibility | VERSION_17 | — |

**Build config:**
- KSP para processamento de anotações (Room + Hilt)
- `buildConfig = true` para expor `DEFAULT_RAPID_API_KEY` (campo preservado por compatibilidade; chave real não é mais lida aqui desde v1.5 — ver seção 8)
- `isMinifyEnabled = true` no release (`isMinifyEnabled = false` no debug)

---

## 3. Estrutura de Pastas

```
app/src/main/java/com/dantweet/loungeflightcontrol/
├── LoungeFlightControlApp.kt         # Application class (Hilt) — inicia AutoBackupScheduler
├── MainActivity.kt                   # Single Activity — hospeda AppNavGraph + InAppUpdatePrompt (overlay)
├── di/
│   └── AppModule.kt                  # Hilt module: DB, DAOs, repos, migrations
├── data/
│   ├── local/
│   │   ├── db/
│   │   │   ├── AppDatabase.kt        # RoomDatabase v25, exportSchema = true
│   │   │   ├── AppMigrations.kt      # MIGRATION_1_2 … MIGRATION_24_25
│   │   │   ├── DatabaseSeeder.kt     # Seed versionado — airlines, programs, lounges (JSON)
│   │   │   ├── SeedData.kt           # Dados iniciais: programas (5), companhias; CURRENT_LOUNGE_SEED_VERSION
│   │   │   ├── LoungeSeedLoader.kt   # Carrega lounges_seed.json, lounge_programs_seed.json, lounge_amenities_seed.json
│   │   │   └── LoungeSeedModels.kt   # DTOs: LoungeSeedDto, LoungeProgramSeedDto, LoungeAmenitySeedDto
│   │   ├── dao/                      # CardDao, ProgramDao, BeneficioDao, SalaVipDao,
│   │   │                             # UtilizacaoDao, AirlineDao, FlightDao,
│   │   │                             # TravelDao, TravelOtherTransportDao,
│   │   │                             # TravelLodgingDao, TravelCarRentalDao (v2.0.0),
│   │   │                             # AutocompleteDao (v2.1.1, ver seção 36),
│   │   │                             # TravelDestinationDao (v2.1.3, ver seção 37)
│   │   ├── entity/                   # CardEntity, ProgramEntity, BeneficioEntity,
│   │   │                             # SalaVipEntity, SalaVipProgramaCrossRef,
│   │   │                             # AmenityEntity, UtilizacaoEntity,
│   │   │                             # AirlineEntity, FlightEntity,
│   │   │                             # TravelEntity, TravelFlightCrossRef,
│   │   │                             # TravelOtherTransportEntity, TravelLodgingEntity,
│   │   │                             # TravelCarRentalEntity (v2.0.0 — ver seção 26),
│   │   │                             # AutocompleteEntryEntity (v2.1.1),
│   │   │                             # TravelDestinationEntity (v2.1.3, ver seção 37)
│   │   └── relation/                 # SalaComProgramas, CartaoComBeneficios
│   ├── preferences/
│   │   ├── UserPreferences.kt        # DataStore "settings"
│   │   └── AppLocaleManager.kt       # Gerenciamento de idioma i18n (v1.1.0+)
│   ├── flight/
│   │   ├── FlightApiPreferences.kt   # DataStore "flight_settings"
│   │   ├── FlightLookupProvider.kt   # Interface + FlightLookupResult + FlightProvider enum
│   │   ├── AeroDataBoxProvider.kt    # Legado — não referenciado desde v1.5 (ver seção 24)
│   │   └── CloudRunFlightProvider.kt # v1.5+ — implementação ativa via backend Cloud Run
│   ├── cloud/                        # v1.2+ — backup na nuvem (ver seção 23)
│   │   ├── GoogleAuthManager.kt      # Credential Manager + AuthorizationClient (Drive)
│   │   ├── DriveBackupService.kt     # Drive REST v3 — histórico de 7 backups (v2.2.2+, era 3 até então)
│   │   ├── CloudBackupManager.kt     # Orquestração backup/restore + guard hasUserData (v1.5+)
│   │   ├── AutoBackupScheduler.kt    # Backup automático via invalidationTrackerFlow
│   │   └── CloudBackupPreferences.kt # DataStore "cloud_backup"
│   ├── update/                       # v1.5+ — Google Play In-App Update
│   │   └── InAppUpdateChecker.kt     # Wrapper do Play Core AppUpdateManager (Flexible flow)
│   ├── repository/                   # CardRepository, ProgramRepository, BeneficioRepository,
│   │                                 # SalaVipRepository, UtilizacaoRepository,
│   │                                 # AirlineRepository, FlightRepository,
│   │                                 # TravelRepository, TravelOtherTransportRepository,
│   │                                 # TravelLodgingRepository, TravelCarRentalRepository (v2.0.0),
│   │                                 # AutocompleteRepository (v2.1.1),
│   │                                 # TravelDestinationRepository (v2.1.3, ver seção 37)
│   └── backup/
│       ├── BackupModels.kt           # BackupSection enum, BackupData v5
│       └── BackupManager.kt          # exportToJson / importFromJson / hasUserData (v1.5+)
├── domain/
│   ├── model/
│   │   ├── AccentOption.kt           # Enum de cores de destaque
│   │   ├── CardSaldo.kt
│   │   ├── AccessOption.kt
│   │   ├── TravelTimelineItem.kt     # v2.0.0 — sealed class + buildTravelTimeline() (ver seção 26)
│   │   ├── TravelCategory.kt         # melhoria pós-v2.0.0 — enum + String.toTravelCategories() (ver seção 29.1);
│   │   │                             # FAMILY adicionado em v2.1.3 (ver seção 37)
│   │   ├── AutocompleteCategory.kt   # v2.1.1 — enum de categorias de sugestão (CITY, LODGING_NAME, ...)
│   │   └── TravelerProfile.kt        # v2.2.0 — ProfileStatLine/StatArg/TravelerProfileUiState (ver seção 38)
│   ├── usecase/
│   │   ├── SaldoCalculator.kt
│   │   └── AccessChecker.kt
│   └── util/
│       ├── AirportUtils.kt           # searchAirports(), mapa IATA ↔ cidade (v1.1.1+) — sem dado de país
│       ├── FlightDisplay.kt          # melhoria pós-v2.0.0 — String.toTitleCasePt() (ver seção 31.1)
│       ├── TextNormalization.kt      # v2.1.1 — String.normalizeForSearch() (case/acento-insensível)
│       └── TravelerProfileCalculator.kt # v2.2.0 — buildTravelerProfile(), função pura (ver seção 38)
├── notifications/
│   ├── FlightNotificationManager.kt  # Agendar/cancelar via AlarmManager
│   ├── FlightAlarmReceiver.kt        # BroadcastReceiver → dispara notificação
│   └── BootReceiver.kt               # Reescalona alarmes após boot/atualização
└── ui/
    ├── RootViewModel.kt
    ├── navigation/
    │   ├── Screen.kt                 # Sealed class com todas as rotas
    │   ├── AppNavGraph.kt            # NavHost + deep link handler
    │   └── BottomNavBar.kt           # Fix de layout do indicador em v1.5 (ver seção 23)
    ├── theme/
    │   ├── Colors.kt                 # Paleta completa + cores de accent
    │   ├── Theme.kt                  # MaterialTheme dinâmico (dark/light + accent)
    │   ├── Typography.kt
    │   ├── Shapes.kt
    │   └── Dimensions.kt
    ├── components/                   # AppTextField, AppButtons, AppTopBar, LoungeCard,
    │                                 # ProgramChip, AmenityTag, StarRating, IataSearchField,
    │                                 # PlaneCrossAnimation (melhoria pós-v2.0.0, ver seção 28.4), etc.
    ├── update/                       # v1.5+ — InAppUpdateViewModel + InAppUpdatePrompt
    ├── model/
    │   └── UiModels.kt
    └── screens/
        ├── home/                     # HomeScreen + HomeViewModel
        ├── lounges/                  # LoungesScreen + LoungesViewModel
        ├── lounge_detail/            # LoungeDetailScreen + LoungeDetailViewModel
        ├── sala_edit/                # SalaEditScreen + SalaEditViewModel
        ├── cards/                    # CardsScreen + CardEditScreen + ViewModels
        ├── programs/                 # ProgramsScreen + ProgramsViewModel
        ├── registrar/                # RegistrarUtilizacaoScreen + ViewModel
        ├── history/                  # HistoryScreen + HistoryViewModel
        ├── flights/                  # FlightsScreen + FlightFormScreen (tela completa, pós-v2.1.0,
        │                              # ver seção 36) + FlightsViewModel
        ├── flight_settings/          # FlightSettingsScreen + FlightSettingsViewModel
        ├── settings/                 # SettingsScreen + SettingsViewModel (nuvem + backup)
        ├── splash/                   # SplashScreen (Lottie, v1.1.1+)
        ├── travels/                  # v2.0.0 — TravelsScreen (lista) + TravelsViewModel
        ├── travel_edit/               # v2.0.0 — TravelEditScreen (criar/editar) + ViewModel
        ├── travel_detail/             # v2.0.0 — TravelDetailScreen (timeline, indicadores,
        │                              # exclusão) + TravelDetailViewModel + TravelFormComponents.kt
        ├── travel_transport/          # v2.0.0 — TravelTransportFormSheet (novo voo / vincular
        │                              # voo existente / outro transporte) + TravelFlightLinkPicker
        ├── travel_lodging/            # v2.0.0 — TravelLodgingFormSheet
        ├── travel_car_rental/         # v2.0.0 — TravelCarRentalFormSheet
        └── traveler_profile/          # v2.2.0 — TravelerProfileScreen + TravelerProfileViewModel
                                       # (ver seção 38)
```

---

## 4. Banco de Dados

**Arquivo:** `salas_vip.db`
**Versão atual:** 32 (confirmado por inspeção direta de `AppDatabase.kt` em 2026-08-31 — ver seção 55 para as tabelas `trip_participants` (migration 30→31) e seção 56 para `expenses`/`expense_shares`/`settlements`/`expense_closures` (migration 31→32); a tabela de migrações abaixo só documenta em detalhe 1→23 — 24→32 estão listadas de forma resumida na seção 55/56, sem reescrever a tabela toda) (histórico v2.0.0 — ver seção 26; migrações 15→16 até 22→23 são todas melhorias pós-lançamento da mesma v2.0.0 — nenhuma delas exigiu bump de `versionName`/`versionCode` além do que já está registrado na tabela de migrações abaixo; ver seção 34 para o fix v2.1.0, seção 36 para as melhorias v2.1.1/v2.1.2 e seção 37 para as melhorias v2.1.3)
**Classe:** `AppDatabase` (`exportSchema = true` — schemas versionados em `app/schemas/`, desde v13)

### Entidades

| Entidade | Tabela | PK | Notas |
|----------|--------|----|-------|
| `CardEntity` | `cards` | `id: String` | |
| `ProgramEntity` | `programs` | `id: String` | |
| `BeneficioEntity` | `beneficios` | `id: String` | FK → cards + programs |
| `SalaVipEntity` | `sala_vip` | `id: String` | |
| `SalaVipProgramaCrossRef` | `sala_programa` | `(salaVipId, programaId)` | Many-to-many |
| `AmenityEntity` | `amenities` | auto | FK → sala_vip |
| `UtilizacaoEntity` | `utilizacoes` | `id: String` | FK → sala_vip |
| `AirlineEntity` | `airlines` | `iata: String` | |
| `FlightEntity` | `flights` | `id: UUID` | v18 — inclui `hiddenFromActive`, ver seção 30.2; v20 — inclui `arrivalTimeLocal`, ver seção 36 |
| `TravelEntity` | `travels` | `id: String` | v2.0.0 — ver seção 26; `categories` (v17, ver seção 29.1) |
| `TravelFlightCrossRef` | `travel_flight` | `(travelId, flightId)` | v2.0.0 — many-to-many, FK CASCADE em ambos os lados |
| `TravelOtherTransportEntity` | `travel_other_transport` | `id: String` | v2.0.0 — FK → travels CASCADE; v21 — inclui `arrivalTime`, ver seção 36 |
| `TravelLodgingEntity` | `travel_lodging` | `id: String` | v2.0.0 — FK → travels CASCADE; v23 — inclui `city`/`stateCountry`, ver seção 37 |
| `TravelCarRentalEntity` | `travel_car_rental` | `id: String` | v2.0.0 — FK → travels CASCADE |
| `TravelDestinationEntity` | `travel_destination` | `id: String` | v22 — FK → travels CASCADE; destinos adicionais de uma viagem além do destino principal (que continua em `TravelEntity`), ver seção 37 |
| `AutocompleteEntryEntity` | `autocomplete_entries` | `(category, normalizedValue)` | v19 — histórico de sugestões compartilhado (cidade, hospedagem, locadora, empresa de transporte), ver seção 36 |

### FlightEntity — campos completos

```kotlin
id: String                  // UUID gerado no save
airlineIata: String         // ex: "LA"
flightNumber: String        // ex: "LA3285" (IATA + sufixo)
date: String                // "YYYY-MM-DD"
originIata: String          // ex: "BSB"
destinationIata: String     // ex: "GRU"
departureTimeLocal: String  // "HH:mm"
isInternational: Boolean
flightType: String          // "IDA" | "VOLTA" | "CONEXAO"
locator: String?            // código de reserva, máx 8 chars, nullable
createdAt: Long             // epoch millis
departureUtcOffsetMinutes: Int? // v14 — offset UTC do aeroporto de origem, retornado pelo Cloud Run
hiddenFromActive: Boolean = false // v18 — remove da lista "Voos Ativos" sem apagar o registro, ver seção 30.2
arrivalTimeLocal: String? = null // v20 — "HH:mm", preenchido pela API quando disponível ou manualmente; null para voos antigos, ver seção 36
```

### AirlineEntity — campos completos

```kotlin
iata: String                      // PK
name: String
checkinNacionalHours: Int
checkinInternacionalHours: Int
isCustom: Boolean (default 0)
sortOrder: Int (default 999)
checkinUrl: String?
```

### Histórico de Migrações

| Migração | O que faz |
|----------|-----------|
| 1 → 2 | Cria tabelas `airlines` e `flights` |
| 2 → 3 | `ALTER TABLE flights ADD COLUMN locator TEXT` |
| 3 → 4 | `ALTER TABLE airlines ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 999` |
| 4 → 5 | `ALTER TABLE airlines ADD COLUMN checkinUrl TEXT` |
| 5 → 6 | INSERT OR IGNORE das 7 companhias padrão; fix URLs NULL; fix sortOrders com valor 999 |
| 6 → 7 | Fix URLs NULL ou vazias para as 7 companhias padrão (belt-and-suspenders) |
| 7 → 8 | INSERT OR IGNORE Dragon Pass em `programs`; crossRef sala_vip_club_bsb × dragon_pass |
| 8 → 9 | `ALTER TABLE beneficios ADD COLUMN quantidadeAcessosVisitantes INTEGER DEFAULT NULL` |
| 9 → 10 | Remove as 9 salas hardcoded do seed antigo (salas, amenidades, crossRefs, utilizações referenciadas) para que o seed JSON possa re-inserir via INSERT OR IGNORE |
| 10 → 11 | `ALTER TABLE salas_vip ADD COLUMN localizacaoFisica TEXT NOT NULL DEFAULT ''` |
| 11 → 12 | Remove duplicatas em `amenities` e cria índice único `(salaVipId, tipo)` para habilitar INSERT OR IGNORE incremental |
| 12 → 13 | Recria `utilizacoes`: `salaVipId` passa a nullable com FK `ON DELETE SET_NULL` (era `NO_ACTION`) — deletar uma sala não apaga mais o histórico de visitas, apenas orfaniza (exibido como "Sala removida") |
| 13 → 14 | `ALTER TABLE flights ADD COLUMN departureUtcOffsetMinutes INTEGER DEFAULT NULL` — usado para agendar alertas no timezone do aeroporto de origem em vez do timezone do dispositivo |
| 14 → 15 | Cria as 5 tabelas do módulo Minhas Viagens: `travels`, `travel_flight` (join table, FK CASCADE para `travels` e `flights`), `travel_other_transport`, `travel_lodging`, `travel_car_rental` (FK CASCADE para `travels` nas três últimas) — ver seção 26 |
| 15 → 16 | `ALTER TABLE travel_lodging ADD COLUMN checkInTime TEXT NOT NULL DEFAULT '12:00'`, idem `checkOutTime`, e `ADD COLUMN observations TEXT DEFAULT NULL` — melhoria pós-lançamento da v2.0.0 (mesmo `versionName`/`versionCode`), permite ordenação cronológica real da timeline por horário de check-in/check-out |
| 16 → 17 | `ALTER TABLE travels ADD COLUMN categories TEXT NOT NULL DEFAULT ''` — melhoria pós-lançamento da v2.0.0 (mesmo `versionName`/`versionCode`), campo de categorias/tags da viagem, ver seção 29.1 |
| 17 → 18 | `ALTER TABLE flights ADD COLUMN hiddenFromActive INTEGER NOT NULL DEFAULT 0` — melhoria pós-lançamento da v2.0.0 (mesmo `versionName`/`versionCode` até então), permite excluir um voo da lista "Voos Ativos" sem removê-lo da viagem vinculada, ver seção 30.2 |
| 18 → 19 | Cria a tabela `autocomplete_entries` (PK composta `category, normalizedValue`) — histórico de sugestões compartilhado entre os campos de cidade, hospedagem, locadora e empresa de transporte, ver seção 36 |
| 19 → 20 | `ALTER TABLE flights ADD COLUMN arrivalTimeLocal TEXT DEFAULT NULL` — horário de chegada do voo, ver seção 36 |
| 20 → 21 | `ALTER TABLE travel_other_transport ADD COLUMN arrivalTime TEXT DEFAULT NULL` — horário de chegada de Outros Transportes, mesmo padrão do voo, ver seção 36 |
| 21 → 22 | Cria a tabela `travel_destination` (FK → `travels` CASCADE) — destinos adicionais de uma viagem, aditivos ao destino principal em `TravelEntity`, ver seção 37 |
| 22 → 23 | `ALTER TABLE travel_lodging ADD COLUMN city TEXT DEFAULT NULL`, idem `stateCountry` — cidade/estado da hospedagem, pré-preenchidos do destino principal da viagem, ver seção 37 |
| 41 → 42 | Recria `utilizacoes`: `beneficioId` passa a nullable com FK `ON DELETE SET_NULL` (era `CASCADE`) e entram `cardNome`, `cardBanco`, `cardLast4`, `programaNome` (preenchidos a partir de `cards`/`programs`) — excluir um cartão remove os benefícios e preserva o histórico (v3.3.70) |

### TravelDestinationEntity — campos completos (v22)

```kotlin
id: String            // UUID gerado no save
travelId: String      // FK → travels, CASCADE
city: String
stateCountry: String? = null
order: Int = 0        // ordem de inserção, não relacionado a datas
```

---

## 5. DataStores / Preferências

### `UserPreferences` — DataStore `"settings"`

| Chave | Tipo | Default | Descrição |
|-------|------|---------|-----------|
| `theme_dark` | Boolean | `true` | Tema escuro |
| `accent_color` | String | `"#4A94D0"` | Cor de destaque (hex) |
| `nome_usuario` | String | `""` | Nome do usuário |
| `onboarded` | Boolean | `false` | Onboarding concluído |
| `app_language` | String | `"system"` | Idioma: `"system"` / `"pt-BR"` / `"en-US"` (v1.1.0+) |
| `salas_seed_version` | Int | `0` | Versão do seed de salas aplicado; `0` = nenhum seed; `1` = JSON v1 aplicado (post-v1.1.2) |

> **Nota (v1.1.2+):** A chave `theme_dark` continua existindo e é exportada no backup, mas não é mais lida em `MainActivity` — o tema escuro está fixo via `SalasVipTheme(darkTheme = true, ...)`.

> **Nota (post-v1.1.2):** `salas_seed_version` controla o sistema de seed versionado. O `DatabaseSeeder` só executa `seedLoungesIfNeeded()` quando o valor local é menor que `SeedData.CURRENT_LOUNGE_SEED_VERSION`. Também é definido como efeito colateral ao importar a seção SALAS de um backup, evitando re-seed não intencional.

### `FlightApiPreferences` — DataStore `"flight_settings"`

| Chave | Tipo | Default | Descrição |
|-------|------|---------|-----------|
| `provider` | String | `"AERODATABOX"` | Provider ativo (`FlightProvider.name`) |
| `custom_api_key` | String | `""` | Chave RapidAPI personalizada do usuário |

> **Nota (v1.2):** a chave `auto_lookup_enabled` foi removida — o lookup é manual-only. Instalações antigas podem ter a chave residual no DataStore; ela é simplesmente ignorada.

> **Nota (pós-v2.1.0, ver seção 36):** ambas as chaves continuam existindo no DataStore e sendo lidas por `FlightApiPreferences.resolveProvider()` internamente, mas não há mais nenhuma tela que permita ao usuário alterá-las — a seção de provider/chave de API foi removida de `FlightSettingsScreen.kt`.

---

## 6. Navegação

**Padrão:** Navigation Compose com `NavHost` e `Scaffold` contendo `BottomNavBar`.

### Rotas

| Screen | Rota | Bottom Nav | Transição |
|--------|------|-----------|-----------|
| `Home` | `"home"` | Sim | Nenhuma |
| `Lounges` | `"lounges"` | Sim | Nenhuma |
| `Cards` | `"cards"` | Sim | Nenhuma |
| `Settings` | `"settings"` | Sim | Nenhuma |
| `Flights` | `"flights"` | Sim | Nenhuma; deep link `salasvip://flights` |
| `Travels` | `"travels"` | Sim | Nenhuma — v2.0.0, lista de viagens |
| `History` | `"history"` | Não | Nenhuma |
| `LoungeDetail` | `"loungeDetail/{loungeId}"` | Não | Slide horizontal + fade 250ms |
| `CardEdit` | `"cardEdit?cardId={cardId}"` | Não | Slide horizontal + fade 250ms |
| `Registrar` | `"registrar?salaId={salaId}"` | Não | Slide horizontal + fade 250ms |
| `SalaEdit` | `"salaEdit?salaId={salaId}"` | Não | Slide horizontal + fade 250ms |
| `Programs` | `"programs"` | Não | Slide horizontal + fade 250ms |
| `FlightSettings` | `"flightSettings"` | Não | Slide horizontal + fade 250ms |
| `TravelDetail` | `"travelDetail/{travelId}"` | Não | Slide horizontal + fade 250ms — v2.0.0 |
| `TravelEdit` | `"travelEdit?travelId={travelId}"` | Não | Slide horizontal + fade 250ms — v2.0.0, id nulável (criar/editar) |

### Deep Link com app aberto

`AppNavGraph` usa `DisposableEffect` com `activity.addOnNewIntentListener(Consumer<Intent>)` para reencaminhar `onNewIntent` ao `navController.handleDeepLink(intent)`. Isso garante que ao tocar em uma notificação de voo com o app já aberto, a navegação funciona corretamente. O `navDeepLink { uriPattern = ... }` sozinho só resolve quando o app está fechado.

---

## 7. Módulo de Voos

### FlightFormState — campos do formulário

| Campo | Tipo | Notas |
|-------|------|-------|
| `selectedAirlineIata` | String | Obrigatório para salvar |
| `date` | String `"YYYY-MM-DD"` | Obrigatório; **datas passadas são permitidas desde v2.0.0** (necessário para cadastrar voos já ocorridos numa viagem/histórico) |
| `locator` | String | Opcional; `.uppercase().take(8)` |
| `flightNumberSuffix` | String | Sufixo sem IATA; ex: `"3285"` |
| `originIata` | String | Obrigatório; `.uppercase().take(4)` |
| `destinationIata` | String | Obrigatório; `.uppercase().take(4)` |
| `departureTime` | String `"HH:mm"` | Regex `\d{2}:\d{2}` |
| `isInternational` | Boolean | Auto-detectado pelo lookup; editável pelo usuário |
| `flightType` | `FlightType` | IDA / VOLTA / CONEXÃO |

### Propriedades calculadas

- `fullFlightNumber`: `selectedAirlineIata + flightNumberSuffix` — retorna `""` quando o sufixo está em branco (não expõe apenas o IATA)
- `canLookup`: airline + date + suffix preenchidos
- `canSave`: airline + date + origin + destination + time válidos + não salvando — **sufixo do número de voo não é mais obrigatório** (v1.1.1+)
- `hasUnsavedChanges`: qualquer campo preenchido em modo **criação** (`editingFlightId == null`); em modo de edição retorna sempre `false` (ver ISSUE-001 em KNOWN_ISSUES.md)

### FlightType enum

```kotlin
enum class FlightType(val label: String) { IDA("IDA"), VOLTA("VOLTA"), CONEXAO("CONEXÃO") }
```

Armazenado no banco como `.name` (ex: `"IDA"`). Nota: "CONEXÃO" vira `"CONEXAO"` no banco.

### Lookup de voo (API) — manual-only (v1.2+)

- **Manual:** botão "Buscar voo" inline ao lado do campo de número — aparece apenas quando `canLookup && lookupState is Idle`. Não existe disparo automático (o auto-lookup foi removido na v1.2 por nunca ter funcionado — a infra era código morto).
- **LookupState:** `Idle | Loading | Found | NotFound | ApiError(message)`
- Resultado preenche automaticamente: `originIata`, `destinationIata`, `departureTime`, `isInternational`
- Internacionalidade: `originCountryCode != destinationCountryCode`

### Fluxo de save

1. Valida `canSave`
2. Cancela alarmes anteriores (`notificationManager.cancelAlertsForFlight(id)`)
3. Salva `FlightEntity` no banco
4. Busca `AirlineEntity` correspondente
5. Agenda novos alarmes (`notificationManager.scheduleAlertsForFlight(entity, airline)`)

### Fluxo de delete

1. Cancela alarmes (`notificationManager.cancelAlertsForFlight(flightId)`)
2. Remove do banco

### "Meus Voos" = visão operacional apenas (v2.0.0)

`FlightsViewModel.uiState.flights` filtra `flights.filter { it.date >= today }` — a aba **Meus Voos** mostra só voos futuros, mas isso é **puramente um filtro de exibição**, não uma exclusão.

> **Mudança de comportamento na v2.0.0:** antes, o `init` do `FlightsViewModel` chamava `flightRepository.deleteExpired(LocalDate.now().toString())`, **apagando do banco** todo voo com data passada sempre que a tela era aberta. Essa chamada foi **removida** — com o módulo Minhas Viagens, um voo passado pode continuar vinculado ao histórico de uma viagem, então apagá-lo do banco destruiria a timeline daquela viagem. O método `FlightDao.deleteExpired()`/`FlightRepository.deleteExpired()` continua existindo no código mas não é mais chamado em lugar nenhum.
>
> Resultado: **Meus Voos = visão operacional** (só o que ainda vai acontecer) · **Minhas Viagens = histórico completo** (voos passados continuam aparecendo na timeline da viagem à qual estão vinculados, e o registro nunca é excluído automaticamente).

### Exit dialog

Ao tentar fechar o bottom sheet com campos preenchidos em modo criação, exibe `AlertDialog` "Deseja sair sem salvar?" com opções "Sair" e "Cancelar".

### Busca por cidade — IataSearchField

Campos de origem e destino usam o composable privado `IataSearchField` (em `FlightFormScreen.kt` — tela completa desde pós-v2.1.0, ver seção 36; antes vivia em `FlightFormSheet.kt`, um `ModalBottomSheet`), que exibe dropdown de sugestões ao digitar ≥2 caracteres. Delega para `AirportUtils.searchAirports(query)` em `domain/util/AirportUtils.kt`. Accent-insensitive e case-insensitive. Ao selecionar uma sugestão, o campo é preenchido com o código IATA correspondente.

---

## 8. API Externa — Busca de Voos (Cloud Run, v1.5+)

**Provider ativo:** `CloudRunFlightProvider` (`data/flight/CloudRunFlightProvider.kt`)

> **Mudança de arquitetura (v1.5):** o app não chama mais a RapidAPI/AeroDataBox diretamente. A chamada passou para um backend Cloud Run, que mantém a chave RapidAPI protegida no servidor. Ver seção 24 para o diagrama completo e detalhes do backend.

**Endpoint:**
```
GET https://lounge-flight-control-api-655957581949.southamerica-east1.run.app/flight
    ?airlineCode={iata}&flightNumber={sufixo}&date={yyyy-MM-dd}
```

**Headers:** nenhum header de autenticação no cliente — o Cloud Run resolve a chave RapidAPI internamente (Secret Manager).

**Timeouts:** `connectTimeout = 10_000ms`, `readTimeout = 10_000ms`

**Resposta:** JSON já no formato final consumido pelo app — sem necessidade de navegar árvore aninhada:
```json
{
  "originIata": "BSB",
  "destinationIata": "GYN",
  "departureTimeLocal": "15:55",
  "originCountryCode": "BR",
  "destinationCountryCode": "BR",
  "departureUtcOffsetMinutes": -180
}
```
`departureUtcOffsetMinutes` é usado por `FlightNotificationManager` para agendar os 4 alertas no timezone do aeroporto de origem (não o do dispositivo) — crítico para voos internacionais.

**Provider legado:** `AeroDataBoxProvider.kt` (chamada direta à RapidAPI) permanece no repositório mas não é mais referenciado por `FlightApiPreferences.resolveProvider()`.

**FlightProvider enum** (nomes mantidos por compatibilidade com preferências já persistidas):
```kotlin
enum class FlightProvider(val displayName: String) {
    AERODATABOX("AeroDataBox"),  // resolve para CloudRunFlightProvider() desde v1.5
    NONE("Manual (sem API)")
}
```

> **⚠️ CORREÇÃO (auditoria de segurança, 2026-08-31) — a afirmação abaixo estava desatualizada/incorreta e foi mantida riscada por transparência histórica; ver `KNOWN_ISSUES.md` seção 5 (SEC-001, SEC-002) para o estado real verificado.**
>
> ~~**Segurança:** desde v1.5, **nenhuma chave RapidAPI existe no source, no `local.properties`, no `BuildConfig` ou no APK/AAB do app.** O bloco de leitura de `RAPID_API_KEY` foi removido de `app/build.gradle.kts`.~~
>
> **Estado real, confirmado por inspeção direta do código e do binário compilado em 2026-08-31:** `app/build.gradle.kts` **continua** lendo `RAPID_API_KEY` de `local.properties`/`gradleProperty` e gravando-a em `BuildConfig.DEFAULT_RAPID_API_KEY`; `local.properties` **contém** uma chave real; e essa chave **foi confirmada presente em texto puro** dentro do `classes.dex` do `app-release.apk` já compilado, mesmo com R8/minificação ativos (R8 renomeia identificadores, não conteúdo de string). Não há mais nenhum caminho de código ativo que efetivamente *use* essa chave para chamar a RapidAPI diretamente (`AeroDataBoxProvider` nunca é instanciado — `resolveProvider()` sempre devolve `CloudRunFlightProvider()`), mas a chave em si continua presente e extraível do APK. Não removida ainda — ver plano de correção em `KNOWN_ISSUES.md` § 5.7, item 2.

---

## 9. Sistema de Notificações

### Canal

- **Channel ID:** `"flight_alerts"`
- **Nome:** "Alertas de Voo"
- **Importância:** `IMPORTANCE_HIGH`
- Criado na inicialização do app via `FlightNotificationManager.createChannel()`

### Ícone

- **`smallIcon`:** `R.drawable.ic_flight_notif` (vetor branco sobre transparente), em `FlightAlarmReceiver` — o único lugar que monta notificações. Desde a v3.3.71 o avião aponta para a **direita** (grupo com `rotation="90"`), para não lembrar o ícone de modo avião do sistema.

### 4 Alertas por voo

| # | Título | Corpo | Gatilho (antes da decolagem) |
|---|--------|-------|------------------------------|
| 1 | `"Check-in aberto • {número}"` | `"O check-in do voo {airline} {número} ({origin}→{dest}) abriu. Faça agora!"` | `checkinNacionalHours` ou `checkinInternacionalHours` da companhia |
| 2 | `"Hora de ir para o aeroporto"` | `"Seu voo {airline} {número} para {dest} decola às {HH:mm}. Está na hora de ir pro aeroporto!"` | 3h (doméstico) / 4h (internacional) |
| 3 | `"Embarque aberto • {número}"` | `"{airline} {número} ({origin}→{dest}) — embarque aberto. Dirija-se ao portão."` | 50min (doméstico) / 80min (internacional) |
| 4 | `"Embarque encerrando • {número}"` | `"Última chamada! Embarque do voo {airline} {número} para {dest} encerrando. Apresse-se!"` | 30min (doméstico) / 50min (internacional) |

### Implementação técnica

- **AlarmManager:** `setExactAndAllowWhileIdle` se `canScheduleExactAlarms()`, senão `setAndAllowWhileIdle`
- **Request codes:** `baseCode = flightId.hashCode() and 0x7FFFFFFF`; alertas: `baseCode`, `baseCode+1`, `baseCode+2`, `baseCode+3`
- Alertas com `triggerAtMillis <= System.currentTimeMillis()` são descartados silenciosamente
- **Deep link ao tocar:** abre `MainActivity` com URI `salasvip://flights` via `Intent.FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TOP or FLAG_ACTIVITY_SINGLE_TOP`

### Recuperação pós-boot

`BootReceiver` (@AndroidEntryPoint) ouve `BOOT_COMPLETED` + `MY_PACKAGE_REPLACED`:
1. Busca todos os voos com `date >= today`
2. Para cada voo: cancela alarmes existentes → reagenda (idempotente)
3. Usa `goAsync()` para executar a coroutine sem matar o processo

### Permissões no Manifest

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
<uses-permission android:name="android.permission.USE_EXACT_ALARM" />
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="28" />
```

---

## 10. Sistema de Backup / Importação / Exportação

### BackupData — versão 6 (v2.0.0)

```kotlin
@Serializable
data class BackupData(
    val version: Int = 6,
    val exportedAt: Long = 0L,
    val includedSections: List<String> = emptyList(),  // vazio = todas (compat v1–v4)
    val nomeUsuario: String = "",
    val accentColor: String = "",
    val themeDark: Boolean? = null,
    val appLanguage: String = "",
    val programs: List<ProgramEntity> = emptyList(),
    val beneficios: List<BeneficioEntity> = emptyList(),
    val cards: List<CardEntity> = emptyList(),
    val salas: List<SalaVipEntity> = emptyList(),
    val salaProgramas: List<SalaVipProgramaCrossRef> = emptyList(),
    val amenities: List<AmenityEntity> = emptyList(),
    val loungeOverrides: List<LoungeOverride> = emptyList(),  // v5: user customizations
    val utilizacoes: List<UtilizacaoEntity> = emptyList(),
    val flights: List<FlightEntity> = emptyList(),
    val flightSettings: FlightSettingsBackup? = null,
    val airlines: List<AirlineEntity> = emptyList(),
    val travels: List<TravelEntity> = emptyList(),                                // v6/v2.0.0
    val travelFlightCrossRefs: List<TravelFlightCrossRef> = emptyList(),          // v6/v2.0.0
    val travelOtherTransports: List<TravelOtherTransportEntity> = emptyList(),    // v6/v2.0.0
    val travelLodgings: List<TravelLodgingEntity> = emptyList(),                  // v6/v2.0.0
    val travelCarRentals: List<TravelCarRentalEntity> = emptyList(),              // v6/v2.0.0
    val travelDestinations: List<TravelDestinationEntity> = emptyList()           // aditivo, v2.1.3
)
```

**Nota:** `travelDestinations` foi adicionado depois do bump de `version` para 6 (v2.1.3, junto com o suporte a múltiplos destinos por viagem) — é aditivo como os demais campos e não exigiu um novo bump de `version`, pelo mesmo motivo (`ignoreUnknownKeys` + `encodeDefaults`).

Todos os 5 campos novos são aditivos com default `emptyList()` — backups antigos (v1–v5, sem essas chaves) decodificam normalmente graças a `ignoreUnknownKeys = true` + `encodeDefaults = true` no `Json` singleton (`AppModule.kt`). O bump de `version` para 6 é cosmético (o código não ramifica nesse campo, só em `includedSections`).

### LoungeOverride — novo em v5

```kotlin
@Serializable
data class LoungeOverride(
    val salaId: String,
    val localizacaoFisica: String = "",
    val localizacao: String = "",
    val regrasAcesso: String = "",
    val programaIds: List<String> = emptyList(),
    val isFavorita: Boolean = false,
    val avaliacao: Float = 0f
)
```

O campo `loungeOverrides` captura as personalizações do usuário por `salaId` (campos editáveis da sala). Na importação, após inserir `data.salas`, o sistema aplica cada `LoungeOverride` sobre a sala existente via `salaVipDao.getSalaById()` + `insertSala(existing.copy(...))`. Isso permite que customizações sobrevivam mesmo quando a sala veio do seed JSON. BackupData v1–v4 não têm `loungeOverrides` — nesses casos o campo fica vazio e a importação funciona normalmente.

### BackupSection enum

| Enum | key (JSON / filename) | Label UI |
|------|----------------------|----------|
| `SETTINGS` | `"settings"` | Configurações e Preferências (v3.3.67; antes "Configurações Gerais") |
| `SALAS` | `"lounges"` | Salas VIP |
| `CARDS` | `"cards"` | Cartões |
| `PROGRAMS` | `"programs"` | Programas de Acesso |
| `HISTORY` | `"history"` | Histórico de Utilizações |
| `FLIGHTS` | `"flights"` | Voos |
| `AIRLINES` | `"airlines"` | Companhias Aéreas |
| `TRAVELS` | `"travels"` | Viagens (v3.3.67: só viagens, destinos, hospedagens, aluguéis, transportes e vínculos) |
| `PEOPLE` | `"people"` | Pessoas — v3.3.67 (`sinceVersion` 12) |
| `EXPENSES` | `"expenses"` | Despesas e Acertos — v3.3.67 (`sinceVersion` 12) |
| `GUIDE` | `"guide"` | Guia de Viagem — v3.3.67 (`sinceVersion` 12) |

> **Atenção:** A seção `SALAS` usa `key = "lounges"`. No nome do arquivo exportado aparece como `-LOUNGES`.

### Nomeação dos arquivos exportados (v2.0.0 — renomeado de `lfc-bkp-*`)

| Seleção | Nome do arquivo |
|---------|----------------|
| Todas as seções | `tripcontrol-backup-YYYY-MM-DD-ALL.json` |
| Exatamente uma seção | `tripcontrol-backup-YYYY-MM-DD-{KEY}.json` ex: `-SETTINGS`, `-LOUNGES` |
| Seleção parcial (>1, <todas) | `tripcontrol-backup-YYYY-MM-DD-PARTIAL.json` |

Esse é o nome **sugerido** pelo seletor de arquivos (SAF) ao exportar — a importação lê o conteúdo JSON, não o nome do arquivo, então arquivos exportados antes da v2.0.0 (`lfc-bkp-*.json`) continuam podendo ser importados normalmente, com qualquer nome.

### Lógica de importação seletiva

Uma seção é "ativa" para importação apenas se:
- Está na seleção do usuário **E**
- Está presente no arquivo (por `includedSections`, ou por ter dados em v1–v3)

Backups v1–v3 têm `includedSections` vazio → tratados como "todas as seções presentes".

### Comportamento especial: Airlines (proteção P0)

Se AIRLINES está ativa mas `data.airlines.isEmpty()` → insere `SeedData.airlines` ao invés de deixar o banco sem companhias aéreas.

### Dependências FK na importação (endurecido em v2.2.2 — ver `KNOWN_ISSUES.md` histórico de correções de integridade)

- `beneficios` são exportados quando **CARDS ou PROGRAMS** está selecionado (um benefício é um par cartão↔programa, pertence conceitualmente aos dois).
- Na importação, **o restore de benefícios é simétrico**: são limpos e reinseridos juntos sempre que **qualquer um** dos dois (CARDS ou PROGRAMS) está ativo — não só quando PROGRAMS está ativo, como em versões anteriores da lógica. Benefícios cujo `cardId`/`programId` não existe mais após o restore são descartados defensivamente (logado).
- **Proteções adicionais de integridade referencial** (todas em `BackupManager.importFromJson`):
  - `utilizacoes` são "snapshotadas" antes de um `clear()` indireto (quando HISTORY não está selecionada mas SALAS ou benefícios estão) e reinseridas com `salaVipId` nulado se a sala não existir mais, e descartadas se o `beneficioId` não existir mais.
  - `travel_flight` (cross-ref viagem↔voo) é snapshotado antes de um `clear()` de FLIGHTS sem TRAVELS selecionada (o clear de voos cascateia e apagaria vínculos de viagens intocadas), e reinserido só para voos que ainda existem.
  - Backups com `version` maior que `CURRENT_VERSION` (6) são importados mesmo assim — apenas um aviso é logado, a importação não é bloqueada (campos desconhecidos são descartados por `ignoreUnknownKeys`).
- Ordem de limpeza: HISTORY → SALAS (amenities + crossRefs) → PROGRAMS/CARDS (beneficios) → CARDS → PROGRAMS → SALAS → FLIGHTS → AIRLINES
- Após inserir SALAS: aplica `loungeOverrides` por salaId; define `userPreferences.setSalasSeedVersion(SeedData.CURRENT_LOUNGE_SEED_VERSION)` para evitar re-seed posterior
- Todo o bloco de clear + insert roda dentro de `db.withTransaction { ... }` — atômico, com rollback automático em qualquer exceção.
- `hasUserData()`: usado para proteger o backup na nuvem contra sobrescrever um backup remoto bom com um snapshot local vazio — considera cartões, voos, histórico, nome de usuário configurado, **e também** qualquer programa/sala cujo id não faça parte do seed padrão (endurecido em v2.2.2).

### Backup na Nuvem — agendamento (v2.2.3, ver também `KNOWN_ISSUES.md` LIM-002)

O disparo automático do backup na nuvem passou por duas fases:
- **Até v2.2.2**: qualquer alteração marcava `pendingBackup = true`; o upload disparava no primeiro destes eventos: 5 minutos sem novas alterações (debounce), app enviado para segundo plano, ou ação manual.
- **A partir da v2.2.3**: os gatilhos de debounce e de segundo plano foram **removidos**. O único disparo automático é um **agendamento diário único, às 13:09** (`AutoBackupScheduler.SCHEDULED_HOUR/MINUTE`) — só executa se houver alterações pendentes e ainda não tiver rodado naquele dia (`CloudBackupPreferences.lastAutoBackupDate`). Se o app estiver fechado nesse horário, roda no próximo `start()` (próxima abertura do app). Falha não estampa `lastAutoBackupDate`, permitindo retry na próxima oportunidade sem tocar em backups remotos existentes. O backup manual ("Fazer Backup Agora") continua chamando `CloudBackupManager.backupNow()` diretamente, independente do agendamento.

**Retenção de backups na nuvem:** aumentada de 3 para **7** na v2.2.2 (`DriveBackupService.MAX_BACKUPS = 7`). Cada backup é um arquivo `tripcontrol-backup-yyyy-MM-dd-HHmm.json` (prefixo legado `lfc-backup-*` ainda reconhecido para leitura/limpeza); `pruneOldBackups` mantém os 7 mais recentes e apaga o resto após cada upload.

### Fluxo UX

**Exportar:** botão → `BackupSectionDialog` (checkboxes + select all/clear) → file picker com nome dinâmico → grava JSON

**Importar:** file picker → lê JSON → `BackupSectionDialog` → `AlertDialog` de confirmação → aplica

---

## 11. Seed Data

### Sistema de Seed de Salas (post-v1.1.2)

O seed de salas foi migrado de código hardcoded para assets JSON versionados.

**Arquivos de assets** (`app/src/main/assets/`):
- `lounges_seed.json` — lista de salas VIP (`LoungeSeedDto[]`)
- `lounge_programs_seed.json` — crossRefs sala × programa (`LoungeProgramSeedDto[]`)
- `lounge_amenities_seed.json` — amenidades por sala (`LoungeAmenitySeedDto[]`)

**Componentes:**
- `LoungeSeedLoader` — lê e deserializa os assets (falha silenciosa se arquivo ausente)
- `LoungeSeedModels` — DTOs + `LoungeSeedDto.toEntity(): SalaVipEntity`
- `SeedData.CURRENT_LOUNGE_SEED_VERSION = 1` — bump esta constante ao publicar novo JSON
- `UserPreferences.salasSeedVersion` — versão do seed aplicado no dispositivo

**Fluxo:** `DatabaseSeeder.seedLoungesIfNeeded()` → verifica `salasSeedVersion < CURRENT_LOUNGE_SEED_VERSION` → carrega JSONs → `insertSalasIfMissing` / `insertCrossRefsIfMissing` / `insertAmenitiesIfMissing` → marca `setSalasSeedVersion(1)`.

**Regra de INSERT OR IGNORE:** o seed nunca sobrescreve dados do usuário. Um usuário que editou o nome de uma sala mantenha sua versão.

### Programas de acesso (5)

| ID | Nome | Sigla | Cor |
|----|------|-------|-----|
| `bradesco_lounge` | Bradesco Lounge | BL | #CC0000 |
| `priority_pass` | Priority Pass | PP | #1B4F8A |
| `loungekey` | Lounge Key | LK | #3A3A3A |
| `dragon_pass` | Dragon Pass | DP | #1A1A2E |
| `brb_lounge` | BRB Lounge | BRB | #000000 |

### Companhias aéreas (7)

| IATA | Nome | Check-in Nac. | Check-in Intl. | sortOrder |
|------|------|--------------|----------------|-----------|
| AD | Azul Linhas Aéreas | 72h | 72h | 1 |
| G3 | Gol Linhas Aéreas | 48h | 48h | 2 |
| LA | LATAM Airlines | 48h | 48h | 3 |
| AF | Air France | 30h | 30h | 4 |
| AA | American Airlines | 24h | 24h | 5 |
| CM | Copa Airlines | 24h | 24h | 6 |
| TP | TAP Air Portugal | 36h | 36h | 7 |

### Salas VIP (seed JSON — post-v1.1.2)

As salas pré-cadastradas são definidas em `app/src/main/assets/lounges_seed.json` (e arquivos associados). O número exato de salas cresce com cada versão do seed. A Migration 9→10 removeu as 9 salas hardcoded antigas para que o JSON as re-insira.

**Catálogo de amenidades** (definido em `SalaEditViewModel.AMENITY_CATALOG`):
```
wifi, food, bar, shower, quiet, coffee, business
```
> Nota: `spa` foi removido; `coffee` foi adicionado neste ciclo.

**Filtros de lounge** (`LoungeFilter`):
- `All` — todas as salas
- `Favorites` — `isFavorita == true`
- `Program(programId)` — salas com crossRef para o programa
  - Chips na UI: Bradesco Lounge, BRB Lounge, Priority Pass, LoungeKey, DragonPass

> Anteriormente (v1.1.2): filtros por IATA (`LoungeFilter.Iata`). Removidos.

---

## 12. Identidade Visual

> **Nota (v2.0.0):** a renomeação para "Trip Control" (ver seção 27) alterou apenas o nome exibido (`app_name` e textos) — o ícone do launcher, a paleta de cores e todos os assets abaixo **não foram alterados**.

### Assets do projeto original

```
loungecontrolicons/design_handoff_lounge_control/
└── lounge_control_icon.png   # ícone master 1024×1024 RGBA
```

### Ícone do launcher

**Ícones legados** — gerados a partir do master 1024×1024:

| Densidade | Tamanho |
|-----------|---------|
| mdpi | 48×48 px |
| hdpi | 72×72 px |
| xhdpi | 96×96 px |
| xxhdpi | 144×144 px |
| xxxhdpi | 192×192 px |

Arquivo gerado: `ic_launcher.png` e `ic_launcher_round.png` em cada pasta `mipmap-*`.

**Ícone adaptativo** (`mipmap-anydpi-v26/`):
- `ic_launcher.xml` e `ic_launcher_round.xml` referenciam os 3 layers

**Layers** (todos em `mipmap-xxxhdpi/`, 432×432 px):
- `ic_launcher_foreground.png` — ícone completo gerado do master
- `ic_launcher_background.png` — fundo sólido `#0C1929` (azul escuro)
- `ic_launcher_monochrome.png` — versão grayscale do ícone

### Cores de destaque (`AccentOption`)

**Estado atual (v3.3.51, `versionCode` 155) — paleta reformulada.** Ordem exata do enum:

| Enum | Label | Hex |
|------|-------|-----|
| `FIRE` | Laranja Fogo | `#FD7A22` |
| `JASPER` | Vermelho Jaspe | `#DE0000` |
| `PETROLEUM` | Azul Petróleo | `#4A94D0` ← **padrão** |
| `GREEN` | Verde Esmeralda | `#046A38` |
| `PURPLE` | Roxo Ametista | `#820AD1` |
| `SILVER` | Cinza Prata | `#C0C0C0` |
| `GOLD` | Amarelo Ouro | `#C4974A` |
| `DIAMOND` | Azul Diamante | `#B9F2FF` |

`AccentOption.fromHex(hex)` retorna `PETROLEUM` como fallback para hexes desconhecidos.

**Esquemas descontinuados (removidos do enum e do seletor):** `SKY_BLUE` (`#009CDE`), `ORANGE_GOL` (`#FF6A13`), `CHERRY_LATAM` (`#D7195B`).

**Compatibilidade retroativa:** `UserPreferences.accentColor` (`data/preferences/UserPreferences.kt`) passou a validar o hex lido do DataStore contra `VALID_ACCENT_HEXES` (os 8 hexes vigentes); qualquer valor salvo que não pertença mais à paleta — seja por atualização do app com um dos 3 hexes removidos salvo, seja por restauração de um backup antigo com esse mesmo valor em `BackupData.accentColor` — cai automaticamente em `DEFAULT_ACCENT` (`#4A94D0`, Petróleo). A correção ocorre nesse único ponto de leitura, reaproveitado tanto pela inicialização normal (`RootViewModel`/`MainActivity`) quanto pelo fluxo de restauração de backup (`BackupManager`), sem exigir nenhuma ação do usuário e sem alterar o formato do backup.

---

## 13. Convenções do Projeto

### Regras absolutas (do dono do projeto)

1. **Nunca remover, quebrar, regredir ou refatorar funcionalidades já estáveis.** Antes de qualquer alteração: validar se a mudança é realmente necessária. Se não for, não alterar.
2. **Identidade visual:** seguir exclusivamente a paleta e componentes da pasta `design_handoff_lounge_control`.
3. **`local.properties` NUNCA deve ser commitado** — contém `RAPID_API_KEY`.

### Padrões de código

- **ViewModel:** `@HiltViewModel`; estado via `StateFlow<UiState>`; sem lógica de negócio na UI
- **Repository:** camada entre DAO e ViewModel; sem lógica de apresentação
- **Compose:** telas recebem lambdas de navegação como parâmetros; sem referência direta ao `navController`
- **Formulários:** estado completo em `data class` no ViewModel; UI é stateless
- **Comentários:** apenas quando o WHY é não-óbvio; sem docstrings longas; sem comentários que explicam o que o código faz

### Localização / Internacionalização

Todo o texto de interface está externalizado em `res/values/strings.xml` (pt-BR) e `res/values-en/strings.xml` (en-US) desde a v1.1.0. O idioma é gerenciado por `AppLocaleManager` via DataStore. Ver seção 14.

---

## 14. Internacionalização (i18n)

Implementado na v1.1.0. O app suporta dois idiomas com seleção manual do usuário.

### Idiomas suportados

| Idioma | Arquivo | Locale |
|--------|---------|--------|
| Português (Brasil) | `res/values/strings.xml` | `pt-BR` |
| English (US) | `res/values-en/strings.xml` | `en-US` |

### DataStore `app_language`

Chave no store `"settings"`: `app_language`. Valores possíveis: `"system"` (segue o dispositivo) / `"pt-BR"` / `"en-US"`.

### AppLocaleManager

Localizado em `data/preferences/AppLocaleManager.kt`. Responsável por:
- Persistir a preferência de idioma no DataStore `"settings"`
- Aplicar o idioma via `context.createConfigurationContext(config)` no `attachBaseContext` da Activity
- Compatibilidade com `ComponentActivity` (não `AppCompatActivity`)

### Textos de notificação

Os textos dos 4 alertas de voo são gerados no idioma ativo do app no momento do agendamento.

### Backup

A chave `app_language` é incluída na seção `SETTINGS` do backup (exportada junto com `nomeUsuario`, `accentColor` e `themeDark`).

---

## 15. Arquitetura da Splash Screen

Implementado na v1.1.1.

### Asset

```
app/src/main/res/raw/splash_plane_animation.json   # Lottie JSON — avião cruzando a tela
```

### Composable

`ui/screens/splash/SplashScreen.kt` — tela fullscreen com animação Lottie centralizada. Velocidade `speed = 1.5f` → duração ~1.0s. Ao completar, chama `onFinished()`.

### Integração no AppNavGraph

`AppNavGraph.kt` usa `var showSplash by remember { mutableStateOf(true) }` — enquanto `true`, renderiza `SplashScreen` no lugar do `NavHost`. Sem rota dedicada no `NavHost`, sem conflito com `navigateTab()` / `findStartDestination()`.

```kotlin
if (showSplash) {
    SplashScreen(onFinished = { showSplash = false })
} else {
    // NavHost normal
}
```

### Dependência

```kotlin
// app/build.gradle.kts
implementation("com.airbnb.android:lottie-compose:6.5.2")
```

---

## 16. Busca de Aeroportos por Cidade

Implementado na v1.1.1. Reescrito na v2.3.0 (ver também CHANGELOG.md `[2.3.0]`) — a lista estática de ~159 aeroportos foi substituída por uma base JSON de 6.086 aeroportos. Esta seção descreve o estado **atual**, pós-v2.3.0.

### Asset: `app/src/main/assets/airports_tripcontrol.json`

Arquivo de 6.086 registros: 6.071 vindos da base pública **OpenFlights** (`source: "openflights"`) + 15 registros exclusivos/corrigidos manualmente pelo Trip Control (`source: "tripcontrol"`), com nomes/cidades/coordenadas ajustados para casos não presentes ou incorretos na base pública. Formato de cada entrada:

```json
{ "iata": "POA", "icao": "SBPA", "name": "Salgado Filho Airport", "city": "Porto Alegre", "country": "Brazil", "latitude": -29.99, "longitude": -51.17, "source": "tripcontrol" }
```

### AirportUtils.kt

Localizado em `domain/util/AirportUtils.kt`. Contém:

```kotlin
@Serializable
data class Airport(
    val iata: String, val icao: String? = null, val name: String = "",
    val city: String = "", val country: String = "",
    val latitude: Double? = null, val longitude: Double? = null, val source: String = ""
)
```

- `loadAirports(context)`: carrega e faz o parse do JSON **uma única vez por processo** (double-checked lazy singleton com `@Volatile cachedAirports`), via `kotlinx.serialization`, e mantém em memória — mesmo padrão já usado por `LoungeSeedLoader` para o seed de salas.
- Função `searchAirports(context: Context, query: String): List<Airport>` — note que agora recebe `Context` (antes não recebia, já que a lista era um `val` estático em memória):
  - Requer `Context` porque o JSON vem de `assets/`, não de uma lista Kotlin embutida no `.class`
  - Busca **apenas** por IATA e cidade — nome e país deliberadamente **não** participam da busca (comentário no código explica: com 6.000+ aeroportos, casar por nome/país fazia resultados irrelevantes aparecerem antes do óbvio, ex. "SSA" batendo em "Hassi Messaoud" antes de "Salvador")
  - Ranking por prioridade (1 = melhor):
    1. IATA idêntico à busca
    2. IATA que começa com a busca
    3. Cidade que começa com a busca
    4. Cidade que contém a busca
  - Case-insensitive e accent-insensitive via `.normalize()` (mapeamento manual de acentos latinos, não NFD)
  - Retorna até 5 sugestões, exige ≥2 caracteres digitados

### IataSearchField

Duas cópias coexistem (mesmo padrão de duplicação intencional de antes, cada uma com sua própria assinatura de `onSelect`):

| Versão | Arquivo | `onSelect` | Quem usa |
|--------|---------|-----------|---------|
| Compartilhada | `ui/components/IataSearchField.kt` | `(Airport) -> Unit` | `SalaEditScreen` |
| Privada | `ui/screens/flights/FlightFormScreen.kt` (`FlightIataSuggestionRow`) | `(String) -> Unit` | Formulário de voo (origem e destino) |

Display: `"${airport.iata} — ${airport.city}"` ou `"${airport.iata} — ${airport.city} — ${airport.name}"` quando `name` não está em branco. **Comportamento após perda de foco (v2.3.0):** ambas as versões agora rastreiam `hasFocus` via `Modifier.onFocusChanged`. Com o campo focado, o comportamento de busca é o de sempre (lista de sugestões conforme digita). Ao perder o foco, se o texto digitado corresponder exatamente a um IATA da base, a lista de sugestões some e é substituída por um único card não-clicável confirmando o aeroporto selecionado (`exactMatch`, calculado via `suggestions.firstOrNull { it.iata.equals(text.trim(), ignoreCase = true) }`); se não houver correspondência exata, nada é exibido.

**Nota (LIM-008, `KNOWN_ISSUES.md`):** o autocomplete é uma sugestão, não uma validação — o campo continua aceitando qualquer string de até 4 caracteres digitada manualmente, sem exigir que corresponda a um IATA real da base.

---

## 17. Regras de UX — Registro de Acesso

### Número do voo removido do wizard

O campo "Número do voo" foi removido de `RegistrarUtilizacaoScreen`. O campo `UtilizacaoEntity.numeroVoo` foi **preservado no banco** por compatibilidade com o histórico existente — novos registros salvam `""` neste campo.

### Label de acompanhantes

A string `register_companions_label` substituiu o antigo label "ACOMPANHANTES":
- pt-BR: `"Titular + quantos acompanhantes?"`
- en-US: `"Cardholder + how many guests?"`

Objetivo: reduzir ambiguidade na contagem (o titular também consome uma cota do benefício).

### Programas por nome completo — exibição contextual

`ProgramChip` possui parâmetro `showFullName: Boolean = false`. Passado como `true` apenas em:
- `LoungeDetailScreen` — seção "Verificar Acesso" (AccessSheetContent)
- `RegistrarUtilizacaoScreen` — step "Selecionar Benefício" (StepSelectBeneficio)

Demais telas (listagem de salas, detalhe de sala, lista de cartões) usam `shortName` (sigla) por padrão para economia de espaço.

---

## 18. Notas de Banco de Dados (v9+)

### Versão atual: 9

`AppDatabase.kt`: `version = 9`, `exportSchema = false`.

### Migration 8 → 9

```kotlin
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE beneficios ADD COLUMN quantidadeAcessosVisitantes INTEGER DEFAULT NULL"
        )
    }
}
```

### Campo `quantidadeAcessosVisitantes` em `BeneficioEntity`

```kotlin
val quantidadeAcessosVisitantes: Int? = null
```

Coluna mantida no banco por **compatibilidade retroativa**. Não é usada na UI — o toggle de acessos de visitantes foi removido de `CardEditScreen` na v1.1.1. Novos benefícios salvam `null` neste campo. Não requer treatment especial no `SaldoCalculator`.

---

## 19. Mudanças Pós-v1.1.1 (UI/UX)

### Ícone de avião no HomeHeader

`HomeScreen.kt` — `HomeHeader` usa `Icon(AppIcons.Flight, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon26))` no lugar de `AppLogo(size = Icon26)`.

### Dark Mode permanente

`MainActivity.kt` — `SalasVipTheme(darkTheme = true, accentColor = accent)`. Valor fixo; não lê mais `state.darkTheme` do `RootViewModel`. A chave `theme_dark` no DataStore ainda existe e é exportada no backup, mas não influencia o tema.

`SettingsScreen.kt` — `RowItem` de Dark Mode removido do `GroupedCard` de Aparência. O grupo Aparência exibe apenas a seleção de cor de destaque (Palette `RowItem`).

### FlightRow redesenhado

`FlightsScreen.kt` — composable `FlightRow` reestruturado de `Row` simples para `Box > Column` com 3 linhas, espelhando a estrutura do `NextFlightCard`. Novo composable privado `SurfaceBadge` para badges informativos (data, hora, tipo de voo, nacional/internacional) com `MaterialTheme.colorScheme.surfaceVariant`.

### BackHandler guards em formulários de edição

**`SalaEditViewModel.kt` + `SalaEditScreen.kt`:**
- `SalaEditUiState` recebeu `dirty: Boolean = false`
- Todos os setters incluem `, dirty = true`
- `hasUnsavedChanges: Boolean get() = loaded && dirty`
- `SalaEditScreen` adiciona `BackHandler(enabled = state.hasUnsavedChanges) { showExitDialog = true }` e substitui `onBack = onBack` por `onBack = handleBack` no `AppTopBar`

**`CardEditViewModel.kt` + `CardEditScreen.kt`:**
- Mesma estrutura de `dirty` / `hasUnsavedChanges` / `BackHandler`

**`FlightFormSheet.kt` (correção de swipe-dismiss — histórico; o arquivo foi substituído por `FlightFormScreen.kt` pós-v2.1.0, ver seção 36, então este mecanismo de `ModalBottomSheet` não existe mais para voos):**
- `rememberModalBottomSheetState` usa `confirmValueChange = { value -> if (value == SheetValue.Hidden && hasUnsavedChangesState.value) { showExitDialog = true; false } else true }`
- `rememberUpdatedState(state.hasUnsavedChanges)` garante leitura do valor atual sem recriar o `sheetState`
- Exit dialog e `handleDismiss` já existiam; apenas o bloqueio de gesto de arrastar foi adicionado

---

## 20. Itens em Aberto

### Bugs conhecidos / limitações

- **Alarm IDs:** baseados em `flightId.hashCode() and 0x7FFFFFFF`. Colisão de hashCode causaria alertas errados — improvável com UUIDs, mas existe.
- **Exact Alarms (Android 12+):** se o usuário revogar `SCHEDULE_EXACT_ALARM` nas configurações do sistema, o app cai silenciosamente para `setAndAllowWhileIdle` sem nenhum aviso na UI.
- **`flightType` no banco:** armazenado como `String` (`.name`). "CONEXÃO" com acento se torna `"CONEXAO"` — verificar consistência ao recuperar via `FlightType.entries.firstOrNull { it.name == flight.flightType }`.
- **Sem paginação:** listas de histórico e voos carregam todos os registros em memória.

### Melhorias futuras identificadas

- Testes unitários (atualmente zero cobertura)
- Paginação no histórico de utilizações
- Suporte a múltiplos providers de lookup de voo (só AeroDataBox implementado)
- Widget de tela inicial mostrando próximo voo
- Exportação para calendário (`.ics`)
- Campo de foto/comprovante na sala VIP
- Notificação de vencimento de benefícios de cartão

---

## 21. Como Continuar Este Projeto

### Pré-requisitos

1. **Android Studio** com SDK 36 (Android 16) instalado — necessário desde v1.5.1
2. **JDK 17** configurado
3. **`local.properties`** na raiz do projeto (mesmo nível de `build.gradle.kts`) com:
   ```properties
   sdk.dir=C:/Users/SEU_USUARIO/AppData/Local/Android/Sdk
   ```
   > `local.properties` está no `.gitignore` — nunca é commitado. **Desde v1.5, `RAPID_API_KEY` não é mais necessária aqui** — a busca de voos passou a usar o backend Cloud Run, que resolve a chave RapidAPI no servidor (ver seção 24). Para signing de release, ver `KEYSTORE_PATH`/`KEYSTORE_PASSWORD`/`KEY_ALIAS`/`KEY_PASSWORD` na seção 23.
4. Dispositivo físico ou emulador API 26+

### Como fazer build / gerar APK debug

```powershell
cd "C:\Users\Daniel\Claude\Lounge Control"
.\gradlew assembleDebug
# APK em: app\build\outputs\apk\debug\app-debug.apk
```

### Antes de modificar qualquer coisa

1. Ler o arquivo completo que vai alterar com o Read tool
2. Se mudar schema de entidade Room: incrementar `version` em `AppDatabase.kt` + criar `MIGRATION_X_Y` em `AppMigrations.kt` + registrar no `AppModule.kt`
3. Se adicionar campo ao `BackupData`: garantir backward compatibility com versões anteriores (default values em todos os campos)

### Estrutura de uma nova tela

1. Criar `XScreen.kt` + `XViewModel.kt` em `ui/screens/x/`
2. Adicionar `data object X : Screen("x")` em `Screen.kt`
3. Adicionar `composable(Screen.X.route) { XScreen(...) }` em `AppNavGraph.kt`
4. Se for top-level com bottom nav: adicionar a `Screen.topLevelRoutes` em `Screen.kt` e ao `BottomNavBar`

### Adicionando campo novo ao FlightEntity

1. Adicionar campo com `default value` em `FlightEntity`
2. Incrementar `version` em `AppDatabase.kt` (de 9 para 10)
3. Criar `val MIGRATION_9_10 = object : Migration(9, 10) { ... }` em `AppMigrations.kt`
4. Registrar no `AppModule.kt` (buscar `.addMigrations(`)
5. Atualizar `BackupData` se o campo deve ser incluído no backup
6. Atualizar `FlightFormState` + métodos do `FlightsViewModel` conforme necessário

### Pontos de atenção críticos

| Ponto | Detalhe |
|-------|---------|
| **Airlines backup P0** | `BackupManager` tem proteção: `if (data.airlines.isEmpty()) airlineDao.insertAll(SeedData.airlines)`. Não remover. |
| **Seed na primeira abertura** | `DatabaseSeeder` verifica `programDao.count() == 0`. Para forçar re-seed em dev, limpar dados do app. |
| **Deep link com app aberto** | O `DisposableEffect + addOnNewIntentListener` em `AppNavGraph.kt` é necessário. Sem ele, notificações não navegam quando o app está em foreground. |
| **`local.properties`** | Nunca commitá-lo. Recriá-lo manualmente após clonar/descompactar. |
| **Backup `accentColor` e `themeDark`** | Adicionados na v4. Antes eram perdidos no backup. A importação verifica: `if (data.accentColor.isNotBlank())` e `data.themeDark?.let { ... }`. |

---

## 22. Mudanças Post-v1.1.2 (branch feature/post-1.1-improvements)

### Ponto de corte: commit `bd398eb` (2026-06-15)

Todas as mudanças abaixo estão no working tree (não commitadas).

### Sistema de Seed Versionado

- `SeedData.kt`: constante `CURRENT_LOUNGE_SEED_VERSION = 1`; 5 programas (adicionado `brb_lounge`)
- `DatabaseSeeder`: `seedProgramsIfNeeded()` usa `onboarded`; `seedLoungesIfNeeded()` usa `salasSeedVersion`
- `LoungeSeedLoader` + `LoungeSeedModels`: novos arquivos — ver seção 11

### AppTopBar — componente padronizado

`ui/components/AppTopBar.kt` — header usado em todas as telas:
```kotlin
AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,      // ícone à esquerda (sem onBack)
    onBack: (() -> Unit)? = null,   // botão ArrowBack (mútuo exclusivo com icon)
    actions: @Composable RowScope.() -> Unit = {}
)
```
Inclui `statusBarsPadding()` e `HorizontalDivider` no rodapé.

### SaldoCalculator — fix de prioridade

`cardSaldo()` verifica `isIlimitado()` PRIMEIRO. Se qualquer benefício ativo for ilimitado → retorna `CardSaldo.Unlimited` imediatamente.

### FlightsScreen

- Header via `AppTopBar(title = stringResource(R.string.flights_title))`
- `flights_title` = "Meus Voos" / "My Flights"
- `FlightRow`: `if (!flight.locator.isNullOrBlank()) SurfaceBadge(flight.locator!!)` na linha de badges

### HomeScreen — Onboarding por Empty State

Composable privado `OnboardingCard` adicionado em `HomeScreen.kt`. Exibido na `LazyColumn` entre os stat cards e a seção "Acesso Rápido", de forma condicional:

| Condição | Ícone | Título | CTA | Ação |
|----------|-------|--------|-----|------|
| `state.cardsCount == 0` | `CreditCard` | "Bem-vindo ao Trip Control" | "+ Adicionar cartão" | `onAddCard` |
| `state.cardsCount > 0 && state.flightsCount == 0` | `Flight` | "Tudo certo com seus cartões!" | "+ Adicionar voo" | `onAddFlight` |
| `state.cardsCount > 0 && state.flightsCount > 0` | — | (não exibe) | — | — |

**Detalhe técnico:**
- Zero mudanças em `HomeViewModel` — usa `state.cardsCount` e `state.flightsCount` já expostos em `HomeUiState`
- Desaparece automaticamente quando a condição é satisfeita — 100% reativo ao Flow, sem flag persistida
- Visual: `ShapeL` + `AppTheme.colors.surface1` + borda `outlineVariant`, ícone em `CircleShape`/`primaryContainer`, CTA em `Row` com `primaryContainer` background
- Strings: 6 chaves novas (`home_onboarding_no_card_title`, `home_onboarding_no_card_message`, `home_onboarding_no_card_cta`, `home_onboarding_has_card_title`, `home_onboarding_has_card_message`, `home_onboarding_has_card_cta`) em ambos os arquivos de strings (pt-BR e en-US)

### HomeScreen — TripCard

`TripCardContent` route row separado em 2 rows:
1. `Text(originIata) | Row(weight=1f) { Canvas—line, Icon(avião), Canvas—line } | Text(destIata)`
2. `Row(SpaceBetween) { Text(originCity?), Text(destCity?) }` — abaixo, sem afetar layout da linha

**Localizador no TripCard (post-v1.1.2):** linha de detalhes do card agora exibe o PNR condicionalmente:
```kotlin
if (!flight.locator.isNullOrBlank()) {
    TripDetail(icon = AppIcons.ConfirmationNumber, text = flight.locator!!)
}
```
Posicionado após o número do voo, antes da data. Sem alteração de modelo — `NextFlightInfo.flight` é `FlightEntity` que já continha `locator: String?`.

### SettingsScreen — Flight Settings oculto da UI (histórico — revertido pós-v2.1.0)

`SettingsScreen.kt` — `RowItem` de "Configurações de Voos" + `HorizontalDivider` separador removidos do `GroupedCard` de Cadastros. O lambda `onFlightSettings` permanece na assinatura do composable (sem uso) para evitar alterar callers em `AppNavGraph`.

**Motivação original:** preparação para Play Store — configurações avançadas de API/sync não devem ser expostas ao usuário comum. `FlightSettingsScreen`, `FlightSettingsViewModel` e `FlightApiPreferences` permaneceram intactos e funcionais — apenas inacessíveis via UI.

**Revertido pós-v2.1.0 (ver seção 36):** o `RowItem` foi reconectado — "Configurações de Voos" volta a aparecer em Configurações, agora só com a lista de companhias aéreas (sem provider/chave de API, que foram removidos da interface nessa mesma leva de mudanças). `provider`/`custom_api_key` no `FlightApiPreferences` (tabela abaixo) continuam existindo no DataStore e sendo lidos internamente por `resolveProvider()`, mas não há mais nenhuma tela que permita ao usuário alterá-los.

### CardsScreen — lista de salas

`CardBlock`: `var showAllLounges by rememberSaveable(item.card.id)`. Exibe `take(5)` com botão `TextButton("Ver todas as salas")` quando `size > 5`. String: `cards_see_all_lounges`.

### LoungeDetailViewModel — formato "Cartão — Banco"

```kotlin
cardName = "${option.card.name} — ${option.card.bank}"
```

### BackupData v5

Campo adicionado: `loungeOverrides: List<LoungeOverride>`. Backups v1–v4 compatíveis (campo ausente = `emptyList()`).

### Pontos de atenção críticos (adicionados)

| Ponto | Detalhe |
|-------|---------|
| **Bump do seed** | Para publicar novas salas: atualizar `lounges_seed.json` + incrementar `CURRENT_LOUNGE_SEED_VERSION` em `SeedData.kt` |
| **Migration obrigatória** | Qualquer novo campo em `SalaVipEntity` exige migration. Atual: v12. |
| **LoungeFilter** | Chips são hardcoded na `LoungesScreen` por `programId` string. Novo programa → adicionar chip manualmente. |
| **IataSearchField dual** | Duas versões com assinaturas diferentes. Não importar a compartilhada em `FlightFormScreen.kt` — causaria erro de tipo. |

---

## 23. Release / Distribuição (Play Store)

### Package rename

`applicationId` e `namespace` alterados de `com.salasvip` para `com.dantweet.loungeflightcontrol`. Toda a árvore de source (~103 arquivos `.kt`) movida para `app/src/main/java/com/dantweet/loungeflightcontrol/**`. Deep link scheme atualizado de `salasvip://flights` para `loungeflightcontrol://flights` (3 locais: `AndroidManifest.xml`, `AppNavGraph.kt`, `FlightAlarmReceiver.kt`). Application class renomeada de `SalasVipApp` para `LoungeFlightControlApp`; tema de `Theme.SalasVip` para `Theme.LoungeFlightControl`.

**Não afetados pelo rename** (confirmado): `salas_vip.db` (nome de arquivo SQLite), DataStore names (`settings`, `flight_settings`), prefixo de backup (`lfc-bkp-...`), Room/Hilt/Serialization (resolvidos por tipo, não por string de package).

### Signing de produção

`app/build.gradle.kts` lê credenciais de `local.properties` (gitignored):

```properties
KEYSTORE_PATH=C:/caminho/para/lounge-release.jks
KEYSTORE_PASSWORD=...
KEY_ALIAS=lounge
KEY_PASSWORD=...
```

`hasReleaseSigning` verifica se `KEYSTORE_PATH` aponta para um arquivo existente. Se sim, `buildTypes.release.signingConfig` usa `signingConfigs.release`; caso contrário, cai automaticamente para `signingConfigs.debug` — dev local sem keystore continua compilando normalmente.

`isMinifyEnabled = true` no release (habilitado junto com o signing de produção) + `ndk.debugSymbolLevel = "FULL"` — gera `mapping.txt` (`app/build/outputs/mapping/release/`) e símbolos nativos automaticamente, atendendo aos avisos do Play Console sobre desofuscação e depuração de crashes nativos.

**Gerar AAB de release:**
```powershell
./gradlew bundleRelease
# AAB em: app/build/outputs/bundle/release/app-release.aab
```

**Atenção:** a cada novo upload no Play Console, `versionCode` em `app/build.gradle.kts` deve ser maior que o último já usado — incrementar manualmente antes de gerar o bundle.

**Risco operacional:** `local.properties` e `lounge-release.jks` são gitignored e vivem apenas no disco local — não há histórico de recuperação via git. Manter backup externo de ambos (gerenciador de senhas / cofre), pois a perda do keystore após o primeiro upload na Play Store impede atualizações futuras do app.

### Privacy Policy

Publicada via GitHub Pages em repositório dedicado:
`https://dantweet.github.io/lounge-flight-control-privacy/`

### Play Store — Store Listing

| Campo | Valor |
|-------|-------|
| App name | Trip Control |
| Categoria | Turismo e guia local |
| Short description | "Verifique acessos a salas VIP e receba alertas inteligentes do seu voo." |
| Full description | Configurada no Play Console |
| Classificação de conteúdo | Livre |

**Assets promocionais criados:**
- App icon final (512×512 PNG)
- Feature graphic (1024×500)
- Screenshots: Home, Salas VIP, Voos, Cartões

### Backup na Nuvem (Google Drive) — v1.2+, histórico de 3 backups desde v1.5

Camada em `data/cloud/` (5 arquivos), aditiva — backup local intacto:

| Componente | Responsabilidade |
|---|---|
| `GoogleAuthManager` | Login via Credential Manager + `GetSignInWithGoogleOption` (Web Client ID hardcoded na classe); token Drive via `Identity.getAuthorizationClient` com escopo `drive.appdata`. Tokens nunca persistidos |
| `DriveBackupService` | Drive REST v3 por `HttpURLConnection`. **v1.5+:** cada backup é um arquivo novo no `appDataFolder` em vez de sobrescrever um único arquivo. **v2.0.0:** novos backups usam o prefixo `tripcontrol-backup-yyyy-MM-dd-HHmm.json` (renomeado de `lfc-backup-...`, refletindo o novo nome do app); `listBackups()` filtra por regex que aceita **ambos** os prefixos (`^(?:tripcontrol-backup|lfc-backup)-\d{4}-\d{2}-\d{2}-\d{4}\.json$`) e ordena desc; a query de listagem/poda (`name contains 'tripcontrol-backup' or name contains 'lfc-backup'`) também cobre os dois — backups antigos no Drive continuam aparecendo, sendo restauráveis e sujeitos à poda normalmente. `uploadNewBackup()` cria + poda (`pruneOldBackups`) mantendo só os 3 mais recentes (somando os dois prefixos) e excluindo **tudo** o mais (inclui o arquivo legado single-file `lfc-backup.json` e qualquer nome malformado). `CloudBackupManager.toEntry()` remove qualquer um dos dois prefixos antes de fazer parse da data no nome do arquivo. |
| `CloudBackupManager` | Orquestração: `backupNow()` = `BackupManager.exportToJson()` → guard `hasUserData()` → upload (Mutex serializa); `listAvailableBackups()` + `restoreBackup(fileId)` (v1.5+, substituiu o antigo `restoreFromCloud()` de auto-latest) → `importFromJson()` (transação atômica existente). Resultados via sealed `CloudSyncResult` / `CloudBackupListResult` (incluem `NeedsConsent(PendingIntent)`) |
| `AutoBackupScheduler` | Iniciado em `LoungeFlightControlApp.onCreate()`. Observa todas as tabelas via `invalidationTrackerFlow` (incluindo as 5 tabelas de Viagens desde melhoria pós-v2.0.0) + prefs do usuário. **Backup "inteligente" (melhoria pós-v2.0.0, ciclo 4):** cada alteração só marca `pendingBackup = true`; o upload real dispara no primeiro entre — 5 min sem novas alterações (debounce reiniciado a cada mudança), app indo para background (`ProcessLifecycleOwner`/`onStop`) com sync pendente, ou ação manual (`backupNow()` chamado direto, fora do debounce). Retry de pendentes no start e no `NetworkCallback.onAvailable` — inalterado |
| `CloudBackupPreferences` | DataStore `"cloud_backup"`: `signed_in_email`, `last_backup_at`, `pending_backup`, `last_error` |

**Proteção contra sobrescrita acidental (v1.5):** `BackupManager.hasUserData()` verifica se há cartões, voos, histórico ou nome de usuário configurado. Se o banco local estiver vazio (cenário típico: reinstalação → `DatabaseSeeder` popula apenas defaults, antes do usuário reintroduzir dados) **e** já existir backup remoto, `backupNow()` aborta o upload sem sobrescrever o backup real por um vazio.

**Restore com seleção (v1.5):** "Restaurar da Nuvem" chama `listAvailableBackups()`, exibe as datas/horas dos 3 backups disponíveis num picker (mais recente pré-selecionado, demais escolhíveis) e só então `restoreBackup(fileId)` baixa e aplica o escolhido via `importFromJson()` — inalterado.

**Feedback visual + bloqueio de múltiplos backups (melhoria pós-v2.0.0):** `SettingsViewModel` já tinha um `MutableStateFlow<Boolean>` (`_cloudBusy`, exposto como `CloudBackupUiState.busy`) usado como guard (`if (_cloudBusy.value) return`) em `backupToCloud()`/`openRestorePicker()`/`restoreSelectedBackup()` — múltiplos backups/restores simultâneos já eram impedidos na lógica, mas a UI não refletia isso visualmente. `SettingsScreen` foi ajustado para consumir `cloudState.busy` na linha "Backup na Nuvem": enquanto `true`, mostra `CircularProgressIndicator` (18dp) no lugar do chevron, o texto de status muda para "Enviando backup…"/"Uploading backup…", e `onClick` é passado como `null` (desabilita o `Modifier.clickable` do `RowItem`, sem indicação/ripple). Nenhuma lógica de backup foi alterada — só a camada de apresentação do estado `busy` que já existia.

**Fluxo de consent:** quando o `AuthorizationClient` exige consentimento, o `PendingIntent` sobe até a `SettingsScreen` via `SharedFlow` e é lançado com `StartIntentSenderForResult`; em `RESULT_OK` a ação original (backup/listagem/restore) é reexecutada.

**Supressão de eco:** durante o restore, `suppressAutoBackup` evita que a invalidação do import dispare um re-upload imediato.

**Limitação conhecida:** o backup automático roda apenas com o processo do app vivo (sem WorkManager) — mudanças feitas segundos antes de o sistema matar o processo podem ficar pendentes até a próxima abertura.

### Bottom Navigation — fix de layout (v1.5)

`BottomNavBar.kt`: o indicador (pill) do item selecionado estava posicionado com `Modifier.offset(y = -Space8)` fora do fluxo do `Column`, invadindo ~3dp do topo do label e cortando visualmente o texto. Corrigido movendo o pill para dentro do próprio `Column`, empilhado acima do label via `Arrangement.spacedBy` — nunca mais pode sobrepor o texto, por construção. Ícones, cores e identidade visual inalterados.

### Google Play In-App Update (v1.5)

Fluxo **Flexible** da API oficial do Play Core (`com.google.android.play:app-update-ktx`). Componentes:

| Arquivo | Responsabilidade |
|---|---|
| `data/update/InAppUpdateChecker.kt` | Wrapper do `AppUpdateManager` do Play Core: `checkForUpdate()` (não-bloqueante, retorna `null` se não há update ou o tipo Flexible não é permitido), listener de `InstallStatus.DOWNLOADED`, `completeUpdate()` |
| `ui/update/InAppUpdateViewModel.kt` | Dispara a checagem no `init` (assíncrono); expõe `updateInfo`/`downloaded` como `StateFlow` |
| `ui/update/InAppUpdatePrompt.kt` | Composable: diálogo "Nova versão disponível" (Atualizar agora / Depois) + diálogo de "Atualização pronta" pós-download; usa `rememberLauncherForActivityResult(StartIntentSenderForResult)`, mesmo padrão do consent do Drive |

**Integração:** `InAppUpdatePrompt()` chamado como overlay irmão de `AppNavGraph()` dentro de `MainActivity.setContent` — **nunca altera splash ou navegação**, a checagem roda em paralelo e o diálogo só aparece se/quando houver update.

**Limitação:** só é testável via Play Store real — instalar o APK direto (sideload/adb) nunca aciona o fluxo, pois a API consulta a versão publicada no Play Console.

### Status de publicação

| Item | Status |
|------|--------|
| Google Play Console | Conta developer ativa e configurada |
| Internal Testing | ✅ Publicado — `https://play.google.com/store/apps/details?id=com.dantweet.loungeflightcontrol` |
| Closed Testing | ⏳ Não iniciado — bloqueador de produção (ver abaixo) |
| Produção pública | 🔴 Bloqueada |

**Blocker de produção:** contas Play Console pessoais novas exigem um ciclo de **Closed Testing** com no mínimo **12 testers** ativos por **14 dias consecutivos** antes de liberar a faixa de produção pública. Internal Testing concluído não substitui esse requisito. Detalhe registrado em `KNOWN_ISSUES.md` (ISSUE-009).

---

## 24. Arquitetura Atual (v1.5) — Backend Cloud Run

### Diagrama de integração de voos

```
Android App
    ↓  GET /flight?airlineCode=&flightNumber=&date=
Cloud Run API  (lounge-flight-control-api, southamerica-east1)
    ↓  resolve a chave RapidAPI em runtime
Secret Manager  (Google Cloud)
    ↓  chave nunca sai do backend
RapidAPI / AeroDataBox  (provedor de dados de voos)
```

O app **nunca** vê nem armazena a chave RapidAPI. O Cloud Run é o único lado que autentica contra a RapidAPI; o app só fala com o Cloud Run, sem headers de autenticação próprios.

### Status em produção

| Item | Status |
|---|---|
| Cloud Run | ✅ Em produção — endpoint `https://lounge-flight-control-api-655957581949.southamerica-east1.run.app/flight` |
| API key RapidAPI | ✅ Protegida no backend (Secret Manager) — zero exposição no app |
| Google Sign-In | ✅ Funcionando (Credential Manager + `GetSignInWithGoogleOption`) |
| Backup na nuvem | ✅ Google Drive App Data Folder, histórico de 3 backups, restore com seleção |
| Google Play In-App Update | ✅ Implementado (Flexible flow) — validação completa pendente de publicação real na Play Store |
| Versão atual | `versionName = "2.2.0"`, `versionCode = 15` (ver seção 38) |

### Como gerar builds

```powershell
cd "C:\Users\Daniel\Claude\Lounge Control"
.\gradlew clean
.\gradlew assembleDebug     # app\build\outputs\apk\debug\app-debug.apk
.\gradlew assembleRelease   # app\build\outputs\apk\release\app-release.apk
.\gradlew bundleRelease     # app\build\outputs\bundle\release\app-release.aab
```

### Processo de release

1. Incrementar `versionCode` (sempre maior que o último já enviado ao Play Console) e `versionName` em `app/build.gradle.kts`
2. `./gradlew clean assembleDebug assembleRelease bundleRelease`
3. Confirmar assinatura de produção: `./gradlew signingReport` → variante `release` deve apontar para `lounge-release.jks`, não para o keystore de debug
4. Confirmar ausência de segredos no artefato: grep binário no APK/AAB por qualquer string de chave conhecida
5. Upload do `.aab` no Play Console
6. Se `SettingsScreen` "Sobre" precisa refletir a versão: **não precisa editar nada** — já lê `BuildConfig.VERSION_NAME` dinamicamente

### Cuidados com SHA-1 / OAuth (Google Sign-In)

O login Google (`GetSignInWithGoogleOption`) e a autorização do Drive (`AuthorizationClient`) validam `applicationId` + certificado de assinatura do APK contra os **OAuth Clients Android** cadastrados no projeto do Google Cloud Console (mesmo projeto do Web Client ID hardcoded em `GoogleAuthManager`). Pontos de atenção:

- **Debug e release usam certificados diferentes** — cada um precisa do seu SHA-1 registrado separadamente no OAuth Client Android do GCP para o login funcionar naquele build
- **A chave de assinatura do Google Play** (quando o app é distribuído via Play Store, mesmo em Internal/Closed Testing) é **diferente** da sua `lounge-release.jks` local — o Google re-assina o AAB. Pegue o SHA-1 real em Play Console → Configuração → Integridade do app, e registre-o também
- Um SHA-1 ausente ou desatualizado no GCP tende a se manifestar como **"login cancelado"** de forma enganosa (a exceção de cancelamento do Credential Manager é lançada tanto para cancelamento real do usuário quanto para falha de configuração) — não confiar apenas na mensagem de erro, validar o cadastro do SHA-1 primeiro
- Reinstalar o app trocando entre builds assinados com certificados diferentes (debug ↔ release) exige desinstalar antes — `adb install -r` falha por conflito de assinatura, e a desinstalação apaga Room + todos os DataStores locais (inclusive a sessão do Google salva em `cloud_backup`)

---

## 25. Compatibilidade — Android 16 (API 36)

O projeto está preparado para publicação conforme a política do Google Play para Target API Level: **`compileSdk = 36` / `targetSdk = 36`** (Android 16), atendendo à exigência vigente para novos apps e atualizações (prazo: 31/08/2026, extensão possível até 01/11/2026).

**Ferramentas de build:** Android Gradle Plugin `8.10.0` + Gradle `8.11.1` — mínimo real verificado para suporte a compileSdk/targetSdk 36 (AGP 8.9 suporta no máximo API 35; não foi necessário saltar para AGP 9.x).

**Validação realizada (v1.5.1):**

| Verificação | Status |
|---|---|
| Build DEBUG | ✅ Validado — `BUILD SUCCESSFUL` |
| Build RELEASE | ✅ Validado — `BUILD SUCCESSFUL` |
| Build AAB | ✅ Validado — `BUILD SUCCESSFUL`, assinatura de produção confirmada |
| R8 (minificação) | ✅ Validado — `minifyReleaseWithR8` sem erros |
| Lint (release) | ✅ Validado — `lintVitalRelease` sem erros |

Nenhuma incompatibilidade de build foi encontrada durante a migração. As áreas apontadas pela própria Google como "high severity" para apps que targetam API 36 — **Predictive Back Gesture** (passa a vir habilitado por padrão; `onBackPressed()` deixa de ser chamado) e **edge-to-edge sem opt-out** — não exigiram mudança de código: o app já usa `enableEdgeToEdge()` e `BackHandler` (Compose, já apoiado em `OnBackInvokedCallback` via `activity-compose`). Ainda assim, essas duas áreas — junto com Google Sign-In, Backup/Restore no Google Drive, Cloud Run, notificações e In-App Update — permanecem como **validação manual pendente** em dispositivo real antes da publicação (ver `TEST_CHECKLIST.md`, seção "Migração Android 16").

---

## 26. Módulo "Minhas Viagens" (v2.0.0)

O app deixou de ser exclusivamente sobre voos e salas VIP: uma **Viagem** (`TravelEntity`) é um agrupador cronológico que reúne voos (vinculados, nunca duplicados), outros transportes, hospedagens e aluguéis de carro numa única timeline. Arquitetura MVVM + Repository idêntica ao resto do app — nenhum padrão novo foi introduzido.

### 26.1 Modelo de dados

| Entidade | Campos principais | Relação |
|---|---|---|
| `TravelEntity` | `id, name?, destinationCity, stateCountry?, startDate, endDate, description?, createdAt, categories` | — `categories` (default `""`) adicionado na `MIGRATION_16_17` (melhoria pós-lançamento, DB v16→17) — lista de nomes de `TravelCategory` separada por vírgula, ver seção 29.1 |
| `TravelFlightCrossRef` | `(travelId, flightId)` | Many-to-many com `FlightEntity` (FK CASCADE nos dois lados). Um voo vinculado **não é duplicado** — continua sendo o mesmo registro de `flights`, visível em Meus Voos, Home e na timeline da viagem |
| `TravelOtherTransportEntity` | `id, travelId, type (BUS/TRAIN/BOAT/HELICOPTER/WALK/HORSE/OTHER), company, origin, destination, locator?, date, time, directionType (IDA/VOLTA/CONEXAO), createdAt` | FK → travels CASCADE. `type` é uma coluna `TEXT` livre — HELICOPTER/WALK/HORSE/OTHER foram adicionados só na UI (ver seções 30.3/33.1), sem migração de schema; HELICOPTER/WALK/HORSE não são mais oferecidos na seleção (seção 32), mas continuam válidos para registros existentes |
| `TravelLodgingEntity` | `id, travelId, type (HOTEL/AIRBNB/POUSADA/HOSTEL/MOTEL/CASA_OUTROS/OUTRO), name, checkInDate, checkOutDate, checkInTime (default "12:00"), checkOutTime (default "12:00"), reservationCode?, observations?, createdAt` | FK → travels CASCADE. Campos `checkInTime`/`checkOutTime`/`observations` adicionados na `MIGRATION_15_16` (melhoria pós-lançamento da v2.0.0, DB v15→16, sem bump de `versionName`/`versionCode`). `type` continua uma coluna `TEXT` livre — POUSADA/MOTEL/CASA_OUTROS/OUTRO foram adicionados só na UI (ver seções 30.4/33.2), sem migração de schema |
| `TravelCarRentalEntity` | `id, travelId, agency, pickupDate, pickupTime, returnDate, returnTime, confirmationCode?, createdAt` | FK → travels CASCADE |

DAOs/Repositories seguem o padrão exato de `FlightDao`/`FlightRepository` (PKs `String` UUID gerados na ViewModel, sem interface/impl separados). `TravelDao` também concentra as queries do cross-ref de voos (mesmo padrão de `SalaVipDao` possuir as queries de `SalaVipProgramaCrossRef`).

**Hospedagem — horários e observações (melhoria pós-v2.0.0):** `TravelLodgingFormSheet` ganhou dois `TimePicker` obrigatórios (check-in/check-out, mesmo `AlertDialog`+`TimePicker` já usado em Aluguel de Carro), pré-preenchidos com `"12:00"` tanto ao criar quanto — na edição — carregando o valor já salvo; o usuário pode alterar livremente antes de salvar. Também ganhou um campo `Observações` opcional e multilinha (reaproveita `label_notes`, mesmo padrão de `CardEditScreen`), posicionado logo abaixo do código de confirmação. Ambos os campos são serializados diretamente pelo `@Serializable` da entidade — nenhuma mudança em `BackupModels.kt` foi necessária para incluí-los no backup local/Drive.

### 26.2 Telas e navegação

| Tela | Rota | Papel |
|---|---|---|
| `TravelsScreen` | `travels` (bottom nav) | Lista de viagens — card com título, cidade, estado/país e período. Sem imagens/capas |
| `TravelEditScreen` | `travelEdit?travelId={travelId}` | Criar/editar (uma tela para os dois modos, `travelId` nulável) — nome opcional, cidade/datas obrigatórias |
| `TravelDetailScreen` | `travelDetail/{travelId}` | Header + indicadores + timeline + estado vazio + exclusão |

"Adicionar viagem" sempre usa o mesmo botão circular no `AppTopBar.actions` já usado em Cards/Lounges/History (o app não tem nenhum `FloatingActionButton` real). Editar/Excluir na tela de detalhe são dois ícones sempre visíveis no `actions` (o app não tem nenhum menu ⋮/`DropdownMenu`).

### 26.3 Timeline

`domain/model/TravelTimelineItem.kt` — sealed class (`FlightItem`, `TransportItem`, `LodgingCheckIn`, `LodgingCheckOut`, `CarPickup`, `CarReturn`) + `buildTravelTimeline(flights, transports, lodgings, carRentals)`. Hospedagem vira 2 linhas (check-in/check-out); aluguel de carro vira 2 linhas (retirada/devolução). **Ordenação totalmente cronológica** (`sortedWith(compareBy({ it.date }, { it.sortKey }))`): por data e, dentro do dia, por horário real — sem nenhuma regra especial para posicionar hospedagens antes ou depois de outros itens. Desde a melhoria pós-v2.0.0 que adicionou `checkInTime`/`checkOutTime` obrigatórios ao formulário de hospedagem (default `"12:00"`, editável), `LodgingCheckIn.sortKey`/`LodgingCheckOut.sortKey` usam esses horários reais — as chaves sintéticas `"00:00"`/`"23:59"` usadas antes foram removidas. Cada linha exibe o horário cadastrado (mesmo tratamento visual de voos/outros transportes/aluguel de carro) e é clicável, abrindo a edição correspondente (sem botão de editar separado, padrão Android já usado em `LoungeCard`/`CardBlock`).

Ícone de cada linha é resolvido por `transportTypeIcon(type)` em `TravelDetailScreen.kt` — **fonte única** reaproveitada tanto pela timeline quanto pelo resumo do cabeçalho (ver 26.4); nunca duplicar essa lógica em outro lugar.

### 26.4 Indicadores do cabeçalho

O cabeçalho mostra **um indicador por categoria**, sem agrupar: ✈ voos, 🚌 ônibus, 🚆 trem, ⛴️ embarcação, 🏨 hospedagens, 🚗 aluguéis de carro — 6 no total, cada um com seu próprio ícone e contador (`TravelDetailUiState.flightCount/busCount/trainCount/boatCount/lodgingCount/carRentalCount`, todos computados no mesmo `combine()` reativo de `TravelDetailViewModel`). A linha usa `horizontalScroll` para não quebrar em telas estreitas.

### 26.5 Adicionar item / "Novo voo" sem duplicar código

Botão "+" no `AppTopBar` (some quando a viagem ainda não tem nenhum item — nesse caso aparecem 3 botões grandes centrais: Adicionar Transporte / Hospedagem / Aluguel de Carro) abre um `ModalBottomSheet` com 3 opções de transporte:

- **Novo voo** — reaproveita **o mesmo** `FlightFormScreen`/`FlightsViewModel` da aba Voos (desde pós-v2.1.0 uma tela completa navegável, `Screen.FlightForm`, compartilhando a instância do `FlightsViewModel` já existente via `hiltViewModel(navController.getBackStackEntry(...))` — ver seção 36). Como `FlightsViewModel.saveFlight()` não expunha o id do voo criado, foi adicionado um `SharedFlow<String>` (`savedFlightIdEvents`), emitido após salvar — o callback `onSaved` de `FlightFormScreen` observa e vincula o voo (`TravelDetailViewModel.linkFlight`) automaticamente. Nenhuma duplicação de entidade ou lógica de salvamento.
- **Vincular voo existente** — `TravelFlightLinkPicker` lista todos os voos não vinculados (`TravelDetailViewModel.linkableFlights`, sem filtro de data — inclui voos passados) e insere só uma linha em `travel_flight` ao selecionar.
- **Outro transporte** — formulário próprio (`TravelTransportFormSheet`/`OtherTransportForm`).

### 26.6 Datas sugeridas automaticamente (v2.0.0)

Todo item criado a partir da tela de detalhe da viagem vem com os campos de data pré-preenchidos com `travel.startDate`: `FlightsViewModel.openAddForm(initialDate)`, `TravelTransportFormSheet`/`TravelLodgingFormSheet`/`TravelCarRentalFormSheet` recebem um parâmetro `defaultDate` (só usado quando `editing == null`). O `DatePicker` também abre já posicionado nessa data — é apenas uma sugestão inicial, o usuário pode alterar livremente.

### 26.7 Validação de intervalo de datas

Aplicada em todo formulário com início/fim (Viagem, Hospedagem, Aluguel de Carro): o `DatePicker` do campo final usa `SelectableDates` para bloquear datas anteriores à inicial (`minDate`), e o botão Salvar fica desabilitado (`canSave`) se ainda assim a combinação ficar inconsistente, com uma mensagem de erro inline (`travel_error_end_before_start`, reaproveitada nos 3 formulários). Ao abrir o picker da data final, ele já vem pré-selecionado na data inicial quando esta já foi informada. "Outro transporte" não tem intervalo início/fim, então não se aplica.

### 26.8 Voos passados (v2.0.0)

O `DatePicker` de voo (`FlightFormScreen`) **não bloqueia mais datas passadas** — é possível cadastrar, editar e vincular a uma viagem um voo com data anterior a hoje. Isso é necessário para registrar histórico de viagens já realizadas. Ver seção 7 ("Meus Voos = visão operacional apenas") para o comportamento de exibição/retenção desses voos.

### 26.9 Exclusão da viagem

Se a viagem não tem voos vinculados: `AlertDialog` de confirmação simples (`travel_delete_simple_*`). Se tem: diálogo com 3 escolhas — "Manter os voos e excluir a viagem" (remove viagem + hospedagens + carros + outros transportes + vínculos, mas preserva os `FlightEntity`), "Excluir tudo" (também apaga os voos) ou Cancelar. Não há precedente de diálogo com 3 escolhas no app (nenhum `RadioButton` é usado em lugar nenhum) — implementado só com `AlertDialog`/`TextButton` já existentes: "Cancelar" e "Excluir tudo" nos slots padrão `dismissButton`/`confirmButton` (evita o botão cortado que uma `Column` customizada dentro do slot causava), e "Manter os voos" como um `TextButton` de largura total dentro do `text`, logo após a pergunta.

### 26.10 Backup

Ver seção 10 — nova `BackupSection.TRAVELS`, 5 campos aditivos em `BackupData` (v6), FK-safe insert/clear na mesma transação já existente em `BackupManager`.

### 26.11 Indicador na Home (melhoria pós-v2.0.0)

`HomeViewModel` injeta `TravelRepository` e adiciona `travelRepository.getAll()` como 4º flow do `combine()` já existente (continua dentro do overload tipado de 4 flows — não precisou de nesting adicional). Novo campo `HomeUiState.travelsCount`. `HomeScreen` ganhou um 4º `StatCard` ("Viagens", `AppIcons.Luggage`) na mesma `Row` dos indicadores de Cartões/Salas/Voos — mesmo componente, mesmas dimensões, mesmo padrão visual dos outros três. Toque navega para a aba Minhas Viagens via `navigateTab(Screen.Travels.route)` (novo callback `onOpenTravels`, mesmo mecanismo de `onOpenFlights`). Atualiza automaticamente ao criar/excluir viagens, pois vem do mesmo `Flow` reativo do Room.

---

## 27. Renomeação para "Trip Control" (v2.0.0)

### Motivo

O app deixou de ser exclusivamente voltado a voos e salas VIP — com o módulo Minhas Viagens (seção 26), ele passou a gerenciar a viagem inteira (voos, hospedagens, aluguel de carro, outros transportes, cartões e salas VIP). O nome "Lounge Flight Control" não refletia mais o escopo real do produto.

### O que mudou

- `app_name` (nome exibido do app, launcher) e todas as strings de UI que citavam o nome antigo (tela "Sobre", header da Home, onboarding, aviso de atualização disponível) → "Trip Control", em `values/strings.xml` e `values-en/strings.xml`
- `rootProject.name` em `settings.gradle.kts` → "Trip Control" (nome do projeto Gradle, cosmético)
- Prefixo dos arquivos de backup (local e Google Drive) → `tripcontrol-backup-*` (ver seção 10.10/26.10 e nota de compatibilidade abaixo)
- `CHANGELOG.md`, `PRODUCT.md`, `HANDOFF.md`, `ROADMAP.md`, `KNOWN_ISSUES.md`, `TEST_CHECKLIST.md` — todas as menções ao nome antigo atualizadas

### O que **não** mudou (confirmado)

- `applicationId` / `namespace`: continua `com.dantweet.loungeflightcontrol`
- Estrutura de pacotes Kotlin (`com.dantweet.loungeflightcontrol.**`)
- Assinatura do app (debug e release)
- Configuração da Play Store (ficha do app na loja é atualizada manualmente pelo desenvolvedor, fora do escopo deste código)
- Ícone do launcher e demais assets visuais (ver seção 12)
- Deep link scheme (`loungeflightcontrol://flights`)

### Compatibilidade com a Play Store

Como `applicationId`, assinatura e estrutura de pacotes não mudaram, esta é uma atualização normal do **mesmo app já publicado** — não uma nova ficha/novo app. Usuários existentes recebem a atualização normalmente e todos os dados locais (Room, DataStore) e backups na nuvem permanecem válidos.

---

## 28. Melhorias de UX pós-v2.0.0 (ciclo 2): lista de Viagens, Bottom Nav, formulário e easter egg

Conjunto de 4 mudanças pontuais no branch `feature/post-1.1-improvements`, sem bump de `versionName`/`versionCode`, sem alteração de arquitetura e sem novas dependências.

### 28.1 Lista de Viagens dividida em 2 seções

`TravelsViewModel.kt` — `TravelsUiState` passou de `travels: List<TravelListItem>` para dois campos: `upcomingTravels` e `pastTravels` (mais `isEmpty` computado a partir dos dois). O `uiState` faz `travels.partition { it.endDate < today }` (comparação lexicográfica de string `"yyyy-MM-dd"`, mesmo padrão já usado em `FlightsViewModel`) e depois:
- `upcomingTravels = upcoming.sortedBy { it.startDate }` — viagem mais próxima primeiro.
- `pastTravels = past.sortedByDescending { it.endDate }` — viagem concluída mais recentemente primeiro.

`TravelsScreen.kt` renderiza `upcomingTravels` na `LazyColumn` normalmente e, só se `pastTravels.isNotEmpty()`, insere um `item` com `OverlineLabel(stringResource(R.string.travels_past_section_title))` seguido dos `items(pastTravels)` — reaproveita o mesmo `OverlineLabel` já usado nas seções de Configurações, e o `TravelCard` privado não foi tocado (layout do card 100% preservado, só mudou o agrupamento da lista).

**Seção expansível (melhoria pós-v2.0.0, ciclo 3):** a lista de "Viagens anteriores" deixou de ser sempre visível — o app não tem nenhum componente `ExpansionTile` pronto (Compose Material3 não oferece um equivalente nativo), então foi criado `PastTravelsHeader`, um `Row` clicável combinando o `OverlineLabel` existente com `AppIcons.ChevronDown`/`ChevronUp` (já usados em `FlightSettingsScreen.kt` para reordenar companhias), alternando um `var pastExpanded by remember { mutableStateOf(false) }` declarado no escopo de `TravelsScreen`. Os `items(state.pastTravels)` só entram na `LazyColumn` quando `pastExpanded == true`. Estado não persiste entre sessões nem entre re-entradas na tela (por design, conforme solicitado) — cada abertura da tela recomeça recolhida.

### 28.2 Bottom Navigation: reordenação + rename "Minhas Viagens" → "Viagens"

`BottomNavBar.kt` — a lista `items` (antes `Home, Salas, Voos, Viagens, Cartões`) foi reordenada para **`Home, Viagens, Voos, Salas, Cartões`**. Nenhuma outra lógica do componente (indicador/pill, cores, rotas) foi alterada.

Rename de string, escopo estritamente visual (rotas, nomes de classe/pacote e demais identificadores técnicos **não foram tocados**, por instrução explícita): `nav_travels`, `travels_title` e `backup_section_travels` mudaram de "Minhas Viagens"/"My Trips" para **"Viagens"/"Trips"** em `values/strings.xml` e `values-en/strings.xml`. `home_tab_travels` já dizia "Trips" em inglês desde uma melhoria anterior — o rename também alinhou esse ponto, corrigindo uma inconsistência pré-existente entre os dois locais em inglês. As únicas ocorrências remanescentes de "Minhas Viagens"/"My Trips" no código são comentários Kotlin/KDoc e comentários XML (não renderizados ao usuário), deixados intactos.

### 28.3 Formulário "Nova Viagem": rename de campos + padrão "Brasil"

`values/strings.xml` / `values-en/strings.xml`: `travel_field_destination_city` de "Cidade de destino"/"Destination city" para **"Cidade/Estado de destino"/"Destination city/state"**; `travel_field_state_country` de "Estado/País"/"State/Country" para **"País"/"Country"**. Nenhuma mudança em `TravelEditScreen.kt` foi necessária — os dois `AppTextField` já referenciavam esses ids de string.

`TravelEditViewModel.kt`: o `MutableStateFlow` inicial passou a receber `stateCountry = if (travelId == null) "Brasil" else ""` — só aplicado na criação de uma viagem nova (`travelId == null`); ao editar (`travelId != null`), o valor é sobrescrito normalmente pelo `current.stateCountry.orEmpty()` já carregado no `init { }` a partir do banco, preservando o comportamento anterior. O campo continua sendo texto livre — nenhuma lista fechada de países foi introduzida, o usuário pode apagar/editar "Brasil" livremente.

### 28.4 Easter egg: 7 toques em "Sobre" → animação do avião *(histórico — removido na v2.4.4, ver seção 49.5 para o Easter Egg atual)*

> **Status:** este Easter Egg foi **removido** na v2.4.4 — `PlaneCrossAnimation`/`SplashScreen` continuaram existindo, mas passaram a ser usados apenas como a animação oficial de saída do app (seção 49.2). Um Easter Egg **diferente** (7 toques em "Sobre", mas com animação de crossfade de ícone + decolagem, não a animação da splash) foi introduzido na v2.4.7 — seção 49.5. O restante desta subseção 28.4 é preservado como histórico do que existia entre a v2.0.0 e a v2.4.3.

Nova composable reutilizável **`ui/components/PlaneCrossAnimation.kt`**, extraída 1:1 da lógica que já existia em `SplashScreen.kt` (mesmo `LottieCompositionSpec.RawRes(R.raw.splash_plane_animation)`, `iterations = 1`, `speed = 1.5f`, mesmo `onFinished` disparado quando `progress == 1f`). `SplashScreen.kt` foi refatorada para delegar a ela (`Box` com background + `PlaneCrossAnimation(Modifier.fillMaxSize(), onFinished)`) — comportamento da splash inalterado, zero duplicação de lógica de animação.

`SettingsScreen.kt`: o `Row` do bloco "Sobre" (antes sem nenhum `clickable`) ganhou um `clickable` com um contador de toques em `remember { mutableStateOf(...) }` (`aboutTapCount` + `lastAboutTapAt`). A cada toque: se passaram mais de 2000ms desde o toque anterior, o contador reinicia em 1 (só conta toques **consecutivos**, dentro de um intervalo razoável); ao atingir 7, o contador zera e `showPlaneEasterEgg` vira `true`. O overlay é um terceiro filho do `Box` raiz da tela (mesmo padrão já usado para o `SnackbarHost`), renderizando `PlaneCrossAnimation(Modifier.fillMaxSize())` por cima do conteúdo; ao terminar (`onFinished`), `showPlaneEasterEgg` volta a `false` e o overlay desaparece — nenhum diálogo, nenhuma mensagem, nenhuma alteração de estado da tela além da sobreposição temporária do avião. O restante do bloco "Sobre" (ícone, nome do app, versão via `BuildConfig.VERSION_NAME`, copyright) não foi alterado.

---

## 29. Melhorias de UX pós-v2.0.0 (ciclo 3): categorias, observação no cabeçalho, timeline de voo, datas de hospedagem/carro

Conjunto de mudanças pontuais no branch `feature/post-1.1-improvements`, sem bump de `versionName`/`versionCode`, sem alteração de arquitetura e sem novas dependências.

### 29.1 Categorias da viagem

Novo enum **`domain/model/TravelCategory.kt`**: `WORK, LEISURE, FRIENDS, COUPLE, ALONE`, cada um com `@StringRes labelResId` (mesmo padrão de `AccentOption`/`FlightType`). O mesmo arquivo expõe `String.toTravelCategories()` e `Set<TravelCategory>.toTravelCategoriesString()` — persistência como lista separada por vírgula (`TravelEntity.categories: String = ""`, sem `TypeConverter` do Room, seguindo a convenção do projeto de não usar conversores customizados em nenhuma entidade existente).

Schema: `MIGRATION_16_17` (`ALTER TABLE travels ADD COLUMN categories TEXT NOT NULL DEFAULT ''`), `AppDatabase` v16→17, registrada em `AppModule.kt`. Compatível com backups antigos: `categories` ausente no JSON → `""` via valor default do `data class` + `ignoreUnknownKeys = true`.

UI de seleção: `CategoryTag` (novo composable público em `TravelFormComponents.kt`) replicava, na época, exatamente o visual "pill" da tag de tipo de voo (Ida/Volta/Conexão — `ShapeM`, fundo `primaryContainer`/`surface1`, borda `BorderThin`, texto `AppTextStyles.city`) do então `FlightFormSheet.kt`. **Nota (pós-v2.1.0, ver seção 36):** a tag de Ida/Volta/Conexão na timeline da viagem deixou de usar esse estilo "pill" — hoje é um `Text` discreto sem fundo/borda; `CategoryTag` continua com o visual original e continua sendo usada para as categorias da viagem (Trabalho/Lazer/etc.), com `onClick` nulável (permite uso como chip somente-leitura no detalhe) e é organizada num `FlowRow` (`ExperimentalLayoutApi`, mesma API já usada em `SalaEditScreen.kt`/`CardsScreen.kt`) em vez do `Row` de seleção única dos voos — permite nenhuma, uma ou várias categorias marcadas, sem limite, com quebra automática de linha e sem rolagem horizontal (tags nunca encolhem, pois usam o mesmo `padding` fixo do componente original). `TravelEditScreen.kt` posiciona o campo "Categorias" logo abaixo de "Descrição". `TravelEditViewModel.toggleCategory()` adiciona/remove do `Set<TravelCategory>` do estado; `save()` serializa via `toTravelCategoriesString()`.

Exibição: `TravelDetailScreen.kt`'s `TravelHeader` recebe `categories: List<TravelCategory>` (de `travel.categories.toTravelCategories()`) e renderiza um `FlowRow` de `CategoryTag(selected = true, onClick = null)` logo abaixo da linha de indicadores (✈/🚌/🚆/⛴️/🏨/🚗) — a seção inteira não é composta quando a lista está vazia (`if (categories.isNotEmpty())`).

### 29.2 Observação no cabeçalho da viagem

`TravelHeader` ganhou o parâmetro `description: String?` (de `travel.description`, campo que já existia no cadastro desde o lançamento do módulo). Renderizado como `Text` logo abaixo da linha de período, só quando `!description.isNullOrBlank()`, com `maxLines = 1` e `overflow = TextOverflow.Ellipsis` — mesmo padrão de truncamento já usado em `TravelCard`/`RowItem` no restante do app.

### 29.3 Nome do voo na timeline: "CIA, VOO 1234"

`timelineDisplayInfo()` em `TravelDetailScreen.kt`: o `title` do `FlightItem` deixou de ser só `flight.flightNumber` e passou a usar a nova string `travel_timeline_flight_title` (`"%1$s, VOO %2$s"` / `"%1$s, FLIGHT %2$s"`), preenchida com `(item.flightWithAirline.airline?.name ?: flight.airlineIata).uppercase()` e `flight.flightNumber` — reaproveita o campo `AirlineEntity.name` já carregado pelo `combine()` existente em `TravelDetailViewModel` (nenhuma nova consulta), com fallback para o código IATA quando a companhia não está cadastrada (voo com IATA custom/manual). O `Text` do título já tinha `maxLines = 1`/`TextOverflow.Ellipsis` desde o lançamento do módulo, então nomes de companhia longos truncam graciosamente sem mudança adicional.

### 29.4 Hospedagem e aluguel de carro: check-out/devolução também vêm da viagem

Antes, `TravelLodgingFormSheet`/`TravelCarRentalFormSheet` recebiam um único `defaultDate` (a Data Inicial da viagem) usado tanto no campo de início quanto no de fim. Os parâmetros foram renomeados e duplicados: `TravelLodgingFormSheet(defaultCheckInDate, defaultCheckOutDate)` e `TravelCarRentalFormSheet(defaultPickupDate, defaultReturnDate)`. `TravelDetailScreen.kt`, ao abrir os sheets em modo de criação, agora passa `it.startDate`/`it.endDate` da viagem para os dois parâmetros correspondentes. Em modo de edição (`editing != null`), o comportamento é idêntico ao anterior: `editing?.checkInDate ?: default...` sempre resolve para o valor já salvo, já que `editing` nunca é nulo nesse fluxo — nenhuma mudança de comportamento na edição.

### 29.5 Título da tela de Voos

`flights_title` (usada só pelo `AppTopBar` de `FlightsScreen.kt`, string independente de `nav_flights`) mudou de "Meus Voos"/"My Flights" para **"Meus Voos Ativos"/"My Active Flights"**. O rótulo da Bottom Navigation (`nav_flights` = "Voos") não foi tocado.

### 29.6 Fonte do nome da viagem

Novo estilo `AppTextStyles.travelName` (`Typography.kt`) — mesmo `fontWeight = W800`/`letterSpacing = 2.0.sp` do `tripCode` já existente, `fontSize` reduzido de 28sp para 24sp. Criado como estilo separado (não uma edição do `tripCode`) porque `tripCode` também é usado pelos códigos IATA gigantes do `NextFlightCard` na Home (`HomeScreen.kt`) — alterá-lo ali mudaria a Home, fora do escopo pedido. `TravelCard` em `TravelsScreen.kt` passou a usar `travelName` em vez de `tripCode`; peso, cor e alinhamento do texto permanecem idênticos.

---

## 30. Melhorias de UX pós-v2.0.0 (ciclo 4a): voos ativos ↔ viagem desacoplados, outros transportes/hospedagem ampliados

### 30.1 "Vincular voo existente" só lista voos ativos

Nova extensão `FlightEntity.isActive()` (`data/local/entity/FlightEntity.kt`): `date >= LocalDate.now().toString() && !hiddenFromActive` — **fonte única** da regra "ativo", usada tanto por `FlightsViewModel.uiState` (lista de "Voos Ativos") quanto por `TravelDetailViewModel.flightSplitFlow` (`linkable = allFlights.filter { it.flight.id !in linkedIdSet && it.flight.isActive() }`). Nenhuma lógica duplicada.

### 30.2 Voos Ativos × histórico da viagem — desacoplados

Novo campo `FlightEntity.hiddenFromActive: Boolean = false` (`MIGRATION_17_18`, `AppDatabase` v17→18): permite remover um voo da lista operacional **sem apagar o registro**, preservando seus dados para qualquer viagem à qual esteja vinculado.

`FlightsViewModel.deleteFlight(flightId)`: antes de excluir, consulta `TravelRepository.isFlightLinked(flightId)` (nova query `TravelDao.isFlightLinked` — `SELECT EXISTS(...)` em `travel_flight`). Se vinculado a alguma viagem → **soft delete**: `flightRepository.update(flight.copy(hiddenFromActive = true))`, o voo desaparece de "Voos Ativos" mas continua existindo (e aparecendo normalmente) na timeline de qualquer viagem vinculada. Se não vinculado a nenhuma → exclusão normal (`flightRepository.delete`), sem mudança de comportamento.

Exclusão **de dentro de uma viagem** virou uma ação distinta: `FlightFormScreen` (antes `FlightFormSheet`) tem um parâmetro opcional `onRemoveFromTravel: (() -> Unit)?` — quando presente (só quando a tela é aberta a partir de `TravelDetailScreen`, via `Screen.FlightForm.createRoute(travelId = ...)`, ver seção 36), mostra um botão "Remover desta viagem" que chama `TravelDetailViewModel.unlinkFlight(flightId)` (novo método, delega para `TravelRepository.unlinkFlight` — já existente, só não estava exposto na tela). Isso só apaga o cross-ref `travel_flight` daquela viagem específica — o voo, seu cadastro em "Voos Ativos" e o vínculo com outras viagens permanecem intactos. `FlightsScreen` (aba Voos) navega sem `travelId`, então continua sem esse botão — comportamento inalterado ali.

`FlightDao.deleteExpired()` (dead code, não chamado em lugar nenhum desde melhoria anterior) foi endurecido defensivamente: `WHERE date < :today AND id NOT IN (SELECT flightId FROM travel_flight)` — se uma rotina de limpeza automática for reintroduzida no futuro, nunca vai apagar um voo vinculado a uma viagem.

### 30.3 Outros transportes: 6 tipos

`OtherTransportType` (`TravelTransportFormSheet.kt`) ganhou `HELICOPTER, WALK, HORSE` além de `BUS, TRAIN, BOAT` — seletor migrado de `Row` para `FlowRow` (mesmo padrão de Categorias, seção 29.1) para não estourar a tela com 6 opções. `AppIcons.Helicopter`/`Walk`/`Horse` (ver 30.5), `transportTypeIcon()` em `TravelDetailScreen.kt` (fonte única de ícone por tipo) estendida com os 3 novos casos. `TravelDetailUiState` ganhou `helicopterCount`/`walkCount`/`horseCount`, computados no mesmo `combine()` já existente.

### 30.4 Tipos de hospedagem: 6 opções

`LodgingType` (`TravelLodgingFormSheet.kt`): `HOTEL, AIRBNB, POUSADA, HOSTEL, MOTEL, CASA_OUTROS` — também migrado para `FlowRow`. Como `HOTEL`/`AIRBNB`/`HOSTEL` mantiveram o mesmo nome de enum, registros salvos antes desta mudança continuam resolvendo corretamente (`LodgingType.entries.firstOrNull { it.name == t }`) — nenhuma migração de dados necessária.

### 30.5 Ícones de transporte revisados

`AppIcons.Helicopter` trocado de `Icons.Rounded.AirplanemodeActive` para `Icons.Rounded.Airlines`; `AppIcons.Horse` trocado de `Icons.Rounded.Pets` (lido como "pet doméstico", não "cavalo") para `Icons.Rounded.Terrain`. Material Icons Extended não tem glifo literal de helicóptero/cavalo — comentário no código documenta a limitação e a escolha do substituto mais neutro/apropriado disponível.

### 30.6 Indicadores do cabeçalho: só aparecem quando > 0

`TravelHeader` (`TravelDetailScreen.kt`): antes, ✈/🏨/🚗 sempre apareciam (mesmo com contador zerado) e só os 3 tipos de transporte originais já eram condicionais. Unificado — **todo** `IndicatorChip` (voos, hospedagens, carros e os 6 tipos de transporte) agora só é composto quando seu contador é `> 0`.

---

## 31. Melhorias de UX pós-v2.0.0 (ciclo 4b): exibição de voos, categorias, exit-dialog, título, Home, backup em nuvem inteligente

### 31.1 Exibição padronizada de voos: "Companhia - Voo 1234"

Nova extensão `String.toTitleCasePt()` (`domain/util/FlightDisplay.kt`) — Title Case locale-aware (`Locale("pt","BR")`) preservando acentos (ex.: "GOL LINHAS AÉREAS" → "Gol Linhas Aéreas"). String `travel_timeline_flight_title` alterada de `"%1$s, VOO %2$s"` para **`"%1$s - Voo %2$s"`** (`"%1$s - Flight %2$s"` em inglês). Aplicada em dois lugares — `TravelDetailScreen.kt`'s `timelineDisplayInfo()` (era `.uppercase()`, virou `.toTitleCasePt()`) e `TravelFlightLinkPicker.kt`'s `FlightRow` (antes mostrava só `"{IATA} {flightNumber}"`, agora usa a mesma string/formatação) — nenhuma lógica duplicada, mesma fonte (`item.airline?.name ?: flight.airlineIata`).

### 31.2 Categorias da viagem reordenadas

`TravelCategory` (`domain/model/TravelCategory.kt`): ordem de declaração do enum mudou para `FRIENDS, COUPLE, LEISURE, ALONE, WORK` (Amigos, Casal, Lazer, Sozinho, Trabalho). Como a persistência é por `.name` (nunca por ordinal — ver `String.toTravelCategories()`), reordenar a declaração não afeta nenhum dado já salvo; `TravelEditScreen`/`TravelDetailScreen` iteram `TravelCategory.entries`, então ambos passaram a refletir a nova ordem automaticamente, sem tocar em nenhuma tela.

### 31.3 Diálogo "Deseja sair sem salvar?" — fix do `BackHandler`

`FlightFormSheet.kt` (histórico — este arquivo foi substituído por `FlightFormScreen.kt` pós-v2.1.0, que herda o mesmo `BackHandler` condicional descrito aqui, ver seção 36): `BackHandler { handleDismiss() }` (incondicional) virou `BackHandler(enabled = hasUnsavedChangesState.value) { showExitDialog = true }` — mesmo padrão já usado (e correto) em `TravelEditScreen.kt`. Quando não há alterações não salvas, o `BackHandler` agora fica **desabilitado**, deixando o comportamento padrão do sistema/`ModalBottomSheet` fechar o formulário diretamente, em vez de uma interceptação manual concorrendo com o mecanismo interno do `ModalBottomSheet` (`confirmValueChange`/`onDismissRequest`, que já cobre gesto de arrastar/tocar fora). Corrige o caso relatado — abrir "Viagem → Adicionar Transporte → Novo Voo" e voltar, onde "Cancelar" no diálogo de confirmação podia deixar a navegação num estado inconsistente.

### 31.4 Título da tela de Voos

`flights_title`: "Meus Voos Ativos" → **"Voos Ativos"** — só o texto; rota, busca e rótulo da bottom nav inalterados.

### 31.5 Home: ordem dos cards estatísticos

`HomeScreen.kt`: `Row` de `StatCard`s reordenada de Cartões/Salas/Voos/Viagens para **Viagens/Voos/Salas/Cartões** — só a ordem das 4 chamadas trocou de lugar; nenhum parâmetro, ícone, cor ou cálculo de contagem foi tocado.

### 31.6 Accent Color em Viagens e Voos Ativos — auditoria, sem mudança de código

Verificado ponto a ponto: `AppTopBar` (ícone do título), `PrimaryButton`/`SecondaryButton`, `AppTextField` (cursor), `IndicatorChip`, `CategoryTag`, e os elementos interativos de `FlightsScreen`/`FlightRow` (badge de check-in, ícones de editar/excluir) já usam `MaterialTheme.colorScheme.primary` em ambas as telas — exatamente os mesmos componentes compartilhados usados por Cartões/Salas/Programas. `MaterialTheme.colorScheme.primary` é derivado do Accent Color escolhido em Configurações via `SalasVipTheme(accentColor = ...)` (`Theme.kt`), então qualquer troca de cor já se propaga automaticamente. O gradiente fixo do card "Próximo Voo" (`TripGradient1/2/3`) é intencionalmente independente do accent, igual ao card equivalente da Home — não é um ponto de integração, é identidade visual fixa do app. Nenhuma alteração de código foi necessária.

### 31.7 Backup em nuvem "inteligente"

Reescrita de `AutoBackupScheduler.kt` (ver também seção 10, tabela de componentes). Antes: qualquer mudança (Room `InvalidationTracker` ou DataStore de configurações) entrava direto num `.debounce(15_000)` que chamava `cloudBackupManager.backupNow()` ao final da pausa — ou seja, ainda enviava um upload a cada pequena rajada de edições isolada, só coalescendo mudanças muito próximas no tempo.

Novo fluxo:
- Toda mudança (mesmo fluxo `merge(dbChanges, settingsChanges)` de antes, agora também observando as 5 tabelas do módulo Viagens — `travels`, `travel_flight`, `travel_other_transport`, `travel_lodging`, `travel_car_rental`, que antes não disparavam `AutoBackupScheduler` nenhum) marca `CloudBackupPreferences.setPendingBackup(true)` **imediatamente**, num `collect` separado do debounce.
- Um segundo `collect`, agora com `.debounce(5 * 60 * 1000L)` (5 minutos, era 15s), dispara `cloudBackupManager.backupNow()` quando a "rajada" de mudanças cessa — cada nova mudança reinicia a contagem por construção do próprio operador `.debounce()`. Antes de fazer upload, reconfirma `prefs.pendingBackup.first()` — se um backup manual já rodou nesse meio-tempo (e já limpou a flag), pula o upload automático redundante.
- `AutoBackupScheduler` passou a implementar `DefaultLifecycleObserver` e se registra em `ProcessLifecycleOwner.get().lifecycle` (novo `implementation("androidx.lifecycle:lifecycle-process:2.8.7")` em `app/build.gradle.kts`, mesma versão já usada pelas outras dependências de `lifecycle-*`). `onStop()` — chamado quando o app inteiro vai para segundo plano — dispara `backupNow()` imediatamente se ainda houver `pendingBackup = true`, sem esperar o resto da janela de 5 minutos.
- Ações manuais ("Backup na Nuvem" em Configurações, `SettingsViewModel.backupToCloud()`) já chamavam `cloudBackupManager.backupNow()` diretamente, fora do fluxo de debounce — continuam funcionando exatamente como antes, sem qualquer mudança.

**Sem mudanças em:** `BackupManager` (mesmo JSON, mesmas seções), `DriveBackupService` (mesma App Data Folder, mesma poda para os 3 backups mais recentes em `pruneOldBackups`/`MAX_BACKUPS = 3`), backup/exportação local (`SettingsViewModel.exportJson`/`importBackup`, inalterados).

**Arquitetura pronta para UI futura:** `CloudBackupPreferences.pendingBackup`/`lastBackupAt` já existiam antes desta mudança e continuam sendo exatamente os dois valores que uma futura tela "Última sincronização"/"Alterações pendentes" precisaria expor — nenhum novo estado foi criado, nenhuma UI nova foi implementada nesta rodada.

---

## 32. "A pé", "A cavalo" e "Helicóptero" removidos da seleção de Outro Transporte (ciclo 5)

`TravelTransportFormSheet.kt` — só a **interface de seleção** foi alterada; nada no schema/enum/lógica de exibição mudou, por instrução explícita.

Novo `private val SELECTABLE_TRANSPORT_TYPES = listOf(BUS, TRAIN, BOAT)`. O `FlowRow` de tags do campo "Tipo" passou a iterar sobre `SELECTABLE_TRANSPORT_TYPES + listOfNotNull(type.takeIf { it !in SELECTABLE_TRANSPORT_TYPES })` em vez de `OtherTransportType.entries` — ou seja, sempre oferece os 3 tipos selecionáveis e, **só quando o item sendo editado já tem um dos 3 tipos removidos**, adiciona esse tipo ao final da lista de tags (mostrado como selecionado, mas sem nenhum outro tipo removido aparecer como alternativa). Isso preserva a compatibilidade exigida: um registro antigo com `type = "WALK"`/`"HORSE"`/`"HELICOPTER"` continua abrindo para edição com o tipo correto pré-selecionado e visível, mas o usuário não consegue mais *escolher* esses 3 tipos para um item novo ou ao trocar o tipo de um item existente.

**Intencionalmente inalterado** (a pedido explícito, "não alterar... exceto se estritamente necessário para ocultar da interface"):
- `OtherTransportType` enum continua com os 6 valores (`BUS, TRAIN, BOAT, HELICOPTER, WALK, HORSE`) — nenhum removido, nenhuma migração de schema.
- `transportTypeIcon()` em `TravelDetailScreen.kt` (fonte única de ícone por tipo) continua resolvendo os 3 tipos removidos normalmente — a timeline e os indicadores do cabeçalho da viagem continuam mostrando esses itens com ícone e contador corretos quando já existem na base.
- `TravelDetailUiState.helicopterCount`/`walkCount`/`horseCount` inalterados — se um item desses tipos já existir numa viagem, o indicador correspondente no cabeçalho continua aparecendo normalmente (sujeito à regra "só aparece quando > 0" já existente, seção 30.6).
- Strings `travel_transport_type_helicopter`/`_walk`/`_horse` mantidas (ainda usadas pelo `labels` map ao exibir o tipo de um registro existente).

---

## 33. "Outro" em Tipo de Transporte; "Motel"/"Casa dos outros" removidos da seleção de Tipo de Hospedagem (ciclo 5)

### 33.1 Tipo de Transporte: opção "Outro"

`OtherTransportType` ganhou o valor `OTHER` (enum agora: `BUS, TRAIN, BOAT, HELICOPTER, WALK, HORSE, OTHER`). Diferente da remoção da seção 32, esta é uma opção **nova e permanentemente selecionável** — `SELECTABLE_TRANSPORT_TYPES` passou a incluir `OTHER` junto de `BUS, TRAIN, BOAT`. `AppIcons.Commute` (`Icons.Rounded.Commute`, já existia no design system mas nunca tinha sido usado em lugar nenhum) foi adotado como ícone de "Outro" — `transportTypeIcon()` em `TravelDetailScreen.kt` ganhou o case `"OTHER" -> AppIcons.Commute`.

Seguindo o mesmo padrão já estabelecido para os demais tipos de transporte (Helicóptero/A pé/A cavalo, seção 30.3/30.6): novo `TravelDetailUiState.otherTransportCount` (calculado em `TravelDetailViewModel` como `transports.count { it.type == "OTHER" }`), novo parâmetro `otherTransportCount` em `TravelHeader`, e um `IndicatorChip` próprio no cabeçalho da viagem, condicionado a `> 0` como todos os outros. Item salvo com tipo "Outro" aparece na timeline normalmente (`timelineDisplayInfo()` já resolve o ícone via `transportTypeIcon()`, sem mudança adicional).

### 33.2 Tipo de Hospedagem: "Motel" e "Casa dos outros" removidos da seleção, "Outro" adicionado

`LodgingType` ganhou o valor `OUTRO` (enum agora: `HOTEL, AIRBNB, POUSADA, HOSTEL, MOTEL, CASA_OUTROS, OUTRO`) — `MOTEL`/`CASA_OUTROS` **permanecem no enum** (não removidos) para compatibilidade. Novo `SELECTABLE_LODGING_TYPES = listOf(HOTEL, AIRBNB, POUSADA, HOSTEL, OUTRO)` — exclui `MOTEL`/`CASA_OUTROS` da lista oferecida. Mesmo padrão de compatibilidade já usado em `TravelTransportFormSheet.kt` (seção 32): o `FlowRow` itera `SELECTABLE_LODGING_TYPES + listOfNotNull(type.takeIf { it !in SELECTABLE_LODGING_TYPES })`, então uma hospedagem já salva como Motel/Casa dos outros continua abrindo para edição com o tipo correto selecionado e visível, sem oferecer o outro tipo removido como alternativa.

Hospedagem não tem indicador por tipo no cabeçalho da viagem (só `lodgingCount` agregado) — diferente do módulo de transporte, então nenhuma mudança adicional de estado/UI foi necessária além do seletor.

**Strings novas:** `travel_transport_type_other`/`travel_lodging_type_other` ("Outro"/"Other"). `travel_lodging_type_motel`/`_casa_outros` mantidas (ainda usadas pelo `labels` map ao exibir o tipo de um registro existente).

---

## 34. Fix: indicador de progresso da restauração de backup na nuvem (v2.1.0)

### Causa raiz

`SettingsViewModel.kt` tinha um único `MutableStateFlow<Boolean>` (`_cloudBusy`, exposto em `CloudBackupUiState.busy`) compartilhado entre `backupToCloud()`, `openRestorePicker()` e `restoreSelectedBackup()`. `SettingsScreen.kt`, porém, só sabia renderizar esse estado no `RowItem` de **"Backup na Nuvem"** (texto "Enviando backup…" + `CircularProgressIndicator` no `trailing`) — o `RowItem` de **"Restaurar da Nuvem"** só usava `cloudState.busy` para desabilitar o `onClick`, sem nenhum feedback visual próprio. Resultado: iniciar uma restauração acionava a UI de "carregando" do botão errado (Backup), enquanto o botão que realmente estava processando (Restaurar) ficava parado.

### Correção

`CloudBackupUiState.busy: Boolean` foi substituído por dois campos — `backupBusy: Boolean` e `restoreBusy: Boolean` — mais uma propriedade computada `busy get() = backupBusy || restoreBusy` (mantida para os pontos que precisam saber "alguma operação de nuvem está rodando", sem se importar qual). No `SettingsViewModel`, `_cloudBusy` virou dois `MutableStateFlow`s (`_backupBusy`, `_restoreBusy`), pré-combinados numa `cloudBusyFlow` privada (mesmo padrão de pré-combinar flows já usado em `AutoBackupScheduler`/`TravelDetailViewModel` para não estourar o overload típado de 5 flows do `combine()`).

`backupToCloud()` só liga/desliga `_backupBusy`; `openRestorePicker()`/`restoreSelectedBackup()` só ligam/desligam `_restoreBusy`. A exclusão mútua entre as duas operações (nunca iniciar uma enquanto a outra roda) foi **preservada exatamente como estava antes** — cada uma das três funções ainda começa com um guard `if (anyCloudOpBusy()) return`, onde `anyCloudOpBusy() = _backupBusy.value || _restoreBusy.value` substitui o antigo `if (_cloudBusy.value) return`. Ou seja: a lógica de quando uma operação pode rodar não mudou — só qual flag reflete visualmente qual botão.

`SettingsScreen.kt`: o `RowItem` de "Backup na Nuvem" passou a usar `cloudState.backupBusy` (em vez de `cloudState.busy`) para o texto e o spinner. O `RowItem` de "Restaurar da Nuvem" ganhou a mesma estrutura condicional — `cloudState.restoreBusy` alterna entre `stringResource(R.string.cloud_restore_sub)` (texto normal) e a nova string `cloud_restore_in_progress` ("Restaurando da Nuvem…"/"Restoring from Cloud…"), com o mesmo `CircularProgressIndicator` do botão de backup no lugar do `Chevron()` enquanto ativo. O `onClick` de ambos os botões continua gated por `cloudState.busy` (o computed, "alguma operação rodando") — preserva o comportamento de bloquear duplo-clique em qualquer um dos dois enquanto o outro está ativo.

**Nenhuma mudança na lógica de backup/restauração em si** — `CloudBackupManager`, `BackupManager`, `DriveBackupService` e o fluxo de consentimento do Drive não foram tocados.

---

## 35. Atualização de versão (v2.1.0)

`app/build.gradle.kts`: `versionCode` 10 → **11**, `versionName` "2.0.0" → **"2.1.0"**. Nenhum outro arquivo tem a versão hardcoded — a tela "Sobre" (`SettingsScreen.kt`) já lê `BuildConfig.VERSION_NAME` dinamicamente (`"v${BuildConfig.VERSION_NAME}"`), então passou a exibir "v2.1.0" automaticamente, sem qualquer mudança de código.

---

## 36. Melhorias pós-v2.1.0 (v2.1.1 e v2.1.2)

Conjunto de melhorias entregues em duas versões consecutivas, sem alteração de arquitetura.

### 36.1 Cadastro de voo: `FlightFormSheet` → `FlightFormScreen` (tela completa)

O `ModalBottomSheet` de cadastro/edição de voo (`FlightFormSheet.kt`) foi substituído por uma tela completa (`FlightFormScreen.kt`), navegável via nova rota `Screen.FlightForm` (`"flightForm?flightId={flightId}&travelId={travelId}"`). Toda a lógica de validação, integração com a API, agendamento de notificações e persistência permanece em `FlightsViewModel`, inalterada — só o container visual mudou (mesmo padrão de `AppTopBar` + botão Salvar fixo no rodapé já usado em `TravelEditScreen`/`CardEditScreen`).

**Compartilhamento de ViewModel entre telas:** `AppNavGraph.kt` resolve o `FlightsViewModel` da rota `FlightForm` via `hiltViewModel(navController.getBackStackEntry(parentRoute))`, onde `parentRoute` é `Screen.Flights.route` (aba Voos) ou `Screen.TravelDetail.createRoute(travelId)` (quando aberto de dentro de uma viagem) — a mesma instância já usada pela tela de origem, preservando o `openAddForm()`/`openEditForm()` chamado antes de navegar. Quando aberto a partir de uma viagem, também resolve o `TravelDetailViewModel` da mesma forma para vincular (`linkFlight`) ou desvincular (`unlinkFlight`, via `onRemoveFromTravel`) o voo ao salvar/remover.

Proteção contra perda de dados reaproveita o mesmo padrão (`BackHandler(enabled = hasUnsavedChanges)` + diálogo de confirmação) já usado nos demais formulários de tela completa.

### 36.2 Horário de chegada — voos e Outros Transportes

- **`FlightEntity.arrivalTimeLocal: String? = null`** (migration 19→20). Preenchido automaticamente pela API de busca quando disponível (`FlightLookupResult.arrivalTimeLocal`, parseado defensivamente em `CloudRunFlightProvider.kt` — o backend Cloud Run, fora deste repositório, só passou a enviar esse campo depois; ver `KNOWN_ISSUES.md` ISSUE-012 para um bug conhecido de parsing quando o valor vem `null`), editável manualmente no mesmo seletor de horário do campo de partida. `null` para voos cadastrados antes dessa versão.
- **`TravelOtherTransportEntity.arrivalTime: String? = null`** (migration 20→21) — mesmo campo e comportamento, agora também no cadastro de Outros Transportes (`TravelTransportFormSheet.kt`).
- **Timeline** (`TravelDetailScreen.kt`, `timelineDisplayInfo()`): quando o horário de chegada existe, o card exibe `partida → chegada`; quando não existe, mostra só a partida — mesma lógica reaproveitada para `FlightItem` e `TransportItem` (nenhum código duplicado, ambos passam pela mesma função e pelo mesmo `TimelineItemRow`).

### 36.3 Timeline: tag de classificação discreta + rotação de ícone + ano no cabeçalho do dia

- **Tag Ida/Volta/Conexão**: deixou de usar o estilo "pill" (`CategoryTag`, fundo + borda) e passou a ser um `Text` simples (`AppTextStyles.tripBadge`, cor `onSurfaceVariant`), posicionado numa `Column` abaixo do horário, à direita do card — sem alterar horários, companhia, origem/destino, ícones ou o restante do layout.
- **Rotação do ícone**: o ícone do card (avião ou meio de transporte) gira conforme a classificação — função privada `FlightType.iconRotationDegrees()` em `TravelDetailScreen.kt` (Ida = 0°, Volta = 180°, Conexão = 90°), aplicada via `Modifier.rotate()` no único `Icon()` do círculo da timeline. Mesmo ícone Material de sempre — nenhum recurso gráfico novo; tamanho, cor, padding e posicionamento inalterados. Reaproveitada tanto para `FlightItem` quanto para `TransportItem`.
- **Ano no cabeçalho do dia**: `formatDayHeader()` passou de `"${dia} ${MÊS}"` para `"${dia} ${MÊS} ${ano}"` (ex.: "3 FEV." → "3 FEV. 2027") — mesma fonte/tamanho/localização, sem alterar a ordenação cronológica (que já usa a data ISO, não a string formatada).

### 36.4 Autocomplete: fonte de dados ampliada (sem alterar a infraestrutura existente)

`AutocompleteRepository.search()` passou a combinar o histórico dedicado (`AutocompleteDao`, tabela `autocomplete_entries`) com valores já existentes nos próprios dados do app: cidades de `TravelEntity.destinationCity` e `TravelOtherTransportEntity.origin/destination` (categoria `CITY`), nomes de `TravelLodgingEntity.name` (`LODGING_NAME`), `TravelCarRentalEntity.agency` (`CAR_RENTAL_AGENCY`) e `TravelOtherTransportEntity.company` (`TRANSPORT_COMPANY`) — deduplicado por valor normalizado (case/acento-insensitive), sem alterar `AutocompleteEntity`, `AutocompleteDao`, `AutocompleteViewModel` nem o composable `AutocompleteTextField`. Como a busca lê os dados diretamente das tabelas (não de um cache), sugestões aparecem imediatamente após uma importação/restauração de backup.

### 36.5 Avisos antes de excluir dados vinculados

- **Companhia aérea personalizada**: `FlightSettingsScreen.kt` conta voos vinculados (`FlightRepository.countByAirline`) antes de excluir e exibe um aviso informando quantos voos serão afetados (continuam existindo, só passam a exibir o IATA em vez do nome). Não bloqueia a exclusão, apenas informa.
- **Cartão**: `CardDeleteDialog.kt` (novo composable compartilhado por `CardsScreen.kt` e `CardEditScreen.kt`) mostra a contagem de benefícios e utilizações que serão apagados permanentemente junto com o cartão.
- **Remoção de programa durante edição do cartão**: `CardEditViewModel.kt` verifica, antes de salvar, se algum programa desmarcado tem utilizações registradas; em caso positivo, pausa o save e expõe um `removalWarning` que a tela usa para pedir confirmação — se o usuário cancelar, o programa volta a ficar marcado no estado.

### 36.6 Configuração de API de voos removida da interface + restrição de edição de companhias padrão

`FlightSettingsScreen.kt` deixou de ter qualquer seção de seleção de provider ou chave de API personalizada — a API é gerenciada exclusivamente pelo desenvolvedor. Companhias aéreas padrão (seed, `isCustom = false`) tiveram nome e código IATA travados como somente leitura e perderam a opção de exclusão da lista; companhias criadas pelo usuário continuam totalmente editáveis/excluíveis. O item "Configurações de Voos" também voltou a aparecer no menu de Configurações (ver seção 22, nota em "SettingsScreen — Flight Settings oculto da UI"), com o subtítulo alterado para "Companhias aéreas e notificações de voos".

### 36.7 Atualização de versão (v2.1.1 e v2.1.2)

`app/build.gradle.kts`: `versionCode` 11 → 12 → **13**, `versionName` "2.1.0" → "2.1.1" → **"2.1.2"**. Nenhuma outra constante de versão no código — a tela "Sobre" continua lendo `BuildConfig.VERSION_NAME` dinamicamente.

---

## 37. Melhorias e correções pós-v2.1.2 (v2.1.3)

Conjunto de melhorias entregues em v2.1.3, sem alteração de arquitetura, mais 5 correções de bugs encontrados durante a mesma leva de trabalho (nenhuma delas justificou bump de versão separado).

### 37.1 Múltiplos destinos por viagem

Nova entidade `TravelDestinationEntity` (tabela `travel_destination`, migration 21→22, FK `travelId` → `travels` CASCADE) e `TravelDestinationDao`/`TravelDestinationRepository` (mesmo padrão fino de repositório dos demais). **O destino principal continua 100% em `TravelEntity.destinationCity`/`stateCountry`, inalterado** — os destinos extras são estritamente aditivos, tanto no schema Room quanto no JSON de backup (`BackupData.travelDestinations`, chave nova, backups antigos decodificam para lista vazia via `ignoreUnknownKeys`). UI: `TravelEditScreen.kt` ganhou uma lista de blocos (cidade com autocomplete `CITY` + estado/país pré-preenchido com "Brasil") abaixo do destino principal, com botão "+ DESTINO" para adicionar e um ícone de lixeira por bloco para remover. `TravelEditViewModel.save()` persiste a lista inteira via `TravelDestinationDao.replaceForTravel()` (`@Transaction`: delete por `travelId` + insertAll), reaproveitando o padrão de "substituir todos os filhos" já implícito no fluxo de edição.

### 37.2 Hospedagem: cidade e estado/país

`TravelLodgingEntity` ganhou `city: String? = null` e `stateCountry: String? = null` (migration 22→23, colunas nulas — retrocompatível, registros antigos ficam com `null`). `TravelLodgingFormSheet.kt` ganhou os dois campos logo abaixo do nome, pré-preenchidos (só em modo de criação) com o destino principal da viagem (`TravelDetailScreen.kt` já tinha `travel.destinationCity`/`stateCountry` em escopo no closure que abre o sheet).

### 37.3 Seletor de intervalo de datas único (Material 3 `DateRangePicker`)

Novo componente compartilhado `ui/components/DateRangePickerDialog.kt` (`AppDateRangePickerDialog`), usando o `DateRangePicker` nativo do Material3 (sem dependência nova) dentro do mesmo container `DatePickerDialog` já usado no app. Substituiu 3 pares de `DatePickerDialog` quase idênticos (um em `TravelEditScreen.kt`, um em `TravelLodgingFormSheet.kt`, um em `TravelCarRentalFormSheet.kt` — cada um com sua própria cópia de `rememberDatePickerState`/`SelectableDates`), que foram removidos. O componente aceita `minDate`/`maxDate` opcionais, usados pela validação de período da viagem (37.4). Correção de UI aplicada na mesma leva: o `headline` (resumo de datas no topo do dialog) foi customizado para renderizar início/fim em duas linhas com `titleMedium` em vez do estilo padrão do Material3 (que quebrava em várias linhas com o formato de data localizado em pt-BR) — usa o mesmo `DatePickerDefaults.dateFormatter()` do componente, não uma formatação nova.

### 37.4 Validação de datas dentro do período da viagem

`TravelTransportFormSheet.kt`, `TravelLodgingFormSheet.kt` e `TravelCarRentalFormSheet.kt` passaram a receber `travelStartDate`/`travelEndDate` (não-nulos, já disponíveis no closure de `TravelDetailScreen.kt`) e aplicam esse intervalo como `minDate`/`maxDate` no seletor de data, além de uma checagem equivalente em `canSave`. Para voos, `FlightFormState` ganhou `travelStartDate`/`travelEndDate` **opcionais** (`String? = null`) — só preenchidos quando `openAddForm`/`openEditForm` são chamados a partir de `TravelDetailScreen.kt`; fora desse contexto (aba "Voos Ativos"), continuam `null` e o comportamento permanece sem restrição, como antes (voos passados continuam permitidos — ver seção 26/LIM-005). Mensagem de erro inline reaproveita o mesmo padrão visual já usado para "data final antes da inicial".

### 37.5 Categoria "Família"

`TravelCategory.FAMILY` adicionada ao enum (persistência por `.name`, não por posição — aditivo, sem migration necessária). Duas novas strings (`travel_category_family`).

### 37.6 Outras mudanças de UI

- **Autocomplete limitado a 3 sugestões visíveis**: `AutocompleteTextField.kt` ganhou `Modifier.heightIn(max = 144.dp)` no `DropdownMenu` (3 × altura padrão de `DropdownMenuItem`) — o `DropdownMenu` do Material3 já rola internamente; nenhuma mudança em `AutocompleteRepository`/algoritmo/histórico.
- **Viagens anteriores agrupadas por ano**: `TravelsViewModel.pastTravelsByYear` (substituiu `pastTravels`) agrupa por `endDate.take(4)`; `TravelsScreen.kt` renderiza um `OverlineLabel` de ano acima de cada grupo dentro da seção expansível.
- **Sincronização do horário do aluguel de carro**: `TravelCarRentalFormSheet.kt` — `pickupTime`/`returnTime` iniciam em "12:00"; enquanto `returnTimeManuallyEdited == false`, alterar a retirada também atualiza a devolução; a primeira edição manual da devolução interrompe a sincronização.
- **Ícone de Outros Transportes não gira mais**: `TravelDetailScreen.kt`, `timelineDisplayInfo()` — o branch `TransportItem` deixou de aplicar `iconRotation`; o branch `FlightItem` não foi tocado.

### 37.7 Correções de bugs

- **Rolagem da lista de viagens**: `TravelsScreen.kt` — `LazyListState` e o boolean de expansão de "Viagens anteriores" passaram de `remember`/`rememberSaveable` locais sem persistência entre push/pop para `rememberSaveable(saver = LazyListState.Saver)`, ancorando o estado no `SavedStateRegistry` da entrada de back stack.
- **Card "Voos ativos" duplicado**: `HomeScreen.kt` — o `value` do `StatCard` de voos chegou a ser trocado por uma frase completa (`pluralStringResource`) enquanto o `label` já dizia "Voos ativos", duplicando o texto; revertido para `state.flightsCount.toString()` simples, igual aos demais cards.
- **Botão "+ DESTINO" duplicado**: a string do botão tinha um "+" embutido além do ícone de "+" já renderizado ao lado; string corrigida para conter só o texto ("DESTINO"/"DESTINATION").
- **Nomes de aeroportos ausentes na primeira abertura da edição de voo**: causa raiz e correção documentadas em `KNOWN_ISSUES.md` RES-010 (resumo: `remember` sem chave em `FlightFormScreen.kt` capturava um valor desatualizado do ViewModel na primeira composição; corrigido com `remember(form.originIata)`/`remember(form.destinationIata)`).

### 37.8 Atualização de versão (v2.1.3)

`app/build.gradle.kts`: `versionCode` 13 → **14**, `versionName` "2.1.2" → **"2.1.3"**.

---

## 38. Perfil do Viajante (v2.2.0)

Nova tela somente-leitura de estatísticas históricas, construída inteiramente sobre dados já persistidos — nenhuma tabela nova, nenhuma dependência nova, nenhuma alteração em código existente além da navegação/botão de acesso.

### 38.1 Acesso e navegação

Botão circular (ícone `AppIcons.Person`, novo alias em `AppIcons.kt`) no `AppTopBar` de `TravelsScreen.kt`, ao lado do botão "+" já existente — mesmo estilo exato (Box 40dp `CircleShape` bordado, ícone 20dp `primary`), dentro do mesmo `actions` trailing lambda (que já suporta múltiplos filhos). Nova rota sem argumentos `Screen.TravelerProfile` (`"travelerProfile"`), registrada em `AppNavGraph.kt` com as mesmas transições slide dos demais destinos secundários (`Programs`, `FlightSettings`) — não entra em `topLevelRoutes` (sem bottom bar).

### 38.2 Cálculo — carregamento único, sem nova infraestrutura reativa

`TravelerProfileViewModel` carrega os dados **uma única vez no `init`** (não é um painel ao vivo), chamando os métodos `suspend getAllList()` já existentes em `TravelRepository`, `TravelDestinationRepository`, `FlightRepository`, `AirlineRepository`, `TravelLodgingRepository`, `TravelCarRentalRepository`, `TravelOtherTransportRepository`, mais `TravelRepository.getAllCrossRefs()`. Essa decisão evita dois problemas: (a) `TravelDestination/Lodging/CarRental/OtherTransport`-Repository não expõem nenhum `Flow` global (só `getByTravel(travelId)` por viagem), então não seria possível montar um `combine()` totalmente reativo sem adicionar DAOs novos; (b) mesmo que fosse possível, `combine()` tem overload tipado só até 5 flows (o app já usa o padrão de pré-combinar em `Pair`/`Triple` quando precisa de mais, ver `HomeViewModel`/`TravelDetailViewModel`) — juntar 7+ fontes reativas exigiria uma solução mais complexa sem benefício real para uma tela de estatística histórica.

`domain/util/TravelerProfileCalculator.kt` (`buildTravelerProfile(...)`) é uma função **pura** (sem `Context`, sem Compose) que recebe as listas brutas e devolve `TravelerProfileUiState` (`domain/model/TravelerProfile.kt`). Números/nomes/anos calculados ficam em `ProfileStatLine(resId, args: List<StatArg>)` — `StatArg` é um sealed class (`Text`/`Number`/`Res`) que existe para permitir que uma frase inclua outro recurso de string aninhado (ex.: o nome de uma categoria/tipo) sem confundir esse valor com um número puro; a resolução final (`stringResource(line.resId, *args)`) acontece na tela, seguindo o mesmo padrão já usado no resto do app (ViewModel expõe dado bruto, a tela formata).

Cidade/país são agrupados com `String.normalizeForSearch()` já existente (case/acento-insensível); "visita" a uma cidade/país é contada por viagem distinta, não por linha bruta (evita inflar a contagem quando o mesmo lugar aparece como destino principal e destino extra da mesma viagem).

### 38.3 Curadoria de estatísticas

34 frases fixas, distribuídas entre as 6 categorias (Viagens, Destinos, Voos, Hospedagens, Aluguel de veículos, Outros transportes), cada uma dentro de três seções fixas — Estatísticas, Recordes, Curiosidades. Toda estatística de comparação ("mais usado/visitado/comum") só é calculada com no mínimo 2 ocorrências e nunca em caso de empate (`singleMostCommonOrNull()`, helper privado do calculator — retorna `null` se houver mais de um vencedor com a mesma contagem máxima). Estatísticas de recorde (mais longo) aparecem a partir de 1 registro. Detalhes de quais campos alimentam cada frase: ver `domain/util/TravelerProfileCalculator.kt` e a tabela da seção 5.8 em `PRODUCT.md`.

### 38.4 UI — mapeamento 1:1 contra o protótipo, sem tokens novos

`TravelerProfileScreen.kt` foi construída a partir de um protótipo estático (`design_perfildoviajante/`) cujos valores hexadecimais batem exatamente com os tokens já existentes em `Colors.kt`/`Theme.kt` (o protótipo é o próprio design system do app) — nenhuma cor, fonte ou espaçamento novo foi introduzido. Card expansível reaproveita dois padrões já existentes na base (nenhum terceiro inventado): troca de ícone chevron ao expandir/recolher (mesmo padrão de `PastTravelsHeader` em `TravelsScreen.kt`) + `Modifier.animateContentSize()` para a transição de altura (mesmo padrão de `CardBlock` em `CardsScreen.kt`). Apenas um card fica expandido por vez (`expandedId: String?` único, mesmo padrão de `CardsScreen.kt`).

### 38.5 Estados vazios

Sem nenhuma viagem cadastrada: tela inteira mostra um estado vazio único (mesmo visual de `EmptyTravels`/`EmptyTravelDetail`). Categoria sem nenhum registro: o card continua na lista (os 6 sempre aparecem), mas mostra "Nenhum registro ainda" no lugar do subtítulo e uma frase de estado vazio no lugar das três seções ao expandir.

### 38.6 Atualização de versão (v2.2.0)

`app/build.gradle.kts`: `versionCode` 14 → **15**, `versionName` "2.1.3" → **"2.2.0"**.

---

## 39. Correções v2.2.1

Quatro correções pontuais sobre o app v2.2.0, sem alterar nenhuma funcionalidade não relacionada e sem migração de Room.

### 39.1 Novo tipo "Carro" em Outros Transportes — ⚠️ revertido logo em seguida, ver seção 40.1

`OtherTransportType` (`TravelTransportFormSheet.kt`) ganhou `CAR`, sem alterar o schema — `TravelOtherTransportEntity.type` já era uma `String` livre sem constraint. `SELECTABLE_TRANSPORT_TYPES` passou a `listOf(CAR, BUS, TRAIN, BOAT, OTHER)` (ordem fixa pedida, não alfabética). Novo ícone `AppIcons.Car` (`Icons.Rounded.DriveEta`), deliberadamente diferente de `AppIcons.DirectionsCar` (já dedicado a Aluguel de Veículos) — usado no seletor de tipo, em `transportTypeIcon("CAR")` (timeline) e no novo indicador `carCount` do cabeçalho da viagem (`TravelHeader`/`TravelDetailViewModel`/`TravelerProfileCalculator.transportTypeLabel`, mesmo padrão dos demais contadores condicionais).

**Estado atual (v2.3.1): revertido.** Pouco depois desta correção, "Carro" foi removido de novo da lista de Outros Transportes e reformulado como a categoria separada **Meios Próprios** — ver seção 40.1. O texto acima é mantido como registro histórico da decisão original.

### 39.2 Accordion por ano em "Viagens anteriores" — ⚠️ revertido logo em seguida, ver seção 40.2

`TravelsScreen.kt`: o único `pastExpanded: Boolean` (nível "Viagens anteriores" inteiro) virou `expandedYear: String?` — cada ano agora é seu próprio cabeçalho clicável (mesmo padrão de `PastTravelsHeader`, reaproveitado por ano em vez de uma vez só), e `expandedYear = if (expandedYear == year) null else year` garante por construção que só um ano fica aberto por vez (é uma única variável, não um `Set`). `Modifier.animateItem()` (LazyItemScope, nativo do Compose Foundation) foi aplicado aos `TravelCard` dentro de `items(yearItems)` para a transição suave de entrada/saída — diferente de `animateContentSize()` (que só serve para um único Composable, não para itens soltos de um `LazyListScope`).

**Estado atual (v2.3.1): revertido.** `TravelsScreen.kt` voltou a usar um único `pastExpanded: Boolean` — "Viagens anteriores" expande/recolhe como um bloco único, sem accordion por ano. O texto acima é mantido como registro histórico.

### 39.3 Múltiplos destinos: autocomplete de País + exibição completa

Nova categoria `AutocompleteCategory.COUNTRY`. `AutocompleteRepository` passou a injetar `TravelDestinationRepository` (novo parâmetro de construtor, resolvido automaticamente pelo Hilt) e ganhou o branch `COUNTRY -> travelRepository.getAllList().mapNotNull { it.stateCountry } + travelDestinationRepository.getAllList().mapNotNull { it.stateCountry }` — só lê campos de País já existentes, nunca cidade (base de dados totalmente separada de `CITY`). `TravelEditScreen.kt`: os dois campos de País/Estado que eram `AppTextField` (destino principal e cada destino extra) viraram `AutocompleteTextField(category = COUNTRY)` — mesmo componente do campo Cidade.

`TravelDetailViewModel.kt`: como o `combine()` principal já estava no limite do overload tipado de 5 flows (com `flightSplitFlow` pré-combinado), a exibição de todos os destinos exigiu um segundo pré-combine: `lodgingsAndDestinationsFlow = combine(lodgingRepository.getByTravel(travelId), travelDestinationRepository.getByTravel(travelId)) { lodgings, destinations -> lodgings to destinations }`, desestruturado dentro do `combine()` externo. `TravelDetailUiState` ganhou `destinations: List<TravelDestinationEntity>` (já vem ordenado por `order ASC` da própria query do DAO, sem sort adicional). `TravelDetailScreen.kt`: o `Row(Icon + Text)` que só renderizava o destino principal foi extraído para `DestinationRow(city, stateCountry)` (mesmo visual, zero mudança de layout), chamado uma vez para o destino principal e uma vez por destino extra, na ordem cadastrada — viagens antigas com um único destino continuam exibindo só ele, sem nenhuma mudança visível.

### 39.4 Pluralização no Perfil do Viajante

`StatArg` (`domain/model/TravelerProfile.kt`) ganhou uma 4ª variante, `Plural(@PluralsRes pluralsResId: Int, quantity: Int)`, resolvida em `resolveStatLine()` (`TravelerProfileScreen.kt`) via `pluralStringResource(arg.pluralsResId, arg.quantity, arg.quantity)` — o resultado já pluralizado é splicado na frase-mãe via `%s` (todo `%d` que representava um substantivo contável pluralizável nos templates de `strings.xml` virou `%s`; percentuais como `profile_dest_stat_domestic_pct` continuam `%d`, não são substantivos). `TravelerProfileCalculator.kt` ganhou o helper `plural(pluralsResId, n) = StatArg.Plural(pluralsResId, n)`, usado no lugar de `num(n)` em todo argumento que representa um substantivo contável (~21 novos recursos `<plurals>` em `values/values-en`, um por combinação distinta de substantivo + concordância de particípio, ex.: `profile_plural_trips` "viagem/viagens" vs. `profile_plural_trips_completed` "viagem concluída/viagens concluídas"). O resumo de 5 chips no topo (`SummaryChip`) trocou o rótulo estático (`stringResource(labelResId)`) por `pluralStringResource(pluralsResId, value)`, então o texto abaixo do número concorda corretamente com a contagem exibida acima. Nenhuma concatenação de string foi introduzida no Kotlin — toda pluralização vive nos recursos `<plurals>`.

### 39.5 Atualização de versão (v2.2.1)

`app/build.gradle.kts`: `versionCode` 15 → **16**, `versionName` "2.2.0" → **"2.2.1"**.

---

## 40. Da v2.2.2 à v2.3.1 — Meios Próprios, tema, aeroportos, backup diário

Consolida tudo que mudou desde a última seção incremental (39, v2.2.1) até a v2.3.1 atual. Ver também `CHANGELOG.md` para a lista completa versão a versão.

### 40.1 Reversão de "Carro" em Outros Transportes → nova categoria "Meios Próprios"

Pouco depois da correção 39.1, "Carro" foi removido de novo de `SELECTABLE_TRANSPORT_TYPES` em Outros Transportes — o seletor voltou a oferecer só Ônibus, Trem, Embarcação e Outro. Em vez de reencaixar "veículo próprio" ali, o app ganhou uma categoria conceitualmente separada:

- **Schema:** `TravelOtherTransportEntity` ganhou duas colunas novas (migration 23→24): `category: String = "OTHER"` (`"OTHER"` ou `"OWN"`) e `notes: String? = null` (observações livres). Nenhuma tabela nova — Outros Transportes e Meios Próprios continuam sendo a mesma tabela, distinguidos pelo campo `category`.
- **`OwnTransportType`** (novo enum, `TravelTransportFormSheet.kt`): `CAR`, `MOTORCYCLE`, `BICYCLE`, `OTHER` — todos os 4 oferecidos no seletor de Meios Próprios (diferente de Outros Transportes, onde alguns tipos legados foram removidos da seleção mas não do enum).
- **Diferenças de formulário:** Meios Próprios não tem campo de companhia nem de localizador (não fazem sentido para veículo próprio) — no lugar, tem o campo `notes` livre. Compartilha os demais campos (origem, destino, data, hora de partida/chegada, direção) com Outros Transportes.
- **Ícones:** `AppIcons.Motorcycle`, `AppIcons.Bicycle` novos; `AppIcons.Car` (`Icons.Rounded.DriveEta`, introduzido em 39.1) foi **reaproveitado** para Meios Próprios em vez de descartado.
- **`TravelDetailScreen.kt`/`TravelDetailViewModel.kt`:** indicador próprio no cabeçalho e cards próprios na timeline para Meios Próprios, filtrando por `category == "OWN"` (contagem agregada de carro+moto+bicicleta+outro em um único indicador, ao contrário de Outros Transportes onde cada tipo tem indicador próprio).
- **`TravelerProfileViewModel`:** filtra explicitamente `category == "OWN"` para fora antes de chamar `buildTravelerProfile()` — Meios Próprios **não entra** nas estatísticas de "Outros transportes" do Perfil do Viajante (ver seção 38 e `PRODUCT.md` §5.8), para não misturar as duas naturezas de deslocamento.
- **Layout (hotfix pós-lançamento):** campos de Outro Transporte reorganizados — Data e Localizador lado a lado, depois Horário de partida e chegada lado a lado; Meios Próprios (sem Localizador) tem a Data sozinha na linha, seguida dos dois horários lado a lado.

### 40.2 Reversão do accordion por ano em "Viagens anteriores"

Revertido para o comportamento anterior a 39.2: `TravelsScreen.kt` voltou a um único `pastExpanded: Boolean` controlando a seção "Viagens anteriores" como um bloco — sem cabeçalho por ano, sem accordion. A lista dentro da seção continua ordenada da viagem concluída mais recente para a mais antiga.

### 40.3 Outras correções pontuais (mesmo ciclo)

- **"Vincular voo existente"** passou a listar só voos ainda não vinculados a nenhuma viagem (antes podia listar um voo já vinculado a outra viagem).
- **Validação de horário em Outro Transporte/Meios Próprios:** horário de partida igual ao de chegada é bloqueado com diálogo de erro antes de salvar.
- **`SalaVipProgramaCrossRef` (migration 24→25):** ganhou FKs `CASCADE` para `salas_vip` e `programs` (não existiam antes) — a migração recria a tabela `sala_programa` e descarta defensivamente linhas órfãs (referenciando sala/programa que não existe mais) durante a recriação.
- **Hardening de `BackupManager`** (múltiplos itens, ver seção 10 atualizada): simetria de clear/insert de benefícios, proteção de `utilizacoes` contra cascata indireta, proteção de `travel_flight` contra restauração isolada de Voos, `hasUserData()` considerando salas/programas customizados, log (não bloqueio) de backup com versão mais nova que a suportada.
- **`CloudBackupManager`:** restauração pela nuvem passou a suportar seções parciais (antes só restaurava tudo).

### 40.4 Componentes de UI padronizados (v2.2.2)

- **`AppChip`** (variantes `Solid`/`Outlined`): substituiu implementações de chip duplicadas em Salas VIP, Cartões, Sala VIP (programas/amenidades), Outros Transportes/Meios Próprios e categorias de Viagem.
- **`AppDeleteDialog`**: generalizou o padrão de confirmação de exclusão já usado em Cartões (lista do que será removido + impactos + aviso de irreversibilidade), passou a ser usado também em Salas VIP, Programas, Histórico e Viagens.
- **Filtros de Salas VIP por programa** deixaram de ser uma lista fixa de 5 chips — agora são gerados a partir dos programas realmente cadastrados pelo usuário (`LoungesViewModel`), "Todos"/"Favoritos" fixos em primeiro lugar, demais em ordem alfabética.
- **Ícone de "Como chegar"** no detalhe da sala passou a ser um ícone de rota, distinto do de "Localização" (antes os dois usavam o mesmo pino).

### 40.5 Seleção manual de tema (v2.2.2)

Substituiu o Dark Mode fixo introduzido na v1.1.2 (ver seção 19). Nova opção **Tema** em Configurações → Aparência, acima da cor de destaque: Claro / Escuro / Seguir o sistema.

- **`RootViewModel.kt`:** `darkTheme` resolvido como Boolean nullable (`null` = seguir o sistema). Regra de primeira instalação: se a preferência **nunca foi explicitamente definida** (novo flag DataStore `themePreferenceSet`), força **Escuro** independentemente do tema do SO; uma vez que o usuário faz qualquer escolha (incluindo "Seguir o sistema", que grava `null` mas marca `themePreferenceSet = true`), a escolha é respeitada dali em diante.
- Instalações que já tinham uma preferência de tema salva antes desta mudança não são afetadas.

### 40.6 Backup — ver seção 10 (atualizada in-line)

Retenção de backups na nuvem 3→7 e simplificação do agendamento automático para um horário diário único (13:09), removendo os gatilhos de debounce/segundo-plano, foram documentados diretamente na seção 10 (Sistema de Backup) para manter uma única fonte de verdade, em vez de duplicados aqui.

### 40.7 Melhorias no card "Próximo Voo" (Home) — v2.2.2

- **Fix:** o card continuava mostrando um voo já excluído de "Voos Ativos" quando esse voo estava vinculado a uma viagem — a Home tinha um filtro de "voo ativo" próprio que não considerava `hiddenFromActive`. Corrigido para usar a mesma fonte de verdade (`FlightEntity.isActive()`) de "Voos Ativos".
- **Tag de Check-in:** aparece ao lado da tag de dias restantes sempre que o check-in do voo estiver aberto, reaproveitando a mesma regra por companhia de "Voos Ativos"; toque abre a página de check-in da companhia.
- **Copiar localizador ao toque:** disponível também nos cards de "Voos Ativos" (o card em destaque da Home já tinha).

### 40.8 Nova base de aeroportos (v2.3.0)

Ver seção 16 (reescrita para o estado atual). Resumo: lista hardcoded de ~159 aeroportos substituída por `airports_tripcontrol.json` (6.086 aeroportos: 6.071 OpenFlights + 15 exclusivos do Trip Control), novo algoritmo de ranking de 4 níveis restrito a IATA/cidade, e novo comportamento de "mostrar só o aeroporto correspondente após perder o foco" no campo de busca.

### 40.9 Versionamento — v2.2.3 a v2.3.1

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.2.3 | 18 | Backup automático simplificado para agendamento diário único (remoção do debounce/segundo-plano) |
| 2.2.4 | — | Não versionado como release separado (ver 2.2.5) |
| 2.2.5 | 20 | Hospedagem/Aluguel de Veículo: check-in/check-out e retirada/devolução voltaram a ser seletores de data independentes (não sincronizam mais automaticamente) |
| 2.3.0 | 20 (`versionCode` não incrementado) | Nova base de aeroportos (seção 16/40.8) |
| 2.3.1 | 21 | Apenas bump de versão — nenhuma mudança de código, layout, funcionalidade, banco de dados ou documentação |

---

## 41. Da v2.3.1 à v2.3.4 — busca em Viagens, notificação de malas, reorganização de Backup, campo Assento

Consolida tudo que mudou desde a seção 40 (v2.3.1) até a v2.3.4 atual. Ver também `CHANGELOG.md` para a lista completa versão a versão.

### 41.1 Busca em "Viagens" expande "Viagens anteriores" (v2.3.2)

`TravelsScreen.kt`: quando a busca encontra resultados apenas em "Viagens anteriores", a seção passa a se expandir automaticamente enquanto a busca estiver ativa. Ao limpar a busca, a seção volta ao estado (expandida/recolhida) em que estava antes de a busca começar — controlado por `pastExpandedBeforeSearch`/`isSearching`, guardados antes de qualquer alteração automática.

### 41.2 Notificação "Prepare as malas" (v2.3.2)

Nova notificação agendada, reaproveitando toda a infraestrutura de `AlarmManager`/canal de notificação já usada pelos alertas de voo (`FlightAlarmReceiver.kt`, `FlightNotificationManager.kt`, `BootReceiver.kt`):

- Disparada **7 dias antes** da data de início da viagem, às **13:09** no horário local do dispositivo.
- Toque na notificação abre a Timeline da viagem correspondente (deep link via `AppNavGraph.kt`).
- Agendada ao criar uma viagem e reagendada ao editar (`TravelEditViewModel.kt`), cancelada ao excluir a viagem (`TravelDetailViewModel.kt`, em ambos os pontos de exclusão).
- Não é agendada se a viagem já tiver menos de 7 dias de antecedência no momento do cadastro/edição (a mesma guarda de "trigger no passado" já usada pelos alertas de voo).

### 41.3 Reorganização da tela de Backup (v2.3.4)

`SettingsScreen.kt`: as antigas seções "Dados" e "Nuvem" (cada uma com seu próprio `OverlineLabel` e `GroupedCard`) foram unificadas em um único bloco **"Backup"** — um só `OverlineLabel` (`settings_section_backup`) e um só `GroupedCard`, com `HorizontalDivider` entre cada item, na ordem:

1. Backup Local (`settings_export_backup`) — antes "Exportar Backup"
2. Importar Backup Local (`settings_import_backup`) — antes "Importar Backup"
3. Conectado como / Entrar com Google (`cloud_connected_as`/`cloud_sign_in`) — sem alteração funcional
4. Backup na Nuvem (`cloud_backup_now`) — sem alteração, continua exibindo "Último backup: data/horário"
5. Restaurar Backup da Nuvem (`cloud_restore`) — antes "Restaurar da Nuvem"
6. Sair da Conta Google (`cloud_sign_out`)

Nenhuma lógica de `SettingsViewModel.kt` foi alterada — apenas a composição visual em `SettingsScreen.kt` e os textos dos recursos de string envolvidos.

### 41.4 Campo "Assento" no cadastro de voo (v2.3.4)

- **`FlightEntity.seat: String? = null`** (migration 25→26, `ALTER TABLE flights ADD COLUMN seat TEXT DEFAULT NULL`) — campo opcional, sem constraint de formato no banco (a validação de conteúdo é só na UI/ViewModel).
- **`FlightFormState.seat`** e **`FlightsViewModel.setSeat()`**: normaliza para maiúsculas, remove qualquer caractere que não seja letra ou dígito, e limita a 6 caracteres — aceita valores como `6C`, `12A`, `21F`, `14ABC`, `EXIT`.
- **`FlightFormScreen.kt`**: novo campo "Assento" ao lado do campo "Número do Voo" (mesma Row, pesos 1.4f/1f), com `capitalization = KeyboardCapitalization.Characters` para abrir o teclado em maiúsculas. O botão "Buscar voo" (antes dentro dessa mesma Row) foi movido para uma Row própria logo abaixo, alinhado à direita — mesmo visual e comportamento, apenas reposicionado para caber o novo campo.
- Carregado automaticamente ao editar um voo existente (`openEditForm()`) e persistido em `saveFlight()`.
- **Backup:** como `FlightEntity` é ao mesmo tempo entidade Room e classe `@Serializable`, o campo `seat` já é serializado/deserializado automaticamente em todo lugar onde `BackupData.flights: List<FlightEntity>` é usado — Backup Local (exportação e importação), Backup na Nuvem e Restauração da Nuvem — sem nenhuma alteração em `BackupManager.kt`, `BackupModels.kt` ou `DriveBackupService.kt`.

### 41.5 Nova regra arquitetural do projeto

A partir da v2.3.4: todo dado informado manualmente pelo usuário deve, por padrão, ser persistido e incluído em todos os mecanismos de backup/restauração do app. Na prática isso já era garantido estruturalmente pelo padrão "entidade Room = classe serializável, serializada por inteiro" usado em todo o projeto (ver 41.4) — a regra formaliza esse padrão como obrigatório para qualquer campo novo daqui em diante.

### 41.6 Versionamento — v2.3.2 a v2.3.4

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.3.2 | 22 | Busca em Viagens expande "Viagens anteriores" + notificação "Prepare as malas" |
| 2.3.4 | 24 | Reorganização da tela de Backup (bloco único) + campo Assento no cadastro de voo |

Não houve `versionCode`/`versionName` 2.3.3 publicado — uma tentativa de feature (capas de viagem com imagem) foi implementada e depois completamente revertida antes do lançamento, a pedido do usuário, nunca chegando a ser distribuída.

---

## 42. Da v2.3.4 à v2.3.5 — flip 3D nos cards de voo

Consolida tudo que mudou desde a seção 41 (v2.3.4) até a v2.3.5 atual, incluindo uma rodada de refinamento feita dentro da própria v2.3.5 (o `versionCode`/`versionName` não mudou entre as duas rodadas — ver 42.6). Ver também `CHANGELOG.md` para a lista completa versão a versão.

**Nota histórica:** a v2.3.5 teve duas rodadas de implementação. Na primeira, o card "Próximo Voo" foi extraído para um componente único e reutilizado como primeiro card de "Voos Ativos" (substituindo o card próprio que existia ali). Na segunda rodada (validação de produto), essa reutilização foi **revertida** — o primeiro card de "Voos Ativos" voltou a ter seu próprio layout (`FlightRow`, igual aos demais cards da lista) — mantendo apenas o componente compartilhado `FlightCardBack`/`FlipCard` por trás de ambos. O texto abaixo já descreve o estado final (pós-reversão).

### 42.1 Componente `NextFlightCard` — só na Tela Inicial

O card "Próximo Voo" foi extraído de `HomeScreen.kt` para o arquivo público `ui/components/FlightCards.kt`: `TripCard`/`TripCardContent`/`TripCardEmpty`/`CheckinBadge`/`TripDetail`/`drawBoardingDivider`/`IATA_CITY_MAP`/`iataCity`/`calculateDaysUntil`/`formatDate` foram movidos para lá (renomeada `formatShortDate` para não colidir com o `formatDate` já existente em `FlightsScreen.kt`), junto com a data class `NextFlightInfo` (antes em `HomeViewModel.kt`). `NextFlightCard(info: NextFlightInfo?, linkedTravel: TravelEntity?, modifier: Modifier)` é chamada **apenas** por `HomeScreen.kt` — `FlightsScreen.kt` não a usa (decisão de produto revertida, ver nota histórica acima). O card "Próximo Voo" da Tela Inicial não foi alterado em nenhuma das duas rodadas: mesma frente, e verso com partida/chegada empilhadas (layout original aprovado).

### 42.2 "Voos Ativos" — `FlightRow` com layout próprio, flip incluído

`FlightsScreen.kt`'s `FlightRow` (usado para **todos** os cards de "Voos Ativos", incluindo o primeiro/mais próximo) manteve seu visual de sempre — `surface1` + borda, sem gradiente, com botões de editar/excluir e cópia de localizador — e ganhou o flip 3D via `FlipCard`, mostrando `FlightCardBack(onGradient = false)` no verso.

### 42.3 Flip 3D — `FlipCard` (genérico, `ui/components/FlightCards.kt`)

```kotlin
@Composable
fun FlipCard(modifier: Modifier = Modifier, front: @Composable () -> Unit, back: @Composable () -> Unit)
```

- `Modifier.graphicsLayer { rotationY = rotation; cameraDistance = 12f * density }`, com `rotationY` animado via `animateFloatAsState(tween(durationMillis = 380, easing = FastOutSlowInEasing))` — duração e curva ajustadas na segunda rodada (era `tween(200)` linear na primeira; ficou rápido demais e a troca de conteúdo parecia instantânea). `back()` só é desenhado quando `rotation > 90f`, dentro de um `Box` com `rotationY = 180f` para não ficar espelhado.
- `flipped` é `remember { mutableStateOf(false) }` — **não** `rememberSaveable` — decisão deliberada: o requisito é que o estado nunca sobreviva a navegação, troca de aba, ou recriação do processo; `remember` puro já garante isso (é descartado sempre que a composable sai de composição), então nenhuma limpeza manual adicional foi necessária.
- Usado em 2 lugares: `NextFlightCard` (só Tela Inicial) e `FlightRow` (todos os cards de "Voos Ativos").
- Cliques nos ícones de editar/excluir/copiar localizador dentro do card continuam funcionando normalmente — cada um tem seu próprio `Modifier.clickable`, que consome o toque antes de chegar ao `clickable` externo do `FlipCard` (mesmo padrão de clique aninhado já usado em outras partes do app, ex. `RowItem` dentro de `GroupedCard`).

### 42.4 Verso do card — `FlightCardBack`

```kotlin
@Composable
fun FlightCardBack(flight: FlightEntity, travel: TravelEntity?, onGradient: Boolean)
```

- Reusa exclusivamente dados já existentes: `flight.departureTimeLocal`/`arrivalTimeLocal`/`seat`, e (se o voo estiver vinculado a alguma viagem) `travel.name`/`destinationCity`/`stateCountry`/`startDate`/`endDate`.
- Linha de assento (`AppIcons.Seat` + valor) só aparece se `flight.seat` não for nulo/vazio; linha de chegada só aparece se `arrivalTimeLocal` estiver preenchido; todo o bloco de viagem (nome, destino, período) só aparece se o voo estiver vinculado a uma viagem — um voo avulso mostra só partida (e chegada/assento quando existirem).
- `onGradient` alterna a paleta (`White88`/`White60` sobre o gradiente do "Próximo Voo" vs. `onSurface`/`onSurfaceVariant` sobre o `surface1` de "Voos Ativos") **e** o layout de partida/chegada, ajuste feito na segunda rodada para igualar a altura da frente e do verso:
  - `onGradient = true` (Tela Inicial): partida e chegada continuam **empilhadas**, com o ícone de seta entre elas — layout original, intocado.
  - `onGradient = false` ("Voos Ativos"): partida e chegada ficam **lado a lado, na mesma linha** (`Row` com `Arrangement.SpaceBetween`), e o espaçamento vertical entre linhas/padding do verso foi reduzido (`Space16`/`Space8` → `Space12`/`Space4`) — a frente desses cards tem só 3 linhas de conteúdo (menos que a frente do "Próximo Voo"), então o verso precisava ficar mais compacto para não sobrar espaço vazio nem "saltar" durante o flip. Nenhuma informação foi removida, só reorganizada.
- Novos ícones em `AppIcons.kt`: `Seat` (`Icons.Rounded.EventSeat`), `FlightTakeoff`, `FlightLand` — a biblioteca `material-icons-extended` (já dependência do projeto) os disponibiliza sem custo adicional.

### 42.5 Dado "viagem vinculada ao voo" — nova query reativa, sem migração

Para resolver `linkedTravel`/`travel` de forma reativa (o card deve atualizar sozinho se o vínculo mudar, sem precisar reabrir a tela), duas pequenas adições foram feitas — **nenhuma delas altera schema, migração ou dado persistido**, apenas expõem de forma reativa (`Flow`) uma tabela que já existia:

- `TravelDao.getAllCrossRefsFlow(): Flow<List<TravelFlightCrossRef>>` — equivalente reativo do já existente `getAllCrossRefs()` (suspend).
- `TravelRepository.getAllCrossRefsFlow()` — wrapper fino, mesmo padrão dos demais métodos do repositório.
- `HomeViewModel.uiState` combina essa nova flow (dentro do bucket já existente de `travelLodgingRepository`/`travelOtherTransportRepository`, agora uma `Triple`) para calcular `HomeUiState.nextFlightTravel: TravelEntity?`.
- `FlightsViewModel.uiState` passou de um `combine` de 3 flows para 5 (`flights`, `airlines`, `_form`, `travelRepository.getAll()`, `travelRepository.getAllCrossRefsFlow()`), e `FlightWithAirline` ganhou um campo opcional `travel: TravelEntity? = null` (default preserva todos os outros usos existentes de `FlightWithAirline` no app — `TravelTimelineItem`, `TravelerProfileCalculator`, `TravelFlightLinkPicker`, `TravelDetailViewModel` — sem exigir nenhuma mudança neles). Continua em uso mesmo após a reversão de 42.1, pois `FlightRow` também precisa da viagem vinculada para o verso.

### 42.6 Versionamento — v2.3.5

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.3.5 | 25 | Flip 3D (frente/verso) no card "Próximo Voo" e nos cards de "Voos Ativos" — inclui uma rodada de refinamento (animação mais suave, reversão do compartilhamento de componente entre telas, altura da frente/verso igualada em "Voos Ativos") feita sob o mesmo `versionCode`/`versionName`, antes da publicação |

---

## 43. Da v2.3.5 à v2.3.6 — correção de vínculo voo↔viagem + dimensões fixas do verso

### 43.1 Bug crítico: editar um voo apagava seu vínculo com a viagem

**Causa raiz:** `FlightsViewModel.saveFlight()` chamava `flightRepository.save(entity)` (→ `FlightDao.insert()`, `@Insert(onConflict = REPLACE)`) tanto para criar quanto para editar um voo. `INSERT OR REPLACE` é executado pelo SQLite como um `DELETE` da linha em conflito seguido de um `INSERT` — e como `travel_flight.flightId` tem `ON DELETE CASCADE` referenciando `flights.id`, esse delete implícito apagava o vínculo voo↔viagem (`TravelFlightCrossRef`) antes de a linha ser reinserida com o mesmo id. O sintoma só aparecia ao **editar** um voo já vinculado — criar um voo novo nunca é afetado (não há linha conflitante para substituir).

**Auditoria dos demais tipos de item vinculados a uma viagem** (Hospedagem, Aluguel de Veículo, Outros Transportes/Meios Próprios): essas três entidades guardam `travelId` como coluna própria da própria linha (não uma tabela de junção separada), e nada no schema referencia o `id` delas via FK — então mesmo usando `INSERT OR REPLACE` não haveria cascade a perder. Além disso, `TravelDetailViewModel.kt` (linhas ~154-181) já usa corretamente o padrão `if (repository.getById(entity.id) != null) update() else save()` para as três, então a edição sempre foi uma `UPDATE` real. **Nenhuma delas precisou de correção.**

**Correção:** `FlightsViewModel.saveFlight()` passou a usar o mesmo padrão — `flightRepository.update(entity)` quando `state.editingFlightId != null`, `save()` (insert) só para voos novos. `FlightRepository.update()`/`FlightDao.update()` (`@Update`, gera `UPDATE` real) já existiam e já eram usados corretamente em outro ponto do mesmo ViewModel (`deleteFlight()`, ao marcar `hiddenFromActive = true`) — só não estavam sendo usados no fluxo principal de salvar.

### 43.2 Verso dos cards com dimensões fixas — `FlightCardBack`

Reescrito para nunca omitir uma linha: nome/destino da viagem, divisor, horário de partida/chegada (lado a lado, na mesma linha, mesmo layout agora em **ambos** os cards — a distinção por `onGradient` que existia na v2.3.5 para o layout empilhado do "Próximo Voo" foi removida), divisor, período (agora sempre `DD/MM/AAAA → DD/MM/AAAA`, via novo helper `formatFullDate`) e assento são sempre renderizados. Quando um dado não existe (voo sem viagem vinculada, sem chegada, sem assento), a linha permanece com o ícone e o texto vazio, em vez de ser condicionalmente removida — como `Text` sempre reserva a altura de pelo menos uma linha mesmo vazio, a altura do verso passou a ser 100% determinística, nunca dependente dos dados de um voo específico. `onGradient` continua controlando só a paleta de cores e o padding/espaçamento (ajustado para casar com a altura da frente de cada tipo de card).

### 43.3 Versionamento — v2.3.6

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.3.6 | 26 | Correção do bug de perda de vínculo voo↔viagem ao editar (`INSERT OR REPLACE` → `UPDATE`) + verso dos cards de voo com estrutura de linhas fixa (nunca varia de altura) |

---

## 44. Da v2.3.6 à v2.3.7 — alinhamento do badge Check-in + confiabilidade das notificações

### 44.1 Badge "Check-in" desalinhado no card "Próximo Voo"

**Causa raiz:** a `Row` que agrupa os dois badges no rodapé de `TripCardContent` (`ui/components/FlightCards.kt`) tinha `Modifier.padding(bottom = CardVPad, end = CardHPad)` — faltava `start = CardHPad`. O badge "Check-in" (à esquerda) e o badge "N dias" (à direita) já usavam exatamente o mesmo composable de chip por baixo (mesma forma, cor, altura, tipografia — `ShapeM`/`TripBadgeBg`/`Icon11`/`AppTextStyles.tripBadge`), então a "desproporção" percebida era só a margem esquerda ausente, não uma diferença de estilo entre os dois badges.

**Correção:** `padding(start = CardHPad, end = CardHPad, bottom = CardVPad)` — uma linha. Nenhuma outra mudança no card.

### 44.2 Confiabilidade do sistema de notificações — `AlarmReconciler`

**Ponto vulnerável identificado:** um alarme de voo (ou de "Prepare as malas") só era criado em dois momentos — `FlightsViewModel.saveFlight()`/fluxo equivalente de viagem, ao salvar/editar; e `BootReceiver`, após `ACTION_BOOT_COMPLETED`/`MY_PACKAGE_REPLACED`. Não havia nenhum ponto que reafirmasse um alarme perdido por qualquer outro motivo — otimização de bateria de fabricante limpando alarmes pendentes do app, revogação manual da permissão de alarme exato (Android 12+), ou qualquer outro descarte silencioso pelo sistema fora do controle do app. Um item cadastrado há semanas, sem edição posterior e sem reboot do aparelho, não tinha nenhum mecanismo de auto-recuperação.

**Correção — `notifications/AlarmReconciler.kt` (novo):**

```kotlin
@Singleton
class AlarmReconciler @Inject constructor(
    private val flightRepository: FlightRepository,
    private val airlineRepository: AirlineRepository,
    private val travelRepository: TravelRepository,
    private val notificationManager: FlightNotificationManager
) {
    suspend fun rescheduleAll() { /* cancela + reagenda cada voo ativo e cada viagem futura */ }
}
```

- Extrai a lógica que antes vivia inline em `BootReceiver.onReceive()` (mesmo padrão idempotente: `cancelAlertsForFlight`/`cancelBagsAlertForTravel` seguido de `scheduleAlertsForFlight`/`scheduleBagsAlertForTravel` — nenhuma regra de horário foi tocada) para uma classe reutilizável.
- `BootReceiver` agora só injeta `AlarmReconciler` e chama `rescheduleAll()` — comportamento observável idêntico ao anterior, código consolidado num único lugar.
- **Novo ponto de chamada:** `LoungeFlightControlApp.onCreate()` chama `alarmReconciler.rescheduleAll()` (dentro do mesmo `appScope.launch` que já roda `seeder.seedIfNeeded()`) — ou seja, a cada abertura do app, não só após boot/atualização. Como `scheduleAlert()` sempre reavalia `alarmManager.canScheduleExactAlarms()` no momento da chamada, essa reconciliação também absorve mudanças na permissão de alarme exato (se foi revogada, o próximo agendamento cai automaticamente para `setAndAllowWhileIdle` em vez de deixar um alarme exato "fantasma" referenciado por uma permissão que não existe mais).
- Custo desprezível: para o volume típico de voos/viagens ativos do app (unidades, não milhares), é só uma sequência de chamadas ao `AlarmManager`, sem I/O de rede.
- **Fora de escopo desta correção** (não implementado, por não ter sido pedido): um banner avisando o usuário quando a precisão do alarme degrada por falta de permissão exata (`ISSUE-005` em `KNOWN_ISSUES.md` continua aberta como melhoria futura de UX) e a solicitação proativa de isenção de otimização de bateria (mudança de UX/permissão visível, fora do escopo de "nenhuma regressão visual" desta tarefa).

### 44.3 Versionamento — v2.3.7

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.3.7 | 27 | Badge "Check-in" alinhado no card "Próximo Voo" + reconciliação de alarmes a cada abertura do app (`AlarmReconciler`) |

---

## 45. Da v2.3.7 à v2.3.8 — infraestrutura de notificações resiliente a reboot/force-stop/dias parado

### 45.1 Causa raiz da lacuna remanescente

A v2.3.7 (seção 44) cobriu bem o caso original: um item cadastrado há semanas, sem edição e sem reboot, agora se auto-corrige na próxima abertura do app. Mas o `AlarmReconciler` só rodava em **momentos que dependiam de o usuário interagir com o app ou reiniciar o aparelho** (boot/atualização, abertura do app). Se o usuário simplesmente não abrisse o app por vários dias, um alarme perdido nesse intervalo (otimização de bateria de fabricante limpando alarmes pendentes, por exemplo) só seria recriado quando o app fosse reaberto — o que podia já ser tarde demais para aquele alerta específico.

### 45.2 Nova camada: reconciliação periódica via WorkManager

**`notifications/AlarmReconciliationWorker.kt` (novo):**

```kotlin
@HiltWorker
class AlarmReconciliationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val alarmReconciler: AlarmReconciler
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        alarmReconciler.rescheduleAll()
        return Result.success()
    }
}
```

- Reaproveita o mesmo `AlarmReconciler.rescheduleAll()` já existente — nenhuma lógica de agendamento duplicada.
- Enfileirado em `LoungeFlightControlApp.onCreate()` como `PeriodicWorkRequestBuilder<AlarmReconciliationWorker>(12, TimeUnit.HOURS)` via `enqueueUniquePeriodicWork(..., ExistingPeriodicWorkPolicy.KEEP, ...)` — `KEEP` evita resetar o agendamento a cada abertura do app (só cria a fila na primeira vez; nas seguintes, apenas confirma que ela já existe).
- **Por que resolve o gap:** o `WorkManager` persiste seu próprio agendamento em um banco interno e se **re-registra sozinho após reboot**, via seu próprio provider de inicialização — sem depender do `BootReceiver` nem de o usuário reabrir o app. É a camada certa para o cenário "app parado por vários dias", que as duas camadas anteriores (boot + abertura do app) não cobriam sozinhas.
- **Integração Hilt:** `LoungeFlightControlApp` passou a implementar `Configuration.Provider`, injetando `HiltWorkerFactory` (via `androidx.hilt:hilt-work`) para que o `AlarmReconciliationWorker` receba `AlarmReconciler` por injeção de dependência, igual a qualquer outra classe do projeto. Como a `Application` agora fornece sua própria `Configuration`, o provider de inicialização automática padrão do WorkManager (`androidx.startup.InitializationProvider` → `WorkManagerInitializer`) precisou ser removido do `AndroidManifest.xml` via `tools:node="remove"` — é o passo documentado pela própria biblioteca para essa combinação (confirmado por um erro de lint fatal, `RemoveWorkManagerInitializer`, ao tentar compilar sem essa remoção) e não afeta nenhum outro provider do app.
- Novas dependências em `app/build.gradle.kts`: `androidx.work:work-runtime-ktx:2.9.1`, `androidx.hilt:hilt-work:1.2.0` (+ `ksp("androidx.hilt:hilt-compiler:1.2.0")`).

### 45.3 Isenção de otimização de bateria

`HomeScreen.kt` já solicitava a permissão `POST_NOTIFICATIONS` (Android 13+) via `LaunchedEffect(Unit)` na primeira composição. O mesmo padrão foi replicado para pedir, uma vez, que o usuário isente o app da otimização de bateria — reduz a chance de o sistema cancelar alarmes pendentes ou impedir a execução do `AlarmReconciliationWorker` em segundo plano:

```kotlin
val batteryOptLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
LaunchedEffect(Unit) {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    if (!powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
        runCatching { batteryOptLauncher.launch(intent) }
    }
}
```

Nova permissão `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` no `AndroidManifest.xml`. `runCatching` porque alguns fabricantes/ROMs restringem esse intent — falha silenciosa e não bloqueante, igual ao padrão já usado para `POST_NOTIFICATIONS`.

### 45.4 Limitação de plataforma que permanece — "Forçar Parada"

Quando o usuário força a parada do app pelas Configurações do Android ("Forçar Parada"), o próprio sistema operacional (a) cancela **todos** os alarmes `AlarmManager` pendentes daquele app e (b) coloca o app em estado "parado", bloqueando a entrega de **qualquer** broadcast futuro a ele — incluindo `BOOT_COMPLETED` e a própria execução do `WorkManager` — até o usuário reabrir o app manualmente. Isso é um comportamento documentado e intencional da plataforma Android, e não existe nenhuma API pública que permita a um app detectar ou contornar esse estado. Nenhuma das três camadas de reconciliação (abertura do app, boot, `WorkManager`) pode rodar enquanto o app estiver nesse estado — a reconciliação volta a rodar normalmente assim que o usuário reabre o app, recriando todos os alarmes perdidos no intervalo. Documentado aqui de forma transparente para não ser confundido com um bug do app em testes futuros.

### 45.5 Logs de diagnóstico (DEBUG-only)

Adicionados `Log.d`/`Log.w` guardados por `if (BuildConfig.DEBUG)` em `FlightNotificationManager` (criação/cancelamento de cada alarme), `AlarmReconciler` (contagem de voos/viagens reconciliados por execução), `BootReceiver` (início/fim da recuperação pós-boot), `FlightAlarmReceiver` (disparo de cada notificação) e `AlarmReconciliationWorker` (início/fim/falha de cada execução periódica). Nenhum desses logs é compilado condicionalmente para fora do binário Release — `BuildConfig.DEBUG` é `false` em builds de release, então as chamadas viram no-ops otimizáveis pelo R8, sem overhead de I/O de log em produção.

### 45.6 Versionamento — v2.3.8

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.3.8 | 28 | Reconciliação periódica de alarmes via WorkManager (cobre app parado por dias) + isenção de otimização de bateria + logs de diagnóstico debug-only |

---

## 46. Da v2.3.8 à v2.3.9 — revisão técnica final da infraestrutura de notificações

Auditoria de confirmação pedida explicitamente pelo usuário após aprovar a v2.3.8, para revisar novamente toda a cadeia de agendamento/cancelamento/recuperação de alarmes e confirmar que não restava nenhum ponto vulnerável. Três problemas reais foram encontrados e corrigidos.

### 46.1 `BootReceiver`: risco real do limite de 10s do `goAsync()` — corrigido

**Antes:** `BootReceiver.onReceive()` chamava `goAsync()` e rodava `alarmReconciler.rescheduleAll()` inline numa coroutine em `Dispatchers.IO`. O Android mata o processo do app com ANR se um `BroadcastReceiver` em modo assíncrono não finalizar em ~10s. Para um usuário com muitos voos/viagens (cada um exigindo várias chamadas ao `AlarmManager` + consultas ao Room), essa sequência podia — na prática, não apenas em teoria — exceder o limite, resultando num reagendamento parcial e silencioso logo após o boot (esse era o `ISSUE-008` em `KNOWN_ISSUES.md`, mitigado mas não eliminado pela v2.3.7/v2.3.8).

**Depois:**

```kotlin
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.MY_PACKAGE_REPLACED") return

        val request = OneTimeWorkRequestBuilder<AlarmReconciliationWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            AlarmReconciliationWorker.BOOT_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
```

`BootReceiver` não injeta mais `AlarmReconciler` nem usa `CoroutineScope`/`goAsync()` — apenas enfileira um `OneTimeWorkRequest` reaproveitando o mesmo `AlarmReconciliationWorker` já criado na v2.3.8 (que recebe `AlarmReconciler` via Hilt normalmente) e retorna. Enfileirar trabalho no WorkManager não tem prazo — o job roda de forma garantida mesmo que o processo seja encerrado logo em seguida, sem qualquer risco de timeout. `AlarmReconciliationWorker` ganhou uma segunda constante de nome (`BOOT_WORK_NAME`, distinta de `PERIODIC_WORK_NAME`) para que o work request do boot e o job periódico de 12h coexistam como filas independentes.

### 46.2 Alarmes órfãos ao excluir uma viagem junto com seus voos — corrigido

**Causa raiz:** `TravelDetailViewModel.deleteAll()` (opção "excluir viagem e voos vinculados") deletava cada voo linkado via `flightRepository.delete(it)` diretamente, mas nunca chamava `notificationManager.cancelAlertsForFlight(it)` para nenhum deles — só a alerta "Prepare as malas" da própria viagem era cancelada. Os 4 alertas de cada voo excluído (check-in, aeroporto, embarque aberto, embarque fechando) continuavam agendados no `AlarmManager` e disparariam normalmente, mostrando uma notificação para um voo que não existe mais no banco (o deep link cai na aba genérica de Voos, então não crasha, mas é uma notificação órfã e incorreta).

**Correção:**

```kotlin
flightIds.forEach {
    notificationManager.cancelAlertsForFlight(it)
    flightRepository.delete(it)
}
```

`deleteKeepingFlights()` (a outra opção de exclusão, que preserva os voos) já estava correta — só desvincula a viagem, sem tocar nos voos nem em seus alarmes, então nada precisou mudar ali. `FlightsViewModel.deleteFlight()` (exclusão avulsa de um voo, fora do contexto de uma viagem) também já cancelava corretamente antes desta revisão.

### 46.3 Restaurar/importar um backup não reagendava alarmes — corrigido

**Causa raiz:** tanto `CloudBackupManager.restoreBackup()` (restauração da nuvem) quanto `BackupManager.importFromJson()` (importação local) inserem voos e viagens diretamente no Room, contornando por completo o fluxo de salvar/editar (`FlightsViewModel.saveFlight()`/`TravelEditViewModel`) — o único lugar onde alarmes normalmente são agendados. Nenhum dos dois pontos de chamada em `SettingsViewModel` disparava qualquer reconciliação depois. Resultado: um usuário que restaura um backup com voos futuros fica com esses voos **sem nenhum alerta agendado** até a próxima abertura do app, reboot, ou execução periódica do `AlarmReconciliationWorker` (até 12h de espera) — uma janela real de notificações perdidas logo após a ação que mais precisa de dados corretos.

**Correção — `SettingsViewModel.kt`:** injeta `AlarmReconciler` e chama `rescheduleAll()` em ambos os pontos de sucesso:

```kotlin
// Restauração da nuvem
is CloudSyncResult.Success -> {
    if (action == CloudAction.RESTORE) alarmReconciler.rescheduleAll()
    _cloudMessage.emit(...)
}

// Importação local
suspend fun importBackup(...): Result<Unit> =
    backupManager.importFromJson(content, sections).also { result ->
        if (result.isSuccess) alarmReconciler.rescheduleAll()
    }
```

O upload automático diário (`AutoBackupScheduler`) não foi tocado — ele só envia dados para a nuvem, nunca insere nada localmente, então não tem o mesmo problema.

### 46.4 Pontos revisados e mantidos sem alteração (com justificativa)

- **Isenção de otimização de bateria (v2.3.8):** mantida. Mesmo com `setExactAndAllowWhileIdle` já contornando o Doze padrão do Android para os alarmes em si, a isenção reduz a chance de o processo ser encerrado ou de o job periódico do WorkManager ser adiado por gerenciadores de bateria agressivos de fabricante (Xiaomi, Samsung, etc., que frequentemente reaproveitam esse mesmo toggle do sistema). É opcional — recusar não quebra nenhuma das outras três camadas de recuperação.
- **Reconciliação periódica via WorkManager (v2.3.8):** mantida. É a única camada que cobre "app parado por vários dias" sem depender de o usuário abrir o app ou reiniciar o aparelho — nem `AlarmReconciler` no `onCreate()` nem o novo `BootReceiver` cobrem esse cenário sozinhos.
- **Todas as categorias de notificação (4 alertas de voo + "Prepare as malas") já usavam exatamente a mesma infraestrutura** — o mesmo `FlightNotificationManager.scheduleAlert()` privado por baixo, o mesmo `FlightAlarmReceiver` para disparo, e ambas incluídas em `AlarmReconciler.rescheduleAll()`. Nenhuma categoria ficou descoberta; nenhuma mudança foi necessária aqui.
- **Cenários de plataforma sem solução possível para qualquer app** (confirmados, não alterados): "Forçar Parada" (`ISSUE-013`) continua sem solução técnica. Mudança manual do relógio/fuso horário do aparelho pode teoricamente deslocar o horário de disparo de um alarme já agendado (os alarmes usam `RTC_WAKEUP`, relativo ao relógio de parede do sistema) — um cenário extremamente raro, não introduzido por este app e não coberto por nenhum app Android sem ouvir `ACTION_TIME_CHANGED`, o que seria uma funcionalidade nova fora do escopo desta revisão.

### 46.5 Versionamento — v2.3.9

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.3.9 | 29 | `BootReceiver` via WorkManager (elimina risco do limite de 10s), alarmes órfãos corrigidos ao excluir viagem+voos, reconciliação após restaurar/importar backup |

---

## 47. Da v2.3.9 à v2.3.10 — pedido de isenção de bateria mostrado apenas uma vez

**Causa raiz:** o diálogo do sistema para `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (introduzido na v2.3.8) não tem um "não perguntar novamente" nativo — ao contrário do fluxo de `POST_NOTIFICATIONS`, onde o próprio Android para de reexibir o prompt após a primeira resposta, esse diálogo específico reaparecia a cada abertura do app enquanto a isenção não fosse concedida, mesmo que o usuário já tivesse recusado.

**Correção:**

- `UserPreferences.kt` ganhou uma nova preferência booleana (`batteryOptRequested`, DataStore) com getter (`Flow<Boolean>`) e setter (`setBatteryOptRequested`).
- `HomeViewModel` expõe `batteryOptRequested: StateFlow<Boolean?>` (nulo até a primeira leitura do DataStore chegar — evita que o efeito dispare precocemente sobre o valor "ainda não carregado") e um `markBatteryOptRequested()` que persiste `true`.
- `HomeScreen.kt`: o `LaunchedEffect` que antes rodava incondicionalmente em toda composição (`LaunchedEffect(Unit)`) passou a ser `LaunchedEffect(batteryOptRequested)`, só age quando o valor é `false` (ou seja, "nunca perguntado"), e chama `markBatteryOptRequested()` logo após — independente do usuário aceitar ou recusar o diálogo do sistema.

Nenhuma outra parte do fluxo de notificações foi alterada.

### 47.1 Versionamento — v2.3.10

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.3.10 | 30 | Pedido de isenção de otimização de bateria passa a ser mostrado apenas uma vez (preferência persistida) |

---

## 48. Da v2.3.10 à v2.3.11 — backup automático em nuvem independente do app estar aberto

### 48.1 Problema

O agendamento diário do backup automático (v2.2.3: no máximo um upload por dia, às 13:09 ou depois, só se houver alteração pendente) rodava inteiramente dentro do processo do app: `AutoBackupScheduler.start()` lançava uma corrotina (`scheduledBackupLoop()`) que dormia até a próxima 13:09 e então rodava a checagem — se o processo fosse encerrado, esse timer morria com ele. Um usuário que fizesse alterações e não reabrisse o app por vários dias simplesmente não tinha nenhum backup automático nesse intervalo, mesmo com alterações pendentes — só a reabertura do app disparava o catch-up.

### 48.2 Solução — `CloudBackupWorker` (WorkManager)

Mesmo padrão já usado por `AlarmReconciliationWorker` desde a v2.3.8/v2.3.9 (ver seções 45 e 46): um `@HiltWorker` que delega inteiramente à lógica de decisão já existente, sem duplicá-la.

```kotlin
@HiltWorker
class CloudBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val autoBackupScheduler: AutoBackupScheduler
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            autoBackupScheduler.runScheduledBackupIfDue()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
```

- `AutoBackupScheduler.runScheduledBackupIfDue()` (antes `private`) passou a ser `internal`/pública para a classe — é a mesma função que já existia, com a mesma sequência de guards (signed in → `pendingBackup` → `lastAutoBackupDate != hoje` → hora ≥ 13:09) e a mesma chamada a `CloudBackupManager.backupNow()`. Nenhuma lógica de decisão foi duplicada ou reescrita.
- `AutoBackupScheduler.start()` perdeu o `scheduledBackupLoop()` (o timer em processo, agora redundante) — manteve a marcação de "alteração pendente" via `invalidationTrackerFlow`/DataStore e a checagem de catch-up ao abrir o app.
- `LoungeFlightControlApp.onCreate()` enfileira `CloudBackupWorker` como `PeriodicWorkRequestBuilder<CloudBackupWorker>(6, TimeUnit.HOURS)` via `enqueueUniquePeriodicWork(..., ExistingPeriodicWorkPolicy.KEEP, ...)` — mesmo padrão do job de reconciliação de alarmes. `KEEP` evita resetar o agendamento a cada abertura do app.

**Por que 6 horas e não outro intervalo:** rodar o check mais vezes ao dia não aumenta a frequência de upload — o guard `lastAutoBackupDate` e o mutex de upload em `CloudBackupManager.backupNow()` garantem no máximo um upload por dia, independentemente de quantas vezes a checagem rodar. O intervalo de 6h só reduz o atraso entre as 13:09 e o momento em que o backup de fato acontece quando o app não é aberto naquele dia (pior caso: até ~6h de atraso, nunca mais que isso). Um intervalo maior (ex.: 12h, como o job de alarmes) atrasaria mais o backup do dia; um intervalo menor que o mínimo de 15min do WorkManager não é possível, e não traria benefício real dado o guard diário.

### 48.3 Por que WorkManager é a escolha correta (não uma alternativa nova)

- **Reaproveita infraestrutura já existente e testada:** `Configuration.Provider`/`HiltWorkerFactory` já configurados em `LoungeFlightControlApp` desde a v2.3.8 — nenhum scaffolding novo foi necessário.
- **Sobrevive a reboot e a atualização do app sem código adicional:** o próprio WorkManager persiste o agendamento e se re-registra sozinho, o mesmo comportamento já confirmado para `AlarmReconciliationWorker`.
- **Alternativas descartadas:** `AlarmManager` bruto exigiria reimplementar manualmente a persistência do agendamento e o tratamento de boot (exatamente o problema que o `BootReceiver` tinha antes de ser migrado para WorkManager na v2.3.9 — ver seção 46.1); um `JobScheduler` direto teria a mesma limitação de exigir tratamento manual de boot e ofereceria menos garantias que o WorkManager já dá de graça. Não existe alternativa mais simples que também sobreviva ao processo do app morrer — introduzir uma segunda arquitetura paralela seria pior, não melhor.

### 48.4 O que NÃO mudou

`CloudBackupManager`, o formato/estrutura do backup (JSON + ZIP quando há capas), a integração com Google Drive, a autenticação, o fluxo de backup manual ("Fazer Backup Agora"), e a regra de negócio "um upload automático por dia, só quando há alteração pendente" — todos intactos. O único ponto alterado foi *quem dispara a checagem*.

### 48.5 Versionamento — v2.3.11

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.3.11 | 31 | Backup automático em nuvem passa a rodar via WorkManager (`CloudBackupWorker`), independente do app estar aberto |

---

## 49. Da v2.3.11 à v2.4.7 — voo ativo unificado, saída do app, correção definitiva do scroll de Viagens e novo Easter Egg

### 49.1 Regra de "voo ativo" unificada (v2.4.4)

Antes da v2.4.4, "Próximo Voo" (Home), "Voos Ativos" e "Vincular voo existente" tinham cada um sua própria lógica de filtro de data, e nenhum deles considerava se o voo já havia decolado no próprio dia — um voo só saía das listas na virada da data (`LocalDate`), não no instante da decolagem.

**Correção:** `FlightEntity.kt` ganhou `hasDeparted()`/`departureInstantMillis()` (cálculo do instante de partida ciente do offset, espelhando a lógica já usada em `FlightNotificationManager` para agendar alertas), e `isActive()` passou a ser a fonte única:

```kotlin
fun FlightEntity.isActive(): Boolean = date >= LocalDate.now().toString() && !hiddenFromActive && !hasDeparted()
```

Como o Room só emite quando o banco muda, e a passagem do tempo (voo decolando, virada do dia) não é uma mudança no banco, `HomeViewModel` e `FlightsViewModel` ganharam um "ticker" periódico (`Flow<Unit>` emitindo a cada 30s) aninhado num `combine()` já existente, forçando a reavaliação do filtro sem esperar a próxima escrita no Room.

### 49.2 Easter Egg antigo removido → animação de saída do app (v2.4.4/v2.4.5)

O Easter Egg de 7 toques em "Sobre" (seção 28.4, existente desde a v2.0.0) foi removido de `SettingsScreen.kt`. `SplashScreen.kt`/`PlaneCrossAnimation.kt` ganharam um parâmetro `reversed: Boolean = false`; quando `true`, o avião voa na direção oposta — implementado espelhando o canvas horizontalmente (`Modifier.graphicsLayer(scaleX = -1f)`), **não** revertendo o tempo de reprodução do Lottie (uma primeira tentativa com velocidade negativa, v2.4.2, fazia o avião parecer voar de marcha à ré; corrigida na v2.4.3).

`AppNavGraph.kt` ganhou um `BackHandler` habilitado apenas quando `navController.previousBackStackEntry == null` (raiz da navegação, nada para o Back voltar) e, desde a v2.4.5, exige dois toques dentro de ~2s (`lastBackPressAt`/`System.currentTimeMillis()`) — o primeiro só registra o timestamp (sem efeito visível, sem toast/diálogo); o segundo, dentro da janela, dispara `SplashScreen(reversed = true, onFinished = { activity?.finish() })`.

### 49.3 Causa raiz e correção definitiva do scroll da lista de "Viagens" (v2.4.6)

Uma primeira tentativa (v2.4.4) capturava `LazyListState.firstVisibleItemIndex`/`Offset` manualmente via `DisposableEffect(onDispose)` + `rememberSaveable`. Reduzia o sintoma mas não o eliminava, especialmente quando a viagem aberta estava em "Viagens anteriores".

**Causa raiz real:** `TravelsScreen.kt` tinha um `LaunchedEffect(isSearching)` para forçar "Viagens anteriores" aberta durante uma busca e restaurar o estado anterior ao limpar a busca. Esse efeito **reexecutava seu corpo toda vez que a tela era recomposta do zero** — o que acontece ao voltar de Detalhes da Viagem, já que o Navigation Compose descarta a composição da tela coberta e a recria ao popar de volta. Como `isSearching` valia `false` (sem busca ativa) tanto antes quanto depois dessa recriação, o efeito sempre caía no branch `else` e sobrescrevia `pastExpanded` (já corretamente restaurado por `rememberSaveable`) de volta para `false` — colapsando a seção logo após a restauração e fazendo o índice de rolagem, calculado para a lista "cheia", apontar para um item que não existia mais na lista colapsada.

**Correção:** um rastreador `wasSearching` (também `rememberSaveable`, persiste junto com `pastExpanded`) guarda o efeito — ele só reage quando `isSearching` **realmente muda de valor**, não a cada reentrada na composição:

```kotlin
var wasSearching by rememberSaveable { mutableStateOf(isSearching) }
LaunchedEffect(isSearching) {
    if (isSearching != wasSearching) {
        // ... mesma lógica de antes ...
        wasSearching = isSearching
    }
}
```

### 49.4 Notificações de voo (v2.4.1)

Três ajustes pontuais em `FlightNotificationManager.kt`/`FlightCards.kt`/`AppNavGraph.kt`: (1) notificações passaram a verificar a validade da janela antes de exibir, descartando notificações já obsoletas; (2) o botão de Check-in nos cards de voo passa a ficar oculto na 1h final antes da partida; (3) notificações de voo agora incluem deep link para a Timeline da viagem vinculada ao voo (novo deep link `loungeflightcontrol://home` cobre o caso do voo sem viagem vinculada, abrindo a Home em vez da aba Voos).

### 49.5 Novo Easter Egg: 7 toques em "Sobre" → decolagem do avião (v2.4.7)

Implementado em `SettingsScreen.kt`, reproduzindo fielmente a especificação de movimento (keyframes CSS) fornecida pelo design em `Dados/design_easteregg/Easter Egg - Voo Oculto.dc.html` — não um asset binário (Lottie/GIF/vídeo), mas um documento de especificação de animação, reproduzido com `Animatable`/`Modifier.graphicsLayer` (sem biblioteca nova).

**Gatilho:** contador local (`remember`, não persistido) na linha "Sobre"; cada toque cancela o timer anterior e inicia um novo de 1.600ms — se esse intervalo estourar, a contagem reinicia. No 7º toque dentro da janela: dispara a animação e trava novos toques por 2.600ms. Sair da tela "Sobre" descarta a composição e reinicia a contagem naturalmente (estado é `remember`, não `rememberSaveable`).

**Animação (~1,5s total):** o ícone `info` do badge dá lugar ao ícone `flight` (crossfade + leve giro), o badge pulsa (glow via borda animada), e um ícone `flight` sobreposto em nível de tela (posição capturada via `onGloballyPositioned`/`positionInWindow`, não hardcoded) decola do centro do badge em trajetória diagonal — com um rastro (`contrail`) — encolhendo e desaparecendo. Ao final, tudo volta ao estado normal; nenhum dado, configuração ou versão exibida é alterado.

**Este é um Easter Egg diferente do que existia até a v2.0.0** (ver seção 28.4) — aquele reproduzia a animação da splash cruzando a tela; este é uma animação nova, específica do badge "Sobre", sem reutilizar `PlaneCrossAnimation`.

> **Nota (adicionada na v3.3.52):** em algum ponto não documentado nesta sessão entre a v2.4.7 e a v3.3.50, o destino dos 7 toques em "Sobre" passou a ser a tela de créditos (`CreditsScreen.kt`) em vez da animação de decolagem descrita acima — não há registro disponível para precisar quando essa troca ocorreu. Na v3.3.52, o gesto de 7 toques em si foi **removido por completo** (ver "Estado atual (v3.3.52, `versionCode` 156)" abaixo); esta subseção 49.5 permanece como registro histórico do easter egg que existiu.

### 49.6 Versionamento — v2.4.1 a v2.4.7

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.4.1 | 33 | Validação de notificações, botão Check-in oculto na última hora, "Próximo Voo" auto-avança, deep link para Timeline/Home |
| 2.4.2 | 34 | `reversed` em `PlaneCrossAnimation` (primeira tentativa, revertida na v2.4.3) |
| 2.4.3 | 35 | Correção da direção da animação reversa (espelhamento, não reversão de tempo) |
| 2.4.4 | 36 | Regra de voo ativo unificada; Easter Egg antigo removido → animação de saída do app; 1ª tentativa de correção do scroll de Viagens |
| 2.4.5 | 37 | Confirmação de saída com toque duplo no Back (~2s) |
| 2.4.6 | 38 | Causa raiz e correção definitiva do scroll de Viagens |
| 2.4.7 | 39 | Novo Easter Egg: 7 toques em "Sobre" → decolagem do avião |

> **Nota:** o `versionCode` salta de 31 (v2.3.11) para 33 (v2.4.1) — não há registro disponível (código, commits ou documentação) de uma eventual v2.4.0/versionCode 32; se existiu, não é reconstruída aqui por falta de evidência (ver também `CHANGELOG.md`).

---

## 53. Da v2.4.15 à v2.5.0 — base de cidades local (IBGE + GeoNames) e seletor estruturado de localização

### 53.1 Nova tabela `cities` (Room) + seed a partir de `cities.json`

`app/src/main/assets/cities.json` (26.829 registros: 5.571 municípios do IBGE + ~21 mil cidades internacionais do GeoNames, licença CC BY 4.0) foi incorporado ao app seguindo exatamente o mesmo padrão já usado para `lounges_seed.json`: `CitySeedDto`/`toEntity()` (`CitySeedModels.kt`), carregamento via `LoungeSeedLoader.loadCities()` (reaproveitado — já era genérico o bastante para qualquer asset JSON), e um passo `seedCitiesIfNeeded()` em `DatabaseSeeder.kt`, gated por uma nova chave DataStore (`UserPreferences.citiesSeedVersion` vs `SeedData.CURRENT_CITIES_SEED_VERSION = 1`).

Diferença deliberada em relação ao padrão de lounges: `CityDao.insertAll()` usa `OnConflictStrategy.IGNORE` (não "if missing" nem `REPLACE`) porque `cities` é uma tabela de referência puramente imutável — o usuário nunca cria/edita uma linha, então não existe conceito de `isCustom`. Isso também garante que uma futura atualização de `cities.json` (bump de `CURRENT_CITIES_SEED_VERSION`) só adicione linhas novas, sem jamais renumerar/tocar o `id` autoGenerate de uma linha já inserida — importante porque não existe FK formal entre as entidades de viagem e `cities` (ver 53.2), então nada depende desse id além da leitura pontual no momento da seleção.

Nova entidade `CityEntity` (`city, state, country, countryCode, searchKey`) com índice em `searchKey` — uma coluna pré-computada em `String.normalizeForSearch()` (função já existente no projeto, reaproveitada tal como está: minúsculas + remoção de diacríticos via `java.text.Normalizer`) para permitir busca `LIKE` case/acento-insensível sem recalcular a normalização a cada consulta. `MIGRATION_28_29` cria a tabela `cities` (`AppDatabase` version 28 → 29) — o seed em si não roda na migration (SQL puro não tem acesso ao asset JSON), só a estrutura da tabela.

### 53.2 Localização estruturada nas entidades de viagem (sem FK formal para `cities`)

`TravelEntity`, `TravelDestinationEntity` e `TravelLodgingEntity` ganharam, cada uma, duas novas colunas nullable: `state` e `countryCode` (em `TravelEntity` chamadas `destinationState`/`destinationCountryCode`, para manter o prefixo já usado por `destinationCity`). Os campos já existentes (`destinationCity`/`stateCountry` em `TravelEntity`; `city`/`stateCountry` nas outras duas) foram **preservados exatamente como estavam** — continuam sendo a única fonte lida por todo o resto do app (`TravelsScreen`, `TravelDetailScreen`, `TravelerProfileCalculator`, `AlarmReconciler`, `FlightCards.kt` etc.), então nenhum desses arquivos precisou de alteração. As duas colunas novas só existem para guardar o detalhamento extra (estado/código do país) quando a origem é uma seleção estruturada — nada mais no app hoje as lê além do próprio picker ao recarregar um registro para edição.

Deliberadamente **não** foi criada uma FK/coluna `cityId` referenciando `cities.id`: como o id é um `Long` autoGenerate sem uma chave natural estável no JSON de origem, depender dele para reconstruir a localização após um backup/restore em outro dispositivo (onde a ordem de inserção do seed determina o id) seria frágil. Em vez disso, a viagem/destino/hospedagem guarda os 4 campos de localização (city/state/country/countryCode) diretamente, de forma autocontida — a mesma lógica de "denormalizar para não depender de outra tabela" já usada em vários pontos do app.

### 53.3 Componente `CitySelector` — seleção-somente, sem texto livre

Novo composable reutilizável `ui/components/CitySelector.kt` + `CityLookupViewModel` (wrapper fino sobre `CityRepository`, mesmo padrão stateless do já existente `AutocompleteViewModel` — múltiplas instâncias de `CitySelector` na mesma tela compartilham a mesma instância do ViewModel injetada pelo Hilt sem conflito, porque o estado de busca/sugestões fica local a cada `CitySelector`, não no ViewModel).

Diferença de comportamento central em relação ao `AutocompleteTextField` já existente: o texto digitado pelo usuário nunca é "commitado" como valor — ele só alimenta a busca local (`CityRepository.search()`, debounce de 200ms, normaliza a query e faz `LIKE` por prefixo/palavra contra `searchKey`, limitado a 20 resultados, prefixos exatos ranqueados primeiro). O valor efetivo (`city`/`state`/`country`) só muda via `onSelect` (usuário tocou numa sugestão da lista) ou `onClear` (botão "X", visível apenas quando há algo selecionado) — não existe caminho para salvar uma cidade que não veio da base. O campo mostra a cidade de forma compacta e, abaixo, uma legenda com "Estado, País" quando presentes (tanto para uma seleção nova quanto para texto legado que já tinha essa info).

### 53.4 Onde o seletor substituiu campos de texto livre

- `TravelEditScreen.kt`/`TravelEditViewModel.kt`: os dois campos "Cidade/Estado de destino" + "País" do destino principal viraram um único `CitySelector` ("Cidade/Estado/País"); os mesmos dois campos em cada linha de "destino extra" (`TravelDestinationEntity`) também. `TravelEditUiState.canSave` deixou de exigir `destinationCity` não-vazio — a cidade da viagem passou a ser genuinamente opcional (conforme pedido explicitamente), já que não há mais como digitar manualmente algo que não está na base.
- `TravelLodgingFormSheet.kt`: os campos "Cidade/Estado" + "País" da hospedagem também viraram um único `CitySelector`.
- Fora de escopo, confirmado por análise de código antes de implementar: `TravelOtherTransportEntity.origin/destination` (texto livre por natureza — geralmente uma estação/aeroporto, não uma cidade) e `TravelCarRentalEntity` (só tem `agency`, nenhum campo de localização) não foram tocados.

### 53.5 Migração de dados antigos (texto livre → estruturado), sem apagar nada

`DatabaseSeeder.migrateLegacyTravelLocationsIfNeeded()` roda uma única vez (gated por `UserPreferences.legacyLocationMigrationDone`), depois do seed de cidades, e percorre todas as viagens/destinos/hospedagens cujo `countryCode` estruturado ainda seja nulo. Para cada uma, extrai um candidato de nome de cidade do texto livre (tudo antes do primeiro "/" ou ","), normaliza e busca **match exato** (não `LIKE`) em `cities.searchKey`; se houver um `country` livre preenchido, filtra também por ele. Só grava o resultado quando existe exatamente uma correspondência (`singleOrNull()`) — zero ou duas-ou-mais correspondências deixam o registro exatamente como estava, sem qualquer escolha arbitrária (ex.: "São José" sem país fica ambíguo entre várias cidades brasileiras e não é convertido). Os campos de texto legado (`destinationCity`/`stateCountry`, `city`/`stateCountry`) nunca são alterados por essa migração — só as duas colunas novas (`state`/`countryCode`) são preenchidas quando há segurança suficiente.

### 53.6 Backup/restore e atribuição de dados

Nenhuma mudança foi necessária em `BackupModels.kt`/`BackupManager.kt`: `TravelEntity`/`TravelDestinationEntity`/`TravelLodgingEntity` já são serializadas por inteiro (como `salas`), então as duas colunas novas de cada uma entram automaticamente no backup; por serem `String? = null`, um backup antigo sem esses campos desserializa normalmente com `null` (mesmo mecanismo de compatibilidade retroativa já usado em toda a base). A tabela `cities` em si, por ser dado de referência puramente imutável e reconstituído localmente a partir do asset bundlado, foi deliberadamente deixada fora do backup — mesmo tratamento dado a `AutocompleteEntryEntity`.

Atribuição das fontes ("Dados de cidades: IBGE e GeoNames.org (CC BY 4.0)") adicionada como uma quarta linha no bloco "Sobre" de `SettingsScreen.kt` (Configurações → Sobre), abaixo do copyright — não havia uma tela de créditos/licenças dedicada até agora, então esse foi o local existente mais apropriado.

### 53.7 Versão

`versionCode` 47 → 48, `versionName` "2.4.15" → "2.5.0" (bump de minor, não patch, por ser uma funcionalidade nova relevante — mesmo critério usado para Perfil do Viajante em v2.2.0).

---

## 52. Da v2.4.14 à v2.4.15 — fix de origem de sala custom no restore, filtros de Salas VIP em duas linhas, data localizada em "Vincular voo existente"

### 52.1 Fix: `BackupManager` forçava `isCustom` errado ao restaurar salas do usuário

Investigando um relato de que uma sala custom não aparecia em "Minhas Salas" após restaurar um backup, a causa foi isolada por comparação de dois exports (com/sem a sala): a sala restaurada tinha `isCustom = false` gravado no JSON, apesar de seu `id` (UUID) não pertencer ao catálogo seed — ou seja, era claramente do usuário, mas com a origem errada.

Causa raiz em `BackupManager.kt` (bloco de restauração de `BackupSection.SALAS`): `backupUserCreatedSalas = data.salas.filter { it.id !in seedLoungeIds }` já identifica corretamente quais salas são do usuário, mas a reinserção (`salaVipDao.insertSalas(backupUserCreatedSalas)`) confiava cegamente no `isCustom` serializado no arquivo. Um backup feito antes desse campo existir (ou antes do backfill de origem de uma restauração anterior) sempre teria `isCustom = false` (default de `SalaVipEntity`), e restaurar esse backup reintroduzia a sala com a origem errada — de forma permanente, já que o backfill de `DatabaseSeeder` só roda uma vez por instalação.

**Correção:** `backupUserCreatedSalas` agora aplica `.map { it.copy(isCustom = true) }` antes da reinserção — já que o próprio filtro por `seedLoungeIds` é a fonte da verdade sobre o que é sala do usuário, não há necessidade de confiar no valor do arquivo.

### 52.2 Salas VIP: filtros reorganizados em duas linhas (categoria mutuamente exclusiva)

A tela de Salas VIP tinha três linhas de chips: (1) Todos/Favoritos/Programas — cumulativos com as demais; (2) Todos/Nacionais/Internacionais — introduzida em rodada anterior; (3) Todos/Minhas Salas — adicionada na v2.4.14. As linhas 2 e 3 foram unificadas em uma única linha com quatro chips (`Todos`, `Nacionais`, `Internacionais`, `Minhas Salas`), agora mutuamente exclusivos entre si — nenhuma combinação entre eles é permitida.

Implementação em `LoungesViewModel.kt`: os dois `StateFlow` que já existiam (`_classificationFilter` e `_originFilter`) e suas respectivas chaves de persistência em `UserPreferences` (`loungesClassificationFilter`, `loungesOriginFilter`) foram mantidos sem nenhuma mudança estrutural — apenas `setClassificationFilter()` e `setOriginFilter()` passaram a resetar o outro `StateFlow` (e sua persistência) para `All` sempre que chamados, garantindo mutualmente exclusividade sem precisar unificá-los num terceiro tipo/chave nova. Em `LoungesScreen.kt`, a segunda e a terceira `Row` de chips foram fundidas em uma só; o chip "Minhas Salas" usa `selected = state.originFilter == LoungeOriginFilter.Mine` e os três chips de classificação usam `selected = state.originFilter == LoungeOriginFilter.All && state.classificationFilter == chip.filter` (o "Todos" da linha fundida só aparece selecionado quando nenhum dos outros três está ativo). A primeira linha (Favoritos/Programas) não foi tocada e continua cumulativa com a linha fundida.

### 52.3 Vincular voo existente: data formatada por idioma nos cards

Nos cards de voos disponíveis em `TravelFlightLinkPicker.kt` (Viagem → Adicionar voo → Vincular voo existente), a data era interpolada diretamente no formato ISO bruto armazenado (`item.flight.date`, ex. `2026-08-12`). Adicionada uma função privada `formatLinkFlightDate()`, escopada só a este arquivo (não reaproveitando o `formatDateDisplay()` já existente em `TravelFormComponents.kt`, que é usado em outras telas, sempre renderiza `dd/MM/yyyy` fixo com barras, e não é sensível a idioma — alterá-lo arriscaria regressão fora do escopo pedido): decide a ordem dia/mês com base em `Locale.getDefault().language` (mesma fonte que `SettingsScreen.kt` já usa para formatação de data de backup, refletindo corretamente o idioma escolhido em Configurações via `AppLocaleManager`'s context wrap) — `"$day-$month-$year"` em português, `"$month-$day-$year"` em inglês, ambos com hífen. Só a apresentação mudou: `item.flight.date` continua sendo a string ISO usada, sem alteração, na comparação de período (`inRange`) e em `onSelect`.

### 52.4 Versão

`versionCode` 46 → 47, `versionName` "2.4.14" → "2.4.15".

---

## 51. Da v2.4.11 à v2.4.14 — origem de Salas VIP, aviso de voo fora do período, remoção do card de transporte

> As versões 2.4.12 (`versionCode = 44`) e 2.4.13 (`versionCode = 45`) não têm seção própria — cada entrega trouxe instrução explícita de não atualizar a documentação naquele momento (a v2.4.12 tratou de uma expansão do catálogo de salas; a v2.4.13, de uma correção pontual no fluxo de restauração de backup).

### 51.1 Salas VIP: origem STANDARD/USER + filtro "Minhas Salas"

`SalaVipEntity` ganhou `isCustom: Boolean = false` (`MIGRATION_27_28`, versão 27 → 28), mesmo padrão de `AirlineEntity.isCustom`: `false` = sala do catálogo padrão embutido no app (STANDARD), `true` = sala criada pelo usuário via `SalaEditScreen` (USER). `LoungeSeedModels.kt.toEntity()` seta `isCustom = false` para todo o catálogo de seed. `SalaEditViewModel.save()` seta `isCustom = existing?.isCustom ?: true` — preserva a origem ao editar, e só marca USER uma sala nova.

Como a coluna não existia antes, um backfill único gated por DataStore (`DatabaseSeeder.backfillLoungeOriginIfNeeded()`, chave `lounge_origin_backfilled`) roda uma vez após `seedLoungesIfNeeded()`: qualquer sala já no banco cujo `id` não esteja no catálogo de seed embutido (`loungeSeedLoader.loadLounges().map { it.id }.toSet()`, mesma técnica já usada em `BackupManager.hasUserData()`) é marcada `isCustom = true`. Isso cobre tanto o usuário atual quanto qualquer sala restaurada de um backup antigo, sem exigir nenhuma mudança em `BackupManager.kt` — a entidade inteira já é serializada/restaurada como um objeto opaco.

`LoungesViewModel.kt` ganhou um terceiro filtro independente e combinável, `LoungeOriginFilter` (`All`/`Mine`), seguindo o mesmo padrão de `LoungeFilter`/`LoungeClassificationFilter`: `StateFlow` próprio, persistência em `UserPreferences.loungesOriginFilter` (DataStore), e combinação via `combine(_filter, _classificationFilter, _originFilter) { ... Triple(...) }`. `LoungesScreen.kt` ganhou uma terceira linha de chips ("Todos"/"Minhas Salas"). Os filtros continuam cumulativos (E lógico) entre si e com a busca por texto.

**Bug pré-existente identificado, não corrigido (fora de escopo):** `SalaEditViewModel.save()` não preserva `classificacao` (NACIONAL/INTERNACIONAL) ao editar uma sala — toda edição de qualquer sala volta silenciosamente para NACIONAL. Sinalizado via task separada ("Fix SalaEditViewModel dropping classificacao on edit"), não corrigido nesta rodada por instrução explícita de escopo mínimo.

### 51.2 Vincular voo existente: voos fora do período da viagem ficam visíveis, porém desabilitados

`TravelFlightLinkPicker.kt` passou a receber `travelStartDate`/`travelEndDate` (repassados por `TravelDetailScreen.kt` a partir da `TravelEntity` da viagem atual). A lista de voos ainda vinculável (`TravelDetailViewModel.flightSplitFlow`/`FlightSplit.linkable` — inalterado, continua excluindo apenas voos já vinculados a alguma viagem) agora renderiza cada item com `inRange = item.flight.date >= travelStartDate && item.flight.date <= travelEndDate` (mesma comparação lexicográfica ISO `yyyy-MM-dd` já usada em `FlightsViewModel.kt`, `TravelTransportFormSheet.kt`, `TravelLodgingFormSheet.kt`, `TravelCarRentalFormSheet.kt` — nenhuma nova função de comparação de datas foi criada).

Voos fora do período continuam na lista (não são filtrados/ocultados) mas com `Modifier.alpha(0.4f)`; ao tocar, em vez de vincular, é exibido `Toast.makeText(ctx, "Voo fora do seu período de viagem", Toast.LENGTH_SHORT).show()` (mesmo padrão de feedback transitório já usado na cópia de localizador em `FlightCards.kt`) e nenhum vínculo é feito. Voos dentro do período mantêm o comportamento de seleção/vínculo exatamente como antes.

### 51.3 Remoção do card "Complete sua viagem" da Home

O card não era um componente isolado — era o estado `NO_TRANSPORT` do onboarding progressivo único da Home (`HomeOnboardingState`, ver seção 26), que evolui `NO_CARD → NO_FLIGHT → NO_TRAVEL → NO_LODGING → (NO_TRANSPORT) → NONE` mostrando só um card por vez. Removido: o valor `NO_TRANSPORT` do enum, o branch `otherTransports.isEmpty() -> HomeOnboardingState.NO_TRANSPORT` em `HomeViewModel.kt`, a dependência de `TravelOtherTransportRepository` (agora não usada nesse cálculo), e o branch correspondente em `HomeScreen.kt` que renderizava o `OnboardingCard`. As strings `home_onboarding_no_transport_{title,message,cta}` foram removidas (confirmado, via busca no projeto, que não eram usadas em nenhum outro lugar).

Uma viagem sem transporte complementar simplesmente não mostra nenhum card no lugar — sem substituição por estado vazio, aviso ou novo incentivo. O onboarding propriamente dito (`NO_CARD`/`NO_FLIGHT`/`NO_TRAVEL` — cartão, voo e viagem) e o estado `NO_LODGING` (hospedagem, card com texto diferente, não mencionado nesta rodada) permanecem 100% intactos, assim como o recurso de Outro Transporte em si (criar/editar/excluir/visualizar em `TravelTransportFormSheet.kt` e afins).

### 51.4 Versão

`versionCode` 45 → 46, `versionName` "2.4.13" → "2.4.14".

---

## 50. Da v2.4.7 à v2.4.11 — gate implementado e revertido + novos valores de exemplo

> As versões 2.4.8 (`versionCode = 40`) e 2.4.9 (`versionCode = 41`) não têm seção própria — cada entrega trouxe instrução explícita de não atualizar a documentação naquele momento.

### 50.1 Portão de embarque (gate) — implementado e depois revertido, nunca publicado

Entre a v2.4.7 e esta versão, foi implementada (e chegou a ser preparada como v2.4.10, nunca de fato lançada) uma consulta automática ao portão de embarque (`originGate`) nas notificações "Embarque aberto"/"Embarque fechando", reaproveitando o fluxo já existente `CloudRunFlightProvider` → Cloud Run → AeroDataBox, com cache temporário no DataStore entre as duas notificações.

**Por que foi revertida:** testes diretos contra o endpoint do Cloud Run (`GET /flight?airlineCode=..&flightNumber=..&date=..`) mostraram que a AeroDataBox não retorna `originGate` de forma confiável na janela em que a notificação "Embarque aberto" precisa dele (50–80 min antes da partida) — voos ainda não partidos consistentemente retornaram `"originGate":""`; só um voo já decolado horas antes retornou um valor não-vazio. Ou seja, o código funcionava corretamente ponta a ponta, mas a fonte de dados não tinha a informação disponível no momento útil.

**O que foi revertido no Android (v2.4.11):**
- `FlightLookupResult`/`CloudRunFlightProvider.kt`: campo `originGate` removido (parse de volta ao estado anterior, só `arrivalTimeLocal` defensivo).
- `FlightNotificationManager.scheduleAlertsForFlight()`: `BoardingAlertExtras`, extras extras de portão no `Intent` e o corpo pré-renderizado com portão vazio foram removidos — "Embarque aberto"/"Embarque fechando" voltaram a ser agendadas exatamente como check-in/aeroporto, com `title`/`body` fixos no agendamento.
- `FlightAlarmReceiver`: voltou a ser um `BroadcastReceiver` puro, sem `@AndroidEntryPoint`, sem `FlightApiPreferences` injetado, sem `goAsync()`/coroutine/`withTimeoutOrNull` — todas as notificações voltaram ao caminho 100% síncrono (`manager.notify()` direto).
- `FlightApiPreferences.kt`: `setCachedGate`/`getCachedGate`/`clearCachedGate` e a chave dinâmica `"gate_cache_<flightId>"` foram removidos — nenhuma chave de gate é mais gravada no DataStore `"flight_settings"`.
- Textos das notificações: `notif_boarding_open_body`/`notif_boarding_closing_body` (pt/en) voltaram à versão sem `%5$s`/`%4$s` de portão (ver 50.2).

**Não alterado nesta reversão:** o backend Cloud Run (`lounge-flight-control-api`) continua retornando `originGate` — só o Android parou de consumir o campo. Nenhuma migration Room, `BackupData`, `FlightEntity`, tela, `AlarmManager`, request code, canal `flight_alerts`, deep link ou horário de disparo foi tocado.

### 50.2 Textos das notificações — estado final (idêntico ao pré-gate, v2.4.7)

| | v2.4.7 / v2.4.11 (atual) | v2.4.10 (implementada, nunca publicada, revertida) |
|---|---|---|
| Embarque aberto (corpo) | `"{cia} {voo} ({origem}→{destino}) — embarque aberto. Dirija-se ao portão."` | `"...Dirija-se ao portão {gate}."` |
| Embarque fechando (corpo) | `"Última chamada! Embarque do voo {cia} {voo} para {destino} encerrando. Apresse-se!"` | `"...Corra para o portão {gate}!"` |

### 50.3 Valores de exemplo no formulário de voo (preservado nesta reversão)

`FlightFormScreen.kt`: placeholder do campo Assento `"12A"` → `"6C"`; placeholder do campo Localizador `"ex: DFP123"` → `"ex: TRIPTC"`. Puramente cosmético — nenhuma regra de validação, tamanho máximo ou persistência foi alterada. Não fazia parte do recurso de gate e foi preservado integralmente na reversão.

### 50.4 O que explicitamente NÃO mudou

Room, migrations, `BackupData`/`BackupManager`, `FlightEntity`, telas de cadastro/edição de voo, qualquer tela que exiba dados do voo, `AlarmManager`, request codes, canal `flight_alerts`, deep links, navegação, horários de disparo dos 4 alertas, cálculo nacional/internacional, `AeroDataBoxProvider.kt` (cliente direto legado, já não usado em produção), backend Cloud Run.

### 50.5 Versionamento — v2.4.11

| Versão | versionCode | Mudança principal |
|--------|-------------|--------------------|
| 2.4.11 | 43 | Reversão completa do gate nas notificações de embarque (implementado como v2.4.10, nunca publicada); valores de exemplo do formulário de voo preservados |

---

## 54. Auditoria de Segurança (2026-08-31)

Auditoria completa, **somente leitura**, do código-fonte e do APK Release já compilado — nenhum arquivo de código, configuração ou dependência foi alterado. O relatório completo, item a item (severidade, cenário de exploração, impacto, recomendação, prioridade), vive em **`KNOWN_ISSUES.md`, seção 5 (Security Findings)** — não duplicado aqui para não haver duas fontes de verdade divergentes. Resumo:

- **Achado mais sério (Alta):** o backend Cloud Run próprio de consulta de voos (`CloudRunFlightProvider`, ver seção 8) não exige nenhuma autenticação do cliente — qualquer pessoa que descubra a URL (visível no APK) pode chamá-lo diretamente, sem usar o app. Ver `KNOWN_ISSUES.md` SEC-001.
- **Segundo achado (Alta):** a chave RapidAPI configurada em `local.properties` foi **confirmada presente em texto puro** dentro do `classes.dex` do `app-release.apk` já compilado — mesmo com R8/minificação ativos — apesar de nenhum caminho de código ativo hoje efetivamente usá-la para chamar a RapidAPI (`AeroDataBoxProvider` é código morto, nunca instanciado). Isso **corrige uma afirmação anterior desta mesma seção 8**, que dizia estar removida — ver a nota de correção inserida diretamente na seção 8 acima. Ver `KNOWN_ISSUES.md` SEC-002.
- Achados adicionais de severidade Média/Baixa/Informativa: backup local/nuvem sem verificação de integridade (SEC-003), `allowBackup=true` com banco/DataStore completos nas regras de extração (SEC-004), campo legado de "chave de API personalizada" ainda persistido/exportado em texto puro mesmo sem UI (SEC-005), e-mail do usuário logado em `Log.i` de build Release (SEC-006), ausência de certificate pinning (SEC-007) e de verificação de integridade do próprio app/Play Integrity (SEC-008) — ambas classificadas como melhoria recomendada, não vulnerabilidade ativa.
- **Nenhum problema encontrado** em: WebView (inexistente no app), bypass de validação TLS, `PendingIntent` mutável, cleartext traffic, componentes Android exportados sem necessidade, SQL injection via backup, deserialização insegura, ou permissões excessivas no Manifest.
- Nenhuma correção foi implementada nesta tarefa — auditar e documentar era o escopo explícito. Plano de correção priorizado em `KNOWN_ISSUES.md` § 5.7.

---

## 55. Módulo Viajantes (v3.1.0, `versionCode` 92)

**O que é:** cada Viagem (`TravelEntity`) passou a ter seus próprios "viajantes" — **nunca** um cadastro global de pessoas. A mesma pessoa em duas viagens diferentes é dois registros independentes, nunca reconciliados entre si.

**Entidade:** `TripParticipantEntity` (tabela `trip_participants`, `data/local/entity/TripParticipantEntity.kt`) — `id`, `tripId` (FK → `travels`, `ON DELETE CASCADE`), `name`, `isOwner: Boolean`, `createdAt`. `isOwner` é o identificador **estável e não-textual** do proprietário do app (a pessoa por trás de `UserPreferences.nomeUsuario`) — nunca o nome, que pode mudar.

**Migration:** `MIGRATION_30_31` (`AppMigrations.kt`) — cria `trip_participants`, puramente aditiva.

**Camadas:** `TripParticipantDao` (a query de remoção só apaga linhas com `isOwner = 0` — a regra "proprietário nunca removível" é garantida também no nível de dados, não só na UI) → `TripParticipantRepository` → consumida por `TravelEditViewModel`/`TravelEditScreen` (seção "Viajantes", adicionar/remover) e `TravelDetailViewModel`/`TravelDetailScreen` (contagem no cabeçalho, lista somente-leitura).

**Regras de negócio:**
- O proprietário é incluído automaticamente em toda viagem nova, com o nome atual de `nomeUsuario`.
- Viagens já existentes (pré-v3.1.0) e viagens restauradas de backup recebem o proprietário automaticamente via `DatabaseSeeder.ensureTripOwnersIfNeeded()` (roda a cada abertura do app, idempotente — verifica se já existe um `isOwner=1` antes de inserir, nunca duplica) e via `BackupManager` (mesma checagem, aplicada por viagem restaurada).
- Alterar `nomeUsuario` em Configurações propaga automaticamente para o participante-proprietário de **todas** as viagens (`SettingsViewModel.setNome()` → `TripParticipantRepository.renameAllOwners()`, um único `UPDATE ... WHERE isOwner = 1`) — nunca toca nos demais viajantes, mesmo que tenham o mesmo nome.
- Toda viagem tem sempre pelo menos um viajante (o proprietário).

**Backup:** `BackupData.travelParticipants: List<TripParticipantEntity>` — seção TRAVELS existente, sem seção nova. Backups antigos (sem o campo) restauram normalmente; o proprietário é garantido em cada viagem restaurada.

---

## 56. Módulo Despesas e Acertos (v3.1.0 `versionCode` 93 / v3.1.1 `versionCode` 94)

> **SUPERADO pela seção 68 (v3.3.25/v3.3.26):** o modelo de "Fechar e calcular despesas"/`SettlementEntity`/acerto líquido por moeda descrito abaixo deixou de ser o mecanismo de Acertos do app — preservado aqui só como registro histórico da decisão original. `SettlementEntity`/`ExpenseClosureEntity` continuam no schema/backup por compatibilidade, mas não são mais escritos por nenhuma ação do usuário.

**O que é:** despesas por viagem, com rateio entre os Viajantes (seção 55) e cálculo de acertos ("quem deve quanto para quem"). Reutiliza `TripParticipantEntity` integralmente — nenhum cadastro paralelo de pessoas.

**Entidades novas** (`data/local/entity/`):
- `ExpenseEntity` (`expenses`) — descrição, `amountMinor: Long` (centavos, nunca `Double`), moeda (`ExpenseCurrency.code`), data, `paidByParticipantId`/`paidByName`, `splitMode` (`EQUAL`/`CUSTOM`).
- `ExpenseShareEntity` (`expense_shares`) — o rateio **resolvido e concreto** de uma despesa: um registro por participante com seu valor individual. Mesmo quando o usuário seleciona "Todos", o que é gravado são os IDs concretos dos participantes daquele momento — nunca uma regra abstrata — para que remover um viajante depois não altere despesas antigas.
- `SettlementEntity` (`settlements`) — um acerto "`from` deve `amount` para `to`" por moeda, com `isPaid: Boolean`.
- `ExpenseClosureEntity` (`expense_closures`) — estado aberto/fechado por viagem; ausência de linha = aberta (default para toda viagem, inclusive as que predatam o módulo).

**Nenhuma FK para `trip_participants`** em `paidByParticipantId`/`participantId`/`fromParticipantId`/`toParticipantId` — decisão deliberada: cada uma dessas entidades também grava um *snapshot* do nome completo (`paidByName`, `participantName`, `fromName`/`toName`) no momento do registro, para que uma despesa/acerto continue mostrando o nome corretamente mesmo depois de o viajante ser removido da viagem.

**Migration:** `MIGRATION_31_32` — cria as 4 tabelas acima, puramente aditiva. Versão do banco: 31 → 32.

**Cálculo (`domain/usecase/`):**
- `ExpenseSplitCalculator.equalSplit()` — divisão exata em centavos; quando não divide igualmente, o resto inteiro vai para o proprietário (ou o primeiro participante, se o proprietário não estiver selecionado).
- `ExpenseSplitCalculator.isValidCustomSplit()` — soma dos valores personalizados deve bater exatamente com o total, sem tolerância de centavo.
- `SettlementCalculator.calculate()` — recebe totais pagos/devidos já agrupados por moeda (nunca soma/converte entre moedas) e gera os acertos **diretamente** dos saldos líquidos por pessoa (dois ponteiros ordenados alfabeticamente) — deliberadamente **sem** algoritmo de otimização do número de transferências. Uma pessoa com saldo líquido zero nunca aparece, o que também garante que nenhum autoacerto (pessoa devendo para si mesma) seja gerado.
- `MoneyFormatter`/`MoneyInput` (`domain/util/`) — entrada aceita só vírgula como separador decimal (ponto é descartado); exibição sempre com vírgula decimal e ponto de milhar, para as 4 moedas suportadas.

**Moedas:** `ExpenseCurrency` enum — `BRL (R$)`, `USD ($)`, `PESO (₱)`, `EUR (€)`. Moeda padrão de uma despesa nova é determinada pelo **idioma do app** (`UserPreferences.appLanguage`), nunca por região/locale do dispositivo. Trocar a moeda de uma despesa nunca converte valores — só troca o rótulo.

**Fechar e calcular / reabrir:** `SettlementRepository.closeAndCalculate()` apaga os acertos anteriores da viagem e gera um novo conjunto a partir das despesas atuais, marca a viagem como fechada (edição de despesas bloqueada na UI). `reopen()` só limpa o flag — os acertos previamente calculados permanecem até o próximo fechamento. Qualquer alteração financeira numa despesa (`ExpenseRepository.save()`/`delete()`) zera `isPaid` de **todos** os acertos da viagem, nunca só do afetado.

**Navegação:** `Screen.Expenses`/`ExpenseForm`/`ExpenseDetail`/`Settlements` (`ui/navigation/Screen.kt`) — acessadas a partir de um botão "Despesas" no rodapé da Timeline de `TravelDetailScreen`.

**Backup:** `BackupData.expenses`/`expenseShares`/`settlements`/`expenseClosures` — mesma seção TRAVELS, sem seção nova. `BackupData.version` 9 (era 7 no início da sessão que criou o módulo).

**Ajustes de refinamento (v3.1.1, `versionCode` 94):** mensagem de diferença no rateio personalizado agora informa o valor exato ("A diferença é de - R$ 1,00"); botão "Despesas" na Timeline ganhou `navigationBarsPadding()` (não fica mais atrás da barra de navegação do Android); botão "Marcar como pago" nos cards de Acertos alinhado à direita, abaixo da frase; cards de despesa mostram "Dividir entre: Todos" (em vez de listar todos os nomes) quando o rateio cobre exatamente todos os viajantes atuais da viagem — só exibição, os IDs concretos continuam gravados; nova despesa passou a iniciar com "Todos" pré-selecionado em "Dividir entre" (antes só o proprietário), mantendo Divisão Igual como padrão — edição de despesa existente não é afetada, sempre carrega os participantes/modo já salvos.

---

## 57. Filtros combináveis de Salas VIP e "Próxima viagem" (v2.10.9–v2.10.10)

**Filtro "Próxima viagem" (v2.10.9):** nova opção de filtro em Salas VIP, usando a mesma seleção de "próxima viagem" e mesmo cálculo de aeroportos (origem/conexão/destino) já usado pela seção "Salas para sua próxima viagem" da Home — extraído para `domain/usecase/NextTripResolver.kt`, única fonte de verdade compartilhada entre `HomeViewModel` e `LoungesViewModel`, para garantir que as duas telas nunca divirjam.

**Filtros combináveis (v2.10.10):** os filtros de Salas VIP deixaram de ser mutuamente exclusivos em cada linha:
- Linha 1 (programas de acesso): múltiplos programas selecionados combinam via **OR** (mostra salas aceitas por qualquer um deles); Favoritos combina via AND com o resultado.
- Linha 2 (Próxima viagem / Nacional / Internacional / Minhas Salas): cada chip é um toggle independente, todos combinam via **AND** entre si e com a linha 1.
- Persistência das combinações mantida via DataStore, formato de valor único evoluído para lista separada por vírgula, retrocompatível com o valor único salvo por instalações anteriores.

**"Salas para sua próxima viagem" — Nacional/Internacional (v2.10.10):** a seção da Home passou a cruzar também a categoria do voo (Nacional/Internacional) — `NextTripResolver.airportCategoryPairs()` — em vez de só o aeroporto: um voo Nacional só traz salas Nacionais daquele aeroporto, um Internacional só traz Internacionais; se o mesmo aeroporto tiver voos das duas categorias na mesma viagem, ambas aparecem. O botão "Ver mais" da Home aplica esse mesmo filtro (via `NextTripResolver`) ao abrir Salas VIP, com "Próxima viagem" pré-selecionado.

---

## 58. Mensagem do último dia da viagem + animação ao favoritar Sala VIP (v3.1.2, `versionCode` 95)

**Último dia da viagem (Home → "Informações"):** `NextTripPhase` (`ui/screens/home/HomeViewModel.kt`) ganhou o valor `LAST_DAY`, um caso especial de `ONGOING` — mesma prioridade e mesmo cálculo de cidade (`tripCityLabel`/`formatCityStateCountry`) de sempre, só muda a frase quando `today == travel.endDate` (comparado via `LocalDate`, mesma fonte de datas da viagem já usada por `NextTripResolver`). Do primeiro dia até o penúltimo a fase continua `ONGOING`, com a mensagem inalterada; viagens futuras (`TODAY`/`TOMORROW`/`UPCOMING`) não foram tocadas. Nova string `home_info_last_day_trip` (pt/en/es).

**Animação ao favoritar Sala VIP:** o ícone de favoritar já existente na tela de detalhe (`ui/screens/lounge_detail/LoungeDetailScreen.kt`, `DetailTopBar` → estrela `AppIcons.Star`/`StarBorder`) ganhou um efeito visual próprio (`FavoriteIconButton`), disparado só na transição desfavoritada→favoritada (comparando o `isFavorite` anterior via `remember`, nunca ao desfavoritar):
- **Pop:** escala do ícone anima 1x → 1,35x → 1x em ~0,3s (`Animatable` + `CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)`).
- **Partículas:** 8 pontos saem radialmente (a cada 45°) do centro do ícone, se afastando (`Modifier.offset`) e encolhendo/desaparecendo (`graphicsLayer { alpha, scaleX, scaleY }`) ao longo de ~0,6s (`CubicBezierEasing(0.16f, 1f, 0.3f, 1f)`).
- Cor reaproveitada de `MaterialTheme.colorScheme.primary` (mesma tint já usada pela estrela preenchida) — nenhuma cor nova introduzida.
- Persistência/estado de favorito (`LoungeDetailViewModel.toggleFavorite`) não foi alterado — a animação é puramente visual, na composable da tela.
- A tela de cadastro/edição de Sala VIP (`SalaEditScreen.kt`) **não** foi alterada: lá, "marcar como favorita" continua sendo um switch (`AppToggle`), sem ícone — a animação não se aplica a esse componente.

---

## 59. Botão Salvar em Idioma e Região (v3.1.3, `versionCode` 96)

**Problema:** em `ui/screens/language_region/LanguageRegionScreen.kt`, tocar num idioma já persistia a escolha imediatamente (`SettingsViewModel.setAppLanguage`, que já chamava `_recreateEvent.emit(Unit)`) e formato de data/hora já são reativos em todo o app via `RootViewModel`/`LocalDateTimeFormat` (nenhuma mudança necessária aí). O que faltava: nada nesta tela coletava `SettingsViewModel.recreateEvent` — só `SettingsScreen.kt` fazia isso (`(context as? Activity)?.recreate()`) — então o idioma só era aplicado visualmente depois de fechar e reabrir o app.

**Correção:** adicionado um botão "Salvar" (`PrimaryButton`, texto `R.string.action_save` já existente) num rodapé fixo ao final da tela, no mesmo padrão visual (`HorizontalDivider` + `Column` com `background(colorScheme.surface)` + `navigationBarsPadding()`) já usado em telas como `TravelEditScreen.kt`. O `onClick` chama `(context as? Activity)?.recreate()` — o mesmo mecanismo já usado em `SettingsScreen.kt:88`, só que disparado pelo botão em vez de um `LaunchedEffect` automático. Nenhum método novo foi adicionado ao `SettingsViewModel`; nenhuma persistência mudou — idioma/formato de data/formato de hora continuam gravados assim que tocados nas linhas da tela, como antes.

---

## 60. Acesso aos Acertos após fechamento + estado inativo de Editar/Excluir em despesa fechada (v3.1.4, `versionCode` 97)

> **SUPERADO pela seção 68 (v3.3.25):** não existe mais estado de "despesa fechada" — Editar/Excluir estão sempre disponíveis, sem bloqueio. Preservado aqui só como registro histórico.

**Ver Acertos (`ui/screens/expenses/ExpensesScreen.kt`):** ao fechar despesas ("Fechar e calcular despesas"), a navegação para `SettlementsScreen` já acontecia via o callback `onOpenSettlements` (passado de `AppNavGraph.kt`, que navega para `Screen.Settlements.createRoute(travelId)`). O problema era que, ao voltar para Despesas, esse acesso desaparecia. Correção: quando `state.isClosed`, um novo `SecondaryButton` "Ver Acertos" aparece logo abaixo de "Reabrir despesas", chamando o mesmo `onOpenSettlements` já recebido pela tela — nenhuma rota nova, nenhum recálculo (`SettlementsViewModel` só lê `settlementRepository.getByTrip`, que já retorna os acertos persistidos por `closeAndCalculate`). Nova string `expenses_view_settlements` (pt/en/es).

**Estado inativo de Editar/Excluir (`ui/screens/expense_detail/ExpenseDetailScreen.kt`):** antes, os botões usavam `enabled = !state.isClosed` do `PrimaryButton`/`SecondaryButton`, o que os deixava com opacidade inconsistente (o `PrimaryButton` já esmaece o fundo ao desabilitar; o `SecondaryButton` não tinha esse tratamento) e, por serem desabilitados via `Modifier.clickable(enabled = false)`, o toque simplesmente não fazia nada — sem nenhum aviso. Correção: os botões passaram a ficar sempre clicáveis; quando `state.isClosed`, o `onClick` mostra um `Toast` ("Não é possível editar/excluir uma despesa já fechada.", strings `expense_closed_edit_blocked`/`expense_closed_delete_blocked`, pt/en/es) em vez de chamar `onEdit`/abrir o diálogo de exclusão. A aparência opaca vem de um `Modifier.alpha(AppAlpha.Disabled)` aplicado ao redor do botão inteiro (mesma constante `0.4f` já usada em outros estados desabilitados do app), sem alterar o componente compartilhado `AppButtons.kt`. Com a despesa aberta, o comportamento é idêntico ao anterior (`enabled` efetivamente sempre verdadeiro, sem opacidade). Lógica de fechamento/reabertura de despesas (`SettlementRepository.closeAndCalculate`/`reopen`) e a tela de Acertos não foram tocadas.

---

## 61. Pesquisa de status do voo + easter egg de dias da viagem (v3.1.5, `versionCode` 98)

**Pesquisa de status do voo (`ui/screens/flights/FlightsScreen.kt`, `FlightRow`):** novo botão (ícone `AppIcons.Search`) no mesmo `Row` dos botões de editar/excluir de cada voo em "Voos Ativos", entre eles. O `onClick` abre `Intent.ACTION_VIEW` com a URL de `buildFlightStatusSearchUrl` — o mesmo mecanismo já usado para o link de check-in (`Intent(Intent.ACTION_VIEW, Uri.parse(...))`), sem nenhuma integração/API própria de status de voo. Nova função pura `domain/util/FlightStatusSearch.kt`:
- `buildFlightStatusSearchQuery(flight)` monta `"flight status <IATA> <número> <origem> <destino> <data>"`, separando o IATA do número do voo via `flightNumber.removePrefix(airlineIata)` — a mesma convenção de prefixo já usada em `FlightsViewModel.kt` (`flightNumberSuffix`). `flight.date` já está em `yyyy-MM-dd`, usado como está.
- `buildFlightStatusSearchUrl(flight)` monta a URL final: `q` com `URLEncoder.encode(...)` (espaços como `+`), e o fragmento `pi` com os mesmos espaços como `%20` — reproduzindo exatamente o padrão de URL fornecido (`.../search?q=flight+status+G3+1794+BSB+POA+2026-09-14&skip=s#sbfbu=1&pi=flight%20status%20G3%201794%20BSB%20POA%202026-09-14`).
- Cadastro, edição e exclusão de voos, e a lógica de voos ativos, não foram tocados.

**Easter egg "dias da viagem" (`ui/screens/travel_detail/TravelDetailScreen.kt`):** 3 toques consecutivos (≤600ms entre si) no nome da viagem — o próprio título do `AppTopBar` da tela — disparam uma animação central mostrando a duração da viagem, sem qualquer indicação visual permanente de que o recurso existe.
- `AppTopBar.kt` ganhou um parâmetro opcional `onTitleClick: (() -> Unit)? = null` (default `null` em todo o resto do app — nenhuma outra tela muda de comportamento); quando não-nulo, aplica `Modifier.clickable` só ao `Text` do título.
- Nova classe pura `domain/util/TripleTapDetector.kt`: `onTap(nowMillis)` conta toques consecutivos dentro de uma janela (`windowMillis`, padrão 600ms), reseta a contagem se o intervalo estourar, e retorna `true` exatamente no 3º toque da sequência — sem nenhuma dependência de Compose/Android, testável em JUnit puro.
- Nova função pura `domain/util/TripDuration.kt`: `tripDurationInDays(startDate, endDate) = ChronoUnit.DAYS.between(...) + 1` — contagem **inclusiva** (20/11 a 22/11 = 3 dias), usada exclusivamente por este easter egg; nenhuma outra contagem de dias do app (ex.: "N dias até o voo", exclusiva) foi alterada.
- `TripDaysEasterEggOverlay` (privada, em `TravelDetailScreen.kt`): `Animatable` de escala (0.15 → 1.35, `CubicBezierEasing(0.16f, 1f, 0.3f, 1f)`, ~450ms) e de alpha (fade-in ~150ms, hold ~650ms, fade-out ~400ms) sobre um `Box` de tela cheia com scrim (`colorScheme.scrim`, já existente no tema) — reaproveita `colorScheme.primary` (número) e `White88` (rótulo, já existente em `ui/theme`), nenhuma cor nova. Ao terminar, chama `onFinished()` e o overlay é completamente removido da composição — nada permanece na tela. Uma nova sequência de 3 toques pode disparar o easter egg novamente. Não navega, não altera dados da viagem, nem interfere nos botões de Editar/Excluir do topo (que continuam em `TopBarIcon`s separados, intocados) nem na navegação/gestos existentes.
- **Ajuste 2 (seção de guias/"O que fazer") não foi implementado** — fora de escopo desta rodada, deixado para uma rodada futura, conforme solicitado.

---

## 62. Detalhamento dos acertos (v3.1.6, `versionCode` 99)

**Problema:** o card de um acerto em `ui/screens/settlements/SettlementsScreen.kt` só mostrava o resumo ("Fulano deve R$X para Beltrano"), sem nenhuma forma de ver quais despesas compõem esse valor.

**O desafio de fundo:** `SettlementCalculator.kt` (intocado nesta tarefa) não é um algoritmo pairwise — ele soma o total pago e o total devido de CADA pessoa (por moeda), líquida os dois num saldo único por pessoa, e casa devedores com credores por uma varredura de dois ponteiros em ordem alfabética (ver o próprio comentário do arquivo: "não é otimizador de nº de transações"). Ou seja, um `SettlementEntity` não guarda "quais despesas" geraram aquela dívida — só o saldo líquido final. Detalhar um acerto exige, portanto, **derivar** essa explicação a partir das despesas/rateios já existentes, sem alterar o algoritmo.

**Solução — `domain/usecase/SettlementExpenseDetailBuilder.kt` (novo arquivo, puro, sem Android):** função `buildSettlementExpenseDetails(settlements, expenses, shares): Map<settlementId, List<SettlementExpenseDetail>>`. Para cada devedor (`fromParticipantId` + moeda), monta um "pool" com a própria `ExpenseShareEntity` do devedor em despesas pagas por **outra pessoa** (nunca despesas que ele mesmo pagou, nunca parcelas de outros participantes), ordenado por data, e preenche cada um dos acertos daquele devedor consumindo despesas do pool até bater o valor daquele acerto. No caso comum — um devedor tem só um acerto por moeda — o resultado é exato (soma das parcelas == valor do acerto), validado pelos testes. **Limitação documentada:** se um mesmo devedor precisar pagar 2+ credores diferentes na mesma moeda (raro, mas possível — dívida total dele maior que o crédito de um único credor), a atribuição de qual despesa "pertence" a qual credor é necessariamente arbitrária, já que essa informação não existe nos dados (o algoritmo de acertos nunca a preservou) — o preenchimento sequencial por data é uma explicação plausível, não "a origem real".

**`SettlementsViewModel.kt`:** passou a injetar também `ExpenseRepository` (já existente, reaproveitado) e combinar `getByTrip`/`getSharesByTrip` junto com os acertos; `SettlementsUiState` ganhou `detailsBySettlementId: Map<String, List<SettlementExpenseDetail>>`. `togglePaid` e o resto do estado (`groups`, `showsCurrencyHeaders`, `isEmpty`, `allPaid`) não mudaram.

**`SettlementsScreen.kt`:** `SettlementCard` ganhou `var expanded by remember { mutableStateOf(false) }` (estado puramente local e visual — nunca persistido, sempre recolhido ao reabrir a tela, mesmo padrão de "nunca lembrar" já usado no flip 3D dos cards de voo) e um `Modifier.clickable` no card inteiro que alterna esse estado. O `AppChip` de "Marcar como pago" mantém seu próprio `onClick` aninhado — tocar nele não expande/recolhe o card, mesmo padrão de clique aninhado já usado em `FlightsScreen.kt` (editar/excluir/pesquisar dentro do `FlipCard`). Quando expandido, aparece um `HorizontalDivider` + uma linha por despesa (descrição, `formatDateDisplay` para a data — mesmo helper já usado em `ExpensesScreen.kt` — e o valor via `MoneyFormatter`, mesmo formatter de sempre), reaproveitando só estilos/cores já existentes (`AppTextStyles.historyMeta`, `colorScheme.onSurface`/`onSurfaceVariant`). Ícone de seta (`AppIcons.ChevronUp`/`ChevronDown`, já usado em `TravelsScreen.kt` para "Viagens anteriores") só aparece quando há detalhamento disponível.

---

## 63. Data do voo de volta + debounce de toques em Viagens (v3.1.7, `versionCode` 100)

**Data do voo de volta (`FlightsViewModel.kt` — `openNextForm`):** o fluxo "Salvar e Adicionar Volta" (`SaveFlightAction.ADD_RETURN`) já salvava o voo normalmente e já pré-preenchia origem/destino invertidos, companhia aérea e localizador — só a data ficava sempre em branco (`date = if (copyDate) previous.date else ""`, e `copyDate` é sempre `false` para `ADD_RETURN`). Correção mínima: o `else` passou a usar `previousState.travelEndDate.orEmpty()` — o mesmo campo que `FlightFormState` já carrega quando o formulário foi aberto de dentro de uma viagem (`TravelDetailScreen.kt` chama `openAddForm(it.startDate, travelStartDate = it.startDate, travelEndDate = it.endDate)`) e que já é usado por `dateInTravelRange` para validar o período. Fora de uma viagem, `travelEndDate` é `null` e `.orEmpty()` mantém o comportamento antigo (data em branco). Nenhuma outra parte do fluxo (`ADD_CONNECTION`, `EXIT`, persistência, notificações, associação à viagem) foi tocada.

**Debounce de toques em "Viagens" (`AppNavGraph.kt` — `onTravelClick`):** toques rápidos repetidos no mesmo card empilhavam uma instância de `TravelDetail` por toque, já que `navController.navigate(...)` era chamado sem nenhuma proteção. Correção: adicionado `launchSingleTop = true` à navegação — o próprio `NavOptions` do Navigation Compose, já usado em outras 4 navegações deste mesmo arquivo — que ignora um novo `navigate()` para o mesmo destino quando ele já está no topo da pilha. `TravelsScreen.kt` (layout, cards, animações) não foi tocado; a correção vive inteiramente na wiring de navegação em `AppNavGraph.kt`.

---

## 64. Guia de viagem + debounce completo + voo de volta com data + "Gasto por você" (v3.2.0, `versionCode` 101)

**AJUSTE 1 — Debounce completo:** a auditoria pedida nesta rodada (inspecionar TODAS as telas, não só Viagens) encontrou mais 15 pontos em `AppNavGraph.kt` vulneráveis ao mesmo padrão já corrigido para `onTravelClick` — todo `navController.navigate(...)` disparado por toque num item de lista ou botão de ação com id (editar/abrir), sem `launchSingleTop`. Corrigidos: `onLoungeClick` (Home/Lounges/Cards/History — mesma rota `LoungeDetail`, 4 pontos), `onOpenTravel` (Home), `onEditCard` (Cards), `onExpenseClick` (Expenses), `onEdit`/`onNavigateToFlightForm`/`onOpenExpenses` (TravelDetail), `onEdit` (ExpenseDetail), `onRegister`/`onEdit`/`onEditRules`/`onEditLocalizacao` (LoungeDetail). Não tocados (já protegidos, ou destino sem id/singleton — ver auditoria completa no histórico da sessão): tabs da bottom nav, `onDeleted` de Travel/Sala/SalaEdit (já usavam `popUpTo`+`launchSingleTop`), `onOpenSettlements` (usa `popUpTo` próprio), botões "Adicionar" sem id, menus de Configurações.

**AJUSTE 2 — Data do voo de volta na mensagem do último dia (`HomeViewModel.kt`):** quando `NextTripPhase.LAST_DAY` (hoje == `travel.endDate`), busca entre os `crossRefs` da viagem o voo com `flightType == VOLTA` de data+hora mais cedo (o primeiro trecho de volta, caso haja conexão) e, se existir, reavalia a fase com base em `FlightEntity.hasDeparted()` — a mesma função já usada por `FlightNotificationManager`, nenhuma lógica de data/hora nova. Sem voo de volta vinculado, ou antes da partida, a fase continua `LAST_DAY`; após a partida, cai para `NextTripPhase.ONGOING` (mensagem genérica já existente — nenhuma fase nova inventada). Reavaliado a cada 30s via o `nextFlightTicker` que já existia no `combine` (mesmo mecanismo que atualiza "Próximo Voo").

**AJUSTE 3 — "Gasto por você" (`domain/usecase/UserExpenseSpendCalculator.kt` + `ExpensesViewModel.kt`):** novo valor ao lado de "Total de despesas registradas", por moeda. Fórmula: `pago diretamente pelo usuário (paidByParticipantId) + acertos pagos em que ele é devedor − acertos pagos em que ele é credor` — só `SettlementEntity.isPaid == true` conta. Matematicamente, uma vez que todos os acertos daquela moeda estejam pagos, o valor converge exatamente para a participação (rateio) do usuário — sem precisar duplicar essa soma. `ExpensesViewModel` passou a combinar também `settlementRepository.getByTrip`; "Total de despesas registradas" não foi tocado.

**AJUSTE 4 — Guia de viagem (novo módulo, `ui/screens/travel_guide/`):** `TravelGuideEntryEntity` (tabela `travel_guide_entries`, FK CASCADE em `travels`, sem FK em `trip_participants` — mesma razão de `expenses`/`settlements`) + `TravelGuideDao`/`TravelGuideRepository` (padrão idêntico a `TravelLodgingRepository`) + migration `MIGRATION_32_33` (versão do banco 32→33). `TravelGuideCategory` enum (10 opções fixas, sem "banco público de lugares") reaproveita `AppChip`/`FlowRow` já usado em `TravelTransportFormSheet` para a seleção de categoria. Duas telas novas: `TravelGuideScreen` (lista, mesmo padrão de card de `ExpensesScreen`) e `TravelGuideEntryFormScreen` (criar/editar/excluir num só formulário — mesmo padrão de `SalaEditScreen`/`CardEditScreen` — só Nome bloqueia salvar). Botão "Guia de viagem" adicionado no rodapé de `TravelDetailScreen.kt`, logo abaixo de "Despesas". Backup: `travelGuideEntries` adicionado a `BackupData` (mesma seção `TRAVELS`, sem seção nova) e a `BackupManager` (export/clear/insert seguindo exatamente o padrão de `expenses`/`settlements`); `CURRENT_VERSION` 9→10. Nenhuma funcionalidade de mapa, GPS, avaliação, reserva ou IA foi adicionada.

---

## 65. Correção do voo de volta + Guia de viagem: Cidade, Telefone, visualização e cópia (v3.2.1, `versionCode` 102)

**Correção do voo de volta (`HomeViewModel.kt`):** a v3.2.0 trocava só o `phase` do mesmo `Result` de `NextTripResolver` (de `LAST_DAY` para `ONGOING`) quando o voo de volta já tinha partido — isso mantinha a viagem "ongoing", só trocando a mensagem, quando o correto era a viagem deixar de ser candidata a "ongoing" por completo (mesmo efeito da virada do dia). Correção: `NextTripResolver.resolve` roda uma primeira vez normalmente; se o resultado for uma viagem "ongoing" no último dia com um voo Volta vinculado já partido (`hasDeparted()`), essa viagem é excluída da lista e o resolver roda de novo — caindo naturalmente pra próxima viagem futura, ou `null`. `NextTripResolver` em si não foi tocado (compartilhado com `LoungesViewModel`). Como `nextTripAirportCategoryPairs` ("Salas para sua próxima viagem") já deriva de `nextTripInfo.travelId`, a lista de salas acompanha a troca automaticamente, sem nenhuma mudança adicional.

**Guia de viagem — Cidade (`TravelGuideEntryEntity.city`, migration `MIGRATION_33_34`):** novo campo opcional, coluna nova em `travel_guide_entries` (registros antigos carregam com `null`). Seleção por `AppChip`/`FlowRow`, mesmo padrão da Categoria — mas a lista de opções vem de `travelRepository.getById(travelId)?.destinationCity` + `travelDestinationRepository.getByTravel(travelId)` (destinos adicionais da própria viagem), nunca um cadastro de cidades à parte.

**Guia de viagem — Telefone (`TravelGuideEntryEntity.phone`, mesma migration):** campo novo, independente de `contact` — `AppTextField(keyboardType = KeyboardType.Phone)`.

**Teclado de Endereço/Contato:** `capitalization = KeyboardCapitalization.Sentences` adicionado aos dois `AppTextField` — nenhum outro campo foi alterado.

**Visualização/Edição (`TravelGuideEntryFormViewModel`/`TravelGuideEntryFormScreen`):** novo enum `TravelGuideEntryFormMode { VIEW, EDIT }` — um registro existente (`entryId != null`) abre em `VIEW`; um registro novo continua abrindo direto em `EDIT`, como sempre foi. Tela de visualização (`TravelGuideEntryViewContent`) mostra os campos preenchidos como texto, com um botão "Editar" que chama `viewModel.enterEditMode()`. Tela de edição (`TravelGuideEntryEditContent`) é o formulário de sempre, com Cidade/Telefone adicionados.

**Cópia de Nome/Telefone/Endereço:** mesmo mecanismo já usado para copiar o localizador de voo (`LocalClipboardManager` + `Toast`, ver `FlightCards.kt`) — sem link, sem campo editável, só o toque copiando o valor exato. Categoria e Observação continuam só leitura, sem cópia; Contato foi explicitamente excluído da cópia, por especificação.

**Backup:** nenhuma mudança em `BackupModels.kt`/`BackupManager.kt` — `city`/`phone` são só novos campos de `TravelGuideEntryEntity`, já serializado/restaurado por inteiro via `travelGuideEntries` (mesmo mecanismo da v3.2.0).

---

> **Nota de lacuna documental:** entre a v3.2.1 (`versionCode` 102) e a v3.3.5 (`versionCode` 109) houve uma auditoria/limpeza de código (sem mudança funcional) e seis rodadas de ajustes pontuais no Guia de Viagem/DDI de telefone/notificação de check-in, não documentadas em seções próprias neste arquivo. A seção 66 abaixo cobre apenas a rodada seguinte (v3.3.6).

## 66. Notificação de check-in para a Home + resumo financeiro de Despesas + Valor Pago (Hospedagem/Aluguel de Carro/Outro Transporte) + valores do voo em dinheiro/milhas + correção do fluxo de edição de voo (v3.3.6, `versionCode` 110)

**Notificação "Check-in aberto" → Home (`FlightNotificationManager.scheduleAlertsForFlight`):** dos 4 alertas agendados por voo, só o de check-in passou a usar sempre `deepLinkUri = "loungeflightcontrol://home"`, independente de `linkedTravelId` — antes ele reaproveitava a mesma variável `deepLinkUri` dos outros 3 alertas (Timeline da viagem quando vinculado, Home quando não). Os outros 3 alertas (aeroporto, embarque aberto, embarque fechando) continuam com o comportamento anterior, inalterado. A rota `loungeflightcontrol://home` já existia (`AppNavGraph.kt`), nenhuma rota nova foi criada.

**Resumo financeiro em Despesas (`ExpensesViewModel.kt`, `domain/usecase/UserExpenseSpendCalculator.kt`, `ExpensesScreen.kt`):** novo bloco visual (card com ícone, `AppTheme.colors.surface1`/`ShapeM`, três mini-indicadores tintados com `SuccessContainer`/`ErrorContainer`/`primaryContainer`) substituindo o antigo texto solto de "Total de despesas registradas"/"Gasto por você". Nova função pura `expenseSummaryAmounts(ownerParticipantId, currency, expenses, shares)`: "Devem a você" = soma, nas despesas pagas pelo usuário, do valor além da própria parte dele; "Você deve" = soma, nas despesas pagas por outros, da parte do usuário nelas — ambos calculados só a partir de `ExpenseEntity`/`ExpenseShareEntity`, nunca de `SettlementEntity`/`isPaid` (ao contrário do antigo `userSpendMinor`, que dependia do status pago dos acertos). "Gasto por você" agora é `Total − Devem a você + Você deve`, por moeda. `ExpensesViewModel.uiState` não combina mais `settlementRepository.getByTrip` (só `isClosed` continua vindo de lá). `userSpendMinor`/`UserExpenseSpendCalculator.kt` antigo foi preservado (sem chamador agora, mas fora do escopo desta rodada remover código não relacionado).

**Componente financeiro compartilhado (`ui/components/MoneyAmountField.kt`):** o antigo `AmountField` privado de `ExpenseFormScreen.kt` foi movido para um componente público `MoneyAmountField` (rótulo parametrizável, mesmo comportamento/formatação/seleção de moeda) — usado agora também nos 3 formulários de Hospedagem/Aluguel de Carro/Outro Transporte e em "Novo Voo", em vez de um componente financeiro paralelo.

**Valor Pago (`TravelLodgingEntity`/`TravelCarRentalEntity`/`TravelOtherTransportEntity`, migration `MIGRATION_35_36`):** novo par opcional `paidAmountMinor`/`paidCurrency` nas três entidades — `travel_other_transport` ganhou também `confirmationCode` (distinto do `locator` pré-existente, que continua ao lado da Data). Layout: Hospedagem e Aluguel de Carro passaram a exibir Valor Pago + Código da Reserva/Confirmação lado a lado (antes o código era um campo sozinho); Outro Transporte ganhou a linha Valor Pago + Código de Confirmação logo abaixo dos horários de partida/chegada, só para a categoria "OTHER" (não aparece em "Meios Próprios", que não tem contraparte a pagar).

**Integração Valor Pago → Despesas (`TravelDetailScreen.kt`, `ExpenseFormViewModel.pendingPrefill`):** ao salvar um registro de Hospedagem/Aluguel de Carro/Outro Transporte (criação ou edição) com Valor Pago preenchido (> 0), um diálogo pergunta "Deseja registrar essa despesa em despesas de viagem?" — o registro original já foi salvo antes da pergunta, então Cancelar/Não nunca desfazem nada. "Sim" seta `ExpenseFormViewModel.pendingPrefill` (mesmo padrão de handoff estático já usado por `LoungesViewModel.pendingNextTripFilter`) com descrição automática (`"[Tipo] [Nome]"` para Hospedagem, `"Aluguel de Carro [Agência]"`, `"[Tipo] [Companhia]"` para Outro Transporte), valor, moeda e data do próprio registro, e navega para a rota já existente `Screen.ExpenseForm` (nova nav callback `onOpenExpenseForm`). `ExpenseFormViewModel.init` consome `pendingPrefill` uma única vez (limpo antes de qualquer outra leitura) só no caminho de despesa nova — pagador e rateio continuam vindo do comportamento padrão já existente (proprietário como pagador, todos os viajantes selecionados). Voos não têm essa integração (fora do escopo, por especificação).

**Valores do voo em dinheiro/milhas (`FlightEntity.cashAmountMinor`/`cashCurrency`/`milesAmount`, mesma migration):** dois campos novos em "Novo Voo", logo abaixo do Localizador, mesmo padrão de duas colunas do bloco Número do voo/Assento — "Valor pago em dinheiro" (mesmo `MoneyAmountField`) à esquerda, "Valor pago em milhas" (`AppTextField` numérico, só dígitos, sem símbolo de moeda) à direita. Nenhuma seleção obrigatória de forma de pagamento — a combinação preenchida é que indica como a passagem foi paga. Sem nenhuma integração com Despesas. Voos antigos carregam os três campos como `null`/vazio.

**Correção do fluxo de edição de voo (`FlightFormScreen.kt`):** o botão "Salvar" só abre o popup de "Salvar e adicionar Volta/Conexão" quando `form.editingFlightId == null` (voo novo) — editando um voo já existente, o botão agora chama `viewModel.saveFlight(SaveFlightAction.EXIT)` diretamente, sem perguntar nada. O fluxo de criação de voo novo (incluindo as opções de conexão/ida/volta) não foi alterado.

**Backup:** nenhuma mudança necessária em `BackupModels.kt`/`BackupManager.kt` — todos os campos novos acima são só colunas adicionais nas entidades `@Serializable` já incluídas em `BackupData` (`travelLodgings`/`travelCarRentals`/`travelOtherTransports`/`flights`), e as três chamadas de restauração (`travelLodgingDao.insertAll`/`travelCarRentalDao.insertAll`/`travelOtherTransportDao.insertAll`/`flightDao.insertAll`) já persistem a entidade inteira, sem mapeamento campo a campo que pudesse "esquecer" os novos campos. Backup em nuvem reaproveita o mesmo `BackupManager.exportToJson()`/`importFromJson()`, sem formato separado. Verificação nível-entidade confirmou que todas as entidades de dados do usuário em `AppDatabase` têm representação em `BackupData`, com duas exceções pré-existentes e intencionais (não alteradas nesta rodada, por estarem fora do escopo dos 6 ajustes): `AutocompleteEntryEntity` (cache de sugestões, dado derivado, não um registro primário do usuário) e `CityEntity` (tabela de referência de cidades, dado embutido no app, não inserido pelo usuário).

---

> **Nota de lacuna documental:** entre a v3.3.6 (`versionCode` 110) e esta rodada, as versões v3.3.7 (vínculo Hospedagem/Aluguel/Outro Transporte ↔ Despesas via `linkedExpenseId`, evitando duplicar a despesa ao editar) e v3.3.8 (exclusão com confirmação quando há despesa vinculada, correção do valor pré-preenchido que travava o botão Salvar para valores ≥ R$ 1.000,00, reabertura automática e silenciosa de Despesas fechadas ao vincular, e indicadores ✓/!/? no resumo financeiro) foram implementadas mas não chegaram a ter uma seção própria neste documento nem builds entregues antes desta rodada. A seção 67 abaixo cobre apenas a rodada seguinte (v3.3.9).

## 67. Melhoria visual em Novo Voo/Editar Voo + estado inicial da despesa vinculada (v3.3.9, `versionCode` 113)

**Novo Voo / Editar Voo (`FlightFormScreen.kt`):** ajuste puramente visual/UX, sem tocar em campos, ordem, validações ou fluxos. O botão "Buscar Voo" (`Box` clicável antes de um `SecondaryButton`/`PrimaryButton` de verdade — mantido como estava, só reduzido) tinha `padding(vertical = Space16)`, desproporcional ao restante dos controles do formulário (nenhum outro botão do app usa mais que `Space14`); reduzido para `Space10`/`Space16` horizontal, mesma proporção do modo `compact` já existente em `PrimaryButton`/`SecondaryButton`. Os `Spacer` verticais entre os blocos de campos (Companhia → Data → Localizador → Valor pago/Milhas → Número do voo/Assento → Buscar Voo/status → Rota → Horários → Tipo) foram uniformizados de `Space12` para `Space10`, reduzindo a área vazia percebida no aproveitamento vertical da tela sem mover nenhum campo de posição. A tela é compartilhada entre "Novo Voo" e "Editar Voo" (mesmo `FlightFormScreen`), então o ajuste vale para as duas automaticamente.

**Estado inicial da despesa criada por vínculo (`ExpenseFormViewModel.kt`):** no ramo de criação de despesa nova (`existing == null`) do `init`, quando há `pendingPrefill` (ou seja, a despesa está sendo criada a partir da confirmação "Sim" de Hospedagem/Aluguel de Carro/Outro Transporte — ver seção 66), `selectedParticipantIds` passa a nascer só com o `id` do proprietário (`setOfNotNull(owner?.id)`) em vez de todos os participantes da viagem. Sem `pendingPrefill` (cadastro manual normal de despesa), o comportamento anterior é mantido: todos os viajantes pré-selecionados. `payerId`/`payerName` já vinham do mesmo `owner` em ambos os casos — nenhuma lógica paralela de "viajante principal" foi criada. Nenhuma regra de rateio, cálculo ou restrição de seleção foi alterada; é só o preenchimento inicial do formulário, editável livremente como qualquer despesa.

---

## 68. Módulo Despesas e Acertos reformulado — pendência por parcela, sem fechamento (v3.3.25/v3.3.26, `versionCode` 129/130)

Substitui, na prática, os mecanismos descritos nas seções 56 e 60 (mantidas só como histórico).

**Motivação:** o modelo anterior (`SettlementEntity`/"Fechar e calcular despesas") calculava um saldo **líquido por moeda**, exigia uma etapa manual de fechamento antes de existir qualquer Acerto, e bloqueava edição/exclusão de despesas enquanto "fechadas". Isso não permitia consultar, despesa a despesa, quem já pagou o quê — e escondia despesas já quitadas da consulta detalhada.

**Modelo de dados (v3.3.25):** `ExpenseShareEntity` ganhou a coluna `isPaid: Boolean = false` (`MIGRATION_38_39`, `ALTER TABLE expense_shares ADD COLUMN isPaid INTEGER NOT NULL DEFAULT 0` — aditiva, schema 38→39). Cada parcela do rateio tem seu próprio estado Pendente/Pago, **independente de qualquer outra parcela**, inclusive de outras despesas. `ExpenseShareDao.setPaid(id, isPaid)`/`ExpenseRepository.setSharePaid(shareId, isPaid)` persistem essa mudança isoladamente.

`SettlementEntity`/`ExpenseClosureEntity`/`SettlementDao`/`SettlementRepository`/`SettlementCalculator` **continuam existindo no código, no schema e no `BackupData`** — não foram removidos, por compatibilidade com backups e instalações antigas — mas nenhuma ação do usuário os alimenta mais a partir desta versão.

**Despesas permanecem visíveis sempre (v3.3.26):** `ExpensesViewModel`/`ExpensesScreen` nunca filtraram a lista por `isPaid` — uma despesa continua no histórico, com o valor total original, independentemente do estado de pagamento de suas parcelas. Isso já era verdade desde a v3.3.25; a v3.3.26 reforçou isso no detalhe da despesa (ver abaixo).

**Detalhe da despesa — status por participante e reversão (v3.3.26, `ExpenseDetailScreen.kt`/`ExpenseDetailViewModel.kt`):** cada participante do rateio aparece com seu valor e um `AppChip` "Marcar como pago"/"Pago" (mesmo componente/strings já usados em Acertos — `settlement_mark_paid`/`settlement_paid`). `ExpenseDetailViewModel.toggleSharePaid(share)` alterna `isPaid` daquela parcela especificamente, em qualquer direção — inclusive de Pago de volta para Pendente, para corrigir marcações por engano. Nenhum bloqueio de Editar/Excluir existe mais (a seção 60 descrevia esse bloqueio, removido na v3.3.25 junto com o fechamento).

**Tela de Acertos — sempre ao vivo (v3.3.25, `SettlementsViewModel.kt`/`SettlementsScreen.kt`):** não lê mais `SettlementEntity`. Constrói a lista de pendências diretamente de `ExpenseEntity`+`ExpenseShareEntity` (`domain/usecase/PendingShareBuilder.kt` → `buildPendingShares()`), uma linha por parcela ainda `isPaid == false` (excluindo a própria parcela do pagador, que não é uma dívida a ninguém), agrupadas por moeda. "Marcar como pago" nessa tela só marca (`SettlementsViewModel.markPaid`) — a parcela desaparece da lista assim que paga; reverter é feito no detalhe da despesa (acima), não em Acertos.

**Resumo financeiro — 4 cards em 2 linhas (v3.3.26, `ExpensesViewModel.kt`/`domain/usecase/UserExpenseSpendCalculator.kt`, função `expenseSummaryAmounts`):**
- **Linha 1 — Gastos** (quem pagou, valor bruto, nunca netado pelo rateio nem pelo `isPaid`): **Gasto por você** = soma de `ExpenseEntity.amountMinor` onde `paidByParticipantId == ownerId`; **Gasto pelos outros** = soma onde `paidByParticipantId != ownerId` (indicador novo nesta versão, ícone `AppIcons.Group`, cor neutra `colorScheme.onSurfaceVariant`/`surfaceVariant` — não reaproveita `secondary`/`tertiary` do Material3 porque o app não os customiza).
- **Linha 2 — Pendências** (só parcelas com `isPaid == false`): **Devem a você** = soma das parcelas de outros participantes, ainda pendentes, em despesas pagas pelo usuário; **Você deve** = soma das próprias parcelas do usuário, ainda pendentes, em despesas pagas por outra pessoa. Mudança de comportamento importante: antes desta versão, esses dois valores eram calculados sobre o rateio bruto (ignorando `isPaid`); agora descontam parcelas já pagas — refletem literalmente o texto "Devem a você"/"Você deve".
- Os indicadores de status ✓/!/? (`paymentStatusForShares`) continuam só decorativos, sem influenciar os valores acima.
- "Gasto por você" mudou de fórmula: antes era `Total − Devem a você + Você deve` (um valor líquido, "seu gasto efetivo"); agora é literalmente a soma bruta das despesas que você pagou — ver exemplo na seção `PRODUCT.md` §5.10.

**Arquivos principais:** `ExpenseShareEntity.kt`, `AppMigrations.kt`/`AppDatabase.kt`/`AppModule.kt` (migration 38→39), `ExpenseShareDao.kt`, `ExpenseRepository.kt`, `domain/usecase/PendingShareBuilder.kt` (novo nesta versão; **removido na v3.3.27**, ver seção 69), `domain/usecase/UserExpenseSpendCalculator.kt`, `SettlementsViewModel.kt`/`SettlementsScreen.kt`, `ExpensesViewModel.kt`/`ExpensesScreen.kt`, `ExpenseDetailViewModel.kt`/`ExpenseDetailScreen.kt`, `TravelDetailViewModel.kt`/`TravelDetailScreen.kt` (removida a reabertura automática de despesas fechadas ao vincular, que não faz mais sentido sem o conceito de fechamento).

---

## 69. "Ver Acertos" → "Ver Resumo" (por participante, ignora isPaid) + regra do pagador + redesign do detalhe (v3.3.27, `versionCode` 131)

**Motivação:** a tela de Acertos (mesmo já reformulada na v3.3.25 para ser "sempre ao vivo") ainda respondia "quem deve quanto para quem" — um conceito de pendência. O pedido desta rodada foi outro: uma tela puramente informativa que responde "quanto de cada despesa da viagem compete a cada participante", **independente de estar pago ou não**. Por isso a tela (mesma rota `Screen.Settlements`, mesmo botão de acesso) foi reescrita — não é mais uma extensão da v3.3.25, é um conceito diferente.

**`domain/usecase/ParticipantSummaryBuilder.kt` (novo):** `buildParticipantSummaries(participants, expenses, shares, defaultCurrencyCode)` — para cada `TripParticipantEntity` da viagem (todos, mesmo sem nenhuma despesa), soma toda `ExpenseShareEntity` pertencente a ele, agrupada por moeda, sem olhar `isPaid`. Retorna também o detalhamento por despesa (`ParticipantExpenseDetail`) para a expansão do card. Substitui `domain/usecase/PendingShareBuilder.kt` (removido — a v3.3.25 introduzira esse arquivo para o modelo de pendências que esta versão descontinua na tela de Resumo; a pendência em si, usada em "Devem a você"/"Você deve" na tela de Despesas, continua vindo de `expenseSummaryAmounts`, intocada).

**`SettlementsViewModel.kt`/`SettlementsScreen.kt` (reescritos):** `SettlementsUiState` agora é só `participants: List<ParticipantSummary>` — sem `groups`/`isPaid`/`markPaid`. A tela é uma `LazyColumn` de cards por participante (nunca por despesa), estilo visual alinhado a `ManageCloudBackupsScreen.kt` (surface1, borda discreta, ShapeM, ícone em círculo com a cor de destaque). Tocar expande (`Modifier.animateContentSize()`) mostrando as despesas por moeda e o total de cada bloco. `WindowInsets.navigationBars` somado ao padding inferior da lista, mesmo padrão já usado em "Gerenciar Backups em Nuvem".

**Regra do pagador (`ExpenseFormViewModel.kt`, função `save()`):** ao montar a lista de `ExpenseShareEntity` a partir de `resolvedShares()`, a parcela cujo `participantId == state.payerId` agora nasce com `isPaid = true`. `resolvedShares()` já só contém `selectedParticipantIds` — o pagador nunca é adicionado automaticamente ao rateio se não estiver selecionado (comportamento pré-existente, confirmado, não alterado). `ExpenseDetailViewModel.toggleSharePaid()` ganhou uma guarda simétrica: nunca desmarca a parcela do próprio pagador. `ExpenseDetailScreen.kt` trata `isPayerShare = share.participantId == expense.paidByParticipantId` como sempre "Pago" na exibição (cobre também despesas antigas, salvas antes desta regra existir, sem precisar de migration) e omite o botão de alternância só para essa linha.

**Redesign de `ExpenseDetailScreen.kt`:** Editar/Excluir migraram do rodapé (antes `PrimaryButton`/`SecondaryButton` full-width) para ícones no cabeçalho (`AppTopBar` actions, mesmo padrão de `TravelDetailScreen.kt`). Conteúdo em `Column().verticalScroll(rememberScrollState()).navigationBarsPadding()` — antes não era rolável, o que cortava despesas com muitos participantes. Card principal (descrição/valor/data) e cada participante agora são cards próprios em `AppTheme.colors.surface1`, no lugar de texto solto.

**Renomeações textuais (sem mudança de chave/cálculo):** `expenses_user_spend_label` ("Gasto por Você" → "Pago por Você"), `expenses_others_spend_label` ("Gasto pelos Outros" → "Pago pelos Outros"), `expenses_view_settlements` ("Ver Acertos" → "Ver Resumo"), `settlements_title` ("Acertos" → "Resumo"). As chaves internas `userSpendByCurrency`/`othersSpendByCurrency`/`owedToYouByCurrency`/`youOweByCurrency` (`ExpensesUiState`) não foram tocadas.

**Compatibilidade de backup:** nenhuma alteração em `BackupData`/`BackupManager`/versão de schema — `ExpenseShareEntity.isPaid` já existia desde a v3.3.25; esta rodada só passou a defini-lo como `true` para a parcela do pagador no momento do salvamento, e passou a exibi-lo como sempre verdadeiro para essa mesma parcela na leitura. Backups antigos continuam restaurando normalmente.

**Testes:** o arquivo `SettlementsDetailRobolectricTest.kt` (testava o modelo de pendências da v3.3.25) foi removido por testar uma API que não existe mais — sem substituto criado nesta rodada, a pedido explícito de não escrever/rodar testes automatizados.

---

## 70. Refinamentos no "Resumo das Despesas", layout Pago/Pendente unificado + "Quitar Despesas em Lote" (v3.3.28, `versionCode` 132)

**Motivação:** cinco ajustes pontuais na sequência da v3.3.27 — dois de refinamento visual/textual na tela de Resumo (ícone e título), um de apresentação (ocultar participante sem despesa), um de correção de layout no Detalhe da Despesa, e um novo recurso de quitação em lote.

**Ajuste 1 — ícone da tela de Resumo:** `AppIcons.Money` (novo, `Icons.Rounded.AttachMoney`) substitui `AppIcons.Payments` no ícone do card de participante em `SettlementsScreen.kt` — mesma posição, tamanho (`Icon20`), cor de destaque (`MaterialTheme.colorScheme.primary`) e comportamento. `AppIcons.Payments` continua em uso normal em todo o resto do app (ex.: `AppTopBar` de `ExpensesScreen`).

**Ajuste 2 — título "Resumo das Despesas":** `settlements_title` alterado de "Resumo" para "Resumo das Despesas" (pt/en/es) — só a string, `AppTopBar` e navegação intocados.

**Ajuste 3 — ocultar participantes sem despesas:** `SettlementsScreen.kt` agora filtra `state.participants` (`totalsByCurrency.any { it > 0 }`) antes de renderizar a `LazyColumn` — puramente na tela, sem alterar `buildParticipantSummaries`, `SettlementsUiState` ou qualquer outro cálculo. O participante continua existindo normalmente na viagem e em todos os demais contextos do app.

**Ajuste 4 — layout único Pago/Pendente no Detalhe da Despesa:** `ParticipantShareRow` (`ExpenseDetailScreen.kt`) foi reestruturado para que pagador, participante pago e participante pendente usem exatamente a mesma estrutura de 2 linhas: linha 1 = ícone+nome (peso 1, elipse se necessário) + controle de status; linha 2 = valor. O controle de status ocupa sempre a mesma posição na linha 1 — texto estático "Pago" (não reversível) para o pagador, ou o `AppChip` "Pago"/"Marcar como pago" (sempre reversível) para os demais. Antes, a linha do `AppChip` era uma 3ª linha só para não-pagadores, fazendo o card pendente crescer mais que o pago e duplicando "Pago" (uma vez como texto solto na linha 1, outra vez no próprio chip). Nenhuma lógica de `isPaid`/persistência/regra do pagador foi alterada — é puramente estrutural.

**Ajuste 5 — "Quitar Despesas em Lote" (novo):**
- `domain/usecase/PendingSettlementGroupBuilder.kt` (novo): `buildPendingSettlementGroups(expenses, shares)` agrupa toda `ExpenseShareEntity` com `isPaid = false` por (devedor = `participantId`, credor = `ExpenseEntity.paidByParticipantId`, moeda = `ExpenseEntity.currency`), somando os valores individuais das parcelas (nunca o total da despesa). A própria parcela do pagador nunca gera agrupamento (checagem `participantId == creditorId`, rede de segurança — na prática ela já nasce `isPaid = true` pela regra do pagador).
- `ExpenseShareDao.markGroupPaid(tripId, debtorId, creditorId, currency)` (nova query): `UPDATE expense_shares SET isPaid = 1 WHERE isPaid = 0 AND participantId = :debtorId AND expenseId IN (SELECT id FROM expenses WHERE tripId = :tripId AND paidByParticipantId = :creditorId AND currency = :currency)` — afeta só as parcelas daquele agrupamento específico. Exposta via `ExpenseRepository.markGroupPaid`.
- `ui/screens/batch_settle/BatchSettleViewModel.kt` + `BatchSettleScreen.kt` (novos): mesma identidade visual da `SettlementsScreen` (cards `surface1`, borda discreta, `WindowInsets.navigationBars` no padding inferior da lista). Cada card mostra "`{devedor}` deve `{valor}` para `{credor}`" com um botão "Marcar como pago" (reaproveita `settlement_mark_paid`) que chama `viewModel.markGroupPaid(group)`.
- Nova rota `Screen.BatchSettle` (`batch_settle/{travelId}`), independente de `Screen.Settlements`, registrada em `AppNavGraph.kt`.
- `ExpensesScreen.kt` ganhou o parâmetro `onOpenBatchSettle` e um novo `SecondaryButton` ("Quitar Despesas em Lote", string `expenses_batch_settle`) entre "Adicionar despesa" e "Ver Resumo", visível na mesma condição (`state.items.isNotEmpty()`).
- Nenhuma entidade de banco de dados nova, nenhuma migration, nenhuma alteração em `BackupData`/schema — visão agregada sobre `ExpenseEntity`/`ExpenseShareEntity` já existentes.

**Compatibilidade de backup:** nenhuma alteração em `BackupData`/`BackupManager`/versão de schema em nenhum dos 5 ajustes. As 4 chaves de `ExpensesUiState` (`userSpendByCurrency`/`othersSpendByCurrency`/`owedToYouByCurrency`/`youOweByCurrency`) não foram tocadas.

**Testes:** nenhum teste automatizado criado ou executado nesta rodada, a pedido explícito.

---

## 71. Cidade obrigatória no cadastro de viagens + Duplicar viagem + Visualização de voo separada da edição (v3.3.29, `versionCode` 133)

**Motivação:** três ajustes independentes — (1) uma trava de validação que faltava no cadastro de viagens, (2) um atalho de produtividade (duplicar uma viagem como modelo), e (3) uma separação de responsabilidades na lista "Voos Ativos" (visualizar vs. editar).

### Ajuste 1 — Cidade obrigatória

`TravelEditUiState` (`TravelEditViewModel.kt`) ganhou `hasAnyCitySelected` (`destinationCity.isNotBlank() || extraDestinations.any { it.city.isNotBlank() }`), e `canSave` passou a exigir também essa condição, além das datas já validadas antes. Como a cidade só é preenchida via `CitySelector.onSelect` (nunca texto livre), a validação continua inteiramente dentro do mecanismo já existente — nenhuma mudança no `CitySelector`, no autocomplete ou na tabela `cities`. `TravelEditScreen.kt` ganhou uma `Text` de erro (`R.string.travel_error_city_required`, novo), no mesmo padrão visual do erro de data invertida logo acima, visível sempre que `state.loaded && !state.hasAnyCitySelected`.

### Ajuste 2 — Duplicar viagem

- `TravelsScreen.kt`: `TravelCard` agora usa `Modifier.combinedClickable` (`onClick` inalterado + novo `onLongClick`) e exibe um `DropdownMenu` com um único item "Duplicar" (`R.string.travels_duplicate_action`, novo). Novo parâmetro `onDuplicateTravel: (String) -> Unit` em `TravelsScreen`, encaminhado só o `id` da viagem original — nenhum dado é montado na tela de lista.
- `Screen.kt`: `Screen.TravelEdit` ganhou um segundo argumento de query opcional, `duplicateFrom` (`ARG_DUPLICATE_FROM`), sem alterar o argumento `travelId` existente nem o comportamento de edição.
- `TravelEditViewModel.kt`: no `init`, quando `travelId == null` mas `duplicateFromId != null`, busca a viagem de origem (`travelRepository.getById`) e, se ainda existir, pré-popula o `_uiState` com: nome prefixado (`R.string.travel_duplicate_name_prefix`, novo, `"Cópia de - %1$s"`, resolvido via `@ApplicationContext Context` — mesmo padrão já usado em `HistoryViewModel`/`ExpenseFormViewModel`), destino principal, todos os destinos adicionais (`travelDestinationRepository.getByTravel(...).first()`), descrição, categorias e a lista de viajantes (`tripParticipantRepository.getByTripList(...)`, cada um virando um `ParticipantDraft` com `localId` novo). **Datas ficam em branco** (não copiadas) e `isEditing` permanece `false`. Crucialmente, `existing` (o `var` que `save()` usa para decidir UPDATE vs. INSERT) **nunca é definido** nesse caminho — então `save()` sempre gera um `UUID` novo e cria uma viagem independente; a viagem original não é lida de novo nem alterada. Se a viagem de origem não existir mais (ex.: excluída entre o long-press e a navegação), cai no mesmo fallback de "viagem nova em branco" que já existia.
- `AppNavGraph.kt`: `onDuplicateTravel = { id -> navController.navigate(Screen.TravelEdit.createRoute(duplicateFromId = id)) }`; novo `navArgument` para `ARG_DUPLICATE_FROM` no `composable` de `Screen.TravelEdit`.
- Nenhum registro operacional (voos, timeline, hospedagens, aluguéis, outros transportes, despesas, guia de viagem) é tocado — a duplicação só lê `TravelEntity`/`TravelDestinationEntity`/`TripParticipantEntity`, as mesmas três entidades que o cadastro normal já grava (ver seção sobre o cadastro de viagens).

### Ajuste 3 — Visualização de voo separada da edição

- Novo arquivo `ui/screens/flights/FlightViewScreen.kt`: tela somente leitura, recebe um `FlightWithAirline?` já pronto (nenhuma consulta própria ao banco) e exibe companhia, número, rota, data/hora, tipo, nacional/internacional, localizador, assento, valor pago (dinheiro/milhas) e a viagem vinculada (quando houver) — tudo com `Text`s não-editáveis, reaproveitando `FormLabel` (de `travel_detail`), `AppTheme.colors.surface1`/`ShapeM`/`BorderThin` (mesmo padrão de "CARD PRINCIPAL" já usado em `ExpenseDetailScreen`) e `LocalDateTimeFormat`. Botão inferior "Editar Voo" (`R.string.flight_view_edit_button`, novo) é um `PrimaryButton` — mesmo componente, portanto mesma identidade visual, que "Salvar Voo" em `FlightFormScreen`.
- `Screen.kt`: nova rota `Screen.FlightView` (`flightView/{flightId}`).
- `AppNavGraph.kt`: o `composable` de `Screen.FlightView` reaproveita a **mesma instância** de `FlightsViewModel` já escopada à rota `Screen.Flights.route` (`hiltViewModel(navController.getBackStackEntry(Screen.Flights.route))` — mesmo truque de compartilhamento de ViewModel que `Screen.FlightForm` já usa), localiza o voo em `flightsUiState.flights` pelo `flightId` do argumento, e só chama `flightsViewModel.openEditForm(it.flight)` quando o usuário toca em "Editar Voo", navegando então para `Screen.FlightForm` — exatamente o mesmo fluxo de edição que já existia, sem nenhuma duplicação de formulário.
- `FlightsScreen.kt`: `FlightRow` perdeu o parâmetro `onEdit` (e o ícone de lápis/`AppIcons.Edit`) e ganhou `onView`. Novo ícone `AppIcons.Visibility` (já existente no app, reaproveitado — ver `ExpensesScreen`'s "ocultar valores") é o primeiro da fileira; lupa (status do voo) e lixeira (excluir) mantêm exatamente o código/comportamento anteriores, só reordenados logo depois do olho. Novo parâmetro `onViewFlight: (String) -> Unit` em `FlightsScreen`, chamado com `flight.id`.
- Nenhuma mudança em `FlightFormScreen.kt`/`FlightsViewModel.kt` além da already-existente `openEditForm` sendo chamada de um novo lugar — campos, validações, busca de voo, preenchimento automático, salvamento, notificações e lógica de voo permanecem intocados.

**Compatibilidade de backup:** nenhuma alteração em `BackupData`/schema/migrations em nenhum dos 3 ajustes.

**Testes:** nenhum teste automatizado ou manual executado nesta rodada, a pedido explícito.

---

## 72. Visualização de voo no layout do formulário + reposicionamento do menu "Duplicar" (v3.3.30, `versionCode` 134)

**Motivação:** dois ajustes de refinamento visual sobre features entregues na v3.3.29 — (1) a tela de visualização de voo, antes uma lista simples, precisava ter a mesma cara do formulário de Adicionar/Editar Voo; (2) o menu "Duplicar" da lista de Viagens aparecia deslocado para a direita do card.

### Ajuste 1 — `FlightViewScreen.kt` reescrita para espelhar `FlightFormScreen.kt`

A tela foi totalmente reescrita (mesmo arquivo, `ui/screens/flights/FlightViewScreen.kt`) para reproduzir seção a seção o layout de `FlightFormScreen.kt`: Companhia Aérea → Data do Voo/Localizador → Número do Voo/Assento → Valor Pago (dinheiro/milhas) → Rota (origem/destino) → Horário de Partida/Chegada → Nacional/Internacional → Tipo de Voo. A estratégia para o modo somente leitura reaproveita, sem nenhuma mudança, dois comportamentos **já existentes** nos próprios componentes compartilhados:
- `SelectorButton` (Companhia/Data/Horários) recebe `onClick = {}` — mesmo visual, nenhum seletor/bottom sheet/date picker abre.
- `AppTextField` (Localizador/Número do Voo/Assento/Valor Pago/Milhas/Origem/Destino) recebe `enabled = false` — o próprio componente já tem um estado "desabilitado" (fundo `surface` em vez de `surfaceVariant`, borda `outlineVariant` em vez de `outline`, texto `onSurfaceVariant`), o mesmo já usado em `SalaEditScreen.kt` para exibir o código IATA travado de uma Sala VIP do seed oficial — nenhum teclado abre, nenhum valor muda.
- O chip de moeda do "Valor Pago em Dinheiro" e o segmentado Nacional/Internacional/Tipo de Voo foram recriados localmente (duplicação pequena e deliberada, já que as versões originais são `private` dentro de `FlightFormScreen.kt`) com o mesmo visual, porém sem nenhum `clickable`/`DropdownMenu` anexado.
- Identificação do aeroporto (IATA + cidade + nome) é resolvida com a mesma função já existente `searchAirports()` (`AirportUtils.kt`), buscando o código exato — mesmo dado que `FlightFormScreen` mostra ao perder o foco de Origem/Destino, aqui sempre visível (não há "foco" numa tela somente leitura).
- O "Buscar voo" e o banner de status de busca (`LookupStatusRow`) foram omitidos — são estado efêmero de busca, não dado cadastrado do voo.
- O botão inferior "Editar Voo" continua um `PrimaryButton` (mesmo componente que "Salvar Voo") e o fluxo de navegação (`AppNavGraph.kt` reaproveitando a mesma instância de `FlightsViewModel`) não mudou.

**Nenhuma mudança em `FlightFormScreen.kt`, `FlightsViewModel.kt`, `SelectorButton`/`AppTextField`/`MoneyAmountField`** — os parâmetros usados (`onClick`, `enabled`) já existiam antes desta rodada.

### Ajuste 2 — Menu "Duplicar" recentralizado

Em `TravelsScreen.kt`, o `DropdownMenu` por card (ancorado ao `Box` do card, o que o deixava deslocado para a direita) foi substituído por um overlay de tela inteira, no mesmo padrão já usado pelo easter egg de duração de viagem (`TripDaysEasterEggOverlay`) deste mesmo arquivo: um `Box.fillMaxSize()` com scrim (`Color.Black.copy(alpha = 0.6f)`) e, centralizado (`contentAlignment = Alignment.Center`), um pill clicável com ícone (novo `AppIcons.Duplicate = Icons.Rounded.ContentCopy`) + texto "Duplicar", em `AppTheme.colors.surface1`/`ShapeL`/`BorderThin` — mesma linguagem visual de cartão/botão já usada em todo o app. `TravelCard` perdeu o estado `showMenu`/`DropdownMenu` local e passou a só repassar `onLongClick` para um novo parâmetro `onLongPress` controlado pela tela (`duplicateMenuTarget`, análogo a `easterEggTravel`). Tocar no scrim fora do pill cancela sem duplicar; tocar no pill fecha o overlay e chama `onDuplicateTravel(target.id)` — **nenhuma mudança na lógica de duplicação** (`TravelEditViewModel`), nos dados copiados ou no fluxo de salvamento da v3.3.29.

**Compatibilidade de backup:** nenhuma alteração em `BackupData`/schema/migrations em nenhum dos 2 ajustes.

**Testes:** nenhum teste automatizado ou manual executado nesta rodada, a pedido explícito.

---

## 73. Onboarding inicial dedicado (v3.3.31, `versionCode` 135)

**Motivação:** substituir o único sinal de "primeira utilização" que o app tinha (o card contextual `HomeOnboardingState` na Home) por uma experiência de configuração inicial em tela cheia, exibida apenas numa instalação nova (ou após os dados do app serem limpos) — nunca numa atualização.

### Como a "primeira instalação" é distinguida de uma atualização

`UserPreferences` ganhou três chaves novas de DataStore, deliberadamente separadas de `ONBOARDED` (o gate interno de seed, inalterado, nunca exibido ao usuário): `onboardingCompleted` (Boolean, default `false`), `onboardingStep` (String, nome do `OnboardingStep`) e `onboardingTravelId` (String). `DatabaseSeeder` ganhou `migrateInitialOnboardingIfNeeded()` — roda ANTES de qualquer seed: se `onboarded` (o flag permanente, já `true` desde o primeiro lançamento histórico de qualquer instalação existente) já estava `true`, marca `onboardingCompleted = true` imediatamente, sem nunca mostrar o novo onboarding a essa instalação; numa instalação genuinamente nova, `onboarded` ainda é `false` nesse momento, então nada é marcado e o onboarding aparece normalmente. `LoungeFlightControlApp.onCreate()` dispara essa verificação em sua própria coroutine, à frente do pipeline maior (e mais lento, por ser versionado) de `seedIfNeeded()`, para chegar bem antes da decisão de tela inicial do `AppNavGraph`. Limpar os dados do app apaga o DataStore inteiro (igual a toda a Room), então o onboarding reaparece — sem necessidade de nenhuma lógica extra.

### Orquestração — `OnboardingViewModel`/`OnboardingScreen` (novo pacote `ui/screens/onboarding`)

`OnboardingStep` é um enum (`GOOGLE, TRAVEL, FLIGHT, CARD, FINISH`) persistido por nome em `onboardingStep` — o app fechado no meio do fluxo retoma exatamente na mesma etapa. `OnboardingViewModel` combina os 3 flows de `UserPreferences` com `GoogleAuthManager.signedInEmail` num único `OnboardingUiState`. `OnboardingScreen` **não usa uma segunda `NavHost`/novas rotas para os cadastros** — cada etapa de cadastro compõe a tela/ViewModel real diretamente (`TravelEditScreen`, `FlightFormScreen` com um `FlightsViewModel` próprio, `CardEditScreen`), todos obtidos via `hiltViewModel()` simples (escopados à Activity, já que o onboarding fica fora de qualquer `NavBackStackEntry`) — exatamente o mesmo padrão já usado neste arquivo para o overlay do easter egg/tela de splash (`AppNavGraph.kt`). O `onBack`/`onSaved` de cada tela reaproveitada é religado para os métodos do `OnboardingViewModel` (`onTravelStepReturnedWithoutSaving`/`onTravelCreated`, `onFlightStepReturned`, `onCardStepReturned`) em vez da navegação normal — **retornar de qualquer uma dessas telas, com ou sem salvar, sempre avança para a próxima etapa**, exatamente como o prompt descreve ("se pular, não bloqueia a etapa seguinte"). Um `BackHandler(enabled = showForm)` extra em `OnboardingScreen` garante que o botão Voltar do sistema, quando o `BackHandler` próprio da tela reaproveitada (ex.: diálogo de alterações não salvas de `CardEditScreen`/`TravelEditScreen`) está desabilitado, volte para a etapa do onboarding em vez de cair no handler de "pressione voltar de novo para sair" do `AppNavGraph` (que, de outra forma, trataria o onboarding como a raiz da pilha de navegação).

### Etapa Google

Reaproveita `GoogleAuthManager.signIn(context)` tal qual — nenhum novo mecanismo de autenticação. "Pular por enquanto" avança para Viagem sem bloquear nada. A etapa final ("Tudo pronto!") oferece conectar de novo caso o usuário tenha pulado — a mesma função `connectGoogle()` é reaproveitada, mas só avança automaticamente para a etapa de Viagem quando chamada **a partir da própria etapa Google** (`wasOnGoogleStep`), nunca quando chamada a partir de "Tudo pronto!".

### Etapa Viagem → Voo (vínculo automático)

Ao salvar uma viagem nessa etapa, `onTravelCreated(id)` persiste o id em `onboardingTravelId` e avança para Voo — a viagem nunca é alterada/excluída pelo onboarding. Na etapa de Voo, se há um `travelId` registrado, `OnboardingViewModel.currentOnboardingTravel()` busca a viagem (`TravelRepository.getById`) e suas datas são passadas para `FlightsViewModel.openAddForm(travelStartDate, travelEndDate)` — mesmo pré-preenchimento que `TravelDetailScreen`'s "Novo voo" já usa. Ao salvar o voo, `OnboardingViewModel.linkFlightToOnboardingTravel(flightId)` chama `TravelRepository.linkFlight(travelId, flightId)` **diretamente** (o mesmo insert de `TravelFlightCrossRef` que `TravelDetailViewModel.linkFlight()` já faz) — não há como reaproveitar o `TravelDetailViewModel` em si, porque o onboarding nunca abre `TravelDetailScreen`. Se a etapa de Viagem foi pulada, a etapa de Voo abre o cadastro normal (`openAddForm()` sem datas), sem exigir nem criar viagem alguma.

### Etapa Cartão e etapa final

`CardEditScreen(onBack = viewModel::onCardStepReturned)` — nenhuma mudança necessária: o próprio `onBack` de `CardEditScreen` já é o callback chamado tanto ao salvar quanto ao cancelar (ver `CardEditScreen.kt`'s botão "Salvar": `viewModel.save(onBack)`), então o mesmo parâmetro já cobre os dois casos. A etapa final ("Tudo pronto!") chama `finishOnboarding()` (marca `onboardingCompleted = true`) — mesmo método usado pela ação "Encerrar configuração", sempre visível nas etapas anteriores. Um único `LaunchedEffect(state.completed)` em `OnboardingScreen` reage a ambos os caminhos e navega para a Home.

### Navegação (`AppNavGraph.kt`/`Screen.kt`)

Nova rota `Screen.Onboarding` (sem argumentos, nunca uma aba, nunca deep-linked). O `startDestination` do `NavHost` é decidido uma única vez, logo após a animação de splash, lendo o `OnboardingViewModel.uiState` (a mesma instância, não-chaveada, que `OnboardingScreen` reaproveita) — `Screen.Onboarding.route` se `!completed`, senão `Screen.Home.route`. Ao concluir, `onFinished` navega para `Screen.Home.route` com `popUpTo(Screen.Onboarding.route) { inclusive = true }`.

### `HomeOnboardingState`/`HomeViewModel`/`HomeScreen`

**Nenhuma alteração.** Não há conflito real entre os dois mecanismos — o onboarding novo é um gate único, encontrado (ou não) antes mesmo de a Home existir na pilha de navegação; o card contextual da Home continua reagindo normalmente ao estado real dos cadastros (cartão/voo/viagem/hospedagem vazios), com ou sem o onboarding dedicado ter sido visto.

**Compatibilidade de backup:** nenhuma alteração em `BackupData`/schema/migrations — as 3 chaves novas de `UserPreferences` nunca fazem parte do backup (mesma seção `SETTINGS` já existente não as inclui).

**UI:** nova tela cheia com indicador de progresso (pontos), ícone circular por etapa, título/descrição, botão primário e "Pular" secundário quando aplicável — usa exclusivamente tokens de tema já existentes (`AppTextStyles`, `Space*`, cores do `MaterialTheme.colorScheme`/`AppTheme.colors`), mais 4 novos tokens de dimensão em `Dimensions.kt` (`OnboardingHeroCircle`/`OnboardingHeroIcon`/`OnboardingDotSize`/`OnboardingDotGap`) para o círculo do ícone e os pontos de progresso, que não existiam antes.

**Testes:** nenhum teste automatizado ou manual executado nesta rodada, a pedido explícito.

---

## 74. Identificação da origem dos backups em nuvem + Salas VIP referenciadas ao próximo voo (v3.3.32, `versionCode` 136)

**Motivação:** dois ajustes independentes, ambos a partir de diagnósticos técnicos já feitos em rodadas anteriores desta mesma sessão — (1) os três fluxos de backup em nuvem (Automático/Manual/Modo Viagem) convergiam para `CloudBackupManager.backupNow()` sem nenhum parâmetro de origem, tornando-os indistinguíveis no histórico; (2) a seção "Salas para sua próxima viagem" dependia de a próxima viagem ter um voo **vinculado**, mesmo quando outro voo cadastrado (sem vínculo) já era, na prática, o próximo voo do usuário.

### Ajuste 2 — Origem dos backups

Novo enum `BackupOrigin { AUTOMATIC, MANUAL, TRAVEL_MODE }` em `CloudBackupManager.kt` (mesmo arquivo de `CloudSyncResult`). `CloudBackupManager.backupNow()` passou a exigir `origin: BackupOrigin`, propagado explicitamente pelos três chamadores — `AutoBackupScheduler.kt:128` → `AUTOMATIC`, `SettingsViewModel.kt` (`backupToCloud()`) → `MANUAL`, `TravelModeBackupWorker.kt` → `TRAVEL_MODE` — determinada sempre no momento do disparo, nunca inferida depois.

`DriveBackupService.uploadNewBackup()`/`createFile()` ganharam o parâmetro `origin: BackupOrigin?`, persistido como uma Drive custom file property adicional (`"origin"`, pelo `name` do enum) dentro do mesmo `JSONObject("properties")` já usado para `deviceModel`/`lock` — nenhuma mudança no corpo do backup (`BackupManager.exportToJson()`/`importFromJson()` intocados) nem no nome do arquivo. `listBackupRelatedFiles()` lê essa property de volta (`runCatching { BackupOrigin.valueOf(raw) }.getOrNull()` — um valor ausente ou não reconhecido simplesmente resulta em `null`, nunca um crash). `DriveBackupFile`/`CloudBackupEntry` ganharam o campo `origin: BackupOrigin? = null`, propagado por `CloudBackupManager.toEntry()` até a tela.

`ManageCloudBackupsScreen.kt`: `BackupRow` ganhou uma terceira linha (`Row` com `Icon` + `Text`, abaixo da linha de tamanho/aparelho) mostrando `[ícone] Automático`/`Manual`/`Modo Viagem`/`Não identificada` — nunca o texto "Origem: ...". Duas funções de extensão privadas no final do arquivo, `BackupOrigin?.icon()`/`BackupOrigin?.labelResId()`, mapeiam cada origem (incluindo `null`) para um ícone já existente no app (`AppIcons.Schedule`/`Person`/`Luggage`/`Info`) e uma nova string (`cloud_backup_origin_automatic`/`_manual`/`_travel_mode`/`_unknown`). Posição dos botões Restaurar/Lock/Excluir, lógica de restauração/lock/exclusão/retenção e layout geral da tela não foram tocados — só a altura do card cresceu o suficiente para a nova linha.

Backups antigos (sem a property `origin`) continuam funcionando exatamente como antes em toda operação — a única diferença visível é a nova linha mostrando "Não identificada".

### Ajuste 3 — Salas VIP para o próximo voo

`NextTripResolver.kt` ganhou duas funções novas, ao lado das já existentes (que permanecem intocadas e continuam usadas pelo card "Informações"/"próxima viagem" da Home, inalterado):
- `nextFlight(flights: List<FlightEntity>): FlightEntity?` — o primeiro voo `isActive()` da lista (já ordenada por data/horário pelo `FlightDao.getAll()`), a mesma noção de "próximo voo" já exibida no card "Próximo Voo".
- `airportCategoryPairsForFlight(flight: FlightEntity): Set<Pair<String, String>>` — os pares (aeroporto IATA, categoria Nacional/Internacional) de origem/destino de **um único voo**, mesma regra de classificação (`flight.isInternational`) de `airportCategoryPairs(travelId, ...)`, só que sem depender de nenhum vínculo com viagem.

`HomeViewModel.kt`: `nextTripAirportCategoryPairs` passou de `NextTripResolver.airportCategoryPairs(nextTripInfo.travelId, crossRefs, flights)` para `NextTripResolver.airportCategoryPairsForFlight(nextFlight.flight)`, reaproveitando o `FlightEntity` **já resolvido** pelo card "Próximo Voo" (`nextFlight?.flight`, de `activeFlights.firstOrNull()`) — garante que a seção de salas sempre concorda com o mesmo voo mostrado no topo da Home. O restante do cálculo (match por `(codigoIATA, classificacao)` contra as salas, `AccessChecker.isCoberta`, de-duplicação por id) não foi alterado.

`LoungesViewModel.kt`: `nextTripAirportCategoryPairs` deixou de depender de `TravelRepository`/`TravelFlightCrossRef` (removidos da injeção do construtor, por terem ficado sem nenhum outro uso neste arquivo) e passou a ser `flightRepository.getAll().map { NextTripResolver.nextFlight(it)?.let { f -> NextTripResolver.airportCategoryPairsForFlight(f) }.orEmpty() }` — mesma fonte usada pela Home, nunca duplicada. `matchesNextTrip` (a condição do filtro) e todo o restante do `uiState` (`matchesFilter`/`matchesClassification`/`matchesMine`, chips de programa, etc.) permanecem exatamente como estavam.

**Strings alteradas** (pt/en/es): `home_favorite_lounges` ("Salas para sua próxima viagem" → "Salas VIP para o próximo voo") e `lounges_filter_next_trip` ("Próxima viagem" → "Próximo voo") — só o texto exibido; os nomes dos recursos, as chaves internas de persistência do filtro (`loungesOriginFilter`/`NEXT_TRIP`) e `pendingNextTripFilter` não foram renomeados, para não ampliar o escopo da mudança.

**Compatibilidade de backup:** nenhuma alteração em `BackupData`/schema/migrations em nenhum dos 2 ajustes — a origem do backup nunca entra no JSON exportado/importado (não é um dado do usuário, é metadado operacional do próprio arquivo na nuvem).

**Testes:** nenhum teste automatizado ou manual executado nesta rodada, a pedido explícito.

---

## 75. Verificação e restauração de backup durante o onboarding (v3.3.33, `versionCode` 137)

**Motivação:** um usuário que já possui dados do Trip Control em um backup na nuvem (reinstalação, troca de aparelho) não devia precisar recadastrar tudo manualmente logo na primeira abertura — o onboarding (seção 73) já tem a conexão Google como primeira etapa; faltava aproveitar esse momento para oferecer a restauração.

### Estado transiente novo — `BackupCheckState` (`OnboardingViewModel.kt`)

```kotlin
sealed interface BackupCheckState {
    data object Idle : BackupCheckState
    data object Checking : BackupCheckState
    data class Found(val fileId: String) : BackupCheckState
    data class Restoring(val fileId: String) : BackupCheckState
}
```

Exposto como `OnboardingUiState.backupCheck`, **nunca persistido** (não entra no `combine` com os flows de `UserPreferences` — é um `MutableStateFlow` próprio do ViewModel, pré-combinado com `_signInFailed` para caber no overload de 5 flows do `combine()`, mesmo padrão já documentado em `RootViewModel`). Uma morte de processo no meio da verificação simplesmente perde esse estado e o usuário volta para a etapa Google normalmente — nenhuma trava, nenhum dado corrompido.

### Fluxo — conexão Google → verificação → prompt → restauração

`OnboardingViewModel.connectGoogle()` (já existente) não mudou sua assinatura — só o que acontece em `SignInResult.Success` quando a conexão partiu da própria etapa Google (`wasOnGoogleStep`): em vez de avançar direto para Viagem, agora define `_backupCheck = Checking`. `OnboardingScreen.kt`'s `GoogleStep` ganhou um `when` sobre `state.backupCheck`:

- **`Checking`** → novo composable `BackupCheckLoading`, que obtém um `ManageCloudBackupsViewModel` fresco via `hiltViewModel()` (mesma tela "Gerenciar Backups em Nuvem", mesma chamada `CloudBackupManager.listAvailableBackups()`, **nenhuma consulta nova ao Drive**) — seu próprio `init { load() }` já dispara a listagem. Um `LaunchedEffect` observa `state.loading`/`state.backups` e resolve para `OnboardingViewModel.onBackupCheckResolved(fileId mais recente ou null)` assim que a listagem termina; `consentEvent` (quando a autorização do Drive ainda não foi concedida) é tratado com o mesmo `rememberLauncherForActivityResult`/`onConsentGranted()` já usado em `ManageCloudBackupsScreen.kt`, com uma flag local `consentPending` para não resolver como "sem backup" enquanto a tela de consentimento está em andamento. Nenhuma mensagem de erro é exibida aqui (seção 7/8 do prompt) — qualquer resultado que não seja "achou backup" simplesmente continua o onboarding.
- **`Found(fileId)`** → reaproveita o próprio `OnboardingScaffold` do onboarding (ícone `AppIcons.Restore`, já usado em "Gerenciar Backups em Nuvem"), com a mensagem exigida literalmente ("Encontramos backups na sua conta. Deseja restaurar e recuperar seus dados?") e os botões já existentes `action_yes`/`action_no` ("Sim"/"Não") — nenhum componente novo, nenhuma tela separada do resto do onboarding.
- **`Restoring(fileId)`** → novo composable `BackupRestoring`, que obtém um `SettingsViewModel` fresco e chama **o mecanismo de restauração já existente**, sem nenhuma lógica paralela: `settingsViewModel.restoreSelectedBackup(fileId)` (default = todas as seções, igual a qualquer restauração manual) uma única vez (`LaunchedEffect(fileId)`), tratando `consentEvent` do mesmo jeito, e resolvendo pelo `cloudMessage` já emitido por `SettingsViewModel.handleSyncResult()` — `R.string.cloud_restore_success` chama `OnboardingViewModel.onBackupRestored()`; qualquer outra mensagem (`cloud_restore_error`/`cloud_not_signed_in`/`cloud_offline`) chama `onBackupRestoreFailed()`.

### Decisão de encerrar ou continuar o onboarding (`OnboardingViewModel.onBackupRestored()`)

Depois que a restauração é confirmada bem-sucedida, uma única checagem local:

```kotlin
val hasTravel = travelRepository.getAllList().isNotEmpty()
val hasCard = cardRepository.getActiveCards().first().isNotEmpty()
val hasFlight = flightRepository.getAllList().isNotEmpty()
```

Se as três forem verdadeiras → `finishOnboarding()` (vai direto para a Home, exatamente como o botão "Começar a usar"). Caso contrário, `_skipSteps` (novo `MutableStateFlow<Set<OnboardingStep>>`, também transiente/não persistido) passa a conter cada etapa cujo dado já existe, e o onboarding segue normalmente a partir de Viagem — mas `goToTravel()`/`goToFlight()`/`goToCard()` passaram a chamar um novo `advanceTo(step)` em vez de `setStep(step)` diretamente: `advanceTo` pula sequencialmente (Viagem → Voo → Cartão → Final) qualquer etapa presente em `_skipSteps`, landando na primeira que ainda falta. Uma restauração que não recuperou nada (ou um onboarding que nunca passou por restauração) mantém `_skipSteps` vazio, então `advanceTo` se comporta exatamente como o `setStep` de antes — nenhuma mudança de comportamento para o caso já existente.

**"Não" no prompt, nenhum backup encontrado, ou qualquer falha:** todos os três caminhos chamam o mesmo `goToTravel()` (sem marcar nenhum `_skipSteps`) — o onboarding continua exatamente como antes desta ajuste, pedindo as três etapas normalmente.

### Arquivos alterados

- `OnboardingViewModel.kt`: `BackupCheckState` (novo), `OnboardingUiState.backupCheck` (novo campo), injeção de `CardRepository`/`FlightRepository` (novos), `_backupCheck`/`_skipSteps` (novos `MutableStateFlow`s), `connectGoogle()` (ajustado), `onBackupCheckResolved()`/`declineRestore()`/`confirmRestore()`/`onBackupRestored()`/`onBackupRestoreFailed()` (novos), `goToTravel()`/`goToFlight()`/`goToCard()` passaram a chamar `advanceTo()` (novo) em vez de `setStep()` diretamente.
- `OnboardingScreen.kt`: `GoogleStep` ganhou o `when` sobre `backupCheck`; dois composables novos, `BackupCheckLoading` e `BackupRestoring`.
- `strings.xml`/`values-en`/`values-es`: `onboarding_backup_found_title`/`onboarding_backup_found_message` (novas); reaproveitadas `action_yes`/`action_no` (já existiam).

**Nenhuma alteração** em `BackupManager`, formato `BackupData`, estrutura do JSON, Drive App Data Folder, `CloudBackupManager`/`DriveBackupService`, retenção, Lock, backup automático/manual/Modo Viagem, ou nas telas "Gerenciar Backups em Nuvem"/Configurações — toda a reutilização é por composição (`hiltViewModel()` dos ViewModels já existentes), nunca por alteração deles.

**Compatibilidade de backup:** nenhuma alteração em `BackupData`/schema/migrations.

**Testes:** nenhum teste automatizado ou manual executado nesta rodada, a pedido explícito.

---

## 76. Card de curiosidades do Perfil do Viajante na Home (v3.3.34, `versionCode` 138)

**Motivação:** dar à Home uma segunda fonte de conteúdo relevante na seção "Informações" para os dias em que não há uma viagem antiga "déjà vu" para mostrar, sem criar uma segunda implementação de estatísticas — o Perfil do Viajante (`buildTravelerProfile`, seção 5.8 do `PRODUCT.md`) já calcula exatamente esse tipo de frase.

### Reaproveitamento do cálculo (`HomeViewModel.kt`)

`HomeViewModel` ganhou três repositories novos no construtor — `TravelDestinationRepository`, `TravelCarRentalRepository`, `TravelOtherTransportRepository` — e um `init {}` novo (a reatividade existente do `uiState` principal, seu `combine()` de 5 flows, **não foi tocada**). Esse `init` roda uma única vez por instância do ViewModel e replica exatamente o carregamento que `TravelerProfileViewModel.kt` já faz (mesmas chamadas `getAllList()`/`getAllCrossRefs()`, mesmo filtro `category != "OWN"` para Outros Transportes), chamando o mesmo `buildTravelerProfile(...)` de `TravelerProfileCalculator.kt` — **nenhuma função de cálculo nova**. O resultado:

```kotlin
val pool = profile.categories.flatMap { it.stats + it.records + it.facts }
_travelerCuriosity.value = pool.randomOrNull()
```

Cada linha desse pool só existe porque `buildTravelerProfile` já aplicou suas próprias regras de "mais comum" (≥ 2 itens comparáveis, sem empate) — nada aqui re-valida ou re-deriva uma estatística, só sorteia uma entre as já válidas. Exposto como `HomeViewModel.travelerCuriosity: StateFlow<ProfileStatLine?>`, **separado** do `uiState` principal — carregado uma única vez (não recalcula a cada mudança no Room nem a cada recomposição), exatamente a estabilidade que o ajuste pede.

### Formatação compartilhada — `resolveStatLine` (novo `ui/util/ProfileStatLineFormatter.kt`)

A função que resolve um `ProfileStatLine`/`StatArg` em texto (`stringResource`/`pluralStringResource`) era `private` dentro de `TravelerProfileScreen.kt`. Foi extraída, sem nenhuma mudança de comportamento, para `ui/util/ProfileStatLineFormatter.kt` como `resolveStatLine(line: ProfileStatLine): String` pública — `TravelerProfileScreen.kt` agora importa a mesma função em vez de ter sua própria cópia, e `HomeScreen.kt` a reaproveita para formatar a curiosidade exatamente como o Perfil do Viajante formataria a mesma linha.

### Exibição mutuamente exclusiva com o déjà vu (`HomeScreen.kt`)

```kotlin
val dejaVu = state.dejaVuInfo
if (dejaVu != null) {
    item { InfoRow(icon = AppIcons.History, text = /* texto do déjà vu, inalterado */, onClick = { onOpenTravel(dejaVu.travelId) }) }
} else {
    travelerCuriosity?.let { line ->
        item { InfoRow(icon = AppIcons.Person, text = resolveStatLine(line), onClick = onOpenProfile) }
    }
}
```

A lógica que determina `DejaVuInfo` (`HomeViewModel.kt`) não foi tocada. O novo card reaproveita o próprio componente `InfoRow` já usado pelo déjà vu e pela linha de "próxima viagem" — mesmo card, mesma tipografia, mesmas cores — só com `AppIcons.Person` (o mesmo ícone do estado vazio do Perfil do Viajante) para deixar clara a ligação com aquela tela. Se não houver déjà vu NEM curiosidade válida, nenhuma linha aparece — nunca as duas juntas, nunca uma linha vazia.

### Navegação

`HomeScreen` ganhou o parâmetro `onOpenProfile: () -> Unit`; `AppNavGraph.kt` encaminha para `navController.navigate(Screen.TravelerProfile.route)` — a mesma rota já usada pelo botão de perfil na aba Viagens. Nenhuma tela ou rota nova.

**Arquivos alterados:** `HomeViewModel.kt`, `HomeScreen.kt`, `AppNavGraph.kt`, `TravelerProfileScreen.kt` (só a extração do resolver); novo `ui/util/ProfileStatLineFormatter.kt`. Nenhuma string nova — o conteúdo do card usa os mesmos recursos de string que `TravelerProfileCalculator.kt` já define.

**Testes:** nenhum teste automatizado ou manual executado nesta rodada, a pedido explícito.

---

## 77. Categoria automática ao gerar despesa a partir de item da viagem (v3.3.35, `versionCode` 139)

**Motivação:** a despesa criada pelo fluxo "Valor Pago → Despesas" (Hospedagem/Aluguel de Carro/Outro Transporte, seção 5.10 do `PRODUCT.md`) já chegava com descrição/valor/moeda/data preenchidos, mas nunca com a categoria — o usuário tinha que selecioná-la manualmente mesmo sabendo exatamente de onde a despesa veio.

### `ExpensePrefill` ganhou `category: String? = null` (`ExpenseFormViewModel.kt`)

Mesmo mecanismo já existente de pré-preenchimento (`ExpenseFormViewModel.pendingPrefill`, estático, consumido uma única vez no `init`) — só um campo novo, opcional. `TravelDetailScreen.kt`'s três construtores de prefill (`lodgingExpensePrefill`/`carRentalExpensePrefill`/`transportExpensePrefill`) passam o nome do [`ExpenseCategory`](app/src/main/java/com/dantweet/loungeflightcontrol/data/local/entity/ExpenseEntity.kt) correspondente:

- `lodgingExpensePrefill` → `ExpenseCategory.LODGING.name`
- `carRentalExpensePrefill` → `ExpenseCategory.TRANSPORT.name`
- `transportExpensePrefill` → `ExpenseCategory.TRANSPORT.name`

### Aplicado só no caminho de CRIAÇÃO (`ExpenseFormViewModel.kt`'s `init`)

```kotlin
category = prefill?.category ?: it.category,
```

Adicionado apenas no branch `else` (despesa nova, `existing == null`) do `init`. O branch de ATUALIZAÇÃO (`existing != null` — reeditar um registro já vinculado, ver AJUSTE "vínculo Valor Pago → Despesas") **não foi tocado**: continua com `category = existing.category`, preservando deliberadamente a categoria que a despesa já tinha salva (mesma regra documentada desde o AJUSTE 4 — nunca sobrescrever um dado real por causa de um prefill). `ExpenseFormScreen.kt` não precisou de nenhuma mudança — o chip de categoria já reage a `state.category` reativamente, então a categoria chega pré-selecionada e visível antes de salvar, sem nenhuma lógica nova de UI.

**Arquivos alterados:** `ExpenseFormViewModel.kt`, `TravelDetailScreen.kt`.

**Nenhuma alteração** em: formulário de Hospedagem/Aluguel de Carro/Outro Transporte, a pergunta "deseja adicionar às despesas?", o comportamento ao responder "Não", `ExpenseFormScreen.kt`, outras formas de criar despesa, ou a lista/nomenclatura de categorias existentes.

**Compatibilidade:** nenhuma alteração em `BackupData`/schema/migrations — `category` continua um campo já existente de `ExpenseEntity`, só passou a ser preenchido mais uma vez (via prefill) antes do primeiro save.

**Testes:** nenhum teste automatizado ou manual executado nesta rodada, a pedido explícito.

---

## 78. Verificação de backup em todos os pontos de primeiro login Google (v3.3.36, `versionCode` 140)

**Motivação:** a verificação pós-login (seção 75) só cobria a primeira etapa do onboarding — faltavam os outros dois pontos em que o usuário pode fazer seu primeiro login Google: o botão "Conectar com Google" da etapa final "Tudo pronto!" (quando a primeira etapa foi pulada) e o primeiro login pelas Configurações.

### Ponto 1 — botão de Google na etapa final do onboarding (`OnboardingViewModel.kt`/`OnboardingScreen.kt`)

Antes, `connectGoogle()` só disparava `_backupCheck = Checking` quando `wasOnGoogleStep` era verdadeiro — conectar a partir de "Tudo pronto!" simplesmente fazia login sem nenhuma verificação. Agora o check sempre dispara em qualquer sign-in bem-sucedido; um novo campo `backupCheckStartedFromGoogleStep: Boolean` (não persistido) grava **de onde** o check começou, só para decidir a navegação pós-check:

```kotlin
fun onBackupCheckResolved(mostRecentFileId: String?) {
    _backupCheck.value = if (mostRecentFileId != null) Found(mostRecentFileId) else Idle
    if (mostRecentFileId == null && backupCheckStartedFromGoogleStep) goToTravel()
}
```

Sem backup, "Não", ou falha: só avança para Viagem (`goToTravel()`) quando o check começou na própria etapa Google — iniciado em "Tudo pronto!", simplesmente volta ao Idle, sem mover o usuário de lugar (ele já está exatamente onde deveria estar). Uma restauração bem-sucedida (`onBackupRestored()`) **não foi alterada** — continua sempre reavaliando viagem+cartão+voo e decidindo `finishOnboarding()`/`goToTravel()` (com `_skipSteps`) independente de onde o check começou, porque um backup restaurado de verdade sempre precisa ser considerado, não importa em qual etapa o usuário estava.

`OnboardingScreen.kt`: a renderização de `BackupCheckState` (Checking/Found/Restoring, antes dentro de `GoogleStep`) foi movida para o topo de `OnboardingScreen`, acima do `when(state.step)` — assim o mesmo overlay funciona independente de estar na etapa Google ou na etapa Final. `GoogleStep` ficou só com o conteúdo do estado `Idle` (conectar/já conectado). `FinishStep` **não precisou de nenhuma mudança** — seu botão já chamava `viewModel.connectGoogle(context)`.

### Ponto 2 — primeiro login pelas Configurações (`SettingsViewModel.kt`/`BackupCloudScreen.kt`)

`SettingsViewModel.signIn()` passou a capturar `wasSignedIn = cloudPrefs.signedInEmail.first().isNotBlank()` **antes** de chamar `authManager.signIn()`; em caso de sucesso, se `!wasSignedIn`, chama um novo `checkForBackupAfterFirstLogin()` — mesma listagem (`cloudBackupManager.listAvailableBackups()`, já usada por `ManageCloudBackupsViewModel`/pela verificação do onboarding), nunca uma consulta paralela ao Drive. Achando backup, guarda o id do mais recente em `_backupRestorePrompt` (novo `StateFlow<String?>`); `BackupCloudScreen.kt` observa esse flow e mostra um `AlertDialog` com o **mesmo texto** já usado no onboarding (`R.string.onboarding_backup_found_title`/`onboarding_backup_found_message`, reaproveitados tal como estão — nomes com prefixo "onboarding_" mantidos de propósito, trocar o nome do recurso seria um refactor não relacionado a este ajuste) e as mesmas strings `action_yes`/`action_no`. "Sim" chama `confirmBackupRestore()`, que delega para `restoreSelectedBackup(fileId)` — o mesmo método que "Gerenciar Backups em Nuvem" já usa, com o mesmo tratamento de consentimento do Drive (`consentEvent`/`onConsentGranted()`) e as mesmas mensagens de sucesso/erro (`cloudMessage`). "Não" (`declineBackupRestore()`) só fecha o diálogo.

Novo caso no `PendingConsentAction` privado do ViewModel, `ListBackups`, cobre o consentimento necessário para a **listagem** em si (separado dos já existentes `Backup`/`Restore`) — `onConsentGranted()` ganhou um `when` adicional que, nesse caso, só re-chama `checkForBackupAfterFirstLogin()`.

**"Não transformar cada abertura das Configurações numa nova solicitação":** como a checagem só é disparada dentro de `signIn()` (nunca ao simplesmente abrir a tela já conectado) e só quando `!wasSignedIn`, reabrir "Backup na Nuvem" com a conta já conectada nunca repete a pergunta — ela só volta a aparecer depois de um novo "Sair da Conta Google" seguido de um novo login.

### Reuso

Os três pontos (onboarding/etapa Google, onboarding/etapa Final, Configurações) chamam a mesma listagem (`CloudBackupManager.listAvailableBackups`) e a mesma restauração (`SettingsViewModel.restoreSelectedBackup` → `CloudBackupManager.restoreBackup`) — nenhuma segunda implementação foi criada para verificar, listar, selecionar o mais recente ou restaurar.

**Arquivos alterados:** `OnboardingViewModel.kt`, `OnboardingScreen.kt`, `SettingsViewModel.kt`, `BackupCloudScreen.kt`.

**Nenhuma alteração** em: `GoogleAuthManager`/Credential Manager/Google Sign-In, Google Drive/App Data Folder, `BackupManager`, `CloudBackupManager`/`DriveBackupService` (mecanismo de restauração, retenção, Lock), backup automático, backup manual, Modo Viagem.

**Testes:** nenhum teste automatizado ou manual executado nesta rodada, a pedido explícito.

---

## 79. Persistência do status do último backup + correção dos ícones Backup Local/Nuvem (v3.3.37, `versionCode` 141)

**Motivação:** dois ajustes independentes — (1) o status "Sincronizado"/"Backup pendente" na tela "Backup na Nuvem" usava o dirty-flag `cloudPrefs.pendingBackup` ("há alteração local ainda não enviada"), sem relação com os 7 dias desde o último backup realmente enviado, e um backup restaurado nunca atualizava "Último backup"; (2) "Backup Local" e "Backup em Nuvem" (tela Configurações) usavam ícones trocados por engano.

### Ajuste 1 — Status baseado no tempo real desde o último backup

`CloudBackupPreferences.lastBackupAt` **já era persistido** via DataStore (sobrevive a fechar/reabrir o app, dias sem uso, etc.) — nenhuma mudança necessária aí. Os dois pontos que realmente precisavam de correção:

- **`BackupCloudScreen.kt`**: o status deixou de checar `cloudState.pendingBackup` e passou a calcular `backupStale = lastBackupAt <= 0L || (System.currentTimeMillis() - lastBackupAt) > 7 dias` (nova constante `BACKUP_STALE_AFTER_MILLIS`, mesma janela de 7 dias já usada pelo agendamento semanal do `AutoBackupScheduler`) — "Sincronizado" quando `!backupStale`, "Backup pendente" quando `backupStale` (incluindo o caso de nunca ter havido backup). `cloudState.lastError` continua tendo prioridade sobre os dois, como antes. Como o cálculo só depende de `lastBackupAt` (persistido) e do relógio real no momento em que a tela é composta, abrir/fechar o app ou ficar dias sem uso nunca "reseta" o status incorretamente — só o tempo real decorrido importa.
- **`CloudBackupManager.restoreBackup()`**: depois de uma restauração bem-sucedida, agora re-lista os backups (`drive.listBackups`, mesma chamada já usada por `listAvailableBackups`), localiza o arquivo pelo `fileId` e grava seu próprio timestamp (parseado do nome do arquivo) em `prefs.setLastBackupAt(...)` — o backup restaurado passa a ser reconhecido como o último backup da conta, com a data/hora correta, nunca "agora" e nunca deixado em branco. A lógica de parsing do nome do arquivo (antes só dentro de `toEntry()`) foi extraída para uma função privada `parseBackupTimestamp(fileName)`, reutilizada nos dois lugares — nenhuma duplicação. Falha ao re-listar/parsear nunca falha a restauração em si (já concluída com sucesso), é só best-effort para a data exibida.

Backup automático, manual e Modo Viagem continuam chamando `backupNow()`, que já atualizava `lastBackupAt`/`pendingBackup` corretamente — nenhuma mudança necessária ali. Retenção, Lock, limite de 10 backups, estrutura dos arquivos, `BackupManager`/`BackupData`, Drive/App Data Folder: intocados.

### Ajuste 2 — Ícones de Backup Local/Nuvem (`SettingsScreen.kt`/`AppIcons.kt`)

Em `SettingsScreen.kt`, a seção "BACKUP" tinha os ícones trocados: "Backup Local" usava `AppIcons.CloudUpload` (nuvem) e "Backup em Nuvem" usava `AppIcons.Group` (pessoas, sem nenhuma relação com nuvem). Corrigido para: "Backup Local" → novo `AppIcons.Storage` (`Icons.Rounded.Storage`, adicionado a `AppIcons.kt`); "Backup em Nuvem" → `AppIcons.CloudUpload` (o mesmo ícone de nuvem já usado em todo o app, ex. na própria tela "Backup na Nuvem"). Só o `icon =` de cada `RowItem` mudou — tamanho, cor, círculo de fundo, alinhamento, textos, navegação e os demais ícones das duas telas não foram tocados.

**Arquivos alterados:** `CloudBackupManager.kt`, `BackupCloudScreen.kt`, `SettingsScreen.kt`, `AppIcons.kt`.

**Nenhuma alteração** em: `CloudBackupPreferences.kt`, `DriveBackupService.kt`, `AutoBackupScheduler.kt`, `BackupManager`/`BackupData`, mecanismo de restauração, retenção, Lock, backup automático/manual/Modo Viagem, Google Drive/App Data Folder.

**Testes:** nenhum teste automatizado ou manual executado nesta rodada, a pedido explícito.

---

## 80. Redesign dos cards de Viagens + remoção completa do easter egg de duração (v3.3.38, `versionCode` 142)

**Motivação:** alinhar visualmente os cards de "Viagens" à linguagem já usada em "Salas VIP", e tornar a duração da viagem (antes um easter egg escondido, acionado por um ícone "ⓘ") uma informação permanente e sempre visível no card. A tela de Viagens **não tem filtros** — o redesign é só visual/estrutural, nada de filtro foi adicionado, removido ou alterado.

### `TravelCard` redesenhado (`TravelsScreen.kt`)

Antes: uma única `Column` (título/local/data) com um ícone "ⓘ" sobreposto no canto inferior direito (abria o easter egg). Agora: um `Row` com a mesma estrutura de [`LoungeCard`](app/src/main/java/com/dantweet/loungeflightcontrol/ui/components/LoungeCard.kt) (`height(IntrinsicSize.Min)`, `ShapeL`, bloco lateral esquerdo fixo + coluna de conteúdo com `weight(1f)`) — reaproveitada como referência visual, nunca copiada literalmente (o bloco lateral de Salas VIP mostra código IATA/terminal/favorito; o de Viagens não tem nenhum desses conceitos).

Novo composable privado `TravelDurationColumn` — o bloco lateral esquerdo: mesmo gradiente (`Brush.verticalGradient` com `AppAlpha.LoungeColumnTop`/`LoungeColumnBottom` na cor `primary`) e divisor tracejado à direita (`drawBehind`/`PathEffect.dashPathEffect`) que `LoungeCard` já usa, numa coluna própria de largura fixa (novo `TravelDurationColumnWidth = 84.dp` em `Dimensions.kt` — mais larga que `LoungeColumnWidth` de Salas VIP para caber "15 NOITES"/"16 DIAS" sem quebrar). Conteúdo: duas `Text` centralizadas (`AppTextStyles.historyBadge`, `maxLines = 1`, `softWrap = false`) — "X NOITES" na primeira linha, "X DIAS" na segunda, nunca numa linha só, nunca com vírgula. Cálculo **inalterado** — mesmas funções já existentes `tripDurationInNights`/`tripDurationInDays` (`domain/util/TripDuration.kt`).

Sem interação própria no bloco (sem `clickable` nele) — o `combinedClickable` continua só no `Row` do card inteiro (toque abre a viagem, pressão longa abre "Duplicar", ambos inalterados).

### Remoção completa do easter egg

- `TravelDetailScreen.kt`: removido por completo o composable `TripDaysEasterEggOverlay` (animação de escala/fade, `LaunchedEffect`, as duas constantes `EASTER_EGG_TEXT_WIDTH_FRACTION`/`EASTER_EGG_LINE_FONT_SIZE_SP`) e os imports que só ele usava (`Animatable`, `CubicBezierEasing`, `LinearOutSlowInEasing`, `FastOutSlowInEasing`, `tween`, `delay`, `graphicsLayer`, `TextAlign`, `.sp`). O antigo gatilho de 3 toques no nome da viagem já não existia mais nesta tela (migrado para o ícone "ⓘ" do card numa rodada anterior) — nada a remover ali além do composable em si.
- `TravelsScreen.kt`: removido o estado `easterEggTravel`, o bloco `easterEggTravel?.let { TripDaysEasterEggOverlay(...) }`, o ícone "ⓘ" (`AppIcons.Info`) e o parâmetro `onInfoClick` de `TravelCard` (e dos dois call sites, viagens futuras e anteriores).
- Removido o arquivo de teste `TripDaysEasterEggLabelRobolectricTest.kt` (`app/src/test/.../travel_detail/`) — testava exclusivamente as strings do easter egg; sem a feature, o teste perde todo sentido (nenhuma cobertura nova foi criada em seu lugar, conforme pedido).
- `strings.xml`/`values-en`/`values-es`: `travel_days_easter_egg_days`/`_nights` renomeadas para `travel_card_duration_days`/`_nights` (mesmo texto, "%d DIAS"/"%d NOITES" — só o nome do recurso mudou, já que a feature que o nome descrevia não existe mais); `travels_trip_duration_info` (contentDescription do ícone "ⓘ" removido) excluída, sem mais nenhum uso.
- Não existe mais nenhuma forma de abrir o antigo easter egg, e nenhum novo foi criado.

**Arquivos alterados:** `TravelsScreen.kt`, `TravelDetailScreen.kt`, `Dimensions.kt`, `strings.xml`, `values-en/strings.xml`, `values-es/strings.xml`; removido `TripDaysEasterEggLabelRobolectricTest.kt`.

**Nenhuma alteração** em: busca da tela de Viagens, navegação inferior, ordenação/agrupamento (viagens futuras/anteriores), menu "Duplicar", navegação para o detalhe da viagem, regra de cálculo de dias/noites, ou qualquer outra tela.

**Testes:** nenhum teste Robolectric criado ou executado nesta rodada, conforme pedido explícito.

---

## 81. Bandeiras dos países + cores de "NOITES"/"DIAS" no card de Viagens (v3.3.39, `versionCode` 143)

**Motivação:** dois ajustes pontuais sobre o redesign dos cards de Viagens (seção 80) — adicionar as bandeiras dos países visitados no bloco lateral, e diferenciar visualmente "X NOITES" (destaque) de "X DIAS" (secundário), sem tocar em nada mais do redesign já entregue.

### Ajuste 1 — Bandeiras dos países

Novo arquivo `domain/util/CountryFlag.kt`:
- `countryCodeToFlagEmoji(countryCode: String): String?` — converte um código ISO 3166-1 alpha-2 (mesmo formato já usado em `TravelDestinationEntity.countryCode`/`TravelEntity.destinationCountryCode`, ex. `"BR"`) no emoji de bandeira correspondente, combinando os dois Regional Indicator Symbols Unicode. Retorna `null` para qualquer entrada que não seja exatamente duas letras — nunca um palpite.
- `firstDistinctCountryFlags(countryCodes: List<String>, max: Int = 3): List<String>` — os emojis dos até `max` primeiros países **distintos** de `countryCodes`, na ordem em que aparecem; para de procurar assim que `max` países distintos já foram encontrados (os seguintes, mesmo que distintos, são ignorados).

`TravelsViewModel.kt`: `TravelListItem` ganhou `destinationCountryCodesInOrder: List<String>`, calculado em `TravelEntity.toListItem()` — destino principal (`destinationCountryCode`) primeiro, depois os destinos extras **ordenados por `TravelDestinationEntity.order`** (nunca pela ordem bruta do banco: `TravelDestinationRepository.getAll()`/`TravelDestinationDao.getAll()` não tem `ORDER BY`, só `getByTravel()` tem — por isso o `.sortedBy { it.order }` explícito aqui, sem alterar o DAO). Cidades sem código de país estruturado (cadastradas antes do seletor de cidade existir) são simplesmente omitidas da lista. Os três campos de busca já existentes (`extraDestinationCities`/`States`/`Countries`) **não foram tocados** — continuam exatamente como estavam, usados só para filtro de busca (onde ordem não importa).

`TravelsScreen.kt`: `TravelDurationColumn` ganhou o parâmetro `countryCodes: List<String>` e uma terceira `Text` condicional (`if (flags.isNotEmpty())`), abaixo de "X DIAS" — `flags.joinToString(" ")`, `maxLines = 1`, `softWrap = false` (nunca quebra para uma segunda linha), estilo `AppTextStyles.terminal` (já existente, menor que o das duas linhas de duração, para ficar discreta). Sem `color` definida no `Text` — emojis coloridos sempre renderizam com suas próprias cores, independente do parâmetro `color` do Compose. Sem nenhum `clickable`/interação.

### Ajuste 2 — Cores de "NOITES"/"DIAS"

Em `TravelDurationColumn`, a `Text` de "X DIAS" trocou `color = MaterialTheme.colorScheme.primary` por `color = MaterialTheme.colorScheme.onSurfaceVariant` — a mesma cor já usada pelo ícone de localização (`AppIcons.LocationOn`) e pela linha de datas do card. "X NOITES" não foi tocada (continua `colorScheme.primary`). Nenhuma fonte, tamanho, alinhamento, espaçamento ou estrutura do bloco foi alterado.

**Arquivos alterados:** novo `domain/util/CountryFlag.kt`; `TravelsViewModel.kt`, `TravelsScreen.kt`.

**Nenhuma alteração** em: estrutura visual dos cards (já redesenhados na seção 80), cálculo de noites/dias, busca, navegação inferior, cadastro/ordem de cidades, dados da viagem, ou qualquer outra tela. Nenhum filtro/favorito/easter egg foi criado.

**Testes:** nenhum teste automatizado, Robolectric ou manual executado nesta rodada, conforme pedido explícito.

---

## 82. 22 novas cidades do Paraguai + correção de duplicação no catálogo de cidades (v3.3.40, `versionCode` 144)

**Motivação:** usuário pediu para acrescentar 22 cidades do Paraguai (recebidas já no formato `city`/`state`/`country`/`countryCode` de `cities.json`) ao catálogo de cidades do `CitySelector`, disponível no próximo build.

### Cidades adicionadas (`app/src/main/assets/cities.json`)

Inseridas no mesmo bloco onde já viviam as 25 cidades paraguaias existentes (entre "Pilar" e "Assen/Países Baixos", mantendo o agrupamento por país do arquivo): Areguá, San Bernardino, Tobatí, Pirayú, Paraguarí, Quiindy, Ypacaraí, Itá, Villa Florida, San Juan Bautista, Ayolas, Hohenau, Obligado, Filadelfia, Loma Plata, Salto del Guairá, Bella Vista Norte, Capitán Bado, Ypejhú, Mayor Otaño, Puerto Indio, Bahía Negra — total do Paraguai: 25 → 47. Total geral do arquivo: 26.829 → 26.851 (validado com `python -m json.load`). `SeedData.CURRENT_CITIES_SEED_VERSION` (1 → 2) foi incrementado para que instalações já existentes recebam as novas cidades no próximo lançamento do app, sem precisar reinstalar.

### Bug encontrado e corrigido — duplicação de cidades no re-seed (`CityDao.kt`/`DatabaseSeeder.kt`)

Ao preparar o bump de versão acima, identifiquei que o mecanismo existente de `seedCitiesIfNeeded()` (`cityDao.insertAll(cities, onConflict = IGNORE)`) **nunca detectaria conflito**: `CityEntity.id` é `@PrimaryKey(autoGenerate = true)`, e `CitySeedDto.toEntity()` nunca define um `id` (fica em 0, o default) — o Room/SQLite trata id=0 como "gerar um novo", então toda inserção recebe um id livre, nunca colide com nada. Isso significa que, na primeira vez que `CURRENT_CITIES_SEED_VERSION` fosse incrementado (exatamente o que este ajuste faz), qualquer instalação já existente teria as ~26.829 cidades já cadastradas **duplicadas por completo**, em vez de só receber as 22 novas — um bug real que seria exposto na prática por este próprio ajuste, nunca antes exercitado em produção (era a primeira vez que o catálogo de cidades recebia uma segunda versão de seed desde o lançamento original).

Corrigido **sem alterar schema nem criar migration**: novo `CityDao.getAllIdentityKeys()` (uma única query, `city || '|' || state || '|' || countryCode` de todas as linhas já existentes) e `seedCitiesIfNeeded()` passou a filtrar o JSON carregado contra esse conjunto **antes** de chamar `insertAll()` — só as cidades cuja combinação (cidade, estado, código do país) ainda não existe são inseridas. `insertAll()`/`IGNORE` permanecem como estavam (agora uma rede de segurança inofensiva, não o mecanismo real de deduplicação). Uma instalação nova (tabela vazia) se comporta exatamente como antes — nenhuma mudança de comportamento para esse caso.

**Arquivos alterados:** `cities.json`, `SeedData.kt`, `CityDao.kt`, `DatabaseSeeder.kt`.

**Nenhuma alteração** em schema do Room (sem nova migration), `CitySelector`, formulários de cadastro, ou qualquer outra tabela/seed (Salas VIP, Programas, Companhias Aéreas).

**Testes:** nenhum teste automatizado, Robolectric ou manual executado nesta rodada.

---

## 83. Singular/plural de "NOITE(S)"/"DIA(S)" + bandeiras até 6 com distribuição em linhas (v3.3.41, `versionCode` 145)

**Motivação:** dois ajustes pontuais sobre o card de Viagens já redesenhado (seções 80–82, preservado integralmente) — corrigir a pluralização de "NOITES"/"DIAS" para o singular quando o valor é 1, e aumentar o limite de bandeiras de países de 3 para 6, exigindo distribuição em até 2 linhas.

### Ajuste 1 — Singular/plural de "NOITE(S)"/"DIA(S)"

`travel_card_duration_nights`/`travel_card_duration_days` (`values/strings.xml`, `values-en`, `values-es`) deixaram de ser `<string>` simples e passaram a `<plurals>`, com `quantity="one"` (singular: "1 NOITE"/"1 DIA"/"1 NIGHT"/"1 DAY"/"1 NOCHE"/"1 DÍA") e `quantity="other"` (plural, usado tanto para 0 quanto para 2+: "0/2/5 NOITES"/"DIAS" etc.) — as regras CLDR padrão do Android para pt/en/es já resolvem exatamente a regra pedida (0 e 2+ → plural, 1 → singular) sem nenhuma lógica customizada. `TravelsScreen.kt`: `TravelDurationColumn` troca as duas chamadas `stringResource(R.string....)` por `pluralStringResource(R.plurals...., valor.toInt(), valor)`. O cálculo de `tripDurationInNights`/`tripDurationInDays` (`domain/util/TripDuration.kt`) não foi tocado — só a formatação do texto. A ordem (NOITES sempre acima de DIAS) e as cores por linha (seção 81) também não foram tocadas.

### Ajuste 2 — Bandeiras: limite 3 → 6, com distribuição em linhas

`domain/util/CountryFlag.kt`: `firstDistinctCountryFlags`'s `max` default subiu de 3 para 6 (único call site, em `TravelsScreen.kt`) — a lógica de dedup/ordem (primeiro destino principal, depois extras por `TravelDestinationEntity.order`, nunca repete país, para ao achar `max` distintos) não foi alterada.

`TravelsScreen.kt`: nova função privada `flagRows(flags: List<String>): List<List<String>>` — regra fixa de distribuição: ≤3 bandeiras → uma linha só com todas; 4 → `[2, 2]`; 5 → `[3, 2]`; 6 → `[3, 3]` (nunca mais de 2 linhas, nunca mais de 3 bandeiras por linha). `TravelDurationColumn` passou a iterar `flagRows(flags)` e renderizar um `Text` por linha (antes: um único `Text` com `flags.joinToString(" ")`), cada um com o mesmo estilo/`padding(top = Space2)`/`maxLines = 1`/`softWrap = false` de antes. A centralização independente de cada linha vem de graça do `horizontalAlignment = Alignment.CenterHorizontally` já existente no `Column` pai — nenhuma lógica de centralização adicional foi necessária (a segunda linha fica centralizada em relação ao bloco, não alinhada à esquerda sob a primeira). Bandeiras continuam sem nenhuma interação/`clickable`.

**Arquivos alterados:** `values/strings.xml`, `values-en/strings.xml`, `values-es/strings.xml`, `domain/util/CountryFlag.kt`, `TravelsScreen.kt`.

**Nenhuma alteração** em: estrutura visual dos cards, bloco lateral, cálculo de dias/noites, ordem/cores de "NOITES"/"DIAS", dedup/ordem de bandeiras, busca, navegação inferior, cadastro de cidades/países, comportamento de clique do card, filtros, favoritos, ou o easter egg (já removido na seção 80, sem reintrodução).

**Testes:** nenhum teste automatizado, Robolectric ou manual executado nesta rodada, conforme pedido explícito.

---

## 84. Categoria Booking + reorganização de categorias de Despesas + exclusão em massa de backups (v3.3.42, `versionCode` 146)

**Motivação:** três ajustes pontuais independentes — expandir os tipos de hospedagem, reorganizar/expandir as categorias de despesas e adicionar uma forma de limpar backups antigos em nuvem de uma vez, respeitando o Lock já existente.

### Ajuste 1 — Categoria "Booking" em Hospedagem

`TravelLodgingFormSheet.kt`: `LodgingType` (enum local, persistida por `.name`) ganhou `BOOKING`. `SELECTABLE_LODGING_TYPES` passou a ser `HOTEL, AIRBNB, BOOKING, POUSADA, HOSTEL, OUTRO` — essa lista é a própria ordem de exibição dos chips (`FlowRow`), então a ordem pedida (Hotel, Airbnb, Booking, Pousada, Hostel, Outro) é automática. As duas funções `lodgingTypeLabel` duplicadas (`TravelDetailScreen.kt` e `TravelerProfileCalculator.kt`, mesma convenção `when(type: String)`) ganharam o branch `"BOOKING" -> R.string.travel_lodging_type_booking`. Nova string `travel_lodging_type_booking` = "Booking" (igual nos 3 idiomas, nome de marca). Nenhuma hospedagem/backup existente é afetada — "Booking" é só mais um valor possível de `TravelLodgingEntity.type`, igual aos demais.

### Ajuste 2 — Reorganização das categorias de Despesas

`ExpenseEntity.kt`: `ExpenseCategory` (persistida por `.name`, nunca por ordinal — `ExpenseFormScreen.kt` itera `ExpenseCategory.entries` diretamente para montar os chips, então a ordem de declaração do enum = ordem exibida) reordenada e expandida para `FOOD, TRANSPORT, LODGING, FLIGHTS, SHOPPING, LEISURE, EVENTS, HEALTH, OTHER` — exibida como Alimentação, Transporte, Hospedagem, **Passagens**, Compras, Lazer, **Eventos**, Saúde, Outros. `FLIGHTS` e `EVENTS` são categorias novas; as demais mantêm o significado de antes. Novas strings `expense_category_flights`/`expense_category_events`. Despesas já cadastradas continuam carregando/exibindo normalmente (categoria é uma string independente de posição no enum). O mapeamento automático ao gerar despesa a partir de um item da viagem (`TravelDetailScreen.kt`: Hospedagem → `ExpenseCategory.LODGING`, Aluguel de Carro/Outro Transporte → `ExpenseCategory.TRANSPORT`) referencia o enum diretamente, não mudou.

### Ajuste 3 — Excluir todos os backups em nuvem

`ManageCloudBackupsViewModel.kt`: `PendingConsentAction` ganhou `DeleteAll(remainingFileIds)` (guarda os fileIds ainda não excluídos, para retomar exatamente do ponto em que o consentimento do Drive foi pedido, sem recomeçar o lote). Novas funções: `unlockedBackupCount()` (quantos backups não travados existem agora, usado na mensagem de confirmação e para habilitar/desabilitar o botão) e `deleteAllUnlocked()` → `deleteAllFrom(fileIds)` privada, que chama `cloudBackupManager.deleteBackup(fileId)` — a MESMA função já usada pela exclusão individual — um fileId por vez, pulando erros pontuais e continuando o lote; só `NeedsConsent`/`Offline`/`NotSignedIn` interrompem (o primeiro é retomável via `onConsentGranted`). A lista de backups travados (`CloudBackupEntry.locked`) nunca entra em `fileIds` — backups travados nunca são tocados, nem seus metadados alterados, nem desbloqueados temporariamente. Ao final do lote, `load()` recarrega a lista uma única vez.

`ManageCloudBackupsScreen.kt`: novo botão "Excluir todos os backups" (`SecondaryButton`, mesmo componente já usado em outras telas) num rodapé fixo abaixo da lista, com `navigationBarsPadding()` (mesmo padrão de inset já usado nesta tela) — nunca encoberto pela barra de navegação do sistema, nunca rola junto com a lista. Desabilitado quando não há nenhum backup não travado. Toque abre `AppDeleteDialog` (mesmo diálogo de confirmação destrutivo usado em todo o app, incluindo o aviso padrão "Esta ação não poderá ser desfeita") informando quantos backups serão excluídos e que os travados não são afetados; só então `deleteAllUnlocked()` é chamado.

**Arquivos alterados:** `TravelLodgingFormSheet.kt`, `TravelDetailScreen.kt`, `TravelerProfileCalculator.kt`, `ExpenseEntity.kt`, `ManageCloudBackupsViewModel.kt`, `ManageCloudBackupsScreen.kt`, `values/strings.xml`, `values-en/strings.xml`, `values-es/strings.xml`.

**Nenhuma alteração** em: schema/migrations do Room (nenhuma migration necessária — tipo/categoria continuam sendo `String`/`String?`), limite/retenção automática de backups, exclusão individual, restauração, origem do backup, backup automático/manual/Modo Viagem, login Google, Viagens, Voos, Salas VIP, notificações, Perfil do Viajante, Home, ou qualquer layout fora do escopo descrito.

**Limitação observada (não corrigida, fora de escopo):** nenhum problema pré-existente novo foi encontrado durante esta rodada.

**Testes:** nenhum teste automatizado, Robolectric ou manual executado nesta rodada, conforme pedido explícito.

---

## 85. Animação durante exclusão em lote de backups + ícone "Visualizar voo" (v3.3.43, `versionCode` 147)

**Motivação:** dois ajustes pontuais independentes — dar feedback visual claro durante a operação "Excluir todos os backups" (seção 84) e trocar um ícone no card de Voos que podia ser confundido com outro já existente.

### Ajuste 1 — Anel de progresso na exclusão em lote

`ManageCloudBackupsViewModel.kt`: `ManageCloudBackupsUiState` ganhou `deletingAllProgress: Float?` (`null` = nenhuma exclusão em lote em andamento; `0f..1f` = fração já processada do total). `PendingConsentAction.DeleteAll` passou a guardar também `total: Int` (além de `remainingFileIds`), para a porcentagem continuar correta mesmo se a operação pausar no meio por causa do consentimento do Drive e for retomada depois por `onConsentGranted`. `deleteAllFrom(fileIds, total)` atualiza `deletingAllProgress` a cada item processado (excluído ou pulado por erro pontual) e volta para `null` sempre que a operação termina ou pausa (sucesso, erro fatal ou aguardando consentimento) — puramente visual, a lógica de exclusão em si (reaproveitando `cloudBackupManager.deleteBackup` um fileId por vez, nunca tocando em backups travados) não mudou.

`ManageCloudBackupsScreen.kt`: novo composable privado `DeleteAllProgressRing(progress: Float)` — `Canvas` com dois `drawArc` (trilha de fundo em `outlineVariant` + arco de progresso em `colorScheme.primary`, a cor de destaque atual do usuário, nunca fixa), `StrokeCap.Round`, começando em `-90f` (12h) e avançando em sentido horário, com `animateFloatAsState`/`tween(900ms, CubicBezierEasing(0.16f, 1f, 0.3f, 1f))` reproduzindo a suavização da referência CSS fornecida (`cubic-bezier(0.16, 1, 0.3, 1)`), adaptada ao Compose — nenhum HTML/CSS/JS envolvido. Exibido num overlay de tela inteira com scrim (mesmo padrão visual já usado pelo menu "Duplicar" em `TravelsScreen.kt`: `Box.fillMaxSize().background(Color.Black.copy(alpha=0.6f))`), cujo `clickable` com `onClick = {}` absorve qualquer toque na tela enquanto a operação está em andamento — impede ações conflitantes sem precisar desabilitar cada botão da lista individualmente. O botão "Excluir todos os backups" também fica desabilitado nesse período (`enabled = ... && state.deletingAllProgress == null`), como camada extra de proteção. Ao terminar, o overlay some, `load()` recarrega a lista e a mensagem de sucesso já existente é exibida.

**Arquivos alterados:** `ManageCloudBackupsViewModel.kt`, `ManageCloudBackupsScreen.kt`.

**Nenhuma alteração** em: regras de retenção/limite de backups, congelamento/bloqueio (Lock), exclusão individual, confirmação da exclusão em lote (diálogo já existente, intocado), restauração, origem do backup, ou qualquer outro mecanismo de backup.

### Ajuste 2 — Ícone "Visualizar voo"

`AppIcons.kt`: novo `InfoOutline = Icons.Outlined.Info` — `AppIcons.Info` (já existente, `Icons.Rounded.Info`, usado em `BackupOrigin?.icon()`) não foi reaproveitado por ser preenchido, não contornado, e já ter outro significado visual no app; `InfoOutline` é o único acréscimo. `FlightsScreen.kt`: o ícone do botão "Visualizar voo" no card de Voos trocou de `AppIcons.Visibility` para `AppIcons.InfoOutline` — mesmo `onClick`, mesmo destino (tela de visualização somente leitura), mesma cor/tamanho/posição no card. `AppIcons.Visibility`/`VisibilityOff` continuam exatamente como estavam nos outros dois usos (`ExpensesScreen.kt`, o mostrar/ocultar valores que motivou a troca, e `HistoryScreen.kt`, uma ação "Ver" não relacionada) — nenhum dos dois foi tocado.

**Arquivos alterados:** `AppIcons.kt`, `FlightsScreen.kt`.

**Nenhuma alteração** em: navegação, ViewModel de Voos, estado do voo, tela de visualização/edição, exclusão, busca, demais ícones do card, layout, cores, tamanhos ou espaçamentos.

**Testes:** nenhum teste automatizado, Robolectric ou manual executado nesta rodada, conforme pedido explícito.

**Nota de versionamento:** o prompt desta rodada referenciava `versionName` 2.4.7/`versionCode` 33 como "versão de referência mais recente" — desatualizado em relação ao estado real do projeto (3.3.42/146, confirmado em `app/build.gradle.kts` e no HANDOFF, seção 84). Seguindo a própria instrução do prompt ("se o código atual estiver diferente da referência, não faça uma alteração cega"), o incremento foi aplicado sobre o valor real: 146→147, 3.3.42→3.3.43.

---

*Documento atualizado em 2026-10-07 (v3.3.43, `versionCode` 147). Baseado no código real do repositório — não em suposições. Seções 1–53: conteúdo histórico até a v2.5.0, preservado; ver nota no topo do documento sobre a lacuna entre a v2.5.0 e a v2.9.5 não reconstruída nesta atualização.*
