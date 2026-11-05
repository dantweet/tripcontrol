# AUDITORIA COMPLETA DE SEGURANÇA — TRIP CONTROL ANDROID

**Data:** 2026-10-18
**Versão auditada:** v3.3.55 (`versionCode` 159), commit `83eb1f7` ("release: v3.3.55"), árvore de trabalho limpa exceto pela pasta não rastreada `.git_backup_antes_reinicializacao/` (fora do escopo — resíduo de uma tarefa de reconfiguração de Git anterior, não código do app).
**Modo:** Somente leitura. Nenhum arquivo de código, configuração, dependência ou versão foi alterado durante esta auditoria. Nenhum APK/AAB foi gerado. Nenhum commit/push foi feito. Nenhum teste automatizado ou manual foi executado.
**Relação com auditoria anterior:** o projeto já tinha uma auditoria de segurança completa registrada em `KNOWN_ISSUES.md`, seção 5 (datada de 2026-08-31, reverificada em v3.3.14). Esta auditoria **reverifica cada achado anterior contra o código atual** (v3.3.14 → v3.3.55, ~7 ciclos de versão de distância) e adiciona achados novos cobertos pelo escopo mais amplo solicitado agora (componentes exportados, deep links, FileProvider/SAF, Lock de backup em nuvem, arquivos de credenciais fora da árvore de código, configuração de assinatura). IDs usam o prefixo `AUD-0XX` nesta auditoria; cada achado cruzado com um `SEC-0XX` anterior cita o ID antigo explicitamente.

---

## Addendum — Correções implementadas (2026-10-19, v3.3.56)

Este relatório original (2026-10-18) foi **diagnóstico, somente leitura** — nenhuma correção foi aplicada na ocasião. Uma rodada de implementação subsequente (2026-10-19, v3.3.56/`versionCode` 160) corrigiu os itens abaixo. O corpo do relatório abaixo desta nota foi deixado **intacto, como registro histórico do estado em 2026-10-18** — não foi reescrito para refletir as correções. Status final de cada achado:

| Achado | Status após v3.3.56 |
|---|---|
| **AUD-001** (credenciais OAuth em worktrees órfãs) | **Resolvido no sistema de arquivos local** — os dois diretórios de worktree e seus 6 arquivos foram excluídos, após confirmar que não eram worktrees ativas e que nada ali era mais novo que a árvore principal. Nenhum dos dois estava rastreado por nenhum histórico Git disponível (verificado). Pendência externa: impossível confirmar/desfazer qualquer cópia feita desses arquivos antes da exclusão; rotação do client secret "Web" no Google Cloud Console é uma decisão externa, não executada. |
| **AUD-002**/SEC-001 (Cloud Run sem autenticação) | **Não corrigido** — depende de mudança no backend, fora deste repositório. |
| **AUD-003**/SEC-002 (chave RapidAPI no `BuildConfig`) | **Resolvido no código** — bloco removido de `build.gradle.kts`. Rotação da chave na RapidAPI é ação externa pendente. |
| **AUD-004**/SEC-003 (backup sem verificação de integridade) | **Parcialmente corrigido** — `contentChecksum` (SHA-256, sem chave) adicionado a `BackupData`; detecta corrupção/edição casual, não substitui uma assinatura criptográfica real. |
| **AUD-005**/SEC-004 (`allowBackup` com dados completos) | **Resolvido** — `allowBackup="false"`, regras de extração removidas. |
| **AUD-006** (deep link sem confirmação) | Sem alteração — aceito como está (informativo, sem ação obrigatória no modelo de ameaça atual). |
| **AUD-007** (Lock de backup só no cliente) | Sem alteração — aceito como está (o recurso nunca foi desenhado como controle de segurança). |
| **AUD-008**/SEC-006 (e-mail logado) | **Resolvido** — `Log.i` não interpola mais o e-mail. |
| **AUD-009**/SEC-007 (sem certificate pinning) | Sem alteração — risco de implementação apressada (quebrar conectividade) supera o benefício hoje. |
| **AUD-010**/SEC-008 (sem Play Integrity) | Sem alteração — aceitável dado o valor dos dados em jogo. |
| **AUD-011**/SEC-009 (nomes de campo no binário) | Sem alteração — limitação inerente à arquitetura de serialização. |
| **AUD-012**/SEC-010 (dependências) | Sem alteração de versões — nenhuma CVE confirmada que exigisse atualização. |
| **AUD-013** (fallback silencioso para keystore de Debug) | **Resolvido** — build de Release falha explicitamente sem `KEYSTORE_PATH` válido. |

Detalhamento completo da implementação, testes e artefatos gerados: ver o relatório da tarefa de correção (resposta ao prompt "AUDITORIA E CORREÇÃO COMPLETA DE SEGURANÇA — TRIP CONTROL", 2026-10-19) e `KNOWN_ISSUES.md` seção 5.8.

---

## A. Resumo Executivo

**Escopo efetivamente analisado:** código-fonte completo em `app/src/main/java` (Kotlin/Compose/Room/Hilt), `AndroidManifest.xml`, `app/build.gradle.kts`, `settings.gradle.kts`, `proguard-rules.pro`, `local.properties` (nomes de chave apenas, nunca valores), regras de extração/backup Android (`res/xml/*.xml`), e a árvore de trabalho do projeto fora do módulo `app` (pastas `Dados/`, `.claude/worktrees/`) na medida em que continham material relevante a credenciais. **Não foi possível auditar** o código do backend Cloud Run (`lounge-flight-control-api`) — está fora deste repositório; toda conclusão sobre ele é inferida do comportamento observável a partir do cliente Android.

**Principais riscos identificados** (por ordem de severidade):
1. Arquivos de credencial OAuth do Google (tipos Android/Upload/Web) em texto puro, não removidos, dentro de dois diretórios de worktree órfãos do Git — um deles corresponde ao Web Client ID que o app usa para "Sign in with Google" (**AUD-001**, nova).
2. Backend próprio de consulta de voos sem qualquer autenticação do cliente (**AUD-002** = SEC-001, reconfirmada sem alteração).
3. Chave RapidAPI real ainda compilada em `BuildConfig` de todo build, Debug e Release (**AUD-003** = SEC-002, reconfirmada sem alteração).
4. Backup local/nuvem (JSON) sem assinatura/checksum, aceitando qualquer arquivo estruturalmente válido (**AUD-004** = SEC-003, reconfirmada sem alteração).
5. `allowBackup="true"` com banco Room e DataStore completos nas regras de extração do Android (**AUD-005** = SEC-004, reconfirmada sem alteração).

**Categorias de dados que podem estar expostas:** dados de viagens/itinerários, voos, despesas/valores financeiros (nunca PAN completo de cartão — só últimos 4 dígitos), dados de viajantes/contatos, e-mail da conta Google conectada (via log e via backup), e, no achado mais sério desta rodada, potencialmente um segredo OAuth de aplicação Web do próprio desenvolvedor (não um dado de usuário).

