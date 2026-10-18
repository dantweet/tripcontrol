# Prompt para Claude Design — Novo Ícone Trip Control

Copie e cole o texto abaixo no Claude Design.

---

Preciso de um novo pacote de ícone para o app Android **Trip Control**, substituindo o símbolo atual por um **avião minimalista**, mas **mantendo exatamente a mesma identidade visual** já estabelecida (paleta de cores, estilo de fundo, proporções). Não é um rebranding — é uma troca do símbolo central, preservando o resto do sistema visual.

## Identidade visual a preservar

- **Fundo navy com gradiente radial:** `#08122a` → `#060d1f`.
- **Gradiente azul/ciano primário do símbolo:** `#0f6fe0` → `#3fb8ff` → `#eaf8ff`.
- **Variante do gradiente para fundo claro:** `#0a4fa8` → `#0d63c9`.
- **Acento laranja** (usado como detalhe de "destino"/ponto): `#ffc069` → `#ff8a1e`.
- **Superfície clara:** `#f4f8ff`.
- Estilo geral: minimalista, geométrico, poucos elementos, sem serifas/textura, adequado para reduzir a tamanhos pequenos (até 24dp) sem perder legibilidade.

## O novo símbolo

Um **avião estilizado e minimalista** (silhueta ou contorno geométrico, sem detalhamento realista) como elemento central — substituindo o símbolo atual, mas ocupando o mesmo papel de "assinatura" do app. Pode manter o toque de rota/trajetória ou ponto de destino (no estilo do que já existe hoje), desde que o avião seja claramente o elemento dominante e reconhecível mesmo em tamanho pequeno (favicon, ícone de launcher).

## Entregáveis necessários (pacote completo para Android)

Preciso do pacote técnico completo para **Android Adaptive Icon + ícone legado + ícone monocromático (Android 13+) + ícone da Google Play**, especificamente:

1. **Camadas do Adaptive Icon** (canvas 108×108dp, com o conteúdo do avião **centralizado e inteiramente dentro da safe zone de 66dp** — ou seja, sem tocar nem se aproximar da borda dos 108dp, já que launchers recortam em círculo, squircle ou outras máscaras):
   - `ic_launcher_foreground` — só o avião, fundo transparente.
   - `ic_launcher_background` — fundo navy sólido (gradiente radial), sem o símbolo, 100% opaco, preenchendo todo o canvas.
   - `ic_launcher_monochrome` — só a silhueta do avião em uma cor sólida (para o ícone temático do Android 13+), mesma posição/proporção do foreground.
   - Exportar cada camada em SVG e também em PNG 432×432.

2. **Ícone legado (pré-Android 8):**
   - PNG nas 5 densidades padrão: 48px (mdpi), 72px (hdpi), 96px (xhdpi), 144px (xxhdpi), 192px (xxxhdpi).
   - Versão quadrada normal e versão `_round` (cantos arredondados/circular).

3. **Ícone para a Google Play Store:**
   - PNG 512×512, **totalmente opaco** (sem transparência), sem cantos pré-arredondados (a Play Store aplica a máscara automaticamente).

4. **Nomenclatura dos arquivos** (para eu conseguir substituir diretamente sem retrabalho manual):
   - `ic_launcher_foreground.svg` / `.png`
   - `ic_launcher_background.svg` / `.png`
   - `ic_launcher_monochrome.svg` / `.png`
   - `ic_launcher.png` / `ic_launcher_round.png` (por densidade)
   - `playstore-icon-512.png`

## Importante

- **Não gere assets de splash screen** — preciso apenas do ícone do app (launcher icon), nada de tela de abertura/splash.
- O avião deve ficar **centralizado e com boa margem de segurança** dentro do canvas de 108dp — evite qualquer elemento próximo da borda.
- Mantenha o `ic_launcher_background` 100% opaco preenchendo o canvas inteiro (é esperado que ele seja "cortado" pela máscara do sistema — isso é intencional, não um erro).
- A camada monocromática deve ser só a silhueta do avião em uma única cor sólida (o Android aplica o tingimento em tempo real).
