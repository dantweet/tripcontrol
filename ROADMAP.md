# ROADMAP — Trip Control

> Visão futura e backlog estratégico do produto.
> Baseado nos documentos HANDOFF, PRODUCT, CHANGELOG e KNOWN_ISSUES.
> Última atualização: 2026-08-31 (v3.1.1, `versionCode` 94). Seções 3–4 descrevem o estado histórico até v1.1.2 e o backlog de curto prazo definido naquele momento — para o estado funcional **atual** do produto, ver `PRODUCT.md` (visão de produto) e `CHANGELOG.md` (histórico versão a versão). A tabela da seção 3.5 é a fonte de verdade sobre o que já foi entregue (atualizada até v2.5.0 em detalhe; v2.10.9/v2.10.10/v3.1.0/v3.1.1 têm uma linha resumida cada — o intervalo v2.5.1–v2.9.5 não pôde ser reconstruído nesta atualização, sem registro narrativo disponível). Itens de "Curto Prazo" (seção 4) já corrigidos foram removidos — apenas os que continuam abertos em `KNOWN_ISSUES.md` permanecem listados.
>
> **Reverificado nesta auditoria (versão real do código atual: 3.3.14, `versionCode` 118):** a seção 4.1 "Autenticação do backend de voos e remoção da chave RapidAPI exposta" mudou de estado — ver a nota dentro do item, abaixo. Confirmado adicionalmente no código: despesas vinculadas a Hospedagem/Aluguel de Carro/Outro Transporte (`linkedExpenseId`) passaram a suportar atualizar ou excluir a despesa vinculada (v3.3.7+), e o resumo financeiro de Despesas ganhou indicadores de status ✓/!/? (v3.3.8+) — ambos já entregues, ver `PRODUCT.md` §5.7/§5.10 e `CHANGELOG.md`.

---

## 1. Product Vision

O **Trip Control** tem como visão de longo prazo ser o **assistente de viagem premium definitivo para o viajante frequente brasileiro** — o app que sabe, antes do usuário chegar ao aeroporto, exatamente qual sala usar, com qual cartão, se ainda tem cota, e quando precisa sair de casa para não perder o voo.

A visão não é ser um agregador de dados ou um app de rastreamento. É ser **o copiloto silencioso de cada viagem**: presente no momento certo, com a informação certa, sem exigir que o usuário pense sobre isso.

Essa visão se expande em três horizontes:

**Hoje (v1.1+):** Consolidar benefícios e cotas de múltiplos cartões/programas em um único lugar, com alertas inteligentes ligados ao voo real de cada viagem. Interface multilíngue (pt-BR / en-US), onboarding premium com splash animada, Dark Mode permanente, formulários com proteção contra perda de dados, seed de salas versionado em JSON e base de aeroportos expandida (125+).

**Amanhã (v1.x):** Fechar a lacuna entre voo e sala — quando o usuário cadastra um voo, o app deve guiá-lo proativamente sobre qual sala usar no aeroporto de origem, com base na cobertura real de seus cartões.

**Futuro (v2+):** Tornar-se verdadeiramente inteligente — predizer o que o usuário precisa saber antes de ele perguntar, e sincronizar esse conhecimento entre dispositivos e perfis.

---

## 2. Product Principles

Princípios que orientam cada decisão de produto e engenharia:

**Offline-first.** O app funciona 100% sem internet. A única chamada de rede é o lookup de voo — opcional, desligável, nunca bloqueante. Um viajante no aeroporto não pode depender de Wi-Fi de terminal para saber se tem acesso à sala.

**Privacy-first.** Sem cadastro, sem servidor, sem telemetria. Os dados do usuário vivem exclusivamente no dispositivo. O app não sabe quem é o usuário nem o que ele cadastrou.

**Zero fricção no momento de uso.** O contexto de uso crítico é: usuário na porta da sala VIP, com pressa. A resposta de "tenho acesso?" deve estar a no máximo dois toques da HomeScreen. Fluxos que exigem mais de 3 etapas devem ter atalhos.

**Confiabilidade acima de features.** Um backup que falha silenciosamente no meio da restauração é mais danoso do que um feature a menos. Alertas que chegam tarde por falta de permissão exata são piores do que sem alerta. Estabilidade, atomicidade e comunicação de erros vêm antes de novidades.

**Expansão incremental, sem quebra.** O schema do banco tem migração incremental v1→v8 sem perda de dados. O formato de backup tem compatibilidade retroativa v1–v4. Toda nova feature deve respeitar esse padrão: usuários com instalações antigas não são deixados para trás.

**Premium experience em cada pixel.** O usuário-alvo tem cartões premium, viaja em salas VIP e tem padrão de exigência elevado. O visual, as animações e o cuidado com detalhes devem refletir isso — nunca genérico, nunca apressado.

**Não alterar o que funciona.** Regra absoluta do projeto: nenhuma funcionalidade estável é removida, quebrada ou regredida. Toda mudança começa com a pergunta: "Essa mudança é realmente necessária?"

---

## 3. Current State (v1.1.2)

Lançado e iterado entre 13–15 de junho de 2026. O app entrega um conjunto funcional e estável em 6 módulos, com suporte multilíngue completo e melhorias de UX pós-v1.0:

### Salas VIP
Catálogo pessoal com cadastro completo (nome, IATA, terminal, portão, horários, localização física, amenidades, avaliação, favorita). Salas pré-cadastradas via seed JSON versionado (DB v12). Filtros por Todas / Favoritas / Programa (5 chips: Bradesco Lounge, BRB Lounge, Priority Pass, LoungeKey, DragonPass). Busca em tempo real. Tela de detalhe com verificação de acesso por cartão, formato "Cartão — Banco". Amenidades: wifi, food, bar, shower, quiet, coffee, business.

### Cartões de Crédito
Cadastro com gradiente visual de cartão físico, adaptação automática de cor do texto por luminância. Suporte a benefícios LIMITADO (com cota e validade) e ILIMITADO. Saldo calculado em tempo real via `SaldoCalculator`. Indicadores visuais de cotas (`AccessDots`).

### Programas de Acesso
4 programas pré-cadastrados (Bradesco Lounge, Priority Pass, Lounge Key, Dragon Pass). Cadastro livre com sigla e cor hex personalizada. Proteção de exclusão quando há benefícios vinculados.

### Histórico de Utilizações
Registro em wizard de 4 etapas. Controle de acompanhantes limitado pelo saldo disponível. Timeline cronológica. Saldo recalculado automaticamente após cada registro.

### Voos e Alertas
Cadastro com lookup automático via AeroDataBox/RapidAPI. Campo de origem/destino aceita código IATA, nome de cidade ou nome do aeroporto com autocomplete accent-insensitive (125+ aeroportos). Display: "IATA — Cidade" ou "IATA — Cidade — Nome do aeroporto". Número do voo opcional. Localizador exibido nos cards de "Outros Voos". Header "Meus Voos" / "My Flights". 4 alertas por voo com tempos distintos por companhia e nacional/internacional. AlarmManager com exact alarms. BootReceiver para reagendamento pós-boot e pós-atualização. Deep link via `salasvip://flights`. 7 companhias aéreas pré-cadastradas.

### Onboarding
Splash screen animada (Lottie JSON, ~1.5s) exibida na abertura do app antes da HomeScreen.

### Backup e Configurações
Exportação e importação seletiva por seção (7 seções independentes). Formato `BackupData v4` com compatibilidade retroativa v1–v3. Nomenclatura automática de arquivo. Tema escuro/claro, 7 cores de destaque, nome do usuário. Seletor manual de idioma (pt-BR / en-US / Sistema) com persistência em DataStore.

---

## 3.5 Completed — Post v1.0.0

Items implementados nas releases v1.1.0, v1.1.1, v1.1.2 e no ciclo post-v1.1.2 (branch feature/post-1.1-improvements).

