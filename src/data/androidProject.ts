import buildGradleKts from '../../android/app/build.gradle.kts?raw';
import rootBuildGradleKts from '../../android/build.gradle.kts?raw';
import settingsGradleKts from '../../android/settings.gradle.kts?raw';
import gradleProperties from '../../android/gradle.properties?raw';
import manifestXml from '../../android/app/src/main/AndroidManifest.xml?raw';
import filePathsXml from '../../android/app/src/main/res/xml/file_paths.xml?raw';
import gameModelsKt from '../../android/app/src/main/java/com/arcadehub/app/data/GameModels.kt?raw';
import prefsRepoKt from '../../android/app/src/main/java/com/arcadehub/app/data/PreferencesRepository.kt?raw';
import installedGamesKt from '../../android/app/src/main/java/com/arcadehub/app/data/InstalledGamesManager.kt?raw';
import pdfExporterKt from '../../android/app/src/main/java/com/arcadehub/app/export/PdfCatalogExporter.kt?raw';
import whatsAppHelperKt from '../../android/app/src/main/java/com/arcadehub/app/export/WhatsAppShareHelper.kt?raw';
import appUpdaterKt from '../../android/app/src/main/java/com/arcadehub/app/updater/AppUpdater.kt?raw';
import viewModelKt from '../../android/app/src/main/java/com/arcadehub/app/ui/ArcadeHubViewModel.kt?raw';
import arcadeHubAppKt from '../../android/app/src/main/java/com/arcadehub/app/ui/ArcadeHubApp.kt?raw';
import mainActivityKt from '../../android/app/src/main/java/com/arcadehub/app/MainActivity.kt?raw';
import themeKt from '../../android/app/src/main/java/com/arcadehub/app/ui/theme/Theme.kt?raw';
import readmeMd from '../../android/README.md?raw';

export interface AndroidProjectFile {
  id: string;
  path: string;
  label: string;
  group: 'Gradle y Manifiesto' | 'Datos y PackageManager' | 'Exportación PDF y WhatsApp' | 'Auto-Actualizador' | 'UI Jetpack Compose';
  summary: string;
  content: string;
}

