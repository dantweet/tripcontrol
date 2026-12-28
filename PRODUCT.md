# PRODUCT — Trip Control

> Documentação funcional de produto. Versão **3.3.14** — Setembro 2026 (`versionCode` **118**, confirmado em `app/build.gradle.kts`).
> Atualizado em 2026-08-31 a partir de uma auditoria de segurança + revisão de documentação. As seções abaixo foram escritas incrementalmente até a v2.5.0; a §5.9 (Viajantes) e §5.10 (Despesas e Acertos) documentam os dois módulos adicionados desde então (v3.1.0/v3.1.1). O intervalo de versões entre a v2.5.0 e a v2.9.5 não pôde ser reconstruído nesta atualização (sem registro narrativo disponível) — ver `HANDOFF.md` para a mesma ressalva. Atualizado novamente em 2026-09-07 (v3.1.2): §5.1 (Salas VIP) passou a mencionar a animação ao favoritar — ver `HANDOFF.md` §58 e `CHANGELOG.md` para o detalhe completo dos dois ajustes da v3.1.2. Atualizado novamente em 2026-09-13 (v3.1.4): §5.10 (Despesas e Acertos) passou a mencionar o botão "Ver Acertos" e o estado inativo de Editar/Excluir em despesa fechada — ver `HANDOFF.md` §60 e `CHANGELOG.md` para o detalhe completo. Atualizado novamente em 2026-09-15 (v3.1.5): §5.4 (Voos) passou a mencionar a pesquisa de status do voo e §5.7 (Viagens) o easter egg de dias da viagem — ver `HANDOFF.md` §61 e `CHANGELOG.md` para o detalhe completo. Atualizado novamente em 2026-09-17 (v3.2.0): nova §5.11 (Guia de Viagem), §5.4 (voo de volta com data e mensagem do último dia) e §5.10 ("Gasto por você") — ver `HANDOFF.md` §64 e `CHANGELOG.md` para o detalhe completo. Atualizado novamente em 2026-09-18 (v3.2.1): correção da §5.4 (voo de volta partido agora avança para a próxima viagem, em vez de cair para a mensagem genérica) e §5.11 (Guia de Viagem ganhou Cidade, Telefone, visualização somente leitura e cópia de Nome/Telefone/Endereço) — ver `HANDOFF.md` §65 e `CHANGELOG.md` para o detalhe completo. Atualizado novamente em 2026-09-20 (v3.3.6): notificação "Check-in aberto" passou a abrir a Home (§5.4); §5.10 (Despesas) ganhou o resumo financeiro de 4 valores substituindo "Gasto por você"; §5.7 (Viagens — Hospedagem/Aluguel de Carro/Outro Transporte) ganhou o campo Valor Pago e a integração com Despesas; §5.4 (Voos) ganhou os campos de valor em dinheiro/milhas e a correção do fluxo de edição — ver `HANDOFF.md` §66 e `CHANGELOG.md` para o detalhe completo.
>
> **Atualização desta auditoria (versão 3.3.14, `versionCode` 118):** verificado diretamente contra o código-fonte atual, sem registro narrativo intermediário completo para v3.3.7–v3.3.14 (ver `CHANGELOG.md` para a nota de lacuna correspondente). Confirmado no código e refletido abaixo: (1) §5.7 — o vínculo Valor Pago → Despesas de Hospedagem/Aluguel de Carro/Outro Transporte passou a suportar **atualizar** a despesa vinculada (em vez de sempre criar uma nova) ao reeditar o valor pago, e **excluir a despesa vinculada** junto com o registro de origem (com opção de preservá-la); (2) §5.10 — o resumo financeiro ganhou indicadores visuais de status **✓ (pago) / ! (parcial) / ? (pendente)** em "Devem a você" e "Você deve", puramente visuais (não alteram os valores calculados); (3) `AppDatabase` está na versão de schema **37**; (4) o componente de valor monetário (`MoneyAmountField`) foi unificado e é reaproveitado por todos os campos de Valor Pago do app. Nenhuma outra mudança de comportamento visível ao usuário pôde ser confirmada para este intervalo de versão.

---

## 1. Product Overview

**Trip Control** (renomeado de "Lounge Flight Control" na v2.0.0) é um aplicativo Android pessoal para gestão integrada de viagens: acesso a salas VIP de aeroportos, monitoramento de voos e, desde a v2.0.0, organização completa da viagem — voos, hospedagens, aluguel de carro e outros transportes numa timeline única. O app consolida, em um único lugar, os benefícios de múltiplos cartões de crédito e programas de fidelidade, elimina a incerteza sobre qual cartão usar em qual sala e entrega alertas inteligentes ligados diretamente ao voo do usuário.

O produto é offline-first: todos os dados vivem primariamente no dispositivo do usuário, sem cadastro obrigatório. Duas conexões de rede opcionais existem: a busca de dados de voo (via backend Cloud Run próprio, que protege a chave da API de terceiros) e o backup na nuvem via Google Drive (login opcional, dados continuam funcionando 100% offline sem ele).

**Plataforma:** Android (mínimo Android 8.0 / API 26)
**Compatível com:**
- Android 8.0 (API 26) ou superior
- Target Android 16 (API 36) — em conformidade com a política atual do Google Play para publicação

**Idiomas:** Português (Brasil), English (US) e Español — seleção manual com persistência em DataStore. Em Configurações → Idioma e Região, o botão "Salvar" aplica idioma, formato de data e formato de hora imediatamente, sem precisar fechar e reabrir o app (v3.1.3)
**Versão atual:** 3.3.14 (versionCode 118)

> **Identidade:** o app se chamava "Lounge Flight Control" até a v1.5.x. Renomeado para **Trip Control** na v2.0.0 porque deixou de ser exclusivamente sobre voos e salas VIP — o módulo Minhas Viagens (seção 5.7) passou a gerenciar a viagem inteira. `applicationId` (`com.dantweet.loungeflightcontrol`), assinatura e ficha da Play Store não mudaram — é uma atualização do mesmo app já publicado.

---

## 2. Problem Statement

### O problema que o app resolve

Viajantes frequentes com cartões de crédito premium acumulam benefícios de acesso a salas VIP de aeroportos — mas o ecossistema desses benefícios é fragmentado, confuso e propenso a erros:

**Fragmentação de programas.** Um mesmo viajante pode ter acesso a salas VIP via Bradesco Lounge (titular do cartão Bradesco), Priority Pass (via Amex Platinum), Lounge Key (via cartão Visa Infinite) e Dragon Pass (via outro programa). Cada programa tem regras, cotas e salas cobertas diferentes.

**Incerteza no ponto de uso.** Na porta da sala VIP, o viajante não sabe ao certo: "qual dos meus cartões ainda tem cota? Essa sala aceita Priority Pass ou só Bradesco?" O resultado é constrangimento, rejeição ou uso desnecessário de um cartão com saldo esgotado.

**Controle de cotas manual e frágil.** Programas do tipo "4 visitas por ano" exigem controle manual do usuário. Sem um registro, o viajante perde a conta de quantas visitas já usou — e descobre o problema na porta da sala, no momento menos oportuno.

**Alertas de voo genéricos e desconectados.** Aplicativos de rastreamento de voos enviam notificações padronizadas que não consideram o tempo de check-in específico de cada companhia aérea ou se o voo é doméstico ou internacional. Um voo Azul abre check-in 72h antes; um voo American Airlines, 24h. Isso é criticamente diferente.

**Perda de informação sobre a sala no dia do voo.** O viajante não lembra o portão próximo à sala, o horário de funcionamento ou como chegar. Essa informação está espalhada em e-mails, apps de companhias e sites diferentes.

---

## 3. Value Proposition

### Para o viajante frequente com cartões premium

> "Saber exatamente qual cartão usar em qual sala, quantas visitas ainda tenho, e receber o alerta certo na hora certa — tudo no meu celular, sem depender de nenhum servidor."

**O Trip Control entrega três pilares de valor:**

**1. Clareza no acesso**
O app calcula, em tempo real, se o usuário tem cobertura para cada sala cadastrada, considerando todos os seus cartões e programas simultaneamente. Na tela de detalhe da sala, o usuário vê exatamente qual cartão (ou programa) dá acesso e quantas visitas restam — sem precisar consultar o site do banco.

**2. Controle de cotas**
Cada utilização é registrada com data, sala, acompanhantes e programa usado. O saldo restante é recalculado automaticamente a cada acesso à tela, sempre baseado no período de vigência real do benefício (ex: visitas válidas de jan a dez do ano corrente).

**3. Alertas inteligentes ligados ao voo**
Quando o usuário cadastra um voo, o app agenda automaticamente 4 alertas calibrados: check-in (baseado na janela específica da companhia aérea), hora de sair para o aeroporto (3h nacional / 4h internacional), embarque aberto e embarque encerrando. O usuário não precisa fazer nada depois de cadastrar o voo.

---

## 4. Target Users

O Trip Control é desenvolvido por e para um perfil específico de viajante:

**Perfil primário: Executivo ou viajante premium brasileiro**

- Viaja com frequência, ao menos uma vez por mês
- Possui 2 ou mais cartões de crédito com benefícios de sala VIP
- Usa ao menos um dos programas: Bradesco Lounge, Priority Pass, Lounge Key, Dragon Pass
- Voa principalmente por companhias brasileiras (Azul, Gol, LATAM) com ocasionais voos internacionais
- Tem dificuldade de rastrear cotas e benefícios espalhados em diferentes bancos
- Quer autonomia — não quer depender de atendimento bancário para saber seu saldo de acessos

**Conhecimento técnico esperado:** Intermediário — sabe usar apps de gestão financeira, agenda voos pelo celular, mas não precisa entender como o app funciona por dentro.

**Contexto de uso principal:**
- No aeroporto, segundos antes de entrar na sala: "Ainda tenho cota?"
- Em casa, ao comprar a passagem: cadastrar o voo e esquecer os alertas
- Na tela de check-in: receber a notificação no momento exato

---

## 5. Core Modules

O app é organizado em 7 módulos funcionais com entrada própria na navegação, mais o **Perfil do Viajante** (seção 5.8) — uma tela de estatísticas acessível a partir do módulo Viagens, sem entrada própria na bottom navigation — e, desde a v3.1.0, **Viajantes** (seção 5.9) e **Despesas e Acertos** (seção 5.10), ambos acessíveis a partir da tela de uma viagem específica, também sem entrada própria na bottom navigation. Bottom navigation atual (reordenada em melhoria pós-v2.0.0): **Início, Viagens, Voos, Salas, Cartões** (Configurações é acessada pelo ícone de engrenagem no cabeçalho da Home, não fica mais na bottom nav). O módulo antes chamado "Minhas Viagens" foi renomeado para **"Viagens"** em todos os textos visíveis ao usuário (título da tela, AppBar, bottom nav, estados vazios) — rota técnica e identificadores de código não mudaram.

---

### 5.1 Módulo: Salas VIP

**O que é:** Catálogo pessoal de salas VIP que o usuário frequenta ou pretende frequentar.

**O que o usuário pode fazer:**
- Cadastrar qualquer sala VIP de qualquer aeroporto do mundo
- Registrar: nome, aeroporto (código IATA), cidade, país, terminal, portão próximo, horários, localização detalhada dentro do aeroporto, regras de acesso, política de acompanhantes, notas pessoais
- Avaliar a sala de 0 a 5 estrelas
- Marcar como favorita (tela de detalhe: tocar na estrela dispara uma animação de "pop" + partículas — v3.1.2)
- Cadastrar quais programas de acesso a sala aceita (ex: só Priority Pass e Dragon Pass)
- **Reportar erro (v4.1.0):** nas salas padrão, o botão de bandeira ao lado de Editar abre o aplicativo de e-mail para `tripcontrol@dantweet.com.br`, com o assunto "Erro na sala: <nome> [<id>]". O usuário escreve e envia pelo próprio aplicativo; nada é enviado sozinho. Não aparece em sala criada pelo usuário.
- Registrar amenidades disponíveis: Wi-Fi, alimentação, bar, chuveiro, área silenciosa, café, business center, área infantil (v3.3.83)

**O que o app calcula automaticamente:**
- Se o usuário tem cobertura para a sala, com base nos cartões e benefícios cadastrados
- Qual(is) cartão(ões) específicos dão acesso, e quantas visitas restam em cada um

**Listagem e navegação:**
- Filtros: Todas / Favoritas / por programa — os chips de programa não são mais uma lista fixa (melhoria v2.2.2): são gerados dinamicamente a partir dos programas que o próprio usuário tem cadastrados, em ordem alfabética, atualizando automaticamente ao criar/editar/excluir um programa
- Busca em tempo real por nome da sala, código IATA, cidade, estado e país, sem depender de acentos nem de maiúsculas (v4.0.3: "belem" acha Belém, "portugal" acha Lisboa e Porto)
- A HomeScreen exibe as salas favoritas com badge "Acesso" quando há cobertura ativa
- "Salas VIP para o próximo voo" (Home) e o filtro "Próximo voo" mostram só as salas acessíveis do **aeroporto de partida** do próximo voo, na categoria do voo (Nacional/Internacional); passam para o voo seguinte sozinhos após a decolagem (v3.3.84)

**Dados pré-cadastrados (seed):** conjunto de salas brasileiras pré-instaladas via assets JSON, cobrindo aeroportos como BSB, GRU, CGH, VCP, GIG, SDU, CNF e outros — prontas para uso imediato sem cadastro manual. O catálogo cresce a cada versão do seed (275 salas desde a v4.1.0, com 11 novas no Brasil — BRT Cuiabá, BRT Confins Sala Terra, Break Curitiba, Blue Lounge Noronha, duas AMAE em Florianópolis, Admirals Club e Star Alliance no Galeão, Visa Infinite Privilege em GRU, Emerald em Foz do Iguaçu e BRT Viracopos; 264 salas em 179 aeroportos desde a v4.0.0, com o catálogo auditado: as 127 anteriores revisadas — horários, localização, terminal, comodidades e programas; 15 W Premium voltaram a aceitar Priority Pass — e 137 novas, 37 no Brasil e 100 no exterior; na v3.3.84 as W Premium Lounge passaram a aceitar só Dragon Pass, mais Amex nas 4 que já aceitavam; a v3.3.83 que incluiu Nubank Ultravioleta, Casa BB e Pedra Preta no T3 de GRU, Inter Lounge em FOR, W Premium Congonhas, Harmony no SDU, Zenith em São José do Rio Preto e Amaní em Salvador).

---

### 5.2 Módulo: Cartões de Crédito

**O que é:** Registro dos cartões de crédito do usuário que possuem benefícios de sala VIP.

**O que o usuário cadastra:**
- Nome do cartão (ex: "Bradesco Infinite")
- Banco emissor (ex: "Bradesco")
- Bandeira: Visa, Mastercard, Amex, Elo, Hipercard ou campo livre
- Últimos 4 dígitos (para identificação visual)
- Gradiente de cor personalizado (cor de início e cor de fim) + cor de destaque
- Observações livres

