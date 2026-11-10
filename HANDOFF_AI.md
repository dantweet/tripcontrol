# HANDOFF_AI.md — Pacote de migração do Trip Control para outra IA

> Este arquivo foi gerado automaticamente para acompanhar o pacote ZIP de
> transferência do projeto (`PROJECT_HANDOFF_AI_YYYYMMDD.zip`). Ele existe
> **além** de `HANDOFF.md` (histórico detalhado de todas as rodadas de
> trabalho) para dar a uma IA nova o mínimo de contexto necessário para
> começar a trabalhar sem precisar ler todo o histórico primeiro.

## 1. Visão geral e finalidade do projeto

**Trip Control** é um aplicativo Android nativo (pessoal, uso real diário)
para controle completo de viagens de um usuário e sua família/grupo:
voos, hospedagens, aluguel de carro, outros transportes, despesas
compartilhadas e rateio entre participantes, guia de viagem, programas de
milhas/pontos, salas VIP, notificações de voo (atraso, embarque, bagagem) e
backup/restore na nuvem (Google Drive — App Data Folder).

Não é um produto comercial nem multiempresa: é um app single-user (com
suporte a múltiplos "participantes" dentro de uma mesma viagem, para fins de
rateio de despesas), mantido e usado pelo próprio autor.

## 2. Arquitetura e tecnologias

- **Linguagem/UI:** Kotlin + Jetpack Compose (Material 3).
- **Padrão:** MVVM + Repository. `ViewModel` expõe `StateFlow<UiState>`
  consumido via `collectAsStateWithLifecycle()`.
