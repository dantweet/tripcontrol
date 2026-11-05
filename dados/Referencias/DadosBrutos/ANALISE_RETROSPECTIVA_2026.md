# Análise de Produto — Retrospectiva 2026 do Trip Control

> Documento de análise, sem implementação. Baseado exclusivamente em leitura do código real do repositório (entidades, DAOs, repositórios, use-cases, telas) — nenhum dado foi presumido sem verificação. Nenhum arquivo foi alterado, nenhuma dependência criada, nenhum build gerado.

---

## 1. Inventário dos dados disponíveis

### Viagens
- **`TravelEntity`** (`data/local/entity/TravelEntity.kt`): `id`, `name`, `destinationCity` (destino primário), `stateCountry` (texto livre do destino primário), `destinationState`/`destinationCountryCode` (campos estruturados, só preenchidos via seletor de cidade — podem estar `null` em registros antigos/digitados manualmente), `startDate`/`endDate` (string ISO `yyyy-MM-dd`), `description`, `createdAt`, `categories` (enum `TravelCategory` separado por vírgula). **Não existe campo de ano** — todo o código hoje deriva o ano com `startDate.take(4)`.
- **`TravelDestinationEntity`**: tabela filha 1:N de `TravelEntity`, para destinos adicionais de uma mesma viagem (multi-cidade). Tem os mesmos campos estruturados (`city`, `stateCountry`, `state`, `countryCode`, `order`).
- **`TravelLodgingEntity`** / **`TravelCarRentalEntity`** / **`TravelOtherTransportEntity`**: hospedagem, aluguel de carro e "outro transporte" (tipos: ÔNIBUS/TREM/BARCO/HELICÓPTERO/CAMINHADA/CAVALO/outro). Nenhuma das três guarda "noites" ou "distância" como campo — ambos são sempre derivados das datas (`checkInDate`/`checkOutDate`, `pickupDate`/`returnDate`).
- **`domain/util/TravelerProfileCalculator.kt`** (359 linhas): já existe e é a peça mais reaproveitável de todo o projeto para esta funcionalidade — calcula, hoje, sobre **todo o histórico** (não filtrado por ano): contagem de viagens, dias totais, viagem mais longa, cidades/países distintos, cidade/país mais visitado, % de viagens nacionais (heurística por texto "brasil" em `stateCountry` — ver riscos, seção 9), contagem de viagens multi-destino, estatísticas de voos/hospedagem/aluguel de carro/outro transporte. **Não filtra por ano** — precisaria ganhar um filtro de intervalo de datas (ou ser chamado só com a lista de viagens já filtrada para 2026) para servir à Retrospectiva.

### Voos
- **`FlightEntity`**: `airlineIata`, `flightNumber`, `date`, `originIata`/`destinationIata`, `departureTimeLocal`, `arrivalTimeLocal` (**opcional, nulo em voos antigos/manuais**), `isInternational` (booleano confiável, já armazenado), `flightType`, sem campo de duração nem de distância.
- **`AirlineEntity`**: `iata`, `name`, horas de check-in — sem logo. Ligação `Flight → Airline` é só por string IATA, sem FK no Room.
- **`TravelFlightCrossRef`**: N:N real entre viagem e voo.
- **Catálogo de aeroportos** (`assets/airports_tripcontrol.json`, lido por `domain/util/AirportUtils.kt`): tem `latitude`/`longitude` por aeroporto (~6000 aeroportos, base OpenFlights) — **existe o dado-base para calcular distância aérea, mas nenhum código do projeto faz esse cálculo hoje** (nenhuma função haversine/distância em lugar nenhum).
- **`FlightRepository`/`FlightDao`**: puro CRUD, sem nenhuma agregação (nem contagem de companhias, nem rota mais repetida, nem nada).

### Transporte terrestre
- `TravelOtherTransportEntity.type`: ÔNIBUS, TREM, BARCO, HELICÓPTERO, CAMINHADA, CAVALO, outro — contável por tipo e por data.
- `TravelCarRentalEntity`: sem campo de distância/quilometragem.
- Nenhuma agregação pré-existente — tudo precisaria ser escrito do zero (dado já existe, cálculo não).