**Benefícios por programa:** Para cada cartão, o usuário cadastra os benefícios de sala VIP que ele oferece. Cada benefício é vinculado a um programa de acesso (ex: Priority Pass) e pode ser de dois tipos:

| Tipo | Comportamento |
|------|--------------|
| **LIMITADO** | Quantidade máxima de visitas por período + data de validade do benefício |
| **ILIMITADO** | Sem controle de cota; acesso sempre disponível enquanto o benefício estiver ativo |

**Saldo calculado em tempo real:** Para benefícios LIMITADO, o app conta automaticamente quantas utilizações foram registradas no histórico dentro do período de vigência do benefício e calcula o saldo restante. Esse saldo é exibido com indicadores visuais (dots) tanto na listagem de cartões quanto na tela de detalhe de cada sala. Se o cartão tiver qualquer benefício ILIMITADO ativo, ele é exibido como ilimitado — independentemente de ter benefícios LIMITADO esgotados.

**Ordem da lista (v3.3.70; personalizável desde a v3.3.77):** o usuário define a ordem dos cartões pressionando e segurando um cartão e arrastando-o para a nova posição; a ordem fica gravada no banco e vai junto no backup. Vale só para a tela Cartões — as listas de escolha de cartão das outras telas seguem pela data de cadastro. Enquanto nada é arrastado (e em backups antigos), os cartões aparecem do mais recente para o mais antigo, pela data original de cadastro. Editar um cartão não muda sua posição e um cartão novo entra no topo.

**Exclusão de cartão (v3.3.70):** excluir um cartão remove permanentemente os benefícios dele, mas **preserva o histórico de utilizações**. Cada utilização guarda o nome do cartão, o banco emissor, os quatro últimos dígitos e o nome do benefício (programa) usado, então o Histórico continua identificando o cartão mesmo depois de excluído. O diálogo de confirmação informa exatamente isso. Remover apenas um programa na edição do cartão continua apagando o histórico daquele programa, com aviso próprio.

**Lista de salas por cartão:** ao expandir um cartão, a lista de salas acessíveis exibe até 5 itens. Um botão "Ver todas as salas" aparece quando há mais de 5, expandindo a lista completa.

**Visual:** Cada cartão é renderizado como um cartão físico com gradiente, bandeira e número mascarado. O texto (nome, número) muda automaticamente para preto ou branco dependendo da luminância do gradiente — garantindo legibilidade em qualquer cor.

---

### 5.3 Módulo: Programas de Acesso

**O que é:** Configuração dos programas de fidelidade e acesso a salas VIP que o usuário possui.

**O que é um programa:** Um programa de acesso é a "moeda" com que o usuário entra em uma sala VIP. Os programas conectam duas pontas: os cartões (que concedem o benefício) e as salas (que aceitam o programa).

**O que o usuário cadastra:**
- Nome completo do programa (ex: "Priority Pass")
- Sigla curta — sugerida automaticamente a partir das iniciais do nome (até 3 letras) ao digitar, mas totalmente editável em seguida; uma vez editada manualmente, não há limite de tamanho ou caixa imposto pelo formulário
- Observações (opcional)
- **Não há seletor de cor no formulário** — a cor do programa (`colorHex`) é sempre fixada no valor padrão (`#4A94D0`) na criação e não pode ser alterada pelo usuário; a tabela abaixo reflete os valores de seed, não uma cor "cadastrada"

**Programas pré-cadastrados:**

| Programa | Sigla | Cor (seed) |
|----------|-------|-----|
| Bradesco Lounge | BL | Vermelho `#CC0000` |
| Priority Pass | PP | Azul `#1B4F8A` |
| Lounge Key | LK | Cinza escuro `#3A3A3A` |
| Dragon Pass | DP | Azul marinho `#1A1A2E` |
| BRB Lounge | BRB | Preto `#000000` |
| Nubank Lounge (v3.3.83) | NU | Roxo `#820AD1` |
| Inter (v3.3.83) | IN | Laranja `#FF7A00` |
| Banco do Brasil (v3.3.83) | BB | Amarelo `#F9DD16` |
| Itaú (v3.3.83) | IT | Laranja `#EC7000` |

**Regra de exclusão:** um programa pré-cadastrado (seed) nunca pode ser excluído, independentemente de ter benefícios vinculados — a lista não exibe nem o ícone de excluir para esses. Para programas criados pelo próprio usuário, a exclusão é bloqueada apenas se houver benefícios de cartão vinculados a ele.

**Uso nos chips:** os chips coloridos de programa aparecem em toda a interface (detalhe da sala, cartões, formulário de registro de utilização) usando a cor do programa — que, como descrito acima, é sempre a cor padrão para programas novos, já que não é editável pelo usuário.

---

### 5.4 Módulo: Voos

**O que é:** Agenda pessoal de voos futuros com alertas automáticos de check-in e embarque.

**Por que este módulo existe:** O módulo de Voos transforma o app de "consulta de salas" para "assistente de viagem completo". O usuário não precisa mais lembrar de abrir o site da companhia para saber quando o check-in abre, ou calcular manualmente quantas horas antes precisará estar no aeroporto.

#### Cadastro de voo

O usuário preenche um formulário em **tela completa** (desde uma melhoria pós-v2.1.0 — antes era um bottom sheet) com os seguintes campos, nesta ordem:

| Campo | Tipo | Obrigatório | Comportamento |
|-------|------|------------|---------------|
| Companhia aérea | Seletor | Sim | Lista todas as companhias cadastradas; determina o prefixo IATA no campo de número |
| Data do voo | DatePicker | Sim | Aceita qualquer data, incluindo passadas (v2.0.0 — necessário para registrar voos já realizados e vinculá-los a uma viagem em Minhas Viagens) |
| Localizador | Texto livre | Não | Código de reserva (PNR); máx. 8 caracteres; convertido para maiúsculas automaticamente. Quando preenchido, é exibido também no card "Próximo Voo" da HomeScreen |
| Valor pago em dinheiro (v3.3.6; integrado a Despesas na v3.3.47 para voos vinculados a uma viagem) | Monetário | Não | Logo abaixo do Localizador, à esquerda; mesmo componente/moeda usado em Despesas |
| Valor pago em milhas (v3.3.6) | Numérico inteiro | Não | Ao lado do valor em dinheiro; só dígitos, sem símbolo de moeda; independente do valor em dinheiro — a combinação preenchida indica como a passagem foi paga |
| Número do voo | Texto numérico | **Não** | Prefixo IATA fixo no campo (ex: "LA "); usuário digita apenas o sufixo (ex: "3285"); campo opcional — ao deixar em branco, `flightNumber` é salvo como `""` |
| Assento (v2.3.4) | Texto livre | Não | Máx. 6 caracteres; teclado em maiúsculas; aceita letras e números (ex: 6C, 12A, 21F, 14ABC, EXIT); carregado automaticamente ao editar um voo existente. Desde a v4.0.0 fica na mesma linha de Número do voo, Portão e Buscar voo |
| Portão (v3.3.75; oculto na v3.3.76; religado na v4.0.0) | Só leitura | Não | Na mesma linha de Número do voo, Assento e Buscar voo. Começa em branco e não é digitado: é preenchido só pelas consultas automáticas 1 minuto antes de "Hora do aeroporto" e de "Embarque aberto" (ver abaixo). Desde a v4.0.3, "Buscar voo" também traz o portão quando o voo está perto da partida (menos de 3 h no nacional, 4 h no internacional) e ainda não decolou. Desde a v4.0.4, a consulta do portão espera 1,5 s depois da busca normal e tenta de novo uma vez se o serviço de dados de voo recusar por excesso de consultas (erro 429); as consultas das notificações também tentam de novo. Voos antigos gravados com `N/A` aparecem em branco |
| Origem | IATA ou cidade | Sim | Busca contra uma base de **6.086 aeroportos** (OpenFlights + exclusivos do Trip Control, `airports_tripcontrol.json`, desde a v2.3.0) por código IATA ou nome de cidade, accent-insensitive; ao sair do campo com um IATA válido digitado, a lista de sugestões dá lugar a um único card confirmando o aeroporto selecionado |
| Destino | IATA ou cidade | Sim | Mesma lógica de origem |
| Horário de partida | TimePicker | Sim | Formato HH:mm; Material 3 TimePicker |
| Horário de chegada | TimePicker | Não | Formato HH:mm; preenchido automaticamente pelo lookup quando disponível, editável manualmente; voos cadastrados antes desse campo existir ficam sem esse dado (`null`) |
| Tipo de voo | Seletor | Sim | IDA / VOLTA / CONEXÃO |
| Nacional / Internacional | Toggle | Sim | Auto-preenchido pelo lookup; editável pelo usuário |

#### Busca de dados do voo (API Lookup) — manual, via backend próprio (v1.5+)

Quando companhia, data e número do voo estão preenchidos, o botão **"Buscar voo"** aparece inline ao lado do campo de número. Ao tocar, o app busca os dados restantes através de um backend Cloud Run próprio — que por sua vez consulta a API de terceiros (RapidAPI/AeroDataBox) mantendo a chave protegida no servidor, nunca no aplicativo. Não há disparo automático — a busca é sempre uma ação explícita do usuário (decisão de produto v1.2: manual-only).

O lookup preenche automaticamente: origem (IATA), destino (IATA), horário de partida local e flag nacional/internacional (calculado comparando o código de país do aeroporto de origem com o de destino).

Se o lookup falhar ou retornar sem resultado, o usuário preenche os campos manualmente — o app nunca bloqueia o cadastro por falha de API.

#### Alertas automáticos — como funcionam

Ao salvar um voo, o app agenda 4 notificações Android usando o `AlarmManager`. Os horários são calculados a partir do horário de decolagem, com tempos diferentes para voos domésticos e internacionais:

| Alerta | Doméstico | Internacional | O que diz |
|--------|-----------|--------------|-----------|
| Check-in aberto | Janela específica da companhia | Janela específica da companhia | "O check-in do voo {companhia} {número} ({origem}→{destino}) abriu. Faça agora!" |
| Hora do aeroporto | 3 horas antes | 4 horas antes | Título "Hora de ir para o aeroporto • {número}". Com portão (v4.0.3): "Seu voo para {Cidade} ({SIGLA}) sai do Portão {portão} às {HHh ou HHhMM}."; sem portão: "Seu voo para {Cidade} ({SIGLA}) sai às {HHh}." |
| Embarque aberto | 50 minutos antes | 80 minutos antes | Título "Embarque aberto • {número}". Mesmo corpo de "Hora do aeroporto" (v4.0.3) |
| Embarque encerrando | 30 minutos antes | 50 minutos antes | Título "Embarque encerrando • {número}". Mesmo corpo, com " Corra!" no fim (v4.0.3); usa o portão salvo |

**Destino nas notificações (v4.0.3):** cidade da tabela de cidades do app, sem o complemento do aeroporto (CGH → "São Paulo (CGH)"); fora da tabela, a cidade da base de aeroportos (em inglês); sem nenhuma, só a sigla.

**Som e vibração (v4.0.2):** as notificações de voo (check-in, hora do aeroporto, embarque aberto e embarque encerrando) saem no canal "Alertas de Voo", com o som de avião do app e vibração. O modo do celular manda: normal toca e vibra, vibrar só vibra, silencioso ou Não perturbe não toca nem vibra. O usuário pode trocar som e vibração do canal nas configurações de notificação do Android.

**Portão de embarque (v4.0.0):** o portão vem da FlightAware AeroAPI, consultada pelo servidor Cloud Run (`backend/flight-api/`) só quando o app pede (`/flight?withGate=1`); a chave fica no Secret Manager. O app consulta 1 minuto antes de "Hora do aeroporto" e de novo 1 minuto antes de "Embarque aberto" — no máximo 2 consultas da FlightAware por voo. Se vier um portão diferente do salvo, ele é gravado no voo e os alertas seguintes passam a usá-lo; "Embarque encerrando" não consulta e usa o portão salvo. Os horários dos alertas não mudam; se a consulta falhar, o alerta sai com o que já se sabe. (Histórico: v3.3.75 consultava antes dos dois alertas de embarque, pela AeroDataBox; desligado na v3.3.76 porque ela não informa o portão de voos que saem do Brasil.)

**Janelas de check-in por companhia:**

| Companhia | Doméstico | Internacional |
|-----------|-----------|--------------|
| Azul (AD) | 72h | 72h |
| Gol (G3) | 48h | 48h |
| LATAM (LA) | 48h | 48h |
| Air France (AF) | 30h | 30h |
| American Airlines (AA) | 24h | 24h |
| Copa Airlines (CM) | 24h | 24h |
| TAP Air Portugal (TP) | 36h | 36h |

Alertas que já passaram (momento de decolagem já no passado) são descartados silenciosamente — o app não gera notificações retroativas.

Tocar em qualquer notificação abre o app diretamente na aba de Voos.

#### Gestão da lista de voos

