# Análise Técnica do Oktoplus

> Investigação autorizada, exclusivamente de pesquisa, sobre `Oktoplus_base.apk`, com o objetivo de servir de referência arquitetural para a futura área "Milhas e Pontos" do Trip Control. Nenhuma alteração foi feita no APK original ou no projeto Trip Control.

---

## 1. Identificação do APK

| Item | Valor |
|---|---|
| Arquivo | `Oktoplus_base.apk` |
| Tamanho | 42.267.591 bytes (~40,3 MB) |
| SHA-256 | `FE9F0CAFFB97D626DE6DA6877C651D9EEA5AE6A43436AF0F414065582939422C` |
| applicationId / package | `br.com.oktoplus` |
| versionName | `5.1.35` |
| versionCode | `7445195` |
| minSdkVersion | 26 (Android 8.0) |
| targetSdkVersion | 36 |
| compileSdkVersion | 36 |
| Label | Oktoplus |
| Activity principal | `br.com.oktoplus.MainActivity` |

**Formato do pacote — CONFIRMADO: é a *base APK* de um Android App Bundle (AAB), não um APK universal.**
Evidências:
- O nome do arquivo já indica `_base`.
- Não existe pasta `lib/` nem qualquer biblioteca nativa `.so` dentro do pacote — nenhuma ABI está embutida (isso só ocorre quando splits de arquitetura foram removidos, como no `base.apk` gerado pelo `bundletool`).
- Existe o recurso `res/xml/splits0.xml`, usado internamente pelo Play Core/Play Feature Delivery para descrever os splits do bundle.
- Resultado prático: não é possível determinar as ABIs suportadas a partir deste arquivo isolado — elas estariam nos splits `split_config.arm64_v8a.apk`, `split_config.armeabi_v7a.apk` etc., que não foram fornecidos.

**Tecnologia principal — CONFIRMADO: React Native, não um app Kotlin/Java nativo "puro".**
Evidências:
- `assets/index.android.bundle` de 10.270.436 bytes, cujos 4 primeiros bytes (`C6 1F BC 03`) correspondem ao *magic number* do **Hermes Bytecode** (`HBC`, little-endian `0x03BC1FC6`). Ou seja, o JavaScript/TypeScript do app foi pré-compilado para bytecode Hermes.
- `assets/modules.json` lista explicitamente `"react-native": "0.71.4"`, `"react": "18.2.0"`, `"metro-runtime": "0.73.8"`.
- `assets/CodePushHash` e o pacote `react-native-code-push`/`code-push` confirmam uso do **Microsoft AppCenter CodePush** para atualização OTA do bundle JS sem passar pela loja.
- `assets/appcenter-config.json` contém um `app_secret` do AppCenter (mascarado): `18bf5***-****-****-****-***********f60`.
- As pastas de topo do APK (`kotlin/`, `okhttp3/`, `classes.dex`, `classes2.dex`, `classes3.dex`) são a camada *nativa* (bridge React Native + SDKs: Firebase, Google Play Services, Sentry, OkHttp, AppCenter, Facebook SDK), **não** a lógica de negócio do app. A lógica de negócio (telas, regras, chamadas de API específicas de milhas/pontos) está dentro do bundle Hermes, não nos arquivos `.dex`.

Não há indícios de Flutter (sem `libflutter.so`, sem `flutter_assets/`), nem Xamarin/.NET, nem Unity. Não há bibliotecas nativas (`.so`) de nenhuma espécie neste APK base.

---

## 2. Tecnologias utilizadas

| Camada | Tecnologia | Evidência |
|---|---|---|
| Framework principal | React Native 0.71.4 + Metro 0.73.8 + Hermes | `modules.json`, magic bytes do bundle |
| Linguagem de negócio | JavaScript/TypeScript compilado para bytecode Hermes | `index.android.bundle` |
| Camada nativa Android | Kotlin (glue/bridges) | pasta `kotlin/` no APK |
| HTTP (nativo) | OkHttp3 | pasta `okhttp3/`, classe `OkHttpClient` no `classes3.dex` |
| HTTP (JS) | `axios` 0.21.4, `apisauce` 1.1.5 (wrapper sobre axios) | `modules.json` |
| Estado / fluxo de dados | `redux` 4.2.0, `redux-saga` 1.2.1, `reduxsauce` | `modules.json` |
| Persistência local (JS) | `@react-native-async-storage/async-storage` 1.17.11 | `modules.json`, classe `AsyncStorageModule` |
| Armazenamento seguro | `react-native-keychain` 8.1.1 | `modules.json`, classe `RNKeychainManager` |
| WebView | `react-native-webview` 11.25.0 | `modules.json`, classe `RNCWebViewManager` |
| JWT | `jwt-decode` 3.1.2 | `modules.json` |
| OTA updates | `react-native-code-push` + CodePush/AppCenter | `CodePushHash`, `appcenter-config.json` |
| Autenticação social | Google Sign-In, `react-native-fbsdk-next`, Apple Authentication | `modules.json` |
| Compras in-app | `react-native-iap` 7.5.6 | `modules.json` |
| Captcha | `react-native-recaptcha-that-works` 1.3.2 | `modules.json`, strings `RecaptchaV2`/`RecaptchaV3`/`grecaptcha` |
| Observabilidade | Sentry (`@sentry/react-native` 4.11.0), Amplitude, Firebase Analytics/Messaging | `modules.json`, strings |
| Navegação | `react-native-navigation` 7.30.3 (Wix) | `modules.json` |

