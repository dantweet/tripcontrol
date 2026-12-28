# Ajustes — Trip Control

Registro central das rodadas de ajustes. A rodada mais nova fica no topo; as anteriores ficam abaixo como histórico.

## Rodada 13 (implementada na 4.1.0; base: 4.0.5)

> Implementada em 28/12/2026 na 4.1.0 (`versionCode` 196). Itens 1 e 2 conforme as decisões abaixo. Testes: `Round13LoungeCatalogRobolectricTest` (2) e `Round13LoungeReportRobolectricTest` (3); suíte completa 492 testes, 0 falhas.

### 1. Mais 11 salas VIP no Brasil (planilha 07)

**Pedido:** "Analise a planilha 07_Novas_salas_brasil na pasta dados\Referencias\DadosBrutos\salasvip e inclua nas salas padrao do aplicativo."

**Material (`07_Novas_salas_brasil.xlsx`, pesquisa de 28/12/2026):** abas Brasil (11 salas, 27 colunas no formato da lista 04), Conferência (por que cada sala é diferente das já cadastradas), Fontes (49 fontes) e Critérios.

**Conferência no código:** nenhuma das 11 existe hoje em `lounges_seed.json` (264 salas). Comparei pelo aeroporto e pelo nome com todas as salas de CGB, CNF, CWB, FEN, FLN, GIG, GRU, IGU e VCP. Os 9 aeroportos já estão na base do app; não há aeroporto novo.

**Funcionamento atual:** as salas padrão vêm de três arquivos em `app/src/main/assets` (salas, programas, comodidades). Quando `CURRENT_LOUNGE_SEED_VERSION` (hoje 14, em `SeedData.kt`) sobe, o app atualiza as salas padrão na abertura e acrescenta as novas. Favoritas, avaliações, notas e salas do usuário não mudam. A sala só tem classificação Nacional ou Internacional, os 11 programas e as 8 comodidades do app.

**Proposta:**

| # | Sala | Aeroporto | Classif. | Terminal | Horário | Programas | Comodidades |
|---|---|---|---|---|---|---|---|
| 1a | BRT Lounges Cuiabá | CGB | Nacional | Terminal principal – Área pública | 24h | Dragon Pass | Wi-Fi, Refeições |
| 1b | BRT Lounges Confins – Sala Terra | CNF | Nacional | Terminal 1 – Área pública | 24h | Dragon Pass | Refeições, Trabalho, Silencioso, Ducha |
| 1c | Break Travel Lounge | CWB | Nacional | Terminal principal – Área pública | 24h | Dragon Pass | Wi-Fi, Café, Refeições, Trabalho |
| 1d | Blue Lounge Noronha | FEN | Nacional | Terminal principal – Área externa | 09:30–17:30 | nenhum | Refeições |
| 1e | AMAE Lounge – Área pública | FLN | Nacional | Terminal principal – Área pública | 24h | Dragon Pass | Wi-Fi, Refeições, Silencioso, Ducha |
| 1f | AMAE Lounge – Embarque doméstico | FLN | Nacional | Terminal principal | 08:00–20:00 | Dragon Pass | Refeições, Trabalho, Silencioso |
| 1g | American Airlines Admirals Club | GIG | Internacional | Terminal 2 Internacional | 14:00–23:30 | nenhum | Wi-Fi, Refeições, Bar, Ducha, Área infantil |
| 1h | Star Alliance Lounge | GIG | Internacional | Terminal 2 Internacional | 12:00–01:00 | nenhum | Refeições, Ducha |
| 1i | Visa Infinite Privilege Lounge | GRU | Internacional | Terminal 3 | 24h | nenhum | Refeições, Bar |
| 1j | Emerald Lounge – Foz do Iguaçu | IGU | Nacional | Terminal principal | 03:00–21:00 | Dragon Pass | Wi-Fi, Refeições |
| 1k | BRT Lounges Viracopos | VCP | Internacional | Terminal internacional – Píer A | 07:00–22:00 | Dragon Pass | Refeições, Bar, Trabalho, Silencioso, Área infantil |

- País: Brasil. Cidade igual à das salas já cadastradas no aeroporto (CNF → Belo Horizonte, VCP → Campinas). Localização física: a da planilha, resumida. IDs: os da planilha (`seed_cgb_brt_lounges_cuiaba` etc.), todos inéditos.
- **Regras para os dados incertos (as mesmas das Rodadas 04 e 07):**
  - Só entram programas que o app já tem e que a planilha confirma. Ficam de fora Visa Airport Companion (FLN ×2, IGU), Mastercard Airport Experiences (FEN), Admirals Club/oneworld (GIG), Star Alliance (GIG) e Visa Infinite Privilege (GRU). Por isso 1d, 1g, 1h e 1i entram sem programa, como já acontece com o Admirals Club, a LATAM e a Visa Infinite Lounge de GRU. O usuário pode completar na edição da sala.
  - Comodidades: só as que o texto de serviços cita. "Bebidas" sozinho não vira Bar; Bar só com bar ou coquetelaria. Ducha entra mesmo quando é cobrada à parte (1e). Sala de reunião, estação de trabalho e cabines viram Trabalho; área de descanso, área silenciosa e poltronas acústicas viram Silencioso.
  - Horário divergente: vale o da operadora da sala (1e AMAE: 24h, o aeroporto informa 05:00–22:00; 1k BRT: 07:00–22:00, o DragonPass informa 06:00).
- `CURRENT_LOUNGE_SEED_VERSION` 14 → 15. Total de salas 264 → 275.
- Testes: as 11 salas presentes com programas e comodidades válidos, IDs antigos todos mantidos, sincronização preservando favorita.
- **O que não muda:** as 264 salas atuais, telas, filtros, backup e salas criadas pelo usuário. Os casos que a própria planilha deixou de fora também ficam de fora: a segunda W Premium de Fortaleza (falta identificar qual é a sala atual), a mudança da Urban de GRU T2 para o T3, a Emerald de SDU e a antiga BRB de GYN. Preço avulso, permanência, crianças, contato e fontes não têm campo no app.

**Decisão do usuário (28/12/2026):** aprovado. As 5 salas de área pública (1a–1e) ficam como **Nacional**, com "– Área pública" (ou "– Área externa", em FEN) no terminal. A Emerald de IGU (1j) **entra**, como na planilha. Regras para dados incertos aceitas sem objeção.

### 2. Botão "Reportar erro" na sala VIP

**Pedido:** "Dentro de uma sala vip, um botão de reportar erro, onde ao clicar, abre para enviar por email, para o endereço tripcontrol@dantweet.com.br com o assunto o nome e id a sala. O botao ficar no lado superior direito do lado do botao editar."

**Funcionamento atual:** no detalhe da sala (`ui/screens/lounge_detail/LoungeDetailScreen.kt`, `DetailTopBar`), a barra de cima tem, da esquerda para a direita: voltar, espaço, selo do aeroporto (IATA), Editar (lápis), Excluir (lixeira, só em sala criada pelo usuário) e Favorita. O app não tem hoje nenhum envio de e-mail.

**Proposta:**
- Botão novo, redondo e com borda, igual ao Editar (40 dp, ícone de bandeira `Icons.Rounded.Flag`, cor `onSurfaceVariant`), **logo à esquerda do Editar**. Ordem: IATA · Reportar erro · Editar · (Excluir) · Favorita.
- Ao tocar, abre o aplicativo de e-mail (`Intent.ACTION_SENDTO` com `mailto:`) já preenchido:
  - Para: `tripcontrol@dantweet.com.br`
  - Assunto: `Erro na sala: <nome da sala> [<id>]`, sempre em português, para facilitar a busca na caixa de entrada (ex.: `Erro na sala: Break Travel Lounge [seed_cwb_break_travel_lounge]`).
  - Corpo: vazio; o usuário escreve o erro.
- Nada é enviado sozinho: o usuário revisa e envia pelo próprio aplicativo de e-mail. Sem app de e-mail no aparelho, aparece o aviso "Nenhum aplicativo de e-mail encontrado." (PT/EN/ES), sem fechar o app.
- Leitor de tela: "Reportar erro na sala" / "Report an error in this lounge" / "Reportar un error en la sala".
- Aparece **só nas salas padrão** (do catálogo do app). Em sala criada pelo usuário (`isCustom`), a barra fica como hoje.
- Teste: o intent montado tem `mailto:`, o destinatário e o assunto com nome e id.
- **O que não muda:** Editar, Excluir, Favorita, o resto da tela e os dados da sala. Nenhuma permissão nova.

**Decisão do usuário (28/12/2026):** aprovado, com o botão só nas salas padrão.

## Rodada 12 (implementada na 4.0.5; base: 4.0.4)

### 1. Lista de pessoas: número de ativas no título da seção

**Pedido:** "Na lista de pessoas, mostra o número de inativas mas não mostra o número de ativas."

**Funcionamento atual:** em Configurações → Pessoas (`ui/screens/people/PeopleScreen.kt`), a seção de cima tem o título "Ativas", sem número (`people_section_active`). Ela lista primeiro o dono do app ("Você", `state.owner`) e depois as pessoas ativas (`state.active`). A seção de baixo, recolhível, mostra "Inativas (3)" (`people_section_inactive`, com `state.inactive.size`) e só aparece quando há alguma inativa.

**Proposta:**
- Título da seção de cima com o número, no mesmo formato da de baixo:
  - PT "Ativas (%1$d)";
  - EN "Active (%1$d)";
  - ES "Activas (%1$d)".
- O número conta todas as pessoas que aparecem na seção, incluindo "Você".
- Sem nenhuma pessoa além de "Você", mostra "Ativas (1)".
- O número muda na hora ao inativar, reativar, adicionar ou excluir uma pessoa, porque vem da mesma lista da tela.

**O que não muda:** a seção "Inativas (n)", a ordem das pessoas, as ações de cada linha e o botão "Adicionar pessoa", que não entra na contagem.

**Decisão do usuário:** aprovado. O "Você" entra na contagem: o número é igual ao de linhas da seção.

### Itens 2 a 41 — achados da auditoria técnica de 28/12/2026

**Pedido:** o usuário enviou o código da 4.0.4 para uma auditoria externa (`temp/RELATORIO_AUDITORIA.md`, 40 achados: 11 altos, 22 médios, 6 baixos, 1 informativo). Ele pediu que todos os grupos entrem nesta rodada, como itens para aprovar. Os IDs entre colchetes são os do relatório. O relatório traz, para cada achado, os arquivos, as linhas e o teste de aceite.

