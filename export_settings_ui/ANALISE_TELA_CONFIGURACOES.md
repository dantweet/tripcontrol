# Tela de Configurações do Trip Control — análise e proposta para o Split2U

**Convenções**
- Caminhos curtos como `ui/screens/settings/SettingsScreen.kt:119` são relativos a `app/src/main/java/com/dantweet/loungeflightcontrol/` no projeto Trip Control. Uma cópia idêntica de cada arquivo está em `codigo/`, com a mesma estrutura de pastas.
- Strings: `res/values/strings.xml` (pt-BR, idioma padrão) e `res/values-en/strings.xml`. Os trechos usados pela tela estão em `strings_pt-BR.xml` e `strings_en.xml`, cada string com a linha de origem.
- Tudo o que está aqui foi lido no código. Quando algo é **interpretação** minha (ex.: o critério que decide entre subtela e diálogo), isso está indicado.

---

# PARTE 1 — Como a tela é feita

## 1. Estrutura geral

### Não usa Scaffold nem TopAppBar do Material
A tela é montada com uma `Box` em volta de uma `Column` (`ui/screens/settings/SettingsScreen.kt:93-107`):

```kotlin
Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.settings_title), icon = AppIcons.Settings)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = Space40)
        ) {
```

- **Barra superior:** composable próprio `AppTopBar` (`ui/components/AppTopBar.kt:42-127`), com:
  - fundo `surface` e `statusBarsPadding()`;
  - altura mínima de 56 dp (`TopBarHeight`) e padding horizontal de 8 dp;
  - na tela principal (sem voltar): espaço de 12 dp, ícone de 26 dp na cor `primary`, espaço de 10 dp e título;
  - nas subtelas: botão voltar de 44×44 dp (`BackTouchTarget`) com ícone de 22 dp;
  - título em `AppTextStyles.appTitle` (18 sp, W700), uma linha, com reticências;
  - divisor inferior de 1 dp na cor `outlineVariant` (`AppTopBar.kt:122-125`).
- **Rolagem:** `Column` com `verticalScroll(rememberScrollState())`, não `LazyColumn`. A barra superior fica fixa e só o conteúdo rola. No fim há 40 dp de padding (`Space40`).
- **Animação de entrada:** `Modifier.screenEnter()` (`ui/components/Modifiers.kt:13-25`) faz fade de 0→1 e sobe 6 dp em 200 ms.
- **Snackbar:** `SnackbarHost` sobreposto, centralizado embaixo, com `navigationBarsPadding()` e padding de 16 dp (`SettingsScreen.kt:299-305`).

### Larguras e margens
- **Cartões** (`GroupedCard`, `SettingsScreen.kt:370-382`):
  - largura total;
  - margem lateral de 16 dp e 12 dp abaixo de cada cartão;
  - cantos de 14 dp (`ShapeL`);
  - fundo `surface` e borda de 1 dp na cor `outlineVariant`.

  ```kotlin
  @Composable
  fun GroupedCard(content: @Composable () -> Unit) {
      Column(
          modifier = Modifier
              .fillMaxWidth()
              .padding(start = Space16, end = Space16, bottom = Space12)
              .clip(ShapeL)
              .background(MaterialTheme.colorScheme.surface)
              .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
      ) {
          content()
      }
  }
  ```
- **Títulos de seção:** 20 dp nas laterais, 8 dp acima e 4 dp abaixo (ex.: `SettingsScreen.kt:115-118`).
- **Sem elevação nem sombra:** a separação vem da cor do cartão (`surface`) contra o fundo (`background`) mais a borda.

## 2. Seções

Ordem na tela principal (`SettingsScreen.kt:109-295`):