Não existe um SDK nomeado de nenhum programa de fidelidade (nenhum `smiles-sdk`, `latam-sdk` etc. nas dependências). Toda a lógica específica de Smiles/LATAM/Azul/Livelo está no código JS próprio do Oktoplus, dentro do bundle Hermes.

---

## 3. Arquitetura identificada

```
USUÁRIO
  ↓
APP REACT NATIVE (Hermes bundle, cliente HTTP axios/apisauce)
  ↓  HTTPS
BACKEND PRÓPRIO OKTOPLUS  →  api.oktoplus.com.br / bot-api.oktoplus.com.br
  ↓
PROGRAMA DE FIDELIDADE (Smiles, LATAM Pass, Azul, Livelo...)
  ↓
SALDO / MILHAS / PONTOS
  ↓ (resposta HTTP do backend Oktoplus)
APP → Redux store → AsyncStorage (cache) → UI
```

Classificação do modelo de consulta (seção 5 do escopo pedido):
- **Modelo C — Backend próprio do Oktoplus que consulta os programas: CONFIRMADO.**
- **Modelo F — Automação de login (o backend do Oktoplus autentica no programa com as credenciais reais do usuário, inclusive tratando MFA): ALTAMENTE PROVÁVEL.**
- Modelo A (API oficial) / B (API privada do próprio programa, chamada direta) — **NÃO DETERMINADO a partir do app**, pois essa chamada ocorre no lado servidor, fora do alcance da engenharia reversa do APK. O app nunca fala diretamente com domínios de Smiles/LATAM/Azul/Livelo — ver seção 6.
- Modelo D (web scraping) / G (agregador financeiro) — **INDÍCIO**, compatível com o fluxo de MFA observado, mas não confirmável sem acesso ao backend.
- Modelo E (WebView simulando o site) — **PROVAVELMENTE NÃO** é o mecanismo central de obtenção de saldo (ver seção 7); o WebView encontrado no bundle é de uso genérico (páginas de regras/termos), não de login nos programas.

---

## 4. Programas de fidelidade encontrados

Busca por nome/termo no bundle JS (`index.android.bundle`) e nos `.dex`:

| Programa | Encontrado | Forma |
|---|---|---|
| Smiles | ✅ | strings `promocao-smiles`, `smilesSaleStarted`, `smilesSaleSubmitted`, `SmilesAgencySelected` (eventos de analytics) |
| LATAM / LATAM Pass | ✅ | string `LatamContainer`, `promocao-latam`, `ComoFunci...Latam` |
| Azul / TudoAzul | ✅ | string `promocao-azul`, `azul_interlin...`, `ProgramaFundoAzul` |
| Livelo | ✅ | string `-livelo` (ex.: "...AlertaPontoExpiraria-livelo...") |
| Dotz, Esfera, ALL, bancos (BB/Itaú/Bradesco/Caixa/Porto) | ⚠️ não localizados como literais isolados | Provavelmente carregados dinamicamente do backend (ver `/config-programas`, `/listar-programas`), não embutidos como string fixa no app |

**Ponto-chave (CONFIRMADO por evidência de string):** os nomes dos programas aparecem quase sempre junto de nomes de eventos de analytics (Amplitude/Firebase: "Smiles Agency Selected", "Miles Sale Started/Submitted") e de nomes de assets visuais ("promocao-smiles", "ProgramaFundoAzul" = imagem de fundo do card do programa), não como identificadores de classes de negócio. Isso é coerente com uma arquitetura **genérica e orientada a dados**: o app não tem uma classe `SmilesRepository` ou `LatamProvider` fixa — ele recebe uma **lista de programas do backend** (`GET_PROGRAMAS_SUCCESS`, `GET_TODOS_PROGRAMAS_SUCCESS`, `GET_MEUS_PROGRAMAS_SUCCESS`, `/config-programas`, `/listar-programas`) e renderiza a UI dinamicamente a partir dessa lista (nome, logo, cores, regras), com o programa identificado por um **ID/código interno**, não por uma subclasse própria no app.

Para cada programa, respondendo aos 15 pontos pedidos (1–15), a resposta é a mesma, porque a arquitetura é genérica:

1. **Usuário identificado**: pela conta Oktoplus (login próprio) — ver seção 10.
2/3. **Autenticação com o programa**: feita informando, dentro do próprio app Oktoplus (não em WebView do site do programa), as credenciais do programa de fidelidade (provavelmente login/CPF + senha), que são enviadas ao backend Oktoplus. **ALTAMENTE PROVÁVEL**, evidência na seção 6.
4. **Serviço consultado**: backend próprio (`api.oktoplus.com.br`), que internamente fala com o programa. **CONFIRMADO** que é o backend; **NÃO DETERMINADO** o que o backend faz exatamente do lado dele.
5. **Endpoint usado pelo app**: família `/processar-programa-usuario/*`, `/usuario-programa/available`, `/meus-programas`, `/listar-programas`, `/config-programas`, `/saldo`, `/saldo-potencial` (ver seção 12).
6. **Método HTTP**: não determinável com certeza a partir das strings (o verbo é definido em código, não em string); pelos nomes (`listar`, `available`, `saldo`) e pelo padrão REST do axios/apisauce, GET para leitura e POST para ações de conexão/processamento é o **PROVÁVEL**.
7/8. **Parâmetros/headers enviados**: não extraídos com certeza do bytecode Hermes (strings de nomes de campos de JSON aparecem truncadas/concatenadas); `MFA`, código MFA e identificador do programa certamente fazem parte do payload de conexão (ver seção 6).
9. **Sessão**: token Oktoplus (ver seção 10), guardado via `react-native-keychain`.
10–12. **Retorno/interpretação/exibição do saldo**: via Redux (`GET_TODOS_PROGRAMAS_SUCCESS` etc.) → componentes de UI (`cardSaldoService`, `logoProgramaTable`, `logoPtsLine`).
13/14. **Armazenamento local / cache**: `AsyncStorage` (ver seção 15).
15. **Sincronização periódica**: **NÃO DETERMINADO automática**; há a ação explícita "Sincronize sua conta com a Oktoplus" (string literal), sugerindo sincronização **sob demanda** (botão/pull-to-refresh), não um job em background dedicado a saldo.