| Item | Release | Status |
|------|---------|--------|
| Suporte multilíngue pt-BR / en-US | v1.1.0 | ✅ Concluído |
| Seletor manual de idioma com DataStore | v1.1.0 | ✅ Concluído |
| Notificações internacionalizadas | v1.1.0 | ✅ Concluído |
| Splash screen animada (Lottie) | v1.1.1 | ✅ Concluído |
| Busca IATA + cidade no formulário de voo | v1.1.1 | ✅ Concluído |
| Número do voo opcional | v1.1.1 | ✅ Concluído |
| Campo "Número do voo" removido do Registrar Acesso | v1.1.1 | ✅ Concluído |
| Programas exibidos por nome completo em chips | v1.1.1 | ✅ Concluído |
| Toggle de acessos de visitantes removido da UI | v1.1.1 | ✅ Concluído |
| Ícone de avião no `HomeHeader` (substituiu `AppLogo`) | v1.1.2 | ✅ Concluído |
| Dark Mode permanente — toggle removido das Configurações | v1.1.2 | ✅ Concluído |
| `FlightRow` redesenhado para equalizar layout com `NextFlightCard` | v1.1.2 | ✅ Concluído |
| `BackHandler` + exit dialog em `SalaEditScreen` e `CardEditScreen` | v1.1.2 | ✅ Concluído |
| Proteção de swipe-dismiss em `FlightFormSheet` via `confirmValueChange` | v1.1.2 | ✅ Concluído |
| Seed de salas migrado para assets JSON com versionamento | post-v1.1.2 | ✅ Concluído |
| `AppTopBar` padronizado em todas as telas | post-v1.1.2 | ✅ Concluído |
| BRB Lounge adicionado como 5° programa padrão | post-v1.1.2 | ✅ Concluído |
| Filtros de salas por programa (substituiu filtros por IATA) | post-v1.1.2 | ✅ Concluído |
| Amenidades: `spa` removido, `coffee` adicionado | post-v1.1.2 | ✅ Concluído |
| Localizador exibido no `FlightRow` ("Outros Voos") | post-v1.1.2 | ✅ Concluído |
| Header "Meus Voos" na tela de voos | post-v1.1.2 | ✅ Concluído |
| TripCard: ícone de avião sempre centralizado | post-v1.1.2 | ✅ Concluído |
| `SaldoCalculator`: verificação de ilimitado priorizada | post-v1.1.2 | ✅ Concluído |
| Formato "Cartão — Banco" no modal de verificação de acesso | post-v1.1.2 | ✅ Concluído |
| Lista de salas limitada a 5 + "Ver todas" na tela de Cartões | post-v1.1.2 | ✅ Concluído |
| `BackupData v5` com `LoungeOverride` e `salasSeedVersion` pós-import | post-v1.1.2 | ✅ Concluído |
| Base de aeroportos: 125+ + campo `name` + busca por nome | post-v1.1.2 | ✅ Concluído |
| `IataSearchField` extraído como componente compartilhado | post-v1.1.2 | ✅ Concluído |
| Backend seguro (Cloud Run) para busca de voos — substitui chamada direta à RapidAPI | v1.5.0 | ✅ Concluído |
| Remoção completa da chave RapidAPI do aplicativo (source, build, APK) | v1.5.0 | ✅ Concluído |
| Backup na nuvem robusto: guard contra sobrescrita de backup vazio | v1.5.0 | ✅ Concluído |
| Histórico de 3 backups na nuvem com poda automática | v1.5.0 | ✅ Concluído |
| Restauração da nuvem com seleção de backup (não mais auto-latest) | v1.5.0 | ✅ Concluído |
| Sistema de atualização — Google Play In-App Update (Flexible) | v1.5.0 | ✅ Concluído |
| Fix de layout no indicador da Bottom Navigation | v1.5.0 | ✅ Concluído |
| Migração para Android 16 (API 36) — compileSdk/targetSdk, AGP e Gradle atualizados | v1.5.1 | ✅ Concluído |
| Adequação às novas políticas do Google Play (Target API Level) | v1.5.1 | ✅ Concluído |
| **Módulo "Minhas Viagens"**: viagens com timeline cronológica de voos, hospedagens, aluguéis de carro e outros transportes | v2.0.0 | ✅ Concluído |
| Voos vinculados a uma viagem via associação many-to-many, sem duplicar `FlightEntity` ("Novo voo" reaproveita 100% o formulário/lógica de Meus Voos; "Vincular voo existente" só associa) | v2.0.0 | ✅ Concluído |
| Indicadores do cabeçalho da viagem por categoria (✈ voos, 🚌 ônibus, 🚆 trem, ⛴️ embarcação, 🏨 hospedagens, 🚗 carros), sem agrupar transportes | v2.0.0 | ✅ Concluído |
| Cadastro/edição/vínculo de **voos passados** passou a ser permitido (antes bloqueado pelo DatePicker) | v2.0.0 | ✅ Concluído |
| "Meus Voos" virou visão puramente operacional (só futuros) sem apagar voos passados do banco — resolve a antiga limitação "sem histórico de voos passados" (ver v1.3 na seção 5, agora entregue) | v2.0.0 | ✅ Concluído |
| Datas sugeridas automaticamente (Data Inicial da viagem) em todo item novo criado a partir da tela da viagem | v2.0.0 | ✅ Concluído |
| Validação de intervalo de datas (data final ≥ inicial) em Viagem, Hospedagem e Aluguel de Carro | v2.0.0 | ✅ Concluído |
| Backup estendido com seção "Minhas Viagens" (`BackupData v6`), retrocompatível | v2.0.0 | ✅ Concluído |
| Renomeação do app para **Trip Control** (era "Lounge Flight Control"); `applicationId`/package/assinatura inalterados | v2.0.0 | ✅ Concluído |
| Prefixo de backup renomeado para `tripcontrol-backup-*`, com compatibilidade total com backups antigos (`lfc-backup-*`/`lfc-bkp-*`) | v2.0.0 | ✅ Concluído |
| Correções de UI: diálogo de exclusão de viagem (botão cortado + espaçamento), código de voo duplicado na timeline, contador de transportes no cabeçalho, espaço vazio no teclado da busca de Salas VIP | v2.0.0 | ✅ Concluído |
| Card "Viagens" no painel de indicadores da Home (junto de Cartões/Salas/Voos) | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Horários obrigatórios de check-in/check-out na hospedagem (padrão 12:00, editável) + campo opcional de observações | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Timeline com ordenação 100% cronológica (data + hora), sem chaves sintéticas de início/fim de dia para hospedagem | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Feedback visual (indicador de progresso + botão desabilitado) durante o backup na nuvem | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Lista de "Viagens" dividida em futuras/em andamento + "Viagens anteriores" (condicional, sem alterar layout do card) | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Bottom Navigation reordenada (Início/Viagens/Voos/Salas/Cartões) + rename "Minhas Viagens" → "Viagens" em todos os textos visíveis | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Formulário "Nova Viagem": campos renomeados ("Cidade/Estado de destino", "País") + "País" pré-preenchido com "Brasil" ao criar (texto livre, editável) | v2.0.0 (pós-lançamento) | ✅ Concluído |
| ~~Easter egg de 7 toques em "Sobre" (Configurações) reproduzindo a animação do avião da splash screen; lógica extraída para componente reutilizável `PlaneCrossAnimation`~~ — removido na v2.4.4 (animação reaproveitada como saída do app); substituído por um Easter Egg diferente na v2.4.7 | v2.0.0 (pós-lançamento) | ⚠️ Substituído (ver v2.4.7) |
| "Viagens anteriores" virou seção expansível (recolhida por padrão, sem persistir estado) em vez de sempre visível | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Categorias da viagem (Trabalho/Lazer/Amigos/Casal/Sozinho, multi-seleção, tags reaproveitadas de Ida/Volta/Conexão) — cadastro e exibição no detalhe | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Observação (descrição) da viagem exibida no cabeçalho do detalhe, 1 linha com reticências | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Voo na timeline da viagem passou a exibir "COMPANHIA, VOO 1234" em vez de só o número | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Check-out de hospedagem e devolução de aluguel de carro agora default para a Data Final da viagem (antes usavam a Data Inicial, como o check-in/retirada) | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Título da tela de Voos alterado para "Meus Voos Ativos" (bottom nav inalterada) | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Fonte do nome da viagem no card da lista discretamente reduzida (novo estilo `travelName`, sem afetar `tripCode` usado na Home) | v2.0.0 (pós-lançamento) | ✅ Concluído |
| "Vincular voo existente" mostra só voos ativos, reaproveitando a regra de "Voos Ativos" (`FlightEntity.isActive()`) | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Excluir um voo em "Voos Ativos" não apaga mais o histórico de nenhuma viagem vinculada (`hiddenFromActive`); remoção dentro da viagem virou ação separada ("Remover desta viagem") | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Outros transportes ampliados para 6 tipos (Ônibus/Trem/Embarcação/Helicóptero/A pé/A cavalo), ícones próprios para cada um — Helicóptero/A pé/A cavalo removidos da seleção pouco depois, ver linha abaixo | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Tipos de hospedagem ampliados para 6 opções (Hotel/Airbnb/Pousada/Hostel/Motel/Casa dos outros), compatível com registros já salvos — Motel/Casa dos outros removidos da seleção pouco depois, ver linha abaixo | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Indicadores do cabeçalho da viagem (voos/hospedagens/carros/transportes) só aparecem quando a contagem é maior que zero | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Ícones de "Helicóptero" e "A cavalo" trocados por opções mais apropriadas | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Exibição padronizada de voos: "Companhia Aérea - Voo 1234" (Title Case, acentos preservados) na timeline e em "Vincular voo existente" | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Categorias da viagem reordenadas (Amigos/Casal/Lazer/Sozinho/Trabalho), sem migração de dados | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Corrigido diálogo "Deseja sair sem salvar?" ao criar voo de dentro de uma viagem (`BackHandler` gated, mesmo padrão de `TravelEditScreen`) | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Título da tela de Voos: "Meus Voos Ativos" → "Voos Ativos" | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Cards estatísticos da Home reordenados para Viagens/Voos/Salas/Cartões | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Accent Color auditado nas telas Viagens e Voos Ativos — já conforme, nenhuma mudança de código necessária | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Backup em nuvem "inteligente": sincronização pendente com upload disparado por 5min de inatividade, app em segundo plano ou ação manual — nunca mais um upload por alteração isolada; mesmo JSON/pasta/retenção de 3 backups | v2.0.0 (pós-lançamento) | ✅ Concluído |
| "Helicóptero", "A pé" e "A cavalo" removidos da seleção de tipo de transporte (formulário volta a oferecer só Ônibus/Trem/Embarcação); itens já salvos com esses tipos continuam funcionando e exibindo normalmente | v2.0.0 (pós-lançamento) | ✅ Concluído |
| Opção "Outro" adicionada ao tipo de transporte (ícone e indicador próprios no cabeçalho da viagem) | v2.0.0 (pós-lançamento) | ✅ Concluído |
| "Motel" e "Casa dos outros" removidos da seleção de tipo de hospedagem, substituídos por "Outro"; hospedagens já salvas com os tipos antigos continuam funcionando e exibindo normalmente | v2.0.0 (pós-lançamento) | ✅ Concluído |
| **v2.1.0**: Indicador de progresso da restauração corrigido — "Restaurar da Nuvem" mostra seu próprio estado de carregamento ("Restaurando da Nuvem…"), em vez de acionar por engano o indicador do botão "Backup na Nuvem"; lógica de backup/restauração inalterada | v2.1.0 | ✅ Concluído |
| **v2.1.0**: `versionCode` 10 → 11, `versionName` "2.0.0" → "2.1.0" | v2.1.0 | ✅ Concluído |
| "Configurações de Voos" reativado no menu de Configurações (tela/ViewModel/Repository já existiam, apenas reconectados à interface) | v2.1.1 (pós-lançamento) | ✅ Concluído |
| Configuração de API de voos (provedor + chave) removida da interface — passou a ser gerenciada exclusivamente pelo desenvolvedor | v2.1.1 (pós-lançamento) | ✅ Concluído |
| Companhias aéreas padrão: exclusão bloqueada e nome/IATA somente leitura; companhias personalizadas continuam totalmente editáveis/excluíveis | v2.1.1 (pós-lançamento) | ✅ Concluído |
| **v2.1.1**: Cadastro de voo substituído de `ModalBottomSheet` para tela completa (`FlightFormScreen`), reaproveitando 100% da lógica/ViewModel/validações/API/notificações existentes | v2.1.1 | ✅ Concluído |
| Horário de chegada do voo — novo campo opcional, preenchido pela API quando disponível, retrocompatível com voos antigos | v2.1.1 | ✅ Concluído |
| Autocomplete de cidade/hospedagem/locadora/empresa passou a sugerir também valores já cadastrados no app (não só o histórico dedicado) | v2.1.1 | ✅ Concluído |
| Avisos antes de excluir dados vinculados: companhia personalizada (quantos voos afetados), cartão (quantos benefícios/utilizações serão apagados), remoção de programa com histórico durante edição do cartão | v2.1.1 | ✅ Concluído |
| Tag de classificação do voo (Ida/Volta/Conexão) na timeline: estilo "pill" substituído por texto discreto abaixo do horário | v2.1.1 (pós-lançamento) | ✅ Concluído |
| Horário de chegada em Outros Transportes — mesmo campo/comportamento do voo; timeline passou a reaproveitar o mesmo padrão visual dos voos (faixa partida→chegada + tag) | v2.1.1 (pós-lançamento) | ✅ Concluído |
| **v2.1.2**: Ano exibido no cabeçalho de cada dia da timeline (ex.: "3 FEV. 2027") | v2.1.2 | ✅ Concluído |
| Ícone do card na timeline gira conforme o sentido do trecho (Ida 0°, Volta 180°, Conexão 90°) — mesmo ícone Material, sem novo recurso gráfico | v2.1.2 | ✅ Concluído |
| **v2.1.2**: `versionCode` 12 → 13, `versionName` "2.1.1" → "2.1.2" | v2.1.2 | ✅ Concluído |
| **v2.1.3**: Categoria de viagem "Família" | v2.1.3 | ✅ Concluído |
| Múltiplos destinos por viagem (destino principal preservado; destinos extras em estrutura própria, retrocompatível) | v2.1.3 | ✅ Concluído |
| Hospedagem: campos de cidade e estado/país, pré-preenchidos do destino principal da viagem | v2.1.3 | ✅ Concluído |
| Seleção de datas por intervalo único (Material 3) em Viagem, Hospedagem e Aluguel de veículo, substituindo os seletores duplos | v2.1.3 | ✅ Concluído |
| Validação de datas dentro do período da viagem para voos, hospedagens, aluguéis e outros transportes | v2.1.3 | ✅ Concluído |
| Sincronização do horário de devolução do aluguel de veículo com a retirada, até edição manual | v2.1.3 | ✅ Concluído |
| Autocomplete limitado a 3 sugestões visíveis, com rolagem interna para as demais | v2.1.3 | ✅ Concluído |
| Viagens anteriores agrupadas por ano na tela "Viagens" | v2.1.3 | ✅ Concluído |
| Ícone de Outros Transportes deixou de girar na timeline (rotação mantida apenas para voos) | v2.1.3 | ✅ Concluído |
| Correção: rolagem/estado da lista de viagens preservados ao voltar da tela de detalhe | v2.1.3 | ✅ Concluído |
| Correção: texto duplicado no card "Voos ativos" do painel inicial | v2.1.3 | ✅ Concluído |
| Correção: símbolo "+" duplicado no botão de adicionar destino | v2.1.3 | ✅ Concluído |
| Correção: cabeçalho do seletor de intervalo de datas quebrando em várias linhas | v2.1.3 | ✅ Concluído |
| Correção: nomes dos aeroportos ausentes na primeira abertura da edição de voo (condição de corrida) | v2.1.3 | ✅ Concluído |
| **v2.1.3**: `versionCode` 13 → 14, `versionName` "2.1.2" → "2.1.3" | v2.1.3 | ✅ Concluído |
| **v2.2.0**: Perfil do Viajante — nova tela de estatísticas históricas (resumo + 6 categorias expansíveis: Viagens, Destinos, Voos, Hospedagens, Aluguel de veículos, Outros transportes), acessível pela tela "Viagens" | v2.2.0 | ✅ Concluído |
| **v2.2.0**: `versionCode` 14 → 15, `versionName` "2.1.3" → "2.2.0" | v2.2.0 | ✅ Concluído |
| **v2.2.1**: Novo tipo "Carro" em Outros Transportes, com ícone próprio distinto do de Aluguel de Veículos | v2.2.1 | ✅ Concluído |
| **v2.2.1**: "Viagens anteriores" agrupadas em accordion por ano — apenas um ano expandido por vez, com animação suave | v2.2.1 | ✅ Concluído |
| **v2.2.1**: Exibição de todos os destinos cadastrados na tela de detalhe da viagem (antes só o primeiro aparecia) | v2.2.1 | ✅ Concluído |
| **v2.2.1**: Autocomplete no campo País, seguindo o mesmo padrão do campo Cidade | v2.2.1 | ✅ Concluído |
| **v2.2.1**: Pluralização correta (singular/plural) em todas as frases do Perfil do Viajante, via recursos `<plurals>` do Android | v2.2.1 | ✅ Concluído |
| **v2.2.1**: `versionCode` 15 → 16, `versionName` "2.2.0" → "2.2.1" | v2.2.1 | ✅ Concluído |
| **v2.2.2**: Filtros de Salas VIP por programa gerados dinamicamente a partir dos programas cadastrados (substituiu a lista fixa de 5 programas) | v2.2.2 | ✅ Concluído |
| Ícone de "Como chegar" no detalhe da sala trocado por um ícone de rota, distinto do de "Localização" | v2.2.2 | ✅ Concluído |
| Indicação discreta (esmaecimento nas bordas) de rolagem horizontal no resumo do Perfil do Viajante | v2.2.2 | ✅ Concluído |
| Seletor manual de tema (Claro/Escuro/Seguir o sistema) em Configurações → Aparência | v2.2.2 | ✅ Concluído |
| Primeira instalação passou a iniciar em Tema Escuro por padrão (antes seguia o sistema); preferências já salvas não são alteradas | v2.2.2 | ✅ Concluído |
| Componente único de chip (`AppChip`) substituindo as implementações duplicadas em Salas VIP, Cartões, Sala VIP, Outros Transportes/Meios Próprios e Categorias de Viagem | v2.2.2 | ✅ Concluído |
| Diálogo de exclusão padronizado (`AppDeleteDialog`) aplicado a Salas VIP, Programas, Histórico e Viagens (mesmo padrão já usado em Cartões) | v2.2.2 | ✅ Concluído |
| Confirmação da restauração pela nuvem padronizada com o mesmo componente da importação local (dados substituídos, ação destrutiva/irreversível, categorias restauradas) | v2.2.2 | ✅ Concluído |
| Backup automático diário (13:09), além do backup por inatividade de 5 min já existente — só roda se houver alterações pendentes; recupera na próxima abertura se o app estava fechado no horário | v2.2.2 | ✅ Concluído |
| Histórico de backups na nuvem aumentado de 3 para 7 | v2.2.2 | ✅ Concluído |
| Corrigido: card "Próximo Voo" da Home continuava mostrando um voo já excluído de "Voos Ativos" quando ele estava vinculado a uma viagem (`hiddenFromActive` não era considerado no filtro da Home) | v2.2.2 | ✅ Concluído |
| Tag de status do Check-in no card "Próximo Voo" da Home, ao lado da tag de dias restantes, reaproveitando a mesma regra por companhia já usada em "Meus Voos Ativos"; só aparece enquanto o check-in está aberto | v2.2.2 | ✅ Concluído |
| Copiar localizador do voo ao toque (Home e Meus Voos Ativos), com aviso discreto, sem nenhuma alteração visual nos campos | v2.2.2 | ✅ Concluído |
| Layout de Outro Transporte e Meios Próprios reorganizado (Data/Localizador e horários agrupados lado a lado); nenhuma validação ou regra de negócio alterada | v2.2.2 | ✅ Concluído |
| **v2.2.2**: `versionCode` 16 → 17, `versionName` "2.2.1" → "2.2.2" | v2.2.2 | ✅ Concluído |
| **v2.2.3**: Backup automático na nuvem simplificado para agendamento diário único (13:09) — removidos os gatilhos de debounce de 5 min e de segundo plano | v2.2.3 | ✅ Concluído |
| Subtítulos de Exportar/Importar Backup simplificados | v2.2.3 | ✅ Concluído |
| **v2.2.3**: `versionCode` 17 → 18, `versionName` "2.2.2" → "2.2.3" | v2.2.3 | ✅ Concluído |
| **v2.2.5**: Hospedagem e Aluguel de Veículo voltaram a usar seletores de data independentes (check-in/check-out e retirada/devolução não sincronizam mais automaticamente) | v2.2.5 | ✅ Concluído |
| **v2.2.5**: `versionCode` 18 → 20, `versionName` "2.2.3" → "2.2.5" | v2.2.5 | ✅ Concluído |
| **v2.3.0**: Nova base oficial de aeroportos — migração da lista hardcoded para `airports_tripcontrol.json` (6.086 aeroportos: 6.071 OpenFlights + 15 exclusivos do Trip Control, campo `source`) | v2.3.0 | ✅ Concluído |
| Novo algoritmo de relevância na busca de aeroportos (4 níveis de prioridade, restrito a IATA/cidade) | v2.3.0 | ✅ Concluído |
| Autocomplete de aeroporto: exibição apenas do aeroporto correspondente após perda de foco do campo | v2.3.0 | ✅ Concluído |
| **v2.3.0**: `versionName` "2.2.5" → "2.3.0" (`versionCode` mantido em 20) | v2.3.0 | ✅ Concluído |
| **v2.3.1**: `versionCode` 20 → 21, `versionName` "2.3.0" → "2.3.1" (bump de versão apenas, sem mudança funcional) | v2.3.1 | ✅ Concluído |
| Busca em "Viagens" expande automaticamente "Viagens anteriores" quando encontra resultados só ali, restaurando o estado anterior ao limpar a busca | v2.3.2 | ✅ Concluído |
| Notificação "Prepare as malas", disparada 7 dias antes do início da viagem às 13:09, com deep link para a Timeline; agendada/reagendada no CRUD de viagem | v2.3.2 | ✅ Concluído |
| **v2.3.2**: `versionCode` 21 → 22, `versionName` "2.3.1" → "2.3.2" | v2.3.2 | ✅ Concluído |
| Reorganização da tela de Backup: seções "Dados" e "Nuvem" unificadas em um único bloco "Backup", com renomeação de itens (Backup Local, Importar Backup Local, Restaurar Backup da Nuvem) | v2.3.4 | ✅ Concluído |
| Campo "Assento" opcional no cadastro de voo (máx. 6 caracteres, maiúsculas, letras e números), persistido e incluído em todos os mecanismos de backup/restauração | v2.3.4 | ✅ Concluído |
| **v2.3.4**: `versionCode` 23 → 24, `versionName` "2.3.3" → "2.3.4" | v2.3.4 | ✅ Concluído |
| Flip 3D (frente/verso) no card "Próximo Voo" (Tela Inicial) e em todos os cards de "Voos Ativos" — estado nunca persistido | v2.3.5 | ✅ Concluído |
| Refinamento: animação de flip mais suave (380ms, `FastOutSlowInEasing`) | v2.3.5 | ✅ Concluído |
| Refinamento: primeiro card de "Voos Ativos" com layout próprio (não reutiliza mais o componente da Tela Inicial) | v2.3.5 | ✅ Concluído |
| Refinamento: altura da frente e do verso igualada nos cards de "Voos Ativos" (partida/chegada lado a lado no verso) | v2.3.5 | ✅ Concluído |
| **v2.3.5**: `versionCode` 24 → 25, `versionName` "2.3.4" → "2.3.5" | v2.3.5 | ✅ Concluído |
| Correção crítica: editar um voo vinculado a uma viagem apagava o vínculo (`INSERT OR REPLACE` cascade) — corrigido para `UPDATE` real | v2.3.6 | ✅ Concluído |
| Verso dos cards de voo com estrutura de linhas fixa — altura nunca varia entre voos ou durante o flip | v2.3.6 | ✅ Concluído |
| **v2.3.6**: `versionCode` 25 → 26, `versionName` "2.3.5" → "2.3.6" | v2.3.6 | ✅ Concluído |
| Correção: badge "Check-in" desalinhado no card "Próximo Voo" (margem esquerda ausente) | v2.3.7 | ✅ Concluído |
| Confiabilidade das notificações: reconciliação de alarmes a cada abertura do app (`AlarmReconciler`), além de boot/atualização | v2.3.7 | ✅ Concluído |
| **v2.3.7**: `versionCode` 26 → 27, `versionName` "2.3.6" → "2.3.7" | v2.3.7 | ✅ Concluído |
| Confiabilidade das notificações: reconciliação periódica via `WorkManager` (a cada 12h, sobrevive a reboot sem depender do usuário abrir o app) | v2.3.8 | ✅ Concluído |
| Solicitação de isenção de otimização de bateria (mesmo padrão de UX do pedido de permissão de notificações) | v2.3.8 | ✅ Concluído |
| Logs de diagnóstico da infraestrutura de notificações, ativos apenas em builds DEBUG | v2.3.8 | ✅ Concluído |
| **v2.3.8**: `versionCode` 27 → 28, `versionName` "2.3.7" → "2.3.8" | v2.3.8 | ✅ Concluído |
| Revisão final: `BootReceiver` passou a enfileirar `WorkManager` em vez de rodar reconciliação inline (elimina risco do limite de 10s do `goAsync()`) | v2.3.9 | ✅ Concluído |
| Revisão final: alarmes órfãos corrigidos ao excluir uma viagem junto com seus voos vinculados | v2.3.9 | ✅ Concluído |
| Revisão final: restaurar/importar um backup agora reconcilia os alarmes automaticamente | v2.3.9 | ✅ Concluído |
| **v2.3.9**: `versionCode` 28 → 29, `versionName` "2.3.8" → "2.3.9" | v2.3.9 | ✅ Concluído |
| Correção: pedido de isenção de otimização de bateria não repete mais a cada abertura do app (preferência persistida) | v2.3.10 | ✅ Concluído |
| **v2.3.10**: `versionCode` 29 → 30, `versionName` "2.3.9" → "2.3.10" | v2.3.10 | ✅ Concluído |
| Backup automático em nuvem passa a rodar via `WorkManager` (`CloudBackupWorker`), independente do app estar aberto — mesma regra de no máximo 1 upload/dia | v2.3.11 | ✅ Concluído |
| **v2.3.11**: `versionCode` 30 → 31, `versionName` "2.3.10" → "2.3.11" | v2.3.11 | ✅ Concluído |
| Notificações de voo passam a validar a janela antes de exibir (descarta notificação já obsoleta); botão de Check-in oculto na 1h final antes da partida; card "Próximo Voo" avança automaticamente ao decolar; notificações com deep link para a Timeline da viagem vinculada (ou Home, novo deep link `loungeflightcontrol://home`) | v2.4.1 | ✅ Concluído |
| **v2.4.1**: `versionCode` 31 → 33 (ver nota sobre o salto no `CHANGELOG.md`), `versionName` "2.3.11" → "2.4.1" | v2.4.1 | ✅ Concluído |
| Regra de "voo ativo" unificada (`FlightEntity.isActive()`): um voo some de "Próximo Voo"/"Voos Ativos"/"Vincular voo existente" imediatamente ao decolar ou virar o dia | v2.4.4 | ✅ Concluído |
| Easter egg de 7 toques em "Sobre" (existente desde v2.0.0) removido; a mesma animação do avião passou a ser a animação oficial de saída do app | v2.4.4 | ✅ Concluído |
| **v2.4.2/v2.4.3**: parâmetro `reversed` em `PlaneCrossAnimation`/`SplashScreen` (espelhamento horizontal, não reversão de tempo) — viabiliza a animação de saída acima | v2.4.2–v2.4.3 | ✅ Concluído |
| Confirmação de saída do app com toque duplo no Back (~2s de janela, sem toast/diálogo) na tela Início | v2.4.5 | ✅ Concluído |
| Causa raiz da perda de posição da lista de "Viagens" corrigida (guard de transição no `LaunchedEffect` de busca, que colapsava "Viagens anteriores" a cada retorno da tela) | v2.4.6 | ✅ Concluído |
| Novo Easter Egg: 7 toques em "Sobre" → ícone info/flight em crossfade, glow no badge e decolagem diagonal com contrail, reproduzindo a especificação de movimento fornecida pelo design | v2.4.7 | ✅ Concluído |
| **v2.4.4 a v2.4.7**: `versionCode` 33 → 39, `versionName` "2.4.1" → "2.4.7" | v2.4.4–v2.4.7 | ✅ Concluído |
| Portão de embarque (gate) nas notificações "Embarque aberto"/"Embarque fechando" — implementado, preparado como v2.4.10 (nunca publicada) e **revertido integralmente** após testes reais confirmarem que a AeroDataBox não retorna `originGate` de forma confiável na janela útil (50–80 min antes da partida); o backend Cloud Run continua retornando o campo, apenas não é mais consumido pelo Android | v2.4.11 | ⏸️ Revertido |
| Novos valores de exemplo no formulário de voo: Assento `12A` → `6C`, Localizador `DFP123` → `TRIPTC` (preservado na reversão do gate) | v2.4.10 | ✅ Concluído |
| **v2.4.8 a v2.4.11**: `versionCode` 39 → 43, `versionName` "2.4.7" → "2.4.11" (v2.4.8/v2.4.9 sem detalhamento — não documentadas por instrução explícita das respectivas entregas; v2.4.10 preparada mas nunca publicada) | v2.4.8–v2.4.11 | ✅ Concluído |
| Salas VIP: campo de origem `isCustom` (STANDARD/USER), backfill único para salas já existentes/restauradas, e filtro "Minhas Salas" combinável com os demais filtros | v2.4.14 | ✅ Concluído |
| Vincular voo existente: voos fora do período da viagem permanecem visíveis (opacos, não selecionáveis) com aviso "Voo fora do seu período de viagem" ao toque, em vez de serem ocultados | v2.4.14 | ✅ Concluído |
| Removido o card automático "Complete sua viagem" (estado `NO_TRANSPORT` do onboarding da Home) — viagem sem transporte complementar não mostra mais nenhum card no lugar | v2.4.14 | ✅ Concluído |
| **v2.4.12 a v2.4.14**: `versionCode` 43 → 46, `versionName` "2.4.11" → "2.4.14" (v2.4.12/v2.4.13 sem detalhamento — não documentadas por instrução explícita das respectivas entregas) | v2.4.12–v2.4.14 | ✅ Concluído |
| Fix: origem de sala custom podia ser perdida ao restaurar backup — `isCustom` agora é forçado corretamente na reinserção, em vez de confiar no valor serializado | v2.4.15 | ✅ Concluído |
| Salas VIP: filtros Todos/Nacionais/Internacionais/Minhas Salas unificados em uma única linha mutuamente exclusiva (duas linhas de filtro no total, em vez de três) | v2.4.15 | ✅ Concluído |
| Vincular voo existente: data dos cards passou a respeitar o idioma do app (DD-MM-AAAA em português, MM-DD-AAAA em inglês) | v2.4.15 | ✅ Concluído |
| **v2.4.15**: `versionCode` 46 → 47, `versionName` "2.4.14" → "2.4.15" | v2.4.15 | ✅ Concluído |
| Base de cidades local (IBGE + GeoNames, 26.829 registros) com o componente `CitySelector` — busca offline, sem texto livre, sem API externa | v2.5.0 | ✅ Concluído |
| Campos "Cidade/Estado" + "País" de Viagens (destino principal e destinos extras) e Hospedagem unificados em um único campo estruturado (city/state/country/countryCode) | v2.5.0 | ✅ Concluído |
| Migração automática (uma vez) de localizações antigas em texto livre para a nova estrutura, só quando há correspondência exata e sem ambiguidade | v2.5.0 | ✅ Concluído |
| **v2.5.0**: `versionCode` 47 → 48, `versionName` "2.4.15" → "2.5.0" | v2.5.0 | ✅ Concluído |
| *(lacuna documental: v2.5.1 a v2.9.5 não têm registro narrativo disponível nesta atualização — ver `CHANGELOG.md` para o que existe)* | v2.5.1–v2.9.5 | ❔ Não reconstruído |
| Filtro "Próxima viagem" em Salas VIP, usando a mesma lógica de seleção de próxima viagem/aeroportos já usada na Home (`NextTripResolver`, única fonte de verdade) | v2.10.9 | ✅ Concluído |
| Filtros de Salas VIP deixaram de ser mutuamente exclusivos: programas combinam via OR entre si, os demais filtros (Próxima viagem/Nacional/Internacional/Minhas Salas) combinam via AND | v2.10.10 | ✅ Concluído |
| Seção "Salas para sua próxima viagem" da Home passou a cruzar também Nacional/Internacional do voo, não só o aeroporto | v2.10.10 | ✅ Concluído |
| **Módulo Viajantes**: cada viagem ganha seus próprios participantes (nunca um cadastro global de pessoas); proprietário do app sempre incluído e nunca removível, propagação automática do nome | v3.1.0 | ✅ Concluído |
| **Backup em 11 categorias** (Pessoas, Despesas e Acertos e Guia de Viagem como categorias próprias; tema "Seguir o sistema" e preferências no backup; dependências entre categorias; importação só com as categorias do arquivo) e correção das estatísticas/ranking de companheiros | v3.3.67 | ✅ Concluído |
| **Cadastro Global de Pessoas** (Configurações → Cadastros → Pessoas), seleção de pessoas na viagem, inativação/reativação e estatísticas de **Companheiros de viagem** no Perfil do Viajante — supera o "nunca um cadastro global" da linha acima; migração automática dos viajantes existentes | v3.3.65 | ✅ Concluído |
| **Módulo Despesas e Acertos**: despesas por viagem com rateio (igual/personalizado) entre Viajantes, multimoeda sem conversão, fechamento com cálculo de acertos por moeda, marcar como pago | v3.1.0 | ✅ Concluído |
| 194 testes automatizados (JUnit/Robolectric) adicionados a partir do módulo de Despesas — cálculo de rateio, cálculo de acertos, fluxo completo contra Room em memória, compatibilidade de backup | v3.1.0 | ✅ Concluído |
| Refinamentos de Despesas/Acertos: mensagem de diferença no rateio personalizado com valor exato; botão "Despesas" sem sobreposição da barra de navegação; botão "Marcar como pago" alinhado à direita; "Dividir entre: Todos" quando o rateio cobre todos os viajantes; nova despesa inicia com "Todos" pré-selecionado | v3.1.1 | ✅ Concluído |
| **Auditoria de segurança completa** (somente leitura) — ver `KNOWN_ISSUES.md` § 5 para os achados e o plano de correção priorizado; nenhuma correção foi implementada como parte dessa auditoria | 2026-08-31 | ✅ Concluído (auditoria); correções pendentes |
| Card "Informações" da Home: mensagem especial no último dia da viagem em andamento ("Hoje é seu último dia em [Cidade, UF]. É hora de dar tchau!"), substituindo a mensagem padrão só nesse dia | v3.1.2 | ✅ Concluído |
| Animação (pop + 8 partículas) ao favoritar uma Sala VIP na tela de detalhe, reaproveitando a cor já usada pelo ícone de estrela | v3.1.2 | ✅ Concluído |
| Botão "Salvar" em Configurações → Idioma e Região: idioma, formato de data e formato de hora passam a ser aplicados imediatamente ao tocar em Salvar, sem precisar fechar e reabrir o app | v3.1.3 | ✅ Concluído |
| Botão "Ver Acertos" na tela Despesas (abaixo de "Reabrir despesas") para reacessar os acertos já calculados após fechar as despesas, sem recalcular | v3.1.4 | ✅ Concluído |
| Botões "Editar despesa" e "Excluir despesa" ficam opacos/inativos em despesa fechada — toque mostra aviso em vez de executar a ação | v3.1.4 | ✅ Concluído |
| Botão de pesquisa de status do voo (lupa) em "Voos Ativos" — abre uma busca do Google já pronta com companhia, número, origem, destino e data do voo | v3.1.5 | ✅ Concluído |
| Easter egg: 3 toques no nome da viagem exibem a quantidade de dias da viagem (contagem inclusiva), sem indicação visual do recurso | v3.1.5 | ✅ Concluído |
| Detalhamento dos acertos: tocar num card de Acertos expande e mostra as despesas que compõem exclusivamente a parcela do devedor | v3.1.6 | ✅ Concluído |
| Correção: fluxo "Salvar e Adicionar Volta" pré-preenche a data do voo de volta com a data final da viagem (quando o voo está associado a uma) | v3.1.7 | ✅ Concluído |
| Correção: toques rápidos repetidos num card da tela Viagens não abrem mais múltiplas instâncias da tela de detalhes | v3.1.7 | ✅ Concluído |
| Correção (auditoria completa): mesma proteção contra toques rápidos aplicada a mais 15 pontos do app (Salas VIP, Cartões, Despesas, Voos, edição de Viagem) | v3.2.0 | ✅ Concluído |
| Correção: fluxo "Salvar e Adicionar Volta" pré-preenche a data do voo de volta com a data final da viagem, quando associado a uma | v3.2.0 | ✅ Concluído |
| Correção: mensagem do último dia da viagem some no horário de partida do voo de volta vinculado, quando existe um | v3.2.0 | ✅ Concluído |
| "Gasto por você" na tela Despesas — quanto o usuário efetivamente gastou na viagem, descontando acertos já pagos | v3.2.0 | ✅ Concluído |
| Novo módulo "Guia de Viagem": catálogo pessoal de lugares/contatos por viagem (nome obrigatório, categoria/endereço/contato/observação opcionais), incluído no backup | v3.2.0 | ✅ Concluído |
| Correção: viagem com voo de volta já partido no último dia agora avança para a próxima viagem futura (ou some), em vez de cair para a mensagem genérica de viagem em andamento | v3.2.1 | ✅ Concluído |
| Guia de Viagem: campos Cidade (a partir das cidades da viagem) e Telefone (teclado numérico, separado de Contato); Endereço/Contato com primeira letra maiúscula | v3.2.1 | ✅ Concluído |
| Guia de Viagem: registro salvo abre em modo de visualização (com botão Editar); tocar em Nome/Telefone/Endereço copia o valor | v3.2.1 | ✅ Concluído |
| Resumo financeiro em Despesas ganhou 4 valores (Total, Devem a você, Você deve, Gasto por você), substituindo o antigo "Gasto por você" isolado; campos de Valor Pago (com moeda) adicionados a Hospedagem/Aluguel de Carro/Outro Transporte, com integração para criar uma despesa a partir do valor pago; campos de valor em dinheiro/milhas adicionados a Voos | v3.3.6 | ✅ Concluído |
| Despesa criada a partir do Valor Pago de Hospedagem/Aluguel/Outro Transporte passou a suportar **atualizar** a despesa vinculada (`linkedExpenseId`) em vez de sempre criar uma nova, ao reeditar o Valor Pago | v3.3.7 (confirmado no código) | ✅ Concluído |
| Excluir um registro de Hospedagem/Aluguel/Outro Transporte com despesa vinculada passou a oferecer excluir a despesa junto, preservá-la, ou cancelar; indicadores de status ✓/!/? adicionados ao resumo financeiro de Despesas | v3.3.8 (confirmado no código) | ✅ Concluído |
| Componente `MoneyAmountField` unificado para todos os campos de valor monetário do app (Voos, Hospedagem, Aluguel de Carro, Outro Transporte, Despesas) | v3.3.6–v3.3.9 (confirmado no código) | ✅ Concluído |
| Remoção de `AeroDataBoxProvider.kt` (chamada direta à RapidAPI, código morto desde a introdução do backend Cloud Run) | Não identificado no código atual qual versão exata — confirmado presente no estado atual (pós-v3.3.9) | ✅ Concluído |
| *(lacuna documental: o conteúdo exato de v3.3.10–v3.3.14, versão real atualmente configurada em `app/build.gradle.kts`, não pôde ser reconstruído nesta auditoria além do que está listado acima — ver `CHANGELOG.md` para a nota de lacuna)* | v3.3.10–v3.3.14 | ❔ Não reconstruído |

