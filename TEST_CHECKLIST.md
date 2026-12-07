# TEST CHECKLIST — Trip Control

## Sobre este documento

Este checklist é usado para validação manual antes de cada release do app. Ele cobre as funcionalidades até a versão 2.5.0 em detalhe (seções 1–30) e foi estendido em 2026-08-31 com as seções 31–34, cobrindo os filtros combináveis de Salas VIP (v2.10.10), o módulo Viajantes (v3.1.0) e o módulo Despesas e Acertos (v3.1.0/v3.1.1); a seção 35 (2026-09-07) cobre a mensagem de último dia da viagem e a animação ao favoritar Sala VIP; a seção 36 (2026-09-07) cobre o botão Salvar em Idioma e Região. **Versão real atual do app, confirmada em `app/build.gradle.kts` nesta auditoria: 3.3.14 (`versionCode` 118)** — as seções deste documento não foram reescritas versão a versão até esse ponto (ver `CHANGELOG.md`/`ROADMAP.md` para as notas de lacuna); a seção 37 (adicionada nesta auditoria) cobre os itens que puderam ser confirmados diretamente no código atual e ainda não tinham item de checklist correspondente. Deve ser percorrido de cima a baixo, preferencialmente em um dispositivo físico com Android 8.0+ (API 26). Itens marcados com ⚠️ "revertido" documentam uma funcionalidade que existiu brevemente e foi desfeita — não usar para validar builds atuais; a seção que a substituiu está referenciada ao lado.

**Quando usar:**
- Antes de gerar qualquer APK de release
- Após alterações em módulos críticos (Voos, Backup, Notificações)
- Após migração de banco de dados (mudança de `version` no Room)
- Após alterações de UI em telas compartilhadas (tema, cores, navegação)

**Como marcar os itens:**

| Símbolo | Significado |
|---------|-------------|
| `- [ ]` | Não validado |
| `- [x]` | Validado e aprovado |
| `- [!]` | **Falha encontrada — bloqueia release** |

> **Regra:** Nenhum item marcado como `[!]` pode constar no checklist de uma release aprovada.

---

## Ambiente de Teste

Antes de iniciar, registrar o ambiente:

```
Data do teste: _______________
Versão do APK: _______________
Dispositivo:   _______________
Android:       _______________
Testado por:   _______________
```

---

## 1. Smoke Test — Abertura do App

> Objetivo: confirmar que o app inicia sem crash e a navegação principal está intacta.

- [ ] App instala sem erro a partir do APK
- [ ] App abre sem crash (sem `Force Close` ou tela preta)
- [ ] HomeScreen carrega completamente (sem loading infinito)
- [ ] Bottom navigation exibe as 5 abas nesta ordem: **Início · Viagens · Voos · Salas · Cartões** (reordenada em melhoria pós-v2.0.0; Configurações é acessada pelo ícone de engrenagem no cabeçalho da Home, não fica na bottom nav)
- [ ] Aba antes chamada "Minhas Viagens" agora exibe apenas **"Viagens"** em todos os textos visíveis (label da bottom nav, título/AppBar da tela, estado vazio)
- [ ] Cada aba da bottom nav navega para a tela correta ao tocar
- [ ] App não apresenta ANR (Application Not Responding) nos primeiros 30 segundos
- [ ] Rotação de tela não causa crash (testar em portrait e landscape)
- [ ] Fechar e reabrir o app mantém a última aba selecionada

---

## 2. Home

> Objetivo: validar o dashboard principal em todos os estados possíveis.

### 2.1 Header

- [ ] Título "Trip Control" exibido ao lado do logo
- [ ] Avatar circular com inicial do nome do usuário exibido no canto superior direito
- [ ] Tocar no avatar navega para **Configurações**
- [ ] Quando nome não definido, avatar exibe "?" em vez de inicial

### 2.2 Card "Próximo Voo" — Estado Vazio

- [ ] Card exibido quando não há voos cadastrados
- [ ] Ícone de avião visível
- [ ] Mensagem "Nenhum voo cadastrado" exibida
- [ ] Card não exibe campos vazios (sem texto em branco ou placeholders)

### 2.3 Card "Próximo Voo" — Com Voo Cadastrado

- [ ] IATA de origem exibido (ex: "BSB")
- [ ] IATA de destino exibido (ex: "GRU")
- [ ] Nome da cidade de origem exibido abaixo do IATA (quando reconhecido)
- [ ] Nome da cidade de destino exibido abaixo do IATA (quando reconhecido)
- [ ] Linha de rota com ícone de avião centralizado entre origem e destino
- [ ] Número do voo completo exibido (ex: "LA3285")
- [ ] Data do voo formatada corretamente (ex: "13/06")
- [ ] Horário de partida exibido (ex: "14:35")
- [ ] Tipo nacional/internacional exibido (ex: "Nacional" ou "Internacional")
- [ ] Badge de countdown posicionado no canto inferior direito do card
  - [ ] "hoje" quando o voo é no dia atual
  - [ ] "amanhã" quando é no dia seguinte
  - [ ] "N dias" para os demais casos (N calculado corretamente)
- [ ] Divisor pontilhado com entalhes semicirculares nas bordas laterais visível
- [ ] Gradiente de fundo do card renderizado (sem fundo sólido/branco)
- [ ] Card exibe o voo de data mais próxima quando há múltiplos voos

### 2.4 Cards de Estatísticas

- [ ] Quatro cards lado a lado, mesmo estilo/dimensões, **nesta ordem**: **Viagens**, **Voos**, **Salas**, **Cartões** (ordem ajustada em melhoria pós-v2.0.0 — antes Cartões/Salas/Voos/Viagens; layout, tamanhos, ícones, cores e cálculos inalterados)
- [ ] Contador de Cartões reflete o número real de cartões cadastrados e ativos
- [ ] Contador de Salas reflete o número total de salas cadastradas
- [ ] Contador de Voos reflete apenas voos com data ≥ hoje (voos passados não contam)
- [ ] Contador de Viagens reflete o número total de viagens cadastradas (todas, sem filtro de data)
- [ ] Criar uma viagem em Viagens e voltar para a Home → contador de Viagens atualiza automaticamente (sem precisar recarregar o app)
- [ ] Excluir uma viagem e voltar para a Home → contador de Viagens diminui automaticamente
- [ ] Tocar em "Cartões" navega para aba Cartões
- [ ] Tocar em "Salas" navega para aba Salas
- [ ] Tocar em "Voos" navega para aba Voos
- [ ] Tocar em "Viagens" navega para aba Viagens

### 2.5 Acesso Rápido

- [ ] Seção "Acesso Rápido" exibida com 5 ações, nesta ordem: Adicionar voo, Adicionar viagem, Adicionar sala VIP, Adicionar cartão, Adicionar programa de acesso
- [ ] "Adicionar voo" → abre formulário de novo voo diretamente
- [ ] "Adicionar viagem" → navega para a mesma rota da aba Viagens (não abre um formulário/tela paralela)
- [ ] "Cadastrar Sala VIP" → abre formulário de nova sala
- [ ] "Cadastrar Cartão de Crédito" → abre formulário de novo cartão
- [ ] "Cadastrar Programa de Acesso" → abre tela de Programas

### 2.6 Salas Favoritas

- [ ] Seção "Salas Favoritas" **não aparece** quando não há salas favoritas
- [ ] Seção "Salas Favoritas" aparece quando há ao menos uma sala marcada como favorita
- [ ] Link "Ver todas" navega para aba Salas
- [ ] Cada linha exibe: ícone, nome da sala, IATA · cidade
- [ ] Badge "Acesso" aparece quando o usuário tem cobertura ativa para a sala
- [ ] Badge "Acesso" **não aparece** quando não há cobertura
- [ ] Tocar em uma sala favorita navega para o detalhe da sala

---

## 3. Salas VIP

### 3.1 Listagem

- [ ] Lista carrega com as 9 salas pré-cadastradas (seed data)
- [ ] Cada card exibe: nome da sala, IATA do aeroporto, cidade
- [ ] Estrelas de avaliação exibidas corretamente (inclusive sem avaliação = 0 estrelas)
- [ ] Badge de programas aceitos visível em cada card (chips coloridos)

### 3.2 Busca

- [ ] Campo de busca filtra por nome em tempo real (sem necessidade de pressionar Enter)
- [ ] Busca não diferencia maiúsculas/minúsculas
- [ ] Lista vazia exibe estado apropriado quando nenhum resultado encontrado
- [ ] Limpar a busca restaura a lista completa

### 3.3 Filtros

- [ ] Filtro "Todas" exibe todas as salas cadastradas
- [ ] Filtro "Favoritas" exibe apenas salas com `isFavorita = true`
- [ ] Filtro por aeroporto exibe apenas salas com o IATA selecionado
- [ ] Filtros são mutuamente exclusivos (selecionar um desmarca o anterior)

### 3.4 Detalhe da Sala

- [ ] Tela de detalhe abre ao tocar em uma sala da lista
- [ ] Nome, cidade, país, terminal, portão próximo exibidos
- [ ] Horários de funcionamento exibidos (quando preenchidos)
- [ ] Localização detalhada exibida (quando preenchida)
- [ ] Regras de acesso exibidas (quando preenchidas)
- [ ] Política de acompanhantes exibida (quando preenchida)
- [ ] Chips de programas aceitos exibidos com cores corretas
- [ ] Amenidades exibidas com ícones corretos (Wi-Fi, alimentação, bar, chuveiro, silenciosa, spa, business)
- [ ] Seção "Seu Acesso" exibe cartões com cobertura ativa e saldo disponível
- [ ] Seção "Seu Acesso" exibe "Sem acesso disponível" quando não há cobertura
- [ ] Ícone de estrela/favorita exibido e clicável no detalhe
- [ ] Botão de editar abre o formulário de edição preenchido
- [ ] Botão de excluir exibe `AlertDialog` de confirmação antes de deletar
- [ ] Ao confirmar exclusão, navega para a lista de salas (não fica em tela de detalhe de sala inexistente)

### 3.5 Cadastro e Edição

- [ ] Formulário de nova sala abre vazio (todos os campos em branco)
- [ ] Formulário de edição abre com todos os campos preenchidos com dados existentes
- [ ] Todos os campos salvam e persistem corretamente após fechar e reabrir o app
- [ ] Campo de avaliação (estrelas) funciona com toque
- [ ] Toggle "Favorita" funciona e persiste

### 3.6 Edge Cases

- [ ] Sala sem amenidades: seção de amenidades não aparece (ou exibe estado vazio sem crash)
- [ ] Sala sem programas associados: seção de programas exibe estado apropriado
- [ ] Sala com avaliação 0 não exibe estrelas preenchidas
- [ ] Sala com nome muito longo não quebra o layout

---

## 4. Cartões de Crédito

### 4.1 Listagem e Visual

- [ ] Lista carrega todos os cartões cadastrados
- [ ] Visual de cartão de crédito renderizado com gradiente correto
- [ ] Nome do cartão, banco e últimos 4 dígitos exibidos no visual do cartão
- [ ] Bandeira exibida no canto do cartão
- [ ] Texto do cartão em preto sobre gradientes claros e em branco sobre gradientes escuros (luminância adaptativa)
- [ ] Tocar no cartão expande os benefícios sem navegar para outra tela

### 4.2 Cadastro

- [ ] Formulário de novo cartão abre com campos vazios
- [ ] Campo "Nome" — primeira letra capitalizada automaticamente
- [ ] Campo "Banco" — primeira letra capitalizada automaticamente
- [ ] Seletor de bandeira exibe todas as opções: Visa, Mastercard, Amex, Elo, Hipercard, Outro
- [ ] "Outro" habilita campo de texto livre (máx. 10 chars)
- [ ] Seletor de cores do gradiente funciona (início e fim independentes)
- [ ] Preview do cartão atualiza em tempo real conforme os campos são preenchidos
- [ ] Cartão salvo aparece na lista imediatamente após salvar

### 4.3 Edição

- [ ] Formulário de edição abre com todos os campos preenchidos
- [ ] Alterações salvas corretamente e visíveis na lista após fechar o formulário

### 4.4 Exclusão

- [ ] Botão de exclusão exibe `AlertDialog` de confirmação
- [ ] Ao cancelar: cartão permanece na lista
- [ ] Ao confirmar: cartão removido da lista e dos cálculos de saldo

### 4.5 Benefícios

- [ ] Adicionar benefício a um cartão: selecionar programa, tipo (LIMITADO ou ILIMITADO), quantidade e validade
- [ ] Benefício tipo LIMITADO: campos de quantidade e validade obrigatórios
- [ ] Benefício tipo ILIMITADO: campos de quantidade e validade não aparecem (ou ficam desabilitados)
- [ ] Saldo do benefício LIMITADO calculado corretamente: `cota - utilizações no período`
- [ ] Indicadores de cota (dots) exibem a quantidade correta restante
- [ ] Benefício exibido com chip colorido do programa correspondente
- [ ] Remover benefício: não remove o cartão, apenas o benefício

---

## 5. Programas de Acesso

### 5.1 Listagem

- [ ] Tela com título "Programas de Acesso"
- [ ] 5 programas pré-cadastrados visíveis: **Bradesco Lounge**, **Priority Pass**, **Lounge Key**, **Dragon Pass**, **BRB Lounge**
- [ ] Chips coloridos com as cores corretas (cor fixa do seed, não editável pelo usuário):
  - [ ] Bradesco Lounge — vermelho `#CC0000`
  - [ ] Priority Pass — azul `#1B4F8A`
  - [ ] Lounge Key — cinza escuro `#3A3A3A`
  - [ ] Dragon Pass — azul marinho `#1A1A2E`
  - [ ] BRB Lounge — preto `#000000`
- [ ] Siglas exibidas: BL, PP, LK, DP, BRB

### 5.2 Cadastro de Novo Programa

- [ ] Formulário de novo programa abre com campos vazios
- [ ] Campo de nome funciona
- [ ] Sigla é gerada automaticamente a partir das iniciais do nome digitado
- [ ] Sigla pode ser editada manualmente (sem limite de caracteres imposto pela UI)
- [ ] Não há seletor de cor no formulário — a cor do chip do programa novo é sempre a cor padrão fixa do app (não customizável pelo usuário)
- [ ] Programa salvo aparece na lista com o chip na cor padrão

### 5.3 Edição

- [ ] Editar programa existente abre com campos preenchidos
- [ ] Alterações persistem e são refletidas em todos os chips do app (cartões, salas)

### 5.4 Exclusão

- [ ] **Excluir programa padrão (pré-cadastrado, ex: Bradesco Lounge):** sempre bloqueado, independentemente de ter benefícios vinculados ou não (nenhum ícone/ação de excluir é exibido para esses programas)
- [ ] **Excluir programa criado pelo usuário, sem benefícios vinculados:** funciona normalmente
- [ ] **Excluir programa criado pelo usuário, com benefícios vinculados:** app bloqueia a exclusão e exibe mensagem de erro/aviso
- [ ] Programa excluído desaparece dos chips de salas (crossRefs removidas)

### 5.5 Associação com Salas

- [ ] Ao editar uma sala, é possível associar/desassociar programas
- [ ] Chip do programa aparece no detalhe da sala após associação
- [ ] Chip desaparece após remoção da associação

---

## 6. Histórico de Utilizações

### 6.1 Registro de Utilização (Wizard)

- [ ] Abrir wizard de registro (pelo detalhe da sala ou pelo botão dedicado)
- [ ] **Etapa 1 — Sala:** seletor de sala funciona; quando iniciado pela sala, ela vem pré-selecionada
- [ ] **Etapa 2 — Benefício:** lista apenas benefícios com saldo disponível para a sala selecionada; benefícios esgotados não aparecem
- [ ] **Etapa 3 — Acompanhantes:** seletor numérico com máximo = `saldo restante - 1`; se saldo = 1, máximo de acompanhantes = 0
- [ ] **Etapa 4 — Confirmação:** exibe resumo completo (sala, programa, cartão, acompanhantes, data atual)
- [ ] Ao confirmar, utilização registrada e saldo atualizado imediatamente
- [ ] Saldo na tela de cartão e no detalhe da sala reflete a nova utilização

### 6.2 Listagem do Histórico

- [ ] Histórico de utilizações exibido em ordem cronológica (mais recente primeiro)
- [ ] Cada item exibe: nome da sala, programa usado, data, acompanhantes
- [ ] Tocar em um item navega para o detalhe da sala correspondente

### 6.3 Exclusão

- [ ] Exclusão de utilização disponível
- [ ] **Undo via Snackbar:** opção de desfazer aparece brevemente após exclusão
- [ ] Ao desfazer: utilização restaurada e saldo volta ao valor anterior
- [ ] Ao deixar o Snackbar expirar: exclusão confirmada permanentemente

---

## 7. Voos ⚠️ SEÇÃO CRÍTICA

- [ ] Título da tela (AppBar) exibe **"Voos Ativos"** (melhoria pós-v2.0.0 — passou por "Meus Voos" → "Meus Voos Ativos" → "Voos Ativos"); o rótulo "Voos" na Bottom Navigation permanece inalterado
- [ ] Excluir um voo **vinculado a uma viagem** a partir de "Voos Ativos": o voo some da lista de Voos Ativos, mas continua aparecendo normalmente na timeline de todas as viagens às quais está vinculado
- [ ] Excluir um voo **não vinculado a nenhuma viagem** a partir de "Voos Ativos": exclusão completa, como antes (comportamento inalterado)

### 7.1 Cadastro Manual

- [ ] Formulário de novo voo abre como **tela cheia** (`FlightFormScreen`, pós-v2.1.0 — não é mais um bottom sheet)
- [ ] Botão de voltar / gesto de voltar do sistema, com campos preenchidos em modo de criação, aciona o alerta de saída (em vez de fechar direto)
- [ ] **Alerta de saída:** ao tentar sair com campos preenchidos em modo de criação, exibe "Deseja sair sem salvar?" com opções Sair / Cancelar
- [ ] Cancelar no dialog mantém o formulário aberto com os dados intactos
- [ ] Sair no dialog descarta o formulário sem salvar

#### Campos do formulário (ordem esperada):

- [ ] **Companhia aérea** — seletor dropdown com todas as companhias cadastradas
  - [ ] Ordem da lista:
    1. Azul Linhas Aéreas
    2. Gol Linhas Aéreas
    3. LATAM Airlines
    4. Air France
    5. American Airlines
    6. Copa Airlines
    7. TAP Air Portugal
    8. Companhias customizadas (se cadastradas) ao final
- [ ] **Data do voo** — DatePicker Material 3
  - [ ] Datas passadas **são permitidas** (v2.0.0 — necessário para registrar voos já realizados e vinculá-los a uma viagem em Viagens)
  - [ ] Hoje está disponível
  - [ ] Data salva no formato `YYYY-MM-DD`
  - [ ] Ao editar um voo, o calendário abre já posicionado na data atualmente salva (não sempre em "hoje")
- [ ] **Localizador** — campo de texto opcional
  - [ ] Aceita salvar voo sem localizador (campo em branco)
  - [ ] Convertido automaticamente para maiúsculas
  - [ ] Limitado a 8 caracteres
  - [ ] Placeholder ou label indica que é opcional
- [ ] **Número do voo** — prefixo IATA fixo + campo de sufixo
  - [ ] Prefixo da companhia selecionada aparece como label no campo (ex: "LA")
  - [ ] Ao trocar de companhia, o prefixo do campo é atualizado
  - [ ] Usuário digita apenas o sufixo numérico (ex: "3285")
- [ ] **Buscar voo** — botão inline (ver Seção 7.2)
- [ ] **Origem** — campo IATA
  - [ ] Placeholder "BSB"
  - [ ] Convertido para maiúsculas
  - [ ] Limitado a 4 caracteres
- [ ] **Destino** — campo IATA
  - [ ] Placeholder "SDU"
  - [ ] Convertido para maiúsculas
  - [ ] Limitado a 4 caracteres
- [ ] **Horário de partida** — TimePicker Material 3
  - [ ] Formato HH:mm
  - [ ] Salva corretamente (ex: "08:05", não "8:5")
- [ ] **Tipo de voo** — seletor com 3 opções: IDA / VOLTA / CONEXÃO
- [ ] **Nacional / Internacional** — toggle
  - [ ] Padrão: Nacional
  - [ ] Toggle persiste ao salvar e editar

### 7.2 Lookup de Voo (API)

- [ ] Botão "Buscar voo" **visível** quando: companhia + data + número estão preenchidos E estado é Idle
- [ ] Botão "Buscar voo" **não visível** quando algum dos 3 campos está vazio
- [ ] Botão "Buscar voo" **não visível** quando lookup já foi executado (estado Found/NotFound/ApiError)

#### Cenário: Voo válido

- [ ] Tocar em "Buscar voo" exibe indicador de loading
- [ ] Campos preenchidos automaticamente: Origem, Destino, Horário
- [ ] Toggle Nacional/Internacional atualizado conforme países de origem e destino
- [ ] Campos continuam editáveis manualmente após o preenchimento automático
- [ ] Feedback visual de sucesso exibido

#### Cenário: Voo inexistente / não encontrado

- [ ] Indicador de loading aparece durante a busca
- [ ] Mensagem "Não encontrado" ou similar exibida
- [ ] Campos de origem, destino e horário permanecem em branco (usuário preenche manualmente)
- [ ] Formulário permanece editável — **não bloqueia o cadastro**

#### Cenário: API offline / sem conexão

- [ ] Lookup falha sem crash
- [ ] Mensagem de erro exibida (ou estado ApiError)
- [ ] Usuário consegue preencher campos manualmente e salvar normalmente

#### Cenário: Lookup manual (único modo — v1.2+)

- [ ] Botão "Buscar voo" aparece quando `canLookup == true` e o lookup ainda não foi feito
- [ ] Lookup NÃO dispara automaticamente ao preencher os campos (não existe auto-lookup)
- [ ] Ao tocar "Buscar voo", executa a busca normalmente

### 7.3 Salvar e Editar Voo

- [ ] Botão "Salvar" habilitado apenas quando todos os campos obrigatórios estão preenchidos com valores válidos
- [ ] Voo salvo aparece na lista da tela de Voos
- [ ] Voo salvo aparece no card "Próximo Voo" da Home (se for o mais próximo)
- [ ] Editar voo: formulário abre com todos os campos preenchidos
- [ ] Alterações salvas substituem os dados anteriores corretamente
- [ ] Alarmes são cancelados e reagendados ao editar (verificar que não há duplicação)

### 7.4 Excluir Voo

- [ ] Opção de exclusão disponível na lista de voos
- [ ] Voo removido da lista imediatamente após exclusão
- [ ] Voo removido do card "Próximo Voo" da Home
- [ ] Alarmes do voo excluído são cancelados (não devem disparar mais)

### 7.5 Links de Check-in por Companhia

- [ ] Cada companhia aérea tem URL de check-in cadastrada
- [ ] Tocar no link abre o navegador externo na URL correta
- [ ] Verificar URLs por companhia:
  - [ ] **Azul (AD):** `https://www.voeazul.com.br/br/pt/home/azulwebcheckin`
  - [ ] **Gol (G3):** `https://b2c.voegol.com.br/check-in/`
  - [ ] **LATAM (LA):** `https://www.latamairlines.com/br/pt/check-in`
  - [ ] **Air France (AF):** `https://wwws.airfrance.com.br/check-in`
  - [ ] **American Airlines (AA):** URL do portal AA em pt_BR
  - [ ] **Copa Airlines (CM):** URL do portal Copa em pt-br
  - [ ] **TAP Air Portugal (TP):** URL da TAP com âncora de check-in

### 7.6 Alertas e Notificações ⚠️

> **Nota:** Para testar alertas sem esperar horas, cadastre um voo com data/horário próximos do momento atual.

#### Permissões

- [ ] Android 13+: permissão `POST_NOTIFICATIONS` solicitada na abertura do app (HomeScreen)
- [ ] Canal de notificação "Alertas de Voo" visível em Configurações do Sistema → Apps → Notificações
- [ ] Permissão `SCHEDULE_EXACT_ALARM` concedida (verificar nas configurações do sistema)

#### Voo Doméstico — 4 Alertas Esperados

- [ ] **Check-in aberto** — dispara com antecedência configurada para a companhia (ex: Azul = 72h, LATAM = 48h antes da decolagem)
- [ ] **Hora de ir ao aeroporto** — dispara 3 horas antes da decolagem
- [ ] **Embarque aberto** — dispara 50 minutos antes da decolagem
- [ ] **Embarque encerrando** — dispara 30 minutos antes da decolagem

#### Voo Internacional — 4 Alertas Esperados

- [ ] **Check-in aberto** — dispara com antecedência configurada para a companhia (mesma janela por companhia que no doméstico)
- [ ] **Hora de ir ao aeroporto** — dispara **4 horas** antes da decolagem
- [ ] **Embarque aberto** — dispara **80 minutos** antes da decolagem
- [ ] **Embarque encerrando** — dispara **50 minutos** antes da decolagem

#### Conteúdo das Notificações

