# Android — PocketLife

Projeto nativo inicial. `app` contém a Activity e a interface Compose; `engine` é uma biblioteca Kotlin sem dependência de APIs Android.

## Requisitos

- JDK 21
- Android SDK com Platform 36 e Build Tools 36.0.0

## Build e teste no Windows

Na pasta `android/`, execute individualmente:

```powershell
.\gradlew.bat --version
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
adb devices -l
.\gradlew.bat installDebug
```

O applicationId `com.danikzero.pocketlife` é provisório. F0 não solicita permissões.