---

## 5. Smiles

- **Autenticação**: dentro do app Oktoplus, não em página oficial da Smiles via WebView (ver seção 7). PROVÁVEL.
- **Mecanismo**: backend próprio Oktoplus intermediando. CONFIRMADO (backend existe) / ALTAMENTE PROVÁVEL (faz login automatizado).
- **Endpoint/backend**: `api.oktoplus.com.br` (endpoint específico não identificável — não há string `/smiles/...`). NÃO DETERMINADO o path exato.
- **Request/Response/Parsing**: não recuperável do bytecode Hermes sem desmontagem completa. NÃO DETERMINADO.
- **Armazenamento**: Redux + AsyncStorage (genérico, não específico de Smiles).
- **Classes relevantes**: nenhuma classe/arquivo específico de "Smiles" foi encontrado — tratamento genérico por "programa" com ID. CONFIRMADO (ausência).
- **Nível de certeza geral**: PROVÁVEL (mecanismo genérico) / NÃO DETERMINADO (detalhes de payload).

## 6. LATAM Pass

Mesma estrutura e mesmas conclusões da seção 5. Único literal próprio encontrado: `LatamContainer` (nome de componente de UI), `promocao-latam` (asset). Nenhum endpoint, client-id ou header específico de LATAM foi localizado nas strings. PROVÁVEL / NÃO DETERMINADO nos detalhes.

## 7. Azul

Mesma estrutura. Literais: `promocao-azul`, `ProgramaFundoAzul`, `azul_interlin...` (provavelmente "azul_interline" — algo ligado a voos interline). Nenhum endpoint específico de Azul/TudoAzul encontrado. PROVÁVEL / NÃO DETERMINADO nos detalhes.

## 8. Livelo

Mesma estrutura. Único literal: fragmento de string `-livelo` dentro de uma mensagem de alerta de pontos a expirar. Nenhum endpoint específico encontrado. PROVÁVEL / NÃO DETERMINADO nos detalhes.

## 9. Outros programas

Nenhuma outra referência literal e isolada a Dotz, Esfera, ALL, ou programas de bancos (BB, Itaú, Bradesco, Caixa, Porto) foi localizada nas strings extraídas do bundle. Isso é esperado numa arquitetura **data-driven**: a lista completa de programas suportados provavelmente só existe no backend (`/config-programas`, `/listar-programas`), nunca hardcoded no cliente. NÃO DETERMINADO quais outros programas existem — dependeria de capturar a resposta real desses endpoints (análise dinâmica, não realizada por não haver conta de teste autorizada disponível neste momento).

---

## 10. Arquitetura de autenticação

- **Login no Oktoplus**: há suporte a login próprio ("LOGIN_OKTOPLUS", "RTLOGIN_OKTOPLUS", `BRLOGIN_OKTOPLUS_WITH_TOKEN`), Google (`react-native-google-signin`, `LOGIN_GOOGLE_*`), Facebook (`react-native-fbsdk-next`, `LOGIN_FACEBOOK_*`) e Apple (`@invertase/react-native-apple-authentication`, `ABORT_ERRO_LOGIN_APPLE_*`). Endpoints de app observados: `https://api.oktoplus.com.br/sso/loginApple`, `https://api.oktoplus.com.br/sso/logout`. **CONFIRMADO.**
- **MFA no login do Oktoplus**: ações Redux como `RTLOGIN_OKTOPLUS_MFA_FAIL`, `OverlayConexaoMFA...`, `modalMFAShowed`, `SET_VISUALIZADO_CONEXAO_PROGRAMA_MFA_OPTIONS` indicam fluxo de MFA tanto no login do Oktoplus quanto — crucialmente — **no momento de conectar um programa de fidelidade**.
- **Autenticação do usuário no PROGRAMA de fidelidade (ex.: Smiles)**: evidências textuais fortes e específicas:
  - `CONEXAO_PROGRAMA_ENVIA_CODIGO_MFA` — "o programa envia código MFA" (durante a conexão da conta do programa).
  - `conexaoProgramaSolicitarCodigoMFALoginOktoplus` — tela/overlay que solicita o código MFA enviado pelo programa.
  - `solicitar-mfa-opcao` — seleção de opção de recebimento do MFA (ex.: SMS x e-mail), típico de fluxos de login real do próprio programa (a Smiles e a LATAM possuem 2FA por e-mail/SMS em seus logins oficiais).
  - `/processar-programa-usuario/dados-recuperacao-senha`, `/processar-programa-usuario/validar-senha-atualizando` — endpoints que tratam senha do usuário **no contexto do programa** ("dados de recuperação de senha", "validar senha atualizando").
  - `AMA_CONEXAO_PROGRAMA_SOLICIT...` e `ECONNRESET_PROGRAMA_CONEXAO` (erro de conexão TCP durante a "conexão" do programa — nome de ação Redux de erro de rede especificamente para esse fluxo).