- **"Voos Ativos" é a visão operacional**: a lista exibe apenas voos ativos — **regra unificada desde a v2.4.4** (`FlightEntity.isActive()`, fonte única usada também pelo card "Próximo Voo" e por "Vincular voo existente"): data ≥ hoje **e** não removido manualmente **e** ainda não decolado. Antes da v2.4.4, um voo só saía da lista na virada do dia; agora ele some imediatamente ao decolar, sem esperar a próxima alteração no banco (a tela reavalia essa regra a cada 30s). Um voo passado some da listagem, mas **não é mais apagado do banco** (mudança da v2.0.0) — ele continua existindo e aparece normalmente na timeline da viagem em Viagens, se estiver vinculado a uma. O título exibido na tela mudou de "Meus Voos" para "Meus Voos Ativos" e depois para **"Voos Ativos"** (melhorias pós-v2.0.0 — só o título da tela — o rótulo "Voos" na bottom nav nunca mudou). Excluir um voo vinculado a uma viagem também não apaga mais o registro (melhoria pós-v2.0.0) — ver §5.7.
- **Botão de Check-in oculto na última hora antes da partida (v2.4.1):** nos cards de voo (Home e "Voos Ativos"), o botão que abre o check-in da companhia deixa de ser exibido a partir de 1h antes do horário de partida — nesse ponto o check-in online normalmente já fechou.
- **"Próximo Voo" avança automaticamente (v2.4.1):** o card de destaque da Home passa para o próximo voo assim que o atual decola, sem precisar fechar e reabrir o app.
- **Notificações com deep link mais preciso (v2.4.1):** tocar numa notificação de voo agora abre a Timeline da viagem à qual esse voo está vinculado (em vez de sempre abrir a aba Voos); voos sem viagem vinculada abrem a Home.
- Cada voo pode ser editado (reabre o formulário preenchido) ou excluído
- Ao editar ou excluir, os alarmes anteriores são cancelados e novos são agendados (ou cancelados, no caso de exclusão)
- Se o usuário reiniciar o dispositivo ou atualizar o app, todos os alarmes são reescalonados automaticamente
- **Reconciliação de alarmes a cada abertura do app (v2.3.7):** além de reagendar no boot/atualização, o app agora também re-verifica e reagenda (de forma silenciosa, sem qualquer ação do usuário) os alarmes de todos os voos ativos e viagens futuras toda vez que é aberto — proteção adicional contra um alarme que o sistema operacional tenha descartado silenciosamente por outro motivo (otimização de bateria do fabricante, alteração na permissão de alarme exato, etc.), sem depender de o usuário editar o item manualmente para restaurá-lo.
- **Editar um voo vinculado a uma viagem preserva o vínculo (correção v2.3.6):** antes da v2.3.6, editar um voo que já pertencia a uma viagem apagava silenciosamente essa associação, exigindo vincular novamente. Hospedagem, aluguel de veículo e outros transportes nunca tiveram esse problema — só a edição de voo foi afetada, e já está corrigida.
- **Editar um voo já não pergunta sobre conexão/ida/volta (correção v3.3.6):** o popup "Salvar e adicionar Volta/Conexão" só aparece ao cadastrar um voo **novo**. Editando um voo já existente, "Salvar" salva as alterações e sai diretamente.
- **Cards reversíveis / flip 3D (v2.3.5, refinado na v2.3.6):** todos os cards de "Voos Ativos" (cada um com seu próprio layout de sempre, com botões de editar/excluir) viram de frente para verso ao toque, com uma animação de ~380ms com curva suave. O verso mostra a viagem vinculada ao voo (nome, destino), horário de partida → chegada (lado a lado, para o verso ter a mesma altura da frente), período no formato DD/MM/AAAA → DD/MM/AAAA e assento (quando informado), com o portão na mesma linha do lado oposto (v4.0.1: ícone de porta + "Portão 5", só quando há portão gravado) — informações que já existiam no app, nada novo é cadastrado. Todas as linhas do verso são sempre exibidas (mesmo sem dado, a linha permanece vazia) para que a altura do card nunca varie entre voos. O estado nunca é lembrado: sair da tela, trocar de aba ou reabrir o app sempre volta todos os cards para a frente. O mesmo efeito de flip existe também no card "Próximo Voo" da Home (ver abaixo) — mas os dois cards permanecem visualmente independentes, cada tela com o layout de card que lhe é próprio.
  - **Verso (v4.0.3):** 5 linhas — viagem e local numa linha ("Férias · São Paulo, SP, Brasil", ou "Sem viagem vinculada" em cinza claro); cidade de origem → destino; partida à esquerda e chegada à direita (v4.0.4), com "+1" na chegada quando ela tem hora menor que a partida (sem chegada, a direita fica vazia); início da viagem à esquerda e fim à direita (v4.0.4; sem viagem, só a data do voo); assento e portão. Linhas longas cortam com reticências, e a altura é a mesma em todo voo.
- **Pesquisa de status do voo no Google (desde a v3.1.5):** cada card de "Voos Ativos" ganhou um terceiro botão (lupa), ao lado de editar/excluir, que abre uma busca do Google já pronta para aquele voo (companhia + número separados, origem, destino e data — ex.: "flight status G3 1794 BSB POA 2026-09-14"). É só um atalho para uma pesquisa externa, sem nenhuma integração própria de status de voo.
- **Visualização separada da edição (v3.3.29; layout espelhando o formulário desde a v3.3.30; ícone trocado na v3.3.43):** o ícone de lápis (edição direta) foi removido do card — no lugar, um ícone abre uma nova tela **somente leitura** com todos os dados cadastrados do voo (reaproveitando os mesmos dados já carregados em "Voos Ativos", sem nenhuma consulta nova ao banco). Esse ícone era um olho até a v3.3.42; **desde a v3.3.43** é `info_outline`, para não ser confundido com o olho de mostrar/ocultar valores de Despesas — ação, destino e comportamento continuam exatamente os mesmos. Desde a v3.3.30, essa tela usa o MESMO layout/estrutura do formulário de Adicionar/Editar Voo (mesmos campos, cards, cores e espaçamentos — companhia, data/localizador, número do voo/assento, valor pago em dinheiro/milhas, rota com identificação do aeroporto, horários, Nacional/Internacional, Ida/Volta/Conexão), em vez de uma lista simples de texto; todo campo permanece somente leitura (nenhum teclado, seletor ou dropdown abre). Na parte inferior, um botão "Editar Voo" (mesma identidade visual de "Salvar Voo") encaminha para o formulário de edição já existente — a edição em si não mudou, só deixou de ser o toque direto no card. Ordem dos ícones do card, da esquerda para a direita: **Info** (visualizar) → **Lupa** (status do voo, inalterada) → **Lixeira** (excluir, inalterada).
- **Data do voo de volta pré-preenchida (desde a v3.2.0):** no fluxo "Salvar e Adicionar Volta", quando o voo salvo está associado a uma viagem, o novo formulário de volta já vem com a data preenchida com a data final da viagem. Sem viagem associada, a data continua em branco.
- **Voo de volta e a mensagem do último dia (desde a v3.2.0, corrigido na v3.2.1):** na Home, no último dia de uma viagem em andamento, o card "Informações" mostra "Hoje é seu último dia em [Cidade, UF]. É hora de dar tchau!" (desde a v3.1.2). Quando há um voo de tipo Volta vinculado a essa viagem, a viagem deixa de contar como em andamento exatamente no horário de partida desse voo — mesmo efeito de quando o dia vira: o card passa a mostrar a próxima viagem futura (se houver) ou some (se não houver). Sem voo de volta vinculado, a mensagem continua visível até a virada do dia, como antes. "Salas VIP para o próximo voo" (ver §5.1) acompanha essa troca automaticamente, já que o voo de volta deixa de ser o próximo voo ativo nesse momento.

---

### 5.5 Módulo: Histórico de Utilizações

**O que é:** Registro cronológico de todas as visitas a salas VIP realizadas pelo usuário.

**O que o usuário registra** (wizard de 4 etapas):
1. Qual sala VIP visitou
2. Qual benefício/programa utilizou (limitado às opções com saldo disponível; programas exibidos por nome completo, ex: "Priority Pass")
3. Titular + quantos acompanhantes levou (label explícito para evitar ambiguidade na contagem)
4. Confirmação com resumo

**Regra de acompanhantes:** O número máximo de acompanhantes que pode ser registrado em uma visita é igual ao saldo restante do benefício menos 1 (o próprio titular). Exemplo: se restam 3 visitas e o titular usa 1, pode registrar até 2 acompanhantes.

**Uso do histórico:** Os registros alimentam diretamente o cálculo de saldo dos benefícios. Toda utilização registrada reduz o saldo visível nos cartões e nas telas de detalhe de sala.

**Histórico de cartões excluídos (v3.3.70):** as utilizações de um cartão excluído permanecem no Histórico, identificadas pelo nome do cartão e pelos quatro últimos dígitos gravados no próprio registro, com o nome do programa utilizado.

---

### 5.6 Módulo: Configurações e Backup

**Configurações do usuário:**
- Nome do usuário (exibido como inicial no avatar da HomeScreen)
- **Tema (Configurações → Aparência, v2.2.2):** três opções — Claro, Escuro ou Seguir o sistema — com seleção manual e persistência imediata. Substituiu o Dark Mode fixo da v1.1.2. **Primeira instalação:** o app sempre inicia em Tema Escuro, independentemente do tema do sistema operacional; "Seguir o sistema" continua disponível e pode ser escolhido a qualquer momento; instalações que já tinham uma preferência salva não são afetadas por essa mudança.
- Cor de destaque (v3.3.51, paleta reformulada): 8 opções — Fogo (`#FD7A22`), Jaspe (`#DE0000`), Petróleo (`#4A94D0`, padrão), Esmeralda (`#046A38`), Ametista (`#820AD1`), Prata (`#C0C0C0`), Ouro (`#C4974A`) e Diamante (`#B9F2FF`). Os esquemas anteriores Azul Céu, Cereja Latam e Laranja Gol foram descontinuados; uma preferência salva ou um backup antigo com um deles cai automaticamente para o padrão Petróleo.
- Acesso a Programas de Acesso (gerenciamento centralizado)
- **Cadastros (v3.3.65: agora logo após Aparência):** Programas de Acesso, Configurações de Voos e **Pessoas** (Cadastro Global de Pessoas, §5.9)

**Orientação de tela fixa (v3.3.22):** o app é travado em orientação retrato em todas as telas — nunca gira para paisagem, mesmo com a rotação automática do aparelho ativada.

**Seção Sobre (reorganizada na v3.3.52):** 3 blocos fixos, nesta ordem — **Licenças de código aberto**, **Estatísticas para nerds** e o bloco informativo (nome do app, versão instalada, copyright). Os dois primeiros são navegáveis diretamente (toque simples, sem gesto escondido); o terceiro é só informativo. O antigo Easter Egg de 7 toques nesse bloco (que em algum momento não documentado passou a abrir uma tela de créditos, substituindo a animação de decolagem descrita em versões anteriores deste documento) foi **removido por completo** — nenhum gesto oculto abre nada a partir daqui.

**Licenças de código aberto:** tela convencional (tema claro/escuro e cor de destaque normais, sem identidade visual própria) com nome do app, versão instalada, e as seções Bibliotecas e tecnologias (Kotlin, AndroidX, Jetpack Compose, Room, Hilt, Lottie, Android Image Cropper, kotlinx.serialization, Google Play Services — todas Apache 2.0 ou Termos Google), Fontes de dados (IBGE e GeoNames.org — CC BY 4.0; OpenFlights — Open Database) e APIs e serviços (AeroDataBox API). Aviso legal e copyright ao final.

**Estatísticas para nerds:** tela técnica, só números e rótulos (sem gráficos), com fatos sobre o app e sua infraestrutura local — nunca sobre as viagens/voos/despesas/Salas VIP do usuário (isso é o Perfil do Viajante, seção 5.8). Seções: Aplicativo (Version Name/Code, SDK mínimo/alvo), Banco de dados (versão do schema Room, tamanho do arquivo local, entidades declaradas vs. tabelas reais), Migrações (quantidade definida no código do app — não quantas já rodaram neste aparelho específico), Armazenamento (espaço total ocupado pelos dados do app no dispositivo), Dados embarcados (aeroportos, cidades e Salas VIP do catálogo fixo que vem com o app), Backup (versão do formato e data do último backup em nuvem) e Ambiente (versão do Android, nível de API, fabricante/modelo do aparelho).

**Easter egg "FlightRunner" (Voos — v3.3.22):** tocar 7 vezes consecutivas no ícone de Voos da barra de navegação inferior (mesmo gatilho já usado desde antes da v2.4.4) abre o minigame FlightRunner em tela cheia — desviar de aviões, balões, helicópteros e bandos de pássaros tocando/arrastando lateralmente, até colidir; toque na tela após "GAME OVER" reinicia. O jogo substitui a antiga animação `PlaneLaunchAnimation` disparada por esse mesmo gatilho (o componente continua no projeto, apenas inativo). Pressionar Voltar fecha o jogo a qualquer momento. O recorde (High Score) do jogo participa do backup local e em nuvem junto com o restante dos dados do app — é o único dado do minigame salvo.

**Saída do app (v2.4.4/v2.4.5):** pressionar o Back do sistema estando na tela Início (raiz da navegação, sem nada para voltar) exige dois toques dentro de ~2s para sair — o primeiro não tem efeito visível (sem toast/diálogo); o segundo dispara a mesma animação do avião da splash (revertida/espelhada) e fecha o app. Em qualquer outra tela, o Back continua com seu comportamento normal de navegação (volta uma tela).

**Configurações de Voos (tela separada, acessível a partir de Configurações > "Companhias aéreas e notificações de voos" — reativada em melhoria pós-v2.1.0):**
- Lista de companhias aéreas: adicionar, editar antecedência de check-in/link de check-in, reordenar (▲▼)
- Companhias padrão (seed): nome e código IATA somente leitura, sem opção de exclusão — apenas antecedência de check-in e link são editáveis
- Companhias criadas pelo usuário: totalmente editáveis e excluíveis; ao excluir uma companhia usada em voos existentes, um aviso informa quantos voos serão afetados (eles continuam funcionando, só passam a exibir o código IATA em vez do nome)
- **Nota:** a seleção de provider de API e a configuração de chave de API pessoal foram removidas desta tela numa melhoria pós-v2.1.0 — a API de busca de voos passou a ser gerenciada exclusivamente pelo desenvolvedor, sem nenhuma configuração exposta ao usuário.

**Tela de Configurações → bloco único "Backup" (reorganizado na v2.3.4):** até a v2.3.3 a tela tinha dois blocos separados, "Dados" e "Nuvem". A partir da v2.3.4 os dois foram unificados em um único bloco **"Backup"**, sem título intermediário separando local de nuvem, na ordem: Backup Local → Importar Backup Local → Conectado como (conta Google) → Backup na Nuvem → Restaurar Backup da Nuvem → Sair da Conta Google. Apenas a organização visual e os nomes dos itens mudaram — nenhum comportamento foi alterado.
- **Ícones corrigidos (v3.3.37):** "Backup Local" e "Backup em Nuvem" (na tela Configurações) trocavam seus ícones por engano — Backup Local mostrava uma nuvem e Backup em Nuvem mostrava pessoas. Agora Backup Local usa um ícone de armazenamento local e Backup em Nuvem usa o ícone de nuvem já padrão no app — só o símbolo mudou.

**Backup e restauração:**
- Exportação e importação de todos os dados em formato JSON
- Seleção granular por seção: o usuário escolhe exatamente o que exportar ou importar
- **11 categorias (desde a v3.3.67)**: Configurações e Preferências, Salas VIP, Cartões, Programas de Acesso, Histórico de Utilizações, Voos, Companhias Aéreas, **Viagens**, **Pessoas**, **Despesas e Acertos** e **Guia de Viagem** (antes eram 8: "Viagens" agrupava pessoas, despesas e guia, e "Configurações e Preferências" se chamava "Configurações Gerais"). Backup local e em nuvem usam exatamente as mesmas categorias e o mesmo conteúdo.
- **Configurações e Preferências** inclui nome, tema (Claro, Escuro ou Seguir o sistema), cor, idioma, formatos de data/hora, recorde do minigame, preferências de backup automático semanal e do Modo Viagem, filtros da lista de Salas VIP e "ocultar valores" de Despesas. Conta Google, e-mail, tokens e dados técnicos internos nunca entram no backup.
- **Cada categoria é restaurada sem apagar as outras**: restaurar Viagens mantém as despesas das viagens que continuam existindo, restaurar Pessoas mantém quem ainda está em alguma viagem, e o Guia é independente.
- **Dependências:** Histórico de Utilizações exige Cartões, Programas de Acesso e Salas VIP; Despesas e Acertos exige Viagens. O diálogo avisa ("Requer: …") e seleciona automaticamente o que for necessário.
- **Importar mostra só o que o arquivo contém** — backups antigos continuam restauráveis: neles, pessoas, despesas e guia ficam disponíveis como categorias próprias quando o arquivo as continha.