| # | Título da seção | Conteúdo |
|---|---|---|
| — | (sem título) | **Cartão de perfil**: avatar com a inicial + nome + "Toque para editar" (`:109-113`, composable `ProfileCard` em `:336-368`) |
| 1 | APARÊNCIA | Cartão 1: Claro / Escuro / Seguir o sistema (`:119-141`). Cartão 2: Cor de Destaque (`:142-150`) |
| 2 | CADASTROS | Programas, Configurações de Voos, Pessoas (`:156-180`) |
| 3 | IDIOMA E REGIÃO | 1 linha "Idioma, Data e Hora" que abre uma subtela (`:187-200`) |
| 4 | BACKUP | Backup Local e Backup em Nuvem, ambos abrem subtelas (`:202-226`) |
| 5 | SOBRE | Cartão 1: Licenças de código aberto e Estatísticas para nerds (`:237-251`). Cartão 2: nome, versão e crédito, sem ação (`:252-295`) |

**Como o título de seção aparece:** `OverlineLabel` (`ui/components/SectionHeaders.kt:9-20`).
- Sempre em **caixa alta**: o código chama `text.uppercase()`, então as strings ficam em caixa normal ("Aparência").
- Estilo `AppTextStyles.overline`: 10 sp, W600, `letterSpacing` de 1.2 sp (`ui/theme/Typography.kt:52-54`).
- Cor `onSurfaceVariant`, discreta.

```kotlin
@Composable
fun OverlineLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Text(
        text = text.uppercase(),
        style = AppTextStyles.overline,
        color = color,
        modifier = modifier
    )
}
```

**Como as seções se separam:** pelo título e pelos 12 dp abaixo de cada cartão. Uma seção pode ter **mais de um cartão** (Aparência e Sobre têm dois cada).

**Divisores dentro de um cartão:** `HorizontalDivider(thickness = BorderThin, color = outlineVariant)` entre linhas, de ponta a ponta, sem recuo (ex.: `:164`, `:172`). O uso não é uniforme:
- as linhas de opção (tema `:120-140`, e idioma/data/hora na subtela) **não** têm divisores entre si;
- as linhas de navegação (Cadastros, Backup, Sobre) têm.

## 3. Componentes de linha

Todas as linhas usam o **mesmo** composable, `RowItem` (`SettingsScreen.kt:384-424`). O que muda é o parâmetro `trailing`.

```kotlin
@Composable
fun RowItem(
    icon: ImageVector,
    label: String,
    sub: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TopBarHeight)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(horizontal = Space14, vertical = Space13),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space14)
    ) {
        Box(
            modifier = Modifier
                .size(SquareIcon36)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
            if (sub != null) {
                Text(text = sub, style = AppTextStyles.settingsSub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Space2))
            }
        }
        trailing?.invoke()
    }
}
```

**Medidas comuns a todas as linhas:**
- altura mínima de 56 dp;
- padding de 14 dp nas laterais e 13 dp em cima e embaixo;
- 14 dp entre ícone, textos e o elemento da direita;
- ícone dentro de um círculo de 36 dp com fundo `surfaceVariant`; o ícone tem 18 dp e cor `primary`;
- título em 13 sp, W500, `onSurface`; subtítulo em 11 sp, W400, `onSurfaceVariant`, 2 dp abaixo do título.

