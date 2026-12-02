package com.arcade.pingpong

import com.arcade.pingpong.audio.ProceduralAudioEngine
import com.arcade.pingpong.data.GameStorage
import com.arcade.pingpong.engine.EngineCallbacks
import com.arcade.pingpong.engine.PongEngine
import com.arcade.pingpong.engine.SfxEvent
import com.arcade.pingpong.model.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class PongEngineTest {

    private class InMemoryStorage(
        initialSkins: Set<String> = setOf("neon"),
        initialEquipped: String = "neon"
    ) : GameStorage {
        var settings = AppSettings()
        val skins = initialSkins.mapNotNull { GameCatalog.normalizeSkinId(it) }.toMutableSet().apply { add("neon") }
        var equipped = GameCatalog.normalizeSkinId(initialEquipped) ?: "neon"
        var tourneyUseEquipped = false
        val trails = mutableSetOf("classic")
        var equippedTrail = "classic"
        var tourney = TournamentProgress()
        var records = PlayerRecords()
        val trophies = mutableSetOf<String>()
        var profile = PlayerProfile()
        var daily: DailyState? = null
        var diff = Difficulty.NORMAL
        var survivalBest = 0
        var onboardedFlag = true

        override fun loadSettings() = settings
        override fun saveSettings(settings: AppSettings) { this.settings = settings }
        override fun loadUnlockedSkins() = skins.toMutableSet()
        override fun saveUnlockedSkins(skins: Set<String>) { this.skins.clear(); this.skins.addAll(skins) }
        override fun loadEquippedSkin() = equipped
        override fun saveEquippedSkin(skinId: String) { equipped = skinId }
        override fun loadTournamentUseEquippedSkin() = tourneyUseEquipped
        override fun saveTournamentUseEquippedSkin(useEquipped: Boolean) { tourneyUseEquipped = useEquipped }
        override fun loadUnlockedTrails() = trails.toMutableSet()
        override fun saveUnlockedTrails(trails: Set<String>) { this.trails.clear(); this.trails.addAll(trails) }
        override fun loadEquippedTrail() = equippedTrail
        override fun saveEquippedTrail(trailId: String) { equippedTrail = trailId }
        override fun loadTournament() = tourney
        override fun saveTournament(progress: TournamentProgress) { tourney = progress }
        override fun loadRecords(savedTournamentsWon: Int) = records
        override fun saveRecords(records: PlayerRecords) { this.records = records }
        override fun loadUnlockedTrophies() = trophies.toMutableSet()
        override fun saveUnlockedTrophies(trophies: Set<String>) { this.trophies.clear(); this.trophies.addAll(trophies) }
        override fun loadProfile() = profile
        override fun saveProfile(profile: PlayerProfile) { this.profile = profile }
        override fun loadDaily(expectedDate: String) = if (daily?.date == expectedDate) daily else null
        override fun saveDaily(daily: DailyState) { this.daily = daily }
        override fun loadDifficulty() = diff
        override fun saveDifficulty(difficulty: Difficulty) { diff = difficulty }
        override fun loadSurvivalBest() = survivalBest
        override fun saveSurvivalBest(best: Int) { survivalBest = best }
        override fun isOnboarded() = onboardedFlag
        override fun setOnboarded(done: Boolean) { onboardedFlag = done }
        override fun clearAllProgress() {
            skins.clear(); skins.add("neon"); equipped = "neon"
            trails.clear(); trails.add("classic"); equippedTrail = "classic"
            trophies.clear(); tourney = TournamentProgress(); records = PlayerRecords()
            profile = PlayerProfile(); survivalBest = 0; daily = null
        }
    }

    private class TestCallbacks : EngineCallbacks {
        val sfxPlayed = mutableListOf<SfxEvent>()
        val haptics = mutableListOf<Long>()
        val toasts = mutableListOf<String>()
        var lastMusicShouldPlay = false
        var lastMusicTrack = ""
        var exitCalled = false

        override fun onPlaySfx(event: SfxEvent, param: Float) { sfxPlayed.add(event) }
        override fun onSyncMusic(shouldPlay: Boolean, trackId: String) { lastMusicShouldPlay = shouldPlay; lastMusicTrack = trackId }
        override fun onHaptic(durationMs: Long) { haptics.add(durationMs) }
        override fun onUiChanged() {}
        override fun onScoreChanged(bumpWho: String?) {}
        override fun onPowerBarsChanged() {}
        override fun onSkinChanged(skin: SkinTheme) {}
        override fun onToast(kicker: String, title: String, icon: String, durationMs: Long) { toasts.add("$kicker:$title") }
        override fun onStaticRenderNeeded() {}
        override fun onLoopStateChanged(shouldRun: Boolean) {}
        override fun onExitApp() { exitCalled = true }
    }

    @Test
    fun catalogCountsAndCopyrightFreeMigration() {
        assertEquals(10, GameCatalog.SKINS.size)
        assertEquals(10, GameCatalog.MUSIC_TRACKS.size)
        assertEquals(8, GameCatalog.TRAILS.size)
        assertEquals(8, GameCatalog.ORB_TYPES.size)
        assertEquals(28, GameCatalog.MISSION_POOL.size)
        assertEquals(12, GameCatalog.TROPHIES.size)
        assertEquals(4, GameCatalog.TOURNAMENT_ROUNDS.size)
        assertEquals(4000, GameCatalog.getSkin("royal").price)
        assertEquals(3200, GameCatalog.TRAILS.getValue("eclipse").price)

        val storage = InMemoryStorage(setOf("neon", "cyber2099", "matrixgrid"), "cyber2099")
        val engine = PongEngine(storage, TestCallbacks(), Random(42))
        engine.init()
        assertEquals("voltcity", engine.equippedSkinId)
        assertTrue(engine.unlockedSkins.contains("voltcity"))
        assertTrue(engine.unlockedSkins.contains("codegrid"))
        assertFalse(engine.unlockedSkins.contains("cyber2099"))
    }

    @Test
    fun aiNeverSelfScoresOnServeAcrossDifficultiesAndTournament() {
        val cb = TestCallbacks()
        val engine = PongEngine(InMemoryStorage(), cb, Random(1234))
        engine.init()

        // Test 30 QuickPlay serves (Easy/Normal/Hard) + 20 Tournament serves (Rounds 1..4) with ZERO human input
        for (i in 0 until 50) {
            if (i < 30) {
                engine.selectDifficulty(Difficulty.entries[i % 3])
                engine.startMatch(GameMode.VS_AI)
            } else {
                engine.tournament.currentRound = (i - 30) % 4
                engine.startMatch(GameMode.TOURNAMENT)
            }
            engine.serveDir = 1 // force serve toward AI
            var nowMs = 1000L
            var guard = 0
            while (engine.state == GameState.COUNTDOWN && guard++ < 220) {
                nowMs += 17L
                engine.update(1f / 60f, nowMs)
            }
            assertEquals(GameState.PLAYING, engine.state)

            var returned = false
            for (f in 0 until 150) {
                nowMs += 17L
                engine.update(1f / 60f, nowMs)
                assertEquals("AI auto-scored on serve #$i", 0, engine.scorePlayer)
                if (engine.ball.vx < 0f) {
                    returned = true
                    break
                }
            }
            assertTrue("AI failed to return serve #$i", returned)
        }
    }

    @Test
    fun smashChargesPowerBarAndUnleashesFuriousBall() {
        val cb = TestCallbacks()
        val engine = PongEngine(InMemoryStorage(), cb, Random(7))
        engine.init()
        engine.startMatch(GameMode.VS_AI)

        var nowMs = 1000L
        while (engine.state == GameState.COUNTDOWN) {
            nowMs += 17L
            engine.update(1f / 60f, nowMs)
        }

        // 3 Smash hits -> 34% -> 68% -> 100%
        for (hit in 1..3) {
            engine.player.y = 250f
            engine.player.smashForwardTimer = 0.15f
            engine.ball.x = engine.player.x + engine.player.w + 7f
            engine.ball.y = 300f
            engine.ball.vx = -500f
            engine.ball.vy = 0f
            engine.hitStop = 0f
            nowMs += 17L
            engine.update(1f / 60f, nowMs)
        }
        assertEquals(100f, engine.player.power, 0.01f)
        assertTrue(cb.sfxPlayed.contains(SfxEvent.POWER_READY))

        // 4th hit triggers Pelota Furiosa!
        cb.haptics.clear()
        engine.hitStop = 0f
        engine.player.y = 250f
        engine.ball.x = engine.player.x + engine.player.w + 7f
        engine.ball.y = 300f
        engine.ball.vx = -500f
        engine.ball.vy = 0f
        nowMs += 17L
        engine.update(1f / 60f, nowMs)

        assertTrue(engine.ball.isFurious)
        assertTrue(engine.ball.speed >= GameConstants.FURIOUS_MIN_SPEED)
        assertEquals(0f, engine.player.power, 0.01f)
        assertEquals(listOf(40L), cb.haptics)
        assertEquals(1, engine.records.totalSuperShots)
        assertTrue(cb.sfxPlayed.contains(SfxEvent.SUPER_SHOT))
    }

    @Test
    fun allEightOrbsPerModeTogglesAndGuideReturnWork() {
        val cb = TestCallbacks()
        val engine = PongEngine(InMemoryStorage(), cb, Random(99))
        engine.init()

        // Defaults: tournament/vs-ai/2p ON, survival OFF
        assertTrue(engine.areOrbsEnabledForMode(GameMode.TOURNAMENT))
        assertTrue(engine.areOrbsEnabledForMode(GameMode.VS_AI))
        assertTrue(engine.areOrbsEnabledForMode(GameMode.TWO_P))
        assertFalse(engine.areOrbsEnabledForMode(GameMode.SURVIVAL))

        // Toggle tournament OFF, open guide, close guide returns to INTERMISSION
        engine.openTournamentIntermission()
        engine.toggleOrbsForMode(GameMode.TOURNAMENT)
        assertFalse(engine.areOrbsEnabledForMode(GameMode.TOURNAMENT))
        assertTrue(engine.areOrbsEnabledForMode(GameMode.VS_AI))
        engine.openOrbsGuide(engine.state)
        assertEquals(GameState.ORBS_GUIDE, engine.state)
        engine.closeOrbsGuide()
        assertEquals(GameState.INTERMISSION, engine.state)

        // Start VS_AI and test all 8 orb effects
        engine.startMatch(GameMode.VS_AI)
        var nowMs = 1000L
        while (engine.state == GameState.COUNTDOWN) {
            nowMs += 17L
            engine.update(1f / 60f, nowMs)
        }

        engine.applyOrbEffect(engine.player, engine.ai, "big")
        assertEquals(GameConstants.PADDLE_BIG_H, engine.player.h, 0.01f)

        engine.applyOrbEffect(engine.player, engine.ai, "shrink")
        assertEquals(GameConstants.PADDLE_SMALL_H, engine.ai.h, 0.01f)

        engine.applyOrbEffect(engine.player, engine.ai, "shield")
        assertTrue(engine.player.shield)

        engine.applyOrbEffect(engine.player, engine.ai, "freeze")
        assertEquals(GameConstants.ORB_FREEZE_DURATION, engine.ai.freezeTimer, 0.01f)

        engine.player.power = 10f
        val coinsBefore = engine.profile.coins
        engine.applyOrbEffect(engine.player, engine.ai, "goldorb")
        assertEquals(35f, engine.player.power, 0.01f)
        assertTrue(engine.profile.coins >= coinsBefore + 8)

        engine.applyOrbEffect(engine.player, engine.ai, "charge")
        assertEquals(85f, engine.player.power, 0.01f)

        engine.applyOrbEffect(engine.player, engine.ai, "turbo")
        assertTrue(engine.ball.isSmash)

        engine.applyOrbEffect(engine.player, engine.ai, "magnet")
        assertTrue(kotlin.math.abs(engine.ball.curve) >= 300f)
    }

    @Test
    fun dailyMissionsEscalateInDifficultyAcrossTiersAndBackExits() {
        val cb = TestCallbacks()
        val engine = PongEngine(InMemoryStorage(), cb, Random(5))
        engine.init()
        assertEquals(6, engine.daily.missions.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), engine.daily.missions.map { it.difficultyRank })

        val tier1TotalTargets = engine.daily.missions.sumOf { it.target }

        engine.profile.xp = GameConstants.xpForLevel(1) - 10
        for (m in engine.daily.missions) {
            m.progress = m.target
            m.done = true
        }
        val coinsBefore = engine.profile.coins
        assertTrue(engine.claimDailyBonus())
        assertTrue(engine.daily.bonusClaimed)
        assertEquals(1, engine.profile.dailyStreak)
        assertEquals(2, engine.profile.missionTier)
        assertTrue(engine.profile.level >= 2)
        assertTrue(engine.profile.coins >= coinsBefore + 90 + 20)
        assertTrue(engine.unlockedTrophies.contains("daily_hero"))

        // Start Wave 2 (Tier 2) -> targets scale significantly harder!
        assertTrue(engine.startNextMissionWave())
        assertEquals(2, engine.daily.tier)
        assertEquals(6, engine.daily.missions.size)
        assertFalse(engine.daily.bonusClaimed)
        val tier2TotalTargets = engine.daily.missions.sumOf { it.target }
        assertTrue("Tier 2 missions ($tier2TotalTargets) must be harder than Tier 1 ($tier1TotalTargets)", tier2TotalTargets > tier1TotalTargets)

        // Double-tap Back on Menu exits cleanly
        assertTrue(engine.handleSystemBack(1000L))
        assertFalse(cb.exitCalled)
        assertFalse(engine.handleSystemBack(1500L))
        assertTrue(cb.exitCalled)
    }

    @Test
    fun marginTouchSmashAndQuickPlayArenaCycleWork() {
        val cb = TestCallbacks()
        val storage = InMemoryStorage(setOf("neon", "retro89", "fireice"), "neon")
        val engine = PongEngine(storage, cb, Random(11))
        engine.init()

        // Cycle arenas from QuickPlay
        assertTrue(engine.cycleEquippedUnlockedSkin())
        assertEquals("retro89", engine.equippedSkinId)
        assertTrue(engine.cycleEquippedUnlockedSkin())
        assertEquals("fireice", engine.equippedSkinId)
        assertTrue(engine.cycleEquippedUnlockedSkin())
        assertEquals("neon", engine.equippedSkinId)

        // Start match and simulate thumb resting in left dark margin (fieldX < 0) lunging forward
        engine.startMatch(GameMode.VS_AI)
        engine.beginPointerGesture(0, fieldX = -60f, fieldY = 280f, pointerId = 1, nowMs = 1000L)
        engine.updatePointerGesture(0, fieldX = -32f, fieldY = 280f, nowMs = 1040L)
        assertTrue("Forward lunge Smash must trigger even from side screen margins", engine.player.smashForwardTimer > 0f)
        assertTrue("Paddle lunge animation activates from margin drag", engine.player.lungeTarget > 0f)
    }

    @Test
    fun proceduralAudioSynthesizesAllTracksAndSfxCleanly() {
        val audio = ProceduralAudioEngine()
        val buf = ShortArray(ProceduralAudioEngine.CHUNK_SAMPLES)

        // Silent by default -> returns false (0 CPU waste)
        assertFalse(audio.renderChunk(buf))

        // SFX generates non-zero waveform (including delayed MATCH_UNLOCK fanfare)
        audio.playSfx(SfxEvent.SUPER_SHOT)
        assertTrue(audio.renderChunk(buf))
        assertTrue("Expected audible PCM samples for SUPER_SHOT", buf.any { it.toInt() != 0 })
        audio.playSfx(SfxEvent.MATCH_UNLOCK)
        assertTrue(audio.renderChunk(buf))

        // Every one of the 10 procedural arena tracks synthesizes cleanly
        for (trackId in GameCatalog.SKIN_ORDER) {
            audio.syncMusic(true, trackId)
            var peak = 0
            for (c in 0 until 8) {
                assertTrue(audio.renderChunk(buf))
                for (s in buf) {
                    val v = kotlin.math.abs(s.toInt())
                    if (v > peak) peak = v
                }
            }
            assertTrue("Expected non-zero audio for track $trackId", peak > 100)
        }
    }
}
