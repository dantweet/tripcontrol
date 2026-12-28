# CHANGELOG

Este arquivo documenta todas as mudanças relevantes do **Trip Control**.
O versionamento segue o padrão [Semantic Versioning](https://semver.org/):

- **MAJOR** — mudanças incompatíveis que quebram a API ou o esquema de dados
- **MINOR** — novas funcionalidades adicionadas de forma retrocompatível
- **PATCH** — correções de bugs sem novas funcionalidades

---

> **Nota de lacuna documental (adicionada em 2026-08-31):** não há registro narrativo disponível nesta sessão para reconstruir com precisão as entregas entre a v2.9.5 (`versionCode` 80) e a v2.10.9 (`versionCode` 90) — provavelmente v2.9.6 a v2.10.8. As entradas abaixo, a partir da v2.10.9, refletem apenas o que pôde ser confirmado a partir do código atual e do histórico desta sessão de trabalho; nenhum conteúdo foi inventado para o intervalo não documentado.

> **Nota de lacuna documental (adicionada em 2026-09-20):** entre a v3.2.1 (`versionCode` 102) e a v3.3.5 (`versionCode` 109) houve uma auditoria/limpeza de código sem mudança funcional e seis rodadas de ajustes pontuais (Guia de Viagem, DDI de telefone, notificação de check-in), não registradas neste changelog. A entrada abaixo cobre só a rodada seguinte (v3.3.6).

> **Nota de lacuna documental (adicionada em 2026-09-20):** as versões v3.3.7 (vínculo Hospedagem/Aluguel/Outro Transporte ↔ Despesas com `linkedExpenseId`, permitindo atualizar em vez de duplicar) e v3.3.8 (exclusão com confirmação de despesa vinculada, correção do valor pré-preenchido travando o Salvar, reabertura automática de Despesas ao vincular, e indicadores de status no resumo financeiro) foram implementadas nesta sessão mas não chegaram a ser documentadas nem entregues como build antes desta rodada seguinte começar. A entrada abaixo cobre a v3.3.9.

> **Nota de lacuna documental (adicionada nesta auditoria):** entre a v3.3.9 (`versionCode` 113) e a versão atualmente configurada em `app/build.gradle.kts`, v3.3.14 (`versionCode` 118), não há registro narrativo desta sessão para reconstruir entrada a entrada v3.3.10–v3.3.14. O que pôde ser **confirmado diretamente no código-fonte atual** e corresponde a esse intervalo: `AppDatabase` migrou para a versão de schema 37 (`MIGRATION_36_37`), adicionando a coluna `linkedExpenseId` a `travel_lodging`/`travel_car_rental`/`travel_other_transport` — o vínculo com Despesas (introduzido na v3.3.7) passou a suportar não só criar uma despesa nova, mas também **atualizar** a despesa já vinculada ao reeditar o valor pago (`TravelDetailViewModel`/`TravelDetailScreen.resolveExpenseAction`), e **excluir a despesa vinculada junto com o registro de origem**, com um diálogo de confirmação de 3 opções (excluir com a despesa / preservar a despesa / cancelar — mesmo padrão já usado para viagens com voos vinculados). Os indicadores de status ✓ (pago) / ! (parcial) / ? (pendente) no resumo financeiro de Despesas (anunciados como pendentes na v3.3.8) estão implementados e ativos (`PaymentStatus`/`paymentStatusFor`, `ExpensesScreen`/`ExpensesViewModel`). O componente `MoneyAmountField` foi extraído como campo de valor monetário compartilhado, reaproveitado por Voos/Hospedagem/Aluguel de Carro/Outro Transporte/Despesas. `AeroDataBoxProvider.kt` (chamada direta à RapidAPI, não usada desde que o backend Cloud Run existe) foi removido do código-fonte. O restante do conteúdo textual/visual de v3.3.10–v3.3.14 (se houve) **não pôde ser identificado no código atual** — o código não preserva histórico de UI de versões anteriores para comparação.

> **Nota de lacuna documental (adicionada nesta rodada):** entre a v3.3.9 (`versionCode` 113) e a v3.3.21 (`versionCode` 125, versão configurada em `app/build.gradle.kts` no início desta rodada) não há registro narrativo desta sessão para reconstruir entrada a entrada — inclui, entre outras coisas, a padronização de exibição "Cidade, Estado, País" no Guia de Viagem (entregue nesta mesma sessão, em rodada anterior a esta). Não foi inventado conteúdo para esse intervalo.

> **Nota de lacuna documental (adicionada nesta rodada):** entre a v3.3.22 (`versionCode` 126) e o início desta rodada, três ajustes pontuais foram entregues sem build/versão própria (a pedido explícito): o `flightRunnerHighScore` passou a seguir a seção Configurações do backup (`BackupSection.SETTINGS`) em vez de ser incondicional; o limite de retenção de backups em nuvem subiu de 5 para 10 (`MAX_BACKUPS` em `DriveBackupService.kt`); e o recurso de Lock de backup foi implementado. A entrada abaixo consolida tudo isso junto com a unificação da restauração.

> **Nota de lacuna documental (adicionada nesta rodada):** entre a v3.3.23 (`versionCode` 127) e o início desta rodada, o ícone do Lock de backup foi renomeado de ❄️/"Freeze" para 🔒/"Lock" em código e documentação (sem build/versão própria, a pedido explícito) — a entrada abaixo já reflete a nomenclatura "Lock" desde o início.

## [4.1.0] — 2026-12-28

Rodada 13 (`docs/Ajustes.md`). `versionCode` 196. Versão MINOR: o botão "Reportar erro" é funcionalidade nova.

### Adicionado
- **Reportar erro na sala VIP:** nas salas padrão, um botão de bandeira à esquerda de Editar abre o aplicativo de e-mail para `tripcontrol@dantweet.com.br`, com o assunto "Erro na sala: <nome> [<id>]" (sempre em português). O usuário escreve e envia pelo próprio aplicativo. Sem aplicativo de e-mail, aparece "Nenhum aplicativo de e-mail encontrado." Não aparece em sala criada pelo usuário. Nenhuma permissão nova.
- **11 salas padrão novas no Brasil** (planilha 07, pesquisa de 28/12/2026): BRT Lounges Cuiabá (CGB), BRT Lounges Confins – Sala Terra (CNF), Break Travel Lounge (CWB), Blue Lounge Noronha (FEN), AMAE Lounge – Área pública e AMAE Lounge – Embarque doméstico (FLN), American Airlines Admirals Club e Star Alliance Lounge (GIG), Visa Infinite Privilege Lounge (GRU), Emerald Lounge – Foz do Iguaçu (IGU) e BRT Lounges Viracopos (VCP). O catálogo passa de 264 para 275 salas (`CURRENT_LOUNGE_SEED_VERSION` 14 → 15); favoritas, avaliações, notas e salas do usuário não mudam.
  - Salas antes da segurança ficam como Nacional, com "– Área pública" (ou "– Área externa", em Noronha) no terminal.
  - Só entram programas que o app já tem (Dragon Pass, em 7 salas). Visa Airport Companion, Mastercard Airport Experiences, Admirals Club, Star Alliance e Visa Infinite Privilege não são programas do app; essas salas entram sem programa, e o usuário pode completar na edição.

### Testes
- Novos: `Round13LoungeCatalogRobolectricTest` (2) e `Round13LoungeReportRobolectricTest` (3). `Round04LoungesSeedRobolectricTest`, `Round05WPremiumSeedRobolectricTest` e `Round07LoungeCatalogRobolectricTest` ajustados ao catálogo de 275 salas.

## [4.0.5] — 2026-12-28

Rodada 12 (`docs/Ajustes.md`): item 1 e os 40 achados da auditoria técnica externa de 28/12/2026 (itens 2 a 41). `versionCode` 195. Versão PATCH: são correções; os novos avisos (confirmação ao restaurar viagens, aviso de privacidade ao exportar) fazem parte delas.

### Corrigido

**Valores e rateio**
- Editar um voo, hospedagem, aluguel ou transporte de R$ 1.000 ou mais travava o Salvar: o campo vinha com ponto de milhar e era lido como inválido.
- "12.34" digitado ou colado com ponto virava 1234; agora é 12,34. Valores acima de 12 dígitos inteiros são recusados (sem estouro de conta).
- Rateio personalizado exigia só quem tinha valor; agora todas as pessoas marcadas precisam ter valor ("Preencha o valor de: …"). O repositório repete a regra na gravação (parcelas positivas, uma por pessoa, somando o total).
- Voos de uma operação em moedas diferentes viravam uma despesa só, na moeda do primeiro. Agora é uma despesa por moeda, oferecida uma de cada vez.
- O vínculo voo/hospedagem/aluguel/transporte ↔ despesa só é gravado quando a despesa é salva, na mesma transação (antes, cancelar o formulário deixava o vínculo).
- Registrar visita e editar visita no histórico não deixam passar do saldo do benefício; toque duplo em Confirmar não registra duas vezes.

**Backup e restauração**
- Arquivo `{}`, sem `version`, ilegível ou de versão mais nova do app é recusado sem mudar nada. Uma seção que não existe no arquivo não apaga os dados locais dela.
- Restaurar viagens que apagariam viagens locais mostra a lista (com o número de despesas) e pede confirmação, no backup local e no da nuvem.
- Visitas cujo benefício não existe mais são mantidas no histórico (sem o benefício), em vez de descartadas.
- Etapas depois da gravação (salas, voos, configurações, pessoas, companhias) que falham agora avisam "restaurado em parte" em vez de sucesso.
- Alarmes de voos e viagens removidos pela restauração são cancelados, e uma notificação cujo voo ou viagem já não existe não é mostrada (alarmes criados antes da 4.0.5 continuam aparecendo como antes).
- Exportação lida numa transação (cópia consistente). Arquivos acima de 50 MB são recusados.
- Google Drive: listagem paginada e retenção pela data de criação do Drive; falha ao apagar backups antigos não derruba o envio.
- Uma alteração feita durante o envio para a nuvem mantém o backup pendente (contador de revisão).
- Modo viagem: o envio agendado confere de novo a opção e o login antes de enviar, tenta de novo até 5 vezes e é cancelado ao desligar a opção ou sair da conta.
- Sem dados locais, falha ao listar a nuvem volta como erro (e deixa pendente), não como "nada para restaurar".

**Voos**
- Busca de voo antiga não sobrescreve mais a nova: mudar companhia, número ou data cancela a busca em andamento.
- "Alterações não salvas" compara todos os campos gravados (inclusive assento, valor, milhas) com o que o formulário tinha ao abrir — também nos formulários de volta e conexão pré-preenchidos.
- Horário impossível ("25:90") e fuso fora de −12 h…+14 h não são mais aceitos. Resposta da API sem origem, destino ou horário é tratada como "não encontrado".
- Consulta do portão envia a origem do voo (vários trechos com o mesmo número); a atualização automática do portão confere se o voo não mudou nem foi apagado durante a consulta e respeita um limite de 8 s.

**Outros**
- Link de check-in: só abre `https://`; companhias do catálogo usam sempre o link do catálogo; sem navegador, mostra um aviso em vez de fechar.
- Salvar viagem e salvar cartão gravam tudo numa transação e ignoram o toque duplo; alarmes são reagendados depois.
- Exportar para o Split2U lê as parcelas da viagem de uma vez (antes, uma consulta por despesa).
- Botões de mais/menos anunciam papel, nome do campo e valor no leitor de tela.
- Abrir o formulário de voo sem a tela de origem na pilha volta em vez de fechar o app.
- Login Google sem conta no aparelho mostra "Nenhuma conta Google neste aparelho" (com opção de continuar sem login); cancelar não mostra erro.
- O idioma do app é lido de um cache local ao abrir (sem esperar o disco); falha de leitura usa o idioma do aparelho.
- Pessoas: a seção "Ativas" mostra o número, contando o "Você" (item 1).

### Alterado
- Removidas as permissões `READ_EXTERNAL_STORAGE` e `WRITE_EXTERNAL_STORAGE` (sem uso; backup usa o seletor de arquivos do sistema).
- Exportar backup mostra um aviso de privacidade (o arquivo traz dados pessoais e de viagem).
- Logs e "último erro" do backup em nuvem guardam só uma categoria (sem rede, sem permissão, arquivo inválido…), nunca a mensagem da exceção.
- AAB entrega todos os idiomas (o idioma é escolhido dentro do app). `windowLayoutInDisplayCutoutMode` foi para `values-v28`.
- Gradle Wrapper 8.11.1 regenerado com o JAR oficial e `distributionSha256Sum` conferido em gradle.org.

### Servidor (`backend/flight-api`, publicado em 28/12/2026 — revisão `00015-2m7`, máximo de 1 instância; alerta de orçamento de R$ 10/mês no projeto)
- Sem `express.json()` (API só de GET); `trust proxy` ligado; Express 5.3.0, axios 1.23.0 e dependências atualizadas (`npm audit`: 0).
- Parâmetros validados (400 sem chamar o provedor); partes da URL codificadas; sem seguir redirecionamentos.
- Vários trechos: escolhe o da data pedida e, se enviada, o da origem; registros incompletos viram 404. Horário "Z" reconhecido como UTC.
- Log só com tipo do erro e status.

### Testes
- Novos: `Round12PureRobolectricTest`, `Round12BackupRobolectricTest`, `Round12FlightFormRobolectricTest`; backend com 8 testes novos (`node --test`).
- `FlightSaveFlowRobolectricTest` com limpeza robusta (Q06).

## [4.0.4] — 2026-12-27

Rodada 11 (`docs/Ajustes.md`). `versionCode` 194.

### Corrigido

- **Portão no cadastro perto da partida vinha vazio na maioria das vezes.** O serviço de dados de voo (AeroDataBox) recusa (erro 429) uma segunda consulta no mesmo segundo, e a consulta do portão saía menos de 1 s depois da busca normal. Agora o app espera 1,5 s antes de pedir o portão e, se ainda vier 429, tenta mais uma vez depois de 1,5 s. As consultas automáticas das notificações também ganharam essa nova tentativa.

### Alterado

- **Verso do card do voo:** a chegada volta para o lado direito, com o ícone de pouso (🛫 19:40 à esquerda, 🛬 21:20 à direita; "+1" junto da chegada), e o fim da viagem vai para o lado direito da linha do calendário (📅 27/12/2026 à esquerda, 📅 29/12/2026 à direita). Sem chegada ou sem viagem, o lado direito fica vazio. A altura do card não muda.

### Testes

- Novos: `Round11GateLookupTest` (3), `Round11FlightCardBackRobolectricTest` (1). `Round10FlightCardBackRobolectricTest` ajustado ao novo layout.

## [4.0.3] — 2026-12-27

Rodada 10 (`docs/Ajustes.md`). `versionCode` 193.

### Alterado

- **Verso do card do voo** ("Próximo Voo" e "Voos Ativos"), mesma altura de antes:
  - viagem e local numa linha só: "Férias · São Paulo, SP, Brasil";
  - nova linha com as cidades: "Brasília → Porto Alegre" (tabela de cidades do app; fora dela, a base de aeroportos; sem nenhuma, a sigla);
  - horários numa linha, "06:05 → 08:40", com "+1" quando chega no dia seguinte; sem chegada, só a partida;
  - voo sem viagem: "Sem viagem vinculada" em cinza claro e, no lugar do período, a data do voo;
  - linhas longas cortam com reticências.
- **Busca de salas sem depender de acento:** "belem" acha Belém. A busca passa a olhar também estado e país ("portugal", "para").
- **Notificações de embarque com texto novo** (PT/EN/ES):
  - títulos com o número do voo, inclusive "Hora de ir para o aeroporto • 1405";
  - corpo "Seu voo para São Paulo (CGH) sai do Portão 5 às 09h." (sem portão: "… sai às 09h."); "Embarque encerrando" termina com " Corra!";
  - horário "09h"/"09h35" em todos os textos (EN "9:00");
  - destino como "Cidade (SIGLA)", só a sigla quando a cidade não é conhecida.

### Adicionado

- **Portão já no cadastro perto da partida:** em "Buscar voo", se a consulta de "Hora de ir para o aeroporto" já passou (menos de 3 h no nacional, 4 h no internacional) e o voo não decolou, o app faz uma segunda consulta com portão e preenche o campo. Ao salvar, o portão é gravado e segue o fluxo de sempre ("Embarque aberto" consulta de novo; "Embarque encerrando" usa o gravado). Voo digitado à mão segue como antes.

### Interno

- A tabela de cidades por IATA saiu de `FlightCards.kt` para `domain/util/IataCityNames.kt` (mesmo conteúdo), com `cityNameForIata`, usada pelo card e pelas notificações.
- `boardingAlertBody` e `rescheduleBoardingAlert` não recebem mais a companhia (o corpo não a usa).

### Testes

- Novos: `Round10FlightCardBackRobolectricTest` (6), `Round10LoungeSearchTest` (3), `Round10CadastroGateWindowTest` (3).
- `GateRefreshRobolectricTest` (15) com os textos novos, títulos com número e destino só com sigla.

## [4.0.2] — 2026-12-27

Rodada 09 (`docs/Ajustes.md`). `versionCode` 192.

### Alterado

- **"Hora de ir para o aeroporto" mais curta:** sai a frase final, que repetia o título.
  - Com portão: "Portão 5 · Seu voo GOL 1405 para CGH decola às 09h."
  - Sem portão: "Seu voo GOL 1405 para CGH decola às 09:00."
  - Inglês e espanhol com o mesmo corte. Títulos e os textos de "Embarque aberto" e "Embarque encerrando" não mudam.
- **Som do avião e vibração nas notificações de voo:** check-in, "Hora de ir para o aeroporto", "Embarque aberto" e "Embarque encerrando" passam a sair num canal único "Alertas de Voo" (`flight_alerts_v2`), com o som `airplane.ogg` e vibração.
  - O sistema decide pelo modo do celular: normal toca e vibra; vibrar só vibra; silencioso ou Não perturbe, nada.
  - Como o Android não deixa mudar o som de um canal já criado, o canal antigo (`flight_alerts`) é apagado ao abrir o app. Ajustes que o usuário tinha feito nele pelas configurações do Android não passam para o novo.
  - Nova permissão `VIBRATE` (comum, sem pedido ao usuário).
  - Os alarmes já marcados são refeitos na atualização (`MY_PACKAGE_REPLACED`) e saem no canal novo.

### Testes

- `GateRefreshRobolectricTest` (14) com os textos curtos.
- Novo `Round09FlightChannelRobolectricTest` (3): canal com som, vibração e importância alta; canal antigo apagado; criar de novo não duplica.
- `FlightNotificationIconRobolectricTest` confirma as 4 notificações no canal novo.

## [4.0.1] — 2026-12-27

Rodada 08 (`docs/Ajustes.md`). `versionCode` 191.

### Alterado

- **Notificações com portão:** o número do portão passa para o início do texto, seguido de " · ". Só mudam os textos com portão; títulos, textos sem portão, horários dos alertas e momentos da consulta continuam iguais.
  - Hora de ir para o aeroporto: "Portão 5 · Seu voo GOL 1405 para CGH decola às 09h. Hora de ir para o aeroporto!"
  - Embarque aberto: "Portão 5 · Embarque aberto para o voo GOL 1405 (BSB → CGH). Dirija-se ao portão."
  - Embarque encerrando: "Portão 5 · Última chamada para o voo GOL 1405 (CGH)! Embarque encerrando. Corra!"
  - No texto de "Hora de ir para o aeroporto" com portão, o horário sai "09h" em hora cheia e "09h35" com minutos (EN "9:00"/"9:35"). O texto sem portão segue com "09:00".
  - Inglês e espanhol seguem a mesma estrutura ("Gate 5 · …", "Puerta 5 · …").

### Adicionado

- **Portão no verso do card do voo** ("Próximo Voo" e "Voos Ativos"): na linha do assento, do lado oposto, com ícone de porta e "Portão 5" (EN "Gate 5", ES "Puerta 5"). Sem portão gravado (vazio ou o antigo `N/A`), o lado direito fica vazio e a altura do verso não muda.

### Servidor

- O `lounge-flight-control-api` com o portão da FlightAware foi publicado no Cloud Run (revisão `00014`), com o segredo `flightaware_aeroapi` liberado só para a conta de serviço do serviço. O README de `backend/flight-api/` passou a indicar o ID do projeto (`lounge-flight-control`) e a conta de serviço correta. Sem mudança de código no servidor.

### Testes

- `GateRefreshRobolectricTest`: textos novos com portão, horário com minutos, sem portão inalterado, e inglês/espanhol (14 testes).
- Novo `Round08FlightCardBackRobolectricTest` (3): assento e portão na mesma linha em lados opostos, lado direito vazio sem portão ou com `N/A`, mesma altura com e sem portão. Para isso, `androidx.compose.ui:ui-test-junit4` entrou como dependência **só de teste** (`testImplementation`).

## [4.0.0] — 2026-12-27

Rodada 07 (`docs/Ajustes.md`). Versão major por decisão do usuário. `versionCode` 190.

### Voos: portão de embarque religado, agora pela FlightAware

- **Servidor (`backend/flight-api/`, código do `lounge-flight-control-api` trazido para o projeto):**
  - nova chave `FLIGHTAWARE_API_KEY`, ligada no deploy ao segredo `flightaware_aeroapi` do Secret Manager;
  - com `/flight?withGate=1`, o servidor consulta a FlightAware AeroAPI, numa janela de 12 h em volta do horário previsto pela AeroDataBox, escolhe o voo da mesma origem e usa o `gate_origin` dele;
  - o portão segue esta ordem: FlightAware, depois o da AeroDataBox, senão vazio;
  - a FlightAware tem no máximo 5 s; erro ou falta de chave só deixam o portão vazio;
  - sem o parâmetro, a resposta é igual à de antes, também para versões antigas do app;
  - `/config-check` informa também `flightAwareConfigured`;
  - 7 testes (`npm test`) e README com os comandos de permissão e deploy.
- **Quando o app consulta:**
  - 1 min antes de **"Hora de ir para o aeroporto"** (3h01 antes, nacional; 4h01, internacional);
  - de novo 1 min antes de **"Embarque aberto"** (51 / 81 min);
  - **"Embarque encerrando" não consulta** e usa o portão salvo; a consulta dele, agendada por versões antigas, é substituída ou ignorada;
  - a busca do cadastro **não** traz portão;
  - são no máximo 2 consultas da FlightAware por voo.
- **Notificações:**
  - "Hora de ir para o aeroporto" ganha o portão no fim quando ele é conhecido: "... Está na hora de ir pro aeroporto! Portão 5." (PT/EN/ES);
  - quando uma consulta traz um portão diferente do salvo, ele é gravado no voo e os alertas seguintes daquele voo são reescritos com ele;
  - "Embarque encerrando" passa a mostrar o portão salvo ("... Embarque encerrando no portão 5. Corra!").
- **Cadastro do voo:**
  - Número do voo | Assento | Portão | Buscar voo ficam numa linha só; a linha extra deixou de existir;
  - o botão Buscar voo aceita 2 linhas centralizadas, para "Look up flight" e "Buscar vuelo" não serem cortados;
  - o Portão é **só leitura**: começa em branco e só as consultas automáticas o preenchem;
  - salvar o formulário mantém o portão já gravado;
  - `N/A` deixa de existir: voos antigos com `N/A` aparecem em branco no cadastro e nos Detalhes, e ao salvar o valor vira vazio.
- `GateFeature.ENABLED = true`.

### Salas VIP: catálogo auditado

- O catálogo foi gerado da planilha `dados/Referencias/DadosBrutos/salasvip/02_Catalogo_auditado.xlsx`, aba "Salas VIP". O resultado são **264 salas** em 179 aeroportos: as 127 anteriores, com todos os IDs mantidos, e **137 novas**, 37 no Brasil e 100 no exterior.
- Nas 127 salas anteriores, 352 campos foram corrigidos em 109 delas. Os campos alterados foram localização, horário, comodidades (ducha, área infantil, Wi-Fi), terminal, nome, programas, cidade, estado, aeroporto e país, além de uma classificação (GIG Plaza passou a Internacional).
- **15 salas W Premium voltam a aceitar Priority Pass**, por decisão do usuário: BEL nacional e internacional, CGB, GRU T1, The West e The Pier, LDB, NVT, PMW, RAO, REC Frevo e São João, FTE, REL e USH. Nenhuma W Premium aceita LoungeKey. A AMBAAR Confins Doméstico 2 perde PP e LK.
- As 12 salas que a auditoria marcou para revisão entram como estão na planilha. São 9 sem confirmação de operação ou de unidade distinta, 2 com indicação de encerramento (JFK HelloSky, ORD Swissport) e 1 com suspensão temporária (UDI W Premium). Nenhuma sala foi removida.
- Novo aeroporto BER (Berlin Brandenburg) em `airports_tripcontrol.json`.
- `CURRENT_LOUNGE_SEED_VERSION` passou de 13 para 14. Na primeira abertura, o app atualiza as salas padrão e acrescenta as novas. Favoritas, avaliações, notas e salas criadas pelo usuário ficam intactas.
- O que não entra no app: condições comerciais, contatos, fontes e serviços extras, porque o app não tem esses campos.

### Testes

- Total: 446 testes, 0 falhas, 2 ignorados.
- Novo: `Round07LoungeCatalogRobolectricTest` (5 testes).
- Reescrito para as regras novas: `GateRefreshRobolectricTest` (11 testes).
- Ajustados à 4.0.0:
  - `FlightAlarmSchedulingRobolectricTest`: agora são 6 alarmes por voo;
  - `FlightSaveFlowRobolectricTest`: Portão só leitura;
  - `Round05WPremiumSeedRobolectricTest`: as 15 com PP;
  - `Round04LoungesSeedRobolectricTest`, `BrtLoungePortoSeguroSeedRobolectricTest`, `NomadAmexSeedRobolectricTest` e `BackupManagerRestoreRobolectricTest`: valores do catálogo auditado.

## [3.3.85] — 2026-12-26

### Restaurar backup não devolve programas removidos das salas padrão

- **Corrigido:** restaurar um backup antigo devolvia às salas padrão programas que o catálogo já tinha retirado (ex.: Priority Pass e LoungeKey nas W Premium). Os programas de uma sala padrão agora vêm sempre do catálogo do app; do backup continuam vindo só as personalizações (favorita, avaliação, observações, localização, regras de acesso, acompanhantes, próximo portão). Salas criadas pelo usuário não mudam. Backups antigos e novos continuam aceitos.
- **Corrigido:** quem já tinha restaurado e ficou com os programas antigos é corrigido automaticamente na próxima abertura (`CURRENT_LOUNGE_SEED_VERSION` 12 → 13, sem mudança no catálogo).

## [3.3.84] — 2026-12-26

### Salas do próximo voo só no aeroporto de partida e W Premium só com Dragon Pass

- **Alterado:** "Salas VIP para o próximo voo" (Home) e o filtro "Próximo voo" (Salas VIP) mostram só as salas do **aeroporto de partida** do próximo voo (antes: origem e destino). O filtro passa a se atualizar a cada 30s, como a Home, trocando de voo sozinho após a decolagem.
- **Alterado:** as 26 salas **W Premium Lounge** deixam de aceitar Priority Pass e LoungeKey — só Dragon Pass; as 4 que aceitam Amex Global Lounge Collection (Fortaleza Internacional, Porto Alegre, Recife Frevo, GRU T3 The Pier) mantêm o Amex. `CURRENT_LOUNGE_SEED_VERSION` 11 → 12.
- **Alterado:** os alarmes (alertas de voo e "Prepare as malas") também são reagendados quando a hora ou o fuso do aparelho muda (`TIME_SET`/`TIMEZONE_CHANGED` no `BootReceiver`).

## [3.3.83] — 2026-12-22

### Salas VIP: 8 salas padrão novas, 4 programas e a comodidade Área infantil

- **Adicionado:** 8 salas padrão (o catálogo vai de 119 para 127):
  - **GRU T3 (Internacional):** Nubank Ultravioleta Lounge (Nubank Lounge), Casa BB (Banco do Brasil), Sala Pedra Preta (Itaú);
  - **FOR:** Inter Lounge (Inter);
  - **CGH:** W Premium Lounge Congonhas (Dragon Pass);
  - **SDU:** Harmony Lounge Santos Dumont (Dragon Pass);
  - **SJP:** Zenith VIP Lounge (Dragon Pass), primeira sala de São José do Rio Preto;
  - **SSA:** Amaní Lounge (Dragon Pass).
- **Adicionado:** 4 programas padrão: Nubank Lounge (NU), Inter (IN), Banco do Brasil (BB) e Itaú (IT). Como os outros programas padrão, não podem ser excluídos.
- **Adicionado:** comodidade "Área infantil" (Kids area / Área infantil), disponível também na edição de salas.
- **Corrigido:** programas padrão criados depois da instalação do app não chegavam a quem já usava o app; agora a atualização inclui os que faltam, sem mexer nos existentes nem nos criados pelo usuário.
- Dados incertos ficaram de fora (programas e comodidades sem confirmação); o usuário pode completá-los editando a sala. Testes: `Round04LoungesSeedRobolectricTest`.

## [3.3.82] — 2026-12-19

### Outros Aplicativos: mais três apps, ordem alfabética e visual uniforme

- **Adicionado:** três apps na tela Outros Aplicativos, cada um com a página na Play Store (`market://`, com fallback web) e o logo redesenhado em uma cor no padrão das Configurações:
  - **desconecta** (`dantweet.desconecta`): "Bloqueie a internet só dos apps que você escolher, sem root.";
  - **Katuco** (`app.katuco`): "Aprenda de forma divertida com inteligência artificial, jogos interativos e desafios educativos.";
  - **Sossego** (`app.sossego.filtro`): "Bloqueie chamadas indesejadas com regras personalizadas e mantenha sua privacidade.".
- **Alterado:** a lista aparece em ordem alfabética pelo nome, sem diferenciar maiúsculas e minúsculas: desconecta, Katuco, Sossego, Split2U.
- **Alterado:** todas as caixinhas têm a mesma altura (a da legenda mais longa), com ícone, textos e chevron centralizados. As legendas aparecem inteiras. O ícone do Split2U foi reduzido para ocupar a mesma área dos outros.
- Textos em PT/EN/ES. Testes: `OtherAppsRobolectricTest` (4 apps, legendas, ordem, links e alturas iguais em duas larguras de tela).

## [3.3.81] — 2026-12-18

### Configurações: Outros Aplicativos

- **Adicionado:** caixinha "Outros Aplicativos" em Configurações, entre o grupo Licenças/Estatísticas e o cartão da versão (que continua por último).
- **Adicionado:** tela "Outros Aplicativos" (mesmo padrão de Licenças), com uma caixinha por app. Primeiro app: **Split2U** — "Divida despesas em grupo e saiba quem deve a quem." —, com o logo redesenhado em uma cor no padrão dos ícones das Configurações (segue tema e cor de destaque).
- O toque abre `market://details?id=com.split2u.app` (app da Play Store); sem Play Store, abre a página web da loja. Sem permissão nova.
- Textos em PT/EN/ES. Testes: `OtherAppsRobolectricTest` (lista, links, fallback para o navegador, render claro/escuro).

## [3.3.80] — 2026-12-13

### Viagens e Home: contadores

- **Viagens:** abaixo do título aparece "xx viagens registradas" (total cadastrado: passadas, em andamento e futuras; não muda com a busca). Sem viagens, a linha não aparece.
- **Home — card Viagens:** passa a contar só as viagens **ativas** (em andamento + futuras; quem termina hoje ainda conta), a mesma divisão da aba Viagens. Antes mostrava o total cadastrado.
- **Home — rótulos:** "Voos ativos" virou "Voos"; os quatro cards ficam Viagens, Voos, Salas e Cartões. Os números continuam sendo os de ativos para viagens e voos.
- **Home — cards do mesmo tamanho:** os quatro têm sempre a mesma largura e a mesma altura (o mais alto define a altura de todos, inclusive com fonte grande do sistema).
- Testes: `HomeNextTripMessageRobolectricTest` (card conta só ativas) e `TravelsExactDateSearchRobolectricTest` (total ignora a busca).

## [3.3.79] — 2026-12-13

### Retrospectiva do ano: empates mostram todos

Antes, quando dois ou mais itens empatavam, a retrospectiva mostrava só um, escolhido por um critério fixo (ordem alfabética, o mais recente…). Agora todos os empatados aparecem juntos, sem critério de desempate (mesma regra do Perfil do Viajante):

- **Companhia:** "Ana e Bia estiveram em 3 das suas viagens", com um disco por pessoa. Os dias juntos contam cada viagem uma vez.
- **O céu:** aeroportos ("GRU e SSA foram praticamente suas segundas casas"), companhias aéreas ("GOL e LATAM foram as suas companhias · 3 de 6 voos cada") e um cartão para cada rota repetida.
- **Viagens:** os meses empatados ficam todos em destaque ("Julho e outubro foram os seus meses").
- **Salas VIP:** todas as salas favoritas e todos os programas mais usados.
- **A viagem do ano:** um carimbo por viagem empatada em dias, na tela, no cartão final e na imagem compartilhada (até 3 carimbos sobrepostos na imagem, com todos os destinos no texto).
- Telas com muito conteúdo passam a rolar na vertical em vez de cortar.
- Correção: faltava o espaço antes de "· com …" na tela da viagem do ano.
- Testes: empates no `RetrospectiveCalculatorTest` (todas as categorias) e renderização de todas as telas com empate no `RetrospectiveRenderRobolectricTest`.

## [3.3.78] — 2026-12-13

### Retrospectiva do ano

Implementada a partir do pacote de design `dados/Referencias/DesignRetrospectiva/`, mantendo telas, textos, métricas e identidade visual do pacote. O banco continua na versão 44.

- **Notificação anual:** todo 1º de janeiro às 15h (hora local) chega "Sua retrospectiva AAAA chegou! 🎉", sobre o ano que terminou. Só é enviada se houve ao menos uma viagem concluída no ano.
  - Usa o mesmo mecanismo de alarmes dos voos (AlarmManager), reafirmado ao abrir o app, a cada 12h e depois de reiniciar o aparelho ou atualizar o app.
  - Nunca duplica.
  - Quem instala depois das 15h do dia 1º não recebe notificação atrasada: a retrospectiva fica disponível pelo card da Home.
- **Card na Home**, bloco Informações: "Retrospectiva AAAA", no mesmo formato do card "Ano passado, nessa época…". Aparece de 1º/jan às 15h até 31/jan às 23h59 e some sozinho.
- **Experiência em tela cheia** com as 8 telas do design: Abertura, Viagens, O mundo, O céu, Salas VIP, A viagem do ano, Companhia e Seu ano.
  - O avião percorre a rota conforme o avanço.
  - Telas sem dado não aparecem.
- **Som de abertura:** é o mesmo som de início do minigame (`R.raw.airplane`), sem arquivo novo. Para ao sair da tela.
- **Compartilhar retrospectiva:** botão na última tela que gera uma imagem 1080×1920 com o resumo do ano (sem nomes de acompanhantes) e abre o seletor de compartilhamento do Android (WhatsApp, Instagram…) via FileProvider. Imagens anteriores são apagadas.
- **Testes:** 4 classes novas (`RetrospectiveScheduleTest`, `RetroInputMapperTest`, `RetrospectiveAlarmRobolectricTest`, `RetrospectiveRenderRobolectricTest`), mais `RetrospectiveCalculatorTest` do pacote. `FlightAlarmSchedulingRobolectricTest` foi ajustado.

## [3.3.77] — 2026-12-08

### Cartões: ordenar arrastando

Banco de dados vai para a versão 44 (`MIGRATION_43_44`: coluna `sortOrder` em `cards`, `NOT NULL DEFAULT 0`).

- Na tela **Cartões**, pressionar e segurar um cartão inicia o arraste (vibração leve); o cartão acompanha o dedo, os outros abrem espaço com animação e a lista rola sozinha perto das bordas. Ao soltar, a nova ordem é **gravada no banco**.
- A ordem vale **só para a tela Cartões**. As listas de escolha de cartão das outras telas continuam pela data de cadastro.
- Cartão novo entra no topo (como já acontecia); editar um cartão não muda a posição dele.
- Ao atualizar, nada muda de lugar: a migração numera os cartões existentes na ordem que a tela já mostrava (mais recente primeiro).
- Backup: a ordem vai junto no arquivo. Backups antigos, sem o campo, restauram com a ordem anterior (mais recente primeiro).
- Testes: `CardReorderRobolectricTest` (8, novo) — ordem padrão, gravação, outras telas, cartão novo/edição, migração 43→44, backup antigo e desempate.

## [3.3.76] — 2026-12-06

### Voos: portão de embarque inativado

A AeroDataBox (fonte da busca de voos) não informa o portão de voos que saem do Brasil — testado com o servidor publicado: UA 1 (SFO) e UA 2 (SIN) voltam com portão, G3 1744 (BSB, 48 min antes da partida), AA 930 (GRU) e LA 3305 voltam vazios. O app e o servidor estavam corretos; falta a fonte de dados. Até haver uma, a funcionalidade da v3.3.75 fica desligada por uma chave única, `GateFeature.ENABLED = false` (`notifications/GateFeature.kt`).

- O campo Portão sai do cadastro/edição e de Detalhes do Voo: o layout volta a ser o de antes da v3.3.75 (Número do voo | Assento | Buscar voo; Número do voo | Assento).
- As consultas de 1 minuto antes dos alertas de embarque deixam de ser agendadas. As que a v3.3.75 já tinha agendado são canceladas na próxima reconciliação de alarmes (abertura do app) e, se dispararem antes disso, não fazem nada.
- Os alertas de embarque mantêm os textos novos, sempre sem número de portão: "LATAM 3456 (GRU→SDU) - Embarque aberto. Dirija-se ao portão." e "Última chamada! Voo LATAM 3456 para SDU. Embarque encerrando. Corra!". Horários sem mudança.
- Ficam como estão, prontos para religar: coluna `flights.gate` (banco continua na versão 43), leitura de `originGate` na busca e gravação no cadastro (`N/A` quando não há portão), `GateRefresher`/`GateRefreshReceiver`.
- Para religar: `GateFeature.ENABLED = true` e trocar a fonte do portão no servidor.
- Testes: `FlightAlarmSchedulingRobolectricTest` volta a esperar 4 alarmes por voo; `GateRefreshRobolectricTest` testa a lógica com a chave ligada e ganhou um teste do estado desligado (9 testes).

## [3.3.75] — 2026-12-06

### Voos: campo Portão e atualização automática do portão nas notificações de embarque

Banco de dados vai para a versão 43 (`MIGRATION_42_43`: coluna `gate` opcional em `flights`). Backups antigos continuam sendo restaurados (o campo fica vazio).

- **Campo Portão** no cadastro/edição de voo, opcional e editável (letras, números, `-` e `/`, até 6 caracteres). No formulário, Assento e Portão ficam numa linha própria, 50% cada (a linha de cima ficou Número do voo + Buscar voo). Na tela Detalhes do Voo, a metade que era do Assento é dividida igualmente entre Assento e Portão.
- **Busca na API preenche o Portão** com o `originGate` que o backend já devolvia (e o app ignorava); quando a API não informa, o campo recebe `N/A`. Salvar com o campo vazio também grava `N/A`. Voos antigos aparecem com `N/A`.
- **Consulta de portão 1 minuto antes de "Embarque aberto" e de "Embarque encerrando".** Dois alarmes novos por voo (`GateRefreshReceiver` → `GateRefresher`) consultam a mesma API, atualizam o portão no cadastro e regravam o texto do alerta, que continua no mesmo horário de sempre (os horários das 4 notificações não mudaram).
  - Embarque aberto: "LATAM 3456 (GRU→SDU) - Embarque aberto. Dirija-se ao portão 12." com portão (o da API, ou o que já estiver no cadastro); sem portão, termina em "Dirija-se ao portão."
  - Embarque encerrando: "Última chamada! Voo LATAM 3456 para SDU. Embarque encerrando no portão 12. Corra!" só quando o portão mudou em relação ao cadastro; igual ou sem informação: "Última chamada! Voo LATAM 3456 para SDU. Embarque encerrando. Corra!"
  - Falha da consulta (sem internet, limite de requisições, API sem dados) não impede o alerta: ele sai com o que já se sabe.
- Textos em inglês e espanhol seguem o mesmo formato.
- Testes: `GateRefreshRobolectricTest` (8, novo), `FlightLookupParsingRobolectricTest` (+1), `FlightSaveFlowRobolectricTest` (+1); `FlightAlarmSchedulingRobolectricTest` passou a esperar 6 alarmes por voo (4 alertas + 2 consultas).

## [3.3.74] — 2026-12-06

### Despesas: botão "Exportar despesas para o Split2U"

- Novo botão na tela Despesas, abaixo de "Ver Resumo" (só aparece quando a viagem tem despesas). Gera um arquivo `.json` com a viagem aberta no **formato de intercâmbio v1** (`format` = `split2u-trip-import`, `version` = 1, `source` = `tripcontrol`): viagem, pessoas, despesas e partes, valores em centavos, datas `yyyy-MM-dd`, moeda ISO 4217. Os acertos **não** são enviados.
- Nome do arquivo: `tripcontrol-split2u-<nome-da-viagem>-YYYYMMDD-HHmmss.json` (sem acentos nem espaços).
- Entrega: o arquivo vai para `cache/split2u/` (apagado a cada nova exportação) e é passado por `FileProvider` (`content://`, nunca `file://`) num Intent explícito `ACTION_SEND` para o pacote `com.split2u.app`, com permissão de leitura. O manifesto declara `<queries>` para esse pacote.
- Se o Split2U não estiver instalado, um diálogo oferece **Salvar arquivo** (seletor de documentos do Android), **Compartilhar** (seletor de apps) ou Cancelar. Toda falha mostra uma mensagem — nada falha em silêncio.
- A exportação é bloqueada, com mensagem, quando: a viagem não tem despesas; há mais de uma moeda; a moeda é "Peso" (sem código ISO exato); uma despesa tem valor ≤ 0; ou as partes de uma despesa não somam o valor dela.
- Pessoas: os viajantes da viagem (nome do cadastro de Pessoas quando vinculado; "Você" se o proprietário ainda não tem nome), mais qualquer participante removido que ainda apareça em despesas antigas. Só um proprietário. Categoria vai como o nome exibido no idioma do app, ou `null`.
- O lado do Split2U (receber o Intent) ainda não existe: por enquanto a reserva Salvar/Compartilhar é o caminho usado. Não testado em aparelho.
- Testes: `Split2UExportBuilderTest` (10) e `Split2UExporterRobolectricTest` (4; o teste da URI `content://` é pulado em Windows por limitação do FileProvider no Robolectric).

## [3.3.73] — 2026-11-23

### Despesas: editar não muda mais a data de registro (LIM-019)

- Ao editar uma despesa, o `ExpenseFormViewModel.save()` montava o registro sem o `createdAt` original, e a edição gravava a hora atual. Agora a data de registro original é mantida; despesas novas continuam recebendo a hora do cadastro.
- Efeitos corrigidos: a ordem "por registro" da lista de Despesas não muda mais depois de uma edição, e uma despesa antiga editada não passa a contar como a mais recente para o grupo recorrente da v3.3.72.
- Despesas já editadas em versões anteriores continuam com a data da última edição (a data original não foi guardada em lugar nenhum e não pode ser recuperada).
- Testes novos em `ExpenseFormSaveAndParticipantsRobolectricTest` (edição mantém `createdAt` e não quebra o padrão; despesa nova recebe a hora atual).

## [3.3.72] — 2026-11-23

### Despesas: sem salvamento duplicado; "Pago por" entra em "Dividir entre"; grupo recorrente por viagem

Sem mudança de banco (continua na versão 42) nem de formato de backup.

- **Salvamento duplicado corrigido.** Causa raiz: cada toque em "Salvar despesa" abria uma gravação nova no `ExpenseFormViewModel.save()`, cada uma com um id novo — toques rápidos criavam a mesma despesa várias vezes. Agora o salvamento tem execução única (`AtomicBoolean` no ViewModel): só o primeiro toque grava, os demais são ignorados enquanto ele roda, e depois de um sucesso o formulário não grava de novo (a tela já está saindo). A despesa nova também usa um id sorteado uma vez por formulário, então mesmo uma segunda gravação apenas atualizaria o mesmo registro. O botão fica desabilitado durante a gravação. Se a gravação falhar, aparece "Não foi possível salvar a despesa. Tente novamente.", o formulário continua preenchido e o botão volta a funcionar.
- **"Pago por" → "Dividir entre".** Escolher alguém em "Pago por" acrescenta essa pessoa a "Dividir entre" se ela ainda não estiver lá; ninguém é removido e ela pode ser desmarcada depois. Como qualquer mudança de participantes, uma divisão personalizada volta para igual.
- **Grupo recorrente por viagem.** Se as 3 despesas registradas mais recentemente na viagem foram divididas exatamente entre as mesmas pessoas (2 ou mais, todas ainda viajantes da viagem), a próxima despesa nova dessa viagem já abre com esse grupo em "Dividir entre". Uma despesa com outro grupo quebra o padrão até ele se repetir 3 vezes de novo. Sem padrão, continua só o proprietário. Nada é gravado além das próprias despesas — o padrão é recalculado a cada formulário novo, a partir delas, e nunca altera despesas existentes nem usa outras viagens.
- Testes: `ExpenseFormSaveAndParticipantsRobolectricTest` (11) e `RecurringParticipantGroupTest` (6). `ExpenseFormTravelModeBackupRobolectricTest` passou a abrir um formulário novo para cada despesa, como no app (antes gravava três despesas com o mesmo formulário, o que agora é bloqueado).

## [3.3.71] — 2026-11-17

### Notificações: avião do ícone da barra de status aponta para a direita

- O pequeno ícone das notificações (`ic_flight_notif`, vetor usado como `smallIcon` em `FlightAlarmReceiver`) apontava para cima e podia ser confundido com o símbolo de modo avião do sistema. O mesmo desenho agora é girado 90° no sentido horário em torno do centro (`<group android:rotation="90">`), e o avião aponta para a direita. Silhueta, tamanho, cor (branco sobre transparente) e todas as notificações que usam o ícone continuam iguais, exceto a orientação.
- Nenhuma mudança em textos, canais, prioridades, agendamentos ou regras de disparo das notificações. Ícone do app, imagens de aviões e logos de companhias não foram alterados.
- Teste novo `FlightNotificationIconRobolectricTest`: notificação continua montada igual (ícone, canal, título, texto, prioridade, auto-cancelamento, intent), alarme vencido continua descartado e o vetor renderizado tem o nariz à direita e só pixels brancos.

## [3.3.70] — 2026-11-14

### Cartões: histórico preservado na exclusão, ordem por cadastro e identificação completa; Pessoas: teclado, retorno e rolagem

**Banco 41 → 42** (`MIGRATION_41_42`). Formato de backup inalterado (os campos novos da utilização são opcionais).

- **Excluir um cartão preserva o histórico de utilizações.** Antes, excluir o cartão apagava em cascata os benefícios **e** todo o histórico (FK `utilizacoes.beneficioId` com `ON DELETE CASCADE`). Agora os benefícios continuam sendo excluídos, mas as utilizações ficam: a FK passou a `ON DELETE SET NULL` (`beneficioId` anulável) e cada utilização guarda a identificação histórica do cartão e do benefício — `cardNome`, `cardBanco`, `cardLast4` e `programaNome`. Esses campos são gravados ao registrar a utilização e reafirmados na exclusão do cartão (`CardDao.deletePreservingHistory`, numa única transação). O Histórico mostra o cartão excluído pelo nome e pelos quatro últimos dígitos gravados (em vez de "Cartão removido") e continua mostrando o nome do programa/benefício.
- **Migração:** recria `utilizacoes` copiando todas as linhas (nenhuma utilização é descartada) e preenche os campos históricos a partir do cadastro atual de cartões e programas. Utilizações de cartões que **já** tinham sido excluídos antes desta versão não existem mais no banco (eram apagadas pela regra antiga) e não podem ser recuperadas.
- **Diálogo de exclusão do cartão:** informa que os benefícios serão removidos permanentemente e que o histórico de utilizações será preservado (pt/en/es).
- **Remover um programa na edição do cartão** não mudou: continua pedindo confirmação e apagando o histórico daquele programa (agora de forma explícita, já que a FK deixou de fazer isso sozinha).
- **Meus Cartões em ordem de cadastro:** do mais recente para o mais antigo, pela data original de inclusão (`createdAt`, que a edição nunca altera). A ordenação é feita em `CardsViewModel`; as demais telas que listam cartões não mudaram.
- **Confirmação de acesso (detalhe da sala VIP):** cada cartão elegível aparece como `Nome Banco**1234` (ex.: `Elo Diners Bradesco**2926`). Nome e banco quebram linha quando longos; os quatro últimos dígitos nunca quebram nem são cortados.
- **Teclado em "Cadastrar nova pessoa" (Selecionar pessoas):** a correção da v3.3.69 deixava o conteúdo rolável, mas o campo focado só garantia a linha do cursor — parte do campo e os botões ficavam atrás do teclado. Agora a folha tem cabeçalho e rodapé fixos e só a lista de pessoas cede altura quando o teclado abre, então o campo de nome e Cancelar/Salvar ficam inteiros acima do teclado. Em telas muito baixas o rodapé rola e o formulário é trazido à vista automaticamente.
- **Rolagem da lista de pessoas:** a rolagem externa adicionada na v3.3.69 em volta da `LazyColumn` disputava o gesto com ela e fazia a lista parar em blocos. Foi removida — a lista volta a ser a única área rolável daquele trecho.
- **Retorno de "Gerenciar pessoas":** a folha (uma janela por cima da navegação) ficava montada durante a transição de ida e era remontada durante a de volta. Agora ela sai no toque e reaparece quando a tela da viagem volta ao primeiro plano, com as marcações preservadas e a lista atualizada.
- **Verificação:** `testDebugUnitTest` com 54 classes / 315 testes / 0 falhas, incluindo dois testes novos (`CardDeletePreservesHistoryRobolectricTest`: exclusão de cartão com FKs reais e a migração 41→42). O comportamento do teclado, da rolagem e da navegação depende de validação em dispositivo (TEST_CHECKLIST seção 55).
- Arquivos: `UtilizacaoEntity.kt`, `AppDatabase.kt`, `AppMigrations.kt`, `CardDao.kt`, `UtilizacaoDao.kt`, `CardRepository.kt`, `UtilizacaoRepository.kt`, `BackupManager.kt`, `CardsViewModel.kt`, `CardEditViewModel.kt`, `CardDeleteDialog.kt`, `RegistrarUtilizacaoViewModel.kt`, `HistoryViewModel.kt`, `LoungeDetailViewModel.kt`, `LoungeDetailScreen.kt`, `PeoplePickerSheet.kt`, `TravelEditScreen.kt`, `strings.xml` (pt/en/es), `app/schemas/.../42.json`.

## [3.3.69] — 2026-11-14

### Correção: teclado cobria o formulário "Cadastrar nova pessoa" em Selecionar pessoas

Sem mudança de banco, de backup nem de regras de negócio.

- **Problema:** na folha "Selecionar pessoas" da edição de viagem, ao tocar em "Cadastrar nova pessoa" e abrir o teclado, o campo de nome e os botões Cancelar/Salvar ficavam atrás do teclado.
- **Causa:** a folha modal roda em uma janela própria e o conteúdo não aplicava o inset do teclado (IME) nem rolava; com a lista (até 320dp) mais o formulário, a altura restante ficava menor que o conteúdo.
- **Correção:** o conteúdo da folha agora usa `imePadding()` (antes de `navigationBarsPadding()`, para não somar a barra de navegação duas vezes) e `verticalScroll`. Com o teclado aberto o conteúdo se ajusta à área disponível e rola, mantendo nome e Salvar acessíveis; o cadastro e a seleção da pessoa seguem o fluxo de antes.
- Arquivo: `PeoplePickerSheet.kt`. Nenhum outro formulário foi alterado.

## [3.3.68] — 2026-11-14

### Companheiros de viagem: viagens futuras e em andamento também contam

Sem mudança de banco (versão 41) nem de formato de backup.

- **Regra anterior:** as estatísticas de companheiros (e o ranking) consideravam só viagens concluídas (`endDate < hoje`).
- **Regra nova:** consideram **todas as viagens cadastradas** — realizadas, em andamento e futuras. Uma viagem futura já cadastrada passa a contar imediatamente, para o total de companheiros, as viagens compartilhadas, os dias juntos (mesma contagem inclusiva, agora também sobre as viagens futuras), o companheiro mais frequente e o ranking. Os cinco indicadores usam o mesmo conjunto de viagens, para o ranking nunca somar mais viagens do que o total geral.
- **Canceladas e excluídas:** o modelo de viagem (`TravelEntity`) não tem estado "cancelada", então não há o que excluir por esse critério; uma viagem excluída é removida de fato (`DELETE` em `travels`, com os vínculos e as despesas indo junto por CASCADE) e portanto nunca entra. Nada foi criado para isso.
- **Preservado:** ranking denso, cinco primeiras posições distintas com todos os empatados, desempate apenas visual, uma viagem conta uma vez no total e uma vez por companheiro, identificação por id global, pessoas inativas continuam contando, proprietário nunca entra e vínculos legados sem pessoa global continuam ignorados.
- **Tela Pessoas:** passou a mostrar só o total de viagens vinculadas, o mesmo número que as estatísticas agora usam (o texto "· N concluídas", introduzido na v3.3.67, deixou de fazer sentido e foi removido junto com seus textos). A regra de exclusão (só sem vínculos) não mudou.
- As demais estatísticas do Perfil (Viagens, Destinos, Voos, Hospedagens, Aluguel de veículos, Outros transportes e o resumo) continuam considerando apenas viagens concluídas.
- Arquivos: `TravelerProfileCalculator.kt` (`buildCompanionStats` recebe todas as viagens), `PersonTripCounts.kt`, `PeopleViewModel.kt`, `PeopleScreen.kt`, `strings.xml` (pt/en/es). Testes não executados, conforme instrução.

## [3.3.67] — 2026-11-14

### Estatísticas de companheiros consistentes, ranking de cinco posições e backups reorganizados em 11 categorias

Banco Room continua na versão 41 (sem migration). Formato de backup `BackupSection.FORMAT_VERSION` **11 → 12**, sempre compatível com backups anteriores.

**1. Consistência das estatísticas de companheiros**
- **Causa raiz comprovada no código:** a tela Pessoas contava TODOS os vínculos da pessoa (`COUNT(*)` em `trip_participants`, inclusive viagens futuras ou em andamento), enquanto o Perfil do Viajante contava só viagens CONCLUÍDAS (`endDate < hoje`) e era calculado uma única vez ao abrir a tela. Eram dois critérios e duas fontes — não havia cache a invalidar.
- **Correção na origem:** o `COUNT` da `PersonDao` foi removido. A contagem por pessoa vem de uma única função, `personTripCounts` (`domain/util/PersonTripCounts.kt`), por id global; o critério de "concluída" é um só (`TravelEntity.isCompletedTrip`), também usado pelo Perfil. A tela Pessoas agora observa pessoas + viagens + vínculos (`PeopleViewModel`) e mostra o total vinculado; quando há viagens ainda não concluídas, mostra também quantas já foram concluídas ("11 viagens · 9 concluídas") — esse segundo número é exatamente o que o Perfil conta. A regra de exclusão (só sem vínculos) continua baseada no total vinculado.
- `TravelerProfileViewModel` deixou de ser um instantâneo único: recalcula quando viagens, vínculos ou pessoas mudam. Inclusão, remoção, substituição, inativação, reativação e edição de viagens passam a refletir nas estatísticas. Regras de cálculo (companheiros distintos, viagens compartilhadas, dias juntos, mais frequente, proprietário fora) não mudaram.

**2. Ranking com as cinco primeiras posições distintas**
- A seleção antes cortava na 5ª PESSOA (e os empatados dela), o que podia esconder a 5ª posição. Agora vale `position <= 5` no ranking denso, com todos os empatados de cada posição (dez empatados em 4º entram os dez e ainda a 5ª posição). Sem `take(5)` e sem desempate artificial; o "mais frequente" e os totais não mudaram.

**3. Backups local e em nuvem: 11 categorias**
- **Categorias:** Configurações e Preferências, Salas VIP, Cartões, Programas de Acesso, Histórico de Utilizações, Voos, Companhias Aéreas, **Viagens**, **Pessoas**, **Despesas e Acertos**, **Guia de Viagem**. As 8 chaves antigas (`settings, lounges, cards, programs, history, flights, airlines, travels`) não mudaram; novas: `people`, `expenses`, `guide`. A divisão vale na exportação e na restauração (local e nuvem usam o mesmo `BackupManager`).
- **Viagens** = viagens, destinos, hospedagens, aluguéis, outros transportes, vínculos com voos e vínculos de viajante. **Pessoas** = `people`. **Despesas e Acertos** = despesas, rateios, acertos e fechamentos. **Guia de Viagem** = registros do guia. Restaurar uma categoria não apaga as outras: Viagens sem Despesas guarda e devolve as despesas das viagens que continuam existindo (antes o `CASCADE` as apagava); Pessoas sozinha preserva quem ainda está vinculado a viagens locais; vínculos cujo `personId` não existe localmente são religados pelo nome.
- **Compatibilidade:** `BackupSection.sinceVersion` (novas categorias = 12) e `BackupData.availableSections()`. Em arquivos anteriores à v12, Pessoas/Despesas/Guia vinham agrupados em Viagens: ficam disponíveis só se Viagens está no arquivo E o campo do módulo existia. Os campos dos módulos novos (`people`, `expenses`, `expenseShares`, `settlements`, `expenseClosures`, `travelGuideEntries`) passaram a ser anuláveis — ausente (null) ≠ lista vazia, então um backup antigo nunca apaga dados locais de um módulo que ele não conhecia. Backups novos gravam `null` para as categorias não exportadas.
- **Importação só oferece o que o arquivo contém** (`BackupManager.inspect` → diálogo; na nuvem o backup é lido antes de abrir o diálogo, e se não for possível ler, oferece todas e a restauração ignora as ausentes). Mantidos "Selecionar tudo"/"Limpar seleção" e a seleção múltipla.
- **Dependências:** Histórico de Utilizações exige Cartões, Programas de Acesso e Salas VIP; Despesas e Acertos exige Viagens. O diálogo mostra "Requer: …", marcar traz as exigidas e desmarcar uma exigida desmarca a dependente. Salvaguarda no motor: se a restauração deixaria referências inexistentes, falha com `BackupDependencyException` (mensagem clara, nada é gravado) em vez de estourar a FK — nenhum registro é descartado.
- **Configurações e Preferências** passou a incluir, além de nome/cor/idioma/formatos/recorde: **tema "Seguir o sistema"** (agora exporta `themePreferenceSet` — antes voltava para escuro), backup automático semanal, Backup no Modo Viagem, filtros da lista de Salas VIP e "ocultar valores" de Despesas. Campos opcionais: backup antigo nunca sobrescreve a preferência atual. Continuam FORA do arquivo: conta/e-mail Google, tokens, último erro e marcadores de migração/seed.
- **Backup automático:** `AutoBackupScheduler` passou a observar as preferências que entraram no backup (tema, filtros, "ocultar valores", ordem personalizada de companhias, preferências de backup, provedor de voos e recorde do minigame). Frequência e política de execução não mudaram.
- **Importação local não dispara backup automático intermediário:** `SettingsViewModel.importBackup` usa o mesmo `suppressAutoBackup` da restauração em nuvem.
- **Testes:** nenhum teste foi executado, criado ou atualizado, conforme instrução. Atenção: os fontes de teste existentes que montam `BackupManager` (novo parâmetro `cloudBackupPreferences`) ou leem `BackupData.expenses/travelGuideEntries` (agora anuláveis) precisam de ajuste mecânico antes de `testDebugUnitTest` voltar a compilar — ver `KNOWN_ISSUES.md`.

## [3.3.66] — 2026-11-14

### Ajustes na gestão de Pessoas e no Perfil do Viajante

Sem mudança de schema (banco continua na versão 41), de formato de backup ou de arquitetura.

- **Confirmação antes de inativar uma pessoa** (Configurações → Cadastros → Pessoas): o ícone de inativar agora abre um alerta explicando que a pessoa deixa de aparecer na seleção de novas viagens, continua vinculada às viagens anteriores, o histórico é preservado e ela segue contando nas estatísticas de companheiros. **Cancelar** não altera nada; **Inativar** confirma. O mecanismo de inativação/reativação, as regras de exclusão definitiva e a proteção do proprietário não mudaram.
- **Participantes em ordem alfabética na edição da viagem:** a lista da seção "Viajantes" mostra o proprietário primeiro e os demais em ordem alfabética crescente (sem diferenciar maiúsculas/acentos), qualquer que seja a ordem de seleção, e se reordena ao adicionar/remover. Só apresentação: a lista do rascunho, os ids e os vínculos gravados não são reordenados.
- **Capitalização e iniciais dos nomes (`domain/util/PersonName.kt`):** a primeira letra da palavra depois de um parêntese de abertura também fica maiúscula ("Christian (gedes)" → "Christian (Gedes)"), mantidas as regras de partículas e os acentos. As iniciais do avatar passam a ser a 1ª letra do primeiro nome + a 1ª letra do último nome; se o último elemento estiver entre parênteses vale a 1ª letra do conteúdo, nunca o "(" ("Christian (Gedes)" → CG, "Daniel Fernandes Poiares" → DP, "Alex Sander" → AS, "Valmi Junior" → VJ, "Josué" → J). A lógica continua em um único lugar e vale para a tela Pessoas, a seleção na viagem e o ranking do Perfil.
- **Nomes já gravados são normalizados uma vez por abertura (idempotente):** `PersonRepository.normalizeStoredNames()`, chamado pelo `DatabaseSeeder`, leva as pessoas já cadastradas à regra atual (necessário para "Christian (gedes)" aparecer como "Christian (Gedes)"). Só o nome da pessoa e o nome exibido dos vínculos mudam; snapshots de Despesas e ids não são tocados.
- **Perfil do Viajante — área inferior:** o último card ("Companheiros de viagem") ficava parcialmente sob a barra de navegação do Android. O respiro final da lista agora soma o inset de `WindowInsets.navigationBars` (mesmo padrão de `ManageCloudBackupsScreen`), só nesta tela; tamanho e posição dos cards não mudaram.
- **Ranking de companheiros em ranking denso:** a posição passa a ser a quantidade de valores distintos de viagens maiores que o da pessoa, mais um — empatados dividem a posição e a seguinte é sempre o próximo número (1º, 2º, 3º, 3º, 4º, 4º...; antes saltava para 5º). A correção está na lógica (`buildCompanionStats`), não só na exibição. A seleção do top 5 (com todos os empatados na 5ª pessoa), o "mais frequente" e todos os totais continuam como estavam.
- **Testes:** conforme instrução, nenhum teste automatizado ou manual foi executado nem criado nesta versão.

## [3.3.65] — 2026-11-14

### Cadastro Global de Pessoas, seleção de pessoas nas viagens e Companheiros de viagem

Banco Room **40 → 41** (migration `MIGRATION_40_41`, automática e transacional). Formato de backup `CURRENT_VERSION` **10 → 11**, sempre compatível com backups antigos.

- **Cadastro Global de Pessoas:** nova entidade `PersonEntity` (tabela `people`: `id`, `name`, `isActive`, `isOwner`, `createdAt`) — a mesma pessoa é cadastrada uma única vez e reutilizada em várias viagens. Só o nome é guardado (sem telefone, e-mail, documento ou foto); detalhes de identificação ficam no próprio nome ("Rafael Trabalho", "Maria Prima"). O avatar é gerado pelas iniciais.
- **Vínculo pessoa↔viagem = `TripParticipantEntity`, mantido:** ganhou `personId` (opcional) e o índice único `(tripId, personId)` — uma pessoa aparece uma única vez por viagem. O **id de cada viajante de viagem nunca foi reescrito**: Despesas (`paidByParticipantId`, `ExpenseShareEntity.participantId`) e seus snapshots de nome continuam intactos, assim como `ExpenseSplitCalculator`, o pagador padrão e os indicadores financeiros.
- **Padronização de nomes (`domain/util/PersonName.kt`, ponto único):** 1ª letra de cada palavra maiúscula e o resto minúsculo; `em, de, do, da, dos, das, e, von, van, del` ficam minúsculas no meio do nome (nunca na primeira nem na última palavra); acentos preservados; espaços repetidos removidos; depois de hífen/apóstrofo a letra seguinte também é maiúscula. Aplicada no cadastro, na edição, na migração, na restauração de backups antigos e na sincronização do nome vindo de Configurações.
- **Migração automática dos viajantes existentes:** cada nome distinto vira uma pessoa global. Nomes iguais após normalização (maiúsculas/minúsculas, espaços das pontas e repetidos — **sem remover acentos, sem aproximação**) são a mesma pessoa (regra de agrupamento aprovada para esta migração inicial). `PersonLinkPlanner` (`domain/util`) concentra a regra e é reutilizada pela restauração de backups anteriores. Os nomes exibidos nos vínculos passam a espelhar o nome padronizado; snapshots de Despesas não são tocados.
- **Proprietário:** pessoa global especial de **id fixo** (`PersonEntity.OWNER_ID`), criada automaticamente (migration, `DatabaseSeeder`, tela de Pessoas e edição de viagem). Nome vindo **exclusivamente** de Configurações (`PersonRepository.syncOwnerName`, chamado ao alterar o nome, ao abrir o app e após restaurar viagens/configurações); exibido como `Nome (Você)` ou, sem nome, apenas `Você`. Sempre presente e marcado em toda viagem, não pode ser desmarcado, excluído, inativado nem cadastrado manualmente como outra pessoa (nome igual ao dele é recusado). As guardas existem também nas queries do `PersonDao` (`isOwner = 0`).
- **Exclusão e inativação:** exclusão definitiva só para quem nunca teve viagem (`PersonDao.deleteIfUnused` verifica os vínculos na própria query); quem já participou só pode ser inativado — some da seleção de novas viagens (inclusive ao duplicar uma viagem), continua nas viagens anteriores e nas estatísticas, e pode ser reativado. Nomes iguais entre pessoas do cadastro são recusados no cadastro/edição manual.
- **Nova tela Configurações → Cadastros → Pessoas:** o bloco **Cadastros** passou a ficar logo depois do bloco **Aparência**, com uma terceira linha "Pessoas". A tela segue o padrão visual de Configurações de Voos (avatar com iniciais, nome, quantidade de viagens, ações), lista pessoas ativas, adiciona/edita nome, inativa, exclui (quando permitido) e mostra as inativas em seção recolhível com "Reativar". Rota `Screen.People` (`people`), sem aba nem botão novo no topo de Viagens.
- **Seleção de pessoas na viagem:** a seção "Viajantes" da criação/edição de viagem deixou de ter campo de digitação; lista as pessoas escolhidas (avatar, nome, remover) e o botão **Selecionar pessoas**, que abre uma `ModalBottomSheet` (padrão de `TravelFlightLinkPicker`) com busca, seleção múltipla, contador, "Cadastrar nova pessoa" (cria a pessoa global e já a marca), "Gerenciar pessoas" e Confirmar. Nada é gravado até "Salvar" da viagem. O estado do seletor e o rascunho vivem no `TravelEditViewModel`, então ir a "Pessoas" e voltar não perde nada, e a lista da folha atualiza sozinha. Uma pessoa inativada durante a edição **permanece** no rascunho e continua visível e marcada no seletor. Quem sai e volta na mesma edição reaproveita o mesmo id de vínculo. No onboarding o atalho "Gerenciar pessoas" não existe (a tela roda fora do NavHost).
- **Backup/restauração:** `BackupData.people` (segue a seção Viagens, como os viajantes) e `travelParticipants[].personId`. Backup anterior (sem esses campos) tem as pessoas reconstruídas pela mesma regra da migration; o proprietário é sempre reconstruído com o id fixo. `AutoBackupScheduler.TRACKED_TABLES` ganhou `people`.
- **Companheiros de viagem (Perfil do Viajante):** novo cartão expansível "Companheiros de viagem" (mesmo padrão dos demais) com 5 indicadores — total de companheiros, viagens compartilhadas, dias viajando juntos, companheiro mais frequente e ranking dos 5 mais frequentes. Regras: identificação sempre pelo **id global**; só viagens **concluídas** (`endDate < hoje`, como o resto do Perfil); duração **inclusiva** em dias (mesma regra de "dias fora de casa"); o proprietário nunca entra; cada viagem conta uma vez no total geral (nunca somado a partir do ranking individual); pessoas inativas continuam contando; vínculos legados sem pessoa global são ignorados; empates dividem a posição (1º, 1º, 3º), todos os empatados no 1º lugar aparecem como "mais frequente", e o ranking passa de cinco só para preservar um empate na 5ª posição. Nada de voos compartilhados.
- **Renomear uma pessoa** atualiza o nome exibido em todos os vínculos (trechos de viagem, formulário de despesas); os snapshots já gravados em despesas e parcelas ficam como estavam (mesmo comportamento já existente na renomeação do proprietário).
- **Arquivos novos:** `PersonEntity.kt`, `PersonDao.kt`, `PersonRepository.kt`, `PersonName.kt`, `PersonLinkPlanner.kt`, `PersonAvatar.kt`, `PeopleScreen.kt`, `PeopleViewModel.kt`, `PeoplePickerSheet.kt`. **Principais alterados:** `TripParticipantEntity/Dao/Repository`, `AppDatabase`, `AppMigrations`, `AppModule`, `DatabaseSeeder`, `BackupManager`, `BackupModels`, `AutoBackupScheduler`, `SettingsScreen/ViewModel`, `AppNavGraph`, `Screen`, `TravelEditScreen/ViewModel`, `TravelerProfileCalculator/ViewModel/Screen`, `TravelerProfile` (modelo), `strings.xml` (pt/en/es).
- **Testes:** conforme instrução, nenhum teste automatizado ou manual foi executado nesta versão. Os fontes de teste existentes foram apenas ajustados para continuar compilando (novos parâmetros de construtor de `BackupManager` e `DatabaseSeeder`) e a compilação foi verificada.

## [3.3.64] — 2026-11-10

### Rodada de melhorias incrementais — correções de integridade, backup e alertas

Resultado de uma análise completa do projeto (código + documentação). Nenhuma mudança de schema do banco, de formato de backup ou de arquitetura.

- **Editar um voo não apaga mais o vínculo com a despesa:** `FlightsViewModel.saveFlight()` reconstruía o `FlightEntity` só com os campos do formulário — `linkedExpenseId` voltava a `null` e `createdAt` era sobrescrito a cada edição. Com isso, a "prevenção de duplicidade" de `TravelDetailViewModel.resolveFlightExpenseAction()` nunca funcionava: reeditar um voo já com despesa oferecia "criar despesa" de novo. Agora a edição lê o voo existente e preserva `linkedExpenseId`, `createdAt` e `hiddenFromActive`.
- **Voo oculto de "Voos Ativos" não recebe mais alertas e continua oculto ao ser editado (decisão do usuário nesta rodada):** antes, os alertas cancelados na exclusão voltavam na abertura seguinte do app (`AlarmReconciler` reagendava todo voo futuro) e editar o voo pela viagem o fazia reaparecer na lista. `AlarmReconciler.rescheduleAll()` agora cancela/pula voos com `hiddenFromActive`, e `saveFlight()` não agenda alertas para eles.
- **Backup automático: 7 tabelas passaram a marcar "alterações pendentes":** `AutoBackupScheduler` só observava 14 tabelas — faltavam `expenses`, `expense_shares`, `settlements`, `expense_closures`, `trip_participants`, `travel_destination` e `travel_guide_entries`, todas incluídas no backup. Alterar só despesas/viajantes/destinos/guia não marcava pendência, e o backup semanal era pulado. A lista virou `AutoBackupScheduler.TRACKED_TABLES`; formato de data/hora também passou a contar como alteração de configurações.
- **Checksum de backup à prova de evolução do modelo:** a verificação recalculava o SHA-256 reserializando o arquivo com o modelo da versão atual (`encodeDefaults = true`) — o próximo campo acrescentado a qualquer entidade faria todo backup já gravado com checksum (local e nuvem) ser rejeitado como "corrompido". `BackupManager` agora aceita também o hash calculado sobre a árvore JSON do próprio arquivo, que não depende do modelo. Formato do arquivo inalterado; adulteração continua rejeitada.
- **Alarme exato também no Android 8–11:** `FlightNotificationManager.scheduleAlert()` exigia `SDK >= S` para usar `setExactAndAllowWhileIdle`, deixando Android 8 a 11 (onde alarme exato não depende de permissão) sempre em alarme inexato.
- **ISSUE-012 resolvida:** valor JSON `null` da API de voos não vira mais o texto "null" (`parseFlightLookupResult` em `CloudRunFlightProvider.kt`); a conexão HTTP passa a ser fechada também em respostas diferentes de 200.
- **DEBT-007 resolvida:** horas de check-in `0` (ou vazio) em uma companhia voltam ao padrão de 48h em vez de serem salvas. Salvar uma companhia agora reagenda os alertas dos voos já cadastrados na hora (`AlarmReconciler.rescheduleAll()`), em vez de só na abertura seguinte do app.
- **ISSUE-003 encerrada como decisão de produto (sem mudança de código):** o selo "Acesso" continua significando "um cartão seu cobre esta sala", independente de saldo — confirmado pelo usuário nesta rodada. O saldo real continua no detalhe da sala.

### Testes

- Novos: `FlightAlarmSchedulingRobolectricTest`, `AutoBackupTrackedTablesRobolectricTest`, `FlightLookupParsingRobolectricTest`; casos novos em `BackupIntegrityChecksumRobolectricTest` e `FlightSaveFlowRobolectricTest`.
- A suíte não completava mais: `HomeLastDayMessageRobolectricTest` travava para sempre esperando um estado que a regra atual não produz ("desaparecimento com voo de volta"). Corrigidos também testes defasados em relação a regras já documentadas ou dependentes de data fixa/corrida de threads: `HomeNextTripLoungesRobolectricTest`, `ExpensesSummaryStatusRobolectricTest`, `ExpenseFormPrefillRobolectricTest`, `ExpenseFormTravelModeBackupRobolectricTest`. Nenhum deles apontava defeito no app. `ExpensesEmptyStateRobolectricTest` continua intermitente (ver `KNOWN_ISSUES.md` DEBT-005), mas agora falha com mensagem em vez de travar a execução.

## [3.3.63] — 2026-11-06

### Retrospectiva Anual — módulo removido completamente

- A pedido explícito ("não estou satisfeito com o módulo de retrospectiva"), toda a funcionalidade de Retrospectiva Anual foi removida do aplicativo: o card de entrada na Home e no Perfil do Viajante, o diálogo de apresentação (cartões de viagens/mundo/voos/rotas/salas/transportes/despesas/destaques, infográfico final e compartilhamento de imagem), a notificação anual de 1º de janeiro e o deep link `loungeflightcontrol://retrospective`.
- Arquivos dedicados excluídos: `RetrospectiveData.kt`, `RetrospectiveLoader.kt`, `RetrospectiveCalculator.kt`, `RetrospectiveDialog.kt`, `RetrospectiveImageGenerator.kt`, `RetrospectiveNotificationSignal.kt`, `RetrospectiveTheme.kt`, `res/xml/retrospective_file_paths.xml`.
- Integrações revertidas sem afetar nenhuma outra funcionalidade: `HomeViewModel`/`HomeScreen`, `TravelerProfileViewModel`/`TravelerProfileScreen` (card e carregamento), `FlightNotificationManager`/`AlarmReconciler` (alarme anual e seu reagendamento), `AppNavGraph` (deep link e listener de intent), `AndroidManifest.xml` (intent-filter do host `retrospective` e o `FileProvider` que só existia para compartilhar a imagem-resumo, hoje sem nenhum outro uso no app).
- Visibilidade `internal` revertida para `private` em `TravelerProfileCalculator.kt` (`MIN_FOR_COMPARISON`, `singleMostCommonOrNull`, `transportTypeLabel`) e `TravelDetailScreen.kt` (`transportTypeIcon`) — ampliações feitas unicamente para a Retrospectiva reaproveitar essas regras, agora sem motivo para existir. As duas funções adicionadas em `AirportUtils.kt` especificamente para a distância aérea estimada da Retrospectiva (`airportByIata`, `haversineDistanceKm`) também foram removidas, por não terem nenhum outro chamador.
- Todas as strings `retrospective_*`/`notif_retrospective_*` (incluindo os `<plurals>`) removidas das 3 localizações (pt-BR, en, es) — nenhuma outra string foi tocada.
- Nenhuma mudança de schema do banco de dados: o módulo nunca teve entidade/tabela própria no Room.

## [3.3.62] — 2026-11-06

### Retrospectiva — correção do dimensionamento da imagem, apresentação de indicadores e notificação anual

- **Causa raiz real do corte na imagem compartilhada:** o bitmap era criado com `WIDTH` em pixels brutos (1080), mas todo o layout interno (colunas, chips, textos alinhados à direita) já calculava posições assumindo uma tela de `WIDTH * density` pixels — em qualquer aparelho com densidade > 1 (praticamente todos), a 2ª coluna e os textos à direita ficavam desenhados além da borda direita do bitmap real. Corrigido criando o bitmap já na largura real usada pelo cálculo. Também corrigida uma sobra de espaço vazio na parte inferior (a altura total reservava um rodapé maior do que o efetivamente desenhado) e adicionado corte seguro (reticências) no título de cada grupo, para nunca estourar a largura do card mesmo com um nome de categoria muito longo.
- **"Mês com mais viagens":** passou de duas informações soltas nas pontas do card para uma única linha "Agosto · 2 viagens", com o mês em destaque e a quantidade em cor Accent — mesmo cálculo de sempre, só a apresentação mudou.
- **"Destaques da sua jornada"** (antes "Recordes e curiosidades", que a tela do usuário mostrava cortado): título alterado por pedido explícito, espaçamento entre o título e o primeiro card aumentado para nunca ficar colado, mesmos 4 indicadores (viagem mais longa, mais curta, primeiro e último destino) preservados.
- **Notificação anual da Retrospectiva (nova):** todo 1º de janeiro, às 12h, uma notificação "Trip Control — Sua retrospectiva chegou!" é disparada — tocar nela abre o app direto na Home e, assim que a retrospectiva daquele ano carregar, abre automaticamente (sem o usuário precisar procurar). Reaproveita 100% a infraestrutura de alarmes/notificações já existente (`AlarmManager`/`FlightAlarmReceiver`/canal `flight_alerts`) — nenhum mecanismo novo. O reagendamento para o próximo ano acontece sozinho a cada reconciliação periódica já existente (a cada 12h, no boot e a cada abertura do app), sempre com o mesmo identificador de alarme fixo, nunca duplicando. Não altera em nada a regra de disponibilidade da retrospectiva na Home (1-15/jan) nem no Perfil do Viajante (ano inteiro) — é só mais um ponto de entrada.
- Nenhum indicador, cálculo, dado ou regra de negócio foi alterado.

## [3.3.61] — 2026-11-06

### Retrospectiva — causa raiz real do botão Compartilhar encontrada e corrigida; resumo final reformulado em infográfico

- **Causa raiz definitiva do botão Compartilhar "sem resposta":** as zonas de toque invisíveis de avançar/voltar entre cartões estavam desenhadas **por cima** do conteúdo de cada página (incluindo a tela final) — qualquer toque nos botões "Compartilhar"/"Fechar" (que ocupam a largura toda) era na verdade interceptado por essas zonas de navegação por baixo deles, nunca chegando ao botão de verdade. Corrigida a ordem de desenho: as zonas de navegação agora ficam atrás do conteúdo — elementos com seu próprio toque (como os botões da tela final) passam a interceptar o toque primeiro; áreas sem nenhum controle próprio continuam repassando para avançar/voltar, exatamente como antes. As duas tentativas de correção anteriores (rodadas v3.3.59/v3.3.60) haviam corrigido o fluxo de geração/compartilhamento em si (que já estava correto), mas não esse problema de sobreposição de toque — por isso o botão continuava, na prática, sem resposta.
- **Resumo final reformulado em infográfico:** a tela final deixou de ser uma lista de texto corrido e virou cartões compactos em grade de 2 colunas, agrupados em 6 categorias (Minhas viagens, Destinos, Experiência aérea, Rotas, Despesas, Recordes e destaques), com números grandes em destaque, rótulos pequenos e ícones discretos por categoria — mesmos indicadores e valores já calculados, nenhum dado novo. Salas VIP e Outros transportes continuam com seus próprios cartões dedicados na sequência, fora deste resumo final.
- **Imagem compartilhada reformulada junto:** `RetrospectiveImageGenerator.kt` desenha a mesma grade de 2 colunas por categoria, com altura calculada dinamicamente pelo conteúdo real — nunca uma captura da tela, sempre o resumo completo, usando a mesma função de montagem de conteúdo da tela final (`buildRetrospectiveSummaryGroups`), garantindo que os dois nunca divirjam.
- Nenhum indicador, cálculo, dado ou regra de negócio foi alterado.

## [3.3.60] — 2026-11-06

### Retrospectiva — correções de apresentação, tela final consolidada e compartilhamento definitivamente funcional

- **Causa raiz dos placeholders brutos (`%d dias`, `%1$d aeroportos` etc.) encontrada e corrigida:** todas as chamadas a `pluralStringResource(...)` nos 10 cartões usavam a sobrecarga de 2 argumentos do Compose — que **não substitui** o `%d`/`%1$d` pelo valor, só seleciona a forma singular/plural e devolve o texto com o marcador literal ainda dentro. Corrigido para a sobrecarga de 3 argumentos (`pluralStringResource(id, quantidade, quantidade)`), a mesma já usada corretamente em outras telas do app (ex.: Perfil do Viajante). Afeta pt-BR e en-US igualmente (o bug era na chamada Kotlin, não nos recursos de string).
- **Trajetória do cartão "Voos" corrigida:** antes era uma reta (`drawLine` ponto a ponto) com o ícone do avião posicionado por `Alignment.TopEnd` — dois sistemas de coordenadas diferentes (pixels do Canvas vs. Alignment do Box), por isso o avião ficava visualmente solto da linha. Agora é uma curva única (`Path`/`quadraticBezierTo`), com o avião ancorado exatamente na ponta da curva (mesmo sistema de coordenadas) e rotacionado pela tangente real da curva.
- **Tela final virou um resumo consolidado de verdade:** em vez de só uma mensagem de encerramento, agora lista — em seções, agrupadas exatamente como os 8 cartões de dados — todos os indicadores efetivamente apresentados na retrospectiva daquele usuário (viagens, mundo visitado, voos, rotas, salas VIP, outros transportes, gastos, recordes), com rolagem vertical quando o conteúdo é maior que a tela. Seção sem dado continua simplesmente omitida.
- **Botão Compartilhar — causa real do "nenhuma ação acontece" corrigida:** havia uma corrida entre a geração automática da imagem (disparada ao chegar no último cartão) e o toque do usuário — se o toque acontecesse enquanto a imagem ainda estava sendo gerada, caía num branch silencioso sem nenhum feedback. Agora geração e compartilhamento vivem na mesma linha de execução: tocar durante a geração só marca "compartilhar assim que terminar" (nunca um toque sem efeito nenhum); tocar com a imagem pronta compartilha na hora; falha em qualquer etapa mostra mensagem de erro com "Tentar novamente".
- **Imagem compartilhada agora é o resumo completo, não um recorte:** o gerador de imagem foi reescrito para usar exatamente a mesma função que monta o conteúdo da tela final (nunca diverge do que o usuário viu), com altura calculada dinamicamente pelo conteúdo real — pode ultrapassar a altura de uma tela, nunca é uma captura da área visível.
- Transição Fade entre cartões (implementada na rodada anterior) permanece sem alteração — já atendia ao pedido.
- Nenhum indicador, cálculo, dado, sequência de cartões ou regra de negócio foi alterado.

## [3.3.59] — 2026-11-05

### Retrospectiva Anual — redesign completo, compartilhamento corrigido, acesso permanente no Perfil do Viajante

- **Identidade visual nova:** todos os 10 cartões, a imagem-resumo, a barra de progresso e os elementos de navegação foram redesenhados seguindo rigorosamente a referência de design (`dados/Referencias/Redesign retrospectiva Trip Control.zip`) — estética de "cartão de embarque" (serrilha/linha tracejada, arco de rota, baliza âmbar), numerais heróis, graticule de fundo, linha de voo com progresso. A cor Accent do usuário agora é ajustada automaticamente para garantir contraste ≥ 4,5:1 contra o fundo (exclusivo da Retrospectiva — o tema global do app não foi alterado). Transições com efeito Fade entre cartões, preservando toque/deslize.
- **Compartilhamento corrigido:** o botão "Compartilhar" no cartão final agora efetivamente gera a imagem (automaticamente, ao alcançar o último cartão), prepara uma URI segura via `FileProvider` e abre o mecanismo nativo de compartilhamento do Android (`image/png`). Falhas de geração ou de abertura do compartilhamento mostram feedback e permitem tentar novamente — o botão nunca mais fica sem resposta.
- **Imagem-resumo redesenhada:** mesma identidade visual dos cartões, layout adaptativo (indicadores de salas VIP/gastos somem quando não há esse dado, sem deixar buracos).
- **Acesso permanente no Perfil do Viajante:** novo card no topo da tela (antes do primeiro card de estatística), disponível o ano inteiro — ao contrário da Home, que continua mostrando o acesso só entre 1º e 15 de janeiro. Sempre aponta para a retrospectiva do ano anterior, recalculado automaticamente a cada virada de ano. Reaproveita a mesma experiência/componente da Home, sem duplicar implementação (`RetrospectiveLoader.kt`, novo, compartilhado pelas duas telas).
- Nenhum indicador, cálculo, dado ou regra de negócio da Retrospectiva foi alterado nesta rodada — só a apresentação visual, o compartilhamento e este novo ponto de acesso.

## [3.3.58] — 2026-11-05

### Viagens — Destaque visual de viagens em andamento

- O card de cada viagem na tela de listagem agora ganha um contorno na cor Accent selecionada (borda mais grossa, mesma forma/raio/cores de fundo de sempre) quando a data atual do dispositivo está dentro do intervalo `startDate`–`endDate` da viagem, inclusive em ambas as pontas. Recalculado a cada abertura da tela — nunca depende de edição manual.

### Retrospectiva Anual (nova funcionalidade)

- Entre 1º e 15 de janeiro, um novo card "Retrospectiva [ano anterior]" aparece na Home, abaixo dos indicadores (Viagens/Voos/Salas/Cartões) e acima do card de "próxima viagem" — funcionalidade permanente e dinâmica, recalcula o ano automaticamente a cada virada de ano, sem necessidade de atualização manual anual. Só aparece quando há algum dado real para o ano em questão.
- Ao tocar, abre uma experiência em tela cheia, em sequência de cartões animados (padrão "Stories"): toque nas laterais para avançar/voltar, deslize horizontal, barra de progresso segmentada no topo, botão de fechar — respeitando tema claro/escuro, cor Accent, áreas seguras e o idioma selecionado (pt-BR/en-US/es).
- Conteúdo: abertura com o ano; viagens realizadas, dias/noites viajando e mês mais movimentado; cidades/países visitados, destino mais visitado e divisão nacional/internacional (por campo estruturado de país, nunca heurística de texto); voos realizados, companhias utilizadas; aeroportos/rota mais repetida e uma estimativa de distância aérea (fórmula de Haversine sobre o catálogo de aeroportos já existente); acessos a salas VIP, salas distintas e programa mais usado (sem associar o acesso a nenhuma viagem — esse vínculo não existe no banco); outros meios de transporte registrados; gastos do ano por moeda (nunca somando moedas diferentes) e categoria de maior gasto; recordes (viagem mais longa/curta, primeiro/último destino do ano); encerramento. Qualquer cartão sem dado suficiente é omitido, nunca preenchido com zero genérico.
- Ao chegar no último cartão, uma imagem-resumo é gerada automaticamente (Canvas/Bitmap nativos do Android, sem IA, sem serviço externo, funciona offline) com os principais indicadores — compartilhável pelo mecanismo nativo do Android (`FileProvider`, `image/png`) para WhatsApp, Telegram, e-mail etc.

### Despesas — Categorização automática: lista de palavras-chave ampliada

- `ExpenseCategoryKeywordMatcher.kt` ganhou um levantamento muito mais abrangente de sinônimos/variações para todas as 8 categorias com classificação automática (Alimentação, Transporte, Hospedagem, Passagens, Compras, Lazer, Eventos, Saúde) — por exemplo "lanche"/"remédio"/"farmácia"/"exame" agora são reconhecidos, o que não acontecia antes. Nenhuma categoria nova foi criada, nenhuma despesa antiga é reclassificada, e uma escolha manual do usuário continua sempre prevalecendo sobre a sugestão automática.

## [3.3.57] — 2026-11-05

### Despesas — Proprietário como padrão na divisão + categorização automática pela descrição

- **Divisão de despesas:** ao cadastrar uma nova despesa manualmente, "Dividir entre" agora começa com apenas o **proprietário do app** selecionado (em vez de "Todos") — mesmo padrão já usado quando a despesa nasce de um vínculo com Hospedagem/Aluguel de Carro/Outro Transporte. O usuário continua livre para marcar outros participantes ou "Todos" normalmente; despesas já existentes não são afetadas.
- **Categorização automática pela descrição:** ao digitar a Descrição de uma despesa, a Categoria é sugerida automaticamente por palavras-chave locais e determinísticas (sem IA/API externa) — ex.: "almoço"/"janta"/"comida"/"água" → Alimentação; "uber"/"táxi" → Transporte; "show"/"ingresso"/"entrada" → Eventos; "parque" → Lazer (`ExpenseCategoryKeywordMatcher.kt`). Uma categoria escolhida manualmente pelo usuário nunca é sobrescrita por edições posteriores na descrição, na mesma sessão de formulário; despesas existentes com categoria já salva também não são recategorizadas automaticamente ao editar a descrição.

## [3.3.56] — 2026-10-19

### Segurança — Correções da auditoria de 18/10/2026 (`SECURITY_AUDIT_2026-10-18.md`)

- **Credenciais OAuth órfãs removidas:** os diretórios `.claude/worktrees/agent-a1548b8fad2145e81/` e `.claude/worktrees/agent-ab6efc0d1ec80ea2d/` — resíduos de worktrees Git abandonadas, não registradas (`git worktree list` não as listava), confirmadas estritamente mais antigas que a árvore atual e sem nenhum conteúdo não incorporado ao projeto — foram excluídos por completo. Continham 3 arquivos `client_secret_*.json` (tipos Android/Upload/Web) e 3 `.txt` descritivos do Google Cloud Console. Nenhum dos dois estava rastreado pelo Git (atual nem o histórico renomeado de uma reconfiguração anterior) — a exposição era só no sistema de arquivos local.
- **Chave RapidAPI removida do `BuildConfig`:** o bloco em `app/build.gradle.kts` que lia `RAPID_API_KEY` de `local.properties` e gravava `DEFAULT_RAPID_API_KEY` foi removido — nenhum build (Debug ou Release) compila mais essa chave, mesmo sem uso funcional desde a remoção de `AeroDataBoxProvider.kt`.
- **Verificação de integridade de backup:** `BackupData` ganhou `contentChecksum` (SHA-256 do conteúdo, calculado em `BackupManager.exportToJson()`/verificado em `importFromJson()`) — um backup com o conteúdo alterado sem recalcular o checksum é rejeitado antes de qualquer gravação no banco; backups anteriores a esta versão (sem o campo) continuam sendo aceitos normalmente.
- **`allowBackup` desativado:** `android:allowBackup` passou para `"false"` em `AndroidManifest.xml`; os arquivos `res/xml/data_extraction_rules.xml`/`backup_rules.xml` (que incluíam o banco Room e todo o DataStore no Backup Automático do Android) foram removidos, já sem efeito. O backup/restore próprio do app (Google Drive App Data + exportação/importação local) é um mecanismo independente e não foi afetado.
- **E-mail removido dos logs:** `GoogleAuthManager.kt` não grava mais o e-mail da conta Google conectada em `Log.i` (que roda também em builds Release) — a linha agora só informa que o login ocorreu, sem interpolar o e-mail.
- **Build Release nunca mais cai para a assinatura de Debug silenciosamente:** se `KEYSTORE_PATH` não estiver configurado/válido em `local.properties`, qualquer task de Release agora falha explicitamente, em vez de assinar o artefato com a keystore de Debug sem aviso.
- Ver `KNOWN_ISSUES.md` (seção 5.8) para o detalhamento achado-a-achado, incluindo o que permanece pendente de ação externa (rotação da chave RapidAPI; autenticação do backend Cloud Run).

## [3.3.55] — 2026-10-18

### Revertido — Restauração do pacote de ícones "2026_01"

- O ícone do launcher foi revertido para o pacote "2026_01" (ativo antes da v3.3.54), desfazendo a substituição pelo pacote "2026_02". Nenhuma referência de código precisou mudar — só os arquivos binários em `app/src/main/res/mipmap-*`.
- O pacote "2026_02" (ativo entre 17/10/2026 e 18/10/2026) foi preservado integralmente em `app/icon_backups/pacote_2026_02_ativo_ate_2026-10-18/`, seguindo o mesmo padrão de backup inerte já usado para o pacote "2026_01".

### Adicionado — Curiosidade histórica em "Estatísticas para nerds"

- Nova seção "Curiosidade histórica" exibindo a primeira versão já lançada do app (`v1.0.0`, 13/06/2026) como um marco fixo — não deriva de `BuildConfig`/`versionCode` e não é afetada pela versão instalada no aparelho.

### Corrigido — Exclusão individual de backup travado em "Gerenciar backups em nuvem"

- Tocar no ícone de exclusão individual de um backup travado/congelado abria a confirmação de exclusão (e, se confirmada, excluía o backup) sem respeitar a proteção do Lock. Corrigido: a tela agora verifica o estado de lock antes de abrir qualquer confirmação — um backup travado nunca chega a ver o diálogo de exclusão, só uma mensagem explicando que precisa ser destravado primeiro. O fluxo de exclusão de um backup destravado (incluindo o diálogo de confirmação) e o comportamento de "Excluir todos os backups" (que já preservava os travados) não foram alterados.

### Corrigido — Auditoria das Licenças de código aberto

- A tela "Licenças de código aberto" listava "Android Image Cropper" como biblioteca usada — essa dependência nunca existiu em `app/build.gradle.kts` nem é referenciada em nenhum lugar do código-fonte; removida.
- Três dependências reais, efetivamente distribuídas no APK, não apareciam na lista: **Kotlin Coroutines** (`kotlinx-coroutines-android`/`-play-services`, usada em toda a camada de `ViewModel`/repositórios), **Google Play Core** (`app-update-ktx`, usada pelo fluxo de atualização em app — `InAppUpdateChecker.kt`), e **Google libphonenumber** (usada na formatação de telefone do Guia de Viagem — `PhoneFormat.kt`). Todas adicionadas com a licença correspondente verificada (Apache 2.0 para Coroutines e libphonenumber; Termos Google para Play Core, mesmo padrão já usado para Google Play Services).

## [3.3.54] — 2026-10-17

### Alterado — Substituição do pacote de ícones do app

- O ícone do launcher (adaptativo: background/foreground/monochrome em 432×432, mais os ícones compostos `ic_launcher`/`ic_launcher_round` em todas as 5 densidades) foi substituído pelo pacote `Dados/Icones/Pacote de ícones 2026_02.zip`. Nenhuma referência de código (`AndroidManifest.xml`, `mipmap-anydpi-v26/ic_launcher*.xml`) precisou mudar — mesma estrutura de arquivos, mesmos nomes e dimensões do pacote anterior.
- O pacote anterior ("2026_01", ativo desde 20/08/2026) foi preservado integralmente em `app/icon_backups/pacote_2026_01_ativo_ate_2026-10-17/` — fora de qualquer source set do Gradle, nunca compilado, com um `README.md` explicando como restaurá-lo.

## [3.3.53] — 2026-10-17

### Corrigido — Force Close ao abrir "Estatísticas para nerds"

- A tela "Estatísticas para nerds" (introduzida na v3.3.52) encerrava o app imediatamente ao ser aberta. Causa: `AppDiagnosticsRepository.get()` lia a versão do schema e a quantidade de entidades do Room via reflexão na anotação `@Database` (`AppDatabase::class.java.getAnnotation(Database::class.java)!!`) — essa anotação tem retenção `CLASS` (confirmado via inspeção do bytecode de `androidx.room.Database`), portanto `getAnnotation()` sempre retorna `null` em runtime, e o `!!` lançava `NullPointerException` não tratada.
- Corrigido substituindo a leitura por fontes que realmente existem em runtime: a versão do schema passou a vir de `database.openHelper.readableDatabase.version` (o `PRAGMA user_version` real do banco já aberto); a quantidade de entidades passou a vir de uma nova constante `AppDatabase.ENTITY_COUNT`, mantida manualmente em sincronia com a lista `entities = [...]` da anotação. Nenhuma outra métrica da tela foi alterada.

## [3.3.52] — 2026-10-17

### Removido — Antiga tela de créditos

- O gesto de 7 toques consecutivos no bloco "Trip Control" (seção Sobre, Configurações), que abria uma tela de créditos com rolagem automática e identidade visual própria (fundo escuro fixo, efeitos de glow), foi completamente removido. `CreditsScreen.kt` e a rota `credits` foram excluídos.

### Adicionado — Telas "Licenças de código aberto" e "Estatísticas para nerds"

- A seção Sobre (Configurações) agora apresenta 3 blocos, nesta ordem: **Licenças de código aberto**, **Estatísticas para nerds** e o bloco informativo existente (nome, versão instalada e desenvolvedor — sem o gesto de 7 toques).
- **Licenças de código aberto**: nova tela convencional (tema claro/escuro, cor de destaque, componentes e rolagem padrão do app) com o mesmo conteúdo da antiga tela de créditos — bibliotecas e tecnologias (Kotlin, AndroidX, Jetpack Compose, Room, Hilt, Lottie, Android Image Cropper, kotlinx.serialization, Google Play Services), fontes de dados (IBGE, GeoNames.org, OpenFlights), APIs e serviços (AeroDataBox API), aviso legal e copyright. A antiga seção "Licenças" (sempre vazia) não foi reproduzida.
- **Estatísticas para nerds**: nova tela técnica, só números e rótulos (sem gráficos), organizada em Aplicativo (Version Name/Code, SDK mínimo/alvo — lidos em runtime via `ApplicationInfo`, nunca duplicados como literais), Banco de dados (versão do schema Room e tamanho do arquivo local, lidos via reflexão na anotação `@Database` — nunca hardcoded; contagem real de tabelas via `sqlite_master`, distinta da contagem de entidades declaradas no código), Migrações (quantidade definida no código, explicitamente rotulada como não equivalente a quantas rodaram neste aparelho), Armazenamento (espaço total ocupado pelos dados do app no dispositivo), Dados embarcados (aeroportos, cidades e Salas VIP do catálogo fixo — nunca dados cadastrados pelo usuário), Backup (versão do formato e data do último backup em nuvem) e Ambiente (versão do Android, nível de API, fabricante/modelo do aparelho). Não exibe nenhuma estatística de viagens, voos, despesas ou Salas VIP do usuário — essas já têm seu lugar no Perfil do Viajante.

## [3.3.51] — 2026-10-17

### Alterado — Reformulação da paleta de cores de destaque

- O conjunto de 7 esquemas de cores de destaque (Configurações → Aparência) foi substituído pela paleta definitiva de 8 esquemas: Fogo (`#FD7A22`), Jaspe (`#DE0000`), Petróleo (`#4A94D0`), Esmeralda (`#046A38`), Ametista (`#820AD1`), Prata (`#C0C0C0`), Ouro (`#C4974A`) e Diamante (`#B9F2FF`).
- Petróleo (`#4A94D0`) continua sendo o esquema padrão do aplicativo, inclusive para novas instalações.
- Os esquemas descontinuados Azul Céu (`#009CDE`), Laranja Gol (`#FF6A13`) e Cereja Latam (`#D7195B`) foram removidos do enum `AccentOption`, do seletor de Configurações e dos recursos de string correspondentes.

### Adicionado — Compatibilidade com preferências e backups antigos

- `UserPreferences.accentColor` agora valida o hex salvo contra a paleta vigente; um valor que corresponda a um dos 3 esquemas removidos (seja por atualização do app, seja por restauração de um backup antigo) é automaticamente substituído por Petróleo (`#4A94D0`), sem exigir nenhuma ação do usuário e sem afetar as demais preferências. Uma seleção válida entre os 8 esquemas atuais é sempre preservada.

## [3.3.50] — 2026-10-14

### Alterado — Resumo financeiro da tela de Despesas

- O cartão de resumo da tela de Despesas agora apresenta dois indicadores lado a lado na linha superior, cada um ocupando 50% da largura: "TOTAL DE DESPESAS" (antes "TOTAL DE DESPESAS REGISTRADAS", mesmo valor/regra de cálculo) e o novo "VOCÊ GASTOU".
- "VOCÊ GASTOU" exibe a participação efetivamente atribuída ao usuário principal no rateio das despesas da viagem — a mesma informação e a mesma regra de cálculo já usadas na tela "Ver Resumo" (soma das parcelas do usuário em `ExpenseShareEntity`, nunca o valor bruto pago por ele, que já é mostrado separadamente em "Pago por Você").
- Os demais indicadores (Pago por Você, Pago pelos Outros, Devem a Você, Você Deve), os filtros/ordenação, os botões e a listagem de despesas permanecem inalterados.

## [3.3.49] — 2026-10-14

### Corrigido — Valor da despesa global de voos não era preenchido

- A despesa única dos voos da viagem (v3.3.48) abria com descrição e demais campos corretos, mas o valor ficava em branco/zerado. Corrigido: o campo de valor agora é preenchido automaticamente com a **soma** dos valores de todos os voos da operação concluída (ida + volta + conexões, trechos zerados incluídos na soma) — nunca a soma manual do usuário, nunca o valor de apenas um trecho. A condição que decide **se** a pergunta aparece (pelo menos um voo com valor positivo) continua separada do cálculo do total, que sempre soma todos os trechos.

## [3.3.48] — 2026-10-14

### Corrigido — Despesa única para todos os trechos de voo da viagem

- A integração de Voos com Despesas (v3.3.47) foi revisada: em vez de uma pergunta por trecho, agora é gerada no máximo **uma única despesa global** representando a compra das passagens (ida + volta + conexões), com descrição `Voos Viagem [nome da viagem]`. O valor é sempre informado manualmente pelo usuário no formulário de despesas — nunca somado ou copiado automaticamente a partir dos trechos.
- A pergunta sobre cadastrar essa despesa passou a aparecer **somente depois de "Salvar e sair"** — nunca durante "Adicionar Volta"/"Adicionar Conexão", nem a cada trecho salvo individualmente — e só quando pelo menos um dos voos dessa operação tiver valor em dinheiro válido (maior que zero). Se todos os trechos estiverem sem valor ou zerados, nenhuma pergunta é exibida.

## [3.3.47] — 2026-10-14

### Adicionado — Integração de Voos com Despesas de viagem

- Ao cadastrar ou editar um voo vinculado a uma viagem, informando um Valor em Dinheiro, o app agora pergunta — exatamente como já acontecia para Hospedagem, Aluguel de Carro e Outro Transporte — se o usuário deseja registrar essa despesa em Despesas de viagem (ou atualizar a despesa já vinculada, se houver). A confirmação aparece imediatamente após salvar o voo, inclusive ao continuar no formulário com "Adicionar Volta"/"Adicionar Conexão". A despesa vem pré-preenchida com companhia aérea + número do voo, valor e moeda do voo, data do voo, e categoria "Passagens" — pagador e rateio seguem o comportamento padrão do formulário de despesas. Voos sem vínculo com nenhuma viagem continuam funcionando exatamente como antes, sem nenhuma pergunta. Valor em milhas nunca é tratado como valor monetário.

## [3.3.46] — 2026-10-14

### Adicionado — Ordenação por Valor em Despesas

- O seletor de ordenação da tela Despesas (Mais recentes/A–Z) ganhou uma terceira opção, "Valor", com duas direções: maior para menor (padrão ao selecionar) e menor para maior — tocar novamente na opção já selecionada alterna entre as duas, com o rótulo indicando a direção ativa ("Valor ↓"/"Valor ↑"). A ordenação usa o valor monetário efetivo de cada despesa (nunca o texto formatado) e continua afetando somente a apresentação — "Mais recentes" continua sendo a ordenação padrão ao abrir a tela.

## [3.3.45] — 2026-10-14

### Corrigido — Resumo da tela Despesas voltou a rolar junto com a lista

- O recolhimento progressivo do resumo financeiro (introduzido na v3.3.44) apresentou problemas e foi revertido: o resumo (total + 4 quadros + botões Adicionar despesa/Quitar Despesas em Lote/Ver Resumo) volta a ser exibido sempre completo, sem versão compacta, e agora rola junto com a lista de despesas como um único conteúdo contínuo — sem ficar fixo nem reduzir de tamanho. O ícone de lixeira em Origem/Destino e o seletor de ordenação da v3.3.44 não foram alterados.

## [3.3.44] — 2026-10-13

### Alterado — Ícone de remoção em Origem/Destino

- Nos campos de Origem e Destino (seletor de cidade, ex. tela de Meios Próprios), o `X` usado para limpar o valor selecionado foi substituído pelo ícone de lixeira vermelha já padrão no app, com o alinhamento vertical corrigido em relação ao campo. Comportamento de remoção inalterado.

### Adicionado — Resumo recolhível em Despesas

- O painel de resumo da tela Despesas (total + quadros + botões) agora se recolhe progressivamente conforme a lista de despesas é rolada, liberando espaço para os lançamentos, e dá lugar a uma versão compacta com o total e os indicadores de pendência (Devem a você / Você deve). Ao voltar ao início da lista, o resumo completo retorna. Nenhum cálculo financeiro foi alterado.

### Adicionado — Seletor de ordenação em Despesas

- Despesas agora pode ser ordenada por "Mais recentes" (padrão, ordem de registro já existente) ou "A–Z" (alfabética pela descrição da despesa), através de um seletor acima da lista. Afeta somente a apresentação — a ordem de armazenamento e os cálculos do resumo não mudam.

## [3.3.43] — 2026-10-07

### Adicionado — Animação durante exclusão em lote de backups

- A operação "Excluir todos os backups" (tela "Gerenciar Backups em Nuvem") agora mostra um anel de progresso circular centralizado na tela enquanto está em andamento — ponta arredondada, começa às 12h, avança em sentido horário conforme os backups vão sendo processados, na cor de destaque atual do usuário (nunca uma cor fixa). Enquanto o anel está visível, nenhuma outra ação sobre os backups pode ser iniciada. Ao final, a animação some e a lista é recarregada refletindo o resultado real. Nenhuma regra de exclusão foi alterada: continua excluindo apenas backups não travados, reaproveitando a mesma chamada de exclusão individual já existente.

### Alterado — Ícone de "Visualizar voo"

- No card de Voos, o ícone usado para abrir um voo em modo de visualização (olho) foi trocado por `info_outline`, para não ser confundido com o ícone de mostrar/ocultar valores de Despesas (que também usa um olho). Ação, destino e comportamento do botão permanecem exatamente os mesmos — mudança somente visual.

## [3.3.42] — 2026-10-06

### Adicionado — Categoria "Booking" em Hospedagem

- Novo tipo de hospedagem **Booking**, na 3ª posição: Hotel, Airbnb, Booking, Pousada, Hostel, Outro. Funciona como qualquer outro tipo — seleção, persistência, exibição no detalhe da viagem, no Perfil do Viajante e na geração automática de despesas. Hospedagens e backups existentes (que nunca usam Booking) continuam intactos.

### Alterado — Reorganização das categorias de Despesas

- Lista de categorias de despesas passou a ser, nesta ordem: Alimentação, Transporte, Hospedagem, **Passagens** (nova), Compras, Lazer, **Eventos** (nova), Saúde, Outros. "Passagens" é independente de "Transporte". Categorias existentes mantêm seu significado; despesas já cadastradas continuam sendo exibidas normalmente (a categoria é salva pelo nome, nunca pela posição). O mapeamento automático Hospedagem→Hospedagem e Aluguel de Carro/Outro Transporte→Transporte (ao criar despesa a partir de um item da viagem) não foi alterado.

### Adicionado — Excluir todos os backups em nuvem

- Nova opção no rodapé de "Gerenciar Backups em Nuvem": **"Excluir todos os backups"**, com diálogo de confirmação obrigatório (mesmo padrão de diálogo destrutivo do app) antes de executar. Exclui apenas os backups **não travados** — backups travados/bloqueados nunca são tocados, nem seus metadados alterados. Reaproveita a mesma chamada de exclusão individual já existente, uma por vez; a lista é recarregada ao final para refletir o estado real do Google Drive.

## [3.3.41] — 2026-10-04

### Corrigido — Singular/plural de "NOITE(S)"/"DIA(S)" no card de Viagens

- O bloco lateral do card de Viagens (ver v3.3.38) agora exibe "1 NOITE"/"1 DIA" no singular quando o valor é exatamente 1; para 0 e para 2 ou mais, continua no plural ("0 NOITES"/"0 DIAS", "3 NOITES"/"5 DIAS"). A ordem (NOITES sempre antes de DIAS) e o cálculo da duração (DIAS = fim−início+1; NOITES = fim−início) não foram alterados — só a formatação de texto, via `<plurals>` (regras padrão do Android/CLDR para pt/en/es).

### Alterado — Bandeiras dos países da viagem: limite de 3 para 6, com distribuição em até 2 linhas

- O limite de bandeiras exibidas no card (ver v3.3.39) subiu de 3 para 6 países distintos, mantendo a mesma lógica de dedup e ordem (primeiro a cidade de destino principal, depois as extras na ordem de cadastro; um país nunca repete; a busca para ao atingir 6 países distintos).
- Como nunca mais de 3 bandeiras cabem confortavelmente numa linha só, a partir de 4 bandeiras elas passam a ser distribuídas em 2 linhas: 1/2/3 → uma linha só; 4 → 2+2; 5 → 3+2; 6 → 3+3. Nunca mais de 2 linhas, nunca mais de 3 bandeiras por linha. Cada linha é centralizada independentemente dentro do bloco lateral (a segunda linha fica centralizada em relação ao bloco, não alinhada à esquerda sob a primeira). Bandeiras continuam puramente informativas, sem interação.

## [3.3.40] — 2026-10-04

### Adicionado — 22 novas cidades do Paraguai no seletor de cidades

- `cities.json` ganhou 22 novas cidades do Paraguai (Areguá, San Bernardino, Tobatí, Pirayú, Paraguarí, Quiindy, Ypacaraí, Itá, Villa Florida, San Juan Bautista, Ayolas, Hohenau, Obligado, Filadelfia, Loma Plata, Salto del Guairá, Bella Vista Norte, Capitán Bado, Ypejhú, Mayor Otaño, Puerto Indio e Bahía Negra), somadas às 25 já existentes — total de 47 cidades paraguaias disponíveis no `CitySelector` (Viagens, Hospedagem, Guia de Viagem, Salas VIP).
- Instalações já existentes recebem as novas cidades automaticamente no próximo lançamento do app, sem precisar reinstalar.

### Corrigido — Duplicação de cidades ao atualizar o catálogo (`DatabaseSeeder`/`CityDao`)

- Corrigido um problema latente no mecanismo de atualização do catálogo de cidades: como o `id` da tabela é autogerado, o `IGNORE` de conflito usado no insert nunca detectava uma cidade já existente — uma atualização futura do `cities.json` acabaria duplicando as ~26.800 cidades já cadastradas em qualquer instalação existente, em vez de só acrescentar as novas. Agora o seeder verifica, antes de inserir, quais cidades (por nome + estado + código do país) já existem, e insere somente as genuinamente novas — corrigido a tempo de não afetar nenhuma instalação real, já que esta era a primeira vez que esse caminho seria executado em produção.

## [3.3.39] — 2026-10-04

### Adicionado — Bandeiras dos países no card de Viagens

- O bloco lateral esquerdo do card de Viagens ganhou uma terceira linha, abaixo de "X DIAS", com até **3 bandeiras** (emoji) dos países da viagem — sempre numa única linha, nunca quebrando.
- Seleção respeita a ordem de cadastro das cidades (destino principal primeiro, depois os destinos extras na ordem em que foram adicionados); países repetidos não geram bandeira duplicada; a partir do terceiro país distinto encontrado, os demais são ignorados.
- Puramente informativo — sem nenhuma interação (não clicável/selecionável).

### Alterado — Cores de "X NOITES"/"X DIAS" no card de Viagens

- "X NOITES" continua na cor de destaque do app; "X DIAS" passou a usar o mesmo cinza já usado nas informações secundárias do card (o mesmo do ícone de localização ao lado da cidade). Fonte, tamanho, alinhamento, espaçamento e estrutura do bloco não foram alterados.

## [3.3.38] — 2026-10-04

### Alterado — Redesign dos cards da tela de Viagens

- Os cards de "Viagens" passaram a seguir a mesma linguagem visual dos cards de "Salas VIP": bloco lateral esquerdo com gradiente na cor de destaque e divisor tracejado, conteúdo principal numa coluna à direita, mesmas bordas/espaçamentos/tipografia já usados no app. Busca, navegação inferior, ordenação, agrupamento (viagens futuras/anteriores) e demais funcionalidades da tela não foram alterados — nenhum filtro foi adicionado ou removido.
- O bloco lateral esquerdo agora mostra, permanentemente, a duração da viagem em duas linhas fixas — **"X NOITES"** e **"X DIAS"** — centralizadas, sem nenhuma interação própria. Cálculo preservado exatamente como antes (dias = data final − data inicial + 1; noites = data final − data inicial).

### Removido — Easter egg de duração da viagem

- O antigo easter egg (toque no ícone "ⓘ" do card, animação de "N DIAS"/"N NOITES" crescendo em tela cheia) foi completamente removido — `TripDaysEasterEggOverlay` e toda a lógica/estado exclusivos dele. A duração deixou de ser uma informação transitória/escondida e passou a ser parte permanente e sempre visível do card.

## [3.3.37] — 2026-10-03

### Corrigido — Status "Sincronizado"/"Backup pendente" agora reflete o último backup real

- O status exibido ao lado de "Conectado como" na tela "Backup na Nuvem" deixou de depender de um indicador interno de "alteração local pendente de envio" e passou a depender exclusivamente de quanto tempo realmente passou desde o último backup: **"Sincronizado"** enquanto o último backup tiver no máximo 7 dias; **"Backup pendente"** depois disso — nunca volta a "pendente" só por fechar/reabrir o app ou por tempo sem uso.
- Ao **restaurar** um backup (onboarding, Configurações ou "Gerenciar Backups em Nuvem"), o campo "Último backup" agora é atualizado com a data/hora **daquele próprio backup restaurado**, nunca ficando em branco/"Nunca" depois de uma recuperação.
- A data/hora do último backup já era persistida (sobrevive a fechar o app, trocar de tela, dias sem uso) — nenhuma mudança necessária nessa parte.
- Backup automático, manual e do Modo Viagem continuam atualizando "Último backup" e o status exatamente como antes.

### Corrigido — Ícones de "Backup Local" e "Backup em Nuvem"

- "Backup Local" usava por engano o ícone de nuvem; agora usa um ícone de armazenamento local.
- "Backup em Nuvem" usava por engano um ícone de pessoas; agora usa o mesmo ícone de nuvem já usado no restante do app.
- Apenas os símbolos mudaram — tamanho, cor, círculo de fundo, alinhamento e demais ícones das telas permanecem inalterados.

## [3.3.36] — 2026-10-03

### Adicionado — Verificação de backup em todos os pontos de primeiro login Google

- A verificação de backups após conectar a conta Google (já existente na primeira etapa do onboarding) agora também acontece nos outros dois pontos em que o usuário pode fazer seu primeiro login:
  - **Login Google ao final do onboarding** ("Tudo pronto!"), quando a conexão foi pulada na primeira etapa;
  - **Primeiro login Google pelas Configurações** (tela "Backup na Nuvem").
- Os três pontos reutilizam exatamente o mesmo mecanismo: listagem de backups (`CloudBackupManager`), a mesma pergunta "Encontramos backups na sua conta. Deseja restaurar e recuperar seus dados?" (Sim/Não) e a mesma restauração (`restoreSelectedBackup`) já usada em "Gerenciar Backups em Nuvem".
- Sem backup disponível, ou escolhendo "Não": nenhuma mensagem é exibida, o fluxo em que o usuário está continua normalmente. Abrir as Configurações já conectado, ou reconectar depois de um erro, nunca repete a pergunta — só uma transição real de não-conectado para conectado dispara a verificação.

## [3.3.35] — 2026-10-03

### Adicionado — Categoria automática ao gerar despesa a partir de item da viagem

- Ao responder "Sim" na pergunta de adicionar o Valor Pago às despesas, a tela de despesa aberta automaticamente agora já vem com a categoria correta pré-selecionada: **Hospedagem** → categoria "Hospedagem"; **Aluguel de Carro** e **Outro Transporte** → categoria "Transporte".
- Nenhuma categoria nova foi criada; nenhuma outra forma de criar despesa foi alterada. O caminho de atualização de uma despesa já vinculada continua preservando a categoria que já estava salva, sem sobrescrevê-la.

## [3.3.34] — 2026-10-03

### Adicionado — Card de curiosidades do Perfil do Viajante na Home

- Nova linha informativa na seção "Informações" da Home, exibida **somente quando a linha de déjà vu não estiver presente** (nunca as duas juntas) — uma curiosidade estatística sobre o histórico de viagens do usuário, ex.: "Sua viagem mais longa durou 12 dias." ou "Sua companhia aérea mais frequente é a GOL."
- Reaproveita integralmente o mesmo cálculo já usado pela tela "Perfil do Viajante" (`buildTravelerProfile`) — nenhuma segunda implementação de estatísticas. A curiosidade é sorteada entre todas as frases que o Perfil do Viajante já considera válidas (sempre com pelo menos 2 itens comparáveis e sem empate); se não houver nenhuma válida, o card simplesmente não aparece.
- A escolha é feita uma única vez por abertura da Home (não muda a cada recomposição/mudança de dado), para não gerar uma experiência de conteúdo "piscando".
- Tocar no card abre a tela "Perfil do Viajante" já existente — nenhuma tela ou rota nova.

## [3.3.33] — 2026-10-03

### Adicionado — Verificação e restauração de backup durante o onboarding

- Ao conectar a conta Google na primeira etapa do onboarding inicial, o app agora verifica automaticamente se existem backups disponíveis naquela conta (reaproveitando a listagem já existente de "Gerenciar Backups em Nuvem" — nenhuma nova consulta ao Google Drive).
- Se houver backup(s): "Encontramos backups na sua conta. Deseja restaurar e recuperar seus dados?", com as opções **Sim**/**Não**.
- **Sim** restaura o backup mais recente, usando exatamente o mesmo mecanismo de restauração já existente (`SettingsViewModel.restoreSelectedBackup`), sem nenhuma lógica paralela.
- Depois de restaurar com sucesso: se os dados recuperados já tiverem **viagem + cartão + voo**, o onboarding é encerrado automaticamente e o usuário vai direto para a Home. Caso falte algum desses três, o onboarding continua, mas pula as etapas cujo dado já foi recuperado — nunca pede para recadastrar algo que já veio do backup.
- **Não**, nenhum backup encontrado, ou qualquer falha na consulta/restauração: o onboarding simplesmente continua normalmente pelas etapas de Viagem/Voo/Cartão, sem mensagem de erro.

## [3.3.32] — 2026-10-03

### Adicionado — Identificação da origem dos backups em nuvem

- A tela "Gerenciar Backups em Nuvem" agora mostra, em cada card, uma terceira linha com a origem do backup: **Automático**, **Manual** ou **Modo Viagem** — determinada no exato momento em que o backup é disparado (nunca inferida depois por horário, nome do arquivo ou conteúdo).
- Persistida como metadado do próprio arquivo no Google Drive, mesmo mecanismo já usado para o modelo do aparelho e o Lock — nenhuma mudança no formato do backup (`BackupData`/JSON) e nenhuma nova tabela/DataStore de histórico.
- Backups criados antes desta versão mostram **"Não identificada"** e continuam restauráveis, excluíveis, travemos/destravemos e sujeitos à retenção normalmente.
- O backup local não ganhou esse conceito — é exclusivo dos backups em nuvem.

### Alterado — Salas VIP agora referenciam o próximo voo, não a próxima viagem

- A seção da Home "Salas para sua próxima viagem" foi renomeada para **"Salas VIP para o próximo voo"** e passou a usar os aeroportos de origem/destino do **próximo voo cadastrado** (o mesmo já exibido no card "Próximo Voo"), em vez dos voos vinculados à próxima viagem.
- O filtro "Próxima viagem" da tela de Salas VIP foi renomeado para **"Próximo voo"** e usa exatamente a mesma referência.
- Resultado prático: se a próxima viagem não tiver nenhum voo vinculado mas existir outro voo cadastrado no app, a seção/filtro passam a usar esse voo — a seção não depende mais de o voo estar vinculado a uma viagem.
- Nenhuma mudança nas regras de categoria Nacional/Internacional, de acesso (`AccessChecker.isCoberta`), cadastro de salas ou layout.

## [3.3.31] — 2026-10-03

### Adicionado — Onboarding inicial dedicado (primeira instalação)

- Nova experiência de configuração inicial em tela cheia, exibida apenas numa instalação nova do aplicativo (ou após os dados do app serem limpos): Google → Viagem → Voo → Cartão → "Tudo pronto!" → Home. Todas as etapas são opcionais (ação "Pular" em cada uma).
- Google: reutiliza o login Google já existente (`GoogleAuthManager`); se pulada, a conexão é oferecida novamente na etapa final.
- Viagem: reutiliza a tela/ViewModel de cadastro de viagem já existentes, sem nenhuma alteração nas regras de cadastro.
- Voo: reutiliza a tela/ViewModel de cadastro de voo já existentes; se uma viagem foi criada na etapa anterior, o voo é automaticamente vinculado a ela (mesmo mecanismo de vínculo já usado pela tela de detalhe da viagem); se a etapa de viagem foi pulada, o voo é cadastrado normalmente, sem exigir nem criar viagem alguma.
- Cartão: reutiliza a tela/ViewModel de cadastro de cartão já existentes, preservando benefícios/programas como parte do mesmo formulário.
- Progresso persistido: fechar o app durante o onboarding retoma exatamente na etapa em que estava; a ação explícita "Encerrar configuração" marca o onboarding como concluído e ele nunca mais é exibido (sem apagar nenhum cadastro já feito).
- Uma instalação já existente, ao ser atualizada para esta versão, nunca vê este onboarding — distinção feita por uma nova verificação em `DatabaseSeeder` executada antes de qualquer seed, independente do mecanismo de cards contextuais já existente na Home (`HomeOnboardingState`, inalterado).
- Nenhuma alteração em regras de negócio de viagens/voos/cartões, backup, notificações, salas VIP, despesas ou guia de viagem.

## [3.3.30] — 2026-10-01

### Alterado — Tela de visualização do voo agora espelha o formulário de Editar/Adicionar Voo

- A tela "Detalhes do Voo" deixou de ser uma lista simples de texto e passou a usar o MESMO layout/estrutura/organização em linhas e colunas do formulário de Adicionar/Editar Voo (companhia, data/localizador, número do voo/assento, valor pago em dinheiro/milhas, rota com identificação do aeroporto, horários, Nacional/Internacional, Ida/Volta/Conexão) — mesmos cards, bordas, cores, tipografia e espaçamentos já existentes.
- Continua inteiramente somente leitura: nenhum campo abre teclado, nenhum seletor abre, nenhum valor pode ser alterado — cada campo reaproveita os mesmos componentes do formulário (`AppTextField`/`SelectorButton`) em seu próprio estado "desabilitado" já existente no app (o mesmo usado, por exemplo, para exibir o código IATA travado de uma Sala VIP do seed oficial).
- O botão "Editar Voo" (mesma identidade visual de "Salvar Voo") continua levando ao formulário de edição já existente — nenhuma mudança no formulário de Adicionar/Editar Voo em si.

### Alterado — Reposicionamento do menu "Duplicar" na lista de Viagens

- A opção "Duplicar" (pressão longa num card de viagem) deixou de aparecer ancorada ao lado direito do card e passou a aparecer centralizada na tela, com um fundo semitransparente — mesmo padrão visual (cor de destaque, tipografia, bordas) dos demais componentes do app. Nenhuma mudança na lógica de duplicação, nos dados copiados ou no fluxo de salvamento.

## [3.3.29] — 2026-10-01

### Alterado — Cidade obrigatória no cadastro de viagens

- Agora é exigido ao menos uma cidade (principal ou qualquer destino adicional) selecionada via `CitySelector` antes de salvar uma viagem — o botão Salvar permanece desabilitado e uma mensagem de erro aparece enquanto nenhuma cidade tiver sido escolhida. Continua sendo seleção-only (nenhum texto livre), usando exatamente o mesmo mecanismo/tabela `cities` já existente.

### Adicionado — Duplicar viagem como modelo para nova viagem

- Pressão longa num card da lista de Viagens abre um menu com a opção "Duplicar", que reabre a própria tela de cadastro de viagem (não uma tela nova), pré-preenchida a partir da viagem original: nome (com o prefixo "Cópia de - "), todos os destinos (cidade/estado/país), descrição, categorias e lista de viajantes.
- Datas sempre ficam em branco na duplicata — o usuário preenche manualmente, já que é um modelo para uma viagem nova, não uma cópia pronta.
- Nenhum registro operacional é duplicado (voos, timeline, hospedagens, carros, outros transportes, despesas, guia de viagem) — a nova viagem começa sem eles.
- A viagem só é efetivamente criada (com ID novo e independente) quando o usuário toca em Salvar; a viagem original nunca é alterada.

### Alterado — Visualização de voo separada da edição

- Na lista "Voos Ativos", o ícone de lápis (edição direta) foi substituído por um ícone de olho — nova ordem dos ícones: Olho (visualizar) → Lupa (status do voo, inalterado) → Lixeira (excluir, inalterado).
- O olho abre uma nova tela somente leitura com os dados completos do voo (reaproveitando os mesmos dados já carregados em "Voos Ativos" — nenhuma consulta nova ao banco). Um botão "Editar Voo", com a mesma identidade visual de "Salvar Voo", encaminha para o fluxo de edição já existente — a tela de cadastro/edição de voo em si não foi alterada.

## [3.3.28] — 2026-09-30

### Alterado — Refinamentos na tela "Resumo das Despesas" e no Detalhe da Despesa

- Título da tela "Resumo" alterado para "Resumo das Despesas" (só o texto do cabeçalho — posição, navegação e demais elementos preservados).
- Ícone do card de participante na tela "Resumo das Despesas" trocado por um cifrão avulso (`AppIcons.Money`), com associação mais clara a dinheiro/valores financeiros — mesma posição, tamanho, cor de destaque e comportamento do ícone anterior.
- Participantes cujo total calculado é zero em todas as moedas deixaram de aparecer na lista da tela "Resumo das Despesas" — mudança exclusivamente de apresentação: o participante continua existindo normalmente na viagem, e o cálculo (`buildParticipantSummaries`) não foi alterado.
- Corrigido o layout dos cards de participante no Detalhe da Despesa: pagador, participante pago e participante pendente agora usam exatamente a mesma estrutura de 2 linhas, com o controle de status ("Pago" estático para o pagador, ou o botão "Pago"/"Marcar como pago" para os demais) sempre na mesma posição — eliminada a duplicidade visual em que "Pago" aparecia duas vezes no mesmo card, e o crescimento vertical extra do card pendente.

### Adicionado — "Quitar Despesas em Lote"

- Novo botão "Quitar Despesas em Lote" na tela Despesas, entre "Adicionar despesa" e "Ver Resumo", abrindo uma nova tela com a mesma identidade visual da tela "Resumo das Despesas".
- A nova tela consolida todas as parcelas pendentes (`ExpenseShareEntity.isPaid = false`) agrupadas por devedor + credor (`ExpenseEntity.paidByParticipantId`) + moeda — cada agrupamento soma os valores individuais das parcelas (nunca o total da despesa) e nunca mistura moedas diferentes.
- Cada agrupamento tem seu próprio botão "Marcar como pago", que quita apenas as parcelas daquele devedor+credor+moeda (`ExpenseShareDao.markGroupPaid`) — nenhuma outra parcela, despesa ou participante é afetado; as despesas originais permanecem no histórico normalmente.
- Nenhuma entidade de banco de dados nova: a tela é uma visão agregada sobre `ExpenseEntity`/`ExpenseShareEntity` já existentes, via `PendingSettlementGroupBuilder.kt`.

## [3.3.27] — 2026-09-30

### Alterado — "Ver Acertos" virou "Ver Resumo": quanto cada despesa compete a cada participante

- Nova tela "Resumo" substitui a antiga "Acertos": um card por participante da viagem, somando **todas** as suas parcelas em **todas** as despesas — ignorando completamente o status de pago/pendente (`isPaid`). Não é quanto a pessoa pagou nem quanto ela deve: é a parte que compete a ela no rateio.
- Cards expansíveis, mostrando as despesas que compõem o total de cada participante, moeda a moeda, com identidade visual premium (mesma linguagem de "Gerenciar Backups em Nuvem").
- Botão "Ver Acertos" na tela de Despesas renomeado para "Ver Resumo".
- Cards do resumo financeiro renomeados (só o texto): "Gasto por Você" → "Pago por Você", "Gasto pelos Outros" → "Pago pelos Outros". Cálculo desses 4 indicadores não mudou.

### Corrigido — Regra do pagador e redesign do detalhe da despesa

- Quando o pagador de uma despesa também está no rateio, sua própria parcela agora nasce automaticamente como **Paga** (não faz sentido "dever a si mesmo") e não pode ser desmarcada. Se o pagador não estiver no rateio, ele continua não sendo adicionado automaticamente.
- Tela de detalhe da despesa redesenhada: Editar/Excluir migraram para o cabeçalho, cada participante ganhou um card próprio com status visível, e o conteúdo agora é totalmente rolável com espaço reservado para a barra de navegação do Android — despesas com muitos participantes não ficam mais cortadas.

## [3.3.26] — 2026-09-30

### Alterado — Despesas pagas continuam visíveis + resumo financeiro reformulado

- Marcar uma parcela de despesa como paga não faz mais a despesa "sumir" de lugar nenhum — ela continua no histórico de Despesas, com valor total intacto, e pode ser aberta a qualquer momento.
- No detalhe da despesa, cada participante mostra seu status (Pendente/Pago) e a marcação agora é **reversível** — tocar num participante já pago volta ele para pendente, para corrigir marcações feitas por engano.
- O resumo financeiro da tela de Despesas passou de 3 para **4 indicadores, em 2 linhas**: "Gasto por você"/"Gasto pelos outros" (quem efetivamente pagou cada despesa) na primeira linha, "Devem a você"/"Você deve" (somente parcelas ainda pendentes) na segunda.
- "Gasto pelos outros" é um indicador novo (soma bruta das despesas pagas por qualquer participante que não o usuário).

## [3.3.25] — 2026-09-30

> Nota: esta versão foi implementada e buildada nesta sessão, mas a documentação correspondente só foi escrita na rodada seguinte (v3.3.26) — a entrada abaixo cobre o que foi efetivamente entregue.

### Alterado — Restauração de backup em nuvem, agora granular e com indicador por card

- A restauração de um backup específico em "Gerenciar Backups em Nuvem" passou a usar o mesmo fluxo de seleção de categorias (8 seções) já existente no Backup Local, antes da confirmação destrutiva — antes restaurava sempre tudo.
- O indicador de carregamento da restauração agora aparece somente no card do backup que está sendo restaurado, nunca em todos ao mesmo tempo.
- Um backup trancado (Lock) agora tem um contorno visual no card inteiro, na cor de destaque do usuário — além do ícone de cadeado já existente.
- Ícone da ação Restaurar trocado de seta de download para seta circular de retorno.
- Título da tela corrigido para "Gerenciar Backups em Nuvem".

### Alterado — Easter egg de duração da viagem migrado para um ícone visível

- O gatilho por triplo toque no nome da viagem (escondido) foi removido. Agora um pequeno ícone de informação no canto inferior direito de cada card, na tela Viagens, abre a mesma animação de duração (dias/noites).

### Alterado — Módulo de Despesas: acertos sempre ao vivo, sem etapa de fechamento

- Removida a etapa "Fechar e calcular despesas"/"Reabrir" — a tela de Acertos agora é recalculada em tempo real a partir do estado de pagamento (`isPaid`) de cada parcela do rateio (`ExpenseShareEntity`), sem depender de um cálculo líquido por moeda.
- Consequência direta: o bloqueio de Editar/Excluir numa "despesa fechada" deixou de existir — não há mais nenhum estado de despesa fechada.
- Nova coluna `ExpenseShareEntity.isPaid` (migration de schema 38→39, aditiva — nenhum dado existente é perdido; parcelas antigas nascem pendentes).
- A tabela antiga de acertos líquidos (`SettlementEntity`/"Fechar e calcular despesas") permanece no banco e no backup por compatibilidade, mas deixou de ser alimentada.

## [3.3.24] — 2026-09-29

### Corrigido — Sobreposição do rodapé em "Gerenciar backups em nuvem"

- O conteúdo da lista respeita corretamente a área da barra de navegação do sistema (`WindowInsets.navigationBars`) — o último backup da lista não fica mais parcialmente encoberto, em qualquer aparelho/gesto de navegação. Correção geral, não específica de um dispositivo.

### Alterado — Símbolo visual do Lock de backup

- O botão de Lock em "Gerenciar backups em nuvem" passou a usar o ícone de cadeado (🔒) em vez do floco de neve (❄️). Apenas o símbolo mudou — lógica, persistência (Drive file property `"lock"`) e comportamento de proteção contra exclusão automática continuam exatamente como estavam.

### Corrigido — Backup no Modo Viagem não atrasa mais o cadastro de despesas

- Identificada a causa do atraso relatado ao adicionar despesas durante uma viagem: o salvamento aguardava a chamada de rede do backup automático terminar antes de liberar a tela.
- Agora a despesa é salva e a tela é liberada imediatamente — o backup nunca mais faz parte do caminho síncrono do cadastro.
- O backup automático do Modo Viagem passou a usar um **debounce de 30 segundos**: cada despesa salva agenda (ou reagenda, se já houver uma agendada) um único backup completo 30 segundos depois. Se outra despesa for salva dentro desses 30 segundos, o contador reinicia e nenhum upload extra é feito — várias despesas seguidas geram um único backup, não um por despesa.
- O agendamento usa o mesmo `WorkManager` já usado por outras rotinas de backup do app (persistido pelo próprio sistema, não por um temporizador em memória) — sobrevive ao app ser fechado ou o processo ser encerrado antes dos 30 segundos. O backup em si continua usando exatamente o mecanismo já existente (`CloudBackupManager.backupNow()`, mesmo `pendingBackup` de segurança). Backup Manual, Backup Automático Semanal, restauração, Google Drive e formato do backup não foram alterados.

### Alterado — Tela de Despesas usa a mesma estrutura com ou sem registros

- A tela "Despesas" não mostra mais uma mensagem de estado vazio diferente quando não há despesas cadastradas — o painel de resumo (Total, Gasto por Você, Devem a Você, Você Deve) agora é sempre exibido, com valores zerados quando a viagem ainda não tem nenhuma despesa.
- A preferência de ocultar/exibir valores (ícone de olho) continua sendo **global no aplicativo** (`UserPreferences.expenseValuesHidden`, DataStore único) — nunca por viagem. Ocultar ou reexibir os valores em uma viagem vale para todas as outras, inclusive quando os valores exibidos são zero.

### Versão

- `versionCode`: 127 → 128
- `versionName`: "3.3.23" → "3.3.24"

---

## [3.3.23] — 2026-09-29

### Adicionado — Lock de backup em nuvem

- Cada backup listado em "Gerenciar backups em nuvem" pode ser marcado/desmarcado como **travado**, através de um novo botão (ícone de floco de neve) ao lado do botão Excluir.
- Um backup travado nunca é removido automaticamente pelo ciclo de retenção — o limite de 10 backups (`MAX_BACKUPS`, `DriveBackupService.kt`) passa a considerar somente os backups NÃO travados; travados não contam para esse limite, então o total armazenado pode ultrapassar 10 se houver backups travados.
- Quando é necessário remover um backup pelo limite de retenção, o sistema remove o backup **não travado mais antigo** — travados são sempre ignorados por esse processo automático.
- A exclusão manual (botão Excluir) continua funcionando normalmente mesmo em um backup travado — o Lock protege exclusivamente contra a exclusão automática.
- O estado de congelamento é persistido como uma propriedade customizada do próprio arquivo no Google Drive (mesmo mecanismo já usado para gravar o modelo do dispositivo), então continua associado ao backup após recarregar a lista/tela.

### Alterado — Restauração de backup unificada em "Gerenciar backups em nuvem"

- A opção separada **"Restaurar Backup da Nuvem"** foi removida da tela principal "Backup em Nuvem". Essa tela agora contém apenas: Conectado como, Backup na Nuvem, Backup Automático Semanal, Backup no Modo Viagem e Gerenciar Backups em Nuvem (mais Sair da Conta Google) — nenhuma dessas opções teve seu funcionamento alterado.
- Cada backup em "Gerenciar backups em nuvem" ganhou uma ação **Restaurar**, ao lado de Lock e Excluir (ordem: Restaurar | Lock | Excluir). Tocar em Restaurar aplica exatamente aquele backup — nunca o mais recente automaticamente — usando o mesmo mecanismo de restauração já existente (`SettingsViewModel.restoreSelectedBackup()` → `CloudBackupManager.restoreBackup()`) e a mesma confirmação destrutiva de sempre antes de sobrescrever os dados.
- Nenhum segundo mecanismo de importação, formato de backup ou pipeline de restauração foi criado — apenas o ponto de acesso mudou de lugar.

### Corrigido — Recorde do FlightRunner no backup segue a seção Configurações

- O `flightRunnerHighScore` (introduzido na v3.3.22) deixou de ser incluído incondicionalmente em todo backup — agora segue a seção **Configurações**, como todo outro dado sem seção própria: só é exportado/restaurado quando essa seção está selecionada (backup local parcial) ou presente (backup em nuvem, sempre completo).

### Versão

- `versionCode`: 126 → 127
- `versionName`: "3.3.22" → "3.3.23"

---

## [3.3.22] — 2026-09-29

### Adicionado — Orientação de tela fixa em retrato

- O app agora é travado em orientação retrato (`android:screenOrientation="portrait"` em `MainActivity`, `AndroidManifest.xml`) — a tela nunca gira para paisagem, em nenhuma tela do app.

### Adicionado — Backup automático no Modo Viagem

- Nova opção **"Backup no Modo Viagem"** em Configurações → Backup em Nuvem, logo abaixo de "Backup Automático Semanal", com o mesmo padrão visual (switch, ativada por padrão).
- Quando ativada, toda vez que uma despesa é salva **durante o período de uma viagem cadastrada** (data de hoje dentro do intervalo início/fim da viagem, inclusive nos dois extremos), o app dispara automaticamente um backup **completo** na nuvem, usando o mesmo mecanismo já existente de "Realizar Backup na Nuvem" (`CloudBackupManager.backupNow()`).
- É "melhor esforço": se o usuário não estiver conectado ao Google Drive, estiver offline, ou o backup falhar por qualquer motivo, o salvamento da despesa e a navegação de volta nunca são afetados — nenhum erro é exibido na tela de Adicionar/Editar Despesa por causa disso.
- Não altera em nada o Backup Automático Semanal (preferência, worker, lógica) já existente, nem os backups manuais ou a restauração.

### Adicionado — Minigame "FlightRunner" (novo Easter Egg)

- O Easter Egg acionado por **7 toques consecutivos no ícone de Voos** (mesmo gatilho de sempre) agora abre o minigame **FlightRunner** — um jogo de desviar de obstáculos aéreos (aviões, balões, helicópteros, bandos de pássaros) tocando/arrastando para os lados — em vez da antiga animação `PlaneLaunchAnimation`.
- O jogo continua até o jogador colidir; toque na tela após o "GAME OVER" reinicia. Pressionar Voltar do sistema a qualquer momento fecha o jogo e retorna ao app normalmente.
- O componente antigo `PlaneLaunchAnimation` (`ui/components/PlaneLaunchAnimation.kt`) **permanece no projeto**, intacto, porém **inativo** — não é mais referenciado a partir do gatilho de 7 toques.
- Recorde (High Score) do FlightRunner: armazenado em `SharedPreferences("game")`, chave `"hi"` (Int) — é o **único** dado do minigame que participa do backup (local e na nuvem, no mesmo `BackupData`/fluxo já existente — `BackupModels.kt`/`BackupManager.kt`). Nenhum outro dado do jogo (progresso de partida em andamento, etc.) é salvo ou restaurado.

### Versão

- `versionCode`: 125 → 126
- `versionName`: "3.3.21" → "3.3.22"

---

## [3.3.9] — 2026-09-20

### Melhorado — Visual das telas Novo Voo e Editar Voo

- Espaçamentos verticais entre os blocos de campos revisados (de 12dp para 10dp), reduzindo áreas vazias sem alterar posição, ordem ou conteúdo de nenhum campo.
- Botão "Buscar Voo" reduzido para um tamanho proporcional ao resto da tela (mesma proporção usada nos botões compactos do app) — mesmo texto, mesma posição, mesmo comportamento de busca.
- Nenhuma regra de validação, fluxo de cadastro/edição/busca/salvamento ou campo existente foi alterado.

### Corrigido — Estado inicial da despesa criada ao vincular Hospedagem/Aluguel de Carro/Outro Transporte

- Ao responder "Sim" para vincular o Valor Pago de uma Hospedagem, Aluguel de Carro ou Outro Transporte às Despesas da Viagem, a despesa agora abre com "Dividir entre" marcando **somente** o viajante principal (antes vinha com todos os viajantes marcados, igual ao cadastro manual). "Pago por" continua sendo sempre o viajante principal, como já era. Esse é só o preenchimento inicial — o usuário continua livre para marcar outros viajantes, desmarcar o principal, editar qualquer campo, cancelar ou salvar. O cadastro manual de despesas (fora desse fluxo de vínculo) não foi alterado — continua com todos os viajantes marcados por padrão.

### Versão

- `versionCode`: 112 → 113
- `versionName`: "3.3.8" → "3.3.9"

---

## [3.3.6] — 2026-09-20

### Corrigido — Notificação "Check-in aberto" agora abre a Home

- Ao tocar na notificação de "Check-in aberto" de um voo, o app agora sempre abre a Home — antes, quando o voo estava vinculado a uma viagem, abria a Timeline dessa viagem. Os outros 3 alertas do voo (aeroporto, embarque aberto, embarque fechando) continuam abrindo a Timeline da viagem vinculada (ou a Home, se não vinculado), como sempre.

### Adicionado — Resumo financeiro na tela de Despesas da Viagem

- No topo da tela de Despesas, os valores agora aparecem num card visual (em vez de texto solto): **Total de Despesas**, **Devem a você**, **Você deve** e **Gasto por você** — este último calculado como `Total − Devem a você + Você deve`. Os quatro valores não mudam quando um acerto é marcado como pago/não pago; são calculados diretamente das despesas e do rateio, nunca dos acertos.

### Adicionado — Valor Pago em Hospedagem, Aluguel de Carro e Outro Transporte

- Novo campo opcional **Valor Pago** (mesmo componente de moeda já usado em Despesas) nas telas de Hospedagem e Aluguel de Carro, ao lado do código de reserva/confirmação.
- Outro Transporte ganhou também um novo campo **Código de Confirmação**, junto com o Valor Pago, logo abaixo dos horários de partida/chegada (não aparece em "Meios Próprios").
- Ao salvar qualquer um desses três registros com Valor Pago preenchido, o app pergunta se deseja registrar essa despesa em Despesas da Viagem. Respondendo Sim, abre "Adicionar despesa" já preenchida (descrição automática, valor, data, pago por você, rateado entre todos os viajantes) — você ainda pode editar ou cancelar antes de salvar. O registro original (Hospedagem/Aluguel/Transporte) já está salvo antes dessa pergunta e nunca é desfeito, mesmo cancelando a despesa.

### Adicionado — Valor pago em dinheiro e em milhas no cadastro de Voo

- Dois novos campos opcionais em "Novo Voo", logo abaixo do Localizador: **Valor pago em dinheiro** (mesmo componente de moeda do resto do app) e **Valor pago em milhas** (somente números inteiros). Nenhum dos dois é obrigatório, e não há integração com Despesas — são só informações vinculadas ao próprio voo. Voos cadastrados antes desta versão continuam normalmente, com os dois campos vazios.

### Corrigido — Editar um voo já não pergunta sobre conexão/ida/volta

- Ao editar um voo já existente e tocar em Salvar, o app agora salva e sai diretamente, sem perguntar "Deseja adicionar conexão/volta?". Essas opções continuam aparecendo normalmente ao cadastrar um voo novo.

### Verificado — Mapeamento de backup

- Confirmado que os novos campos acima (Valor Pago, Código de Confirmação, valores em dinheiro/milhas) já são incluídos automaticamente no backup local, exportação, importação, backup em nuvem e restauração — nenhuma mudança adicional foi necessária nesses mecanismos. Backups antigos continuam sendo restaurados normalmente, com esses campos vazios.

### Versão

- `versionCode`: 109 → 110
- `versionName`: "3.3.5" → "3.3.6"

---

## [3.2.1] — 2026-09-18

### Corrigido — Mensagem do último dia após o voo de volta partir

- Correção da v3.2.0: quando o voo de volta vinculado já havia partido no último dia, a mensagem caía incorretamente para "Você está em viagem para [Cidade, UF], aproveite!" (tratando a viagem como ainda em andamento). Agora o comportamento é o mesmo de quando o dia vira: a viagem deixa de contar como em andamento e o card "Informações" passa a mostrar a próxima viagem futura, se houver, ou nada. "Salas para sua próxima viagem" acompanha essa troca automaticamente, como já fazia na virada do dia.

### Adicionado — Guia de viagem: Cidade, Telefone, visualização e cópia

- Novo campo **Cidade** (opcional) no Guia de Viagem — seleção por chip, mesmo padrão visual da Categoria, listando somente as cidades já cadastradas na viagem (destino principal e destinos adicionais).
- Novo campo **Telefone** (opcional), separado do campo Contato — abre o teclado numérico automaticamente.
- Campos Endereço e Contato agora capitalizam a primeira letra automaticamente ao digitar.
- Um registro já salvo agora abre em **modo de visualização** (somente leitura); um botão "Editar" leva ao formulário de edição de sempre. Registros novos continuam abrindo direto no formulário, como antes.
- Na visualização, tocar em **Nome**, **Telefone** ou **Endereço** copia o valor para a área de transferência.

### Versão

- `versionCode`: 101 → 102
- `versionName`: "3.2.0" → "3.2.1"

---

## [3.2.0] — 2026-09-17

### Adicionado — Guia de viagem

- Novo recurso "Guia de viagem", acessível pela tela de detalhe da viagem (botão logo abaixo de "Despesas"): um catálogo pessoal de lugares, estabelecimentos e contatos vinculado a cada viagem (restaurante, hotel, bar, café, passeio, atração, loja, serviço, pessoa/contato, ou outro). Cada registro tem Nome (obrigatório), Categoria, Endereço, Contato e Observação (todos opcionais) — só o Nome impede salvar quando vazio. Registros podem ser criados, editados e excluídos na mesma tela de formulário. Os dados fazem parte do backup da viagem (local, nuvem, exportação, importação e restauração) — backups antigos, sem essa informação, continuam sendo importados normalmente.

### Corrigido — Fluxo "Adicionar volta" após salvar o voo

- Quando o voo salvo estava associado a uma viagem, o novo formulário de volta pré-preenchido agora vem com a data já preenchida com a data final da viagem (antes ficava sempre em branco). Sem viagem associada, a data continua em branco.

### Corrigido — Mensagem do último dia da viagem com voo de volta

- Card "Informações" da Home: no último dia de uma viagem com um voo de volta vinculado, a mensagem "Hoje é seu último dia em [Cidade, UF]. É hora de dar tchau!" agora desaparece exatamente no horário de partida desse voo (voltando à mensagem padrão de viagem em andamento), em vez de permanecer visível até o fim do dia. Sem voo de volta vinculado, o comportamento continua o mesmo de sempre — some só quando a data muda.

### Adicionado — "Gasto por você" nas Despesas

- Tela "Despesas da Viagem": abaixo de "Total de despesas registradas", um novo valor "Gasto por você" mostra o quanto o usuário do app efetivamente gastou naquela viagem — sua participação nas despesas, já descontando o que foi efetivamente compensado por acertos marcados como pagos. Atualiza automaticamente ao adicionar, editar ou excluir despesas, e ao marcar/desmarcar acertos como pagos. "Total de despesas registradas" não foi alterado.

### Corrigido — Proteção contra toques rápidos/duplicados (inspeção completa)

- Estendida a correção já aplicada à tela Viagens (v3.1.7) para os demais pontos do app onde tocar rapidamente e repetidamente num item podia abrir a mesma tela em duplicidade: cards de Sala VIP (Home, Salas, Cartões, Histórico), editar Cartão, detalhe de Despesa, editar Viagem, "Adicionar voo" a partir da viagem, abrir Despesas a partir da viagem, e as ações de registrar/editar/editar regras/editar localização na tela de detalhe de Sala VIP.

### Versão

- `versionCode`: 100 → 101
- `versionName`: "3.1.7" → "3.2.0"

---

## [3.1.7] — 2026-09-16

### Corrigido — Data do voo de volta

- Fluxo "Salvar e Adicionar Volta" no cadastro de voos: quando o voo salvo estava associado a uma viagem, o novo formulário de volta pré-preenchido agora vem com a data já preenchida com a data final da viagem (antes ficava sempre em branco). Origem/destino invertidos, companhia aérea e localizador copiados, tipo "Volta" e o próprio salvamento (persistência, associação à viagem, notificações) continuam exatamente como antes. Quando o voo não está associado a nenhuma viagem, a data do voo de volta continua em branco, como sempre foi.

### Corrigido — Toques repetidos na tela Viagens

- Tocar rapidamente várias vezes sobre o card de uma viagem podia abrir a tela de detalhes em duplicidade (empilhamento). Agora só a primeira navegação é processada — toques seguintes enquanto a mesma tela já está no topo da pilha são ignorados. Um toque normal continua abrindo a viagem normalmente; nenhum layout, animação ou destino de navegação foi alterado.

### Versão

- `versionCode`: 99 → 100
- `versionName`: "3.1.6" → "3.1.7"

---

## [3.1.6] — 2026-09-15

### Adicionado — Detalhamento dos acertos

- Tela "Acertos": tocar em um card de acerto agora o expande, mostrando abaixo do resumo as despesas que compõem exclusivamente o valor devido por aquele devedor (descrição, data e a parcela correspondente a ele), sem incluir despesas ou parcelas de outros participantes. A soma das parcelas exibidas sempre corresponde ao valor total do acerto. Tocar novamente recolhe o detalhamento. É só uma explicação visual — o cálculo dos acertos, o rateio das despesas e a marcação de "pago" continuam exatamente como antes.

### Versão

- `versionCode`: 98 → 99
- `versionName`: "3.1.5" → "3.1.6"

---

## [3.1.5] — 2026-09-15

### Adicionado — Pesquisa de status do voo

- Tela "Voos Ativos": novo botão de pesquisa (ícone de lupa), ao lado de "Editar" e "Excluir" em cada voo, que abre uma busca do Google já pronta com o status do voo (companhia + número separados, origem, destino e data, ex.: "flight status G3 1794 BSB POA 2026-09-14"). É apenas um atalho para uma pesquisa externa — não é uma integração própria de status de voo, e não altera cadastro, edição ou exclusão de voos.

### Adicionado — Easter egg: dias da viagem

- Dentro de uma viagem, tocar 3 vezes seguidas no nome da viagem (no topo da tela) exibe, por alguns instantes, uma animação com a quantidade de dias da viagem (contagem inclusiva: primeiro e último dia contam — ex.: 20/11 a 22/11 = 3 dias). Não há nenhum indicador visual de que esse recurso existe; a tela volta exatamente ao estado anterior depois da animação, sem alterar dados, navegação ou o nome da viagem.

### Versão

- `versionCode`: 97 → 98
- `versionName`: "3.1.4" → "3.1.5"

---

## [3.1.4] — 2026-09-13

### Adicionado — Acesso aos Acertos após fechamento das despesas

- Tela "Despesas": quando as despesas de uma viagem estão fechadas, um novo botão "Ver Acertos" aparece imediatamente abaixo de "Reabrir despesas". Ele reabre a tela de Acertos já existente com os valores já calculados, sem recalcular nada — mesma tela e lógica usadas ao fechar as despesas pela primeira vez.

### Alterado — Estado inativo de Editar/Excluir em despesa fechada

- Tela de detalhe da Despesa: com a despesa fechada, os botões "Editar despesa" e "Excluir despesa" continuam visíveis, mas ficam visualmente opacos (mesmo padrão de opacidade de estados desabilitados já usado no app). Tocar neles não executa mais a ação — em vez disso, mostra um aviso ("Não é possível editar/excluir uma despesa já fechada."). Com a despesa aberta, nada muda.

### Versão

- `versionCode`: 96 → 97
- `versionName`: "3.1.3" → "3.1.4"

---

## [3.1.3] — 2026-09-07

### Alterado — Idioma e Região

- Tela "Idioma e Região" ganhou um botão "Salvar" ao final. Antes, alterar idioma, formato de data ou formato de hora só surtia efeito depois de fechar e reabrir o app; agora, tocar em "Salvar" aplica tudo imediatamente (idioma, formato de data e formato de hora), sem precisar encerrar e reabrir o aplicativo. Idioma, formato de data e formato de hora continuam sendo persistidos assim que tocados, como antes — o botão apenas garante a aplicação imediata na interface.

### Versão

- `versionCode`: 95 → 96
- `versionName`: "3.1.2" → "3.1.3"

---

## [3.1.2] — 2026-09-07

### Alterado — Home e Sala VIP

- Card "Informações" da Home: no último dia de uma viagem em andamento, a mensagem passa a ser "Hoje é seu último dia em [Cidade, UF]. É hora de dar tchau!" (antes usava a mesma frase "Você está em viagem para..." do primeiro ao último dia). Do primeiro dia até o penúltimo, a mensagem continua idêntica à anterior; viagens futuras e os demais cards da Home não foram alterados.
- Tela de detalhe da Sala VIP: favoritar (tocar na estrela) agora dispara uma animação — a estrela dá um "pop" (~1,35x, ~0,3s) e 8 partículas se afastam radialmente, encolhendo e desaparecendo (~0,6s), reaproveitando a cor já usada pelo ícone (sem cor nova). Desfavoritar continua sem nenhum efeito visual novo.

### Versão

- `versionCode`: 94 → 95
- `versionName`: "3.1.1" → "3.1.2"

---

## [3.1.1] — 2026-08-31

### Alterado — Refinamentos do módulo Despesas e Acertos

- Mensagem de validação do rateio personalizado agora informa a diferença exata (com sinal e moeda): "O valor distribuído deve ser igual ao valor da despesa. A diferença é de - R$ 1,00."
- Botão "Despesas" na Timeline da viagem ganhou espaçamento correto acima da barra de navegação do Android (`navigationBarsPadding()`) — antes ficava parcialmente sobreposto em alguns aparelhos/modos de navegação.
- Nos cards da tela Acertos, o botão "Marcar como pago" passou a ficar alinhado à direita, abaixo da frase — antes ficava à esquerda, junto da frase.
- Cards de despesa passaram a exibir "Dividir entre: Todos" (em vez de listar todos os nomes) quando o rateio cobre exatamente todos os viajantes atuais da viagem — só uma mudança de exibição; os participantes concretos continuam gravados individualmente.
- Nova despesa passou a iniciar com "Todos" pré-selecionado em "Dividir entre" (antes só o proprietário do app vinha selecionado) — "Pago por" continua com o proprietário por padrão, e Divisão Igual continua sendo o modo padrão. Editar uma despesa já existente não é afetado — sempre carrega os participantes e o modo de divisão já salvos.

### Versão

- `versionCode`: 93 → 94
- `versionName`: "3.1.0" → "3.1.1"

---

## [3.1.0] — 2026-08-31 (parte 2/2) — Módulo Despesas e Acertos

### Adicionado — Despesas e Acertos por viagem

- Nova estrutura de despesas dentro de cada viagem: descrição (com histórico global de sugestões), valor e moeda (Real/Dólar/Peso/Euro, sem conversão cambial), data, quem pagou e entre quem dividir — reutilizando integralmente o módulo Viajantes (v3.1.0, parte 1/2), sem cadastro paralelo de pessoas.
- Divisão Igual (com a sobra de centavo sempre para o proprietário do app) ou Personalizada (soma deve bater exatamente com o total, sem tolerância).
- "Fechar e calcular despesas" congela as despesas para edição e gera os Acertos — quem deve quanto para quem, sempre separado por moeda, sem otimizar o número de transferências geradas. "Reabrir despesas" desfaz o congelamento.
- Tela de Acertos com marcação individual de "Pago"/"Marcar como pago" por acerto; qualquer alteração numa despesa já calculada zera o status de pago de todos os acertos daquela viagem.
- Novas tabelas `expenses`, `expense_shares`, `settlements`, `expense_closures` (todas aditivas, `MIGRATION_31_32`) — nenhuma FK para `trip_participants` (nome do participante é gravado como snapshot em cada registro, para preservar histórico mesmo se o viajante for removido depois).
- Backup local e em nuvem estendidos com as quatro novas tabelas, na mesma seção "Viagens" já existente — sem seção nova, retrocompatível com backups antigos sem despesas.
- 194 testes automatizados (JUnit/Robolectric) adicionados nesta entrega, cobrindo cálculo de rateio, cálculo de acertos, fluxo completo contra Room em memória e compatibilidade de backup.

### Versão

- `versionCode`: 92 → 93
- `versionName`: "3.1.0" (sem mudança — mesmo marco de versão da parte 1/2)
- Banco de dados: versão 31 → 32

---

## [3.1.0] — 2026-08-31 (parte 1/2) — Módulo Viajantes

### Adicionado — Viajantes por viagem

- Cada viagem passa a ter seus próprios viajantes — nunca um cadastro global de pessoas; a mesma pessoa em duas viagens é dois registros independentes.
- O proprietário do app (nome cadastrado em Configurações) é incluído automaticamente em toda viagem nova e nunca pode ser removido — regra protegida tanto na interface quanto na camada de dados. Viagens já existentes e viagens restauradas de backup recebem o proprietário automaticamente.
- Alterar o nome em Configurações propaga automaticamente para o registro do proprietário em todas as viagens, sem tocar nos demais viajantes.
- Seção "Viajantes" na tela de criar/editar viagem (adicionar/remover); contagem e lista na tela de detalhe da viagem.
- Nova tabela `trip_participants` (aditiva, `MIGRATION_30_31`); backup local e em nuvem estendidos, retrocompatíveis com backups antigos.

### Versão

- `versionCode`: 91 → 92
- `versionName`: "2.10.10" → "3.1.0" — marco de versão (evolução de 2.x para 3.x)
- Banco de dados: versão 30 → 31

---

## [2.10.10] — 2026-08-31

### Alterado — Filtros de Salas VIP combináveis

- Os filtros da tela Salas VIP deixaram de ser mutuamente exclusivos: múltiplos programas de acesso selecionados juntos combinam via OR (mostra salas aceitas por qualquer um deles); os filtros de contexto (Próxima viagem/Nacional/Internacional/Minhas Salas) combinam via AND entre si e com os programas — permitindo combinações como "Bradesco Lounge + Dragon Pass + Próxima viagem + Nacional".
- A persistência dos filtros selecionados continua funcionando integralmente para as novas combinações.

### Alterado — "Salas para sua próxima viagem" considera Nacional/Internacional

- A seção da Home passou a cruzar também a categoria de cada voo (Nacional/Internacional) com o aeroporto, não só o aeroporto isoladamente — um voo Nacional só traz salas Nacionais daquele aeroporto, um Internacional só traz Internacionais; se o mesmo aeroporto tiver voos das duas categorias na mesma viagem, ambas aparecem.
- O botão "Ver mais" da mesma seção passou a abrir Salas VIP já com o filtro "Próxima viagem" aplicado e visualmente selecionado, usando exatamente a mesma lógica da seção da Home.

### Versão

- `versionCode`: 90 → 91
- `versionName`: "2.10.9" → "2.10.10"

---

## [2.10.9] — data exata não registrada (entre 2026-08-20 e 2026-08-31)

### Adicionado — Filtro "Próxima viagem" em Salas VIP

- Nova opção de filtro que mostra as salas relacionadas à próxima viagem cadastrada, usando exatamente a mesma lógica de seleção de viagem/aeroportos já usada pela seção "Salas para sua próxima viagem" da Home (extraída para uma única fonte de verdade compartilhada, `NextTripResolver`).

### Corrigido — UF ausente em hospedagens antigas restauradas

- Hospedagens antigas (cadastradas antes da unificação de cidade/estado/país, ou restauradas de um backup anterior a essa unificação) passaram a ter o Estado preenchido automaticamente ao serem restauradas, usando a mesma base de cidades já existente no app — mesmo padrão já aplicado a Salas VIP.

### Versão

- `versionCode`: 89 → 90
- `versionName`: "2.10.8" → "2.10.9"

---

## [2.9.5] — 2026-08-20

### Adicionado — Nova Sala VIP padrão: BRT Lounge Porto Seguro

- Incluída a Sala VIP padrão **BRT Lounge Porto Seguro** (BPS, Terminal Doméstico, 07h às 20h, Nacional), aceitando Priority Pass, Lounge Key e Dragon Pass, com as amenidades Wi-Fi, Refeições, Bar, Silencioso, Café e Trabalho. Segue exatamente o mesmo mecanismo de seed já usado para as demais salas padrão — chega automaticamente em instalações novas e existentes, com Cidade/Estado/País resolvidos a partir da base de cidades já existente (Porto Seguro, BA, Brasil).
- Corrigido o mecanismo interno que preenche Estado a partir da base de cidades: antes rodava só uma vez por instalação; agora reprocessa quando o catálogo de salas padrão ganha uma sala nova, para que instalações já existentes também recebam o Estado corretamente resolvido para a nova sala (sem reprocessar as demais salas já resolvidas).

### Versão

- `versionCode`: 79 → 80
- `versionName`: "2.9.4" → "2.9.5"

---

## [2.9.4] — 2026-08-20

### Alterado — Novo ícone do aplicativo

- Substituído o ícone do launcher (legado por densidade, Adaptive Icon com foreground/background/monochrome) por um novo símbolo de avião minimalista, mantendo a identidade visual já estabelecida (fundo navy, gradiente azul/ciano, acento laranja). Nenhuma outra parte do app foi alterada.

### Versão

- `versionCode`: 78 → 79
- `versionName`: "2.9.3" → "2.9.4"

---

## [2.9.3] — 2026-08-19

### Alterado — Reordenação de "Como Chegar" e "Anotações do Usuário"

- Na tela de detalhes da Sala VIP, "Como Chegar" agora aparece antes de "Anotações do Usuário" (antes era o contrário). Ambos continuam com exatamente o mesmo comportamento (edição direta ao toque, cursor no final, teclado, reposicionamento de tela).
- Na tela de edição (e na criação de uma nova Sala VIP — mesma tela), o campo "Como Chegar" passou a ficar logo após "Comodidades", em vez de antes da seção de Avaliação.

### Corrigido — Posicionamento da tela ao abrir "Anotações do Usuário"

- Ao abrir a edição pelo toque em "Anotações do Usuário", a tela às vezes abria no topo do formulário em vez de já rolada até o campo, exigindo rolagem manual mesmo com o foco e o teclado corretos. Corrigido aguardando um frame de composição antes de solicitar o foco, dando tempo do layout do formulário (mais longo agora, com "Como Chegar" adicionado antes dele) se estabelecer — sem coordenadas fixas, usando o mesmo mecanismo de foco/scroll já em uso.

### Versão

- `versionCode`: 77 → 78
- `versionName`: "2.9.2" → "2.9.3"

---

## [2.9.2] — 2026-08-19

### Corrigido — Cursor e teclado na edição direta de "Anotações do Usuário" e "Como Chegar"

- Ao abrir a edição de "Anotações do Usuário" (ou, agora, "Como Chegar") por toque, o cursor passou a ficar automaticamente no FINAL do texto existente, em vez do início. O `FocusRequester` foi corrigido para apontar diretamente para o campo de texto real (antes apontava para um contêiner não focável), o que também corrige o reposicionamento da tela: o campo agora fica visível acima do teclado ao abrir. A correção foi feita como um novo comportamento opcional (`initialCursorAtEnd`) no componente de campo de texto já usado em todo o app — nenhum outro campo do aplicativo foi afetado.

### Adicionado — "Como Chegar" também editável diretamente, com o mesmo destaque visual de "Anotações do Usuário"

- O campo "Como Chegar" (`localizacao`) da tela de detalhes da Sala VIP passou a ser clicável, abrindo a edição já focada nele — mesmo comportamento de cursor e teclado do Ajuste anterior. Ganhou também o mesmo cartão de destaque visual (fundo, borda, espaçamento e tipografia) já usado por "Anotações do Usuário", deixando claro que também é interativo.

### Alterado — Localização completa (Cidade, Estado, País) na tela de detalhes da Sala VIP

- Abaixo do nome da Sala VIP, onde antes aparecia somente a cidade, agora aparece a localização completa cadastrada (ex.: "Rio de Janeiro, RJ, Brasil"), usando o mesmo dado já resolvido no cadastro da Sala — sem nova consulta ou lógica de composição.

### Versão

- `versionCode`: 76 → 77
- `versionName`: "2.9.1" → "2.9.2"

---

## [2.9.1] — 2026-08-19

### Corrigido — Data de validade dos benefícios exibida/gravada com 1 dia de deslocamento

- O DatePicker sempre trabalha em UTC; ao formatar o horário selecionado usando o fuso horário local do aparelho, uma data como 31/12 podia ser exibida e gravada como 30/12 (fusos atrás de UTC, como o do Brasil). Corrigido reancorando a data escolhida à meia-noite local do mesmo dia de calendário antes de formatar — a regra de renovação (no dia seguinte ao vencimento, já corrigida anteriormente) não foi alterada.

### Adicionado — Avaliação e Anotações do Usuário diretamente na tela da Sala VIP

- As 5 estrelas de avaliação na tela de detalhes da Sala VIP agora são clicáveis diretamente, sem precisar entrar na edição — o toque grava a nota imediatamente e atualiza a tela em tempo real. O bloco de avaliação foi movido para o rodapé da página (estrelas centralizadas, nota abaixo); abaixo do nome da Sala agora aparece somente a cidade.
- O cartão de "Anotações do Usuário" passou a ser clicável e abre a tela de edição já com o campo focado, pronto para digitar.

### Alterado — Cidade, Estado e País unificados no cadastro de Sala VIP

- Os campos separados de Cidade e País no cadastro de Sala VIP foram substituídos por um único seletor "Cidade, Estado, País", reutilizando a mesma base de cidades e o mesmo componente já usados em Viagens, Hospedagens e Transportes. Todas as Salas VIP existentes (padrão e personalizadas) foram migradas automaticamente: quando a cidade cadastrada tem correspondência inequívoca na base de cidades atual, o novo campo Estado é preenchido a partir dela; quando não há correspondência inequívoca, os dados antigos são preservados sem alteração. Backups antigos (sem o campo Estado) continuam sendo restaurados normalmente, com a mesma resolução aplicada às Salas personalizadas restauradas.

### Versão

- `versionCode`: 75 → 76
- `versionName`: "2.9.0" → "2.9.1"

---

## [2.8.5] — 2026-08-16

### Alterado — Card "Próximo Voo" segue a Accent Color

- O gradiente do card "Próximo Voo" na Home deixou de usar um Azul Petróleo fixo e agora usa a mesma cor definida em Configurações → Aparência → Esquema de cores, mantendo o mesmo padrão de gradiente (variações de luminosidade) só que na cor escolhida. Atualiza automaticamente ao trocar o esquema de cores, sem precisar reiniciar o app.

### Alterado — Ordenação alfabética padrão das companhias aéreas

- A ordem padrão das 31 companhias aéreas passou a ser alfabética (considerando acentos) em vez da ordem da planilha. A reorganização manual que o usuário já podia fazer continua funcionando normalmente e, a partir do primeiro ajuste manual, essa ordem passa a valer em vez da alfabética. Instalações que já tinham companhias cadastradas antes desta atualização mantêm a ordem que já exibiam. A ordem personalizada agora também é incluída no Backup Local e no Backup em Nuvem, e é restaurada exatamente como estava; backups antigos sem essa informação restauram em ordem alfabética.

### Versão

- `versionCode`: 58 → 59
- `versionName`: "2.8.4" → "2.8.5"

---

## [2.8.4] — 2026-08-16

### Adicionado — Base de companhias aéreas expandida para 31

- A base padrão de companhias aéreas passou de 7 para 31 registros, seguindo exatamente "Cias Aereas.xlsx" (nome, IATA, antecedência de check-in nacional/internacional, link oficial, ordem). Instalações novas recebem as 31 diretamente; instalações existentes recebem as 24 novas companhias automaticamente, sem perder nenhuma personalização já feita (horas de check-in, link de check-in ou ordem) nas 7 originais.
- Todas as 31 seguem a mesma regra já existente para companhias padrão: nome e IATA não podem ser editados nem excluídos; apenas horas de check-in e link de check-in são editáveis. Companhias personalizadas pelo usuário continuam com o comportamento de sempre.

### Adicionado — Paginação no seletor de companhia (Adicionar Voo)

- O seletor de companhia aérea, ao cadastrar/editar um voo, agora exibe 7 companhias por página com navegação anterior/próxima, respeitando exatamente a ordem atual do cadastro de companhias (não a ordem da planilha). Continua sendo apenas seleção por toque — sem busca, sem digitação manual.

### Alterado — Novos designs dos cards de "Voos Ativos"

- Os cards de "Próximo Voo"/"Outros Voos" (tela Voos Ativos) passam a usar os novos designs de avião por companhia fornecidos em `Dados/designnovosvoos`, cobrindo as 31 companhias padrão. Companhias sem design correspondente continuam usando o card padrão Trip Control, como já acontecia.

### Corrigido — Informações da Home abrindo tela errada

- Tocar em "Próxima viagem" ou "Déjà vu de data" na Home agora abre a Timeline da viagem correspondente, em vez do cadastro/edição.

### Versão

- `versionCode`: 57 → 58
- `versionName`: "2.8.3" → "2.8.4"

---

## [2.5.0] — 2026-08-13

### Adicionado — Seletor de cidades local (offline)

- Nova base de cidades embutida no app (`cities.json` — 26.829 registros: 5.571 municípios brasileiros do IBGE + ~21 mil cidades internacionais do GeoNames, CC BY 4.0), carregada para uma nova tabela Room `cities` no primeiro app aberto após a atualização.
- O campo "Cidade/Estado" + "País" do cadastro de viagens (destino principal e destinos extras) e o campo "Cidade/Estado" + "País" de Hospedagem foram substituídos por um único campo `Cidade/Estado/País`, com busca local (sem internet, sem API) contra a base embutida. Digitando "bras" aparece "Brasília — Distrito Federal, Brasil"; cidades homônimas (ex.: Springfield nos EUA) são diferenciadas pelo estado/país exibido.
- A seleção não aceita mais texto livre — o usuário só pode escolher uma cidade da base ou deixar o campo vazio (continua opcional, como antes). Ao selecionar, o app passa a guardar `city`, `state`, `country` e `countryCode` de forma estruturada, além de manter os campos de texto já existentes preenchidos automaticamente (compatibilidade total com telas/estatísticas que já liam esses campos).
- Novo componente reutilizável `CitySelector`, usado em Viagens (destino principal e destinos extras) e Hospedagem.
- Viagens/destinos/hospedagens já cadastrados com texto livre não foram alterados nem exigem recadastro: uma migração automática, executada uma única vez, tenta associar cada registro antigo a uma cidade da base apenas quando há uma correspondência exata e sem ambiguidade (considerando cidade + país, quando informado); casos ambíguos (ex.: "São José" sem país) ou sem correspondência permanecem exatamente como estavam.
- Backup/restore: os novos campos estruturados (`state`, `countryCode` em Viagem/Destino/Hospedagem) são incluídos automaticamente no backup por já fazerem parte da entidade serializada — nenhuma mudança foi necessária em `BackupManager.kt`. Backups antigos (sem esses campos) continuam restaurando normalmente. A tabela `cities` em si não entra no backup — é dado de referência reconstituído localmente, como o catálogo de salas VIP.
- Créditos: adicionada a atribuição "Dados de cidades: IBGE e GeoNames.org (CC BY 4.0)" na tela Configurações → Sobre.

### Versão

- `versionCode`: 47 → 48
- `versionName`: "2.4.15" → "2.5.0"

---

## [2.4.15] — 2026-08-12

### Corrigido — Backup/restauração: origem de sala custom podia ser perdida

- Ao restaurar um backup, uma sala criada pelo usuário passou a ser sempre reinserida com `isCustom = true`, em vez de confiar no valor serializado no arquivo — um backup feito antes desse campo existir (ou antes de uma restauração anterior corrigi-lo) fazia a sala desaparecer de "Minhas Salas" mesmo sendo claramente do usuário (`id` fora do catálogo padrão). A base identificada pelo próprio filtro de restauração (`id` fora do catálogo seed) já era suficiente para essa correção.

### Alterado — Salas VIP: filtros reorganizados em duas linhas

- A tela de Salas VIP tinha três linhas de filtro (Favoritos/Programas; Todos/Nacionais/Internacionais; Todos/Minhas Salas). Agora são duas: a primeira linha (Favoritos, Programas) continua cumulativa e independente; a segunda linha passou a reunir `Todos`, `Nacionais`, `Internacionais` e `Minhas Salas` em um único grupo mutuamente exclusivo — selecionar um desativa automaticamente o anterior. Combinações como Favoritos + Internacionais ou LoungeKey + Minhas Salas continuam funcionando normalmente. A persistência do filtro selecionado (DataStore) foi reutilizada sem alterações estruturais.

### Alterado — Vincular voo existente: data formatada por idioma

- Nos cards de voos disponíveis para vinculação (Viagem → Adicionar voo → Vincular voo existente), a data deixou de ser exibida no formato bruto `2026-08-12` e passou a respeitar o idioma selecionado no app: `12-08-2026` (DD-MM-AAAA) em português, `08-12-2026` (MM-DD-AAAA) em inglês. Somente a apresentação visual mudou — a data armazenada, a comparação de período da viagem e as regras de vinculação permanecem exatamente como antes.

### Versão

- `versionCode`: 46 → 47
- `versionName`: "2.4.14" → "2.4.15"

---

## [2.4.14] — 2026-08-12

### Adicionado — Salas VIP: identificação de origem + filtro "Minhas Salas"

- `SalaVipEntity` ganhou o campo `isCustom: Boolean`, mesmo padrão já usado em `AirlineEntity.isCustom`, identificando se a sala é do catálogo padrão do app (STANDARD) ou foi criada pelo usuário (USER). Migração `MIGRATION_27_28` (versão 27 → 28) adiciona a coluna com default `false`; um backfill único gated por DataStore (`DatabaseSeeder.backfillLoungeOriginIfNeeded()`) marca como USER qualquer sala já existente no banco que não pertença ao catálogo de seed embutido — inclusive salas restauradas de backups antigos, que não tinham esse campo.
- Editar/personalizar uma sala já existente (favoritar, ajustar regras de acesso, etc.) não altera sua origem — apenas salas criadas do zero em `SalaEditScreen` são marcadas como USER.
- Nova tela de Salas VIP: filtro "Minhas Salas", combinável com os filtros já existentes (programa, Nacional/Internacional, busca), mostrando exclusivamente salas de origem USER.
- Origem preservada em backup/restore local e Google Drive sem qualquer mudança em `BackupManager.kt` — o campo já é coberto pela serialização integral da entidade.

### Adicionado — Vincular voo existente: aviso de voo fora do período da viagem

- Na tela "Vincular voo existente" (Viagem → Adicionar voo), voos ainda não vinculados a nenhuma viagem cujo período esteja fora do intervalo (data início–fim) da viagem atual continuam aparecendo na lista — para o usuário perceber que tem aquele voo cadastrado — mas com opacidade reduzida e não selecionáveis. Ao tocar em um desses voos, é exibida a mensagem "Voo fora do seu período de viagem" (Toast, mesmo padrão já usado na cópia de localizador), e o vínculo não é feito.
- A comparação de datas reutiliza a mesma lógica lexicográfica ISO `yyyy-MM-dd` já usada em outros pontos do app (transporte, hospedagem, aluguel de carro) — nenhuma nova regra de comparação foi criada.
- Voos dentro do período continuam com o comportamento de seleção/vínculo inalterado.

### Removido — Card "Complete sua viagem" na Home

- Removido o card automático "Complete sua viagem" (estado `NO_TRANSPORT` do onboarding progressivo da Home), que sugeria cadastrar um transporte complementar quando a viagem não tinha nenhum. Uma viagem sem transporte complementar não apresenta mais nenhum card no lugar — sem substituição por outro aviso, estado vazio ou incentivo.
- O onboarding novo (cartão → voo → viagem: estados `NO_CARD`/`NO_FLIGHT`/`NO_TRAVEL`) e o estado `NO_LODGING` (hospedagem) não foram alterados. O recurso de Outro Transporte em si (criar/editar/excluir/visualizar) continua funcionando normalmente — apenas o card de incentivo automático foi removido.

### Versão

- `versionCode`: 45 → 46
- `versionName`: "2.4.13" → "2.4.14"

---

## [2.4.11] — 2026-08-12

> **Nota:** as versões 2.4.8 e 2.4.9 (versionCode 40 e 41) foram entregues sem atualização de changelog, por instrução explícita de cada uma dessas entregas — não são reconstruídas aqui por falta de registro.

### Revertido — Portão de embarque (gate) nas notificações de "Embarque aberto" e "Embarque fechando"

- O recurso de consulta automática de portão de embarque (`originGate`), que havia sido implementado mas nunca lançado (v2.4.10 não chegou a ser publicada), foi **revertido integralmente** no app Android após testes confirmarem que a AeroDataBox não disponibiliza `departure.gate` de forma confiável na janela em que a notificação precisa da informação (50–80 min antes da partida).
- Removidos: consulta à API na notificação "Embarque aberto", cache temporário do gate no DataStore (`FlightApiPreferences`), leitura do cache na notificação "Embarque fechando", campo `originGate` em `FlightLookupResult`/`CloudRunFlightProvider`, e o fluxo assíncrono (`@AndroidEntryPoint` + `goAsync()` + coroutine + timeout) em `FlightAlarmReceiver` — as duas notificações voltam a ser 100% síncronas, como antes do recurso.
- Os textos das notificações "Embarque aberto" e "Embarque fechando" voltaram à versão sem menção a portão.
- O backend Cloud Run (`lounge-flight-control-api`) **não foi alterado** — o campo `originGate` continua disponível na API para uso futuro, apenas não é mais consumido pelo Android.

### Changed — Valores de exemplo no cadastro/edição de voo

- Placeholder do campo "Assento": `12A` → `6C`.
- Placeholder do campo "Localizador": `DFP123` → `TRIPTC`.

---

## [2.4.7] — 2026-08-08

### Added — Easter Egg: 7 toques em "Sobre" → decolagem do avião

- Novo Easter Egg em `SettingsScreen.kt`: tocar 7 vezes consecutivas (dentro de ~1,6s entre toques) na linha "Sobre" (Configurações) faz o ícone do badge trocar de `info` para `flight` (crossfade + leve giro), o badge pulsar (glow) e um ícone de avião sobreposto em nível de tela decolar do centro do badge em trajetória diagonal, com um rastro (contrail), encolhendo e desaparecendo — tudo reproduzido via `Animatable`/`Modifier.graphicsLayer` a partir da especificação de movimento fornecida pelo design (`Dados/design_easteregg/`), sem nenhuma biblioteca nova. Após ~1,5s, a tela volta ao normal; nenhum dado, configuração ou versão exibida é alterado. Cooldown de 2,6s bloqueia novo disparo logo em seguida; sair da tela "Sobre" reinicia a contagem (estado não persistido).
- **Este é um Easter Egg novo e diferente do que existia até a v2.0.0** (toques → animação do avião da splash cruzando a tela), que havia sido removido na v2.4.4 quando essa animação foi reaproveitada como a animação oficial de saída do app.

---

## [2.4.6] — 2026-08-08

### Fixed — Causa raiz da perda de posição da lista de "Viagens" ao voltar de Detalhes da Viagem

- A tentativa da v2.4.4 (capturar `LazyListState` manualmente) não resolvia o problema por completo, especialmente quando a viagem aberta estava na seção "Viagens anteriores".
- **Causa raiz real:** o `LaunchedEffect(isSearching)` de `TravelsScreen.kt`, responsável por forçar a seção "Viagens anteriores" aberta durante uma busca, reexecutava seu corpo sempre que a tela era recomposta do zero (ex.: ao voltar de Detalhes da Viagem, que descarta e recria a composição) — mesmo sem nenhuma mudança real no estado de busca. Isso fazia o `pastExpanded` recém-restaurado (via `rememberSaveable`) ser imediatamente sobrescrito de volta para `false`, colapsando a seção e fazendo o índice de rolagem restaurado apontar para um item que não existia mais.
- **Correção:** adicionado um rastreador `wasSearching` (também `rememberSaveable`) — o efeito agora só age quando `isSearching` realmente muda de valor, não a cada reentrada na composição.

---

## [2.4.5] — 2026-08-07

### Added — Confirmação de saída com toque duplo no Back

- Sair do app pelo Back do sistema, estando na tela Início (raiz da navegação), agora exige dois toques dentro de ~2s — o primeiro toque não tem nenhum efeito visível (sem toast/snackbar/diálogo); o segundo, dentro da janela, dispara a animação de saída já existente (splash revertida) e fecha o app. Implementado inteiramente em `AppNavGraph.kt`.

---

## [2.4.4] — 2026-08-07

### Changed — Regra unificada de "voo ativo"

- `FlightEntity.isActive()` passou a ser a fonte única de verdade (`date >= hoje && !hiddenFromActive && !hasDeparted()`), usada por "Próximo Voo" (Home), "Voos Ativos" e "Vincular voo existente". Um voo agora sai dessas listas imediatamente ao decolar ou virar o dia, sem esperar a próxima alteração no banco — `HomeViewModel`/`FlightsViewModel` ganharam um "ticker" periódico (30s) para reavaliar o filtro baseado em tempo.

### Changed — Easter Egg antigo removido → reaproveitado como animação de saída do app

- O Easter Egg de 7 toques em "Sobre" (existente desde a v2.0.0, animação do avião cruzando a tela) foi removido de `SettingsScreen.kt`.
- A mesma animação (`PlaneCrossAnimation`/`SplashScreen`, agora com um parâmetro `reversed`) passou a ser reutilizada como a animação oficial de saída do app, disparada por um `BackHandler` na tela Início quando não há mais nada para o Back voltar (raiz da navegação).

### Fixed — Tentativa de correção do scroll da lista de "Viagens" (ver v2.4.6 para a correção definitiva)

- `TravelsScreen.kt`: captura explícita de índice/offset do `LazyListState` via `DisposableEffect(onDispose)`. Reduzia o problema mas não o eliminava — corrigido de fato na v2.4.6.

---

## [2.4.3] — 2026-08-06

### Fixed — Direção da animação "reversa" do avião

- A abordagem da v2.4.2 (reverter o tempo de reprodução do Lottie) fazia o avião voar de marcha à ré (bico apontando para a direção original, movendo-se ao contrário) em vez de voar naturalmente na direção oposta. Corrigido: `PlaneCrossAnimation` volta a tocar em tempo normal (para frente) e passa a espelhar o canvas horizontalmente (`Modifier.graphicsLayer(scaleX = -1f)`) quando `reversed = true` — o avião voa de bico para frente, só que na direção espelhada.

---

## [2.4.2] — 2026-08-06

### Added — Parâmetro `reversed` em `PlaneCrossAnimation`/`SplashScreen`

- Primeira tentativa de fazer a animação do avião tocar "ao contrário", usando velocidade negativa do Lottie (revertida na v2.4.3 por ficar com aparência de voo de marchar à ré).

---

## [2.4.1] — 2026-08-05

### Fixed

- Notificações de voo passaram a verificar a validade (janela em relação ao horário de partida) antes de exibir, descartando notificações já obsoletas.
- O card "Próximo Voo" (Home) avança automaticamente para o próximo voo assim que o atual decola, sem esperar reabertura do app.
- Notificações de voo com deep link para a Timeline da viagem vinculada (ou para a Home, novo deep link `loungeflightcontrol://home`, quando o voo não está vinculado a nenhuma viagem).

### Changed

- O botão de Check-in nos cards de voo passou a ficar oculto na 1h final antes da partida.

> **Nota:** o versionCode salta de 31 (v2.3.11) para 33 (v2.4.1) — não há registro disponível (código, commits ou documentação) de uma eventual v2.4.0/versionCode 32; se existiu, não foi documentada e não é reconstruída aqui por falta de evidência.

---

## [2.3.11] — 2026-08-02

### Changed — Backup automático em nuvem independente do app estar aberto

- **Problema:** o agendamento diário do backup automático (13:09, no máximo uma vez por dia) rodava inteiramente dentro do processo do app — um loop de corrotina em `AutoBackupScheduler`, iniciado uma vez em `Application.onCreate()`. Se o usuário fizesse alterações e não reabrisse o app por vários dias, nenhum backup acontecia nesse intervalo, mesmo com alterações pendentes — só na próxima abertura.
- **Solução:** nova classe `CloudBackupWorker` (WorkManager, mesmo padrão já usado por `AlarmReconciliationWorker` desde a v2.3.8) enfileirada como job periódico a cada 6h a partir de `LoungeFlightControlApp.onCreate()`. O WorkManager persiste esse agendamento em seu próprio armazenamento e o re-registra sozinho após reboot, sem depender do processo do app permanecer vivo.
- **Nenhuma lógica de decisão foi duplicada:** o Worker apenas chama `AutoBackupScheduler.runScheduledBackupIfDue()` — a mesma função (agora pública) que já decidia se o backup deveria rodar (assinado + alteração pendente + ainda não rodou hoje + já passou das 13:09). O loop de temporizador em processo (`scheduledBackupLoop()`) foi removido por ser redundante com o WorkManager; a verificação ao abrir o app foi mantida como camada adicional de prontidão.
- **Nenhuma mudança de comportamento:** continua no máximo um upload automático por dia, continua só acontecendo quando há alteração pendente, e nenhuma alteração do usuário dispara upload imediato — apenas marca `pendingBackup = true`, exatamente como antes. O backup manual ("Fazer Backup Agora") não foi tocado.

### Changed — Versão

- `versionCode`: 30 → **31**
- `versionName`: 2.3.10 → **2.3.11**

---

## [2.3.10] — 2026-08-02

### Fixed — Pedido de isenção de otimização de bateria repetia a cada abertura do app

- **Causa raiz:** o diálogo do sistema para isenção de otimização de bateria (introduzido na v2.3.8) não tem um "não perguntar novamente" — ao contrário do pedido de permissão de notificações, que o próprio Android para de repetir depois da primeira resposta, esse diálogo específico volta a aparecer a cada vez que o app é reaberto e a isenção ainda não foi concedida, mesmo que o usuário já o tenha recusado antes.
- **Correção:** o app agora lembra, por conta própria, que já perguntou — uma nova preferência (`UserPreferences.batteryOptRequested`, DataStore) é marcada como `true` na primeira vez que o diálogo é mostrado, independentemente da resposta do usuário. Da próxima abertura em diante, o diálogo não aparece mais, tenha o usuário aceitado ou recusado.

### Changed — Versão

- `versionCode`: 29 → **30**
- `versionName`: 2.3.9 → **2.3.10**

---

## [2.3.9] — 2026-08-02

### Fixed — Revisão técnica final da infraestrutura de notificações: 3 pontos vulneráveis corrigidos

Auditoria de confirmação solicitada após a v2.3.8, revisando novamente toda a cadeia de criação/cancelamento/recuperação de alarmes. Três pontos vulneráveis reais foram encontrados e corrigidos — nenhuma regra de horário, texto de notificação ou arquitetura de dados foi alterada:

- **`BootReceiver` não corria mais risco do limite de 10s do `goAsync()`:** a reconciliação pós-boot rodava inline dentro do `goAsync()` do `BroadcastReceiver`, sujeita ao limite de ~10s da plataforma antes do processo poder ser encerrado — um usuário com muitos voos/viagens cadastrados podia sofrer um reagendamento parcial silencioso logo após o boot. Corrigido: `BootReceiver` agora só enfileira um `OneTimeWorkRequest` do `AlarmReconciliationWorker` (WorkManager) e retorna imediatamente — sem prazo de execução, sem CoroutineScope solto, sem injeção Hilt no receiver.
- **Excluir uma viagem junto com seus voos deixava alarmes órfãos:** `TravelDetailViewModel.deleteAll()` excluía os voos vinculados à viagem diretamente do banco, mas nunca cancelava os 4 alertas (check-in, aeroporto, embarque aberto, embarque fechando) de cada um desses voos — eles continuavam agendados no `AlarmManager` e disparariam notificações para um voo que não existe mais. Corrigido: cada voo agora tem seus alertas cancelados antes de ser excluído, na mesma chamada que já cancelava o alerta "Prepare as malas" da viagem.
- **Restaurar ou importar um backup não reagendava alarmes:** tanto a restauração da nuvem (`SettingsViewModel.restoreSelectedBackup`) quanto a importação local (`SettingsViewModel.importBackup`) inserem voos/viagens diretamente no banco, contornando o fluxo de salvar/editar onde os alarmes normalmente são agendados. Voos restaurados ficavam sem nenhum alerta até a próxima abertura do app, boot ou execução periódica do WorkManager — uma janela real de notificações perdidas logo após restaurar dados. Corrigido: ambos os fluxos agora chamam `AlarmReconciler.rescheduleAll()` após uma restauração/importação bem-sucedida.

Confirmado nesta revisão (sem necessidade de alteração): a isenção de otimização de bateria (v2.3.8) foi mantida — reduz o risco de o sistema encerrar o processo ou adiar o job periódico em OEMs agressivos, mesmo com `setExactAndAllowWhileIdle` já contornando o Doze padrão; a reconciliação periódica via WorkManager (v2.3.8) foi mantida — é a única camada que cobre "app parado por vários dias" sem depender do usuário abrir o app; todos os tipos de notificação (4 alertas de voo + "Prepare as malas") já passavam pela mesma infraestrutura única (`FlightNotificationManager.scheduleAlert()` + `AlarmReconciler.rescheduleAll()` + `FlightAlarmReceiver`), sem categoria descoberta.

### Changed — Versão

- `versionCode`: 28 → **29**
- `versionName`: 2.3.8 → **2.3.9**

---

## [2.3.8] — 2026-08-02

### Fixed — Infraestrutura de notificações resiliente a reboot, force-stop e app parado por dias

- **Causa raiz:** a reconciliação de alarmes introduzida na v2.3.7 (`AlarmReconciler`) só rodava em dois momentos — boot/atualização do app e abertura do app. Isso cobria bem o caso original (item editado há dias sem alarme), mas deixava uma lacuna real: se o usuário não reabrisse o app por vários dias, um alarme perdido nesse meio-tempo (otimização de bateria de fabricante, etc.) só seria recriado na próxima abertura — que podia já ser tarde demais para o alerta em questão.
- **Correção:** adicionada uma nova camada de reconciliação **periódica em segundo plano**, via `WorkManager` (nova classe `AlarmReconciliationWorker`, executando a cada 12h). O WorkManager persiste seu próprio agendamento e se re-registra sozinho após reboot, sem depender do `BootReceiver` ou de o usuário abrir o app — cobrindo exatamente o cenário de "app parado por vários dias" que as duas camadas anteriores não alcançavam sozinhas.
- **Isenção de otimização de bateria:** o app agora solicita ao usuário, uma vez, para ignorar a otimização de bateria (mesmo padrão de UX já usado para a permissão de notificações) — reduz a chance de o sistema cancelar alarmes pendentes ou impedir a execução do worker periódico em segundo plano.
- **Limitação de plataforma que permanece (não é um bug do app):** ao forçar a parada do app ("Forçar Parada" nas Configurações do Android), o próprio sistema operacional cancela todos os alarmes pendentes daquele app **e** bloqueia todos os broadcasts futuros (incluindo `BOOT_COMPLETED` e a execução do `WorkManager`) até o usuário reabrir o app manualmente. Isso é documentado como comportamento intencional do Android e não pode ser contornado por nenhum app — a reconciliação roda novamente assim que o usuário reabre o app, recriando todos os alarmes perdidos nesse intervalo.
- Logs de diagnóstico (criação/cancelamento/reagendamento/disparo de alarmes) adicionados em `FlightNotificationManager`, `AlarmReconciler`, `BootReceiver`, `FlightAlarmReceiver` e `AlarmReconciliationWorker` — ativos **apenas em builds DEBUG**, nunca no Release.

### Changed — Versão

- `versionCode`: 27 → **28**
- `versionName`: 2.3.7 → **2.3.8**

---

## [2.3.7] — 2026-08-02

### Fixed — Alinhamento do badge "Check-in" no card "Próximo Voo"

- O badge "Check-in" (exibido só enquanto a janela de check-in da companhia está aberta) ficava sem espaçamento em relação à borda esquerda do card, desalinhado em relação ao badge de contagem regressiva ("N dias") na borda direita. Corrigido para que ambos tenham o mesmo espaçamento em relação às bordas do card — os dois badges já usavam exatamente o mesmo estilo visual (forma, cor, altura, tipografia), só a margem estava incorreta.

### Fixed — Confiabilidade do sistema de notificações de voo

- **Causa identificada:** alarmes de voo (check-in, hora do aeroporto, embarque) e da notificação "Prepare as malas" só eram (re)agendados em dois momentos — ao salvar/editar o item, ou após reiniciar o dispositivo/atualizar o app (`BootReceiver`). Nada reestabelecia um alarme que o sistema operacional descartasse silenciosamente por outro motivo (otimização de bateria agressiva de fabricante, revogação da permissão de alarme exato, entre outros) — o item ficava sem notificação até o usuário editá-lo novamente.
- **Correção:** o app agora reconcilia todos os alarmes (voos ativos + viagens futuras) também **a cada abertura do aplicativo**, além dos dois pontos que já existiam. A reconciliação cancela e reagenda cada alarme de forma idempotente — o mesmo padrão já usado na recuperação pós-boot — nunca duplica notificações e não altera nenhuma regra de horário existente.
- Nova classe `AlarmReconciler`, reaproveitada tanto por `BootReceiver` quanto pelo novo ponto de chamada em `LoungeFlightControlApp.onCreate()`.

### Changed — Versão

- `versionCode`: 26 → **27**
- `versionName`: 2.3.6 → **2.3.7**

---

## [2.3.6] — 2026-08-02

### Fixed — Correção crítica: edição de voo apagava o vínculo com a viagem

- **Causa raiz:** ao editar um voo já vinculado a uma viagem, o salvamento usava `INSERT OR REPLACE`, que o SQLite executa internamente como um `DELETE` da linha existente seguido de um novo `INSERT`. Como o vínculo voo↔viagem tem `ON DELETE CASCADE`, esse `DELETE` implícito apagava silenciosamente o vínculo antes da nova linha ser inserida com o mesmo id.
- Corrigido para usar uma atualização real (`UPDATE`) ao editar um voo existente — o mesmo padrão já usado corretamente para hospedagem, aluguel de veículo e outros transportes. Cadastro de voo novo continua usando o fluxo de inserção normal.
- Auditoria confirmou que hospedagem, aluguel de veículo e outros transportes já preservavam o vínculo corretamente ao editar — não foi necessária nenhuma alteração nesses três.

### Fixed — Cards de voo com dimensões instáveis durante o flip

- O verso dos cards de voo passou a ter uma estrutura de linhas fixa (viagem, destino, horários, período, assento sempre presentes, mesmo quando algum desses dados não existe para o voo) — eliminando qualquer variação de altura entre voos diferentes ou durante a animação de flip. Nenhuma informação foi removida; campos sem valor continuam com o espaço reservado, apenas sem texto.

### Changed — Versão

- `versionCode`: 25 → **26**
- `versionName`: 2.3.5 → **2.3.6**

---

## [2.3.5] — 2026-08-02

### Added — Card reversível (flip 3D)

- O card "Próximo Voo" da Tela Inicial e os cards da tela "Voos Ativos" ganharam um efeito de flip 3D ao toque, revelando um verso com informações adicionais já existentes no app: nome da viagem vinculada, destino principal (cidade, estado, país), horário de partida → chegada, período da viagem (data inicial → final) e assento (quando informado, exibido apenas como ícone + valor).
- Animação de ~380ms com curva suave (`FastOutSlowInEasing`), transmitindo a sensação de um cartão físico sendo virado em vez de uma troca instantânea de conteúdo.
- O estado (frente/verso) nunca é persistido — trocar de aba, navegar, fechar/reabrir o app ou recriar a tela sempre volta todos os cards para a frente.
- Nos cards da tela "Voos Ativos", o verso exibe partida e chegada lado a lado (mesma linha) em vez de empilhadas, para que a altura do verso combine com a da frente e não haja "salto" visual durante o flip. No card "Próximo Voo" da Tela Inicial, partida e chegada permanecem empilhadas (layout original, aprovado, inalterado).
- Nenhum dado novo foi criado: todas as informações do verso já existiam no banco (voo e viagem vinculada) — nenhuma mudança de schema, backup, API ou sincronização.

### Changed — Cards de "Voos Ativos" com layout próprio

- Cada card da tela "Voos Ativos" (incluindo o primeiro, o voo mais próximo) usa seu próprio layout de lista — o mesmo card "Próximo Voo" da Tela Inicial não é mais reutilizado ali. O card "Próximo Voo" da Tela Inicial não foi alterado.

### Changed — Versão

- `versionCode`: 24 → **25**
- `versionName`: 2.3.4 → **2.3.5**

---

## [2.3.4] — 2026-08-01

### Changed — Reorganização da tela de Backup

- As seções "Dados" e "Nuvem" da tela de Configurações foram unificadas em um único bloco **"Backup"**, removendo a separação visual e os dois títulos.
- Nova ordem dos itens: Backup Local → Importar Backup Local → Conectado como (conta Google) → Backup na Nuvem → Restaurar Backup da Nuvem → Sair da Conta Google.
- Renomeações: "Exportar Backup" → **"Backup Local"**; "Importar Backup" → **"Importar Backup Local"**; "Restaurar da Nuvem" → **"Restaurar Backup da Nuvem"**. "Backup na Nuvem" permanece com o mesmo nome e comportamento (incluindo "Último backup: data/horário").
- Nenhuma mudança funcional nos fluxos existentes (backup local, importação, login/logout Google, backup e restauração na nuvem) — apenas reorganização visual e de texto.

### Added — Campo "Assento" no cadastro de voo

- Novo campo opcional **Assento** na tela de adicionar/editar voo, posicionado ao lado do campo "Número do Voo".
- Máximo de 6 caracteres, teclado em maiúsculas, aceita letras e números (ex.: 6C, 12A, 21F, 14ABC, EXIT).
- O valor é salvo junto com o voo e carregado automaticamente ao editar um voo existente.
- O assento é incluído automaticamente em todos os mecanismos de persistência e backup (banco de dados local, Backup Local, Importação de Backup Local, Backup na Nuvem, Restauração da Nuvem) — por já fazer parte da entidade do voo serializada nesses fluxos.

### Changed — Nova regra do projeto

- Todo dado informado manualmente pelo usuário passa a ser, por padrão, incluído em todos os mecanismos de backup e restauração do aplicativo.

### Changed — Versão

- `versionCode`: 23 → **24**
- `versionName`: 2.3.3 → **2.3.4**

---

## [2.3.2] — 2026-07-28

### Fixed — Busca em "Viagens"

- Ao buscar uma viagem que só existe em "Viagens anteriores", a seção passa a se expandir automaticamente para mostrar o resultado. Ao limpar a busca, a seção retorna ao estado (expandida/recolhida) em que estava antes da busca.

### Added — Notificação "Prepare as malas"

- Nova notificação disparada **7 dias antes** da data de início da viagem, às **13:09** no horário local, lembrando o usuário de preparar as malas.
- Toque na notificação leva diretamente para a Timeline da viagem correspondente.
- Agendada/reagendada automaticamente ao criar ou editar uma viagem, e cancelada ao excluir a viagem.
- Não é agendada se a viagem tiver menos de 7 dias de antecedência no momento do cadastro/edição.
- Reutiliza a infraestrutura existente de `AlarmManager`/canal de notificação já usada pelos alertas de voo.

### Changed — Versão

- `versionCode`: 21 → **22**
- `versionName`: 2.3.1 → **2.3.2**

---

## [2.3.1] — 2026-07-27

### Changed — Versão

- `versionCode`: 20 → **21**
- `versionName`: 2.3.0 → **2.3.1**
- Nenhuma mudança de código-fonte, layout, funcionalidade ou banco de dados — apenas identificação de versão. A tela "Sobre" continua exibindo a versão dinamicamente via `BuildConfig.VERSION_NAME`.

---

## [2.3.0] — 2026-07-27

### Changed — Nova base oficial de aeroportos

- **Migração da lista hardcoded para `airports_tripcontrol.json`**: a lista fixa de ~159 aeroportos embutida em `AirportUtils.kt` foi substituída por um arquivo JSON (`app/src/main/assets/airports_tripcontrol.json`) com **6.086 aeroportos**, carregado uma única vez por processo e mantido em cache em memória.
- **Integração da base OpenFlights**: 6.071 dos 6.086 registros vêm da base pública OpenFlights (aeroportos do mundo todo).
- **Aeroportos exclusivos do Trip Control**: 15 registros adicionais/corrigidos manualmente e marcados com `source: "tripcontrol"`, cobrindo casos não presentes ou incorretos na base pública.
- **Campo `source`**: cada aeroporto agora identifica sua origem (`"openflights"` ou `"tripcontrol"`), permitindo rastrear a procedência do dado.
- **Correções aplicadas na base**: nomes, cidades e coordenadas ajustados nos registros exclusivos do Trip Control antes da integração.

### Changed — Melhorias da busca de aeroportos

- **Novo algoritmo de relevância**: a busca por IATA/cidade passou a ranquear os resultados em 4 níveis de prioridade — (1) IATA idêntico à busca, (2) IATA que começa com a busca, (3) cidade que começa com a busca, (4) cidade que contém a busca — garantindo que o aeroporto mais óbvio (ex.: "SSA" → Salvador) sempre apareça primeiro, mesmo com milhares de aeroportos na base.
- **Busca restrita a IATA e cidade**: nome do aeroporto e país deixaram de participar da busca — com 6.000+ aeroportos, permitir correspondência por nome/país fazia resultados irrelevantes ofuscarem o aeroporto pretendido (ex.: "SSA" encontrando "Hassi Messaoud" antes de Salvador).
- **Limite de 5 resultados**, mínimo de 2 caracteres para buscar — comportamento inalterado.

### Added — Melhor comportamento do autocomplete de aeroportos

- **Exibição apenas do aeroporto correspondente após perda de foco**: ao sair do campo de origem/destino de voo (ou do campo de aeroporto no cadastro de sala VIP) com um código IATA válido digitado, a lista de sugestões desaparece e é substituída por um único card mostrando apenas o aeroporto selecionado — sem lista, sem necessidade de tocar novamente para conferir o que foi digitado. Com o campo em foco, o comportamento de busca/sugestões permanece exatamente o mesmo de antes.
- Aplicado nos dois pontos que usam busca de aeroporto por IATA: formulário de voo (origem e destino) e cadastro de sala VIP.

### Changed — Versão

- `versionName`: 2.2.5 → **2.3.0** (`versionCode` mantido em 20)

---

## [2.2.5] — 2026-07-26

### Changed — Hospedagem e Aluguel de Veículo: datas independentes

- Check-in/check-out (Hospedagem) e retirada/devolução (Aluguel de Veículo) voltaram a usar **seletores de data independentes** em vez do seletor de intervalo único — alterar uma data não move mais a outra automaticamente. Ambos os campos continuam restritos ao período da viagem, e a validação de que a data final não pode ser anterior à inicial permanece ativa.

### Changed — Versão

- `versionCode`: 18 → **20**
- `versionName`: 2.2.3 → **2.2.5**

---

## [2.2.3] — 2026-07-26

### Changed — Backup automático na nuvem: agendamento diário único

- **Removido o gatilho por debounce de 5 minutos e o backup ao enviar o app para segundo plano** — o único disparo automático agora é o agendamento diário às 13:09 (já existente desde a v2.2.2), simplificando o comportamento para um horário previsível em vez de múltiplos gatilhos concorrentes. Qualquer alteração continua marcando "backup pendente" imediatamente; o upload em si só ocorre no horário agendado (ou no backup manual, sempre disponível).
- Retenção de 7 backups na nuvem e o restante da lógica de resiliência (retry em caso de falha, proteção contra sobrescrita de backup vazio) não foram alterados.

### Changed — Textos de Backup/Restauração local

- Subtítulos de "Exportar Backup" e "Importar Backup" simplificados para "Salvar uma cópia de segurança" / "Restaurar uma cópia de segurança" (antes mencionavam "categorias"/"JSON" diretamente no subtítulo) — a seleção de categorias continua disponível normalmente ao tocar em cada ação.

### Changed — Versão

- `versionCode`: 17 → **18**
- `versionName`: 2.2.2 → **2.2.3**

---

## [2.2.2] — 2026-07-25

### Added — Filtros dinâmicos em Salas VIP

- Os chips de filtro por programa na tela Salas VIP deixaram de ser uma lista fixa de 5 programas hardcoded e passaram a ser gerados a partir dos programas realmente cadastrados pelo usuário — "Todos" e "Favoritos" continuam fixos e em primeiro lugar, os demais em ordem alfabética, sem duplicados, atualizando automaticamente ao criar/editar/excluir um programa.

### Changed — Ícone de "Como chegar"

- O campo "Como chegar" no detalhe da sala usa agora um ícone de rota, distinto do ícone de "Localização" (antes os dois usavam o mesmo ícone de pino).

### Added — Indicação de rolagem no Perfil do Viajante

- A fileira de chips-resumo (Viagens/Países/Cidades/Voos/Aluguéis) no topo do Perfil do Viajante ganhou um esmaecimento discreto nas bordas quando há conteúdo oculto para os lados, sinalizando que é possível rolar horizontalmente — sem setas, texto ou indicadores de página.

### Added — Seleção manual de tema

- Nova opção **Tema** em Configurações → Aparência, acima da cor de destaque, com três opções: Claro, Escuro e Seguir o sistema. A preferência é persistida e aplicada imediatamente.
- **Primeira instalação**: o app agora inicia sempre em **Tema Escuro**, independentemente do tema do sistema operacional (antes seguia o sistema por padrão). "Seguir o sistema" continua disponível e pode ser escolhido a qualquer momento. Usuários que já tinham uma preferência de tema salva não tiveram nada alterado.

### Changed — Componente único de chip

- Unificados em um único componente (`AppChip`, com variantes visuais `Solid`/`Outlined`) os chips antes duplicados em Salas VIP, Cartões, Sala VIP (programas/amenidades), Outros Transportes/Meios Próprios e categorias de Viagem — mesma aparência e comportamento de antes, apenas eliminando a duplicação de código.

### Changed — Diálogos de exclusão padronizados

- O padrão de confirmação de exclusão já usado em Cartões (lista do que será removido, impactos, aviso de irreversibilidade) foi generalizado (`AppDeleteDialog`) e passou a ser usado também em Salas VIP, Programas, Histórico e Viagens.

### Changed — Confirmação da restauração pela nuvem

- A restauração de backup pela nuvem (Google Drive) passou a usar exatamente o mesmo diálogo de confirmação já usado na importação local — informando que os dados atuais serão substituídos, que a ação é destrutiva e irreversível, e todas as categorias que serão restauradas.

### Added — Backup automático diário

- Além do backup automático já existente (5 minutos após a última alteração), o app agora também tenta um backup automático diário, uma vez por dia, às 13:09 — só quando há alterações pendentes desde o último backup enviado. Se o app estiver fechado nesse horário, o backup roda automaticamente na próxima abertura do app, desde que ainda não tenha rodado naquele dia. Falhas (sem internet, sessão expirada, erro temporário) não apagam backups existentes e são tentadas novamente na próxima oportunidade. Backups manuais continuam ilimitados e não afetam o agendamento automático.

### Changed — Histórico de backups na nuvem

- O número de backups mantidos no Google Drive aumentou de 3 para **7** — os mais antigos além dos 7 mais recentes continuam sendo excluídos automaticamente.

### Fixed — Card "Próximo Voo" exibindo voo já removido

- Corrigido: ao excluir da tela "Voos Ativos" o único voo ativo vinculado a uma viagem, o card "Próximo Voo" da Home continuava mostrando esse voo. A causa era um filtro de "voo ativo" duplicado na Home que não considerava a mesma regra (`hiddenFromActive`) já usada em "Meus Voos Ativos" — agora os dois usam a mesma fonte de verdade e o card some/atualiza imediatamente em qualquer criação, edição, exclusão, restauração, importação ou sincronização.

### Added — Tag de Check-in no card "Próximo Voo"

- O card "Próximo Voo" da Home agora mostra uma tag "Check-in" ao lado da tag de dias restantes (Check-in à esquerda, dias à direita, na mesma linha) sempre que o check-in do voo já estiver aberto — usando exatamente a mesma regra por companhia aérea (horas nacional/internacional) já aplicada em "Meus Voos Ativos". A tag não aparece (nem reserva espaço) antes da abertura ou depois do encerramento do check-in, e some/aparece automaticamente conforme o horário evolui. Tocar na tag abre a página de check-in da companhia, quando disponível.

### Added — Copiar localizador ao toque

- Tocar no localizador do voo agora copia o código para a área de transferência, com um aviso discreto ("Localizador copiado.") — disponível no card "Próximo Voo" da Home e nos cards de "Meus Voos Ativos" (o card em destaque já tinha essa função; os demais voos da lista passaram a ter também). Nenhuma alteração visual foi feita nos campos — sem destaque, ícone, sublinhado ou indicação de clique.

### Changed — Layout dos formulários de Outro Transporte e Meios Próprios

- Reorganizados os campos para agrupar informações relacionadas: em Outro Transporte, Data e Localizador ficam lado a lado, seguidos por Horário de partida e Horário de chegada lado a lado. Em Meios Próprios (que não tem Localizador), a Data ocupa a linha inteira sozinha, seguida por Horário de partida e Horário de chegada lado a lado — sem espaços vazios reservados. Nenhuma validação, máscara, autocomplete ou regra de negócio foi alterada, apenas a posição dos campos.

### Changed — Versão

- `versionCode`: 16 → **17**
- `versionName`: 2.2.1 → **2.2.2**

---

## [2.2.1] — 2026-07-24

### Added — Tipo de transporte "Carro"

- Nova opção "Carro" em Outros Transportes, com ícone próprio (deliberadamente distinto do ícone já usado em Aluguel de Veículos, já que são conceitos diferentes) — aplicado no seletor de tipo, na timeline da viagem e no indicador do cabeçalho. Ordem exibida no seletor: Carro, Ônibus, Trem, Embarcação, Outro. Totalmente compatível com registros existentes (nenhuma migração de banco necessária).

### Changed — Agrupamento das viagens anteriores

- A seção "Viagens anteriores" agora lista os anos recolhidos por padrão (ex.: "▶ 2025 / ▶ 2024 / ▶ 2023"); expandir um ano recolhe automaticamente qualquer outro ano aberto, com animação suave.

### Added — Múltiplos destinos: exibição completa e autocomplete de País

- A tela de detalhe da viagem agora exibe todos os destinos cadastrados, na ordem em que foram adicionados (antes só o primeiro destino aparecia). Viagens antigas com um único destino continuam exibidas normalmente.
- O campo País/Estado (destino principal e destinos adicionais) agora tem autocomplete, seguindo o mesmo padrão já usado no campo Cidade — sugestões vêm exclusivamente de valores já cadastrados em campos de País, nunca de cidades.

### Fixed — Pluralização no Perfil do Viajante

- Todas as frases do Perfil do Viajante agora aplicam singular/plural corretamente em português e inglês (ex.: "1 viagem" vs "2 viagens", "1 país" vs "2 países"), usando os recursos nativos de pluralização do Android (`<plurals>`), centralizados e sem concatenação de string espalhada pelo código.

### Changed — Versão

- `versionCode`: 15 → **16**
- `versionName`: 2.2.0 → **2.2.1**

---

## [2.2.0] — 2026-07-24

### Added — Perfil do Viajante

- Nova tela **Perfil do Viajante**, acessível por um botão dedicado no topo da tela "Viagens" (ícone de pessoa, ao lado do botão de adicionar viagem). Reúne estatísticas históricas calculadas a partir dos dados já cadastrados — nenhum dado novo é coletado, nenhuma tabela nova foi criada.
- **Resumo** no topo da tela: viagens concluídas, países visitados, cidades visitadas, voos realizados e carros alugados.
- **6 categorias** em formato de cards expansíveis — Viagens, Destinos, Voos, Hospedagens, Aluguel de veículos e Outros transportes — cada uma organizada em três seções fixas: Estatísticas, Recordes e Curiosidades, sempre em frases naturais (ex.: "Você já realizou 82 voos."), nunca em números isolados, tabelas ou gráficos.
- **Apenas um card fica expandido por vez**: abrir outro fecha automaticamente o anterior, com transição de altura suave.
- Toda estatística é calculada apenas quando há dados suficientes e confiáveis para isso — comparações do tipo "mais usado"/"mais visitado" exigem pelo menos 2 ocorrências e nunca são exibidas em caso de empate; uma categoria sem nenhum registro mostra uma mensagem de estado vazio em vez de estatísticas quebradas ou zeradas.
- Cálculo é feito uma única vez ao abrir a tela (não é um painel ao vivo), reaproveitando os repositórios já existentes — nenhuma consulta nova ao banco, nenhuma dependência nova.

### Changed — Versão

- `versionCode`: 14 → **15**
- `versionName`: 2.1.3 → **2.2.0**

---

## [2.1.3] — 2026-07-24

### Added — Categoria de viagem "Família"

- Nova opção de categoria selecionável no cadastro/edição de viagem, ao lado de Amigos, Casal, Lazer, Sozinho e Trabalho. Compatível com backup, importação e exportação sem qualquer alteração de schema (categorias continuam armazenadas como texto).

### Added — Múltiplos destinos por viagem

- O cadastro/edição de viagem agora permite adicionar destinos adicionais além do destino principal, cada um com cidade (com autocomplete) e estado/país (pré-preenchido com "Brasil", editável). O destino principal continua funcionando exatamente como antes — os destinos extras usam uma estrutura própria, totalmente aditiva, compatível com viagens e backups já existentes.

### Added — Cidade e estado na Hospedagem

- Novos campos opcionais de cidade e estado/país no cadastro de hospedagem, logo abaixo do nome, pré-preenchidos automaticamente com o destino principal da viagem ao adicionar uma nova hospedagem.

### Changed — Seleção de datas por intervalo único

- Viagem, Hospedagem e Aluguel de veículo passaram a usar um único seletor de intervalo de datas (Material 3) em vez de dois seletores independentes — primeiro toque define a data inicial, segundo define a final, e tocar em qualquer uma das duas datas já preenchidas reabre o intervalo para ajustar ambas.

### Changed — Validação de datas dentro do período da viagem

- Voos, hospedagens, aluguéis de veículo e outros transportes cadastrados a partir de dentro de uma viagem não podem mais ter datas fora do período da viagem (antes/depois de início/fim) — o seletor de datas já bloqueia a seleção inválida e uma mensagem explica o motivo quando aplicável. Fora do contexto de uma viagem (ex.: aba "Voos Ativos"), o comportamento permanece sem restrição, como antes.

### Changed — Sincronização do horário do aluguel de veículo

- Ao cadastrar um novo aluguel, os horários de retirada e devolução começam ambos em 12:00 e ficam sincronizados — alterar a retirada atualiza a devolução automaticamente — até o usuário editar a devolução manualmente pela primeira vez, quando a sincronização é interrompida e ambos os campos passam a ser independentes.

### Changed — Sugestões de autocomplete limitadas a 3 itens visíveis

- Os campos com sugestão automática (cidade, hospedagem, locadora, empresa de transporte) agora mostram no máximo 3 sugestões por vez, com rolagem interna para ver as demais quando houver mais resultados. Algoritmo de busca, ordenação e histórico não foram alterados.

### Changed — Viagens anteriores agrupadas por ano

- A lista de viagens anteriores (tela "Viagens") passou a exibir um cabeçalho de ano acima de cada grupo, mantendo a ordenação da mais recente para a mais antiga dentro de cada ano.

### Changed — Ícone de Outros Transportes não gira mais

- O ícone do card de Outros Transportes na timeline da viagem deixou de girar conforme o sentido do trecho (Ida/Volta/Conexão) — permanece sempre na posição padrão. O ícone do voo continua girando normalmente, sem alteração.

### Fixed — Posição de rolagem da lista de viagens

- Abrir uma viagem a partir da lista e voltar agora preserva a posição de rolagem e o estado (expandido/recolhido) da seção "Viagens anteriores" — antes, a lista sempre voltava para o topo.

### Fixed — Card "Voos ativos" do painel inicial

- Corrigido texto duplicado no card de voos do painel inicial (exibia "Voos ativos" duas vezes); o card volta a seguir exatamente o mesmo padrão visual dos demais cards do painel (número em destaque + rótulo único abaixo).

### Fixed — Botão de adicionar destino

- Corrigido símbolo "+" duplicado e texto do botão de adicionar destino extra na tela de edição de viagem; o botão agora exibe um único "+" seguido de "DESTINO", em caixa alta.

### Fixed — Cabeçalho do seletor de intervalo de datas

- Reduzido o tamanho da fonte do resumo de datas no topo do seletor de intervalo (Material 3) e reorganizadas as duas datas em linhas separadas — antes, a data final podia quebrar em várias linhas por excesso de texto na mesma linha.

### Fixed — Nomes dos aeroportos ausentes na primeira abertura da edição de voo

- Corrigida uma condição de corrida na tela de edição de voo: em algumas viagens, ao abrir a edição pela primeira vez, os códigos IATA de origem/destino apareciam mas os nomes dos aeroportos não — bastava sair e entrar novamente para corrigir. A causa raiz era um estado local que só era inicializado na primeira composição da tela, antes dos dados do voo estarem totalmente carregados; agora esse estado se mantém sincronizado com os dados reais assim que chegam, sem necessidade de sair e voltar.

### Changed — Versão

- `versionCode`: 13 → **14**
- `versionName`: 2.1.2 → **2.1.3**

---

## [2.1.1] — 2026-07-23

### Changed — Cadastro de voos agora é uma tela completa

- **Substituído o `ModalBottomSheet` de cadastro/edição de voo por uma tela completa** (`FlightFormScreen`), seguindo o mesmo padrão dos demais cadastros do app (AppTopBar + botão Salvar fixo no rodapé). Toda a lógica existente foi preservada: ViewModel, validações, integração com a API de busca, agendamento de notificações e persistência — apenas o container visual mudou. Ao salvar, retorna automaticamente para a tela de origem (Voos Ativos ou a viagem). Proteção contra perda de dados não salvos reutiliza o mesmo diálogo de confirmação já usado nos demais formulários.

### Added — Horário de chegada do voo

- Novo campo **Horário de chegada**, usando o mesmo seletor de horário do campo de partida — preenchido automaticamente pela API quando disponível, editável manualmente, incluído em backup/importação e retrocompatível com voos já cadastrados (campo opcional, `null` para registros antigos).
- A timeline de cada viagem agora exibe, no card do voo, uma tag com o tipo de trecho (Ida/Volta/Conexão) e a faixa `partida → chegada` quando o horário de chegada está preenchido — continua funcionando normalmente quando não está.

### Changed — Autocomplete passa a considerar dados já cadastrados

- Além do histórico de sugestões já existente, os campos de cidade, hospedagem, locadora e empresa de transporte agora também sugerem valores já usados em viagens, hospedagens e outros transportes cadastrados — sem duplicados, sem diferenciar maiúsculas/minúsculas ou acentos. Sugestões aparecem imediatamente após uma importação/restauração de backup.

### Added — Avisos antes de excluir dados vinculados

- **Companhias aéreas personalizadas**: ao excluir, se houver voos usando aquela companhia, um aviso informa quantos voos serão afetados (eles continuam funcionando, apenas passam a exibir o código IATA em vez do nome personalizado). A exclusão não é bloqueada, apenas informada.
- **Cartões**: o diálogo de exclusão agora mostra quantos benefícios e quantas utilizações registradas serão apagados permanentemente junto com o cartão — o maior risco de perda de dados silenciosa do app.
- **Remoção de programa durante a edição do cartão**: se o programa desmarcado tiver utilizações registradas, um aviso pede confirmação antes de salvar; se o usuário cancelar, o programa permanece marcado.

### Added — Configurações de Voos reativado no menu de Configurações

- O item "Configurações de Voos" (companhias aéreas, antecedência de check-in) voltou a aparecer na tela de Configurações, de onde havia sido ocultado em uma versão anterior. Tela, ViewModel, Repository e navegação já existiam no código e foram apenas reconectados à interface — nenhuma lógica nova foi criada.

### Changed — Configurações

- Subtítulo de "Configurações de Voos" alterado de "Companhias, API lookup e notificações" para **"Companhias aéreas e notificações de voos"**.

### Removed — Configuração de API de voos removida da interface

- A seção "Chave de API" e a seleção de provedor de API foram removidas da tela de Configuração das Companhias Aéreas — a API passou a ser gerenciada exclusivamente pelo desenvolvedor. O funcionamento interno da busca de voos não foi alterado.

### Changed — Restrição de edição para companhias aéreas padrão

- Companhias que acompanham o app (padrão/seed) não podem mais ser excluídas nem ter nome/código IATA alterados pela interface — permanecem editáveis apenas a antecedência de check-in e o link de check-in. Companhias criadas pelo usuário continuam totalmente editáveis e excluíveis, como antes.

### Changed — Tag de classificação do voo (Ida/Volta/Conexão) na timeline

- Removido o estilo "pill" (fundo colorido + borda) da tag na timeline da viagem; agora aparece como texto discreto (fonte menor, peso SemiBold, cor sutil), posicionado abaixo do horário do voo — sem alterar horários, companhia, origem/destino, ícones ou o restante do layout do card.

### Added — Horário de chegada em Outros Transportes

- Mesmo campo e comportamento do horário de chegada do voo, agora também disponível no cadastro de Outros Transportes (ônibus, trem, embarcação, outro) — campo opcional, retrocompatível com registros já existentes (`null` para os antigos).
- A timeline passou a exibir, para os cards de Outros Transportes, a mesma faixa `partida → chegada` e a mesma tag de classificação (Ida/Volta/Conexão) já usada para voos — reaproveitando o mesmo componente visual da timeline, sem duplicar lógica.

### Changed — Versão

- `versionCode`: 11 → **12**
- `versionName`: 2.1.0 → **2.1.1**

---

## [2.1.2] — 2026-07-23

### Added — Ano exibido na timeline da viagem

- O cabeçalho de cada dia na timeline passou a exibir o ano (ex.: "3 FEV." → "3 FEV. 2027"), facilitando identificar viagens antigas sem precisar abrir os detalhes. Formato, localização, fonte, tamanho, espaçamento e ordenação cronológica não foram alterados.

### Added — Ícone do card indica o sentido do trecho (Ida/Volta/Conexão)

- O ícone do card na timeline (avião ou meio de transporte) agora gira conforme a classificação do trecho: Ida mantém a orientação original (0°), Volta gira 180° (invertido), Conexão gira 90° (lateral). Reaproveita o mesmo ícone Material já usado — nenhum recurso gráfico novo, sem alteração de tamanho, cor, padding ou posicionamento.

### Changed — Versão

- `versionCode`: 12 → **13**
- `versionName`: 2.1.1 → **2.1.2**

---

## [2.1.0] — 2026-07-23

### Fixed — Indicador de progresso da restauração de backup na nuvem

- **"Restaurar da Nuvem" agora mostra seu próprio estado de carregamento**: antes, iniciar uma restauração acionava por engano o indicador visual do botão "Backup na Nuvem" (mostrando "Enviando backup…" e um spinner nele), enquanto o botão "Restaurar da Nuvem" — a ação que estava de fato em andamento — permanecia parado, sem nenhum feedback visual.
- **Causa**: um único estado de carregamento (`_cloudBusy`) era compartilhado entre as duas operações; a tela só sabia renderizar esse estado no botão de backup, então qualquer operação em andamento (backup ou restauração) aparecia ali.
- **Correção**: o estado de carregamento foi dividido em dois — um para backup, outro para restauração — cada botão passou a refletir somente a própria operação. "Restaurar da Nuvem" agora mostra "Restaurando da Nuvem…" com o mesmo indicador de progresso já usado no botão de backup, enquanto "Backup na Nuvem" permanece inalterado. As duas operações continuam mutuamente exclusivas (nunca é possível iniciar uma enquanto a outra está em andamento) — só a exibição do estado de carregamento foi corrigida; a lógica de backup/restauração em si não foi alterada.

### Changed — Versão

- `versionCode`: 10 → **11**
- `versionName`: 2.0.0 → **2.1.0**

---

## [2.0.0] — 2026-07-22

Renomeação do app para **Trip Control** e lançamento do módulo **Minhas Viagens** — o app deixa de ser exclusivamente sobre voos e salas VIP e passa a gerenciar a viagem inteira (voos, hospedagens, aluguel de carro, outros transportes, cartões e salas VIP).

---

### Added — Módulo "Minhas Viagens"

- **Nova aba "Minhas Viagens"** na Bottom Navigation, com lista de viagens (título, cidade, estado/país, período — sem imagens/capas) e criação via formulário dedicado (nome opcional; cidade e datas obrigatórias).
- **Tela de detalhe da viagem**: cabeçalho com cidade/período, indicadores por categoria (✈ voos, 🚌 ônibus, 🚆 trem, ⛴️ embarcação, 🏨 hospedagens, 🚗 aluguéis de carro — cada um com contador próprio, sem agrupar), timeline totalmente cronológica (data + hora) agrupada por dia, estado vazio com 3 botões de ação, e exclusão com diálogo de 3 escolhas quando há voos vinculados ("Manter os voos e excluir a viagem" / "Excluir tudo" / Cancelar).
- **Voos**: "Novo voo" reaproveita 100% o formulário e a lógica de salvamento já existentes em Meus Voos (sem duplicar entidade); "Vincular voo existente" apenas associa um voo já cadastrado à viagem, incluindo voos passados. Um voo vinculado continua aparecendo normalmente em Meus Voos e na Home.
- **Outros transportes**: ônibus, trem e embarcação, com companhia, origem/destino, localizador opcional, data/hora e tipo de trecho (ida/volta/conexão).
- **Hospedagens**: hotel/Airbnb/hostel, com check-in/check-out — incluindo horário obrigatório de cada um (padrão 12:00, editável) — código de reserva opcional e campo de observações livre; aparecem como duas linhas na timeline (check-in/check-out), cada uma com o horário exibido.
- **Aluguel de carro**: agência, retirada e devolução (data/hora), código de confirmação opcional (também duas linhas na timeline).
- **Novas entidades Room** (`AppDatabase` v14→15, `MIGRATION_14_15`): `TravelEntity`, `TravelFlightCrossRef` (many-to-many com `FlightEntity`, FK CASCADE), `TravelOtherTransportEntity`, `TravelLodgingEntity`, `TravelCarRentalEntity`.
- **Backup**: nova seção `BackupSection.TRAVELS`, 5 campos aditivos em `BackupData` (versão 5 → 6), 100% retrocompatível com backups antigos.
- **Datas sugeridas automaticamente**: qualquer item criado a partir da tela de detalhe da viagem (voo, transporte, hospedagem, aluguel) vem com a data pré-preenchida com a Data Inicial da viagem, e o calendário já abre nessa data — só uma sugestão, o usuário pode alterar.
- **Validação de intervalo de datas**: aplicada em Viagem, Hospedagem e Aluguel de Carro — o calendário da data final bloqueia datas anteriores à inicial, com mensagem de erro amigável como reforço.

### Changed — Voos passados agora são permitidos

- O `DatePicker` de cadastro/edição de voo não bloqueia mais datas anteriores a hoje — necessário para registrar histórico de viagens já realizadas e vincular voos passados a uma viagem.
- **"Meus Voos" agora é só a visão operacional** (mostra apenas voos futuros, como antes), mas a exclusão automática do banco foi removida: antes, todo voo com data passada era **apagado do banco** ao abrir a tela; agora ele só some da listagem, permanece no banco e continua aparecendo normalmente na timeline de "Minhas Viagens".

### Changed — Renomeação para Trip Control

- Nome exibido do app alterado de "Lounge Flight Control" para **"Trip Control"** em todas as strings visíveis (launcher, tela "Sobre", header da Home, onboarding, aviso de atualização).
- Prefixo dos backups (local e Google Drive) alterado de `lfc-backup-`/`lfc-bkp-` para `tripcontrol-backup-` — **sem quebrar compatibilidade**: backups antigos continuam sendo listados, restaurados e importados normalmente.
- `applicationId`, package, namespace, assinatura e configuração da Play Store **não foram alterados** — é uma atualização do mesmo app já publicado, não um novo app.

### Fixed

- **Diálogo de exclusão da viagem**: botão "Cancelar" ficava parcialmente cortado na parte inferior; espaçamento excessivo entre "O que deseja fazer?" e "Manter os voos e excluir a viagem". Causa: os dois botões ficavam empilhados numa `Column` customizada dentro do slot `dismissButton`, fora do padrão que o `AlertDialog` sabe posicionar com segurança. Reestruturado para usar os slots padrão.
- **Código do voo duplicado na timeline** (ex.: "G3 G31718" em vez de "G31718"): `flight.flightNumber` já é salvo com o IATA prefixado; a timeline concatenava o IATA de novo.
- **Contador de "Outros Transportes" não somava** ônibus/trem/embarcação no resumo do cabeçalho da viagem — corrigido e, na sequência, os três tipos passaram a ter indicador próprio em vez de um único contador agregado.
- **Ícone do indicador de transporte duplicado em dois lugares** (cabeçalho e timeline) — unificado numa única função (`transportTypeIcon`), eliminando a duplicação de lógica.
- **Espaço vazio entre a lista e o teclado** na busca de Salas VIP — `NavHost` não consumia o inset já reservado pela `BottomNavBar`, fazendo o `imePadding()` da tela somar o espaço duas vezes. Corrigido com `consumeWindowInsets(innerPadding)`.
- **Ícone ausente na Top App Bar de "Minhas Viagens"** (fase de validação visual, antes da implementação completa do módulo).
- Label "Data do voo" incorreto no formulário de "Outro transporte" (tela não é exclusiva de voos) → "Data".

### Added — Melhorias pós-lançamento (mesma v2.0.0, sem bump de versão)

- **Card "Viagens" na Home**: novo indicador no painel da tela inicial, junto de Cartões/Salas/Voos — mesmo componente (`StatCard`), mesmas dimensões e comportamento, mostrando a quantidade total de viagens cadastradas e navegando para a aba Minhas Viagens ao tocar. Atualiza automaticamente ao criar/excluir viagens.
- **Horários de check-in/check-out na hospedagem**: dois campos de horário agora obrigatórios no formulário (mesmo `TimePicker` já usado em Aluguel de Carro), pré-preenchidos com **12:00** e editáveis antes de salvar; carregados corretamente ao editar uma hospedagem existente.
- **Campo "Observações" na hospedagem**: opcional, multilinha, posicionado logo abaixo do código de confirmação — texto livre para informações do hotel, apartamento, estacionamento, café da manhã etc. Incluído automaticamente no backup local e no Google Drive (nenhuma mudança de schema de backup necessária).
- **Timeline 100% cronológica**: a ordenação por check-in/check-out deixou de usar chaves sintéticas de início/fim de dia — agora usa os horários reais cadastrados, junto com voos, outros transportes e aluguel de carro, sem nenhuma regra especial de posicionamento.
- **Feedback visual durante o backup na nuvem**: ao tocar em "Backup na Nuvem", a linha passa a mostrar um indicador de progresso e o texto "Enviando backup…"/"Uploading backup…" imediatamente, com o botão desabilitado até o fim da operação (sucesso ou erro). A proteção contra múltiplos backups simultâneos já existia na lógica; esta mudança é só a camada visual que faltava.
- **Lista de "Viagens" dividida em 2 seções**: viagens futuras/em andamento primeiro (ordenadas pela data de início mais próxima), seguidas — só quando existe ao menos uma viagem concluída — de uma seção "Viagens anteriores" (ordenada pela data de término mais recente). Layout do card não foi alterado, só o agrupamento/ordenação da lista.
- **Bottom Navigation reordenada** para Início / Viagens / Voos / Salas / Cartões.
- **Rename "Minhas Viagens" → "Viagens"** em todos os textos visíveis ao usuário (título da tela, AppBar, bottom nav, backup) — rotas e identificadores técnicos inalterados.
- **Formulário "Nova Viagem"**: campo "Cidade de destino" renomeado para "Cidade/Estado de destino" e "Estado/País" renomeado para "País"; ao criar uma viagem nova, "País" agora vem pré-preenchido com "Brasil" (texto livre, editável, sem lista fechada); ao editar uma viagem existente, o valor salvo é mantido normalmente.
- **Easter egg na tela de Configurações**: tocar 7 vezes consecutivas no bloco "Sobre" reproduz a animação do avião da splash screen cruzando a tela uma única vez, sem abrir diálogos ou alterar o restante da tela. A lógica da animação foi extraída para o componente reutilizável `PlaneCrossAnimation`, usado tanto pela splash screen quanto pelo easter egg — zero duplicação de código.

### Added — Melhorias pós-lançamento (ciclo 3, mesma v2.0.0, sem bump de versão)

- **Categorias da viagem**: novo campo multi-seleção no cadastro/edição da viagem (Trabalho, Lazer, Amigos, Casal, Sozinho), posicionado logo abaixo da Descrição, reaproveitando exatamente o mesmo componente visual da tag de tipo de voo (Ida/Volta/Conexão) — só que multi-seleção e organizado em `FlowRow` (quebra automática em várias linhas, nunca rolagem horizontal, tags nunca encolhem). Nenhuma, uma ou várias categorias podem ser selecionadas, sem limite. Persistido em `TravelEntity.categories` (`AppDatabase` v16→17, `MIGRATION_16_17`, lista separada por vírgula). Exibido na tela de detalhe da viagem logo abaixo dos indicadores (✈/🏨/🚗/etc.), oculto por completo quando nenhuma categoria foi selecionada.
- **Observação no cabeçalho da viagem**: a descrição da viagem (já existente no cadastro) passou a ser exibida logo abaixo do período no cabeçalho da tela de detalhe — só quando preenchida, limitada a uma linha com reticências quando ultrapassa o espaço disponível.
- **Formato "CIA, VOO 1234" na timeline**: o nome do voo na timeline da viagem, antes só o número (ex.: "AD4572"), agora mostra a companhia aérea em caixa alta antes do número (ex.: "AZUL LINHAS AÉREAS, VOO AD4572"), reaproveitando o mesmo `AirlineEntity.name` já usado no restante do app; fallback para o código IATA quando a companhia não está cadastrada.
- **Hospedagem e aluguel de carro — datas default mais precisas**: ao criar uma nova hospedagem a partir da tela da viagem, check-in agora vem pré-preenchido com a Data Inicial da viagem **e** check-out com a Data Final (antes, os dois vinham com a Data Inicial); o mesmo vale para retirada/devolução do aluguel de carro. Ao editar um item existente, as datas já salvas continuam preservadas normalmente — nenhuma mudança nesse fluxo.
- **Título da tela "Meus Voos" → "Meus Voos Ativos"**: só o título/AppBar da tela mudou; o rótulo "Voos" na Bottom Navigation permanece inalterado.
- **Fonte do nome da viagem discretamente menor** no card da lista de Viagens (novo estilo `travelName`, mesmo peso/cor/alinhamento do estilo anterior — só o tamanho da fonte mudou; o estilo `tripCode` original permanece intacto e continua sendo usado nos códigos IATA da Home).
- **Seção "Viagens anteriores" agora é expansível**: inicia sempre recolhida (nenhuma viagem concluída aparece por padrão), expande/recolhe ao tocar no cabeçalho da seção (ícone de chevron indicando o estado), sem persistir a escolha entre sessões. As viagens futuras/em andamento continuam sempre visíveis normalmente.

### Added — Melhorias pós-lançamento (ciclo 4, mesma v2.0.0, sem bump de versão)

- **"Vincular voo existente" mostra só voos ativos**: reaproveita exatamente a mesma regra de "Voos Ativos" (`FlightEntity.isActive()`) — nunca mais lista voos concluídos/expirados como opção para vincular a uma viagem.
- **Excluir um voo em "Voos Ativos" não apaga mais o histórico da viagem**: se o voo estiver vinculado a alguma viagem, a exclusão apenas o esconde da lista operacional (`FlightEntity.hiddenFromActive`) — o registro e todos os seus dados continuam intactos na timeline da viagem. Um voo não vinculado a nenhuma viagem continua sendo excluído normalmente. Excluir o voo **de dentro de uma viagem** passou a ser uma ação separada — "Remover desta viagem" — que só desfaz o vínculo com aquela viagem específica, sem tocar no cadastro do voo nem em outras viagens.
- **Outros transportes ampliados para 6 tipos**, nesta ordem: Ônibus, Trem, Embarcação, Helicóptero, A pé, A cavalo — com ícone próprio para cada um, reaproveitado tanto no formulário quanto na timeline e nos indicadores do cabeçalho da viagem (nunca duplicado).
- **Tipos de hospedagem ampliados para 6 opções**, nesta ordem: Hotel, Airbnb, Pousada, Hostel, Motel, Casa dos outros — compatível com registros já salvos como Hotel/Airbnb/Hostel, sem qualquer migração de dados necessária.
- **Indicadores do cabeçalho da viagem só aparecem quando a contagem é maior que zero** — agora vale para todos (✈ voos, 🏨 hospedagens, 🚗 carros e os 6 tipos de transporte), não só para os transportes.
- **Ícones de "Helicóptero" e "A cavalo" trocados** por opções mais apropriadas (o ícone anterior de "A cavalo" lembrava um ícone de "pet"/animal doméstico).
- **Fonte do nome da viagem reduzida** no card da lista de Viagens para ~75% do tamanho anterior (18sp, era 24sp) — peso, cor, espaçamento e layout do card inalterados.
- **Exibição padronizada de voos**: "COMPANHIA, VOO 1234" em caixa alta virou **"Companhia Aérea - Voo 1234"** (Title Case com acentos preservados, hífen no lugar da vírgula, "Voo" com V maiúsculo) — aplicado tanto na timeline da viagem quanto em "Vincular voo existente".
- **Categorias da viagem reordenadas** para Amigos, Casal, Lazer, Sozinho, Trabalho — só a ordem de exibição mudou; persistência continua por nome do enum, sem qualquer migração.
- **Corrigido o diálogo "Deseja sair sem salvar?" ao criar um voo de dentro de uma viagem**: o `BackHandler` do formulário de voo agora só intercepta o botão voltar quando há alterações não salvas (mesmo padrão já usado em `TravelEditScreen`), eliminando o comportamento inconsistente onde "Cancelar" podia deixar a navegação num estado incorreto.
- **Título da tela de Voos**: "Meus Voos Ativos" → **"Voos Ativos"** (só o texto; a busca, filtros e rótulo da bottom nav não mudaram).
- **Cards estatísticos da Home reordenados** para Viagens, Voos, Salas, Cartões (era Cartões, Salas, Voos, Viagens) — layout, tamanhos, ícones, cores e cálculos inalterados.
- **Accent Color revisado nas telas Viagens e Voos Ativos**: auditoria confirmou que ambas já seguem o mesmo padrão do resto do app (`MaterialTheme.colorScheme.primary` via os componentes compartilhados `AppTopBar`, `PrimaryButton`/`SecondaryButton`, `IndicatorChip`, `CategoryTag`) — nenhuma cor fixa fora do tema foi encontrada; nenhuma mudança de código foi necessária.
- **Backup em nuvem "inteligente"**: substituído o gatilho de upload a cada alteração (debounce de 15s) por um fluxo de sincronização pendente — qualquer alteração (em qualquer tabela do Room, incluindo agora as tabelas de Viagens, ou nas configurações) marca `pendingBackup = true` imediatamente, e o upload real só ocorre no primeiro destes eventos: **(A)** 5 minutos sem novas alterações (timer reiniciado a cada nova alteração), **(B)** o app ser levado para segundo plano com sincronização pendente, ou **(C)** o usuário tocar em "Backup na Nuvem" (ação manual, já existente, dispara o upload imediatamente). O JSON exportado, a pasta do app no Drive e a retenção dos 3 backups mais recentes permanecem exatamente os mesmos — nada mudou em `BackupManager`/`DriveBackupService`. O `InvalidationTracker` passou a observar também as 5 tabelas do módulo Viagens (antes não disparavam backup automático nenhum). A estrutura (`CloudBackupPreferences.pendingBackup`/`lastBackupAt`) já existia e está pronta para uma futura tela "Última sincronização" / "Alterações pendentes" — não implementada nesta rodada.

### Changed — "A pé", "A cavalo" e "Helicóptero" removidos da seleção de Outro Transporte (mesma v2.0.0, sem bump de versão)

- **Não são mais oferecidos como opção ao cadastrar um novo transporte** — o seletor de tipo em "Outro transporte" volta a mostrar só Ônibus, Trem e Embarcação.
- **Nenhum dado existente foi afetado**: o enum `OtherTransportType`, o schema do banco e a lógica de ícone/label não mudaram — só a lista de opções *oferecidas* na tela de cadastro. Um item já salvo como "A pé", "A cavalo" ou "Helicóptero" continua aparecendo normalmente na timeline da viagem, no indicador do cabeçalho e, ao abrir para editar, o próprio formulário mostra esse tipo como selecionado (só não é possível trocar *para* um desses três tipos em um item novo ou diferente).

### Added — Opção "Outro" em Tipo de Transporte / Changed — "Motel" e "Casa dos outros" removidos da seleção de Tipo de Hospedagem (mesma v2.0.0, sem bump de versão)

- **Tipo de Transporte ganhou a opção "Outro"**, disponível em todo lugar onde o tipo é selecionado — junto de Ônibus, Trem e Embarcação (ordem/comportamento das demais opções inalterado). Tem indicador próprio no cabeçalho da viagem (ícone dedicado, mesma regra "só aparece quando > 0" das demais categorias) e aparece na timeline como qualquer outro tipo.
- **Tipo de Hospedagem: "Motel" e "Casa dos outros" deixaram de ser oferecidos** ao cadastrar uma hospedagem nova — o seletor volta a mostrar Hotel, Airbnb, Pousada, Hostel e a nova opção **"Outro"**.
- **Nenhum dado existente foi afetado**: os enums `OtherTransportType`/`LodgingType`, o schema do banco e a lógica de ícone/label não mudaram — só a lista de opções *oferecidas* nas telas de cadastro. Uma hospedagem já salva como "Motel" ou "Casa dos outros" continua aparecendo normalmente e, ao abrir para editar, o formulário mostra esse tipo como selecionado (só não é possível trocar *para* um desses dois tipos num item novo ou diferente).

---

## [1.5.0] — 2026-07-17

Migração da busca de voos para backend Cloud Run, hardening do backup na nuvem (histórico + seleção + proteção contra sobrescrita) e In-App Update oficial da Play Store.

---

### Changed — Busca de voos migrada para Cloud Run

- **`CloudRunFlightProvider`** substitui `AeroDataBoxProvider` como implementação de `FlightLookupProvider`. Chama `GET https://lounge-flight-control-api-655957581949.southamerica-east1.run.app/flight?airlineCode=&flightNumber=&date=` — a chamada à RapidAPI passou a ocorrer no backend, não no app.
- **`FlightApiPreferences.resolveProvider()`**: branch `FlightProvider.AERODATABOX` agora instancia `CloudRunFlightProvider()` em vez de `AeroDataBoxProvider(key)`. Nome do enum mantido por compatibilidade com preferências já persistidas.
- **Resposta simplificada**: o Cloud Run já retorna o JSON no formato final (`originIata`, `destinationIata`, `departureTimeLocal`, `originCountryCode`, `destinationCountryCode`, `departureUtcOffsetMinutes`) — sem necessidade de navegar árvore aninhada nem extrair offset de string ISO.
- **Zero mudança em `FlightsViewModel`, `FlightFormSheet` ou qualquer tela** — a troca de provider é isolada pela interface já existente.

### Removed — Chave RapidAPI eliminada do aplicativo

- **`app/build.gradle.kts`**: bloco de leitura de `RAPID_API_KEY` (via `local.properties`/Gradle property) removido — não é mais necessário, a chave vive exclusivamente no backend (Secret Manager).
- **Nenhum segredo no APK/AAB**: confirmado via grep binário no artefato de release — zero ocorrência de chave RapidAPI.
- `AeroDataBoxProvider.kt` permanece no repositório como código não referenciado (não removido fisicamente nesta versão).

### Added — Histórico de 3 backups na nuvem

- **Múltiplos arquivos versionados**: cada backup na nuvem agora é salvo como um arquivo novo (`lfc-backup-yyyy-MM-dd-HHmm.json`) no Drive App Data Folder, em vez de sobrescrever um único arquivo fixo.
- **Poda automática**: após cada novo backup, mantém somente os 3 mais recentes — todo o restante (incluindo o arquivo legado `lfc-backup.json` e qualquer nome malformado) é excluído do Drive.
- **Filtro estrito por regex**: `DriveBackupService.listBackups()` só reconhece nomes no padrão exato `lfc-backup-yyyy-MM-dd-HHmm.json`; arquivos legados/corrompidos nunca aparecem na lista.
- **Fix de bug**: uma falha de parse de nome de arquivo antes causava exibição de `31/12/1969 21:00` (epoch 0 renderizado); agora entradas com timestamp inválido são descartadas em vez de assumir `0L`.

### Added — Seleção de backup na restauração

- **"Restaurar da Nuvem"** deixou de aplicar automaticamente o backup mais recente — agora exibe uma lista dos backups disponíveis (data/hora), com o mais recente pré-selecionado e opção de escolher outro.
- `CloudBackupManager.listAvailableBackups()` + `restoreBackup(fileId)` substituem o antigo `restoreFromCloud()` de auto-latest.
- **`BackupManager.importFromJson()` inalterado** — o restore por seleção usa exatamente o mesmo pipeline local (transação atômica, todas as seções).

### Added — Proteção contra sobrescrita acidental de backup

- **`BackupManager.hasUserData()`**: verifica se há cartões, voos, histórico ou nome de usuário configurado.
- **Guard em `CloudBackupManager.backupNow()`**: se o banco local estiver vazio (ex: logo após reinstalação, antes do usuário reintroduzir dados) e já existir um backup remoto válido, o upload é **abortado** — nunca sobrescreve um backup bom com um vazio.

### Added — Google Play In-App Update (Flexible)

- **API oficial do Play Core** (`com.google.android.play:app-update-ktx`), fluxo **Flexible** — nunca bloqueia nem força atualização.
- Verificação não-bloqueante no início do app (overlay em `MainActivity`, sem alterar splash/`AppNavGraph`).
- Diálogo "Nova versão disponível" com botões "Atualizar agora" / "Depois"; ao concluir o download, diálogo de "Atualização pronta" oferece reiniciar.
- Novos arquivos: `data/update/InAppUpdateChecker.kt`, `ui/update/InAppUpdateViewModel.kt`, `ui/update/InAppUpdatePrompt.kt`.
- **Limitação conhecida**: só é testável via Play Store real — sideload de APK nunca aciona o fluxo.

### Fixed — Bottom Navigation cortando o texto do item selecionado

- **`BottomNavBar.kt`**: o indicador (pill) do item selecionado foi movido para dentro do próprio `Column`, empilhado acima do label via `spacedBy`, eliminando o `Modifier.offset(y = -Space8)` que fazia o pill invadir ~3dp do topo do texto e cortá-lo visualmente. Ícone, cores e identidade visual inalterados.

### Changed — Versão

- `versionCode = 9`, `versionName = "1.5.0"`.

---

## [1.5.1] — 2026-07-22

Atualização do projeto para Android 16 (API Level 36), em conformidade com as novas exigências do Google Play para publicação. Nenhuma funcionalidade do aplicativo foi alterada — apenas melhorias internas de compatibilidade e manutenção.

---

### Changed — Migração para Android 16 (API Level 36)

- **`compileSdk`**: `35` → `36`.
- **`targetSdk`**: `35` → `36`.
- **Android Gradle Plugin (AGP)**: `8.7.2` → `8.10.0` — primeira versão estável com suporte oficial a compileSdk/targetSdk 36 (AGP 8.9 suporta no máximo API 35).
- **Gradle Wrapper**: `8.9` → `8.11.1` — versão mínima exigida pelo AGP 8.10.0.
- **Nenhuma outra dependência foi atualizada**: Kotlin, KSP, Compose BOM, Hilt, Room, DataStore, Credential Manager, Play Services Auth e Play Core (`app-update-ktx`) permanecem nas mesmas versões — nenhuma delas exige bump para compatibilidade com API 36.
- **Adequação às novas exigências do Google Play** para publicação (prazo da política: apps devem targetar API 36 a partir de 31/08/2026, com extensão possível até 01/11/2026).
- Builds DEBUG, RELEASE e AAB validados após a migração — nenhuma incompatibilidade encontrada (R8 e Lint de release sem erros).

---

## [Unreleased] — feature/post-1.1-improvements

Melhorias de dados, UX e confiabilidade pós-v1.1.2.

---

### Added — Release / Distribuição (Play Store)

- **Package rename**: `applicationId`/`namespace` alterados de `com.salasvip` para `com.dantweet.loungeflightcontrol`. Toda a árvore de source (~103 arquivos) movida; deep link scheme atualizado de `salasvip://flights` para `loungeflightcontrol://flights`; `SalasVipApp` renomeada para `LoungeFlightControlApp`; `Theme.SalasVip` para `Theme.LoungeFlightControl`.
- **Privacy Policy publicada**: `https://dantweet.github.io/lounge-flight-control-privacy/` (GitHub Pages dedicado) — requisito da Play Store atendido.
- **Play Store assets finalizados**: app icon 512×512, feature graphic 1024×500, screenshots de Home, Salas VIP, Voos e Cartões.
- **Google Play Console configurado**: conta developer ativa; categoria "Turismo e guia local"; app name "Trip Control"; short/full description preenchidas; classificação Livre.
- **Signing de produção configurado**: `app/build.gradle.kts` lê `KEYSTORE_PATH`/`KEYSTORE_PASSWORD`/`KEY_ALIAS`/`KEY_PASSWORD` de `local.properties` (gitignored); `signingConfigs.release` substitui o fallback de debug keystore quando o arquivo existe, com fallback automático para debug em dev local sem keystore. `isMinifyEnabled = true` + `ndk.debugSymbolLevel = "FULL"` habilitados no release.
- **Release AAB gerado e assinado** com keystore de produção, package `com.dantweet.loungeflightcontrol`.
- **Publicado em Google Play Internal Testing**: app disponível em `https://play.google.com/store/apps/details?id=com.dantweet.loungeflightcontrol`.
- **Blocker identificado**: Closed Testing (mínimo 12 testers ativos, 14 dias consecutivos) é exigido por contas developer pessoais novas antes de liberar produção pública — registrado em `KNOWN_ISSUES.md` (ISSUE-009).

### Added — Sistema de Seed de Salas (JSON versionado)

- **Seed de salas migrado para assets JSON**: salas VIP não são mais hardcoded em `SeedData.kt`. O `DatabaseSeeder` agora carrega os dados de salas via `LoungeSeedLoader`, que lê três arquivos da pasta `assets/`:
  - `lounges_seed.json` — entidades de salas VIP
  - `lounge_programs_seed.json` — crossRefs sala × programa
  - `lounge_amenities_seed.json` — amenidades por sala
- **`LoungeSeedLoader.kt`** e **`LoungeSeedModels.kt`**: novos arquivos em `data/local/db/`. `LoungeSeedLoader` usa `kotlinx.serialization` e lê via `Context.assets.open()`. `LoungeSeedModels` define os DTOs `LoungeSeedDto`, `LoungeProgramSeedDto`, `LoungeAmenitySeedDto` e a função de conversão `LoungeSeedDto.toEntity()`.
- **Seed versionado**: `SeedData.CURRENT_LOUNGE_SEED_VERSION = 1`. `DatabaseSeeder.seedLoungesIfNeeded()` compara com `UserPreferences.salasSeedVersion` — só executa se versão local for menor que a constante. Incrementar a constante + atualizar o JSON dispara re-seed na próxima abertura.
- **INSERT OR IGNORE**: `salaVipDao.insertSalasIfMissing()`, `insertCrossRefsIfMissing()`, `insertAmenitiesIfMissing()` — o seed nunca sobrescreve dados que o usuário personalizou.

### Added — Programas de Acesso

- **BRB Lounge** (`BRB`, `#000000`) adicionado como 5° programa pré-cadastrado em `SeedData.programs`.

### Added — Componente `AppTopBar`

- **`AppTopBar`** criado em `ui/components/AppTopBar.kt`. Header padronizado com: título, ícone opcional à esquerda, botão de voltar opcional, slot de actions. Usado em todas as telas de nível superior (Salas, Cartões, Voos, Programas, Configurações) e telas secundárias.

### Added — `IataSearchField` como componente compartilhado

- **`IataSearchField`** extraído para `ui/components/IataSearchField.kt`. Assinatura: `onSelect: (Airport) -> Unit`. Reutilizado em `SalaEditScreen` (seleciona cidade pela Airport) e mantém cópia privada em `FlightFormSheet.kt` (com `onSelect: (String) -> Unit` para compatibilidade com o formulário de voo).
- Display atualizado: `"${airport.iata} — ${airport.city}"` ou `"${airport.iata} — ${airport.city} — ${airport.name}"` quando o aeroporto tem nome popular.

### Changed — Base de Aeroportos

- **`AirportUtils.kt` expandido**: de ~25 aeroportos para 125+ (brasileiros + internacionais). `Airport` data class agora tem campo `name: String = ""` para nome popular do aeroporto (ex: `Airport("POA", "Porto Alegre", "Salgado Filho")`).
- **`searchAirports`** agora busca por IATA, cidade **e** nome do aeroporto — tudo via `.normalize()` accent-insensitive.

### Changed — Filtros da Tela de Salas

- **Chips de filtro mudaram de IATA para Programa**: `LoungeFilter` sealed interface: `Iata(iata)` substituído por `Program(programId)`. Chips exibidos: Todos, Favoritos, Bradesco Lounge, BRB Lounge, Priority Pass, LoungeKey, DragonPass.

### Changed — Amenidades

- **Catálogo de amenidades atualizado**: `spa` removido; `coffee` adicionado. Catálogo atual: `wifi`, `food`, `bar`, `shower`, `quiet`, `coffee`, `business` (definido em `SalaEditViewModel.AMENITY_CATALOG`).

### Changed — Tela de Voos

- **Header "Meus Voos"**: `AppTopBar` com título localizado `flights_title` (`"Meus Voos"` / `"My Flights"`).
- **Localizador no FlightRow**: cards da seção "Outros Voos" agora exibem `SurfaceBadge` com o localizador quando preenchido. Condição: `!flight.locator.isNullOrBlank()`.

### Fixed — Card "Próximo Voo" (HomeScreen)

- **Ícone de avião sempre centralizado**: layout do `TripCardContent` separado em dois rows independentes — Row 1: `IATA origem | linha+avião (weight) | IATA destino`; Row 2: nomes das cidades com `SpaceBetween`. Anteriormente, `Column` com cidade causava larguras assimétricas deslocando o ícone.

### Fixed — `SaldoCalculator`

- **Verificação de ilimitado priorizada**: `cardSaldo()` agora retorna `CardSaldo.Unlimited` imediatamente se qualquer benefício ativo for ilimitado, antes de contar os finitos. Corrige cenário onde cartão com benefício ilimitado + expirado mostrava saldo finito.

### Changed — Tela de Cartões

- **Lista de salas limitada**: card expandido exibe no máximo 5 salas. Botão "Ver todas as salas" (`cards_see_all_lounges`) aparece quando há mais de 5. Estado por cartão via `rememberSaveable(item.card.id)`.

### Changed — Modal de Verificação de Acesso

- **Formato "Cartão — Banco"**: `LoungeDetailViewModel` gera `cardName = "${option.card.name} — ${option.card.bank}"` para cada opção de acesso. Exemplo: `"Visa Infinite — Caixa"`.

### Changed — Backup/Restauração

- **`BackupData` versão 5**: adicionado campo `loungeOverrides: List<LoungeOverride>`. `LoungeOverride` armazena as personalizações do usuário por `salaId`: `localizacaoFisica`, `localizacao`, `regrasAcesso`, `programaIds`, `isFavorita`, `avaliacao`.
- **Estratégia de importação de Salas**: import insere salas do arquivo (`data.salas`), depois aplica `loungeOverrides` por `salaId` sobre as salas existentes — permite restaurar customizações sem sobrescrever o seed base.
- **`salasSeedVersion` definida após importação**: ao concluir import da seção SALAS, `userPreferences.setSalasSeedVersion(SeedData.CURRENT_LOUNGE_SEED_VERSION)` é chamado para evitar que o `DatabaseSeeder` re-insira salas deletadas pelo usuário na próxima abertura do app.

### Changed — Banco de Dados

- **Versão 12** (era 9). Três novas migrações:
  - `9 → 10`: remove as 9 salas hardcoded do seed antigo (sala_programa, amenities, utilizacoes e salas_vip) para que o seed JSON possa re-inserir do zero via INSERT OR IGNORE.
  - `10 → 11`: `ALTER TABLE salas_vip ADD COLUMN localizacaoFisica TEXT NOT NULL DEFAULT ''`.
  - `11 → 12`: cria índice único `UNIQUE INDEX index_amenities_salaVipId_tipo ON amenities(salaVipId, tipo)` — habilita INSERT OR IGNORE para amenidades; remove duplicatas anteriores preservando o registro mais antigo.

### Added — Backup na Nuvem (Google Drive)

- **Backup e restore via Google Drive App Data Folder**: nova seção "Nuvem" em Configurações com login Google, "Backup na Nuvem", "Restaurar da Nuvem" e logout. Os arquivos ficam exclusivamente na pasta oculta de dados do app no Drive — nunca em pastas visíveis.
- **Autenticação moderna**: Credential Manager + Sign in with Google (Google Identity Services) para identidade; `AuthorizationClient` (Play Services) para o escopo `drive.appdata`. **Nenhum token é persistido** — apenas o e-mail da conta (para exibir "Conectado como").
- **Mesmo formato do backup local**: o upload usa `BackupManager.exportToJson()` e o restore usa `importFromJson()` — zero duplicação de lógica, mesmo JSON, mesma transação atômica do restore local.
- **Backup automático**: `AutoBackupScheduler` (iniciado no `Application`) observa **todas** as tabelas Room via `invalidationTrackerFlow` + as preferências do usuário (DataStore). Debounce de 15s coalesce rajadas de alterações em um único upload. Upload nunca bloqueia a UI (Dispatchers.IO + Mutex contra uploads concorrentes).
- **Resiliência**: offline/não autenticado/falha → marca `pendingBackup` e segue sem interromper o usuário; retry automático quando a rede volta (`ConnectivityManager.NetworkCallback`) e a cada abertura do app. Logs com tag `CloudBackup`.
- **UI de status**: "Sincronizado" / "Backup pendente" / "Erro na sincronização" + data/hora do último backup.
- **Drive REST v3 via `HttpURLConnection`** (mesmo padrão do `AeroDataBoxProvider`) — sem Firebase, sem Retrofit, sem servidores próprios.
- Novos arquivos em `data/cloud/`: `GoogleAuthManager`, `DriveBackupService`, `CloudBackupManager`, `AutoBackupScheduler`, `CloudBackupPreferences` (DataStore `cloud_backup`).
- Dependências adicionadas: `androidx.credentials` (+play-services-auth), `googleid`, `play-services-auth`, `kotlinx-coroutines-play-services`. Permissão `ACCESS_NETWORK_STATE` adicionada.
- Backup local (exportar/importar JSON) permanece 100% intacto.

### Removed — Auto-lookup de voo (feature morta)

- **Auto-lookup removido completamente**: a auditoria técnica confirmou que o disparo automático do lookup **nunca funcionou** — o trigger interno jamais era chamado pelos setters do formulário. A infraestrutura era código morto: preferência `auto_lookup_enabled` (DataStore), toggle na `FlightSettingsScreen`, estado `autoLookup` no ViewModel, campo `autoLookupEnabled` no `FlightSettingsBackup` e 4 strings de UI (pt-BR/en-US).
- **Decisão de produto: lookup manual-only.** O botão "Buscar voo" (inline, visível quando companhia + data + número estão preenchidos) permanece 100% funcional e é o único modo de busca.
- **Compatibilidade**: backups antigos com o campo `autoLookupEnabled` importam normalmente (`ignoreUnknownKeys = true`); a chave residual no DataStore de instalações antigas é ignorada.
- `FlightsViewModel` simplificado: `triggerLookupIfReady(force)` eliminado; `triggerManualLookup()` chama `performLookup()` diretamente.

### Fixed — Segurança / RapidAPI Key removida do source

- **Chave hardcoded removida de `app/build.gradle.kts`**: eliminado o fallback `.getOrElse("94711293...")` que embutia a chave real no `BuildConfig` e tornava-a extraível via APK.
- **Novo mecanismo de resolução** (ordem de precedência):
  1. `local.properties` na raiz do projeto — lido via `java.util.Properties` (gitignored, preferencial para dev local)
  2. Gradle property `RAPID_API_KEY` — via `~/.gradle/gradle.properties` ou variável de ambiente (CI/CD)
  3. `""` (string vazia) — sem chave; lookup retorna `ApiError` silencioso; usuário preenche voo manualmente
- **`BuildConfig.DEFAULT_RAPID_API_KEY` preservado**: nenhum refactor nos consumidores (`FlightsViewModel`). Interface interna inalterada.
- **Nenhum secret em nenhum arquivo commitável**: `.kt`, `.kts`, `gradle.properties`, `strings.xml` — todos livres de credenciais. `local.properties` está no `.gitignore`.
- Fecha **ISSUE-004** registrada em `KNOWN_ISSUES.md`.

### Added — HomeScreen / Onboarding por Empty State

- **Onboarding contextual na Home**: composable privado `OnboardingCard` adicionado em `HomeScreen.kt`. Exibido na `LazyColumn` entre os stat cards e a seção "Acesso Rápido", com base nos dados reais do usuário — sem estado persistido, 100% reativo ao `HomeUiState`.
- **Cenário 1 — sem cartões** (`cardsCount == 0`): card com ícone `CreditCard`, título "Bem-vindo ao Trip Control", corpo explicativo e CTA "+ Adicionar cartão" → navega para `onAddCard`.
- **Cenário 2 — com cartões, sem voos** (`cardsCount > 0 && flightsCount == 0`): card com ícone `Flight`, título "Tudo certo com seus cartões!", corpo explicativo e CTA "+ Adicionar voo" → navega para `onAddFlight`.
- **Cenário 3 — com cartões e voos** (`cardsCount > 0 && flightsCount > 0`): onboarding não é exibido; Home renderiza normalmente.
- O card desaparece automaticamente quando o usuário cadastra o primeiro cartão/voo — sem lógica extra, apenas o estado reativo do Flow.
- Zero mudanças no `HomeViewModel` — `cardsCount` e `flightsCount` já estavam em `HomeUiState`.
- Strings adicionadas: `home_onboarding_no_card_{title,message,cta}` e `home_onboarding_has_card_{title,message,cta}` em `values/strings.xml` (pt-BR) e `values-en/strings.xml` (en-US).

### Added — Card "Próximo Voo" / Localizador (HomeScreen)

- **Localizador exibido no TripCard**: quando o campo `locator` do voo está preenchido, o card "Próximo Voo" da HomeScreen agora exibe o PNR (ex: `ABC123`) com o ícone `ConfirmationNumber`, logo abaixo do número do voo. Condição: `!flight.locator.isNullOrBlank()`. Sem alteração de modelo — `FlightEntity.locator: String?` já existia.

### Changed — Tela de Configurações (Settings)

- **Link "Configurações de Voos" ocultado da UI**: o `RowItem` de "Configurações de Voos" e seu `HorizontalDivider` foram removidos do `GroupedCard` de Cadastros em `SettingsScreen`. O lambda `onFlightSettings` permanece na assinatura do composable (não usado) para não alterar callers. `FlightSettingsScreen`, `FlightSettingsViewModel` e `FlightApiPreferences` permanecem intactos no código. Motivação: preparação para Play Store — evitar expor configurações avançadas de API ao usuário comum.

### Added — DataStore `salas_seed_version`

- **Nova chave em `UserPreferences`**: `intPreferencesKey("salas_seed_version")`. Default `0`. Flow exposto como `salasSeedVersion`. Setter: `setSalasSeedVersion(version: Int)`.

---

## [1.1.2] — 2026-06-15

Polimento de UI/UX e proteção contra perda de dados em formulários.

---

### Changed — HomeScreen

- **Ícone de avião no HomeHeader**: substituído o `AppLogo` (ícone de cloché) pelo `AppIcons.Flight` (avião) no `HomeHeader`. Tint: `MaterialTheme.colorScheme.primary`, tamanho `Icon26`. Alinha o header com o nome "Lounge **Flight** Control".

### Changed — Tema

- **Dark Mode permanente**: `MainActivity` chama `SalasVipTheme(darkTheme = true, ...)` com valor fixo. O app sempre usa tema escuro, independentemente da preferência do sistema ou do valor em DataStore. A chave `theme_dark` no DataStore continua existindo para compatibilidade de backup, mas não influencia mais o tema.
- **Toggle de tema removido das Configurações**: `RowItem` de Dark Mode removido do `GroupedCard` de Aparência em `SettingsScreen`. A seção Aparência exibe agora apenas a paleta de cores de destaque.

### Changed — Lista de Voos

- **`FlightRow` redesenhado**: cards da seção "Outros Voos" em `FlightsScreen` foram reestruturados para espelhar a estrutura do `NextFlightCard`. Nova estrutura `Box > Column` com 3 linhas:
  - Linha 1: nome da companhia + número do voo + badge de check-in | botões editar/excluir (`SpaceBetween`)
  - Linha 2: IATA de origem + ícone avião centralizado + IATA de destino (estilo `appTitle`)
  - Linha 3: badges de data, horário, nacional/internacional, tipo de voo via composable privado `SurfaceBadge` (`surfaceVariant`)
  - Container: `Box` com `AppTheme.colors.surface1`, borda `outlineVariant`, `ShapeL`, padding `Space16`

### Added — Proteção contra perda de dados em formulários de edição

- **`BackHandler` em `SalaEditScreen`**: pressionar voltar com alterações não salvas exibe `AlertDialog` antes de descartar. `SalaEditViewModel` recebeu `dirty: Boolean = false` no `SalaEditUiState`; todos os setters incluem `dirty = true`. `hasUnsavedChanges: Boolean get() = loaded && dirty`.
- **`BackHandler` em `CardEditScreen`**: mesma lógica de `dirty` / `hasUnsavedChanges` / `BackHandler` aplicada ao formulário de cartões. `CardEditViewModel` recebeu `dirty: Boolean = false` no `CardEditUiState`.
- **Proteção de swipe-dismiss em `FlightFormSheet`**: `rememberModalBottomSheetState` agora usa `confirmValueChange` para bloquear a transição para `SheetValue.Hidden` quando `hasUnsavedChanges == true`, exibindo o dialog de saída. Implementado com `rememberUpdatedState(state.hasUnsavedChanges)` para leitura sempre atual sem recriar o `sheetState`.

---

## [1.1.1] — 2026-06-14

Pacote de melhorias de UX e onboarding pós-v1.1.0.

---

### Added — Onboarding

- **Splash screen animada** (Lottie): app abre com animação fullscreen de avião cruzando a tela (~1.5s) antes de exibir a HomeScreen. Asset: `res/raw/splash_plane_animation.json`. Implementado com `lottie-compose 6.5.2` em `ui/screens/splash/SplashScreen.kt`; controle de navegação via `var showSplash` em `AppNavGraph.kt` — sem nova rota no `NavHost`, sem conflito com `navigateTab()/findStartDestination()`.

### Added — Voos

- **Busca por cidade no campo IATA**: campos de origem e destino do formulário de voo agora aceitam nome de cidade além do código IATA. Autocomplete com sugestões ao digitar ≥2 caracteres, case-insensitive e accent-insensitive via `.normalize()`. Lista de ~60 aeroportos brasileiros e internacionais centralizada em `domain/util/AirportUtils.kt`. Composable privado `IataSearchField` adicionado em `FlightFormSheet.kt`.
- **Número do voo opcional**: campo de sufixo do número do voo deixou de ser obrigatório para salvar. `canSave` não exige mais `flightNumberSuffix.isNotBlank()`. `fullFlightNumber` retorna `""` quando o sufixo está em branco, em vez de apenas o prefixo IATA.

### Changed — Registro de Utilização

- **Label renomeado na etapa "Acompanhantes"**: "ACOMPANHANTES" → "Titular + quantos acompanhantes?" (pt-BR) / "Cardholder + how many guests?" (en-US), usando nova string `register_companions_label`. Reduz ambiguidade na contagem (o titular também consome uma cota).
- **Campo "Número do voo" removido** do wizard de Registrar Acesso: informação não agrega valor ao registro de uso do lounge. O campo `UtilizacaoEntity.numeroVoo` foi preservado no banco de dados para compatibilidade com o histórico existente; novos registros salvam `""` neste campo.

### Changed — Identificação de Programas

- **Programas exibidos por nome completo em telas de acesso**: `ProgramChip` recebeu parâmetro `showFullName: Boolean = false`. Passado como `showFullName = true` apenas em: Verificar Acesso (`LoungeDetailScreen`) e Selecionar Benefício (`RegistrarUtilizacaoScreen`). Demais telas (listagem de salas, detalhe de sala, lista de cartões) continuam exibindo a sigla (`shortName`) para economia de espaço.

### Removed — UI de Edição de Benefício

- **Toggle de acessos de visitantes removido**: regra de negócio revisada — visitantes consomem os mesmos acessos do titular, sem cota separada. Removidos da UI de `CardEditScreen`: toggle "Aceita visitantes" e campo de quantidade de acessos exclusivos para visitantes. A coluna `quantidadeAcessosVisitantes` em `BeneficioEntity` foi **preservada no banco** por compatibilidade retroativa — novos benefícios salvam `null` neste campo.

---

## [1.1.0] — 2026-06-13

Suporte multilíngue completo e internacionalização da interface.

---

### Added — Internacionalização (i18n)

- **Suporte a dois idiomas**: Português (Brasil) e English (US). Todos os textos de interface externalizados para `res/values/strings.xml` (pt-BR) e `res/values-en/strings.xml` (en-US).
- **Seletor manual de idioma** nas Configurações: o usuário pode forçar pt-BR ou en-US independentemente do idioma do dispositivo Android.
- **Persistência em DataStore**: preferência `"app_language"` no store `"settings"`, com valores `"system"` / `"pt-BR"` / `"en-US"`. Gerenciada por `AppLocaleManager` em `data/preferences/`.
- **Aplicação via `attachBaseContext`**: idioma aplicado via `AppLocaleManager.wrap(context, language)` com `context.createConfigurationContext(config)` — compatível com `ComponentActivity` (não `AppCompatActivity`).
- **Notificações internacionalizadas**: textos dos 4 alertas de voo gerados no idioma ativo do app no momento do agendamento.
- **Backup/restore de idioma**: preferência `app_language` incluída no backup seletivo, seção SETTINGS.

---

## [1.0.0] — 2026-06-13

Primeira release oficial estável. Todas as funcionalidades abaixo foram desenvolvidas, validadas e estão presentes no código-base nesta data.

---

### Added — Core e Infraestrutura

- **Arquitetura MVVM** com separação clara entre UI (Compose), ViewModel (StateFlow), Repository e DAO
- **Room Database v8** (`salas_vip.db`) com 9 entidades: `CardEntity`, `ProgramEntity`, `BeneficioEntity`, `SalaVipEntity`, `SalaVipProgramaCrossRef`, `AmenityEntity`, `UtilizacaoEntity`, `AirlineEntity`, `FlightEntity`
- **Hilt 2.52** para injeção de dependência em todo o grafo — ViewModels, Repositories, BroadcastReceivers
- **DataStore Preferences** com dois stores independentes: `"settings"` (preferências do usuário) e `"flight_settings"` (configurações da API de voos)
- **Navigation Compose** com 12 rotas definidas, bottom navigation com 5 abas (Home, Salas, Cartões, Voos, Configurações) e transições slide+fade nas telas secundárias
- **DatabaseSeeder** que insere dados iniciais apenas na primeira execução do app (verificação por `programDao.count() == 0`)
- **Migrations incrementais** de v1 a v8 garantindo atualização sem perda de dados para todos os usuários já instalados
- **Single Activity** (`MainActivity`) com `windowSoftInputMode = adjustResize` para teclado
- **Application class** `SalasVipApp` com `@HiltAndroidApp`

---

### Added — Salas VIP

- **Cadastro completo de salas VIP** com os campos: nome, código IATA do aeroporto, cidade, país, terminal, portão mais próximo, horários de funcionamento, localização detalhada, política de acompanhantes, regras de acesso, avaliação em estrelas (0–5), favorita, observações
- **Listagem de salas** com filtros: Todas / Favoritos / por aeroporto (IATA)
- **Busca por nome** em tempo real com campo de texto inline na lista
- **Tela de detalhe** (`LoungeDetailScreen`) exibindo: informações completas, lista de programas aceitos (chips coloridos), amenidades disponíveis, e verificação de acesso por cartão/programa cadastrado pelo usuário com indicadores visuais
- **Amenidades** cadastradas por sala: Wi-Fi, alimentação, bar, chuveiro, área silenciosa, spa, business center
- **Marcar/desmarcar favorita** diretamente na tela de detalhe
- **Edição e exclusão** com `AlertDialog` de confirmação; ao excluir navega automaticamente para a lista
- **Avaliação com estrelas** interativas (0 a 5, suporte a meias estrelas na exibição)
- **Associação sala × programas** via tabela `sala_programa` (many-to-many)
- **9 salas VIP pré-cadastradas** como seed data: VIP CLUB (BSB), Bradesco Lounge (GRU), Plaza Premium Lounge (GRU), Bradesco Lounge (CGH), Ambaar Club (VCP), Plaza Premium Lounge (GIG), Bradesco Lounge (SDU), Advantage VIP Lounge (SDU), Advantage VIP Lounge (CNF)

---

### Added — Cartões de Crédito

- **Cadastro de cartões** com os campos: nome do cartão, banco emissor, bandeira (rede), últimos 4 dígitos, gradiente de cor personalizado (início + fim), cor de destaque, observações, status ativo/inativo
- **Visual de cartão de crédito** (`CreditCardVisual`) com gradiente, bandeira, número mascarado e nome exibidos na tela como réplica de um cartão físico
- **Texto adaptativo ao brilho** — cartões com gradiente claro recebem texto escuro automaticamente via cálculo de luminância
- **Bandeiras suportadas**: Visa, Mastercard, Amex, Elo, Hipercard e "Outro" (campo livre, máx. 10 chars)
- **Benefícios por programa**: cada cartão pode ter múltiplos benefícios de sala VIP — LIMITADO (com quantidade por período e data de validade) ou ILIMITADO
- **Saldo de benefícios** calculado em tempo real pelo `SaldoCalculator` com base no histórico de utilizações no período de vigência
- **Indicadores de cotas** (`AccessDots`) mostrando visualmente quantas utilizações restam
- **Expansão de cartão** na listagem para exibir benefícios detalhados sem navegar para outra tela
- **`AlertDialog` de confirmação** ao excluir cartão com aviso de impacto nos benefícios

---

### Added — Programas de Acesso

- **Cadastro de programas** com: nome completo, sigla (auto-gerada a partir do nome via `initials()`, editável, máx. 3 chars maiúsculos), cor hex personalizada
- **4 programas pré-cadastrados**: Bradesco Lounge (`BL`, #CC0000), Priority Pass (`PP`, #1B4F8A), Lounge Key (`LK`, #3A3A3A), Dragon Pass (`DP`, #1A1A2E)
- **Associação bidirecional**: programas se associam a salas (crossRef) e a cartões (via benefícios)
- **Proteção de exclusão**: não permite excluir programa que possua benefícios vinculados a cartões ativos
- **Chips de programa** (`ProgramChip`) coloridos com a cor hex do programa, usados em salas, cartões e no detalhe de acesso

---

### Added — Histórico de Utilizações

- **Registro de utilizações** via wizard de 4 etapas: seleção da sala → seleção do benefício/programa → número de acompanhantes → confirmação
- **Controle de acompanhantes** limitado ao saldo disponível: `máximo = cota restante - 1` (o titular ocupa 1 cota)
- **Histórico em timeline** (`HistoryScreen`) com todas as visitas ordenadas por data
- **Exclusão com undo** via Snackbar (ação temporária antes do commit definitivo)
- **Navegação rápida** para o detalhe da sala a partir de cada registro no histórico

---

### Added — Módulo de Voos

- **Cadastro completo de voos** com os campos:
  - Companhia aérea (seletor com todas as companhias cadastradas)
  - Data do voo (DatePicker Material 3 que bloqueia datas passadas)
  - Localizador / código de reserva (campo opcional, máx. 8 chars, armazenado em maiúsculas)
  - Número do voo (sufixo sem IATA; o prefixo é preenchido automaticamente via `AppTextField(prefix=)`)
  - Origem e destino (campos IATA com placeholder BSB / SDU)
  - Horário de partida local (TimePicker Material 3, formato HH:mm)
  - Tipo de voo: IDA / VOLTA / CONEXÃO
  - Indicador nacional / internacional (toggle manual ou auto-preenchido pelo lookup)

- **Busca automática de dados do voo via API** (AeroDataBox / RapidAPI):
  - Preenche automaticamente: origem, destino, horário de partida, status internacional
  - Botão "Buscar voo" inline ao lado do campo de número, visível apenas quando os 3 campos-chave estão preenchidos (`canLookup == true`) e o estado é `Idle`
  - Estados do lookup: `Idle → Loading → Found / NotFound / ApiError`
  - Auto-lookup configurável (ligado por padrão); pode ser desativado em Configurações de Voos

- **7 companhias aéreas pré-cadastradas** com tempos de check-in individuais por voo:
  - Azul (AD): 72h nacional e internacional
  - Gol (G3): 48h nacional e internacional
  - LATAM (LA): 48h nacional e internacional
  - Air France (AF): 30h nacional e internacional
  - American Airlines (AA): 24h nacional e internacional
  - Copa Airlines (CM): 24h nacional e internacional
  - TAP Air Portugal (TP): 36h nacional e internacional

- **Cadastro de companhias aéreas personalizadas** (campo `isCustom`) com URLs de check-in individuais

- **4 alertas de notificação por voo** agendados no momento do cadastro via `AlarmManager`:
  1. **Check-in aberto** — dispara com antecedência configurada por companhia e tipo de voo (nacional/internacional)
  2. **Hora de ir ao aeroporto** — 3h antes (doméstico) ou 4h antes (internacional)
  3. **Embarque aberto** — 50min antes (doméstico) ou 80min antes (internacional)
  4. **Embarque encerrando** — 30min antes (doméstico) ou 50min antes (internacional)

- **Tipos de voo**: IDA, VOLTA, CONEXÃO — armazenados como string no banco de dados

- **Exit dialog** ao tentar fechar o formulário com campos preenchidos em modo de criação: "Deseja sair sem salvar?" com opções Sair / Cancelar

- **Cleanup automático**: voos com data anterior ao dia atual são removidos automaticamente no `init` do ViewModel

- **Tela de lista de voos** (`FlightsScreen`) exibindo apenas voos ativos (data ≥ hoje), com ações de editar e excluir por card

---

### Added — Alertas e Notificações

- **Canal de notificação** `"flight_alerts"` registrado com `IMPORTANCE_HIGH` ("Alertas de Voo")
- **AlarmManager com exact alarms**: usa `setExactAndAllowWhileIdle` quando a permissão `SCHEDULE_EXACT_ALARM` está concedida, com fallback para `setAndAllowWhileIdle`
- **Notificações rich text** com `BigTextStyle` para o corpo completo
- **Deep link nas notificações**: tocar em qualquer alerta de voo abre o app diretamente na aba de Voos via URI `salasvip://flights`
- **Reabertura correta com app em foreground**: `DisposableEffect` com `addOnNewIntentListener` no `AppNavGraph` garante que o deep link funcione mesmo quando o app já está aberto
- **BootReceiver** (`@AndroidEntryPoint`) reescalona todos os alarmes de voos futuros após reinicialização do dispositivo (`BOOT_COMPLETED`) ou atualização do app (`MY_PACKAGE_REPLACED`) usando `goAsync()`
- **Textos das notificações**:
  - Check-in: `"O check-in do voo {airline} {número} ({origin}→{dest}) abriu. Faça agora!"`
  - Aeroporto: `"Seu voo {airline} {número} para {dest} decola às {HH:mm}. Está na hora de ir pro aeroporto!"`
  - Embarque aberto: `"{airline} {número} ({origin}→{dest}) — embarque aberto. Dirija-se ao portão."`
  - Embarque encerrando: `"Última chamada! Embarque do voo {airline} {número} para {dest} encerrando. Apresse-se!"`

---

### Added — Backup e Restauração

- **Exportação seletiva em JSON** com seleção de seções via `BackupSectionDialog` (checkboxes com select all / clear all)
- **Importação seletiva** com mesma interface de seleção + `AlertDialog` de confirmação antes de aplicar
- **7 seções de backup independentes**:
  - `SETTINGS` (`"settings"`) — Configurações Gerais: nome do usuário, cor de destaque, tema
  - `SALAS` (`"lounges"`) — Salas VIP com amenidades e crossRefs de programas
  - `CARDS` (`"cards"`) — Cartões de crédito
  - `PROGRAMS` (`"programs"`) — Programas de acesso e benefícios
  - `HISTORY` (`"history"`) — Histórico de utilizações
  - `FLIGHTS` (`"flights"`) — Voos e configurações da API
  - `AIRLINES` (`"airlines"`) — Companhias aéreas
- **Nomenclatura de arquivo** gerada automaticamente:
  - Todas as seções: `lfc-bkp-YYYY-MM-DD-ALL.json`
  - Seção única: `lfc-bkp-YYYY-MM-DD-{SECAO}.json`
  - Seleção parcial: `lfc-bkp-YYYY-MM-DD-PARTIAL.json`
- **Versão do formato**: `BackupData v4` com campo `includedSections: List<String>`
- **Backward compatibility**: backups v1–v3 (sem `includedSections`) são importados como "todas as seções presentes"
- **Proteção de airlines**: se a restauração resultaria em lista vazia de companhias aéreas, o sistema insere automaticamente as companhias padrão do `SeedData`

---

### Added — Configurações de Voos

- **Tela `FlightSettingsScreen`** acessível via Configurações → Configurações de Voos
- **Toggle de auto-lookup**: ativar/desativar busca automática de dados ao preencher o número do voo
- **Seleção de provider**: AeroDataBox (padrão) ou Manual (sem API)
- **Campo de chave de API personalizada**: substituição da chave padrão para usuários com conta RapidAPI própria

---

### Added — UI / UX

- **Identidade visual "Trip Control"**:
  - Paleta baseada no design handoff (`loungecontrolicons/design_handoff_lounge_control/`)
  - Cor de destaque padrão: Azul Petróleo `#4A94D0`
  - 7 opções de cor de destaque: Azul Petróleo (padrão), Amarelo Ouro, Azul Céu, Cereja Latam, Laranja Gol, Roxo Ametista, Verde Esmeralda
  - Suporte completo a tema escuro e claro (padrão: escuro)

- **Launcher icon adaptativo** (API 26+):
  - Foreground: ícone master 1024×1024 escalado para 432×432 (xxxhdpi)
  - Background: fundo sólido `#0C1929` (azul escuro)
  - Monochrome: versão grayscale para temas monocromáticos do Android
  - Ícones legados: gerados em todas as densidades (mdpi 48px até xxxhdpi 192px)

- **Dashboard (HomeScreen) remodelada**:
  - Header com logo + título "Trip Control" + avatar circular com inicial do usuário (atalho para Configurações)
  - **Card "Próximo Voo"** (`TripCard`) com design inspirado em boarding pass:
    - Gradiente de fundo `TripGradient1 → TripGradient2 → TripGradient3` com glow no canto
    - Exibe: IATA de origem e destino com nome da cidade, linha de rota com ícone de avião centralizado, número do voo, data formatada, horário e tipo (nacional/internacional)
    - Divisor pontilhado com entalhes laterais estilo ingresso de embarque
    - Badge de countdown: "hoje" / "amanhã" / "N dias"
    - Estado vazio quando não há voos cadastrados
  - **3 cards de estatísticas** clicáveis: Cartões / Salas / Voos (contagem com ícone e label)
  - **Seção "Acesso Rápido"** com 4 ações diretas: Adicionar voo, Cadastrar Sala VIP, Cadastrar Cartão de Crédito, Cadastrar Programa de Acesso
  - **Seção "Salas Favoritas"** (exibida apenas quando há favoritas) com link "Ver todas" para a aba de Salas; badge "Acesso" quando o usuário possui cobertura para a sala

- **Solicitação de permissão de notificação** no primeiro acesso (Android 13+) diretamente na HomeScreen

- **`AppTextField`** com suporte a slot `prefix: @Composable` para exibição de prefixo IATA nas telas de voo (ex: `"LA "` antes do campo de número)

- **Transições de tela**: telas top-level sem animação; telas secundárias com slide horizontal + fade em 250ms

- **Componentes de design reutilizáveis**: `CreditCardVisual`, `ProgramChip`, `AccessDots`, `StarRating`, `AmenityTag`, `LoungeCard`, `AppTopBar`, `AppTextField`, `AppButtons`, `AppToggle`, `Stepper`, `OverlineLabel`, `AppLogo`, `AppIcons`

---

### Fixed — Correções Realizadas Durante o Desenvolvimento

- **`BootReceiver`**: adicionado handler para `MY_PACKAGE_REPLACED` além de `BOOT_COMPLETED`, garantindo que alarmes sejam reescalonados também após atualizações do app instalado

- **Backup de companhias aéreas (P0)**: corrigido comportamento onde `clear()` sempre apagava as airlines mas o `insertAll` era condicional — instalações com backups antigos podiam ficar sem nenhuma companhia aérea cadastrada após restauração

- **Backup de `accentColor` e `themeDark`**: campos de preferências de tema não eram exportados nem importados no backup. Adicionados ao `BackupData` com lógica de importação protegida (`if (data.accentColor.isNotBlank())` e `data.themeDark?.let`)

- **Backup de `nomeUsuario`**: nome do usuário agora incluído na seção `SETTINGS` do backup

- **`flightDao.insertAll` incondicional**: importação de voos aplicava a inserção apenas quando a lista não era vazia, mas sempre executava o `clear()` — corrigido para inserção sempre ocorrer quando a seção FLIGHTS está ativa

- **URLs de check-in das companhias aéreas**: migração 5→6 corrigiu instalações com URLs `NULL` herdadas de versões anteriores; migração 6→7 aplicou correção adicional belt-and-suspenders para URLs vazias (`""`)

- **Ordenação de companhias aéreas**: campo `sortOrder` (migration 3→4) com fix específico (migration 5→6) para instalações que tinham sortOrder = 999 (valor padrão da migration) em vez da ordem correta 1–7

- **Dragon Pass**: adicionado como 4° programa padrão na migration 7→8 com crossRef automática para a sala VIP CLUB BSB, sem impacto em instalações que já tinham o programa

- **Campos `checkinUrl` nas companhias**: coluna adicionada na migration 4→5 e populada na migration 5→6 para todas as companhias padrão com URLs corretas dos portais de check-in online

- **Deep link com app em foreground**: notificações de voo não navegavam para a aba de Voos quando o app já estava aberto. Corrigido com `DisposableEffect + addOnNewIntentListener` no `AppNavGraph`

- **Ordem dos campos no formulário de voo**: reordenação para fluxo mais intuitivo — Localizador posicionado antes do Número do Voo (para seguir a lógica de preenchimento a partir do itinerário)

- **DatePicker de voo**: datas passadas eram selecionáveis. Corrigido com `SelectableDates` customizado bloqueando `utcTimeMillis < todayMs`

---

*Trip Control v1.0.0 — build estável por dantweet*