---

## 4. Curto Prazo — Planejado

**Horizonte: 1–3 meses**
**Foco: Qualidade, confiabilidade e issues abertas de KNOWN_ISSUES.md**

Esta seção lista apenas o que **continua genuinamente aberto** hoje (v2.5.0). Itens já corrigidos (backup atômico, exit dialog do voo, amenidades do seed, minificação do release) foram removidos daqui — ver seção 3.5 para o histórico de entregas e `KNOWN_ISSUES.md` para os detalhes técnicos completos de cada issue abaixo.

---

### 4.1 Correções Abertas (de KNOWN_ISSUES.md)

#### ~~Badge "Acesso" preciso na HomeScreen~~ — encerrado como decisão de produto (v3.3.64)
- **Decisão (2026-11-10):** o selo "Acesso" continua significando "um cartão seu cobre esta sala", independente de saldo. Não implementar a solução abaixo; o texto original fica só como registro.
- **Issue:** ISSUE-003 (Medium) — `AccessChecker.isCoberta()` não verifica saldo real nem vencimento. Usuário vê badge "Acesso" com 0 visitas restantes.
- **Impacto:** Constrangimento na porta da sala VIP — expectativa falsa de acesso.
- **Solução:** Incluir `utilizacoes` no cálculo de `HomeUiState` e usar `SaldoCalculator.isDisponivel()` dentro de `isCoberta()`.
- **Esforço:** Médio (mudança no HomeViewModel e AccessChecker)
- **Prioridade:** Alta