- [ ] Título do alerta de check-in: `"Check-in aberto • {número do voo}"` (ex: `"Check-in aberto • LA3285"`)
- [ ] Corpo: `"O check-in do voo LATAM Airlines LA3285 (BSB→GRU) abriu. Faça agora!"`
- [ ] Título do alerta de aeroporto: `"Hora de ir para o aeroporto"`
- [ ] Corpo contém horário de decolagem: `"...decola às 14:35. Está na hora de ir pro aeroporto!"`
- [ ] Título do embarque aberto: `"Embarque aberto • {número}"`
- [ ] Corpo: `"...embarque aberto. Dirija-se ao portão."`
- [ ] Título do embarque encerrando: `"Embarque encerrando • {número}"`
- [ ] Corpo: `"Última chamada! ...encerrando. Apresse-se!"`

#### Deep Link

- [ ] Tocar em qualquer notificação de voo abre o app
- [ ] App abre diretamente na **aba de Voos** (não na Home)
- [ ] Deep link funciona com app **fechado** (cold start)
- [ ] Deep link funciona com app em **background** (retorna ao foreground na aba correta)
- [ ] Deep link funciona com app em **foreground** na aba Home (navega para Voos sem reiniciar o app)

#### Voos Passados

- [ ] Alerta com `triggerAtMillis` já passado **não é gerado** (sem notificação retroativa)
- [ ] Se cadastrar voo para daqui a 10 minutos: apenas alertas cujo gatilho ainda não passou são gerados

### 7.7 Boot Receiver

- [ ] Reiniciar o dispositivo após cadastrar um voo futuro
- [ ] Após o boot, alarmes são reescalonados automaticamente (sem ação do usuário)
- [ ] Notificação dispara no horário correto após o reboot
- [ ] Alarmes **não são duplicados** após reboot (cancelamento antes de reagendar está funcionando)
- [ ] `MY_PACKAGE_REPLACED`: atualizar o APK sobre si mesmo → alarmes são reescalonados

### 7.8 "Meus Voos" = visão operacional apenas (v2.0.0)

- [ ] Cadastrar um voo com data **anterior a hoje** → salva sem erro
- [ ] Esse voo **não aparece** na lista de "Meus Voos" (lista mostra só `date >= hoje`)
- [ ] O voo passado **continua existindo** — reabrir o app algumas vezes não faz o registro sumir do banco (confirmar indiretamente: se ele estiver vinculado a uma viagem, continua na timeline de Viagens após reabrir o app várias vezes)
- [ ] Editar um voo para uma data passada → salva normalmente, some de "Meus Voos", sem crash
- [ ] Vincular um voo passado a uma viagem em Viagens (ver seção 7B) funciona normalmente

---

## 7B. Viagens ⚠️ SEÇÃO CRÍTICA (v2.0.0; renomeada de "Minhas Viagens" em melhoria pós-v2.0.0)

### 7B.1 Criação de viagem

- [ ] Viagens → botão "+" no `AppTopBar` → formulário de nova viagem abre
- [ ] Nome da viagem é opcional — salvar sem preencher funciona
- [ ] Campo **"Cidade/Estado de destino"** é obrigatório — botão Salvar fica desabilitado sem ele (renomeado de "Cidade de destino" em melhoria pós-v2.0.0)
- [ ] Campo **"País"** é opcional (renomeado de "Estado/País" em melhoria pós-v2.0.0)
- [ ] Ao criar uma **viagem nova**, o campo "País" vem **pré-preenchido com "Brasil"**
- [ ] O campo "País" é texto livre — dá para apagar/editar o valor "Brasil" e digitar qualquer outro país, sem lista fechada/picker
- [ ] Ao editar uma **viagem existente**, o campo "País" carrega o valor já salvo normalmente (sem forçar "Brasil")
- [ ] Data Inicial e Data Final são obrigatórias — botão Salvar desabilitado até ambas preenchidas
- [ ] Ao abrir o DatePicker da **Data Final** com a Data Inicial já preenchida, o calendário abre **já posicionado e pré-selecionado na Data Inicial**
- [ ] Selecionar uma Data Final anterior à Data Inicial **não é possível** pelo calendário (datas anteriores aparecem desabilitadas)
- [ ] Se ainda assim a combinação ficar inconsistente, mensagem de erro amigável aparece e o botão Salvar permanece desabilitado
- [ ] Ao salvar, o app navega **imediatamente** para a tela de detalhe da viagem recém-criada (não volta para a lista)
- [ ] Editar uma viagem existente: formulário abre pré-preenchido; mesmas validações de data se aplicam
- [ ] Campo **"Categorias"** aparece logo abaixo de "Descrição": tags **Amigos / Casal / Lazer / Sozinho / Trabalho** (ordem ajustada em melhoria pós-v2.0.0), visualmente idênticas à tag "Tipo de trecho" (Ida/Volta/Conexão) dos voos
  - [ ] É possível selecionar **nenhuma**, **uma** ou **várias** categorias simultaneamente, sem limite
  - [ ] Tocar numa categoria já selecionada a desmarca (toggle)
  - [ ] Em telas estreitas ou com muitas categorias selecionadas, as tags **quebram para uma nova linha** automaticamente — nunca aparece rolagem horizontal e as tags nunca encolhem de tamanho
  - [ ] Ao editar uma viagem existente, as categorias já salvas vêm pré-marcadas

### 7B.2 Lista de viagens

- [ ] Cada card mostra **apenas**: título (nome ou cidade de destino, se o nome estiver em branco), cidade de destino, estado/país (quando informado) e período — sem imagem ou capa (layout do card inalterado)
- [ ] Fonte do nome da viagem no card está **discretamente menor** que antes (peso, cor e alinhamento inalterados) — comparar com o tamanho do código IATA gigante no card "Próximo Voo" da Home, que continua no tamanho original
- [ ] Lista dividida em 2 seções (melhoria pós-v2.0.0): viagens futuras/em andamento primeiro (sem título de seção, sempre visível), ordenadas pela **Data Inicial mais próxima primeiro**
- [ ] Quando existe ao menos uma viagem concluída (Data Final anterior a hoje), uma segunda seção **expansível** com o cabeçalho **"Viagens anteriores"** aparece depois
  - [ ] A seção **inicia sempre recolhida** ao abrir a tela — nenhuma viagem concluída aparece antes de tocar no cabeçalho
  - [ ] Tocar no cabeçalho **expande** a seção, mostrando as viagens concluídas ordenadas pela **Data Final mais recente primeiro**; o ícone ao lado do título indica o estado (seta para baixo recolhida / para cima expandida)
  - [ ] Tocar novamente no cabeçalho **recolhe** a seção de volta
  - [ ] Sair da tela (ex.: navegar para outra aba) e voltar reinicia a seção recolhida — o estado expandido/recolhido **não precisa persistir**
- [ ] Quando **não** existe nenhuma viagem concluída, a seção "Viagens anteriores" **não aparece** (nem o cabeçalho, nem uma lista vazia)
- [ ] Uma viagem cujo período inclui a data de hoje (em andamento) permanece na primeira seção, não na de "anteriores"
- [ ] Lista vazia mostra estado vazio (sem viagens cadastradas)
- [ ] Tocar em um card abre a tela de detalhe da viagem correspondente

### 7B.3 Cabeçalho da viagem — indicadores, observação e categorias

- [ ] Cabeçalho mostra cidade/estado-país e período (Data Inicial • Data Final)
- [ ] Quando a viagem tem **Descrição** preenchida, ela aparece como **"observação"** logo abaixo do período — limitada a **uma linha**, com reticências (...) quando o texto é mais longo que o espaço disponível
- [ ] Quando a viagem **não** tem Descrição preenchida, nenhuma linha extra aparece abaixo do período (sem espaço em branco reservado)
- [ ] Indicadores exibidos, cada um com ícone e contador **próprios, sem agrupar**: ✈ voos, 🏨 hospedagens, 🚗 carros, 🚌 ônibus, 🚆 trem, ⛴️ embarcação, Outro (transporte), 🚁 helicóptero, 🚶 a pé, 🐴 a cavalo
- [ ] **Todo indicador só aparece quando sua contagem é maior que zero** — voos/hospedagens/carros incluídos (melhoria pós-v2.0.0: antes esses três sempre apareciam, mesmo zerados)
- [ ] Viagem sem nenhum item cadastrado não mostra nenhum indicador no cabeçalho (todos zerados)
- [ ] Cadastrar 1 ônibus e 1 trem na mesma viagem → os contadores de 🚌 e 🚆 sobem **separadamente** (não somam num indicador genérico só), e nenhum dos outros 4 tipos de transporte (⛴️/🚁/🚶/🐴) aparece
- [ ] Ícones de "Helicóptero" (🚁) e "A cavalo" (🐴) são visualmente distintos e apropriados — não usam mais o ícone genérico de "pet"/animal doméstico
- [ ] Contadores atualizam **imediatamente** após adicionar/editar/excluir qualquer item, sem precisar sair e voltar à tela
- [ ] Linha de indicadores não quebra/corta em telas estreitas (rolagem horizontal se necessário)
- [ ] Quando a viagem tem **Categorias** selecionadas, elas aparecem como tags logo abaixo da linha de indicadores
- [ ] Quando a viagem **não** tem nenhuma categoria selecionada, a seção de categorias **não aparece** no cabeçalho (nenhum espaço vazio reservado)

### 7B.4 Estado vazio e adicionar item

- [ ] Viagem recém-criada (sem itens) mostra 3 botões grandes: Adicionar Transporte / Adicionar Hospedagem / Adicionar Aluguel de Carro
- [ ] Assim que existe ao menos 1 item, os 3 botões somem e aparece um único "+" no `AppTopBar`
- [ ] Tocar em "+" (ou "Adicionar Transporte") abre um `ModalBottomSheet` com 3 opções: Novo voo / Vincular voo existente / Outro transporte

### 7B.5 Adicionar voo à viagem

- [ ] **Novo voo:** abre o mesmo formulário usado em Meus Voos (mesmos campos, mesmo comportamento)
  - [ ] Campo de data já vem preenchido com a **Data Inicial da viagem**, e o calendário abre nessa mesma data
  - [ ] Usuário consegue alterar a data livremente (é só uma sugestão)
  - [ ] Ao salvar, o voo aparece: na timeline da viagem, em "Voos Ativos" (se a data for futura) e no card "Próximo Voo" da Home (se aplicável)
  - [ ] O voo **não é duplicado** — é o mesmo registro em ambos os lugares
  - [ ] Na timeline da viagem, o voo aparece no formato **"Companhia Aérea - Voo 1234"** em Title Case, acentos preservados (ex.: "Azul Linhas Aéreas - Voo AD4572", "Gol Linhas Aéreas - Voo G3123", "Latam Airlines - Voo LA3456") — não mais em caixa alta com vírgula
  - [ ] Um voo com companhia não cadastrada (IATA custom) usa o próprio código IATA em maiúsculas como substituto do nome, sem quebrar o formato
- [ ] **Vincular voo existente:** lista **somente voos ativos** ainda não vinculados a essa viagem (mesma regra de "Voos Ativos" — `date >= hoje` e não removido manualmente); um voo com data passada **não aparece** na lista para vincular
  - [ ] Exibição de cada voo na lista segue o mesmo padrão da timeline: **"Companhia Aérea - Voo 1234"**
  - [ ] Lista vazia (nenhum voo ativo disponível) exibe a mensagem de estado vazio já usada pelo app
  - [ ] Selecionar um voo o associa à viagem imediatamente (sem formulário adicional)
  - [ ] O voo vinculado aparece na timeline e some da lista de "voos disponíveis para vincular" dessa viagem
  - [ ] Nenhum novo registro de voo é criado — só o vínculo
- [ ] Abrir um voo já vinculado à viagem (a partir da timeline) e tocar em **"Remover desta viagem"**: desfaz o vínculo só com essa viagem (some da timeline dela), mas o voo continua existindo em "Voos Ativos" e em qualquer outra viagem à qual esteja vinculado
- [ ] Esse botão **não aparece** ao editar um voo a partir da aba "Voos Ativos" (fora do contexto de uma viagem)
- [ ] Fluxo "Viagem → Adicionar Transporte → Novo Voo → voltar (back)": exibe o diálogo "Deseja sair sem salvar?"
  - [ ] **Cancelar**: fecha o diálogo e permanece no formulário de voo, com os dados preenchidos intactos
  - [ ] **Sair**: fecha o formulário e retorna para a tela da viagem, sem navegar além disso nem entrar em loop

### 7B.6 Outro transporte

- [ ] Formulário com: tipo — **Ônibus, Trem, Embarcação, Outro** (melhoria pós-v2.0.0: "Outro" adicionado; "Helicóptero", "A pé" e "A cavalo" foram removidos da seleção — ver 7B.6a) —, companhia, origem, destino, localizador (opcional), data, hora, tipo de trecho (Ida/Volta/Conexão)
- [ ] Ao criar um item novo, **não é possível selecionar** Helicóptero, A pé ou A cavalo — essas 3 tags não aparecem entre as opções
- [ ] **"Outro"** aparece como 4ª opção selecionável, logo após Embarcação, com ícone próprio (diferente dos demais tipos)
- [ ] Criar um item com tipo "Outro": salva normalmente, aparece na timeline com o ícone de "Outro", e um indicador próprio (contador) surge no cabeçalho da viagem, respeitando a regra "só aparece quando > 0"
- [ ] Label do campo de data é **"Data"** (não "Data do voo" — tela não é exclusiva de voos)
- [ ] Campo de data pré-preenchido com a Data Inicial da viagem ao criar; calendário abre nessa data
- [ ] Item salvo aparece na timeline com o ícone correspondente ao tipo escolhido (ônibus/trem/embarcação/outro), e o indicador correspondente no cabeçalho sobe
- [ ] Editar um item existente (Ônibus/Trem/Embarcação/Outro): formulário abre pré-preenchido; botão de excluir disponível

### 7B.6a Compatibilidade — itens antigos de Helicóptero/A pé/A cavalo (melhoria pós-v2.0.0)

> Só é possível testar esta seção se já existir (de uma versão anterior) algum item "Outro transporte" salvo com tipo Helicóptero, A pé ou A cavalo — ou inserindo um registro assim manualmente via backup/import para fins de teste.

- [ ] Um item já salvo com tipo Helicóptero/A pé/A cavalo continua aparecendo **normalmente** na timeline da viagem, com o ícone e label corretos
- [ ] O indicador correspondente (🚁/🚶/🐴) no cabeçalho da viagem continua contando esse item normalmente (sujeito à regra "só aparece quando > 0")
- [ ] Abrir esse item para editar: o formulário abre com a tag do tipo original (ex.: "Helicóptero") **visível e marcada como selecionada**, ao lado de Ônibus/Trem/Embarcação
- [ ] Ainda nesse formulário, **não é oferecida** nenhuma tag para os outros dois tipos removidos que não sejam o tipo atual do item (ex.: editando um item "A pé", não aparecem tags de "Helicóptero" nem "A cavalo")
- [ ] Trocar o tipo desse item para Ônibus/Trem/Embarcação e salvar: funciona normalmente; depois de salvo, não é mais possível voltar a selecionar o tipo antigo removido para esse item
- [ ] Excluir um item desses tipos: funciona normalmente, como qualquer outro "Outro transporte"

### 7B.7 Hospedagem

- [ ] Formulário com: tipo — **Hotel, Airbnb, Pousada, Hostel, Outro** (melhoria pós-v2.0.0: "Motel" e "Casa dos outros" removidos da seleção, "Outro" adicionado no lugar — ver 7B.7a) —, nome, data de check-in, **horário de check-in**, data de check-out, **horário de check-out**, código de reserva (opcional), **Observações** (opcional)
- [ ] Ao criar um item novo, **não é possível selecionar** Motel nem Casa dos outros — essas 2 tags não aparecem entre as opções
- [ ] As tags de tipo quebram para uma segunda linha automaticamente em telas estreitas — nunca aparece rolagem horizontal, nem as tags encolhem
- [ ] Uma hospedagem salva antes desta melhoria como Hotel/Airbnb/Hostel/Pousada continua abrindo com o tipo correto marcado ao editar (sem perda/mudança de dado)
- [ ] Ao criar uma hospedagem nova: **check-in** vem pré-preenchido com a **Data Inicial** da viagem e **check-out** com a **Data Final** da viagem (melhoria pós-v2.0.0 — antes os dois vinham com a Data Inicial)
- [ ] Ao editar uma hospedagem existente, as datas de check-in/check-out mostradas são sempre as já salvas, nunca as datas padrão da viagem
- [ ] **Horário de check-in e horário de check-out vêm pré-preenchidos com 12:00** ao criar uma nova hospedagem
- [ ] Horários são campos obrigatórios — usam o mesmo `TimePicker` já adotado no restante do app (mesmo padrão do Aluguel de Carro)
- [ ] Usuário consegue alterar os horários livremente antes de salvar
- [ ] Check-out não pode ser anterior ao check-in (calendário bloqueia + mensagem de erro como reforço)
- [ ] **Campo "Observações"**: opcional, multilinha, posicionado logo abaixo do código de confirmação; aceita texto livre (ex: informações do hotel, apartamento, estacionamento, café da manhã)
- [ ] Editar uma hospedagem existente: horários de check-in/check-out e observações carregam corretamente os valores já salvos (não resetam para 12:00/vazio)
- [ ] Item salvo aparece na timeline como **duas linhas**: "Check-in" no dia e horário de check-in, "Check-out" no dia e horário de check-out — ambas exibindo o horário cadastrado (mesmo tratamento visual de voos e outros transportes) e o nome da hospedagem
- [ ] Editar/excluir funcionam a partir de qualquer uma das duas linhas na timeline

### 7B.7a Compatibilidade — hospedagens antigas de Motel/Casa dos outros (melhoria pós-v2.0.0)

> Só é possível testar esta seção se já existir (de uma versão anterior) alguma hospedagem salva com tipo Motel ou Casa dos outros — ou inserindo um registro assim manualmente via backup/import para fins de teste.

- [ ] Uma hospedagem já salva com tipo Motel/Casa dos outros continua aparecendo **normalmente** na timeline da viagem (check-in/check-out, nome, horários)
- [ ] Abrir essa hospedagem para editar: o formulário abre com a tag do tipo original (ex.: "Motel") **visível e marcada como selecionada**, ao lado de Hotel/Airbnb/Pousada/Hostel/Outro
- [ ] Ainda nesse formulário, **não é oferecida** nenhuma tag para o outro tipo removido que não seja o tipo atual do item (ex.: editando uma hospedagem "Motel", não aparece a tag "Casa dos outros")
- [ ] Trocar o tipo dessa hospedagem para Hotel/Airbnb/Pousada/Hostel/Outro e salvar: funciona normalmente; depois de salvo, não é mais possível voltar a selecionar o tipo antigo removido
- [ ] Excluir uma hospedagem desses tipos: funciona normalmente, como qualquer outra

### 7B.8 Aluguel de carro

- [ ] Formulário com: agência, data/hora de retirada, data/hora de devolução, código de confirmação (opcional)
- [ ] Ao criar um aluguel novo: **retirada** vem pré-preenchida com a **Data Inicial** da viagem e **devolução** com a **Data Final** da viagem (melhoria pós-v2.0.0 — antes os dois vinham com a Data Inicial)
- [ ] Ao editar um aluguel existente, as datas de retirada/devolução mostradas são sempre as já salvas, nunca as datas padrão da viagem
- [ ] Devolução não pode ser anterior à retirada (calendário bloqueia + mensagem de erro como reforço)
- [ ] Item salvo aparece na timeline como **duas linhas**: "Retirada" e "Devolução", ambas com o nome da agência
- [ ] Editar/excluir funcionam a partir de qualquer uma das duas linhas

### 7B.9 Timeline

- [ ] Itens agrupados por dia, em ordem cronológica
- [ ] **Ordenação é estritamente por data e depois por hora** — check-in e check-out da hospedagem usam o horário real cadastrado, exatamente como voos, outros transportes e aluguel de carro; não existe mais regra especial posicionando check-in sempre no início do dia ou check-out sempre no fim
- [ ] Cenário de exemplo: no mesmo dia, um voo às 06:50, um check-in de hospedagem às 12:00 e uma retirada de carro às 15:00 aparecem **nessa ordem** (06:50 → 12:00 → 15:00), não agrupados por tipo
- [ ] Alterar o horário de check-in de uma hospedagem já cadastrada move a linha correspondente na timeline para refletir a nova posição cronológica
- [ ] Cada linha mostra ícone, título, subtítulo e horário (quando aplicável)
- [ ] Código do voo exibido **sem duplicação de IATA** (ex: "G31718", não "G3 G31718")
- [ ] Tocar em qualquer item da timeline abre a edição correspondente diretamente (não existe botão de editar separado)
- [ ] Timeline mostra corretamente uma viagem com voos + outro transporte + hospedagem + carro no mesmo dia, na ordem cronológica correta por horário

### 7B.10 Exclusão de viagem

- [ ] Viagem **sem** voos vinculados: excluir mostra confirmação simples (título + corpo + Excluir/Cancelar) — todos os botões totalmente visíveis, nenhum cortado
- [ ] Viagem **com** voos vinculados: diálogo mostra a pergunta "O que deseja fazer?" com a contagem de itens, seguida logo abaixo (espaçamento compacto) do botão **"Manter os voos e excluir a viagem"**
  - [ ] Botão "Cancelar" e o botão "Excluir tudo" ficam **totalmente visíveis**, nenhum cortado na parte inferior da tela, em qualquer tamanho de tela testado
  - [ ] **"Manter os voos e excluir a viagem":** apaga a viagem, hospedagens, carros e outros transportes; os voos **continuam existindo em Meus Voos**, só perdem o vínculo com a viagem
  - [ ] **"Excluir tudo":** apaga também os voos vinculados (não aparecem mais em Meus Voos)
  - [ ] **Cancelar:** nenhuma alteração é feita
- [ ] Após qualquer exclusão, o app volta para a lista de viagens

### 7B.11 Rotação de tela e estados

- [ ] Rotacionar a tela com um sheet de "adicionar item" aberto não perde os dados preenchidos nem causa crash
- [ ] Rotacionar a tela de detalhe da viagem preserva o estado (sheet aberto, diálogo de exclusão, etc.)

---

## 8. Companhias Aéreas

### 8.1 Listagem

- [ ] Tela de companhias aéreas acessível (via Configurações de Voos ou tela de voos)
- [ ] 7 companhias pré-cadastradas visíveis na ordem:
  1. Azul Linhas Aéreas
  2. Gol Linhas Aéreas
  3. LATAM Airlines
  4. Air France
  5. American Airlines
  6. Copa Airlines
  7. TAP Air Portugal

### 8.2 Dados das Companhias

- [ ] Cada companhia exibe: sigla IATA, nome completo
- [ ] URLs de check-in pré-cadastradas (verificar seção 7.5)
- [ ] Horários de check-in nacionais e internacionais corretos:
  - [ ] Azul: 72h / 72h
  - [ ] Gol: 48h / 48h
  - [ ] LATAM: 48h / 48h
  - [ ] Air France: 30h / 30h
  - [ ] American Airlines: 24h / 24h
  - [ ] Copa: 24h / 24h
  - [ ] TAP: 36h / 36h

### 8.3 Edição e Cadastro

- [ ] Editar companhia existente: campos abrem preenchidos
- [ ] Alterações em URL de check-in persistem e são usadas nos links da tela de voos
- [ ] Cadastrar companhia customizada (`isCustom = true`) funciona
- [ ] Companhia customizada aparece no seletor do formulário de voo

---

## 9. Configurações

### 9.1 Nome do Usuário

- [ ] Campo "Seu Nome" editável
- [ ] Nome salvo persiste após fechar e reabrir o app
- [ ] Inicial do nome refletida no avatar circular da HomeScreen imediatamente após salvar
- [ ] Restaurado corretamente via backup (seção SETTINGS)

### 9.2 Tema (seleção manual desde v2.2.2 — substituiu o dark-only fixo da v1.1.2)

- [ ] Configurações → Aparência exibe a opção **Tema**, acima da cor de destaque, com 3 opções: **Claro**, **Escuro**, **Seguir o sistema**
- [ ] Selecionar "Claro" aplica imediatamente o tema claro em todas as telas
- [ ] Selecionar "Escuro" aplica imediatamente o tema escuro em todas as telas
- [ ] Selecionar "Seguir o sistema" aplica o tema conforme a configuração do Android (testar alternando o tema do sistema com o app aberto)
- [ ] Opção selecionada exibe um ícone de confirmação (check) ao lado
- [ ] Preferência persiste após fechar e reabrir o app
- [ ] **Primeira instalação (sem preferência salva)**: o app inicia sempre em **Tema Escuro**, mesmo com o dispositivo configurado para tema claro
- [ ] Instalação com preferência de tema já salva anteriormente (ex.: restaurada de backup) **não** é forçada para Escuro — mantém o valor salvo

### 9.3 Cor de Destaque

- [ ] 7 opções de cor exibidas na ordem correta:
  1. Azul Petróleo `#4A94D0` **(padrão — sempre primeiro)**
  2. Amarelo Ouro `#C4974A`
  3. Azul Céu `#009CDE`
  4. Cereja Latam `#D7195B`
  5. Laranja Gol `#FF6A13`
  6. Roxo Ametista `#820AD1`
  7. Verde Esmeralda `#046A38`
