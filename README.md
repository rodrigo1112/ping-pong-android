# Neon Pong — Beta 4.0.0

**Edición 100% nativa en Kotlin para Android** (`com.arcade.pingpong`), sin WebView ni Capacitor, diseñada para partidas rápidas y adictivas a **60 FPS constantes** con audio procedural en tiempo real, cero anuncios y funcionamiento **100% offline**.

![Plataforma](https://img.shields.io/badge/Android-minSdk%2024%20%7C%20targetSdk%2036-3DDC84?style=flat-square)
![Lenguaje](https://img.shields.io/badge/Kotlin-100%25%20Nativo-7F52FF?style=flat-square)
![Versión](https://img.shields.io/badge/Versión-Beta%204.0.0-22D3EE?style=flat-square)
![Offline](https://img.shields.io/badge/Offline-100%25%20Sin%20Internet-F59E0B?style=flat-square)

---

## Novedades de Beta 4.0.0

- **3 Modos de Juego enfocados (sin Modo Torneo):** **1 Jugador** (con 24 rivales Cyborg aleatorios), **2 Jugadores** multitáctil local y **Supervivencia vs `MACHINE`**. Las arenas clásicas (`Retro Portátil 89`, `Fuego vs. Hielo` y `Metrópolis Volt`) ahora se desbloquean directamente en la Tienda.
- **Arena exclusiva de Supervivencia — `Núcleo Máquina`:** Cancha blindada con franjas industriales de peligro, reactor central y pista musical propia de 148 BPM, reservada únicamente para el duelo contra **`MACHINE`** (no comprable).
- **17 Arenas con 17 pistas musicales procedurales únicas:** Se suman **6 arenas nuevas** (`Glaciar Ártico`, `Laboratorio Tóxico`, `Nebulosa Cósmica`, `Circuito Arcade 84`, `Eclipse Carmesí` y `Horizonte Cuántico`) + `Núcleo Máquina`, cada una con arte vectorial offscreen original y su propia música sintetizada.
- **El doble de Estelas (16 en total):** 8 estelas nuevas pre-cacheadas en Bitmap (`Brasa Volcánica`, `Pétalos Cerezo`, `Aros Holográficos`, `Pulso Binario`, `Fulgor Carmesí`, `Vacío Estelar`, `Flujo Arcoíris` y `Estrella Cuántica`).
- **14 Orbes de Poder (+6 tácticos):** Se agregan `Furia Instantánea`, `Cámara Lenta`, `Bola Fantasma`, `Salto Cuántico`, `Zig-Zag Caótico` y `Drenaje de Poder`, activables por modo con Guía interactiva `[!]`.
- **120 Misiones exigentes en 12 rangos:** Pasan a **12 misiones activas por tanda** (de `BÁSICA` a `MÍTICA`) con objetivos calibrados para partidas reales y escalado **+45% por Nivel de Tanda**.
- **Modo ADMIN en Ajustes:** Botón dedicado para activar/desactivar al instante el acceso total a las **16 Arenas** y **16 Estelas** de la tienda (al desactivarlo se restauran tus ítems desbloqueados normalmente).

---

## Modos de Juego

| Modo | Descripción | Rival | Arena |
| :--- | :--- | :--- | :--- |
| **1 Jugador** *(Principal)* | Partido a 7 puntos en dificultad **Fácil**, **Normal** o **Difícil** con selector rápido de arena y orbes configurables. | **24 Cyborgs aleatorios** (`KRON-07`, `BYTE-89`, `PYRO-X9`, `OMEGA-V1`, `VEX-09`, `NYX-77`, etc.) | Arena equipada (16 disponibles) |
| **2 Jugadores** | Duelo local a 7 puntos en el mismo teléfono con **multitouch independiente** por mitad de pantalla. | Jugador 2 (`J2`) | Arena equipada (16 disponibles) |
| **Supervivencia** | Resistí la mayor racha de golpes posible; **`MACHINE`** sube de nivel y acelera cada 5 golpes. | **`MACHINE`** (IA evolutiva por nivel) | **`Núcleo Máquina`** *(Exclusiva, no comprable)* |

---

## Mecánicas Principales

- **Control táctil de precisión:** En **1 Jugador** y **Supervivencia** el control responde en toda la **mitad izquierda de la pantalla** (incluyendo el margen oscuro lateral para no tapar la paleta y evitar toques accidentales con la mano derecha). En **2 Jugadores** ambas mitades responden en simultáneo.
- **Smash, Barra de Poder y Pelota Furiosa:**
  - Empujá la paleta hacia adelante, deslizá rápido o impactá con los bordes para ejecutar un **SMASH** con efecto curvo (`+34%` Barra de Poder).
  - Con **3 Smash (100%)**, el siguiente impacto desata la **Pelota Furiosa** a velocidad extrema con estela incandescente, *hit-stop*, *screen shake* y vibración háptica nativa.
- **14 Orbes de Poder** *(activables por modo + Guía `[!]`)*:
  - `+` **Paleta Gigante** · `◆` **Escudo Trasero** · `⚡` **Sobrecarga** · `−` **Rival Encogido** · `❄` **Hielo Rival** · `»` **Bola Turbo** · `◎` **Curva Fantasma** · `◈` **Orbe Dorado**
  - `★` **Furia Instantánea** · `◷` **Cámara Lenta** · `◇` **Bola Fantasma** · `⇄` **Salto Cuántico** · `✺` **Zig-Zag Caótico** · `▼` **Drenaje de Poder**

---

## Catálogo de Contenido (100% Original y Libre de Copyright)

### 17 Arenas y 17 Pistas Musicales Procedurales

| # | Arena | Precio | Estilo visual y musical |
| :-: | :--- | :-: | :--- |
| 1 | **Neón Clásico** | Gratis | Fondo nocturno cian/magenta · Synthwave 116 BPM |
| 2 | **Retro Portátil 89** | `500 ◈` | Monocromo verde oliva 8-bit · Chiptune 134 BPM |
| 3 | **Atardecer Synth** | `650 ◈` | Sol dorado retro y horizonte coral · Chillwave 108 BPM |
| 4 | **Glaciar Ártico** | `850 ◈` | Hexágonos escarchados polares · Cristales 118 BPM |
| 5 | **Fuego vs. Hielo** | `950 ◈` | Cancha dividida volcánica y glacial · Duelo 128 BPM |
| 6 | **Pulso Esmeralda** | `1000 ◈` | Terminal fósforo verde digital · Pulso 132 BPM |
| 7 | **Laboratorio Tóxico** | `1250 ◈` | Panales bio-ácidos lima y violeta · Groove 136 BPM |
| 8 | **Abismo Oceánico** | `1450 ◈` | Profundidad turquesa bioluminiscente · Sonar 102 BPM |
| 9 | **Metrópolis Volt** | `1600 ◈` | Violeta nocturno y amarillo eléctrico · Volt 142 BPM |
| 10 | **Nebulosa Cósmica** | `1750 ◈` | Estrellas y órbitas galácticas · Cósmico 110 BPM |
| 11 | **Cráter Solar** | `2000 ◈` | Obsidiana volcánica y anillos de magma · Magma 138 BPM |
| 12 | **Circuito Arcade 84** | `2400 ◈` | Cabina CRT azul, rojo y oro · Arcade 144 BPM |
| 13 | **Jardín Zen** | `2800 ◈` | Crepúsculo índigo y pétalos cerezo · Zen 112 BPM |
| 14 | **Eclipse Carmesí** | `3400 ◈` | Luna oscura con corona escarlata · Dramático 130 BPM |
| 15 | **Palacio Dorado** | `4000 ◈` | Ébano elegante con líneas de oro · Real 124 BPM |
| 16 | **Horizonte Cuántico** | `5000 ◈` | Ondas cuánticas turquesa y ultravioleta · Progresivo 140 BPM |
| ★ | **Núcleo Máquina** | *Exclusiva* | Reactor blindado con franjas de peligro · Industrial 148 BPM *(solo Supervivencia)* |

### 16 Estelas de Pelota
`Estela Clásica (0 ◈)` · `Prisma Neón (350 ◈)` · `Brasa Volcánica (450 ◈)` · `Cubos 8-Bit (550 ◈)` · `Pétalos Cerezo (700 ◈)` · `Cristal Helado (800 ◈)` · `Aros Holográficos (950 ◈)` · `Ácido Neón (1150 ◈)` · `Pulso Binario (1300 ◈)` · `Polvo Dorado (1600 ◈)` · `Fulgor Carmesí (1800 ◈)` · `Plasma Violeta (2200 ◈)` · `Vacío Estelar (2500 ◈)` · `Eclipse Solar (3200 ◈)` · `Flujo Arcoíris (3600 ◈)` · `Estrella Cuántica (4800 ◈)`

### Progresión
- **120 Misiones Progresivas:** 12 activas por tanda en 12 rangos (`BÁSICA` → `MÍTICA`), con Cofre de recompensa y tandas infinitas que escalan un **+45%** por Nivel de Tanda.
- **14 Trofeos y Récords:** Seguimiento persistente de victorias, mejor racha, máximo peloteo, súper golpes, orbes, smashes, misiones completadas y récord contra `MACHINE`.
- **Modo ADMIN:** Accesible desde **Ajustes → Modo ADMIN (Skins y Estelas)** para probar al instante las 16 Arenas y 16 Estelas.

---

## Arquitectura Técnica

```text
app/src/main/java/com/arcade/pingpong/
├── MainActivity.kt              # Pantalla inmersiva, cutout/notch, háptica nativa y despacho táctil global
├── model/GameModels.kt          # Catálogo (17 arenas, 16 estelas, 14 orbes, 120 misiones, 24 Cyborgs, 17 pistas)
├── engine/PongEngine.kt         # Física de pelota, IA adaptativa, Smash/Furia, 14 orbes, economía y Modo ADMIN
├── render/
│   ├── PongSurfaceView.kt       # Hilo dedicado 60 FPS (System.nanoTime), cero GC en drawFrame y multitouch real
│   └── SkinAssetCache.kt        # Pre-renderizado offscreen de 17 canchas, paletas neón y 16 estelas (sin BlurMaskFilter)
├── audio/ProceduralAudioEngine.kt # Sintetizador PCM 16-bit 22050 Hz en AudioTrack (16 voces SFX + 17 temas musicales)
├── data/GameStorage.kt          # Persistencia 100% offline sobre SharedPreferences
└── ui/
    ├── OverlayController.kt     # HUD alineado y pantallas nativas temáticas adaptables a cada arena
    └── NeonViews.kt             # Componentes gráficos vectoriales nativos
```

---

## Compilación y Pruebas

```bash
# Compilar APK Debug (Beta 4.0.0) y correr toda la suite de tests unitarios
JAVA_HOME=/home/hogar/Android/jdk-21 ANDROID_HOME=/home/hogar/Android/Sdk ./gradlew assembleDebug testDebugUnitTest
```

- **APK generada:** `app/build/outputs/apk/debug/NeonPong-Beta-4.0.0-debug.apk`
- **Política de Privacidad:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md)
- **Guía de publicación Play Store:** [PLAY_STORE_GUIDE.md](PLAY_STORE_GUIDE.md)