**Conclusão (ALTAMENTE PROVÁVEL):** para conectar um programa de fidelidade, o usuário informa, dentro do app Oktoplus, as credenciais reais daquele programa (login + senha, e opcionalmente um código MFA enviado pelo próprio programa por SMS/e-mail). Essas credenciais são enviadas ao **backend Oktoplus**, que realiza a autenticação junto ao programa (login automatizado/robô ou chamada a uma API não documentada que exige essas mesmas credenciais), incluindo o tratamento do desafio de MFA. Isso **não pode ser 100% confirmado sem análise dinâmica** (interceptação de tráfego com conta de teste), mas a convergência de evidências (nomes de ação, endpoints, textos de UI) é muito forte.

- **Sessão do Oktoplus**: token (string `auth-token` encontrada), persistido de forma segura via `react-native-keychain` (Android Keystore / Keychain do iOS). JWT provavelmente usado (`jwt-decode` presente nas dependências).
- **Sessão com o programa de fidelidade**: **NÃO DETERMINADO** se o Oktoplus mantém sessão/cookie do programa no backend por usuário (mais provável) ou refaz login a cada consulta.

---

## 11. Arquitetura de consulta de saldos

```
Usuário conecta um programa
  ↓
App envia credenciais do programa (login/senha [+ MFA]) para o backend Oktoplus
  (endpoint provável: /processar-programa-usuario/... )
  ↓
Backend Oktoplus autentica no programa de fidelidade (mecanismo não visível no app)
  ↓
Backend retorna status da conexão (SET_USUARIO_CONECTADO_SUCCESS/FAILURE)
  ↓
App consulta saldo via /saldo, /saldo-potencial, /usuario-programa/available,
  /meus-programas, GET_MEUS_PROGRAMAS_SUCCESS / GET_TODOS_PROGRAMAS_SUCCESS
  ↓
Resposta JSON → Redux store → AsyncStorage (cache) → UI (cardSaldoService, logoPtsLine)
```

Nenhuma chamada HTTP do app para domínios `smiles.com.br`, `latam.com`, `voeazul.com.br`, `tudoazul.com.br` ou `livelo.com.br` foi encontrada nas strings do bundle — forte indício de que o app **nunca fala diretamente** com os programas; tudo passa pelo backend Oktoplus.

---

## 12. APIs e endpoints encontrados

Domínios do próprio Oktoplus identificados no bundle:

| Subdomínio | Uso aparente |
|---|---|
| `api.oktoplus.com.br` | API principal (SSO, programas, saldo, transferências) |
| `bot-api.oktoplus.com.br` | **Achado relevante**: subdomínio separado chamado "bot-api" — nome fortemente sugestivo de um serviço de automação/robô, compatível com a hipótese de login automatizado nos programas de fidelidade. ALTAMENTE PROVÁVEL ligado à automação de conexão/consulta de programas; não foi possível confirmar quais rotas ele expõe. |
| `cdn.oktoplus.com.br` | Imagens estáticas (banners, telas de conclusão) |
| `www.oktoplus.com.br` | Páginas institucionais (política de privacidade, termos de uso) |

Paths/endpoints de aplicação (prefixo de domínio não capturado junto por estarem concatenados em runtime com uma base URL variável, mas os paths em si são literais confirmados no bundle):

| Path | Função provável |
|---|---|
| `/config-programas` | Configuração/lista de programas disponíveis |
| `/listar-programas` | Listagem de programas (origem e destino) |
| `/meus-programas` | Programas conectados pelo usuário |
| `/programas/categoria` | Categorias de programas |
| `/usuario-programa/available` | Disponibilidade de conexão por programa |
| `/processar-programa-usuario/dados-recuperacao-senha` | Dados para recuperação de senha do programa |
| `/processar-programa-usuario/processar-programasAtualizados` | Processamento assíncrono de atualização dos programas |
| `/processar-programa-usuario/validar-senha-atualizando` | Validação de senha durante atualização da conexão |
| `/programa-view-builder/login` | Montagem dinâmica da tela de login do programa |
| `/saldo` | Saldo |
| `/saldo-potencial` | Saldo potencial/estimado |
| `/transferencia-pontos/regras`, `/transferencia-pontos/regras/associado/listar` | Regras de transferência de pontos |
| `/historico-busca-passagem/contabilizacao/limitesTransferencia`, `/.../verificar-limites` | Limites de transferência |
| `/customer-success/alertas-pontos-expirar/...` | Alertas de pontos a expirar |
| `/sso/loginApple`, `/sso/logout` | SSO Oktoplus |

**Classificação**: CONFIRMADO que esses paths existem como literais no código do app; NÃO DETERMINADO o verbo HTTP exato, o schema de request/response e os headers para cada um, pois essas informações estão em lógica de código (bytecode Hermes), não em strings isoladas, e exigiriam um desmontador Hermes (ex.: `hbctool`/`hermes-dec`) ou análise dinâmica de tráfego — nenhum dos dois foi executado nesta etapa.

