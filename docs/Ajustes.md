# Ajustes — Trip Control

Registro central das rodadas de ajustes. A rodada mais nova fica no topo; as anteriores ficam abaixo como histórico.

## Rodada 06 (implementada na 3.3.85; base: 3.3.84)

### 1. Restaurar backup não pode devolver programas removidos das salas padrão

**Pedido:** "Quando restaura um backup, as salas vip q removemos pp e lk, voltam com esses programas. Isso não pode acontecer."

**Funcionamento atual (lido no código):**
- Todo backup grava, para cada sala (padrão inclusive), a lista de programas que ela tinha no momento (`LoungeOverride.programaIds`, em `BackupManager.exportToJson`).
- Na restauração, `BackupManager.importFromJson` trata essa lista como **personalização do usuário** também nas salas padrão ("AJUSTE 2", de quando o usuário podia editar os programas de uma sala padrão): apaga os programas da sala e grava os do backup. Um backup feito antes da 3.3.84 traz Priority Pass e LoungeKey nas W Premium — e eles voltam.
- Logo depois, a restauração marca o catálogo como atualizado (`setSalasSeedVersion(12)`), então a sincronização do catálogo na abertura do app não corrige mais.
- Hoje os programas e as comodidades de uma sala padrão **não são editáveis** no app (só as salas criadas pelo usuário — `structuralDataEditable`). Ou seja, essa lista no backup de uma sala padrão nunca é escolha do usuário, é só uma foto do catálogo antigo.

**Proposta:**
1. Na restauração, ignorar `programaIds` das **salas padrão**: os programas delas vêm sempre do catálogo atual do app. Comodidades das salas padrão já não são restauradas do backup (continua assim).
2. Continua sendo restaurado das salas padrão o que é do usuário: favorita, avaliação, observações, localização, regras de acesso, política de acompanhantes e próximo portão.
3. Salas criadas pelo usuário: sem mudança — programas e comodidades vêm do backup, como hoje.
4. Corrigir quem já restaurou e ficou com PP/LK de volta: subir `CURRENT_LOUNGE_SEED_VERSION` 12 → 13, para a sincronização do catálogo rodar uma vez na próxima abertura e repor os programas certos em todas as salas padrão (sem mexer em favoritas, avaliações e notas).
5. Teste: restaurar um backup "antigo" (W Premium com PP/LK) numa instalação atual mantém só Dragon Pass (+ Amex nas 4); favorita/avaliação da sala continuam vindo do backup; sala criada pelo usuário continua recebendo os programas do backup. Os dois testes atuais que esperam o comportamento antigo (`BackupManagerRestoreRobolectricTest`: seleção explícita e seleção vazia em sala padrão) passam a esperar o catálogo.

**O que não muda:** formato do backup (backups antigos e novos continuam sendo aceitos), demais seções da restauração, telas.

**Decisão do usuário:** aprovado (2026-12-26).


## Rodada 05 (implementada na 3.3.84; base: 3.3.83)

### 1. "Salas VIP para o próximo voo": só o próximo voo

**Pedido:** "Salas vip para o seu próximo voo, mostrar só do próximo voo e não da viagem toda. Passou do horário do voo já mostra a do próximo."

**Funcionamento atual (lido no código):**
- Home, seção "Salas VIP para o próximo voo" (`HomeViewModel`, ~linha 311): já parte de **um** voo — o primeiro voo ativo (`FlightEntity.isActive()`: data de hoje em diante, não oculto e **ainda não decolado** pelo horário de partida no fuso da origem). A Home reavalia a cada 30 s (`nextFlightTicker`), então, passada a hora da decolagem, ela já troca para o voo seguinte.
- Porém o conjunto de aeroportos é **origem + destino** do voo (`NextTripResolver.airportCategoryPairsForFlight`). Ex.: próximo voo GRU→LIS mostra salas de GRU **e** de LIS — o que, numa viagem com conexões, parece "a viagem toda".
- Filtro "Próximo voo" da aba Salas VIP (`LoungesViewModel`, ~linha 208): mesma regra (origem + destino), mas **sem o relógio de 30 s** — só recalcula quando algum voo é alterado no banco. Depois da decolagem, o filtro pode continuar mostrando as salas do voo que já partiu até o app ser reaberto ou algo mudar.

**Proposta:**
- Seção da Home e filtro da aba Salas VIP passam a usar **só o aeroporto de origem** do próximo voo (a sala que se usa antes de embarcar), mantendo a regra Nacional/Internacional do voo e a exigência de ter acesso.
- O filtro da aba Salas VIP passa a reavaliar com o mesmo relógio da Home, trocando para o voo seguinte assim que passa o horário de partida.
- Exemplo: viagem GRU→LIS (10h) e LIS→MAD (dia seguinte). Antes das 10h: salas de GRU (internacionais). Após as 10h: salas de LIS do voo LIS→MAD.
- Casos-limite: sem voo ativo, a seção some e o filtro fica vazio (como hoje); voo oculto dos ativos não conta (como hoje); voo sem horário válido continua ativo até a virada do dia (regra atual de `isActive`, não muda).
- O que não muda: título da seção, limite de 5 salas na Home com "Ver todas", card "Próximo Voo", regra de acesso.