- **DI:** Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`, módulos em `di/`).
- **Persistência:** Room (`data/local/db/AppDatabase`), com histórico de
  migrações em `app/schemas/.../*.json` (**não apague** — necessário para
  `Room.databaseBuilder(...).addMigrations(...)` continuar validando
  versões antigas do banco).
- **Navegação:** Navigation Compose (`ui/navigation/AppNavGraph.kt`), com
  deep links (`loungeflightcontrol://...`) tratados via
  `ComponentActivity.addOnNewIntentListener`.
- **Notificações:** `AlarmManager` (não `WorkManager` para os alarmes de
  horário exato) — `notifications/FlightNotificationManager.kt` agenda,
  `FlightAlarmReceiver` dispara, `AlarmReconciler` reconcilia tudo após boot
  (`BootReceiver`) ou mudanças de dados. `WorkManager` é usado à parte para
  reconciliação periódica em background.
- **Backup/Restore:** Google Sign-In (Credential Manager) + Google Drive
  REST API, salvando no App Data Folder (invisível ao usuário no Drive).
- **Build:** Gradle Kotlin DSL (`build.gradle.kts`, `app/build.gradle.kts`),
  single-module (`:app`), `compileSdk`/`targetSdk` 36, `minSdk` 26.
- **Testes:** JUnit4 + Robolectric (roda Room de verdade em JVM, sem
  emulador) para testes unitários em `app/src/test/`.

## 3. Estrutura de diretórios (resumo)

```
app/
  src/main/java/com/dantweet/loungeflightcontrol/
    data/            # entidades Room, DAOs, repositórios, seeds (assets JSON)
    di/              # módulos Hilt
    domain/          # lógica de domínio pura (calculators, utils) — testável sem Android
    notifications/   # AlarmManager, receivers, WorkManager reconciliation
    ui/
      components/    # componentes reutilizáveis (ex.: AppIcons.kt)
      navigation/     # AppNavGraph.kt, rotas
      screens/        # uma pasta por tela (home, expense_form, travel_detail, traveler_profile, ...)
      theme/          # Material 3 theme
  src/main/res/       # strings (values, values-en, values-es), drawables, mipmaps
  src/main/assets/    # JSONs seed carregados em runtime (aeroportos, cidades, salas VIP, ...)
  src/test/           # testes unitários (JUnit4 + Robolectric)
  schemas/            # histórico de schema Room (NÃO apagar)
flightrunner/         # mini-game Android isolado (não faz parte do build de :app;
                       # settings.gradle.kts só inclui ":app" — código solto, standalone)
consultamilhas/        # notas/planos de uma feature futura (milhas e pontos), ainda não implementada
dados/Icones, dados/Imagens/  # assets de design (ícones do app, imagens de referência)
CHANGELOG.md            # histórico completo e cronológico de todas as versões (NUNCA reescrito, só anexado)
HANDOFF.md              # estado atual do projeto + histórico detalhado de decisões/sessões anteriores
PRODUCT.md              # documentação funcional de cada módulo do app
ROADMAP.md              # ideias/funcionalidades futuras
KNOWN_ISSUES.md         # problemas conhecidos em aberto
TEST_CHECKLIST.md       # checklist de verificação manual da funcionalidade ATUAL (não histórico)
SECURITY_AUDIT_2026-10-18.md  # relatório de uma auditoria de segurança já aplicada
```

**Importante sobre a documentação:** `HANDOFF.md` e `CHANGELOG.md` têm
dezenas de milhares de linhas acumuladas de sessões anteriores. **Leia pelo
menos o topo de `HANDOFF.md`** (a seção "Estado atual") antes de qualquer
alteração — é o resumo mais atualizado do que existe e do que não existe
mais no app. `PRODUCT.md` reflete o estado funcional atual (seções de
funcionalidades removidas são substituídas por uma nota curta, não
deletadas silenciosamente).

## 4. Como configurar o ambiente

1. Android Studio (ou apenas o Android SDK + Gradle via linha de comando).
2. Copie `local.properties.example` → `local.properties` e preencha:
   - `sdk.dir`: caminho do Android SDK local.
   - `RAPID_API_KEY`: chave própria da RapidAPI (se for usar integrações que
     dependem dela — ver uso em `data/` / `domain/`).
   - `KEYSTORE_PATH`/`KEYSTORE_PASSWORD`/`KEY_ALIAS`/`KEY_PASSWORD`: apenas
     necessários para gerar build **Release** assinada. Sem isso, builds
     Release falham de propósito (ver comentário "AJUSTE" em
     `app/build.gradle.kts`) em vez de assinar silenciosamente com a
     keystore de Debug — isso foi uma correção deliberada de uma auditoria
     de segurança anterior, não um bug.
3. Para testar integração com Google Drive (backup/restore), é necessário
   configurar um projeto no Google Cloud Console com OAuth Client ID
   (Android) e SHA-1 do seu keystore — nenhuma credencial desse tipo foi
   incluída no pacote (segredo).
4. **Nenhuma keystore de assinatura foi incluída no ZIP** (`lounge-release.jks`
   foi excluído por ser segredo). Para builds Debug isso não importa (usa a
   keystore de debug padrão do Android). Para Release, gere uma keystore
   própria com `keytool -genkeypair ...`.

## 5. Como executar e compilar

```bash
# Apenas compilar/verificar (rápido, sem gerar APK):
./gradlew.bat compileDebugKotlin

# Gerar os 3 artefatos finais:
./gradlew.bat assembleDebug assembleRelease bundleRelease
```

No Windows, use `gradlew.bat`; em Linux/Mac, `./gradlew` (dê `chmod +x
gradlew` se necessário — a permissão de execução pode não ter sido
preservada ao extrair o ZIP).

Para rodar no emulador/dispositivo: abra a pasta raiz no Android Studio,
deixe o Gradle sincronizar, e rode a configuração `app` normalmente.

## 6. Como executar os testes

```bash
./gradlew.bat testDebugUnitTest
```

Os testes usam Robolectric para rodar Room de verdade dentro da JVM (sem
emulador). **Convenção desta sessão de desenvolvimento (importante para uma
IA que continuar o projeto):** o mantenedor pediu explicitamente para **não
rodar testes automaticamente a cada rodada de trabalho** — ele testa
manualmente no próprio dispositivo. Ou seja: compile para verificar
correção (`compileDebugKotlin`), mas não assuma que deve rodar
`testDebugUnitTest` a cada mudança a menos que seja pedido.

## 7. Funcionalidades implementadas (alto nível)

- Cadastro e acompanhamento de viagens (voos, hospedagem, aluguel de carro,
  outros transportes).
- Despesas por viagem com rateio entre participantes (divisão
  igual/customizada), categorização (manual + sugestão automática por
  palavra-chave na descrição, ver `domain/util/ExpenseCategoryKeywordMatcher.kt`
  se já implementado nesta versão).
- Perfil do Viajante: estatísticas agregadas de todas as viagens do usuário.
- Guia de Viagem por destino.
- Programas de milhas/pontos e salas VIP (dados seed em
  `src/main/assets/lounge_programs_seed.json`, `lounges_seed.json`,
  `lounge_amenities_seed.json`).
- Notificações locais (AlarmManager) para voos (lembrete, embarque, atraso)
  e bagagem, reconciliadas após boot/alterações via `AlarmReconciler`.
- Backup e restauração completos via Google Drive (App Data Folder).
- Suporte a 3 idiomas: `values/` (pt-BR, padrão), `values-en/`, `values-es/`.

**Módulo removido deliberadamente (não procure por ele):** uma
"Retrospectiva Anual" (resumo animado estilo wrap-up de ano) existiu entre
as versões 3.3.58–3.3.62 e foi **removida por completo** na v3.3.63 a
pedido explícito do usuário (ele não gostou do resultado). Veja
`CHANGELOG.md` v3.3.63 e a entrada mais recente de `HANDOFF.md` para a
lista completa do que foi removido — isso é só para uma IA nova não
"reinventar" ou tentar restaurar algo que foi intencionalmente descartado.

## 8. Pendências, limitações e problemas conhecidos

- Ver `KNOWN_ISSUES.md` e `ROADMAP.md` para o estado detalhado — ambos
  podem estar desatualizados em relação à última versão; confirme contra
  `HANDOFF.md` (mais recente) antes de agir sobre algo listado lá.
- `consultamilhas/` contém apenas notas/planos de uma feature futura
  (integração com programas de milhas e pontos tipo "Oktoplus") — **ainda
  não implementada**, não é código funcional.
- `flightrunner/` é um mini-game Android **standalone**, não integrado ao
  app principal nem ao `settings.gradle.kts` (que só inclui `:app`). Trate
  como código solto/experimental, não como parte do produto.

## 9. Decisões técnicas importantes (não óbvias a partir do código)

- **Assinatura Release nunca cai para Debug silenciosamente** — ver seção 4
  acima e o comentário "AJUSTE (auditoria de segurança...)" em
  `app/build.gradle.kts`. Isso foi proposital, de uma auditoria de
  segurança anterior (`SECURITY_AUDIT_2026-10-18.md`).
- **Visibilidade `internal` em vez de `private`** aparece em alguns
  utilitários (ex.: `domain/util/TravelerProfileCalculator.kt`,
  `ui/screens/travel_detail/TravelDetailScreen.kt`) **apenas quando
  estritamente necessário** para reuso entre arquivos do mesmo módulo —
  nunca abra visibilidade "por via das dúvidas"; se um reuso for revertido
  (como aconteceu na remoção da Retrospectiva Anual), a visibilidade também
  deve ser revertida para `private`.
- **`app/schemas/`** guarda o histórico de cada versão do schema Room — é
  gerado automaticamente pelo KSP (`room.schemaLocation`) e **não deve ser
  apagado nem editado manualmente**; é o que permite ao Room validar
  migrações entre versões antigas do app já instaladas em dispositivos
  reais.
- **Documentação é tratada como registro histórico, não como
  "documentação viva" que se reescreve:** `CHANGELOG.md` só recebe novas
  entradas (nunca edita/apaga entradas antigas); `HANDOFF.md` recebe um
  novo bloco "Estado atual" no topo (o anterior vira histórico, não é
  apagado); `PRODUCT.md` substitui a seção de uma funcionalidade removida
  por uma nota curta de remoção (não apaga a referência por completo);
  `TEST_CHECKLIST.md` é a única exceção — ele é podado/atualizado para
  refletir só a funcionalidade **atual**, pois seu propósito é validação
  presente, não histórico.

## 10. Orientações para a IA que vai continuar este projeto

1. **Responda ao usuário em português do Brasil.** É uma instrução padrão
   dele em todas as sessões anteriores.
2. **Não rode testes automaticamente** a menos que ele peça — ele testa
   manualmente no dispositivo. Use `compileDebugKotlin` para verificar que
   o código compila antes de reportar uma tarefa como concluída.
3. Depois de qualquer mudança de código relevante, siga o padrão já
   estabelecido no projeto: atualizar `CHANGELOG.md` (nova entrada),
   `HANDOFF.md` (novo bloco de estado atual no topo), `PRODUCT.md` (se a
   mudança afeta uma funcionalidade documentada) e `TEST_CHECKLIST.md` (se
   houver algo novo para validar manualmente ou algo obsoleto para remover)
   — e incrementar `versionCode`/`versionName` em `app/build.gradle.kts`.
4. Ao final de uma rodada de trabalho, gerar os 3 artefatos
   (`assembleDebug assembleRelease bundleRelease`) só é necessário se o
   usuário pedir explicitamente um build para instalar/testar — não é
   obrigatório a cada pequena mudança de código.
5. Antes de remover ou alterar algo "porque parece não ser usado", faça uma
   busca (`grep`/equivalente) em todo o projeto primeiro — vários arquivos
   compartilham funções utilitárias entre si (ver ponto 9 acima sobre
   `internal`/`private`).
6. Trate `HANDOFF.md` e `CHANGELOG.md` como a fonte de verdade sobre o que
   já foi tentado, decidido ou descartado antes — evita repetir trabalho ou
   reintroduzir algo que foi removido de propósito.
7. **Nunca** commite `local.properties` real nem qualquer keystore (`.jks`)
   — ambos estão (corretamente) fora deste pacote e do `.gitignore` do
   projeto.

---

*Gerado automaticamente a partir da estrutura e documentação do projeto
para fins de migração entre assistentes de IA. Não substitui a leitura de
`HANDOFF.md` para o histórico completo de decisões.*