- [ ] Selecionar cada cor atualiza a UI do app em tempo real (bottom nav, botões, chips, ícones)
- [ ] Cor selecionada persiste após fechar e reabrir o app
- [ ] Após reinstalar o app (sem restaurar backup), cor padrão é Azul Petróleo

### 9.4 Configurações de Voos

- [ ] **Link "Configurações de Voos" é exibido** na tela principal de Configurações (reativado pós-v2.1.0; havia ficado oculto entre v1.1.2 e v2.1.0)
- [ ] Tela de Configurações de Voos **não exibe** seletor de provider nem campo de chave de API (removidos da UI pós-v2.1.0) — a tela mostra apenas a lista de companhias aéreas
- [ ] Companhias aéreas padrão (seed) aparecem somente com nome/IATA, sem ação de excluir
- [ ] Companhias aéreas customizadas continuam totalmente editáveis e excluíveis (com aviso se houver voos vinculados)
- [ ] Busca de voos ("Buscar voo" no formulário) funciona normalmente sem exigir nenhuma configuração manual do usuário — provider ativo é resolvido internamente via Cloud Run

### 9.7 Busca de Voos — Cloud Run (v1.5+)

- [ ] "Buscar voo" com dados de um voo real conhecido → retorna origem, destino, horário e nacional/internacional corretos
- [ ] Resposta do Cloud Run preenche corretamente `departureUtcOffsetMinutes` (validar indiretamente: alertas de voo internacional disparam no horário do aeroporto de origem, não no horário do dispositivo)
- [ ] Cloud Run indisponível/timeout: lookup falha graciosamente, usuário preenche manualmente, sem crash
- [ ] **Nenhuma chave RapidAPI presente no APK**: decompilar/gerar o release (`assembleRelease`) e confirmar via grep binário que nenhuma string de chave conhecida aparece no artefato

### 9.5 Programas de Acesso

- [ ] Link "Programas de Acesso" em Configurações abre a tela de gerenciamento

### 9.6 Persistência Geral

- [ ] Todas as configurações persistem após: fechar app, reiniciar dispositivo, atualizar APK

### 9.8 Easter egg "Sobre" (v2.4.7) *(histórico — gesto removido por completo na v3.3.52, ver seção 47)*

> ⚠️ **Substituído na v2.4.7.** O Easter Egg anterior (toques disparando a animação do avião da splash cruzando a tela) foi removido na v2.4.4 e essa animação passou a ser a animação oficial de saída do app — ver seção 9.9. Os itens abaixo validam o Easter Egg **atual**.
> **Nota (adicionada na v3.3.52):** o gesto de 7 toques na linha "Sobre" foi removido por completo nessa versão — nenhum toque na linha "Sobre" dispara mais nada. Os itens abaixo ficam preservados como histórico (em algum ponto não documentado entre a v2.4.7 e a v3.3.50, o destino do gesto já havia mudado de animação para abertura da tela de créditos, também removida).

- [ ] 1 toque na linha "Sobre" (Configurações) não dispara nada visível
- [ ] 2 toques consecutivos não disparam nada
- [ ] 6 toques consecutivos não disparam nada
- [ ] O 7º toque consecutivo (dentro de ~1,6s do anterior) dispara a animação: o ícone do badge troca de "informação" para "avião" (crossfade + leve giro), o badge pulsa, e um ícone de avião decola do badge em diagonal com um rastro, encolhendo e desaparecendo (~1,5s no total)
- [ ] Toques muito espaçados (pausa maior que ~1,6s entre eles) reiniciam a contagem — 7 toques divididos em duas sequências espaçadas não disparam a animação
- [ ] Sair da tela "Sobre" (navegar para outra tela e voltar) reinicia a contagem — uma sequência parcial não continua de onde parou
- [ ] Repetir o teste com a viagem/animação em andamento: um novo disparo fica bloqueado por alguns segundos após a animação terminar (cooldown), depois volta a funcionar normalmente
- [ ] Durante os 6 primeiros toques, nenhum indicador visual de contagem é exibido
- [ ] A animação não altera nenhum dado do app, configuração ou o texto da versão exibida
- [ ] Após a animação, a tela "Sobre" retorna exatamente ao estado normal (ícone volta a ser "informação")
- [ ] Nenhum diálogo, snackbar ou mensagem aparece durante ou após a animação
- [ ] Fora do Easter Egg, a linha "Sobre" continua sem nenhuma outra ação de toque (não abre nada, não navega para lugar nenhum)
- [ ] Rotação de tela durante a exibição da animação não causa crash

### 9.9 Animação de saída do app com toque duplo (v2.4.4/v2.4.5)

- [ ] Na tela Início (raiz da navegação), pressionar o Back do sistema uma única vez não tem nenhum efeito visível (sem toast, snackbar ou diálogo) e não fecha o app
- [ ] Um segundo toque no Back dentro de ~2s do primeiro dispara a animação do avião (splash revertida/espelhada) e, ao terminar, fecha o app
- [ ] Se o segundo toque demorar mais de ~2s, ele é tratado como um novo "primeiro toque" (não fecha o app; reinicia a janela de 2s)
- [ ] Em qualquer outra tela (não a raiz da navegação), o Back continua voltando uma tela normalmente, sem qualquer alteração de comportamento
- [ ] A animação de saída é visualmente distinta do Easter Egg da seção 9.8 (uma é o avião cruzando a tela; a outra é o ícone decolando do badge)

---

## 10. Backup e Restauração ⚠️ SEÇÃO CRÍTICA

### 10.1 Pré-condição

Antes de testar backup, cadastrar manualmente:
- [ ] Ao menos 1 voo futuro
- [ ] Ao menos 1 cartão com benefício
- [ ] Ao menos 1 utilização no histórico
- [ ] Nome do usuário definido
- [ ] Cor de destaque alterada (ex: Laranja Gol)
- [ ] Tema alterado (ex: Claro)

### 10.2 Exportação — Backup Completo (ALL)

- [ ] Configurações → "Exportar Backup" → dialog de seleção de seções abre
- [ ] Todas as 8 seções marcadas por padrão:
  - [ ] Configurações Gerais
  - [ ] Salas VIP
  - [ ] Cartões
  - [ ] Programas de Acesso
  - [ ] Histórico de Utilizações
  - [ ] Voos
  - [ ] Companhias Aéreas
  - [ ] Viagens (v2.0.0; rótulo renomeado de "Minhas Viagens" em melhoria pós-v2.0.0)
- [ ] "Selecionar tudo" marca todas as seções
- [ ] "Limpar seleção" desmarca todas as seções
- [ ] Botão "Exportar" (ou confirmar) fica desabilitado quando nenhuma seção está marcada
- [ ] Ao confirmar com todas selecionadas → seletor de arquivo do Android abre
- [ ] Nome do arquivo sugerido: `tripcontrol-backup-YYYY-MM-DD-ALL.json` (v2.0.0 — renomeado de `lfc-bkp-*`; data de hoje, sufixo ALL)
- [ ] Arquivo salvo com sucesso no local escolhido
- [ ] Abrir o arquivo JSON: verificar estrutura com campo `"version": 6` e `"includedSections": []`

### 10.3 Exportação — Seção Única

- [ ] No dialog de seleção, marcar **apenas "Voos"** → confirmar
- [ ] Nome do arquivo sugerido: `tripcontrol-backup-YYYY-MM-DD-flights.json`
- [ ] Abrir arquivo JSON: `"includedSections": ["flights"]`
- [ ] Verificar que apenas voos estão no arquivo (outros campos = listas vazias / defaults)
- [ ] Testar pelo menos mais uma seção unitária:
  - [ ] Somente "Configurações Gerais" → sufixo `settings`
  - [ ] Somente "Salas VIP" → sufixo `lounges` (NÃO "salas")
  - [ ] Somente "Companhias Aéreas" → sufixo `airlines`
  - [ ] Somente "Viagens" → sufixo `travels`; arquivo contém viagens, vínculos de voo, outros transportes, hospedagens e aluguéis de carro

### 10.4 Exportação — Parcial (PARTIAL)

- [ ] Selecionar 2 ou mais seções (mas não todas) → confirmar
- [ ] Nome do arquivo sugerido: `tripcontrol-backup-YYYY-MM-DD-PARTIAL.json`

### 10.5 Importação — Backup Completo

Sequência de teste:

1. [ ] Exportar backup ALL (conforme seção 10.2)
2. [ ] Limpar dados do app (desinstalar e reinstalar, ou limpar dados nas configurações do Android)
3. [ ] Abrir o app → estado inicial: apenas seed data
4. [ ] Configurações → "Importar Backup" → selecionar o arquivo exportado
5. [ ] Dialog de seleção de seções abre com todas marcadas
6. [ ] Confirmar → AlertDialog de confirmação exibe aviso de sobrescrita
7. [ ] Confirmar a importação
8. [ ] Verificar restauração:
   - [ ] Nome do usuário restaurado
   - [ ] Cor de destaque restaurada (ex: Laranja Gol)
   - [ ] Voos restaurados (lista de voos idêntica)
   - [ ] Cartões restaurados com benefícios
   - [ ] Salas VIP restauradas (incluindo seed data)
   - [ ] Programas de acesso restaurados com cores
   - [ ] Histórico de utilizações restaurado
   - [ ] Companhias aéreas restauradas com URLs de check-in
   - [ ] Configurações de voos (provider, chave de API) restauradas no DataStore (não há UI para verificar visualmente — campos internos, sem tela de configuração)
   - [ ] **Viagens restauradas** (v2.0.0): viagens, itens (transportes/hospedagens/carros) e o vínculo voo↔viagem todos presentes; o voo vinculado aparece na timeline da viagem com os mesmos dados de antes do export
   - [ ] **Categorias da viagem restauradas** (melhoria pós-v2.0.0): uma viagem com 2+ categorias marcadas antes do export mostra exatamente as mesmas categorias marcadas após a importação
   - [ ] Importar um backup **antigo, sem o campo `categories`** (arquivo exportado antes desta melhoria) não gera erro — viagens restauradas ficam sem nenhuma categoria marcada (default vazio), o resto dos dados da viagem é restaurado normalmente

### 10.6 Importação — Seleção Parcial (Isolamento de Seções)

- [ ] Com dados existentes no app, importar arquivo ALL marcando **apenas "Configurações Gerais"**
- [ ] Após importar: salas, cartões, voos, histórico **não foram alterados**
- [ ] Apenas nome e cor foram atualizados pelo backup
- [ ] Importar apenas "Voos" → somente voos substituídos, demais dados intactos

### 10.7 Casos Críticos

- [ ] **accentColor restaura:** cor de destaque salva no backup aparece corretamente após import
- [ ] **themeDark restaura:** tema escuro/claro salvo no backup aplicado após import
- [ ] **Airlines vazias → seed:** importar backup sem companhias aéreas (ou com lista vazia) → 7 companhias padrão são inseridas automaticamente (sem deixar lista vazia)
- [ ] **URLs de check-in restauradas:** após importar backup de airlines, URLs dos links estão corretas
- [ ] **Backup v3 ou anterior (sem `includedSections`):** importar sem erros, todos os dados presentes no arquivo são restaurados

### 10.8 Edge Cases de Backup

- [ ] **Arquivo vazio / inválido:** selecionar arquivo que não é um JSON válido → erro amigável exibido, nenhum dado corrompido
- [ ] **Arquivo JSON de outro app:** importar arquivo JSON aleatório → erro amigável, nenhum dado corrompido
- [ ] **Cancelar no dialog de seções:** nenhuma alteração feita no banco
- [ ] **Cancelar no AlertDialog de confirmação:** nenhuma alteração feita no banco

### 10.9 Backup na Nuvem (Google Drive) — v1.2+

**Login / Conta:**
- [ ] "Entrar com Google" abre o seletor de contas do Credential Manager
- [ ] Cancelar o login → snackbar "Login cancelado", sem crash
- [ ] Após login, seção exibe "Conectado como" + e-mail
- [ ] "Sair da conta Google" desconecta e volta ao estado inicial
- [ ] Trocar de conta: sair → entrar com outra conta → backups vão para a nova conta
- [ ] Sessão restaurada automaticamente ao reabrir o app (e-mail persiste)

**Backup manual:**
- [ ] Primeiro backup: "Backup na Nuvem" solicita consent do Drive (uma vez) → upload OK → status "Sincronizado" + data/hora
- [ ] Sem internet: snackbar de offline, status "Backup pendente", app continua utilizável

**Feedback visual durante o backup (melhoria pós-v2.0.0):**
- [ ] Ao tocar em "Backup na Nuvem", o indicador de progresso (`CircularProgressIndicator`) e o texto "Enviando backup…"/"Uploading backup…" aparecem **imediatamente** na própria linha "Backup na Nuvem", sem atraso perceptível
- [ ] Enquanto o backup está em andamento, a linha **"Restaurar da Nuvem" permanece com o texto/chevron normais** (não mostra "Enviando backup…", nem spinner) — só "Backup na Nuvem" reflete a operação
- [ ] Enquanto o backup está em andamento, tocar novamente na linha "Backup na Nuvem" **não inicia** um segundo backup (linha sem resposta ao toque, sem ripple/indicação visual de clique)
- [ ] Tocar em "Restaurar da Nuvem" enquanto um backup está em andamento também não dispara nada (guard mútuo entre as duas operações preservado)
- [ ] Ao finalizar (sucesso): indicador de progresso desaparece, chevron volta a aparecer, texto volta a mostrar "Último backup: {data/hora}"
- [ ] Ao finalizar (erro, ex.: sem internet no meio do envio): indicador de progresso desaparece, botão reabilita, status reflete o erro real (não fica travado em "Enviando backup…")
- [ ] Não há atraso artificial — o indicador de progresso reflete exatamente a duração real da chamada de rede

**Feedback visual durante a restauração (correção v2.1.0 — antes acionava por engano o indicador do botão de backup):**
- [ ] Ao tocar em "Restaurar da Nuvem", o indicador de progresso e o texto **"Restaurando da Nuvem…"/"Restoring from Cloud…"** aparecem **na própria linha "Restaurar da Nuvem"**, imediatamente
- [ ] Enquanto a restauração está em andamento (buscando a lista de backups, ou já restaurando o escolhido), a linha **"Backup na Nuvem" permanece com o texto/chevron normais** (não mostra "Restaurando da Nuvem…", nem spinner nela)
- [ ] Tocar novamente em "Restaurar da Nuvem" enquanto já está em andamento **não inicia** uma segunda restauração
- [ ] Tocar em "Backup na Nuvem" enquanto uma restauração está em andamento também não dispara nada
- [ ] Ao finalizar (sucesso ou erro): o indicador de progresso da linha "Restaurar da Nuvem" desaparece, chevron volta a aparecer, texto volta a "Baixar e restaurar o último backup"; a linha "Backup na Nuvem" nunca é afetada por esse ciclo

**Múltiplos backups (v1.5+):**
- [ ] Cada novo backup cria um arquivo novo (não sobrescreve o anterior)
- [ ] Criar um 4º backup → poda automática mantém apenas os 3 mais recentes; o mais antigo é excluído do Drive
- [ ] Nenhum backup exibido com data inválida (ex: `31/12/1969`) — arquivos legados/malformados nunca aparecem na lista
- [ ] Arquivo legado single-file (`lfc-backup.json`, se existir de versões anteriores) é varrido do Drive no próximo backup

**Restauração com seleção (v1.5+):**
- [ ] "Restaurar da Nuvem" exibe lista dos backups disponíveis (data/hora), sem aplicar automaticamente
- [ ] O backup mais recente vem pré-selecionado
- [ ] É possível escolher um backup diferente do mais recente antes de confirmar
- [ ] Após confirmar, o backup escolhido (não necessariamente o mais novo) é baixado e aplicado
- [ ] Usuário sem backup na nuvem: mensagem "Nenhum backup encontrado", nada alterado

**Proteção contra sobrescrita (v1.5+):**
- [ ] Com banco local vazio (ex: reinstalação recente) e backup remoto válido existente: backup automático NÃO sobrescreve o backup remoto
- [ ] Com banco local vazio e nenhum backup remoto existente: backup é enviado normalmente (nada a proteger)

**Backup automático "inteligente" (melhoria pós-v2.0.0 — substituiu o debounce fixo de 15s):**
- [ ] Criar/editar/excluir um voo, cartão, benefício, sala favorita, **item de viagem** (voo vinculado, hospedagem, aluguel, outro transporte) ou alterar configurações (nome, cor, idioma) → **nenhum upload imediato**; nada de errado visível ao usuário
- [ ] Após qualquer uma dessas alterações, aguardar **5 minutos sem fazer mais nenhuma mudança** → upload dispara sozinho (conferir logcat tag `CloudBackup`: "5min quiet period elapsed, uploading")
- [ ] Fazer uma nova alteração **antes** dos 5 minutos completarem → o cronômetro reinicia do zero (upload não dispara nos 5 minutos originais, só 5 minutos após a última alteração)
- [ ] Várias alterações em sequência rápida (mesmo espalhadas ao longo de alguns minutos, desde que sempre dentro da janela de 5 min) → apenas **UM** upload no final, nunca um por alteração
- [ ] Fazer uma alteração e, **antes** dos 5 minutos, colocar o app em segundo plano (Home/Recentes) → upload dispara imediatamente ao sair (não espera o resto dos 5 minutos) — conferir logcat: "app backgrounded with pending changes, flushing now"
- [ ] Fazer uma alteração e tocar em "Backup na Nuvem" manualmente antes dos 5 minutos → upload imediato (como sempre); ao completar os 5 minutos da alteração original, **nenhum segundo upload redundante** deve ocorrer
- [ ] Alterações offline → status "Backup pendente" → religar rede → reenvio automático
- [ ] Backup pendente + fechar app → reabrir → reenvio automático no start
- [ ] Upload nunca trava a UI
- [ ] JSON exportado, pasta do app no Drive (`appDataFolder`) e retenção dos **3 backups mais recentes** continuam idênticos a antes desta mudança
- [ ] Backup/exportação/importação **local** (JSON via seletor de arquivo) continuam funcionando exatamente como antes — não foram tocados

---

## 10.10 Google Play In-App Update (v1.5+)

- [ ] Diálogo "Nova versão disponível" implementado com botões "Atualizar agora" / "Depois"
- [ ] "Depois" fecha o diálogo sem interromper o uso do app
- [ ] "Atualizar agora" inicia o download (Flexible flow) sem sair do app
- [ ] Download concluído → diálogo de "Atualização pronta" com opção de reiniciar
- [ ] Cancelar/ignorar o diálogo de qualquer forma não causa crash
- [ ] **Teste completo depende de publicação real na Play Store** — sideload de APK nunca aciona o fluxo (ver KNOWN_ISSUES.md ISSUE-010); validar apenas após upload do AAB e instalação via Play (Internal/Closed Testing) de uma versão anterior

---

## 11. Identidade Visual e Responsividade

### 11.1 Cores e Tema

- [ ] Tema escuro: fundo escuro, texto claro — sem elementos branco-sobre-branco ou preto-sobre-preto
- [ ] Tema claro: fundo claro, texto escuro — mesma verificação
- [ ] Cada cor de destaque aplicada consistentemente em: bottom nav (aba ativa), botões primários, chips, ícones de ação, avatar
- [ ] Nenhuma cor de destaque gera contraste ilegível com o fundo do tema

### 11.2 Ícone do App

- [ ] Ícone do launcher exibido corretamente na home screen do Android (não é o ícone padrão Android)
- [ ] Ícone redondo (`ic_launcher_round`) exibido corretamente em launchers que usam forma circular
- [ ] Ícone adaptativo funciona em Android 8.0+ (sem recorte indesejado)
- [ ] Ícone em tema monocromático do Android (se o launcher suportar)

### 11.3 Edge Cases de Layout

- [ ] Nomes longos de sala VIP não quebram o layout (truncados com `...`)
- [ ] Nomes longos de companhia aérea não quebram o formulário de voo
- [ ] Teclado virtual não sobrepõe campos em formulários (`adjustResize` funcionando)
- [ ] Telas com LazyColumn roláveis até o final sem conteúdo cortado

---

## 12. Release Validation

> Executar apenas quando o teste completo foi concluído e nenhum item está marcado como `[!]`.

- [ ] Build DEBUG gerado com sucesso (`./gradlew assembleDebug`) — `app/build/outputs/apk/debug/app-debug.apk`
- [ ] Build RELEASE gerado com sucesso (`./gradlew assembleRelease`) — `app/build/outputs/apk/release/app-release.apk`
- [ ] AAB gerado com sucesso (`./gradlew bundleRelease`) — `app/build/outputs/bundle/release/app-release.aab`
- [ ] Assinatura de release validada: `./gradlew signingReport` → variante `release` aponta para o keystore de produção (`lounge-release.jks`), não para o keystore de debug
- [ ] APK instala corretamente sobre versão anterior (sem desinstalar — upgrade in-place)
- [ ] App abre normalmente após upgrade (migração de banco executada sem crash)
- [ ] `CHANGELOG.md` atualizado com as mudanças desta versão
- [ ] `HANDOFF.md` atualizado se houver mudanças arquiteturais
- [ ] Versão (`versionName` e `versionCode`) incrementada em `app/build.gradle.kts`
- [ ] Seção "Sobre" do app exibe a versão correta (lida dinamicamente de `BuildConfig.VERSION_NAME` — não precisa de edição manual)
- [ ] Nenhum arquivo sensível commitado (`local.properties` ausente do repositório)
- [ ] Nenhuma chave/segredo de API presente no APK ou AAB gerado
- [ ] Git working tree limpo (sem arquivos modificados sem commit)
- [ ] Tag de release criada: `git tag v1.5.0`

---

## 13. Migração Android 16 (API 36)

> Validação da migração de `compileSdk`/`targetSdk` 35 → 36, AGP 8.7.2 → 8.10.0, Gradle 8.9 → 8.11.1 (v1.5.1).

### Build — já validado

- [x] Build DEBUG
- [x] Build RELEASE
- [x] Build AAB
- [x] R8 (minificação de release sem erros)
- [x] Lint (`lintVitalRelease` sem erros)
- [x] Assinatura Release (variante `release` aponta para `lounge-release.jks`, não debug)

### Validação manual em dispositivo — pendente

> Nenhuma incompatibilidade de build foi encontrada. Os itens abaixo cobrem comportamento em runtime, ainda não testado em dispositivo físico pós-migração.

- [ ] Google Sign-In
- [ ] Backup Google Drive
- [ ] Restore Google Drive
- [ ] Busca de voos
- [ ] Cloud Run
- [ ] Notificações
- [ ] In-App Update
- [ ] Predictive Back
- [ ] Edge-to-edge

---

## 14. Internacionalização (i18n)

- [ ] Configurações → seção "Idioma" exibe 3 opções: Sistema, Português (Brasil), English (US)
- [ ] Selecionar "Português (Brasil)" → todas as telas exibem texto em pt-BR imediatamente, sem precisar reiniciar o app
- [ ] Selecionar "English (US)" → todas as telas exibem texto em en-US imediatamente
- [ ] Selecionar "Sistema" → segue o idioma configurado no Android
- [ ] Seleção de idioma persiste após fechar e reabrir o app
- [ ] Restaurado corretamente via backup (`appLanguage` faz parte da seção Configurações Gerais)
- [ ] **Viagens em ambos os idiomas**: título da aba, formulários (viagem/transporte/hospedagem/aluguel de carro — incluindo os campos "Cidade/Estado de destino" e "País"), textos da timeline ("Check-in"/"Check-in", "Check-out"/"Check-out", "Retirada"/"Pickup", "Devolução"/"Return"), diálogo de exclusão e mensagens de erro de data — tudo traduzido, nenhum texto hardcoded em português aparecendo no idioma inglês (ou vice-versa)
- [ ] Notificações de voo (título e corpo) respeitam o idioma selecionado
- [ ] Nome do app no launcher/tela "Sobre" é "Trip Control" em ambos os idiomas (nome próprio, não traduzido)
- [ ] Nenhuma string quebrada, com chave de recurso aparecendo literalmente (ex: `R.string.xxx`) em nenhuma tela, em nenhum dos dois idiomas

## 15. Renomeação do Aplicativo (Trip Control)

