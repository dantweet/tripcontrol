# KNOWN ISSUES — Trip Control

> Documento técnico de bugs abertos, limitações arquiteturais e dívida técnica.
> Versão **3.3.14** (`versionCode` **118**) — Setembro 2026; itens marcados "v3.3.64" atualizados em 2026-11-10. Baseado na inspeção direta do código-fonte atual.
> Problemas já corrigidos foram removidos deste documento; o histórico de correções vive em `CHANGELOG.md` e na seção 4 (Resolved Historical Issues) abaixo.
> **Seção 5 (Security Findings)** foi adicionada em 2026-08-31 a partir de uma auditoria de segurança completa, somente leitura, do código-fonte então presente no repositório — ver a seção para escopo, metodologia e a distinção entre vulnerabilidade confirmada / risco potencial / melhoria recomendada / limitação inerente ao Android. **Reverificado nesta auditoria (v3.3.14):** o achado SEC-002 mudou de estado desde 2026-08-31 — ver a nota dentro do próprio achado, abaixo. **Reverificado e parcialmente corrigido em 2026-10-18/19 (v3.3.56, `versionCode` 160):** uma nova auditoria completa (`SECURITY_AUDIT_2026-10-18.md`) reconfirmou cada achado abaixo e identificou um novo (arquivos de credencial OAuth em diretórios de worktree órfãos). As correções efetivamente implementadas nessa rodada estão registradas dentro de cada achado (SEC-002, SEC-004, SEC-006 resolvidos; SEC-003 parcialmente corrigido) e na nova seção 5.8.

---

## 1. Open Issues

Problemas identificados no código atual ainda não corrigidos.

---

### ISSUE-003 — Badge "Acesso" na Home não verifica saldo real

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Medium |
| **Módulo** | Home / `AccessChecker` |
| **Arquivo** | `domain/usecase/AccessChecker.kt:16-23` |
| **Status** | Encerrada — decisão de produto (v3.3.64, 2026-11-10) |

**Decisão (v3.3.64):** confirmado pelo usuário que o selo "Acesso" significa "um cartão seu cobre esta sala" (programa vinculado a um cartão ativo), independente de saldo — o mesmo critério já usado nos chips de filtro de programa em `LoungesViewModel`. O saldo real continua visível no detalhe da sala. O comportamento descrito abaixo é o esperado, não um bug; o texto original fica como registro.

**Descrição:**
O método `isCoberta()`, usado na HomeScreen para exibir o badge "Acesso" nas salas favoritas, verifica apenas se existe algum benefício vinculado ao programa aceito pela sala — **sem verificar saldo restante ou vencimento**:

```kotlin
fun isCoberta(sala, cards, beneficios): Boolean {
    val loungeProgIds = sala.programas.map { it.id }.toSet()
    val activeCardIds = cards.map { it.id }.toSet()
    return beneficios.any { it.cardId in activeCardIds && it.programId in loungeProgIds }
    // ↑ sem chamar SaldoCalculator.isDisponivel()
}
```

O detalhe da sala usa `getAccessOptions()` que **corretamente** filtra por saldo e vencimento. Há inconsistência entre as duas superfícies.

**Impacto:**
Usuário com 0 visitas restantes ou benefício vencido ainda vê o badge "Acesso" na HomeScreen. Cria expectativa falsa e pode gerar constrangimento na porta da sala VIP.

**Possível solução:**
Incluir `utilizacoes` e timestamp no cálculo de `HomeUiState`, e usar `SaldoCalculator.isDisponivel()` dentro de `isCoberta()` ou criar um novo método `isCobervaComSaldo()`.

---

### ISSUE-005 — Revogação de `SCHEDULE_EXACT_ALARM` não detectada pelo app

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Medium |
| **Módulo** | Notificações / `FlightNotificationManager` |
| **Arquivo** | `notifications/FlightNotificationManager.kt:118` |
| **Status** | Open |

**Descrição:**
O app verifica `canScheduleExactAlarms()` apenas no momento de agendar cada alerta:

```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
    alarmManager.setExactAndAllowWhileIdle(...)
} else {
    alarmManager.setAndAllowWhileIdle(...)  // fallback silencioso
}
```

Se o usuário revogar a permissão `SCHEDULE_EXACT_ALARM` manualmente nas configurações do sistema após já ter cadastrado voos, todos os alarmes existentes permanecem agendados com `setExactAndAllowWhileIdle` mas a execução passa a ser inexata. O app não detecta a mudança e não avisa o usuário.

**Impacto:**
Alertas de check-in e embarque podem disparar minutos ou horas após o horário calculado, sem aviso. Para uma janela de check-in de 48h o atraso é irrelevante; para um alerta de embarque encerrando (30min), pode ser crítico.

**Possível solução:**
Ouvir o broadcast `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` (API 31+) e exibir um banner ou notificação informando o usuário que os alertas perderam precisão.

**Mitigação parcial (v2.3.7):** `AlarmReconciler` (ver seção 44 do `HANDOFF.md`) reagenda todos os alarmes a cada abertura do app, reavaliando `canScheduleExactAlarms()` a cada chamada — se a permissão foi revogada, o próximo alarme recriado já cai automaticamente para `setAndAllowWhileIdle` em vez de ficar referenciando uma permissão inexistente. Isso reduz o risco de imprecisão acumulada, mas **não avisa o usuário** — o gap original desta issue (falta de aviso) continua aberto.

**Correção relacionada (v3.3.64):** a condição de alarme exato era `SDK >= S && canScheduleExactAlarms()`, o que deixava Android 8 a 11 (onde alarme exato não exige permissão) sempre em alarme inexato. Passou a ser `SDK < S || canScheduleExactAlarms()`. O gap desta issue (avisar o usuário quando a permissão é revogada no Android 12+) continua aberto.

**Mitigação adicional (v2.3.8):** a mesma reavaliação de `canScheduleExactAlarms()` agora também roda a cada 12h via `AlarmReconciliationWorker` (WorkManager, ver seção 45 do `HANDOFF.md`), reduzindo ainda mais a janela entre a revogação da permissão e a correção automática do próximo alarme — mesmo que o usuário não abra o app. O aviso proativo ao usuário continua fora de escopo.

---

### ISSUE-007 — `BeneficioEntity.programId` FK sem `ON DELETE CASCADE`

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Low |
| **Módulo** | Banco de dados / `BeneficioEntity` |
| **Arquivo** | `data/local/entity/BeneficioEntity.kt:15-27` |
| **Status** | Open |

**Descrição:**
A FK de `cardId` tem `onDelete = ForeignKey.CASCADE` (correto — deletar cartão remove benefícios). A FK de `programId` não declara `onDelete`, resultando em `NO ACTION` (padrão SQLite):

```kotlin
ForeignKey(
    entity = CardEntity::class,
    parentColumns = ["id"],
    childColumns = ["cardId"],
    onDelete = ForeignKey.CASCADE  // ✅ cascade correto
),
ForeignKey(
    entity = ProgramEntity::class,
    parentColumns = ["id"],
    childColumns = ["programId"]
    // ❌ sem onDelete — NO ACTION por padrão
)
```

A UI bloqueia a exclusão de programas com benefícios vinculados, mas essa proteção é apenas no nível da aplicação. Se houver um bug no fluxo de exclusão ou uma manipulação direta do banco, o programa seria deletado deixando `beneficios` com `programId` apontando para programa inexistente (registro órfão).

**Impacto:**
Risco baixo em condições normais. Em caso de bug ou corrupção, benefícios órfãos poderiam gerar comportamento indefinido nos cálculos de `AccessChecker` e `SaldoCalculator`.

**Possível solução:**
Adicionar `onDelete = ForeignKey.CASCADE` ou `onDelete = ForeignKey.RESTRICT` na FK de `programId`. O mais seguro seria `RESTRICT`, que adiciona uma segunda camada de proteção no banco além do guard da UI. Requer migration de banco (versão 9).

---

### ISSUE-010 — In-App Update não testável fora da Play Store

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Info (limitação de plataforma, não bug) |
| **Módulo** | Distribuição / Google Play In-App Update |
| **Arquivo** | `data/update/InAppUpdateChecker.kt`, `ui/update/InAppUpdatePrompt.kt` |
| **Status** | Open — aceito como limitação |

**Descrição:**
O fluxo Flexible Update do Play Core consulta a versão publicada no Play Console para decidir se há atualização disponível. Um APK instalado via sideload (adb, transferência direta) nunca aciona o diálogo "Nova versão disponível", mesmo que uma versão mais nova exista na Play Store — a API simplesmente não tem contexto de instalação via Play para comparar.

**Impacto:**
Validação completa do fluxo (diálogo, download, instalação) só é possível publicando a versão no Play Console e testando em um dispositivo com uma versão anterior instalada **pela própria Play Store**.

**Não há solução — é o comportamento esperado da API.** Registrado aqui apenas para não ser confundido com bug durante testes locais.

---

### ISSUE-009 — Closed Testing obrigatório bloqueia produção pública

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Blocker (requisito de processo da Play Store, não bug de código) |
| **Módulo** | Distribuição / Google Play Console |
| **Arquivo** | N/A — requisito de plataforma |
| **Status** | Open |

**Descrição:**
Contas de developer pessoais novas no Google Play Console exigem um período de **Closed Testing** com no mínimo **12 testers** ativos durante **14 dias consecutivos** antes de permitir publicação em produção pública. O app já está publicado com sucesso em **Internal Testing** (`https://play.google.com/store/apps/details?id=com.dantweet.loungeflightcontrol`), mas esse estágio não conta para o requisito de Closed Testing.

**Impacto:**
A faixa de produção pública (visível para todos os usuários da Play Store) permanece bloqueada até o ciclo de Closed Testing ser concluído.

**Possível solução:**
Recrutar 12+ testers (via e-mail ou link de opt-in), configurar a track de Closed Testing no Play Console, aguardar os 14 dias com testers ativos, então promover a versão para produção.

---

### ISSUE-012 — `arrivalTimeLocal` nulo da API pode aparecer como texto "null" na UI

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Low |
| **Módulo** | Busca de voos / `CloudRunFlightProvider` |
| **Arquivo** | `data/flight/CloudRunFlightProvider.kt:50` |
| **Status** | Resolvida (v3.3.64) |

**Como foi corrigido (v3.3.64):** o parsing foi extraído para `parseFlightLookupResult()` e todo campo de texto passa por uma checagem `isNull` antes de `optString` — um valor JSON `null` vira vazio/`null` em Kotlin, nunca o texto "null". Coberto por `FlightLookupParsingRobolectricTest`.

**Descrição:**
O campo é lido com `obj.optString("arrivalTimeLocal", "").ifBlank { null }`. Quando o backend retorna a chave presente com valor JSON `null` (voo sem horário de chegada disponível na AeroDataBox), `org.json.JSONObject.optString` não devolve o valor padrão `""` — devolve a string literal `"null"` (comportamento documentado do `org.json`, já tratado corretamente para `departureUtcOffsetMinutes` via `obj.has(key) && !obj.isNull(key)`, mas não replicado aqui). `"null".isBlank()` é `false`, então o valor não vira `null` em Kotlin e pode ser exibido/salvo como o texto "null".

