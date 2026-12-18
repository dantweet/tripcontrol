# Ajustes — Trip Control

Registro central das rodadas de ajustes. A rodada mais nova fica no topo; as anteriores ficam abaixo como histórico.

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