- [ ] Nome do app no launcher do Android (ícone na tela inicial/gaveta de apps) exibe **"Trip Control"**
- [ ] Tela "Sobre" (Configurações) exibe "Trip Control" + `v2.2.0` (via `BuildConfig.VERSION_NAME`, dinâmico)
- [ ] Header da HomeScreen exibe "Trip Control" ao lado do ícone
- [ ] Card de onboarding (sem cartões cadastrados) exibe "Bem-vindo ao Trip Control" / "Welcome to Trip Control"
- [ ] Nenhuma tela do app exibe o nome antigo "Lounge Flight Control" em texto visível ao usuário
- [ ] **`applicationId` inalterado**: `com.dantweet.loungeflightcontrol` — confirmar via `adb shell pm list packages | grep loungeflightcontrol` ou nas informações do app nas Configurações do Android
- [ ] App instalado antes da v2.0.0 recebe a atualização **no mesmo pacote** (não cria um segundo app/ícone duplicado na tela inicial)
- [ ] Dados locais (Room, DataStore) e sessão do Google Drive **sobrevivem intactos** após atualizar de uma versão anterior para v2.0.0 (não é uma reinstalação limpa)
- [ ] Exportar um novo backup local → nome sugerido do arquivo começa com `tripcontrol-backup-` (não mais `lfc-bkp-`)
- [ ] Um backup local antigo, com nome `lfc-bkp-*.json` de uma versão anterior, ainda é aceito e importado normalmente pelo seletor de arquivos
- [ ] Um backup antigo no Google Drive, com nome `lfc-backup-*.json`, ainda aparece na lista de "Restaurar da Nuvem" e é restaurado corretamente
- [ ] Um novo backup enviado ao Google Drive é salvo com o nome `tripcontrol-backup-yyyy-MM-dd-HHmm.json`
- [ ] Com backups antigos (`lfc-backup-*`) e novos (`tripcontrol-backup-*`) coexistindo no Drive, a poda automática mantém corretamente apenas os 3 mais recentes **no total**, somando os dois prefixos

---

## 11. Melhorias pós-v2.1.0 (v2.1.1 e v2.1.2)

### 11.1 Cadastro de voo em tela cheia

- [ ] Abrir "Novo Voo" a partir de "Voos Ativos" ou de dentro de uma Viagem abre uma tela cheia (`FlightFormScreen`), não mais um bottom sheet
- [ ] Botão/gesto de voltar com formulário sujo aciona o alerta "Deseja sair sem salvar?"
- [ ] Ao salvar um voo criado a partir de dentro de uma Viagem, o voo é automaticamente vinculado à viagem e aparece na timeline

### 11.2 Horário de chegada (voos e Outros Transportes)

- [ ] Campo de horário de chegada (`arrivalTimeLocal`) é preenchido automaticamente pela busca de voo, quando a API retorna o dado
- [ ] Campo de horário de chegada pode ser preenchido manualmente
- [ ] Voo sem horário de chegada preenchido: timeline exibe apenas o horário de partida (sem intervalo)
- [ ] Voo com horário de chegada preenchido: timeline exibe intervalo partida–chegada
- [ ] Outros Transportes: mesmo campo de horário de chegada, mesmo comportamento (com/sem chegada preenchida) refletido na timeline

### 11.3 Timeline da viagem

- [ ] Cabeçalho de dia exibe o ano (`dd MMM yyyy`), não apenas dia e mês
- [ ] Tag de classificação (Ida/Volta/Conexão) aparece como texto discreto abaixo do horário, não mais como "pill" colorida
- [ ] Ícone do voo gira conforme o sentido: Ida (0°), Volta (180°), Conexão (90°)
- [ ] Ícone de Outros Transportes **não gira** (permanece sempre na posição padrão, independente do sentido — corrigido em v2.1.3, ver seção 12.4)
- [ ] Itens de Outros Transportes seguem o mesmo padrão visual dos voos na timeline (intervalo de horário + tag), exceto a rotação do ícone

### 11.4 Autocomplete ampliado

- [ ] Sugestões de autocomplete (cidade, empresa, origem/destino, nome de hospedagem, agência) incluem valores já usados em viagens/transportes/hospedagens/aluguéis cadastrados no app, além do histórico dedicado

### 11.5 Avisos de exclusão

- [ ] Excluir uma companhia aérea com voos vinculados exibe aviso informando a quantidade de voos afetados
- [ ] Excluir um cartão com benefícios/utilizações vinculados (`CardDeleteDialog`) exibe a contagem de benefícios/utilização afetados
- [ ] Remover um programa durante a edição de um cartão, quando há utilização vinculada, exibe aviso com a contagem; cancelar reverte o checkbox

### 11.6 Configurações de Voos reativado

- [ ] Ver seção 9.4 acima (link visível, sem UI de provider/chave de API, companhias padrão somente leitura)

---

## 12. Melhorias e correções v2.1.3

### 12.1 Múltiplos destinos por viagem

- [ ] Tela de cadastro/edição de viagem exibe botão "+ DESTINO" abaixo do destino principal (Cidade/Estado + País)
- [ ] Tocar em "+ DESTINO" adiciona um novo bloco com campo de cidade (autocomplete) e estado/país
- [ ] País do novo destino extra vem pré-preenchido com "Brasil", editável, igual ao destino principal
- [ ] É possível adicionar quantos destinos extras forem necessários
- [ ] Cada destino extra tem um ícone de remover, que apaga só aquele bloco
- [ ] Remover todos os destinos extras não afeta o destino principal (continua obrigatório e sempre presente)
- [ ] Salvar a viagem persiste os destinos extras; reabrir a edição os exibe corretamente, na mesma ordem
- [ ] Uma viagem sem nenhum destino extra continua funcionando exatamente como antes (compatibilidade com viagens antigas)
- [ ] Destinos extras sobrevivem a backup local e restauração (export → import → destinos extras presentes)
- [ ] Destinos extras sobrevivem a backup no Google Drive e restauração

### 12.2 Hospedagem: cidade e estado/país

- [ ] Formulário de hospedagem exibe campos de Cidade (autocomplete) e Estado/País logo abaixo do nome
- [ ] Ao adicionar uma nova hospedagem, os dois campos vêm pré-preenchidos com o destino principal da viagem
- [ ] Os campos são editáveis e opcionais (é possível salvar em branco)
- [ ] Editar uma hospedagem cadastrada antes dessa versão não quebra (campos aparecem vazios, editáveis normalmente)
- [ ] Cidade/estado da hospedagem sobrevivem a backup/restauração local e Google Drive

### 12.3 Seleção de intervalo de datas (Viagem, Hospedagem, Aluguel de veículo)

- [ ] Tocar no campo de data (inicial ou final) abre um seletor de **intervalo** único (Material 3), não mais dois calendários separados
- [ ] Primeiro toque no calendário define a data inicial; segundo toque define a final
- [ ] Tocar duas vezes no mesmo dia define início e fim iguais
- [ ] Cabeçalho do seletor mostra as duas datas em linhas separadas, com fonte legível, sem quebrar em várias linhas
- [ ] Depois de confirmado, tocar em qualquer um dos dois campos reabre o intervalo já preenchido, permitindo ajustar ambas as datas
- [ ] Comportamento idêntico nos três formulários: Viagem, Hospedagem, Aluguel de veículo

### 12.4 Validação de datas dentro do período da viagem

- [ ] Dentro de uma viagem, tentar selecionar uma data de voo/hospedagem/aluguel/outro transporte **antes** da data inicial da viagem é bloqueado pelo calendário
- [ ] Idem para uma data **depois** da data final da viagem
- [ ] Mensagem explicando o motivo aparece quando aplicável
- [ ] Fora do contexto de uma viagem (aba "Voos Ativos"), datas passadas/futuras continuam livres, sem nenhuma restrição (comportamento inalterado)

### 12.5 Categoria "Família"

- [ ] "Família" aparece como opção de categoria no cadastro/edição de viagem, junto com Amigos, Casal, Lazer, Sozinho, Trabalho
- [ ] Selecionável e desmarcável normalmente; aparece na tela de detalhe da viagem quando marcada
- [ ] Sobrevive a backup/restauração local e Google Drive

### 12.6 Autocomplete limitado a 3 sugestões

- [ ] Em qualquer campo com autocomplete (cidade, hospedagem, locadora, empresa de transporte), digitar um texto com muitos resultados mostra no máximo 3 sugestões visíveis de cada vez
- [ ] É possível rolar dentro da lista de sugestões para ver as demais, quando houver mais de 3
- [ ] Ordem, conteúdo e histórico das sugestões não mudaram (mesmas sugestões de antes, só a altura visível da lista)

### 12.7 Viagens anteriores agrupadas por ano — ⚠️ revertido, ver seção 16.2

O agrupamento por ano descrito abaixo foi revertido em uma correção posterior (junto com o accordion por ano da seção 14.2) — o comportamento **atual** é validado na seção 16.2. Este item permanece só como registro histórico, não deve ser usado para validar builds atuais.
~~- Ao expandir "Viagens anteriores" na tela Viagens, aparece um cabeçalho de ano acima de cada grupo de viagens~~
~~- Anos aparecem do mais recente para o mais antigo~~
~~- Dentro de cada ano, viagens ordenadas da mais recente para a mais antiga~~

### 12.8 Rolagem preservada na lista de viagens (causa raiz corrigida na v2.4.6)

> A primeira tentativa (v2.4.4) reduzia o problema mas não o eliminava, especialmente com a viagem aberta em "Viagens anteriores" — a causa raiz (um `LaunchedEffect` de busca recolapsando a seção a cada retorno da tela) foi corrigida na v2.4.6. Os itens abaixo validam o comportamento **atual**.

- [ ] Rolar a lista de viagens até qualquer posição, abrir uma viagem **futura**, voltar — a posição de rolagem é preservada **exatamente**
- [ ] Repetir com uma viagem **passada** ("Viagens anteriores")
- [ ] Repetir com "Viagens anteriores" **expandida** antes de abrir a viagem — continua expandida e na mesma posição ao voltar
- [ ] Repetir a navegação (abrir/voltar) múltiplas vezes seguidas — a posição nunca muda, nem some
- [ ] Usar a busca, limpar a busca, depois abrir uma viagem e voltar — o estado de expansão de "Viagens anteriores" anterior à busca é respeitado (a lógica que força a seção aberta durante uma busca não deve mais interferir na restauração da tela)
- [ ] Trocar de aba pela bottom navigation e voltar para "Viagens" continua abrindo do topo (a posição só reseta ao abandonar de fato a tela — trocar de aba, recriação da tela ou fechar o app — nunca ao simplesmente entrar e voltar de uma viagem)

### 12.9 Sincronização do horário do aluguel de veículo

- [ ] Ao abrir um novo cadastro de aluguel, horários de retirada e devolução começam ambos em 12:00
- [ ] Alterar o horário de retirada também atualiza o horário de devolução, enquanto a devolução não tiver sido editada manualmente
- [ ] Editar manualmente o horário de devolução pela primeira vez interrompe a sincronização — alterações futuras na retirada não afetam mais a devolução
- [ ] Ambos os campos continuam totalmente editáveis a qualquer momento

### 12.10 Card "Voos ativos" no painel inicial

- [ ] Card mostra o número em destaque e o rótulo "Voos ativos" uma única vez (sem texto duplicado)
- [ ] Mesmo padrão visual dos demais cards do painel (Viagens, Salas, Cartões)

### 12.11 Edição de voo — nomes de aeroportos

- [ ] Abrir a edição de um voo pela primeira vez (sem ter aberto antes na mesma sessão) exibe corretamente os nomes dos aeroportos de origem/destino, não só os códigos IATA
- [ ] Repetir o teste em várias viagens diferentes, sempre na primeira abertura

---

## 13. Perfil do Viajante (v2.2.0)

### 13.1 Acesso

- [ ] Tela "Viagens" exibe um botão circular com ícone de pessoa no topo, ao lado do botão de adicionar viagem
- [ ] Tocar no botão abre a tela "Perfil do Viajante"
- [ ] Botão de voltar no topo da tela retorna para "Viagens"

### 13.2 Estado vazio (sem viagens cadastradas)

- [ ] Com nenhuma viagem cadastrada no app, a tela mostra um estado vazio único (ícone + título + mensagem), sem resumo nem cards
- [ ] Cadastrar a primeira viagem e reabrir o Perfil do Viajante já mostra o resumo/cards normalmente

### 13.3 Resumo

- [ ] Exibe 5 indicadores: Viagens concluídas, Países visitados, Cidades visitadas, Voos realizados, Carros alugados
- [ ] Números refletem apenas viagens/voos/aluguéis já **concluídos** (uma viagem futura ou em andamento não conta)
- [ ] Resumo rola horizontalmente se não couber na largura da tela

### 13.4 Cards e expansão

- [ ] 6 cards sempre visíveis, nesta ordem: Viagens, Destinos, Voos, Hospedagens, Aluguel de veículos, Outros transportes
- [ ] Tocar em um card expande, mostrando Estatísticas, Recordes e Curiosidades (nessa ordem, quando existirem)
- [ ] **Apenas um card fica expandido por vez** — tocar em outro card fecha automaticamente o anterior
- [ ] Transição de abertura/fechamento é suave, não instantânea
- [ ] Card de uma categoria sem nenhum registro (ex.: nunca alugou carro) mostra "Nenhum registro ainda" no lugar do subtítulo, e uma mensagem de estado vazio ao expandir, em vez de estatísticas quebradas

### 13.5 Conteúdo das estatísticas

- [ ] Todas as frases aparecem em linguagem natural (ex.: "Você já realizou 12 voos."), nunca como número isolado, tabela ou gráfico
- [ ] Nenhuma estatística de "mais usado/visitado/comum" aparece quando há empate entre dois ou mais valores
- [ ] Nenhuma estatística de comparação aparece com menos de 2 registros comparáveis
- [ ] Testar com poucas viagens cadastradas (1-2): a maioria das comparações deve estar ausente, sem erro nem "N/A"
- [ ] Testar com muitas viagens/voos/hospedagens/aluguéis variados: todas as 6 categorias devem mostrar estatísticas, recordes e curiosidades

### 13.6 Navegação, rotação e performance

- [ ] Rotacionar o dispositivo com um card expandido mantém o card expandido após a rotação
- [ ] Sair da tela (voltar) e reabrir recalcula os dados corretamente (reflete viagens adicionadas/editadas nesse meio tempo)
- [ ] Abrir a tela não trava nem demora perceptivelmente, mesmo com um volume grande de viagens/voos/hospedagens cadastrados
- [ ] Rolar a lista de cards não recalcula as estatísticas a cada frame (sem travamentos ao rolar)

### 13.7 Consistência dos dados

- [ ] Números do resumo (topo) batem com o conteúdo dos cards correspondentes (ex.: "Voos realizados" do resumo bate com o total mencionado dentro do card Voos)
- [ ] Editar uma viagem/voo/hospedagem e reabrir o Perfil do Viajante reflete a mudança

---

## 14. Correções v2.2.1

### 14.1 Tipo "Carro" em Outros Transportes — ⚠️ revertido, ver seção 16.1 (Meios Próprios)

"Carro" foi removido de novo do seletor de Outros Transportes pouco depois desta correção, e reformulado como parte da categoria separada **Meios Próprios**. O comportamento **atual** é validado na seção 16.1. Este item permanece só como registro histórico.
~~- Seletor de tipo em Outros Transportes exibe, nesta ordem exata: Carro, Ônibus, Trem, Embarcação, Outro~~

### 14.2 Accordion por ano em "Viagens anteriores" — ⚠️ revertido, ver seção 16.2

Revertido junto com 12.7. O comportamento **atual** (seção única expansível, sem accordion por ano) é validado na seção 16.2.

### 14.3 Múltiplos destinos: autocomplete de País + exibição completa

- [ ] Campo País/Estado (destino principal) sugere valores conforme digitação, com o mesmo comportamento visual do campo Cidade
- [ ] Sugestões do campo País nunca incluem nomes de cidade, e vice-versa
- [ ] Campo País de um destino adicional também tem autocomplete, de forma independente do destino principal
- [ ] Cadastrar uma viagem com 3 destinos (ex.: São Paulo/Brasil, Rio de Janeiro/Brasil, Buenos Aires/Argentina) e verificar que a tela de detalhe exibe todos os 3, na ordem cadastrada
- [ ] Abrir uma viagem antiga com um único destino: continua exibida normalmente, sem nenhuma mudança visível

### 14.4 Pluralização no Perfil do Viajante

- [ ] Com 0, 1 e 2+ viagens/países/cidades/voos/hospedagens/carros alugados/transportes, cada frase e cada chip do resumo mostra a forma singular/plural correta em português (ex.: "1 país" vs. "2 países")
- [ ] Repetir a checagem acima com o idioma do app em inglês
- [ ] Nenhuma frase do Perfil do Viajante quebra ou mostra texto malformado nos casos de contagem 0 ou 1

### 14.5 Regressão e build

- [ ] Nenhuma funcionalidade fora do escopo desta versão foi alterada (navegação, backup, demais telas)
- [ ] Tela "Sobre" exibe a versão "2.2.1"
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 16. Reversões pós-v2.2.1 e "Meios Próprios" (estado atual do módulo Viagens)

### 16.1 Outros Transportes vs. Meios Próprios

- [ ] Seletor de tipo em **Outro Transporte** exibe apenas: Ônibus, Trem, Embarcação, Outro (sem "Carro")
- [ ] Existe uma opção separada de adicionar item, **Meios Próprios**, com seletor de tipo: Carro, Moto, Bicicleta, Outro
- [ ] Formulário de Meios Próprios **não** tem campo de Companhia nem de Localizador; tem um campo de Observações livre no lugar
- [ ] Formulário de Outro Transporte tem Companhia (com autocomplete) e Localizador; layout: Data e Localizador lado a lado, depois Horário de partida e chegada lado a lado
- [ ] Formulário de Meios Próprios (sem Localizador): Data ocupa a linha inteira sozinha, seguida por Horário de partida e chegada lado a lado
- [ ] Cadastrar um item de cada tipo de Meios Próprios (Carro/Moto/Bicicleta/Outro) e verificar ícone próprio na timeline e no indicador do cabeçalho
- [ ] Indicador de Meios Próprios no cabeçalho da viagem conta **todos** os subtipos juntos (carro+moto+bicicleta+outro), diferente de Outro Transporte onde cada tipo tem indicador separado
- [ ] Validação: cadastrar horário de partida igual ao de chegada (em qualquer um dos dois formulários) é bloqueado com mensagem de erro antes de salvar
- [ ] Abrir o Perfil do Viajante → card "Outros transportes": estatísticas **não** incluem nenhum item de Meios Próprios (cadastrar vários itens de Meios Próprios e confirmar que os números do card não mudam)
- [ ] "Vincular voo existente" dentro de uma viagem lista apenas voos ainda não vinculados a nenhuma viagem

### 16.2 "Viagens anteriores" — comportamento atual (accordion por ano revertido)

- [ ] Seção "Viagens anteriores" expande/recolhe como um bloco único ao tocar no cabeçalho (sem accordion por ano, sem cabeçalhos de ano)
- [ ] Lista dentro da seção ordenada da viagem concluída mais recente para a mais antiga

---

## 17. Base de Aeroportos e Autocomplete (v2.3.0)

### 17.1 Busca de aeroportos (formulário de voo e cadastro de sala VIP)

- [ ] Digitar um código IATA de 2+ caracteres (ex.: "GR") no campo de origem/destino do voo mostra sugestões com o aeroporto mais óbvio primeiro (ex.: "GRU" antes de outros aeroportos começando com "GR")
- [ ] Digitar um IATA exato (ex.: "SSA") mostra esse aeroporto em primeiro lugar, mesmo havendo outros aeroportos cujo nome/cidade contenha termos parecidos
- [ ] Digitar parte do nome de uma cidade (ex.: "Sal") mostra Salvador entre as primeiras sugestões
- [ ] Buscar aeroportos internacionais pouco comuns (ex.: cidades europeias, asiáticas) retorna resultados corretos — confirma que a base cobre bem além dos aeroportos brasileiros
- [ ] Máximo de 5 sugestões exibidas por vez
- [ ] Digitar menos de 2 caracteres não mostra nenhuma sugestão
- [ ] **Comportamento ao perder o foco:** digitar um IATA válido completo e tocar fora do campo — a lista de sugestões some e um único card com o aeroporto correspondente aparece no lugar
- [ ] Digitar um texto que não corresponde a nenhum IATA exato e tocar fora do campo — nenhum card aparece (nem a lista de sugestões, que já tinha sumido)
- [ ] Tocar de volta no campo após perder o foco restaura o comportamento de busca normal (lista de sugestões conforme digita)
- [ ] Mesmo comportamento validado em **ambos** os pontos de uso: formulário de voo (origem e destino) e cadastro de sala VIP (campo de aeroporto)
- [ ] Selecionar um aeroporto pela lista de sugestões preenche o campo corretamente em ambos os locais

### 17.2 Autocomplete de texto livre (Cidade, País, Hospedagem, Locadora, Empresa de transporte)

- [ ] Campo Cidade (destino da viagem, origem/destino de transporte) sugere valores já cadastrados no app conforme digita
- [ ] Campo País/Estado sugere valores já cadastrados, e **nunca** mistura sugestões com o campo Cidade (bases de dados separadas)
- [ ] Campo Nome da Hospedagem sugere hospedagens já cadastradas
- [ ] Campo Agência (Aluguel de Veículo) sugere agências já cadastradas
- [ ] Campo Empresa (Outro Transporte) sugere empresas já cadastradas
- [ ] Cada campo mostra no máximo 3 sugestões visíveis por vez, com rolagem interna para ver as demais
- [ ] Sugestões não diferenciam maiúsculas/minúsculas nem acentos (ex.: digitar "sao paulo" sugere "São Paulo" já cadastrado)
- [ ] Uma sugestão idêntica (ignorando maiúsculas/acentos) ao valor já digitado no campo não aparece na lista
- [ ] Sugestões aparecem imediatamente após uma importação/restauração de backup (sem precisar reiniciar o app)

---

## 18. Melhorias e correções v2.2.2 a v2.3.1

### 18.1 Salas VIP — filtros dinâmicos e ícones (v2.2.2)

- [ ] Chips de filtro por programa na tela Salas VIP refletem exatamente os programas cadastrados pelo usuário (não uma lista fixa) — cadastrar um novo programa e verificar que um novo chip aparece automaticamente
- [ ] Excluir um programa remove o chip correspondente automaticamente
- [ ] "Todos" e "Favoritos" sempre aparecem primeiro, fixos; os demais em ordem alfabética
- [ ] No detalhe da sala, o ícone de "Como chegar" é visualmente diferente do ícone de "Localização" (antes eram o mesmo pino)

### 18.2 Componentes padronizados (v2.2.2)

- [ ] Chips em Salas VIP, Cartões, programas/amenidades da sala, Outros Transportes/Meios Próprios e categorias de Viagem têm aparência visual consistente entre si
- [ ] Diálogos de exclusão em Salas VIP, Programas, Histórico e Viagens seguem o mesmo padrão visual (lista do que será removido + aviso de irreversibilidade) já usado em Cartões

### 18.3 Backup na nuvem — agendamento e retenção (v2.2.2 / v2.2.3)

- [ ] Configurações → Nuvem → "Restaurar da Nuvem" usa o mesmo diálogo de confirmação (dados substituídos, ação irreversível, categorias listadas) já usado na importação local
- [ ] Fazer mais de 7 backups manuais na nuvem ao longo do tempo → apenas os 7 mais recentes permanecem listados em "Restaurar da Nuvem"
- [ ] Com alterações pendentes e o horário do dispositivo passando das 13:09 com o app aberto, um backup automático é disparado sem ação do usuário
- [ ] Sem alterações pendentes, nenhum backup automático ocorre às 13:09
- [ ] Fechar o app antes das 13:09 com alterações pendentes e reabri-lo depois desse horário → backup automático roda na abertura
- [ ] Um backup automático já realizado no dia não roda de novo, mesmo reabrindo o app várias vezes após as 13:09
- [ ] Backup manual ("Fazer Backup Agora") continua funcionando a qualquer momento, independente do agendamento diário

### 18.4 Home — card "Próximo Voo" (v2.2.2)

- [ ] Excluir em "Voos Ativos" o único voo ativo vinculado a uma viagem → o card "Próximo Voo" da Home some/atualiza imediatamente (não continua mostrando o voo excluído)
- [ ] Tag "Check-in" aparece ao lado da tag de dias restantes no card "Próximo Voo" sempre que o check-in do voo estiver aberto, seguindo a mesma janela por companhia usada em "Voos Ativos"
- [ ] Tocar na tag "Check-in" abre a página de check-in da companhia, quando configurada
- [ ] Tocar no localizador do voo (quando preenchido) nos cards de "Voos Ativos" copia o código para a área de transferência com um aviso discreto — mesmo comportamento já existente no card em destaque da Home

### 18.5 Versionamento v2.2.3 a v2.3.1

- [ ] Tela "Sobre" exibe a versão correta correspondente ao build sendo testado (2.2.3 / 2.2.5 / 2.3.0 / 2.3.1)
- [ ] Hospedagem: alterar a data de check-in **não** altera mais a data de check-out automaticamente (seletores de data independentes desde v2.2.5)
- [ ] Aluguel de Veículo: alterar a data de retirada **não** altera mais a data de devolução automaticamente (seletores de data independentes desde v2.2.5)
- [ ] Ambos os campos continuam restritos ao período da viagem, e a data final ainda não pode ser anterior à inicial
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros em cada versão

---

## 19. Melhorias e correções v2.3.2 a v2.3.4

### 19.1 Busca em "Viagens" (v2.3.2)

