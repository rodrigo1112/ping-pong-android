package com.arcade.pingpong.engine

import com.arcade.pingpong.data.GameStorage
import com.arcade.pingpong.model.*
import java.util.Calendar
import kotlin.math.*
import kotlin.random.Random

enum class SfxEvent {
    PADDLE, SMASH, POWER_READY, SUPER_SHOT, ORB_PICKUP, SHIELD_BREAK,
    BUY, LEVEL_UP, UNLOCK, MATCH_UNLOCK, WALL, SCORE_PLAYER, SCORE_AI,
    COUNTDOWN_TICK, COUNTDOWN_GO, WIN, LOSE, CLICK
}

data class GameOverInfo(
    val title: String,
    val titleStyle: String, // "win", "lose", "record"
    val scoreText: String,
    val rewardsText: String?,
    val unlockBannerText: String?,
    val detailText: String?,
    val primaryBtnText: String,
    val extraBtnText: String?
)

interface EngineCallbacks {
    fun onPlaySfx(event: SfxEvent, param: Float = 0f)
    fun onSyncMusic(shouldPlay: Boolean, trackId: String)
    fun onHaptic(durationMs: Long)
    fun onUiChanged()
    fun onScoreChanged(bumpWho: String?)
    fun onPowerBarsChanged()
    fun onSkinChanged(skin: SkinTheme)
    fun onToast(kicker: String, title: String, icon: String, durationMs: Long)
    fun onStaticRenderNeeded()
    fun onLoopStateChanged(shouldRun: Boolean)
    fun onExitApp()
}

class PaddleState(val baseX: Float) {
    var prevX: Float = baseX
    var x: Float = baseX
    var y: Float = GameConstants.H / 2f - GameConstants.PADDLE_H / 2f
    var w: Float = GameConstants.PADDLE_W
    var h: Float = GameConstants.PADDLE_H
    var vy: Float = 0f
    var flash: Float = 0f
    var lunge: Float = 0f
    var lungeTarget: Float = 0f
    var smashForwardTimer: Float = 0f
    var smashSwipeTimer: Float = 0f
    var smashSwipeDir: Int = 0
    var smashFlash: Float = 0f
    var power: Float = 0f
    var sizeTimer: Float = 0f
    var freezeTimer: Float = 0f
    var shield: Boolean = false

    // AI state
    var target: Float = GameConstants.H / 2f
    var reactTimer: Float = 0f
    var thinkTimer: Float = 0f
    var errorOffset: Float = 0f
    var lastDir: Int = 0
    var aimDir: Int = 1

    fun reset() {
        prevX = baseX; x = baseX
        h = GameConstants.PADDLE_H
        y = GameConstants.H / 2f - GameConstants.PADDLE_H / 2f
        vy = 0f; flash = 0f; lunge = 0f; lungeTarget = 0f
        smashForwardTimer = 0f; smashSwipeTimer = 0f; smashSwipeDir = 0; smashFlash = 0f
        sizeTimer = 0f; freezeTimer = 0f; shield = false
    }
}

class BallState {
    var x: Float = GameConstants.W / 2f
    var y: Float = GameConstants.H / 2f
    var vx: Float = 0f
    var vy: Float = 0f
    var speed: Float = GameConstants.BALL_START_SPEED
    var baseSpeed: Float = GameConstants.BALL_START_SPEED
    var isSmash: Boolean = false
    var isFurious: Boolean = false
    var curve: Float = 0f
    var emberTimer: Float = 0f
    var ghostTimer: Float = 0f
    var zigzagTimer: Float = 0f
    var zigzagPhase: Float = 0f
    var lastHitBy: Int = 0 // 0=none, 1=player, 2=ai
}

class OrbState {
    var active: Boolean = false
    var type: String = "big"
    var symbol: String = "+"
    var color: Int = 0xFF22C55E.toInt()
    var label: String = ""
    var x: Float = GameConstants.W / 2f
    var y: Float = GameConstants.H / 2f
    var r: Float = GameConstants.ORB_RADIUS
    var pulse: Float = 0f
    var spawnTimer: Float = 7.0f
}

class RingEffect {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var r: Float = 8f
    var maxR: Float = 54f
    var life: Float = 0f
    var maxLife: Float = 0.3f
    var color: Int = 0xFF22D3EE.toInt()
}

class CalloutEffect {
    var active: Boolean = false
    var text: String = ""
    var x: Float = 0f
    var y: Float = 0f
    var color: Int = 0xFFFB923C.toInt()
    var life: Float = 0f
    var maxLife: Float = 0.75f
}

class TouchControl {
    var keyUp: Boolean = false
    var keyDown: Boolean = false
    var pointerActive: Boolean = false
    var pointerY: Float = GameConstants.H / 2f
    var pointerId: Int = -1
    var lastX: Float = 0f
    var lastY: Float = 0f
    var lastTimeMs: Long = 0L
    var anchorX: Float = 0f
    var swipeDistY: Float = 0f
    var swipeSignY: Int = 0
    var smoothVy: Float = 0f
    var smoothVxForward: Float = 0f

    fun reset() {
        keyUp = false; keyDown = false
        pointerActive = false
        pointerY = GameConstants.H / 2f
        pointerId = -1
        lastX = 0f; lastY = 0f; lastTimeMs = 0L; anchorX = 0f
        swipeDistY = 0f; swipeSignY = 0; smoothVy = 0f; smoothVxForward = 0f
    }

    fun clearActiveTouch() {
        keyUp = false; keyDown = false
        pointerId = -1
        smoothVy = 0f; smoothVxForward = 0f; swipeDistY = 0f; swipeSignY = 0
    }
}