**Conferência no código (antes de anotar):**
- Confirmados lendo o código: B01 (`listed()` trata `includedSections` vazio como "tudo"), B02 (`filter` descarta visitas com benefício ausente), B08 (4 formulários preenchem o campo editável com `MoneyFormatter.formatAmount`, que põe ponto de milhar; `MoneyInput.parseToMinor` devolve null), B09 (`sanitize` descarta o ponto, "12.34" vira 1234; `whole * 100` sem checagem de estouro), B10 (`parsedCustomAmounts` usa `mapNotNull` e a validação só olha quem tem valor), B11 (`flightsExpensePrefill` soma todos os trechos e usa a moeda do primeiro), B20 (`hasUnsavedChanges` na criação ignora assento, dinheiro e milhas), S01 (`app.use(express.json())` em API só de GET), S08 (READ/WRITE_EXTERNAL_STORAGE, os dois alarmes exatos e o pedido de exceção de bateria no manifesto), Q04 (wrapper sem `distributionSha256Sum`), Q08 (`windowLayoutInDisplayCutoutMode` em `values/themes.xml`, sem `values-v28`).
- Os demais: anotados conforme o relatório e conferidos durante a implementação. Se algum não se confirmar no código, fica registrado como "não procede", sem mudança.
- Diferença com a nossa suíte: a auditoria viu 2 falhas intermitentes em `FlightSaveFlowRobolectricTest` (Q06). Aqui a suíte completa passa (472 testes, 0 falhas) no Windows.

#### Bloco A — Valores e rateio

**2. [B08] Valor de 1.000 ou mais apagado ao editar voo, hospedagem, locação ou transporte (alto).**
- Hoje: ao abrir um item com valor ≥ 1.000, o campo mostra "1.000,00". Ao salvar sem mexer, o valor e a moeda viram vazio.
- Proposta: preencher o campo com `MoneyInput.fromMinor` (sem ponto de milhar) nos 4 formulários. A conversão só acontece ao salvar. Item que não teve o valor editado mantém o valor gravado. Valores já perdidos não são reconstruídos.

**3. [B09] Ponto decimal multiplica o valor por 100 e número gigante vira valor pequeno (alto).**
- Hoje: colar "12.34" grava 1.234,00. Um número de 18 dígitos estoura e vira poucos centavos.
- Proposta: no campo de valor, um único ponto seguido de 1 ou 2 dígitos no fim (ex.: "12.34") é aceito como decimal e convertido para "12,34". Qualquer outro uso do ponto é descartado como hoje. Limite de 12 dígitos inteiros (até 999.999.999.999,99) e conta com `Math.multiplyExact`/`addExact`. Estouro vira campo inválido, sem gravar.

**4. [B10] Rateio personalizado aceita pessoa selecionada sem valor (alto).**
- Hoje: A e B selecionados, A com 100,00 e B em branco, total 100,00: o app deixa salvar e grava só A.
- Proposta: o rateio só é válido quando todas as pessoas selecionadas têm valor positivo e a soma bate com o total. O campo vazio fica marcado. Mesma verificação repetida ao gravar.

**5. [B11] Voos em moedas diferentes viram uma só despesa com a soma errada (alto).**
- Hoje: ida USD 100 e volta BRL 500 geram a sugestão "USD 600".
- Proposta: ver decisão (uma despesa por moeda ou bloquear a sugestão).

**6. [B12] Consumo de benefício maior que o saldo (médio).**
- Hoje: voltar da escolha de acompanhantes, trocar o benefício e confirmar permite consumir 3 com saldo 1. Toque duplo pode gravar duas vezes.
- Proposta: ao trocar o benefício, os acompanhantes são limitados ao novo saldo. A confirmação só é liberada com consumo ≤ saldo, e benefício ilimitado continua sem limite. O botão fica bloqueado depois do primeiro toque. Na edição pelo histórico, o limite desconta o próprio registro.

#### Bloco B — Backup e restauração

**7. [B01] Arquivo JSON vazio aceito como backup de 8 categorias (alto).**
- Proposta: a leitura do backup rejeita arquivo sem `version` ou sem nenhuma seção presente, e também versão maior que a do app ("backup de versão mais nova"). Uma seção ausente no arquivo não é tratada como "seção vazia para substituir". Backups antigos válidos continuam abrindo, com testes usando arquivos das versões anteriores.

**8. [B02] Restaurar cartões apaga visitas de benefício que não voltam (alto).**
- Proposta: a visita cujo benefício não existe mais é mantida com o benefício vazio e o nome guardado no histórico, como já acontece com sala VIP.

**9. [B03] Restaurar viagens apaga despesas de viagens que não estão no arquivo (alto).**
- Proposta: ver decisão.

**10. [B04] Limpeza do Drive pode apagar cópia recente ou protegida (alto).**
- Proposta:
  - Listar todas as páginas do Drive.
  - Ordenar pela data de criação do servidor.
  - Escolher as cópias para apagar na mesma listagem: só as desbloqueadas além das 10 mais novas.
  - Se a listagem vier incompleta ou com erro, não apagar nada.

**11. [B05] Edição feita durante o envio fica sem backup pendente (alto).**
- Proposta: um contador de revisão é incrementado a cada alteração. O envio guarda a revisão que mandou e só limpa a pendência se nada mudou depois. A cópia é lida numa única transação.

**12. [B06] Importação avisa falha depois de já ter trocado o banco (médio).**
- Proposta: validar as preferências antes de mexer no banco. Depois da troca do banco, preferências e alarmes são finalizados mesmo se uma etapa falhar. A mensagem diferencia "nada foi alterado" de "dados restaurados, mas X falhou".

**13. [B07] Exportação local pode dizer "sucesso" sem gravar, e trava a tela (médio).**
- Proposta: leitura e escrita do arquivo fora da thread principal. Arquivo que não abre é tratado como erro. Leitura de backup limitada a 50 MB.

**14. [B16] Restaurar não cancela os alarmes de voos que saíram (médio).**
- Proposta: antes de restaurar, anotar os voos que existem. Depois da troca, cancelar os alarmes dos que sumiram. O alarme, ao disparar, confere se o voo ainda existe e, se não existir, não mostra nada.

**15. [B19] Backup diz "feito" sem enviar quando só há dados de pessoas ou do guia (médio).**
- Proposta: a verificação de "tem dados" passa a considerar todas as seções exportáveis. Falha ao listar o Drive vira erro, não "nada a enviar".

**16. [S05] Backup legível com dados pessoais (médio).**
- Proposta: ver decisão.

**17. [S06] Backup do modo viagem roda mesmo depois de desligar a opção (médio).**
- Proposta: desligar a opção, ou sair da conta, cancela o envio pendente. O trabalho relê a opção antes de enviar. Offline ou erro passam a contar como "tentar de novo", e não como sucesso.

#### Bloco C — Servidor (backend/flight-api, exige novo deploy no Cloud Run)

**18. [S01] Parser de JSON vulnerável ativo em uma API só de GET (alto).**
- Proposta: remover `app.use(express.json())` e atualizar o Express, para que `body-parser` fique na 2.4.0 ou mais nova.

**19. [S02] Cinco pacotes com avisos de segurança (médio).**
- Proposta: atualizar axios (≥ 1.22.0), follow-redirects (≥ 1.16.2), proxy-addr (≥ 2.0.8), ip-address (≥ 10.7.4) e qs (≥ 6.16.1) pelos pacotes-pai, sem `--force`. Desligar redirecionamentos nas chamadas aos dois provedores, que respondem direto. Rodar `npm audit` sem avisos e os testes do backend.

**20. [S03] Limite de uso só vale dentro de uma instância (alto).**
- Proposta: ver decisão.

**21. [S04] Parâmetros chegam ao provedor sem validação (médio).**
- Proposta: `airlineCode` com 2 ou 3 letras ou números; `flightNumber` com 1 a 5 dígitos e letra final opcional; `date` com data real no formato AAAA-MM-DD; `withGate` aceito só como `1`. Fora disso, o servidor responde 400 sem chamar o provedor. Cada parte da URL é codificada.

**22. [B14] Voo com vários trechos: a API pega o primeiro da lista, e resposta incompleta vira sucesso (médio).**
- Proposta: a API ignora registros sem origem, destino e horário. Sem nenhum registro válido, responde 404. Com vários trechos, escolhe o que sai na data pedida e, quando o app manda a origem (`origin=` opcional, usado na consulta do portão), o que sai dessa origem. No app, um resultado com origem, destino ou horário vazio é tratado como "não encontrado".

**23. [B15] Horário em UTC ("Z") perde o fuso, e o formulário aceita "25:90" (médio).**
- Proposta: o servidor reconhece "Z" como deslocamento 0. O app valida o horário com `LocalTime.parse` e o deslocamento entre −12 h e +14 h antes de gravar.

**24. [S09] Mensagens de erro completas no log (baixo).**
- Proposta: o servidor registra só o tipo do erro e o status. O app grava no log e na última mensagem de erro do backup apenas uma categoria fechada ("sem rede", "sem permissão", "arquivo inválido"…), sem o texto da exceção.

#### Bloco D — Demais achados

**25. [B13] Resposta atrasada de uma busca preenche outro voo (médio).**
- Proposta: cada busca recebe um número. Uma nova busca, ou a troca de companhia, número ou data, cancela a anterior. A resposta só é aplicada se o número ainda for o atual.

**26. [B17] Prazos da consulta do portão maiores que o tempo do alarme (médio).**
- Proposta:
  - A consulta inteira, incluindo a nova tentativa após 429, tem um limite de 8 s dentro do receptor e é cancelada ao estourar.
  - A conexão usa timeout de 4 s e a leitura, de 6 s.
  - Antes de gravar, o voo é relido pelo id.
  - A notificação já agendada continua valendo como reserva.

**27. [B18] A despesa sugerida já vincula os voos antes de ser salva (médio).**
- Proposta: o vínculo com os voos só é gravado quando a despesa é salva, na mesma transação, atualizando só a coluna `linkedExpenseId`. Desistir do formulário não deixa vínculo.

**28. [B20] Sair do cadastro de voo sem aviso depois de preencher assento, valor ou milhas (baixo).**
- Proposta: o aviso de alterações compara todos os campos gravados com o estado inicial do formulário, incluindo volta e conexão pré-preenchidas.

**29. [S07] O link de check-in pode vir de um backup (médio).**
- Proposta: o app só abre link `https://`. Para companhias do catálogo do app, usa sempre o link do catálogo. Sem navegador disponível, mostra uma mensagem em vez de falhar.

**30. [S08] Permissões a revisar (médio).**
- Proposta: ver decisão.