| Tipo | Exemplo real | Direita (`trailing`) | Clique |
|---|---|---|---|
| **Navegação** (abre subtela ou diálogo) | Programas (`SettingsScreen.kt:157-163`) | `Chevron()`: seta de 18 dp na cor `outline` (`:426-434`) | linha inteira |
| **Opção selecionável** (rádio) | Claro/Escuro/Sistema (`:124-140`); idiomas (`ui/screens/language_region/LanguageRegionScreen.kt:85-106`) | ícone `Check` de 16 dp na cor `primary`, só na opção ativa; nas outras, nada | linha inteira; tocar na opção já ativa não faz nada |
| **Valor atual como subtítulo** + navegação | Cor de Destaque: `sub = nome da cor atual` (`:143-149`) | `Chevron()` | abre diálogo |
| **Switch** | Backup Automático Semanal (`ui/screens/backup_cloud/BackupCloudScreen.kt:181-191`) | `Switch` do Material 3, com cores padrão do tema | **só o switch**: a linha não tem `onClick` |
| **Valor/status à direita** | "Conectado como" + e-mail no subtítulo + status à direita (`BackupCloudScreen.kt:133-152`) | `Text` em 11 sp com cor por estado: `error` / `onSurfaceVariant` / `primary` | nenhum |
| **Ação com carregamento** | Backup na Nuvem (`BackupCloudScreen.kt:154-179`) | `CircularProgressIndicator` de 18 dp (traço de 2 dp) no lugar da seta enquanto envia | `onClick = null` enquanto ocupado; o subtítulo vira "Enviando backup…" |
| **Ação de sair** | Sair da Conta Google (`BackupCloudScreen.kt:212-217`) | `Chevron()` | executa **sem confirmação**, com ícone `Close` e cores normais (não usa `error`) |
| **Informativa** | Nome/versão/crédito (`SettingsScreen.kt:252-295`) | — | nenhum; é uma `Row` escrita à mão, com a mesma geometria do `RowItem` e três linhas de texto |

**Estados:**
- **Desativado:** `RowItem` **não tem** parâmetro `enabled` nem aplica transparência. Para desativar, o código passa `onClick = null` (ex.: `BackupCloudScreen.kt:167`). Visualmente, a linha não muda.
- **Carregando:** indicador de progresso no lugar do `trailing` (acima).
- **Pressionado:** `indication = null` (`SettingsScreen.kt:397-401`), então **não há ripple** nem outro retorno visual ao toque.

**Outro switch no projeto:** existe um `AppToggle` próprio (`ui/components/AppToggle.kt:29-66`, trilho de 46×26 dp e bolinha de 20 dp), mas ele é usado em formulários (`CardEditScreen`, `SalaEditScreen`), **não** nas Configurações. Nas Configurações o switch é o `Switch` do Material 3.

## 4. Hierarquia: o que fica na tela principal

**Na tela principal:**
- escolhas de **até 3 opções com efeito imediato**: o tema, com as três opções direto no cartão (`:119-141`);
- **entradas de navegação** para grupos.

**Em diálogo (`AlertDialog`):**
- edição de **um único valor**: nome (`NameDialog`, `:436-457`, com campo de texto, Salvar e Cancelar);
- escolha numa **lista maior**: Cor de Destaque, 8 opções (`AccentDialog`, `:459-515`). A escolha aplica e fecha na hora; o botão é só "Fechar".

**Em subtela:**
- grupos com **várias configurações ou fluxos**:
  - Idioma e Região: idioma, formato de data e de hora, com botão Salvar fixo embaixo (`LanguageRegionScreen.kt`);
  - Backup em Nuvem: login, status, ações, 2 switches e gerenciar backups (`BackupCloudScreen.kt`);
  - Backup Local: exportar e importar com seletor de arquivo (`ui/screens/backup_local/BackupLocalScreen.kt`);
- cadastros (listas com CRUD).

**Bottom sheet:** não é usado nesta tela.

**Critério (interpretação minha, coerente com os comentários do código):** os comentários em `SettingsScreen.kt:182-186` dizem que a tela principal "apresenta somente a entrada navegável" e que as opções "vivem em" uma tela própria. A regra que se vê no código é:
- poucas opções e efeito imediato → na própria tela;
- um valor ou uma lista curta de escolha → diálogo;
- mais de uma configuração, fluxo com várias etapas ou ações → subtela.

**Subtelas reaproveitam as mesmas peças:**
- `AppTopBar(onBack = ...)`, `GroupedCard`, `RowItem`, `Chevron` e `OverlineLabel` são importados de `SettingsScreen.kt` (ex.: `LanguageRegionScreen.kt:24-31`);
- o mesmo `SettingsViewModel` atende a tela principal e as subtelas.

## 5. Tipografia e cores

**Tipografia** (`ui/theme/Typography.kt`, fonte padrão do sistema, `FontFamily.Default`):

