# Backup — Pacote de ícones "2026_01"

Pacote de ícones que esteve ativo no app (`app/src/main/res/mipmap-*`) desde 20/08/2026 até ser substituído em 17/10/2026 pelo pacote "2026_02" (ver `CHANGELOG.md`/`HANDOFF.md`).

Origem: `Dados/Icones/Pacote de ícones 2026_01.zip` (mesmo conteúdo já extraído anteriormente em `Dados/Icones/novoicone/`).

## O que há aqui

Cópia exata dos 14 arquivos que estavam em `app/src/main/res/mipmap-*` imediatamente antes da substituição — mesmos nomes, mesmas dimensões, mesmo conteúdo:

- `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml` — definições do ícone adaptativo (inalteradas pela troca de pacote; preservadas aqui só por completude)
- `mipmap-{hdpi,mdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png`, `ic_launcher_round.png` — ícone legado/composto por densidade
- `mipmap-xxxhdpi/ic_launcher_background.png`, `ic_launcher_foreground.png`, `ic_launcher_monochrome.png` — as 3 camadas do ícone adaptativo (432×432), únicas na resolução mais alta

## Esta pasta NÃO é compilada

`app/icon_backups/` está fora de `app/src/` — nenhum source set do Gradle (`main`, `test`, `androidTest`) a referencia, então o AAPT nunca a processa. Ela sobrevive normalmente a `./gradlew clean` (não é `app/build/`) e a qualquer build normal do app.

## Como restaurar este pacote (reversão futura)

Copiar cada arquivo PNG/XML desta pasta para o caminho correspondente dentro de `app/src/main/res/`, sobrescrevendo os arquivos do pacote então ativo — por exemplo:

```
cp app/icon_backups/pacote_2026_01_ativo_ate_2026-10-17/mipmap-xxxhdpi/*.png app/src/main/res/mipmap-xxxhdpi/
```

Repetir para cada uma das 6 subpastas acima. Nenhuma referência de código (`AndroidManifest.xml`, `@mipmap/ic_launcher*`) precisa mudar — a reversão é só a troca dos arquivos binários.