- [ ] Buscar um termo que só corresponde a uma viagem em "Viagens anteriores" → a seção se expande automaticamente mostrando o resultado
- [ ] Limpar a busca → a seção "Viagens anteriores" volta ao estado (expandida/recolhida) em que estava antes da busca
- [ ] Buscar um termo que corresponde a uma viagem futura/em andamento não altera o estado de "Viagens anteriores"

### 19.2 Notificação "Prepare as malas" (v2.3.2)

- [ ] Cadastrar uma viagem com início 8+ dias no futuro → notificação agendada para 7 dias antes, às 13:09
- [ ] Cadastrar uma viagem com início a menos de 7 dias → notificação **não** é agendada
- [ ] Editar a data inicial de uma viagem já cadastrada → notificação é reagendada para a nova data
- [ ] Excluir a viagem → notificação cancelada
- [ ] Tocar na notificação abre a Timeline da viagem correspondente

### 19.3 Reorganização da tela de Backup (v2.3.4)

- [ ] Configurações exibe um único bloco "Backup" — sem os títulos separados "Dados" e "Nuvem"
- [ ] Ordem dos itens: Backup Local, Importar Backup Local, Conectado como/Entrar com Google, Backup na Nuvem, Restaurar Backup da Nuvem, Sair da Conta Google
- [ ] "Backup Local" exporta o JSON normalmente (mesmo fluxo de seleção de seções de antes)
- [ ] "Importar Backup Local" importa o JSON normalmente
- [ ] "Backup na Nuvem" continua exibindo "Último backup: data/horário"
- [ ] "Restaurar Backup da Nuvem" abre a lista de backups disponíveis e restaura normalmente
- [ ] Login e logout da conta Google continuam funcionando sem alteração
- [ ] Nenhuma regressão visual (ícones, espaçamentos, alturas de linha, animações) em relação à versão anterior

### 19.4 Campo "Assento" no cadastro de voo (v2.3.4)

- [ ] Campo "Assento" aparece ao lado do campo "Número do Voo" no formulário de novo voo
- [ ] Teclado abre em modo maiúsculas ao focar o campo
- [ ] Aceita letras e números, até 6 caracteres (ex.: 6C, 12A, 21F, 14ABC, EXIT)
- [ ] Caracteres além do 6º não são aceitos
- [ ] Campo é opcional — salvar um voo sem preencher o Assento funciona normalmente
- [ ] Editar um voo com Assento já salvo carrega o valor automaticamente
- [ ] Excluir um voo funciona normalmente, sem relação com o campo Assento
- [ ] Assento cadastrado aparece corretamente em um Backup Local exportado
- [ ] Importar um Backup Local com voos contendo Assento restaura o valor corretamente
- [ ] Assento cadastrado é enviado corretamente em um Backup na Nuvem
- [ ] Restaurar um Backup da Nuvem com voos contendo Assento restaura o valor corretamente
- [ ] Trocar de dispositivo (backup local ou nuvem) preserva o Assento de todos os voos
- [ ] Reinstalar o app e restaurar um backup preserva o Assento de todos os voos

### 19.5 Versionamento v2.3.2 a v2.3.4

- [ ] Tela "Sobre" exibe a versão correta correspondente ao build sendo testado (2.3.2 / 2.3.4)
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros em cada versão

---

## 20. Melhorias v2.3.5 — Flip 3D nos cards de voo

### 20.1 Card "Próximo Voo" (Tela Inicial) — frente inalterada

- [ ] Card "Próximo Voo" da Tela Inicial continua com a frente exatamente como antes (nenhuma mudança visual)
- [ ] Tocar no card executa o flip (frente → verso); tocar novamente retorna à frente
- [ ] Verso segue a mesma estrutura de linhas fixas dos cards de "Voos Ativos" (ver seção 21) — partida/chegada lado a lado, período em `DD/MM/AAAA → DD/MM/AAAA`

### 20.2 Cards de "Voos Ativos" — layout próprio (sem reutilizar o componente da Home)

- [ ] O primeiro card ("mais próximo") usa o mesmo layout dos demais cards da lista — sem gradiente, com botões de editar/excluir e cópia de localizador funcionando normalmente
- [ ] Nenhum card de "Voos Ativos" usa o visual gradiente do card "Próximo Voo" da Home
- [ ] Editar, excluir e copiar localizador continuam funcionando normalmente em todos os cards, incluindo o primeiro

### 20.3 Flip 3D — animação e comportamento

- [ ] A animação de flip é perceptivelmente mais suave e um pouco mais longa que antes — não parece uma troca instantânea de conteúdo
- [ ] Tocar em qualquer card de "Voos Ativos" executa o flip; tocar novamente retorna à frente
- [ ] Tocar nos ícones de editar/excluir/copiar localizador não aciona o flip (o card não vira ao usar esses botões)

### 20.4 Altura da frente e do verso (Voos Ativos)

- [ ] Nos cards de "Voos Ativos", a frente e o verso têm a mesma altura — nenhum "salto" visual perceptível durante a animação
- [ ] No verso, os horários de partida e chegada aparecem lado a lado, na mesma linha (ex.: "🛫 08:15    🛬 09:55"), com espaçamento adequado entre eles
- [ ] Nenhuma informação foi removida do verso em relação ao especificado (viagem, destino, horários, período, assento)

### 20.5 Conteúdo do verso

- [ ] Verso exibe o nome da viagem vinculada ao voo (ou o destino, se a viagem não tiver nome)
- [ ] Verso exibe cidade, estado/país do destino principal da viagem
- [ ] Verso exibe horário de partida
- [ ] Verso exibe horário de chegada quando preenchido
- [ ] Verso exibe o período da viagem
- [ ] Verso exibe o assento como ícone + valor (ex.: "💺 6C"), sem a palavra "Assento", quando o voo tiver assento cadastrado
- [ ] Ver seção 21.2 para o comportamento (v2.3.6) quando algum desses dados não existe — a linha permanece, sem valor, em vez de ser omitida

### 20.6 Reset de estado

- [ ] Virar um card, trocar de aba e voltar para a mesma tela → card volta para a frente
- [ ] Virar um card, navegar para outra tela e voltar → card volta para a frente
- [ ] Virar um card, fechar o app completamente e reabrir → card volta para a frente
- [ ] Girar o dispositivo (ou qualquer evento que recrie a tela) com um card virado → card volta para a frente

### 20.7 Regressão e versionamento

- [ ] Nenhuma regressão visual nas demais telas
- [ ] Nenhuma regressão funcional em backup, banco de dados, notificações ou sincronização
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 21. Melhorias v2.3.6 — vínculo voo↔viagem + dimensões fixas do verso

### 21.1 Preservação do vínculo ao editar itens de uma viagem

- [ ] Vincular um voo a uma viagem, editar o voo (qualquer campo) e salvar → o voo continua aparecendo na Timeline da mesma viagem
- [ ] O indicador de contagem de voos no cabeçalho da viagem não muda ao editar um voo já vinculado
- [ ] Editar uma hospedagem vinculada a uma viagem preserva o vínculo (comportamento já correto antes da v2.3.6 — validar que continua)
- [ ] Editar um aluguel de veículo vinculado a uma viagem preserva o vínculo
- [ ] Editar um outro transporte (ou Meios Próprios) vinculado a uma viagem preserva o vínculo
- [ ] Após editar qualquer item, a ordem cronológica da Timeline permanece correta
- [ ] Após editar um voo vinculado, os alertas de check-in/embarque continuam agendados normalmente (cancelados e reagendados, não perdidos)
- [ ] Excluir a viagem após editar um voo vinculado ainda oferece a opção "Manter os voos e excluir a viagem" normalmente (confirma que o vínculo existia até a exclusão)

### 21.2 Verso dos cards com estrutura de linhas fixa

- [ ] Abrir o verso de um voo **sem** viagem vinculada: linhas de nome/destino/período aparecem vazias (só o ícone), sem serem removidas — altura igual à de um voo com viagem vinculada
- [ ] Abrir o verso de um voo **sem** horário de chegada: a linha de chegada aparece vazia (só o ícone), sem ser removida
- [ ] Abrir o verso de um voo **sem** assento: a linha de assento aparece vazia (só o ícone, sem "6C" nem a palavra "Assento"), sem ser removida
- [ ] Comparar o verso de um voo com todos os dados preenchidos e um voo sem nenhum dado opcional — ambos têm exatamente a mesma altura
- [ ] Período exibido no formato `DD/MM/AAAA → DD/MM/AAAA` (ex.: "03/08/2026 → 07/08/2026"), tanto no card "Próximo Voo" da Home quanto em "Voos Ativos"
- [ ] Horários de partida/chegada lado a lado, tanto no card "Próximo Voo" da Home quanto em "Voos Ativos"

### 21.3 Regressão e versionamento

- [ ] Nenhuma regressão visual ou funcional nas demais telas
- [ ] Tela "Sobre" exibe 2.3.6
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 22. Melhorias v2.3.7 — badge Check-in + confiabilidade das notificações

### 22.1 Alinhamento do badge "Check-in"

- [ ] Card "Próximo Voo" da Home com check-in aberto: badge "Check-in" aparece no canto inferior esquerdo, com o mesmo espaçamento em relação à borda que o badge "N dias" tem em relação à borda direita
- [ ] Badge "Check-in" e badge "N dias" têm a mesma altura, mesmo alinhamento vertical e mesmo estilo visual (forma, cor, ícone, tipografia)
- [ ] Card sem check-in aberto: só o badge "N dias" aparece, na mesma posição de sempre — nenhuma mudança de layout, altura ou largura do card
- [ ] Nenhuma outra parte do card "Próximo Voo" foi alterada

### 22.2 Confiabilidade das notificações — reconciliação a cada abertura do app

- [ ] Cadastrar um voo futuro, abrir o app novamente (sem editar nada) → alertas continuam agendados normalmente (não duplicados, não removidos)
- [ ] Com o app aberto, aguardar o horário de um alerta → notificação chega normalmente
- [ ] Colocar o app em segundo plano (sem fechar) e aguardar o horário de um alerta → notificação chega normalmente
- [ ] Fechar completamente o app (deslizar para fora dos recentes) e aguardar o horário de um alerta → notificação chega normalmente
- [ ] Reiniciar o dispositivo com voos futuros cadastrados → alertas continuam agendados (BootReceiver, comportamento já existente)
- [ ] Simular uma "atualização" do app (reinstalar/atualizar) com voos futuros cadastrados → alertas continuam agendados (MY_PACKAGE_REPLACED, comportamento já existente)
- [ ] Nenhum voo futuro fica sem seus 4 alertas (check-in, aeroporto, embarque aberto, embarque fechando) corretamente agendados após abrir o app normalmente
- [ ] Nenhuma notificação duplicada é observada após múltiplas aberturas consecutivas do app
- [ ] Regras de horário dos alertas (janelas de check-in por companhia, 3h/4h antes, 50/80min de embarque) permanecem exatamente as mesmas

### 22.3 Regressão e versionamento

- [ ] Nenhuma regressão visual ou funcional nas demais telas
- [ ] Tela "Sobre" exibe 2.3.7
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 23. Melhorias v2.3.8 — infraestrutura de notificações resiliente a reboot/force-stop/dias parado

### 23.1 Fluxo completo de validação (roteiro pedido)

- [ ] Cadastrar um voo futuro → confirmar (via logs DEBUG ou comportamento observado) que os 4 alertas foram criados
- [ ] Fechar completamente o app (deslizar para fora dos recentes) → aguardar o horário de um alerta → notificação chega normalmente
- [ ] Reiniciar o dispositivo com voos futuros cadastrados → aguardar o horário de um alerta → notificação chega normalmente
- [ ] Atualizar o app (reinstalar builds mantendo os dados, ou `MY_PACKAGE_REPLACED` simulado) → todos os alertas continuam agendados
- [ ] Simular "abrir o app vários dias depois": deixar um alarme perdido (ex. revogar `SCHEDULE_EXACT_ALARM` manualmente) e aguardar a execução periódica do `AlarmReconciliationWorker` (ou forçar via `adb shell cmd jobscheduler run`) → alarme é recriado automaticamente, sem o usuário abrir o app
- [ ] Editar um voo já com alertas agendados → alertas antigos são cancelados e os novos são criados com os horários corretos (nenhuma duplicação)
- [ ] Excluir um voo com alertas agendados → todos os 4 alertas são cancelados, nenhuma notificação órfã dispara depois
- [ ] Confirmar ausência de regressões: demais funcionalidades do app (backup, viagens, salas VIP, cartões) continuam funcionando normalmente

### 23.2 Isenção de otimização de bateria

- [ ] Primeira abertura do app (ou app ainda não isento): diálogo do sistema solicitando isenção de otimização de bateria aparece, com o mesmo padrão de timing do pedido de permissão de notificações
- [ ] Aceitar o diálogo → app passa a ignorar otimizações de bateria (verificável em Configurações → Bateria → Uso irrestrito)
- [ ] Recusar o diálogo → app continua funcionando normalmente, sem travar ou repetir o pedido a cada abertura
- [ ] App já isento: diálogo não aparece novamente

### 23.3 Reconciliação periódica (WorkManager)

- [ ] Job periódico `alarm_reconciliation_periodic` aparece registrado no WorkManager (verificável via `adb shell dumpsys jobscheduler` ou App Standby Bucket tooling)
- [ ] Job sobrevive a um reboot do dispositivo sem nenhuma ação do usuário (reagendado automaticamente pelo próprio WorkManager)
- [ ] Execução do job não trava nem impacta perceptivelmente o tempo de abertura do app (roda em segundo plano, fora do caminho crítico de `onCreate()`)

### 23.4 Logs debug-only

- [ ] Build DEBUG: logs de criação/cancelamento/reagendamento/disparo de alarmes aparecem no Logcat (tags `FlightNotificationManager`, `AlarmReconciler`, `BootReceiver`, `FlightAlarmReceiver`, `AlarmReconciliationWorker`)
- [ ] Build RELEASE: nenhum desses logs aparece no Logcat

### 23.5 Regressão e versionamento

- [ ] Nenhuma regra de horário de notificação foi alterada (janelas de check-in por companhia, 3h/4h antes, 50/80min de embarque, "Prepare as malas" 7 dias antes às 13:09)
- [ ] Nenhum texto de notificação foi alterado
- [ ] Nenhuma regressão visual ou funcional nas demais telas
- [ ] Tela "Sobre" exibe 2.3.8
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 24. Revisão final v2.3.9 — 3 correções da auditoria de confirmação

### 24.1 BootReceiver via WorkManager

- [ ] Reiniciar o dispositivo com voos futuros cadastrados → alarmes recriados corretamente (agora via job enfileirado, não mais inline no `goAsync()`)
- [ ] Usuário com muitos voos/viagens (10+) cadastrados → reiniciar o dispositivo → todos os alarmes são recriados, sem timeout/reagendamento parcial
- [ ] Nenhuma regressão no fluxo de `MY_PACKAGE_REPLACED` (simular atualização do app)

### 24.2 Alarmes órfãos ao excluir viagem + voos

- [ ] Criar uma viagem com 1+ voo futuro vinculado, com alertas agendados
- [ ] Excluir a viagem usando a opção "excluir viagem e voos vinculados" → confirmar que os alertas desses voos (check-in, aeroporto, embarque aberto, embarque fechando) **não disparam** depois
- [ ] Repetir com a opção "excluir viagem mantendo os voos" → voos permanecem ativos com seus alertas intactos (nenhuma regressão)
- [ ] Excluir um voo avulso (fora do contexto de uma viagem) → alertas continuam sendo cancelados corretamente (comportamento já existente, sem regressão)

### 24.3 Reconciliação após restaurar/importar backup

- [ ] Exportar um backup local com voos/viagens futuros → limpar dados do app (ou usar outro dispositivo) → importar o backup → confirmar que os alertas dos itens restaurados são recriados automaticamente, sem precisar reabrir o app
- [ ] Repetir o mesmo teste via "Restaurar da Nuvem" (Google Drive)
- [ ] Nenhuma notificação duplicada é observada após a restauração (idempotência do `AlarmReconciler` preservada)

### 24.4 Regressão e versionamento

- [ ] Nenhuma regra de horário, texto de notificação, schema de banco ou arquitetura foi alterada
- [ ] Nenhuma regressão visual ou funcional nas demais telas
- [ ] Tela "Sobre" exibe 2.3.9
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 25. Correção v2.3.10 — pedido de isenção de bateria só uma vez

- [ ] Primeira abertura do app (ou app ainda não isento e nunca perguntado antes): diálogo do sistema aparece normalmente
- [ ] Tocar "Cancelar"/"OK" → fechar e reabrir o app → diálogo **não aparece novamente**, independentemente da resposta anterior
- [ ] Limpar dados do app (reset completo) → diálogo volta a aparecer uma única vez (comportamento esperado, preferência foi apagada junto com o resto)
- [ ] Conceder a isenção manualmente pelas Configurações do Android (fora do app) → abrir o app → diálogo não aparece (já estava isento antes de a preferência ser sequer gravada)
- [ ] Nenhuma regressão no pedido de permissão de notificações (`POST_NOTIFICATIONS`), que continua com o comportamento padrão do próprio Android
- [ ] Tela "Sobre" exibe 2.3.10
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 26. Evolução v2.3.11 — backup automático em nuvem via WorkManager

### 26.1 Marcação de pendência (sem upload imediato)

- [ ] Logado na nuvem, alterar dados do app (ex.: editar um voo) → confirmar via tela de Configurações que o status muda para "pendente"
- [ ] Confirmar que **nenhum** upload ocorre imediatamente após a alteração (sem indicação de sincronização em andamento, sem novo arquivo aparecendo no Drive)
- [ ] Alterar novamente diversos dados no mesmo dia → status continua "pendente", nenhum upload extra

### 26.2 Execução do Worker

- [ ] Aguardar a execução do job periódico (ou forçar via `adb shell cmd jobscheduler run` com o app parado, respeitando o horário ≥13:09) → confirmar que exatamente um backup é realizado e o status volta a "sincronizado"
- [ ] Repetir alterações no mesmo dia após esse backup → confirmar que **não** ocorre um segundo backup automático naquele dia, mesmo com nova alteração pendente
- [ ] Job `cloud_backup_periodic` aparece registrado no WorkManager (verificável via `adb shell dumpsys jobscheduler`)

### 26.3 Independência do processo do app

- [ ] Fazer alterações, forçar o encerramento completo do app (deslizar para fora dos recentes), aguardar a janela de execução do Worker (ou forçar via adb) → confirmar que o backup automático ainda ocorre sem o app ser reaberto
- [ ] Simular app fechado por vários dias com alterações pendentes → confirmar que o backup ocorre no primeiro dia em que o Worker roda após as 13:09, sem exigir abertura do app
- [ ] Reiniciar o dispositivo → confirmar que o agendamento do `CloudBackupWorker` permanece funcionando (WorkManager se re-registra sozinho)
- [ ] Atualizar o app (reinstalar mantendo dados) → confirmar que o agendamento permanece funcionando

### 26.4 Regressão

- [ ] Backup manual ("Fazer Backup Agora") continua funcionando normalmente e de forma totalmente independente do agendamento automático
- [ ] Backup manual não altera `lastAutoBackupDate` nem interfere na próxima execução automática do dia
- [ ] Estrutura do backup (JSON/ZIP), autenticação e integração com Google Drive inalteradas
- [ ] Restauração de backup (manual e da nuvem) continua funcionando sem regressão
- [ ] Nenhuma outra funcionalidade do app foi alterada
- [ ] Tela "Sobre" exibe 2.3.11 *(nota: este item é histórico da própria auditoria da v2.3.11 — a versão atual do app é validada na seção 27.5 abaixo)*
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 27. Evolução v2.4.1 a v2.4.7 — voo ativo unificado, saída do app, scroll de Viagens e novo Easter Egg

### 27.1 Regra de voo ativo unificada (v2.4.4)

- [ ] Um voo cadastrado para hoje some de "Próximo Voo" (Home), "Voos Ativos" e "Vincular voo existente" **imediatamente** após o horário de decolagem, sem precisar fechar/reabrir o app (aguardar até ~30s após o horário)
- [ ] Um voo cadastrado para uma data futura permanece normalmente em todas as três listas até a data/hora de partida
- [ ] Comportamento idêntico nas três superfícies (Home, Voos Ativos, Vincular voo existente) — nenhuma delas mostra um voo que as outras já esconderam

### 27.2 Notificações e card "Próximo Voo" (v2.4.1)

- [ ] Botão de Check-in nos cards de voo (Home e "Voos Ativos") desaparece a partir de 1h antes do horário de partida
- [ ] O card "Próximo Voo" da Home avança automaticamente para o próximo voo assim que o voo atual decola, sem fechar/reabrir o app
- [ ] Tocar numa notificação de voo vinculado a uma viagem abre a Timeline dessa viagem
- [ ] Tocar numa notificação de voo **sem** viagem vinculada abre a Home
- [ ] Notificações já obsoletas (janela de validade expirada) não são exibidas

### 27.3 Animação de saída do app e Easter Egg novo

- [ ] Ver seção 9.9 (saída do app com toque duplo) e seção 9.8 (Easter Egg "Sobre" atual)

### 27.4 Rolagem da lista de Viagens — causa raiz corrigida

- [ ] Ver seção 12.8 (validação completa da correção definitiva da v2.4.6)

### 27.5 Regressão e versionamento

- [ ] Regra de voo ativo unificada não afeta a exibição de voos passados na timeline de uma viagem (continuam aparecendo normalmente, só saem das listas "ativas")
- [ ] Nenhuma outra funcionalidade do app foi alterada nesta evolução
- [ ] Tela "Sobre" exibe 2.4.7
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 28. Evolução v2.4.11 — reversão do gate nas notificações de embarque + novos valores de exemplo

> As versões 2.4.8 e 2.4.9 não têm seção própria neste checklist — não foram documentadas por instrução explícita das respectivas entregas. O recurso de gate (`originGate`) nas notificações "Embarque aberto"/"Embarque fechando" foi implementado, preparado como v2.4.10 (nunca publicada) e **revertido integralmente** na v2.4.11 após testes reais confirmarem que a AeroDataBox não retorna o portão de forma confiável na janela útil da notificação. Esta seção substitui a antiga seção 28 (testes do gate, agora inaplicável).

### 28.1 Notificação "Embarque aberto" — comportamento pré-gate restaurado

- [ ] A notificação é exibida no horário certo (50 min voo nacional / 80 min internacional antes da partida), sem esperar nenhuma resposta de rede
- [ ] Texto exibido: `"{cia} {voo} ({origem}→{destino}) — embarque aberto. Dirija-se ao portão."` — sem número de portão, sem espaço/pontuação estranha no lugar de um placeholder
- [ ] Nenhuma chamada de rede é feita ao disparar esta notificação (monitorar tráfego/logs confirma ausência de request ao Cloud Run neste momento)

### 28.2 Notificação "Embarque fechando" — comportamento pré-gate restaurado

- [ ] A notificação é exibida no horário certo (30 min voo nacional / 50 min internacional antes da partida), sem esperar nenhuma resposta de rede
- [ ] Texto exibido: `"Última chamada! Embarque do voo {cia} {voo} para {destino} encerrando. Apresse-se!"` — sem número de portão
- [ ] Nenhuma chamada de rede é feita ao disparar esta notificação; nenhuma leitura de DataStore relacionada a gate

### 28.3 Regressão — notificações 1 e 2 inalteradas

- [ ] Check-in aberto continua idêntico (texto, horário de disparo)
- [ ] Hora do aeroporto continua idêntica
- [ ] Horários de disparo dos 4 alertas (check-in, aeroporto, embarque aberto, embarque fechando) permanecem exatamente os mesmos de antes
- [ ] `AlarmManager`, request codes, canal `flight_alerts`, deep links e navegação ao tocar continuam funcionando normalmente para as 4 notificações
- [ ] Notificação "Prepare as malas" (viagens) continua funcionando normalmente

### 28.4 Confirmações de reversão

- [ ] `FlightAlarmReceiver` não é mais `@AndroidEntryPoint`, não injeta `FlightApiPreferences`, não usa `goAsync()`/coroutine/timeout — caminho 100% síncrono para as 4 notificações
- [ ] `FlightApiPreferences` não tem mais `setCachedGate`/`getCachedGate`/`clearCachedGate`; nenhuma chave `"gate_cache_*"` é gravada no DataStore
- [ ] `FlightLookupResult`/`CloudRunFlightProvider` não têm mais o campo `originGate`
- [ ] Nenhum campo de gate aparece na tela de cadastro de voo, edição de voo, ou em qualquer outra tela do app
- [ ] Nenhuma migration Room foi criada; `FlightEntity` não tem campo de gate
- [ ] Um Backup Local exportado não contém nenhum campo relacionado a gate
- [ ] O backend Cloud Run (`lounge-flight-control-api`) não foi alterado — segue fora do escopo desta reversão

### 28.5 Ajuste 2 — valores de exemplo no formulário de voo (preservado)

- [ ] Campo "Assento" (placeholder, sem valor digitado) exibe `6C`
- [ ] Campo "Localizador" (placeholder, sem valor digitado) exibe `ex: TRIPTC`
- [ ] Validação, tamanho máximo, comportamento e persistência dos dois campos permanecem inalterados

### 28.6 Regressão geral