**Decisão do usuário:** aprovado — só o aeroporto de partida do próximo voo; filtro da aba Salas VIP troca de voo sozinho após a decolagem.

### 2. Salas W Premium Lounge: sem Priority Pass e Lounge Key

**Pedido:** "As Salas W Premium Lounge pararam de aceitar Priority Pass e Lounge Key e só aceitam Dragon Pass."

**Funcionamento atual:** 26 salas padrão com "W Premium Lounge" no nome. 21 aceitam Priority Pass + Lounge Key + Dragon Pass; 4 aceitam também Amex Lounge (Fortaleza internacional, Porto Alegre, Recife - Frevo, Guarulhos T3 - The Pier); a W Premium Lounge Congonhas (incluída na 3.3.83) já é só Dragon Pass.

**Proposta:**
- As 25 salas restantes perdem **Priority Pass e Lounge Key** em `lounge_programs_seed.json`: 21 ficam só com Dragon Pass; as 4 que também aceitam Amex Lounge (Fortaleza internacional, Porto Alegre, Recife - Frevo, Guarulhos T3 - The Pier) ficam com **Dragon Pass + Amex Lounge**.
- Salas: GRU T1, GRU T2, GRU T3 - The Pier, VCP, REC - São João, REC - Frevo, RAO, FTE (El Calafate), REL (Trelew), USH (Ushuaia), BEL (Belém, nacional e internacional), CGB, CWB, FOR (Arrival, nacional e internacional), GYN, LDB, MGF, NVT, PMW, POA, UDI.
- `CURRENT_LOUNGE_SEED_VERSION` 11 → 12, para a mudança chegar a quem já tem o app (a sincronização substitui os programas das salas padrão).
- Efeito para o usuário: quem só tem Priority Pass/Lounge Key deixa de ver essas salas como "com acesso" (Home, filtro "Próximo voo", detalhe da sala). Utilizações já registradas nessas salas continuam no histórico.
- Teste: nenhuma sala W Premium com Priority Pass ou Lounge Key; 22 com exatamente `{dragon_pass}` e as 4 citadas com `{dragon_pass, amex}`; outras salas sem mudança.
- O que não muda: dados das salas (nome, horário, localização, comodidades), demais redes de salas.

**Decisão do usuário:** aprovado — tirar Priority Pass e Lounge Key de todas as W Premium; **manter Amex Lounge** nas 4 que o aceitam.

### 3. Notificação na véspera da viagem, com previsão do tempo (OpenWeather)

**Decisão final do usuário (2026-12-26):** implementado e depois **removido por completo** antes da entrega ("Não acho necessário essa implementação… remover tudo que se refere ao clima"; "Sai junto completa"). Não há lembrete da véspera nem clima na 3.3.84. Mantido só o reagendamento por mudança de hora/fuso no `BootReceiver` (beneficia os alarmes já existentes). Serviço Cloud Run `trip-control-weather` e segredo `openweather-api-key` ficam para o usuário apagar no Google Cloud. Registro original abaixo, como histórico.

**Pedido:** especificação colada pelo usuário (resumo): uma notificação por viagem às 18h da véspera (fuso do aparelho), sem relação com voos; texto "Sua viagem para {cidade} é amanhã. A previsão é de {condição}, com máxima de {temp} graus." ou, sem clima, "Sua viagem para {cidade} é amanhã."; toque abre a viagem; AlarmManager `setAndAllowWhileIdle` + trabalho expedito do WorkManager; previsão `data/2.5/forecast` e geocodificação `geo/1.0/direct` do OpenWeather; chave `OPENWEATHER_API_KEY` em `local.properties` via BuildConfig; canal "Lembretes de viagem"; textos em todos os idiomas; atribuição ao OpenWeather; testes unitários; gatilho de teste só no debug. "Implemente somente após minha aprovação do plano."

**Funcionamento atual (lido no código):**
- Viagem (`TravelEntity`): cidade principal = **`destinationCity`** (destino 1; os demais ficam em `travel_destination`). País em `destinationCountryCode` (ISO, só quando escolhido no seletor de cidades) e estado em `destinationState`. **Não há coordenadas** gravadas.
- Já existe o alerta "Prepare as malas" 7 dias antes (`FlightNotificationManager.scheduleBagsAlertForTravel`) — não conflita (outro dia, outro canal).
- Reagendamento central: `AlarmReconciler.rescheduleAll()` roda na abertura do app, a cada 12h (`AlarmReconciliationWorker`) e no `BootReceiver` (BOOT_COMPLETED e MY_PACKAGE_REPLACED). Não há tratamento de mudança de hora/fuso (TIME_SET / TIMEZONE_CHANGED).
- Salvar/excluir viagem já agenda/cancela alarmes em `TravelEditViewModel`/`TravelDetailViewModel`.
- POST_NOTIFICATIONS já é pedido na Home (Android 13+); deep link `loungeflightcontrol://travel/{id}` já abre a viagem.
- HTTP do app é `HttpURLConnection` (sem Retrofit/OkHttp) e JSON com kotlinx.serialization — dá para usar sem dependência nova.

