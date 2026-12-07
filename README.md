# PocketLife — Fundação 0.1
Para você, uma caminhada. Para ele, uma aventura.

Aplicativo Android nativo em Kotlin, Compose e Room, com engine Kotlin puro; backend Laravel permanece para fase futura. Nome e applicationId `com.danikzero.pocketlife` são provisórios. F0 e F1 concluídas; F2 implementada, com arraste do overlay validado e toque externo/fallback ainda pendentes; F3 implementada em código, com validações instrumentadas/de aparelho pendentes; F4 em andamento com casa, jardim, oficina, talentos e grade de habitat prototipada. Sprites do ovo, filhote e emoções são mantidos em `sprites/`.

## Começar no Windows
Extraia o conteúdo na raiz `C:\Projetos\PocketLife`. Abra a pasta no VS Code. Execute individualmente `git init`, `java -version`, `adb devices -l`, `android --version`. Ambiente informado: JDK 21, SDK 36, build-tools 36.0.0, dispositivo autorizado. Não reinstale sem necessidade.

O projeto Gradle fica em `android/`, com wrapper oficial e versões fixadas. A partir dessa pasta, execute individualmente:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest # dispositivo/emulador conectado
.\gradlew.bat installDebug
```

## Leitura
AGENTS.md → docs/GDD.md → docs/ROADMAP.md → documento relevante da fase. A matriz de requisitos e os critérios de aceite estão no roadmap. Valores de balanceamento são hipóteses, não promessas. Não implemente fases futuras sem autorização.