- [ ] Cloud Run Flight API (busca manual "Buscar voo" no formulário) continua funcionando normalmente
- [ ] Google Sign-In continua funcionando
- [ ] Backup manual e restauração (local e nuvem) continuam funcionando
- [ ] Nenhuma API key/secret nova foi introduzida no app
- [ ] Tela "Sobre" exibe 2.4.11
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 29. Evolução v2.4.14 — origem de Salas VIP, aviso de voo fora do período, remoção do card "Complete sua viagem"

### 29.1 Salas VIP — origem STANDARD/USER + filtro "Minhas Salas"

- [ ] Todas as salas do catálogo padrão (seed) NÃO aparecem no filtro "Minhas Salas"
- [ ] Uma sala nova cadastrada em Salas VIP → "+" aparece automaticamente em "Minhas Salas", sem nenhuma escolha manual de origem
- [ ] Editar/personalizar uma sala padrão existente (favoritar, ajustar regras de acesso) NÃO faz ela aparecer em "Minhas Salas"
- [ ] O filtro "Minhas Salas" é combinável com os filtros de programa, Nacional/Internacional e busca por texto (E lógico, não substitui os demais)
- [ ] Após restaurar um backup (local ou nuvem) que contém uma sala criada pelo usuário, essa sala continua identificada como "Minhas Salas"
- [ ] Uma instalação já existente antes desta versão (upgrade, sem reinstalar) tem suas salas customizadas corretamente reclassificadas como "Minhas Salas" no primeiro app aberto após a atualização, sem intervenção do usuário
- [ ] Criar, editar e excluir salas continua funcionando normalmente, tanto para salas padrão quanto para "Minhas Salas"

### 29.2 Vincular voo existente — aviso de voo fora do período da viagem

- [ ] Em Viagem → Adicionar voo → Vincular voo existente, um voo não vinculado a nenhuma viagem cuja data esteja fora do período da viagem atual aparece na lista, visualmente opaco/esmaecido
- [ ] Tocar nesse voo fora do período NÃO o vincula à viagem, e exibe a mensagem "Voo fora do seu período de viagem"
- [ ] Um voo não vinculado dentro do período da viagem aparece normal (sem opacidade) e o vínculo funciona normalmente ao tocar
- [ ] Um voo já vinculado a qualquer viagem continua não aparecendo na lista (comportamento inalterado)
- [ ] O cadastro/edição manual de voos, o vínculo/desvínculo já existentes e as demais regras de eventos da viagem (Timeline, notificações) continuam funcionando sem alteração

### 29.3 Remoção do card "Complete sua viagem"

- [ ] Uma viagem sem nenhum transporte complementar cadastrado NÃO exibe mais o card "Complete sua viagem" na Home, nem qualquer outro aviso/estado vazio no lugar
- [ ] O onboarding progressivo (sugestões de cadastrar cartão → voo → viagem) continua aparecendo exatamente como antes, na mesma ordem e com os mesmos textos
- [ ] O card de sugestão de hospedagem (estado diferente, não removido nesta versão) continua aparecendo normalmente quando aplicável
- [ ] Cadastrar, editar, excluir e visualizar Outro Transporte continua funcionando normalmente — apenas o card de incentivo automático foi removido

### 29.4 Regressão geral

- [ ] Tela "Sobre" exibe 2.4.14
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

## 30. Evolução v2.5.0 — base de cidades local (IBGE + GeoNames) e `CitySelector`

### 30.1 Base de cidades e seed

- [ ] No primeiro app aberto após a atualização, a tabela `cities` é populada a partir de `cities.json` (26.829 registros), sem travar a UI
- [ ] A base não é recarregada em aberturas seguintes do app (gated por `citiesSeedVersion`)

### 30.2 Cadastro de Viagem — destino principal e destinos extras

- [ ] O campo "Cidade/Estado de destino" + "País" foi substituído por um único campo "Cidade/Estado/País"
- [ ] Digitar "bras" apresenta sugestões incluindo "Brasília — Distrito Federal, Brasil"
- [ ] Cidades homônimas (ex.: Springfield) aparecem diferenciadas por estado/país
- [ ] Não é possível digitar e salvar uma cidade que não existe na base — só é possível selecionar uma sugestão ou deixar o campo vazio
- [ ] O campo de cidade é opcional: uma viagem sem cidade selecionada salva normalmente, sem erro de validação
- [ ] Ao selecionar uma cidade, o campo mostra a cidade de forma compacta com uma legenda "Estado, País" abaixo
- [ ] O botão de limpar (ícone "X") aparece apenas quando há uma cidade preenchida, e ao tocar remove city/state/country/countryCode
- [ ] O mesmo comportamento se aplica a cada "destino extra" adicionado

### 30.3 Cadastro de Hospedagem

- [ ] O campo "Cidade/Estado" + "País" da hospedagem foi substituído pelo mesmo `CitySelector`, com o mesmo comportamento de busca/seleção/limpeza

### 30.4 Compatibilidade com dados antigos

- [ ] Viagens/destinos/hospedagens cadastrados antes desta versão continuam abrindo e editando normalmente, sem exigir recadastro
- [ ] Após a migração automática (uma vez, no primeiro app aberto), uma localização antiga com correspondência exata e sem ambiguidade (ex.: "Brasília" + "Brasil") passa a ter os dados estruturados (state/countryCode) preenchidos, sem alterar o texto original exibido
- [ ] Uma localização antiga ambígua (ex.: "São José" sem país) permanece exatamente como estava, sem escolha automática incorreta
- [ ] Uma localização antiga sem nenhuma correspondência na base permanece exatamente como estava

### 30.5 Backup/restore

- [ ] Um backup novo inclui os campos estruturados (state/countryCode) de viagens/destinos/hospedagens
- [ ] Restaurar esse backup preserva a localização estruturada
- [ ] Um backup antigo (sem esses campos) continua restaurando normalmente, sem erro

### 30.6 Atribuição e regressão geral

- [ ] Configurações → Sobre exibe "Dados de cidades: IBGE e GeoNames.org (CC BY 4.0)"
- [ ] Tela "Sobre" exibe 2.5.0
- [ ] Novo onboarding (cartão → voo → viagem) não foi alterado
- [ ] `assembleDebug`, `assembleRelease` e `bundleRelease` completam sem erros

---

> **Nota de lacuna documental (2026-08-31):** não há detalhamento de checklist disponível para as versões entre a v2.5.0 e a v2.10.8 nesta atualização — ver a mesma ressalva em `HANDOFF.md`/`CHANGELOG.md`. As seções abaixo (31–34), adicionadas em 2026-08-31, cobrem o que pôde ser confirmado a partir do código atual para os módulos entregues desde então.

## 31. Filtros combináveis de Salas VIP e "Próxima viagem" (v2.10.9–v2.10.10)

- [ ] Chip "Próxima viagem" aparece na segunda linha de filtros de Salas VIP, entre "Todos" e "Nacional"
- [ ] Com uma próxima viagem cadastrada com voos, o filtro "Próxima viagem" mostra as mesmas salas da seção "Salas para sua próxima viagem" da Home, respeitando Nacional/Internacional por aeroporto
- [ ] Selecionar 2+ programas de acesso (linha 1) mostra salas aceitas por qualquer um deles (OR)
- [ ] Selecionar "Próxima viagem" + "Nacional" mostra só salas nacionais da próxima viagem (AND)
- [ ] Selecionar "Bradesco Lounge" + "Dragon Pass" + "Próxima viagem" + "Nacional" combina corretamente (programas em OR, resto em AND)
- [ ] Fechar e reabrir o app preserva a combinação de filtros selecionada
- [ ] Voo Nacional e voo Internacional da mesma viagem passando pelo mesmo aeroporto: salas das duas categorias aparecem na seção "Salas para sua próxima viagem" da Home
- [ ] "Ver mais" na seção da Home abre Salas VIP com "Próxima viagem" já selecionado e a lista filtrada correta

---

## 32. Módulo Viajantes (v3.1.0)

- [ ] Criar uma viagem nova já inclui automaticamente o proprietário (nome de Configurações) como viajante, sem ação do usuário
- [ ] Seção "Viajantes" na tela de criar/editar viagem permite adicionar outros viajantes pelo nome
- [ ] Proprietário nunca aparece com opção de remover; os demais viajantes podem ser removidos livremente
- [ ] Tentar remover o proprietário não é possível em nenhum ponto da UI
- [ ] Alterar o nome em Configurações atualiza o nome do proprietário em todas as viagens já cadastradas, sem alterar os demais viajantes
- [ ] Uma viagem cadastrada antes desta versão (ou restaurada de um backup antigo) recebe o proprietário automaticamente na próxima abertura do app, sem duplicar em aberturas seguintes
- [ ] Tela de detalhe da viagem mostra a contagem e a lista de viajantes
- [ ] Restaurar um backup (local ou nuvem) contendo viajantes preserva todos os registros; um backup antigo sem essa seção continua restaurando normalmente, com o proprietário garantido em cada viagem

---

## 33. Módulo Despesas e Acertos (v3.1.0)

### 33.1 Cadastro de despesa

- [ ] Botão "Despesas" no rodapé da Timeline da viagem abre a lista de despesas
- [ ] "+ Adicionar despesa" abre o formulário com foco automático no campo Descrição
- [ ] Sugestões de descrição aparecem ao digitar, com no máximo 5 itens em ordem alfabética, vindas de despesas de qualquer viagem
- [ ] Campo de valor aceita vírgula como separador decimal e rejeita ponto
- [ ] Símbolo da moeda é clicável e alterna entre R$/$/₱/€ sem converter o valor já digitado
- [ ] Data vem preenchida com hoje, editável pelo seletor padrão do Android
- [ ] "Pago por" mostra o proprietário selecionado por padrão; trocar seleciona só um viajante por vez
- [ ] "Dividir entre" inicia com "Todos" selecionado (todos os viajantes marcados) e Divisão Igual
- [ ] Desmarcar um viajante em "Dividir entre" desmarca "Todos" automaticamente; remarcar todos volta a marcar "Todos"
- [ ] Deixar "Dividir entre" vazio e salvar: a despesa fica 100% com quem pagou
- [ ] R$ 100,00 dividido em 3 partes iguais resulta em 33,34/33,33/33,33, com o centavo extra sempre no proprietário
- [ ] Trocar para Divisão Personalizada permite editar o valor de cada participante; soma diferente do total impede salvar e mostra a diferença exata com sinal (ex.: "A diferença é de - R$ 1,00")
- [ ] Alterar o valor total ou os participantes enquanto em Personalizada volta automaticamente para Igual
- [ ] Trocar a moeda em modo Personalizado mantém os valores individuais sem conversão

### 33.2 Lista, detalhe, edição e exclusão

- [ ] Cards de despesa mostram descrição, valor, quem pagou, entre quem foi dividido e data, ordenados da mais recente para a mais antiga
- [ ] Quando o rateio cobre todos os viajantes da viagem, o card mostra "Dividir entre: Todos" em vez de listar os nomes
- [ ] Total no topo soma corretamente por moeda, sem somar moedas diferentes entre si
- [ ] Sem nenhuma despesa cadastrada, exibe "Não há despesas registradas nesta viagem" e total zerado na moeda padrão do idioma do app
- [ ] Tocar num card abre os detalhes com o valor individual de cada participante
- [ ] "Editar despesa" reabre o formulário com todos os dados (incluindo modo de rateio e valores personalizados) exatamente como salvos
- [ ] "Excluir despesa" pede confirmação antes de remover

### 33.3 Fechar, acertos e reabrir

- [ ] "Fechar e calcular despesas" pede confirmação antes de executar
- [ ] Após confirmar, navega automaticamente para a tela Acertos
- [ ] Com despesas em uma moeda só, a tela Acertos não mostra cabeçalho de agrupamento
- [ ] Com despesas em 2+ moedas, os acertos aparecem agrupados por moeda, cada grupo com seus próprios cards
- [ ] Frase do acerto está no formato "[Pessoa] deve [valor] para [Pessoa]" — nunca "paga"
- [ ] "Marcar como pago" alterna para "Pago" e volta ao tocar novamente
- [ ] Viagem com só o proprietário pagando por si mesmo: nenhum acerto é gerado
- [ ] Nenhum acerto no formato "Fulano deve para Fulano" (autoacerto) é gerado em nenhum cenário
- [ ] Com despesas fechadas, "+ Adicionar despesa" fica visível porém desabilitado; editar/excluir uma despesa existente também ficam desabilitados
- [ ] "Reabrir despesas" volta a habilitar adicionar/editar/excluir
- [ ] Editar, excluir ou adicionar uma despesa depois de reaberta volta todos os acertos daquela viagem (não só o afetado) para "Não pago"
- [ ] Fechar novamente recalcula os acertos do zero a partir das despesas atuais

### 33.4 Backup

- [ ] Um backup novo (local ou nuvem) inclui despesas, rateios, acertos e estado aberto/fechado
- [ ] Restaurar esse backup preserva tudo, incluindo o estado "Pago"/"Não pago" de cada acerto
- [ ] Um backup antigo sem despesas continua restaurando normalmente, sem criar nenhuma despesa fictícia

---

## 34. Auditoria de Segurança (2026-08-31) — validação relacionada

> Esta seção não é sobre funcionalidade — é um lembrete de QA para acompanhar o plano de correção de `KNOWN_ISSUES.md` § 5 conforme os itens forem endereçados.

- [ ] SEC-002: confirmar, após a limpeza de `RAPID_API_KEY`/`AeroDataBoxProvider`, que a chave não aparece mais em `strings`/`grep` sobre o `classes.dex` do APK Release
- [ ] SEC-001: confirmar, após a mudança no backend, que uma chamada direta ao endpoint sem o token/atestado de integridade é rejeitada
- [ ] SEC-006: confirmar que o e-mail da conta Google não aparece mais no Logcat de um build Release
- [ ] Build Release permanece não-debugável (`android:debuggable` não deve aparecer como `true` no `AndroidManifest.xml` mesclado do APK) — checar a cada release, não só após mudanças de segurança

---

## 35. Mensagem do último dia da viagem + animação ao favoritar Sala VIP (v3.1.2)

### 35.1 Mensagem no último dia da viagem (Home → Informações)

- [ ] Viagem futura (ainda não começou): card de "Informações" continua mostrando "Faltam N dias"/"Hoje"/"Amanhã" normalmente, sem nenhuma mudança
- [ ] Primeiro dia da viagem (ongoing, mas não é o último dia): mensagem continua "Você está em viagem para [Cidade, UF], aproveite!"
- [ ] Dia intermediário de uma viagem de 3+ dias: mesma mensagem de sempre, sem alteração
- [ ] Último dia da viagem (hoje == data de término): mensagem passa a ser "Hoje é seu último dia em [Cidade, UF]. É hora de dar tchau!"
- [ ] Cidade e UF exibidas no último dia são exatamente as mesmas já usadas na mensagem normal (mesma lógica de cidade principal, sem mudança)
- [ ] Viagem de um único dia (startDate == endDate): já no primeiro/único dia mostra a mensagem de último dia
- [ ] Nenhum outro card ou texto da Home é afetado (Próximo Voo, Déjà Vu, Salas para sua próxima viagem, onboarding)

### 35.2 Animação ao favoritar Sala VIP (tela de detalhe da sala)

- [ ] Tocar no ícone de estrela para FAVORITAR uma sala: ícone faz um "pop" (aumenta e volta suavemente ao tamanho normal) e 8 partículas saem ao redor, se afastando, encolhendo e sumindo por transparência
- [ ] Cor da estrela e das partículas continua a mesma cor já usada no app (sem laranja, sem cor nova)
- [ ] Tocar novamente para DESFAVORITAR: ícone volta ao estado "não favorita" normalmente, sem nenhuma animação/partícula
- [ ] Alternar favoritar/desfavoritar várias vezes seguidas não trava a UI nem deixa partículas "presas" na tela
- [ ] Estado de favorito persiste normalmente após sair e reabrir a tela/app (comportamento de dados não foi alterado)
- [ ] Ícone de estrela nos cards de lista de Salas VIP (indicador estático) continua igual, sem animação — a mudança é só no botão da tela de detalhe

---

## 36. Botão Salvar em Idioma e Região (v3.1.3)

- [ ] Botão "Salvar" aparece fixo ao final da tela Configurações → Idioma e Região, no mesmo padrão visual dos botões de salvar de outras telas do app
- [ ] Trocar o idioma e tocar em "Salvar": app aplica o novo idioma imediatamente (textos da interface mudam), sem precisar fechar e reabrir o app
- [ ] Trocar o formato de data e tocar em "Salvar": novo formato passa a ser usado imediatamente onde datas aparecem
- [ ] Trocar o formato de hora e tocar em "Salvar": novo formato passa a ser usado imediatamente onde horários aparecem
- [ ] Trocar idioma, formato de data e formato de hora antes de tocar em "Salvar" uma única vez: as três mudanças são aplicadas juntas
- [ ] Após tocar em "Salvar", o app permanece no fluxo normal de navegação (não é necessário encerrar/reabrir o app)
- [ ] Fechar e reabrir o app depois de salvar preserva as três configurações escolhidas

---

## 37. Acesso aos Acertos após fechamento + estado inativo de Editar/Excluir em despesa fechada (v3.1.4)

- [ ] Com despesas abertas (não fechadas), tela Despesas mostra "Fechar e calcular despesas" quando há itens, e não mostra "Ver Acertos"
- [ ] Fechar despesas ("Fechar e calcular despesas" → confirmar): navega para Acertos normalmente, como antes
- [ ] Voltar de Acertos para Despesas com as despesas fechadas: aparece "Reabrir despesas" e, logo abaixo, "Ver Acertos"
- [ ] Tocar em "Ver Acertos": abre a tela de Acertos mostrando os mesmos valores já calculados, sem qualquer recálculo
- [ ] Reabrir despesas ("Reabrir despesas"): "Ver Acertos" desaparece junto com "Reabrir despesas"
- [ ] Na tela de detalhe de uma despesa aberta: "Editar despesa" e "Excluir despesa" aparecem normais (opacidade cheia) e funcionam como antes
- [ ] Na tela de detalhe de uma despesa fechada: "Editar despesa" e "Excluir despesa" continuam visíveis, porém com aparência opaca/esmaecida
- [ ] Tocar em "Editar despesa" com a despesa fechada: não abre a tela de edição; mostra a mensagem "Não é possível editar uma despesa já fechada."
- [ ] Tocar em "Excluir despesa" com a despesa fechada: não abre o diálogo de exclusão; mostra a mensagem "Não é possível excluir uma despesa já fechada."
- [ ] Reabrir as despesas e voltar ao detalhe da despesa: "Editar despesa" e "Excluir despesa" voltam a funcionar normalmente (sem opacidade, ação executa)

---

## 38. Pesquisa de status do voo + easter egg de dias da viagem (v3.1.5)

- [ ] Em "Voos Ativos", cada voo mostra 3 ícones: pesquisa (lupa), editar e excluir
- [ ] Tocar na lupa de um voo abre o navegador/app padrão numa busca do Google com "flight status <companhia> <número> <origem> <destino> <data>" (ex.: para o voo G31794 BSB→POA em 14/09/2026, a busca é "flight status G3 1794 BSB POA 2026-09-14")
- [ ] A pesquisa muda corretamente para voos diferentes (outra companhia, número, rota ou data)
- [ ] Editar e excluir um voo continuam funcionando exatamente como antes; nenhum dado de voo foi alterado
- [ ] Dentro de uma viagem, tocar 1 ou 2 vezes no nome no topo não faz nada de diferente
- [ ] Tocar 3 vezes seguidas rapidamente no nome da viagem exibe uma animação central com o número de dias da viagem, crescendo e depois desaparecendo suavemente
- [ ] O número exibido bate com a contagem inclusiva (ex.: viagem de 20/11/2026 a 22/11/2026 mostra "3")
- [ ] Não existe nenhum ícone, botão ou texto indicando a existência desse easter egg
- [ ] Depois que a animação termina, a tela volta ao normal — editar, excluir e a navegação continuam funcionando sem nenhuma mudança
- [ ] Tocar 3 vezes novamente (nova sequência) dispara o easter egg de novo
- [ ] 3 toques muito espaçados no tempo (ex.: com pausas longas entre eles) não disparam a animação

---

## 39. Detalhamento dos acertos (v3.1.6)

- [ ] Na tela Acertos, o card de cada acerto mostra o resumo de sempre ("Fulano deve R$X para Beltrano") — nada muda em estado fechado
- [ ] Tocar num card com despesas associadas expande e mostra abaixo do resumo uma lista de despesas (descrição, data e valor)
- [ ] A soma dos valores exibidos no detalhamento bate exatamente com o valor total do acerto
- [ ] Só aparecem despesas em que aquele devedor específico participa — nenhuma despesa/parcela de outro participante aparece
- [ ] Um acerto composto por uma única despesa mostra só essa despesa
- [ ] Um acerto composto por várias despesas mostra todas elas
- [ ] Tocar novamente no card recolhe o detalhamento, voltando ao resumo
- [ ] Tocar no botão "Marcar como pago"/"Pago" continua funcionando normalmente e não expande/recolhe o card
- [ ] O valor, os nomes (devedor/credor) e o cálculo dos acertos permanecem idênticos aos de antes desta mudança
- [ ] Editar/excluir uma despesa ou reabrir despesas continua voltando os acertos para "Não pago" exatamente como antes

---

## 40. Data do voo de volta + debounce de toques em Viagens (v3.1.7)

- [ ] Cadastrar um voo de dentro de uma viagem e escolher "Salvar e Adicionar Volta": o voo original salva normalmente (associado à viagem, notificações agendadas)
- [ ] O novo formulário de volta abre imediatamente, sem voltar para "Voos Ativos"
- [ ] Origem do voo de volta = destino do voo salvo; destino = origem do voo salvo
- [ ] Companhia aérea e localizador do voo de volta vêm iguais aos do voo salvo
- [ ] Tipo do voo de volta já vem marcado como "Volta"
- [ ] Data do voo de volta já vem preenchida com a data final da viagem associada
- [ ] Repetir o mesmo fluxo com um voo cadastrado fora de qualquer viagem (aba "Voos"): a data do voo de volta continua em branco
- [ ] "Salvar e Adicionar Conexão" continua com o comportamento de sempre (data copiada do voo anterior), sem nenhuma mudança
- [ ] Editar, excluir e salvar voo (sem usar "Adicionar Volta"/"Adicionar Conexão") continuam funcionando exatamente como antes
- [ ] Na tela Viagens, um toque normal num card abre a tela de detalhes daquela viagem
- [ ] Tocar várias vezes rapidamente no mesmo card não abre múltiplas telas de detalhes em sequência
- [ ] Voltar da tela de detalhes para Viagens e tocar em outro card continua navegando normalmente

---

## 41. Proteção contra toques rápidos (auditoria completa) + voo de volta/último dia + "Gasto por você" + Guia de Viagem (v3.2.0)

- [ ] Tocar rapidamente e repetidamente num card de Sala VIP (Home, Salas, Cartões, Histórico) abre só uma tela de detalhe, nunca empilhada
- [ ] Tocar rapidamente e repetidamente em "Editar" num Cartão, ou numa Despesa da lista, abre só uma tela, nunca empilhada
- [ ] Um único toque em qualquer um desses pontos continua abrindo a tela normalmente, sem atraso perceptível
- [ ] Cadastrar um voo de dentro de uma viagem com data final hoje, escolher "Salvar e Adicionar Volta": a data do voo de volta já vem preenchida com a data final da viagem
- [ ] Com a viagem no último dia e um voo de tipo Volta vinculado: a mensagem "Hoje é seu último dia..." aparece na Home antes do horário de partida desse voo
- [ ] No horário exato de partida do voo de volta (ou depois): a mensagem desaparece — o card "Informações" passa a mostrar a próxima viagem futura (se houver) ou some por completo (se não houver) — **nunca** a mensagem genérica "Você está em viagem para..." (corrigido na v3.2.1)
- [ ] Nesse mesmo momento (voo de volta já partido), "Salas para sua próxima viagem" também passa a refletir a nova próxima viagem (ou fica vazia)
- [ ] Com a viagem no último dia e SEM voo de volta vinculado: a mensagem continua aparecendo até a virada do dia, como antes
- [ ] Na tela Despesas da Viagem, "Gasto por você" aparece abaixo de "Total de despesas registradas"
- [ ] Adicionar/editar/excluir uma despesa atualiza "Gasto por você" corretamente
- [ ] Marcar/desmarcar um acerto como pago atualiza "Gasto por você" corretamente
- [ ] "Total de despesas registradas" continua exatamente igual a antes desta mudança
- [ ] Na tela de detalhe de uma viagem, aparece o botão "Guia de viagem" logo abaixo de "Despesas"
- [ ] Tocar em "Guia de viagem" abre uma tela nova (não um pop-up) com a lista de registros daquela viagem
- [ ] Criar um registro só com o Nome preenchido salva normalmente
- [ ] Tentar salvar sem preencher o Nome mostra um erro e não salva
- [ ] Preencher Categoria/Endereço/Contato/Observação e salvar preserva todos os valores ao reabrir o registro
- [ ] Editar um registro existente atualiza o mesmo registro, sem criar um duplicado
- [ ] Excluir um registro remove-o da lista
- [ ] Registros de uma viagem nunca aparecem no Guia de viagem de outra
- [ ] Exportar um backup local com registros do Guia de viagem e reimportá-lo restaura todos os registros, vinculados à viagem correta
- [ ] Importar um backup antigo (sem Guia de viagem) não trava nem gera erro
- [ ] Backup em nuvem, restauração e Google Sign-In continuam funcionando normalmente

