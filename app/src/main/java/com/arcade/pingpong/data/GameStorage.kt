package com.arcade.pingpong.data

import android.content.Context
import android.content.SharedPreferences
import com.arcade.pingpong.model.*
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

interface GameStorage {
    fun loadSettings(): AppSettings
    fun saveSettings(settings: AppSettings)

    fun loadUnlockedSkins(): MutableSet<String>
    fun saveUnlockedSkins(skins: Set<String>)

    fun loadEquippedSkin(): String
    fun saveEquippedSkin(skinId: String)

    fun loadTournamentUseEquippedSkin(): Boolean
    fun saveTournamentUseEquippedSkin(useEquipped: Boolean)

    fun loadUnlockedTrails(): MutableSet<String>
    fun saveUnlockedTrails(trails: Set<String>)

    fun loadEquippedTrail(): String
    fun saveEquippedTrail(trailId: String)

    fun loadTournament(): TournamentProgress
    fun saveTournament(progress: TournamentProgress)

    fun loadRecords(savedTournamentsWon: Int): PlayerRecords
    fun saveRecords(records: PlayerRecords)

    fun loadUnlockedTrophies(): MutableSet<String>
    fun saveUnlockedTrophies(trophies: Set<String>)

    fun loadProfile(): PlayerProfile
    fun saveProfile(profile: PlayerProfile)

    fun loadDaily(expectedDate: String): DailyState?
    fun saveDaily(daily: DailyState)

    fun loadDifficulty(): Difficulty
    fun saveDifficulty(difficulty: Difficulty)

    fun loadSurvivalBest(): Int
    fun saveSurvivalBest(best: Int)

    fun isOnboarded(): Boolean
    fun setOnboarded(done: Boolean)

    fun clearAllProgress()
}

class SharedPrefsGameStorage(context: Context) : GameStorage {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadSettings(): AppSettings {
        val map = mutableMapOf(
            GameMode.TOURNAMENT to prefs.getBoolean("orbs_tournament", true),
            GameMode.VS_AI to prefs.getBoolean("orbs_vs_ai", true),
            GameMode.TWO_P to prefs.getBoolean("orbs_2p", true),
            GameMode.SURVIVAL to prefs.getBoolean("orbs_survival", false)
        )
        return AppSettings(
            haptics = prefs.getBoolean("haptics", true),
            musicMuted = prefs.getBoolean("music_muted", false),
            sfxMuted = prefs.getBoolean("sfx_muted", false),
            powerUpsByMode = map
        )
    }