---

## 13. WebViews

- `react-native-webview` 11.25.0 está presente e é usado (`RNCWebViewManager` no `classes3.dex`).
- Strings encontradas: `CadastroRegrasWebView`, `regrasWebView`, `webViewProps`, e o padrão clássico de ponte JS↔WebView `window.ReactNativeWebView.postMessage(...)`.
- **Não há evidência de que o WebView carregue as páginas de login/saldo dos programas de fidelidade.** O uso identificado está associado a telas de **regras/termos** ("Cadastro Regras WebView"), isto é, conteúdo informativo (regulamentos de promoções, termos de transferência de pontos), e não a autenticação ou extração de dados externos.
- **Conclusão**: PROVÁVEL que o WebView seja usado apenas para exibir conteúdo institucional/regulatório, não para consultar ou autenticar nos programas de fidelidade. NÃO DETERMINADO com 100% de certeza, pois não houve análise dinâmica para confirmar todas as URLs carregadas em runtime.

---

## 14. Backend próprio / intermediário

**CONFIRMADO**: existe backend próprio, `api.oktoplus.com.br` (+ `bot-api.oktoplus.com.br`, `cdn.oktoplus.com.br`, `www.oktoplus.com.br`).

Arquitetura:
```
APP (React Native)
  ↓
BACKEND OKTOPLUS (api.oktoplus.com.br / bot-api.oktoplus.com.br)
  ↓
SMILES / LATAM / AZUL / LIVELO (mecanismo exato não visível do lado do app)
```

O nome `bot-api` é o indício mais forte encontrado nesta investigação de que a consulta aos programas **não é feita pelo app**, e sim por um serviço de automação do lado servidor — o que também explica por que o app precisa coletar e repassar MFA do usuário (o "robô" do backend está fazendo login como se fosse o usuário, e o MFA enviado pelo programa ao celular do usuário precisa ser digitado por ele e reenviado ao backend para completar esse login automatizado).

---

## 15. Armazenamento local

| Mecanismo | Uso | Evidência |
|---|---|---|
| `AsyncStorage` (chave-valor, não criptografado por padrão no Android) | Cache de estado Redux, dados de programas/saldo, preferências | `@react-native-async-storage/async-storage` 1.17.11, classe `AsyncStorageModule` |
| `react-native-keychain` (Android Keystore / iOS Keychain) | Armazenamento seguro de credenciais/token (`auth-token`) | `react-native-keychain` 8.1.1, classe `RNKeychainManager` |
| Redux store (em memória) | Estado corrente da sessão/telas | `redux`, `redux-saga`, ações `GET_*_SUCCESS` |
| `RoomDatabase`/`SQLiteOpenHelper` | Presentes no `.dex`, mas atribuíveis a bibliotecas de terceiros (Firebase, WorkManager etc.), **não** há evidência de um banco relacional próprio do Oktoplus para dados de milhas | Strings em `classes.dex`/`classes2.dex`/`classes3.dex` |

Não foi encontrado uso de `EncryptedSharedPreferences`/`androidx.security.crypto` — ou seja, o cache de saldo em `AsyncStorage` muito provavelmente **não é criptografado em repouso** pelo app (apenas dados de credencial/token, via Keychain, recebem tratamento seguro dedicado). NÃO DETERMINADO em certeza absoluta sem análise dinâmica do dispositivo.

---

## 16. Criptografia e proteção

| Mecanismo | Resultado |
|---|---|
| TLS Certificate Pinning | **INDÍCIO, não confirmado como ativo.** A classe `CertificatePinner` do OkHttp e `TrustManager`/`X509TrustManager` aparecem no `classes3.dex`, mas são classes padrão da própria biblioteca OkHttp/Android — presentes mesmo quando não configuradas. Nenhum pin (hash SHA-256 de certificado) foi localizado nas strings, e não há `network_security_config.xml` customizado referenciado no manifest. Portanto, **pinning ativo não foi confirmado**; é tecnicamente possível, mas sem evidência positiva. |
| Network Security Config | Não encontrado arquivo customizado — apenas os `res/xml/*` padrão de bibliotecas (ad services, billing, file provider). |
| Certificados embutidos | Nenhum arquivo `.pem`/`.cer`/`.p12` encontrado no pacote. |
| Android Keystore / EncryptedSharedPreferences | Keystore usado via `react-native-keychain` para token; `EncryptedSharedPreferences` não encontrado. |
| Obfuscação de endpoints | Não há obfuscação de strings de URL — os domínios e vários paths aparecem em texto claro no bytecode Hermes (facilmente extraíveis, como demonstrado nesta análise). O bytecode Hermes em si, porém, dificulta (mas não impede) a leitura do fluxo de código, pois exige um desmontador dedicado. |
| Credenciais/segredos encontrados | 1 segredo de baixo risco: `app_secret` do Microsoft AppCenter em `assets/appcenter-config.json`, mascarado: `18bf5***-****-****-****-***********f60`. É uma chave de telemetria/CodePush, não uma credencial de usuário nem chave de acesso a programas de fidelidade. |

---

## 17. Tratamento de erros

Ações Redux de erro localizadas (nomenclatura de "falha" por fluxo):