### Salas VIP
- **`UtilizacaoEntity`** (registro de cada acesso): `salaVipId` (pode ficar `null` se a sala foi excluída depois), `cardId`, **`programaId`** (armazenado diretamente em cada acesso — ao contrário do que o prompt original hipotetizava, "programa mais utilizado" **já é computável diretamente**, sem precisar inferir pelo cartão), `dataHora` (epoch millis, não string — filtro de ano precisa comparar milissegundos, não prefixo de string), `numeroVoo` (texto livre, não é FK).
- **Não existe vínculo (`travelId`) entre um acesso e uma viagem específica** — um acesso de sala VIP é independente de qualquer registro de viagem. Qualquer estatística que dependa de "a qual viagem este acesso pertence" é indisponível sem alteração de schema.
- `SalaVipRepository`/`UtilizacaoRepository`: CRUD puro, zero agregação pré-existente (nem contagem, nem "aeroporto mais acessado", nem "programa mais usado").

### Despesas
- **`ExpenseEntity`**: `tripId`, `amountMinor` (inteiro, unidade mínima da moeda), `currency` (BRL/USD/PESO/EUR), `date`, `category` (**opcional — despesas cadastradas antes do recurso de categoria ficaram sem valor, nulo por padrão, cobertura desigual**).
- **Não existe conversão de moeda em nenhum lugar do projeto** (confirmado: nenhuma função de taxa de câmbio existe). Qualquer total que misture BRL e USD no mesmo ano **não pode ser somado em um único número** — precisa ser exibido por moeda separadamente, do mesmo jeito que `UserExpenseSpendCalculator` já faz hoje.
- **`UserExpenseSpendCalculator.kt`**: toda a lógica existente é por viagem + por moeda (uma viagem, uma moeda por vez) — nada agrega despesas entre viagens nem ao longo de um ano. Precisaria de uma camada nova de agregação (reaproveitando essas funções viagem a viagem, não substituindo-as).

### Padrões de UI existentes
- **Card "Déjà Vu"** (`HomeScreen.kt`): **não é um popup** — é uma linha `InfoRow` comum na lista da Home (mesmo componente visual usado para outras dicas), que ao ser tocada só navega direto para a viagem (`onOpenTravel`). Visual: `Row` com cantos `ShapeM`, fundo `AppTheme.colors.surface1`, borda fina `outlineVariant`, badge circular de 36dp com fundo `primaryContainer` e ícone `primary`, texto em `settingsLabel`. Esse é o estilo visual a reaproveitar para o novo card — mas a interação de "abrir uma experiência animada" precisa ser construída do zero, pois o Déjà Vu não abre nada em pop-up.
- **"Estatísticas para nerds"**: tela só de diagnóstico técnico (versão, schema do Room, tamanho do banco, contagens de catálogo) — por design, **nunca** lê dados pessoais de viagens/voos/despesas/salas. Nada dela é reaproveitável para dados pessoais, só o padrão visual (`StatSection`/`StatRow`/`GroupedCard`), se quiséssemos uma tela de lista em vez de cartões animados.
- **Cor Accent**: `MaterialTheme.colorScheme.primary`/`primaryContainer`, alimentada por `UserPreferences.accentColor` via `Theme.kt` → já usada exatamente assim no próprio `InfoRow` do Déjà Vu.
- **Nenhum precedente de popup animado em sequência de cartões** existe no app hoje. O mais próximo são: `PlaneLaunchAnimation.kt` (uma animação simples de ícone, um só estágio, via `Animatable`/`graphicsLayer`) e o minigame FlightRunner (tela cheia controlada por uma flag booleana, fechada por `BackHandler`, sem botão de saída próprio). Nenhum usa `HorizontalPager`/`AnimatedContent` — isso precisaria ser construído.

---

## 2 e 3. Lista de estatísticas possíveis, classificação e justificativa

Legenda: 🟢 Disponível · 🟡 Calculável (precisa de código novo, mas os dados existem e são confiáveis) · 🟠 Parcial (depende de dado que pode estar ausente/impreciso em alguns registros) · 🔴 Indisponível (exigiria coletar um dado novo que o app não tem hoje)

### Viagens

