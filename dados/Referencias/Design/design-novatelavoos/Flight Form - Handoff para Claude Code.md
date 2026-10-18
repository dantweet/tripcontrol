# Redesign — Tela de Novo Voo / Editar Voo

Referência visual: `Flight Form Screen.dc.html` (abra e use o painel Tweaks para alternar `mode` Novo/Editar, `lookupState` e o accent). **Nenhuma regra de negócio muda** — este documento mapeia apenas visual → implementação, para reaproveitar `FlightsViewModel` e todo o fluxo existente em `FlightFormScreen.kt` tal como estão.

## 1. O que muda (e por quê)
- Containers de campo (SelectorButton/AppTextField) passam de outline genérico M3 para o padrão visual do resto do app: fundo `Surface2`, borda 1dp `Outline`, `radiusM=12dp` — hoje esses componentes provavelmente usam o outlined-box padrão do M3, sem esse tratamento.
- Rótulos ficam 12sp/weight 600/`OnSurfaceVariant`, consistentes com o restante do design system (não mudamos o texto, só peso/cor).
- Número do voo: prefixo da companhia (`G3`) agora em `Primary`, embutido no próprio campo (já é o comportamento atual — só ajustamos a cor para bater com o token `Primary`).
- Botão "Buscar voo" e "Salvar": mesmo comportamento, tratamento visual alinhado a `PrimaryContainer`/`Primary` do design system.
- Diálogos de companhia aérea e opções de salvar: **recomendação de trocar de `AlertDialog` centrado para `ModalBottomSheet`**, para alinhar com o resto do app (Access Bottom Sheet da tela de Lounge Detail já usa esse padrão). Isso é uma mudança de *apresentação*, não de fluxo — mesmos itens, mesma paginação, mesmas ações, mesmo `onDismissRequest`.
- Diálogo de confirmação de saída (`showExitDialog`) e os pickers nativos de data/hora: manter como `AlertDialog`/`DatePickerDialog`/`TimePickerDialog` do Material 3 (não representados na referência interativa — são componentes de sistema, sem alteração visual necessária).
- Segmented control Nacional/Internacional e chips de Tipo de Voo: mesmo padrão de hoje, só recalibrados para as cores exatas do design system (ver tabela abaixo).

## 2. Mapeamento de tokens (Design System → Compose)

| Elemento | Token | Valor (dark) |
|---|---|---|
| Fundo da tela | `Background` | `#080B0F` |
| Top bar / bottom bar | `Surface` | `#0D1218` |
| Campo de input (fundo) | `Surface2` | `#192330` |
| Borda de campo | `Outline` | `#2B3A4B` |
| Divisor top/bottom bar | `OutlineVariant` | `#1B2B3B` |
| Texto primário | `OnSurface` | `#DFE8F2` |
| Texto secundário / placeholder | `OnSurfaceVariant` | `#8B9BAD` |
| Accent (CTA, seleção, prefixos) | `Primary` | `#4A94D0` (default; variantes `#2E72AD` e `#C4974A` via Configurações) |
| Fundo de chip/botão selecionado suave | `PrimaryContainer` | `rgba(74,148,208,0.15)` |
| Banner "encontrado" | `Success` | `#4CAE84` |
| Banner de erro | `Error` | `#E06060` |
| Radius de campo/botão retangular | `radiusM` | `12dp` |
| Radius de botões pill / segmented / save | `radiusFull` | `999dp` (ShapeM atual → trocar por `RoundedCornerShape(999.dp)` nos botões cheios) |
| Fonte | Roboto Flex | mesma já usada no app |

Todas as cores devem vir de `MaterialTheme.colorScheme.*` / `AppTheme.colors.*` já existentes no projeto — não introduzir hex novos, os valores acima já são os tokens atuais do app.

## 3. Estrutura da tela (inalterada — lista linear)
1. Companhia Aérea (`SelectorButton`)
2. Data do Voo | Localizador (linha)
3. Número do Voo | Assento | Buscar voo (linha)
4. Banner de status da busca (Idle/Loading/Found/NotFound/ApiError/RateLimited)
5. Valor Pago (dinheiro) | Valor em Milhas (linha)
6. Rota: Origem | Destino (com autocomplete de aeroporto, igual hoje)
7. Horário de Partida | Horário de Chegada (linha)
8. Nacional/Internacional (segmented)
9. Trecho: Ida/Volta/Conexão (chips)
10. "Remover da Viagem" (somente edição, se `onRemoveFromTravel != null`)
11. Barra fixa inferior: botão Salvar

Todos os `viewModel.set*()`, `viewModel.triggerManualLookup()`, `viewModel.saveFlight()`, `form.canSave`, `form.canLookup`, `form.hasUnsavedChanges` etc. permanecem exatamente como estão em `FlightFormScreen.kt` — só o container visual de cada campo muda.

## 4. Comportamento dos diálogos (sugerido como bottom sheet)

**Seletor de companhia aérea**
- Abre com `showAirlinePicker = true` (igual hoje).
- Lista paginada, 7 por página (`AIRLINE_PAGE_SIZE`), mesma ordenação de `state.airlines`.
- Cada linha: badge IATA (`PrimaryContainer` bg, texto `Primary`) + nome + ícone de check quando selecionado.
- Paginação: chevron_left/right + "Página X de Y", desabilitados nos limites.
- Fecha ao selecionar ou ao tocar fora (scrim).

**Opções de salvar** (só no fluxo de criação — edição salva direto, sem esse sheet)
- Sem título, 3 ações filtradas: `EXIT`, `ADD_RETURN` (oculta se `flightType == VOLTA`), `ADD_CONNECTION`.
- Ação destacada (botão cheio, full-width): `ADD_RETURN` por padrão; `EXIT` quando `flightType == VOLTA`.
- Ações não destacadas: outline, 70% da largura, centradas.
- "Cancelar" centrado abaixo.

## 5. Estados do banner de busca
Mantém o mapeamento 1:1 com `LookupState` do ViewModel — só a cor/ícone seguem os tokens:
- `Loading` → ícone `sync` (girando), cor `OnSurfaceVariant`
- `Found` → ícone `check_circle`, cor `Success`
- `NotFound` → cor `OnSurfaceVariant`
- `ApiError` / `RateLimited` → ícone `error`, cor `Error`
- Fundo do banner: cor do estado com 10% de opacidade (`color.copy(alpha = 0.1f)`), radius `12dp` — mesmo padrão do `LookupBanner` atual, só confirma os tokens exatos.

## 6. Não incluído nesta entrega
- Light theme (o design system suporta, mas a referência aqui é dark-only; os tokens de light já estão documentados em `design-tokens.json` caso quiseram portar depois).
- Pickers nativos de data/hora (`DatePickerDialog`/`TimePickerDialog`) — ficam como estão, são componentes de sistema M3.
- Diálogo de confirmação de saída — sem mudança visual necessária.