**31. [Q01] Salvar viagem e cartão em várias gravações separadas (médio).**
- Proposta: cada salvamento (viagem com destinos e participantes; cartão com benefícios) numa única transação `withTransaction`. O botão fica bloqueado durante o salvamento. Alarmes são reagendados depois da gravação.

**32. [Q02] Exportação Split2U faz uma consulta por despesa (baixo).**
- Proposta: uma consulta por viagem (`getByTripList`) agrupada por despesa.

**33. [Q03] Botões de "+" e "−" sem nome para leitor de tela (médio).**
- Proposta: o componente `Stepper` ganha papel de botão e rótulos localizados (PT/EN/ES): "Aumentar"/"Diminuir" com o nome do campo e o valor atual. O estado desabilitado é anunciado.

**34. [Q04] Gradle Wrapper sem verificação de integridade (baixo).**
- Proposta: regerar o wrapper da 8.11.1 a partir da distribuição oficial e fixar `distributionSha256Sum`, conferido no site oficial do Gradle.

**35. [Q05] Esquema da versão 22 do banco ausente (informativo).**
- Proposta: recuperar o JSON do esquema 22 do histórico do Git, se existir. Se não existir, registrar a lacuna em KNOWN_ISSUES. Nenhuma migração muda.

**36. [Q06] Teste de voos instável na troca do dispatcher (médio).**
- Proposta: o `FlightSaveFlowRobolectricTest` passa a usar uma regra de dispatcher com `resetMain` no `finally`, aguardar os trabalhos pendentes e fechar o banco só se ele foi aberto.

**37. [Q07] Navegação busca a tela pai a cada recomposição (médio, erro do Lint).**
- Proposta: `remember(backStackEntry) { navController.getBackStackEntry(rotaPai) }` nas duas telas apontadas. Sem a tela pai na pilha, a tela volta.

**38. [Q08] Atributo de recorte de tela em API sem suporte (médio, erro do Lint).**
- Proposta: tirar o atributo de `values/themes.xml` e criar `values-v28/themes.xml` herdando o tema com o atributo.

**39. [Q09] Troca de idioma pode faltar textos no AAB da loja (médio).**
- Proposta: incluir os 3 idiomas no módulo base do AAB (`bundle { language { enableSplit = false } }`). O tamanho cresce pouco, porque só há 3 arquivos de textos.

**40. [Q10] Leitura do idioma bloqueia a abertura do app (baixo).**
- Proposta: manter a leitura síncrona, que é necessária antes de montar a tela, mas com cópia em cache em SharedPreferences: leitura instantânea, com o DataStore como fonte. Falha de leitura usa o idioma do aparelho em vez de fechar o app.

**41. [Q11] "Sem conta Google no aparelho" aparece como erro genérico (baixo).**
- Proposta: tratar `NoCredentialException` à parte, com a mensagem "Nenhuma conta Google neste aparelho" (PT/EN/ES) e a opção de continuar sem login. Cancelamento pelo usuário não mostra erro.

**O que não muda em toda a rodada:** regras de produto, telas e textos fora dos itens acima, formato do backup (os arquivos antigos continuam abrindo) e o limite de 10 consultas por minuto do servidor, salvo a decisão do item 20.

**Decisão do usuário:** aprovados todos os grupos (A, B, C e D), com as propostas acima. Escolhas:
- **Item 5 [B11]:** uma despesa por moeda. Com USD 100 na ida e BRL 500 na volta, o app sugere "USD 100" e depois "BRL 500", cada uma vinculada só aos trechos daquela moeda.
- **Item 9 [B03]:** avisar e pedir confirmação. Antes de restaurar Viagens, o app lista as viagens do celular que não estão no arquivo e quantas despesas cada uma tem, e só segue se o usuário confirmar. Sem confirmação, nada é alterado.
- **Item 16 [S05]:** aviso ao exportar. O formato não muda. Ao exportar o arquivo local, o app mostra que ele contém viagens, pessoas, localizadores, valores e o final dos cartões, e recomenda guardá-lo em local seguro (PT/EN/ES).
- **Item 20 [S03]:** Cloud Run com no máximo 1 instância (`--max-instances=1`), para o limite de 10 por minuto valer para todos; `trust proxy` configurado para o balanceador do Google; alerta de orçamento no projeto. O deploy e as mudanças no Google Cloud só serão feitos com nova confirmação no momento.
- **Item 30 [S08]:** remover `READ_EXTERNAL_STORAGE` e `WRITE_EXTERNAL_STORAGE` depois de confirmar que nenhum código usa. Os dois alarmes exatos e o pedido de exceção de bateria ficam como estão.

**Implementação (4.0.5, 28/12/2026):** itens 1 a 41 implementados, com estas observações:
- Item 20 [S03]: `trust proxy` no código. Com confirmação do usuário (28/12/2026), servidor publicado (revisão `00015-2m7`, itens 18 a 24) com no máximo 1 instância, e criado o orçamento "Trip Control - limite mensal" de R$ 10/mês (avisos em 50%, 90% e 100%).
- Item 34 [Q04]: o `gradle-wrapper.jar` do projeto não era o oficial da 8.11.1 (SHA-256 diferente). O wrapper foi regenerado; JAR e `distributionSha256Sum` conferidos com gradle.org/release-checksums.
- Item 35 [Q05]: o schema 22 nunca entrou no Git e não pôde ser recuperado. Ficou registrado em KNOWN_ISSUES (ISSUE-014).
- Item 23 [B15]: além da resposta da API, o formulário de voo passou a recusar horário impossível ("25:90") na partida e na chegada.
- Testes: 487, 0 falhas. Backend: 15/15, `npm audit` 0.

## Rodada 11 (implementada na 4.0.4; base: 4.0.3)

### 1. Verso do card do voo: chegada e fim da viagem do lado direito

**Pedido:** "Colocar o horário de chegada do lado esquerdo com o ícone de pouso do voo. Isso já existia antes. Pôr a data de fim da viagem no lado direito também." (print do verso: "19:40 → 21:20" e "27/12/2026 → 29/12/2026" numa linha só, cada uma com um ícone.)

**Funcionamento atual (4.0.3, Rodada 10):** a linha 3 mostra 🛫 "19:40 → 21:20" (com " +1" quando chega no dia seguinte) e a linha 4 mostra 📅 "27/12/2026 → 29/12/2026", sem viagem a data do voo. Até a 4.0.2 a linha 3 era dividida: 🛫 partida à esquerda e 🛬 chegada à direita (`Arrangement.SpaceBetween`), igual à linha do assento e do portão.

**Proposta:**
- Linha 3: 🛫 "19:40" à esquerda e 🛬 "21:20" à direita, ícone de pouso (`AppIcons.FlightLand`), como era até a 4.0.2. Chegada no dia seguinte: "06:40 +1" do lado direito. Sem horário de chegada: o lado direito fica vazio.
- Linha 4: 📅 "27/12/2026" (início) à esquerda e a data de fim da viagem à direita, sem a seta. Sem viagem: só a data do voo à esquerda, direita vazia.
- Mesmo padrão da linha assento/portão; a altura do card não muda.

**O que não muda:** linhas 1, 2 e 5, cores, tamanhos, divisores e a regra do "+1".

**Decisão do usuário:** aprovado. Chegada à direita, como até a 4.0.2. A data de fim leva o mesmo ícone de calendário (📅 27/12/2026 à esquerda, 📅 29/12/2026 à direita).

### 2. Portão não veio no cadastro do LA3335 (perto da partida) nem nas notificações

**Pedido:** "Adicionei um voo faltando menos de 1h que o portão já tá disponível e não adicionou o portão, mesmo o portão já existindo. O LA3335 de hoje. Também nas notificações não puxou o número do portão."

**Funcionamento atual / diagnóstico (log do Cloud Run, 27/12/2026, horários de Brasília):**
- O servidor responde hoje para LA3335 (VIX → GRU, 19:40): `originGate "8"` com `withGate=1`; sem `withGate` o portão vem vazio (a AeroDataBox não tem).
- 16:33 — busca do cadastro (3h07 antes da partida, fora da janela de 3 h): só a busca normal, sem portão, como previsto.
- 16:39 — consulta automática de "Hora de ir para o aeroporto": resposta 200. O log não guarda o corpo, então não dá para saber se a FlightAware já tinha o portão nesse horário.
- 18:49 — consulta automática de "Embarque aberto": resposta 200.
- 18:55, 18:57, 18:59 e 19:00 — buscas do cadastro (menos de 1 h antes): a busca normal responde 200 e a consulta do portão, feita menos de 1 s depois, responde **429** em todas as vezes. Repeti agora as duas chamadas seguidas e o 429 se repete: o corpo é `{"error":"External API error","status":429}`, isto é, a AeroDataBox (via RapidAPI) recusa a segunda chamada no mesmo segundo. O limite do nosso servidor (10 por minuto) não foi atingido.
- Causa no cadastro: a Rodada 10 faz duas chamadas seguidas (busca normal + busca com portão), e a segunda sempre esbarra no limite por segundo da AeroDataBox. O app trata o 429 como "sem portão", então o campo fica vazio sem erro.

**Proposta:**
- Em "Buscar voo" o horário do voo só é conhecido depois da busca normal. Por isso a ordem continua a mesma: primeiro a busca normal; se o voo cair na janela (menos de 3 h no nacional, 4 h no internacional, e ainda não decolou), o app **espera 1,5 s** e faz a consulta com portão. Assim ela não cai no mesmo segundo da primeira.
- Enquanto isso, o botão continua em "buscando". A espera só acontece dentro da janela; fora dela a busca fica igual à de hoje.
- Se a chamada com portão falhar por 429, tentar mais uma vez depois de 1,5 s, tanto no cadastro quanto nas consultas automáticas das notificações. Se falhar de novo, o portão fica vazio, como hoje.
- Notificações: as duas consultas automáticas de hoje responderam 200, sem 429. O que dá para afirmar: às 16:39 a FlightAware pode ainda não ter publicado o portão, então "Hora de ir para o aeroporto" saiu sem ele, como previsto. O card mostra "Portão 8", que só pode ter vindo da consulta das 18:49, então "Embarque aberto" deveria ter saído com o portão. Falta confirmar qual notificação chegou sem ele.

**O que não muda:** horários das notificações e das consultas, textos, servidor, limite de 10 por minuto e campo de portão somente leitura.

**Resposta do usuário sobre as notificações:** "Nenhum trouxe o portão. Mesmo eu adicionando o voo faltando 20 min pro embarque."