**Backup na Nuvem (Google Drive) — v1.2+, múltiplos backups desde v1.5:**
- Login com conta Google direto nas Configurações (bloco "Backup", item "Conectado como"/"Entrar com Google")
- **Verificação de backup no primeiro login (v3.3.36):** ao fazer esse login pela primeira vez (transição de não-conectado para conectado) e existir ao menos um backup na conta, o app pergunta se deseja restaurar o mais recente — mesma pergunta e mecanismo já usados no onboarding (ver §7, Fluxo 1). Sem backup, ou escolhendo não restaurar, a tela de Backup na Nuvem continua funcionando normalmente, sem nenhuma mensagem extra.
- **Múltiplos backups**: cada envio para a nuvem cria um arquivo novo (nomeado com data/hora); os **10 mais recentes NÃO travados** são mantidos automaticamente (aumentado de 3 para 7 na v2.2.2, e de 7 para 10 e com a ressalva "não travados" na v3.3.23 — ver Lock abaixo), mais antigos são excluídos
- **Lock (v3.3.23)**: cada backup pode ser marcado como travado na tela "Gerenciar backups em nuvem" — um backup travado nunca é removido pelo ciclo de retenção automática (não conta para o limite de 10), só por exclusão manual explícita
- **Excluir todos os backups (v3.3.42)**: botão no rodapé de "Gerenciar backups em nuvem" que exclui, de uma vez, todos os backups **não travados** da conta — pede confirmação antes (quantos serão excluídos, que a ação não pode ser desfeita) e nunca toca nos backups travados (permanecem intactos, sem qualquer alteração de metadados). Desabilitado quando não há nenhum backup elegível. **Desde a v3.3.43**, a exclusão mostra um anel de progresso circular centralizado na tela enquanto está em andamento (cor de destaque atual do usuário), bloqueando qualquer outra ação sobre os backups até terminar.
- **Identificação da origem (v3.3.32)**: cada backup registra, no momento em que é disparado, se foi **Automático**, **Manual** ("Backup na Nuvem") ou **Modo Viagem** — exibido como terceira linha ("[ícone] Automático"/"Manual"/"Modo Viagem") em cada card de "Gerenciar backups em nuvem", junto com data/hora e tamanho/aparelho. A origem é persistida como metadado do próprio arquivo no Google Drive (mesmo mecanismo já usado para o modelo do aparelho e o Lock), nunca inferida depois por horário ou conteúdo. Backups criados antes desta versão mostram "Não identificada" e continuam funcionando normalmente para restaurar, excluir, travar e para o ciclo de retenção.
- **Restauração unificada na tela "Gerenciar backups em nuvem" (v3.3.23)**: a antiga opção separada "Restaurar Backup da Nuvem" (com seu próprio picker) foi removida da tela principal de Backup em Nuvem — cada backup listado em "Gerenciar backups em nuvem" agora tem sua própria ação **Restaurar** (ao lado de Lock e Excluir), que restaura exatamente aquele arquivo, sem precisar escolher de uma lista à parte
- **Confirmação padronizada (v2.2.2)**: a restauração pela nuvem usa o mesmo diálogo de confirmação da importação local — informa que os dados atuais serão substituídos, que a ação é destrutiva e irreversível, e lista as categorias que serão restauradas
- **Indicador de progresso próprio (correção v2.1.0)**: enquanto uma restauração está em andamento, o próprio botão Restaurar (hoje na linha do backup, dentro de "Gerenciar backups em nuvem") mostra um indicador de progresso — antes, esse feedback aparecia por engano no botão "Backup na Nuvem", que ficava parado e sem indicação nenhuma durante a restauração
- **Proteção de dados**: se o app estiver com o banco local vazio (ex: logo após reinstalação) e já existir um backup válido na nuvem, o backup automático não sobrescreve o backup bom por um vazio
- **Backup automático — agendamento diário único (v2.2.3)**: qualquer alteração persistida (voos, cartões, benefícios, salas, histórico, viagens, configurações) marca a sincronização como pendente, mas o envio automático só acontece **uma vez por dia, às 13:09 (ou depois)**, e só se houver alterações pendentes desde o último backup. Os gatilhos anteriores (5 minutos de inatividade, envio ao segundo plano) foram removidos nessa versão para simplificar o comportamento a um único horário previsível — o backup manual ("Backup na Nuvem") continua disponível a qualquer momento, independente do agendamento. Desde a v2.3.11, a checagem diária roda via `WorkManager` (a cada 6h) além de ao abrir o app — o backup automático não depende mais do app estar aberto ou do processo permanecer vivo; se o app ficar dias fechado, o backup pendente ainda acontece no horário programado, sem passar de um upload por dia
- Offline ou sem login: a operação do usuário nunca é bloqueada; o backup fica pendente e é reenviado quando a conexão volta ou na próxima abertura do app
- **Status visível (corrigido na v3.3.37):** "Sincronizado" / "Backup pendente" / "Erro na sincronização" + data/hora do último backup + conta conectada. "Sincronizado" enquanto o último backup tiver no máximo 7 dias; "Backup pendente" a partir de mais de 7 dias — calculado a partir da data/hora real e persistida do último backup, nunca a partir de quando o app foi aberto/fechado ou de um indicador interno de "alteração local ainda não enviada". Restaurar um backup atualiza "Último backup" para a data/hora daquele próprio backup.
- **Feedback visual durante o envio (melhoria pós-v2.0.0)**: ao tocar em "Backup na Nuvem", a linha mostra imediatamente um indicador de progresso e o texto "Enviando backup…", com o botão desabilitado até o backup terminar (sucesso ou erro) — impede iniciar um segundo backup em paralelo
- Os arquivos ficam na pasta de dados do aplicativo no Google Drive (invisível ao usuário no Drive, não consome organização de pastas)
- Formato `BackupData v6` (v2.0.0 — antes v5): importação de Salas aplica sobrescritas do usuário (`LoungeOverride`) sobre o seed base — personalizações sobrevivem à re-instalação do seed

**Backup no Modo Viagem (v3.3.22, debounce de 30s desde a v3.3.24):** nova opção em Configurações → Backup em Nuvem, ativada por padrão. Quando ativada, salvar uma despesa cujo período de viagem inclui a data de hoje agenda automaticamente um backup completo na nuvem, sem o usuário precisar tocar em "Backup na Nuvem" manualmente. A despesa é sempre salva e a tela liberada IMEDIATAMENTE — o backup em si só é enviado 30 segundos depois, e cada nova despesa salva dentro dessa janela reinicia a contagem, agrupando várias despesas seguidas em um único backup (nunca um por despesa). É melhor esforço — nunca bloqueia o salvamento da despesa nem exibe erro caso o usuário esteja offline ou desconectado do Google Drive. Independente do Backup Automático Semanal (agendamento diário/periódico já existente), que continua funcionando sem alteração.

**Backup local (JSON):**
- Exportação e importação de todos os dados em formato JSON, via os itens "Backup Local" e "Importar Backup Local" (renomeados na v2.3.4; antes "Exportar Backup"/"Importar Backup" — mesmo comportamento)
- Nomenclatura automática do arquivo com data e escopo: `tripcontrol-backup-2026-07-22-ALL.json` (v2.0.0 — renomeado de `lfc-bkp-*`; backups antigos com o nome anterior continuam podendo ser importados normalmente)

**Atualização do app:**
- Verificação de nova versão via Google Play In-App Update (fluxo Flexible) — não obrigatória, o usuário pode adiar e continuar usando o app normalmente

---

### 5.7 Módulo: Viagens (v2.0.0 — "Minhas Viagens" até a renomeação pós-lançamento)

**O que é:** Um agrupador cronológico ("Viagem") que reúne tudo relacionado a uma viagem específica — voos, hospedagens, aluguel de carro e outros transportes — numa única timeline. É o módulo que transformou o app de "assistente de voos e salas" em "assistente de viagem completo". O nome exibido ao usuário foi encurtado de "Minhas Viagens" para **"Viagens"** numa melhoria pós-v2.0.0 (título da tela, AppBar, bottom nav, estados vazios); a rota e os identificadores técnicos continuam `travels`/`Travel*`.

**Indicador na Home (melhoria pós-v2.0.0):** o painel de indicadores da tela inicial — que já mostrava Cartões, Salas e Voos — ganhou um 4º card "Viagens" com a quantidade total de viagens cadastradas, no mesmo estilo visual dos demais. Tocar nele abre a aba Viagens.

**O que o usuário cadastra ao criar uma viagem:**
- Nome da viagem (opcional — ex: "Férias no México")
- **Cidade/Estado de destino** (obrigatória) e **País** (opcional) — campos renomeados numa melhoria pós-v2.0.0 (antes "Cidade de destino"/"Estado/País"); o campo País vem **pré-preenchido com "Brasil"** ao criar uma viagem nova (texto livre, sem lista fechada — o usuário pode apagar e digitar qualquer outro país), e ao editar uma viagem existente o valor salvo é mantido normalmente, sem forçar o padrão.
  - **Cidade efetivamente obrigatória para salvar (v3.3.29):** o botão Salvar fica desabilitado (com uma mensagem explicando o motivo) enquanto nenhuma cidade tiver sido selecionada — a principal ou qualquer destino adicional, usando exclusivamente o `CitySelector`/autocomplete já existente, nunca texto livre. Antes dessa versão era possível salvar uma viagem sem nenhuma cidade.
- **Destinos adicionais** (melhoria pós-v2.1.2, opcional): botão "+ DESTINO" logo abaixo do destino principal permite adicionar quantos destinos extras forem necessários, cada um com sua própria cidade e estado/país — ambos com o mesmo componente de autocomplete do destino principal (melhoria pós-v2.2.0: o campo País/Estado também ganhou autocomplete, seguindo exatamente o padrão já usado no campo Cidade; sugestões de Cidade e de País nunca se misturam, cada campo usa sua própria base de valores já cadastrados) — pré-preenchido com "Brasil", editável. Útil para viagens com mais de uma cidade. O destino principal continua funcionando exatamente como antes; os destinos extras podem ser removidos individualmente a qualquer momento.
- Data inicial e data final (obrigatórias; selecionadas num único seletor de intervalo — melhoria pós-v2.1.2, antes eram dois seletores independentes — a final não pode ser anterior à inicial e tocar em qualquer uma das duas datas já preenchidas reabre o intervalo para ajustar ambas)
- Descrição livre (opcional) — exibida também no cabeçalho da tela de detalhe (ver abaixo)
- **Categorias** (melhoria pós-v2.0.0, opcional, logo abaixo da Descrição): Amigos, Casal, **Família** (adicionada em melhoria pós-v2.1.2), Lazer, Sozinho, Trabalho — seleção múltipla livre (nenhuma, uma ou todas), sem limite de quantidade, usando o mesmo componente visual de tag do campo "Tipo de trecho" dos voos (Ida/Volta/Conexão). As tags quebram para novas linhas automaticamente quando não cabem — nunca aparece rolagem horizontal nem tags encolhidas.

**Busca (v2.3.2):** campo de busca por nome/cidade de destino no topo da lista. Quando a busca encontra resultados apenas na seção "Viagens anteriores", essa seção se expande automaticamente para exibi-los; ao limpar a busca, a seção volta ao estado (expandida ou recolhida) em que estava antes de o usuário começar a buscar.

**Notificação "Prepare as malas" (v2.3.2):** disparada automaticamente **7 dias antes** da data de início de cada viagem, às **13:09** no horário local do dispositivo, lembrando o usuário de preparar as malas. Tocar na notificação abre diretamente a Timeline da viagem correspondente. É agendada ao criar a viagem e reagendada ao editar a data inicial; cancelada automaticamente ao excluir a viagem. Não é agendada se, no momento do cadastro/edição, a viagem já tiver menos de 7 dias de antecedência.

**Duplicar viagem como modelo para uma nova viagem (v3.3.29; menu recentralizado na v3.3.30):** pressão longa num card da lista de Viagens abre a opção "Duplicar" centralizada na tela (sobre um fundo semitransparente, desde a v3.3.30 — antes aparecia deslocada para a direita do card), que reabre a própria tela de cadastro (não uma tela separada), pré-preenchida com dados da viagem original: nome (com o prefixo "Cópia de - "), todos os destinos (cidade/estado/país, usando o mesmo `CitySelector`), descrição, categorias e a lista de viajantes (mesma composição). As **datas ficam sempre em branco** — a duplicação é um modelo para uma viagem nova, não uma cópia pronta, então o usuário preenche as novas datas manualmente. Nenhum registro operacional é copiado (voos, timeline, hospedagens, aluguéis de carro, outros transportes, despesas, guia de viagem) — a nova viagem começa sempre sem eles. A viagem original nunca é alterada, e a nova viagem só é efetivamente criada (com um ID próprio, independente) quando o usuário toca em Salvar — fechar a tela sem salvar não cria nada.

**Lista de viagens (reorganizada em melhoria pós-v2.0.0):** dividida em duas seções, sem alterar o layout do card — só a ordenação/agrupamento e o tamanho da fonte do nome (discretamente menor, mesmo peso/cor/alinhamento de antes). A primeira seção (sem título) traz as viagens futuras ou em andamento, sempre visível, ordenadas pela data de início mais próxima primeiro. Quando existe ao menos uma viagem já concluída (data final anterior a hoje), aparece uma segunda seção **"Viagens anteriores"**, com as viagens concluídas agrupadas por ano (melhoria pós-v2.1.2), da mais recente para a mais antiga, e dentro de cada ano ordenadas pela data de término mais recente primeiro. Cada ano aparece como um cabeçalho clicável (ícone de seta indicando o estado) e **inicia sempre recolhido** — expandir um ano recolhe automaticamente qualquer outro ano que estivesse aberto (melhoria pós-v2.2.0: antes era um único nível "Viagens anteriores" expansível mostrando todos os anos de uma vez; agora cada ano expande/recolhe individualmente, com transição suave), sem lembrar a escolha entre uma abertura da tela e outra. Se não há nenhuma viagem concluída, a seção simplesmente não aparece. Cada card mostra só título, cidade de destino, estado/país e período — sem imagens ou capas, mantendo a interface limpa.

**Destaque visual de viagem em andamento (v3.3.58):** o card de uma viagem cujo período (`data inicial`–`data final`, ambas inclusive) contém a data atual do dispositivo ganha um contorno na cor Accent selecionada nas Configurações — forma, raio, cores de fundo, textos e demais informações do card continuam exatamente iguais aos de qualquer outro card. O destaque é recalculado toda vez que a tela é aberta, nunca precisa de edição manual da viagem.

