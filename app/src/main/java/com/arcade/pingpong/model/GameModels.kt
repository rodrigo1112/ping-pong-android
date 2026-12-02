package com.arcade.pingpong.model

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow

object GameConstants {
    const val W = 960f
    const val H = 600f
    const val PADDLE_W = 14f
    const val PADDLE_H = 100f
    const val PADDLE_BIG_H = 142f
    const val PADDLE_SMALL_H = 72f
    const val PADDLE_MARGIN = 28f
    const val BALL_R = 8f

    const val QUICK_WIN_SCORE = 7

    const val BALL_START_SPEED = 430f
    const val BALL_MAX_SPEED = 1150f
    const val BALL_SPEEDUP = 1.06f
    const val MAX_BOUNCE_ANGLE = (PI * 0.3).toFloat()
    const val PLAYER_SPEED = 640f
    const val PLAYER_POINTER_SPEED = 2400f
    const val COUNTDOWN_TIME = 3f
    const val SURVIVAL_RESERVE_COUNTDOWN = 2f

    // Smash, Barra de Poder y Súper Golpe (Pelota Furiosa)
    const val MAX_LUNGE_X = 24f
    const val SMASH_FORWARD_SPEED = 230f
    const val SMASH_FORWARD_DISP = 16f
    const val SMASH_FORWARD_WINDOW = 0.18f
    const val SMASH_SWIPE_SPEED = 740f
    const val SMASH_SWIPE_DIST = 26f
    const val SMASH_SWIPE_WINDOW = 0.14f
    const val SMASH_PADDLE_VY = 360f
    const val SMASH_EDGE_REL = 0.68f
    const val SMASH_SPEED_MULT = 1.26f
    const val SMASH_MIN_SPEED = 720f
    const val SMASH_MAX_SPEED = 1320f
    const val SMASH_CURVE_BASE = 265f
    const val SMASH_CURVE_COMBO = 325f
    const val SMASH_EMBER_INTERVAL = 0.032f

    const val POWER_PER_SMASH = 34f
    const val FURIOUS_SPEED_MULT = 1.72f
    const val FURIOUS_MIN_SPEED = 1380f
    const val FURIOUS_MAX_SPEED = 1660f
    const val FURIOUS_CURVE_ACCEL = 165f
    const val FURIOUS_EMBER_INTERVAL = 0.016f
    const val SERVE_MAX_ANGLE = 0.30f

    // Supervivencia, Orbes y Misiones
    const val SURVIVAL_HITS_PER_LEVEL = 5
    const val ORB_RADIUS = 18f
    const val ORB_SPAWN_MIN = 6.0f
    const val ORB_SPAWN_MAX = 9.5f
    const val ORB_BIG_DURATION = 7.5f
    const val ORB_SHRINK_DURATION = 6.5f
    const val ORB_FREEZE_DURATION = 4.5f
    const val ORB_GHOST_DURATION = 3.2f
    const val ORB_ZIGZAG_DURATION = 3.5f
    const val ORB_SIPHON_FREEZE_DURATION = 3.5f
    const val DAILY_MISSION_COUNT = 12

    // Límites de rendimiento y pools fijos (cero GC en bucle)
    const val MAX_FPS = 60
    const val FRAME_PERIOD_NS = 1_000_000_000L / MAX_FPS
    const val MAX_PARTICLES = 72
    const val TRAIL_LENGTH = 14
    const val MAX_CALLOUTS = 4
    const val MAX_RINGS = 8

    const val COLOR_IDX_PLAYER: Byte = 0
    const val COLOR_IDX_AI: Byte = 1
    const val COLOR_IDX_ACCENT: Byte = 2
    const val COLOR_IDX_SMASH_ORANGE: Byte = 3
    const val COLOR_IDX_SMASH_RED: Byte = 4

    fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun xpForLevel(level: Int): Int = 160 + max(0, level - 1) * 75

    fun getRankTitle(level: Int): String = when {
        level >= 42 -> "Leyenda Suprema"
        level >= 33 -> "Gran Maestro"
        level >= 26 -> "Élite Galáctica"
        level >= 20 -> "As de la Mesa"
        level >= 15 -> "Maestro Neón"
        level >= 11 -> "Veterano"
        level >= 8 -> "Competidor"
        level >= 5 -> "Aficionado"
        level >= 3 -> "Aprendiz"
        else -> "Novato"
    }
}

enum class GameMode(val key: String) {
    VS_AI("vs-ai"),
    TWO_P("2p"),
    SURVIVAL("survival");

    companion object {
        fun fromKey(key: String?): GameMode = entries.find { it.key == key } ?: VS_AI
    }
}

enum class GameState {
    MENU,
    ONBOARDING,
    QUICKPLAY,
    SETUP_2P,
    SETUP_SURVIVAL,
    ORBS_GUIDE,
    MISSIONS,
    SKINS,
    TROPHIES,
    SETTINGS,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAMEOVER
}

data class AiConfig(
    var maxSpeed: Float,
    var accel: Float,
    var reaction: Float,
    var error: Float,
    var edgeAim: Float,
    var wallAnticipation: Float,
    var mistakeChance: Float
)

enum class Difficulty(val key: String, val label: String, val ai: AiConfig) {
    EASY(
        "easy", "FÁCIL",
        AiConfig(300f, 1800f, 0.34f, 80f, 0.0f, 0.30f, 0.10f)
    ),
    NORMAL(
        "normal", "NORMAL",
        AiConfig(430f, 2800f, 0.20f, 46f, 0.35f, 0.75f, 0.08f)
    ),
    HARD(
        "hard", "DIFÍCIL",
        AiConfig(570f, 4200f, 0.10f, 24f, 0.70f, 1.00f, 0.05f)
    );

    companion object {
        fun fromKey(key: String?): Difficulty = entries.find { it.key == key } ?: NORMAL
    }
}

data class SkinTheme(
    val id: String,
    val name: String,
    val arenaTitle: String,
    val price: Int,
    val unlockHint: String,
    val styleDesc: String,
    val pixelated: Boolean,
    // Colores UI
    val bgColor: Int,
    val panelColor: Int,
    val cardBgColor: Int,
    val accent1: Int,
    val accent1Bright: Int,
    val accent2: Int,
    val accent2Bright: Int,
    val accent3: Int,
    val textColor: Int,
    val textDark: Int,
    val mutedColor: Int,
    val stageBorder: Int,
    val previewStart: Int,
    val previewMid: Int,
    val previewEnd: Int,
    // Colores de Canvas
    val playerColor: Int,
    val aiColor: Int,
    val ballColor: Int,
    val ballGlowInner: Int,
    val ballGlowMid: Int,
    val ballGlowOuter: Int,
    val trailInner: Int,
    val trailMid: Int,
    val digitFill: Int,
    val digitStrokeOuter: Int,
    val digitStrokeMid: Int,
    val digitStrokeInner: Int,
    val serveText: Int,
    val calloutStroke: Int,
    val particles: IntArray,
    val exclusive: Boolean = false
)

data class BallTrailDef(
    val id: String,
    val name: String,
    val price: Int,
    val desc: String,
    val previewStart: Int,
    val previewMid: Int,
    val previewEnd: Int
)

data class OrbDef(
    val type: String,
    val symbol: String,
    val color: Int,
    val name: String,
    val label: String,
    val desc: String
)

data class TrophyDef(
    val id: String,
    val name: String,
    val desc: String,
    val icon: String,
    val metric: String,
    val target: Int
)

data class MissionTemplate(
    val id: String,
    val metric: String,
    val titlePattern: String,
    val target: Int,
    val reward: Int,
    val difficultyRank: Int, // 1..6 (Básica -> Élite)
    val isPeak: Boolean = false,
    val maxScaledTarget: Int = 9999
)

data class DailyMission(
    val id: String,
    val metric: String,
    val title: String,
    val target: Int,
    val reward: Int,
    val difficultyRank: Int,
    val isPeak: Boolean,
    var progress: Int = 0,
    var done: Boolean = false
)

data class DailyState(
    var date: String,
    val missions: MutableList<DailyMission>,
    var bonusClaimed: Boolean,
    var tier: Int = 1,
    var wave: Int = 1
)

data class PlayerRecords(
    var totalWins: Int = 0,
    var totalHardWins: Int = 0,
    var currentWinStreak: Int = 0,
    var bestWinStreak: Int = 0,
    var maxRally: Int = 0,
    var totalSuperShots: Int = 0,
    var totalSmashes: Int = 0,
    var totalOrbs: Int = 0
)

data class PlayerProfile(
    var coins: Int = 0,
    var xp: Int = 0,
    var level: Int = 1,
    var dailyStreak: Int = 0,
    var lastCompletedDay: String = "",
    var missionTier: Int = 1,
    var totalMissionsCompleted: Int = 0
)

data class AppSettings(
    var haptics: Boolean = true,
    var musicMuted: Boolean = false,
    var sfxMuted: Boolean = false,
    var adminMode: Boolean = false,
    val powerUpsByMode: MutableMap<GameMode, Boolean> = mutableMapOf(
        GameMode.VS_AI to true,
        GameMode.TWO_P to true,
        GameMode.SURVIVAL to false
    )
)

enum class WaveType {
    SINE, SQUARE, TRIANGLE, SAWTOOTH
}

data class MusicTrackDef(
    val id: String,
    val bpm: Int,
    val leadType: WaveType,
    val bassType: WaveType,
    val leadFilterHz: Float,
    val bassFilterHz: Float,
    val leadVol: Float,
    val bassVol: Float,
    val leadGate: Float,
    val bassGate: Float,
    val lead: IntArray,
    val bass: IntArray
)

object GameCatalog {
    const val SURVIVAL_SKIN_ID = "survival_core"
    const val SURVIVAL_RIVAL_NAME = "MACHINE"

    // 24 nombres originales tipo cyborg para rivales aleatorios en modo 1 Jugador
    val CYBORG_RIVALS: List<String> = listOf(
        "KRON-07", "BYTE-89", "PYRO-X9", "OMEGA-V1",
        "AXON-4", "VEX-09", "NYX-77", "KAI-300", "ZETA-8",
        "PULSE-X", "CYRA-12", "ORION-6", "HELIX-9", "NOVA-55",
        "DRONE-K", "VOLT-42", "AERO-11", "NEXUS-3", "TITAN-0",
        "ECHO-88", "SOLAR-7", "CRYO-21", "SYNTH-19", "VORTEX-2"
    )

    val LEGACY_SKIN_MAP: Map<String, String> = mapOf(
        "cyber2099" to "voltcity",
        "matrixgrid" to "codegrid"
    )

    // 16 arenas coleccionables en Tienda (ordenadas de gratis a 5000 ◈). "survival_core" es exclusiva de Supervivencia y no se compra.
    val SKIN_ORDER: List<String> = listOf(
        "neon", "retro89", "synthsunset", "glacier",
        "fireice", "codegrid", "toxic", "abyss",
        "voltcity", "nebula", "volcano", "arcade84",
        "sakura", "bloodmoon", "royal", "quantum"
    )