**Leitura do código para essa resposta:**
- Cada "Adicionar voo" cria um voo novo (id novo), com alarmes próprios. Adicionado às 18:55, o voo já tinha passado das consultas de 16:39 e 18:49, então só "Embarque encerrando" (19:10) foi agendado. Essa notificação usa o portão salvo, que estava vazio por causa do 429. Por isso saiu sem portão. Com a correção, o portão passa a vir no cadastro e essa notificação sai com ele.
- O voo cadastrado às 16:33 teve as duas consultas automáticas respondidas (16:39 e 18:49), e o "Portão 8" do card só pode ter vindo delas. O código de agendamento e regravação está correto e coberto por testes (`GateRefreshRobolectricTest`). O motivo exato de "Embarque aberto" (18:50) ter saído sem portão não se confirma sem o celular conectado, porque o app de release não registra essas consultas e o servidor não guarda o corpo da resposta. Fica para conferir no próximo voo, no aparelho.

**Decisão do usuário:** aprovado. Depois da busca normal, esperar 1,5 s antes da consulta do portão (só dentro da janela) e repetir uma vez depois de 1,5 s em caso de 429, no cadastro e nas consultas automáticas das notificações.

## Rodada 10 (implementada na 4.0.3; base: 4.0.2)

### 1. Verso do card do voo mais útil

**Pedido (sugestões aceitas pelo usuário):**
1. Tirar a partida repetida: a linha vira "06:05 → 08:40", com "+1" quando o voo chega no dia seguinte.
2. Mostrar os nomes das cidades: "Brasília → Porto Alegre".
3. Juntar viagem e local numa linha só: "Férias · São Paulo, SP, Brasil".
4. Voo sem viagem: "Sem viagem vinculada" em cinza claro, em vez de linhas em branco.

**Funcionamento atual (`ui/components/FlightCards.kt`, `FlightCardBack`):**
- Linhas fixas: viagem (nome ou cidade) | local (cidade, estado, país) | divisória | partida e chegada lado a lado | divisória | período da viagem | assento e portão.
- A partida já aparece na frente dos dois cards. Sem viagem vinculada, viagem, local e período ficam em branco.
- A frente do "Próximo Voo" já mostra as cidades abaixo das siglas, pela tabela `IATA_CITY_MAP` (44 aeroportos, com acentos). A frente de "Voos Ativos" só mostra as siglas.
- O verso tem a mesma altura em todo voo, e isso precisa continuar.

**Proposta (o verso continua com 5 linhas e 2 divisórias, mesma altura de hoje):**

| Linha | Hoje | Proposta |
|---|---|---|
| 1 | ✈ Férias | ✈ Férias · São Paulo, SP, Brasil |
| 2 | 📍 São Paulo, SP, Brasil | 📍 Brasília → Porto Alegre |
| 3 | 🛫 06:05 · 🛬 08:40 | 🛫 06:05 → 08:40 (ou "23:10 → 06:40 +1") |
| 4 | 📅 27/12/2026 → 03/01/2027 | igual |
| 5 | 💺 12A · 🚪 Portão 5 | igual |

- **Linha 1:** nome da viagem e local separados por " · ". Sem nome, só o local; sem local, só o nome. Sem viagem: "Sem viagem vinculada" (EN "No linked trip", ES "Sin viaje vinculado") em cinza claro. Texto em uma linha só, com reticências se não couber, para não mudar a altura.
- **Linha 2:** cidade de origem → cidade de destino. Nome vem da mesma tabela da frente do "Próximo Voo" (com acentos); se o aeroporto não estiver nela, da base de aeroportos do app; se também não, a sigla. Uma linha, com reticências.
- **Linha 3:** partida → chegada, no formato de hora escolhido nas Configurações (24 h ou 12 h). "+1" quando a hora de chegada é menor que a de partida (o voo só tem a data de partida). Limite: em voo para o oeste que chega "antes" no horário local no mesmo dia, ou com mais de 24 h, o "+1" pode não refletir a realidade; é raro.
- **Linha 4 sem viagem:** mostra a data do próprio voo (ex.: "📅 27/12/2026"), no formato de data das Configurações.
- **O que não muda:** frente dos cards, linha do assento e portão, animação de virar, Detalhes do Voo.
- **Testes:** teste de tela do verso (com viagem, sem viagem, "+1", cidade fora da tabela, sem chegada) e mesma altura em todos os casos.

**Decisão do usuário (27/12/2026):** aprovado. Sem viagem, a linha 4 mostra a data do voo; sem hora de chegada, a linha 3 mostra só a partida ("06:05").

### 2. Busca de salas sem depender de acento

**Pedido:** "Melhorar a indexação. Quando estou na tela de salas, se eu digito: belem, nao traz as salas de belém, por conta do acento."

**Funcionamento atual (`ui/screens/lounges/LoungesViewModel`):**
- A busca compara o texto digitado com nome da sala, código IATA e cidade usando `contains(query, ignoreCase = true)`: ignora maiúsculas, mas não acentos. "belem" não acha "Belém"; "sao paulo" não acha "São Paulo".
- O app já tem `String.normalizeForSearch()` (minúsculas, sem acentos e sem espaços nas pontas), usado na busca de cidades, companhias e autocompletar. Só a tela de salas ficou de fora; as outras buscas do app já ignoram acento.

**Proposta:**
- Normalizar o texto digitado e os campos da sala com `normalizeForSearch()` antes de comparar. Vale nos dois sentidos: "belem" e "belém" acham "Belém"; "BELEM" também.
- Espaços sobrando no começo e no fim do que foi digitado deixam de atrapalhar.
- A comparação é feita em memória, sobre a lista que já está carregada; não muda o banco nem precisa de migração.
- **Campos pesquisados:** nome da sala, código IATA, cidade, estado e país (os dois últimos são novos), todos sem acento. Ex.: "portugal" acha as salas de Lisboa e do Porto; "para" acha as de Belém (PA). País vem em português, como no catálogo ("Estados Unidos", "Índia").
- **O que não muda:** filtros (programas, classificação, próxima viagem, minhas salas), ordem da lista e as demais buscas do app.
- **Testes:** "belem", "BELÉM", "sao paulo", "  gru  " e nome de sala com acento.

**Decisão do usuário (27/12/2026):** aprovado, incluindo estado e país.

### 3. Portão já no cadastro quando o voo está perto da partida

**Pedido:** "Quando eu for adicionar um novo voo, se o horário dele for menos de 3h, ele tb puxar o portao e ja preencher. O resto segue o fluxo de quando o portão é preenchido na notificação de ir pro aeroporto."

**Funcionamento atual:**
- "Buscar voo" (`FlightsViewModel.performLookup`) chama o servidor sem pedir portão; o campo Portão começa vazio (decisão da Rodada 07).
- O portão é consultado 1 min antes de "Hora de ir para o aeroporto" (3 h antes no nacional, 4 h no internacional) e 1 min antes de "Embarque aberto". Alertas cujo horário já passou não são marcados.
- Por isso, um voo cadastrado a menos de 3 h da partida perde a consulta de "ir para o aeroporto" e só ganha portão 1 min antes de "Embarque aberto".

**Proposta:**
- Em "Buscar voo", depois que os dados do voo chegam (origem, destino, horário e fuso), o app calcula quanto falta para a partida.
- Se o momento de "Hora de ir para o aeroporto" já passou e o voo ainda não decolou, o app faz **uma segunda consulta, com portão** (`withGate=1`), e preenche o campo Portão (continua só leitura). Se a FlightAware não tiver o portão ainda, o campo fica vazio, sem erro.
- Ao salvar, esse portão é gravado no voo e segue o mesmo fluxo de quando a notificação de "ir para o aeroporto" grava o portão:
  - "Embarque aberto" e "Embarque encerrando" já saem com o portão no texto;
  - 1 min antes de "Embarque aberto" o portão é consultado de novo e, se mudou, é trocado;
  - "Embarque encerrando" usa o portão gravado, sem consultar.
- **Custo:** a segunda consulta acontece só nesse caso (voo próximo da partida). Ela também passa pela AeroDataBox de novo, porque o servidor responde dados e portão na mesma rota.
- **O que não muda:** voos com mais tempo até a partida (busca sem portão, como hoje), voos já decolados (sem portão), horários das notificações, textos e edição manual dos demais campos.
- **Testes:** voo a 2 h (nacional) traz e grava o portão; voo a 5 h não pede portão; sem portão na resposta fica vazio; voo já decolado não pede; alertas de embarque saem com o portão.

**Decisão do usuário (27/12/2026):** aprovado. Limite igual ao da notificação: menos de 3 h no nacional e menos de 4 h no internacional. Só em "Buscar voo"; voo digitado à mão segue como hoje (portão na consulta de 1 min antes de "Embarque aberto").

### 4. Novos textos das 3 notificações de embarque

**Pedido (exemplo: GOL 1405, BSB→CGH, 09:00, portão 5), com as sugestões aceitas aplicadas:**

| Notificação | Título | Com portão | Sem portão |
|---|---|---|---|
| Hora de ir para o aeroporto | Hora de ir para o aeroporto • 1405 | Seu voo para São Paulo (CGH) sai do Portão 5 às 09h. | Seu voo para São Paulo (CGH) sai às 09h. |
| Embarque aberto | Embarque aberto • 1405 | Seu voo para São Paulo (CGH) sai do Portão 5 às 09h. | Seu voo para São Paulo (CGH) sai às 09h. |
| Embarque encerrando | Embarque encerrando • 1405 | Seu voo para São Paulo (CGH) sai do Portão 5 às 09h. Corra! | Seu voo para São Paulo (CGH) sai às 09h. Corra! |

Sugestões feitas: "portão" minúsculo (recusada, fica "Portão 5"), número do voo no título de "Hora de ir para o aeroporto" (aceita), nome da cidade junto da sigla (aceita).

**Funcionamento atual (v4.0.2):** "Portão 5 · Seu voo GOL 1405 para CGH decola às 09h." / "Portão 5 · Embarque aberto para o voo GOL 1405 (BSB → CGH). Dirija-se ao portão." / "Portão 5 · Última chamada para o voo GOL 1405 (CGH)! Embarque encerrando. Corra!", e as versões sem portão (com "09:00" no aviso do aeroporto). Título do aviso do aeroporto sem número do voo.