**Plano (proposta):**
1. **Agendamento** — `TripEveReminderScheduler`: para cada viagem com `startDate` futura, alarme `setAndAllowWhileIdle(RTC_WAKEUP)` às 18:00 locais de `startDate − 1 dia` (`ZoneId.systemDefault()`), request code determinístico por viagem. Se a viagem for salva depois desse instante, não agenda. Hooks: `AlarmReconciler.rescheduleAll()` (cobre abertura, 12h, boot, atualização e restauração de backup), salvar/editar viagem (`TravelEditViewModel`) e excluir (`TravelDetailViewModel`, cancela). `BootReceiver` passa a ouvir também `TIME_SET` e `TIMEZONE_CHANGED` (isso também reafirma os alarmes de voo — efeito colateral positivo).
2. **Disparo** — `TripEveReminderReceiver` enfileira um `OneTimeWorkRequest` expedito (nome único por viagem, `KEEP`). O worker: relê a viagem (excluída → nada); só notifica se **agora ainda é a véspera** (entre 18:00 e 23:59 do dia anterior no fuso do aparelho); grava "notificada" por `travelId + startDate` no DataStore para nunca duplicar (se a data mudar, vale de novo).
3. **Previsão (via backend Cloud Run — decisão do usuário: "da mesma forma" que os voos)** — o app **não** chama o OpenWeather direto nem guarda chave. Um serviço Cloud Run próprio, **`trip-control-weather`** (`https://trip-control-weather-655957581949.southamerica-east1.run.app`, código em `backend/weather-proxy/`, publicado pelo usuário em 2026-12-26), tem duas rotas finas, que só repassam a chamada acrescentando a chave (guardada no servidor) e os parâmetros fixos:
   - `GET {WEATHER_BASE_URL}/weather/geo?q=<cidade[,estado][,país]>` → repassa para `https://api.openweathermap.org/geo/1.0/direct?q=…&limit=1&appid=<chave>` e devolve o JSON original;
   - `GET {WEATHER_BASE_URL}/weather/forecast?lat=<lat>&lon=<lon>` → repassa para `https://api.openweathermap.org/data/2.5/forecast?lat=…&lon=…&units=metric&lang=pt_br&appid=<chave>` e devolve o JSON original;
   - erros do OpenWeather repassados com o mesmo código HTTP (401/404/429/5xx).
   Toda a lógica fica no app (testável aqui): `WeatherClient` (mesmo padrão `HttpURLConnection` de `CloudRunFlightProvider`, com a URL do serviço de clima como constante) faz a geocodificação com `q = cidade[,estado][,código do país]`, `limit=1`; resultado guardado no DataStore por chave normalizada cidade|estado|país (não repete a consulta). Previsão com `lat, lon, units=metric, lang=pt_br`; filtra os intervalos de 3h cujo horário local (`dt + city.timezone`) cai no dia da viagem; `{temp}` = máxima arredondada; `{condição}` = intervalo mais próximo das 12h locais, mapeado por `weather[0].id` conforme a tabela da especificação. Timeout 10s (conexão e leitura). Qualquer falha (rota ainda não publicada, sem internet, 401/429/5xx, cidade não encontrada, JSON inválido, nenhum intervalo do dia) → texto sem clima. A falha nunca impede a notificação.