**Impacto:**
Em buscas de voo onde a AeroDataBox não retorna horário de chegada, o campo pode mostrar a string "null" em vez de ficar vazio. Não causa crash.

**Possível solução:**
Trocar para o mesmo padrão já usado em `departureUtcOffsetMinutes` (`obj.has(key) && !obj.isNull(key)`) antes de chamar `getString`, ou checar `!obj.isNull("arrivalTimeLocal")` antes do `optString`.

**Observação relacionada:** a API do backend (`lounge-flight-control-api`, fora deste repositório) também passou a retornar `arrivalUtcOffsetMinutes`, mas `FlightLookupResult`/`CloudRunFlightProvider.kt` neste app ainda não leem esse campo — não é um bug (o valor extra é apenas ignorado, sem efeito colateral), mas é uma implementação incompleta caso o app venha a precisar do offset de chegada no futuro.

---

### ISSUE-013 — "Forçar Parada" cancela alarmes e bloqueia toda recuperação até o app ser reaberto

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Info (limitação de plataforma, não bug) |
| **Módulo** | Notificações |
| **Arquivo** | N/A — comportamento do Android, fora do controle do app |
| **Status** | Open — aceito como limitação |

**Descrição:**
Quando o usuário força a parada do app em Configurações do Android → Apps → Trip Control → "Forçar Parada", o sistema operacional (a) cancela todos os alarmes `AlarmManager` pendentes daquele app e (b) coloca o app em estado "parado", bloqueando a entrega de qualquer broadcast futuro a ele — incluindo `BOOT_COMPLETED` e a execução de jobs do `WorkManager` — até o usuário abrir o app manualmente pelo menos uma vez.

**Impacto:**
Nenhuma das três camadas de reconciliação do app (abertura do app, `BootReceiver`, `AlarmReconciliationWorker` — ver seções 44 e 45 do `HANDOFF.md`) consegue rodar enquanto o app estiver nesse estado. Todos os alarmes futuros ficam sem notificação até o usuário reabrir o app.

**Não há solução — é o comportamento documentado e intencional da plataforma Android.** Não existe API pública para um app detectar ou contornar esse estado. Assim que o usuário reabre o app, a reconciliação roda novamente e recria todos os alarmes perdidos no intervalo. Registrado aqui apenas para não ser confundido com um bug do app.

---

## 2. Technical Limitations

Limitações arquiteturais deliberadas ou estruturais do projeto atual.

---

### LIM-001 — Android exclusivo, sem versão web ou iOS

O app foi desenvolvido exclusivamente para Android (API 26+). Não existe versão web, PWA, iOS ou desktop. Todo o código usa APIs Android-específicas: Room, DataStore, AlarmManager, BroadcastReceiver, ActivityResultContracts.

**Impacto:** Usuários que migram para iPhone perdem acesso ao app e a todos os dados. A única continuidade possível é exportar o backup JSON antes da migração.

---

### LIM-002 — Sync entre dispositivos limitado a backup/restore (atualizado v2.2.3)

Desde a v1.2, o app tem backup na nuvem (Google Drive App Data Folder) com upload automático. Porém não há sincronização bidirecional: dois dispositivos com a mesma conta não se atualizam mutuamente — o modelo é "último backup vence", e a restauração no segundo dispositivo é manual ("Restaurar da Nuvem").

**Impacto:**
- Dados em dois dispositivos podem divergir; a reconciliação sobrescreve um lado
- Perda do dispositivo deixou de significar perda total de dados (backup automático na nuvem cobre, se o usuário estiver logado)

**Backup automático — agendamento diário único (v2.2.3):** qualquer alteração marca a sincronização como pendente, mas o upload em si só ocorre uma vez por dia, às 13:09 ou depois (ou por ação manual, "Backup na Nuvem", sempre disponível). Os gatilhos anteriores por debounce de 5 minutos e por segundo-plano foram removidos nessa versão para simplificar o comportamento a um único horário previsível. Alterações feitas fora do horário agendado ficam pendentes até a próxima execução — nunca mais de um upload por dia, por design.

**Resolvido (v2.3.11):** até a v2.3.10, esse agendamento rodava só com o processo do app vivo (sem `WorkManager`) — se o app ficasse fechado por vários dias, o backup automático não ocorria até a reabertura. Desde a v2.3.11, `CloudBackupWorker` (WorkManager, mesmo padrão de `AlarmReconciliationWorker`) roda a mesma checagem a cada 6h, independente do app estar aberto — o backup automático agora sobrevive ao app fechado por dias, reboot e atualização, mantendo exatamente a mesma regra de no máximo um upload por dia. Ver seção 48 do `HANDOFF.md`.

---

### LIM-003 — Sem notificação proativa de saldo baixo

O app agenda alertas de voo, mas não tem nenhum mecanismo para notificar o usuário quando um benefício de sala VIP está próximo de esgotar (ex: "Você tem apenas 1 visita restante no Priority Pass").

**Impacto:** O usuário só descobre o saldo ao abrir o app e navegar até a tela do cartão. No aeroporto, pode ser surpreendido com saldo zero sem aviso prévio.

---

### LIM-004 — Sem vínculo entre voo e sala VIP

O app gerencia voos e salas VIP em módulos independentes. Não há cruzamento automático do tipo "você tem voo saindo do BSB → há o VIP CLUB em BSB e você tem cobertura".

**Impacto:** O usuário precisa manualmente identificar qual sala usar em qual aeroporto em cada viagem. O app não guia esse fluxo.

---

### LIM-006 — Dados de benefício sem data de início

`BeneficioEntity` possui `dataVencimento` (data de fim) mas **não possui `dataInicio`** (data de início do período de vigência). O `SaldoCalculator.consumoFor()` conta todas as utilizações históricas de um benefício sem filtro de período:

```kotlin
fun consumoFor(beneficioId: String, utilizacoes: List<UtilizacaoEntity>): Int =
    utilizacoes.filter { it.beneficioId == beneficioId }.sumOf { it.consumoTotal }
```

**Impacto:** Em cenários onde o mesmo benefício é reaproveitado (sem recriar o registro) após renovação anual, visitas do ano anterior continuariam reduzindo o saldo do ano atual. Na prática, como cada benefício tem UUID único, o risco é baixo — mas o modelo de dados não garante isso estruturalmente.

---

### LIM-007 — Sem suporte a múltiplos usuários/perfis de conta (atualizado — v3.1.0)

O app continua sendo mono-usuário **no sentido de conta/login/perfil separado**: um único `nomeUsuario` nas preferências, um único banco local, sem separação de perfis com cotas de benefício próprias. Dependentes que compartilham benefícios de cartão (Salas VIP) ainda não podem ter controle de cota separado — essa parte da limitação **continua válida**.

**O que mudou (v3.1.0):** o módulo **Viajantes** (`TripParticipantEntity`, ver `HANDOFF.md`) passou a permitir cadastrar outras pessoas **dentro de uma viagem específica** (o proprietário do app + quantos viajantes forem necessários), e o módulo **Despesas** usa esses viajantes para dividir gastos e gerar acertos entre eles. Isso **não é** um sistema de múltiplos perfis/contas — os "viajantes" não têm login, não têm cartões/benefícios próprios, e (**desde a v3.3.65**) são pessoas de um **Cadastro Global de Pessoas** reutilizável entre viagens (antes eram registros isolados por viagem). Resolve o caso de uso "dividir a conta do hotel entre quem viajou junto", não o caso de uso original desta limitação ("titular e dependente controlando cotas de cartão separadamente").

**Impacto:** Famílias ou duplas que compartilham o mesmo cartão (titular + dependente) ainda precisam usar um único app para ambos, misturando cotas e histórico de Salas VIP. Já é possível, porém, dividir e acertar despesas de viagem entre os participantes de uma viagem, sem precisar de um app externo para isso.

---

### LIM-013 — Viajante legado sem pessoa global (v3.3.65)

Na migração para o Cadastro Global de Pessoas, se uma mesma viagem já tinha **duas linhas com o mesmo nome** (ou uma linha com nome em branco, ou um viajante comum com o mesmo nome do proprietário), só uma delas ganha vínculo com a pessoa global — as demais ficam com `TripParticipantEntity.personId = null`. Elas **continuam existindo com o mesmo id**, de propósito, para não alterar nenhuma referência de Despesas.

**Impacto:** essas linhas ainda aparecem na viagem (contagem e nomes) e como opção nas despesas dela, mas são ignoradas nas estatísticas de companheiros. Ao editar a viagem elas aparecem na lista de viajantes e podem ser removidas; despesas antigas continuam exibindo o nome gravado. Não há tela para mesclá-las — o caso é raro (exige nome repetido na mesma viagem).

---

### LIM-015 — Restaurar Viagens sem Voos descarta os vínculos viagem↔voo (v3.3.67)

Os vínculos viagem↔voo (`travel_flight`) pertencem à categoria Viagens, mas só podem ser reinseridos para voos que existem. Restaurar Viagens sem Voos, numa instalação sem esses voos, descarta os vínculos (aviso apenas no log). Não é uma dependência obrigatória no diálogo, porque numa instalação que já tem os voos o resultado é correto.

---

### LIM-016 — Fontes de teste precisam de ajuste mecânico após a v3.3.67 (RESOLVIDO)

Resolvido em 2026-11-14, só em arquivos de teste (sem mudança de produção): os testes que constroem `BackupManager` passaram a informar `cloudBackupPreferences`; `BackupDataCompatibilityTest` passou a tratar os campos de módulos novos como anuláveis (ausente = `null`); o teste de guia em `TravelGuideBackupRobolectricTest` passou a afirmar o contrato atual (backup sem o campo não apaga o guia local); e `ExpensesEmptyStateRobolectricTest` ganhou espera por polling com o looper principal liberado, o que eliminou a instabilidade intermitente. `testDebugUnitTest`: 53 classes, 313 testes, 0 falhas.

---

### LIM-014 — Renomear uma pessoa não altera despesas já registradas (v3.3.65)

Renomear uma pessoa do cadastro atualiza o nome exibido em todas as viagens, mas despesas e parcelas já gravadas guardam um snapshot do nome (por decisão original do módulo de Despesas, para preservar histórico) e continuam mostrando o nome antigo. Mesmo comportamento já existente na renomeação do proprietário.

---

### LIM-008 — Sem validação obrigatória de IATA nos campos de origem/destino

Os campos `originIata`/`destinationIata` do formulário de voo têm autocomplete (`IataSearchField`, busca contra os 6.086 aeroportos de `airports_tripcontrol.json`), mas a seleção de uma sugestão não é obrigatória — o campo continua aceitando qualquer string de até 4 caracteres maiúsculos digitada manualmente, sem validar que corresponde a um IATA real da base.

**Impacto:** Usuário pode salvar `"XXXX"` como origem ignorando as sugestões. O alerta será gerado normalmente; a Home tentará resolver a cidade (mapa estático `IATA_CITY_MAP` em `HomeScreen.kt`, ~170 códigos) e, não encontrando, exibirá apenas o código digitado. Não causa crash, mas perde qualidade de dados.

---

### LIM-010 — Perfil do Viajante: estatísticas de texto livre sem normalização perfeita