| # | Estatística | Classificação | Dados necessários / onde estão | Observação |
|---|---|---|---|---|
| 1 | Quantidade de viagens realizadas em 2026 | 🟢 | `TravelEntity.startDate` (filtrar ano) | Direto, só falta decidir a regra (viagem **iniciada** em 2026 vs. **ocorrida** em 2026 — ver riscos) |
| 2 | Cidades visitadas | 🟡 | `TravelEntity` + `TravelDestinationEntity`, lógica de dedupe já existe em `TravelerProfileCalculator` | Só falta filtrar por ano antes de aplicar a lógica existente |
| 3 | Estados visitados | 🟠 | `destinationState`/`TravelDestinationEntity.state` | Campo só é preenchido via seletor de cidade — viagens digitadas manualmente podem não ter estado estruturado; nenhuma agregação pré-existente |
| 4 | Países visitados | 🟡 | `destinationCountryCode`/`TravelDestinationEntity.countryCode` (preferível ao texto livre) | Mesma lógica de dedupe de cidades, reaproveitável |
| 5 | Total de dias viajando | 🟡 | `TripDuration.kt` (`tripDurationInDays`), somado sobre viagens de 2026 | Função já existe, só precisa ser somada |
| 6 | Total de noites fora de casa | 🟡 | `TripDuration.kt` (`tripDurationInNights`) por viagem | Recomendo usar nights por viagem (intervalo da viagem), não soma de hospedagens — nem toda viagem tem hospedagem cadastrada |
| 7 | Viagem mais longa | 🟡 | Mesmo cálculo acima, `maxByOrNull` | — |
| 8 | Viagem mais curta | 🟡 | Mesmo cálculo acima, `minByOrNull` | — |
| 9 | Primeiro destino do ano | 🟢 | `minByOrNull(startDate)` entre viagens de 2026 | — |
| 10 | Último destino do ano | 🟢 | `maxByOrNull(startDate)` entre viagens de 2026 | — |
| 11 | Mês com mais viagens | 🟡 | Agrupar `startDate` por `yyyy-MM` | — |

### Voos

| # | Estatística | Classificação | Observação |
|---|---|---|---|
| 12 | Voos realizados | 🟡 | `FlightEntity.date` em 2026 + já ocorrido (reaproveitar lógica de `hasDeparted()`) — nenhuma agregação existe hoje, mas o dado é confiável |
| 13 | Companhias aéreas utilizadas | 🟡 | `airlineIata` distintos entre voos de 2026 |
| 14 | Aeroportos de origem/destino mais usados | 🟡 | Agrupar `originIata`/`destinationIata` |
| 15 | Aeroportos diferentes visitados | 🟡 | União de origem+destino, distintos |
| 16 | Horas totais de voo | 🔴 | `arrivalTimeLocal` é opcional e frequentemente ausente; não existe data de chegada (só hora) — impossível calcular duração de forma confiável e sem ambiguidade em voos noturnos, mesmo com código novo |
| 17 | Maior distância aérea | 🟡 (com ressalva) | Dado-base (lat/long dos aeroportos) existe no catálogo seedado, mas nenhum cálculo de distância (haversine) existe — precisa ser escrito do zero; cobertura do catálogo de aeroportos não foi 100% verificada |
| 18 | Companhia mais utilizada | 🟡 | Moda de `airlineIata` em 2026 |
| 19 | Rota mais repetida | 🟡 | Agrupar por par origem+destino |

### Transporte terrestre

| # | Estatística | Classificação | Observação |
|---|---|---|---|
| 20 | Trajetos de ônibus | 🟡 | `TravelOtherTransportEntity.type == "BUS"`, filtrado por ano |
| 21 | Trajetos terrestres (geral) | 🟡 | Soma de `TravelOtherTransportEntity` + `TravelCarRentalEntity` por ano |
| 22 | Outros meios de transporte | 🟡 | Contagem por `type` (trem/barco/helicóptero/caminhada/cavalo) |

### Salas VIP

| # | Estatística | Classificação | Observação |
|---|---|---|---|
| 23 | Acessos registrados em 2026 | 🟡 | `UtilizacaoEntity.dataHora` dentro dos limites de 2026 (em millis, não string) |
| 24 | Salas VIP diferentes visitadas | 🟡 | `salaVipId` distintos — excluir/sinalizar acessos com `salaVipId == null` (sala excluída depois) |
| 25 | Aeroporto com mais acessos | 🟠 | Depende do join com `SalaVipEntity.codigoIATA` — acessos com sala excluída (`salaVipId == null`) não têm essa informação e precisam ser tratados explicitamente, não ignorados silenciosamente |
| 26 | Programa de acesso mais utilizado | 🟡 | **Melhor do que o esperado**: `UtilizacaoEntity.programaId` é gravado em cada acesso — é computável diretamente, sem inferência |