4. **Textos** (`strings.xml` pt/en/es): título "Lembrete de viagem"; corpo com e sem clima; `plurals` para grau ("1 grau"/"%d graus"; EN "degree/degrees"; ES "grado/grados"); condições traduzidas (EN: thunderstorms, drizzle, rain, snow, low visibility, clear sky, partly cloudy sky, cloudy sky; ES: tormentas, llovizna, lluvia, nieve, baja visibilidad, cielo despejado, cielo parcialmente nublado, cielo nublado). Viagem com cidade em branco → "Sua viagem é amanhã." (+ clima não consultado). Canal próprio "Lembretes de viagem" / "Trip reminders" / "Recordatorios de viaje".
5. **Chave** — fica **só no backend** (variável de ambiente/segredo do Cloud Run, configurada pelo usuário). Nada de `OPENWEATHER_API_KEY` no app, em `local.properties` ou no `BuildConfig`. Chave guardada no Secret Manager (`openweather-api-key`), lida pelo serviço via `--set-secrets`. Se o serviço falhar, o app usa o texto sem clima.
6. **Permissão** — reaproveita o pedido de POST_NOTIFICATIONS já feito na Home; recusada → o worker não notifica (sem crash) e nada mais é pedido.
7. **Atribuição** — linha "Previsão do tempo: OpenWeather (openweathermap.org)" na tela Licenças de código aberto (seção Sobre), com a licença dos dados (CC BY-SA 4.0).
8. **Debug** — receiver declarado só em `src/debug`: `adb shell am broadcast -a com.dantweet.loungeflightcontrol.DEBUG_TRIP_REMINDER -p com.dantweet.loungeflightcontrol` dispara na hora o lembrete da próxima viagem (`--es travelId <id>` escolhe outra), ignorando a janela da véspera; receiver protegido por `android.permission.DUMP`.
9. **Testes unitários** — 18h da véspera (inclusive 1º do mês e 1º de janeiro), viagem sem voo, cadastro após as 18h, disparo atrasado (dentro/fora da véspera), filtro do dia no fuso da cidade (inclusive fuso negativo), máxima arredondada, mapeamento de todas as faixas de condição, texto sem clima (sem chave / erro / sem intervalos), sem duplicidade.

**Pontos de atenção:**
- **Serviço de clima publicado e testado (2026-12-26):** `/weather/geo?q=Lisboa,PT` e `/weather/forecast?lat=38.72&lon=-9.14` responderam 200 com o JSON do OpenWeather. Serviço aberto (`--allow-unauthenticated`, `--max-instances 2`): herda a falta de autenticação do SEC-001 (terceiros podem consumir a cota via a URL), mas a chave nunca sai do servidor e pode ser trocada sem nova versão do app.
- **Privacidade:** a cidade (e as coordenadas) da viagem passam a ser enviadas ao OpenWeather. Precisa constar na política de privacidade e no formulário de Segurança dos dados da Play Store (ação do desenvolvedor, fora do código).
- O texto de clima usa a previsão de 5 dias/3h; consultada às 18h da véspera, cobre o dia inteiro da viagem.

**Decisão do usuário:** clima "da mesma forma" que os voos — via backend Cloud Run, sem chave no app. Serviço `trip-control-weather` criado e publicado pelo usuário. **Plano aprovado** (2026-12-26).

## Rodada 04 (implementada na 3.3.83; base: 3.3.82)

### 1. Nova sala VIP nas salas padrão

**Pedido:** incluir uma nova sala VIP nas salas padrão; informações coletadas uma a uma com o usuário.

**Funcionamento atual:** as salas padrão (119 hoje) vêm de `assets/lounges_seed.json`, com os programas de acesso em `lounge_programs_seed.json` e as comodidades em `lounge_amenities_seed.json`. O `DatabaseSeeder.seedLoungesIfNeeded()` sincroniza o catálogo quando a versão do seed sobe, preservando o que o usuário personalizou (favorita, avaliação, regras de acesso, observações).

**Dados da sala:**

| Campo | Valor |
|---|---|
| Aeroporto (IATA) | GRU — Guarulhos (já tem 9 salas padrão) |
| Nome | Nubank Ultravioleta Lounge (não existe no seed hoje) |
| Cidade / País | São Paulo / Brasil (padrão das outras salas de GRU) |
| Classificação (Nacional/Internacional) | Internacional |
| Terminal | T3 (mesmo formato das salas W Premium The Pier e Nomad) |
| Horário | 06:00–23:00 (informado: "06 às 23h"; gravado no formato da sala Bradesco T2 de GRU) |
| Localização física | Próximo ao portão 329 (mesma área da W Premium The Pier, portões 327/328) |
| Programas de acesso | **Nubank Lounge** — programa novo (não existe entre os 7 programas padrão) |
| Comodidades | Wi-Fi (`wifi`), Refeições (`food`), Bar (`bar`), Café (`coffee`), Trabalho (`business`); Silencioso (`quiet`, para "área de descanso"), Área infantil (`kids`, comodidade nova) |

**Programa novo "Nubank Lounge":**
- Entrada nova em `SeedData.programs`: id `nubank_lounge`, nome "Nubank Lounge", sigla `NU`, cor roxo Nubank `#820AD1` (confirmado pelo usuário).
- Ponto de atenção encontrado no código: os programas padrão só são inseridos na **primeira** abertura do app (`seedProgramsIfNeeded`); a sincronização por versão (`syncDefaultProgramNamesIfNeeded`) só renomeia programas que já existem. Quem já usa o app **não receberia** o programa novo, e o vínculo sala↔programa falharia pela chave estrangeira, travando toda a sincronização de salas. Proposta: a sincronização de programas passa a **inserir os programas padrão que faltam** (só por id; nunca mexe em programa existente nem nos criados pelo usuário) e `CURRENT_PROGRAM_SEED_VERSION` sobe de 1 para 2, antes da sincronização das salas (ordem já é essa em `seedIfNeeded`).
- Caso-limite: se o usuário já criou por conta própria um programa chamado "Nubank Lounge", os dois vão coexistir (ids diferentes); não há fusão automática.