    override fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putBoolean("haptics", settings.haptics)
            .putBoolean("music_muted", settings.musicMuted)
            .putBoolean("sfx_muted", settings.sfxMuted)
            .putBoolean("orbs_tournament", settings.powerUpsByMode[GameMode.TOURNAMENT] ?: true)
            .putBoolean("orbs_vs_ai", settings.powerUpsByMode[GameMode.VS_AI] ?: true)
            .putBoolean("orbs_2p", settings.powerUpsByMode[GameMode.TWO_P] ?: true)
            .putBoolean("orbs_survival", settings.powerUpsByMode[GameMode.SURVIVAL] ?: false)
            .apply()
    }

    override fun loadUnlockedSkins(): MutableSet<String> {
        val result = mutableSetOf("neon")
        val raw = prefs.getStringSet("unlocked_skins", null)
        if (raw != null) {
            for (s in raw) {
                GameCatalog.normalizeSkinId(s)?.let { result.add(it) }
            }
        }
        return result
    }

    override fun saveUnlockedSkins(skins: Set<String>) {
        prefs.edit().putStringSet("unlocked_skins", skins.toSet()).apply()
    }

    override fun loadEquippedSkin(): String {
        val saved = GameCatalog.normalizeSkinId(prefs.getString("equipped_skin", "neon"))
        return saved ?: "neon"
    }

    override fun saveEquippedSkin(skinId: String) {
        prefs.edit().putString("equipped_skin", skinId).apply()
    }

    override fun loadTournamentUseEquippedSkin(): Boolean =
        prefs.getBoolean("tournament_use_equipped_skin", false)

    override fun saveTournamentUseEquippedSkin(useEquipped: Boolean) {
        prefs.edit().putBoolean("tournament_use_equipped_skin", useEquipped).apply()
    }

    override fun loadUnlockedTrails(): MutableSet<String> {
        val result = mutableSetOf("classic")
        val raw = prefs.getStringSet("unlocked_trails", null)
        if (raw != null) {
            for (t in raw) {
                if (GameCatalog.TRAILS.containsKey(t)) result.add(t)
            }
        }
        return result
    }

    override fun saveUnlockedTrails(trails: Set<String>) {
        prefs.edit().putStringSet("unlocked_trails", trails.toSet()).apply()
    }

    override fun loadEquippedTrail(): String {
        val saved = prefs.getString("equipped_trail", "classic") ?: "classic"
        return if (GameCatalog.TRAILS.containsKey(saved)) saved else "classic"
    }

    override fun saveEquippedTrail(trailId: String) {
        prefs.edit().putString("equipped_trail", trailId).apply()
    }

    override fun loadTournament(): TournamentProgress {
        val round = prefs.getInt("tourney_round", 0).coerceIn(0, GameCatalog.TOURNAMENT_ROUNDS.lastIndex)
        val mask = prefs.getInt("tourney_completed_mask", 0)
        val completed = BooleanArray(4) { i -> (mask and (1 shl i)) != 0 }
        val won = max(0, prefs.getInt("tourney_won", 0))
        return TournamentProgress(round, completed, won)
    }

    override fun saveTournament(progress: TournamentProgress) {
        var mask = 0
        for (i in progress.completedRounds.indices) {
            if (progress.completedRounds[i]) mask = mask or (1 shl i)
        }
        prefs.edit()
            .putInt("tourney_round", progress.currentRound)
            .putInt("tourney_completed_mask", mask)
            .putInt("tourney_won", progress.tournamentsWon)
            .apply()
    }

    override fun loadRecords(savedTournamentsWon: Int): PlayerRecords {
        return PlayerRecords(
            tournamentsWon = max(savedTournamentsWon, prefs.getInt("rec_tournaments", 0)),
            currentWinStreak = max(0, prefs.getInt("rec_cur_streak", 0)),
            bestWinStreak = max(0, prefs.getInt("rec_best_streak", 0)),
            maxRally = max(0, prefs.getInt("rec_max_rally", 0)),
            totalSuperShots = max(0, prefs.getInt("rec_super_shots", 0)),
            totalSmashes = max(0, prefs.getInt("rec_smashes", 0)),
            totalOrbs = max(0, prefs.getInt("rec_orbs", 0))
        )
    }

    override fun saveRecords(records: PlayerRecords) {
        prefs.edit()
            .putInt("rec_tournaments", records.tournamentsWon)
            .putInt("rec_cur_streak", records.currentWinStreak)
            .putInt("rec_best_streak", records.bestWinStreak)
            .putInt("rec_max_rally", records.maxRally)
            .putInt("rec_super_shots", records.totalSuperShots)
            .putInt("rec_smashes", records.totalSmashes)
            .putInt("rec_orbs", records.totalOrbs)
            .apply()
    }

    override fun loadUnlockedTrophies(): MutableSet<String> {
        val result = mutableSetOf<String>()
        val raw = prefs.getStringSet("unlocked_trophies", null)
        if (raw != null) {
            for (t in raw) {
                if (GameCatalog.TROPHIES.any { it.id == t }) result.add(t)
            }
        }
        return result
    }

    override fun saveUnlockedTrophies(trophies: Set<String>) {
        prefs.edit().putStringSet("unlocked_trophies", trophies.toSet()).apply()
    }

    override fun loadProfile(): PlayerProfile {
        return PlayerProfile(
            coins = max(0, prefs.getInt("prof_coins", 0)),
            xp = max(0, prefs.getInt("prof_xp", 0)),
            level = max(1, prefs.getInt("prof_level", 1)),
            dailyStreak = max(0, prefs.getInt("prof_daily_streak", 0)),
            lastCompletedDay = prefs.getString("prof_last_day", "") ?: "",
            missionTier = max(1, prefs.getInt("prof_mission_tier", 1))
        )
    }

    override fun saveProfile(profile: PlayerProfile) {
        prefs.edit()
            .putInt("prof_coins", profile.coins)
            .putInt("prof_xp", profile.xp)
            .putInt("prof_level", profile.level)
            .putInt("prof_daily_streak", profile.dailyStreak)
            .putString("prof_last_day", profile.lastCompletedDay)
            .putInt("prof_mission_tier", profile.missionTier)
            .apply()
    }

    override fun loadDaily(expectedDate: String): DailyState? =
        deserializeDaily(prefs.getString("daily_json", null), expectedDate)

    override fun saveDaily(daily: DailyState) {
        prefs.edit().putString("daily_json", serializeDaily(daily)).apply()
    }

    override fun loadDifficulty(): Difficulty =
        Difficulty.fromKey(prefs.getString("difficulty", "normal"))

    override fun saveDifficulty(difficulty: Difficulty) {
        prefs.edit().putString("difficulty", difficulty.key).apply()
    }

    override fun loadSurvivalBest(): Int = max(0, prefs.getInt("survival_best", 0))

    override fun saveSurvivalBest(best: Int) {
        prefs.edit().putInt("survival_best", best).apply()
    }

    override fun isOnboarded(): Boolean = prefs.getBoolean("onboarded", false)

    override fun setOnboarded(done: Boolean) {
        prefs.edit().putBoolean("onboarded", done).apply()
    }

    override fun clearAllProgress() {
        val keepMusicMuted = prefs.getBoolean("music_muted", false)
        val keepSfxMuted = prefs.getBoolean("sfx_muted", false)
        prefs.edit().clear()
            .putBoolean("onboarded", true)
            .putBoolean("music_muted", keepMusicMuted)
            .putBoolean("sfx_muted", keepSfxMuted)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "neon_pong_native_prefs"

        fun serializeDaily(daily: DailyState): String {
            val root = JSONObject()
            root.put("date", daily.date)
            root.put("bonusClaimed", daily.bonusClaimed)
            root.put("tier", daily.tier)
            root.put("wave", daily.wave)
            val arr = JSONArray()
            for (m in daily.missions) {
                val obj = JSONObject()
                obj.put("id", m.id)
                obj.put("metric", m.metric)
                obj.put("title", m.title)
                obj.put("target", m.target)
                obj.put("reward", m.reward)
                obj.put("difficultyRank", m.difficultyRank)
                obj.put("isPeak", m.isPeak)
                obj.put("progress", m.progress)
                obj.put("done", m.done)
                arr.put(obj)
            }
            root.put("missions", arr)
            return root.toString()
        }

        fun deserializeDaily(json: String?, expectedDate: String): DailyState? {
            if (json.isNullOrBlank()) return null
            return try {
                val root = JSONObject(json)
                if (root.optString("date") != expectedDate) return null
                val arr = root.optJSONArray("missions") ?: return null
                if (arr.length() != GameConstants.DAILY_MISSION_COUNT) return null
                val list = mutableListOf<DailyMission>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val metric = o.optString("metric", "")
                    if (metric.isEmpty()) return null
                    list.add(
                        DailyMission(
                            id = o.optString("id"),
                            metric = metric,
                            title = o.optString("title"),
                            target = max(1, o.optInt("target", 1)),
                            reward = max(0, o.optInt("reward", 25)),
                            difficultyRank = o.optInt("difficultyRank", i + 1).coerceIn(1, 6),
                            isPeak = o.optBoolean("isPeak", false),
                            progress = max(0, o.optInt("progress", 0)),
                            done = o.optBoolean("done", false)
                        )
                    )
                }
                DailyState(
                    date = expectedDate,
                    missions = list,
                    bonusClaimed = root.optBoolean("bonusClaimed", false),
                    tier = max(1, root.optInt("tier", 1)),
                    wave = max(1, root.optInt("wave", 1))
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