O cálculo de estatísticas do Perfil do Viajante (`domain/util/TravelerProfileCalculator.kt`) agrupa valores de texto livre — cidade, estado/país, locadora de veículo, nome de hospedagem — usando `normalizeForSearch()` (case/acento-insensível, o mesmo utilitário já usado pelo autocomplete). Isso resolve variações como "São Paulo" vs. "sao paulo", mas **não resolve sinônimos, abreviações ou erros de digitação** (ex.: "Rio de Janeiro" vs. "Rio" vs. "RJ" contam como locais diferentes).

**Impacto:** Estatísticas como "cidade mais visitada" ou "locadora mais utilizada" podem subestimar a contagem real se o usuário digitou o mesmo lugar/empresa de formas diferentes em cadastros distintos. Cada estatística desse tipo já exige no mínimo 2 ocorrências idênticas (após normalização) e nunca é exibida em caso de empate — o risco é de uma estatística deixar de aparecer por falta de dados "iguais o suficiente", nunca de exibir um valor incorreto.

**Possível solução:** Fora de escopo por ora — exigiria uma lista fechada de cidades/países (como já existe para aeroportos em `AirportUtils.kt`, mas sem cobertura de país) ou um dicionário de sinônimos, ambos além do que os dados atuais suportam sem input adicional do usuário.

---

### LIM-011 — Histórico de autocomplete fora do backup

`AutocompleteEntryEntity` (histórico de sugestões digitadas em campos de texto livre — cidade, hospedagem, locadora, empresa de transporte etc., ver `data/local/entity/AutocompleteEntryEntity.kt`) não está entre os campos de `BackupData` (`data/backup/BackupModels.kt`) — nenhuma seção de backup local ou em nuvem inclui essa tabela.

**Impacto:** uma restauração de backup (local ou nuvem) nunca traz de volta o histórico de sugestões já digitadas — o usuário perde apenas a conveniência do autocomplete acumulado, nunca dado funcional (viagens, despesas, cartões etc. continuam intactos). As sugestões voltam a se acumular normalmente a partir do próximo texto digitado.

---

### LIM-012 — Bandeiras do card de Viagens ausentes em cidades sem código de país estruturado (v3.3.39)

As bandeiras exibidas no bloco lateral do card de Viagens (`domain/util/CountryFlag.kt`) dependem do código ISO de país estruturado (`TravelEntity.destinationCountryCode`/`TravelDestinationEntity.countryCode`), preenchido apenas quando a cidade foi selecionada pelo seletor de cidade estruturado (ou corrigida pela migração retroativa — ver `DatabaseSeeder.migrateLegacyTravelLocationsIfNeeded`). Uma viagem cadastrada antes desse seletor existir, cujo destino nunca foi re-selecionado, pode não ter esse código.

**Impacto:** nesse caso, a cidade simplesmente não contribui com nenhuma bandeira (nunca uma bandeira adivinhada) — o card pode mostrar menos de 3 bandeiras, ou nenhuma, mesmo que a viagem tenha múltiplos destinos. Nenhum outro dado do card (nome, cidade exibida, datas, duração) é afetado.

**Possível solução:** fora de escopo por ora — mesma dependência já descrita para outras features estruturadas (ex.: filtro "Próxima viagem"/"Próximo voo" em Salas VIP), resolvida apenas quando o usuário reabre e salva a viagem através do seletor de cidade.

### LIM-017 — Histórico de cartões excluídos antes da v3.3.70 não é recuperável

Até a v3.3.69, excluir um cartão apagava em cascata o histórico de utilizações dele. A partir da v3.3.70 (banco 42) o histórico é preservado, mas as utilizações de cartões excluídos em versões anteriores já não existem no banco e a migração não tem como recriá-las (só voltam restaurando um backup anterior à exclusão). Remover um único programa na edição do cartão continua, por decisão de escopo, apagando o histórico daquele programa (com aviso).

### LIM-018 — Teclado, rolagem e retorno em "Selecionar pessoas" sem validação em dispositivo (v3.3.70)

As correções da v3.3.70 no painel "Selecionar pessoas" (campo de nome acima do teclado, rolagem contínua da lista e retorno de "Gerenciar pessoas") foram feitas por análise do código — a gravação de tela que motivou o pedido não estava acessível e o Robolectric não reproduz teclado, gestos nem transições. Validar com a seção 55 do `TEST_CHECKLIST.md`; se o retorno de "Gerenciar pessoas" ainda exigir dois toques em Voltar, investigar o tratamento de Voltar da própria tela Pessoas.

### LIM-019 — Editar uma despesa muda sua data de registro (`createdAt`) (identificado na v3.3.72) — ✅ RESOLVIDO na v3.3.73

`ExpenseFormViewModel.save()` monta um `ExpenseEntity` novo sem repassar o `createdAt` original, então toda edição grava a hora da edição como `createdAt`. Efeitos: a ordem de despesas com a mesma data na lista muda após uma edição, e o grupo recorrente da v3.3.72 (que olha as 3 despesas registradas mais recentemente) passa a contar a despesa editada como a mais recente. Não corrigido nesta rodada por estar fora do escopo pedido; a correção seria preservar o `createdAt` da despesa carregada na edição.

**Resolução (v3.3.73):** o `save()` agora repassa o `createdAt` já gravado para o mesmo id. Despesas editadas antes da v3.3.73 continuam com a data da última edição, porque a original não foi guardada.

### LIM-020 — Exportação para o Split2U: "Peso" bloqueado e entrega direta não testada (v3.3.74)

- A moeda "Peso" do app é genérica (não diz se é argentino, chileno, mexicano etc.), então não tem código ISO 4217 e viagens com despesas em Peso não podem ser exportadas. Resolver exigiria escolher o país do Peso na despesa.
- O Split2U ainda não recebe o Intent `ACTION_SEND` com `application/json`. Até isso existir, o botão sempre cai no diálogo Salvar arquivo / Compartilhar. A abertura direta não foi testada em aparelho.
- Viagens com despesas em mais de uma moeda também são bloqueadas (o formato v1 aceita uma moeda por viagem).

### LIM-021 — Portão de embarque depende da API e de alarmes próximos (v3.3.75) — ⏸️ INATIVADO na v3.3.76

> A AeroDataBox não informa o portão de voos que saem do Brasil (G3 1744/BSB, AA 930/GRU e LA 3305 vieram vazios; UA 1/SFO e UA 2/SIN vieram com portão). A funcionalidade foi desligada (`GateFeature.ENABLED = false`) até haver outra fonte de dados no servidor. Os pontos abaixo valem quando ela for religada.


- A AeroDataBox só informa o portão quando o aeroporto/companhia publica, em geral perto do embarque, e a cobertura varia por aeroporto (parcial em aeroportos brasileiros). Sem dado, o alerta sai sem número.
- A consulta tem até 9 segundos para terminar antes de o Android encerrar o alarme; se a API demorar mais, ela continua em segundo plano e só altera o alerta se terminar antes do horário dele.
- Consulta e alerta ficam a 1 minuto de distância. Com o aparelho em Doze profundo (parado e com tela apagada por muito tempo), o Android limita alarmes próximos e o alerta pode atrasar alguns minutos. Na prática, perto do embarque o aparelho costuma estar em uso.
- A reconciliação de alarmes (abertura do app / a cada 12h) regrava o "Embarque encerrando" sem número; se ela rodar entre a consulta e o alerta (janela de 1 minuto), a menção a um portão novo se perde (o cadastro continua atualizado).
- Cada voo faz 2 consultas a mais à API (limite do backend: 10 por minuto).

---

## 3. Technical Debt

Componentes que funcionam corretamente hoje mas representam riscos de manutenção ou dificuldade de evolução futura.

---

### DEBT-002 — Estado do backup gerenciado na UI (`SettingsScreen`)

| Campo | Detalhe |
|-------|---------|
| **Componente** | `ui/screens/settings/SettingsScreen.kt` |
| **Problema** | O fluxo de 3 etapas do backup (dialog de seções → file picker → dialog de confirmação) é controlado por 6+ variáveis `remember` locais na Composable, em vez de no `SettingsViewModel`. Isso viola o padrão MVVM adotado no restante do app. |
| **Risco futuro** | Estado local em Composable é perdido em rotação de tela ou recreação da Activity. Um backup em andamento pode ser perdido silenciosamente. Dificulta testes unitários do fluxo. |
| **Prioridade** | Média |

---

### DEBT-003 — `iataCity()` hardcoded em `FlightCards.kt`

| Campo | Detalhe |
|-------|---------|
| **Componente** | `ui/components/FlightCards.kt` (`IATA_CITY_MAP`/`iataCity()`) |
| **Problema** | Mapa estático de ~130 IATAs → cidade embutido diretamente no arquivo de UI que desenha o card "Próximo Voo". Mistura responsabilidade de dados (mapeamento IATA) com responsabilidade de apresentação. |
| **Risco futuro** | Expansão da lista exige editar um arquivo de UI. Impossível de testar isoladamente. Duplicação potencial se outro lugar precisar do mesmo mapeamento. |
| **Prioridade** | Baixa |

---

### DEBT-004 — Entidades `@Serializable` acopladas ao formato de backup

| Campo | Detalhe |
|-------|---------|
| **Componente** | Todas as entities em `data/local/entity/` |
| **Problema** | As entities de Room são diretamente serializadas para JSON no backup. Qualquer renomeação de campo na entity (ex: `flightNumber` → `number`) quebra a desserialização de backups antigos, pois `kotlinx.serialization` usa o nome do campo como chave JSON. |
| **Risco futuro** | Evolução do schema de dados (novo campo, rename) exige estratégia de migração tanto no Room (SQL migration) quanto no JSON (serialização retrocompatível com `@SerialName`). Sem isso, backups de versões anteriores se tornam inválidos. |
| **Prioridade** | Média |

---

### DEBT-005 — Cobertura de testes automatizados parcial (atualizado — auditoria de 2026-08-31)

| Campo | Detalhe |
|-------|---------|
| **Componente** | `app/src/test/` |
| **Status** | Parcialmente resolvido — não mais "zero cobertura" |
| **Situação atual** | O projeto passou a acumular testes JUnit/Robolectric a partir do módulo de Despesas (v3.1.0): 194 testes automatizados confirmados rodando em `testDebugUnitTest` na auditoria de 2026-08-31, cobrindo `ExpenseSplitCalculator`, `SettlementCalculator`, `MoneyInput`, o fluxo completo de despesas/acertos contra Room em memória (`ExpensesFlowRobolectricTest`), compatibilidade de backup (`BackupDataCompatibilityTest`, `BackupManagerRestoreRobolectricTest`) e vários ViewModels/DAOs (Cards, Sala VIP, Lounges, Home, Flights, Travels, DatabaseSeeder). |
| **O que ainda falta** | `SaldoCalculator` e `AccessChecker` (a lógica de negócio mais antiga e crítica do app — cobertura de sala VIP) continuam **sem teste automatizado dedicado**, apesar de serem citados como prioridade alta há várias versões. O módulo de Viajantes (`TripParticipant*`) também não tem teste próprio. |
| **Risco remanescente** | Regressão silenciosa especificamente na lógica de saldo/cobertura de Salas VIP — a parte mais antiga do app e a que seguiu sem teste enquanto o resto ganhou cobertura. |
| **Atualização (v3.3.64)** | A suíte tinha parado de completar: `HomeLastDayMessageRobolectricTest` travava indefinidamente e outros 4 arquivos de teste estavam defasados em relação a regras já em produção (ou dependiam de data fixa / corrida entre threads). Corrigidos nesta versão, sem apontar defeito no app; a suíte voltou a rodar até o fim. **Pendente:** `ExpensesEmptyStateRobolectricTest` (os dois testes de "ocultar valores") falha de forma intermitente — em 3 execuções completas da suíte nesta rodada, passou em 2. O sintoma é sempre uma gravação da preferência `expenseValuesHidden` feita logo após outra não se concretizar; a suspeita (não comprovada) é falha de renomeação de arquivo do DataStore no Windows dentro do Robolectric, não um defeito do app. Os testes ganharam esperas com tempo limite e rótulo, então falham com mensagem em vez de travar a suíte. |
| **Prioridade** | Média (rebaixada de Alta — o risco geral do projeto caiu bastante com os 194 testes já existentes; o que resta é um risco localizado) |