    val SKINS: Map<String, SkinTheme> = linkedMapOf(
        "neon" to SkinTheme(
            id = "neon", name = "Neón Clásico", arenaTitle = "Arena Neón", price = 0,
            unlockHint = "Desbloqueada desde el inicio",
            styleDesc = "Fondo nocturno con líneas cian y magenta", pixelated = false,
            bgColor = 0xFF0B0F19.toInt(), panelColor = 0xEB080C16.toInt(), cardBgColor = 0xC20F172A.toInt(),
            accent1 = 0xFF22D3EE.toInt(), accent1Bright = 0xFF67E8F9.toInt(),
            accent2 = 0xFFF472B6.toInt(), accent2Bright = 0xFFF9A8D4.toInt(),
            accent3 = 0xFFA78BFA.toInt(), textColor = 0xFFE2E8F0.toInt(),
            textDark = 0xFF0B0F19.toInt(), mutedColor = 0xFF8B9BB4.toInt(),
            stageBorder = 0x8C22D3EE.toInt(),
            previewStart = 0xFF0B0F19.toInt(), previewMid = 0xFF11192E.toInt(), previewEnd = 0xFF0B0F19.toInt(),
            playerColor = 0xFF22D3EE.toInt(), aiColor = 0xFFF472B6.toInt(), ballColor = 0xFFF8FAFC.toInt(),
            ballGlowInner = 0xFFE0F2FE.toInt(), ballGlowMid = 0x94A5F3FC.toInt(), ballGlowOuter = 0x2E22D3EE.toInt(),
            trailInner = 0xF2A5F3FC.toInt(), trailMid = 0x7322D3EE.toInt(),
            digitFill = 0xFFA78BFA.toInt(), digitStrokeOuter = 0x29A78BFA.toInt(),
            digitStrokeMid = 0x57A78BFA.toInt(), digitStrokeInner = 0xBFEDE9FE.toInt(),
            serveText = 0xB8E2E8F0.toInt(), calloutStroke = 0xE00B0F19.toInt(),
            particles = intArrayOf(0xFF22D3EE.toInt(), 0xFFF472B6.toInt(), 0xFFA78BFA.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "retro89" to SkinTheme(
            id = "retro89", name = "Retro Portátil 89", arenaTitle = "Retro Portátil 89", price = 500,
            unlockHint = "Comprá en Tienda por 500 ◈",
            styleDesc = "Paleta verde oliva monocromática estilo 8 bits", pixelated = true,
            bgColor = 0xFF8BAC0F.toInt(), panelColor = 0xF20F380F.toInt(), cardBgColor = 0x70306230.toInt(),
            accent1 = 0xFF9BBC0F.toInt(), accent1Bright = 0xFFC2DF3C.toInt(),
            accent2 = 0xFF306230.toInt(), accent2Bright = 0xFF8BAC0F.toInt(),
            accent3 = 0xFF9BBC0F.toInt(), textColor = 0xFFE4F29B.toInt(),
            textDark = 0xFF0F380F.toInt(), mutedColor = 0xFF9BBC0F.toInt(),
            stageBorder = 0xFF0F380F.toInt(),
            previewStart = 0xFF9BBC0F.toInt(), previewMid = 0xFF8BAC0F.toInt(), previewEnd = 0xFF9BBC0F.toInt(),
            playerColor = 0xFF0F380F.toInt(), aiColor = 0xFF306230.toInt(), ballColor = 0xFF0F380F.toInt(),
            ballGlowInner = 0xFF306230.toInt(), ballGlowMid = 0x73306230.toInt(), ballGlowOuter = 0x260F380F.toInt(),
            trailInner = 0xD9306230.toInt(), trailMid = 0x66306230.toInt(),
            digitFill = 0xFF0F380F.toInt(), digitStrokeOuter = 0x808BAC0F.toInt(),
            digitStrokeMid = 0x73306230.toInt(), digitStrokeInner = 0xFF9BBC0F.toInt(),
            serveText = 0xFF0F380F.toInt(), calloutStroke = 0xEB9BBC0F.toInt(),
            particles = intArrayOf(0xFF0F380F.toInt(), 0xFF306230.toInt(), 0xFF306230.toInt(), 0xFFEA580C.toInt(), 0xFFDC2626.toInt())
        ),
        "fireice" to SkinTheme(
            id = "fireice", name = "Fuego vs. Hielo", arenaTitle = "Fuego vs. Hielo", price = 950,
            unlockHint = "Comprá en Tienda por 950 ◈",
            styleDesc = "Mitad izquierda volcánica y mitad derecha glacial", pixelated = false,
            bgColor = 0xFF13090C.toInt(), panelColor = 0xEB100910.toInt(), cardBgColor = 0xC71C101C.toInt(),
            accent1 = 0xFFF97316.toInt(), accent1Bright = 0xFFFDBA74.toInt(),
            accent2 = 0xFF38BDF8.toInt(), accent2Bright = 0xFF7DD3FC.toInt(),
            accent3 = 0xFFFB923C.toInt(), textColor = 0xFFF1F5F9.toInt(),
            textDark = 0xFF140806.toInt(), mutedColor = 0xFF94A3B8.toInt(),
            stageBorder = 0x9EF97316.toInt(),
            previewStart = 0xFF431407.toInt(), previewMid = 0xFF7C2D12.toInt(), previewEnd = 0xFF082F49.toInt(),
            playerColor = 0xFFF97316.toInt(), aiColor = 0xFF38BDF8.toInt(), ballColor = 0xFFFFFBEB.toInt(),
            ballGlowInner = 0xFFFEF3C7.toInt(), ballGlowMid = 0x85FB923C.toInt(), ballGlowOuter = 0x3D38BDF8.toInt(),
            trailInner = 0xF2FED7AA.toInt(), trailMid = 0x7338BDF8.toInt(),
            digitFill = 0xFFFDBA74.toInt(), digitStrokeOuter = 0x33F97316.toInt(),
            digitStrokeMid = 0x5938BDF8.toInt(), digitStrokeInner = 0xD1FFFBEB.toInt(),
            serveText = 0xCCF1F5F9.toInt(), calloutStroke = 0xE60F070A.toInt(),
            particles = intArrayOf(0xFFFB923C.toInt(), 0xFF38BDF8.toInt(), 0xFFFDE047.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "voltcity" to SkinTheme(
            id = "voltcity", name = "Metrópolis Volt", arenaTitle = "Metrópolis Volt", price = 1600,
            unlockHint = "Comprá en Tienda por 1600 ◈",
            styleDesc = "Violeta nocturno, amarillo eléctrico y grilla geométrica", pixelated = false,
            bgColor = 0xFF100720.toInt(), panelColor = 0xEB0E061E.toInt(), cardBgColor = 0xC71C0C36.toInt(),
            accent1 = 0xFFFACC15.toInt(), accent1Bright = 0xFFFEF08A.toInt(),
            accent2 = 0xFF06B6D4.toInt(), accent2Bright = 0xFF67E8F9.toInt(),
            accent3 = 0xFFE879F9.toInt(), textColor = 0xFFF8FAFC.toInt(),
            textDark = 0xFF100720.toInt(), mutedColor = 0xFFA78BFA.toInt(),
            stageBorder = 0xADFACC15.toInt(),
            previewStart = 0xFF1B0B38.toInt(), previewMid = 0xFF2E1065.toInt(), previewEnd = 0xFF0F172A.toInt(),
            playerColor = 0xFFFACC15.toInt(), aiColor = 0xFF06B6D4.toInt(), ballColor = 0xFFFEF9C3.toInt(),
            ballGlowInner = 0xFFFEF08A.toInt(), ballGlowMid = 0x8FFACC15.toInt(), ballGlowOuter = 0x4006B6D4.toInt(),
            trailInner = 0xF5FEF08A.toInt(), trailMid = 0x7A06B6D4.toInt(),
            digitFill = 0xFFFACC15.toInt(), digitStrokeOuter = 0x38E879F9.toInt(),
            digitStrokeMid = 0x6106B6D4.toInt(), digitStrokeInner = 0xD9FEF9C3.toInt(),
            serveText = 0xD1FEF08A.toInt(), calloutStroke = 0xEB100720.toInt(),
            particles = intArrayOf(0xFFFACC15.toInt(), 0xFF06B6D4.toInt(), 0xFFE879F9.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "synthsunset" to SkinTheme(
            id = "synthsunset", name = "Atardecer Synth", arenaTitle = "Atardecer Synth", price = 650,
            unlockHint = "Comprá en Tienda por 650 ◈",
            styleDesc = "Horizonte retro violeta, sol dorado y líneas coral", pixelated = false,
            bgColor = 0xFF1C0B24.toInt(), panelColor = 0xEB1A0A24.toInt(), cardBgColor = 0xB8341240.toInt(),
            accent1 = 0xFFFB7185.toInt(), accent1Bright = 0xFFFDA4AF.toInt(),
            accent2 = 0xFFFBBF24.toInt(), accent2Bright = 0xFFFDE68A.toInt(),
            accent3 = 0xFFF472B6.toInt(), textColor = 0xFFFFF1F2.toInt(),
            textDark = 0xFF1C0B24.toInt(), mutedColor = 0xFFD8B4FE.toInt(),
            stageBorder = 0xA6FB7185.toInt(),
            previewStart = 0xFF3B0764.toInt(), previewMid = 0xFF9D174D.toInt(), previewEnd = 0xFFF59E0B.toInt(),
            playerColor = 0xFFFB7185.toInt(), aiColor = 0xFFFBBF24.toInt(), ballColor = 0xFFFFF1F2.toInt(),
            ballGlowInner = 0xFFFECDD3.toInt(), ballGlowMid = 0x94FB7185.toInt(), ballGlowOuter = 0x42FBBF24.toInt(),
            trailInner = 0xF2FECDD3.toInt(), trailMid = 0x80FB7185.toInt(),
            digitFill = 0xFFFBBF24.toInt(), digitStrokeOuter = 0x3DFB7185.toInt(),
            digitStrokeMid = 0x5CFBBF24.toInt(), digitStrokeInner = 0xFFFFF1F2.toInt(),
            serveText = 0xD1FFF1F2.toInt(), calloutStroke = 0xE61C0B24.toInt(),
            particles = intArrayOf(0xFFFB7185.toInt(), 0xFFFBBF24.toInt(), 0xFFF472B6.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "codegrid" to SkinTheme(
            id = "codegrid", name = "Pulso Esmeralda", arenaTitle = "Pulso Esmeralda", price = 1000,
            unlockHint = "Comprá en Tienda por 1000 ◈",
            styleDesc = "Terminal digital fósforo verde y pulsos esmeralda", pixelated = false,
            bgColor = 0xFF031008.toInt(), panelColor = 0xED031008.toInt(), cardBgColor = 0xC7082412.toInt(),
            accent1 = 0xFF22C55E.toInt(), accent1Bright = 0xFF86EFAC.toInt(),
            accent2 = 0xFF84CC16.toInt(), accent2Bright = 0xFFD9F99D.toInt(),
            accent3 = 0xFF10B981.toInt(), textColor = 0xFFDCFCE7.toInt(),
            textDark = 0xFF031008.toInt(), mutedColor = 0xFF4ADE80.toInt(),
            stageBorder = 0x9E22C55E.toInt(),
            previewStart = 0xFF021409.toInt(), previewMid = 0xFF064E3B.toInt(), previewEnd = 0xFF021409.toInt(),
            playerColor = 0xFF22C55E.toInt(), aiColor = 0xFF84CC16.toInt(), ballColor = 0xFFDCFCE7.toInt(),
            ballGlowInner = 0xFFBBF7D0.toInt(), ballGlowMid = 0x9922C55E.toInt(), ballGlowOuter = 0x3D84CC16.toInt(),
            trailInner = 0xF2BBF7D0.toInt(), trailMid = 0x7A22C55E.toInt(),
            digitFill = 0xFF4ADE80.toInt(), digitStrokeOuter = 0x3322C55E.toInt(),
            digitStrokeMid = 0x5984CC16.toInt(), digitStrokeInner = 0xFFDCFCE7.toInt(),
            serveText = 0xCCDCFCE7.toInt(), calloutStroke = 0xEB031008.toInt(),
            particles = intArrayOf(0xFF22C55E.toInt(), 0xFF84CC16.toInt(), 0xFF10B981.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "abyss" to SkinTheme(
            id = "abyss", name = "Abismo Oceánico", arenaTitle = "Abismo Oceánico", price = 1450,
            unlockHint = "Comprá en Tienda por 1450 ◈",
            styleDesc = "Profundidad abisal con ondas turquesa bioluminiscentes", pixelated = false,
            bgColor = 0xFF041526.toInt(), panelColor = 0xED041222.toInt(), cardBgColor = 0xC208243A.toInt(),
            accent1 = 0xFF14B8A6.toInt(), accent1Bright = 0xFF5EEAD4.toInt(),
            accent2 = 0xFF38BDF8.toInt(), accent2Bright = 0xFFBAE6FD.toInt(),
            accent3 = 0xFF2DD4BF.toInt(), textColor = 0xFFECFEFF.toInt(),
            textDark = 0xFF041526.toInt(), mutedColor = 0xFF7DD3FC.toInt(),
            stageBorder = 0xA614B8A6.toInt(),
            previewStart = 0xFF041526.toInt(), previewMid = 0xFF0F4C5C.toInt(), previewEnd = 0xFF062C43.toInt(),
            playerColor = 0xFF14B8A6.toInt(), aiColor = 0xFF38BDF8.toInt(), ballColor = 0xFFECFEFF.toInt(),
            ballGlowInner = 0xFFCCFBF1.toInt(), ballGlowMid = 0x8F14B8A6.toInt(), ballGlowOuter = 0x3D38BDF8.toInt(),
            trailInner = 0xF2CCFBF1.toInt(), trailMid = 0x8014B8A6.toInt(),
            digitFill = 0xFF5EEAD4.toInt(), digitStrokeOuter = 0x3814B8A6.toInt(),
            digitStrokeMid = 0x5938BDF8.toInt(), digitStrokeInner = 0xFFECFEFF.toInt(),
            serveText = 0xD1CCFBF1.toInt(), calloutStroke = 0xEB041526.toInt(),
            particles = intArrayOf(0xFF14B8A6.toInt(), 0xFF38BDF8.toInt(), 0xFF2DD4BF.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "volcano" to SkinTheme(
            id = "volcano", name = "Cráter Solar", arenaTitle = "Cráter Solar", price = 2000,
            unlockHint = "Comprá en Tienda por 2000 ◈",
            styleDesc = "Obsidiana volcánica con anillos de magma y oro incandescente", pixelated = false,
            bgColor = 0xFF1A0705.toInt(), panelColor = 0xED180705.toInt(), cardBgColor = 0xC234100A.toInt(),
            accent1 = 0xFFF97316.toInt(), accent1Bright = 0xFFFDBA74.toInt(),
            accent2 = 0xFFFACC15.toInt(), accent2Bright = 0xFFFEF08A.toInt(),
            accent3 = 0xFFEF4444.toInt(), textColor = 0xFFFFF7ED.toInt(),
            textDark = 0xFF1A0705.toInt(), mutedColor = 0xFFFDBA74.toInt(),
            stageBorder = 0xADF97316.toInt(),
            previewStart = 0xFF2B0905.toInt(), previewMid = 0xFF7C2D12.toInt(), previewEnd = 0xFF2B0905.toInt(),
            playerColor = 0xFFF97316.toInt(), aiColor = 0xFFFACC15.toInt(), ballColor = 0xFFFFF7ED.toInt(),
            ballGlowInner = 0xFFFED7AA.toInt(), ballGlowMid = 0x99F97316.toInt(), ballGlowOuter = 0x47EF4444.toInt(),
            trailInner = 0xF2FED7AA.toInt(), trailMid = 0x85F97316.toInt(),
            digitFill = 0xFFFDBA74.toInt(), digitStrokeOuter = 0x40EF4444.toInt(),
            digitStrokeMid = 0x66F97316.toInt(), digitStrokeInner = 0xFFFFF7ED.toInt(),
            serveText = 0xD6FFF7ED.toInt(), calloutStroke = 0xEB1A0705.toInt(),
            particles = intArrayOf(0xFFF97316.toInt(), 0xFFFACC15.toInt(), 0xFFEF4444.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "sakura" to SkinTheme(
            id = "sakura", name = "Jardín Zen", arenaTitle = "Jardín Zen", price = 2800,
            unlockHint = "Comprá en Tienda por 2800 ◈",
            styleDesc = "Crepúsculo índigo con pétalos rosa cerezo y acentos dorados", pixelated = false,
            bgColor = 0xFF1B1024.toInt(), panelColor = 0xED190D23.toInt(), cardBgColor = 0xC230183E.toInt(),
            accent1 = 0xFFF9A8D4.toInt(), accent1Bright = 0xFFFCE7F3.toInt(),
            accent2 = 0xFFFDE68A.toInt(), accent2Bright = 0xFFFEF9C3.toInt(),
            accent3 = 0xFFF472B6.toInt(), textColor = 0xFFFDF2F8.toInt(),
            textDark = 0xFF1B1024.toInt(), mutedColor = 0xFFF5D0FE.toInt(),
            stageBorder = 0xA6F9A8D4.toInt(),
            previewStart = 0xFF271535.toInt(), previewMid = 0xFF6B2152.toInt(), previewEnd = 0xFF271535.toInt(),
            playerColor = 0xFFF9A8D4.toInt(), aiColor = 0xFFFDE68A.toInt(), ballColor = 0xFFFDF2F8.toInt(),
            ballGlowInner = 0xFFFCE7F3.toInt(), ballGlowMid = 0x8FF9A8D4.toInt(), ballGlowOuter = 0x40FDE68A.toInt(),
            trailInner = 0xF2FCE7F3.toInt(), trailMid = 0x7AF9A8D4.toInt(),
            digitFill = 0xFFF9A8D4.toInt(), digitStrokeOuter = 0x38F472B6.toInt(),
            digitStrokeMid = 0x59FDE68A.toInt(), digitStrokeInner = 0xFFFDF2F8.toInt(),
            serveText = 0xD1FDF2F8.toInt(), calloutStroke = 0xEB1B1024.toInt(),
            particles = intArrayOf(0xFFF9A8D4.toInt(), 0xFFFDE68A.toInt(), 0xFFF472B6.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "royal" to SkinTheme(
            id = "royal", name = "Palacio Dorado", arenaTitle = "Palacio Dorado", price = 4000,
            unlockHint = "Comprá en Tienda por 4000 ◈",
            styleDesc = "Ébano elegante con líneas geométricas de oro y marfil", pixelated = false,
            bgColor = 0xFF0D0B08.toInt(), panelColor = 0xF00E0B07.toInt(), cardBgColor = 0xC7221A0E.toInt(),
            accent1 = 0xFFF59E0B.toInt(), accent1Bright = 0xFFFEF08A.toInt(),
            accent2 = 0xFFFDE68A.toInt(), accent2Bright = 0xFFFFFBEB.toInt(),
            accent3 = 0xFFD97706.toInt(), textColor = 0xFFFFFBEB.toInt(),
            textDark = 0xFF0D0B08.toInt(), mutedColor = 0xFFD6C29F.toInt(),
            stageBorder = 0xB3F59E0B.toInt(),
            previewStart = 0xFF17120A.toInt(), previewMid = 0xFF78350F.toInt(), previewEnd = 0xFF17120A.toInt(),
            playerColor = 0xFFF59E0B.toInt(), aiColor = 0xFFFEF08A.toInt(), ballColor = 0xFFFFFBEB.toInt(),
            ballGlowInner = 0xFFFEF3C7.toInt(), ballGlowMid = 0x99F59E0B.toInt(), ballGlowOuter = 0x40FEF08A.toInt(),
            trailInner = 0xF5FEF9C3.toInt(), trailMid = 0x8CF59E0B.toInt(),
            digitFill = 0xFFFCD34D.toInt(), digitStrokeOuter = 0x3DF59E0B.toInt(),
            digitStrokeMid = 0x61FEF08A.toInt(), digitStrokeInner = 0xFFFFFBEB.toInt(),
            serveText = 0xD9FFFBEB.toInt(), calloutStroke = 0xF00D0B08.toInt(),
            particles = intArrayOf(0xFFF59E0B.toInt(), 0xFFFEF08A.toInt(), 0xFFFBBF24.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "glacier" to SkinTheme(
            id = "glacier", name = "Glaciar Ártico", arenaTitle = "Glaciar Ártico", price = 850,
            unlockHint = "Comprá en Tienda por 850 ◈",
            styleDesc = "Hielo polar cristalino con hexágonos escarchados y destellos blancos", pixelated = false,
            bgColor = 0xFF061524.toInt(), panelColor = 0xED051322.toInt(), cardBgColor = 0xC20B2640.toInt(),
            accent1 = 0xFF7DD3FC.toInt(), accent1Bright = 0xFFE0F2FE.toInt(),
            accent2 = 0xFFA5B4FC.toInt(), accent2Bright = 0xFFE0E7FF.toInt(),
            accent3 = 0xFF38BDF8.toInt(), textColor = 0xFFF0F9FF.toInt(),
            textDark = 0xFF061524.toInt(), mutedColor = 0xFF93C5FD.toInt(),
            stageBorder = 0xB37DD3FC.toInt(),
            previewStart = 0xFF082038.toInt(), previewMid = 0xFF0C4A6E.toInt(), previewEnd = 0xFF082038.toInt(),
            playerColor = 0xFF7DD3FC.toInt(), aiColor = 0xFFA5B4FC.toInt(), ballColor = 0xFFFFFFFF.toInt(),
            ballGlowInner = 0xFFE0F2FE.toInt(), ballGlowMid = 0x9E7DD3FC.toInt(), ballGlowOuter = 0x4038BDF8.toInt(),
            trailInner = 0xF5F0F9FF.toInt(), trailMid = 0x807DD3FC.toInt(),
            digitFill = 0xFFBAE6FD.toInt(), digitStrokeOuter = 0x3838BDF8.toInt(),
            digitStrokeMid = 0x61A5B4FC.toInt(), digitStrokeInner = 0xFFFFFFFF.toInt(),
            serveText = 0xD9E0F2FE.toInt(), calloutStroke = 0xEB061524.toInt(),
            particles = intArrayOf(0xFF7DD3FC.toInt(), 0xFFA5B4FC.toInt(), 0xFFE0F2FE.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "toxic" to SkinTheme(
            id = "toxic", name = "Laboratorio Tóxico", arenaTitle = "Laboratorio Tóxico", price = 1250,
            unlockHint = "Comprá en Tienda por 1250 ◈",
            styleDesc = "Cámara bio-ácida con panales lima radiactivo y energía ultravioleta", pixelated = false,
            bgColor = 0xFF091008.toInt(), panelColor = 0xED080E07.toInt(), cardBgColor = 0xC7142211.toInt(),
            accent1 = 0xFFA3E635.toInt(), accent1Bright = 0xFFD9F99D.toInt(),
            accent2 = 0xFFC084FC.toInt(), accent2Bright = 0xFFE9D5FF.toInt(),
            accent3 = 0xFF84CC16.toInt(), textColor = 0xFFF7FEE7.toInt(),
            textDark = 0xFF091008.toInt(), mutedColor = 0xFFBEF264.toInt(),
            stageBorder = 0xADA3E635.toInt(),
            previewStart = 0xFF101F0C.toInt(), previewMid = 0xFF365314.toInt(), previewEnd = 0xFF2E1065.toInt(),
            playerColor = 0xFFA3E635.toInt(), aiColor = 0xFFC084FC.toInt(), ballColor = 0xFFF7FEE7.toInt(),
            ballGlowInner = 0xFFECFCCB.toInt(), ballGlowMid = 0x99A3E635.toInt(), ballGlowOuter = 0x45C084FC.toInt(),
            trailInner = 0xF5ECFCCB.toInt(), trailMid = 0x85A3E635.toInt(),
            digitFill = 0xFFBEF264.toInt(), digitStrokeOuter = 0x3884CC16.toInt(),
            digitStrokeMid = 0x61C084FC.toInt(), digitStrokeInner = 0xFFF7FEE7.toInt(),
            serveText = 0xD6ECFCCB.toInt(), calloutStroke = 0xEB091008.toInt(),
            particles = intArrayOf(0xFFA3E635.toInt(), 0xFFC084FC.toInt(), 0xFF84CC16.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "nebula" to SkinTheme(
            id = "nebula", name = "Nebulosa Cósmica", arenaTitle = "Nebulosa Cósmica", price = 1750,
            unlockHint = "Comprá en Tienda por 1750 ◈",
            styleDesc = "Espacio profundo con constelaciones, órbitas estelares y aura violeta", pixelated = false,
            bgColor = 0xFF09061A.toInt(), panelColor = 0xED080517.toInt(), cardBgColor = 0xC4191038.toInt(),
            accent1 = 0xFFC084FC.toInt(), accent1Bright = 0xFFF3E8FF.toInt(),
            accent2 = 0xFFF472B6.toInt(), accent2Bright = 0xFFFCE7F3.toInt(),
            accent3 = 0xFF60A5FA.toInt(), textColor = 0xFFFAF5FF.toInt(),
            textDark = 0xFF09061A.toInt(), mutedColor = 0xFFC4B5FD.toInt(),
            stageBorder = 0xADC084FC.toInt(),
            previewStart = 0xFF1E0B42.toInt(), previewMid = 0xFF581C87.toInt(), previewEnd = 0xFF831843.toInt(),
            playerColor = 0xFFC084FC.toInt(), aiColor = 0xFFF472B6.toInt(), ballColor = 0xFFFAF5FF.toInt(),
            ballGlowInner = 0xFFF3E8FF.toInt(), ballGlowMid = 0x99C084FC.toInt(), ballGlowOuter = 0x45EC4899.toInt(),
            trailInner = 0xF5F3E8FF.toInt(), trailMid = 0x85C084FC.toInt(),
            digitFill = 0xFFD8B4FE.toInt(), digitStrokeOuter = 0x3D9333EA.toInt(),
            digitStrokeMid = 0x61F472B6.toInt(), digitStrokeInner = 0xFFFAF5FF.toInt(),
            serveText = 0xD6F3E8FF.toInt(), calloutStroke = 0xEB09061A.toInt(),
            particles = intArrayOf(0xFFC084FC.toInt(), 0xFFF472B6.toInt(), 0xFF60A5FA.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "arcade84" to SkinTheme(
            id = "arcade84", name = "Circuito Arcade 84", arenaTitle = "Circuito Arcade 84", price = 2400,
            unlockHint = "Comprá en Tienda por 2400 ◈",
            styleDesc = "Cabina retro con líneas CRT, azul eléctrico, rojo arcade y oro pixel", pixelated = false,
            bgColor = 0xFF060711.toInt(), panelColor = 0xF0050610.toInt(), cardBgColor = 0xC710142C.toInt(),
            accent1 = 0xFF3B82F6.toInt(), accent1Bright = 0xFF93C5FD.toInt(),
            accent2 = 0xFFEF4444.toInt(), accent2Bright = 0xFFFCA5A5.toInt(),
            accent3 = 0xFFFACC15.toInt(), textColor = 0xFFF8FAFC.toInt(),
            textDark = 0xFF060711.toInt(), mutedColor = 0xFF93C5FD.toInt(),
            stageBorder = 0xB83B82F6.toInt(),
            previewStart = 0xFF0A0F2C.toInt(), previewMid = 0xFF1D4ED8.toInt(), previewEnd = 0xFF991B1B.toInt(),
            playerColor = 0xFF3B82F6.toInt(), aiColor = 0xFFEF4444.toInt(), ballColor = 0xFFFEF08A.toInt(),
            ballGlowInner = 0xFFFEF9C3.toInt(), ballGlowMid = 0x9EFACC15.toInt(), ballGlowOuter = 0x403B82F6.toInt(),
            trailInner = 0xF5FEF08A.toInt(), trailMid = 0x853B82F6.toInt(),
            digitFill = 0xFFFACC15.toInt(), digitStrokeOuter = 0x403B82F6.toInt(),
            digitStrokeMid = 0x66EF4444.toInt(), digitStrokeInner = 0xFFFFFBEB.toInt(),
            serveText = 0xD9FEF08A.toInt(), calloutStroke = 0xF0060711.toInt(),
            particles = intArrayOf(0xFF3B82F6.toInt(), 0xFFEF4444.toInt(), 0xFFFACC15.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "bloodmoon" to SkinTheme(
            id = "bloodmoon", name = "Eclipse Carmesí", arenaTitle = "Eclipse Carmesí", price = 3400,
            unlockHint = "Comprá en Tienda por 3400 ◈",
            styleDesc = "Luna oscura rodeada de corona escarlata y destellos carmesí", pixelated = false,
            bgColor = 0xFF130408.toInt(), panelColor = 0xF0110408.toInt(), cardBgColor = 0xC7280A12.toInt(),
            accent1 = 0xFFF43F5E.toInt(), accent1Bright = 0xFFFDA4AF.toInt(),
            accent2 = 0xFFFB7185.toInt(), accent2Bright = 0xFFFFE4E6.toInt(),
            accent3 = 0xFFDC2626.toInt(), textColor = 0xFFFFF1F2.toInt(),
            textDark = 0xFF130408.toInt(), mutedColor = 0xFFFDA4AF.toInt(),
            stageBorder = 0xB8F43F5E.toInt(),
            previewStart = 0xFF1F050B.toInt(), previewMid = 0xFF881337.toInt(), previewEnd = 0xFF1F050B.toInt(),
            playerColor = 0xFFF43F5E.toInt(), aiColor = 0xFFFDA4AF.toInt(), ballColor = 0xFFFFF1F2.toInt(),
            ballGlowInner = 0xFFFFE4E6.toInt(), ballGlowMid = 0xA3F43F5E.toInt(), ballGlowOuter = 0x47DC2626.toInt(),
            trailInner = 0xF5FFE4E6.toInt(), trailMid = 0x8CF43F5E.toInt(),
            digitFill = 0xFFFDA4AF.toInt(), digitStrokeOuter = 0x45DC2626.toInt(),
            digitStrokeMid = 0x6BF43F5E.toInt(), digitStrokeInner = 0xFFFFF1F2.toInt(),
            serveText = 0xD9FFE4E6.toInt(), calloutStroke = 0xF0130408.toInt(),
            particles = intArrayOf(0xFFF43F5E.toInt(), 0xFFFDA4AF.toInt(), 0xFFDC2626.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        "quantum" to SkinTheme(
            id = "quantum", name = "Horizonte Cuántico", arenaTitle = "Horizonte Cuántico", price = 5000,
            unlockHint = "Comprá en Tienda por 5000 ◈",
            styleDesc = "Vacío holográfico con ondas prismáticas turquesa y núcleo cuántico", pixelated = false,
            bgColor = 0xFF040714.toInt(), panelColor = 0xF0040712.toInt(), cardBgColor = 0xC70C1430.toInt(),
            accent1 = 0xFF2DD4BF.toInt(), accent1Bright = 0xFF99F6E4.toInt(),
            accent2 = 0xFF8B5CF6.toInt(), accent2Bright = 0xFFDDD6FE.toInt(),
            accent3 = 0xFF38BDF8.toInt(), textColor = 0xFFF8FAFC.toInt(),
            textDark = 0xFF040714.toInt(), mutedColor = 0xFF99F6E4.toInt(),
            stageBorder = 0xBF2DD4BF.toInt(),
            previewStart = 0xFF061626.toInt(), previewMid = 0xFF0F766E.toInt(), previewEnd = 0xFF3B0764.toInt(),
            playerColor = 0xFF2DD4BF.toInt(), aiColor = 0xFFA78BFA.toInt(), ballColor = 0xFFFFFFFF.toInt(),
            ballGlowInner = 0xFFCCFBF1.toInt(), ballGlowMid = 0xA32DD4BF.toInt(), ballGlowOuter = 0x4A8B5CF6.toInt(),
            trailInner = 0xF5CCFBF1.toInt(), trailMid = 0x8C2DD4BF.toInt(),
            digitFill = 0xFF5EEAD4.toInt(), digitStrokeOuter = 0x408B5CF6.toInt(),
            digitStrokeMid = 0x6B2DD4BF.toInt(), digitStrokeInner = 0xFFFFFFFF.toInt(),
            serveText = 0xD9CCFBF1.toInt(), calloutStroke = 0xF0040714.toInt(),
            particles = intArrayOf(0xFF2DD4BF.toInt(), 0xFFA78BFA.toInt(), 0xFF38BDF8.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt())
        ),
        // Arena EXCLUSIVA del Modo Supervivencia (no comprable ni equipable fuera de Supervivencia)
        SURVIVAL_SKIN_ID to SkinTheme(
            id = SURVIVAL_SKIN_ID, name = "Núcleo Máquina", arenaTitle = "Núcleo Máquina", price = -1,
            unlockHint = "Exclusiva del Modo Supervivencia",
            styleDesc = "Reactor blindado de alta tensión reservado para el duelo contra MACHINE", pixelated = false,
            bgColor = 0xFF0D0A0B.toInt(), panelColor = 0xF00D090A.toInt(), cardBgColor = 0xCC1E1214.toInt(),
            accent1 = 0xFFF59E0B.toInt(), accent1Bright = 0xFFFDE68A.toInt(),
            accent2 = 0xFFEF4444.toInt(), accent2Bright = 0xFFFCA5A5.toInt(),
            accent3 = 0xFFFB923C.toInt(), textColor = 0xFFFFF7ED.toInt(),
            textDark = 0xFF0D0A0B.toInt(), mutedColor = 0xFFFDBA74.toInt(),
            stageBorder = 0xCCF59E0B.toInt(),
            previewStart = 0xFF181112.toInt(), previewMid = 0xFF7F1D1D.toInt(), previewEnd = 0xFF78350F.toInt(),
            playerColor = 0xFF38BDF8.toInt(), aiColor = 0xFFEF4444.toInt(), ballColor = 0xFFFFFBEB.toInt(),
            ballGlowInner = 0xFFFEF3C7.toInt(), ballGlowMid = 0xA8F59E0B.toInt(), ballGlowOuter = 0x52EF4444.toInt(),
            trailInner = 0xF5FEF3C7.toInt(), trailMid = 0x94F59E0B.toInt(),
            digitFill = 0xFFF59E0B.toInt(), digitStrokeOuter = 0x4DEF4444.toInt(),
            digitStrokeMid = 0x73F59E0B.toInt(), digitStrokeInner = 0xFFFFFBEB.toInt(),
            serveText = 0xE0FDE68A.toInt(), calloutStroke = 0xF20D0A0B.toInt(),
            particles = intArrayOf(0xFF38BDF8.toInt(), 0xFFEF4444.toInt(), 0xFFF59E0B.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt()),
            exclusive = true
        )
    )

    fun normalizeSkinId(id: String?): String? {
        if (id == null) return null
        val mapped = LEGACY_SKIN_MAP[id] ?: id
        val skin = SKINS[mapped] ?: return null
        return if (skin.exclusive) null else mapped
    }

    fun getSkin(id: String): SkinTheme = SKINS[id] ?: SKINS.getValue("neon")

    // 16 Estelas visuales de pelota (el doble de variedad, todas pre-cacheadas en Bitmap)
    val TRAIL_ORDER: List<String> = listOf(
        "classic", "prism", "ember", "pixel",
        "sakura_trail", "frost", "cyber_ring", "venom",
        "emerald_code", "gold", "ruby_flare", "plasma",
        "void_nova", "eclipse", "rainbow_flux", "quantum_star"
    )

    val TRAILS: Map<String, BallTrailDef> = linkedMapOf(
        "classic" to BallTrailDef("classic", "Estela Clásica", 0, "Se adapta automáticamente a la cancha activa", 0xFF0B0F19.toInt(), 0xFF22D3EE.toInt(), 0xFFF472B6.toInt()),
        "prism" to BallTrailDef("prism", "Prisma Neón", 350, "Destellos multicolores vibrantes en cada rebote", 0xFF22D3EE.toInt(), 0xFFA78BFA.toInt(), 0xFFFACC15.toInt()),
        "ember" to BallTrailDef("ember", "Brasa Volcánica", 450, "Chispas incandescentes de lava y ámbar ardiente", 0xFF450A0A.toInt(), 0xFFF97316.toInt(), 0xFFFEF08A.toInt()),
        "pixel" to BallTrailDef("pixel", "Cubos 8-Bit", 550, "Estela geométrica de píxeles sólidos arcade", 0xFF22D3EE.toInt(), 0xFF0B0F19.toInt(), 0xFF38BDF8.toInt()),
        "sakura_trail" to BallTrailDef("sakura_trail", "Pétalos Cerezo", 700, "Rastro suave de pétalos luminosos rosa y marfil", 0xFF3B0764.toInt(), 0xFFF9A8D4.toInt(), 0xFFFFF1F2.toInt()),
        "frost" to BallTrailDef("frost", "Cristal Helado", 800, "Rastro glacial blanco y azul celeste", 0xFF0C4A6E.toInt(), 0xFF38BDF8.toInt(), 0xFFE0F2FE.toInt()),
        "cyber_ring" to BallTrailDef("cyber_ring", "Aros Holográficos", 950, "Anillos concéntricos cian de energía pura", 0xFF082F49.toInt(), 0xFF06B6D4.toInt(), 0xFFA5F3FC.toInt()),
        "venom" to BallTrailDef("venom", "Ácido Neón", 1150, "Estela fosforescente verde eléctrico", 0xFF052E16.toInt(), 0xFF22C55E.toInt(), 0xFFBEF264.toInt()),
        "emerald_code" to BallTrailDef("emerald_code", "Pulso Binario", 1300, "Bloques digitales huecos estilo terminal verde", 0xFF022C22.toInt(), 0xFF10B981.toInt(), 0xFF86EFAC.toInt()),
        "gold" to BallTrailDef("gold", "Polvo Dorado", 1600, "Rastro luminoso de oro para campeones", 0xFF422006.toInt(), 0xFFF59E0B.toInt(), 0xFFFEF08A.toInt()),
        "ruby_flare" to BallTrailDef("ruby_flare", "Fulgor Carmesí", 1800, "Rombos cortantes de rubí y fuego escarlata", 0xFF4C0519.toInt(), 0xFFF43F5E.toInt(), 0xFFFFE4E6.toInt()),
        "plasma" to BallTrailDef("plasma", "Plasma Violeta", 2200, "Núcleo púrpura y magenta de alta energía", 0xFF2E1065.toInt(), 0xFFA855F7.toInt(), 0xFFF472B6.toInt()),
        "void_nova" to BallTrailDef("void_nova", "Vacío Estelar", 2500, "Núcleo oscuro rodeado de halo ultravioleta y cian", 0xFF09061A.toInt(), 0xFF7C3AED.toInt(), 0xFF38BDF8.toInt()),
        "eclipse" to BallTrailDef("eclipse", "Eclipse Solar", 3200, "Aura oscura rodeada de anillos dorados", 0xFF09090B.toInt(), 0xFFD97706.toInt(), 0xFFFEF08A.toInt()),
        "rainbow_flux" to BallTrailDef("rainbow_flux", "Flujo Arcoíris", 3600, "Secuencia cromática de 6 tonos neón en movimiento", 0xFF22D3EE.toInt(), 0xFFA3E635.toInt(), 0xFFF472B6.toInt()),
        "quantum_star" to BallTrailDef("quantum_star", "Estrella Cuántica", 4800, "Destellos en forma de estrella prismática de élite", 0xFF042F2E.toInt(), 0xFF2DD4BF.toInt(), 0xFFC084FC.toInt())
    )

    val TROPHIES: List<TrophyDef> = listOf(
        TrophyDef("cyborg_slayer", "Cazador Cyborg", "Derrotá a 15 rivales Cyborg en modo 1 Jugador", "★", "totalWins", 15),
        TrophyDef("clean_sheet", "Valla Invicta", "Ganá un partido sin recibir ningún punto", "◆", "cleanSheet", 1),
        TrophyDef("unstoppable", "Imparable", "Conseguí una racha de 5 victorias seguidas", "⚡", "bestWinStreak", 5),
        TrophyDef("total_fury", "Furia Total", "Conectá 10 Súper Golpes acumulados", "▲", "totalSuperShots", 10),
        TrophyDef("hard_legend", "Leyenda Difícil", "Ganá 10 partidos en dificultad Difícil", "♛", "totalHardWins", 10),
        TrophyDef("rally_master", "Maestro del Peloteo", "Lográ un peloteo de 20 golpes en un punto", "∞", "maxRally", 20),
        TrophyDef("orb_hunter", "Cazador de Orbes", "Recogé 25 Orbes de Poder acumulados", "◎", "totalOrbs", 25),
        TrophyDef("orb_master", "Maestro de Orbes", "Recogé 75 Orbes de Poder acumulados", "✺", "totalOrbs", 75),
        TrophyDef("smash_king", "Rey del Smash", "Conectá 50 golpes Smash acumulados", "✦", "totalSmashes", 50),
        TrophyDef("survivor_pro", "Domador de MACHINE", "Alcanzá 25 golpes ante MACHINE en Supervivencia", "🔥", "survivalBest", 25),
        TrophyDef("high_rank", "Rango Veterano", "Alcanzá el Nivel 10 de jugador", "⬆", "playerLevel", 10),
        TrophyDef("collector", "Coleccionista", "Desbloqueá las ${SKIN_ORDER.size} canchas/skins", "◈", "skinsCount", SKIN_ORDER.size),
        TrophyDef("daily_hero", "Constancia Neón", "Completá una tanda entera de Misiones", "☀", "dailyComplete", 1),
        TrophyDef("mission_master", "Cazador de Misiones", "Completá 25 misiones en total", "✓", "totalMissions", 25)
    )

    fun missionRankLabel(rank: Int): String = when (rank) {
        1 -> "BÁSICA"
        2 -> "MEDIA"
        3 -> "AVANZADA"
        4 -> "DIFÍCIL"
        5 -> "EXPERTA"
        6 -> "VETERANA"
        7 -> "MAESTRA"
        8 -> "ÉLITE"
        9 -> "CAMPEÓN"
        10 -> "TITÁN"
        11 -> "LEYENDA"
        else -> "MÍTICA"
    }

    // 120 Misiones exigentes en 12 rangos progresivos (12 activas por tanda, escalando +45% por Tier)
    val MISSION_POOL: List<MissionTemplate> = listOf(
        // Rango 1 — BÁSICA (20 ◈)
        MissionTemplate("r1_smash", "smash", "Conectá {n} golpes Smash", 45, 20, 1),
        MissionTemplate("r1_points", "points", "Anotá {n} puntos totales", 40, 20, 1),
        MissionTemplate("r1_matches", "matches", "Jugá {n} partidas completas", 6, 20, 1),
        MissionTemplate("r1_orbs", "orbs", "Recogé {n} Orbes de Poder", 12, 20, 1),
        MissionTemplate("r1_surv_tot", "survivalTotal", "Conectá {n} golpes totales ante MACHINE", 55, 20, 1),
        MissionTemplate("r1_cyborg", "cyborgDefeat", "Derrotá a {n} rivales Cyborg", 5, 20, 1),
        MissionTemplate("r1_fever", "feverRally", "Alcanzá ¡FIEBRE! (peloteo ×10) {n} veces", 5, 20, 1),
        MissionTemplate("r1_wins", "wins", "Ganá {n} partidos en modo 1J", 5, 20, 1),
        MissionTemplate("r1_furious", "furious", "Lanzá {n} Pelotas Furiosas", 8, 20, 1),
        MissionTemplate("r1_spec_orb", "specialOrbs", "Activá {n} Orbes tácticos", 5, 20, 1),

        // Rango 2 — MEDIA (28 ◈)
        MissionTemplate("r2_smash", "smash", "Conectá {n} golpes Smash", 75, 28, 2),
        MissionTemplate("r2_points", "points", "Anotá {n} puntos totales", 70, 28, 2),
        MissionTemplate("r2_matches", "matches", "Jugá {n} partidas completas", 10, 28, 2),
        MissionTemplate("r2_orbs", "orbs", "Recogé {n} Orbes de Poder", 20, 28, 2),
        MissionTemplate("r2_surv_run", "survivalRun", "Lográ {n} golpes seguidos ante MACHINE", 25, 28, 2, isPeak = true, maxScaledTarget = 75),
        MissionTemplate("r2_rally", "rally", "Lográ un peloteo de {n} golpes", 22, 28, 2, isPeak = true, maxScaledTarget = 50),
        MissionTemplate("r2_furious", "furious", "Lanzá {n} Pelotas Furiosas", 14, 28, 2),
        MissionTemplate("r2_wins", "wins", "Ganá {n} partidos en modo 1J", 8, 28, 2),
        MissionTemplate("r2_streak", "winStreak", "Lográ una racha de {n} victorias seguidas", 3, 28, 2, isPeak = true, maxScaledTarget = 12),
        MissionTemplate("r2_machine_pt", "machineBeat", "Superá a MACHINE (anotá punto) {n} veces", 3, 28, 2),

        // Rango 3 — AVANZADA (36 ◈)
        MissionTemplate("r3_smash", "smash", "Conectá {n} golpes Smash", 110, 36, 3),
        MissionTemplate("r3_points", "points", "Anotá {n} puntos totales", 105, 36, 3),
        MissionTemplate("r3_hard", "hardWin", "Ganá {n} partidos en dificultad Difícil", 3, 36, 3),
        MissionTemplate("r3_shield", "shieldSave", "Bloqueá {n} goles con Escudo Trasero", 4, 36, 3),
        MissionTemplate("r3_surv_lvl", "survivalLevel", "Alcanzá el Nivel {n} de MACHINE", 5, 36, 3, isPeak = true, maxScaledTarget = 14),
        MissionTemplate("r3_surv_tot", "survivalTotal", "Conectá {n} golpes totales ante MACHINE", 105, 36, 3),
        MissionTemplate("r3_cyborg", "cyborgDefeat", "Derrotá a {n} rivales Cyborg", 10, 36, 3),
        MissionTemplate("r3_fever", "feverRally", "Alcanzá ¡FIEBRE! (peloteo ×10) {n} veces", 10, 36, 3),
        MissionTemplate("r3_spec_orb", "specialOrbs", "Activá {n} Orbes tácticos", 10, 36, 3),
        MissionTemplate("r3_orbs", "orbs", "Recogé {n} Orbes de Poder", 30, 36, 3),

        // Rango 4 — DIFÍCIL (45 ◈)
        MissionTemplate("r4_smash", "smash", "Conectá {n} golpes Smash", 155, 45, 4),
        MissionTemplate("r4_points", "points", "Anotá {n} puntos totales", 145, 45, 4),
        MissionTemplate("r4_wins", "wins", "Ganá {n} partidos en modo 1J", 12, 45, 4),
        MissionTemplate("r4_furious", "furious", "Lanzá {n} Pelotas Furiosas", 22, 45, 4),
        MissionTemplate("r4_clean", "cleanWin", "Ganá {n} partidos con Valla Invicta", 2, 45, 4),
        MissionTemplate("r4_surv_run", "survivalRun", "Lográ {n} golpes seguidos ante MACHINE", 34, 45, 4, isPeak = true, maxScaledTarget = 85),
        MissionTemplate("r4_rally", "rally", "Lográ un peloteo de {n} golpes", 27, 45, 4, isPeak = true, maxScaledTarget = 55),
        MissionTemplate("r4_matches", "matches", "Jugá {n} partidas completas", 16, 45, 4),
        MissionTemplate("r4_hard", "hardWin", "Ganá {n} partidos en dificultad Difícil", 5, 45, 4),
        MissionTemplate("r4_machine_pt", "machineBeat", "Superá a MACHINE (anotá punto) {n} veces", 6, 45, 4),

        // Rango 5 — EXPERTA (55 ◈)
        MissionTemplate("r5_smash", "smash", "Conectá {n} golpes Smash", 210, 55, 5),
        MissionTemplate("r5_orbs", "orbs", "Recogé {n} Orbes de Poder", 45, 55, 5),
        MissionTemplate("r5_spec_orb", "specialOrbs", "Activá {n} Orbes tácticos", 16, 55, 5),
        MissionTemplate("r5_shield", "shieldSave", "Bloqueá {n} goles con Escudo Trasero", 7, 55, 5),
        MissionTemplate("r5_surv_lvl", "survivalLevel", "Alcanzá el Nivel {n} de MACHINE", 7, 55, 5, isPeak = true, maxScaledTarget = 16),
        MissionTemplate("r5_surv_tot", "survivalTotal", "Conectá {n} golpes totales ante MACHINE", 180, 55, 5),
        MissionTemplate("r5_cyborg", "cyborgDefeat", "Derrotá a {n} rivales Cyborg", 16, 55, 5),
        MissionTemplate("r5_fever", "feverRally", "Alcanzá ¡FIEBRE! (peloteo ×10) {n} veces", 16, 55, 5),
        MissionTemplate("r5_streak", "winStreak", "Lográ una racha de {n} victorias seguidas", 5, 55, 5, isPeak = true, maxScaledTarget = 15),
        MissionTemplate("r5_points", "points", "Anotá {n} puntos totales", 195, 55, 5),

        // Rango 6 — VETERANA (66 ◈)
        MissionTemplate("r6_smash", "smash", "Conectá {n} golpes Smash", 270, 66, 6),
        MissionTemplate("r6_furious", "furious", "Lanzá {n} Pelotas Furiosas", 34, 66, 6),
        MissionTemplate("r6_wins", "wins", "Ganá {n} partidos en modo 1J", 18, 66, 6),
        MissionTemplate("r6_hard", "hardWin", "Ganá {n} partidos en dificultad Difícil", 8, 66, 6),
        MissionTemplate("r6_clean", "cleanWin", "Ganá {n} partidos con Valla Invicta", 4, 66, 6),
        MissionTemplate("r6_surv_run", "survivalRun", "Lográ {n} golpes seguidos ante MACHINE", 44, 66, 6, isPeak = true, maxScaledTarget = 95),
        MissionTemplate("r6_rally", "rally", "Lográ un peloteo de {n} golpes", 32, 66, 6, isPeak = true, maxScaledTarget = 62),
        MissionTemplate("r6_matches", "matches", "Jugá {n} partidas completas", 24, 66, 6),
        MissionTemplate("r6_orbs", "orbs", "Recogé {n} Orbes de Poder", 65, 66, 6),
        MissionTemplate("r6_machine_pt", "machineBeat", "Superá a MACHINE (anotá punto) {n} veces", 10, 66, 6),

        // Rango 7 — MAESTRA (78 ◈)
        MissionTemplate("r7_smash", "smash", "Conectá {n} golpes Smash", 340, 78, 7),
        MissionTemplate("r7_points", "points", "Anotá {n} puntos totales", 275, 78, 7),
        MissionTemplate("r7_surv_tot", "survivalTotal", "Conectá {n} golpes totales ante MACHINE", 280, 78, 7),
        MissionTemplate("r7_surv_lvl", "survivalLevel", "Alcanzá el Nivel {n} de MACHINE", 9, 78, 7, isPeak = true, maxScaledTarget = 18),
        MissionTemplate("r7_cyborg", "cyborgDefeat", "Derrotá a {n} rivales Cyborg", 24, 78, 7),
        MissionTemplate("r7_fever", "feverRally", "Alcanzá ¡FIEBRE! (peloteo ×10) {n} veces", 24, 78, 7),
        MissionTemplate("r7_spec_orb", "specialOrbs", "Activá {n} Orbes tácticos", 24, 78, 7),
        MissionTemplate("r7_shield", "shieldSave", "Bloqueá {n} goles con Escudo Trasero", 11, 78, 7),
        MissionTemplate("r7_streak", "winStreak", "Lográ una racha de {n} victorias seguidas", 7, 78, 7, isPeak = true, maxScaledTarget = 18),
        MissionTemplate("r7_furious", "furious", "Lanzá {n} Pelotas Furiosas", 48, 78, 7),

        // Rango 8 — ÉLITE (90 ◈)
        MissionTemplate("r8_smash", "smash", "Conectá {n} golpes Smash", 420, 90, 8),
        MissionTemplate("r8_points", "points", "Anotá {n} puntos totales", 360, 90, 8),
        MissionTemplate("r8_wins", "wins", "Ganá {n} partidos en modo 1J", 26, 90, 8),
        MissionTemplate("r8_hard", "hardWin", "Ganá {n} partidos en dificultad Difícil", 12, 90, 8),
        MissionTemplate("r8_clean", "cleanWin", "Ganá {n} partidos con Valla Invicta", 6, 90, 8),
        MissionTemplate("r8_surv_run", "survivalRun", "Lográ {n} golpes seguidos ante MACHINE", 55, 90, 8, isPeak = true, maxScaledTarget = 108),
        MissionTemplate("r8_rally", "rally", "Lográ un peloteo de {n} golpes", 38, 90, 8, isPeak = true, maxScaledTarget = 70),
        MissionTemplate("r8_orbs", "orbs", "Recogé {n} Orbes de Poder", 95, 90, 8),
        MissionTemplate("r8_matches", "matches", "Jugá {n} partidas completas", 34, 90, 8),
        MissionTemplate("r8_machine_pt", "machineBeat", "Superá a MACHINE (anotá punto) {n} veces", 15, 90, 8),

        // Rango 9 — CAMPEÓN (105 ◈)
        MissionTemplate("r9_smash", "smash", "Conectá {n} golpes Smash", 520, 105, 9),
        MissionTemplate("r9_furious", "furious", "Lanzá {n} Pelotas Furiosas", 68, 105, 9),
        MissionTemplate("r9_surv_tot", "survivalTotal", "Conectá {n} golpes totales ante MACHINE", 420, 105, 9),
        MissionTemplate("r9_surv_lvl", "survivalLevel", "Alcanzá el Nivel {n} de MACHINE", 11, 105, 9, isPeak = true, maxScaledTarget = 20),
        MissionTemplate("r9_cyborg", "cyborgDefeat", "Derrotá a {n} rivales Cyborg", 34, 105, 9),
        MissionTemplate("r9_fever", "feverRally", "Alcanzá ¡FIEBRE! (peloteo ×10) {n} veces", 35, 105, 9),
        MissionTemplate("r9_spec_orb", "specialOrbs", "Activá {n} Orbes tácticos", 36, 105, 9),
        MissionTemplate("r9_shield", "shieldSave", "Bloqueá {n} goles con Escudo Trasero", 16, 105, 9),
        MissionTemplate("r9_streak", "winStreak", "Lográ una racha de {n} victorias seguidas", 9, 105, 9, isPeak = true, maxScaledTarget = 20),
        MissionTemplate("r9_points", "points", "Anotá {n} puntos totales", 460, 105, 9),

        // Rango 10 — TITÁN (120 ◈)
        MissionTemplate("r10_smash", "smash", "Conectá {n} golpes Smash", 640, 120, 10),
        MissionTemplate("r10_wins", "wins", "Ganá {n} partidos en modo 1J", 36, 120, 10),
        MissionTemplate("r10_hard", "hardWin", "Ganá {n} partidos en dificultad Difícil", 18, 120, 10),
        MissionTemplate("r10_clean", "cleanWin", "Ganá {n} partidos con Valla Invicta", 9, 120, 10),
        MissionTemplate("r10_surv_run", "survivalRun", "Lográ {n} golpes seguidos ante MACHINE", 68, 120, 10, isPeak = true, maxScaledTarget = 120),
        MissionTemplate("r10_rally", "rally", "Lográ un peloteo de {n} golpes", 45, 120, 10, isPeak = true, maxScaledTarget = 78),
        MissionTemplate("r10_orbs", "orbs", "Recogé {n} Orbes de Poder", 135, 120, 10),
        MissionTemplate("r10_matches", "matches", "Jugá {n} partidas completas", 46, 120, 10),
        MissionTemplate("r10_furious", "furious", "Lanzá {n} Pelotas Furiosas", 92, 120, 10),
        MissionTemplate("r10_machine_pt", "machineBeat", "Superá a MACHINE (anotá punto) {n} veces", 22, 120, 10),

        // Rango 11 — LEYENDA (140 ◈)
        MissionTemplate("r11_smash", "smash", "Conectá {n} golpes Smash", 780, 140, 11),
        MissionTemplate("r11_points", "points", "Anotá {n} puntos totales", 620, 140, 11),
        MissionTemplate("r11_surv_tot", "survivalTotal", "Conectá {n} golpes totales ante MACHINE", 640, 140, 11),
        MissionTemplate("r11_surv_lvl", "survivalLevel", "Alcanzá el Nivel {n} de MACHINE", 13, 140, 11, isPeak = true, maxScaledTarget = 22),
        MissionTemplate("r11_cyborg", "cyborgDefeat", "Derrotá a {n} rivales Cyborg", 46, 140, 11),
        MissionTemplate("r11_fever", "feverRally", "Alcanzá ¡FIEBRE! (peloteo ×10) {n} veces", 50, 140, 11),
        MissionTemplate("r11_spec_orb", "specialOrbs", "Activá {n} Orbes tácticos", 52, 140, 11),
        MissionTemplate("r11_shield", "shieldSave", "Bloqueá {n} goles con Escudo Trasero", 24, 140, 11),
        MissionTemplate("r11_streak", "winStreak", "Lográ una racha de {n} victorias seguidas", 12, 140, 11, isPeak = true, maxScaledTarget = 24),
        MissionTemplate("r11_hard", "hardWin", "Ganá {n} partidos en dificultad Difícil", 25, 140, 11),

        // Rango 12 — MÍTICA (165 ◈)
        MissionTemplate("r12_smash", "smash", "Conectá {n} golpes Smash", 950, 165, 12),
        MissionTemplate("r12_points", "points", "Anotá {n} puntos totales", 820, 165, 12),
        MissionTemplate("r12_wins", "wins", "Ganá {n} partidos en modo 1J", 52, 165, 12),
        MissionTemplate("r12_furious", "furious", "Lanzá {n} Pelotas Furiosas", 135, 165, 12),
        MissionTemplate("r12_clean", "cleanWin", "Ganá {n} partidos con Valla Invicta", 14, 165, 12),
        MissionTemplate("r12_surv_run", "survivalRun", "Lográ {n} golpes seguidos ante MACHINE", 85, 165, 12, isPeak = true, maxScaledTarget = 140),
        MissionTemplate("r12_rally", "rally", "Lográ un peloteo de {n} golpes", 54, 165, 12, isPeak = true, maxScaledTarget = 90),
        MissionTemplate("r12_orbs", "orbs", "Recogé {n} Orbes de Poder", 200, 165, 12),
        MissionTemplate("r12_surv_tot", "survivalTotal", "Conectá {n} golpes totales ante MACHINE", 950, 165, 12),
        MissionTemplate("r12_machine_pt", "machineBeat", "Superá a MACHINE (anotá punto) {n} veces", 32, 165, 12)
    )

    val ORB_TYPES: List<OrbDef> = listOf(
        OrbDef("big", "+", 0xFF22C55E.toInt(), "Paleta Gigante", "¡PALETA GIGANTE!", "Agranda tu paleta un +42% durante 7.5 segundos."),
        OrbDef("shield", "◆", 0xFF38BDF8.toInt(), "Escudo Trasero", "¡ESCUDO ACTIVO!", "Barrera detrás de tu arco que bloquea 1 gol y devuelve la pelota."),
        OrbDef("charge", "⚡", 0xFFFACC15.toInt(), "Sobrecarga", "¡+50% PODER!", "Carga +50% instantáneo en tu Barra de Poder."),
        OrbDef("shrink", "−", 0xFFF472B6.toInt(), "Rival Encogido", "¡RIVAL ENCOGIDO!", "Reduce la paleta de tu rival un 28% durante 6.5 segundos."),
        OrbDef("freeze", "❄", 0xFF67E8F9.toInt(), "Hielo Rival", "¡RIVAL CONGELADO!", "Ralentiza al rival a la mitad de velocidad durante 4.5 segundos."),
        OrbDef("turbo", "»", 0xFFFB923C.toInt(), "Bola Turbo", "¡BOLA TURBO!", "Dispara la pelota de golpe al arco rival con un +32% de velocidad."),
        OrbDef("magnet", "◎", 0xFFC084FC.toInt(), "Curva Fantasma", "¡CURVA FANTASMA!", "Aplica una curva pronunciada e impredecible hacia el lado rival."),
        OrbDef("goldorb", "◈", 0xFFFDE047.toInt(), "Orbe Dorado", "¡+8 ◈ Y +25% PODER!", "Otorga +8 Créditos, +10 XP y +25% de Barra de Poder al instante."),
        OrbDef("overdrive", "★", 0xFFF97316.toInt(), "Furia Instantánea", "¡FURIA AL 100%!", "Llena tu Barra de Poder al 100% al instante para tu próximo golpe."),
        OrbDef("slowmo", "◷", 0xFF818CF8.toInt(), "Cámara Lenta", "¡BOLA LENTA!", "Frena la pelota un 35% y apaga su furia para recuperar el control."),
        OrbDef("phantom", "◇", 0xFFE879F9.toInt(), "Bola Fantasma", "¡BOLA FANTASMA!", "Vuelve la pelota casi invisible durante 3.2s (parpadea al acercarse)."),
        OrbDef("warp", "⇄", 0xFF2DD4BF.toInt(), "Salto Cuántico", "¡TELETRANSPORTE!", "Teletransporta la pelota a otra altura rumbo al rival por sorpresa."),
        OrbDef("vortex", "✺", 0xFFA3E635.toInt(), "Zig-Zag Caótico", "¡ZIG-ZAG CAÓTICO!", "Hace oscilar la trayectoria en ondas impredecibles durante 3.5s."),
        OrbDef("siphon", "▼", 0xFFFB7185.toInt(), "Drenaje de Poder", "¡DRENAJE +5 ◈!", "Frena al rival 3.5s, absorbe energía (+35% Poder) y suma +5 ◈ y +6 XP.")
    )

    val MUSIC_TRACKS: Map<String, MusicTrackDef> = linkedMapOf(
        "neon" to MusicTrackDef(
            "neon", 116, WaveType.SAWTOOTH, WaveType.TRIANGLE, 2100f, 460f, 0.11f, 0.22f, 0.72f, 0.78f,
            intArrayOf(69, 72, 76, 79, 76, 72, 76, 72, 65, 69, 72, 77, 72, 69, 72, 69, 67, 72, 76, 79, 76, 72, 76, 72, 67, 71, 74, 79, 74, 71, 74, 76),
            intArrayOf(45, 0, 45, 0, 45, 0, 45, 48, 41, 0, 41, 0, 41, 0, 41, 45, 48, 0, 48, 0, 48, 0, 48, 43, 43, 0, 43, 0, 43, 0, 47, 43)
        ),
        "retro89" to MusicTrackDef(
            "retro89", 134, WaveType.SQUARE, WaveType.TRIANGLE, 3400f, 900f, 0.095f, 0.24f, 0.56f, 0.68f,
            intArrayOf(72, 0, 76, 79, 0, 76, 72, 74, 76, 0, 79, 84, 0, 79, 76, 0, 77, 0, 81, 79, 0, 76, 72, 74, 76, 74, 72, 0, 74, 0, 79, 0),
            intArrayOf(48, 0, 55, 0, 48, 0, 55, 0, 45, 0, 52, 0, 45, 0, 52, 0, 41, 0, 48, 0, 43, 0, 50, 0, 48, 0, 43, 0, 48, 43, 48, 0)
        ),
        "fireice" to MusicTrackDef(
            "fireice", 128, WaveType.SQUARE, WaveType.SAWTOOTH, 1850f, 340f, 0.09f, 0.25f, 0.52f, 0.62f,
            intArrayOf(62, 0, 69, 0, 70, 69, 65, 0, 62, 0, 74, 0, 72, 0, 69, 0, 70, 0, 69, 65, 67, 0, 72, 0, 69, 67, 65, 64, 69, 0, 73, 0),
            intArrayOf(38, 38, 0, 38, 0, 38, 50, 0, 38, 38, 0, 38, 0, 41, 45, 0, 46, 46, 0, 46, 48, 48, 0, 48, 45, 45, 0, 45, 45, 0, 45, 0)
        ),
        "voltcity" to MusicTrackDef(
            "voltcity", 142, WaveType.SAWTOOTH, WaveType.SAWTOOTH, 2450f, 390f, 0.10f, 0.24f, 0.58f, 0.66f,
            intArrayOf(64, 67, 71, 64, 72, 71, 67, 65, 64, 67, 76, 75, 71, 67, 65, 64, 60, 64, 67, 72, 71, 67, 64, 60, 62, 65, 69, 71, 74, 71, 69, 65),
            intArrayOf(40, 40, 52, 40, 40, 40, 52, 41, 40, 40, 52, 40, 43, 40, 41, 40, 36, 36, 48, 36, 36, 36, 48, 36, 38, 38, 50, 38, 43, 41, 40, 39)
        ),
        "synthsunset" to MusicTrackDef(
            "synthsunset", 108, WaveType.TRIANGLE, WaveType.SAWTOOTH, 1900f, 420f, 0.14f, 0.19f, 0.80f, 0.78f,
            intArrayOf(72, 76, 79, 83, 79, 76, 79, 0, 74, 77, 81, 84, 81, 77, 81, 0, 72, 76, 79, 84, 83, 79, 76, 74, 71, 74, 79, 83, 79, 74, 76, 0),
            intArrayOf(48, 0, 48, 48, 0, 48, 48, 0, 41, 0, 41, 41, 0, 41, 45, 0, 45, 0, 45, 45, 0, 45, 48, 0, 43, 0, 43, 43, 0, 47, 43, 0)
        ),
        "codegrid" to MusicTrackDef(
            "codegrid", 132, WaveType.SQUARE, WaveType.SAWTOOTH, 1700f, 360f, 0.085f, 0.24f, 0.48f, 0.60f,
            intArrayOf(64, 0, 67, 64, 71, 0, 67, 64, 74, 0, 71, 67, 64, 67, 71, 0, 62, 0, 66, 62, 69, 0, 66, 62, 71, 0, 69, 66, 64, 0, 67, 0),
            intArrayOf(40, 40, 0, 40, 52, 0, 40, 43, 40, 40, 0, 40, 47, 0, 43, 40, 38, 38, 0, 38, 50, 0, 38, 42, 43, 43, 0, 43, 40, 0, 40, 0)
        ),
        "abyss" to MusicTrackDef(
            "abyss", 102, WaveType.SINE, WaveType.TRIANGLE, 1600f, 400f, 0.16f, 0.23f, 0.88f, 0.85f,
            intArrayOf(64, 0, 67, 71, 76, 0, 74, 71, 67, 0, 71, 74, 79, 0, 76, 74, 69, 0, 72, 76, 81, 0, 79, 76, 71, 0, 74, 76, 74, 71, 67, 0),
            intArrayOf(40, 0, 0, 40, 47, 0, 0, 47, 43, 0, 0, 43, 50, 0, 0, 47, 45, 0, 0, 45, 52, 0, 0, 48, 47, 0, 0, 47, 43, 0, 40, 0)
        ),
        "volcano" to MusicTrackDef(
            "volcano", 138, WaveType.SAWTOOTH, WaveType.SAWTOOTH, 1950f, 320f, 0.095f, 0.26f, 0.46f, 0.56f,
            intArrayOf(62, 62, 65, 69, 0, 68, 65, 62, 74, 0, 73, 69, 65, 69, 68, 65, 62, 65, 68, 69, 74, 0, 77, 74, 73, 69, 68, 65, 62, 0, 65, 68),
            intArrayOf(38, 38, 38, 0, 38, 50, 38, 0, 38, 38, 41, 0, 44, 0, 41, 38, 38, 38, 38, 0, 45, 0, 44, 41, 38, 0, 45, 45, 38, 0, 41, 0)
        ),
        "sakura" to MusicTrackDef(
            "sakura", 112, WaveType.TRIANGLE, WaveType.SINE, 2300f, 520f, 0.15f, 0.24f, 0.78f, 0.80f,
            intArrayOf(76, 0, 74, 71, 76, 0, 81, 0, 83, 81, 76, 74, 71, 0, 74, 0, 76, 0, 81, 83, 86, 0, 83, 81, 76, 74, 71, 69, 71, 0, 76, 0),
            intArrayOf(45, 0, 52, 0, 45, 0, 52, 0, 47, 0, 54, 0, 47, 0, 54, 0, 50, 0, 57, 0, 50, 0, 57, 0, 52, 0, 47, 0, 45, 0, 52, 0)
        ),
        "royal" to MusicTrackDef(
            "royal", 124, WaveType.SAWTOOTH, WaveType.TRIANGLE, 2600f, 540f, 0.11f, 0.23f, 0.66f, 0.72f,
            intArrayOf(69, 73, 76, 81, 0, 76, 73, 76, 74, 78, 81, 86, 0, 81, 78, 74, 76, 80, 83, 88, 0, 83, 80, 76, 81, 76, 73, 69, 76, 0, 81, 0),
            intArrayOf(45, 0, 45, 52, 45, 0, 52, 0, 50, 0, 50, 57, 50, 0, 57, 0, 52, 0, 52, 59, 52, 0, 59, 0, 45, 0, 52, 0, 45, 52, 45, 0)
        ),
        "glacier" to MusicTrackDef(
            "glacier", 118, WaveType.TRIANGLE, WaveType.SINE, 2800f, 440f, 0.15f, 0.24f, 0.82f, 0.84f,
            intArrayOf(73, 76, 80, 85, 0, 80, 76, 80, 71, 75, 78, 83, 0, 78, 75, 78, 69, 73, 76, 81, 0, 76, 73, 76, 68, 71, 76, 80, 78, 75, 73, 0),
            intArrayOf(49, 0, 56, 0, 49, 0, 56, 0, 47, 0, 54, 0, 47, 0, 54, 0, 45, 0, 52, 0, 45, 0, 52, 0, 44, 0, 51, 0, 47, 0, 49, 0)
        ),
        "toxic" to MusicTrackDef(
            "toxic", 136, WaveType.SQUARE, WaveType.SAWTOOTH, 1650f, 310f, 0.09f, 0.26f, 0.44f, 0.56f,
            intArrayOf(66, 0, 67, 66, 73, 0, 70, 67, 66, 0, 78, 0, 73, 70, 67, 66, 67, 0, 70, 73, 74, 0, 73, 70, 67, 66, 64, 66, 70, 0, 73, 0),
            intArrayOf(42, 42, 0, 42, 43, 0, 42, 40, 42, 42, 54, 0, 42, 43, 42, 0, 43, 43, 0, 43, 46, 0, 43, 42, 40, 40, 0, 42, 43, 42, 42, 0)
        ),
        "nebula" to MusicTrackDef(
            "nebula", 110, WaveType.SINE, WaveType.TRIANGLE, 1950f, 410f, 0.16f, 0.23f, 0.90f, 0.86f,
            intArrayOf(62, 69, 74, 77, 81, 0, 77, 74, 65, 72, 77, 81, 84, 0, 81, 77, 67, 74, 79, 82, 86, 0, 82, 79, 69, 76, 81, 85, 81, 76, 74, 0),
            intArrayOf(38, 0, 45, 0, 50, 0, 45, 0, 41, 0, 48, 0, 53, 0, 48, 0, 43, 0, 50, 0, 55, 0, 50, 0, 45, 0, 52, 0, 45, 0, 38, 0)
        ),
        "arcade84" to MusicTrackDef(
            "arcade84", 144, WaveType.SQUARE, WaveType.SQUARE, 3600f, 760f, 0.085f, 0.16f, 0.48f, 0.54f,
            intArrayOf(67, 71, 74, 79, 74, 71, 74, 79, 72, 76, 79, 84, 79, 76, 79, 0, 74, 78, 81, 86, 81, 78, 74, 71, 72, 74, 76, 79, 83, 0, 79, 0),
            intArrayOf(43, 55, 43, 55, 43, 55, 43, 50, 48, 60, 48, 60, 48, 60, 48, 55, 50, 62, 50, 62, 50, 62, 50, 57, 48, 50, 52, 55, 43, 50, 43, 0)
        ),
        "bloodmoon" to MusicTrackDef(
            "bloodmoon", 130, WaveType.SAWTOOTH, WaveType.SAWTOOTH, 1780f, 340f, 0.10f, 0.25f, 0.62f, 0.68f,
            intArrayOf(60, 0, 67, 68, 67, 63, 62, 0, 60, 0, 72, 71, 68, 67, 63, 0, 65, 0, 72, 74, 72, 68, 67, 65, 67, 71, 74, 75, 74, 71, 67, 0),
            intArrayOf(36, 36, 0, 36, 48, 0, 36, 39, 36, 36, 0, 36, 44, 0, 43, 39, 41, 41, 0, 41, 53, 0, 41, 44, 43, 43, 0, 43, 47, 0, 43, 39)
        ),
        "quantum" to MusicTrackDef(
            "quantum", 140, WaveType.SAWTOOTH, WaveType.TRIANGLE, 2900f, 480f, 0.105f, 0.23f, 0.60f, 0.70f,
            intArrayOf(71, 74, 78, 83, 78, 74, 81, 78, 67, 71, 74, 79, 74, 71, 78, 74, 69, 73, 76, 81, 76, 73, 79, 76, 66, 70, 73, 78, 82, 78, 74, 73),
            intArrayOf(47, 47, 59, 47, 47, 54, 47, 50, 43, 43, 55, 43, 43, 50, 43, 47, 45, 45, 57, 45, 45, 52, 45, 49, 42, 42, 54, 42, 46, 49, 47, 42)
        ),
        SURVIVAL_SKIN_ID to MusicTrackDef(
            SURVIVAL_SKIN_ID, 148, WaveType.SAWTOOTH, WaveType.SAWTOOTH, 2250f, 330f, 0.10f, 0.27f, 0.48f, 0.58f,
            intArrayOf(64, 64, 67, 64, 70, 69, 67, 64, 76, 0, 75, 71, 70, 67, 64, 62, 64, 67, 70, 71, 76, 0, 79, 76, 75, 71, 70, 67, 64, 0, 67, 70),
            intArrayOf(40, 40, 40, 52, 40, 40, 43, 40, 40, 40, 52, 40, 46, 43, 41, 40, 38, 38, 50, 38, 40, 40, 52, 40, 43, 43, 46, 43, 40, 40, 47, 43)
        )
    )
}
