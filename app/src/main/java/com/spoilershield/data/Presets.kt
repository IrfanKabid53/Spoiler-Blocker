package com.spoilershield.data

object Presets {
    const val DOOMSDAY_NAME = "AVENGERS: DOOMSDAY"

    val DOOMSDAY_KEYWORDS = listOf(
        "Avengers Doomsday", "Avengers: Doomsday", "Doomsday", "Avengers", "Marvel", "MCU",
        "Doctor Doom", "Victor von Doom", "Robert Downey Jr", "RDJ", "Doomsday spoilers",
        "Doomsday ending", "Doomsday death", "Doomsday leak", "Doomsday leaked", "Doomsday review",
        "Doomsday reaction", "Doomsday scene", "Doomsday clip", "Doomsday post credits",
        "Doomsday post-credit scene", "Avengers Doomsday spoilers", "Avengers Doomsday ending",
        "Avengers Doomsday leak", "Avengers Doomsday scene", "Avengers Doomsday clip",
        "Avengers Doomsday soundtrack"
    )

    /** Well-known social apps. Used ONLY to pre-select apps that are actually installed; never to assume presence. */
    val KNOWN_SOCIAL = setOf(
        "com.facebook.katana", "com.facebook.lite", "com.instagram.android", "com.facebook.orca",
        "com.whatsapp", "com.google.android.youtube", "com.reddit.frontpage",
        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.twitter.android",
        "org.telegram.messenger", "com.discord"
    )

    val ACCENTS = listOf(0xFF8B5CF6, 0xFF60A5FA, 0xFFF472B6, 0xFF34D399, 0xFFF59E0B, 0xFFEF4444)
}