class PongEngine(
    private val storage: GameStorage,
    private val callbacks: EngineCallbacks,
    private val rng: Random = Random.Default
) {
    val stateLock = Any()

    // Persistent data
    val settings: AppSettings = storage.loadSettings()
    val unlockedSkins: MutableSet<String> = storage.loadUnlockedSkins()
    val unlockedTrails: MutableSet<String> = storage.loadUnlockedTrails()
    val records: PlayerRecords = storage.loadRecords()
    val unlockedTrophies: MutableSet<String> = storage.loadUnlockedTrophies()
    val profile: PlayerProfile = storage.loadProfile()
    var daily: DailyState = loadOrGenerateDaily()

    var equippedSkinId: String = storage.loadEquippedSkin().let {
        if (settings.adminMode || unlockedSkins.contains(it)) it else "neon"
    }
    var equippedTrailId: String = storage.loadEquippedTrail().let {
        if (settings.adminMode || unlockedTrails.contains(it)) it else "classic"
    }
    var activeSkinId: String = equippedSkinId
    var activeSkin: SkinTheme = GameCatalog.getSkin(activeSkinId)

    var difficulty: Difficulty = storage.loadDifficulty()
        private set
    var survivalBest: Int = storage.loadSurvivalBest()

    // Live match state
    var state: GameState = GameState.MENU
    var pausedFrom: GameState? = null
    var mode: GameMode = GameMode.VS_AI
    var scorePlayer: Int = 0
    var scoreAi: Int = 0
    var winScore: Int = GameConstants.QUICK_WIN_SCORE
    var survivalHits: Int = 0
    var survivalLevel: Int = 1
    var survivalNewRecord: Boolean = false
    var countdown: Float = 0f
    var lastCountShown: Int = 0
    var serveDir: Int = 1
    var rally: Int = 0
    var shake: Float = 0f
    var hitStop: Float = 0f
    var matchCoins: Int = 0
    var matchXp: Int = 0
    var currentRivalName: String = GameCatalog.CYBORG_RIVALS[0]

    // UI metadata
    var shopTab: String = "arenas"
        private set
    var orbsGuideReturnState: GameState = GameState.MENU
    var resetConfirmArmed: Boolean = false
    var lastGameOverInfo: GameOverInfo? = null
    private var lastBackPressMs: Long = -9999L
    private var appInBackground: Boolean = false

    // Entities & zero-GC pools
    val player = PaddleState(GameConstants.PADDLE_MARGIN)
    val ai = PaddleState(GameConstants.W - GameConstants.PADDLE_MARGIN - GameConstants.PADDLE_W)
    val ball = BallState()
    val orb = OrbState()
    val controls = Array(2) { TouchControl() }

    val trailX = FloatArray(GameConstants.TRAIL_LENGTH)
    val trailY = FloatArray(GameConstants.TRAIL_LENGTH)
    val trailState = ByteArray(GameConstants.TRAIL_LENGTH)
    var trailHead: Int = 0
    var trailCount: Int = 0

    val pX = FloatArray(GameConstants.MAX_PARTICLES)
    val pY = FloatArray(GameConstants.MAX_PARTICLES)
    val pVx = FloatArray(GameConstants.MAX_PARTICLES)
    val pVy = FloatArray(GameConstants.MAX_PARTICLES)
    val pLife = FloatArray(GameConstants.MAX_PARTICLES)
    val pInvMax = FloatArray(GameConstants.MAX_PARTICLES)
    val pSize = FloatArray(GameConstants.MAX_PARTICLES)
    val pColor = ByteArray(GameConstants.MAX_PARTICLES)
    var particleCount: Int = 0

    val rings = Array(GameConstants.MAX_RINGS) { RingEffect() }
    private var nextRingSlot: Int = 0

    val callouts = Array(GameConstants.MAX_CALLOUTS) { CalloutEffect() }
    private var nextCalloutSlot: Int = 0

    private val survivalAiCfg = AiConfig(340f, 2200f, 0.22f, 32f, 0.25f, 0.85f, 0.03f)

    fun init() {
        synchronized(stateLock) {
            currentRivalName = pickRandomCyborgRival()
            checkTrophies(notify = false)
            applySkin(equippedSkinId)
            resetPaddles()
            resetBall(preserveSurvivalSpeed = false)
            if (!storage.isOnboarded()) {
                state = GameState.ONBOARDING
            } else {
                state = GameState.MENU
            }
            callbacks.onUiChanged()
            callbacks.onScoreChanged(null)
            callbacks.onPowerBarsChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun shouldRunLoop(): Boolean =
        !appInBackground && (state == GameState.PLAYING || state == GameState.COUNTDOWN)

    private fun syncLoopAndMusic() {
        val run = shouldRunLoop()
        callbacks.onLoopStateChanged(run)
        callbacks.onSyncMusic(run && !settings.musicMuted, activeSkinId)
    }

    fun areOrbsEnabledForMode(m: GameMode): Boolean = settings.powerUpsByMode[m] == true

    fun toggleOrbsForMode(m: GameMode) {
        synchronized(stateLock) {
            settings.powerUpsByMode[m] = !areOrbsEnabledForMode(m)
            storage.saveSettings(settings)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            callbacks.onUiChanged()
        }
    }

    fun toggleMusicMute() {
        synchronized(stateLock) {
            settings.musicMuted = !settings.musicMuted
            storage.saveSettings(settings)
            if (!settings.sfxMuted) callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
        }
    }

    fun toggleSfxMute() {
        synchronized(stateLock) {
            settings.sfxMuted = !settings.sfxMuted
            storage.saveSettings(settings)
            if (!settings.sfxMuted) callbacks.onPlaySfx(SfxEvent.CLICK)
            callbacks.onUiChanged()
        }
    }

    fun toggleHaptics() {
        synchronized(stateLock) {
            settings.haptics = !settings.haptics
            storage.saveSettings(settings)
            if (settings.haptics) callbacks.onHaptic(25L)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            callbacks.onUiChanged()
        }
    }

    fun selectDifficulty(diff: Difficulty) {
        synchronized(stateLock) {
            difficulty = diff
            storage.saveDifficulty(diff)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            callbacks.onUiChanged()
        }
    }

    fun hasSkinAccess(skinId: String): Boolean {
        val skin = GameCatalog.SKINS[skinId] ?: return false
        if (skin.exclusive) return false
        return settings.adminMode || unlockedSkins.contains(skinId)
    }

    fun hasTrailAccess(trailId: String): Boolean {
        if (!GameCatalog.TRAILS.containsKey(trailId)) return false
        return settings.adminMode || unlockedTrails.contains(trailId)
    }

    fun toggleAdminMode() {
        synchronized(stateLock) {
            settings.adminMode = !settings.adminMode
            storage.saveSettings(settings)
            if (settings.adminMode) {
                callbacks.onPlaySfx(SfxEvent.UNLOCK)
                callbacks.onToast(
                    "MODO ADMIN ACTIVADO",
                    "Acceso total a las ${GameCatalog.SKIN_ORDER.size} Arenas y ${GameCatalog.TRAIL_ORDER.size} Estelas",
                    "★",
                    2800L
                )
            } else {
                if (!unlockedSkins.contains(equippedSkinId)) {
                    equippedSkinId = "neon"
                    storage.saveEquippedSkin("neon")
                    if (mode != GameMode.SURVIVAL) applySkin("neon")
                }
                if (!unlockedTrails.contains(equippedTrailId)) {
                    equippedTrailId = "classic"
                    storage.saveEquippedTrail("classic")
                }
                callbacks.onPlaySfx(SfxEvent.CLICK)
                callbacks.onToast("MODO ADMIN DESACTIVADO", "Volviste a tus ítems desbloqueados", "↺", 2400L)
            }
            callbacks.onUiChanged()
        }
    }

    fun selectShopTab(tab: String) {
        synchronized(stateLock) {
            shopTab = if (tab == "trails") "trails" else "arenas"
            callbacks.onPlaySfx(SfxEvent.CLICK)
            callbacks.onUiChanged()
        }
    }

    fun dismissOnboarding() {
        synchronized(stateLock) {
            storage.setOnboarded(true)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            goToMenuInternal()
        }
    }

    fun openOnboarding() {
        synchronized(stateLock) {
            state = GameState.ONBOARDING
            callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun openQuickPlayMenu() {
        synchronized(stateLock) {
            mode = GameMode.VS_AI
            state = GameState.QUICKPLAY
            currentRivalName = pickRandomCyborgRival()
            applySkin(equippedSkinId)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun openSetup2PMenu() {
        synchronized(stateLock) {
            mode = GameMode.TWO_P
            state = GameState.SETUP_2P
            currentRivalName = "J2"
            applySkin(equippedSkinId)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun openSetupSurvivalMenu() {
        synchronized(stateLock) {
            mode = GameMode.SURVIVAL
            state = GameState.SETUP_SURVIVAL
            currentRivalName = GameCatalog.SURVIVAL_RIVAL_NAME
            applySkin(GameCatalog.SURVIVAL_SKIN_ID)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun openOrbsGuide(returnState: GameState = state) {
        synchronized(stateLock) {
            orbsGuideReturnState = returnState
            state = GameState.ORBS_GUIDE
            callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun closeOrbsGuide() {
        synchronized(stateLock) {
            callbacks.onPlaySfx(SfxEvent.CLICK)
            when (orbsGuideReturnState) {
                GameState.QUICKPLAY -> {
                    mode = GameMode.VS_AI; state = GameState.QUICKPLAY; applySkin(equippedSkinId)
                    syncLoopAndMusic(); callbacks.onUiChanged(); callbacks.onStaticRenderNeeded()
                }
                GameState.SETUP_2P -> {
                    mode = GameMode.TWO_P; state = GameState.SETUP_2P; applySkin(equippedSkinId)
                    syncLoopAndMusic(); callbacks.onUiChanged(); callbacks.onStaticRenderNeeded()
                }
                GameState.SETUP_SURVIVAL -> {
                    mode = GameMode.SURVIVAL; state = GameState.SETUP_SURVIVAL
                    currentRivalName = GameCatalog.SURVIVAL_RIVAL_NAME
                    applySkin(GameCatalog.SURVIVAL_SKIN_ID)
                    syncLoopAndMusic(); callbacks.onUiChanged(); callbacks.onStaticRenderNeeded()
                }
                GameState.SETTINGS -> {
                    state = GameState.SETTINGS; applySkin(equippedSkinId)
                    syncLoopAndMusic(); callbacks.onUiChanged(); callbacks.onStaticRenderNeeded()
                }
                else -> goToMenuInternal()
            }
        }
    }

    fun openMissionsMenu() {
        synchronized(stateLock) {
            ensureTodayDaily()
            state = GameState.MISSIONS
            applySkin(equippedSkinId)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun openSkinsMenu() {
        synchronized(stateLock) {
            state = GameState.SKINS
            applySkin(equippedSkinId)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun openTrophiesMenu() {
        synchronized(stateLock) {
            state = GameState.TROPHIES
            applySkin(equippedSkinId)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun openSettingsMenu() {
        synchronized(stateLock) {
            resetConfirmArmed = false
            state = GameState.SETTINGS
            applySkin(equippedSkinId)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            syncLoopAndMusic()
            callbacks.onUiChanged()
            callbacks.onStaticRenderNeeded()
        }
    }

    fun goToMenu() {
        synchronized(stateLock) {
            callbacks.onPlaySfx(SfxEvent.CLICK)
            goToMenuInternal()
        }
    }

    private fun goToMenuInternal() {
        if (mode == GameMode.SURVIVAL) commitSurvivalRecord()
        state = GameState.MENU
        mode = GameMode.VS_AI
        scorePlayer = 0; scoreAi = 0
        survivalHits = 0; survivalLevel = 1; survivalNewRecord = false
        clearActiveTouches(); clearParticles(); clearCallouts(); clearRings()
        resetPaddles(); resetBall(false)
        applySkin(equippedSkinId)
        syncLoopAndMusic()
        callbacks.onScoreChanged(null)
        callbacks.onPowerBarsChanged()
        callbacks.onUiChanged()
        callbacks.onStaticRenderNeeded()
    }

    fun startMatch(modeOverride: GameMode? = null) {
        synchronized(stateLock) {
            if (modeOverride != null) mode = modeOverride
            scorePlayer = 0; scoreAi = 0
            survivalHits = 0; survivalLevel = 1; survivalNewRecord = false
            matchCoins = 0; matchXp = 0
            winScore = GameConstants.QUICK_WIN_SCORE

            when (mode) {
                GameMode.SURVIVAL -> {
                    currentRivalName = GameCatalog.SURVIVAL_RIVAL_NAME
                    applySkin(GameCatalog.SURVIVAL_SKIN_ID)
                }
                GameMode.VS_AI -> {
                    currentRivalName = pickRandomCyborgRival()
                    applySkin(equippedSkinId)
                }
                GameMode.TWO_P -> {
                    currentRivalName = "J2"
                    applySkin(equippedSkinId)
                }
            }

            clearParticles(); clearCallouts(); clearRings()
            resetPaddles()

            serveDir = if (mode == GameMode.SURVIVAL) -1 else if (rng.nextFloat() < 0.5f) -1 else 1
            startCountdownInternal(GameConstants.COUNTDOWN_TIME, preserveSurvivalSpeed = false)
            syncLoopAndMusic()
            callbacks.onScoreChanged(null)
            callbacks.onPowerBarsChanged()
            callbacks.onUiChanged()
        }
    }

    fun togglePause() {
        synchronized(stateLock) {
            if (state == GameState.PLAYING || state == GameState.COUNTDOWN) {
                pausedFrom = state
                state = GameState.PAUSED
                clearActiveTouches()
                callbacks.onPlaySfx(SfxEvent.CLICK)
                syncLoopAndMusic()
                callbacks.onPowerBarsChanged()
                callbacks.onUiChanged()
                callbacks.onStaticRenderNeeded()
            } else if (state == GameState.PAUSED) {
                state = pausedFrom ?: GameState.PLAYING
                callbacks.onPlaySfx(SfxEvent.CLICK)
                syncLoopAndMusic()
                callbacks.onPowerBarsChanged()
                callbacks.onUiChanged()
            }
        }
    }

    fun onAppPause() {
        synchronized(stateLock) {
            appInBackground = true
            clearActiveTouches()
            if (state == GameState.PLAYING || state == GameState.COUNTDOWN) {
                pausedFrom = state
                state = GameState.PAUSED
                callbacks.onUiChanged()
            }
            syncLoopAndMusic()
        }
    }

    fun onAppResume() {
        synchronized(stateLock) {
            appInBackground = false
            syncLoopAndMusic()
            if (!shouldRunLoop()) callbacks.onStaticRenderNeeded()
        }
    }

    fun handleSystemBack(nowMs: Long): Boolean {
        synchronized(stateLock) {
            if (state == GameState.PLAYING || state == GameState.COUNTDOWN || state == GameState.PAUSED) {
                togglePause()
                return true
            }
            if (state == GameState.ORBS_GUIDE) {
                closeOrbsGuide()
                return true
            }
            if (state != GameState.MENU) {
                if (state == GameState.ONBOARDING) storage.setOnboarded(true)
                goToMenuInternal()
                return true
            }
            if (nowMs - lastBackPressMs < 2200L) {
                callbacks.onExitApp()
                return false
            }
            lastBackPressMs = nowMs
            callbacks.onToast("SALIR", "Tocá Atrás otra vez para cerrar", "←", 2000L)
            return true
        }
    }

    fun tapResetProgress() {
        synchronized(stateLock) {
            if (!resetConfirmArmed) {
                resetConfirmArmed = true
                callbacks.onPlaySfx(SfxEvent.WALL)
                callbacks.onUiChanged()
                return
            }
            resetConfirmArmed = false
            storage.clearAllProgress()
            unlockedSkins.clear(); unlockedSkins.add("neon")
            unlockedTrails.clear(); unlockedTrails.add("classic")
            unlockedTrophies.clear()
            equippedSkinId = "neon"; equippedTrailId = "classic"
            records.totalWins = 0; records.totalHardWins = 0; records.currentWinStreak = 0; records.bestWinStreak = 0
            records.maxRally = 0; records.totalSuperShots = 0; records.totalSmashes = 0; records.totalOrbs = 0
            profile.coins = 0; profile.xp = 0; profile.level = 1; profile.dailyStreak = 0; profile.lastCompletedDay = ""; profile.missionTier = 1; profile.totalMissionsCompleted = 0
            settings.haptics = true
            settings.adminMode = false
            settings.powerUpsByMode[GameMode.VS_AI] = true
            settings.powerUpsByMode[GameMode.TWO_P] = true
            settings.powerUpsByMode[GameMode.SURVIVAL] = false
            survivalBest = 0
            daily = generateDailyMissions(getTodayKey(), tier = 1, wave = 1)
            storage.saveDaily(daily)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            callbacks.onToast("PROGRESO REINICIADO", "Todo volvió a cero", "↺", 2400L)
            goToMenuInternal()
        }
    }

    // ==========================================================
    //  Skins, Estelas, Recompensas, Misiones y Trofeos
    // ==========================================================
    fun cycleEquippedUnlockedSkin(): Boolean {
        synchronized(stateLock) {
            val unlockedOrdered = GameCatalog.SKIN_ORDER.filter { hasSkinAccess(it) }
            if (unlockedOrdered.size <= 1) {
                callbacks.onPlaySfx(SfxEvent.WALL)
                return false
            }
            val curIdx = unlockedOrdered.indexOf(equippedSkinId).coerceAtLeast(0)
            val nextId = unlockedOrdered[(curIdx + 1) % unlockedOrdered.size]
            equippedSkinId = nextId
            storage.saveEquippedSkin(nextId)
            applySkin(nextId)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            callbacks.onUiChanged()
            return true
        }
    }

    fun buyOrEquipSkin(skinId: String): Boolean {
        synchronized(stateLock) {
            val skin = GameCatalog.SKINS[skinId] ?: return false
            if (skin.exclusive) {
                callbacks.onPlaySfx(SfxEvent.WALL)
                return false
            }
            if (hasSkinAccess(skinId)) {
                equippedSkinId = skinId
                storage.saveEquippedSkin(skinId)
                applySkin(skinId)
                callbacks.onPlaySfx(SfxEvent.CLICK)
                callbacks.onUiChanged()
                return true
            }
            if (skin.price > 0 && profile.coins >= skin.price) {
                profile.coins -= skin.price
                storage.saveProfile(profile)
                unlockSkinInternal(skinId)
                equippedSkinId = skinId
                storage.saveEquippedSkin(skinId)
                applySkin(skinId)
                callbacks.onPlaySfx(SfxEvent.BUY)
                callbacks.onToast("ARENA DESBLOQUEADA", skin.name, "◈", 2500L)
                callbacks.onUiChanged()
                return true
            }
            callbacks.onPlaySfx(SfxEvent.WALL)
            return false
        }
    }

    fun buyOrEquipTrail(trailId: String): Boolean {
        synchronized(stateLock) {
            val tr = GameCatalog.TRAILS[trailId] ?: return false
            if (hasTrailAccess(trailId)) {
                equippedTrailId = trailId
                storage.saveEquippedTrail(trailId)
                callbacks.onPlaySfx(SfxEvent.CLICK)
                callbacks.onUiChanged()
                return true
            }
            if (tr.price > 0 && profile.coins >= tr.price) {
                profile.coins -= tr.price
                storage.saveProfile(profile)
                unlockedTrails.add(trailId)
                storage.saveUnlockedTrails(unlockedTrails)
                equippedTrailId = trailId
                storage.saveEquippedTrail(trailId)
                callbacks.onPlaySfx(SfxEvent.BUY)
                callbacks.onToast("ESTELA DESBLOQUEADA", tr.name, "★", 2500L)
                callbacks.onUiChanged()
                return true
            }
            callbacks.onPlaySfx(SfxEvent.WALL)
            return false
        }
    }

    private fun unlockSkinInternal(skinId: String?): Boolean {
        val skin = if (skinId != null) GameCatalog.SKINS[skinId] else null
        if (skinId == null || skin == null || skin.exclusive || unlockedSkins.contains(skinId)) return false
        unlockedSkins.add(skinId)
        storage.saveUnlockedSkins(unlockedSkins)
        checkTrophies(notify = true)
        return true
    }

    private fun applySkin(skinId: String) {
        val id = if (GameCatalog.SKINS.containsKey(skinId)) skinId else "neon"
        activeSkinId = id
        activeSkin = GameCatalog.getSkin(id)
        callbacks.onSkinChanged(activeSkin)
        if (!shouldRunLoop()) callbacks.onStaticRenderNeeded()
    }

    fun getDailyChestReward(): Int = min(340, 160 + profile.dailyStreak * 20 + (daily.tier - 1) * 15)

    fun claimDailyBonus(): Boolean {
        synchronized(stateLock) {
            ensureTodayDaily()
            if (daily.bonusClaimed) return false
            if (!daily.missions.all { it.done }) return false

            daily.bonusClaimed = true
            storage.saveDaily(daily)

            val today = getTodayKey()
            if (profile.lastCompletedDay == getYesterdayKey()) {
                profile.dailyStreak += 1
            } else if (profile.lastCompletedDay != today) {
                profile.dailyStreak = 1
            }
            profile.lastCompletedDay = today
            profile.missionTier = min(20, profile.missionTier + 1)

            val chestCoins = getDailyChestReward()
            grantRewards(chestCoins, 60, trackMatch = false)
            callbacks.onPlaySfx(SfxEvent.BUY)
            callbacks.onToast("COFRE ABIERTO · TANDA NV. ${profile.missionTier}", "+$chestCoins ◈ · Racha: ${profile.dailyStreak}d", "◈", 3000L)
            checkTrophies(notify = true, dailyComplete = true)
            callbacks.onUiChanged()
            return true
        }
    }

    fun startNextMissionWave(): Boolean {
        synchronized(stateLock) {
            ensureTodayDaily()
            if (!daily.bonusClaimed) return false
            val nextWave = daily.wave + 1
            daily = generateDailyMissions(getTodayKey(), tier = profile.missionTier, wave = nextWave)
            storage.saveDaily(daily)
            callbacks.onPlaySfx(SfxEvent.CLICK)
            callbacks.onToast("NUEVA TANDA NV. ${daily.tier}", "${GameConstants.DAILY_MISSION_COUNT} misiones más exigentes activas", "★", 2500L)
            callbacks.onUiChanged()
            return true
        }
    }

    private fun grantRewards(coins: Int, xp: Int, trackMatch: Boolean) {
        if (coins > 0) profile.coins += coins
        if (xp > 0) profile.xp += xp
        if (trackMatch) {
            matchCoins += coins
            matchXp += xp
        }

        var levelsGained = 0
        while (profile.xp >= GameConstants.xpForLevel(profile.level)) {
            profile.xp -= GameConstants.xpForLevel(profile.level)
            profile.level += 1
            profile.coins += 20
            levelsGained++
        }
        storage.saveProfile(profile)

        if (levelsGained > 0) {
            callbacks.onPlaySfx(SfxEvent.LEVEL_UP)
            callbacks.onToast(
                "¡SUBISTE DE NIVEL!",
                "Nivel ${profile.level} · ${GameConstants.getRankTitle(profile.level)} (+${levelsGained * 20} ◈)",
                "▲",
                2900L
            )
            checkTrophies(notify = true)
        }
    }

    private fun advanceDailyMission(metricName: String, amount: Int) {
        ensureTodayDaily()
        var changed = false
        for (i in daily.missions.indices) {
            val m = daily.missions[i]
            if (m.metric != metricName || m.done) continue
            val next = if (m.isPeak) max(m.progress, amount) else m.progress + amount
            if (next != m.progress) {
                m.progress = min(m.target, next)
                changed = true
            }
            if (m.progress >= m.target) {
                m.done = true
                profile.totalMissionsCompleted += 1
                grantRewards(m.reward, 25, trackMatch = false)
                checkTrophies(notify = true)
                callbacks.onPlaySfx(SfxEvent.UNLOCK)
                callbacks.onToast("MISIÓN COMPLETADA", "${m.title} (+${m.reward} ◈)", "✓", 2600L)
            }
        }
        if (changed) storage.saveDaily(daily)
    }

    private fun unlockTrophy(trophyId: String, notify: Boolean): Boolean {
        if (unlockedTrophies.contains(trophyId)) return false
        val trophy = GameCatalog.TROPHIES.find { it.id == trophyId } ?: return false
        unlockedTrophies.add(trophyId)
        storage.saveUnlockedTrophies(unlockedTrophies)
        if (notify) {
            grantRewards(25, 25, trackMatch = false)
            callbacks.onToast("TROFEO DESBLOQUEADO", "${trophy.name} (+25 ◈)", trophy.icon, 2900L)
            callbacks.onPlaySfx(SfxEvent.UNLOCK)
        }
        return true
    }

    private fun checkTrophies(notify: Boolean, cleanSheet: Boolean = false, dailyComplete: Boolean = false) {
        if (records.totalWins >= 15) unlockTrophy("cyborg_slayer", notify)
        if (cleanSheet) unlockTrophy("clean_sheet", notify)
        if (records.bestWinStreak >= 5) unlockTrophy("unstoppable", notify)
        if (records.totalSuperShots >= 10) unlockTrophy("total_fury", notify)
        if (records.totalHardWins >= 10) unlockTrophy("hard_legend", notify)
        if (records.maxRally >= 20) unlockTrophy("rally_master", notify)
        if (records.totalOrbs >= 25) unlockTrophy("orb_hunter", notify)
        if (records.totalOrbs >= 75) unlockTrophy("orb_master", notify)
        if (records.totalSmashes >= 50) unlockTrophy("smash_king", notify)
        if (survivalBest >= 25) unlockTrophy("survivor_pro", notify)
        if (profile.level >= 10) unlockTrophy("high_rank", notify)
        if (unlockedSkins.size >= GameCatalog.SKIN_ORDER.size) unlockTrophy("collector", notify)
        if (dailyComplete || daily.bonusClaimed) unlockTrophy("daily_hero", notify)
        if (profile.totalMissionsCompleted >= 25) unlockTrophy("mission_master", notify)
    }

    private fun recordOnePlayerMatchOutcome(playerWon: Boolean, opponentScore: Int) {
        advanceDailyMission("matches", 1)
        if (playerWon) {
            records.totalWins += 1
            if (mode == GameMode.VS_AI && difficulty == Difficulty.HARD) records.totalHardWins += 1
            records.currentWinStreak += 1
            if (records.currentWinStreak > records.bestWinStreak) {
                records.bestWinStreak = records.currentWinStreak
            }
            storage.saveRecords(records)
            advanceDailyMission("wins", 1)
            advanceDailyMission("cyborgDefeat", 1)
            advanceDailyMission("winStreak", records.currentWinStreak)
            if (mode == GameMode.VS_AI && difficulty == Difficulty.HARD) advanceDailyMission("hardWin", 1)
            if (opponentScore == 0) advanceDailyMission("cleanWin", 1)
            grantRewards(12, 25, trackMatch = true)
            checkTrophies(notify = true, cleanSheet = opponentScore == 0)
        } else {
            records.currentWinStreak = 0
            storage.saveRecords(records)
            grantRewards(3, 10, trackMatch = true)
        }
    }

    private fun commitSurvivalRecord(): Boolean {
        if (survivalHits > survivalBest) {
            survivalBest = survivalHits
            survivalNewRecord = true
            storage.saveSurvivalBest(survivalBest)
            checkTrophies(notify = true)
            return true
        }
        return false
    }

    // ==========================================================
    //  Entrada multitáctil nativa
    // ==========================================================
    fun setKeyMove(side: Int, isUp: Boolean, pressed: Boolean) {
        synchronized(stateLock) {
            val ctrl = controls[side.coerceIn(0, 1)]
            if (isUp) ctrl.keyUp = pressed else ctrl.keyDown = pressed
        }
    }

    fun triggerForwardLunge(side: Int) {
        synchronized(stateLock) {
            if (state != GameState.PLAYING && state != GameState.COUNTDOWN) return
            val paddle = if (side == 0) player else ai
            paddle.smashForwardTimer = GameConstants.SMASH_FORWARD_WINDOW
            paddle.lungeTarget = GameConstants.MAX_LUNGE_X
        }
    }

    fun beginPointerGesture(side: Int, fieldX: Float, fieldY: Float, pointerId: Int, nowMs: Long) {
        synchronized(stateLock) {
            val ctrl = controls[side]
            ctrl.pointerId = pointerId
            ctrl.pointerY = fieldY
            ctrl.pointerActive = true
            ctrl.lastX = fieldX
            ctrl.lastY = fieldY
            ctrl.anchorX = fieldX
            ctrl.lastTimeMs = nowMs
            ctrl.swipeDistY = 0f
            ctrl.swipeSignY = 0
            ctrl.smoothVy = 0f
            ctrl.smoothVxForward = 0f
        }
    }

    fun updatePointerGesture(side: Int, fieldX: Float, fieldY: Float, nowMs: Long) {
        synchronized(stateLock) {
            val ctrl = controls[side]
            val paddle = if (side == 0) player else ai
            val dir = if (side == 0) 1f else -1f
            if (ctrl.lastTimeMs == 0L) {
                beginPointerGesture(side, fieldX, fieldY, ctrl.pointerId, nowMs)
                return
            }

            val dtSec = ((nowMs - ctrl.lastTimeMs) / 1000f).coerceIn(0.004f, 0.1f)
            val dx = fieldX - ctrl.lastX
            val dy = fieldY - ctrl.lastY
            ctrl.pointerY = fieldY
            ctrl.pointerActive = true

            val dxForward = dx * dir
            ctrl.smoothVxForward = ctrl.smoothVxForward * 0.42f + (dxForward / dtSec) * 0.58f
            if ((fieldX - ctrl.anchorX) * dir < 0f) ctrl.anchorX = fieldX
            val forwardDisp = (fieldX - ctrl.anchorX) * dir
            if (forwardDisp > 4f) {
                paddle.lungeTarget = max(paddle.lungeTarget, (forwardDisp * 0.55f).coerceIn(0f, GameConstants.MAX_LUNGE_X))
            }
            if (ctrl.smoothVxForward >= GameConstants.SMASH_FORWARD_SPEED ||
                (forwardDisp >= GameConstants.SMASH_FORWARD_DISP && dxForward > 0.5f)
            ) {
                paddle.smashForwardTimer = GameConstants.SMASH_FORWARD_WINDOW
                paddle.lungeTarget = max(paddle.lungeTarget, GameConstants.MAX_LUNGE_X * 0.88f)
            }

            ctrl.smoothVy = ctrl.smoothVy * 0.4f + (dy / dtSec) * 0.6f
            val signY = if (dy > 0f) 1 else if (dy < 0f) -1 else 0
            if (signY != 0) {
                if (signY == ctrl.swipeSignY) {
                    ctrl.swipeDistY += abs(dy)
                } else if (abs(dy) > 2f) {
                    ctrl.swipeSignY = signY
                    ctrl.swipeDistY = abs(dy)
                }
            }
            if (abs(ctrl.smoothVy) >= GameConstants.SMASH_SWIPE_SPEED && ctrl.swipeDistY >= GameConstants.SMASH_SWIPE_DIST) {
                paddle.smashSwipeTimer = GameConstants.SMASH_SWIPE_WINDOW
                paddle.smashSwipeDir = if (ctrl.smoothVy > 0f) 1 else -1
            }

            ctrl.lastX = fieldX
            ctrl.lastY = fieldY
            ctrl.lastTimeMs = nowMs
        }
    }

    fun endPointerGesture(side: Int) {
        synchronized(stateLock) {
            controls[side].clearActiveTouch()
        }
    }

    private fun clearActiveTouches() {
        controls[0].clearActiveTouch()
        controls[1].clearActiveTouch()
    }

    // ==========================================================
    //  Reseteo de entidades y saque (sin bug de IA)
    // ==========================================================
    private fun resetPaddles() {
        player.reset(); ai.reset()
        player.power = 0f; ai.power = 0f
        resetAiForServe(servingTowardAi = false)
        controls[0].reset(); controls[1].reset()
    }

    private fun resetOrb() {
        orb.active = false
        orb.pulse = 0f
        orb.spawnTimer = randRange(GameConstants.ORB_SPAWN_MIN, GameConstants.ORB_SPAWN_MAX)
    }

    private fun resetAiForServe(servingTowardAi: Boolean) {
        ai.reactTimer = 0f
        ai.thinkTimer = 0f
        ai.errorOffset = 0f
        ai.lastDir = 0
        ai.aimDir = if (rng.nextFloat() < 0.5f) -1 else 1

        if (servingTowardAi && ball.vx > 0f && mode != GameMode.TWO_P) {
            val cfg = getActiveAiConfig()
            ai.lastDir = 1
            ai.reactTimer = 0f
            ai.thinkTimer = 0.07f
            ai.errorOffset = randRange(-1f, 1f) * min(cfg.error * 0.25f, 14f)
            ai.target = (predictBallY(ai.x - GameConstants.BALL_R) + ai.errorOffset)
                .coerceIn(ai.h * 0.5f, GameConstants.H - ai.h * 0.5f)
        } else {
            ai.target = GameConstants.H / 2f
        }
    }

    private fun resetBall(preserveSurvivalSpeed: Boolean) {
        ball.x = GameConstants.W / 2f
        ball.y = GameConstants.H / 2f
        ball.vx = 0f; ball.vy = 0f
        val startSpeed = if (preserveSurvivalSpeed && mode == GameMode.SURVIVAL) {
            min(GameConstants.BALL_START_SPEED + (survivalLevel - 1) * 26f, 700f)
        } else {
            GameConstants.BALL_START_SPEED
        }
        ball.baseSpeed = startSpeed
        ball.speed = startSpeed
        ball.isSmash = false; ball.isFurious = false; ball.curve = 0f; ball.emberTimer = 0f
        ball.ghostTimer = 0f; ball.zigzagTimer = 0f; ball.zigzagPhase = 0f; ball.lastHitBy = 0
        clearTrail()
        rally = 0; shake = 0f; hitStop = 0f
        resetOrb()
        resetAiForServe(servingTowardAi = false)
    }

    private fun startCountdownInternal(duration: Float, preserveSurvivalSpeed: Boolean) {
        resetBall(preserveSurvivalSpeed)
        state = GameState.COUNTDOWN
        countdown = duration
        lastCountShown = 0
    }

    private fun serve() {
        val angle = randRange(-GameConstants.SERVE_MAX_ANGLE, GameConstants.SERVE_MAX_ANGLE)
        ball.speed = ball.baseSpeed
        ball.isSmash = false; ball.isFurious = false; ball.curve = 0f
        ball.ghostTimer = 0f; ball.zigzagTimer = 0f; ball.zigzagPhase = 0f; ball.lastHitBy = 0
        ball.vx = serveDir * cos(angle) * ball.speed
        ball.vy = sin(angle) * ball.speed
        state = GameState.PLAYING
        resetAiForServe(servingTowardAi = ball.vx > 0f)
        callbacks.onPowerBarsChanged()
    }

    // ==========================================================
    //  Bucle de simulación fija (ZERO asignaciones de memoria)
    // ==========================================================
    fun update(dt: Float, nowMs: Long) {
        synchronized(stateLock) {
            if (state != GameState.PLAYING && state != GameState.COUNTDOWN) return

            if (hitStop > 0f) {
                hitStop = max(0f, hitStop - dt)
                updateParticles(dt * 0.35f)
                updateRings(dt * 0.6f)
                updateCallouts(dt * 0.5f)
                if (shake > 0f) shake = max(0f, shake - dt * 25f)
                return
            }

            if (state == GameState.COUNTDOWN) {
                updateHumanPaddle(player, controls[0], 1f, dt, nowMs)
                if (mode == GameMode.TWO_P) updateHumanPaddle(ai, controls[1], -1f, dt, nowMs)
                else updateAi(dt)

                countdown -= dt
                val shown = ceil(countdown).toInt()
                if (shown != lastCountShown && shown > 0) {
                    lastCountShown = shown
                    callbacks.onPlaySfx(SfxEvent.COUNTDOWN_TICK)
                }
                if (countdown <= 0f) {
                    callbacks.onPlaySfx(SfxEvent.COUNTDOWN_GO)
                    serve()
                }
            } else if (state == GameState.PLAYING) {
                updateHumanPaddle(player, controls[0], 1f, dt, nowMs)
                if (mode == GameMode.TWO_P) updateHumanPaddle(ai, controls[1], -1f, dt, nowMs)
                else updateAi(dt)

                updateOrb(dt)
                updateBall(dt)
                if (state == GameState.PLAYING) {
                    val code: Byte = if (ball.isFurious) 2 else if (ball.isSmash) 1 else 0
                    pushTrail(ball.x, ball.y, code)
                }
            }

            updateParticles(dt)
            updateRings(dt)
            updateCallouts(dt)
            if (shake > 0f) shake = max(0f, shake - dt * 40f)
            if (player.flash > 0f) player.flash = max(0f, player.flash - dt * 4.5f)
            if (ai.flash > 0f) ai.flash = max(0f, ai.flash - dt * 4.5f)
            if (player.smashFlash > 0f) player.smashFlash = max(0f, player.smashFlash - dt * 3.2f)
            if (ai.smashFlash > 0f) ai.smashFlash = max(0f, ai.smashFlash - dt * 3.2f)
        }
    }

    private fun updateHumanPaddle(paddle: PaddleState, ctrl: TouchControl, dir: Float, dt: Float, nowMs: Long) {
        val keyDir = (if (ctrl.keyDown) 1f else 0f) - (if (ctrl.keyUp) 1f else 0f)
        val speedScale = if (paddle.freezeTimer > 0f) 0.52f else 1f
        val targetVy = if (keyDir != 0f) {
            ctrl.pointerActive = false
            keyDir * GameConstants.PLAYER_SPEED * speedScale
        } else if (ctrl.pointerActive) {
            val diff = ctrl.pointerY - (paddle.y + paddle.h * 0.5f)
            val maxPtr = GameConstants.PLAYER_POINTER_SPEED * speedScale
            (diff * 22f * speedScale).coerceIn(-maxPtr, maxPtr)
        } else {
            0f
        }

        val smoothing = if (ctrl.pointerActive) 1f else 1f - 0.0001f.pow(dt)
        paddle.vy += (targetVy - paddle.vy) * smoothing
        paddle.y = (paddle.y + paddle.vy * dt).coerceIn(0f, GameConstants.H - paddle.h)
        if ((paddle.y == 0f && paddle.vy < 0f) || (paddle.y >= GameConstants.H - paddle.h && paddle.vy > 0f)) {
            paddle.vy = 0f
        }

        if (ctrl.lastTimeMs > 0L && nowMs - ctrl.lastTimeMs > 45L) {
            val decay = 0.002f.pow(dt)
            ctrl.smoothVy *= decay
            ctrl.smoothVxForward *= decay
            ctrl.swipeDistY *= decay
        }
        if (ctrl.pointerId != -1 || ctrl.pointerActive) {
            ctrl.anchorX += (ctrl.lastX - ctrl.anchorX) * min(1f, dt * 6.5f)
        }

        if (paddle.smashForwardTimer > 0f) {
            paddle.smashForwardTimer = max(0f, paddle.smashForwardTimer - dt)
        } else {
            paddle.lungeTarget = max(0f, paddle.lungeTarget - dt * 130f)
        }
        if (paddle.smashSwipeTimer > 0f) {
            paddle.smashSwipeTimer = max(0f, paddle.smashSwipeTimer - dt)
        }

        paddle.prevX = paddle.x
        paddle.lunge += (paddle.lungeTarget - paddle.lunge) * min(1f, dt * 26f)
        if (paddle.lunge < 0.15f && paddle.lungeTarget == 0f) paddle.lunge = 0f
        paddle.x = paddle.baseX + paddle.lunge * dir
    }

    private fun getActiveAiConfig(): AiConfig {
        return when (mode) {
            GameMode.SURVIVAL -> {
                val lvl = max(0, survivalLevel - 1)
                survivalAiCfg.maxSpeed = min(960f, 340f + lvl * 55f)
                survivalAiCfg.accel = min(6800f, 2200f + lvl * 380f)
                survivalAiCfg.reaction = max(0.03f, 0.22f - lvl * 0.022f)
                survivalAiCfg.error = max(4f, 32f - lvl * 3f)
                survivalAiCfg.edgeAim = min(0.85f, 0.2f + lvl * 0.08f)
                survivalAiCfg.wallAnticipation = min(1.0f, 0.7f + lvl * 0.06f)
                survivalAiCfg
            }
            else -> difficulty.ai
        }
    }

    private fun predictBallY(targetX: Float): Float {
        if (ball.vx == 0f) return ball.y
        val t = (targetX - ball.x) / ball.vx
        if (t < 0f) return ball.y
        val minY = GameConstants.BALL_R
        val span = GameConstants.H - 2f * GameConstants.BALL_R
        var rel = (ball.y + ball.vy * t - minY) % (2f * span)
        if (rel < 0f) rel += 2f * span
        return minY + if (rel > span) 2f * span - rel else rel
    }

    private fun updateAi(dt: Float) {
        val cfg = getActiveAiConfig()
        val center = ai.y + ai.h * 0.5f

        if (state == GameState.PLAYING) {
            val dir = if (ball.vx > 0f) 1 else if (ball.vx < 0f) -1 else 0
            val isServeBall = rally == 0

            if (dir != ai.lastDir) {
                ai.lastDir = dir
                ai.thinkTimer = 0f
                ai.aimDir = if (rng.nextFloat() < 0.5f) -1 else 1

                if (isServeBall && dir > 0) {
                    ai.reactTimer = 0f
                    ai.errorOffset = randRange(-1f, 1f) * min(cfg.error * 0.25f, 14f)
                } else {
                    ai.reactTimer = cfg.reaction * randRange(0.7f, 1.35f)
                    val speedFactor = 1f + ((ball.speed - GameConstants.BALL_START_SPEED) / GameConstants.BALL_START_SPEED) * 0.9f
                    ai.errorOffset = randRange(-1f, 1f) * cfg.error * speedFactor
                    if (rng.nextFloat() < cfg.mistakeChance) ai.errorOffset *= 1.75f
                }
            }

            if (ai.reactTimer > 0f) {
                ai.reactTimer -= dt
            } else {
                ai.thinkTimer -= dt
                if (ai.thinkTimer <= 0f) {
                    ai.thinkTimer = if (isServeBall) 0.06f else cfg.reaction * 0.6f
                    if (dir > 0) {
                        val targetX = ai.x - GameConstants.BALL_R
                        val exactY = predictBallY(targetX)
                        if (isServeBall) {
                            ai.target = (exactY + ai.errorOffset).coerceIn(ai.h * 0.5f, GameConstants.H - ai.h * 0.5f)
                        } else {
                            val distFrac = ((ai.x - ball.x) / GameConstants.W).coerceIn(0f, 1f)
                            val err = ai.errorOffset * (0.55f + 0.45f * distFrac)
                            var predictedY = exactY
                            if (cfg.wallAnticipation < 1f && ball.vx > 0f) {
                                val t = max(0f, (targetX - ball.x) / ball.vx)
                                val naiveY = (ball.y + ball.vy * t).coerceIn(GameConstants.BALL_R, GameConstants.H - GameConstants.BALL_R)
                                predictedY = naiveY + (exactY - naiveY) * cfg.wallAnticipation
                            }
                            val edgeOffset = if (cfg.edgeAim > 0f) -ai.aimDir * (ai.h * 0.34f) * cfg.edgeAim else 0f
                            ai.target = (predictedY + edgeOffset + err).coerceIn(ai.h * 0.5f, GameConstants.H - ai.h * 0.5f)
                        }
                    } else {
                        ai.target = GameConstants.H / 2f + (ball.y - GameConstants.H / 2f) * 0.3f
                    }
                }
            }
        } else {
            ai.target = GameConstants.H / 2f
        }

        val freezeScale = if (ai.freezeTimer > 0f) 0.48f else 1f
        val maxSpeed = cfg.maxSpeed * freezeScale
        val diff = ai.target - center
        val desired = if (abs(diff) < 5f) 0f else (diff * 7f).coerceIn(-maxSpeed, maxSpeed)
        val maxDv = cfg.accel * freezeScale * dt
        ai.vy += (desired - ai.vy).coerceIn(-maxDv, maxDv)
        ai.y += ai.vy * dt
        ai.prevX = ai.baseX; ai.x = ai.baseX
        if (ai.y < 0f) { ai.y = 0f; ai.vy = 0f }
        if (ai.y > GameConstants.H - ai.h) { ai.y = GameConstants.H - ai.h; ai.vy = 0f }
    }

    // ==========================================================
    //  Orbes de Poder (14 tipos)
    // ==========================================================
    private fun setPaddleHeight(p: PaddleState, targetH: Float) {
        val center = p.y + p.h * 0.5f
        p.h = targetH
        p.y = (center - p.h * 0.5f).coerceIn(0f, GameConstants.H - p.h)
    }

    fun applyOrbEffect(collector: PaddleState, rival: PaddleState, type: String) {
        when (type) {
            "big" -> {
                setPaddleHeight(collector, GameConstants.PADDLE_BIG_H)
                collector.sizeTimer = GameConstants.ORB_BIG_DURATION
            }
            "shrink" -> {
                setPaddleHeight(rival, GameConstants.PADDLE_SMALL_H)
                rival.sizeTimer = GameConstants.ORB_SHRINK_DURATION
            }
            "shield" -> collector.shield = true
            "charge" -> {
                val prev = collector.power
                collector.power = min(100f, collector.power + 50f)
                callbacks.onPowerBarsChanged()
                if (prev < 100f && collector.power >= 100f) callbacks.onPlaySfx(SfxEvent.POWER_READY)
            }
            "freeze" -> rival.freezeTimer = GameConstants.ORB_FREEZE_DURATION
            "turbo" -> {
                val dir = if (collector === player) 1f else -1f
                ball.speed = min(max(ball.speed * 1.32f, 860f), GameConstants.SMASH_MAX_SPEED)
                ball.isSmash = true
                val angle = atan2(ball.vy, max(1f, abs(ball.vx)))
                ball.vx = dir * cos(angle) * ball.speed
                ball.vy = sin(angle) * ball.speed
                shake = max(shake, 6f)
            }
            "magnet" -> {
                ball.isSmash = true
                ball.curve = (if (ball.y > GameConstants.H / 2f) -1f else 1f) * 340f
            }
            "goldorb" -> {
                val prev = collector.power
                collector.power = min(100f, collector.power + 25f)
                callbacks.onPowerBarsChanged()
                if (prev < 100f && collector.power >= 100f) callbacks.onPlaySfx(SfxEvent.POWER_READY)
                if (collector === player) grantRewards(8, 10, trackMatch = true)
            }
            "overdrive" -> {
                val prev = collector.power
                collector.power = 100f
                callbacks.onPowerBarsChanged()
                if (prev < 100f) callbacks.onPlaySfx(SfxEvent.POWER_READY)
            }
            "slowmo" -> {
                val curDirX = if (ball.vx >= 0f) 1f else -1f
                val angle = atan2(ball.vy, max(1f, abs(ball.vx)))
                ball.speed = max(300f, ball.speed * 0.65f)
                ball.isFurious = false
                ball.isSmash = false
                ball.curve = 0f
                ball.zigzagTimer = 0f
                ball.vx = curDirX * cos(angle) * ball.speed
                ball.vy = sin(angle) * ball.speed
            }
            "phantom" -> {
                ball.ghostTimer = GameConstants.ORB_GHOST_DURATION
            }
            "warp" -> {
                spawnRing(ball.x, ball.y, 56f, 0xFF2DD4BF.toInt(), 0.28f)
                val oldY = ball.y
                var newY = randRange(75f, GameConstants.H - 75f)
                if (abs(newY - oldY) < 140f) {
                    newY = if (oldY > GameConstants.H * 0.5f) randRange(75f, GameConstants.H * 0.34f)
                    else randRange(GameConstants.H * 0.66f, GameConstants.H - 75f)
                }
                ball.y = newY
                val dir = if (collector === player) 1f else -1f
                val angle = randRange(-0.42f, 0.42f)
                ball.vx = dir * cos(angle) * ball.speed
                ball.vy = sin(angle) * ball.speed
                clearTrail()
                spawnRing(ball.x, ball.y, 64f, 0xFF2DD4BF.toInt(), 0.32f)
                spawnSparks(ball.x, ball.y, dir, 14, GameConstants.COLOR_IDX_ACCENT, 1.25f)
                ai.thinkTimer = 0f
                shake = max(shake, 5.5f)
            }
            "vortex" -> {
                ball.zigzagTimer = GameConstants.ORB_ZIGZAG_DURATION
                ball.zigzagPhase = 0f
                val kick = if (ball.y > GameConstants.H * 0.5f) -140f else 140f
                ball.vy = (ball.vy + kick).coerceIn(-ball.speed * 0.72f, ball.speed * 0.72f)
                val vxMag = sqrt(max(1f, ball.speed * ball.speed - ball.vy * ball.vy))
                ball.vx = (if (ball.vx >= 0f) 1f else -1f) * vxMag
            }
            "siphon" -> {
                rival.freezeTimer = max(rival.freezeTimer, GameConstants.ORB_SIPHON_FREEZE_DURATION)
                if (rival.power > 0f) {
                    rival.power = max(0f, rival.power - 40f)
                }
                val prev = collector.power
                collector.power = min(100f, collector.power + 35f)
                callbacks.onPowerBarsChanged()
                if (prev < 100f && collector.power >= 100f) callbacks.onPlaySfx(SfxEvent.POWER_READY)
                if (collector === player) grantRewards(5, 6, trackMatch = true)
            }
        }
    }

    private fun updateOrb(dt: Float) {
        if (player.sizeTimer > 0f) {
            player.sizeTimer -= dt
            if (player.sizeTimer <= 0f) { player.sizeTimer = 0f; setPaddleHeight(player, GameConstants.PADDLE_H) }
        }
        if (ai.sizeTimer > 0f) {
            ai.sizeTimer -= dt
            if (ai.sizeTimer <= 0f) { ai.sizeTimer = 0f; setPaddleHeight(ai, GameConstants.PADDLE_H) }
        }
        if (player.freezeTimer > 0f) player.freezeTimer = max(0f, player.freezeTimer - dt)
        if (ai.freezeTimer > 0f) ai.freezeTimer = max(0f, ai.freezeTimer - dt)
        if (ball.ghostTimer > 0f) ball.ghostTimer = max(0f, ball.ghostTimer - dt)
        if (ball.zigzagTimer > 0f) ball.zigzagTimer = max(0f, ball.zigzagTimer - dt)

        if (!areOrbsEnabledForMode(mode)) {
            orb.active = false
            return
        }

        if (!orb.active) {
            orb.spawnTimer -= dt
            if (orb.spawnTimer <= 0f && rally >= 1) {
                val pick = GameCatalog.ORB_TYPES[rng.nextInt(GameCatalog.ORB_TYPES.size)]
                orb.active = true
                orb.type = pick.type
                orb.symbol = pick.symbol
                orb.color = pick.color
                orb.label = pick.label
                orb.x = randRange(GameConstants.W * 0.35f, GameConstants.W * 0.65f)
                orb.y = randRange(105f, GameConstants.H - 105f)
                orb.pulse = 0f
                spawnRing(orb.x, orb.y, 44f, orb.color, 0.3f)
            }
            return
        }

        orb.pulse += dt * 4.5f
        val dx = ball.x - orb.x
        val dy = ball.y - orb.y
        val hitR = orb.r + GameConstants.BALL_R + 2f
        if (dx * dx + dy * dy <= hitR * hitR) {
            val collectorIsPlayer = ball.lastHitBy != 2
            val collector = if (collectorIsPlayer) player else ai
            val rival = if (collectorIsPlayer) ai else player
            applyOrbEffect(collector, rival, orb.type)

            if (collectorIsPlayer) {
                records.totalOrbs += 1
                storage.saveRecords(records)
                grantRewards(1, 3, trackMatch = true)
                advanceDailyMission("orbs", 1)
                if (orb.type == "warp" || orb.type == "phantom" || orb.type == "vortex" || orb.type == "siphon") {
                    advanceDailyMission("specialOrbs", 1)
                }
                checkTrophies(notify = true)
            }

            callbacks.onPlaySfx(SfxEvent.ORB_PICKUP)
            if (settings.haptics) callbacks.onHaptic(20L)
            spawnSparks(orb.x, orb.y, if (ball.vx >= 0f) 1f else -1f, 14, GameConstants.COLOR_IDX_ACCENT, 1.15f)
            spawnRing(orb.x, orb.y, 64f, orb.color, 0.32f)
            spawnCallout(
                orb.label,
                orb.x.coerceIn(128f, GameConstants.W - 128f),
                (orb.y - 26f).coerceIn(44f, GameConstants.H - 30f),
                orb.color,
                0.9f
            )
            orb.active = false
            orb.spawnTimer = randRange(GameConstants.ORB_SPAWN_MIN, GameConstants.ORB_SPAWN_MAX)
        }
    }

    // ==========================================================
    //  Física de pelota, colisión barrida, Smash y Pelota Furiosa
    // ==========================================================
    private fun circleRectHit(p: PaddleState): Boolean {
        val minX = min(p.prevX, p.x)
        val maxX = max(p.prevX, p.x) + p.w
        val cx = ball.x.coerceIn(minX, maxX)
        val cy = ball.y.coerceIn(p.y, p.y + p.h)
        val dx = ball.x - cx
        val dy = ball.y - cy
        return dx * dx + dy * dy <= GameConstants.BALL_R * GameConstants.BALL_R
    }

    private fun hitPaddle(p: PaddleState, dir: Float) {
        val rel = ((ball.y - (p.y + p.h * 0.5f)) / (p.h * 0.5f + GameConstants.BALL_R)).coerceIn(-1f, 1f)
        val isHuman = (p === player) || (mode == GameMode.TWO_P)
        val isFuriousTrigger = isHuman && p.power >= 100f
        val isForwardSmash = isHuman && p.smashForwardTimer > 0f
        val isSwipeSmash = isHuman && p.smashSwipeTimer > 0f
        val isVelocitySmash = isHuman && abs(p.vy) >= GameConstants.SMASH_PADDLE_VY
        val isEdgeSmash = isHuman && abs(rel) >= GameConstants.SMASH_EDGE_REL
        val isSmash = !isFuriousTrigger && (isForwardSmash || isSwipeSmash || isVelocitySmash || isEdgeSmash)

        ball.baseSpeed = min(ball.baseSpeed * GameConstants.BALL_SPEEDUP, GameConstants.BALL_MAX_SPEED)
        ball.lastHitBy = if (p === player) 1 else 2

        val maxAngle = when {
            isFuriousTrigger -> GameConstants.MAX_BOUNCE_ANGLE * 0.72f
            isSmash -> GameConstants.MAX_BOUNCE_ANGLE * 0.85f
            else -> GameConstants.MAX_BOUNCE_ANGLE
        }
        val angle = rel * maxAngle

        val curveDir: Float = when {
            isSwipeSmash && p.smashSwipeDir != 0 -> p.smashSwipeDir.toFloat()
            abs(p.vy) > 90f -> sign(p.vy)
            abs(rel) > 0.12f -> sign(rel)
            else -> if (ball.y > GameConstants.H / 2f) -1f else 1f
        }

        if (isFuriousTrigger) {
            p.power = 0f
            callbacks.onPowerBarsChanged()
            ball.speed = (ball.baseSpeed * GameConstants.FURIOUS_SPEED_MULT)
                .coerceIn(GameConstants.FURIOUS_MIN_SPEED, GameConstants.FURIOUS_MAX_SPEED)
            ball.isFurious = true; ball.isSmash = true; ball.emberTimer = 0f
            ball.curve = curveDir * GameConstants.FURIOUS_CURVE_ACCEL
            p.smashForwardTimer = 0f; p.smashSwipeTimer = 0f; p.smashFlash = 1f
            hitStop = 0.06f

            if (settings.haptics) callbacks.onHaptic(40L)
            records.totalSuperShots += 1
            storage.saveRecords(records)
            if (p === player) {
                grantRewards(2, 6, trackMatch = true)
                advanceDailyMission("furious", 1)
            }
            checkTrophies(notify = true)
        } else if (isSmash) {
            ball.speed = min(max(ball.baseSpeed * GameConstants.SMASH_SPEED_MULT, GameConstants.SMASH_MIN_SPEED), GameConstants.SMASH_MAX_SPEED)
            ball.isFurious = false; ball.isSmash = true; ball.emberTimer = 0f
            ball.curve = curveDir * if (isForwardSmash && isSwipeSmash) GameConstants.SMASH_CURVE_COMBO else GameConstants.SMASH_CURVE_BASE
            p.smashForwardTimer = 0f; p.smashSwipeTimer = 0f; p.smashFlash = 1f
            hitStop = 0.03f

            if (p === player) {
                records.totalSmashes += 1
                storage.saveRecords(records)
                grantRewards(0, 2, trackMatch = true)
                advanceDailyMission("smash", 1)
                checkTrophies(notify = true)
            }

            val prevPower = p.power
            p.power = min(100f, p.power + GameConstants.POWER_PER_SMASH)
            callbacks.onPowerBarsChanged()
            if (prevPower < 100f && p.power >= 100f) {
                callbacks.onPlaySfx(SfxEvent.POWER_READY)
                spawnCallout(
                    "¡PODER 100%!",
                    (p.x + dir * 64f).coerceIn(90f, GameConstants.W - 90f),
                    (ball.y + 28f).coerceIn(44f, GameConstants.H - 30f),
                    0xFFFDE047.toInt(),
                    0.85f
                )
            }
        } else {
            ball.speed = ball.baseSpeed
            ball.isFurious = false; ball.isSmash = false; ball.curve = 0f
        }

        ball.zigzagTimer = 0f
        ball.vx = dir * cos(angle) * ball.speed
        ball.vy = sin(angle) * ball.speed
        ball.x = if (dir > 0f) p.x + p.w + GameConstants.BALL_R else p.x - GameConstants.BALL_R

        rally++
        advanceDailyMission("rally", rally)
        if (rally == 10) advanceDailyMission("feverRally", 1)
        if (rally > records.maxRally) {
            records.maxRally = rally
            storage.saveRecords(records)
            checkTrophies(notify = true)
        }
        p.flash = 1f

        if (isFuriousTrigger) {
            callbacks.onPlaySfx(SfxEvent.SUPER_SHOT)
            spawnSparks(ball.x, ball.y, dir, 18, GameConstants.COLOR_IDX_SMASH_ORANGE, 1.7f)
            spawnSparks(ball.x, ball.y, dir, 14, GameConstants.COLOR_IDX_SMASH_RED, 1.4f)
            spawnRing(ball.x, ball.y, 76f, 0xFFF97316.toInt(), 0.34f)
            shake = max(shake, 11.5f)
            spawnCallout(
                "¡PELOTA FURIOSA!",
                (ball.x + dir * 82f).coerceIn(110f, GameConstants.W - 110f),
                (ball.y - 30f).coerceIn(44f, GameConstants.H - 30f),
                0xFFFEF08A.toInt(),
                0.85f
            )
        } else if (isSmash) {
            callbacks.onPlaySfx(SfxEvent.SMASH)
            spawnSparks(ball.x, ball.y, dir, 14, GameConstants.COLOR_IDX_SMASH_ORANGE, 1.45f)
            spawnSparks(ball.x, ball.y, dir, 8, GameConstants.COLOR_IDX_SMASH_RED, 1.15f)
            spawnRing(ball.x, ball.y, 50f, 0xFFFB923C.toInt(), 0.25f)
            shake = max(shake, 7.5f)
            spawnCallout(
                "¡SMASH!",
                (ball.x + dir * 56f).coerceIn(84f, GameConstants.W - 84f),
                (ball.y - 28f).coerceIn(44f, GameConstants.H - 30f),
                0xFFFB923C.toInt(),
                0.65f
            )
        } else {
            val ratio = ((ball.speed - GameConstants.BALL_START_SPEED) / (GameConstants.BALL_MAX_SPEED - GameConstants.BALL_START_SPEED)).coerceIn(0f, 1f)
            callbacks.onPlaySfx(SfxEvent.PADDLE, ratio)
            spawnSparks(
                ball.x, ball.y, dir,
                8 + (ratio * 6f).roundToInt(),
                if (p === player) GameConstants.COLOR_IDX_PLAYER else GameConstants.COLOR_IDX_AI,
                1f
            )
            spawnRing(ball.x, ball.y, 32f, if (p === player) activeSkin.playerColor else activeSkin.aiColor, 0.2f)
            shake = max(shake, 2f + ratio * 3.5f)
        }

        if (mode == GameMode.SURVIVAL) registerSurvivalHit(isBonus = false)
    }

    private fun updateBall(dt: Float) {
        val steps = max(1, ceil((ball.speed * dt) / (GameConstants.BALL_R * 0.5f)).toInt())
        val sdt = dt / steps

        for (i in 0 until steps) {
            if (ball.isSmash && ball.curve != 0f) {
                ball.vy += ball.curve * sdt
                val maxVy = ball.speed * 0.78f
                ball.vy = ball.vy.coerceIn(-maxVy, maxVy)
                val vxMag = sqrt(max(1f, ball.speed * ball.speed - ball.vy * ball.vy))
                ball.vx = (if (ball.vx >= 0f) 1f else -1f) * vxMag
            }
            if (ball.zigzagTimer > 0f) {
                ball.zigzagPhase += sdt * 16f
                ball.vy += cos(ball.zigzagPhase) * 980f * sdt
                val maxVy = ball.speed * 0.78f
                ball.vy = ball.vy.coerceIn(-maxVy, maxVy)
                val vxMag = sqrt(max(1f, ball.speed * ball.speed - ball.vy * ball.vy))
                ball.vx = (if (ball.vx >= 0f) 1f else -1f) * vxMag
            }

            ball.x += ball.vx * sdt
            ball.y += ball.vy * sdt

            if (ball.y - GameConstants.BALL_R < 0f) {
                ball.y = GameConstants.BALL_R + (GameConstants.BALL_R - ball.y)
                ball.vy = abs(ball.vy)
                if (ball.isSmash) ball.curve = if (ball.curve < 0f) -ball.curve * 0.4f else ball.curve * 0.65f
                callbacks.onPlaySfx(SfxEvent.WALL)
                spawnSparks(ball.x, 0f, 1f, 4, if (ball.isSmash) GameConstants.COLOR_IDX_SMASH_ORANGE else GameConstants.COLOR_IDX_ACCENT, 0.55f)
            } else if (ball.y + GameConstants.BALL_R > GameConstants.H) {
                ball.y = GameConstants.H - GameConstants.BALL_R - (ball.y + GameConstants.BALL_R - GameConstants.H)
                ball.vy = -abs(ball.vy)
                if (ball.isSmash) ball.curve = if (ball.curve > 0f) -ball.curve * 0.4f else ball.curve * 0.65f
                callbacks.onPlaySfx(SfxEvent.WALL)
                spawnSparks(ball.x, GameConstants.H, 1f, 4, if (ball.isSmash) GameConstants.COLOR_IDX_SMASH_ORANGE else GameConstants.COLOR_IDX_ACCENT, 0.55f)
            }

            val pMinX = min(player.prevX, player.x)
            val aMaxX = max(ai.prevX, ai.x) + ai.w
            if (ball.vx < 0f && ball.x >= pMinX && circleRectHit(player)) {
                hitPaddle(player, 1f)
            } else if (ball.vx > 0f && ball.x <= aMaxX && circleRectHit(ai)) {
                hitPaddle(ai, -1f)
            }

            if (ball.vx < 0f && player.shield && ball.x - GameConstants.BALL_R <= 8f) {
                player.shield = false
                ball.x = 8f + GameConstants.BALL_R
                ball.speed = ball.baseSpeed
                ball.isFurious = false; ball.isSmash = false; ball.curve = 0f; ball.zigzagTimer = 0f
                ball.vx = max(abs(ball.vx), ball.speed)
                ball.lastHitBy = 1
                hitStop = 0.04f; shake = max(shake, 8.5f)
                advanceDailyMission("shieldSave", 1)
                callbacks.onPlaySfx(SfxEvent.SHIELD_BREAK)
                if (settings.haptics) callbacks.onHaptic(30L)
                spawnSparks(10f, ball.y, 1f, 20, GameConstants.COLOR_IDX_PLAYER, 1.4f)
                spawnRing(10f, ball.y, 68f, 0xFF38BDF8.toInt(), 0.34f)
                spawnCallout("¡ESCUDO SALVADOR!", 126f, (ball.y - 24f).coerceIn(44f, GameConstants.H - 30f), 0xFF38BDF8.toInt(), 0.85f)
            } else if (ball.vx > 0f && ai.shield && ball.x + GameConstants.BALL_R >= GameConstants.W - 8f) {
                ai.shield = false
                ball.x = GameConstants.W - 8f - GameConstants.BALL_R
                ball.speed = ball.baseSpeed
                ball.isFurious = false; ball.isSmash = false; ball.curve = 0f; ball.zigzagTimer = 0f
                ball.vx = -max(abs(ball.vx), ball.speed)
                ball.lastHitBy = 2
                hitStop = 0.04f; shake = max(shake, 8.5f)
                callbacks.onPlaySfx(SfxEvent.SHIELD_BREAK)
                spawnSparks(GameConstants.W - 10f, ball.y, -1f, 20, GameConstants.COLOR_IDX_AI, 1.4f)
                spawnRing(GameConstants.W - 10f, ball.y, 68f, 0xFF38BDF8.toInt(), 0.34f)
                spawnCallout("¡ESCUDO ROTO!", GameConstants.W - 116f, (ball.y - 24f).coerceIn(44f, GameConstants.H - 30f), 0xFF38BDF8.toInt(), 0.85f)
            }

            if (ball.x + GameConstants.BALL_R < 0f || ball.x - GameConstants.BALL_R > GameConstants.W) {
                pointScored(playerScored = ball.x > GameConstants.W / 2f)
                return
            }
        }

        if (ball.isFurious || ball.isSmash) {
            ball.emberTimer -= dt
            if (ball.emberTimer <= 0f) {
                ball.emberTimer = if (ball.isFurious) GameConstants.FURIOUS_EMBER_INTERVAL else GameConstants.SMASH_EMBER_INTERVAL
                spawnSparks(
                    ball.x, ball.y,
                    if (ball.vx >= 0f) -1f else 1f,
                    if (ball.isFurious) 2 else 1,
                    if (rng.nextFloat() < 0.55f) GameConstants.COLOR_IDX_SMASH_ORANGE else GameConstants.COLOR_IDX_SMASH_RED,
                    if (ball.isFurious) 0.65f else 0.35f
                )
            }
        }
    }

    private fun registerSurvivalHit(isBonus: Boolean) {
        survivalHits += 1
        advanceDailyMission("survivalRun", survivalHits)
        advanceDailyMission("survivalTotal", 1)
        grantRewards(if (isBonus) 2 else 0, if (isBonus) 4 else 1, trackMatch = true)
        val brokeRecord = commitSurvivalRecord()
        val nextLevel = survivalHits / GameConstants.SURVIVAL_HITS_PER_LEVEL + 1
        val leveledUp = nextLevel > survivalLevel
        if (leveledUp) {
            survivalLevel = nextLevel
            advanceDailyMission("survivalLevel", survivalLevel)
            callbacks.onPlaySfx(SfxEvent.LEVEL_UP)
            spawnCallout("MACHINE NIVEL $survivalLevel · ¡MÁS RÁPIDA!", GameConstants.W / 2f, 76f, 0xFFFB923C.toInt(), 1.15f)
            spawnSparks(ai.x, ai.y + ai.h / 2f, -1f, 14, GameConstants.COLOR_IDX_SMASH_ORANGE, 1.2f)
            callbacks.onUiChanged()
        }
        callbacks.onScoreChanged(if (brokeRecord) "both" else if (leveledUp || isBonus) "player" else null)
    }

    private fun pointScored(playerScored: Boolean) {
        if (mode == GameMode.SURVIVAL) {
            if (playerScored) {
                registerSurvivalHit(isBonus = true)
                advanceDailyMission("machineBeat", 1)
                callbacks.onPlaySfx(SfxEvent.SCORE_PLAYER)
                shake = 8f
                spawnSparks(GameConstants.W, ball.y, -1f, 18, GameConstants.COLOR_IDX_PLAYER, 1.4f)
                spawnRing(GameConstants.W - 8f, ball.y, 70f, activeSkin.playerColor, 0.32f)
                spawnCallout("¡MACHINE SUPERADA! +1", GameConstants.W / 2f, GameConstants.H / 2f - 48f, activeSkin.playerColor, 0.95f)
                serveDir = -1
                startCountdownInternal(GameConstants.SURVIVAL_RESERVE_COUNTDOWN, preserveSurvivalSpeed = true)
            } else {
                callbacks.onPlaySfx(SfxEvent.SCORE_AI)
                shake = 10f
                spawnSparks(0f, ball.y, 1f, 20, GameConstants.COLOR_IDX_AI, 1.5f)
                endSurvivalMatch()
            }
            return
        }

        if (playerScored) {
            scorePlayer += 1
            grantRewards(1, 4, trackMatch = true)
            advanceDailyMission("points", 1)
        } else {
            scoreAi += 1
        }
        callbacks.onScoreChanged(if (playerScored) "player" else "ai")
        callbacks.onPlaySfx(if (playerScored) SfxEvent.SCORE_PLAYER else SfxEvent.SCORE_AI)
        shake = 9f

        val x = if (playerScored) GameConstants.W else 0f
        spawnSparks(
            x, ball.y,
            if (playerScored) -1f else 1f,
            20,
            if (playerScored) GameConstants.COLOR_IDX_PLAYER else GameConstants.COLOR_IDX_AI,
            1.5f
        )
        spawnRing(x, ball.y, 80f, if (playerScored) activeSkin.playerColor else activeSkin.aiColor, 0.35f)

        val winnerScore = if (playerScored) scorePlayer else scoreAi
        if (winnerScore >= winScore) {
            endMatch(playerScored)
            return
        }

        serveDir = if (playerScored) 1 else -1
        startCountdownInternal(GameConstants.COUNTDOWN_TIME, preserveSurvivalSpeed = false)
    }

    private fun formatRewardsStrip(): String? {
        if (matchCoins <= 0 && matchXp <= 0) return null
        return "+$matchCoins ◈ · +$matchXp XP · NV. ${profile.level} (${profile.xp}/${GameConstants.xpForLevel(profile.level)})"
    }

    private fun endMatch(playerWon: Boolean) {
        state = GameState.GAMEOVER
        clearActiveTouches(); clearCallouts(); clearRings(); resetBall(false); clearParticles()

        if (mode == GameMode.TWO_P) {
            grantRewards(6, 15, trackMatch = true)
            advanceDailyMission("matches", 1)
            lastGameOverInfo = GameOverInfo(
                title = if (playerWon) "¡GANA J1!" else "¡GANA J2!",
                titleStyle = if (playerWon) "win" else "lose",
                scoreText = "$scorePlayer — $scoreAi",
                rewardsText = formatRewardsStrip(),
                unlockBannerText = null,
                detailText = null,
                primaryBtnText = "REVANCHA",
                extraBtnText = null
            )
            callbacks.onPlaySfx(SfxEvent.WIN)
        } else {
            recordOnePlayerMatchOutcome(playerWon, scoreAi)
            lastGameOverInfo = GameOverInfo(
                title = if (playerWon) "¡VICTORIA!" else "DERROTA",
                titleStyle = if (playerWon) "win" else "lose",
                scoreText = "$scorePlayer — $scoreAi",
                rewardsText = formatRewardsStrip(),
                unlockBannerText = null,
                detailText = "Rival Cyborg: $currentRivalName · ${difficulty.label}",
                primaryBtnText = "REVANCHA",
                extraBtnText = null
            )
            callbacks.onPlaySfx(if (playerWon) SfxEvent.WIN else SfxEvent.LOSE)
        }
        syncLoopAndMusic()
        callbacks.onPowerBarsChanged()
        callbacks.onUiChanged()
        callbacks.onStaticRenderNeeded()
    }

    private fun endSurvivalMatch() {
        val isNewRecord = survivalNewRecord && survivalHits > 0
        commitSurvivalRecord()
        advanceDailyMission("matches", 1)
        grantRewards(min(25, survivalHits / 2), min(45, survivalHits), trackMatch = true)

        state = GameState.GAMEOVER
        clearActiveTouches(); clearCallouts(); clearRings(); resetBall(false); clearParticles()
        val hitsWord = if (survivalHits == 1) "GOLPE" else "GOLPES"
        lastGameOverInfo = GameOverInfo(
            title = if (isNewRecord) "¡NUEVO RÉCORD!" else "FIN DE RACHA",
            titleStyle = if (isNewRecord) "record" else "lose",
            scoreText = "$survivalHits $hitsWord",
            rewardsText = formatRewardsStrip(),
            unlockBannerText = null,
            detailText = "MACHINE Nivel $survivalLevel · Arena: Núcleo Máquina · Récord: $survivalBest",
            primaryBtnText = "REINTENTAR",
            extraBtnText = null
        )
        callbacks.onPlaySfx(if (isNewRecord) SfxEvent.WIN else SfxEvent.LOSE)
        syncLoopAndMusic()
        callbacks.onPowerBarsChanged()
        callbacks.onUiChanged()
        callbacks.onStaticRenderNeeded()
    }

    // ==========================================================
    //  Pools de Trail, Partículas, Anillos y Callouts (ZERO GC)
    // ==========================================================
    private fun clearTrail() { trailHead = 0; trailCount = 0 }

    private fun pushTrail(x: Float, y: Float, code: Byte) {
        trailX[trailHead] = x
        trailY[trailHead] = y
        trailState[trailHead] = code
        trailHead = (trailHead + 1) % GameConstants.TRAIL_LENGTH
        if (trailCount < GameConstants.TRAIL_LENGTH) trailCount++
    }

    private fun clearParticles() { particleCount = 0 }

    private fun spawnSparks(x: Float, y: Float, dir: Float, count: Int, colorIdx: Byte, power: Float) {
        val budget = min(count, GameConstants.MAX_PARTICLES - particleCount)
        for (i in 0 until budget) {
            val idx = particleCount++
            val a = randRange((-PI / 2.6).toFloat(), (PI / 2.6).toFloat())
            val s = randRange(120f, 400f) * power
            val life = randRange(0.22f, 0.52f)
            pX[idx] = x; pY[idx] = y
            pVx[idx] = cos(a) * s * dir
            pVy[idx] = sin(a) * s
            pLife[idx] = life; pInvMax[idx] = 1f / life
            pSize[idx] = randRange(2.2f, 4.6f)
            pColor[idx] = colorIdx
        }
    }

    private fun updateParticles(dt: Float) {
        if (particleCount == 0) return
        val drag = 0.04f.pow(dt)
        var i = particleCount - 1
        while (i >= 0) {
            val life = pLife[i] - dt
            if (life <= 0f) {
                val last = --particleCount
                if (i != last) {
                    pX[i] = pX[last]; pY[i] = pY[last]; pVx[i] = pVx[last]; pVy[i] = pVy[last]
                    pLife[i] = pLife[last]; pInvMax[i] = pInvMax[last]; pSize[i] = pSize[last]; pColor[i] = pColor[last]
                }
            } else {
                pLife[i] = life
                pVx[i] *= drag; pVy[i] *= drag
                pX[i] += pVx[i] * dt; pY[i] += pVy[i] * dt
            }
            i--
        }
    }

    private fun clearRings() { for (r in rings) r.active = false }

    private fun spawnRing(x: Float, y: Float, maxR: Float, color: Int, duration: Float) {
        var slot: RingEffect? = null
        for (r in rings) { if (!r.active) { slot = r; break } }
        if (slot == null) {
            slot = rings[nextRingSlot]
            nextRingSlot = (nextRingSlot + 1) % GameConstants.MAX_RINGS
        }
        slot.active = true; slot.x = x; slot.y = y; slot.r = 8f
        slot.maxR = maxR; slot.life = duration; slot.maxLife = duration; slot.color = color
    }

    private fun updateRings(dt: Float) {
        for (r in rings) {
            if (!r.active) continue
            r.life -= dt
            if (r.life <= 0f) r.active = false
            else r.r = 8f + (r.maxR - 8f) * (1f - r.life / r.maxLife)
        }
    }

    private fun clearCallouts() { for (c in callouts) c.active = false }

    private fun spawnCallout(text: String, x: Float, y: Float, color: Int, duration: Float) {
        var slot: CalloutEffect? = null
        for (c in callouts) { if (!c.active) { slot = c; break } }
        if (slot == null) {
            slot = callouts[nextCalloutSlot]
            nextCalloutSlot = (nextCalloutSlot + 1) % GameConstants.MAX_CALLOUTS
        }
        slot.active = true; slot.text = text; slot.x = x; slot.y = y
        slot.color = color; slot.life = duration; slot.maxLife = duration
    }

    private fun updateCallouts(dt: Float) {
        for (c in callouts) {
            if (!c.active) continue
            c.life -= dt
            c.y -= dt * 24f
            if (c.life <= 0f) c.active = false
        }
    }

    // ==========================================================
    //  Misiones progresivas escalables por Rango (1..6) y Tier
    // ==========================================================
    private fun loadOrGenerateDaily(): DailyState {
        val today = getTodayKey()
        storage.loadDaily(today)?.let { return it }
        val fresh = generateDailyMissions(today, tier = profile.missionTier, wave = 1)
        storage.saveDaily(fresh)
        return fresh
    }

    private fun ensureTodayDaily() {
        val today = getTodayKey()
        if (daily.date != today) {
            daily = loadOrGenerateDaily()
        }
    }

    private fun generateDailyMissions(dateKey: String, tier: Int, wave: Int): DailyState {
        val safeTier = max(1, tier)
        var seed = hashDateSeed("$dateKey-t$safeTier-w$wave")
        val chosen = mutableListOf<DailyMission>()
        val usedMetrics = mutableSetOf<String>()

        // Escala fuerte de dificultad conforme sube el Tier (+45% por cada tanda superada)
        val tierMult = 1.0f + (safeTier - 1) * 0.45f
        val peakAdd = (safeTier - 1) * 4

        for (rank in 1..GameConstants.DAILY_MISSION_COUNT) {
            val rankCandidates = GameCatalog.MISSION_POOL.filter { it.difficultyRank == rank }
            val filtered = rankCandidates.filter { !usedMetrics.contains(it.metric) }.ifEmpty { rankCandidates }
            seed = seed * 1664525u + 1013904223u
            val tpl = filtered[(seed % filtered.size.toUInt()).toInt()]
            usedMetrics.add(tpl.metric)

            val scaledTarget = if (tpl.isPeak) {
                min(tpl.maxScaledTarget, tpl.target + peakAdd)
            } else {
                min(tpl.maxScaledTarget, max(tpl.target, ceil(tpl.target * tierMult).toInt()))
            }
            val scaledReward = tpl.reward + (safeTier - 1) * 8
            val formattedTitle = tpl.titlePattern.replace("{n}", scaledTarget.toString())

            chosen.add(
                DailyMission(
                    id = "${tpl.id}_t${safeTier}_w$wave",
                    metric = tpl.metric,
                    title = formattedTitle,
                    target = scaledTarget,
                    reward = scaledReward,
                    difficultyRank = rank,
                    isPeak = tpl.isPeak,
                    progress = 0,
                    done = false
                )
            )
        }
        return DailyState(dateKey, chosen, bonusClaimed = false, tier = safeTier, wave = wave)
    }

    private fun hashDateSeed(dateKey: String): UInt {
        var h = 2166136261u
        for (ch in dateKey) {
            h = h xor ch.code.toUInt()
            h *= 16777619u
        }
        return h
    }

    private fun getTodayKey(): String {
        val c = Calendar.getInstance()
        return "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    private fun getYesterdayKey(): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -1)
        return "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    private fun pickRandomCyborgRival(): String {
        val pool = GameCatalog.CYBORG_RIVALS
        if (pool.size <= 1) return pool.firstOrNull() ?: "VEX-09"
        var chosen = pool[rng.nextInt(pool.size)]
        if (chosen == currentRivalName) {
            chosen = pool[(pool.indexOf(chosen) + 1 + rng.nextInt(pool.size - 1)) % pool.size]
        }
        return chosen
    }

    private fun randRange(minVal: Float, maxVal: Float): Float = minVal + rng.nextFloat() * (maxVal - minVal)
}