- `GET_MEUS_PROGRAMAS_FAILURE`, `GET_PROGRAMAS_FAILURE`, `GET_TODOS_PROGRAMAS_FAILURE`, `GET_PROGRAMAS_CATEGORIAS_FAILURE` — falha ao obter listas/saldo.
- `SET_USUARIO_CONECTADO_FAILURE` — falha ao conectar a conta do programa (ex.: senha incorreta).
- `RTLOGIN_OKTOPLUS_MFA_FAIL`, `LOGIN_OKTOPLUS_MFA_FAILED`/variações — falha especificamente no desafio de MFA.
- `ECONNRESET_PROGRAMA_CONEXAO` — erro de rede durante a conexão do programa.
- `URLOGIN_OKTOPLUS_FAILURE` — falha genérica de login.
- Textos de UI: "Loyalty Program Connection Failed", "Failed to check billing program availability", "mfaRequired".

**Conclusão (PROVÁVEL)**: o app distingue estados de erro específicos (senha incorreta / MFA requerido ou falhou / rede indisponível) e trata cada um com uma tela/overlay própria, mas **não há evidência textual de retry automático, renovação de token do programa, ou "manter último saldo conhecido"** como comportamento explícito — o padrão observado é "marcar como erro e permitir nova tentativa manual pelo usuário" (`SET_USUARIO_CONECTADO_FAILURE`, modais de MFA reenviável). NÃO DETERMINADO com certeza absoluta sem análise dinâmica.

---

## 18. Fluxo completo de consulta

```
Usuário
 ↓
Login no Oktoplus (SSO próprio / Google / Facebook / Apple)  →  api.oktoplus.com.br/sso/...
 ↓
Token armazenado via react-native-keychain
 ↓
Tela "Meus Programas" → GET /meus-programas, /listar-programas, /config-programas
 ↓
Usuário escolhe conectar um programa (ex.: Smiles)
 ↓
App solicita login/senha do programa dentro do próprio Oktoplus
 ↓
POST /processar-programa-usuario/... (credenciais do programa)
 ↓
Backend Oktoplus (api.oktoplus.com.br / bot-api.oktoplus.com.br)
 ↓
Backend autentica no programa — se necessário, programa envia MFA (SMS/e-mail)
 ↓
App exibe overlay "Conexão Programa MFA", usuário digita o código
 ↓
POST do código MFA ao backend → backend conclui a autenticação no programa
 ↓
SET_USUARIO_CONECTADO_SUCCESS
 ↓
App consulta /saldo, /saldo-potencial, /usuario-programa/available
 ↓
Backend responde com saldo (schema/response exato: NÃO DETERMINADO)
 ↓
GET_MEUS_PROGRAMAS_SUCCESS / GET_TODOS_PROGRAMAS_SUCCESS (Redux)
 ↓
Cache em AsyncStorage
 ↓
UI (card de saldo por programa)
```

---

## 19. Arquitetura de Providers/Adapters

**Não foi encontrada** uma arquitetura de interface explícita do tipo `LoyaltyProvider`/`MilesProvider`/`BalanceProvider` com implementações concretas por programa (`SmilesProvider`, `LatamProvider`, `AzulProvider`, `LiveloProvider`) dentro do app cliente. Isso é esperado, porque:

1. O código de negócio está em JavaScript compilado para bytecode Hermes — interfaces TypeScript são erasadas na compilação e não deixam rastro de nome de "interface" no bytecode (diferente de Kotlin/Java, onde o nome da interface persiste no `.dex`).
2. A consulta real a cada programa acontece no **backend**, não no cliente — logo, se existe um padrão `Provider`/`Adapter` por programa (o que seria uma boa prática), ele está implementado no **backend Oktoplus**, fora do alcance desta análise de APK.

O que o app faz é tratar "programa" como uma **entidade genérica orientada a dados** (ID, nome, logo, cor, regras, status de conexão), recebida do backend — não como um conjunto de classes especializadas por parceiro. Essa é uma arquitetura válida (e até recomendável) para o app cliente, mas o "provider" de fato — quem sabe como logar na Smiles vs. como logar na LATAM — mora no servidor.

**Classificação**: PROVÁVEL (do lado do app, é um modelo genérico por dados); NÃO DETERMINADO (do lado do backend, se existe ou não um padrão de adapters).

---

## 20. O que pode ser reproduzido no Trip Control

- O **modelo genérico de dados** (programa como entidade com ID, nome, logo, regras, status de conexão, saldo, data de atualização) — isso é 100% aplicável e recomendável, independente do mecanismo de obtenção do saldo.
- A **UX de card de saldo por programa**, tela "Meus Programas"/"Programas conectados", fluxo de "conectar conta".
- Uso de **cache local com data de última atualização** e botão de sincronização manual.
- Separação entre **status de conexão** (conectado/erro/aguardando MFA) e o **valor do saldo** em si — útil para UX de erro.

## 21. O que NÃO pode ou NÃO deve ser reproduzido

- **Login automatizado com as credenciais reais do usuário nos sites/apps dos programas de fidelidade.** Isso viola os Termos de Uso de praticamente todos esses programas (Smiles, LATAM Pass, TudoAzul, Livelo proíbem expressamente acesso automatizado/robôs às contas), expõe o Trip Control a risco legal e de segurança (armazenar/manipular senha de terceiros), e pode levar ao bloqueio da conta do usuário no programa.
- **Interceptação/automação de MFA de terceiros** — reenviar código MFA recebido pelo usuário para autenticação automatizada em nome dele é uma prática de alto risco (ainda que feita "com consentimento" do próprio usuário, tecnicamente é bypass de controle de segurança de um sistema de terceiros).
- Depender de uma **API privada não documentada** de cada programa (frágil, pode quebrar sem aviso, e tecnicamente está fora de um uso "autorizado" pela maioria desses programas).
- Reproduzir qualquer segredo, token ou chave encontrada no app do Oktoplus.