**Proposta:**
- Corpo sem companhia, número e origem; o número do voo fica no título das 3 notificações.
- **Horário:** "09h" / "09h35" nos 6 textos, com e sem portão (PT e ES); em inglês "9:00" / "9:35".
- **Destino:** "Cidade (SIGLA)". A cidade vem da tabela de cidades do card do "Próximo Voo", sem o complemento entre parênteses (CGH = "São Paulo (Congonhas)" vira "São Paulo (CGH)"). Fora da tabela, a cidade da base de aeroportos do app (em inglês, sem acento, ex.: "Sao Paulo"); sem nenhuma, só a sigla ("Seu voo para XYZ sai às 09h.").
- "Embarque aberto" e "Hora de ir para o aeroporto" ficam com o mesmo corpo; o título diferencia.
- Substitui os textos da Rodada 08 (portão no início com " · ").
- **Inglês:** título "Time to head to the airport • 1405"; "Your flight to São Paulo (CGH) departs from Gate 5 at 9:00." / "Your flight to São Paulo (CGH) departs at 9:00." (+ " Hurry!" no encerrando).
- **Espanhol:** título "Hora de ir al aeropuerto • 1405"; "Su vuelo a São Paulo (CGH) sale de la Puerta 5 a las 09h." / "Su vuelo a São Paulo (CGH) sale a las 09h." (+ " ¡Apúrese!" no encerrando).
- **O que não muda:** horários dos alertas, consulta e gravação do portão, som e vibração, notificação de check-in.
- **Testes:** os 6 textos em PT/EN/ES, cidade fora da tabela, horário com minutos.

**Decisão do usuário (27/12/2026):** aprovado com as sugestões "número no título 1" e "cidade + sigla"; "Portão" com maiúscula.

## Rodada 09 (implementada na 4.0.2; base: 4.0.1)

### 1. Texto mais curto em "Hora de ir para o aeroporto"

**Pedido (exemplo do usuário: GOL 1405, BSB→CGH, 09:00, portão 5):**
- Com portão: "Portão 5 · Seu voo GOL 1405 para CGH decola às 09h."
- Sem portão: "Seu voo GOL 1405 para CGH decola às 09:00."
- Título "Hora de ir para o aeroporto", "Embarque aberto • 1405" e "Embarque encerrando • 1405" e os textos de "Embarque aberto" e "Embarque encerrando" foram reenviados iguais aos atuais.

**Funcionamento atual (v4.0.1, `notif_airport_body_gate` / `notif_airport_body`):**
- Com portão: "Portão 5 · Seu voo GOL 1405 para CGH decola às 09h. Hora de ir para o aeroporto!"
- Sem portão: "Seu voo GOL 1405 para CGH decola às 09:00. Está na hora de ir pro aeroporto!"

**Proposta:**
- Tirar a frase final dos dois textos de "Hora de ir para o aeroporto"; o título já diz "Hora de ir para o aeroporto".
- Horário continua como hoje: "09h"/"09h35" com portão, "09:00" sem portão.
- Inglês: "Gate 5 · Your flight GOL 1405 to CGH departs at 9:00." / "Your flight GOL 1405 to CGH departs at 09:00."
- Espanhol: "Puerta 5 · Su vuelo GOL 1405 a CGH despega a las 09h." / "Su vuelo GOL 1405 a CGH despega a las 09:00."
- **O que não muda:** títulos, textos de "Embarque aberto" e "Embarque encerrando", horários dos alertas e consulta do portão.
- **Testes:** atualizar os que conferem esses textos (`GateRefreshRobolectricTest`).

**Decisão do usuário (27/12/2026):** aprovado como enviado.

### 2. Vibração e som de avião nas notificações de voo (canal único)

**Pedido:** "Quando acontecer essas 3 notificações, vibrar o celular, e se nao estiver no silencioso, tocar o som airplane.ogg. De acordo com as regras do android."

**Funcionamento atual:**
- Todas as notificações de voo (check-in, "Hora de ir para o aeroporto", "Embarque aberto" e "Embarque encerrando") usam um único canal, `flight_alerts` ("Alertas de Voo"), de importância alta, com o som e a vibração padrão do sistema (`FlightNotificationManager.createChannel`, `FlightAlarmReceiver`).
- O som `app/src/main/res/raw/airplane.ogg` (1,85 s) já existe no app e hoje só toca no minigame e na retrospectiva. O caminho em `app/build/intermediates/...` é a cópia gerada pelo build da mesma origem.

**Regras do Android que mandam aqui (minSdk 26):**
- Desde o Android 8, som e vibração ficam no **canal** da notificação, não em cada notificação. Depois de criado, o app não consegue mais mudar o som nem a vibração de um canal; só o usuário, nas configurações do sistema.
- Quem decide tocar ou não é o sistema, pelo modo do celular:
  - **Som normal:** toca o som e vibra.
  - **Vibrar:** só vibra.
  - **Silencioso ou Não perturbe:** o sistema segura som e vibração (o app não pode furar isso sem pedir acesso especial ao "Não perturbe").

**Proposta (revisada a pedido do usuário: "E se usassemos esse som pro checkin tb? ficando tudo um unico canal?"):**
- **Um único canal para as 4 notificações de voo** (check-in, "Hora de ir para o aeroporto", "Embarque aberto" e "Embarque encerrando"), com o som `airplane.ogg` (uso de notificação), vibração ligada e importância alta.
- Como o Android não deixa trocar o som de um canal já criado, o canal novo tem outro ID (`flight_alerts_v2`), mas o mesmo nome para o usuário: "Alertas de Voo" (EN "Flight alerts", ES "Alertas de vuelo", como hoje).
- O canal antigo `flight_alerts` é apagado ao abrir o app (`deleteNotificationChannel`), para não ficar sobrando. O Android passa a mostrar "1 categoria excluída" nas configurações de notificação do app; é o comportamento padrão do sistema.
- Ajustes que o usuário tenha feito no canal antigo pelas configurações do Android (ex.: som desligado) não passam para o novo: ele começa com o som do avião e vibração.
- Ao atualizar o app, os alarmes já marcados são refeitos (`MY_PACKAGE_REPLACED`) e as próximas notificações já saem no canal novo.
- Permissão `VIBRATE` no manifesto (permissão comum, sem pedido ao usuário), para a vibração funcionar em todos os aparelhos.
- Som e vibração seguem o modo do celular, decidido pelo sistema: normal = som + vibração; vibrar = só vibração; silencioso ou Não perturbe = nada.
- O usuário pode trocar som e vibração do canal nas configurações de notificação do Android, como em qualquer app.
- **O que não muda:** textos, horários, consulta do portão e a notificação da retrospectiva (canal próprio).
- **Testes:** canal novo criado com som e vibração; canal antigo apagado; as 4 notificações saem no canal novo.
- **Não dá para testar sem o celular:** se o som toca e se vibra em cada modo (normal, vibrar, silencioso).

**Decisão do usuário (27/12/2026):** aprovado, canal único com as 4 notificações de voo.

## Rodada 08 (implementada na 4.0.1; base: 4.0.0)

### 1. Novos textos das notificações de embarque quando há portão

**Pedido (exemplo do usuário: GOL 1405, BSB→CGH, 09:00, portão 5):**

| Notificação | Título | Com portão (novo) | Sem portão |
|---|---|---|---|
| Hora de ir para o aeroporto | Hora de ir para o aeroporto | Portão 5 · Seu voo GOL 1405 para CGH decola às 09h. Hora de ir para o aeroporto! | Seu voo GOL 1405 para CGH decola às 09:00. Está na hora de ir pro aeroporto! |
| Embarque aberto | Embarque aberto • 1405 | Portão 5 · Embarque aberto para o voo GOL 1405 (BSB → CGH). Dirija-se ao portão. | GOL 1405 (BSB→CGH) - Embarque aberto. Dirija-se ao portão. |
| Embarque encerrando | Embarque encerrando • 1405 | Portão 5 · Última chamada para o voo GOL 1405 (CGH)! Embarque encerrando. Corra! | Última chamada! Voo GOL 1405 para CGH. Embarque encerrando. Corra! |

**Funcionamento atual (`values*/strings.xml`, `FlightNotificationManager.boardingAlertBody`):**
- Com portão, o número fica no fim do texto: "… Está na hora de ir pro aeroporto! Portão 5.", "… Dirija-se ao portão 5." e "… Embarque encerrando no portão 5. Corra!".
- O horário sai como está gravado no voo (`departureTimeLocal`, "09:00").

**Proposta:**
- **Só mudam os três textos com portão** (`notif_airport_body_gate`, `notif_boarding_open_body_gate`, `notif_boarding_closing_body_gate`). O número do portão passa para o início, seguido de " · ".
- **Não mudam:** títulos, textos sem portão, horários dos alertas e quando o portão é consultado.
- **Horário no texto com portão:** hora cheia sai "09h"; com minutos sai "09h35". Em inglês fica "9:00"/"9:35".
- **Inglês e espanhol**, na mesma estrutura:
  - EN: "Gate 5 · Your flight GOL 1405 to CGH departs at 9:00. Time to head to the airport!" / "Gate 5 · Boarding open for flight GOL 1405 (BSB → CGH). Please proceed to the gate." / "Gate 5 · Last call for flight GOL 1405 (CGH)! Boarding is closing. Hurry!"
  - ES: "Puerta 5 · Su vuelo GOL 1405 a CGH despega a las 09h. ¡Hora de ir al aeropuerto!" / "Puerta 5 · Embarque abierto para el vuelo GOL 1405 (BSB → CGH). Diríjase a la puerta." / "Puerta 5 · ¡Última llamada para el vuelo GOL 1405 (CGH)! Embarque cerrando. ¡Apúrese!"
- **Testes:** atualizar os que conferem o texto com portão (`GateRefreshRobolectricTest` e afins).

**Decisão do usuário (27/12/2026):** aprovado. Horário "09h"/"09h35"; "Dirija-se ao portão." com ponto final.

### 2. Portão no verso do card do voo

**Pedido:** "Quando toca no card do voo, ele vira e mostra algumas informações, incluir no mesmo padrão o numero do portao quando houver, na mesma linha do assento, só que do lado oposto."

**Funcionamento atual (`ui/components/FlightCards.kt`, `FlightCardBack`):**
- O verso tem linhas fixas: viagem, local, partida | chegada (lado a lado), período e assento (ícone + valor).
- As linhas sempre existem, mesmo vazias, para o verso ter sempre a mesma altura.
- Vale para os dois cards: "Próximo Voo" (fundo em degradê) e "Voos Ativos".

