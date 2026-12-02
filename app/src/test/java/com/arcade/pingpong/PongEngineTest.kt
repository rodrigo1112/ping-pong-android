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
        val trails = mutableSetOf("classic")
        var equippedTrail = "classic"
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
        override fun loadUnlockedTrails() = trails.toMutableSet()
        override fun saveUnlockedTrails(trails: Set<String>) { this.trails.clear(); this.trails.addAll(trails) }
        override fun loadEquippedTrail() = equippedTrail
        override fun saveEquippedTrail(trailId: String) { equippedTrail = trailId }
        override fun loadRecords() = records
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
            trophies.clear(); records = PlayerRecords()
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
    fun catalogCountsShopAbsorptionAndCopyrightFreeMigration() {
        assertEquals(3, GameMode.entries.size)
        assertEquals(17, GameCatalog.SKINS.size)
        assertEquals(16, GameCatalog.SKIN_ORDER.size)
        assertFalse(GameCatalog.SKIN_ORDER.contains(GameCatalog.SURVIVAL_SKIN_ID))
        assertTrue(GameCatalog.getSkin(GameCatalog.SURVIVAL_SKIN_ID).exclusive)
        assertNull(GameCatalog.normalizeSkinId(GameCatalog.SURVIVAL_SKIN_ID))
        assertEquals(17, GameCatalog.MUSIC_TRACKS.size)
        assertEquals(16, GameCatalog.TRAILS.size)
        assertEquals(16, GameCatalog.TRAIL_ORDER.size)
        assertEquals(14, GameCatalog.ORB_TYPES.size)
        assertEquals(120, GameCatalog.MISSION_POOL.size)
        assertEquals(14, GameCatalog.TROPHIES.size)
        assertEquals(24, GameCatalog.CYBORG_RIVALS.size)

        // Former tournament arenas are now purchasable in Shop
        assertEquals(500, GameCatalog.getSkin("retro89").price)
        assertEquals(950, GameCatalog.getSkin("fireice").price)
        assertEquals(1600, GameCatalog.getSkin("voltcity").price)
        assertEquals(5000, GameCatalog.getSkin("quantum").price)
        assertEquals(4800, GameCatalog.TRAILS.getValue("quantum_star").price)

        val storage = InMemoryStorage(setOf("neon", "cyber2099", "matrixgrid", GameCatalog.SURVIVAL_SKIN_ID), "cyber2099")
        val engine = PongEngine(storage, TestCallbacks(), Random(42))
        engine.init()
        assertEquals("voltcity", engine.equippedSkinId)
        assertTrue(engine.unlockedSkins.contains("voltcity"))
        assertTrue(engine.unlockedSkins.contains("codegrid"))
        assertFalse(engine.unlockedSkins.contains("cyber2099"))
        assertFalse(engine.unlockedSkins.contains(GameCatalog.SURVIVAL_SKIN_ID))
    }

    @Test
    fun adminModeGrantsAndRevokesFullAccessCleanly() {
        val cb = TestCallbacks()
        val engine = PongEngine(InMemoryStorage(), cb, Random(15))
        engine.init()
        engine.profile.coins = 0

        // Without Admin Mode, locked items cannot be equipped
        assertFalse(engine.buyOrEquipSkin("quantum"))
        assertFalse(engine.buyOrEquipTrail("quantum_star"))
        assertEquals("neon", engine.equippedSkinId)
        assertEquals("classic", engine.equippedTrailId)

        // Enable Admin Mode -> instant access to all 16 shop skins & 16 trails (still cannot equip Survival exclusive)
        engine.toggleAdminMode()
        assertTrue(engine.settings.adminMode)
        assertTrue(engine.buyOrEquipSkin("quantum"))
        assertEquals("quantum", engine.equippedSkinId)
        assertTrue(engine.buyOrEquipTrail("quantum_star"))
        assertEquals("quantum_star", engine.equippedTrailId)
        assertFalse(engine.buyOrEquipSkin(GameCatalog.SURVIVAL_SKIN_ID))
        assertEquals(0, engine.profile.coins)

        // Disable Admin Mode -> safely falls back to legitimately unlocked items
        engine.toggleAdminMode()
        assertFalse(engine.settings.adminMode)
        assertEquals("neon", engine.equippedSkinId)
        assertEquals("classic", engine.equippedTrailId)
    }

    @Test
    fun cyborgRivalsAndExclusiveSurvivalArenaWork() {
        val cb = TestCallbacks()
        val engine = PongEngine(InMemoryStorage(), cb, Random(77))
        engine.init()

        // Exclusive Survival arena cannot be bought or equipped even with huge coins
        engine.profile.coins = 99999
        assertFalse(engine.buyOrEquipSkin(GameCatalog.SURVIVAL_SKIN_ID))
        assertEquals("neon", engine.equippedSkinId)

        // Entering Survival setup & match forces exclusive arena + MACHINE rival + exclusive music track
        engine.openSetupSurvivalMenu()
        assertEquals(GameCatalog.SURVIVAL_SKIN_ID, engine.activeSkinId)
        assertEquals("MACHINE", engine.currentRivalName)
        engine.startMatch(GameMode.SURVIVAL)
        assertEquals(GameCatalog.SURVIVAL_SKIN_ID, engine.activeSkinId)
        assertEquals("MACHINE", engine.currentRivalName)
        assertEquals(GameCatalog.SURVIVAL_SKIN_ID, cb.lastMusicTrack)

        // Returning to menu restores equipped skin
        engine.goToMenu()
        assertEquals("neon", engine.activeSkinId)

        // 1P picks random Cyborg rivals from 24-cyborg catalog and never repeats back-to-back
        val seen = mutableSetOf<String>()
        var prev = ""
        for (i in 0 until 10) {
            engine.startMatch(GameMode.VS_AI)
            val rival = engine.currentRivalName
            assertTrue("Expected Cyborg rival from catalog, got $rival", GameCatalog.CYBORG_RIVALS.contains(rival))
            assertNotEquals("Back-to-back rival should not repeat", prev, rival)
            prev = rival
            seen.add(rival)
        }
        assertTrue("Expected multiple distinct random Cyborg rivals", seen.size >= 4)
    }

    @Test
    fun aiNeverSelfScoresOnServeAcrossDifficulties() {
        val cb = TestCallbacks()
        val engine = PongEngine(InMemoryStorage(), cb, Random(1234))
        engine.init()

        for (i in 0 until 45) {
            engine.selectDifficulty(Difficulty.entries[i % 3])
            engine.startMatch(GameMode.VS_AI)
            engine.serveDir = 1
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
    fun allFourteenOrbsPerModeTogglesAndGuideReturnWork() {
        val cb = TestCallbacks()
        val engine = PongEngine(InMemoryStorage(), cb, Random(99))
        engine.init()

        assertTrue(engine.areOrbsEnabledForMode(GameMode.VS_AI))
        assertTrue(engine.areOrbsEnabledForMode(GameMode.TWO_P))
        assertFalse(engine.areOrbsEnabledForMode(GameMode.SURVIVAL))

        engine.openQuickPlayMenu()
        engine.toggleOrbsForMode(GameMode.VS_AI)
        assertFalse(engine.areOrbsEnabledForMode(GameMode.VS_AI))
        engine.openOrbsGuide(engine.state)
        assertEquals(GameState.ORBS_GUIDE, engine.state)
        engine.closeOrbsGuide()
        assertEquals(GameState.QUICKPLAY, engine.state)

        engine.toggleOrbsForMode(GameMode.VS_AI)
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

        engine.player.power = 10f
        engine.applyOrbEffect(engine.player, engine.ai, "overdrive")
        assertEquals(100f, engine.player.power, 0.01f)

        val fastSpeed = engine.ball.speed
        engine.applyOrbEffect(engine.player, engine.ai, "slowmo")
        assertTrue(engine.ball.speed < fastSpeed)
        assertFalse(engine.ball.isSmash)

        engine.applyOrbEffect(engine.player, engine.ai, "phantom")
        assertEquals(GameConstants.ORB_GHOST_DURATION, engine.ball.ghostTimer, 0.01f)

        val yBeforeWarp = engine.ball.y
        engine.applyOrbEffect(engine.player, engine.ai, "warp")
        assertTrue(kotlin.math.abs(engine.ball.y - yBeforeWarp) >= 40f)
        assertTrue(engine.ball.vx > 0f)

        engine.applyOrbEffect(engine.player, engine.ai, "vortex")
        assertEquals(GameConstants.ORB_ZIGZAG_DURATION, engine.ball.zigzagTimer, 0.01f)

        engine.player.power = 20f
        engine.ai.power = 60f
        val coinsBeforeSiphon = engine.profile.coins
        engine.applyOrbEffect(engine.player, engine.ai, "siphon")
        assertEquals(55f, engine.player.power, 0.01f)
        assertEquals(20f, engine.ai.power, 0.01f)
        assertTrue(engine.ai.freezeTimer >= GameConstants.ORB_SIPHON_FREEZE_DURATION)
        assertTrue(engine.profile.coins >= coinsBeforeSiphon + 5)
    }

    @Test
    fun twelveDailyMissionsEscalateInDifficultyAcrossTiersAndBackExits() {
        val cb = TestCallbacks()
        val engine = PongEngine(InMemoryStorage(), cb, Random(5))
        engine.init()
        assertEquals(12, engine.daily.missions.size)
        assertEquals((1..12).toList(), engine.daily.missions.map { it.difficultyRank })
        assertEquals(12, engine.daily.missions.map { it.metric }.toSet().size)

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
        assertTrue(engine.profile.coins >= coinsBefore + 160 + 20)
        assertTrue(engine.unlockedTrophies.contains("daily_hero"))

        // Start Wave 2 (Tier 2) -> all 12 missions scale strictly harder & unique metrics
        assertTrue(engine.startNextMissionWave())
        assertEquals(2, engine.daily.tier)
        assertEquals(12, engine.daily.missions.size)
        assertEquals(12, engine.daily.missions.map { it.metric }.toSet().size)
        assertFalse(engine.daily.bonusClaimed)
        for (m in engine.daily.missions) {
            val baseId = m.id.substringBeforeLast("_t")
            val tpl = GameCatalog.MISSION_POOL.first { it.id == baseId }
            assertTrue("Tier 2 mission ${m.id} (${m.target}) must scale above base (${tpl.target})", m.target > tpl.target)
            assertEquals(tpl.reward + 8, m.reward)
        }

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

        assertTrue(engine.cycleEquippedUnlockedSkin())
        assertEquals("retro89", engine.equippedSkinId)
        assertTrue(engine.cycleEquippedUnlockedSkin())
        assertEquals("fireice", engine.equippedSkinId)
        assertTrue(engine.cycleEquippedUnlockedSkin())
        assertEquals("neon", engine.equippedSkinId)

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

        assertFalse(audio.renderChunk(buf))

        audio.playSfx(SfxEvent.SUPER_SHOT)
        assertTrue(audio.renderChunk(buf))
        assertTrue("Expected audible PCM samples for SUPER_SHOT", buf.any { it.toInt() != 0 })
        audio.playSfx(SfxEvent.MATCH_UNLOCK)
        assertTrue(audio.renderChunk(buf))

        // Every one of the 17 procedural arena tracks (16 collectible + Survival exclusive) synthesizes cleanly
        for (trackId in GameCatalog.SKINS.keys) {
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