### Despesas

| # | Estatística | Classificação | Observação |
|---|---|---|---|
| 27 | Total gasto em 2026 | 🟠 | Calculável, mas **só por moeda separadamente** — nunca somar BRL+USD; precisa decidir se usa a data da despesa (recomendado) ou a viagem a que pertence |
| 28 | Despesa média por viagem | 🟠 | Mesma ressalva de moeda |
| 29 | Categoria de maior gasto | 🟠 | `category` é nulo em despesas antigas/não categorizadas — precisa de um bucket explícito "Sem categoria", nunca descartar silenciosamente |
| 30 | Viagem mais econômica | 🟠 | Só comparável entre viagens na **mesma moeda** — sem conversão cambial, um ranking cruzando moedas diferentes seria enganoso |
| 31 | Viagem com maior gasto | 🟠 | Mesma ressalva acima |

### Perfil do viajante

| # | Estatística | Classificação | Observação |
|---|---|---|---|
| 32 | Destino mais visitado | 🟡 | Reaproveita a mesma lógica de dedupe de cidade/país, filtrada por 2026 |
| 33 | Preferência nacional/internacional | 🟡 (com melhoria recomendada) | O cálculo existente (`TravelerProfileCalculator`) usa comparação de texto (`stateCountry == "brasil"`) — recomendo usar o campo estruturado `destinationCountryCode != "BR"`, mais confiável, ao construir a versão da Retrospectiva |
| 34 | Mês favorito para viajar | 🟡 | Se for "em 2026", é o mesmo cálculo do item 11. Se for "historicamente" (mais interessante), precisa agregar por mês em TODOS os anos — dado existe, cálculo novo |
| 35 | Recordes pessoais | 🟡 | Composição dos itens acima — alguns escopados a 2026, outros podem comparar 2026 contra todo o histórico (ex: "ano com mais viagens de todos", "mais internacional já") |
| 36 | Curiosidades diversas | 🟡 | Combinações criativas dos dados acima (ver seção 3 abaixo) |

### Ideias extras sugeridas no prompt

| Ideia | Classificação | Observação |
|---|---|---|
| "Você fez mais viagens que X% dos seus anos anteriores" | 🟠 | Só é possível com histórico de mais de 1 ano anterior — em um usuário novo (1º ano de app), não há base de comparação; deve ser omitida nesse caso, não inventada |
| "Você percorreu X vezes a distância Brasília–São Paulo" | 🟡 | Depende do item 17 (distância aérea) — mesma ressalva: requer código novo de haversine, mas o dado-base existe |

---

## 4. Estatísticas inviáveis ou parcialmente disponíveis — resumo

**Inviável sem novo dado coletado pelo app:**
- Horas totais de voo (item 16) — bloqueado por `arrivalTimeLocal` opcional e ausência de data de chegada; mesmo voos com os dois horários preenchidos não dão para diferenciar com segurança um voo de 2h de um de 26h sem saber se houve virada de dia.
- Qualquer estatística de sala VIP vinculada a uma viagem específica — não existe `travelId` em `UtilizacaoEntity`.

**Parcial — depende de cobertura de dados que pode variar por usuário/registro:**
- Estados visitados (campo estruturado nem sempre preenchido).
- Categoria de despesa de maior gasto (muitas despesas antigas sem categoria).
- Qualquer total/ranking financeiro que precise comparar valores — só é seguro dentro da mesma moeda.
- Aeroporto com mais acessos de sala VIP (acessos de salas já excluídas perdem essa informação).
- Comparação "este ano vs. anos anteriores" — só funciona com histórico suficiente.

---

## 5. Necessidades de alterações estruturais

**Nenhuma é estritamente necessária para uma primeira versão sólida da Retrospectiva** — tudo classificado 🟢/🟡 acima funciona com o schema atual. Recomendações, não bloqueios:

- Para "distância aérea" (item 17) e a curiosidade "X vezes Brasília–SP", é preciso **escrever** uma função de distância (haversine) usando o catálogo de aeroportos já existente — não é alteração de banco, é código novo de domínio.
- Se o usuário achar essencial mostrar "horas de voo" no futuro, seria necessário **adicionar um campo de data de chegada** a `FlightEntity` (hoje só existe hora) — mudança de schema real, fora do escopo desta primeira versão.
- Se quiser vincular salas VIP a viagens no futuro (ex.: "você usou X salas durante a Viagem Y"), precisaria de um campo `travelId` opcional em `UtilizacaoEntity` — também fora de escopo aqui, mas registrado para referência futura.

---

## 6. Proposta de sequência narrativa

Ajustada à disponibilidade real dos dados (removendo/reordenando itens frágeis), 11 cartões:

1. **Abertura** — "Seu 2026 em viagens" (nome do usuário, acento visual).
2. **Viagens** — quantidade de viagens, total de dias viajando, total de noites fora de casa.
3. **Mapa do ano** — cidades e países visitados; destino mais visitado; nacional vs. internacional.
4. **Recordes de viagem** — viagem mais longa, mais curta, primeiro e último destino do ano.
5. **No ar** — quantidade de voos, companhias utilizadas, companhia favorita.
6. **Rotas** — aeroporto mais usado, rota mais repetida *(+ distância percorrida, se implementado)*.
7. **No chão** — trajetos de ônibus/outros meios terrestres, se o usuário tiver algum registrado (card omitido/condensado se zero).
8. **Salas VIP** — acessos registrados, salas diferentes visitadas, programa mais usado.
9. **Seu bolso** — total gasto (por moeda), despesa média por viagem, categoria de maior gasto *(sempre com rótulo claro por moeda, nunca somado)*.
10. **Curiosidade/recorde pessoal** — 1-2 fatos surpreendentes escolhidos dos dados mais "fortes" daquele usuário específico (ver seção 9 sobre como escolher isso sem inventar nada).
11. **Encerramento** — mensagem personalizada + opção de rever/compartilhar (print de tela).

Cartões cujo dado não existir para aquele usuário (ex.: nenhum trajeto terrestre) devem ser **pulados silenciosamente** da sequência, nunca mostrados com "0" sem contexto ou texto genérico de preenchimento.

---

## 7. Layout e animações

- **Entrada no Home**: novo `InfoRow`-like card, mesmo componente visual do Déjà Vu (`ShapeM`, `surface1`, badge `primaryContainer`/`primary`), posicionado abaixo dos botões principais e **acima** do próprio Déjà Vu. Só aparece entre 1º e 15/01/2027 (checagem de data local, sem nova preferência obrigatória — mas um botão "já vi, não mostrar de novo" é recomendável para não ser só por data).
- **Experiência ao tocar**: `Dialog` full-screen (não uma nova rota de navegação — é uma experiência efêmera, como o FlightRunner) contendo um `HorizontalPager` (não há precedente no app — seria a primeira vez usando esse componente) com um cartão por página, cada cartão com `AnimatedContent`/`Animatable` para entrada do número/estatística (contagem crescente, fade+scale), seguindo a técnica já usada em `PlaneLaunchAnimation.kt`.
- **Navegação entre cartões**: toque para avançar (como Stories) + swipe, com indicador de progresso (barrinhas no topo, padrão "Stories").
- **Cor**: fundo com gradiente sutil usando `MaterialTheme.colorScheme.primary`/`primaryContainer` (a cor Accent do usuário), texto em `onPrimary`/`onPrimaryContainer` para contraste garantido em qualquer accent escolhido.
- **Revisão**: o card de entrada pode continuar disponível (sem o botão "+" de dispensar) até 15/01, permitindo reabrir a retrospectiva quantas vezes quiser nessa janela.
- **Acessibilidade/performance**: evitar texto em imagem (sempre `Text` real, nunca renderizar número dentro de um Canvas/bitmap) para leitores de tela; `HorizontalPager` com `beyondBoundsPageCount` baixo (os cartões são leves, texto + ícone, não haveria problema de performance mesmo em aparelhos modestos).
- **Adaptação de tela**: layout em `Column` centralizada com `weight`, testado mentalmente contra telas pequenas (números grandes devem ter `autoSize`/múltiplas linhas se precisar).

---

## 8. Estimativa de complexidade de implementação