---

### DEBT-006 — `BackupManager` com responsabilidades excessivas

| Campo | Detalhe |
|-------|---------|
| **Componente** | `data/backup/BackupManager.kt` |
| **Problema** | Classe única gerencia: leitura de 13 DAOs/repositórios, leitura de 2 DataStores, serialização JSON, desserialização JSON, lógica de compatibilidade de versões (`CURRENT_VERSION = 6`), lógica das 8 seções de backup (`BackupSection`), além de proteções específicas de integridade referencial (snapshots de `utilizacoes`/`travel_flight` antes de clears indiretos, simetria de benefícios). São muitas responsabilidades distintas concentradas em um único arquivo. |
| **Risco futuro** | Adição de nova seção de backup exige editar a mesma classe em vários pontos (export + import + clear + insert + active check + section enum + eventuais proteções de FK). Alta probabilidade de esquecer um dos pontos — como já ocorreu historicamente (ver `RES-002`/`RES-005`). |
| **Prioridade** | Baixa |

---

### DEBT-007 — Horas de check-in sem validação mínima

| Campo | Detalhe |
|-------|---------|
| **Componente** | `AirlineEntity` / tela de cadastro de companhias |
| **Problema** | `checkinNacionalHours` e `checkinInternacionalHours` são armazenados como `Int` sem nenhum constraint de mínimo ou máximo. Inserir `0` ou um valor negativo resultaria em alertas de check-in agendados no passado (ou no futuro distante), que seriam silenciosamente descartados pelo `FlightNotificationManager`. |
| **Risco futuro** | Uma companhia customizada com `checkinNacionalHours = 0` nunca geraria a notificação de abertura de check-in, sem nenhum aviso ao usuário. |
| **Prioridade** | Baixa |
| **Status** | Resolvido (v3.3.64) — o formulário de companhia trata `0`/vazio como o padrão de 48h; valores negativos já eram impossíveis (campo só aceita dígitos). Salvar a companhia também reagenda os alertas dos voos existentes. |

---

## 4. Resolved Historical Issues

Bugs relevantes identificados e corrigidos durante o desenvolvimento.

---

### RES-001 — `BootReceiver` não reagendava após atualização do APK

**Causa raiz:** O `BootReceiver` escutava apenas `ACTION_BOOT_COMPLETED`. Quando o APK era atualizado via reinstalação, `BOOT_COMPLETED` não era disparado — apenas `MY_PACKAGE_REPLACED`. Os alarmes agendados antes da atualização eram cancelados pelo sistema Android e nunca reagendados.

**Como foi corrigido:** Adicionado `MY_PACKAGE_REPLACED` ao `intent-filter` do `BootReceiver` no `AndroidManifest.xml` e ao guard interno do receiver:
```kotlin
if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
    intent.action != "android.intent.action.MY_PACKAGE_REPLACED") return
```

---

### RES-002 — Backup de companhias aéreas apagava dados sem restaurar (P0)

**Causa raiz:** `importFromJson` sempre executava `airlineDao.clear()` quando a seção AIRLINES estava ativa, mas o `insertAll` era condicional (`if (data.airlines.isNotEmpty())`). Backups v1-v2 não continham dados de airlines (`emptyList()`), portanto o clear executava mas o insert não — deixando o banco sem nenhuma companhia cadastrada.

**Como foi corrigido:** Lógica invertida: se `data.airlines.isEmpty()` após o clear, o app insere as 7 companhias padrão do `SeedData` em vez de deixar a tabela vazia:
```kotlin
if (data.airlines.isEmpty()) {
    airlineDao.insertAll(SeedData.airlines)
} else {
    airlineDao.insertAll(data.airlines)
}
```

---

### RES-003 — `accentColor` e `themeDark` ausentes do backup

**Causa raiz:** `BackupData` nas versões v1-v3 não incluía os campos `accentColor` e `themeDark`. O backup exportava os dados do banco mas ignorava as preferências visuais armazenadas no DataStore `"settings"`.

**Como foi corrigido:** Campos `accentColor: String = ""` e `themeDark: Boolean? = null` adicionados ao `BackupData v4`. Import com guard seguro:
```kotlin
if (data.accentColor.isNotBlank()) userPreferences.setAccentColor(data.accentColor)
data.themeDark?.let { userPreferences.setThemeDark(it) }
```

---

### RES-004 — `nomeUsuario` ausente do backup

**Causa raiz:** Assim como `accentColor`, o nome do usuário não era incluído nas versões anteriores do `BackupData`. Após restauração de backup, o campo de nome ficava vazio e o avatar da HomeScreen exibia "?".

**Como foi corrigido:** Campo `nomeUsuario: String = ""` adicionado ao `BackupData v4` e exportado via `userPreferences.nomeUsuario.first()` quando a seção SETTINGS está ativa.

---

### RES-005 — `flightDao.insertAll` condicional causava perda de voos

**Causa raiz:** `importFromJson` executava `flightDao.clear()` sempre que a seção FLIGHTS estava ativa, mas o insert subsequente era condicional (`if (data.flights.isNotEmpty())`). Um backup legítimo com lista de voos vazia (ex: usuário sem voos) apagaria os voos existentes sem inserir nada.

**Como foi corrigido:** Remoção da condição — `flightDao.insertAll(data.flights)` é sempre executado após o clear, independentemente do tamanho da lista. Lista vazia = seção de voos zerada intencionalmente.

---

### RES-006 — `checkinUrl` nula para usuários de versões anteriores

**Causa raiz:** A coluna `checkinUrl` foi adicionada na migration 4→5 com `ADD COLUMN` sem valor padrão, resultando em `NULL` para todas as linhas existentes. Usuários que tinham as companhias cadastradas desde a v1 ficaram com URLs nulas mesmo após a atualização.

**Como foi corrigido:** Migration 5→6 populou as URLs para todas as 7 companhias padrão usando `UPDATE ... WHERE checkinUrl IS NULL`. Migration 6→7 adicionou uma segunda correção belt-and-suspenders para URLs vazias (`checkinUrl = ''`), cobrindo casos extremos.

---

### RES-007 — `sortOrder` travado em 999 para usuários pré-v3

**Causa raiz:** A coluna `sortOrder` foi adicionada na migration 3→4 com `DEFAULT 999`. Usuários com companhias já cadastradas herdaram o valor 999, fazendo com que a lista de companhias aparecesse em ordem aleatória em vez da ordem intencional (Azul=1, Gol=2, LATAM=3, etc.).

**Como foi corrigido:** Migration 5→6 atualizou o `sortOrder` das 7 companhias padrão para os valores corretos usando `UPDATE ... WHERE sortOrder = 999`.

---

### RES-008 — Deep link com app em foreground não navegava para Voos

**Causa raiz:** `navDeepLink { uriPattern = "salasvip://flights" }` no `NavHost` funciona apenas quando o app está frio (cold start). Quando o app já está aberto, a Activity recebe o Intent via `onNewIntent()` — que o `NavHost` por si só não processa.

**Como foi corrigido:** Adicionado `DisposableEffect` no `AppNavGraph` que registra um `Consumer<Intent>` via `activity.addOnNewIntentListener`:
```kotlin
DisposableEffect(navController) {
    val listener = Consumer<Intent> { navController.handleDeepLink(it) }
    activity?.addOnNewIntentListener(listener)
    onDispose { activity?.removeOnNewIntentListener(listener) }
}
```

---

### RES-010 — Nomes dos aeroportos ausentes na primeira abertura da edição de voo

**Causa raiz:** Em `FlightFormScreen.kt`, `originInput`/`destInput` (o texto local dos campos de origem/destino) eram inicializados com `remember { mutableStateOf(form.originIata) }` **sem chave** — capturando o valor de `form.originIata` apenas na primeira composição da tela. Como `FlightsViewModel.uiState` é um `StateFlow` construído via `combine()` de `Flow`s do Room (que emitem de forma assíncrona mesmo na primeira coleta), a primeira composição podia ocorrer antes do `combine()` propagar o voo real que `openEditForm()` acabara de definir — deixando `originInput`/`destInput` presos a um valor desatualizado pelo resto daquela composição (os demais campos, que leem `form.xxx` diretamente a cada recomposição, sempre mostravam os valores corretos). Sair da tela e reabrir recriava a composição do zero, corrigindo o sintoma.

**Como foi corrigido:** `remember` passou a ser **keyed** no próprio valor do ViewModel — `remember(form.originIata) { mutableStateOf(form.originIata) }` (idem para `destInput`) — re-derivando o estado local sempre que `form.originIata`/`form.destinationIata` mudam, sem afetar a digitação de busca por nome de cidade (que não altera `form.originIata` até uma seleção ser feita). Nenhum delay, refresh manual ou lógica duplicada foi usado.

---

### RES-009 — DatePicker permitia seleção de datas passadas (revertido na v2.0.0)

**Causa raiz original:** O `DatePickerState` do formulário de voo era criado sem restrição de datas. O usuário podia selecionar qualquer data, incluindo datas passadas, e cadastrar um voo que seria imediatamente deletado pelo `deleteExpired` no próximo init do ViewModel.

**Correção original (pré-v2.0.0):** `SelectableDates` customizado adicionado ao `rememberDatePickerState`, bloqueando `utcTimeMillis < todayMs`.

> **Revertido intencionalmente na v2.0.0:** com o módulo Minhas Viagens, cadastrar um voo passado (para registrar uma viagem já realizada) passou a ser um caso de uso legítimo — e o `deleteExpired` que motivava essa restrição foi removido (ver LIM-005). A restrição de `SelectableDates` foi removida do `DatePicker` de voo; datas passadas agora são permitidas por design, não é mais um bug.

---

### RES-011 — Editar um voo vinculado a uma viagem apagava o vínculo (P0)

**Causa raiz:** `FlightsViewModel.saveFlight()` usava `flightRepository.save(entity)` (→ `FlightDao.insert()`, `@Insert(onConflict = REPLACE)`) tanto para criar quanto para editar um voo. `INSERT OR REPLACE` é executado pelo SQLite como um `DELETE` da linha em conflito seguido de um `INSERT` — e como `travel_flight.flightId` tem `ON DELETE CASCADE`, esse delete implícito apagava o vínculo voo↔viagem (`TravelFlightCrossRef`) antes da linha ser reinserida com o mesmo id. Só afetava a edição de voos já vinculados; voos novos nunca eram afetados (não há linha conflitante) e os demais tipos de item vinculados a uma viagem (Hospedagem, Aluguel de Veículo, Outros Transportes) já usavam `update()` corretamente e não têm tabela de junção com cascade.