## 22. Viabilidade técnica por programa

| Programa | 🟢/🟡/🟠/🔴 | Motivo técnico |
|---|---|---|
| Smiles | 🔴 Não recomendado sem API oficial | Smiles não oferece API pública para consulta de saldo por terceiros; qualquer acesso dependeria de login automatizado (violação de ToS) ou de o próprio usuário consultar manualmente. |
| LATAM Pass | 🔴 Não recomendado sem API oficial | Mesmo cenário — sem API pública de saldo conhecida para integradores terceiros. |
| Azul/TudoAzul | 🔴 Não recomendado sem API oficial | Mesmo cenário. |
| Livelo | 🔴 Não recomendado sem API oficial | Mesmo cenário; Livelo também não expõe API pública de consulta de saldo para terceiros. |
| Qualquer programa | 🟡 Viável, mas exige backend/proxy, **somente se** o usuário fornecer manualmente o saldo, ou **se** existir parceria/API oficial formalizada com o programa | Sem um backend próprio (Cloud Run) e, principalmente, sem acordo comercial/API oficial do programa, não há caminho tecnicamente limpo e legal. |

**Nenhum programa foi classificado 🟢 (viável diretamente no Android)** porque não existe, para nenhum deles, uma API pública simples e oficial que o app possa chamar diretamente e com segurança a partir do dispositivo do usuário.

---

## 23. Arquitetura recomendada para futura implementação no Trip Control

Preservando integralmente a arquitetura atual do Trip Control (Kotlin, Compose, MVVM, Repository, Room, DataStore, Hilt, Coroutines, Navigation Compose, Cloud Run, Google Drive App Folder, autenticação Google, notificações locais):

```
UI (Compose)
  ↓
ViewModel
  ↓
LoyaltyRepository (Room + DataStore para cache local do saldo/última atualização)
  ↓
LoyaltyProvider (interface)
  ├── ManualEntryProvider   → usuário digita o saldo manualmente (sem automação) — RECOMENDADO para o 1º incremento
  ├── OfficialApiProvider   → quando/se um programa oferecer API/parceria oficial — via Cloud Run como proxy de credenciais e segredos
  └── (NÃO recomendado) ScrapingProvider / AutomatedLoginProvider → replicar o que o Oktoplus aparenta fazer
```

Essa arquitetura de `Provider` por programa **é justificada pela análise do Oktoplus** no sentido de que ele próprio trata "programa" como entidade genérica — mas o Trip Control deve implementar o *provider* real apenas para o caso de entrada manual e, no futuro, para APIs oficiais, nunca para login automatizado em nome do usuário.

- **Necessidade de servidor próprio**: sim, se algum dia houver qualquer integração que exija guardar segredo de API (Cloud Run já existente no projeto serve bem a esse papel).
- **Necessidade de WebView**: não é necessária para a função central de saldo; poderia servir apenas para abrir o site oficial do programa em uma aba/WebView para o usuário consultar e copiar o saldo manualmente.
- **Necessidade de automação de login**: não recomendada.
- **Implementação direta no Android**: viável e recomendada para a versão "manual" (usuário digita o saldo, Trip Control guarda histórico, data de atualização e lembra de atualizar).
- **Implementação em Cloud Run**: reservada para o dia em que houver API oficial/parceria com algum programa.

## 24. Conclusão

O Oktoplus **não é** um app nativo Android "puro": é um app **React Native** com bytecode Hermes, que delega toda a inteligência de conexão e consulta de saldo a um **backend próprio** (`api.oktoplus.com.br`, com um subdomínio `bot-api.oktoplus.com.br` cujo nome sugere automação/robô). O app cliente nunca se comunica diretamente com Smiles, LATAM, Azul ou Livelo; ele coleta credenciais e códigos de MFA do usuário e os envia ao backend, que presumivelmente realiza o login (automatizado) nesses programas em nome do usuário para obter o saldo — um mecanismo que, mesmo "funcionando", representa risco legal/de segurança e **não deve ser copiado** no Trip Control. O caminho recomendado para a área "Milhas e Pontos" do Trip Control é começar por entrada manual de saldo (preservando toda a stack atual do app) e evoluir para APIs oficiais caso/quando parcerias formais existam, nunca para automação de login em contas de terceiros.

---

## 25. Evidências (resumo consolidado)