**Quantidade de achados por gravidade** (ver seção C para a tabela completa): 1 Alta (nova) + 2 Alta (reconfirmadas) + 2 Média (reconfirmadas) + 1 Baixa/Média (nova) + 1 Baixa (reconfirmada) + 1 Informativa/Baixa (nova) + 5 Informativas (reconfirmadas/expandidas).

**Principais limitações desta auditoria:** sem acesso ao código do backend Cloud Run; sem acesso a uma base de CVEs ao vivo para as dependências; não foi possível confirmar o conteúdo exato dos arquivos de credencial OAuth encontrados (ver AUD-001) sem violar a regra de não exibir segredos — a classificação do achado é baseada no formato documentado publicamente pelo Google para esse tipo de arquivo, não na leitura do conteúdo real.

**Avaliação geral de risco:** o Trip Control continua sendo, no desenho do próprio app, um aplicativo *offline-first*, mono-usuário, sem conta própria e sem dado financeiro real armazenado — o que limita o impacto prático da maioria dos achados a cenários que já pressupõem acesso físico ao aparelho ou engenharia reversa do APK. O achado novo mais sério (AUD-001) é different: ele não expõe dado de usuário nenhum, mas **pode expor um segredo do próprio desenvolvedor** (client secret OAuth) se o arquivo correspondente realmente contiver esse campo — o que não foi confirmado por este relatório sem abrir o conteúdo. Esta avaliação não declara o app "seguro" de forma geral — apenas resume os achados verificados dentro do escopo acessível.

---

## B. Inventário da Superfície de Ataque

| Componente | Dados manipulados | Superfície de ataque | Controles identificados | Riscos |
|---|---|---|---|---|
| `MainActivity` (`exported="true"`) | Nenhum dado é lido do Intent externo além do deep link em si | `android.intent.action.MAIN`/LAUNCHER + 3 deep links customizados (`loungeflightcontrol://home`, `.../flights`, `.../travel/{tripId}`) | `exported` explícito (obrigatório desde API 31); navegação via `NavController.handleDeepLink()`, roteada só para 3 destinos fixos declarados | Qualquer app/Intent externo pode abrir a tela de detalhe de uma viagem específica sabendo seu `tripId` (string, presumivelmente UUID — não confirmado gerador exato) sem nenhuma confirmação prévia do usuário (AUD-006) |
| `BootReceiver` (`exported="true"`) | Nenhum — só reagenda alarmes de voo já salvos localmente | `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED` | Ambas as ações são broadcasts protegidos do sistema — apps de terceiros não conseguem forjá-las; `exported` é tecnicamente obrigatório para recebê-las | Nenhum identificado |
| `FlightAlarmReceiver` (`exported="false"`) | IDs de voo/viagem para disparar notificação local | Só acionável pelo próprio app via `AlarmManager` | `exported="false"` — inacessível a outros apps | Nenhum identificado |
| `androidx.startup.InitializationProvider` (`exported="false"`) | Nenhum dado do usuário — só inicialização do WorkManager | Nenhuma externa | `exported="false"` | Nenhum identificado |
| `CloudRunFlightProvider` (rede) | Código de companhia aérea, número de voo, data — nenhum dado pessoal | `GET https://lounge-flight-control-api-*.run.app/flight?...` sem autenticação | HTTPS; rate limit citado no lado do servidor (não verificável do cliente) | Backend do próprio desenvolvedor abusável por qualquer cliente que conheça a URL (AUD-002) |
| `DriveBackupService` (rede) | Backup JSON completo do usuário (viagens, despesas, cartões — últimos 4 dígitos, viajantes) | `https://www.googleapis.com/drive/v3/files` e `/upload/...`, escopo `drive.appdata` | HTTPS; `Authorization: Bearer <token>` obtido via `AuthorizationClient`, nunca persistido; escopo restrito à pasta oculta do próprio app | Nenhuma verificação de posse do "Lock" do lado do servidor — é só uma propriedade de arquivo, não uma ACL (AUD-007) |
| `GoogleAuthManager` (Credential Manager + AuthorizationClient) | E-mail da conta Google; token de acesso Drive (em memória, nunca persistido) | UI de sistema do Google (Credential Manager/Play Services) | Fluxo oficial do Google; nenhum token persistido em disco | E-mail logado em `Log.i` em build Release (AUD-008 = SEC-006) |
| `BackupManager` (local, via SAF) | Todo o banco Room serializado como JSON | `Intent.ACTION_CREATE_DOCUMENT`/`ACTION_OPEN_DOCUMENT` (Storage Access Framework) — URIs `content://` do picker do sistema, nunca `file://` próprios | SAF elimina path traversal (confirmado: nenhuma montagem manual de caminho de arquivo) | Nenhuma verificação de integridade/origem do arquivo importado (AUD-004 = SEC-003) |
| Android Auto Backup / Device Transfer | Banco Room completo (`salas_vip.db`) + todas as SharedPreferences + todo o DataStore | Backup do próprio SO Android (nuvem do Google ou `adb backup`/transferência de aparelho) | `allowBackup="true"` + regras de extração explícitas | Dados completos do usuário inclusos sem filtro granular (AUD-005 = SEC-004) |
| `InAppUpdateChecker` (Play Core) | Nenhum dado do usuário | API oficial do Play Core (`AppUpdateManager`) | Biblioteca oficial Google, versão 2.1.0 — bem posterior à faixa afetada pela CVE-2020-8913 (`<1.9.1`) | Nenhum identificado |
| Diretórios de worktree órfãos (`​.claude/worktrees/agent-*/Dados/`) | 3 arquivos de credencial OAuth do Google (tipos Android, Upload, Web) + 3 `.txt` descritivos | Acesso ao sistema de arquivos local da máquina de desenvolvimento (não ao app instalado) | Ignorados pelo `.gitignore` (regra `.claude/worktrees/`); confirmado não rastreados pelo Git atual | Arquivos sensíveis fora de qualquer cofre de segredos, sobrevivendo indefinidamente em diretórios esquecidos (AUD-001) |

---

## C. Resumo Quantitativo

| Severidade | Confirmadas (novas) | Confirmadas (reconfirmadas de auditoria anterior) | Potenciais/condicionais | Preventivas/informativas |
|---|---|---|---|---|
| Crítica | 0 | 0 | 0 | 0 |
| Alta | 1 (AUD-001) | 2 (AUD-002=SEC-001, AUD-003=SEC-002) | 0 | 0 |
| Média | 0 | 2 (AUD-004=SEC-003, AUD-005=SEC-004) | 0 | 0 |
| Baixa | 0 | 1 (AUD-008=SEC-006) | 1 (AUD-007) | 0 |
| Informativa | 0 | 0 | 1 (AUD-006) | 5 (AUD-009…AUD-013) |

**Áreas verificadas sem achado** (ver seção G): WebView, SQL injection, `TrustManager`/`HostnameVerifier` customizado, cleartext traffic, `PendingIntent` mutável, deserialização insegura/RCE, permissões excessivas, segredos versionados no Git atual, SDKs de analytics/crash de terceiros.

