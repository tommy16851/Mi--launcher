# Mi Launcher v3 — como la foto: noche de luna, Ciudad de México

Launcher hecho desde cero para una NVIDIA Shield TV Pro: fondo nocturno
de luna, montañas y lago (`fondo_noche.jpg`), barra superior con
Inicio / Apps / Juegos / Biblioteca, clima de Ciudad de México con
pronóstico de 3 días, fila de apps liquid glass con reflejo y
"Continuar viendo". Nada de anuncios, recomendaciones ni telemetría.

## Qué hace en v2

- Se pone como pantalla de inicio (Home) de la Shield.
- Arriba: saludo según la hora ("Buenas noches, Tomas"), fecha en español
  y hora grande, más una píldora de clima: temperatura, ciudad y condición.
- Hero en grande: la app que tienes enfocada se ve con su icono y su nombre,
  con transición suave al moverte.
- **Favoritas:** Netflix, YouTube, Disney+, Prime Video, Spotify, Max y
  Apple TV, en tarjetas grandes. Solo salen las que tengas instaladas.
- **Todas las apps:** el resto, incluidas las de sideload, más Ajustes al final.
- Tarjetas liquid glass: fondo blanco translúcido, borde fino, brillo y
  sombra al enfocar. Al enfocar, la tarjeta crece a 1.12x con animación
  de resorte (no un salto brusco).
- Clima gratis con Open-Meteo, sin API key y sin cuenta. Se actualiza
  cada 30 minutos. Si no hay internet, sale "··· Tijuana" y el resto sigue.

## Cambiar tu ciudad (solo 3 líneas)

Todo el diseño vive en un solo archivo, para editarlo fácil en Code on the Go:

`app/src/main/java/com/tomas/milauncher/MainActivity.kt`

Arriba del todo están:

```kotlin
private const val CITY_NAME = "Ciudad de México"
private const val CITY_LAT = 19.4326
private const val CITY_LON = -99.1332
```

Cambia el nombre y las coordenadas por tu ciudad. Busca en Google
"tu ciudad latitud longitud" y pon esos dos números.

## Stack

- Kotlin + Jetpack Compose for TV (`androidx.tv:tv-material:1.0.0`,
  `androidx.tv:tv-foundation:1.0.0-alpha11`)
- AGP 8.5.2, Kotlin 1.9.24, Gradle 8.7, Java 17
- `compileSdk 35`, `minSdk 21`, `targetSdk 34`
- Paquete: `com.tomas.milauncher`
- Sin dependencias nuevas en v2: el clima usa `HttpURLConnection` y
  `org.json`, que ya vienen en Android.

## Cómo compilarlo sin PC (gratis) — ruta recomendada

1. Crea un repo **público** en GitHub llamado `mi-launcher` y sube todo
   este proyecto (el contenido del ZIP, no el ZIP).
2. GitHub Actions compila solo en cada push (ver `.github/workflows/build.yml`)
   y deja el APK en **Actions → run → Artifacts → apk**.
3. Descarga el APK en el celular y pásalo a la Shield con **Send Files to TV**.
4. En la Shield, abre el APK con un explorador de archivos e instálalo
   (permite "instalar apps desconocidas" para ese explorador).
5. Ponlo como launcher predeterminado. Si la Shield no te deja elegirlo,
   desactiva el launcher original por ADB desde el celular, **después** de
   tener este instalado:
   `adb shell pm disable-user --user 0 com.google.android.tvlauncher`

Es una compilación **debug**: para uso personal no necesita firma ni keystore.
Descarga el APK pronto: los artefactos de Actions expiran (normalmente a los
90 días).

## Cómo editarlo en Code on the Go (desde el S21+)

Code on the Go es el sucesor de AndroidIDE: un IDE que compila apps
Android en el propio celular, sin PC.

1. Descomprime el ZIP en el celular.
2. En Code on the Go: abre el proyecto y elige la carpeta `mi-launcher`.
3. Edita solo `MainActivity.kt` — ahí está todo: ciudad, favoritas,
   tamaños y colores.
4. Para compilar, tienes dos opciones:
   - **La segura:** sube los cambios a GitHub y deja que GitHub Actions
     compile el APK (la ruta de arriba). Es la que ya está probada para
     este proyecto.
   - **En el celular:** usa Build/Run en Code on the Go. La primera vez
     descarga el SDK y tarda más; si te pide una versión de SDK distinta,
     no la cambies a ciegas, dime qué te pide y lo ajustamos.

## Archivos importantes

- `app/src/main/java/com/tomas/milauncher/MainActivity.kt` — toda la interfaz,
  el clima, las favoritas y las animaciones.
- `app/src/main/AndroidManifest.xml` — el intent `HOME` que lo convierte en
  launcher, `QUERY_ALL_PACKAGES` para ver todas las apps, e `INTERNET`
  para el clima.
- `app/build.gradle.kts` — dependencias y versiones.
- `.github/workflows/build.yml` — compilación automática del APK.