**Como foi corrigido:** `saveFlight()` passou a usar `flightRepository.update(entity)` (uma `UPDATE` real, sem efeito colateral de cascade) quando o voo já existe, mantendo `save()` só para voos novos — o mesmo padrão já usado em `deleteFlight()` (`hiddenFromActive = true`) e nos demais tipos de item.

---

### RES-012 — Badge "Check-in" sem margem esquerda no card "Próximo Voo"

**Causa raiz:** a `Row` que agrupa os badges "Check-in" e "N dias" no rodapé de `TripCardContent` (`ui/components/FlightCards.kt`) tinha `Modifier.padding(bottom = CardVPad, end = CardHPad)` — faltava `start = CardHPad`, deixando o badge "Check-in" (à esquerda) flush contra a borda do card enquanto o badge "N dias" (à direita) tinha o respiro correto. Os dois badges já usavam exatamente o mesmo chip (forma, cor, altura, tipografia) por baixo — não havia diferença de estilo entre eles, só de margem.

**Como foi corrigido:** `padding(start = CardHPad, end = CardHPad, bottom = CardVPad)`.

---

### RES-013 — BootReceiver sem timeout explícito para múltiplos voos (era ISSUE-008)

**Causa raiz:** `BootReceiver` usava `goAsync()` para executar a reconciliação de alarmes numa coroutine em `Dispatchers.IO`. O Android garante a um `BroadcastReceiver` em modo async um tempo de execução máximo de ~10 segundos antes de poder matar o processo. Para um usuário com muitos voos/viagens cadastrados, a sequência de `cancelAlertsForFlight`/`scheduleAlertsForFlight` por item podia exceder esse limite, resultando em reagendamento parcial silencioso logo após o boot. As mitigações das v2.3.7/v2.3.8 (`AlarmReconciler` a cada abertura do app + reconciliação periódica via `WorkManager`) reduziam bastante o impacto, mas o risco em si, no próprio `BootReceiver`, permanecia.

**Como foi corrigido (v2.3.9):** `BootReceiver` não roda mais a reconciliação inline — ele enfileira um `OneTimeWorkRequest` do `AlarmReconciliationWorker` (mesmo Worker introduzido na v2.3.8 para a reconciliação periódica) e retorna imediatamente. Enfileirar trabalho no `WorkManager` não tem prazo de execução: o job roda de forma garantida mesmo que o processo seja encerrado logo após `onReceive()` retornar. O limite de 10s deixou de ser um risco, não apenas de ser mitigado por uma camada externa. Ver seção 46.1 do `HANDOFF.md`.

---

### RES-014 — Excluir uma viagem com voos vinculados deixava alarmes órfãos

**Causa raiz:** `TravelDetailViewModel.deleteAll()` (opção "excluir viagem e voos") excluía cada voo vinculado diretamente do banco (`flightRepository.delete(it)`), mas nunca cancelava os 4 alertas desse voo (check-in, aeroporto, embarque aberto, embarque fechando) — só o alerta "Prepare as malas" da própria viagem era cancelado. Os alarmes dos voos excluídos continuavam agendados no `AlarmManager` e disparariam normalmente, gerando notificações para um voo que não existe mais.

**Como foi corrigido:** `notificationManager.cancelAlertsForFlight(it)` passou a ser chamado para cada voo, antes de excluí-lo. `deleteKeepingFlights()` (a outra opção de exclusão) e `FlightsViewModel.deleteFlight()` (exclusão avulsa) já estavam corretos. Ver seção 46.2 do `HANDOFF.md`.

---

### RES-015 — Restaurar/importar um backup não reagendava alarmes

**Causa raiz:** tanto a restauração da nuvem (`CloudBackupManager.restoreBackup()`) quanto a importação local (`BackupManager.importFromJson()`) inserem voos/viagens diretamente no Room, contornando o fluxo de salvar/editar onde os alarmes normalmente são agendados. Nenhum dos dois pontos de chamada em `SettingsViewModel` acionava qualquer reconciliação depois — um voo restaurado ficava sem nenhum alerta até a próxima abertura do app, boot, ou execução periódica do `WorkManager` (até 12h de espera).

**Como foi corrigido:** `SettingsViewModel` passou a injetar `AlarmReconciler` e chamar `rescheduleAll()` após uma restauração da nuvem bem-sucedida e após uma importação local bem-sucedida. O backup automático diário (upload apenas, nunca insere dados localmente) não foi alterado. Ver seção 46.3 do `HANDOFF.md`.

---

### RES-016 — Editar um voo apagava o vínculo com a despesa (v3.3.64)

`FlightsViewModel.saveFlight()` reconstruía o `FlightEntity` sem `linkedExpenseId` (e sobrescrevia `createdAt`), então reeditar um voo que já tinha despesa oferecia criar uma segunda. A edição agora preserva os campos que o formulário não edita. Coberto por `FlightSaveFlowRobolectricTest`.

---

### RES-017 — Backup automático ignorava alterações em 7 tabelas (v3.3.64)

`AutoBackupScheduler` não observava `expenses`, `expense_shares`, `settlements`, `expense_closures`, `trip_participants`, `travel_destination` e `travel_guide_entries`: alterar só esses dados não marcava "alterações pendentes" e o backup semanal era pulado. Lista completada em `AutoBackupScheduler.TRACKED_TABLES`, com teste que a compara às tabelas reais do Room.

---

### RES-019 — Estatísticas de companheiros divergentes entre Pessoas e Perfil (v3.3.67)

A tela Pessoas contava todos os vínculos (inclusive viagens futuras) e o Perfil só viagens concluídas, calculado uma vez ao abrir. Agora há uma única função de contagem (`personTripCounts`), a tela Pessoas mostra também as concluídas quando diferem e o Perfil se atualiza quando os dados mudam.

---

### RES-020 — Backup: tema "Seguir o sistema" e preferências não eram preservados; "Viagens" apagava Pessoas, Despesas e Guia; importação oferecia categorias ausentes (v3.3.67)

Corrigidos pela reorganização em 11 categorias, `themePreferenceSet` e preferências de backup/interface no backup, dependências entre categorias e lista de categorias lidas do arquivo. Ver `CHANGELOG.md` v3.3.67.

---

### RES-018 — Checksum de backup quebraria ao acrescentar qualquer campo ao modelo (v3.3.64)

A verificação de `contentChecksum` (SEC-003) dependia de reserializar o arquivo com o modelo atual; um campo novo em qualquer entidade invalidaria todos os backups já gravados. `BackupManager.checksumMatches()` passou a aceitar também o hash da árvore JSON do próprio arquivo. Detectado antes de causar efeito (nenhum campo havia mudado desde a v3.3.56).

---

## 5. Security Findings — Auditoria de Segurança (2026-08-31)

### Escopo e metodologia

Auditoria **somente leitura** do código-fonte, configuração de build (`build.gradle.kts`, `local.properties`, `proguard-rules.pro`), `AndroidManifest.xml`, e do **APK Release já compilado** (`app/build/outputs/apk/release/app-release.apk`, extraído e inspecionado localmente para confirmar o que realmente sobrevive à minificação R8 — não apenas o que o código-fonte sugere). Nenhum arquivo de código, configuração ou dependência foi alterado durante a auditoria. Cobre: segredos/credenciais, engenharia reversa do APK, API/backend de voos, autenticação Google/Drive, armazenamento local, backup/restore, componentes Android exportados, WebView, criptografia, logs, R8/ProGuard, segurança de rede, dependências, permissões, e os cenários de clonagem/abuso do app.

Cada achado é classificado como um dos quatro tipos abaixo (nunca misturados):
- **Vulnerabilidade confirmada** — verificada diretamente no código ou no binário compilado.
- **Risco potencial** — condição que amplia a superfície de ataque mas cuja exploração depende de outro fator (ex.: acesso físico ao aparelho).
- **Melhoria recomendada** — nenhum problema ativo, mas uma prática de hardening ausente.
- **Limitação inerente ao Android** — não é possível de resolver no nível do app; citada apenas para contexto.

### 5.1 Resumo executivo

O Trip Control é um app **offline-first, mono-usuário, sem conta própria e sem dado financeiro sensível real** (últimos 4 dígitos de cartão apenas — nunca PAN completo, CVV ou senha). O nível de exposição de um usuário final é, portanto, moderado mesmo nos piores achados. O ponto mais sério encontrado não afeta diretamente o usuário: é a **ausência total de autenticação no backend próprio de consulta de voos** (SEC-001), que permite a qualquer pessoa consumir a API do desenvolvedor sem usar o app. O segundo ponto mais sério é uma **confirmação prática**, não teórica: a chave RapidAPI configurada em `local.properties` foi encontrada, em texto puro, dentro do `classes.dex` do APK Release já gerado (SEC-002) — código morto hoje (não é mais chamada por nenhum caminho ativo do app), mas presente e extraível. Não foi encontrada nenhuma senha, token de sessão, PAN de cartão ou chave privada exposta. Autenticação Google (Credential Manager + escopo `drive.appdata`) está bem implementada, sem token persistido localmente.

### 5.2 Achados

---

#### SEC-001 — Backend de consulta de voos sem qualquer autenticação do cliente

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Alta |
| **Tipo** | Vulnerabilidade confirmada |
| **Componente** | `data/flight/CloudRunFlightProvider.kt` |
| **Arquivo** | `CloudRunFlightProvider.kt:19-27` (URL) e `FlightApiPreferences.kt:45-53` (`resolveProvider`) |

**Problema:** O provider de voo atualmente ativo (`AERODATABOX` → sempre resolve para `CloudRunFlightProvider`, nunca para `AeroDataBoxProvider`) chama `GET https://lounge-flight-control-api-655957581949.southamerica-east1.run.app/flight?airlineCode=...&flightNumber=...&date=...` **sem nenhum header de autenticação, API key, assinatura de request ou verificação de origem** — só `Content-Type: application/json`. A única proteção citada em código é um rate limit no lado do servidor ("10 req/min", comentário em `CloudRunFlightProvider.kt:30-33`), não verificável a partir do cliente e cuja granularidade (por IP? global?) é desconhecida a partir deste código.

**Cenário de exploração:** qualquer pessoa que capture uma requisição uma única vez (proxy tipo mitmproxy/Charles, ou simplesmente decompilando o APK e lendo a URL) pode chamar o mesmo endpoint diretamente via `curl`/Postman/script, sem instalar o app, sem passar por login algum. Isso consome a cota da API de terceiros (RapidAPI/AeroDataBox) paga pelo desenvolvedor e pode degradar o serviço para os usuários reais do app se o rate limit não for suficientemente granular.

**Impacto:** custo/cota do backend do desenvolvedor exposta a abuso por terceiros; nenhum impacto direto a dados do usuário (o endpoint só consulta dados públicos de voo, não lê nem grava nada do usuário).