**Proposta:**
- A linha do assento vira uma linha com dois lados, igual à de partida | chegada: assento à esquerda, portão à direita.
- Portão: ícone de porta + "Portão 5" (EN "Gate 5", ES "Puerta 5"), com a mesma cor e fonte do assento.
- Sem portão (nunca consultado, vazio ou o antigo "N/A"): o lado direito fica vazio, sem ícone. A altura do verso não muda.
- O valor vem do portão gravado no voo, o mesmo que as notificações gravam.
- **O que não muda:** demais linhas do verso, frente do card, Detalhes do Voo e cadastro.
- **Testes:** teste de interface do verso com e sem portão.

**Decisão do usuário (27/12/2026):** aprovado, com ícone + "Portão 5".

## Rodada 07 (implementada na 4.0.0; base: 3.3.85)

**Versão desta rodada (decisão do usuário, 27/12/2026):** `4.0.0` (`versionCode` 190), em vez do patch habitual.

### 1. Portão de embarque pela FlightAware AeroAPI

**Pedido:** "Eu criei uma chave secreta com outra api para buscar portão do voo. Está em projects/655957581949/secrets/flightaware_aeroapi. Como seguimos para implementar isso no aplicativo?"

**Funcionamento atual (lido no código):**
- O portão foi feito na v3.3.75 e desligado na v3.3.76 por `GateFeature.ENABLED = false` (`notifications/GateFeature.kt`), porque a AeroDataBox não informa portão de voos que saem do Brasil.
- O lado do app está pronto e só desligado:
  - coluna `flights.gate`;
  - leitura de `originGate` na resposta do servidor (`CloudRunFlightProvider`);
  - `GateRefresher`/`GateRefreshReceiver`, que consultam 1 min antes dos alertas de embarque e atualizam o texto da notificação;
  - campo Portão no cadastro e em Detalhes do Voo.
- O app só fala com o servidor `lounge-flight-control-api` (Cloud Run). O servidor consulta a AeroDataBox pela RapidAPI. O código do servidor não está neste repositório.

**Proposta:**
- **Servidor (onde a chave fica):**
  - o `lounge-flight-control-api` passa a ler o segredo `flightaware_aeroapi` do Secret Manager, montado como variável de ambiente;
  - ao montar a resposta de `/flight`, consulta a FlightAware AeroAPI (`GET /aeroapi/flights/{companhia+número}`, cabeçalho `x-apikey`), escolhe o voo da data pedida e preenche `originGate` com `gate_origin`;
  - a AeroDataBox continua como fonte de origem, destino e horários;
  - se a FlightAware falhar ou não tiver o portão, `originGate` volta vazio, como hoje. A busca do voo nunca quebra por causa do portão.
- **App:**
  - religar com `GateFeature.ENABLED = true`;
  - ajustar os testes que conferem o estado desligado.

  Nenhuma chave vai para o app, o APK ou o Git, e o formato da resposta não muda.
- **Antes de religar no app:** testar o servidor publicado com voos reais saindo do Brasil (G3, LA, AD, em GRU/BSB/CGH), perto do horário de embarque. Se a FlightAware também não trouxer portão para esses voos, o app fica desligado.
- **Custo:** a AeroAPI cobra por consulta. Cada voo gera uma consulta no cadastro e uma 1 min antes de cada alerta de embarque.
- **O que não muda:** horários dos alertas, textos, busca do voo e demais campos.

**Código do servidor (recebido em `dados/Referencias/DadosBrutos/lounge-flight-control-api-main.zip`):**
- Node 20 + Express, um único `index.js`, com `axios` e `express-rate-limit` (10 consultas/min por IP na rota `/flight`).
- A rota `/flight` chama a AeroDataBox (`RAPID_API_KEY`) e já devolve `originGate` a partir de `departure.gate`, que vem vazio no Brasil.

**Proposta detalhada no servidor:**
- Código trazido para o projeto em `backend/flight-api/` (sem `node_modules` e sem `.env`).
- Nova variável `FLIGHTAWARE_API_KEY`, ligada ao segredo `flightaware_aeroapi` no deploy (`--update-secrets`). Nunca no código.
- Depois da AeroDataBox responder, a rota consulta `GET https://aeroapi.flightaware.com/aeroapi/flights/{companhia+número}?ident_type=designator&start=…&end=…` (janela do dia local de partida), com o cabeçalho `x-apikey`. Escolhe o voo com a mesma origem (IATA) e a mesma data local de partida, e usa o `gate_origin` dele.
- Ordem do portão: FlightAware; se vier vazio, o `departure.gate` da AeroDataBox (como hoje); senão `""`.
- Tempo máximo de 5 s na FlightAware. Erro, falta de chave ou voo não encontrado nela só deixam o portão vazio; o resto da resposta é igual ao de hoje.
- `/config-check` passa a informar também `flightAwareConfigured` (sim/não, sem a chave).
- Testes do servidor com respostas simuladas da FlightAware (portão encontrado, vazio, erro, voo de outra data).
- Deploy feito por você, com o comando que vou entregar. A conta de serviço do Cloud Run precisa de acesso ao segredo.

**Teste da FlightAware (feito pelo usuário em 27/12/2026, G3 1405, saída de BSB):** portão preenchido em todos os voos já realizados de 16 a 27/12 (ex.: 27/12 → portão 5) e vazio em 28 e 29/12, ainda sem portão definido. A FlightAware tem o portão de voos que saem do Brasil. Sem data, a consulta devolve cerca de 14 dias de voos; o servidor filtra pela data pedida usando `start`/`end` (dia local de partida convertido para UTC com o fuso que a AeroDataBox informa). Conferido com `start=2026-12-27T03:00:00Z&end=2026-12-28T03:00:00Z`: voltou só o voo de 27/12, portão 5.

**Ponto de atenção:** o servidor aceita chamada de qualquer um que tenha a URL. O limite de 10/min por IP ajuda, mas não protege a cota paga da FlightAware. Fica registrado, fora desta rodada.

**Decisão do usuário:** a API atual continua buscando os dados do voo, e a FlightAware entra exclusivamente para o portão. Proposta detalhada **aprovada** (27/12/2026).

### 2. Campo Portão na mesma linha de Número do voo e Assento

**Pedido:** "O campo "portão" dentro da tela de voos, deverá ser na mesma linha de "Numero do voo e assento" sem quebrar ou inserir mais uma linha. Ele deverá vir em branco/nao obrigatorio e ser preenchido somente qdo a api trouxer esse dado no cadastro do voo. Quando não trouxer, deixar em branco. Quando a notificação de ir pro aeroporto disparar com o número do portão, ele preenche automaticamente tambem"

**Funcionamento atual (lido no código, layout da v3.3.75 que volta ao religar o portão):**
- **Novo/Editar voo** (`FlightFormScreen`): linha 1 com Número do voo | Buscar voo; linha 2 (a mais) com Assento | Portão.
- **Detalhes do voo** (`FlightViewScreen`): Número do voo | Assento | Portão já ficam numa linha só.
- Quando a busca não traz portão, o cadastro grava e mostra `N/A` (placeholder "N/A" no formulário, "N/A" nos detalhes).
- O portão só é atualizado sozinho pelas consultas de 1 min antes de "Embarque aberto" e "Embarque encerrando".
- "Hora de ir para o aeroporto" não consulta nem mostra portão: "Seu voo LATAM 3456 para SDU decola às 14:30. Está na hora de ir pro aeroporto!"

**Proposta:**
- **Layout (Novo/Editar voo):** uma linha só, com quatro colunas: Número do voo | Assento | Portão | Buscar voo. Mesma altura, mesmo espaçamento; a linha extra deixa de existir. Número do voo um pouco mais largo (prefixo da companhia + número); Assento e Portão mais estreitos (2–3 caracteres).
- **Valor do campo:** começa em branco e não é obrigatório. Na busca do voo, é preenchido só se o servidor trouxer portão; senão fica em branco. Some o "N/A" do placeholder, do cadastro gravado e dos Detalhes; voos já gravados com "N/A" passam a aparecer em branco.
- **Atualização automática:** ao disparar uma notificação que consulta o portão, se vier um portão, ele é gravado no voo e aparece no campo.
- **Detalhes do voo:** layout igual ao de hoje (já em uma linha), só sem o "N/A".
- **O que não muda:** horários e textos dos alertas de embarque, a busca do voo e os outros campos.

**Decisões (27/12/2026):**
- **"Hora de ir para o aeroporto" também consulta o portão**, 1 min antes, como os alertas de embarque. Com portão, ele é gravado no voo e o texto ganha o portão no fim: "Seu voo LATAM 3456 para SDU decola às 14:30. Está na hora de ir pro aeroporto! Portão 5." (EN: "… Gate 5."). Sem portão, o texto fica como hoje. Mais uma consulta paga por voo.
- **Campo Portão só automático:** aparece no cadastro como campo somente leitura (mesmo visual desabilitado dos Detalhes). Só a busca do voo e as consultas das notificações preenchem; quando não há portão, fica em branco.

**Decisão do usuário:** aprovado com as decisões acima.

### 3. Quando o portão é consultado

**Pedido:** "Vamos mudar. A consulta do portão só na notificação 1 min antes de "Hora de ir para o aeroporto" (novo, item 2). E depois consulta novamente na notificação 1 min antes de "Embarque aberto". Na notificação 1 min antes de "Embarque encerrando" usa o portão ja salvo."

**Muda o que foi aprovado nos itens 1 e 2 (vale este item):**

| Momento | Antes (itens 1 e 2) | Agora |
|---|---|---|
| Buscar voo no cadastro | consultava portão | **não consulta**; campo fica em branco |
| 1 min antes de "Hora de ir para o aeroporto" (3h nacional / 4h internacional) | consultava | **consulta**, grava e mostra no texto |
| 1 min antes de "Embarque aberto" (50/80 min) | consultava | **consulta de novo**, grava se mudou, mostra no texto |
| "Embarque encerrando" (30/50 min) | consultava 1 min antes | **sem consulta**; usa o portão salvo no voo |

**Proposta:**
- **Servidor:** a rota `/flight` só chama a FlightAware quando o app pede o portão, com o novo parâmetro `withGate=1`. A busca do cadastro não manda esse parâmetro, então não gasta consulta da FlightAware e volta com `originGate` vazio. Sem o parâmetro, a resposta continua igual à de hoje, inclusive para versões antigas do app.
- **App:**
  - o agendamento das consultas de portão passa a ser 1 min antes de "Hora de ir para o aeroporto" e 1 min antes de "Embarque aberto". A de "Embarque encerrando" deixa de existir; uma que já estivesse agendada é cancelada na reconciliação de alarmes;
  - "Embarque encerrando" usa o portão salvo no voo: com portão, "Última chamada! Voo LATAM 3456 para SDU. Embarque encerrando no portão 5. Corra!"; sem portão, o texto sem número, como hoje;
  - a busca do cadastro não preenche o portão: o campo só é preenchido pelas duas consultas das notificações.