**Comodidades:**
- "Área de descanso" → **Silencioso** (confirmado pelo usuário).
- O app tem 7 comodidades fixas (`SalaEditUiState.AMENITY_CATALOG`; rótulos e ícones em `AppIcons.amenity/amenityLabel`): Wi-Fi, Refeições, Bar, Ducha, Silencioso, Café, Trabalho. "Área de descanso" não existe com esse nome; a mais próxima é **Silencioso** (`quiet`, ícone de fone de ouvido; EN "Quiet zone").
- "Área infantil" não existe — **será criada** (confirmado pelo usuário): novo tipo `kids`, rótulo "Área infantil" / "Kids area" / "Área infantil", ícone `Icons.Rounded.ChildCare`, incluída no catálogo da tela de edição de salas (passa a aparecer como opção para qualquer sala, inclusive as criadas pelo usuário). Sem mudança de banco (a comodidade é texto livre em `AmenityEntity.tipo`).

**Proposta:** nova entrada nos três JSONs de seed com id `seed_gru_nubank_ultravioleta_t3`, versão do seed de salas +1 para a sala chegar a quem já tem o app instalado; programa padrão novo Nubank Lounge (com a inserção dos programas padrão que faltam); comodidade nova Área infantil (PT/EN/ES). Testes conferem a sala, o programa (inclusive numa instalação existente) e as comodidades. O que não muda: as outras 119 salas, os 7 programas atuais e os dados personalizados pelo usuário.

