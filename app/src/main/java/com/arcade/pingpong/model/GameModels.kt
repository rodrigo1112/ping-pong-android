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
    const val TOURNAMENT_WIN_SCORE = 5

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
    const val DAILY_MISSION_COUNT = 6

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
    TOURNAMENT("tournament"),
    VS_AI("vs-ai"),
    TWO_P("2p"),
    SURVIVAL("survival");

    companion object {
        fun fromKey(key: String?): GameMode = entries.find { it.key == key } ?: TOURNAMENT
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
    INTERMISSION,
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

data class TournamentRound(
    val index: Int,
    val stageName: String,
    val shortName: String,
    val skinId: String,
    val rivalName: String,
    val aiStyle: String,
    val unlockSkinId: String?,
    val ai: AiConfig
)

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
    val particles: IntArray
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

data class TournamentProgress(
    var currentRound: Int = 0,
    val completedRounds: BooleanArray = BooleanArray(4),
    var tournamentsWon: Int = 0
)

data class PlayerRecords(
    var tournamentsWon: Int = 0,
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
    var missionTier: Int = 1
)

data class AppSettings(
    var haptics: Boolean = true,
    var musicMuted: Boolean = false,
    var sfxMuted: Boolean = false,
    val powerUpsByMode: MutableMap<GameMode, Boolean> = mutableMapOf(
        GameMode.TOURNAMENT to true,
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
    val LEGACY_SKIN_MAP: Map<String, String> = mapOf(
        "cyber2099" to "voltcity",
        "matrixgrid" to "codegrid"
    )

    val SKIN_ORDER: List<String> = listOf(
        "neon", "retro89", "fireice", "voltcity",
        "synthsunset", "codegrid", "abyss", "volcano", "sakura", "royal"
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
            id = "retro89", name = "Retro Portátil 89", arenaTitle = "Retro Portátil 89", price = 0,
            unlockHint = "Ganá la Ronda 2 (Semifinal) del Torneo",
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
            id = "fireice", name = "Fuego vs. Hielo", arenaTitle = "Fuego vs. Hielo", price = 0,
            unlockHint = "Ganá la Ronda 3 (Final) del Torneo",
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
            id = "voltcity", name = "Metrópolis Volt", arenaTitle = "Metrópolis Volt", price = 0,
            unlockHint = "Ganá el Torneo completo (Ronda 4)",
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
        )
    )

    fun normalizeSkinId(id: String?): String? {
        if (id == null) return null
        val mapped = LEGACY_SKIN_MAP[id] ?: id
        return if (SKINS.containsKey(mapped)) mapped else null
    }

    fun getSkin(id: String): SkinTheme = SKINS[id] ?: SKINS.getValue("neon")

    val TRAIL_ORDER: List<String> = listOf(
        "classic", "prism", "pixel", "frost", "venom", "gold", "plasma", "eclipse"
    )

    val TRAILS: Map<String, BallTrailDef> = linkedMapOf(
        "classic" to BallTrailDef("classic", "Estela Clásica", 0, "Se adapta automáticamente a la cancha activa", 0xFF0B0F19.toInt(), 0xFF22D3EE.toInt(), 0xFFF472B6.toInt()),
        "prism" to BallTrailDef("prism", "Prisma Neón", 350, "Destellos multicolores vibrantes en cada rebote", 0xFF22D3EE.toInt(), 0xFFA78BFA.toInt(), 0xFFFACC15.toInt()),
        "pixel" to BallTrailDef("pixel", "Cubos 8-Bit", 550, "Estela geométrica de píxeles sólidos arcade", 0xFF22D3EE.toInt(), 0xFF0B0F19.toInt(), 0xFF38BDF8.toInt()),
        "frost" to BallTrailDef("frost", "Cristal Helado", 800, "Rastro glacial blanco y azul celeste", 0xFF0C4A6E.toInt(), 0xFF38BDF8.toInt(), 0xFFE0F2FE.toInt()),
        "venom" to BallTrailDef("venom", "Ácido Neón", 1150, "Estela fosforescente verde eléctrico", 0xFF052E16.toInt(), 0xFF22C55E.toInt(), 0xFFBEF264.toInt()),
        "gold" to BallTrailDef("gold", "Polvo Dorado", 1600, "Rastro luminoso de oro para campeones", 0xFF422006.toInt(), 0xFFF59E0B.toInt(), 0xFFFEF08A.toInt()),
        "plasma" to BallTrailDef("plasma", "Plasma Violeta", 2200, "Núcleo púrpura y magenta de alta energía", 0xFF2E1065.toInt(), 0xFFA855F7.toInt(), 0xFFF472B6.toInt()),
        "eclipse" to BallTrailDef("eclipse", "Eclipse Solar", 3200, "Aura oscura rodeada de anillos dorados", 0xFF09090B.toInt(), 0xFFD97706.toInt(), 0xFFFEF08A.toInt())
    )

    val TOURNAMENT_ROUNDS: List<TournamentRound> = listOf(
        TournamentRound(
            index = 0, stageName = "CUARTOS DE FINAL", shortName = "Cuartos", skinId = "neon",
            rivalName = "Centinela Neón", aiStyle = "IA Inicial · Velocidad moderada y margen amplio",
            unlockSkinId = null,
            ai = AiConfig(310f, 1900f, 0.32f, 74f, 0.0f, 0.25f, 0.11f)
        ),
        TournamentRound(
            index = 1, stageName = "SEMIFINAL", shortName = "Semifinal", skinId = "retro89",
            rivalName = "Táctico 89", aiStyle = "IA Táctica · Más veloz y busca ángulos con los bordes",
            unlockSkinId = "retro89",
            ai = AiConfig(425f, 2900f, 0.20f, 42f, 0.55f, 0.55f, 0.08f)
        ),
        TournamentRound(
            index = 2, stageName = "FINAL", shortName = "Final", skinId = "fireice",
            rivalName = "Titán Térmico", aiStyle = "IA Agresiva · Reacción rápida y anticipa rebotes en pared",
            unlockSkinId = "fireice",
            ai = AiConfig(530f, 4000f, 0.12f, 24f, 0.72f, 0.92f, 0.06f)
        ),
        TournamentRound(
            index = 3, stageName = "GRAN CAMPEÓN", shortName = "Campeón", skinId = "voltcity",
            rivalName = "Maestro Volt", aiStyle = "IA Maestra · Reflejos altos y lectura fina con margen humano",
            unlockSkinId = "voltcity",
            ai = AiConfig(620f, 4800f, 0.08f, 18f, 0.85f, 1.0f, 0.07f)
        )
    )

    val TROPHIES: List<TrophyDef> = listOf(
        TrophyDef("first_champion", "Primer Campeón", "Ganá 1 torneo completo", "★", "tournamentsWon", 1),
        TrophyDef("clean_sheet", "Valla Invicta", "Ganá un partido sin recibir ningún punto", "◆", "cleanSheet", 1),
        TrophyDef("unstoppable", "Imparable", "Conseguí una racha de 5 victorias seguidas", "⚡", "bestWinStreak", 5),
        TrophyDef("total_fury", "Furia Total", "Conectá 10 Súper Golpes acumulados", "▲", "totalSuperShots", 10),
        TrophyDef("ping_pong_legend", "Leyenda del Ping Pong", "Ganá 3 torneos completos", "♛", "tournamentsWon", 3),
        TrophyDef("rally_master", "Maestro del Peloteo", "Lográ un peloteo de 20 golpes en un punto", "∞", "maxRally", 20),
        TrophyDef("orb_hunter", "Cazador de Orbes", "Recogé 25 Orbes de Poder acumulados", "◎", "totalOrbs", 25),
        TrophyDef("smash_king", "Rey del Smash", "Conectá 50 golpes Smash acumulados", "✦", "totalSmashes", 50),
        TrophyDef("survivor_pro", "Superviviente Pro", "Alcanzá 25 golpes en Modo Supervivencia", "🔥", "survivalBest", 25),
        TrophyDef("high_rank", "Rango Veterano", "Alcanzá el Nivel 10 de jugador", "⬆", "playerLevel", 10),
        TrophyDef("collector", "Coleccionista", "Desbloqueá las 10 canchas/skins", "◈", "skinsCount", SKIN_ORDER.size),
        TrophyDef("daily_hero", "Constancia Neón", "Completá todas las Misiones Diarias en un día", "☀", "dailyComplete", 1)
    )

    fun missionRankLabel(rank: Int): String = when (rank) {
        1 -> "BÁSICA"
        2 -> "MEDIA"
        3 -> "DIFÍCIL"
        4 -> "EXPERTA"
        5 -> "MAESTRA"
        else -> "ÉLITE"
    }

    // 28 Misiones progresivas en 6 rangos de dificultad (6 activas ordenadas de Básica a Élite, escalando por Tier)
    val MISSION_POOL: List<MissionTemplate> = listOf(
        // Rango 1 — BÁSICA (25 ◈)
        MissionTemplate("r1_smash", "smash", "Conectá {n} golpes Smash", 14, 25, 1),
        MissionTemplate("r1_points", "points", "Anotá {n} puntos totales", 25, 25, 1),
        MissionTemplate("r1_matches", "matches", "Jugá {n} partidas completas", 4, 25, 1),
        MissionTemplate("r1_orbs", "orbs", "Recogé {n} Orbes de Poder", 6, 25, 1),

        // Rango 2 — MEDIA (35 ◈)
        MissionTemplate("r2_furious", "furious", "Lanzá {n} Pelotas Furiosas", 4, 35, 2),
        MissionTemplate("r2_wins", "wins", "Ganá {n} partidos", 4, 35, 2),
        MissionTemplate("r2_rally", "rally", "Lográ un peloteo de {n} golpes", 14, 35, 2, isPeak = true, maxScaledTarget = 32),
        MissionTemplate("r2_survival", "survivalRun", "Lográ {n} golpes en Supervivencia", 15, 35, 2, isPeak = true, maxScaledTarget = 55),
        MissionTemplate("r2_smash", "smash", "Conectá {n} golpes Smash", 24, 35, 2),

        // Rango 3 — DIFÍCIL (45 ◈)
        MissionTemplate("r3_points", "points", "Anotá {n} puntos totales", 55, 45, 3),
        MissionTemplate("r3_orbs", "orbs", "Recogé {n} Orbes de Poder", 12, 45, 3),
        MissionTemplate("r3_tourney", "tourneyWin", "Ganá {n} rondas del Torneo", 3, 45, 3),
        MissionTemplate("r3_shield", "shieldSave", "Bloqueá {n} goles con Escudo Trasero", 2, 45, 3),
        MissionTemplate("r3_wins", "wins", "Ganá {n} partidos", 6, 45, 3),

        // Rango 4 — EXPERTA (55 ◈)
        MissionTemplate("r4_smash", "smash", "Conectá {n} golpes Smash", 42, 55, 4),
        MissionTemplate("r4_furious", "furious", "Lanzá {n} Pelotas Furiosas", 9, 55, 4),
        MissionTemplate("r4_rally", "rally", "Lográ un peloteo de {n} golpes", 20, 55, 4, isPeak = true, maxScaledTarget = 36),
        MissionTemplate("r4_survival", "survivalRun", "Lográ {n} golpes en Supervivencia", 25, 55, 4, isPeak = true, maxScaledTarget = 60),
        MissionTemplate("r4_clean", "cleanWin", "Ganá {n} partidos con Valla Invicta", 1, 55, 4),

        // Rango 5 — MAESTRA (68 ◈)
        MissionTemplate("r5_points", "points", "Anotá {n} puntos totales", 95, 68, 5),
        MissionTemplate("r5_wins", "wins", "Ganá {n} partidos", 10, 68, 5),
        MissionTemplate("r5_orbs", "orbs", "Recogé {n} Orbes de Poder", 22, 68, 5),
        MissionTemplate("r5_matches", "matches", "Jugá {n} partidas completas", 11, 68, 5),
        MissionTemplate("r5_tourney", "tourneyWin", "Ganá {n} rondas del Torneo", 5, 68, 5),

        // Rango 6 — ÉLITE (85 ◈)
        MissionTemplate("r6_tourney_full", "tourneyFull", "Ganá {n} Torneo completo", 1, 85, 6),
        MissionTemplate("r6_smash", "smash", "Conectá {n} golpes Smash", 70, 85, 6),
        MissionTemplate("r6_furious", "furious", "Lanzá {n} Pelotas Furiosas", 15, 85, 6),
        MissionTemplate("r6_survival", "survivalRun", "Lográ {n} golpes en Supervivencia", 36, 85, 6, isPeak = true, maxScaledTarget = 70)
    )

    val ORB_TYPES: List<OrbDef> = listOf(
        OrbDef("big", "+", 0xFF22C55E.toInt(), "Paleta Gigante", "¡PALETA GIGANTE!", "Agranda tu paleta un +42% durante 7.5 segundos."),
        OrbDef("shield", "◆", 0xFF38BDF8.toInt(), "Escudo Trasero", "¡ESCUDO ACTIVO!", "Barrera detrás de tu arco que bloquea 1 gol y devuelve la pelota."),
        OrbDef("charge", "⚡", 0xFFFACC15.toInt(), "Sobrecarga", "¡+50% PODER!", "Carga +50% instantáneo en tu Barra de Poder."),
        OrbDef("shrink", "−", 0xFFF472B6.toInt(), "Rival Encogido", "¡RIVAL ENCOGIDO!", "Reduce la paleta de tu rival un 28% durante 6.5 segundos."),
        OrbDef("freeze", "❄", 0xFF67E8F9.toInt(), "Hielo Rival", "¡RIVAL CONGELADO!", "Ralentiza al rival a la mitad de velocidad durante 4.5 segundos."),
        OrbDef("turbo", "»", 0xFFFB923C.toInt(), "Bola Turbo", "¡BOLA TURBO!", "Dispara la pelota de golpe al arco rival con un +32% de velocidad."),
        OrbDef("magnet", "◎", 0xFFC084FC.toInt(), "Curva Fantasma", "¡CURVA FANTASMA!", "Aplica una curva pronunciada e impredecible hacia el lado rival."),
        OrbDef("goldorb", "◈", 0xFFFDE047.toInt(), "Orbe Dorado", "¡+8 ◈ Y +25% PODER!", "Otorga +8 Créditos, +10 XP y +25% de Barra de Poder al instante.")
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
        )
    )
}
