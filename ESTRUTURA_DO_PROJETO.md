# ESTRUTURA DO PROJETO — Trip Control

> **Atualização (2026-12-06, v3.3.76):** duas pastas novas na raiz, ambas fora do Git (`.gitignore`):
> - `build/` — artefatos centralizados, copiados automaticamente ao fim de cada build (tasks `copyDebugApkToRoot`, `copyReleaseApkToRoot`, `copyReleaseAabToRoot` em `app/build.gradle.kts`): `build/debug/` (APK Debug), `build/release/` (APK Release) e `build/aab/` (AAB Release), com a versão no nome (ex.: `trip-control-v3.3.76-release.aab`). Cada pasta guarda só o build mais recente; os originais continuam em `app/build/outputs/`.
> - `temp/` — arquivos temporários usados durante as tarefas (rascunhos, extrações, saídas intermediárias). Pode ser esvaziada a qualquer momento.
>
> `.git_backup_antes_reinicializacao/` (cópia do `.git` antigo) deixou de ser versionada.

> Documento gerado em 2026-10-17, durante uma auditoria e reorganização puramente documental/visual da pasta do projeto. Nenhum código-fonte, configuração de build, assinatura ou recurso Android foi alterado, movido ou renomeado.

## 1. Visão geral dos diretórios

```
Trip Control/
├── app/                    # Código-fonte Android (Kotlin/Compose) — INTOCADO
├── flightrunner/           # Projeto-fonte original do minigame FlightRunner, copiado
│                           # (sem alteração) para app/src/main/java/com/dantweet/minigameflight/.
│                           # Preservado na raiz — é a origem do recurso já publicado, não material de apoio. INTOCADO.
├── gradle/, gradlew*, build.gradle.kts, settings.gradle.kts, gradle.properties
│                           # Configuração de build — INTOCADOS
├── local.properties        # Config local (chave da API, caminho do keystore) — INTOCADO
├── lounge-release.jks      # Keystore de assinatura de release — INTOCADO (nunca versionado, ver .gitignore)
├── subir_release.bat       # Script do usuário para publicar uma release (git add/commit/push/tag) — INTOCADO
├── CHANGELOG.md, HANDOFF.md, KNOWN_ISSUES.md, PRODUCT.md, ROADMAP.md, TEST_CHECKLIST.md
│                           # Documentação técnica do projeto — INTOCADOS
├── Dados/                  # Materiais de apoio/referência — REORGANIZADO em categorias (ver seção 2)
└── Trash/                  # NOVO — quarentena para materiais comprovadamente obsoletos (ver seção 3)
```

`.claude/` (estado interno do Claude Code, incluindo worktrees de sessões anteriores) e `.gradle/`/`.kotlin/`/`app/build/` (caches/saídas de build, já ignorados pelo Git) não fazem parte desta organização — são artefatos de ferramentas, não materiais do projeto.

## 2. Categorias dentro de `Dados/`

| Categoria | Conteúdo | Finalidade |
|---|---|---|
| `Icones/` | 2 pacotes `.zip` de ícone (20/08/2026, duas rodadas do mesmo dia), a pasta `novoicone/` (versão já extraída do pacote mais recente) e `loungecontrolicons/` (pacote de showcase de ícone + handoff de design) | Todo material relacionado a pacotes de ícone do app, exceto `icone202610/` (ver nota abaixo) |
| `Imagens/` | `screenshots/` — capturas de tela do app, feature graphics da Play Store, ícone 512×512 | Material visual de referência/divulgação |
| `Documentacao/` | 2 arquivos "MASTER HANDOFF" (gerados em uma conversa externa, história inicial do projeto como "Lounge Flight Control") + 1 documento de pesquisa sobre Salas VIP | Documentos históricos/de pesquisa que não são handoffs técnicos ativos (esses continuam na raiz: `HANDOFF.md` etc.) |
| `Referencias/Design/` | 5 pacotes de design/prototipagem ativos: `design_cards`, `design-novatelavoos`, `design_handoff_lounge_control`, `design_perfildoviajante`, `designnovosvoos` | Handoffs visuais (`.dc.html`, specs, prototypes) de telas que **ainda existem** no app |
| `Referencias/Prompts/` | 3 arquivos de texto com prompts já utilizados (atualização de documentação, 2 prompts de ícone) | Prompts reaproveitáveis de rodadas anteriores |
| `Referencias/DadosBrutos/` | `airports.dat` (OpenFlights cru), `airports.json` (versão intermediária), `airports_tripcontrol.json` (cópia idêntica ao asset embarcado no app), `Cias Aereas.xlsx`, `Salas_VIP_Atualizadas.xlsx` | Linhagem dos dados de referência que alimentaram os catálogos embarcados do app (aeroportos, companhias aéreas, Salas VIP) |
| `Credenciais/` | 3 arquivos `client_secret_*.json` (OAuth do Google Cloud) + 3 arquivos `Cliente OAuth criado *.txt` | **Ver aviso de segurança na seção 5** |