**Recomendação:** adicionar um mecanismo de autenticação de app-para-backend — o mais adequado para este caso é **Play Integrity API** (verifica que a chamada vem de uma instalação genuína do app assinada corretamente, sem exigir conta de usuário) combinada com um token de curta duração emitido pelo próprio Cloud Run após validar o veredito de integridade. Alternativas mais simples (uma chave estática por app) **não resolvem o problema** — qualquer chave embutida no APK é extraível, exatamente como aconteceu com a chave RapidAPI em SEC-002.

**Prioridade:** Alta — é o único achado desta auditoria com exploração trivial e sem pré-requisito nenhum (nem posse do dispositivo, nem engenharia reversa aprofundada).

---

#### SEC-002 — Chave RapidAPI real presente e extraível do APK Release (código morto, mas binário confirmado)

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Alta |
| **Tipo** | Vulnerabilidade confirmada (verificada no binário, não só no código-fonte) |
| **Componente** | `app/build.gradle.kts:35-38` (`DEFAULT_RAPID_API_KEY`), `local.properties` (`RAPID_API_KEY`), `FlightsViewModel.kt:268` |

**Problema:** `local.properties` contém uma chave RapidAPI real e funcional. `build.gradle.kts` a lê e grava em `BuildConfig.DEFAULT_RAPID_API_KEY`, que é referenciada em `FlightsViewModel.kt:268`. Como teste prático desta auditoria, o `classes.dex` do `app-release.apk` já compilado (com R8/minificação ativos) foi extraído e inspecionado: **a string da chave está presente em texto puro no binário**, confirmando que sobrevive à ofuscação (R8 renomeia identificadores, não o conteúdo de literais de string). O caminho de código que efetivamente usaria essa chave para chamar a RapidAPI diretamente (`AeroDataBoxProvider`) **nunca é instanciado** em nenhum lugar do app hoje — `FlightApiPreferences.resolveProvider()` sempre devolve `CloudRunFlightProvider()` (ver SEC-001), então a variável `key` calculada ali é lida e descartada. Ou seja: é uma chave real, extraível, mas sem uso funcional ativo hoje.

**Cenário de exploração:** qualquer pessoa com o APK Release consegue recuperar a chave (`aapt`/`jadx`/`strings` sobre o `.dex`, sem precisar sequer descompilar Kotlin) e usá-la diretamente contra a API da RapidAPI, fora do app, consumindo a cota/plano contratado pelo desenvolvedor.

**Impacto:** exposição de uma credencial paga de terceiro, hoje sem efeito prático porque o app não depende mais dela — mas o risco financeiro (uso indevido da cota RapidAPI) é real e independente de o app usá-la ou não.

**Recomendação:** remover completamente o bloco de leitura de `RAPID_API_KEY` de `build.gradle.kts` e o campo `DEFAULT_RAPID_API_KEY` do `BuildConfig`, já que `AeroDataBoxProvider` não é mais referenciado por nenhum caminho ativo — eliminando tanto o código morto quanto a exposição da chave nos próximos builds. Revogar/rotacionar a chave atual na RapidAPI é recomendado independentemente da limpeza de código, já que builds já publicados anteriormente também a carregam.

**Prioridade:** Alta.

**Atualização (v3.3.14 — parcialmente resolvido):** `data/flight/AeroDataBoxProvider.kt` foi removido do código-fonte — nenhum arquivo em `app/src/main/java` referencia mais `BuildConfig.DEFAULT_RAPID_API_KEY` (confirmado por busca no código atual). Isso elimina o código morto citado no achado original. **Porém `app/build.gradle.kts` continua** com o bloco que lê `RAPID_API_KEY` de `local.properties`/`gradleProperty` e grava em `BuildConfig.DEFAULT_RAPID_API_KEY` (linhas ~34–38) — a chave real ainda é compilada para dentro do `BuildConfig` de todo build (debug e release), mesmo sem nenhum código-fonte lendo o campo. A recomendação de remover esse bloco do `build.gradle.kts` **continua em aberto**; rotacionar a chave na RapidAPI também continua recomendado.

**Atualização (v3.3.56 — RESOLVIDO no código):** o bloco inteiro que lia `RAPID_API_KEY` e gravava `DEFAULT_RAPID_API_KEY` em `BuildConfig` foi removido de `app/build.gradle.kts`. Confirmado por busca textual nesta rodada: nenhum arquivo do projeto (código-fonte, Gradle, recursos) contém mais a string `RAPID_API_KEY`/`DEFAULT_RAPID_API_KEY`, e o `BuildConfig` gerado não tem mais esse campo. **Pendência que não foi e não pôde ser resolvida nesta rodada:** a chave real que já foi compilada em builds anteriores (incluindo o APK Release confirmado em 2026-08-31) continua potencialmente extraível de qualquer cópia desses builds antigos já distribuídos — remover o código não revoga a chave já publicada. A rotação/revogação da chave na RapidAPI depende de acesso à conta/dashboard da RapidAPI, que esta sessão não tem — **ação externa pendente, não executada**.

---

#### SEC-003 — Backup local e em nuvem sem verificação de integridade/origem

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Média |
| **Tipo** | Vulnerabilidade confirmada (design gap) |
| **Componente** | `data/backup/BackupManager.kt` (`importFromJson`), `ui/screens/backup_local/BackupLocalScreen.kt` |

**Problema:** `importFromJson()` aceita qualquer JSON estruturalmente válido no formato `BackupData` e grava seu conteúdo diretamente no Room, dentro de uma transação atômica — sem nenhuma assinatura, checksum ou verificação de que o arquivo realmente foi gerado por este app/usuário. O arquivo local é escolhido pelo usuário via seletor de arquivos do sistema (`ActivityResultContracts`/SAF, `contentResolver.openInputStream`), então pode vir de qualquer lugar (e-mail, WhatsApp, download).

**Cenário de exploração:** um usuário é convencido (engenharia social — "importe este backup pronto") a importar um arquivo `.json` malicioso, criado manualmente ou por um script, e todos os seus dados locais (cartões, viagens, despesas) são silenciosamente substituídos pelo conteúdo do arquivo malicioso. Não há execução de código (kotlinx.serialization com tipos concretos, sem polimorfismo, não é vulnerável a gadget-chains como deserialização Java clássica) — o risco é **integridade dos dados**, não RCE.

**Impacto:** corrupção/substituição não autorizada dos dados locais do usuário, mediante ação explícita dele (importar um arquivo). Não é explorável remotamente.

**Recomendação:** avaliar assinar o JSON exportado (HMAC com uma chave derivada do dispositivo, ou apenas um checksum simples para detectar corrupção acidental) e validar na importação, avisando o usuário quando o arquivo não bate com o formato/assinatura esperada — hoje qualquer JSON estruturalmente válido é aceito sem aviso.

**Prioridade:** Média.

**Atualização (v3.3.56 — PARCIALMENTE CORRIGIDO):** `BackupData` ganhou um novo campo `contentChecksum: String?` (`BackupModels.kt`) — um SHA-256 de toda a serialização do objeto com este mesmo campo nulo, calculado em `BackupManager.exportToJson()` e reconferido em `importFromJson()` ANTES de qualquer gravação no banco (a transação Room nem começa se o checksum não bater). Um backup cujo conteúdo foi alterado sem recalcular o checksum é agora **rejeitado** com um erro explícito ("backup corrompido ou inválido"), em vez de aceito silenciosamente. Backups anteriores a esta versão (sem o campo, decodificado como `null`) continuam sendo aceitos sem essa verificação — a mudança nunca bloqueia uma restauração legítima de um backup antigo. Cobertura de teste: `BackupIntegrityChecksumRobolectricTest.kt` (round-trip, detecção de adulteração, e compatibilidade com backup legado sem o campo). **Por que "parcialmente" e não "resolvido":** o checksum é SHA-256 simples, sem chave secreta — ele detecta corrupção acidental e edição casual/grosseira do arquivo, mas **não é uma assinatura criptográfica**: qualquer pessoa com conhecimento técnico pode editar o arquivo e recalcular o mesmo hash, já que o algoritmo é público e não há segredo para proteger num app offline sem backend de verificação. Uma autenticidade real (HMAC com chave gerenciada por um servidor, ou assinatura) exigiria um componente de backend que não existe hoje neste repositório.

---

