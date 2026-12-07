# PocketLife — Fundação 0.1
Para você, uma caminhada. Para ele, uma aventura.

Pacote de planejamento, não aplicativo compilável. Android nativo, Kotlin, Compose, Canvas, Room; backend Laravel posterior. Nome e applicationId `com.danikzero.pocketlife` provisórios.

## Começar no Windows
Extraia o conteúdo na raiz `C:\Projetos\PocketLife`. Abra a pasta no VS Code. Execute individualmente `git init`, `java -version`, `adb devices -l`, `android --version`. Ambiente informado: JDK 21, SDK 36, build-tools 36.0.0, dispositivo autorizado. Não reinstale sem necessidade.

No Codex, use o prompt de `START_CODEX.md`. A primeira tarefa deve criar o projeto Gradle dentro de android/, com wrapper oficial, versões compatíveis fixadas e teste de instalação. Depois, a partir de android/: `.\gradlew.bat assembleDebug`, `.\gradlew.bat testDebugUnitTest`, `.\gradlew.bat installDebug` (substitua o separador pelo caminho Windows normal, conforme comandos em START_CODEX).

## Leitura
AGENTS.md → docs/GDD.md → docs/ROADMAP.md → documento da fase. A matriz de requisitos e os critérios de aceite estão no roadmap. Valores de balanceamento são hipóteses, não promessas. Não há código Android ou backend neste pacote.
