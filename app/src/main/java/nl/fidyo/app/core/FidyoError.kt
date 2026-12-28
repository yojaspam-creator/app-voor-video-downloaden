package nl.fidyo.app.core

/** Alle fouten die de gebruiker kan zien. De teksten staan in strings.xml. */
enum class FidyoError {
    INVALID_LINK,
    UNSUPPORTED_SITE,
    NOT_A_SINGLE_VIDEO,
    NO_INTERNET,
    MOBILE_DATA_OFF,
    PRIVATE_VIDEO,
    VIDEO_UNAVAILABLE,
    LOGIN_REQUIRED,
    BOT_CHECK,
    GEO_BLOCKED,
    LIVE_STREAM,
    NO_VIDEO,
    NO_AUDIO,
    DRM_PROTECTED,
    RATE_LIMITED,
    NO_SPACE,
    STORAGE_PERMISSION,
    SAVE_FAILED,
    OUTDATED,
    INTERRUPTED,
    UNKNOWN;

    /** Bij deze fouten is een verouderde yt-dlp een waarschijnlijke oorzaak. */
    val suggestsUpdate: Boolean
        get() = this == OUTDATED || this == BOT_CHECK || this == UNKNOWN

    /** Het ligt aan de video of het account: op een andere manier ophalen helpt niet. */
    val isDefinitive: Boolean
        get() = this in setOf(
            PRIVATE_VIDEO, VIDEO_UNAVAILABLE, LOGIN_REQUIRED, BOT_CHECK, GEO_BLOCKED,
            LIVE_STREAM, NO_AUDIO, DRM_PROTECTED, RATE_LIMITED, NO_SPACE,
        )

    /** De link zelf klopt niet; opnieuw proberen heeft dan geen zin. */
    val isLinkError: Boolean
        get() = this == INVALID_LINK || this == UNSUPPORTED_SITE || this == NOT_A_SINGLE_VIDEO
}

class FidyoException(
    val error: FidyoError,
    val details: String? = null,
    cause: Throwable? = null,
) : Exception(details ?: error.name, cause)