---

## 42. Guia de Viagem: Cidade, Telefone, visualização e cópia (v3.2.1)

- [ ] Ao criar um registro, o campo "Cidade" mostra chips só com as cidades cadastradas naquela viagem (destino principal + destinos adicionais) — nunca cidades de outras viagens
- [ ] Selecionar uma cidade e salvar mantém a seleção ao reabrir o registro
- [ ] O campo "Telefone" aparece abaixo de "Contato", como campo separado
- [ ] Tocar no campo "Telefone" abre o teclado numérico
- [ ] Preencher Contato e Telefone com valores diferentes e salvar: ambos são preservados corretamente, sem um sobrescrever o outro
- [ ] Tocar no campo "Endereço": teclado alfabético normal, primeira letra maiúscula automaticamente
- [ ] Tocar no campo "Contato": teclado alfabético normal, primeira letra maiúscula automaticamente
- [ ] Criar um novo registro continua abrindo direto no formulário de edição (sem tela de visualização)
- [ ] Abrir um registro já salvo agora mostra uma tela de **visualização** (somente leitura), não o formulário de edição
- [ ] Na visualização, existe um botão "Editar" que leva ao formulário de edição de sempre
- [ ] Editar, salvar, cancelar (voltar) e excluir continuam funcionando normalmente a partir do novo fluxo
- [ ] Na visualização, tocar em "Nome" copia o nome para a área de transferência
- [ ] Na visualização, tocar em "Telefone" copia o telefone para a área de transferência
- [ ] Na visualização, tocar em "Endereço" copia o endereço para a área de transferência
- [ ] Na visualização, tocar em "Contato" **não** copia nada (nenhuma ação)
- [ ] Um registro salvo antes desta versão (sem Cidade/Telefone) abre normalmente, sem erro, com os dois campos em branco

---

## 37. Confirmado no código atual (v3.3.14) — itens sem checklist prévio

> Seção adicionada nesta auditoria de documentação. Cobre apenas o que pôde ser confirmado diretamente lendo o código-fonte atual e ainda não tinha item de checklist correspondente em nenhuma seção anterior — não é uma reconstrução completa de v3.1.4–v3.3.14 (ver `CHANGELOG.md`/`ROADMAP.md` para as notas de lacuna documental).

### Voos — valor pago em dinheiro/milhas

- [ ] No formulário de voo, os campos "Valor pago em dinheiro" e "Valor pago em milhas" aparecem logo abaixo do Localizador, lado a lado
- [ ] Preencher só um dos dois é aceito; preencher os dois também é aceito; deixar os dois em branco é aceito
- [ ] O campo de milhas aceita apenas dígitos, sem símbolo de moeda
- [ ] Editar um voo existente não pergunta mais sobre "Salvar e adicionar Volta/Conexão" — apenas salva e sai

### Hospedagem / Aluguel de Carro / Outro Transporte — vínculo com Despesas (atualizar/excluir)

- [ ] Criar um registro com Valor Pago, confirmar "Sim" para vincular a Despesas — a despesa criada vem com "Dividir entre" marcando apenas o viajante principal, "Pago por" o viajante principal
- [ ] Editar esse mesmo registro e alterar o Valor Pago — o app oferece **atualizar** a despesa já vinculada, em vez de criar uma segunda despesa
- [ ] Excluir manualmente a despesa vinculada em Despesas e, em seguida, reeditar o Valor Pago do registro de origem — o app volta a oferecer criar uma despesa nova (vínculo órfão tratado corretamente)
- [ ] Excluir um registro com despesa vinculada — o diálogo oferece 3 opções: excluir o registro e a despesa, excluir só o registro (despesa preservada), ou cancelar
- [ ] Excluir um registro sem despesa vinculada continua pedindo apenas a confirmação simples de sempre

### Despesas — indicadores de status ✓ / ! / ?

- [ ] No resumo financeiro, "Devem a você" e "Você deve" mostram um selo ao lado do valor: ✓ quando os acertos correspondentes estão todos pagos, ! quando parcialmente pagos, ? quando nenhum está pago ou as despesas ainda não foram fechadas
- [ ] Um valor igual a zero em "Devem a você"/"Você deve" sempre mostra ✓, mesmo sem nenhum acerto calculado
- [ ] Marcar/desmarcar um acerto como pago atualiza o selo correspondente, mas nunca altera os 4 valores do resumo financeiro

### Hospedagem — categoria Booking (v3.3.42)

- [ ] Ao cadastrar uma nova hospedagem, os tipos aparecem nesta ordem: Hotel, Airbnb, Booking, Pousada, Hostel, Outro
- [ ] Selecionar "Booking" salva e exibe corretamente no detalhe da viagem e ao reabrir para editar
- [ ] Uma hospedagem cadastrada antes desta versão (tipo Hotel/Airbnb/Pousada/Hostel/Motel/Casa dos outros/Outro) continua exibindo o tipo certo normalmente

### Despesas — categorias reorganizadas (v3.3.42)

- [ ] Ao cadastrar/editar uma despesa, os chips de categoria aparecem nesta ordem: Alimentação, Transporte, Hospedagem, Passagens, Compras, Lazer, Eventos, Saúde, Outros
- [ ] Uma despesa já cadastrada antes desta versão continua mostrando sua categoria original corretamente (ou "Outros" pré-selecionado, se nunca teve categoria)
- [ ] Gerar despesa a partir de Hospedagem continua pré-selecionando "Hospedagem"; a partir de Aluguel de Carro ou Outro Transporte continua pré-selecionando "Transporte"

### Backups em Nuvem — excluir todos (v3.3.42)

- [ ] Na tela "Gerenciar Backups em Nuvem", o botão "Excluir todos os backups" aparece no rodapé, sem ficar encoberto pela barra de navegação do sistema
- [ ] Tocar no botão abre um diálogo de confirmação (não exclui imediatamente); cancelar não altera nada
- [ ] Confirmar exclui todos os backups NÃO travados; backups travados (🔒) permanecem na lista, intactos
- [ ] Com todos os backups travados (ou lista vazia), o botão fica desabilitado

### Backups em Nuvem — anel de progresso na exclusão em lote (v3.3.43)

- [ ] Ao confirmar "Excluir todos os backups" com vários backups não travados, aparece um anel de progresso centralizado na tela, girando a partir do topo (12h), na cor de destaque atual do app
- [ ] Enquanto o anel está visível, tocar em qualquer backup da lista (Restaurar/Travar/Excluir) ou no próprio botão "Excluir todos os backups" não tem efeito
- [ ] Ao terminar, o anel desaparece e a lista é atualizada mostrando só os backups que restaram (travados preservados)

### Voos — ícone "Visualizar voo" (v3.3.43)

- [ ] No card de um voo, o primeiro ícone (antes um olho) agora é um ícone de informação (info_outline)
- [ ] Tocar nesse ícone continua abrindo a tela de visualização somente leitura do voo, normalmente
- [ ] O ícone de mostrar/ocultar valores em Despesas continua sendo o olho, sem nenhuma alteração

---

## 43. Lixeira em Origem/Destino e ordenação em Despesas (v3.3.44); resumo voltou a rolar junto com a lista (v3.3.45); ordenação por Valor (v3.3.46)

### CitySelector — ícone de remoção de Origem/Destino

- [ ] Em Outro Transporte/Meios Próprios, com um valor selecionado em Origem ou Destino, o botão de limpar mostra uma lixeira vermelha (não mais um `X`)
- [ ] O ícone aparece alinhado ao campo de texto (não mais deslocado para cima, junto ao rótulo)
- [ ] Tocar na lixeira continua limpando o valor normalmente (campo volta a aceitar nova busca)
- [ ] O mesmo ícone/alinhamento se aplica aos demais usos do `CitySelector` (Hospedagem, Guia de Viagens, Sala VIP, destinos extras de Viagem)

### Despesas — resumo rola junto com a lista (recolhimento revertido na v3.3.45)

- [ ] Ao abrir Despesas (com várias despesas cadastradas), o resumo aparece completo: total, 4 quadros, e os botões Adicionar despesa/Quitar Despesas em Lote/Ver Resumo
- [ ] O resumo **não** se recolhe, reduz de tamanho nem vira uma versão compacta em nenhum momento da rolagem
- [ ] Ao rolar a lista de despesas para baixo, o resumo (quadros + botões) sai de cena naturalmente, junto com a lista, como qualquer conteúdo acima do que está sendo visto — não fica fixo na tela
- [ ] A lista de despesas continua acessível e rolável durante toda a rolagem, sem travar, pular ou dar saltos
- [ ] Ao rolar de volta ao topo da lista, o resumo completo reaparece, com os botões, sem precisar reabrir a tela
- [ ] Os botões Adicionar despesa/Quitar Despesas em Lote/Ver Resumo continuam funcionando normalmente
- [ ] Nenhum valor do resumo (total, pago por você/outros, devem a você/você deve) muda em função da rolagem — só a apresentação

### Despesas — seletor de ordenação

- [ ] Acima da lista de despesas, aparecem três seletores: "Mais recentes" (selecionado por padrão), "A–Z" e "Valor"
- [ ] Com "Mais recentes" selecionado, a lista mantém a ordem já existente (mais recentes primeiro)
- [ ] Selecionar "A–Z" reordena a lista imediatamente pela descrição da despesa, sem precisar sair e voltar à tela
- [ ] Voltar para "Mais recentes" restaura a ordem original, sem perder nem duplicar itens
- [ ] A ordenação não afeta os valores do resumo, exclusão individual/em lote, nem os filtros existentes

### Despesas — ordenação por Valor (v3.3.46)

- [ ] Tocar em "Valor" (ainda não selecionado) ordena a lista do maior para o menor valor, e o rótulo do seletor mostra "Valor ↓"
- [ ] Tocar em "Valor" novamente (já selecionado) inverte para o menor valor primeiro, com o rótulo mudando para "Valor ↑"
- [ ] A ordenação considera o valor monetário efetivo da despesa (não o texto exibido no card), incluindo despesas com centavos e com valores de magnitudes bem diferentes
- [ ] Selecionar "Mais recentes" ou "A–Z" enquanto "Valor" está ativo troca a ordenação normalmente, sem deixar nenhum estado inconsistente
- [ ] A ordenação por Valor não afeta os valores do resumo, exclusão individual/em lote, filtros, cadastro ou edição de despesas

---

## 44. Integração de Voos com Despesas de viagem — despesa única, momento "Salvar e sair" e soma automática do valor (v3.3.47, revisado nas v3.3.48/v3.3.49)

> A v3.3.47 original perguntava por trecho, a cada voo salvo. A v3.3.48 substituiu isso por uma única despesa global por operação, perguntada só em "Salvar e sair" — mas o campo de valor abria vazio/zerado (bug). A v3.3.49 corrigiu isso: o valor agora é preenchido automaticamente com a soma dos trechos. Os itens abaixo já refletem o comportamento final (v3.3.49).

### Cadastro de voo(s) vinculado(s), com Valor em Dinheiro — sequência completa antes da pergunta

- [ ] Dentro de uma viagem, cadastrar o primeiro voo (ida) com Valor em Dinheiro preenchido e tocar "Adicionar Volta": o app NÃO pergunta sobre despesa nesse momento, e abre o formulário da volta normalmente
- [ ] Preencher a volta (com ou sem valor) e tocar "Adicionar Conexão" (ou "Salvar e Adicionar Volta" novamente, se aplicável): o app continua sem perguntar sobre despesa
- [ ] Só ao tocar **"Salvar e sair"** no último trecho é que a pergunta "Deseja registrar..." (mesmo diálogo já usado por Hospedagem/Aluguel de Carro/Outro Transporte) pode aparecer
- [ ] Confirmando "Sim", abre "Adicionar despesa" com a descrição já preenchida como `Voos Viagem [nome da viagem]` (ou a cidade de destino, se a viagem não tiver nome) — nunca com companhia aérea, número de voo, "ida"/"volta"/"conexão" na descrição
- [ ] O campo de valor da despesa chega preenchido automaticamente com a **soma** do Valor em Dinheiro de todos os trechos da operação (ex.: ida R$ 500,00 + volta R$ 0,00 + conexão R$ 130,00 → campo com "630,00")
- [ ] Trechos sem valor informado contam como zero na soma, sem impedir a soma dos demais (não usa só o valor do primeiro voo, não ignora valores de trechos posteriores)
- [ ] O valor preenchido é editável — o usuário pode ajustá-lo livremente antes de salvar
- [ ] Pagador e rateio seguem o padrão normal do formulário de despesas (não vêm fixos/bloqueados)
- [ ] Informar/confirmar o valor e salvar: todos os voos dessa operação (ida, volta, conexões) guardam o vínculo com essa mesma despesa
- [ ] Depois de salvar ou cancelar o formulário de despesas, a navegação volta ao destino esperado (tela da viagem), sem reabrir o cadastro de voos/conexão

### Condição de valor — pelo menos um trecho com valor positivo

- [ ] Ida com valor > 0 e volta sem valor (ou zerada): ao "Salvar e sair", a pergunta aparece, e o valor preenchido é só o da ida
- [ ] Ida sem valor (ou zerada) e volta com valor > 0: ao "Salvar e sair", a pergunta aparece, e o valor preenchido é só o da volta
- [ ] Ida, volta e conexão todas com valor > 0: ao "Salvar e sair", a pergunta aparece, e o valor preenchido é a soma dos três
- [ ] Todos os trechos da operação sem valor informado, ou todos com valor igual a zero: ao "Salvar e sair", a pergunta **não** aparece, nenhuma despesa é criada (nem com valor zero), e o cadastro dos voos é concluído normalmente (nenhuma mensagem alternativa aparece)
- [ ] Preencher apenas o Valor em Milhas (sem Valor em Dinheiro) em todos os trechos não habilita a pergunta — milhas nunca contam como valor monetário nem entram na soma

### Edição de um voo isolado (fora de uma sequência de cadastro)

- [ ] Editar um único voo já vinculado (sem abrir "Adicionar Volta"/"Conexão") e alterar o Valor em Dinheiro: ao salvar ("Salvar e sair" é a única opção nesse caso), a pergunta aparece imediatamente se o novo valor for > 0
- [ ] Se esse voo já tiver uma despesa global vinculada (criada numa operação anterior) e ela ainda existir, a pergunta é "Deseja atualizar..." (não "Deseja registrar..."), reaproveitando a mesma despesa — nunca criando uma segunda
- [ ] Confirmando a atualização, a descrição/data/moeda/valor são atualizados a partir do(s) voo(s) dessa operação (valor = soma dos voos reeditados nessa operação, mesma regra da criação)
- [ ] Recusar ou cancelar essa confirmação não altera a despesa já existente nem o voo recém-salvo
- [ ] Excluir manualmente a despesa vinculada em Despesas e, em seguida, reeditar o Valor em Dinheiro de um dos voos vinculados a ela: a pergunta volta a ser "Deseja registrar..." (vínculo tratado como órfão), não mais "atualizar"

### Voos sem vínculo com viagem

- [ ] Cadastrar ou editar um voo pela aba Voos (sem abrir a partir de uma viagem), incluindo sequências com "Adicionar Volta"/"Conexão" e "Salvar e sair", nunca exibe a pergunta de despesa, mesmo com Valor em Dinheiro preenchido
- [ ] Nenhum voo é vinculado automaticamente a uma viagem só por ter dados semelhantes a um registro existente

### Preservação dos fluxos existentes

- [ ] Hospedagem, Aluguel de Carro e Outro Transporte continuam oferecendo registrar/atualizar despesa exatamente como antes (comportamento intocado, pergunta imediata por registro)
- [ ] O vínculo de cada trecho de voo com a viagem (`linkFlight`) continua acontecendo a cada "Salvar", independente de ser a opção "Adicionar Volta/Conexão" ou "Salvar e sair" — só a pergunta sobre despesa foi adiada
- [ ] "Vincular voo existente" e a remoção de vínculo de voo continuam funcionando normalmente
- [ ] Um backup (local ou nuvem) exportado por uma versão anterior restaura normalmente, com todos os voos sem `linkedExpenseId` (tratado como nenhum vínculo, sem erro)

## 45. Resumo financeiro de Despesas — indicador "VOCÊ GASTOU" (v3.3.50)

- [ ] No topo da tela Despesas, a linha superior do cartão de resumo mostra dois indicadores lado a lado, de larguras iguais: "TOTAL DE DESPESAS" (esquerda) e "VOCÊ GASTOU" (direita)
- [ ] "TOTAL DE DESPESAS" continua mostrando a soma de todas as despesas da viagem naquela moeda — mesmo valor de sempre, só o texto do título mudou (antes "TOTAL DE DESPESAS REGISTRADAS")
- [ ] Cadastrar uma despesa de R$ 2.000,00 paga pelo usuário principal e dividida igualmente entre 4 participantes: "VOCÊ GASTOU" mostra R$ 500,00 (a parte do usuário), não R$ 2.000,00
- [ ] O valor de "VOCÊ GASTOU" é exatamente igual ao total mostrado no card do usuário principal na tela "Ver Resumo", para a mesma viagem/moeda
- [ ] "VOCÊ GASTOU" soma a participação do usuário em **todas** as despesas da viagem, inclusive as pagas por outros participantes em que ele também tem uma parcela
- [ ] Marcar/desmarcar uma parcela como paga (`isPaid`) não altera o valor de "VOCÊ GASTOU" (mesma regra de "Ver Resumo", que ignora `isPaid`)
- [ ] "Pago por Você", "Pago pelos Outros", "Devem a Você", "Você Deve", os filtros/ordenação, os botões (Adicionar despesa/Quitar Despesas em Lote/Ver Resumo) e a listagem de despesas permanecem com o comportamento e os valores de sempre
- [ ] "Ocultar/exibir valores" mascara "VOCÊ GASTOU" junto com os demais indicadores
- [ ] Viagem sem nenhuma despesa: "VOCÊ GASTOU" mostra zero, sem erro
- [ ] Viagem com despesas em mais de uma moeda: cada bloco de moeda mostra seu próprio "VOCÊ GASTOU", sem somar entre moedas diferentes

## 46. Reformulação da paleta de cores de destaque (v3.3.51)

- [ ] Configurações → Aparência → Cor de destaque exibe exatamente 8 opções: Fogo, Jaspe, Petróleo, Esmeralda, Ametista, Prata, Ouro e Diamante
- [ ] Nenhuma das opções descontinuadas (Azul Céu, Laranja Gol, Cereja Latam) aparece no seletor
- [ ] Cada uma das 8 opções, ao ser selecionada, aplica corretamente a cor de destaque (`primary`) em botões, ícones e demais elementos do app, nos temas claro e escuro
- [ ] Instalação nova (sem preferência salva): o app inicia com Petróleo como cor de destaque
- [ ] Selecionar manualmente qualquer uma das 8 opções e reabrir o app: a seleção é preservada
- [ ] Simular uma preferência salva com um dos 3 hexes descontinuados (`#009CDE`, `#FF6A13` ou `#D7195B`) e reabrir o app: a cor de destaque aplicada é Petróleo (`#4A94D0`), sem erro visual ou tela quebrada
- [ ] Restaurar um backup antigo (anterior a esta versão) cujo `accentColor` seja um dos 3 hexes descontinuados: após a restauração, a cor de destaque vigente é Petróleo
- [ ] Restaurar um backup com `accentColor` igual a um dos 8 hexes válidos atuais: a cor restaurada é preservada corretamente
- [ ] Restaurar um backup sem a seção Configurações selecionada: a cor de destaque atual do aparelho não é alterada
- [ ] Após qualquer um dos cenários acima, as demais preferências (nome do usuário, idioma, formato de data/hora, tema claro/escuro) permanecem intactas
- [ ] Cores semânticas de sucesso/alerta/erro (ex.: badges de status em Despesas/Voos) permanecem inalteradas, independentemente da cor de destaque selecionada

## 47. Remoção da tela de créditos + telas "Licenças de código aberto" e "Estatísticas para nerds" (v3.3.52)

- [ ] Tocar 7 vezes consecutivas na linha "Sobre" (Configurações) não dispara mais nada — nenhuma animação, nenhuma navegação
- [ ] Seção Sobre exibe exatamente 3 blocos, nesta ordem: "Licenças de código aberto", "Estatísticas para nerds" e o bloco com nome/versão/desenvolvedor
- [ ] O terceiro bloco continua mostrando "Trip Control", a versão instalada (`v3.3.52`) e "© 2026 Daniel Poiares", sem reagir a toques
- [ ] Tocar em "Licenças de código aberto" abre uma tela convencional (tema claro/escuro e cor de destaque atuais aplicados corretamente), com botão Voltar funcional (seta e gesto/botão do Android)
- [ ] A tela de Licenças mostra: cabeçalho com "Trip Control" e a versão instalada; seção "Bibliotecas e tecnologias" com os 9 itens (Kotlin, AndroidX, Jetpack Compose, Room, Hilt, Lottie, Android Image Cropper, kotlinx.serialization, Google Play Services) e suas licenças; seção "Fontes de dados" (IBGE, GeoNames.org, OpenFlights); seção "APIs e serviços" (AeroDataBox API); aviso legal; copyright
- [ ] A tela de Licenças NÃO reproduz uma seção "Licenças" vazia
- [ ] A tela de Licenças usa rolagem convencional (arrastar), nunca rolagem automática
- [ ] Tocar em "Estatísticas para nerds" abre uma tela convencional (mesma identidade visual de Licenças), com botão Voltar funcional
- [ ] **(v3.3.53)** A tela abre normalmente, sem Force Close — causa raiz era `AppDatabase::class.java.getAnnotation(Database::class.java)!!` retornando `null` em runtime (anotação `@Database` tem retenção CLASS), corrigida substituindo por `openHelper.readableDatabase.version` (schema) e uma constante `AppDatabase.ENTITY_COUNT` (entidades declaradas)
- [ ] A tela de Estatísticas para nerds exibe apenas números, rótulos e texto curto — nenhum gráfico, diagrama ou visualização
- [ ] A tela de Estatísticas para nerds NÃO exibe quantidade de viagens, voos, companhias aéreas, países/cidades/aeroportos visitados, despesas/gastos, categorias financeiras ou Salas VIP utilizadas pelo usuário
- [ ] Seção "Aplicativo": Version Name e Version Code corretos (`3.3.52`/`156`), SDK mínimo e SDK-alvo corretos (26 e 36)
- [ ] Seção "Banco de dados": versão do schema, tamanho do banco de dados (> 0), entidades declaradas e tabelas reais exibidos (podem ser números diferentes entre si)
- [ ] Seção "Migrações": quantidade de migrações definidas no código exibida, com nota de que não equivale a quantas rodaram neste aparelho
- [ ] Seção "Armazenamento": espaço ocupado pelos dados do app exibido, com nota explicando o que está incluso
- [ ] Seção "Dados embarcados": contagens de aeroportos, cidades e Salas VIP do catálogo — nunca contam registros criados pelo próprio usuário
- [ ] Seção "Backup": versão do formato de backup exibida; se nunca houve backup em nuvem, mostra "Nenhum backup realizado ainda"; após um backup em nuvem, mostra a data/hora correta
- [ ] Seção "Ambiente": versão do Android, nível de API e fabricante/modelo do aparelho exibidos corretamente
- [ ] Nenhuma chamada de rede é feita ao abrir a tela de Estatísticas para nerds
- [ ] Rotação/recomposição das duas novas telas não causa crash
- [ ] Nenhuma outra tela de Configurações (Idioma e Região, Backup Local, Backup em Nuvem, Programas, Voos) teve comportamento alterado

## 48. Reversão de ícone, curiosidade histórica, bloqueio de exclusão travada e auditoria de Licenças (v3.3.55)

- [ ] Ícone do app (launcher, todas as densidades) voltou à aparência do pacote "2026_01" (anterior à v3.3.54) — sem diferença visual em relação ao que era antes de 17/10/2026
- [ ] Tela "Estatísticas para nerds" ganhou uma seção adicional "Curiosidade histórica" com "Primeira versão lançada: v1.0.0" e a data 13/06/2026 — esse valor NÃO muda mesmo instalando a versão atual (`3.3.55`/`159`), que continua aparecendo corretamente na seção "Aplicativo" (Version Name/Version Code)
- [ ] Na tela "Gerenciar backups em nuvem", tocar no ícone de excluir (🗑️) de um backup **travado** (🔒) NÃO abre a confirmação de exclusão — exibe a mensagem "Backup protegido contra exclusão. Desbloqueie este backup antes de excluí-lo." e o backup permanece intacto na lista
- [ ] Destravar esse mesmo backup e tocar em excluir volta a abrir a confirmação normal (`AppDeleteDialog`); confirmar exclui o arquivo como antes
- [ ] "Excluir todos os backups" continua preservando os travados, sem alteração
- [ ] Tela "Licenças de código aberto" NÃO lista mais "Android Image Cropper"
- [ ] Tela "Licenças de código aberto" lista, na seção "Bibliotecas e tecnologias": Kotlin, AndroidX, Jetpack Compose, Room, Hilt, Lottie, kotlinx.serialization, Kotlin Coroutines, Google Play Services, Google Play Core (atualização em app), Google libphonenumber — cada um com sua licença (Apache 2.0, exceto Google Play Services/Play Core, "Termos Google")
- [ ] Cabeçalho da tela de Licenças mostra a versão instalada correta (`3.3.55`)
- [ ] Nenhuma outra tela de Configurações teve comportamento alterado