export const ANDROID_PROJECT_FILES: AndroidProjectFile[] = [
  {
    id: 'app-build-gradle',
    path: 'android/app/build.gradle.kts',
    label: 'app/build.gradle.kts',
    group: 'Gradle y Manifiesto',
    summary:
      'Resuelve APP_VERSION_NAME, APP_VERSION_CODE, APP_RELEASE_URL y APP_UPDATE_TOKEN desde env/propiedades y firma debug y release con app/debug.keystore.',
    content: buildGradleKts,
  },
  {
    id: 'manifest',
    path: 'android/app/src/main/AndroidManifest.xml',
    label: 'AndroidManifest.xml',
    group: 'Gradle y Manifiesto',
    summary:
      'Incluye <queries> para PackageManager y WhatsApp en Android 11+, REQUEST_INSTALL_PACKAGES y FileProvider.',
    content: manifestXml,
  },
  {
    id: 'file-paths',
    path: 'android/app/src/main/res/xml/file_paths.xml',
    label: 'res/xml/file_paths.xml',
    group: 'Gradle y Manifiesto',
    summary: 'Rutas seguras para compartir PDFs y abrir APKs descargados con FileProvider.',
    content: filePathsXml,
  },
  {
    id: 'gradle-props',
    path: 'android/gradle.properties',
    label: 'gradle.properties',
    group: 'Gradle y Manifiesto',
    summary: 'Valores de respaldo por defecto para compilar localmente sin variables de entorno.',
    content: gradleProperties,
  },
  {
    id: 'root-gradle',
    path: 'android/build.gradle.kts',
    label: 'build.gradle.kts',
    group: 'Gradle y Manifiesto',
    summary: 'Configuración de plugins Kotlin 2.0 y Compose Compiler.',
    content: rootBuildGradleKts,
  },
  {
    id: 'settings-gradle',
    path: 'android/settings.gradle.kts',
    label: 'settings.gradle.kts',
    group: 'Gradle y Manifiesto',
    summary: 'Definición de repositorios y módulo :app.',
    content: settingsGradleKts,
  },
  {
    id: 'readme',
    path: 'android/README.md',
    label: 'README.md',
    group: 'Gradle y Manifiesto',
    summary: 'Comando keytool para debug.keystore y compilación con variables de entorno.',
    content: readmeMd,
  },
  {
    id: 'installed-games',
    path: 'android/app/src/main/java/com/arcadehub/app/data/InstalledGamesManager.kt',
    label: 'InstalledGamesManager.kt',
    group: 'Datos y PackageManager',
    summary: 'Detección automática de juegos instalados con PackageManager, categorización e inicio directo.',
    content: installedGamesKt,
  },
  {
    id: 'prefs-repo',
    path: 'android/app/src/main/java/com/arcadehub/app/data/PreferencesRepository.kt',
    label: 'PreferencesRepository.kt',
    group: 'Datos y PackageManager',
    summary: 'Persistencia local 100% Offline-First con DataStore para favoritos, ocultos, categorías y tiempos.',
    content: prefsRepoKt,
  },
  {
    id: 'game-models',
    path: 'android/app/src/main/java/com/arcadehub/app/data/GameModels.kt',
    label: 'GameModels.kt',
    group: 'Datos y PackageManager',
    summary: 'Modelos de categorías, modo cuadrícula/carrusel, tema y estado persistido.',
    content: gameModelsKt,
  },
  {
    id: 'pdf-exporter',
    path: 'android/app/src/main/java/com/arcadehub/app/export/PdfCatalogExporter.kt',
    label: 'PdfCatalogExporter.kt',
    group: 'Exportación PDF y WhatsApp',
    summary: 'Genera el catálogo y estadísticas de juego en PDF A4 usando android.graphics.pdf.PdfDocument.',
    content: pdfExporterKt,
  },
  {
    id: 'whatsapp-helper',
    path: 'android/app/src/main/java/com/arcadehub/app/export/WhatsAppShareHelper.kt',
    label: 'WhatsAppShareHelper.kt',
    group: 'Exportación PDF y WhatsApp',
    summary: 'Formatea números móviles de Argentina con prefijo 549 y comparte el PDF por WhatsApp vía FileProvider.',
    content: whatsAppHelperKt,
  },
  {
    id: 'app-updater',
    path: 'android/app/src/main/java/com/arcadehub/app/updater/AppUpdater.kt',
    label: 'AppUpdater.kt',
    group: 'Auto-Actualizador',
    summary:
      'Consulta GitHub Releases con Accept y User-Agent fijos, Authorization condicional, compara tag_name sin "v", descarga APK e instala vía FileProvider.',
    content: appUpdaterKt,
  },
  {
    id: 'compose-app',
    path: 'android/app/src/main/java/com/arcadehub/app/ui/ArcadeHubApp.kt',
    label: 'ArcadeHubApp.kt',
    group: 'UI Jetpack Compose',
    summary: 'Interfaz Material 3 con cuadrícula/carrusel, búsqueda, favoritos, solo juegos y diálogos de PDF/actualización.',
    content: arcadeHubAppKt,
  },
  {
    id: 'view-model',
    path: 'android/app/src/main/java/com/arcadehub/app/ui/ArcadeHubViewModel.kt',
    label: 'ArcadeHubViewModel.kt',
    group: 'UI Jetpack Compose',
    summary: 'Coordina PackageManager, DataStore, exportación PDF/WhatsApp y el ciclo de actualización.',
    content: viewModelKt,
  },
  {
    id: 'main-activity',
    path: 'android/app/src/main/java/com/arcadehub/app/MainActivity.kt',
    label: 'MainActivity.kt',
    group: 'UI Jetpack Compose',
    summary: 'Punto de entrada Edge-to-Edge con tema adaptable claro/oscuro.',
    content: mainActivityKt,
  },
  {
    id: 'theme',
    path: 'android/app/src/main/java/com/arcadehub/app/ui/theme/Theme.kt',
    label: 'Theme.kt',
    group: 'UI Jetpack Compose',
    summary: 'Paleta Material 3 consola en modo oscuro y claro.',
    content: themeKt,
  },
];
