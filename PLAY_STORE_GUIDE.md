# Guía para publicar en Google Play Store

Esta guía resume todo lo técnico y editorial que ya está listo en el proyecto y los pasos finales que tenés que hacer con tu cuenta de **Google Play Console**.

---

## 1. Antes del primer envío (¡Muy importante!)

1. **ID de paquete único (`applicationId`):**
   - Google Play exige un ID único a nivel mundial que **no se puede cambiar nunca** después de subir la primera versión.
   - Actualmente es `com.arcade.pingpong`. Si Google Play indica que ya existe, cambialo a algo único tuyo (por ejemplo `com.tuapellido.neonrally`) en:
     - `capacitor.config.ts` (`appId`)
     - `android/app/build.gradle` (`applicationId` y `namespace`)
     - `android/app/src/main/res/values/strings.xml` (`package_name`)
     - Luego ejecutá `npx cap sync android`.
2. **Nombre en la ficha de Play Store (Marcas registradas):**
   - El código y las 10 arenas están 100% libres de marcas comerciales.
   - En la ficha pública de Play Store conviene usar un título distintivo (por ejemplo **"Neon Rally: Tenis de Mesa Arcade"** o **"Neon Paddle Arena"**) para evitar posibles reclamos automáticos por la palabra genérica *"Pong"*.

---

## 2. Generar tu clave de firma (Keystore) — solo la primera vez

Ejecutá esto en tu máquina (guardá el archivo `.jks` y las contraseñas en un lugar seguro; si los perdés no podrás actualizar la app):

```bash
JAVA_HOME=/home/hogar/Android/jdk-21 /home/hogar/Android/jdk-21/bin/keytool -genkey -v \
  -keystore android/upload-keystore.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Luego creá el archivo `android/keystore.properties` (ya está en `.gitignore`, nunca se sube a GitHub):

```properties
storeFile=../upload-keystore.jks
storePassword=TU_CLAVE_STORE
keyAlias=upload
keyPassword=TU_CLAVE_KEY
```

---

## 3. Compilar el Android App Bundle (`.aab`) para Play Store

Google Play exige formato **`.aab`** firmado en modo release (ya configurado con R8 `minifyEnabled true` y `shrinkResources true`):

```bash
npx cap sync android
cd android
JAVA_HOME=/home/hogar/Android/jdk-21 ANDROID_HOME=/home/hogar/Android/Sdk ./gradlew bundleRelease
```

El archivo listo para subir a Play Console quedará en:
`android/app/build/outputs/bundle/release/ping-pong-v2.1.0-release.aab`

---

## 4. Formularios de Google Play Console (Respuestas recomendadas)

- **Política de Privacidad:** Publicá `PRIVACY_POLICY.md` con GitHub Pages o usá la URL pública de GitHub.
- **Seguridad de los datos (Data Safety):**
  - *¿Tu app recopila o comparte algún tipo de dato de usuario?* → **No**.
- **Anuncios:** **No contiene anuncios**.
- **Compras dentro de la app (IAP):** **No** (todas las skins y estelas se desbloquean jugando gratis con Monedas Neón).
- **Clasificación de contenido (IARC):** Apto para todo público (**PEGI 3 / Everyone**).
- **Acceso a la app:** Toda la funcionalidad es accesible sin login ni cuenta.
- **Target SDK:** API **36** (cumple los requisitos vigentes de Google Play).

---

## 5. Recursos gráficos necesarios para la ficha

- **Ícono de alta resolución:** `512 × 512 px` PNG (podés exportarlo directo desde `assets/logo.svg`).
- **Gráfico de funciones (Feature Graphic):** `1024 × 500 px` PNG/JPG.
- **Capturas de pantalla:** Al menos 4 capturas horizontales (`16:9` o `16:10`) mostrando:
  1. Menú principal con Modo Torneo y perfil XP.
  2. Partido en **Fuego vs. Hielo** con **Pelota Furiosa** y Barra de Poder.
  3. Cancha **Retro Portátil 89** o **Metrópolis Volt** con Orbes de Poder.
  4. Pantalla de **Tienda / Skins (10 Arenas y 8 Estelas)** y **Trofeos y Récords**.

---

## 6. Textos sugeridos para la ficha (Español)

- **Descripción breve (máx. 80 caracteres):**
  `Tenis de mesa arcade: Torneo, 2J multitáctil, Pelota Furiosa, 8 orbes y 10 arenas.`
- **Descripción completa:**
  - Partidas rápidas de 2 minutos ideales para jugar de a ratos, 100% sin internet y sin anuncios.
  - **Modo Torneo de 4 rondas** con IA evolutiva y canchas desbloqueables.
  - **Remate (Smash), Barra de Poder y Pelota Furiosa** con efectos visuales y vibración háptica.
  - **8 Orbes de Poder activables en cada modo** (Paleta Gigante, Escudo Trasero, Sobrecarga, Rival Encogido, Hielo Rival, Bola Turbo, Curva Fantasma y Orbe Dorado).
  - **2 Jugadores en el mismo teléfono** con control multitáctil independiente.
  - **Modo Supervivencia**, **Misiones Diarias con racha**, **Tienda de 10 Arenas y 8 Estelas** (gratis con monedas del juego), **12 Trofeos** y **música procedural única por cancha**.
