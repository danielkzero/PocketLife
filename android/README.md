# Android — PocketLife

Projeto nativo inicial. `app` contém a Activity e a interface Compose; `engine` é uma biblioteca Kotlin sem dependência de APIs Android.

Os sprites ficam na pasta `../sprites` na raiz do projeto e são empacotados diretamente como assets Android. `nascimento/birth_00.png` também é sincronizado pelo Gradle para o ícone do app.

## Requisitos

- JDK 21
- Android SDK com Platform 36 e Build Tools 36.0.0

## Build e teste no Windows

Na pasta `android/`, execute individualmente:

```powershell
.\gradlew.bat --version
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
adb devices -l
.\gradlew.bat installDebug
```

O applicationId `com.danikzero.pocketlife` é provisório. F0 não solicita permissões.