#### Aviso ao usuário sobre `SCHEDULE_EXACT_ALARM` revogado
- **Issue:** ISSUE-005 (Medium) — se a permissão de exact alarm for revogada, o app cai silenciosamente para alarmes inexatos sem avisar o usuário.
- **Impacto:** Alertas de embarque chegam atrasados sem que o usuário saiba.
- **Solução:** Ouvir o broadcast `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` (API 31+) e exibir banner na tela de Voos informando que os alertas perderam precisão.
- **Esforço:** Médio
- **Prioridade:** Média

#### Autenticação do backend de voos e remoção da chave RapidAPI exposta (auditoria 2026-08-31)
- **Issues:** SEC-001 (Alta) e SEC-002 (Alta) em `KNOWN_ISSUES.md` § 5 — o backend Cloud Run de consulta de voos não exige nenhuma autenticação do cliente, e uma chave RapidAPI real foi confirmada presente (texto puro) no APK Release já compilado, apesar de ser código morto hoje.
- **Impacto:** abuso da cota/backend do desenvolvedor por terceiros sem precisar usar o app.
- **Solução:** Play Integrity API + token de curta duração no Cloud Run (SEC-001); remover `RAPID_API_KEY`/`AeroDataBoxProvider` do projeto e rotacionar a chave (SEC-002).
- **Esforço:** Alto (item 1) / Baixo (item 2)
- **Prioridade:** Alta
- **Status (reverificado v3.3.14):** SEC-002 parcialmente concluído — `AeroDataBoxProvider.kt` foi removido do código-fonte (nenhum código-fonte lê mais `BuildConfig.DEFAULT_RAPID_API_KEY`). O bloco que lê `RAPID_API_KEY` em `app/build.gradle.kts` e o campo `DEFAULT_RAPID_API_KEY` do `BuildConfig` **ainda não foram removidos** — a chave continua sendo compilada para dentro do APK. SEC-001 (autenticação do backend) continua sem nenhuma solução implementada.