---

## 38. Destaque de viagem em andamento + Categorização automática (v3.3.58)

**Destaque visual de viagem em andamento:**
- [ ] Card de uma viagem com `startDate` ≤ hoje ≤ `endDate` (ambas inclusive) mostra uma borda na cor Accent selecionada, mais grossa que a borda padrão dos demais cards
- [ ] Trocar a cor Accent em Configurações muda a cor dessa borda também
- [ ] Card de viagem futura ou já encerrada permanece com a borda padrão (cinza/outline), sem nenhuma outra mudança visual
- [ ] Fundo, textos, ícones, espaçamento e informações do card continuam idênticos aos de antes

**Categorização automática de despesas — lista ampliada:**
- [ ] Digitar "lanche" na Descrição de uma nova despesa seleciona automaticamente "Alimentação"
- [ ] Digitar "remédio" ou "farmácia" seleciona automaticamente "Saúde"
- [ ] Escolher manualmente uma categoria diferente da sugerida e continuar editando a descrição não volta a mudar a categoria
- [ ] Categorias de despesas já existentes antes desta versão permanecem inalteradas

---

## 42. Remoção completa do módulo Retrospectiva Anual (v3.3.63)

- [ ] Nenhum card de Retrospectiva aparece na Home (em nenhuma data, inclusive 1-15/janeiro) nem no Perfil do Viajante
- [ ] Nenhuma notificação "Sua retrospectiva chegou!" é agendada ou disparada, em nenhuma data
- [ ] Todos os alertas de voo e "Prepare as malas" existentes continuam funcionando normalmente (reconciliação de alarmes não afetada pela remoção)
- [ ] Perfil do Viajante continua carregando e exibindo normalmente (estatísticas, cards de categoria) sem o card que foi removido
- [ ] Home continua carregando e exibindo normalmente (indicadores, próxima viagem, onboarding, card Déjà Vu) sem o card que foi removido
- [ ] Nenhuma outra tela (Detalhe da Viagem, Voos, Despesas) teve comportamento alterado por esta remoção

---

## 49. Melhorias incrementais: voos, backup e alertas (v3.3.64)

**Voo com despesa vinculada**
- [ ] Em uma viagem, cadastrar um voo com valor em dinheiro, "Salvar e sair" e aceitar criar a despesa
- [ ] Reabrir o mesmo voo, alterar o valor e salvar: o app oferece **atualizar** a despesa existente (não criar outra) e Despesas continua com uma única despesa de voos
- [ ] Editar só o assento/localizador de um voo com despesa vinculada não cria nem duplica nada

**Voo oculto de "Voos Ativos"**
- [ ] Excluir de "Voos Ativos" um voo vinculado a uma viagem: ele some da lista e continua na timeline da viagem
- [ ] Fechar e reabrir o app: nenhum alerta desse voo é disparado depois
- [ ] Editar esse voo pela timeline da viagem: ele **não** reaparece em "Voos Ativos" nem na Home

**Backup automático**
- [ ] Com conta Google conectada e sem pendências, lançar apenas uma despesa: Configurações → Backup em Nuvem passa a indicar alterações pendentes
- [ ] O mesmo ao adicionar um viajante, um destino adicional ou um registro no Guia de Viagem
- [ ] Restaurar um backup local e um da nuvem gerados em versões anteriores (v3.3.56 a v3.3.63): ambos restauram normalmente
- [ ] Abrir um backup `.json` em um editor, alterar um valor e tentar restaurar: continua sendo rejeitado como inválido

**Alertas**
- [ ] (Android 8 a 11, se disponível) alertas de check-in/embarque disparam no horário exato
- [ ] Em Configurações de Voos, alterar as horas de check-in de uma companhia com voo futuro: o alerta "Check-in aberto" passa a valer no novo horário sem precisar reabrir o app
- [ ] Salvar uma companhia com horas de check-in `0` ou em branco: fica 48

**Busca de voo**
- [ ] Buscar um voo sem horário de chegada disponível: o campo de chegada fica vazio (nunca o texto "null")

---

## 50. Cadastro Global de Pessoas e Companheiros de viagem (v3.3.65)

> Os testes desta versão não foram executados pelo desenvolvimento (instrução do usuário) — esta seção é o roteiro de validação manual.

**Migração (atualizar sobre uma instalação com viagens e viajantes já cadastrados)**
- [ ] O app abre normalmente após a atualização (sem travar na abertura)
- [ ] Em Configurações → Cadastros → Pessoas, cada nome de viajante antigo aparece uma única vez, com a capitalização padronizada
- [ ] Viajantes com o mesmo nome em viagens diferentes ("maria silva" / "Maria  Silva") viraram uma única pessoa
- [ ] Nomes diferentes (inclusive só por acento) continuam pessoas diferentes
- [ ] O proprietário aparece como `Nome (Você)` e há uma única pessoa para ele
- [ ] Todas as despesas antigas continuam com os mesmos pagadores, participantes, valores e status Pago/Pendente; Resumo e Quitar em Lote iguais aos de antes

**Regras de nome**
- [ ] "daniel fernandes poiares" → Daniel Fernandes Poiares; "maria da silva" → Maria da Silva; "joão dos santos" → João dos Santos; "ana de souza e oliveira" → Ana de Souza e Oliveira; "ludwig von beethoven" → Ludwig von Beethoven; "vincent van gogh" → Vincent van Gogh
- [ ] Acentos preservados; espaços extras removidos
- [ ] Alterar o nome em Configurações atualiza o proprietário (e só ele) em todas as viagens, já padronizado

**Tela de Pessoas**
- [ ] Bloco Cadastros aparece logo depois de Aparência, com a linha "Pessoas"; as outras opções de Configurações não mudaram de lugar
- [ ] Adicionar pessoa; nome vazio, nome repetido e o nome do proprietário são recusados com mensagem
- [ ] Editar o nome de uma pessoa; o novo nome aparece nas viagens (despesas antigas mantêm o nome gravado)
- [ ] Pessoa sem nenhuma viagem pode ser excluída definitivamente; pessoa com viagem só tem inativar (sem lixeira)
- [ ] Inativar tira a pessoa da seleção de novas viagens; ela aparece em "Inativas" e pode ser reativada
- [ ] O proprietário não tem editar/inativar/excluir

**Seleção na viagem**
- [ ] Nova viagem: só o proprietário vem marcado; não há mais campo de digitação em "Viajantes"
- [ ] "Selecionar pessoas": busca, seleção múltipla, contador, Confirmar aplica à lista; fechar sem confirmar não altera
- [ ] "Cadastrar nova pessoa" dentro da folha cria a pessoa e já a marca
- [ ] "Gerenciar pessoas" abre Pessoas; ao voltar, o rascunho da viagem está intacto e a folha mostra a lista atualizada
- [ ] Inativar uma pessoa que já está no rascunho (via Gerenciar pessoas): ela continua na viagem em edição e visível/marcada na folha
- [ ] Remover e voltar a adicionar a mesma pessoa numa viagem existente não perde as despesas dela
- [ ] Duplicar uma viagem não copia pessoas inativas
- [ ] Excluir uma viagem libera a exclusão das pessoas que só participaram dela

**Backup**
- [ ] Backup local/nuvem → restaurar no mesmo aparelho: pessoas, ativas/inativas e vínculos iguais
- [ ] Restaurar um backup gerado na v3.3.64 ou anterior: pessoas reconstruídas, proprietário único, despesas intactas
- [ ] Restaurar só "Configurações" com outro nome atualiza o nome do proprietário

**Perfil do Viajante — Companheiros de viagem**
- [ ] Cartão "Companheiros de viagem" com os 5 indicadores; sem companheiros mostra "Nenhum registro ainda"
- [ ] O proprietário nunca aparece em total, mais frequente nem ranking
- [ ] Viagem com Daniel, Maria e João conta 1 viagem compartilhada no total e 1 para cada um no ranking
- [ ] Empates dividem a posição; empate no 1º lugar mostra todos como mais frequente
- [ ] Pessoa inativa continua nas estatísticas; viagens futuras não contam
- [ ] As estatísticas antigas do Perfil não mudaram

---

## 51. Ajustes em Pessoas e no Perfil do Viajante (v3.3.66)

> Os testes desta versão não foram executados pelo desenvolvimento (instrução do usuário) — esta seção é o roteiro de validação manual.

**Inativar com confirmação**
- [ ] Tocar no ícone de inativar abre um alerta que fala de: sumir da seleção de novas viagens, continuar nas viagens anteriores, histórico preservado e continuar nas estatísticas de companheiros
- [ ] "Cancelar" (e tocar fora) fecha o alerta e a pessoa continua ativa
- [ ] "Inativar" move a pessoa para "Inativas"; "Reativar" continua funcionando direto
- [ ] O proprietário continua sem ação de inativar; a exclusão definitiva segue só para quem não tem viagens

**Ordem na edição da viagem**
- [ ] Proprietário primeiro e demais em ordem alfabética, mesmo selecionando fora de ordem
- [ ] Adicionar/remover pessoas mantém a ordem; ao abrir uma viagem existente a lista já vem ordenada
- [ ] Salvar a viagem não altera ids/vínculos (despesas da viagem continuam iguais)

**Nomes e iniciais**
- [ ] "Christian (gedes)" → "Christian (Gedes)" e "Claudecci (getec)" → "Claudecci (Getec)" (nomes já cadastrados também são corrigidos ao abrir o app)
- [ ] Partículas continuam minúsculas no meio ("Maria da Silva", "Ludwig von Beethoven"); acentos preservados
- [ ] Iniciais: Christian (Gedes) = CG; Claudecci (Getec) = CG; Daniel Fernandes Poiares = DP; Alex Sander = AS; Valmi Junior = VJ; Josué = J; nunca "(" como inicial
- [ ] Mesmas iniciais na tela Pessoas, no seletor da viagem e no ranking do Perfil

**Perfil do Viajante — rodapé**
- [ ] Rolando até o fim, o card "Companheiros de viagem" (inclusive expandido) aparece inteiro acima da barra de navegação
- [ ] Com navegação por gestos e por 3 botões; sem espaço sobrando exagerado

**Ranking de companheiros**
- [ ] 13, 11, 9, 9, 7, 7... viagens → 1º, 2º, 3º, 3º, 4º, 4º (sem saltar para 5º)
- [ ] Empate na 5ª pessoa mostra todos os empatados; "mais frequente", total de companheiros, viagens compartilhadas e dias juntos inalterados

---

## 52. Companheiros, ranking e backups em 11 categorias (v3.3.67)

> Os testes desta versão não foram executados pelo desenvolvimento (instrução do usuário) — esta seção é o roteiro de validação manual.

**Estatísticas de companheiros (consistência)**
- [ ] Trocar uma pessoa por outra em viagens já registradas: Pessoas e Perfil do Viajante refletem a mudança (a pessoa removida diminui, a adicionada aumenta, sem duplicar)
- [ ] Incluir e remover participantes em uma viagem: contagens atualizam; viagens ainda não concluídas aparecem em Pessoas como "N viagens · M concluídas" e o Perfil conta só as concluídas
- [ ] Com o Perfil aberto em segundo plano e a edição de uma viagem feita antes de voltar a ele, o Perfil mostra os números atuais
- [ ] Inativar e reativar mantém o histórico e as estatísticas; excluir só é possível sem nenhum vínculo
- [ ] O total de viagens compartilhadas e os dias juntos não duplicam ao substituir pessoas; o proprietário nunca aparece

**Ranking**
- [ ] 13, 11, 9, 9, 7, 7, 7, 7, 6 viagens → 1º, 2º, 3º, 3º, 4º, 4º, 4º, 4º, 5º (a 5ª posição aparece)
- [ ] Dez empatados em 4º lugar: aparecem os dez e também a 5ª posição; vários empatados em 5º: todos aparecem
- [ ] "Mais frequente", total de companheiros, viagens compartilhadas e dias juntos inalterados

**Backup — exportação e categorias**
- [ ] A tela de exportação lista as 11 categorias com os nomes novos; "Configurações e Preferências" no lugar de "Configurações Gerais"
- [ ] Exportar só "Pessoas", só "Despesas e Acertos" e só "Guia de Viagem" gera arquivos que restauram apenas essa categoria
- [ ] Backup completo local e backup em nuvem restauram o mesmo conteúdo

**Backup — restauração**
- [ ] Restaurar só Viagens não apaga Despesas, Pessoas nem Guia locais (despesas das viagens que continuam existindo permanecem)
- [ ] Restaurar só Pessoas mantém quem está vinculado a viagens locais; restaurar só Guia não mexe em viagens
- [ ] Selecionar Despesas e Acertos marca Viagens automaticamente; desmarcar Viagens desmarca Despesas
- [ ] Selecionar Histórico marca Cartões, Programas e Salas; restaurar Histórico sem as dependências numa instalação limpa é impedido com mensagem clara, sem alterar nada
- [ ] A importação só lista as categorias que o arquivo contém (arquivo parcial e arquivo antigo); mesma coisa ao restaurar da nuvem
- [ ] Backup antigo (v3.3.64 ou anterior, e v3.3.65/66): restaura normalmente; Pessoas/Despesas/Guia aparecem como categorias próprias quando o arquivo as continha; nada local é apagado por um módulo que o arquivo não conhecia
- [ ] Tema Claro, Escuro e "Seguir o sistema" são preservados após exportar → instalação limpa → importar
- [ ] Backup automático semanal, Backup no Modo Viagem, filtros de Salas VIP e "ocultar valores" são preservados; conta Google e e-mail NÃO são exportados nem restaurados
- [ ] Importação local não deixa backup automático pendente por causa de dados parcialmente restaurados
- [ ] Alterar tema, filtros, ordem de companhias, provedor de voos ou recorde do minigame marca "alterações pendentes" no backup em nuvem

---

## 53. Companheiros contam viagens futuras e em andamento (v3.3.68)

> Os testes desta versão não foram executados pelo desenvolvimento (instrução do usuário) — esta seção é o roteiro de validação manual.

- [ ] Cadastrar uma viagem futura com um companheiro: total de companheiros, viagens compartilhadas, dias juntos e ranking já refletem essa viagem, sem esperar sua realização
- [ ] Uma viagem em andamento com companheiro também conta
- [ ] Excluir uma viagem tira a contribuição dela de todos os indicadores; remover a pessoa de uma viagem tira só aquela viagem do companheiro
- [ ] O número de viagens de cada pessoa na tela Pessoas é igual ao que o ranking mostra para ela (sem o texto "· N concluídas")
- [ ] Uma viagem com vários companheiros conta 1 vez no total de viagens compartilhadas e 1 vez para cada companheiro
- [ ] O ranking continua com as cinco primeiras posições distintas e todos os empatados; o proprietário nunca aparece; pessoas inativas continuam contando
- [ ] As demais categorias do Perfil (Viagens, Destinos, Voos...) continuam só com viagens concluídas

---

## 54. Teclado em "Cadastrar nova pessoa" (v3.3.69)

- [ ] Editar viagem > Selecionar pessoas > Cadastrar nova pessoa: o formulário aparece
- [ ] Tocar no campo de nome abre o teclado sem cobrir o campo; o conteúdo se ajusta/rola
- [ ] Cancelar e Salvar ficam acessíveis com o teclado aberto; salvar sem fechar o teclado funciona
- [ ] Após salvar, a pessoa aparece/é selecionada como antes; a lista e "Confirmar" seguem funcionando
- [ ] Sem teclado, a folha tem o mesmo visual de antes; testar em tela pequena e com navegação por gestos e por botões

---

## 55. Cartões (histórico, ordem, identificação) e Selecionar pessoas (v3.3.70)

> Coberto por teste automatizado: exclusão de cartão preservando o histórico e migração 41→42. Os itens de interface abaixo dependem de validação manual em dispositivo.

**Cartões**
- [ ] Atualizar o app sobre uma instalação com histórico: todas as utilizações continuam no Histórico, com cartão e programa corretos
- [ ] Excluir um cartão com utilizações: o diálogo informa que os benefícios serão removidos e que o histórico será preservado
- [ ] Após excluir, o Histórico continua mostrando as utilizações com o nome do cartão e os quatro últimos dígitos (não "Cartão removido") e o nome do programa
- [ ] Os benefícios do cartão excluído somem; os saldos dos demais cartões não mudam
- [ ] Editar e excluir uma utilização de cartão já excluído funciona normalmente
- [ ] Remover um programa na edição do cartão continua pedindo confirmação e apagando o histórico daquele programa
- [ ] Backup → restaurar com histórico de cartão excluído: as utilizações voltam com a mesma identificação
- [ ] Meus Cartões: mais recente no topo; cadastrar um novo o coloca em primeiro; editar um cartão não muda a posição
- [ ] Detalhe da sala → verificar acesso: cada cartão aparece como "Nome Banco**1234"
- [ ] Cartão com nome/banco muito longos: o texto quebra linha, os quatro dígitos ficam visíveis e nada se sobrepõe ao selo do programa

**Selecionar pessoas**
- [ ] "Cadastrar nova pessoa" com o teclado aberto: campo de nome inteiro acima do teclado, Cancelar/Salvar acessíveis, dá para digitar e salvar sem fechar o teclado
- [ ] Repetir em tela pequena e com fonte grande: o formulário continua alcançável (rola se necessário)
- [ ] Rolar a lista de pessoas do início ao fim num gesto contínuo, sem paradas em blocos; busca e marcações continuam funcionando
- [ ] "Gerenciar pessoas" → voltar (seta e botão do sistema): retorna direto ao painel de seleção, num único Voltar, com as marcações preservadas
- [ ] Renomear, inativar ou reativar uma pessoa em "Gerenciar pessoas" e voltar: a lista do painel reflete a alteração
- [ ] Fechar o painel (Voltar, arrastar ou Confirmar) continua funcionando como antes

---

## 56. Ícone das notificações (v3.3.71)

> Coberto por teste automatizado (`FlightNotificationIconRobolectricTest`): ícone usado, propriedades da notificação e orientação do vetor renderizado. Os itens abaixo dependem de validação manual em dispositivo.

- [ ] Receber uma notificação de voo: o avião na barra de status aponta para a direita e não se confunde com o ícone de modo avião
- [ ] O mesmo ícone aparece, apontando para a direita, na gaveta de notificações e na tela de bloqueio
- [ ] Repetir em tema claro e escuro e, se possível, em Android 8–9 e 13+: o ícone continua monocromático e nítido
- [ ] Títulos, textos, som/vibração e o toque para abrir o voo continuam como antes

---

## 57. Despesas: salvamento único, "Pago por" e grupo recorrente (v3.3.72)

> Coberto por teste automatizado (`ExpenseFormSaveAndParticipantsRobolectricTest`, `RecurringParticipantGroupTest`): toques repetidos, falha e nova tentativa, pagador na divisão, padrão de 3 despesas, quebra do padrão, isolamento por viagem e despesas antigas intactas. Os itens abaixo dependem de validação manual em dispositivo.

**Salvar despesa**
- [ ] Tocar várias vezes rápido em "Salvar despesa": uma única despesa aparece na lista
- [ ] Durante a gravação o botão fica indisponível; depois do sucesso a tela volta para Despesas como antes
- [ ] Editar uma despesa e salvar com vários toques: a despesa é atualizada, sem cópia

**Pago por / Dividir entre**
- [ ] Trocar "Pago por" para outra pessoa: ela é marcada em "Dividir entre" e o proprietário continua marcado
- [ ] Escolher como pagador alguém já marcado: nada muda
- [ ] Desmarcar o pagador em "Dividir entre": continua desmarcado e a despesa salva sem ele

**Grupo recorrente**
- [ ] Registrar 3 despesas seguidas com o mesmo grupo (ex.: 5 pessoas): a 4ª abre com essas 5 marcadas
- [ ] Desmarcar/marcar pessoas na 4ª despesa funciona normalmente
- [ ] Registrar uma despesa com outro grupo: a próxima volta a abrir só com o proprietário
- [ ] Em outra viagem, a despesa nova abre só com o proprietário (padrão não vaza entre viagens)
- [ ] As despesas já registradas mantêm seus participantes

**Data de registro na edição (v3.3.73)**
- [ ] Lista de Despesas ordenada por registro: editar uma despesa antiga não a move para o topo
- [ ] Com um grupo recorrente ativo, editar uma despesa antiga de outro grupo não faz a sugestão sumir

---

## 58. Exportar despesas para o Split2U (v3.3.74)

> Coberto por teste automatizado (`Split2UExportBuilderTest`, `Split2UExporterRobolectricTest`): campos do arquivo, soma das partes, pessoas, bloqueios e Intent. Os itens abaixo dependem de aparelho.

- [ ] Viagem sem despesas: o botão não aparece
- [ ] Viagem com despesas em Real: tocar no botão sem o Split2U instalado abre o diálogo "Split2U não encontrado"
- [ ] "Salvar arquivo": o seletor sugere `tripcontrol-split2u-<viagem>-<data>-<hora>.json`; salvar mostra "Arquivo salvo." e o arquivo abre como JSON válido
- [ ] "Compartilhar": abre o seletor de apps com o arquivo anexado (ex.: enviar por e-mail)
- [ ] "Cancelar" fecha sem nada acontecer
- [ ] Viagem com despesas em Real e Dólar: mensagem de moedas misturadas, nada é gerado
- [ ] Viagem com despesas em Peso: mensagem pedindo o código exato da moeda
- [ ] Toques rápidos repetidos no botão geram uma única exportação
- [ ] Com o Split2U instalado (quando ele aceitar o Intent): o botão abre o Split2U direto na importação

---

## 59. Portão de embarque (v3.3.75)

> Coberto por teste automatizado (`GateRefreshRobolectricTest`, `FlightLookupParsingRobolectricTest`, `FlightSaveFlowRobolectricTest`): regras de portão, textos, horários dos alarmes, gravação de "N/A". Os itens abaixo dependem de aparelho.

- [ ] Atualizar do 3.3.74 com voos cadastrados: o app abre normalmente e os voos antigos mostram Portão "N/A" em Detalhes do Voo
- [ ] Novo voo: Assento e Portão lado a lado, mesma largura; Número do voo e Buscar voo na linha de cima
- [ ] Detalhes do Voo: Número do voo na metade esquerda; Assento e Portão dividindo a metade direita
- [ ] Buscar voo com portão já divulgado: o campo Portão é preenchido; sem portão: "N/A"
- [ ] Digitar/alterar o Portão à mão e salvar: o valor aparece em Detalhes do Voo e ao editar de novo
- [ ] Salvar com o Portão vazio: grava "N/A"
- [ ] Voo nacional cadastrado para daqui ~1h10: "Embarque aberto" chega 50 min antes, no horário de sempre, com o portão da API (ou sem número se a API não tiver)
- [ ] Após o "Embarque aberto", o cadastro do voo mostra o portão atualizado
- [ ] "Embarque encerrando" chega 30 min antes; mostra o portão só se ele mudou desde o "Embarque aberto"
- [ ] Modo avião antes do horário: os alertas chegam normalmente, sem o portão novo
- [ ] Excluir o voo antes do embarque: nenhuma das notificações nem consultas acontece

---

## 60. Portão de embarque inativado (v3.3.76)

> Substitui os itens da seção 59 enquanto o portão estiver desligado (`GateFeature.ENABLED = false`). Coberto por `GateRefreshRobolectricTest` (estado desligado) e `FlightAlarmSchedulingRobolectricTest` (4 alarmes por voo).

- [ ] Atualizar da 3.3.75: o app abre normalmente e os voos continuam lá
- [ ] Novo voo / Editar voo: Número do voo | Assento | Buscar voo na mesma linha, sem campo Portão
- [ ] Detalhes do Voo: Número do voo | Assento, sem Portão
- [ ] "Embarque aberto" chega no horário de sempre com "Dirija-se ao portão." (sem número)
- [ ] "Embarque encerrando" chega no horário de sempre com "Embarque encerrando. Corra!"

---

## Resultado Final

```
Data:          _______________
Versão:        _______________
Total de itens validados:  ___ / ___
Falhas encontradas [!]:    ___
Status da release:         [ ] APROVADA   [ ] REPROVADA
Assinado por:  _______________
```

---

*TEST CHECKLIST — Trip Control — última reescrita completa v3.1.1 (2026-08-31); seção 37 e cabeçalho reverificados contra o código-fonte em 2026-09-20 (v3.3.14, `versionCode` 118)*
