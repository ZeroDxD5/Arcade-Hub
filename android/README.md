# Arcade Hub — Android Nativo (Kotlin + Jetpack Compose)

Arquitectura **Opción A**: 100% Offline-First, sin cuentas, sin backend externo ni bases de datos en la nube. Persistencia local mediante **DataStore Preferences**.

## Keystore compartido (actualización encima sin desinstalar)

Antes de compilar `debug` o `release`, generá `app/debug.keystore` una única vez y mantenelo entre builds:

```bash
keytool -genkey -v \
  -keystore android/app/debug.keystore \
  -storepass android \
  -alias androiddebugkey \
  -keypass android \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=ArcadeHub,C=AR"
```

## Compilar con variables de entorno

```bash
export APP_VERSION_NAME="1.2.0"
export APP_VERSION_CODE="12"
export APP_RELEASE_URL="https://api.github.com/repos/TU_USUARIO/TU_REPO/releases/latest"
export APP_UPDATE_TOKEN="" # Dejar vacío en repos públicos

cd android
./gradlew assembleRelease
```

## Reglas del Auto-Actualizador (`AppUpdater.kt`)

- Envía siempre `Accept: application/vnd.github+json` y `User-Agent: ArcadeHub-Android`.
- Agrega `Authorization: Bearer <token>` **solo** si `BuildConfig.APP_UPDATE_TOKEN` no está vacío.
- Compara `tag_name` (quitando `"v"`) contra `BuildConfig.APP_VERSION_NAME`.
- Descarga el `.apk` desde `assets[0].browser_download_url` e inicia instalación mediante `FileProvider`.
