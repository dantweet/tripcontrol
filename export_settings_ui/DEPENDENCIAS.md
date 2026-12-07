# Dependências da tela de Configurações

Tirado de `app/build.gradle.kts` do Trip Control.

## Bibliotecas

| Biblioteca | Versão | Linha | Para quê |
|---|---|---|---|
| `androidx.compose:compose-bom` | 2024.10.01 | 117 | versões alinhadas do Compose |
| `androidx.compose.material3:material3` | (BOM) | 131 | `AlertDialog`, `Switch`, `HorizontalDivider`, `Icon`, `Text`, `SnackbarHost`, `CircularProgressIndicator` |
| `androidx.compose.material:material-icons-extended` | (BOM) | 132 | todos os ícones (`Icons.Rounded.*`, `Icons.AutoMirrored.Rounded.*`) |
| `androidx.lifecycle:lifecycle-runtime-compose` | 2.8.7 | 124 | `collectAsStateWithLifecycle()` |
| `androidx.hilt:hilt-navigation-compose` | 1.2.0 | 135 | `hiltViewModel()` (só se o Split2U usar Hilt) |
| `androidx.activity:activity-compose` | 1.9.3 | 122 | `rememberLauncherForActivityResult` (exportar/importar, consentimento Google) |

## Ícones usados nas telas de configurações

Todos são do Material (material-icons-extended). **Nenhum drawable próprio.** Cada ícone está mapeado em `ui/components/AppIcons.kt`:

| AppIcons | Material | Linha |
|---|---|---|
| Settings | `Icons.Rounded.Settings` | 97 |
| ArrowBack | `Icons.AutoMirrored.Rounded.ArrowBack` | 99 |
| ChevronRight | `Icons.AutoMirrored.Rounded.KeyboardArrowRight` | 100 |
| Close | `Icons.Rounded.Close` | 107 |
| Check | `Icons.Rounded.Check` | 110 |
| Flight | `Icons.Rounded.Flight` | 122 |
| Lock | `Icons.Rounded.Lock` | 123 |
| Schedule | `Icons.Rounded.Schedule` | 128 |
| ConfirmationNumber | `Icons.Rounded.ConfirmationNumber` | 130 |
| Group | `Icons.Rounded.Group` | 131 |
| Notes | `Icons.AutoMirrored.Rounded.Notes` | 152 |
| Info | `Icons.Rounded.Info` | 154 |
| DarkMode / LightMode / ThemeAuto | `Icons.Rounded.DarkMode` / `LightMode` / `BrightnessAuto` | 160-162 |
| Palette | `Icons.Rounded.Palette` | 163 |
| Language | `Icons.Rounded.Language` | 164 |
| CloudUpload | `Icons.Rounded.CloudUpload` | 165 |
| Download | `Icons.Rounded.Download` | 166 |
| Storage | `Icons.Rounded.Storage` | 170 |
| History | `Icons.Rounded.History` | 96 |

## Recursos em `res/`

- **Strings:** ver `strings_pt-BR.xml` e `strings_en.xml`.
- **Cores:** definidas em Kotlin (`ui/theme/Colors.kt`), não em `colors.xml`.
- **Fontes:** nenhuma; usa `FontFamily.Default`.
- **Drawables:** nenhum nesta tela.

## Arquivos de código e o que cada um fornece

| Arquivo | Fornece |
|---|---|
| `ui/theme/Dimensions.kt` | `Space*`, `BorderThin`, `Icon*`, `TopBarHeight` (56 dp), `BackTouchTarget` (44 dp), `SquareIcon36`, `AvatarSettings`, medidas do toggle |
| `ui/theme/Shapes.kt` | `ShapeL` (14 dp), `ShapeFull` |
| `ui/theme/Colors.kt` | paletas clara e escura, cores de destaque, semânticas, `AppAlpha` |
| `ui/theme/Theme.kt` | `SalasVipTheme(darkTheme, accentColor)`: esquema de cores + ícones das barras do sistema |
| `ui/theme/Typography.kt` | `AppTypography` e `AppTextStyles` (`overline`, `settingsLabel`, `settingsSub`, …) |
| `ui/components/AppTopBar.kt` | barra superior |
| `ui/components/SectionHeaders.kt` | `OverlineLabel` (título de seção) |
| `ui/components/Modifiers.kt` | `screenEnter()` |
| `ui/components/AppButtons.kt` | `PrimaryButton` (Salvar da subtela de idioma) |
| `ui/components/AppTextField.kt` | campo do diálogo de nome |
| `ui/components/AppDeleteDialog.kt` | padrão de confirmação de exclusão |
| `ui/components/AppToggle.kt` | switch próprio (não usado nas Configurações; ver análise, item 3) |
| `ui/screens/settings/SettingsScreen.kt` | tela + `GroupedCard`, `RowItem`, `Chevron` (públicos), `ProfileCard`, `NameDialog`, `AccentDialog` (privados) |
