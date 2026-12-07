# Primeiro prompt para o Codex
Leia AGENTS.md, README.md, docs/ARCHITECTURE.md, docs/ROADMAP.md e docs/TESTING.md. Execute somente fase F0. Inspecione ambiente existente. Consulte documentação oficial para escolher versões fixas de AGP, Gradle, Kotlin e Compose compatíveis com JDK 21 e API 36. Crie em android/ um projeto nativo mínimo com Gradle Wrapper oficial, applicationId provisório com.danikzero.pocketlife, minSdk 29, compileSdk/targetSdk 36, uma Activity Compose com tela PocketLife e teste unitário simples. Não peça permissões ainda. Configure .gitignore, version catalog, README de build. Execute build e testes; se dispositivo conectado, instale debug e inicie a Activity. Informe resultados verificáveis; não avance a F1.

## Comandos após existir wrapper
```powershell
cd C:\Projetos\PocketLife\android
.\gradlew.bat --version
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
adb devices -l
.\gradlew.bat installDebug
```
Execute um comando por vez. Se houver falha, preserve a mensagem completa e corrija a causa antes de avançar.
