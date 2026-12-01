# Neon Pong (Android — v2.1.0 Edición Play Store)

Versión móvil arcade para Android empaquetada con **Capacitor**, HTML5 Canvas y Web Audio API, diseñada para partidas adictivas de 2 minutos, **100% offline y sin anuncios**.

## Características principales
- **Modo Torneo (4 rondas):** *Cuartos de Final*, *Semifinal*, *Final* y *Gran Campeón* a 5 puntos con IA progresiva, canchas alternadas y guardado automático.
- **Partida Rápida, 2 Jugadores (multitáctil) y Supervivencia / Récord:** jugá solo contra la IA (Fácil/Normal/Difícil), contra un amigo en el mismo teléfono con multitáctil independiente o buscá tu racha máxima contra una IA que acelera cada 5 golpes.
- **Smash, Barra de Poder y Pelota Furiosa:** 3 golpes Smash (empujar adelante, deslizar rápido o bordes) cargan la Barra al 100% y desatan la **Pelota Furiosa** a velocidad extrema con resplandor concéntrico sin `shadowBlur`, hit-stop, ondas de choque y vibración háptica.
- **8 Orbes de Poder activables por modo + Guía `[!]`:** *Paleta Gigante*, *Escudo Trasero*, *Sobrecarga (+50%)*, *Rival Encogido*, *Hielo Rival*, *Bola Turbo*, *Curva Fantasma* y *Orbe Dorado*. Activá o desactivá los orbes de forma independiente en Torneo, Partida Rápida, 2 Jugadores y Supervivencia.
- **Retención diaria (100% offline):** **4 Misiones Diarias** rotativas (de un pool de 16) con **Cofre Diario** escalable por racha, **Monedas Neón**, **10 Rangos XP (NV. 1–50+ con +50 ◈ por subida de nivel)** y **12 Trofeos desbloqueables**.
- **10 Arenas originales y 8 Estelas desbloqueables (100% libres de copyright):** *Neón Clásico*, *Retro Portátil 89*, *Fuego vs. Hielo*, *Metrópolis Volt*, *Atardecer Synth*, *Pulso Esmeralda*, *Abismo Oceánico*, *Cráter Solar*, *Jardín Zen* y *Palacio Dorado*, cada una con **música procedural propia (Web Audio API)** y controles independientes de Música y SFX.
- **Listo para Google Play:** soporte nativo del botón **Atrás** de Android, tutorial de bienvenida, panel de **Ajustes y Privacidad**, `PRIVACY_POLICY.md`, configuración de `.aab` firmado con R8 y guía completa en [PLAY_STORE_GUIDE.md](PLAY_STORE_GUIDE.md).

## Compilación local
Requisitos: Node.js, JDK 21 y Android SDK (API 36).

```bash
npm install
npx cap sync android
cd android
# APK de prueba:
JAVA_HOME=/home/hogar/Android/jdk-21 ANDROID_HOME=/home/hogar/Android/Sdk ./gradlew assembleDebug
# App Bundle (.aab) para Play Store:
JAVA_HOME=/home/hogar/Android/jdk-21 ANDROID_HOME=/home/hogar/Android/Sdk ./gradlew bundleRelease
```

El APK generado quedará en `android/app/build/outputs/apk/debug/ping-pong-v2.1.0-debug.apk`.