**Tela de detalhe da viagem:**
- **Cabeçalho** com cidade, período, **observação** (a descrição cadastrada — só aparece quando preenchida, limitada a uma linha com reticências se for mais longa que o espaço disponível) e um indicador por categoria de item — ✈ voos, 🏨 hospedagens, 🚗 aluguéis de carro, 🚌 ônibus, 🚆 trem, ⛴️ embarcação, indicador genérico para transporte tipo "Outro", e um indicador agregado para **Meios Próprios** (qualquer carro/moto/bicicleta/outro próprio, contados juntos) — (e, só se a viagem tiver algum item de um tipo cadastrado antes da remoção da tela de seleção: 🚁 helicóptero, 🚶 a pé, 🐴 a cavalo) — cada um com ícone e contador próprios (nada é agrupado entre categorias diferentes). **Todo indicador só aparece quando sua contagem é maior que zero** (melhoria pós-v2.0.0 — antes voos/hospedagens/carros sempre apareciam mesmo zerados). Quando a viagem tem mais de um destino cadastrado, **todos eles aparecem no cabeçalho** (melhoria pós-v2.2.0 — antes só o primeiro destino era exibido), na ordem em que foram cadastrados, cada um com o mesmo componente visual do destino principal. Logo abaixo, as **categorias** selecionadas no cadastro aparecem como tags (mesmo visual do formulário); a seção inteira some quando nenhuma categoria foi escolhida.
- **Timeline** como elemento principal: todos os itens agrupados por dia (cabeçalho do dia inclui o ano, ex.: "3 FEV. 2027") e ordenados de forma **estritamente cronológica (data e depois hora)** — sem nenhuma regra especial de posicionamento entre tipos de item. Voos aparecem no formato **"Companhia Aérea - Voo 1234"** (ex.: "Azul Linhas Aéreas - Voo AD4572"; melhoria pós-v2.0.0 — nome da companhia em Title Case com acentos preservados, hífen no lugar da vírgula, "Voo" com V maiúsculo), com uma tag discreta indicando o tipo de trecho (Ida/Volta/Conexão) e, quando o horário de chegada estiver preenchido, a faixa "partida → chegada" em vez de só o horário de partida. Outros Transportes seguem o mesmo padrão visual dos voos (tag + faixa de horário quando há chegada cadastrada). Hospedagem aparece como duas linhas (check-in / check-out, cada uma com o horário cadastrado, além da cidade/estado quando preenchidos); aluguel de carro também (retirada / devolução). Tocar em qualquer item abre a edição correspondente.
- **Estado vazio:** quando a viagem ainda não tem nenhum item, aparecem 3 botões grandes — Adicionar Transporte, Adicionar Hospedagem, Adicionar Aluguel de Carro. Assim que existe ao menos 1 item, os botões somem e vira um único "+" no topo.

**Adicionando um voo à viagem — duas opções, sem duplicar dados:**
- **Novo voo:** abre o mesmo formulário de cadastro de Voos Ativos. O voo criado é o mesmo registro que aparece em Voos Ativos e na Home — não existe "voo da viagem" como entidade separada.
- **Vincular voo existente:** lista **somente voos ativos** (melhoria pós-v2.0.0 — mesma regra usada em "Voos Ativos": nunca mostra voos já concluídos/expirados) e associa o voo escolhido (inclusive um voo futuro passado a limpo/editado) à viagem, sem duplicar nada.
- **Remover um voo de dentro da viagem (melhoria pós-v2.0.0):** ação separada de excluir em "Voos Ativos" — desfaz só o vínculo daquele voo com aquela viagem específica. O cadastro do voo e o vínculo com outras viagens não são afetados. Ver "Voos passados" abaixo para o comportamento inverso (excluir em Voos Ativos).

**Outros transportes:** Ônibus, Trem, Embarcação ou **Outro** (nessa ordem no seletor; "Outro" adicionado em melhoria pós-v2.0.0, com indicador próprio no cabeçalho) — companhia (com autocomplete), origem, destino (ambos com autocomplete de cidade), localizador opcional, data/hora de partida e de chegada, **Valor Pago e Código de Confirmação lado a lado** logo abaixo dos horários (ambos opcionais, desde a v3.3.6 — não aparecem em Meios Próprios), observações livres e tipo de trecho (ida/volta/conexão). ("Carro" foi oferecido brevemente como um 5° tipo aqui numa melhoria v2.2.1 e removido logo em seguida — a ideia de "veículo próprio" foi reformulada como a categoria separada **Meios Próprios**, descrita abaixo. "Helicóptero", "A pé" e "A cavalo" também foram oferecidos por um breve período numa melhoria pós-v2.0.0 e removidos da tela de cadastro logo em seguida — um item já salvo com qualquer um desses tipos continua aparecendo normalmente na timeline e no indicador do cabeçalho, só não é mais possível selecioná-los ao cadastrar ou trocar o tipo de um item.)

**Meios Próprios:** categoria separada de transporte, para quando o usuário se desloca com veículo próprio (não alugado) — Carro, Moto, Bicicleta ou Outro. Reaproveita a mesma tabela de Outros Transportes por baixo (mesmos campos de data/hora/direção), mas **não tem campo de companhia nem localizador** (não fazem sentido para veículo próprio) — em vez disso tem um campo de observações livre. Tem indicador e ícones próprios no cabeçalho e na timeline da viagem, e é **excluído das estatísticas de Outros Transportes no Perfil do Viajante** (ver §5.8), para não misturar as duas naturezas de deslocamento.

**Hospedagem:** tipo — Hotel, Airbnb, **Booking** (desde a v3.3.42), Pousada, Hostel ou **Outro** —, nome, **cidade e estado/país** (melhoria pós-v2.1.2, opcionais, logo abaixo do nome — pré-preenchidos automaticamente com o destino principal da viagem ao adicionar uma nova hospedagem, editáveis), data e **horário** de check-in, data e **horário** de check-out (datas selecionadas num único intervalo, horários obrigatórios, pré-preenchidos com 12:00 e editáveis), **Valor Pago e código de reserva lado a lado** (ambos opcionais — desde a v3.3.6), observações livres opcionais (multilinha — informações do hotel, apartamento, estacionamento, café da manhã, notas pessoais). ("Motel" e "Casa dos outros" foram oferecidos por um breve período numa melhoria pós-v2.0.0 e removidos da tela de cadastro logo em seguida, substituídos por "Outro" — uma hospedagem já salva com um desses dois tipos continua aparecendo normalmente, só não é mais possível selecioná-los ao cadastrar ou trocar o tipo de um item.)

**Aluguel de carro:** agência, data/hora de retirada, data/hora de devolução (intervalo de datas único; horários começam ambos em 12:00 e ficam sincronizados — alterar a retirada atualiza a devolução automaticamente — até o usuário editar a devolução manualmente pela primeira vez, quando os dois campos passam a ser independentes), **Valor Pago e código de confirmação lado a lado** (ambos opcionais — desde a v3.3.6).

**Valor Pago → Despesas (desde a v3.3.6, estendido nas versões seguintes; Voos vinculados a uma viagem incluídos na v3.3.47, revisado na v3.3.48):** ao salvar Hospedagem, Aluguel de Carro ou Outro Transporte com o campo Valor Pago preenchido, o app pergunta se deseja registrar essa despesa em Despesas da Viagem — respondendo Sim, abre "Adicionar despesa" já preenchida (descrição automática, valor, data, pago por você, rateado apenas com o viajante principal, categoria automática — ver abaixo), editável antes de salvar. Cancelar ou responder Não nunca desfaz o registro original.
- **Voos — uma única despesa global por compra (v3.3.48; soma automática do valor corrigida na v3.3.49):** só se aplica a voos **vinculados a uma viagem** — um voo cadastrado/editado pela aba Voos, sem vínculo com nenhuma viagem, nunca recebe essa pergunta. Em vez de uma despesa por trecho, **todos os voos da mesma operação de cadastro (ida, volta e conexões) são representados por, no máximo, uma única despesa**, com descrição automática `Voos Viagem [nome da viagem]` (ou a cidade de destino, se a viagem não tiver nome) e **valor preenchido automaticamente com a soma do Valor em Dinheiro de todos os trechos dessa operação** (trechos sem valor ou zerados contam como zero na soma, mas não impedem a soma dos demais) — o usuário pode ajustar esse valor livremente antes de salvar. A pergunta só aparece depois que o usuário toca em **"Salvar e sair"** (nunca durante "Adicionar Volta"/"Adicionar Conexão", nem a cada trecho salvo), e só se **pelo menos um** dos voos dessa operação tiver Valor em Dinheiro válido e maior que zero — se todos estiverem sem valor ou zerados, nenhuma pergunta aparece e nenhuma despesa é criada. O valor em milhas nunca é usado para essa verificação nem para a soma.
- **Categoria automática (v3.3.35; Voos na v3.3.47):** a despesa criada por esse caminho já vem com a categoria certa pré-selecionada, usando as mesmas categorias existentes do formulário — Hospedagem → categoria "Hospedagem"; Aluguel de Carro e Outro Transporte → categoria "Transporte"; Voos → categoria "Passagens". O usuário pode trocar a categoria livremente antes de salvar. Ao **reeditar** um registro já vinculado (atualização da despesa existente), a categoria que já estava salva na despesa nunca é sobrescrita por essa automação.
- **Reeditar um registro já vinculado:** se o valor for alterado numa edição posterior e o registro já tiver uma despesa vinculada (`linkedExpenseId`), o app oferece **atualizar** essa mesma despesa em vez de criar uma segunda — evitando duplicidade. Se a despesa vinculada tiver sido excluída manualmente em Despesas nesse meio-tempo, o vínculo é tratado como órfão e o app volta a oferecer criar uma despesa nova.
- **Excluir um registro vinculado:** excluir uma Hospedagem, Aluguel de Carro ou Outro Transporte que tenha uma despesa vinculada abre um diálogo com três opções — excluir o registro **e** a despesa vinculada, excluir só o registro (preservando a despesa), ou cancelar. Sem despesa vinculada, a exclusão pede apenas a confirmação simples de sempre. (Esse diálogo de 3 opções não se aplica à exclusão de Voos, fora do escopo da v3.3.47.)

**Datas sugeridas automaticamente:** todo item novo criado a partir da tela da viagem já vem com a data pré-preenchida — voos e outros transportes usam a Data Inicial da viagem; hospedagem usa Data Inicial para o check-in **e** Data Final para o check-out (melhoria pós-v2.0.0 — antes os dois vinham com a Data Inicial), e aluguel de carro usa Data Inicial para a retirada e Data Final para a devolução. O calendário já abre na data sugerida — é só uma sugestão, o usuário altera livremente, e ao editar um item existente as datas já salvas são sempre preservadas.

**Datas restritas ao período da viagem (melhoria pós-v2.1.2):** voos, hospedagens, aluguéis de veículo e outros transportes cadastrados a partir de dentro de uma viagem não podem ter datas fora do período da viagem (antes da data inicial ou depois da data final) — o seletor de data já impede a escolha inválida, e uma mensagem explica o motivo quando aplicável. Fora do contexto de uma viagem (ex.: aba "Voos Ativos"), não há essa restrição.

**Voos passados:** desde a v2.0.0 é possível cadastrar, editar e vincular voos com data no passado — essencial para registrar viagens já realizadas. Ver seção 5.4 sobre a diferença entre "Voos Ativos" (só o que ainda vai acontecer) e "Viagens" (histórico completo, nada é apagado automaticamente).

**Excluir um voo em "Voos Ativos" não apaga o histórico da viagem (melhoria pós-v2.0.0):** se o voo estiver vinculado a alguma viagem, excluir em "Voos Ativos" apenas o remove da lista operacional — ele continua existindo e aparecendo normalmente na timeline de cada viagem à qual está vinculado. Um voo que não está vinculado a nenhuma viagem continua sendo excluído por completo, como antes. "Voos Ativos" é só uma visão operacional; a viagem é a fonte definitiva do histórico.

**Exclusão de uma viagem:**
- Sem voos vinculados: exclusão direta com confirmação simples.
- Com voos vinculados: o app pergunta explicitamente — **"Manter os voos e excluir a viagem"** (apaga a viagem, hospedagens, carros e outros transportes, mas os voos continuam em Meus Voos, só perdem o vínculo) ou **"Excluir tudo"** (apaga também os voos) ou Cancelar.

**Duração da viagem no card (v3.1.5–v3.3.33 como easter egg; permanente no card desde a v3.3.38):** a lista de Viagens mostra, no bloco lateral esquerdo de cada card — mesma linguagem visual do bloco de aeroporto das Salas VIP (gradiente + divisor tracejado) —, a duração fixa da viagem em duas linhas: "X NOITES" (cor de destaque) e "X DIAS" (cinza das informações secundárias, desde a v3.3.39 — antes as duas linhas usavam a cor de destaque) (dias = data final − data inicial + 1; noites = data final − data inicial; ex.: 20/11 a 23/11 = 3 noites, 4 dias). Desde a v3.3.41, o texto segue a regra de singular/plural: 1 NOITE/1 DIA no singular, 0 e 2+ no plural ("0 NOITES", "2 NOITES", "5 DIAS" etc.) — o cálculo em si não muda. Sem nenhuma interação própria. O antigo easter egg (3 toques no nome da viagem, depois migrado para um ícone "ⓘ" no card, com uma animação central transitória) foi removido por completo — a informação agora é permanente e sempre visível.

**Bandeiras dos países no card (desde a v3.3.39; limite ampliado na v3.3.41):** abaixo de "X DIAS", uma ou duas linhas mostram as bandeiras (emoji) dos países da viagem — até 6 países distintos (3 na v3.3.39–v3.3.40). A seleção segue a ordem de cadastro das cidades — destino principal primeiro, depois os destinos extras na ordem adicionada —, nunca repete o mesmo país e ignora qualquer país a partir do sétimo distinto encontrado. Com até 3 bandeiras, tudo cabe numa única linha; a partir de 4, a distribuição passa a ser em 2 linhas: 4 → 2+2, 5 → 3+2, 6 → 3+3 (nunca mais de 2 linhas, nunca mais de 3 bandeiras por linha), cada linha centralizada independentemente dentro do bloco. Puramente informativo, sem nenhuma interação. Cidades cadastradas sem código de país estruturado (antes do seletor de cidade existir) simplesmente não contribuem com bandeira — nunca uma bandeira adivinhada.

**Guia de viagem (desde a v3.2.0):** botão no rodapé da tela de detalhe, logo abaixo de "Despesas", que abre o catálogo pessoal daquela viagem — ver §5.11.

---

### 5.8 Módulo: Perfil do Viajante (v2.2.0)

**Objetivo:** apresentar ao usuário um resumo estatístico e histórico de todas as suas viagens já concluídas — em linguagem natural, não em números soltos, gráficos ou dashboards — usando exclusivamente dados que ele já cadastrou no app. Não é uma tela de configuração nem de cadastro; é somente leitura.

**Localização e acesso:** acessível por um botão dedicado (ícone de pessoa) no topo da tela **Viagens**, ao lado do botão de adicionar viagem. Não tem entrada própria na bottom navigation nem em nenhuma outra tela do app.