#### `BeneficioEntity.programId` sem `ON DELETE CASCADE`
- **Issue:** ISSUE-007 (Low) — a FK de `programId` não declara `onDelete`, resultando em `NO ACTION`. Risco baixo em uso normal (a UI já bloqueia a exclusão), mas sem proteção no nível do banco.
- **Solução:** Adicionar `onDelete = ForeignKey.RESTRICT` na FK, com migration de banco correspondente.
- **Esforço:** Baixo
- **Prioridade:** Baixa

---

### 4.2 Notificações Proativas

#### [v1.1] Alerta de saldo baixo de benefício
- **Descrição:** Notificação quando um benefício LIMITADO atingir 1 ou 2 visitas restantes. Ex: "Seu Priority Pass tem apenas 1 visita restante em 2026."
- **Implementação:** `WorkManager` com verificação periódica (1x por dia) comparando `SaldoCalculator.saldo()` dos benefícios ativos. Alerta dispara quando `saldo <= 2`.
- **Canal:** Canal de notificação separado do `"flight_alerts"` — ex: `"benefit_alerts"`, para o usuário poder desativar independentemente.
- **Impacto:** Alto — elimina a principal surpresa desagradável do usuário (saldo zero na porta da sala)
- **Esforço:** Médio
- **Prioridade:** Alta