| Uso | Estilo | Tamanho / peso |
|---|---|---|
| Título da barra | `AppTextStyles.appTitle` (`:55-57`) | 18 sp W700 |
| Título de seção | `AppTextStyles.overline` (`:52-54`) | 10 sp W600, espaçamento 1.2 sp, CAIXA ALTA |
| Título da linha | `AppTextStyles.settingsLabel` (`:183-185`) | 13 sp W500 |
| Subtítulo da linha / status | `AppTextStyles.settingsSub` (`:186-188`) | 11 sp W400 |
| Nome no cartão de perfil | `AppTextStyles.settingsName` (`:189-191`) | 15 sp W700 |
| "Toque para editar", versão | `AppTextStyles.settingsTier` (`:192-194`) | 11 sp W500 |
| Título de diálogo | `AppTextStyles.sheetTitle` (`:160-162`) | 16 sp W700 |
| Texto de diálogo | `MaterialTheme.typography.bodyMedium` (`:34-36`) | 13 sp W400 |

**Cores** (`ui/theme/Colors.kt` + `ui/theme/Theme.kt:46-80`):

| Papel | Escuro | Claro | Onde aparece |
|---|---|---|---|
| `background` | `#080B0F` | `#EFF4FA` | fundo da tela |
| `surface` | `#0D1218` | `#FFFFFF` | barra superior, cartões, diálogos |
| `surfaceVariant` | `#192330` | `#ECF2FA` | círculo atrás do ícone |
| `onSurface` | `#DFE8F2` | `#1A2232` | títulos |
| `onSurfaceVariant` | `#8B9BAD` | `#4A5870` | subtítulos, títulos de seção |
| `outline` | `#2B3A4B` | `#C5D2E0` | seta (chevron) |
| `outlineVariant` | `#1B2B3B` | `#D8E3EE` | bordas dos cartões e divisores |
| `primary` | cor de destaque escolhida pelo usuário (padrão `#4A94D0`) | idem | ícones, check, status "Sincronizado" |
| `error` | `#E06060` | `#E06060` | status de erro, botão de confirmação destrutiva |

**Tema escuro:**
- `SalasVipTheme(darkTheme, accentColor)` monta o esquema de cores escuro ou claro a partir da cor de destaque (`Theme.kt:82-108`) e ajusta os ícones da barra de status e da barra de navegação.
- O valor vem do `MainActivity.kt:39`: `state.darkTheme ?: isSystemInDarkTheme()`.
- Sem preferência salva, o app abre **escuro** (`ui/RootViewModel.kt:37`).
- "Seguir o sistema" grava `null` (`SettingsViewModel.kt:334-336`, via `UserPreferences`).
- A mudança de tema é **imediata e sem confirmação**: o `RootViewModel` observa a preferência.

## 6. Textos

**Títulos de linha:** curtos, de 1 a 4 palavras, com iniciais maiúsculas em vários casos ("Backup Automático Semanal", "Cor de Destaque").

**Subtítulos:**
- Nas linhas de navegação são **curtos** e dizem o que se faz lá dentro, como lista de verbos sem ponto final: "Cadastrar, editar e excluir programas" (`settings_programs_sub`), "Companhias aéreas e notificações de voos".
- Nos switches são **frases completas e explicativas**, com ponto final, começando por "Quando ativado, …":
  - "Quando ativado, o backup é realizado automaticamente a cada 7 dias." (`cloud_auto_backup_sub`)
  - "Quando ativado, o backup das despesas será realizado automaticamente durante os períodos das suas viagens." (`cloud_travel_mode_backup_sub`)
- O subtítulo também pode mostrar o **valor atual** (Cor de Destaque) ou o **último estado** ("Último backup: %1$s", ou "Nunca").
- **Nem toda linha tem subtítulo:** Idioma, Backup Local, Backup em Nuvem e Licenças não têm.

## 7. Rodapé / Sobre