**Achado anterior reclassificado como resolvido:** SEC-005 (chave de API personalizada legada) — removida do código em algum momento entre v3.3.14 e v3.3.55; ver seção G.

---

## D. Detalhamento dos Achados

---

### AUD-001 — Arquivos de credencial OAuth do Google em texto puro em diretórios de worktree órfãos

| Campo | Detalhe |
|---|---|
| **Gravidade** | Alta |
| **Confiança** | Alta quanto à existência/tipo dos arquivos; **Média** quanto ao conteúdo exato (não lido, ver Limitações) |
| **Status** | Confirmado (existência, nome, tamanho, caminho) / Potencial (impacto exato do conteúdo) |
| **Categoria** | Gerenciamento de segredos / cadeia de suprimentos do próprio desenvolvimento |
| **Localização** | `.claude/worktrees/agent-a1548b8fad2145e81/Dados/` e `.claude/worktrees/agent-ab6efc0d1ec80ea2d/Dados/` — cada um contendo: `client_secret_655957581949-b20h31f0kv7fhogoivlgkkk6otg704h4.apps.googleusercontent.com.json` (319 bytes), `client_secret_655957581949-hoj5rpd0nk1hc9cfj5qnp6lrc829486d.apps.googleusercontent.com.json` (367 bytes), `client_secret_655957581949-i44kg4t97s3g6689334phf72vk0mu4h7.apps.googleusercontent.com.json` (319 bytes), mais três arquivos `.txt` descritivos ("Cliente OAuth criado Android/Upload/Web") |
| **Evidência** | Os três nomes de arquivo seguem exatamente o padrão de nome que o Google Cloud Console usa ao exportar credenciais de um OAuth 2.0 Client ID (`client_secret_<client_id>.json`), um por tipo de cliente criado no mesmo projeto GCP (655957581949). O ID `655957581949-hoj5rpd0nk1hc9cfj5qnp6lrc829486d.apps.googleusercontent.com` é **exatamente** o `WEB_CLIENT_ID` hardcoded em `GoogleAuthManager.kt:108`, usado em `GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID)` para o fluxo "Sign in with Google". O tamanho do arquivo (367 bytes) é consistente com o formato padrão do Google para um client JSON do tipo "Web application", que **inclui um campo `client_secret`** — diferente dos tipos "Android"/"Desktop", cujo JSON tem um formato menor e cujo "segredo" (quando presente) não é tratado como confidencial pelo próprio Google (a segurança de um client OAuth tipo Android vem da assinatura do APK + nome do pacote, não de um segredo). **Este relatório não abriu o conteúdo desses arquivos** — a regra 9 da auditoria solicitada proíbe exibir segredos, e abrir o arquivo para "só confirmar" ainda envolveria ler um segredo potencialmente real sem necessidade. A classificação acima é inferida do nome, tamanho e correspondência com o `WEB_CLIENT_ID` usado em código, não da leitura do conteúdo. |
| **Cenário de exploração** | Esses dois diretórios são resíduos (`.claude/worktrees/<nome>/`) de *worktrees* do Git criadas por sessões de agente anteriores, cujos próprios ponteiros `.git` (arquivos de 88 bytes "gitdir: ...") já foram identificados em uma tarefa anterior como órfãos — apontam para um `.git/worktrees/<nome>` que não existe mais na configuração atual do repositório. Ou seja, são cópias de trabalho esquecidas, sem relação com o estado atual do projeto, que continuam ocupando espaço em disco com uma cópia completa e desatualizada da pasta `Dados/` de setembro/2026 — incluindo os três arquivos de credencial. Qualquer processo, backup de disco completo, ferramenta de sincronização (OneDrive/Dropbox se configurada na raiz do usuário), ou outro usuário/processo com acesso de leitura a esta máquina teria acesso trivial a esses arquivos, sem precisar decompilar nada nem ter acesso à conta Google do usuário. |
| **Impacto** | Se o arquivo do tipo "Web" realmente contiver um `client_secret` ativo e esse segredo for usado em algum lugar (ex.: um backend próprio que troca o `idToken`/`code` do fluxo OAuth — não confirmável sem acesso ao código do Cloud Run), um terceiro com acesso a esse arquivo poderia se passar pela aplicação Web do desenvolvedor em fluxos OAuth que dependem desse segredo. Não afeta diretamente nenhum usuário final do app — é uma credencial do desenvolvedor, não do usuário. |
| **Controles existentes** | Os caminhos estão cobertos pela regra `.claude/worktrees/` do `.gitignore` — confirmado via `git check-ignore` que o arquivo citado está ignorado, e confirmado via `git ls-files`/`git status` que nada dentro desses diretórios está rastreado pelo Git atual. Ou seja: **não há risco de vazamento via commit/push a partir de hoje** — o risco é puramente de exposição no sistema de arquivos local. |
| **Correção recomendada** | (1) Mover os três arquivos de credencial para fora de qualquer pasta do projeto, para um cofre de segredos adequado (gerenciador de senhas, Secret Manager do GCP, ou ao menos um diretório fora de qualquer sincronização/backup automático). (2) Após confirmar que nenhuma cópia externa foi feita a partir desses arquivos específicos, considerar rotacionar o client secret do tipo "Web" no Google Cloud Console como precaução — rotação de OAuth client secret não quebra usuários já conectados (o `WEB_CLIENT_ID` em si, que não é segredo, não muda). (3) Remover os dois diretórios de worktree órfãos inteiros (`.claude/worktrees/agent-a1548b8fad2145e81/` e `.../agent-ab6efc0d1ec80ea2d/`) **apenas após confirmar que nada mais relevante está exclusivamente ali** — esta auditoria não executa essa remoção, por ser uma ação destrutiva fora do escopo de "somente diagnóstico" pedido. |
| **Referência técnica** | OWASP MASVS-STORAGE-1 (não armazenar segredos sem proteção); Google Cloud — "Keep your client secrets safe" (documentação oficial de OAuth 2.0). |
| **Limitações** | Não foi possível confirmar o conteúdo exato (presença/valor do campo `client_secret`) sem violar a regra de não exibir segredos nesta auditoria. Não foi possível confirmar se esses arquivos já foram copiados para algum outro lugar (e-mail, chat, outro disco) antes de hoje — isso exigiria informação que não está disponível neste repositório. |

---

### AUD-002 — Backend de consulta de voos sem qualquer autenticação do cliente *(= SEC-001, reconfirmado sem alteração)*