- **Custo:** no máximo 2 consultas da FlightAware por voo.
- **O que não muda:** horários das quatro notificações, demais textos, layout e campo só leitura do item 2, e a busca do voo.

**Decisão do usuário:** aprovado (27/12/2026). Confirmado que a busca do cadastro deixa de trazer o portão; só as duas consultas das notificações preenchem o campo.

### 4. Catálogo de salas VIP auditado (revisão + novas salas)

**Pedido:** "Fiz uma auditoria completa nas salas vip, com revisão de amenidades, horarios, programas aceitos, etc. E tambem inclusao de novas salas no brasil e exterior, todo o material está em \dados\Referencias\DadosBrutos\salasvip"

**Material recebido (`dados/Referencias/DadosBrutos/salasvip/`):** `01` (catálogo 3.3.85 que gerei), `02_Catalogo_auditado.xlsx` (catálogo final + abas Validação e Alterações), `03` relatório HTML, `04` novas no Brasil, `05` novas no exterior, `06` dicionário de dados.

**O que a auditoria traz (conferido na planilha 02):**
- 264 salas em 179 aeroportos: as 127 atuais (todos os IDs mantidos) + 137 novas (37 no Brasil, 100 no exterior). Nenhum ID repetido; todos no formato do app.
- 352 células alteradas em 109 salas atuais: localização (80), horário (66), comodidades/ducha/área infantil/Wi-Fi (82), terminal (35), nome (22), programas (19 salas), cidade/estado/aeroporto/país (27), 1 classificação (GIG Plaza → Internacional).
- Programas e comodidades usam só os 11 programas e as 8 comodidades que o app já tem. Os "serviços verificados" extras (bebidas alcoólicas, acesso adaptado, painel de voos, sala de reuniões) não têm campo no app.
- 12 salas marcadas para revisão: 9 sem confirmação de operação ou de unidade distinta (BEL W Premium, BSB BRB VIP Club Internacional, FOR W Premium Internacional, SDU AMBAAR, SDU Plaza, VCP W Premium, DOH Al Maha, HKG Plaza Premium, NRT ANA), 2 com encerramento indicado (JFK HelloSky, ORD Swissport) e 1 com suspensão temporária (UDI W Premium).
- 1 aeroporto novo fora da base do app: BER (Berlim).

**Conflito com decisão anterior:** a auditoria **devolve o Priority Pass a 15 salas W Premium** (BEL nacional e internacional, CGB, GRU T1, GRU The West (ex-T2 doméstico), GRU The Pier, LDB, NVT, PMW, RAO, REC Frevo e São João, FTE, REL, USH). Continuam sem PP/LK: BEL W Premium (sem sufixo), CGH, CWB, FOR ×3, GYN, MGF, POA ×2, UDI e VCP. No sentido contrário, a AMBAAR Confins Doméstico 2 (CNF) perde PP e LK, com confiança alta. Na Rodada 05 (3.3.84) você mandou tirar PP e LK das W Premium.

**Proposta:**
- `lounges_seed.json`, `lounge_programs_seed.json` e `lounge_amenities_seed.json` regenerados a partir da aba "Salas VIP" da planilha 02, mantendo o formato dos arquivos (CRLF, indentação 2). Horário vazio fica vazio (SDU AMBAAR, SDU Plaza, VCP W Premium), como o app já aceita.
- BER incluído em `airports_tripcontrol.json`.
- `CURRENT_LOUNGE_SEED_VERSION` 13 → 14: na próxima abertura o app atualiza as salas padrão e acrescenta as novas. Favoritas, avaliações, notas e salas criadas pelo usuário ficam intactas (mesma sincronização já usada nas rodadas 05 e 06).
- O estado continua sendo resolvido pela base de cidades do app, como hoje.
- Testes: contagem de salas, IDs antigos todos presentes, toda sala com aeroporto conhecido, programas/comodidades válidos, sincronização preservando favorita.
- **O que não muda:** telas, filtros, backup e as salas criadas pelo usuário. As abas Validação/Alterações, as fontes e as condições comerciais não entram no app.

**Decisão do usuário:** aprovado (27/12/2026), com:
- **W Premium: vale a auditoria.** As 15 salas voltam a aceitar Priority Pass (LoungeKey continua fora). Lista das 15 confirmada pelo usuário em 27/12/2026. Substitui a decisão do item 2 da Rodada 05; o teste `Round05WPremiumSeedRobolectricTest` é ajustado para o catálogo novo. A correção da Rodada 06 (restaurar backup não devolve programas) continua valendo.
- **12 salas em revisão entram como na planilha**, sem remoção de nenhuma sala.

## Rodada 06 (implementada na 3.3.85; base: 3.3.84)

### 1. Restaurar backup não pode devolver programas removidos das salas padrão

**Pedido:** "Quando restaura um backup, as salas vip q removemos pp e lk, voltam com esses programas. Isso não pode acontecer."

**Funcionamento atual (lido no código):**
- Todo backup grava, para cada sala (padrão inclusive), a lista de programas que ela tinha no momento (`LoungeOverride.programaIds`, em `BackupManager.exportToJson`).
- Na restauração, `BackupManager.importFromJson` trata essa lista como **personalização do usuário** também nas salas padrão ("AJUSTE 2", de quando o usuário podia editar os programas de uma sala padrão): apaga os programas da sala e grava os do backup. Um backup feito antes da 3.3.84 traz Priority Pass e LoungeKey nas W Premium — e eles voltam.
- Logo depois, a restauração marca o catálogo como atualizado (`setSalasSeedVersion(12)`), então a sincronização do catálogo na abertura do app não corrige mais.
- Hoje os programas e as comodidades de uma sala padrão **não são editáveis** no app (só as salas criadas pelo usuário — `structuralDataEditable`). Ou seja, essa lista no backup de uma sala padrão nunca é escolha do usuário, é só uma foto do catálogo antigo.

**Proposta:**
1. Na restauração, ignorar `programaIds` das **salas padrão**: os programas delas vêm sempre do catálogo atual do app. Comodidades das salas padrão já não são restauradas do backup (continua assim).
2. Continua sendo restaurado das salas padrão o que é do usuário: favorita, avaliação, observações, localização, regras de acesso, política de acompanhantes e próximo portão.
3. Salas criadas pelo usuário: sem mudança — programas e comodidades vêm do backup, como hoje.
4. Corrigir quem já restaurou e ficou com PP/LK de volta: subir `CURRENT_LOUNGE_SEED_VERSION` 12 → 13, para a sincronização do catálogo rodar uma vez na próxima abertura e repor os programas certos em todas as salas padrão (sem mexer em favoritas, avaliações e notas).
5. Teste: restaurar um backup "antigo" (W Premium com PP/LK) numa instalação atual mantém só Dragon Pass (+ Amex nas 4); favorita/avaliação da sala continuam vindo do backup; sala criada pelo usuário continua recebendo os programas do backup. Os dois testes atuais que esperam o comportamento antigo (`BackupManagerRestoreRobolectricTest`: seleção explícita e seleção vazia em sala padrão) passam a esperar o catálogo.

**O que não muda:** formato do backup (backups antigos e novos continuam sendo aceitos), demais seções da restauração, telas.

**Decisão do usuário:** aprovado (2026-12-26).


## Rodada 05 (implementada na 3.3.84; base: 3.3.83)

### 1. "Salas VIP para o próximo voo": só o próximo voo

**Pedido:** "Salas vip para o seu próximo voo, mostrar só do próximo voo e não da viagem toda. Passou do horário do voo já mostra a do próximo."

**Funcionamento atual (lido no código):**
- Home, seção "Salas VIP para o próximo voo" (`HomeViewModel`, ~linha 311): já parte de **um** voo — o primeiro voo ativo (`FlightEntity.isActive()`: data de hoje em diante, não oculto e **ainda não decolado** pelo horário de partida no fuso da origem). A Home reavalia a cada 30 s (`nextFlightTicker`), então, passada a hora da decolagem, ela já troca para o voo seguinte.
- Porém o conjunto de aeroportos é **origem + destino** do voo (`NextTripResolver.airportCategoryPairsForFlight`). Ex.: próximo voo GRU→LIS mostra salas de GRU **e** de LIS — o que, numa viagem com conexões, parece "a viagem toda".
- Filtro "Próximo voo" da aba Salas VIP (`LoungesViewModel`, ~linha 208): mesma regra (origem + destino), mas **sem o relógio de 30 s** — só recalcula quando algum voo é alterado no banco. Depois da decolagem, o filtro pode continuar mostrando as salas do voo que já partiu até o app ser reaberto ou algo mudar.

**Proposta:**
- Seção da Home e filtro da aba Salas VIP passam a usar **só o aeroporto de origem** do próximo voo (a sala que se usa antes de embarcar), mantendo a regra Nacional/Internacional do voo e a exigência de ter acesso.
- O filtro da aba Salas VIP passa a reavaliar com o mesmo relógio da Home, trocando para o voo seguinte assim que passa o horário de partida.
- Exemplo: viagem GRU→LIS (10h) e LIS→MAD (dia seguinte). Antes das 10h: salas de GRU (internacionais). Após as 10h: salas de LIS do voo LIS→MAD.
- Casos-limite: sem voo ativo, a seção some e o filtro fica vazio (como hoje); voo oculto dos ativos não conta (como hoje); voo sem horário válido continua ativo até a virada do dia (regra atual de `isActive`, não muda).
- O que não muda: título da seção, limite de 5 salas na Home com "Ver todas", card "Próximo Voo", regra de acesso.

**Decisão do usuário:** aprovado — só o aeroporto de partida do próximo voo; filtro da aba Salas VIP troca de voo sozinho após a decolagem.

### 2. Salas W Premium Lounge: sem Priority Pass e Lounge Key

**Pedido:** "As Salas W Premium Lounge pararam de aceitar Priority Pass e Lounge Key e só aceitam Dragon Pass."

**Funcionamento atual:** 26 salas padrão com "W Premium Lounge" no nome. 21 aceitam Priority Pass + Lounge Key + Dragon Pass; 4 aceitam também Amex Lounge (Fortaleza internacional, Porto Alegre, Recife - Frevo, Guarulhos T3 - The Pier); a W Premium Lounge Congonhas (incluída na 3.3.83) já é só Dragon Pass.