- Seção "SOBRE" com dois cartões:
  1. **Licenças de código aberto** e **Estatísticas para nerds**, ambas linhas de navegação com seta (`SettingsScreen.kt:237-251`);
  2. **Cartão informativo** (`:252-295`), com ícone `Info` e três textos:
     - `"Trip Control"`, escrito direto no código, em `settingsLabel`;
     - `"v${BuildConfig.VERSION_NAME}"`, em `settingsTier`: a versão vem do build e não precisa ser atualizada à mão;
     - `"© 2026 Daniel Poiares"`, escrito direto no código, em `settingsSub` e `onSurfaceVariant`.
- **Não existe** link de política de privacidade nem de termos de uso em nenhuma tela do app (busca por "privac" sem resultado em código e strings).

## 8. Acessibilidade e detalhes

**Área de toque:**
- linhas com no mínimo 56 dp de altura e largura total;
- voltar com 44×44 dp;
- `Switch` do Material com a área mínima padrão do componente.

**Descrições de conteúdo:**
- ícones das linhas, seta e check com `contentDescription = null` (decorativos; o leitor de tela lê o texto da linha);
- botão voltar com `contentDescription = stringResource(R.string.action_back)` (`AppTopBar.kt:83`).

**Lacunas que encontrei** (não as copie sem pensar):
- sem ripple ou outro retorno ao toque (`indication = null`);
- sem `Role` nas linhas clicáveis, nem `selected`/`Role.RadioButton` nas opções: o leitor de tela não anuncia qual tema está selecionado, só o check visual mostra;
- linhas com switch: só o switch reage ao toque, a linha não alterna;
- `RowItem` não tem aparência de desativado.

**Erros:** `Snackbar` com mensagem do `strings.xml` (ex.: `settings_export_error`, `settings_import_error`, em `BackupLocalScreen.kt:98-118`).

**Confirmação de ações perigosas:**
- **Restauração** que substitui dados usa `DestructiveRestoreConfirmDialog` (`BackupLocalScreen.kt:263-297`). Título "Confirmar importação?", texto dizendo o que será substituído e que não pode ser desfeito, botão **"Substituir" na cor `error`** e "Cancelar" em `onSurfaceVariant`.
- **Exclusões** no app usam o padrão `AppDeleteDialog` (`ui/components/AppDeleteDialog.kt:22-86`): título; o que será removido em lista com "•"; consequências; aviso em vermelho "Esta ação não poderá ser desfeita."; confirmar em `error`.
- **Sair da conta Google não pede confirmação.**

**Aplicação do idioma:**
- Na subtela, tocar numa opção grava a preferência (`SettingsViewModel.kt:342-347`); o botão **Salvar**, fixo no rodapé com divisor e fundo `surface`, chama `Activity.recreate()` (`LanguageRegionScreen.kt:166-179`).
- O idioma é aplicado em `MainActivity.attachBaseContext` (`MainActivity.kt:27-30`).
- O `recreateEvent` emitido pelo ViewModel só é coletado na tela principal (`SettingsScreen.kt:85-87`). Na subtela, quem aplica o idioma é o botão Salvar.

---

## Descrição visual com medidas (no lugar das capturas)

**Não fiz capturas de tela.** Não havia emulador nem aparelho conectado (`adb devices` vazio e nenhum AVD), e renderizar a tela em teste exigiria adicionar dependências ao projeto, o que você pediu para não fazer.

Tela principal, de cima para baixo (360 dp de largura como referência):

