# Prompt para Claude Design — Corrigir transparência do Foreground/Monochrome

Copie e cole o texto abaixo no Claude Design (na mesma conversa/projeto onde o ícone do avião foi criado, se possível, para manter a mesma fonte).

---

Encontrei um problema técnico nos arquivos `ic_launcher_foreground.png` e `ic_launcher_monochrome.png` do pacote de ícone do Trip Control que você gerou (canvas 432×432, Adaptive Icon).

**O problema:** os dois arquivos não estão com transparência limpa fora da silhueta do avião. Em vez disso, existe um preenchimento semi-transparente cobrindo praticamente todo o canvas — no foreground é preto a ~68% de opacidade (alpha 174/255), no monochrome é branco na mesma opacidade — estendendo-se até as bordas do canvas, não só uma sombra suave ao redor do avião. Confirmei isso lendo o canal alpha pixel a pixel: os quatro cantos e as bordas do canvas têm exatamente esse valor de opacidade em vez de alpha 0 (totalmente transparente).

**Por que isso é um problema:** o Android usa esses dois arquivos como camadas separadas do Adaptive Icon, compostas em tempo real por cima do background e recortadas pela máscara do launcher (círculo, squircle, etc.). Essa faixa semi-transparente aparece como um véu escuro/esbranquiçado sobre o fundo, em vez de mostrar só o avião com o resto totalmente transparente.

**O que preciso:**

1. Reexporte **somente** `ic_launcher_foreground.png` e `ic_launcher_monochrome.png` (432×432, canvas do Adaptive Icon), com o canal alpha corrigido: **totalmente transparente (alpha = 0) em toda a área fora da silhueta do avião**, sem nenhum preenchimento residual, sombra, glow ou véu cobrindo o restante do canvas.
2. **Não altere** o desenho do avião, suas cores, proporção, posição ou tamanho dentro do canvas — a silhueta em si já está correta e centralizada dentro da safe zone; o problema é exclusivamente a transparência ao redor dela.
3. **Não precisa regerar** nenhum outro arquivo do pacote (background, ícones legados por densidade, ícone round, ícone da Play Store) — esses já estão corretos.
4. Se possível, também gere os `.svg` correspondentes de `ic_launcher_foreground` e `ic_launcher_monochrome` com o `<image>`/conteúdo vetorial embutido de verdade (os SVGs anteriores vieram com a tag `<image>` vazia, sem referência de fonte, então não são utilizáveis).

Mantenha os mesmos nomes de arquivo (`ic_launcher_foreground.png`, `ic_launcher_monochrome.png`) para eu conseguir substituir diretamente.