| Campo | Detalhe |
|---|---|
| **Gravidade** | Alta |
| **Confiança** | Alta |
| **Status** | Confirmado — inalterado desde a auditoria de 2026-08-31 |
| **Categoria** | Autenticação / API |
| **Localização** | `data/flight/CloudRunFlightProvider.kt:19-27` (URL), `data/flight/FlightApiPreferences.kt:36-42` (`resolveProvider`, hoje sempre devolve `CloudRunFlightProvider()` para `FlightProvider.AERODATABOX`) |
| **Evidência** | `GET https://lounge-flight-control-api-655957581949.southamerica-east1.run.app/flight?airlineCode=...&flightNumber=...&date=...` — só `Content-Type: application/json` como header; nenhuma API key, token, assinatura de request ou identificação de app. Confirmado lendo o arquivo atual nesta auditoria — nenhuma mudança desde a última verificação. |
| **Cenário de exploração** | Qualquer pessoa que capture a URL (proxy, ou lendo o `.dex`/string do APK) pode chamar o mesmo endpoint via `curl`/script, sem instalar o app. |
| **Impacto** | Consumo da cota/custo do backend do desenvolvedor por terceiros; nenhum dado de usuário é lido ou gravado por este endpoint (só consulta pública de voo). |
| **Controles existentes** | Rate limit citado em comentário no código (`CloudRunFlightProvider.kt:30-33`, "10 req/min") — não verificável do lado do cliente; resposta `429` é tratada como `FlightApiRateLimitException` dedicada. |
| **Correção recomendada** | Inalterada da auditoria anterior: Play Integrity API + token de curta duração emitido pelo próprio Cloud Run após validar o veredito de integridade. Uma chave estática no app não resolve — é extraível como ficou demonstrado em AUD-003. |
| **Referência técnica** | OWASP MASVS-NETWORK; OWASP API Security Top 10 — API2:2023 Broken Authentication. |
| **Limitações** | Código do backend Cloud Run não está neste repositório — não foi possível confirmar a granularidade real do rate limit (por IP? global? por API key inexistente?). |

---

### AUD-003 — Chave RapidAPI real ainda compilada no `BuildConfig` de todo build *(= SEC-002, reconfirmado — ainda parcialmente aberto)*

| Campo | Detalhe |
|---|---|
| **Gravidade** | Alta |
| **Confiança** | Alta |
| **Status** | Confirmado — a correção de código morto (remoção de `AeroDataBoxProvider.kt`) já havia sido feita antes de v3.3.14 e continua válida; a leitura da chave em `build.gradle.kts` **continua presente e inalterada** |
| **Categoria** | Gerenciamento de segredos / build |
| **Localização** | `app/build.gradle.kts:35-38` (bloco que lê `RAPID_API_KEY` de `local.properties`/`gradleProperty` e grava em `BuildConfig.DEFAULT_RAPID_API_KEY`) |
| **Evidência** | Confirmado nesta auditoria: nenhum arquivo em `app/src/main/java` referencia `BuildConfig.DEFAULT_RAPID_API_KEY` (busca no código atual), mas o bloco em `build.gradle.kts` continua lendo a chave real de `local.properties` e gravando-a no `BuildConfig` — compilada para dentro do binário de **todo** build (Debug e Release), sem nenhum código-fonte a usar. |
| **Cenário de exploração** | Qualquer pessoa com o APK (Debug ou Release) extrai a chave via `strings`/`jadx` sobre o `.dex`, sem precisar descompilar lógica alguma — ela está num campo de `BuildConfig`, que o R8 não remove porque não detecta a ausência de uso em alguns cenários de reflexão/geração de código (e de fato, aqui, nem precisa: a classe `BuildConfig` inteira normalmente sobrevive ao R8 por ser referenciada pela própria infraestrutura de build). |
| **Impacto** | Exposição de uma credencial paga de terceiro (RapidAPI), sem efeito funcional hoje para o app, mas com risco financeiro real e independente do uso. |
| **Controles existentes** | Nenhum — a chave real está em `local.properties`, que está corretamente fora do controle de versão (confirmado nesta auditoria: `local.properties` não está em `git ls-files`), mas isso não impede que ela seja compilada para o binário distribuído. |
| **Correção recomendada** | Inalterada: remover completamente o bloco de leitura de `RAPID_API_KEY`/`DEFAULT_RAPID_API_KEY` de `build.gradle.kts`, já que nenhum código o usa; rotacionar a chave na RapidAPI. |
| **Referência técnica** | OWASP MASVS-STORAGE-1; CWE-798 (Use of Hard-coded Credentials). |
| **Limitações** | Não foi gerado/inspecionado um novo binário nesta auditoria para reconfirmar a presença literal da string no `.dex` (a auditoria anterior já fez essa confirmação prática em 2026-08-31); a conclusão aqui é baseada na leitura do `build.gradle.kts` atual, que não mudou esse comportamento. |

---

### AUD-004 — Backup local e em nuvem sem verificação de integridade/origem *(= SEC-003, reconfirmado, com adição)*

| Campo | Detalhe |
|---|---|
| **Gravidade** | Média |
| **Confiança** | Alta |
| **Status** | Confirmado — inalterado |
| **Categoria** | Integridade de dados |
| **Localização** | `data/backup/BackupManager.kt:188-193` (`importFromJson`, `json.decodeFromString<BackupData>(content)`) |
| **Evidência** | Nenhuma assinatura, HMAC ou checksum é verificada antes de aceitar e gravar o conteúdo de um arquivo de backup — confirmado lendo o método atual. **Adição desta auditoria:** também não há nenhum limite de tamanho/profundidade aplicado antes da desserialização — um arquivo JSON extremamente grande ou profundamente aninhado escolhido pelo usuário via SAF poderia causar consumo excessivo de memória (esgotamento de recursos), embora isso exija que o próprio usuário escolha esse arquivo (não é explorável remotamente). |
| **Cenário de exploração** | Engenharia social: usuário é convencido a importar um `.json` "pronto" malicioso/corrompido, substituindo silenciosamente seus dados locais. |
| **Impacto** | Substituição/corrupção de dados locais mediante ação explícita do usuário; sem RCE (kotlinx.serialization com tipos concretos, sem polimorfismo). |
| **Controles existentes** | Transação atômica do Room (`db.withTransaction`) — uma falha no meio do processo não deixa o banco parcialmente importado; `ignoreUnknownKeys` evita crash em campos desconhecidos (mas também aceita qualquer JSON "próximo o suficiente" sem alertar o usuário). |
| **Correção recomendada** | Inalterada: checksum/assinatura simples validada na importação. Adicionalmente, considerar um limite de tamanho de arquivo antes de chamar `decodeFromString` (ex.: recusar arquivos acima de alguns MB, já que um backup legítimo deste app é tipicamente pequeno). |
| **Referência técnica** | OWASP MASVS-STORAGE; CWE-345 (Insufficient Verification of Data Authenticity). |
| **Limitações** | Nenhuma. |

---

### AUD-005 — `allowBackup="true"` com banco de dados e DataStore completos nas regras de extração *(= SEC-004, reconfirmado sem alteração)*