```
┌────────────────────────────────────────────┐  ← barra de status (statusBarsPadding)
│ [12dp] ⚙(26dp, primary) [10dp] Configurações│  56dp, fundo surface, título 18sp W700
├────────────────────────────────────────────┤  divisor 1dp outlineVariant
│                                            │  fundo background
│  ┌──────────────────────────────────────┐  │  cartão de perfil: margem 16dp
│  │ (48dp ●D)  Daniel                    │  │  laterais e 12dp em cima/embaixo,
│  │            Toque para editar         │  │  padding interno 16dp, cantos 14dp
│  └──────────────────────────────────────┘  │  avatar 48dp primary, inicial 18sp
│    APARÊNCIA                               │  20dp laterais; 10sp W600, caixa alta
│  ┌──────────────────────────────────────┐  │
│  │ (◐36dp) Claro                        │  │  cada linha ≥56dp, padding 14/13dp
│  │ (◑36dp) Escuro                    ✓  │  │  check 16dp primary só na ativa
│  │ (A 36dp) Seguir o sistema            │  │  sem divisores entre opções
│  └──────────────────────────────────────┘  │  12dp abaixo do cartão
│  ┌──────────────────────────────────────┐  │
│  │ (🎨) Cor de Destaque               › │  │  subtítulo = nome da cor atual
│  │      Azul Petróleo                   │  │
│  └──────────────────────────────────────┘  │
│    CADASTROS                               │
│  ┌──────────────────────────────────────┐  │
│  │ (🎫) Programas de Acesso Sala Vip  › │  │
│  │      Cadastrar, editar e excluir…    │  │
│  ├──────────────────────────────────────┤  │  divisor 1dp de ponta a ponta
│  │ (✈) Configurações de Voos          › │  │
│  ├──────────────────────────────────────┤  │
│  │ (👥) Pessoas                        › │  │
│  └──────────────────────────────────────┘  │
│    IDIOMA E REGIÃO   → 1 linha com ›       │
│    BACKUP            → Backup Local ›      │
│                        Backup em Nuvem ›   │
│    SOBRE             → Licenças › / Estatísticas ›
│  ┌──────────────────────────────────────┐  │
│  │ (ⓘ) Trip Control                     │  │  13sp W500
│  │     v3.3.73                          │  │  11sp W500 onSurface
│  │     © 2026 Daniel Poiares            │  │  11sp W400 onSurfaceVariant
│  └──────────────────────────────────────┘  │
│                                    [40dp]  │
└────────────────────────────────────────────┘
```

Os valores de exemplo acima ("Daniel", "Azul Petróleo", "v3.3.73") são ilustrativos. Na tela real eles vêm do estado e do build.

- **Escuro:** fundo quase preto azulado `#080B0F`, cartões `#0D1218` com borda `#1B2B3B` quase imperceptível, círculos de ícone `#192330`, ícones na cor de destaque.
- **Claro:** fundo azul-acinzentado claro `#EFF4FA`, cartões brancos com borda `#D8E3EE`, círculos de ícone `#ECF2FA`.

---

# PARTE 2 — Itens do Split2U no padrão do Trip Control

## Organização proposta

```
[Barra: ⚙ Ajustes]

APARÊNCIA
┌ (☀ LightMode)   Claro               ✓? ┐   opções na própria tela, efeito imediato,
│ (☾ DarkMode)    Escuro              ✓? │   igual ao Trip Control (SettingsScreen.kt:119-141)
└ (A ThemeAuto)   Seguir o sistema    ✓? ┘

IDIOMA
┌ (🌐 Language)   Idioma               › ┐   subtela com 3 opções + botão Salvar
└                 <idioma atual>         ┘   (modelo: LanguageRegionScreen.kt)

SEGURANÇA
┌ (🔒 Lock)       Bloqueio por biometria  [switch] ┐
└                 Quando ativado, …                ┘

LEMBRETES
┌ (🕒 Schedule)   Lembrete mensal      [switch] ┐
└                 Quando ativado, …             ┘

DADOS
┌ (📝 Notes*)     Gerenciar categorias  › ┐   subtela (recomendado) ou diálogo
└                 Criar, editar e excluir categorias ┘

BACKUP
┌ (💾 Storage)    Backup Local          › ┐   subtela: Exportar / Importar
├ (☁ CloudUpload) Backup em Nuvem       › ┤   subtela já existente no Split2U
└─────────────────────────────────────────┘

SOBRE
┌ (ⓘ Info) Split2U / v<VERSION_NAME> / © … ┐   cartão informativo, sem ação
└──────────────────────────────────────────┘
```