| Conclusão | Evidência | Classificação |
|---|---|---|
| App é React Native + Hermes | magic bytes `C6 1F BC 03` em `assets/index.android.bundle`; `modules.json` com `react-native: 0.71.4` | CONFIRMADO |
| APK é base de um Android App Bundle | ausência de `lib/*.so`; presença de `res/xml/splits0.xml`; nome do arquivo | CONFIRMADO |
| Existe backend próprio Oktoplus | domínios `api.oktoplus.com.br`, `bot-api.oktoplus.com.br`, `cdn.oktoplus.com.br`, `www.oktoplus.com.br` em strings do bundle | CONFIRMADO |
| App nunca fala direto com Smiles/LATAM/Azul/Livelo | nenhuma string de domínio desses programas encontrada no bundle | ALTAMENTE PROVÁVEL |
| Login automatizado no programa via backend, com tratamento de MFA | strings `CONEXAO_PROGRAMA_ENVIA_CODIGO_MFA`, `conexaoProgramaSolicitarCodigoMFALoginOktoplus`, `/processar-programa-usuario/validar-senha-atualizando`, `/processar-programa-usuario/dados-recuperacao-senha` | ALTAMENTE PROVÁVEL |
| Endpoints de leitura de saldo/programas | strings `/saldo`, `/saldo-potencial`, `/meus-programas`, `/listar-programas`, `/config-programas`, `/usuario-programa/available` | CONFIRMADO (existência do path) / NÃO DETERMINADO (schema completo) |
| WebView não é o mecanismo de consulta de saldo | uso de WebView restrito a strings `CadastroRegrasWebView`/`regrasWebView` | PROVÁVEL |
| Sem TLS pinning configurado de forma visível | classes padrão do OkHttp presentes, sem pins nem `network_security_config.xml` customizado | INDÍCIO (ausência) |
| Token de sessão guardado de forma segura | `react-native-keychain`, classe `RNKeychainManager`, string `auth-token` | CONFIRMADO |
| Cache de dados (saldo/listas) em AsyncStorage, não criptografado | `AsyncStorageModule`, ausência de `EncryptedSharedPreferences` | PROVÁVEL |
| Nenhum "Provider" por programa no app cliente | ausência de classes/strings `SmilesProvider`, `LatamProvider` etc.; tratamento genérico por ID vindo do backend | PROVÁVEL |
| Segredo de baixo risco (AppCenter) | `assets/appcenter-config.json` → `app_secret` mascarado `18bf5***-****-****-****-***********f60` | CONFIRMADO |

---

## 26. Mapa final da descoberta

| Programa | Método | Consulta direta/Backend | Autenticação | Endpoint | Armazenamento | Viabilidade Trip Control | Confiança |
|---|---|---|---|---|---|---|---|
| Smiles | Login automatizado (provável) via backend | Backend (`api.oktoplus.com.br`/`bot-api.oktoplus.com.br`) | Login/senha do programa + MFA, informados no app Oktoplus | `/processar-programa-usuario/*`, `/saldo`, `/meus-programas` (genéricos, não específicos por programa) | Redux + AsyncStorage (cache); token via Keychain | 🔴 Não recomendado replicar automação | ALTAMENTE PROVÁVEL |
| LATAM Pass | idem | idem | idem | idem | idem | 🔴 | ALTAMENTE PROVÁVEL |
| Azul/TudoAzul | idem | idem | idem | idem | idem | 🔴 | ALTAMENTE PROVÁVEL |
| Livelo | idem | idem | idem | idem | idem | 🔴 | ALTAMENTE PROVÁVEL |
| Outros (Dotz, Esfera, bancos) | NÃO DETERMINADO | NÃO DETERMINADO | NÃO DETERMINADO | NÃO DETERMINADO | NÃO DETERMINADO | 🔴 | NÃO DETERMINADO |

---

## Limitações desta investigação

- Não foi realizada **análise dinâmica** (interceptação de tráfego HTTPS em execução real do app) porque isso exigiria autenticação com credenciais reais de terceiros ou contas de teste não disponíveis — fora do escopo autorizado sem essas credenciais. Todos os endpoints "em uso" descritos são inferidos de strings estáticas presentes no bundle, não de uma captura de tráfego real.
- O código de negócio está em **bytecode Hermes**, que não foi desmontado por completo (exigiria uma ferramenta dedicada como `hbctool`/`hermes-dec`/`hasmin`, não disponível neste ambiente); a extração feita foi de **strings literais** do bundle, suficiente para mapear endpoints, nomes de ações e arquitetura geral, mas insuficiente para reconstruir o corpo exato das requisições/respostas HTTP.
- Os três arquivos `classes*.dex` (camada nativa Kotlin/Java) foram inspecionados apenas por presença de classes/strings relevantes (OkHttp, Keychain, WebView, Sentry etc.), não decompilados integralmente, pois a lógica de negócio de milhas não reside ali.

## Arquivos temporários utilizados

- `C:\Users\Daniel\AppData\Local\Temp\claude\apkex\` — conteúdo do APK extraído (zip).
- `C:\Users\Daniel\AppData\Local\Temp\claude\badging.txt` — saída do `aapt2 dump badging`.
- `C:\Users\Daniel\AppData\Local\Temp\claude\toplevel.txt` — listagem de conteúdo do APK.
- `C:\Users\Daniel\AppData\Local\Temp\claude\urls_found.txt` — URLs extraídas dos `.dex`/recursos.
- `C:\Users\Daniel\AppData\Local\Temp\claude\bundle_strings.txt` — strings extraídas do bundle Hermes (`index.android.bundle`).
- `C:\Users\Daniel\AppData\Local\Temp\claude\extract_urls.py`, `extract_strings.py` — scripts Python usados na extração.
- `C:\Users\Daniel\AppData\Local\Temp\claude\piplog.txt` — log de instalação do pacote `androguard` (instalado, mas não chegou a ser necessário para o resultado final).

Nenhum arquivo do projeto Trip Control foi alterado. O APK original não foi modificado.