| Campo | Detalhe |
|---|---|
| **Gravidade** | Média |
| **Confiança** | Alta |
| **Status** | Confirmado — inalterado |
| **Categoria** | Armazenamento / configuração |
| **Localização** | `AndroidManifest.xml:21-23`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml` |
| **Evidência** | Ambos os arquivos XML incluem `database: salas_vip.db` (o banco Room principal — confirmado via `AppDatabase.DB_NAME`), `sharedpref: .` (todas as SharedPreferences) e `file: datastore` (todos os arquivos DataStore: `settings`, `cloud_backup`, `flight_settings`) tanto em `cloud-backup` quanto em `device-transfer`. |
| **Cenário de exploração** | Acesso físico a um aparelho com depuração USB habilitada, ou a um backup do SO já extraído, permite ler o banco e as preferências em texto puro. |
| **Impacto** | Exposição de dados de viagem/despesas (não de PAN completo de cartão) a quem já tem acesso físico ao aparelho ou ao backup do SO. |
| **Controles existentes** | Nenhuma criptografia adicional — o app já tem seu próprio backup/restore via Drive App Data + JSON local, tornando o Auto Backup do Android parcialmente redundante. |
| **Correção recomendada** | Inalterada: avaliar se `allowBackup` precisa continuar `true`, dado que o app já tem seu próprio mecanismo de backup completo. |
| **Referência técnica** | Android Developers — "Back up user data with Auto Backup"; OWASP MASVS-STORAGE-2. |
| **Limitações** | Nenhuma. |

---

### AUD-006 — Deep link exportado abre o detalhe de uma viagem específica sem confirmação *(novo)*

| Campo | Detalhe |
|---|---|
| **Gravidade** | Informativa |
| **Confiança** | Alta |
| **Status** | Confirmado (comportamento) / recomendação preventiva (não há exploração com impacto demonstrável) |
| **Categoria** | Componentes exportados / privacidade |
| **Localização** | `AndroidManifest.xml:50-54` (intent-filter `loungeflightcontrol://travel`), `ui/navigation/AppNavGraph.kt:375` (`navDeepLink { uriPattern = "loungeflightcontrol://travel/{tripId}" }`), `MainActivity` (`exported="true"`) |
| **Evidência** | O `NavController.handleDeepLink()` roteia esse URI diretamente para `TravelDetailScreen` com o `tripId` do Intent, sem nenhuma tela intermediária de confirmação. `TravelEntity.id` é do tipo `String` (consistente com os demais IDs do projeto, tipicamente UUIDs gerados em runtime — não foi localizado neste escopo o ponto exato de geração para confirmar 100% que nunca é sequencial). |
| **Cenário de exploração** | Qualquer app instalado no mesmo aparelho (ou um link tocado num navegador/app de mensagens) pode abrir `loungeflightcontrol://travel/<id>` e levar o usuário direto à tela de detalhe daquela viagem, **se já souber um `tripId` válido** — não há enumeração trivial (IDs não sequenciais, até onde confirmado) nem vazamento de IDs observado em nenhum outro canal (eles não aparecem em logs — confirmado na varredura de `Log.*` desta auditoria). |
| **Impacto** | Baixo — o app não tem conceito de múltiplos usuários/contas (é mono-usuário), então não há fronteira de autorização sendo violada; o único risco é alguém com acesso físico ao aparelho desbloqueado manipular um link para pular direto a uma tela com dados de viagem, sem a confirmação que normalmente existiria navegando pelo próprio app. |
| **Controles existentes** | `exported="true"` é necessário para deep links funcionarem; o `uriPattern` só casa com as 3 rotas fixas declaradas — não é um `WebView` nem aceita parâmetros arbitrários de navegação. |
| **Correção recomendada** | Nenhuma ação obrigatória dado o modelo de ameaça atual (app mono-usuário, sem tela de bloqueio própria). Se o app algum dia ganhar uma tela de bloqueio/PIN (não existe hoje — confirmado por busca no código), essa tela deveria interceptar deep links antes de navegar para conteúdo sensível. |
| **Referência técnica** | OWASP MASVS-PLATFORM-1 (App permissions and IPC boundaries). |
| **Limitações** | Não foi localizado o ponto exato de geração do `tripId` para confirmar com certeza absoluta que nunca é previsível/sequencial. |

---

### AUD-007 — "Lock" de backup em nuvem é um controle só de cliente, não aplicado pelo Google Drive *(novo)*

| Campo | Detalhe |
|---|---|
| **Gravidade** | Baixa |
| **Confiança** | Alta |
| **Status** | Confirmado (comportamento) / potencial-condicional (impacto depende de contornar o app oficial) |
| **Categoria** | Integridade de dados / controle de acesso |
| **Localização** | `data/cloud/DriveBackupService.kt:101-103` (`deleteBackup`), `data/cloud/DriveBackupService.kt:111-122` (`setLocked`), `ui/screens/manage_cloud_backups/ManageCloudBackupsScreen.kt` (checagem de `backup.locked` antes de abrir a confirmação de exclusão — corrigida nesta mesma sessão, v3.3.55) |
| **Evidência** | `locked` é armazenado só como uma propriedade customizada (`properties.lock = "true"/"false"`) de um arquivo no Drive — o Google Drive não tem noção nenhuma do significado de "lock" para este app; é apenas uma tag arbitrária. `DriveBackupService.deleteBackup(accessToken, fileId)` executa `DELETE` direto pelo `fileId`, **sem checar a property `lock` antes** — a única barreira contra excluir um backup travado está na camada de UI (`ManageCloudBackupsScreen.kt`, que agora recusa abrir a confirmação de exclusão quando `backup.locked == true`, e `DriveBackupService.pruneOldBackups()`, que exclui automaticamente só os não travados). |
| **Cenário de exploração** | Alguém que tenha o `accessToken` válido do usuário (que já exigiria ter contornado o Credential Manager/consentimento do próprio Google — não é algo extraível do APK) ou uma cópia modificada do app que remova a checagem de UI poderia excluir um backup marcado como "travado" chamando a mesma API Drive diretamente — o Drive aceitaria a exclusão sem reclamar, porque ele não sabe o que "lock" significa para este app. |
| **Impacto** | Perda de um backup que o usuário pretendia proteger — um problema de **confiabilidade/integridade dos próprios dados do usuário**, não de confidencialidade; não há acesso a dados de outra pessoa. |
| **Controles existentes** | A checagem de UI (corrigida nesta sessão) cobre o único cliente oficial do recurso. O escopo OAuth (`drive.appdata`) já impede qualquer outro app de acessar esses arquivos sem o token do próprio usuário. |
| **Correção recomendada** | Aceitável como está para o modelo de ameaça atual (o "Lock" nunca foi desenhado como um controle de segurança contra um atacante — é uma proteção contra a própria rotina de limpeza automática do app). Caso se queira elevar a garantia, a única forma seria o próprio Google Drive aplicar alguma trava real (não existe esse recurso na API de `properties` — seria necessário, por exemplo, mover o arquivo para fora da pasta normal de limpeza, o que mudaria a arquitetura atual). |
| **Referência técnica** | OWASP MASVS-STORAGE; conceito geral de "client-side enforcement is not a security boundary". |
| **Limitações** | Nenhuma. |

---

### AUD-008 — E-mail da conta Google logado em `Log.i` em builds de produção *(= SEC-006, reconfirmado sem alteração)*