**Proposta:**
- As 25 salas restantes perdem **Priority Pass e Lounge Key** em `lounge_programs_seed.json`: 21 ficam só com Dragon Pass; as 4 que também aceitam Amex Lounge (Fortaleza internacional, Porto Alegre, Recife - Frevo, Guarulhos T3 - The Pier) ficam com **Dragon Pass + Amex Lounge**.
- Salas: GRU T1, GRU T2, GRU T3 - The Pier, VCP, REC - São João, REC - Frevo, RAO, FTE (El Calafate), REL (Trelew), USH (Ushuaia), BEL (Belém, nacional e internacional), CGB, CWB, FOR (Arrival, nacional e internacional), GYN, LDB, MGF, NVT, PMW, POA, UDI.
- `CURRENT_LOUNGE_SEED_VERSION` 11 → 12, para a mudança chegar a quem já tem o app (a sincronização substitui os programas das salas padrão).
- Efeito para o usuário: quem só tem Priority Pass/Lounge Key deixa de ver essas salas como "com acesso" (Home, filtro "Próximo voo", detalhe da sala). Utilizações já registradas nessas salas continuam no histórico.
- Teste: nenhuma sala W Premium com Priority Pass ou Lounge Key; 22 com exatamente `{dragon_pass}` e as 4 citadas com `{dragon_pass, amex}`; outras salas sem mudança.
- O que não muda: dados das salas (nome, horário, localização, comodidades), demais redes de salas.

**Decisão do usuário:** aprovado — tirar Priority Pass e Lounge Key de todas as W Premium; **manter Amex Lounge** nas 4 que o aceitam.

### 3. Notificação na véspera da viagem, com previsão do tempo (OpenWeather)

**Decisão final do usuário (2026-12-26):** implementado e depois **removido por completo** antes da entrega ("Não acho necessário essa implementação… remover tudo que se refere ao clima"; "Sai junto completa"). Não há lembrete da véspera nem clima na 3.3.84. Mantido só o reagendamento por mudança de hora/fuso no `BootReceiver` (beneficia os alarmes já existentes). Serviço Cloud Run `trip-control-weather` e segredo `openweather-api-key` ficam para o usuário apagar no Google Cloud. Registro original abaixo, como histórico.

**Pedido:** especificação colada pelo usuário (resumo): uma notificação por viagem às 18h da véspera (fuso do aparelho), sem relação com voos; texto "Sua viagem para {cidade} é amanhã. A previsão é de {condição}, com máxima de {temp} graus." ou, sem clima, "Sua viagem para {cidade} é amanhã."; toque abre a viagem; AlarmManager `setAndAllowWhileIdle` + trabalho expedito do WorkManager; previsão `data/2.5/forecast` e geocodificação `geo/1.0/direct` do OpenWeather; chave `OPENWEATHER_API_KEY` em `local.properties` via BuildConfig; canal "Lembretes de viagem"; textos em todos os idiomas; atribuição ao OpenWeather; testes unitários; gatilho de teste só no debug. "Implemente somente após minha aprovação do plano."

**Funcionamento atual (lido no código):**
- Viagem (`TravelEntity`): cidade principal = **`destinationCity`** (destino 1; os demais ficam em `travel_destination`). País em `destinationCountryCode` (ISO, só quando escolhido no seletor de cidades) e estado em `destinationState`. **Não há coordenadas** gravadas.
- Já existe o alerta "Prepare as malas" 7 dias antes (`FlightNotificationManager.scheduleBagsAlertForTravel`) — não conflita (outro dia, outro canal).
- Reagendamento central: `AlarmReconciler.rescheduleAll()` roda na abertura do app, a cada 12h (`AlarmReconciliationWorker`) e no `BootReceiver` (BOOT_COMPLETED e MY_PACKAGE_REPLACED). Não há tratamento de mudança de hora/fuso (TIME_SET / TIMEZONE_CHANGED).
- Salvar/excluir viagem já agenda/cancela alarmes em `TravelEditViewModel`/`TravelDetailViewModel`.
- POST_NOTIFICATIONS já é pedido na Home (Android 13+); deep link `loungeflightcontrol://travel/{id}` já abre a viagem.
- HTTP do app é `HttpURLConnection` (sem Retrofit/OkHttp) e JSON com kotlinx.serialization — dá para usar sem dependência nova.

**Plano (proposta):**
1. **Agendamento** — `TripEveReminderScheduler`: para cada viagem com `startDate` futura, alarme `setAndAllowWhileIdle(RTC_WAKEUP)` às 18:00 locais de `startDate − 1 dia` (`ZoneId.systemDefault()`), request code determinístico por viagem. Se a viagem for salva depois desse instante, não agenda. Hooks: `AlarmReconciler.rescheduleAll()` (cobre abertura, 12h, boot, atualização e restauração de backup), salvar/editar viagem (`TravelEditViewModel`) e excluir (`TravelDetailViewModel`, cancela). `BootReceiver` passa a ouvir também `TIME_SET` e `TIMEZONE_CHANGED` (isso também reafirma os alarmes de voo — efeito colateral positivo).
2. **Disparo** — `TripEveReminderReceiver` enfileira um `OneTimeWorkRequest` expedito (nome único por viagem, `KEEP`). O worker: relê a viagem (excluída → nada); só notifica se **agora ainda é a véspera** (entre 18:00 e 23:59 do dia anterior no fuso do aparelho); grava "notificada" por `travelId + startDate` no DataStore para nunca duplicar (se a data mudar, vale de novo).
3. **Previsão (via backend Cloud Run — decisão do usuário: "da mesma forma" que os voos)** — o app **não** chama o OpenWeather direto nem guarda chave. Um serviço Cloud Run próprio, **`trip-control-weather`** (`https://trip-control-weather-655957581949.southamerica-east1.run.app`, código em `backend/weather-proxy/`, publicado pelo usuário em 2026-12-26), tem duas rotas finas, que só repassam a chamada acrescentando a chave (guardada no servidor) e os parâmetros fixos:
   - `GET {WEATHER_BASE_URL}/weather/geo?q=<cidade[,estado][,país]>` → repassa para `https://api.openweathermap.org/geo/1.0/direct?q=…&limit=1&appid=<chave>` e devolve o JSON original;
   - `GET {WEATHER_BASE_URL}/weather/forecast?lat=<lat>&lon=<lon>` → repassa para `https://api.openweathermap.org/data/2.5/forecast?lat=…&lon=…&units=metric&lang=pt_br&appid=<chave>` e devolve o JSON original;
   - erros do OpenWeather repassados com o mesmo código HTTP (401/404/429/5xx).
   Toda a lógica fica no app (testável aqui): `WeatherClient` (mesmo padrão `HttpURLConnection` de `CloudRunFlightProvider`, com a URL do serviço de clima como constante) faz a geocodificação com `q = cidade[,estado][,código do país]`, `limit=1`; resultado guardado no DataStore por chave normalizada cidade|estado|país (não repete a consulta). Previsão com `lat, lon, units=metric, lang=pt_br`; filtra os intervalos de 3h cujo horário local (`dt + city.timezone`) cai no dia da viagem; `{temp}` = máxima arredondada; `{condição}` = intervalo mais próximo das 12h locais, mapeado por `weather[0].id` conforme a tabela da especificação. Timeout 10s (conexão e leitura). Qualquer falha (rota ainda não publicada, sem internet, 401/429/5xx, cidade não encontrada, JSON inválido, nenhum intervalo do dia) → texto sem clima. A falha nunca impede a notificação.
4. **Textos** (`strings.xml` pt/en/es): título "Lembrete de viagem"; corpo com e sem clima; `plurals` para grau ("1 grau"/"%d graus"; EN "degree/degrees"; ES "grado/grados"); condições traduzidas (EN: thunderstorms, drizzle, rain, snow, low visibility, clear sky, partly cloudy sky, cloudy sky; ES: tormentas, llovizna, lluvia, nieve, baja visibilidad, cielo despejado, cielo parcialmente nublado, cielo nublado). Viagem com cidade em branco → "Sua viagem é amanhã." (+ clima não consultado). Canal próprio "Lembretes de viagem" / "Trip reminders" / "Recordatorios de viaje".
5. **Chave** — fica **só no backend** (variável de ambiente/segredo do Cloud Run, configurada pelo usuário). Nada de `OPENWEATHER_API_KEY` no app, em `local.properties` ou no `BuildConfig`. Chave guardada no Secret Manager (`openweather-api-key`), lida pelo serviço via `--set-secrets`. Se o serviço falhar, o app usa o texto sem clima.
6. **Permissão** — reaproveita o pedido de POST_NOTIFICATIONS já feito na Home; recusada → o worker não notifica (sem crash) e nada mais é pedido.
7. **Atribuição** — linha "Previsão do tempo: OpenWeather (openweathermap.org)" na tela Licenças de código aberto (seção Sobre), com a licença dos dados (CC BY-SA 4.0).
8. **Debug** — receiver declarado só em `src/debug`: `adb shell am broadcast -a com.dantweet.loungeflightcontrol.DEBUG_TRIP_REMINDER -p com.dantweet.loungeflightcontrol` dispara na hora o lembrete da próxima viagem (`--es travelId <id>` escolhe outra), ignorando a janela da véspera; receiver protegido por `android.permission.DUMP`.
9. **Testes unitários** — 18h da véspera (inclusive 1º do mês e 1º de janeiro), viagem sem voo, cadastro após as 18h, disparo atrasado (dentro/fora da véspera), filtro do dia no fuso da cidade (inclusive fuso negativo), máxima arredondada, mapeamento de todas as faixas de condição, texto sem clima (sem chave / erro / sem intervalos), sem duplicidade.

**Pontos de atenção:**
- **Serviço de clima publicado e testado (2026-12-26):** `/weather/geo?q=Lisboa,PT` e `/weather/forecast?lat=38.72&lon=-9.14` responderam 200 com o JSON do OpenWeather. Serviço aberto (`--allow-unauthenticated`, `--max-instances 2`): herda a falta de autenticação do SEC-001 (terceiros podem consumir a cota via a URL), mas a chave nunca sai do servidor e pode ser trocada sem nova versão do app.
- **Privacidade:** a cidade (e as coordenadas) da viagem passam a ser enviadas ao OpenWeather. Precisa constar na política de privacidade e no formulário de Segurança dos dados da Play Store (ação do desenvolvedor, fora do código).
- O texto de clima usa a previsão de 5 dias/3h; consultada às 18h da véspera, cobre o dia inteiro da viagem.

**Decisão do usuário:** clima "da mesma forma" que os voos — via backend Cloud Run, sem chave no app. Serviço `trip-control-weather` criado e publicado pelo usuário. **Plano aprovado** (2026-12-26).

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
