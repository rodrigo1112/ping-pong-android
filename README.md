# Neon Pong (Android — v2.0.0 Edición Play Store)

Versión móvil arcade para Android empaquetada con **Capacitor**, HTML5 Canvas y Web Audio API, diseñada para partidas adictivas de 2 minutos, **100% offline y sin anuncios**.

## Características principales
- **Modo Torneo (4 rondas):** *Cuartos de Final*, *Semifinal*, *Final* y *Gran Campeón* a 5 puntos con IA progresiva, canchas alternadas y guardado automático.
- **Partida Rápida, 2 Jugadores (multitáctil) y Supervivencia / Récord:** jugá solo contra la IA (Fácil/Normal/Difícil), contra un amigo en el mismo teléfono con multitáctil independiente o buscá tu racha máxima contra una IA que acelera cada 5 golpes.
- **Smash, Barra de Poder y Pelota Furiosa:** 3 golpes Smash (empujar adelante, deslizar rápido o bordes) cargan la Barra al 100% y desatan la **Pelota Furiosa** a velocidad extrema con resplandor concéntrico sin `shadowBlur`, hit-stop, ondas de choque y vibración háptica.
- **Orbes de Poder en cancha (activables en Ajustes):** *Paleta Gigante*, *Escudo Trasero*, *+50% Poder* y *Rival Encogido*.
- **Retención diaria (100% offline):** **Misiones Diarias** rotativas con **Cofre Diario** y racha de días, **Monedas Neón**, **Niveles/Rangos XP** y **8 Trofeos desbloqueables** con notificaciones flotantes.
- **6 Arenas originales y 4 Estelas desbloqueables:** *Neón Clásico*, *Retro Portátil 89*, *Fuego vs. Hielo*, *Cyberpunk 2099*, *Atardecer Synth* y *Matriz Esmeralda*, cada una con **música procedural propia (Web Audio API)** y controles independientes de Música y SFX.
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

El APK generado quedará en `android/app/build/outputs/apk/debug/ping-pong-v2.0.0-debug.apk`.
