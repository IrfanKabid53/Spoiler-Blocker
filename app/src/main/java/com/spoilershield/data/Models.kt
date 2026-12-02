package com.spoilershield.data

import org.json.JSONArray
import org.json.JSONObject

enum class Category(val label: String, val tag: String, val accent: Long) {
    MOVIE("Movie", "FILM", 0xFF8B5CF6),
    TV("TV Series", "SERIES", 0xFF60A5FA),
    ANIME("Anime", "ANIME", 0xFFF472B6),
    GAME("Game", "GAME", 0xFF34D399),
    SPORTS("Sports", "MATCH", 0xFFF59E0B),
    CUSTOM("Custom", "TOPIC", 0xFFA78BFA)
}

enum class MaskMode(val label: String, val blurb: String) {
    WARNING("Warning", "A subtle banner tells you a possible spoiler was seen. Nothing is covered."),
    TEXT_SHIELD("Text Shield", "Covers only the matching text."),
    CONTENT_SHIELD("Content Shield", "Covers the whole post or message around the match."),
    STRICT("Strict", "Covers the largest enclosing area and rescans faster.")
}

enum class NotifMode(val label: String, val blurb: String) {
    ALLOW("Allow all", "Notifications are left untouched."),
    WARN("Warn only", "Notifications stay; you get a spoiler warning alert."),
    HIDE_PREVIEW("Hide previews", "The original is replaced by a neutral one that opens the original app."),
    BLOCK("Block", "Matching notifications are dismissed from the shade.")
}

data class Profile(
    val id: String,
    val name: String,
    val category: Category,
    val keywords: List<String>,
    val packages: Set<String>,
    val level: MaskMode,
    val accent: Long,
    val enabled: Boolean,
    val expiresAt: Long?,
    val createdAt: Long
) {
    fun isLive(now: Long) = enabled && (expiresAt == null || now < expiresAt)
    fun isExpired(now: Long) = expiresAt != null && now >= expiresAt

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("cat", category.name)
        .put("kw", JSONArray(keywords)).put("pk", JSONArray(packages.toList()))
        .put("lvl", level.name).put("accent", accent).put("on", enabled)
        .put("exp", expiresAt ?: JSONObject.NULL).put("created", createdAt)

    companion object {
        fun fromJson(o: JSONObject) = Profile(
            id = o.getString("id"),
            name = o.getString("name"),
            category = enumOr(o.optString("cat"), Category.CUSTOM),
            keywords = o.getJSONArray("kw").strings(),
            packages = o.getJSONArray("pk").strings().toSet(),
            level = enumOr(o.optString("lvl"), MaskMode.CONTENT_SHIELD),
            accent = o.optLong("accent", Category.CUSTOM.accent),
            enabled = o.optBoolean("on", true),
            expiresAt = if (o.isNull("exp")) null else o.getLong("exp"),
            createdAt = o.optLong("created", 0L)
        )
    }
}

data class Settings(
    val protectionOn: Boolean = false,
    val defaultLevel: MaskMode = MaskMode.CONTENT_SHIELD,
    val wholeWord: Boolean = true,
    val notifMode: NotifMode = NotifMode.WARN,
    val pausedUntil: Long = 0L,
    val scheduleOn: Boolean = false,
    val scheduleStartMin: Int = 8 * 60,
    val scheduleEndMin: Int = 23 * 60,
    val historyOn: Boolean = true,
    /** 0 = off, 1 = reduced, 2 = full */
    val animation: Int = 2,
    val seeded: Boolean = false,
    val onboarded: Boolean = false,
    val detectedTotal: Int = 0,
    val scanImages: Boolean = false,
    val autoScroll: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject()
        .put("on", protectionOn).put("lvl", defaultLevel.name).put("ww", wholeWord)
        .put("notif", notifMode.name).put("pause", pausedUntil).put("sch", scheduleOn)
        .put("s0", scheduleStartMin).put("s1", scheduleEndMin).put("hist", historyOn)
        .put("anim", animation).put("seeded", seeded).put("onb", onboarded).put("det", detectedTotal).put("img", scanImages).put("as", autoScroll)

    companion object {
        fun fromJson(o: JSONObject): Settings {
            val d = Settings()
            return Settings(
                protectionOn = o.optBoolean("on", d.protectionOn),
                defaultLevel = enumOr(o.optString("lvl"), d.defaultLevel),
                wholeWord = o.optBoolean("ww", d.wholeWord),
                notifMode = enumOr(o.optString("notif"), d.notifMode),
                pausedUntil = o.optLong("pause", 0L),
                scheduleOn = o.optBoolean("sch", false),
                scheduleStartMin = o.optInt("s0", d.scheduleStartMin),
                scheduleEndMin = o.optInt("s1", d.scheduleEndMin),
                historyOn = o.optBoolean("hist", true),
                animation = o.optInt("anim", 2),
                seeded = o.optBoolean("seeded", false),
                onboarded = o.optBoolean("onb", false),
                detectedTotal = o.optInt("det", 0),
                scanImages = o.optBoolean("img", false),
                autoScroll = o.optBoolean("as", true)
            )
        }
    }
}

/** History deliberately stores NO post/message content: only app, profile, the matched keyword and time. */
data class Detection(val ts: Long, val app: String, val profile: String, val term: String, val source: String) {
    fun toJson(): JSONObject = JSONObject().put("ts", ts).put("app", app).put("p", profile).put("t", term).put("src", source)

    companion object {
        fun fromJson(o: JSONObject) = Detection(o.getLong("ts"), o.getString("app"), o.getString("p"), o.getString("t"), o.optString("src", "screen"))
    }
}

data class AppState(
    val profiles: List<Profile> = emptyList(),
    val settings: Settings = Settings(),
    val history: List<Detection> = emptyList()
) {
    fun toJson(): String = JSONObject()
        .put("profiles", JSONArray(profiles.map { it.toJson() }))
        .put("settings", settings.toJson())
        .put("history", JSONArray(history.map { it.toJson() }))
        .toString()

    companion object {
        fun fromJson(raw: String): AppState {
            val o = JSONObject(raw)
            val ps = o.optJSONArray("profiles")?.let { a -> List(a.length()) { Profile.fromJson(a.getJSONObject(it)) } } ?: emptyList()
            val hs = o.optJSONArray("history")?.let { a -> List(a.length()) { Detection.fromJson(a.getJSONObject(it)) } } ?: emptyList()
            return AppState(ps, o.optJSONObject("settings")?.let { Settings.fromJson(it) } ?: Settings(), hs)
        }
    }
}

private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }

private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default