| Campo | Detalhe |
|---|---|
| **Gravidade** | Baixa |
| **Confiança** | Alta |
| **Status** | Confirmado — inalterado |
| **Categoria** | Vazamento de informação / logs |
| **Localização** | `data/cloud/GoogleAuthManager.kt:59` (`Log.i(TAG, "Signed in as $email")`) |
| **Evidência** | Confirmado nesta auditoria — a linha é idêntica à da auditoria anterior. Varredura adicional nesta rodada em todos os arquivos com `Log.i`/`Log.w`/`Log.e` (`BackupManager.kt`, `AutoBackupScheduler.kt`, `CloudBackupManager.kt`, `CloudBackupWorker.kt`, `TravelModeBackupWorker.kt`, `AlarmReconciliationWorker.kt`, `FlightNotificationManager.kt`) confirma que **nenhuma outra** dessas chamadas grava PII — só contadores, booleanos, mensagens de status e, em um caso (`FlightNotificationManager.kt:122`), um `travel.id` (UUID interno, não sensível por si só). |
| **Cenário de exploração** | Exige acesso já privilegiado (depuração USB ou root) — um app comum não lê o Logcat de outro desde a Android 4.1. |
| **Impacto** | Baixo. |
| **Correção recomendada** | Inalterada: remover `$email` da mensagem, ou envolver a linha em `if (BuildConfig.DEBUG)`. |
| **Referência técnica** | OWASP MASVS-STORAGE-1; CWE-532 (Insertion of Sensitive Information into Log File). |
| **Limitações** | Nenhuma. |

---

### AUD-009 — Ausência de certificate pinning *(= SEC-007, reconfirmado sem alteração)*

**Gravidade:** Informativa · **Confiança:** Alta · **Status:** Confirmado (ausência de recurso) — `CloudRunFlightProvider.kt` e `DriveBackupService.kt` continuam usando `HttpURLConnection` puro, sem pinning. Nenhum `TrustManager`/`HostnameVerifier` customizado foi encontrado nesta rodada (confirmado por busca dedicada em todo `app/src/main/java`). Toda validação TLS depende da cadeia de confiança padrão do Android. **Recomendação:** melhoria de defesa em profundidade, mais relevante se/quando AUD-002 for endereçado com um token de app em trânsito. **Referência:** OWASP MASVS-NETWORK-1.

---

### AUD-010 — Ausência de verificação de integridade do próprio app (Play Integrity) *(= SEC-008, reconfirmado sem alteração)*

**Gravidade:** Informativa · **Confiança:** Alta · **Status:** Confirmado (ausência de recurso) — nenhuma chamada a Play Integrity API, SafetyNet, verificação de assinatura em runtime ou detecção de root foi encontrada. **Recomendação:** inalterada — considerar para o futuro se o app expor recurso mais sensível; aceitável como está hoje dado o baixo valor dos dados em jogo. **Referência:** OWASP MASVS-RESILIENCE.

---

### AUD-011 — Nomes de campos do modelo de dados preservados no binário Release *(= SEC-009, reconfirmado sem alteração)*

**Gravidade:** Informativa · **Confiança:** Alta · **Status:** Limitação inerente à arquitetura (kotlinx.serialization) — `proguard-rules.pro` ainda mantém as mesmas regras `-keepclassmembers`/`-keepclasseswithmembers` para toda classe `@Serializable` do pacote do app, necessárias para o serializador gerado funcionar. Nenhuma mudança desde a auditoria anterior. **Recomendação:** aceitar como está — não há segredo nos nomes dos campos, só estrutura de dados.

---

### AUD-012 — Dependências sem checagem de CVE ao vivo; inventário atualizado *(= SEC-010, expandido)*

| Campo | Detalhe |
|---|---|
| **Gravidade** | Informativa |
| **Confiança** | Alta quanto às versões declaradas; nenhuma CVE específica é afirmada como confirmada |
| **Status** | Recomendação preventiva |
| **Categoria** | Cadeia de suprimentos / dependências |
| **Evidência** | Versões efetivamente declaradas em `app/build.gradle.kts` nesta auditoria, incluindo as adicionadas desde a v3.3.14: Compose BOM `2024.10.01`, Hilt `2.52`, Room `2.6.1`, kotlinx-serialization `1.7.3`, kotlinx-coroutines `1.8.1` (+ `-play-services` `1.8.1`, novo), AGP `8.10.0`, Kotlin `2.0.21`, **`androidx.credentials:credentials`/`credentials-play-services-auth` `1.3.0`** (novo), **`com.google.android.libraries.identity.googleid:googleid` `1.1.1`** (novo), **`com.google.android.gms:play-services-auth` `21.2.0`** (novo), **`com.google.android.play:app-update-ktx` `2.1.0`** (novo), **`com.googlecode.libphonenumber:libphonenumber` `8.13.50`** (novo, adicionado nesta mesma sessão v3.3.55). |
| **Observação verificável sem acesso a feed de CVE ao vivo** | A família de CVEs conhecida publicamente para a biblioteca "Google Play Core" (CVE-2020-8913, leitura arbitrária de arquivo local via `SplitCompat`/`SplitInstall` mal utilizado) afeta versões **anteriores a `1.9.1`**. A versão declarada aqui (`app-update-ktx:2.1.0`) é bem posterior a essa faixa — **não afetada**, com confiança alta por ser uma CVE pública e bem documentada, não uma suposição. |
| **Correção recomendada** | Inalterada: rodar periodicamente `./gradlew dependencyUpdates`, OSV-Scanner, ou o relatório de pré-lançamento do Google Play Console. |
| **Referência técnica** | OWASP MASVS-CODE-1; GHSA/CVE-2020-8913 (Play Core). |
| **Limitações** | Sem acesso a uma base de CVEs ao vivo para as demais bibliotecas listadas — nenhuma delas é aqui afirmada como vulnerável nem como segura. |

---

### AUD-013 — Fallback silencioso para a keystore de Debug quando a assinatura de Release não está configurada *(novo)*

| Campo | Detalhe |
|---|---|
| **Gravidade** | Informativa |
| **Confiança** | Alta |
| **Status** | Recomendação preventiva |
| **Categoria** | Build / configuração |
| **Localização** | `app/build.gradle.kts:18-19,59-63` (`hasReleaseSigning`, `signingConfig = if (hasReleaseSigning) signingConfigs.getByName("release") else signingConfigs.getByName("debug")`) |
| **Evidência** | Se `local.properties` não tiver `KEYSTORE_PATH` válido (arquivo inexistente ou propriedade ausente), uma build `assembleRelease`/`bundleRelease` **não falha** — ela silenciosamente assina com a keystore de Debug padrão do Android SDK. Nesta auditoria, `local.properties` **tem** `KEYSTORE_PATH` configurado e válido (confirmado só pelo nome da propriedade, nunca o valor) — então o build gerado nesta sessão usou a assinatura de Release real, não o fallback. |
| **Cenário de exploração** | Não é explorável por um atacante externo — é um risco de **configuração acidental**: em uma máquina/CI diferente, sem `local.properties` correto, alguém poderia gerar e distribuir um artefato "Release" na verdade assinado com a chave de Debug, sem nenhum erro ou aviso de build. |
| **Impacto** | Um APK/AAB assinado com a chave de Debug não seria aceito para atualizar uma instalação já publicada com a chave de Release real (o Google Play e o próprio Android rejeitam troca de chave de assinatura) — o dano prático mais provável é confusão/perda de tempo, não comprometimento de usuários reais. |
| **Controles existentes** | O próprio Google Play Console e o instalador do Android rejeitam a instalação de uma atualização assinada com uma chave diferente da já publicada — isso limita o impacto prático a nunca conseguir publicar, não a publicar algo inseguro sem ser notado. |
| **Correção recomendada** | Considerar fazer o build falhar explicitamente (`error("KEYSTORE_PATH não configurado")`) em vez de cair silenciosamente para a assinatura de Debug, para que o problema apareça no momento do build em vez de na tentativa de publicação. |
| **Referência técnica** | Android Developers — "Sign your app"; boas práticas de CI/CD para builds de Release. |
| **Limitações** | Nenhuma. |