**Nota sobre `icone202610/`:** por instrução explícita, esta pasta **não foi movida nem alterada** — permanece exatamente em `Dados/icone202610/`. No momento desta auditoria ela estava vazia; um arquivo `Dados/novoicone.zip` (não rastreado pelo Git) que existia no início desta sessão desapareceu durante a auditoria, aparentemente por uma ação concorrente do próprio usuário (fora do controle desta tarefa) — provavelmente a extração desse zip para dentro de `icone202610/`. Nada foi feito aqui para não interferir nesse trabalho em andamento.

### Pacotes de ícone identificados (preservados, identificáveis por data)
- `Dados/Icones/Android app icon and assets package.zip` — 20/08/2026 08:14
- `Dados/Icones/Pacote de ícones Android completo.zip` — 20/08/2026 17:36 (mesmo conteúdo já extraído em `Dados/Icones/novoicone/`)
- `Dados/icone202610/` — pacote mais recente (outubro/2026), ainda vazio/em andamento

## 3. A pasta `Trash/`

Local de quarentena para materiais retirados da organização ativa **sem exclusão permanente**. Nada dentro dela é apagado automaticamente; não há rotina de limpeza associada ao build.

Único item movido nesta rodada: `Trash/Design/design_creditos/` — o handoff de design (`Tela de Créditos.dc.html`) da antiga tela de créditos do app, **removida do código-fonte na v3.3.52** (ver `CHANGELOG.md`) e substituída por uma tela com identidade visual deliberadamente diferente (`LicensesScreen.kt`). Diferente dos demais materiais de `Referencias/Design/`, este documenta uma tela que não existe mais no app — não foi movido por "parecer antigo", mas porque a funcionalidade que ele especifica foi concretamente removida.

## 4. Pacotes de design com conteúdo duplicado (identificados, não removidos)

- `Referencias/Design/design_handoff_lounge_control` e `Referencias/Design/design_perfildoviajante/uploads/design_handoff_lounge_control` são **idênticos** (diff vazio). O segundo é uma cópia interna gerada automaticamente pela ferramenta de design ao criar o handoff do Perfil do Viajante (referenciada por caminho relativo de dentro do próprio pacote) — preservada no lugar, nunca extraída como item independente.
- `Referencias/Design/design_handoff_lounge_control` e `Icones/loungecontrolicons/design_handoff_lounge_control` **não são idênticos**: cada um tem arquivos exclusivos (o primeiro tem `Splash Preview.html`/`splash_plane_animation.json`; o segundo tem `Icon Showcase.html`/`lounge_control_icon.png`). São ramificações divergentes do mesmo handoff original — ambas preservadas, sem mesclagem.
- `Icones/Pacote de ícones Android completo.zip` e `Icones/novoicone/` são o mesmo pacote, um ainda zipado e outro já extraído. Mantidos os dois por segurança (ver seção 6, pendência).

## 5. Aviso de segurança (fora do escopo desta tarefa, mas identificado)

A pasta `Dados/Credenciais/` contém 3 arquivos `client_secret_*.json` do Google Cloud (OAuth) e 3 arquivos de texto com IDs de cliente OAuth. **Esses arquivos já estavam rastreados pelo Git antes desta auditoria** (confirmado via `git ls-files`) — ou seja, já fazem parte do histórico do repositório, não é algo introduzido nesta rodada. Isolei-os em uma categoria própria e claramente rotulada (em vez de misturá-los a "Referencias" genérico) exatamente para tornar essa exposição visível. Não li o conteúdo desses arquivos além de confirmar seus nomes/presença, e não os movi para a `Trash` nem os descartei — apenas sinalizo que, se este repositório for público ou compartilhado, essas credenciais deveriam ser revogadas/rotacionadas e removidas do histórico do Git. Essa decisão cabe ao responsável pelo projeto.

## 6. Pendências e recomendações para uma eventual segunda etapa

- Confirmar com o responsável se `Icones/Pacote de ícones Android completo.zip` pode ser descartado agora que seu conteúdo já está extraído em `Icones/novoicone/` (mantido por segurança nesta rodada).
- Revisar a exposição dos arquivos em `Credenciais/` (seção 5) — rotacionar/revogar se o repositório tiver qualquer exposição externa.
- `Dados/icone202610/` ainda está vazio no momento desta auditoria — provavelmente em uso concorrente pelo usuário; revisar seu conteúdo quando a tarefa de atualização do ícone for retomada.
- Os worktrees em `.claude/worktrees/` (sessões de agente anteriores) não foram avaliados — fora do escopo desta auditoria (não são "arquivos do projeto" no sentido do pedido original), mas ocupam espaço em disco e podem ser candidatos a limpeza em uma etapa futura, se o usuário desejar.