#### SEC-004 — `allowBackup="true"` com banco de dados e DataStore completos nas regras de extração

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Média |
| **Tipo** | Vulnerabilidade confirmada (configuração) |
| **Componente** | `AndroidManifest.xml:21-23`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml` |

**Problema:** `android:allowBackup="true"` mais `backup_rules.xml`/`data_extraction_rules.xml` incluindo explicitamente `database: salas_vip.db`, `sharedpref: .` e `file: datastore` tanto em `cloud-backup` quanto em `device-transfer`. Isso permite que **todo** o banco Room (cartões, viagens, despesas, acertos, viajantes) e **todas** as preferências DataStore (incluindo a chave de API personalizada legada — ver SEC-005 — e o e-mail da conta Google conectada) sejam incluídos no Backup Automático do Android (para a nuvem do Google, gerenciado pelo próprio SO) e na Transferência de Dispositivo — e, em versões antigas do Android ou dispositivos com USB debugging habilitado, via `adb backup`.

**Cenário de exploração:** alguém com acesso físico a um aparelho com depuração USB habilitada (ou a um backup Android já extraído) consegue ler o banco SQLite e as preferências em texto puro, sem precisar de root.

**Impacto:** exposição de dados pessoais de viagem/gastos (não de PAN de cartão completo, que não é armazenado) a quem já tem acesso físico ao aparelho ou ao backup do SO — um cenário de ataque que já pressupõe comprometimento razoável do dispositivo.

**Recomendação:** avaliar se `allowBackup` precisa continuar `true` (o app já tem seu próprio backup/restore completo via Drive App Data + JSON local, tornando o Auto Backup do Android parcialmente redundante) ou, se mantido, excluir explicitamente arquivos sensíveis específicos (ex.: a chave de API legada) das regras de extração.

**Prioridade:** Média.

**Atualização (v3.3.56 — RESOLVIDO):** `android:allowBackup` passou para `"false"` em `AndroidManifest.xml`; os atributos `android:dataExtractionRules`/`android:fullBackupContent` foram removidos (ficariam sem efeito e confusos mantidos); os arquivos `res/xml/data_extraction_rules.xml` e `res/xml/backup_rules.xml`, que não eram referenciados por mais nada, foram excluídos. O Auto Backup do Android (nuvem do Google e transferência de dispositivo) e o `adb backup` deixam de incluir o banco Room e o DataStore do app. **Verificado sem efeito colateral:** o backup/restore próprio do app (Drive App Data Folder via `DriveBackupService`/`CloudBackupManager`, e exportação/importação local via SAF em `BackupManager`) é um mecanismo totalmente independente do Auto Backup do Android — não lê nem escreve nada through essas regras, então continua funcionando exatamente como antes.

---

#### SEC-005 — Chave de API personalizada (legada) armazenada e exportada em texto puro, sem UI para gerenciá-la

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Baixa |
| **Tipo** | Vulnerabilidade confirmada (dado órfão) |
| **Componente** | `FlightApiPreferences.kt` (`custom_api_key`), `BackupModels.kt` (`FlightSettingsBackup.customApiKey`), `BackupManager.kt:146-148,548-552` |

**Problema:** existe um campo de "chave de API personalizada" persistido em DataStore e incluído no backup (local e nuvem) em texto puro. A tela que antes permitia ao usuário digitar essa chave (`FlightSettingsScreen.kt`) **não existe mais** — foi removida numa melhoria pós-v2.1.0 — mas o DataStore, o modelo de backup e o `FlightApiPreferences.setCustomApiKey()`/`clearCustomApiKey()` continuam existindo e sendo lidos/escritos durante export/restore. Instalações antigas que tinham uma chave pessoal configurada antes da remoção da UI ainda a carregam consigo a cada restauração de backup.

**Impacto:** se algum usuário configurou uma chave RapidAPI própria antes da UI ser removida, essa chave pessoal continua trafegando em texto puro dentro dos backups locais e na nuvem do usuário, sem que ele tenha mais como visualizá-la, editá-la ou removê-la pelo app.

**Recomendação:** já que o campo é código morto do ponto de vista de UI, remover `customApiKey` do `FlightSettingsBackup`/DataStore numa migração futura (ou, no mínimo, adicionar uma forma de o usuário limpá-la).

**Prioridade:** Baixa.

**Atualização (confirmado RESOLVIDO em 2026-10-18, reconfirmado em v3.3.56):** o campo `customApiKey` foi removido tanto de `FlightApiPreferences.kt` (DataStore) quanto de `FlightSettingsBackup` (`BackupModels.kt`) em algum ponto entre v3.3.14 e v3.3.55, sem que isso tivesse sido registrado aqui até agora. Confirmado por busca no código atual: nenhum arquivo do projeto contém mais `customApiKey`/`CUSTOM_API_KEY`. **Nota residual (não corrigível no código):** um arquivo de backup já existente, criado antes dessa remoção, pode ainda conter esse campo em texto puro — isso nunca é mais lido/gravado em nenhum lugar na restauração (`ignoreUnknownKeys = true`), mas o arquivo de backup antigo em si, se ainda existir em algum Drive/armazenamento local do usuário, continua carregando aquele valor histórico.

---

#### SEC-006 — E-mail do usuário (PII) e outras mensagens de status logados em builds de produção

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Baixa |
| **Tipo** | Vulnerabilidade confirmada |
| **Componente** | `data/cloud/GoogleAuthManager.kt:59` (`Log.i(TAG, "Signed in as $email")`), e diversos `Log.i`/`Log.w`/`Log.e` em `CloudBackupManager.kt`/`BackupManager.kt`/`AutoBackupScheduler.kt` |

**Problema:** ao contrário dos `Log.d`, que no projeto são quase todos protegidos por `if (BuildConfig.DEBUG)`, as chamadas `Log.i`/`Log.w`/`Log.e` **rodam também em builds Release** e vão para o Logcat do sistema. Uma delas grava o e-mail da conta Google conectada em texto puro no nível INFO. As demais (`Log.w`/`Log.e` com objeto de exceção) gravam stack traces completos — nunca segredos/tokens, mas às vezes mensagens de erro com IDs internos.

**Cenário de exploração:** exige acesso já privilegiado ao aparelho — `adb logcat` com depuração habilitada, ou apps com root — já que, desde a Android 4.1, um app comum não consegue ler o log de outro app.

**Impacto:** baixo — exposição de PII limitada a quem já tem acesso físico/depuração ao aparelho.

**Recomendação:** aplicar o mesmo padrão de `if (BuildConfig.DEBUG)` já usado para os `Log.d` também às linhas que imprimem e-mail/PII, ou remover o e-mail da mensagem de log (`Log.i(TAG, "Signed in")` sem interpolar `$email`).

**Prioridade:** Baixa.

**Atualização (v3.3.56 — RESOLVIDO):** `GoogleAuthManager.kt` não interpola mais `$email` na linha de log — agora `Log.i(TAG, "Signed in")`. Confirmado por releitura de todos os `Log.i`/`Log.w`/`Log.e` do projeto nesta rodada: nenhum outro grava e-mail, token ou dado de autenticação; os demais continuam só com contadores, booleanos, mensagens de status e, no máximo, um ID interno opaco (UUID), sem dado pessoal legível.

---

#### SEC-007 — Ausência de certificate pinning

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Informativa |
| **Tipo** | Melhoria recomendada |
| **Componente** | `AeroDataBoxProvider.kt`, `CloudRunFlightProvider.kt`, `DriveBackupService.kt` — todos usam `HttpURLConnection` puro |

**Problema:** nenhuma das três classes que fazem chamadas HTTP implementa certificate/public-key pinning. Toda validação TLS depende exclusivamente da cadeia de confiança padrão do sistema Android (o que, por si, já é adequado na maioria dos casos — não há bypass de validação TLS em lugar nenhum do código, nem `TrustManager`/`HostnameVerifier` customizado). Não foi encontrado `network_security_config.xml`, então o app usa os defaults da plataforma (cleartext bloqueado por padrão para `targetSdk 28+`, confirmado atendido aqui com `targetSdk 36`).

**Cenário de exploração:** um atacante com uma CA raiz maliciosa instalada no dispositivo (perfil de MDM corporativo malicioso, ou usuário convencido a instalar um "certificado" — cenário que já pressupõe comprometimento do dispositivo) poderia interceptar o tráfego HTTPS do app.

**Recomendação:** pinning é uma melhoria de defesa em profundidade, não uma correção de vulnerabilidade ativa — considerar para o endpoint do backend próprio (Cloud Run) se o SEC-001 for endereçado com token de app, já que nesse ponto o pinning protegeria diretamente esse token em trânsito contra uma CA maliciosa.

**Prioridade:** Baixa/Informativa.

---

#### SEC-008 — Ausência de verificação de integridade do próprio app (anti-tamper / Play Integrity)

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Informativa |
| **Tipo** | Melhoria recomendada — diretamente relevante ao cenário "APK adulterado e redistribuído" pedido nesta auditoria (ver seção 5.6) |
| **Componente** | Nenhum — recurso inexistente no projeto |

**Problema:** não há Play Integrity API, SafetyNet (legado), verificação de assinatura do próprio pacote em runtime, nem qualquer detecção de root/tamper. Um APK modificado (ex.: religado com outra chave, com anúncios injetados, ou com a URL do backend redirecionada) roda de forma idêntica ao original, sem nenhum alerta.

**Recomendação:** ver seção 5.6 abaixo — recomenda-se Play Integrity API caso o app venha a expor qualquer recurso mais sensível no futuro; hoje, dado o baixo valor dos dados em jogo (nenhum dado financeiro real), a ausência é aceitável como está, mas relevante o suficiente para registrar.

**Prioridade:** Informativa.

---

#### SEC-009 — Nomes de campos do modelo de dados preservados no binário Release (limite da ofuscação R8)

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Informativa |
| **Tipo** | Limitação inerente à arquitetura escolhida (kotlinx.serialization), não uma falha de configuração |
| **Componente** | `proguard-rules.pro:11-17` (`-keepclassmembers class com.dantweet.loungeflightcontrol.** { *** Companion; }` + regras de `KSerializer`) |

**Problema:** todas as entidades `@Serializable` (praticamente todo o modelo de domínio, usado no backup JSON) precisam manter nomes de campo legíveis para o serializador gerado funcionar — são as regras de `-keep` citadas acima. Isso significa que, mesmo com R8/minificação ativos no Release, **nomes de classes e campos de entidade (ex.: `amountMinor`, `paidByParticipantId`, `tripId`) permanecem identificáveis** para quem descompila o APK — reduzindo o valor prático da ofuscação para essa parte do app (a lógica de UI/ViewModel continua normalmente ofuscada).

**Recomendação:** aceitar como está — é um trade-off inerente a usar `kotlinx.serialization` para o formato de backup sem uma camada de mapeamento DTO separada; resolver exigiria reescrever o pipeline de serialização, custo não justificado pelo ganho (não há segredo nos nomes dos campos, só estrutura de dados).

**Prioridade:** Informativa.

---

#### SEC-010 — Dependências com versão fixada há um ou mais ciclos de release

| Campo | Detalhe |
|-------|---------|
| **Severidade** | Informativa |
| **Tipo** | Melhoria recomendada — nenhuma CVE específica foi confirmada nesta auditoria |
| **Componente** | `app/build.gradle.kts` — Compose BOM `2024.10.01`, Hilt `2.52`, Room `2.6.1`, kotlinx-serialization `1.7.3`, kotlinx-coroutines `1.8.1`, AGP `8.10.0`, Kotlin `2.0.21` |

**Problema:** esta auditoria foi feita **sem acesso a uma base de CVEs ao vivo** — por isso nenhuma vulnerabilidade específica de dependência é aqui afirmada como confirmada. As versões listadas acima são as efetivamente declaradas no projeto no momento da auditoria; várias já têm releases mais novos disponíveis.

**Recomendação:** rodar periodicamente uma ferramenta dedicada (`./gradlew dependencyUpdates`, OSV-Scanner, ou o relatório de pré-lançamento do Google Play Console) para essa checagem — não foi feito como parte desta auditoria por não ser uma inspeção de código-fonte.

**Prioridade:** Informativa.

---

#### SEC-011 — Verificações que NÃO encontraram problema (registradas para não serem re-auditadas do zero)

| Área verificada | Resultado |
|---|---|
| WebView / conteúdo web embutido | **Não existe** nenhum uso de `WebView` no projeto — sem superfície de ataque aqui. |
| Criptografia | Nenhuma criptografia é implementada (nem insegura, nem seatisfatória) — o app não guarda segredos que hoje exijam Keystore/Tink; ver SEC-004 para o efeito disso combinado com `allowBackup`. |
| `TrustManager`/`HostnameVerifier` customizado | Não encontrado — nenhum bypass de validação TLS em lugar nenhum do código. |
| Cleartext traffic | Todas as URLs de rede usam `https://`; nenhuma configuração de rede libera cleartext; comportamento padrão da plataforma (bloqueado) se aplica. |
| `PendingIntent` | Todas as instâncias (`FlightNotificationManager`, `FlightAlarmReceiver`) usam `FLAG_IMMUTABLE` corretamente — protegido contra PendingIntent hijacking. |
| Componentes exportados | `MainActivity` (exportado, necessário para deep links/launcher) e `BootReceiver` (exportado, mas só reage a broadcasts protegidos do sistema — `BOOT_COMPLETED`/`MY_PACKAGE_REPLACED`, que apps de terceiros não conseguem forjar) são os únicos exportados; `FlightAlarmReceiver` é corretamente `exported="false"`. Nenhum `ContentProvider` customizado expõe dados. |
| SQL Injection | Todo acesso a dados restaurados de backup passa por Room parametrizado; as únicas queries com `execSQL`/interpolação de string em `AppMigrations.kt` usam listas fixas no próprio código-fonte, nunca dado de usuário/backup. |
| Deserialização insegura (RCE) | `kotlinx.serialization` é usado só com tipos concretos conhecidos, sem polimorfismo/`Any` — não é vulnerável à classe clássica de ataques de gadget-chain de deserialização Java. |
| Permissões do Manifest | Conjunto mínimo e corretamente restrito por `maxSdkVersion` onde aplicável (`READ/WRITE_EXTERNAL_STORAGE`); nenhuma permissão de câmera, localização, contatos, SMS ou permissão perigosa desnecessária. |
| `local.properties` / keystore no controle de versão | Corretamente listados em `.gitignore`; `git ls-files` confirma que nenhum dos dois está versionado. |