#### [v1.1] Alerta de vencimento de benefício
- **Descrição:** Notificação N dias antes do vencimento de um benefício ativo com cota restante. Ex: "Seu benefício Bradesco Lounge vence em 15 dias — ainda tem 3 visitas para usar."
- **Implementação:** Mesma `WorkManager` task do alerta de saldo baixo. Calcula dias até `dataVencimento` para cada benefício LIMITADO com `saldo > 0`.
- **Impacto:** Alto — incentiva o usuário a usar benefícios antes de perder
- **Esforço:** Baixo (usa mesma infraestrutura do alerta de saldo)
- **Prioridade:** Alta

---

### 4.3 Polimento de UX

#### Estado do backup movido para `SettingsViewModel`
- **Descrição:** O fluxo de 3 etapas do backup é gerenciado por variáveis `remember` locais no `SettingsScreen`, em violação do padrão MVVM do projeto. Mover para `SettingsViewModel`.
- **Impacto:** Evita perda de estado em rotação de tela durante backup. Habilita testes futuros.
- **Esforço:** Médio (DEBT-002)
- **Prioridade:** Média

---

### 4.4 Qualidade Técnica

#### Primeiros testes unitários
- **Escopo:** `SaldoCalculator` (lógica LIMITADO/ILIMITADO/vencido), `AccessChecker.isCoberta()`, `BackupManager` (lógica de seções ativas e backward compat v1–v3).
- **Justificativa:** Esses 3 componentes têm a lógica de negócio mais crítica do app e zero cobertura atual. Qualquer mudança futura pode quebrar silenciosamente o cálculo de saldo ou a importação de backup.
- **Framework:** JUnit 4 (já declarado no `build.gradle.kts` como `testImplementation`)
- **Esforço:** Alto (DEBT-005)
- **Prioridade:** Alta — pré-requisito para qualquer refatoração segura no v1.2+