**Decisão do usuário:** aprovado — dados coletados um a um e confirmados (horário gravado como 06:00–23:00; NU/#820AD1; descanso = Silencioso; criar Área infantil).

### 2. Mais 7 salas VIP nas salas padrão

**Pedido:** incluir mais 7 salas, com os dados levantados pelo usuário em outro chat (fontes citadas lá: sites oficiais dos aeroportos/bancos/salas, DragonPass, Melhores Destinos, Passageiro de Primeira etc.).

**Conferência:** nenhuma das 7 existe hoje no seed (comparado com as salas de FOR, GRU, CGH, SDU, SJP e SSA). SJP não tinha sala nenhuma.

**Regras propostas para os dados incertos:**
- Programa ou comodidade marcados "NÃO SEI" ou com fontes divergentes **ficam de fora** (só entra o que foi confirmado); o usuário pode completar depois na edição da sala.
- Horário divergente: vale a fonte oficial/mais recente (Harmony: site oficial; Zenith: DragonPass).
- Programas e comodidades fora das listas (Visa Airport Companion, acesso avulso, C6, SisPrime, Day Use, sala de reunião, degustação etc.) ficam de fora — exceto os programas de banco, ver pergunta abaixo.

| # | Sala | Aeroporto | Classif. | Terminal | Horário | Localização física | Programas | Comodidades |
|---|---|---|---|---|---|---|---|---|
| 2a | Inter Lounge | FOR — Fortaleza | Nacional | Terminal 1 Doméstico | 06:00–22:00 | Sala de embarque doméstico, em frente ao portão 12 | Inter (programa novo) | Wi-Fi, Refeições, Bar, Café, Trabalho, Silencioso, Ducha, Área infantil |
| 2b | Casa BB | GRU — São Paulo | Internacional | T3 | 24h | Área de embarque internacional, mezanino, acesso em frente ao Duty Free | Banco do Brasil (programa novo) | Wi-Fi, Refeições, Bar, Trabalho, Silencioso _(Ducha fora: fechada para obra, sem data)_ |
| 2c | W Premium Lounge Congonhas | CGH — São Paulo | Nacional | Doméstico | 04:00–23:00 | Mezanino, antes da segurança, à esquerda das escadas rolantes que levam ao raio-x | Dragon Pass | Wi-Fi, Refeições, Bar, Trabalho |
| 2d | Sala Pedra Preta (Itaú) | GRU — São Paulo | Internacional | T3 | 24h | Área internacional, após a segurança e o controle de passaportes | Itaú (programa novo) | Wi-Fi, Refeições, Bar, Trabalho, Silencioso, Ducha, Área infantil |
| 2e | Harmony Lounge Santos Dumont | SDU — Rio de Janeiro | Nacional | Doméstico | 05:30–21:00 | 1º pavimento, lado direito, antes da inspeção de segurança | Dragon Pass | Wi-Fi, Refeições, Bar, Café, Trabalho, Silencioso |
| 2f | Zenith VIP Lounge | SJP — São José do Rio Preto | Nacional | Terminal principal | 06:00–22:00 | Térreo, área pública, antes da segurança, em frente aos balcões de check-in, à esquerda | Dragon Pass | Refeições, Trabalho, Silencioso |
| 2g | Amaní Lounge | SSA — Salvador | Nacional _(proposta)_ | Pós-embarque | 08:00–00:00 | 1º piso, após a inspeção de segurança, sentido portões 18 a 26 | Dragon Pass | Refeições, Bar, Café, Trabalho, Silencioso, Ducha |

- País de todas: Brasil. Terminal e cidade escritos no mesmo formato das salas já existentes do aeroporto.
- 2g: classificação veio "NÃO SEI"; proposta **Nacional**, porque fica no mesmo corredor (portões 18–26) da Ambaar Club Área de Embarque, já cadastrada como Nacional. Ducha entra (existe, mesmo sendo paga à parte). Programa: **somente Dragon Pass** (confirmado pelo usuário).
- IDs no padrão do seed: `seed_for_inter_lounge`, `seed_gru_casa_bb_t3`, `seed_cgh_w_premium_lounge_congonhas`, `seed_gru_pedra_preta_itau_t3`, `seed_sdu_harmony_lounge`, `seed_sjp_zenith_vip_lounge`, `seed_ssa_amani_lounge`.

**Programas de banco:** 2a, 2b e 2d só dão acesso por programa do próprio banco, que não existe no app. Proposta, no mesmo molde do Nubank Lounge (item 1): três programas padrão novos — **Inter** (`IN`, laranja `#FF7A00`), **Banco do Brasil** (`BB`, amarelo `#F9DD16`) e **Itaú** (`IT`, laranja `#EC7000`). Ids `inter`, `banco_do_brasil`, `itau`; entram pela mesma inserção de programas padrão que faltam do item 1 (`CURRENT_PROGRAM_SEED_VERSION` 1 → 2, uma única vez para os 4 programas novos).

**Decisão do usuário:** aprovado — criar os três programas (Inter, Banco do Brasil, Itaú) como proposto. Regras para dados incertos e classificação Nacional da Amaní aceitas sem objeção.

## Rodada 03 (implementada na 3.3.82; base: 3.3.81)

### 1. Outros Aplicativos: incluir Katuco

**Pedido:** incluir o app Katuco (`app.katuco`) na tela Outros Aplicativos, com a legenda "Aprenda de forma divertida com inteligência artificial, jogos interativos e desafios educativos." e o logo enviado (rosto de bichinho laranja, orelhas pontudas, olhos grandes, focinho com narinas, fundo roxo).

**Funcionamento atual:** `OtherApps.all = listOf(Split2U)` em `ui/screens/other_apps/OtherApps.kt`; cada app vira um `GroupedCard`/`RowItem` (ícone de uma cor no círculo `surfaceVariant` com tint `primary`, nome, legenda, chevron). Toque abre `market://details?id=<pacote>`, com fallback https da Play Store. A legenda não tem limite de linhas.

**Proposta:**
- Lista passa a ser `listOf(Split2U, Katuco)` — Katuco **depois** do Split2U.
- Link: `market://details?id=app.katuco`, fallback `https://play.google.com/store/apps/details?id=app.katuco`.
- Legendas:

| PT | EN | ES |
|---|---|---|
| Aprenda de forma divertida com inteligência artificial, jogos interativos e desafios educativos. | Learn the fun way with artificial intelligence, interactive games and educational challenges. | Aprende de forma divertida con inteligencia artificial, juegos interactivos y desafíos educativos. |

  A legenda é mais longa que a do Split2U e deve ocupar 2–3 linhas no celular; fica como está (sem cortar), igual ao comportamento atual.
- **Ícone no padrão do app:** novo vector drawable de uma cor `ic_app_katuco`: silhueta da cabeça com as duas orelhas; olhos e focinho recortados (evenOdd), com o interior das orelhas e o focinho em ~60% de opacidade para manter a leitura do rosto, mesmo recurso usado no Split2U. Sem o laranja/roxo originais; segue tema claro/escuro e cor de destaque.
- Teste: `OtherAppsRobolectricTest` passa a conferir 2 apps, o pacote/links do Katuco e o render claro/escuro com as duas linhas.
- O que não muda: Split2U, posição da caixinha em Configurações, fluxo do deep link.

**Decisão do usuário:** aprovado — legenda inteira, pode ocupar mais linhas; visual uniforme entre os apps (ver item 5).

### 2. Outros Aplicativos: incluir desconecta

**Pedido:** incluir o app desconecta (`dantweet.desconecta`) com a legenda "Bloqueie a internet só dos apps que você escolher, sem root." e o logo enviado (plugue e tomada desconectados, na diagonal, em verde-petróleo).

**Funcionamento atual:** igual ao item 1 (lista fixa em `OtherApps.all`, um `RowItem` por app, deep link `market://` com fallback https).

**Proposta:**
- Lista passa a ser `listOf(Split2U, Katuco, Desconecta)` — desconecta por último.
- Link: `market://details?id=dantweet.desconecta`, fallback `https://play.google.com/store/apps/details?id=dantweet.desconecta`.
- Nome exibido: "desconecta" (minúsculo, como enviado) — **a confirmar**.
- Legendas:

| PT | EN | ES |
|---|---|---|
| Bloqueie a internet só dos apps que você escolher, sem root. | Block internet access only for the apps you choose, no root needed. | Bloquea internet solo en las apps que elijas, sin root. |

- **Ícone no padrão do app:** o logo original já é de uma cor; vira o vector drawable `ic_app_desconecta` (dois blocos arredondados na diagonal, um com os dois pinos e o cabo, outro com o cabo), sem o verde-petróleo, com tint `primary` no círculo `surfaceVariant`. Segue tema e cor de destaque.
- Teste: `OtherAppsRobolectricTest` confere o terceiro app, pacote/links e o render.
- O que não muda: Split2U, Katuco, posição da caixinha em Configurações, fluxo do deep link.

**Decisão do usuário:** aprovado — nome exibido em minúsculo: "desconecta".

### 3. Outros Aplicativos: ordem alfabética

**Pedido:** "Ordenar esses apps sem ordem alfabetica." — entendido como **em** ordem alfabética (a confirmar).

**Funcionamento atual:** a tela mostra os apps na ordem em que estão escritos em `OtherApps.all` (hoje só Split2U).

**Proposta:**
- A tela ordena a lista pelo nome exibido, sem diferenciar maiúsculas/minúsculas e acentos (`Collator` do idioma do aparelho), em vez de depender da ordem do código. Apps incluídos no futuro entram automaticamente no lugar certo.
- Resultado com os três apps: **desconecta → Katuco → Split2U**. Isso substitui a posição proposta nos itens 1 e 2 ("depois do Split2U" / "por último").
- Teste: `OtherAppsRobolectricTest` confere a ordem exibida.
- O que não muda: conteúdo de cada linha e o deep link.

**Decisão do usuário:** aprovado — ordem alfabética (desconecta → Katuco → Sossego → Split2U).

### 4. Outros Aplicativos: incluir Sossego

**Pedido:** incluir o app Sossego (`app.sossego.filtro`) com a legenda "Bloqueie chamadas indesejadas com regras personalizadas e mantenha sua privacidade." e o logo enviado (escudo em contorno com três barras verticais de alturas diferentes dentro, em degradê verde-água/azul).

**Funcionamento atual:** igual ao item 1.

**Proposta:**
- Entra na lista; com a ordem alfabética do item 3, a tela fica **desconecta → Katuco → Sossego → Split2U**.
- Link: `market://details?id=app.sossego.filtro`, fallback `https://play.google.com/store/apps/details?id=app.sossego.filtro`.
- Legendas:

| PT | EN | ES |
|---|---|---|
| Bloqueie chamadas indesejadas com regras personalizadas e mantenha sua privacidade. | Block unwanted calls with custom rules and keep your privacy. | Bloquea llamadas no deseadas con reglas personalizadas y mantén tu privacidad. |

  Legenda de 2 linhas no celular, como a do Katuco.
- **Ícone no padrão do app:** vector drawable de uma cor `ic_app_sossego` — escudo só em contorno (traço arredondado) com as três barras arredondadas dentro (a do meio mais alta), sem degradê nem brilho; tint `primary` no círculo `surfaceVariant`.
- Teste: `OtherAppsRobolectricTest` confere o app, pacote/links, posição na ordem e o render.
- O que não muda: demais apps, posição da caixinha em Configurações, fluxo do deep link.

**Decisão do usuário:** aprovado — legenda inteira, pode ocupar mais linhas; visual uniforme (ver item 5).

### 5. Outros Aplicativos: visual uniforme

**Pedido:** as legendas podem ocupar mais linhas, mas "cuide pra ficar uniforme todos os ícones e todas as legendas e as caixas que estão dentro".

**Funcionamento atual:** `OtherAppsScreen` desenha um `GroupedCard` por app com `RowItem`; a altura de cada caixa acompanha o tamanho da legenda (Split2U: 1–2 linhas; Katuco/Sossego: 2–3), então as caixas ficariam com alturas diferentes. Ícone 18 dp no círculo de 36 dp; nome em `settingsLabel`, legenda em `settingsSub`.

**Proposta:**
- **Caixas:** todas com a mesma altura — a legenda de cada app reserva o mesmo número de linhas da maior legenda (via parâmetro opcional de linhas mínimas no `RowItem`, padrão inalterado para o resto das Configurações). Ícone e chevron centralizados verticalmente; mesmo espaçamento entre caixas.
- **Ícones:** os quatro vetores (Split2U, Katuco, desconecta, Sossego) no mesmo viewport e com a mesma "massa visual" — ocupando a mesma área útil (~80% do quadro), centralizados, mesma cor `primary` e mesmo recurso de 60% de opacidade só onde for necessário para leitura. Mesmo tamanho 18 dp no círculo de 36 dp.
- **Legendas:** mesmo estilo (`settingsSub`), mesmo alinhamento à esquerda, sem corte (sem reticências), terminando com ponto final em todos os idiomas.
- Verificação: render claro/escuro da tela com os quatro apps (`app/build/other-apps-render/`) conferido visualmente; teste confere que as quatro linhas têm a mesma altura.
- O que não muda: as demais telas de Configurações.

**Decisão do usuário:** aprovado (pedido direto do usuário).

## Rodada 02 (implementada na 3.3.81; base: 3.3.80)

### 1. Configurações: "Outros Aplicativos"

**Pedido:** abaixo da seção Sobre, uma caixinha igual às outras escrita "Outros Aplicativos". Ao tocar, abre uma tela com cada aplicativo indicado numa caixinha no mesmo modelo; tocando no app, um deep link leva para a Play Store.

**Funcionamento atual:** `SettingsScreen.kt` — seção Sobre com um `GroupedCard` (Licenças de código aberto, Estatísticas para nerds) e, abaixo, o cartão informativo "Trip Control / vX.Y.Z / © 2026 Daniel Poiares". Cada linha é um `RowItem(icon, label, onClick, trailing = Chevron())`. Telas de Licenças e Estatísticas usam `AppTopBar(onBack)`.

**Proposta:**
- Configurações: novo `GroupedCard` com um `RowItem` "Outros Aplicativos" (ícone de grade de apps, chevron), **entre** o grupo Licenças/Estatísticas e o cartão "Trip Control vX.Y.Z" — a versão continua sendo o último bloco da tela (rodapé/assinatura). Recomendação dada ao usuário; posição ainda a confirmar.
- Nova tela "Outros Aplicativos" (rota própria, `AppTopBar` com voltar, mesmo padrão de Licenças): uma lista de `GroupedCard`/`RowItem`, um por app, com nome, descrição curta de uma linha e chevron. Lista fixa no código (não depende de internet).
- Toque: abre `market://details?id=<pacote>` (app da Play Store). Se o aparelho não tiver Play Store, abre `https://play.google.com/store/apps/details?id=<pacote>` no navegador. Sem permissão nova e sem `<queries>` no manifesto.
- Textos PT/EN/ES: "Outros Aplicativos" / "Other apps" / "Otras aplicaciones"; descrições de cada app nos 3 idiomas.
- O que não muda: as demais seções e o cartão de versão continuam como estão.

**Apps da lista (informados pelo usuário):**

| App | Pacote | Legenda PT | EN | ES |
|---|---|---|---|---|
| Split2U | `com.split2u.app` | Divida despesas em grupo e saiba quem deve a quem. | Split group expenses and see who owes whom. | Divide gastos en grupo y descubre quién le debe a quién. |

- Link: `market://details?id=com.split2u.app`, com fallback `https://play.google.com/store/apps/details?id=com.split2u.app`.
- **Ícone "no padrão do app":** o logo do Split2U (meia-lua cheia à esquerda + meia-lua com furo à direita) redesenhado como vector drawable de uma cor (`ic_app_split2u`), dentro do mesmo círculo `surfaceVariant` com tint `primary` das outras linhas das Configurações — e não o PNG azul original. A metade direita leva ~60% de opacidade para manter a leitura de "duas partes" do logo original. Segue o tema (claro/escuro) e a cor de destaque escolhida.
- Linha: nome em `settingsLabel`, legenda em `settingsSub` (até 2 linhas), chevron à direita — igual à linha "Pessoas / Cadastrar, editar e inativar pessoas".

**Decisão do usuário:** aprovado — lista com Split2U, legenda e ícone acima. Posição: antes da caixinha da versão (recomendação; o usuário seguiu enviando os dados sem objeção — confirmar no relatório).

---

## Rodada 01 (implementada na 3.3.80)

Rodada registrada originalmente em `temp/ajustes.md`; resumo trazido para cá ao adotar este arquivo.

1. **Viagens: contador abaixo do título.** "xx viagens registradas" (total cadastrado, sem filtro de busca; some com zero viagens). — Decisão: aprovado.
2. **Home: card de Viagens conta só as ativas** (em andamento + futuras, `endDate >= hoje`). — Decisão: aprovado.
3. **Home: os 4 cards de números com o mesmo tamanho** (mesma largura e altura). — Decisão: aprovado.
4. **Home: rótulos curtos** "Viagens" e "Voos" (sem "ativos"). — Decisão: aprovado.

Rodadas anteriores (retrospectiva do ano, empates etc.) estão no `CHANGELOG.md`.
