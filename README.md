# Neon Pong — Beta 3.0.0 (Edición 100% Nativa Kotlin para Android)

Versión **100% nativa en Kotlin** de Neon Pong (`com.arcade.pingpong`), sin WebView ni Capacitor, optimizada térmicamente para celulares Android (minSdk 24 · targetSdk 36).

## Novedades Beta 3.0.0
- **Motor 100% nativo en Kotlin (`SurfaceView` 60 FPS + `AudioTrack` PCM):** Cero WebView, cero Capacitor, cero `BlurMaskFilter`, cero asignaciones de memoria en el ciclo de dibujo y 10 pistas musicales procedurales originales.
- **Control táctil refinado:** En modo **1 Jugador** responde en toda la mitad izquierda de la pantalla (incluyendo el margen lateral para no tapar la paleta y sin interferencia de la mano derecha); en **2 Jugadores** multitáctil real en ambas mitades.
- **Logo adaptativo moderno:** Ícono vectorial adaptativo con soporte para círculo, cuadrado, squircle y tema monocromático **Material You** (Android 13–16), más PNGs exactos para Android 7.x.
- **Sistema de Misiones Progresivas Escalables:** 6 misiones activas (de `BÁSICA` a `ÉLITE`, pool de 28 desafíos) con tandas infinitas que suben un +40% su exigencia al avanzar de nivel.
- **Economía reequilibrada:** Progresión más desafiante para desbloquear las 10 arenas y 8 estelas de la tienda.

## Características principales
- **4 Modos de Juego:** Modo Torneo (4 rondas escaladas), Partida Rápida (Fácil / Normal / Difícil + selector rápido de arena), 2 Jugadores local y Supervivencia (récord con aceleración de IA cada 5 golpes).
- **Smash, Barra de Poder (+34%) y Pelota Furiosa:** Con 3 golpes Smash llenás la barra al 100% y el siguiente tiro desata la Pelota Furiosa con estela incandescente, *hit-stop*, *screen shake* y vibración háptica nativa (`Vibrator` / `VibrationEffect`).
- **Contenido y Progresión (`SharedPreferences`):** 10 arenas originales libres de marcas registradas, 8 estelas, 8 Orbes de Poder activables por modo con Guía `[!]`, 28 misiones escalables (6 activas + Cofre), 10 rangos XP y 12 trofeos.

## Compilación local
```bash
JAVA_HOME=/home/hogar/Android/jdk-21 ANDROID_HOME=/home/hogar/Android/Sdk ./gradlew assembleDebug
```
APK generado: `app/build/outputs/apk/debug/NeonPong-Beta-3.0.0-debug.apk`.