---

## 5. Mid-Term Roadmap — v1.2 a v1.5

**Horizonte: 3–12 meses**
**Foco: Novas funcionalidades de alto impacto, expansão do produto**

---

### v1.2 — Cruzamento Voo × Sala (3–5 meses)

A lacuna mais sentida na v1.0: o módulo de Voos e o módulo de Salas são completamente independentes. O usuário precisa fazer o cruzamento mentalmente. O v1.2 fecha essa lacuna.

#### Salas disponíveis por aeroporto de origem do voo
- Para cada voo cadastrado, o app exibe na `FlightCard` (ou em uma tela de detalhe do voo) as salas disponíveis no **aeroporto de origem** que o usuário tem cobertura ativa.
- Implementação: consulta `salaVipDao.getByAirport(originIata)` cruzada com `AccessChecker.getAccessOptions()` para cada sala retornada.
- UI: seção "Salas no aeroporto" dentro do card de voo, com link direto para o detalhe da sala.
- **Impacto:** Transforma o módulo de Voos no ponto de entrada natural para o fluxo completo de viagem.

#### Tela de detalhe do voo
- Bottom sheet atual mostra apenas o formulário de edição. Criar `FlightDetailScreen` separada com:
  - Dados do voo (número, data, origem→destino, horário, tipo, localizador)
  - Status de cada alerta agendado (com horário previsto)
  - Salas disponíveis no aeroporto de origem com cobertura ativa
  - Botão "Registrar visita na sala" diretamente a partir do detalhe do voo

#### Exportação para calendário (.ics)
- Exportar voos cadastrados como eventos iCalendar para Google Calendar, Apple Calendar ou qualquer app compatível.
- Evento inclui: título ("Voo LA3285 BSB→GRU"), data/hora de decolagem, localização (aeroporto de origem), notas (localizador, alertas previstos).
- Implementação: geração de string `.ics` e share via `Intent.ACTION_SEND`.
- **Impacto:** Integra o LFC ao fluxo de agenda existente do usuário sem exigir sincronização em nuvem.

---

### ~~v1.3 — Histórico de Viagens e Voos Passados~~ ✅ Concluído (v2.0.0)

Entregue pelo módulo **Viagens** (chamado "Minhas Viagens" até uma renomeação pós-lançamento — ver seção 3.5 e `PRODUCT.md` §5.7), com uma solução mais completa do que a originalmente planejada aqui: em vez de um `status = "COMPLETED"` na própria `FlightEntity`, a v2.0.0 criou o módulo de viagens como agrupador — voos passados deixaram de ser apagados (a exclusão automática em `FlightsViewModel` foi removida), e "Voos Ativos" passou a ser puramente um filtro de exibição (só futuros e não removidos manualmente), enquanto a timeline de cada viagem em "Viagens" mostra o histórico completo, incluindo voos, hospedagens, aluguéis de carro e outros transportes já realizados.

#### Estatísticas de uso
- Tela ou seção na HomeScreen com métricas básicas: total de voos realizados, total de visitas a salas VIP, salas mais frequentadas, programas mais usados.
- Dados derivados do histórico de utilizações + histórico de voos.
- **Impacto:** Entrega valor de "memória de viagem" sem adicionar complexidade de entrada de dados.

---

### v1.4 — Widget e Presença na Tela Inicial (7–9 meses)

#### Widget Android de tela inicial
- Widget `AppWidgetProvider` exibindo o próximo voo cadastrado:
  - Origem → Destino em grande
  - Companhia, número do voo, data e horário
  - Countdown: "em 3 dias" / "amanhã" / "hoje às 14:30"
  - Toque: abre o app na aba de Voos
- Tamanho inicial: 4×2 células (widget médio).
- **Impacto:** Alto — o usuário tem o próximo voo visível na tela inicial sem abrir o app.
- **Esforço:** Alto (nova superfície de UI, ciclo de vida de widget)

#### Widget compacto 2×1
- Versão menor com apenas origem→destino e countdown.
- Consideração: manter identidade visual premium (gradiente TripGradient).

---

### Expansão de Cobertura e Qualidade Técnica (horizonte original: 9–12 meses)

> **Nota:** este bloco foi rotulado "v1.5" na versão anterior deste roadmap, como estimativa de horizonte de tempo — não como a versão real. A v1.5.0 efetivamente lançada (ver seção 3.5) entregou outro escopo (Cloud Run, backup na nuvem robusto, In-App Update). Os itens abaixo permanecem no backlog, sem versão-alvo fixada.

#### Mais salas VIP no seed data
- Expansão das salas pré-cadastradas para cobrir aeroportos internacionais relevantes para o viajante brasileiro: MIA (Miami), LIS (Lisboa), LHR (Londres), CDG (Paris), GRU terminal internacional, EZE (Buenos Aires), FCO (Roma).
- Cada sala com programas aceitos reais (Priority Pass, Lounge Key, Dragon Pass predominantes internacionalmente).
- **Impacto:** App passa a ser útil em viagens internacionais, não só no Brasil.
- **Esforço:** Baixo (dados estáticos, mesmo padrão do seed atual)

#### Suporte a novos providers de lookup de voo
- Estrutura `FlightLookupProvider` já existe com interface e enum `FlightProvider`. Desde v1.5.0, o provider ativo (`CloudRunFlightProvider`) já centraliza a chamada em backend próprio — um segundo provider de dados (ex: AviationStack, FlightAware) poderia ser adicionado no lado do Cloud Run, sem necessariamente exigir mudança no app.
- Benefício: resiliência se a RapidAPI/AeroDataBox sair do ar ou atingir limite de cota.