**Fluxo de navegação:** Viagens → toca no botão de perfil → abre "Perfil do Viajante" em tela cheia → botão de voltar no topo retorna para Viagens.

**Resumo (topo da tela):** cinco indicadores — Viagens concluídas, Países visitados, Cidades visitadas, Voos realizados e Carros alugados — todos calculados a partir de viagens, voos, hospedagens e aluguéis já **concluídos** (não conta viagens futuras ou em andamento).

**Cards de categoria:** seis cards — Viagens, Destinos, Voos, Hospedagens, Aluguel de veículos e Outros transportes. Cada card, ao expandir, mostra sempre três seções nesta ordem: **Estatísticas**, **Recordes** e **Curiosidades**, todas em frases naturais (ex.: "Você já realizou 82 voos.", "Julho é o mês em que você mais costuma viajar."). Não há tabelas, números isolados nem gráficos em nenhum lugar da tela. Todo substantivo contável nessas frases (viagens, cidades, países, voos, noites, etc.) aplica singular/plural corretamente (melhoria pós-v2.2.0 — ex.: "1 viagem" vs. "27 viagens", "1 país" vs. "3 países"), tanto em português quanto em inglês, usando os recursos nativos de pluralização do Android.

**Companheiros de viagem (v3.3.65; consistência e ranking ajustados na v3.3.67; passou a contar todas as viagens cadastradas na v3.3.68):** um sétimo cartão expansível, no mesmo padrão dos demais, com cinco indicadores calculados a partir das pessoas globais de **todas as viagens cadastradas — já realizadas, em andamento e futuras** (uma viagem futura já cadastrada conta imediatamente; viagens excluídas deixam de existir e não contam): total de companheiros (pessoas diferentes, cada uma contada uma vez), viagens compartilhadas (viagens com pelo menos uma pessoa além do proprietário, cada uma contada uma vez), dias viajando juntos (soma dos dias das viagens compartilhadas, com a mesma contagem inclusiva de "dias fora de casa", incluindo as futuras), companheiro mais frequente (com avatar e número de viagens) e ranking dos cinco mais frequentes. O proprietário nunca entra; pessoas inativas continuam contando; empates dividem a mesma posição e a seguinte é sempre o próximo número (ranking denso: 1º, 2º, 3º, 3º, 4º...), todos os empatados no 1º lugar aparecem como "mais frequente" e o ranking mostra as **cinco primeiras posições distintas** com todos os empatados de cada uma (dez empatados em 4º lugar entram os dez e ainda a 5ª posição). As estatísticas acompanham qualquer mudança nos participantes das viagens e usam o mesmo conjunto de viagens da tela Pessoas, que mostra o total de viagens vinculadas a cada pessoa. As demais categorias do Perfil continuam considerando apenas viagens concluídas. O único critério é a participação na **mesma viagem** — não há estatística de voos compartilhados.

**Comportamento dos cards:** apenas um card fica expandido por vez — abrir outro fecha automaticamente o anterior, com uma transição de altura suave.

**Regras gerais das estatísticas:**
- Toda estatística de comparação ("mais usado", "mais visitado", "mais comum") exige pelo menos 2 ocorrências comparáveis e nunca é exibida em caso de empate — nesses casos, a frase simplesmente não aparece, em vez de arriscar uma informação incorreta ou arbitrária.
- Estatísticas de "recorde" (mais longo, mais caro em dias) aparecem a partir de 1 registro, já que são válidas mesmo com um único item.
- Uma categoria sem nenhum registro (ex.: usuário nunca alugou carro) continua aparecendo na lista de cards, mas mostra uma mensagem de estado vazio em vez de estatísticas.
- Se o usuário ainda não tem nenhuma viagem cadastrada, a tela inteira mostra um estado vazio único, convidando a cadastrar a primeira viagem.
- O cálculo é feito uma única vez ao abrir a tela — não é um painel ao vivo que atualiza sozinho enquanto está aberto.

**Limitações e dependências:**
- Depende exclusivamente de dados já existentes no app — nenhum dado novo é coletado especificamente para o Perfil do Viajante.
- Estatísticas de cidade e país usam o texto livre já cadastrado (destino da viagem, cidade da hospedagem); variações de digitação (ex.: "Rio" vs. "Rio de Janeiro") podem ser contadas como locais diferentes — ver `KNOWN_ISSUES.md` (LIM-010).
- Não existe campo de país do aeroporto no app — estatísticas de voo são sobre cidades/rotas (via código IATA), nunca sobre países visitados por voo.

**Card de curiosidades na Home (v3.3.34):** a seção "Informações" da Home passou a exibir, quando não houver uma mensagem de "déjà vu" (viagem antiga cujo período bate com a data de hoje) para o dia, uma curiosidade sorteada entre as mesmas frases de Estatísticas/Recordes/Curiosidades que o Perfil do Viajante já calcula — nunca as duas juntas. Reaproveita o mesmo cálculo (nenhuma estatística nova, nenhuma regra de empate/dados mínimos diferente); se nenhuma curiosidade válida existir (ex.: usuário sem viagens concluídas), o card simplesmente não aparece. A escolha é feita uma única vez por abertura da Home, para não mudar de frase a cada recomposição. Tocar no card abre o próprio Perfil do Viajante.

---

### 5.9 Módulo: Viajantes (v3.1.0)

**O que é (desde a v3.3.65):** um **Cadastro Global de Pessoas** — cada pessoa é cadastrada uma única vez (só o nome) e pode ser reutilizada em várias viagens. O vínculo de uma pessoa com uma viagem continua sendo o "viajante" da viagem, e é esse vínculo que o módulo de Despesas referencia. Informações complementares ficam no próprio nome ("Rafael Trabalho", "Maria Prima"); não há telefone, e-mail, documento nem foto — o avatar é gerado pelas iniciais: primeira letra do primeiro nome + primeira letra do último nome (se o último estiver entre parênteses, a primeira letra do conteúdo — "Christian (Gedes)" = CG; nome de uma palavra só = uma inicial).

**Padronização do nome:** a primeira letra de cada palavra — e a da palavra logo depois de um parêntese ("Christian (Gedes)") — fica maiúscula e o resto minúsculo; "em, de, do, da, dos, das, e, von, van, del" ficam minúsculas no meio do nome ("Maria da Silva", "Ludwig von Beethoven"). Acentos e espaços são preservados/normalizados e o nome nunca perde acento. Vale para cadastro, edição, migração dos viajantes antigos e para o nome do proprietário vindo de Configurações. Duas pessoas do cadastro não podem ter o mesmo nome (ignorando maiúsculas/minúsculas e espaços).

**O proprietário do app:** é a pessoa global especial do usuário, criada automaticamente, com nome vindo **exclusivamente** de Configurações — aparece como "Nome (Você)" ou apenas "Você" se não houver nome. Está presente e marcado em toda viagem e **nunca pode ser desmarcado, excluído, inativado nem cadastrado manualmente como outra pessoa**. Alterar o nome em Configurações atualiza a pessoa e todos os seus vínculos, sem criar outra pessoa.

**Onde gerenciar:** **Configurações → Cadastros → Pessoas** (o bloco Cadastros fica logo depois de Aparência). Lista as pessoas ativas com avatar, nome e quantidade de viagens; permite adicionar, editar o nome, inativar e, quando a pessoa nunca participou de nenhuma viagem, excluir definitivamente. Pessoas inativas ficam numa seção recolhível ("Inativas") e podem ser reativadas.

**Exclusão × inativação:** quem nunca participou de uma viagem pode ser excluído; quem já participou só pode ser **inativado** (sempre depois de uma confirmação que explica o efeito; "Cancelar" não altera nada) — deixa de aparecer na seleção de novas viagens (e de ser copiado ao duplicar uma viagem), mas continua vinculado às viagens anteriores, nas despesas e nas estatísticas, e pode ser reativado a qualquer momento.

**Adicionar/remover viajantes numa viagem:** na tela de criação/edição da viagem, seção "Viajantes" — o proprietário aparece primeiro, sempre; a lista aparece em ordem alfabética depois do proprietário; as demais pessoas são escolhidas em **Selecionar pessoas** (folha com busca, seleção múltipla, contador, "Cadastrar nova pessoa" e "Gerenciar pessoas") e podem ser removidas da viagem. Nada é gravado até salvar a viagem. Ao voltar de "Gerenciar pessoas", o painel de seleção reabre sozinho com as marcações preservadas e a lista atualizada (v3.3.70); no formulário "Cadastrar nova pessoa", o campo de nome e os botões ficam inteiros acima do teclado. Pessoa inativada enquanto a viagem está sendo editada **permanece** na viagem em edição. Toda viagem tem sempre pelo menos um viajante.

**Migração (v3.3.65):** os viajantes que já existiam foram convertidos automaticamente em pessoas globais; nomes iguais após ignorar maiúsculas/minúsculas e espaços (acentos continuam diferenciando) viram a mesma pessoa. Nenhuma despesa foi alterada.

**Onde aparece:** contagem de viajantes no cabeçalho da tela de detalhe da viagem (junto dos demais indicadores — voos, hospedagens etc.); lista de nomes visível na mesma tela; estatísticas de companheiros no Perfil do Viajante (§5.8).

**Preparação para o módulo de Despesas:** a estrutura de Viajantes existe hoje principalmente para servir de base ao módulo de Despesas e Acertos (§5.10) — cada despesa referencia viajantes desta lista para saber quem pagou e entre quem dividir.

---

### 5.10 Módulo: Despesas e Acertos (v3.1.0/v3.1.1)

**O que é:** dentro de cada viagem, um registro de despesas compartilhadas entre os Viajantes (§5.9), com cálculo automático de quem deve quanto para quem ao final da viagem. Acessível por um botão "Despesas" no rodapé da Timeline da viagem.

**Cadastro de uma despesa:** descrição (com sugestões de despesas já digitadas antes, em qualquer viagem — histórico global de descrições), **categoria** (opcional, chips selecionáveis — desde a v3.3.42: Alimentação, Transporte, Hospedagem, **Passagens**, Compras, Lazer, **Eventos**, Saúde, Outros; desde a v3.3.57 sugerida automaticamente pela descrição, ver abaixo), valor e moeda, data, quem pagou (um único viajante, o proprietário por padrão) e entre quem dividir.

**Categorização automática pela descrição (desde a v3.3.57; lista de palavras-chave bem ampliada na v3.3.58):** enquanto o usuário digita a Descrição, o app tenta reconhecer palavras-chave conhecidas e pré-selecionar a categoria correspondente — cobrindo hoje as 8 categorias com classificação automática (Alimentação, Transporte, Hospedagem, Passagens, Compras, Lazer, Eventos, Saúde), com sinônimos e variações comuns (ex.: "lanche", "remédio", "farmácia", "exame", "hotel", "shopping", "festa" também são reconhecidos, além dos termos originais como "almoço"/"uber"/"show"/"parque"). É uma sugestão 100% local (sem IA ou serviço externo) — se nenhuma palavra-chave for reconhecida, a categoria simplesmente não é alterada. Assim que o usuário toca em qualquer chip de categoria (inclusive para desmarcar), essa escolha manual passa a valer e novas edições na descrição não voltam a mudar a categoria automaticamente, naquele mesmo cadastro/edição. Categorias já salvas em despesas antigas nunca são alteradas só por reabrir e editar a descrição.

**Moedas:** Real (R$), Dólar ($), Peso (₱) ou Euro (€) — sem conversão cambial entre elas em nenhum momento. A moeda padrão de uma despesa nova é definida pelo idioma do app (não pela região do aparelho). Trocar a moeda de uma despesa já criada nunca recalcula os valores, só troca o símbolo.

**Dividir entre — proprietário por padrão (desde a v3.3.57):** ao criar uma nova despesa, apenas o proprietário do app já vem selecionado para o rateio — o usuário marca manualmente quem mais participou, ou toca em "Todos" para incluir todo mundo de uma vez. (Até a v3.3.56, o padrão era começar com todos selecionados.) Se ninguém estiver selecionado, a despesa fica 100% com quem pagou.

**Grupo recorrente da viagem (desde a v3.3.72):** quando as 3 últimas despesas registradas numa viagem foram divididas exatamente entre as mesmas pessoas (pelo menos duas, todas ainda na viagem), a próxima despesa dessa viagem já abre com esse grupo marcado em "Dividir entre", em vez de só o proprietário. É só a seleção inicial: dá para marcar e desmarcar normalmente. Se uma despesa for dividida com outro grupo, a sugestão some até um grupo se repetir 3 vezes seguidas de novo. Cada viagem tem seu próprio padrão, e as despesas já registradas nunca são alteradas.

**"Pago por" entra na divisão (desde a v3.3.72):** ao escolher quem pagou, essa pessoa é marcada automaticamente em "Dividir entre" se ainda não estiver — quem já estava marcado continua. Se a despesa não deve incluir quem pagou, basta desmarcá-lo depois.

**Salvar uma única vez (desde a v3.3.72):** tocar várias vezes seguidas em "Salvar despesa" grava a despesa uma vez só; o botão fica indisponível enquanto a gravação acontece. Se a gravação falhar, o app avisa, mantém tudo o que foi preenchido e permite tentar de novo.

**Divisão Igual ou Personalizada:** com 2 ou mais participantes selecionados, o padrão é dividir o valor igualmente; quando a divisão não é exata em centavos, o centavo restante fica sempre com o proprietário do app. É possível trocar para Personalizada e definir um valor específico por pessoa — a soma tem que bater exatamente com o total da despesa, e o formulário mostra a diferença (com sinal e valor exato) enquanto não bater. Trocar o valor total ou os participantes enquanto em modo Personalizado volta automaticamente para Igual.

**Cards de despesa:** descrição, valor, quem pagou, entre quem foi dividido (nomes completos — ou "Todos", quando o rateio cobre exatamente todos os viajantes da viagem) e data. Tocar abre os detalhes completos, com o valor individual de cada participante; de lá dá para editar ou excluir a despesa.

