# Ajustes — Trip Control

Registro central das rodadas de ajustes. A rodada mais nova fica no topo; as anteriores ficam abaixo como histórico.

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
