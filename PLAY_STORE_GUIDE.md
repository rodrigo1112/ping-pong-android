# Guía para publicar en Google Play Store (Kotlin Nativo)

Esta guía resume todo lo técnico y editorial que ya está listo en el proyecto nativo en Kotlin (`Beta 4.0.0`) y los pasos finales para publicar desde **Google Play Console**.

---

## 1. Antes del primer envío

1. **ID de paquete único (`applicationId`):**
   - Google Play exige un ID único a nivel mundial que **no se puede cambiar** después de subir la primera versión.
   - Actualmente es `com.arcade.pingpong` en `app/build.gradle.kts` (`applicationId` y `namespace`).
2. **Nombre en la ficha de Play Store (Marcas registradas):**
   - Todo el código, los 24 rivales Cyborg, las 17 arenas y las 16 estelas son **100% originales y libres de marcas registradas**.
   - En la ficha pública conviene usar un título distintivo (por ejemplo **"Neon Rally: Tenis de Mesa Arcade"** o **"Neon Paddle Arena"**) para evitar conflictos con marcas genéricas.

---

## 2. Generar tu clave de firma (Keystore) — solo la primera vez

```bash
JAVA_HOME=/home/hogar/Android/jdk-21 /home/hogar/Android/jdk-21/bin/keytool -genkey -v \
  -keystore upload-keystore.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Creá `keystore.properties` en la raíz del proyecto (ignorado por `.gitignore`):

```properties
storeFile=upload-keystore.jks
storePassword=TU_CLAVE_STORE
keyAlias=upload
keyPassword=TU_CLAVE_KEY
```

---

## 3. Compilar el Android App Bundle (`.aab`) para Play Store

Ya está configurado R8 con `isMinifyEnabled = true` e `isShrinkResources = true` en `app/build.gradle.kts`:

```bash
JAVA_HOME=/home/hogar/Android/jdk-21 ANDROID_HOME=/home/hogar/Android/Sdk ./gradlew bundleRelease
```

El bundle firmado quedará en:
`app/build/outputs/bundle/release/NeonPong-Beta-4.0.0-release.aab`

---

## 4. Formularios de Google Play Console (Respuestas recomendadas)

- **Política de Privacidad:** Publicá `PRIVACY_POLICY.md` mediante GitHub Pages o su URL pública.
- **Seguridad de los datos (Data Safety):** *¿Recopila o comparte datos?* → **No**.
- **Anuncios:** **No contiene anuncios**.
- **Compras dentro de la app (IAP):** **No** (todas las arenas y estelas se desbloquean gratis con Créditos del juego).
- **Clasificación de contenido (IARC):** Apto para todo público (**PEGI 3 / Everyone**).
- **Target SDK / Min SDK:** **API 36** / **API 24**.

---

## 5. Recursos gráficos para la ficha

- **Ícono de alta resolución (`512 × 512 px`):** listo en `play_store_icon_512.png`.
- **Gráfico de funciones (Feature Graphic):** `1024 × 500 px` PNG/JPG.
- **Capturas de pantalla horizontales (`16:9` o `16:10`):**
  1. Menú principal con botón **1 Jugador**, **2 Jugadores**, **Supervivencia** y perfil XP.
  2. Duelo 1J contra un Cyborg con **Pelota Furiosa** y **Orbes de Poder**.
  3. Modo **Supervivencia vs `MACHINE`** en la arena exclusiva **`Núcleo Máquina`**.
  4. **Tienda / Skins** (16 Arenas y 16 Estelas) y **Misiones Progresivas** (120 en catálogo).

---

## 6. Textos sugeridos para la ficha (Español)

- **Descripción breve (máx. 80 caracteres):**
  `Ping Pong neón 60 FPS: 1J vs Cyborgs, 2J multitáctil, 14 orbes y 17 arenas.`
- **Descripción completa:**
  - Partidas rápidas e intensas 100% sin internet y sin anuncios.
  - **3 Modos de Juego:** 1 Jugador contra 24 Cyborgs aleatorios, 2 Jugadores local multitáctil y Supervivencia contra **MACHINE** en la arena exclusiva **Núcleo Máquina**.
  - **Smash, Barra de Poder y Pelota Furiosa** con efectos visuales a 60 FPS y vibración háptica.
  - **14 Orbes de Poder activables en cada modo** con guía integrada `[!]`.
  - **16 Arenas + 1 exclusiva** (cada una con música procedural propia), **16 Estelas**, **120 Misiones escalables** y **14 Trofeos**.