**Status individual por participante (desde a v3.3.25/v3.3.26):** cada parcela do rateio (`ExpenseShareEntity`) tem seu próprio estado **Pendente**/**Pago** (`isPaid`), independente das demais parcelas — inclusive das de outras despesas. Uma despesa **nunca desaparece** por ter suas parcelas marcadas como pagas: continua visível no histórico de Despesas, com o valor total original, e pode ser aberta a qualquer momento, mesmo depois de 100% quitada.

**Regra do pagador (desde a v3.3.27):** quando a pessoa que pagou a despesa também está entre os participantes do rateio, sua própria parcela já nasce **Paga** automaticamente (ela pagou a despesa inteira, não faz sentido "dever a si mesma") e não oferece a ação "Marcar como pago". Se o pagador **não** estiver selecionado no rateio, ele não é adicionado automaticamente — o rateio continua exatamente como definido pelo usuário.

**Detalhe da despesa (redesenhado na v3.3.27; layout Pago/Pendente unificado na v3.3.28):** cabeçalho com ações de Editar/Excluir (excluir pede confirmação), card principal com descrição/valor/data, seção "Pago por" e a lista de participantes — cada um num card próprio, com nome, valor devido e status Pendente/Pago. Desde a v3.3.28, todos os cards de participante (pagador, pago e pendente) seguem exatamente a mesma estrutura de 2 linhas — o controle de status ("Pago" fixo para o pagador, ou o botão "Pago"/"Marcar como pago" para os demais) fica sempre na mesma posição, sem duplicar o texto "Pago" nem fazer o card pendente crescer mais que o pago. A marcação de pago é **reversível** (tocar num participante já pago volta ele para pendente, para corrigir marcações feitas por engano) — exceto a parcela do próprio pagador, que é sempre Paga (ver regra do pagador acima). A tela é totalmente rolável, com espaço reservado para a barra de navegação do Android, então nenhum participante fica escondido mesmo em despesas com muita gente. Editar/Excluir estão sempre disponíveis, sem qualquer bloqueio por status de pagamento.

**Resumo financeiro na tela de Despesas (desde a v3.3.6, reformulado na v3.3.26/v3.3.27; linha superior reorganizada na v3.3.50):** no topo da tela, um card mostra, por moeda:
- **Linha superior — dois indicadores lado a lado, 50%/50%:** **TOTAL DE DESPESAS** (soma de todas as despesas da viagem, nessa moeda) e **VOCÊ GASTOU** (participação efetivamente atribuída ao usuário principal no rateio — a mesma informação e regra de cálculo da tela "Resumo das Despesas"/"Ver Resumo", soma bruta das parcelas do usuário em todas as despesas, ignorando `isPaid`). "VOCÊ GASTOU" é diferente de "Pago por Você" abaixo: quem paga uma despesa dividida com outros tem "Pago por Você" igual ao valor total pago, mas "VOCÊ GASTOU" mostra só a parte que de fato lhe compete.
- **Linha 2 — Pagamentos** (quem efetivamente pagou, valor bruto da despesa, nunca netado pelo rateio): **Pago por Você** (soma das despesas pagas pelo próprio usuário) e **Pago pelos Outros** (soma das despesas pagas por qualquer outro participante).
- **Linha 3 — Pendências** (somente parcelas do rateio ainda **Pendentes**): **Devem a Você** (parcelas de outros participantes, ainda não pagas, em despesas que o usuário pagou) e **Você Deve** (parcelas do próprio usuário, ainda não pagas, em despesas pagas por outra pessoa). Marcar uma parcela como paga remove seu valor desses dois indicadores; desmarcar a traz de volta.
- **Indicadores de status (✓ / ! / ?):** "Devem a Você" e "Você Deve" mostram, ao lado do valor, um selo **✓** (tudo já pago), **!** (parcialmente pago) ou **?** (nada pago ainda) — puramente visual, derivado do `isPaid` das parcelas envolvidas; nunca altera os valores do resumo.

**Resumo rola junto com a lista (recolhimento progressivo revertido na v3.3.45):** o resumo (card acima + botões Adicionar despesa/Quitar Despesas em Lote/Ver Resumo) é sempre exibido completo — nunca recolhe, reduz de tamanho ou vira uma versão compacta. Ele é o primeiro item da própria lista de despesas, então rola naturalmente junto com os lançamentos: ao rolar para baixo, sai de cena como qualquer conteúdo acima do que está sendo visto; ao voltar ao início, reaparece completo. (A v3.3.44 havia introduzido um recolhimento progressivo que apresentou problemas e foi revertido nesta versão.)

**Seletor de ordenação (desde a v3.3.44; opção "Valor" desde a v3.3.46):** acima da lista de despesas, um seletor permite alternar entre "Mais recentes" (ordem de registro, padrão), "A–Z" (ordem alfabética pela descrição da despesa) e "Valor" — maior para menor ou menor para maior (tocar novamente na opção já selecionada alterna a direção; o rótulo mostra "Valor ↓"/"Valor ↑" conforme a direção ativa). A ordenação por Valor usa o valor monetário efetivo de cada despesa, nunca o texto formatado. Editar uma despesa não muda sua posição em "Mais recentes" (desde a v3.3.73 — antes a edição contava como novo registro). Afeta somente a ordem de exibição dos cards — não altera a ordem de armazenamento nem os valores do resumo.

**Tela "Resumo das Despesas" (substituiu "Ver Acertos" na v3.3.27; título e filtro de exibição ajustados na v3.3.28):** puramente informativa — responde "quanto de cada despesa da viagem compete a cada participante", nunca quem pagou, quem deve ou quem já quitou. Um card por participante da viagem (nunca por despesa, nunca duplicado), somando **todas** as suas parcelas em **todas** as despesas, **ignorando completamente `isPaid`** — marcar/desmarcar uma parcela como paga em Despesas não muda em nada esses totais. Moedas nunca se misturam: um participante com despesas em Real e Dólar mostra os dois totais separados, sem conversão. Tocar num card expande, mostrando as despesas que compõem aquele total (descrição, data, valor) e o total por moeda — a soma dos itens sempre bate com o valor do card. **Desde a v3.3.28**, participantes cujo total calculado é zero em todas as moedas **não aparecem** na lista (o participante continua existindo normalmente na viagem — é só uma questão de apresentação). Não existe "marcar como pago", saldo devedor ou qualquer cálculo líquido nessa tela — isso é responsabilidade exclusiva do detalhe de cada despesa (acima).

**Botão "Quitar Despesas em Lote" (desde a v3.3.28):** na tela Despesas, entre "Adicionar despesa" e "Ver Resumo", abre uma tela com a mesma identidade visual da "Resumo das Despesas" que consolida todas as parcelas **Pendentes** por devedor + credor + moeda — por exemplo, "Andrea deve R$ 200,00 para Daniel" soma todas as parcelas pendentes que Andrea deve a Daniel em Reais, em qualquer despesa da viagem. Cada agrupamento tem seu próprio botão "Marcar como pago", que quita **somente** aquele agrupamento específico — nenhuma outra parcela, despesa, devedor, credor ou moeda é afetado, e as despesas originais permanecem no histórico normalmente. Moedas diferentes nunca formam um único agrupamento.

**Exportar despesas para o Split2U (desde a v3.3.74):** na tela Despesas, abaixo de "Ver Resumo", gera um arquivo com todas as despesas da viagem (pessoas, valores, divisão e o que já foi pago em cada parte) e tenta abri-lo direto no Split2U. Se o Split2U não estiver instalado, o usuário escolhe salvar o arquivo ou compartilhá-lo. Os acertos não vão no arquivo — o Split2U recalcula. Não exporta viagens com despesas em mais de uma moeda nem em "Peso" (o Split2U precisa do código exato da moeda); nesses casos aparece uma mensagem explicando o motivo.

**O que este módulo não faz (por decisão de escopo):** não converte entre moedas, não integra com nenhum meio de pagamento real (PIX, cartão etc.), não otimiza o número de transferências entre os acertos gerados, e não é um cadastro de pessoas reutilizável entre viagens.

---

### 5.11 Módulo: Guia de Viagem (v3.2.0/v3.2.1)

**O que é:** um catálogo pessoal de lugares, estabelecimentos e contatos vinculado a cada viagem específica — restaurante que o usuário gostou, hotel, bar, café, passeio, atração, loja, serviço, pessoa/contato ou qualquer outra referência que valha guardar. Acessível por um botão "Guia de viagem" no rodapé da tela de detalhe da viagem, logo abaixo de "Despesas".

**Cadastro:** Nome (único campo obrigatório, teclado com primeira letra maiúscula), Categoria (opcional — Restaurante, Bar, Café, Hotel, Passeio, Atração, Loja, Serviço, Pessoa/Contato ou Outro, seleção por chip), Endereço (opcional, teclado com primeira letra maiúscula), Cidade (opcional, desde a v3.2.1 — seleção por chip, mesmo padrão da Categoria, mas só com as cidades já cadastradas nessa viagem: destino principal e destinos adicionais), Contato (opcional, texto livre, primeira letra maiúscula), Telefone (opcional, desde a v3.2.1 — campo separado de Contato, teclado numérico) e Observação (opcional, texto livre). Um registro com só o Nome preenchido salva normalmente.

**Visualização e edição (desde a v3.2.1):** tocar num registro já salvo abre uma tela de **visualização, somente leitura** — um botão "Editar" leva ao formulário de edição de sempre. Um registro novo continua abrindo direto no formulário. Na visualização, tocar em **Nome**, **Telefone** ou **Endereço** copia o valor para a área de transferência (Categoria, Cidade, Contato e Observação não têm essa ação). Excluir continua disponível tanto na visualização quanto na edição, no mesmo padrão já usado em outras telas do app (Sala VIP, Cartão).

**Vínculo:** cada registro pertence a uma única viagem — não existe um catálogo global de lugares compartilhado entre viagens diferentes.

**O que este módulo não faz (por decisão de escopo):** não tem mapa, GPS ou integração com Google Maps; não tem avaliações, reservas ou qualquer banco público de lugares; não usa IA nem sincroniza com redes sociais — é só um caderno de referências pessoais.

---

### 5.12 Módulo: Retrospectiva Anual — removido (v3.3.63)

O módulo de Retrospectiva Anual (resumo animado estilo "retrospectiva de ano", com card de entrada na Home e no Perfil do Viajante, cartões de estatísticas, compartilhamento de imagem-resumo e notificação anual de 1º de janeiro) foi **removido por completo do aplicativo na v3.3.63**, a pedido explícito do usuário. Nenhuma parte da experiência descrita nas versões anteriores (v3.3.58 a v3.3.62) continua presente no app — ver `CHANGELOG.md` v3.3.63 para a lista de arquivos excluídos e pontos de integração revertidos.

---

## 6. Business Rules

### Regras de Acesso a Salas

**R1 — Uma sala é "coberta" se:** o usuário possui ao menos um cartão ativo com um benefício (LIMITADO com saldo > 0, ou ILIMITADO) cujo programa está associado à sala. Qualquer um dos cartões satisfazendo essa condição já garante acesso.

**R2 — Saldo de benefício LIMITADO é calculado como:**
`saldo = cota_total - utilizações_no_período`
onde "no período" significa: utilizações com data dentro da vigência do benefício (ex: do início ao fim do ano de validade).

**R3 — Benefício ILIMITADO** nunca tem saldo esgotado. O acesso é sempre disponível enquanto o benefício existir.

**R4 — Acompanhantes consomem cotas** do mesmo benefício do titular. Registrar 1 titular + 2 acompanhantes em um benefício LIMITADO consome 3 unidades do saldo.

**R5 — Número máximo de acompanhantes por visita:**
`max_acompanhantes = saldo_restante - 1`
Se o saldo restante for 1, o usuário pode entrar mas não pode levar acompanhantes.

### Regras de Voos

**R6 — Voo ativo (visível em "Voos Ativos")** é qualquer voo com data ≥ data de hoje **e** não marcado como removido da lista ativa (`hiddenFromActive`, melhoria pós-v2.0.0) — filtro de exibição, não de existência. Desde a v2.0.0, voos com data anterior **não são mais removidos automaticamente**: eles só somem da lista de Voos Ativos, permanecem no banco e continuam aparecendo na timeline de Viagens. **Desde a v3.3.64**, um voo removido da lista ativa também deixa de receber alertas (check-in, aeroporto, embarque) e continua fora da lista mesmo se for editado pela timeline da viagem.

**R7 — Número do voo é opcional** (a partir de v1.1.1). Quando preenchido, é composto por `airlineIata + sufixo` (ex: `"LA" + "3285"` = `"LA3285"`). O IATA é sempre o prefixo no campo de número. Quando o sufixo está em branco, `flightNumber` é salvo como `""` e o lookup automático não é acionado.

**R8 — Localizador é opcional** mas, quando preenchido, é sempre armazenado em maiúsculas e limitado a 8 caracteres.

**R9 — Internacionalidade determina dois comportamentos distintos:**
- Tempo para ir ao aeroporto (3h vs 4h)
- Tempo de embarque aberto (50min vs 80min)
- Tempo de embarque encerrando (30min vs 50min)
A janela de check-in é sempre a janela específica da companhia, independente de nacional/internacional.

**R10 — Alertas de voo são agendados no momento do save** e cancelados automaticamente ao editar ou excluir o voo. Ao editar, novos alertas são gerados com os dados atualizados.

**R11 — Alertas no passado são ignorados.** Se o usuário cadastrar um voo para hoje e a hora do check-in já tiver passado, esse alerta específico não é gerado — os demais continuam normalmente.

**R12 — Reinicialização do dispositivo:** todos os alarmes de voos futuros são reescalonados automaticamente no boot do Android, sem ação do usuário. Desde a v2.3.7, a mesma reconciliação também roda a cada abertura do app, não só no boot. Desde a v2.3.8, uma terceira camada (job periódico via `WorkManager`, a cada 12h) reconcilia os alarmes mesmo que o app fique dias sem ser aberto — a única situação em que nenhuma das três camadas consegue atuar é o app ter sido "Forçado a Parar" pelo usuário nas Configurações do Android, uma restrição do próprio sistema operacional que se resolve sozinha assim que o app é reaberto. Desde a v2.3.9, restaurar um backup (nuvem ou local) também reconcilia os alarmes automaticamente, e excluir uma viagem junto com seus voos vinculados cancela corretamente todos os alertas desses voos (não deixa notificação órfã). O pedido de isenção de otimização de bateria (Home, primeira abertura) é mostrado apenas uma vez desde a v2.3.10 — o app lembra que já perguntou, independentemente da resposta do usuário.

### Regras de Backup

- **Salas padrão na restauração (v3.3.85):** os programas aceitos de uma sala padrão vêm sempre do catálogo do app, nunca do backup; do backup vêm só as personalizações (favorita, avaliação, observações, localização, regras de acesso, acompanhantes, próximo portão).

**R13 — Importação seletiva não apaga dados de seções não selecionadas.** Se o usuário importa apenas "Configurações", os voos, cartões e salas permanecem intocados.

**R14 — Backups antigos (v1–v3)** sem campo `includedSections` são tratados como "todas as seções presentes" na importação, garantindo compatibilidade total com backups de versões anteriores.

**R15 — Restauração de Companhias Aéreas:** se o arquivo importado não contém companhias aéreas (lista vazia), o sistema insere automaticamente as 7 companhias padrão em vez de deixar o banco vazio.

**R16 — Arquivo de backup validado antes de restaurar (v4.0.5).** Arquivo vazio (`{}`), sem `version`, ilegível, acima de 50 MB ou de versão mais nova do app é recusado e nada muda ("Nada foi alterado."). Só são restauradas as seções que existem no arquivo; uma seção ausente não apaga os dados locais dela.

**R17 — Viagens que sumiriam pedem confirmação (v4.0.5).** Se restaurar Viagens apagaria viagens que existem no aparelho e não estão no arquivo, o app lista essas viagens (com o número de despesas de cada uma) e só continua se o usuário confirmar. Vale para backup local e na nuvem. Se uma etapa depois da gravação falhar, o aviso é "restaurado em parte".

**R18 — Privacidade ao exportar (v4.0.5).** Exportar backup avisa que o arquivo traz dados pessoais e de viagem, sem criptografia.

### Regras de Minhas Viagens (v2.0.0)

**R18 — Data final não pode ser anterior à inicial** em nenhum formulário com intervalo de datas (Viagem, Hospedagem, Aluguel de Carro). O calendário da data final bloqueia a seleção de datas anteriores à inicial já escolhida, e o botão Salvar fica desabilitado como reforço caso a combinação ainda fique inconsistente.

**R19 — Um voo vinculado a uma viagem nunca é duplicado.** O vínculo é uma associação (many-to-many); o mesmo registro de voo continua existindo em Meus Voos e na Home. Excluir o vínculo (ou a viagem, mantendo os voos) não apaga o voo.

**R20 — Excluir uma viagem com voos vinculados sempre exige uma decisão explícita** do usuário: manter os voos (perdem só o vínculo) ou excluir tudo. Não há exclusão silenciosa de voos ao excluir uma viagem.

### Regras de Programas

**R16 — Programa não pode ser excluído** se for um dos programas pré-cadastrados (seed) — bloqueio incondicional, sem opção de exclusão na interface. Para programas criados pelo usuário, a exclusão só é bloqueada se existirem benefícios de cartão vinculados a ele; o usuário deve remover os benefícios antes.

**R17 — Sigla do programa** é gerada automaticamente a partir das iniciais do nome, mas pode ser editada. Máximo de 3 caracteres, sempre maiúsculos. Exemplo: "Priority Pass" → "PP".

---

### Outros Aplicativos (v3.3.81; ampliada na v3.3.82)

Em Configurações, "Outros Aplicativos" abre uma lista dos outros apps do desenvolvedor, em ordem alfabética: desconecta, Katuco, Sossego e Split2U. Cada app aparece numa caixinha do mesmo tamanho, com ícone, nome e uma descrição curta. Tocar num app abre a página dele na Play Store.

### Contadores (v3.3.80)

A aba Viagens mostra quantas viagens estão registradas no aparelho. Na Home, os quatro cards (Viagens, Voos, Salas, Cartões) têm o mesmo tamanho, e o de Viagens conta só as viagens ativas — em andamento ou ainda por vir —, como já acontecia com os voos.

### Retrospectiva do ano (v3.3.78)

No dia 1º de janeiro, às 15h, o app avisa que a retrospectiva do ano que terminou está pronta. Ela também fica num card da Home durante todo o mês de janeiro. São até 8 telas em sequência: viagens, países e cidades, voos, salas VIP, a viagem do ano, companhia e o resumo final. A última tela tem um botão para compartilhar uma imagem com o resumo do ano. Tudo é calculado no aparelho, com os dados cadastrados; sem viagem concluída no ano, não há retrospectiva.

---

## 7. Main User Flows

### Fluxo 1: Primeiro acesso ao app

1. App abre com splash screen animada (~1.5s — avião cruzando a tela)
2. **Instalação nova (ou dados do app limpos) — onboarding inicial dedicado (v3.3.31):** tela cheia, em etapas (indicador de progresso no topo), substituindo o antigo card de boas-vindas da Home: **Google** (conectar conta — opcional, "Pular por enquanto") → **Viagem** (reutiliza o cadastro de viagem já existente — opcional) → **Voo** (reutiliza o cadastro de voo já existente; se uma viagem foi criada na etapa anterior, o voo é automaticamente vinculado a ela — opcional) → **Cartão** (reutiliza o cadastro de cartão já existente — opcional) → **"Tudo pronto!"** (oferece conectar o Google de novo, se ainda não conectado) → Home. Qualquer etapa pode ser pulada; uma ação "Encerrar configuração", sempre visível, marca o onboarding como concluído e leva direto à Home sem apagar nada já cadastrado. Fechar o app no meio do onboarding retoma exatamente na mesma etapa ao reabrir. Uma instalação já existente, ao atualizar para esta versão, nunca vê esse onboarding.
   - **Verificação e restauração de backup (v3.3.33; estendida a todos os pontos de primeiro login na v3.3.36):** ao conectar a conta Google com sucesso, o app verifica se existem backups na nuvem; se houver, pergunta "Encontramos backups na sua conta. Deseja restaurar e recuperar seus dados?" (Sim/Não). "Sim" restaura o backup mais recente pelo mecanismo já existente. Se os dados restaurados já tiverem viagem + cartão + voo, o onboarding é encerrado automaticamente (direto para a Home); se faltar algum desses três, o onboarding continua, pulando apenas as etapas cujo dado já foi recuperado. "Não", nenhum backup encontrado, ou qualquer falha na verificação/restauração: o fluxo segue normalmente, sem mensagem de erro. Essa verificação acontece nos três pontos em que o usuário pode fazer seu primeiro login Google: na própria primeira etapa do onboarding, ao conectar pelo botão da etapa final "Tudo pronto!" (se tiver pulado a primeira etapa), e no primeiro login feito pelas Configurações (tela "Backup na Nuvem") — os três reaproveitam a mesma pergunta e o mesmo mecanismo de restauração; reconectar depois de "Sair da Conta Google", ou abrir uma tela já conectado, nunca repete a pergunta.
3. Android 13+: solicitação de permissão de notificação (via dialog do sistema)
4. HomeScreen exibe: card "Próximo Voo" (preenchido se um voo foi cadastrado no onboarding) ou vazio, 4 stats (Cartões/Salas/Voos/Viagens), e — independentemente do onboarding acima — o card contextual de sugestão `HomeOnboardingState` (inalterado: aponta para o próximo cadastro vazio entre Cartão → Voo → Viagem → Hospedagem, 5 ações rápidas)
5. Usuário vai para Configurações → define seu nome → nome aparece como inicial no avatar
6. Usuário navega para Salas → vê salas pré-cadastradas → toca em uma → vê detalhe

### Fluxo 2: Cadastrar cartão com benefício

1. Cartões → "+" → formulário de novo cartão
2. Preenche: nome do cartão, banco, bandeira, últimos 4 dígitos, cores do gradiente
3. Salva → cartão aparece na lista com visual de cartão físico
4. Toca no cartão → expande → "Adicionar benefício"
5. Seleciona programa (ex: Priority Pass), define tipo (LIMITADO), quantidade (4 visitas/ano), validade (31/12/2026)
6. Salva → benefício aparece no cartão com contagem "4 restantes"

### Fluxo 3: Verificar acesso a uma sala

1. Salas → toca em "Plaza Premium Lounge — GRU"
2. App exibe: informações da sala + programas aceitos
3. Seção "Seu Acesso": mostra cartões com cobertura ativa e saldo disponível — cada cartão identificado por nome, banco emissor e quatro últimos dígitos (ex.: "Elo Diners Bradesco**2926", desde a v3.3.70; nomes longos quebram linha e os dígitos ficam sempre visíveis)
4. Se não tiver cobertura: seção mostra "Sem acesso disponível"
5. HomeScreen: sala favorita exibe badge "Acesso" quando há cobertura ativa

### Fluxo 4: Registrar uma utilização

1. Salas → sala → botão "Registrar Visita" (ou Histórico → "+" → selecionar sala)
2. Etapa 1 — Sala: pré-selecionada se entrou pelo detalhe
3. Etapa 2 — Benefício: lista apenas benefícios com saldo disponível para essa sala
4. Etapa 3 — Acompanhantes: seletor de 0 até `saldo - 1`
5. Etapa 4 — Confirmação: resumo completo → "Confirmar"
6. Saldo é atualizado imediatamente em todos os cartões e salas

### Fluxo 5: Cadastrar um voo

1. Home → "Adicionar voo" (atalho rápido) ou aba Voos → "+"
2. Bottom sheet abre com formulário
3. Seleciona companhia (ex: LATAM) → prefixo "LA " aparece no campo de número
4. Seleciona data via DatePicker (hoje ou futuro)
5. Opcionalmente digita o localizador (ex: "ABC123")
6. Digita o sufixo do número do voo (ex: "3285")
7. Opcionalmente toca em "Buscar voo": app busca origem, destino, horário e internacionalidade na API
8. Se não usar a busca (ou ela falhar): usuário preenche manualmente os campos restantes
9. Confirma tipo de voo (IDA/VOLTA/CONEXÃO) e nacional/internacional
10. Toca "Salvar" → 4 alertas são agendados automaticamente
11. Voo aparece na lista e no card "Próximo Voo" da HomeScreen

### Fluxo 6: Receber alerta e entrar no aeroporto

1. Notificação chega: "Check-in aberto • LA3285"
2. Usuário toca na notificação → app abre a Home (desde a v3.3.6; antes abria a Timeline da viagem vinculada ao voo, quando havia uma)
3. Usuário navega até o voo → vê detalhes com localizador e portão próximo
4. Horas depois: notificação "Hora de ir para o aeroporto" → usuário parte
5. No aeroporto: verifica qual sala aceita seu programa → entra → registra utilização

### Fluxo 7: Backup antes de trocar de celular

1. Configurações → bloco "Backup" → "Backup Local"
2. App exibe seleção de seções (todas marcadas por padrão, incluindo "Minhas Viagens")
3. Usuário mantém tudo selecionado → "Exportar"
4. Seletor de arquivo do Android → define local → confirma
5. Arquivo `tripcontrol-backup-2026-07-22-ALL.json` salvo
6. No novo dispositivo: instala o app → Configurações → "Importar Backup Local"
7. Seleciona o arquivo → seleciona seções → confirma
8. Todos os dados restaurados: cartões, salas, benefícios, histórico, voos, viagens, configurações

### Fluxo 8: Organizar uma viagem completa (v2.0.0)

1. Minhas Viagens → "+" → preenche cidade de destino e datas → salva → app abre direto na tela da viagem criada
2. Tela vazia mostra 3 botões grandes → toca "Adicionar Transporte" → escolhe "Novo voo" → preenche o mesmo formulário de Meus Voos (data já vem sugerida com a Data Inicial da viagem) → salva
3. Volta para a viagem → "+" → "Adicionar Hospedagem" → preenche hotel, check-in/check-out → salva
4. Repete para aluguel de carro, se houver
5. Timeline mostra tudo agrupado por dia, em ordem cronológica; cabeçalho mostra os contadores por categoria
6. Ao voltar em Meus Voos, o voo cadastrado aparece normalmente ali também — é o mesmo registro

---

## 8. Current Limitations

### Limitações funcionais

**Sincronização limitada a backup/restore.** O backup na nuvem (Google Drive) mantém uma cópia automática dos dados, e a migração entre aparelhos é feita via "Restaurar da Nuvem". Não há, porém, sincronização bidirecional em tempo real: dois aparelhos usando a mesma conta não se atualizam mutuamente — o último backup vence.

**Sem notificação de saldo baixo.** O app não avisa proativamente quando um benefício está próximo de esgotar (ex: "Restam 2 visitas no seu Priority Pass"). O usuário precisa consultar ativamente.

**Sem vínculo entre sala VIP e voo.** O app não cruza automaticamente "você tem o voo BSB→GRU no dia X" com "no aeroporto BSB tem o VIP CLUB que você é coberto". Esse cruzamento é feito mentalmente pelo usuário.

**Sem suporte a múltiplos usuários/perfis de conta.** O app continua sendo pessoal e mono-usuário — não há perfis separados com login e cotas de benefício próprias (ex.: titular e dependente de cartão controlando saldo de Salas VIP separadamente). O módulo Viajantes (§5.9) resolve um problema diferente: permite registrar quem mais participou de uma viagem específica para fins de divisão de despesas (§5.10) — não cria contas, login ou perfis de uso do app.

**Sem foto de sala.** O app não suporta upload ou exibição de fotos das salas VIP — apenas dados textuais e amenidades por ícone.

**Depende de disponibilidade do backend próprio.** A busca de dados de voo usa um backend Cloud Run que, por sua vez, consulta RapidAPI (AeroDataBox). Se o Cloud Run ou a API de terceiros estiverem indisponíveis ou a cota for atingida, o lookup falha e o usuário preenche manualmente — nunca bloqueia o cadastro do voo.

**Sem suporte a intervalos de benefício não anuais.** O modelo de benefício LIMITADO assume períodos delimitados por uma data de validade. Benefícios com renovação trimestral ou mensal exigem que o usuário ajuste manualmente a validade do benefício a cada ciclo.

### Limitações técnicas que impactam o usuário

**Permissão de exact alarms (Android 12+).** Se o usuário revogar a permissão `SCHEDULE_EXACT_ALARM` manualmente nas configurações do sistema, os alertas de voo passam a ser inexatos (podem atrasar vários minutos). O app não avisa que a permissão foi revogada.

**Offline-only.** Não há possibilidade de verificar se os dados de uma sala VIP (horários, regras) mudaram. A manutenção das informações é 100% responsabilidade do usuário.

---

## 9. Future Opportunities

### Melhorias de alto impacto para o usuário

**Alerta de saldo baixo.** Notificação proativa quando um benefício LIMITADO atingir 1 ou 2 visitas restantes: "Seu Priority Pass tem apenas 1 visita restante em 2026."

**Cruzamento voo × sala.** Para cada voo cadastrado, mostrar automaticamente as salas disponíveis no aeroporto de origem que o usuário tem cobertura — com horário de funcionamento e localização. Transformar o voo em ponto de entrada para a sala.

**Widget de tela inicial.** Widget Android mostrando o próximo voo (origem→destino, data, countdown) e as salas disponíveis no aeroporto — visível sem abrir o app.

**Exportação para calendário (.ics).** Permitir que o usuário exporte os voos cadastrados como eventos de calendário, integrando com Google Calendar ou Apple Calendar.

**Suporte a múltiplos perfis.** Titular + dependente(s) usando o mesmo app, com controle separado de cotas por perfil.

**Notificação de vencimento de benefício.** Alerta quando a data de validade de um benefício estiver próxima (ex: "Seu benefício Priority Pass vence em 30 dias — ainda tem 3 visitas para usar").

### Expansões de produto

**Suporte a internacionais.** Expandir o seed de salas VIP para cobrir principais aeroportos internacionais frequentados por brasileiros (MIA, LIS, LHR, CDG, GRU-internac).

**Modo viagem.** Tela contextual que aparece automaticamente no dia do voo com: sala recomendada no aeroporto, portão, horário de funcionamento, qual cartão usar e countdown de embarque — tudo na mesma view.

**Integração com carteira digital.** Exibir card do cartão de crédito recomendado na tela de lock (via Android Wallet ou notificação) quando o usuário chegar ao aeroporto (geo-fence).

**Compartilhamento de informação de sala.** Gerar texto formatado sobre uma sala (nome, localização, programas aceitos, horários) para compartilhamento via WhatsApp ou email — útil para indicar para acompanhantes.

---

*Trip Control v3.3.43 — Documentação de Produto por dantweet — Outubro 2026*