#### Paginação no histórico de utilizações
- `HistoryScreen` carrega todas as utilizações em memória via `Flow`. Com volume alto, isso pode causar lentidão.
- Implementar `Pager` do Jetpack Paging 3 ou lazy loading manual com `LIMIT/OFFSET`.
- **Esforço:** Médio

#### ~~`exportSchema = true` e auditoria do schema Room~~ ✅ Concluído
- Habilitado em migração anterior à v1.5.0. Schemas versionados commitados em `app/schemas/`, cobrindo todas as migrações até a v25 atual.

#### Validação obrigatória de IATA no formulário de voo (LIM-008)
- O autocomplete de aeroportos (`IataSearchField`, base de 6.086 aeroportos) já existe desde a v2.3.0, mas selecionar uma sugestão continua opcional — o campo aceita qualquer string de até 4 caracteres digitada manualmente. Falta o passo de exigir que o valor final corresponda a um IATA da base antes de salvar.
- Mover o mapa `IATA_CITY_MAP` (hardcoded em `ui/components/FlightCards.kt`, usado só para exibir a cidade no card "Próximo Voo") para a camada de domínio/dados, reaproveitando `airports_tripcontrol.json` em vez de uma segunda lista separada (DEBT-003).
- **Esforço:** Médio

---

## 6. Long-Term Vision — v2+

**Horizonte: 12+ meses**
**Foco: Grandes evoluções de plataforma e arquitetura**

---

### Sincronização entre dispositivos (Cloud Sync) — ✅ Fase 1 entregue (v1.2)

**Entregue:** Backup na nuvem via Google Drive App Data Folder — login Google (Credential Manager), backup manual a qualquer momento, backup automático diário (agendado às 13:09, desde a v2.2.3) com retry offline, restore manual com seleção de backup + confirmação. Modelo "último backup vence", sem resolução de conflito automática. Ver `HANDOFF.md`, seção de Backup na Nuvem.

**Próxima fase (aberto):** sync pull automático na abertura do app com detecção de conflito por timestamp — hoje a restauração em um segundo dispositivo é ação manual do usuário ("Restaurar da Nuvem").

---

### Suporte a múltiplos perfis (de conta/login) — ainda não entregue

Hoje o app continua estritamente mono-usuário no sentido de conta/login. Uma família com titular + dependentes que compartilham cartões não consegue separar **cotas de Salas VIP**.

**Visão:** Perfis independentes com nome, avatar e conjunto de cartões/benefícios separado. Cada perfil tem seu próprio saldo de cotas e histórico de utilizações. O usuário alterna entre perfis sem reinstalar o app.

**Impacto arquitetural:** Todas as entities precisam de um campo `profileId`. Migrations seria a maior complexidade — o usuário atual vira o "Perfil 1" automaticamente.

> **Não confundir com o módulo Viajantes (v3.1.0, ver `PRODUCT.md` §5.9/§5.10 e `HANDOFF.md` seção 55):** Viajantes resolve um problema diferente — permite registrar quem mais participou de uma viagem específica, para dividir despesas entre eles. Não cria login, não separa cartões/benefícios/cotas de Salas VIP por pessoa, e (até a v3.3.64 cada viajante existia só dentro de uma viagem; desde a v3.3.65 existe um Cadastro Global de Pessoas reutilizável, mas ainda sem login nem cotas por pessoa). Este item do roadmap ("perfis de conta com cotas separadas") continua genuinamente em aberto.

---

### Modo Viagem

Tela contextual que aparece automaticamente (ou via atalho rápido) quando o usuário tem um voo marcado para hoje. Consolida em uma única view:

- Sala disponível no aeroporto de origem + qual cartão usar + saldo
- Horário de funcionamento da sala
- Countdown para cada alerta (check-in, aeroporto, embarque)
- Localizador do voo
- Botão direto "Registrar visita" ao retornar do voo

---

### OCR de Cartão de Embarque

Leitura automática do boarding pass via câmera ou galeria. O app extrai companhia, número de voo e data e preenche o formulário automaticamente.

**Dependências:** Integração com ML Kit (Google) ou CameraX + Text Recognition API. Parsing de Aztec Code (2D barcode padrão BCBP de boarding passes) é mais confiável que OCR de imagem.

**Impacto:** Elimina completamente a entrada manual do formulário de voo — o usuário só confirma.

---

### iOS (React Native ou Flutter)

A base de usuários atual é 100% Android. Uma migração de usuário para iPhone resulta em perda total dos dados (salvo backup manual prévio).

**Visão de longo prazo:** Versão iOS que consome o mesmo formato de backup JSON. O usuário exporta do Android, importa no iOS. Com cloud sync implementado, a migração seria transparente.

**Esforço:** Alto — reescrita completa em Flutter ou React Native, ou port nativo para Swift.

---

### Integração com Carteira Digital

Exibir um card de acesso à sala VIP na lock screen do Android (via Notification ou Google Wallet) quando o usuário chegar ao aeroporto (geo-fence opcional). O card mostra: sala recomendada, programa a usar, saldo restante, horário de funcionamento.

---

## 7. Icebox — Future Ideas

Ideias com potencial mas sem prioridade clara. Revisitar a cada nova versão.

---

| Feature | Descrição | Impacto | Esforço | Prioridade |
|---------|-----------|---------|---------|------------|
| **Compartilhamento de informação de sala** | Gerar texto formatado (nome, localização, programas aceitos, horários) para compartilhar via WhatsApp/email com acompanhantes | Médio | Baixo | Baixa |
| **Fotografia da sala** | Upload e exibição de fotos da sala VIP cadastradas pelo usuário. Cada sala pode ter 1–5 fotos armazenadas localmente. | Médio | Alto | Baixa |
| **Histórico de visitas por sala** | No detalhe da sala VIP, exibir linha do tempo das visitas anteriores do usuário a essa sala específica | Médio | Baixo | Baixa |
| **Renovação automática de benefício** | Ao atingir a data de vencimento de um benefício LIMITADO, oferecer "Renovar para o próximo ano" — cria novo benefício com data +1 ano e saldo resetado | Alto | Médio | Média |
| **Modo de apresentação na porta** | Tela fullscreen mostrando o programa de acesso e o nome da sala — para mostrar ao recepcionista da sala sem ter que narrar | Baixo | Baixo | Baixa |
| **Exportação PDF do histórico** | Relatório PDF com todas as utilizações do período (mês/ano), útil para reembolso corporativo | Médio | Alto | Baixa |
| **Múltiplas instâncias de sala** | Salas com múltiplos acessos no mesmo aeroporto (ex: 2 lounges da Bradesco no GRU — Doméstico e Internacional) tratadas como entidades separadas com cruzamento explícito por terminal | Alto | Alto | Média |
| **Suporte a benefício trimestral/mensal** | Campo `periodoVigencia` no `BeneficioEntity` para benefícios que renovam a cada 3 meses ou mensalmente, sem exigir recadastro manual | Médio | Alto | Média |
| **Notificação inteligente de sala no aeroporto** | Via geo-fence: quando o usuário chegar ao aeroporto de um voo cadastrado, notificação proativa mostrando qual sala usar e se ainda tem saldo | Alto | Muito alto | Baixa |
| **Campo data de início no benefício** | Adicionar `dataInicio` à `BeneficioEntity` para filtro de período correto no `SaldoCalculator` — elimina dependência da data de vencimento como âncora de período (KNOWN_ISSUES LIM-006) | Médio | Médio | Média |
| **Dark/Light mode por horário** | Alternar automaticamente para tema claro durante o dia e escuro à noite, além das opções manuais já existentes | Baixo | Baixo | Baixa |

---

## Apêndice: Prioridades de Curto Prazo

### Top 2 próximos itens (v2.3.6 em diante)

**#1 — ~~Badge "Acesso" preciso na HomeScreen (ISSUE-003)~~ — encerrado na v3.3.64 como decisão de produto (o selo indica cobertura, não saldo).**
A HomeScreen é a primeira tela que o usuário vê. Um badge "Acesso" exibido quando o saldo é zero é o cenário mais constrangedor possível. Correção de médio esforço com impacto direto na confiança do usuário no app.

**#2 — Alerta de saldo baixo e vencimento de benefício**
Continua sendo a limitação funcional mais sentida (LIM-003) — nenhuma notificação proativa de benefício quase esgotando ou vencendo. Alto impacto percebido pelo usuário.

---

*Trip Control — Roadmap Oficial — última narrativa versão a versão em 2026-09-18 (v3.2.1, `versionCode` 102); reverificado contra o código-fonte atual em 2026-09-20 (v3.3.14, `versionCode` 118) — ver notas acima*
*Baseado em: HANDOFF.md, CHANGELOG.md, PRODUCT.md, KNOWN_ISSUES.md*