| Parte | Complexidade | Motivo |
|---|---|---|
| Agregação de viagens/voos/transporte/despesas (novas queries/use-cases) | **Média** | Nenhuma agregação cross-trip/cross-ano existe hoje — é código novo, mas sobre dados já confiáveis e padrões já estabelecidos (`TravelerProfileCalculator` como referência direta de estilo) |
| Agregação de salas VIP | **Média-baixa** | Dados já vêm prontos por acesso (`programaId`/`cardId`), só falta escrever o `GROUP BY` |
| Distância aérea (haversine) | **Baixa-média** | Fórmula padrão, dado já carregado em memória (`AirportUtils`) — risco maior é performance ao rodar para muitos voos, não a matemática em si |
| Horas de voo | **N/A** | Classificado Indisponível — fora de escopo |
| UI: card na Home | **Baixa** | Reaproveita o componente visual `InfoRow` quase 1:1 |
| UI: popup com `HorizontalPager` + animações | **Média-alta** | Primeiro uso de `HorizontalPager`/`AnimatedContent` no projeto — não há precedente a copiar, exige desenho de componente novo (ainda que sem bibliotecas externas novas) |
| Regra de exibição (1-15/jan/2027) | **Baixa** | Checagem de data local simples, mesmo padrão de outras regras temporais já existentes no app |

**Estimativa geral: média complexidade** — nenhuma parte é tecnicamente arriscada isoladamente, mas é um volume razoável de código novo (agregações + componente de UI inédito) para uma funcionalidade sazonal.

---

## 9. Riscos e cuidados para evitar resultados incorretos

1. **Nunca somar moedas diferentes.** Todo total financeiro deve ser exibido por moeda, com rótulo claro (ex.: "R$ 4.230" e "US$ 310" em cartões/linhas separadas), nunca um número único combinando ambas.
2. **Categoria nula não é "Outros" automaticamente** — se agrupar despesas por categoria, criar um bucket explícito "Sem categoria" em vez de silenciosamente excluir ou de reatribuir a "Outros" (que mudaria o significado do dado real).
3. **Definir com clareza a regra de "viagem/voo de 2026"**: viagem cujo `startDate` cai em 2026? Ou que **ocorreu** (mesmo que tenha começado em dezembro/2025 e terminado em janeiro/2026)? Recomendo: usar `startDate` no ano para contagem de viagens (mais simples e intuitivo para o usuário "quantas viagens comecei em 2026"), mas documentar a regra escolhida visivelmente no código para não virar fonte de bug de "número errado" reportado depois.
4. **Acessos de sala VIP com `salaVipId == null`** (sala excluída do catálogo depois do acesso): não devem travar o cálculo nem ser contados como "sala desconhecida" visível — melhor excluí-los do ranking "aeroporto mais acessado" mas mantê-los na contagem total de acessos (são dois cálculos diferentes, cuidado para não confundir).
5. **Usuário sem dados suficientes em alguma categoria** (ex.: nunca registrou transporte terrestre, ou é o primeiro ano usando o app): esses cartões devem ser **pulados**, nunca mostrados com "0" sem contexto nem com um dado comparativo inexistente (ex.: "mais viagens que X% dos anos anteriores" sem nenhum ano anterior para comparar).
6. **Heurística atual de nacional/internacional por texto** (`stateCountry == "brasil"`) é frágil — para a Retrospectiva, usar o campo estruturado `destinationCountryCode` sempre que disponível, caindo para o texto só como fallback, e nunca inverter silenciosamente o resultado quando o campo estruturado estiver ausente.
7. **Fuso horário na checagem de ano de `UtilizacaoEntity.dataHora`** (epoch millis): usar o fuso do dispositivo de forma consistente com o resto do app (mesmo padrão já usado em `FlightEntity.departureInstantMillis()`), para não classificar um acesso de 31/12 23h58 local como "2025" no cálculo e "2026" na exibição, ou vice-versa.
8. **Nunca inventar uma curiosidade "forçada"** quando o dado real do usuário for pouco interessante (ex.: usuário com só 1 viagem no ano) — nesses casos, a Retrospectiva deve se adaptar (menos cartões, foco nos poucos dados reais que existem) em vez de preencher com frases genéricas que pareçam dados.
9. **Reaproveitar, não duplicar** `TravelerProfileCalculator`/`TripDuration`/`UserExpenseSpendCalculator` como funções-base, adicionando filtro de ano por fora — evita que a Retrospectiva e o Perfil do Viajante divirjam silenciosamente no futuro se alguém corrigir um cálculo em um lugar e esquecer do outro.