\* Ícone sugerido; veja a tabela.

## Linha por linha

Os textos sugeridos seguem o tom real do Trip Control: subtítulo curto de verbos para navegação e "Quando ativado, …" para switches.

| Seção | Linha | Ícone (`Icons.Rounded.*`) | Subtítulo sugerido | Controle / destino | Equivalente no Trip Control |
|---|---|---|---|---|---|
| Aparência | Claro / Escuro / Seguir o sistema | `LightMode` / `DarkMode` / `BrightnessAuto` | — | check na ativa; **aplica na hora** | idêntico (`SettingsScreen.kt:119-141`) |
| Idioma | Idioma | `Language` | o idioma atual (ex.: "Português") | seta → **subtela** com Português / Inglês / Seguir o sistema + **Salvar** no rodapé | `LanguageRegionScreen.kt` (no Trip Control a linha não tem subtítulo; mostrar o valor atual segue o padrão de Cor de Destaque, `SettingsScreen.kt:146`) |
| Segurança | Bloqueio por biometria | `Lock` (já está em `AppIcons.kt:123`) ou `Fingerprint` (existe em material-icons-extended; não é usado no Trip Control) | "Quando ativado, o app pede sua biometria ao ser aberto." | `Switch` à direita; linha sem `onClick` | padrão de linha com switch (`BackupCloudScreen.kt:181-191`) |
| Lembretes | Lembrete mensal | `Schedule` (`AppIcons.kt:128`) ou `Notifications` (extended) | sua explicação curta atual, no formato "Quando ativado, …" | `Switch` | mesmo padrão |
| Dados | Gerenciar categorias | `Notes` ou `Edit` (ambos em `AppIcons`) | "Criar, editar e excluir categorias" | seta → **subtela** (recomendado) | "Cadastros" (Programas/Pessoas → subtelas, `SettingsScreen.kt:156-180`) |
| Backup | Backup Local | `Storage` | — | seta → subtela com **Exportar** (`CloudUpload`, "Salvar uma cópia de segurança neste dispositivo.") e **Importar** (`Download`) | `BackupLocalScreen.kt:140-159` |
| Backup | Backup em Nuvem | `CloudUpload` | — | seta → a subtela atual do Split2U, reorganizada como `BackupCloudScreen.kt` | `SettingsScreen.kt:217-225` |
| Sobre | Split2U · versão · crédito | `Info` | — | informativo; versão via `BuildConfig.VERSION_NAME` | `SettingsScreen.kt:252-295` |

## Decisões e o que não tem equivalente

1. **Tema "aplicado após confirmação".**
   - No Trip Control o tema **não** pede confirmação: aplica na hora porque é reversível com um toque. Recomendo seguir esse padrão no Split2U.
   - O **idioma** pede um passo extra porque recria a tela: no Trip Control é o botão Salvar da subtela. Mantenha a confirmação só no idioma.
2. **Biometria e lembrete (Segurança/Lembretes).**
   - Não há seção equivalente no Trip Control: lá, switches só aparecem dentro de subtelas (Backup em Nuvem).
   - O padrão da linha com switch serve sem adaptação. Como são um item cada, ponha cada um em **sua própria seção com um cartão de uma linha**, como a seção Idioma e Região do Trip Control (um cartão, uma linha).
   - Se preferir menos seções, junte as duas num cartão **PREFERÊNCIAS** com divisor entre elas.
3. **Gerenciar categorias em diálogo.**
   - O Trip Control só usa diálogo para **um valor** (nome) ou **escolha numa lista** (cor).
   - Cadastros com criar/editar/excluir são **subtelas**. Recomendo uma subtela.
   - Se mantiver o diálogo, use a estrutura do `AccentDialog` (`SettingsScreen.kt:459-515`): `AlertDialog`, `containerColor = surface`, título em `sheetTitle`, linhas internas com 12 dp em cima/embaixo e 8 dp nas laterais.