---

## E. Dados Potencialmente Expostos

| Categoria de dado | Onde é armazenado | Quem pode acessar (pelo código/permissões observados) | Transmitido? | Aparece em logs/arquivos/backups? | Exposição confirmada ou só possível | Proteções existentes |
|---|---|---|---|---|---|---|
| Viagens, itinerários, destinos | Room (`travels`, `travel_destination`) | Só o próprio app (sandbox Android) | Sim — dentro do backup JSON (local e Drive, escopo `drive.appdata`) | Sim, nos backups (texto puro) | Possível, não confirmada (exige acesso físico/backup do SO ou acesso à conta Google do usuário) | Sandbox do Android; escopo Drive restrito; HTTPS |
| Voos, PNR/locator, assentos, horários | Room (`flights`) | Idem | Idem (backup) + consulta pública de voo ao Cloud Run (sem dado pessoal nessa chamada) | Idem backups | Possível, não confirmada | Idem |
| Viajantes/contatos | Room (`trip_participants`) | Idem | Idem (backup) | Idem | Possível, não confirmada | Idem |
| Despesas e valores financeiros | Room (`expenses`, `expense_shares`, `settlements`) | Idem | Idem (backup) | Idem | Possível, não confirmada | Idem — nunca dado de pagamento real, só valores que o usuário digitou |
| Cartões e programas de benefício | Room (`cards`, `programs`, `beneficios`) — só últimos 4 dígitos do cartão, nunca PAN completo/CVV | Idem | Idem (backup) | Idem | Possível, não confirmada | Idem |
| Salas VIP e histórico de utilização | Room (`salas_vip`, `utilizacoes`) | Idem | Idem (backup) | Idem | Possível, não confirmada | Idem |
| E-mail da conta Google conectada | DataStore (`cloud_backup`, chave `signed_in_email`) | Idem | Não é enviado a lugar nenhum pelo app (só exibido na UI "Conectado como") | **Sim, em `Log.i` em build Release** (AUD-008) + no Android Auto Backup (AUD-005) | **Confirmada** (via log) | Nenhuma além do sandbox |
| Token de acesso ao Google Drive | Nunca persistido — só em memória durante uma operação (`GoogleAuthManager`/`AuthorizationClient`) | Só o processo do app, em memória | Sim, como header `Authorization: Bearer` nas chamadas à API do Drive (HTTPS) | Não | Não exposta | Gerenciado inteiramente pelo Play Services; nunca gravado em disco pelo código do app |
| Credenciais OAuth do desenvolvedor (Android/Upload/Web) | Arquivos `.json`/`.txt` em `.claude/worktrees/agent-*/Dados/` — **não são dados de usuário, são do próprio desenvolvedor** | Qualquer processo/usuário com acesso de leitura a este disco | Não, pelo app — esses arquivos nunca são lidos pelo código Kotlin do app | Não rastreados pelo Git | Possível, não confirmada quanto ao conteúdo exato (AUD-001) | Fora do controle de versão (`.gitignore`) |

---

## F. Dependências

Nenhuma CVE específica foi confirmada nesta auditoria para as versões abaixo — não há acesso a uma base de CVEs ao vivo. A tabela documenta o inventário atual para referência futura.

| Biblioteca | Versão | Tipo | CVE conhecida aplicável | Evidência de presença | Exploração no app | Recomendação |
|---|---|---|---|---|---|---|
| `com.google.android.play:app-update-ktx` | 2.1.0 | Direta | Nenhuma — família CVE-2020-8913 afeta só `<1.9.1` | `app/build.gradle.kts:154` | N/A — versão não afetada | Nenhuma ação necessária |
| `androidx.room:room-runtime`/`room-ktx` | 2.6.1 | Direta | Nenhuma identificada nesta auditoria | `app/build.gradle.kts:136-137` | N/A | Acompanhar releases futuros |
| `com.google.dagger:hilt-android` | 2.52 | Direta | Nenhuma identificada | `app/build.gradle.kts:127` | N/A | Acompanhar releases futuros |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.7.3 | Direta | Nenhuma identificada | `app/build.gradle.kts:142` | N/A | Acompanhar releases futuros |
| `com.google.android.gms:play-services-auth` | 21.2.0 | Direta | Nenhuma identificada | `app/build.gradle.kts:150` | N/A | Acompanhar releases futuros |
| `com.googlecode.libphonenumber:libphonenumber` | 8.13.50 | Direta | Nenhuma identificada | `app/build.gradle.kts:159` | N/A | Acompanhar releases futuros |
| Todas as demais (AGP, Kotlin, Compose BOM, Credentials, GoogleId) | ver `app/build.gradle.kts` | Direta/transitiva | Não verificado nesta auditoria | `app/build.gradle.kts` | — | Rodar `./gradlew dependencyUpdates`/OSV-Scanner periodicamente |

---

## G. Achados Positivos