### 5.3 Proteções existentes que já estão funcionando

- Autenticação Google via Credential Manager + Sign in with Google, com token de acesso ao Drive obtido sob demanda via `AuthorizationClient` e **nunca persistido em disco** (`GoogleAuthManager.kt`).
- Escopo OAuth do Drive restrito a `drive.appdata` (pasta de dados oculta do próprio app, nunca a Drive completo do usuário) — princípio de menor privilégio já aplicado.
- Backup em nuvem usa Storage Access Framework para leitura/escrita local (`contentResolver.openInputStream/openOutputStream`), sem path traversal possível.
- `PendingIntent` sempre `FLAG_IMMUTABLE`.
- Nenhum dado financeiro sensível real armazenado (só últimos 4 dígitos do cartão).
- `local.properties`/keystore fora do controle de versão.
- R8 + minificação ativos no Release (`isMinifyEnabled = true`), reduzindo (ainda que não eliminando — ver SEC-009) a legibilidade do binário.
- HTTPS em 100% das chamadas de rede; nenhum cleartext.

### 5.4 Proteções que NÃO existem atualmente

- Nenhuma autenticação/assinatura nas chamadas ao backend próprio de voos (SEC-001).
- Nenhuma verificação de integridade/origem dos arquivos de backup importados (SEC-003).
- Nenhuma criptografia adicional do banco local além do sandboxing padrão do Android (SEC-004).
- Nenhum certificate pinning (SEC-007).
- Nenhuma verificação de integridade do próprio APK em runtime — Play Integrity, assinatura, ou detecção de root/tamper (SEC-008).

### 5.5 Cenário — cópia do app / cliente próprio abusando das APIs sem usar o app

Como pedido explicitamente nesta auditoria: alguém decompila o APK Release, identifica endpoints e lógica, e cria um cliente próprio para "usar os serviços do Trip Control sem autorização".

- **O que hoje impede isso:** muito pouco. O backend Cloud Run de voos (SEC-001) não exige nada além de conhecer a URL — que está em texto puro no APK e é, de qualquer forma, capturável com um proxy sem sequer decompilar nada. O único obstáculo real é o rate limit do lado do servidor, cuja eficácia não pôde ser avaliada aqui (código do backend fora do escopo deste repositório).
- **O que NÃO impede:** não há chave de API por-instalação, não há Play Integrity, não há qualquer verificação de que a chamada realmente vem do app Trip Control assinado oficialmente.
- **Dados/segredos extraíveis:** a chave RapidAPI legada (SEC-002), a URL/identidade do backend (`lounge-flight-control-api`, região `southamerica-east1`), o Web Client ID OAuth do Google Sign-In (**não é segredo** — client IDs de app público são projetados para serem embutidos, por definição do próprio Google) e a estrutura completa do modelo de dados (SEC-009).
- **APIs abusáveis:** só a de consulta de voo (Cloud Run) — não há outro backend próprio no app. A API do Google Drive é protegida pelo próprio OAuth do usuário (quem abusaria precisaria do token de acesso de outra pessoa, não algo extraível do APK).
- **Mecanismos recomendados para o futuro:** Play Integrity API + token de app de curta duração emitido pelo Cloud Run (mesma recomendação de SEC-001); rate limiting mais agressivo/por-dispositivo no backend.

### 5.6 Cenário — APK modificado e redistribuído

- **O que hoje impede isso:** nada no app detecta ou reage a isso — sem verificação de assinatura em runtime, sem Play Integrity (SEC-008). A distribuição via Google Play em si dificulta minimamente (Play Protect pode sinalizar apps fora da loja em alguns casos), mas isso é uma proteção da plataforma, não do app.
- **O que NÃO impede:** o app não teria como saber que está rodando uma versão adulterada — continuaria funcionando normalmente, incluindo contra o backend próprio (que, por sua vez, também não valida a origem — SEC-001).
- **Avaliação:** dado que o app não processa pagamentos nem dados de terceiros além do próprio usuário, o impacto prático de uma versão adulterada é limitado principalmente a: (a) uma cópia adulterada continuar consumindo a cota do backend do desenvolvedor, e (b) possível dano reputacional (uma versão adulterada com malware sendo associada ao nome do app). Play Integrity API resolveria ambos, caso implementada futuramente.

### 5.7 Plano de correção recomendado (priorizado)

| # | Ação | Achado | Prioridade | Esforço estimado |
|---|------|--------|-----------|-------------------|
| 1 | Adicionar autenticação de app (Play Integrity + token de curta duração) ao backend Cloud Run de voos | SEC-001 | Alta | Alto (requer mudança no backend, fora deste repositório) |
| 2 | Remover `RAPID_API_KEY`/`DEFAULT_RAPID_API_KEY`/`AeroDataBoxProvider` (código morto) e rotacionar a chave na RapidAPI | SEC-002 | Alta | Baixo |
| 3 | Adicionar checksum/assinatura simples ao formato de backup JSON, validado na importação | SEC-003 | Média | Médio |
| 4 | Revisar `data_extraction_rules.xml`/`backup_rules.xml` — excluir a chave de API legada; reavaliar necessidade de `allowBackup=true` | SEC-004, SEC-005 | Média | Baixo |
| 5 | Remover PII (e-mail) das linhas de log que rodam em Release; alinhar `Log.i/w/e` sensíveis ao mesmo padrão `BuildConfig.DEBUG` já usado nos `Log.d` | SEC-006 | Baixa | Baixo |
| 6 | Remover completamente o fluxo órfão de chave de API personalizada (DataStore + backup) já que não há mais UI para ele | SEC-005 | Baixa | Baixo |
| 7 | Avaliar certificate pinning para o backend próprio, especialmente se a ação 1 introduzir um token de autenticação | SEC-007 | Informativa | Médio |
| 8 | Avaliar Play Integrity API para detecção de app adulterado, se o produto vier a expor algo mais sensível | SEC-008 | Informativa | Alto |
| 9 | Rodar uma ferramenta de auditoria de dependências (OSV-Scanner / `dependencyUpdates`) e atualizar o que for necessário | SEC-010 | Informativa | Baixo–Médio |

*Nenhuma das correções acima foi implementada como parte desta tarefa — esta auditoria é somente leitura/documentação, por instrução explícita.*

### 5.8 Correções implementadas em 2026-10-18/19 (v3.3.56, `versionCode` 160)

Uma rodada de implementação seguiu a auditoria completa feita em 18/10/2026 (`SECURITY_AUDIT_2026-10-18.md`, que reverificou os achados SEC-001–SEC-010 e identificou um achado novo — arquivos de credencial OAuth do Google em diretórios de worktree órfãos, classificado nesse relatório como **AUD-001**). Resumo do que foi efetivamente alterado:

| Achado | Ação executada | Status após esta rodada |
|---|---|---|
| AUD-001 (novo — credenciais OAuth órfãs) | Verificado que os diretórios `.claude/worktrees/agent-a1548b8fad2145e81/` e `.claude/worktrees/agent-ab6efc0d1ec80ea2d/` não eram worktrees Git ativas (`git worktree list` não as listava; `.git/worktrees/` nem existia) e que todo seu conteúdo era estritamente mais antigo que a árvore principal (datas de setembro/2026, sem nenhum arquivo não incorporado ao projeto atual). Ambos os diretórios — incluindo os 3 arquivos `client_secret_*.json` e os 3 `.txt` descritivos (tipos Android/Upload/Web) — foram **excluídos por completo**. Confirmado por busca após a exclusão: nenhum arquivo `client_secret*`/`Cliente OAuth*` remanescente em nenhum lugar do projeto. | **Resolvido no sistema de arquivos local.** Nenhuma das duas cópias estava rastreada pelo Git (atual ou o histórico renomeado de uma reconfiguração anterior, `.git_backup_antes_reinicializacao/` — ambos verificados, nenhum tem qualquer `client_secret`/`.jks`/`local.properties` em seu histórico de commits). **Pendência externa:** se o client secret do tipo "Web" (o mesmo `WEB_CLIENT_ID` usado em `GoogleAuthManager.kt`) já foi copiado para algum outro lugar antes desta exclusão, isso não pode ser verificado nem desfeito a partir deste repositório — rotação do secret no Google Cloud Console é uma decisão e ação externas, não executadas aqui. |
| SEC-002 (chave RapidAPI em `BuildConfig`) | Bloco removido de `app/build.gradle.kts`. | **Resolvido no código.** Rotação da chave na RapidAPI continua pendente (ação externa, sem acesso à conta correspondente). |
| SEC-003 (backup sem verificação de integridade) | `BackupData.contentChecksum` (SHA-256, sem chave) adicionado; `importFromJson` rejeita arquivos cujo conteúdo não corresponde ao checksum, sem bloquear backups antigos sem o campo. | **Parcialmente corrigido** — ver nota dentro do próprio achado SEC-003 sobre os limites de um checksum não-criptografado. |
| SEC-004 (`allowBackup=true` com dados completos) | `allowBackup` → `"false"`; `dataExtractionRules`/`fullBackupContent` removidos do manifesto; os 2 arquivos XML correspondentes excluídos (sem mais nenhuma referência a eles). | **Resolvido.** Backup/restore próprio do app (Drive + local) confirmado como mecanismo independente, sem efeito colateral. |
| SEC-006 (e-mail logado em Release) | `Log.i(TAG, "Signed in as $email")` → `Log.i(TAG, "Signed in")`. | **Resolvido.** |
| AUD-013 do relatório de 18/10 (fallback silencioso para a keystore de Debug) | `app/build.gradle.kts` agora falha explicitamente (`gradle.taskGraph.whenReady`) se uma task de Release for solicitada sem `KEYSTORE_PATH` válido configurado — nunca mais cai silenciosamente para a assinatura de Debug. Não afeta `assembleDebug`/outras tasks que não gerem artefato de Release. | **Resolvido.** |
| SEC-001 (backend Cloud Run sem autenticação) | Nenhuma alteração — requer mudança no serviço Cloud Run, que está fora deste repositório e sem acesso de implementação nesta sessão. | **Não corrigido — depende de ação externa (backend).** |
| SEC-005 (chave de API personalizada legada) | Nenhuma ação nesta rodada — já havia sido removida do código em uma rodada anterior a esta (ver nota de atualização no próprio achado). | **Já resolvido (confirmado novamente nesta rodada).** |
| SEC-007, SEC-008, SEC-009, SEC-010 | Nenhuma alteração — avaliados nesta rodada e mantidos como melhorias preventivas/limitações inerentes, não vulnerabilidades ativas que justifiquem uma mudança de código agora (certificate pinning e Play Integrity API, em especial, têm risco real de quebrar conectividade/funcionalidade legítima se implementados sem o cuidado de infraestrutura que está fora do escopo desta rodada). | **Sem alteração — aceito como está, por decisão explícita.** |

Versão/artefatos desta rodada: `versionCode` 160, `versionName` "3.3.56". Ver `CHANGELOG.md`/`HANDOFF.md` para o relato completo e `SECURITY_AUDIT_2026-10-18.md` para o relatório de auditoria original que motivou estas correções.

---

*KNOWN ISSUES — Trip Control v2.5.0 — Agosto 2026*