4. **Exportar/Importar soltos na tela principal.**
   - O Trip Control agrupa os dois na subtela "Backup Local", ao lado de "Backup em Nuvem", numa seção BACKUP.
   - Assim a tela principal só tem duas entradas de backup.
5. **Importar do Split2U não substitui dados.** Ele cria grupos novos, então o `DestructiveRestoreConfirmDialog` (botão "Substituir" em vermelho) **não** se aplica. Sugestão coerente com o app:
   - um `AlertDialog` normal ("Importar backup?", texto "Os grupos do arquivo serão adicionados como novos grupos.");
   - confirmação na cor `primary`;
   - Cancelar em `onSurfaceVariant`.
6. **Cartão de perfil.** O Split2U não tem item de nome/perfil na lista atual. **Omita**: não há o que mostrar.
7. **Cor de Destaque, Licenças e Estatísticas para nerds** não existem no Split2U. **Não crie só para preencher.** Licenças de código aberto, porém, é um item recomendável para qualquer app com bibliotecas.
8. **Política de privacidade:** o Trip Control não tem. Se o Split2U precisar (ex.: Play Store, biometria, backup na nuvem), o lugar coerente é uma linha de navegação na seção SOBRE, acima do cartão informativo.
9. **Ao copiar, melhore** as lacunas apontadas na Parte 1, item 8: ripple ou feedback de toque, semântica `selected` nas opções de tema e idioma, a linha inteira alternando o switch, aparência de desativado, e confirmação em "Sair da conta Google".

---

# PARTE 3 — Arquivos entregues

```
export_settings_ui/
├── ANALISE_TELA_CONFIGURACOES.md   (este arquivo)
├── DEPENDENCIAS.md                 bibliotecas, ícones e recursos
├── strings_pt-BR.xml               72 strings usadas, com a linha de origem
├── strings_en.xml                  as mesmas 72, em inglês
└── codigo/                         19 arquivos copiados SEM alteração (conferidos byte a byte)
    ├── MainActivity.kt                       aplicação do tema/idioma (linhas 27-30 e 36-41)
    ├── domain/model/AccentOption.kt          opções da Cor de Destaque (específico)
    ├── ui/screens/settings/SettingsScreen.kt tela principal + GroupedCard/RowItem/Chevron
    ├── ui/screens/language_region/LanguageRegionScreen.kt   modelo de subtela de seleção + Salvar
    ├── ui/screens/backup_cloud/BackupCloudScreen.kt         modelo de switch, status, carregando
    ├── ui/screens/backup_local/BackupLocalScreen.kt         modelo de exportar/importar + confirmação destrutiva
    ├── ui/components/AppTopBar.kt · SectionHeaders.kt · Modifiers.kt
    ├── ui/components/AppToggle.kt · AppDeleteDialog.kt · AppButtons.kt · AppTextField.kt · AppIcons.kt
    └── ui/theme/Colors.kt · Dimensions.kt · Shapes.kt · Theme.kt · Typography.kt
```

**O que é específico demais e não serve como modelo** (incluído só porque a tela depende disso, ou deixado de fora):
- **`SettingsViewModel.kt` não foi copiado.** Ele mistura nome do usuário propagado para viajantes, cor de destaque e todo o fluxo de backup em nuvem do Trip Control. Os trechos citados aqui são `:334-336` (tema) e `:342-347` (idioma).
- `BackupLocalScreen.kt` e `BackupCloudScreen.kt`: copie o **layout**, não a lógica. Seleção de categorias de backup, backup no modo viagem e login Google são do Trip Control.
- `AccentOption.kt` e `AccentDialog`: só servem se o Split2U tiver cor de destaque.
- `AppIcons.kt` tem muitos ícones de viagem e voo e strings de comodidades (`:210-216`). Use apenas como referência de quais ícones Material foram usados.
- Os nomes dos arquivos e o pacote (`com.dantweet.loungeflightcontrol`) e o nome do tema (`SalasVipTheme`) são do Trip Control: renomeie.