- **Autenticação Google bem implementada:** Credential Manager + Sign in with Google para identidade, `AuthorizationClient` para o token de acesso ao Drive — token **nunca persistido em disco**, confirmado lendo `GoogleAuthManager.kt` nesta auditoria.
- **Escopo OAuth mínimo:** `drive.appdata` — a pasta de dados oculta do próprio app, nunca o Google Drive completo do usuário. Princípio de menor privilégio corretamente aplicado.
- **SEC-005 (chave de API personalizada legada) — RESOLVIDO.** Confirmado nesta auditoria: `FlightApiPreferences.kt` não tem mais nenhum campo `customApiKey`; `BackupModels.kt` tem só um comentário histórico confirmando a remoção ("`autoLookupEnabled` and `customApiKey` ... removed — neither is used anymore"). O campo foi removido tanto do DataStore quanto do modelo de backup em algum ponto entre v3.3.14 e v3.3.55, sem que isso tivesse sido registrado como resolvido em `KNOWN_ISSUES.md`. **Nota residual:** backups já existentes (criados antes dessa remoção) podem ainda conter o campo legado em texto puro no arquivo — isso não é mais gravado em nenhum lugar na restauração (`ignoreUnknownKeys = true`), mas o arquivo de backup antigo em si, se ainda existir em algum Drive/armazenamento local, continua carregando aquele valor histórico.
- **Nenhum `WebView`** em todo o projeto — elimina uma classe inteira de superfície de ataque.
- **Nenhum `TrustManager`/`HostnameVerifier` customizado** — nenhum bypass de validação TLS em lugar nenhum do código, confirmado por busca dedicada.
- **100% das chamadas de rede usam HTTPS** — nenhuma URL `http://` encontrada; nenhuma configuração de rede libera cleartext.
- **Todo `PendingIntent` usa `FLAG_IMMUTABLE`** — confirmado em `FlightAlarmReceiver.kt` e `FlightNotificationManager.kt` (3 ocorrências), protegido contra PendingIntent hijacking.
- **Nenhum SQL Injection:** toda chamada `execSQL` em `AppMigrations.kt` usa literais fixos do próprio código-fonte (códigos IATA, URLs de companhias aéreas, IDs de seed) — nunca dado de usuário, backup ou rede interpolado em uma query.
- **Nenhuma deserialização insegura:** `kotlinx.serialization` usado só com tipos concretos conhecidos, sem polimorfismo — não é vulnerável à classe clássica de ataques de gadget-chain.
- **Nenhum SDK de analytics/crash de terceiros** (Firebase, Crashlytics, etc.) — confirmado por busca em `build.gradle.kts`; reduz a superfície de compartilhamento de dados com terceiros.
- **`local.properties` e keystore corretamente fora do controle de versão** — confirmado via `git ls-files` nesta auditoria; nenhum segredo encontrado rastreado no histórico Git atual (que é curto/reinicializado — ver Limitações).
- **Storage Access Framework (SAF)** usado para toda leitura/escrita de backup local (`contentResolver.openInputStream/openOutputStream`) — elimina path traversal; confirmado que nenhuma montagem manual de caminho de arquivo é feita pelo código do app.
- **Permissões do Manifest mínimas e corretamente restritas** por `maxSdkVersion` onde aplicável; nenhuma permissão de câmera, localização, contatos ou SMS.
- **Todos os componentes exportados são explicitamente declarados** (`exported="true"/"false"`), compatível com a exigência do Android 12+; `FlightAlarmReceiver` e o `InitializationProvider` do WorkManager corretamente `exported="false"`.
- **R8 + minificação ativos no Release.**

---

## H. Plano de Correção Priorizado

### 1. Correções urgentes
| Ação | Achado | Arquivos afetados | Impacto funcional esperado |
|---|---|---|---|
| Mover os 3 arquivos de credencial OAuth para um cofre de segredos fora do projeto; avaliar rotação do client secret "Web" | AUD-001 | `.claude/worktrees/agent-*/Dados/*.json` (fora da árvore de código do app) | Nenhum — não são lidos pelo código do app |

### 2. Correções de alta prioridade
| Ação | Achado | Arquivos afetados | Impacto funcional esperado |
|---|---|---|---|
| Adicionar autenticação de app (Play Integrity + token de curta duração) ao backend Cloud Run | AUD-002 | `data/flight/CloudRunFlightProvider.kt` + backend (fora deste repositório) | Requer mudança no backend; nenhuma mudança visível ao usuário se implementado corretamente |
| Remover `RAPID_API_KEY`/`DEFAULT_RAPID_API_KEY` de `build.gradle.kts`; rotacionar a chave na RapidAPI | AUD-003 | `app/build.gradle.kts` | Nenhum — código morto |

### 3. Correções de prioridade média
| Ação | Achado | Arquivos afetados | Impacto funcional esperado |
|---|---|---|---|
| Checksum/assinatura simples no formato de backup JSON, validado na importação | AUD-004 | `data/backup/BackupManager.kt`, `data/backup/BackupModels.kt` | Backups antigos sem assinatura precisariam de um caminho de compatibilidade (aceitar sem assinatura com aviso, ou exigir apenas para novos backups) |
| Reavaliar `allowBackup`/regras de extração | AUD-005 | `AndroidManifest.xml`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml` | Desativar o Android Auto Backup não afeta o backup/restore próprio do app (Drive/local), que é independente |

### 4. Melhorias preventivas
| Ação | Achado |
|---|---|
| Remover `$email` do `Log.i` em `GoogleAuthManager.kt` (ou envolver em `BuildConfig.DEBUG`) | AUD-008 |
| Limite de tamanho de arquivo antes de desserializar um backup importado | AUD-004 (adição) |
| Fazer o build falhar explicitamente se `KEYSTORE_PATH` não estiver configurado, em vez de cair para a assinatura de Debug | AUD-013 |
| Certificate pinning no endpoint Cloud Run, se/quando AUD-002 for endereçado com um token de app | AUD-009 |
| Play Integrity API, caso o app venha a expor recurso mais sensível no futuro | AUD-010 |
| Remover os dois diretórios de worktree órfãos por completo, após confirmar que nada além dos arquivos já catalogados está exclusivamente ali | AUD-001 (ação de limpeza, não de código) |

---

## I. Limitações e Itens Não Verificados

- **Código do backend Cloud Run** (`lounge-flight-control-api`) não está neste repositório — toda conclusão sobre autenticação/autorização/rate-limit do lado do servidor é inferida do comportamento observável a partir do cliente Android, não de uma revisão direta do código do servidor.
- **Conteúdo exato dos 3 arquivos de credencial OAuth** (AUD-001) não foi lido — a classificação é baseada em nome de arquivo, tamanho e correspondência com o `WEB_CLIENT_ID` usado em código, conforme a regra desta auditoria de nunca exibir segredos.
- **Base de CVEs ao vivo:** esta auditoria não teve acesso a um scanner de vulnerabilidades de dependências (OSV, Snyk, GitHub Advisory Database) — a única CVE citada (Play Core / CVE-2020-8913) é de conhecimento público amplamente documentado, não de uma consulta ao vivo.
- **Histórico Git:** o histórico atual do repositório é curto (reinicializado recentemente, conforme documentado em tarefas anteriores desta mesma sessão de trabalho) — a ausência de segredos encontrada aqui (`git ls-files`, busca por nome de arquivo no histórico) cobre só o que está neste histórico, não qualquer histórico anterior que tenha sido substituído.
- **Ambiente de produção/Play Console:** não foi possível verificar configurações do lado da Play Store (ex.: App Signing by Google Play, Play Integrity ligado a um projeto real, relatório de pré-lançamento) — essas vivem fora deste repositório.
- **Comportamento em runtime real:** esta auditoria é inteiramente estática (leitura de código/configuração); nenhum teste dinâmico (proxy MITM, instrumentação, execução em dispositivo/emulador) foi realizado, por estar fora do escopo solicitado ("não execute testes automatizados ou manuais nesta etapa").
- **Backend/servidor de qualquer outro serviço externo** (Google Drive, Google Identity) não foi auditado — só o uso que o app faz deles.

---

**Encerramento:** nenhuma alteração foi feita ao código, configuração, dependências ou versão do projeto durante esta auditoria. Este arquivo (`SECURITY_AUDIT_2026-10-18.md`) é o único artefato novo criado — um relatório, não uma modificação de arquivo pré-existente.
