package nl.fidyo.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

/** De teksten komen uit de broncode van yt-dlp en de antwoorden van de platforms. */
class ErrorClassifierTest {
    private val report = "; please report this issue on  https://github.com/yt-dlp/yt-dlp/issues?q= , filling out " +
        "the appropriate issue template. Confirm you are on the latest version using  yt-dlp -U"

    private fun check(expected: FidyoError, vararg messages: String) = messages.forEach {
        assertEquals(it, expected, ErrorClassifier.classify(it))
    }

    @Test
    fun `prive en verwijderd`() {
        check(
            FidyoError.PRIVATE_VIDEO,
            "ERROR: [youtube] abc: Private video. Sign in if you've been granted access to this video",
            "ERROR: [TikTok] 1: This user's account is private. Log into an account that has access",
            "ERROR: [Instagram] a: This content is only available for registered users who follow this account",
        )
        check(
            FidyoError.VIDEO_UNAVAILABLE,
            "ERROR: [youtube] abc: Video unavailable",
            "ERROR: [youtube] abc: This video is unavailable",
            "ERROR: [youtube] abc: This video isn\u2019t available anymore",
            "ERROR: [youtube] abc: Video unavailable. This video has been removed by the uploader",
            "ERROR: [TikTok] 1: Video not available, status code 10204",
        )
    }

    @Test
    fun `inloggen en botcontrole`() {
        check(
            FidyoError.LOGIN_REQUIRED,
            "ERROR: [youtube] abc: Sign in to confirm your age. This video may be inappropriate for some users.",
            "ERROR: [Instagram] a: Instagram sent an empty media response. Check if this post is accessible in your " +
                "browser without being logged-in.",
            "ERROR: [Instagram] a: You need to log in to access this content",
        )
        check(
            FidyoError.BOT_CHECK,
            "ERROR: [youtube] abc: Sign in to confirm you\u2019re not a bot. Use --cookies-from-browser or --cookies",
            "ERROR: [TikTok] 1: Fresh cookies (not necessarily logged in) are needed",
            "ERROR: [TikTok] 1: Your IP address is blocked from accessing this post",
        )
    }

    @Test
    fun `netwerk en opslag`() {
        check(
            FidyoError.NO_INTERNET,
            "ERROR: [youtube] abc: Unable to download API page: Failed to resolve 'www.youtube.com' ([Errno 7] No " +
                "address associated with hostname) (caused by TransportError(...))",
            "ERROR: Unable to download video: The read operation timed out",
        )
        check(
            FidyoError.NO_SPACE,
            "ERROR: unable to write data: [Errno 28] No space left on device",
            "OSError: [Errno 28] No space left on device",
        )
        check(FidyoError.RATE_LIMITED, "ERROR: [youtube] abc: HTTP Error 429: Too Many Requests")
    }

    @Test
    fun `overige inhoudsfouten`() {
        check(FidyoError.INVALID_LINK, "ERROR: Unsupported URL: https://voorbeeld.nl")
        check(FidyoError.NO_VIDEO, "ERROR: [Instagram] a: There is no video in this post")
        check(FidyoError.NO_AUDIO, "ERROR: Postprocessing: WARNING: unable to obtain file audio codec with ffprobe")
        check(FidyoError.DRM_PROTECTED, "ERROR: [youtube] abc: This video is DRM protected")
        check(FidyoError.LIVE_STREAM, "ERROR: [youtube] abc: This live event will begin in 3 hours.")
        check(
            FidyoError.GEO_BLOCKED,
            "ERROR: [youtube] abc: Video unavailable. The uploader has not made this video available in your country",
        )
    }

    @Test
    fun `verouderde yt-dlp`() {
        check(
            FidyoError.OUTDATED,
            "ERROR: [TikTok] 1: Unable to extract universal data for rehydration$report",
            "ERROR: unable to download video data: HTTP Error 403: Forbidden",
            "ERROR: [youtube] abc: Requested format is not available. Use --list-formats for a list",
        )
    }

    @Test
    fun `waarschuwingen bepalen de fout niet`() {
        val output = """
            WARNING: [youtube] Some formats may be missing. Use --cookies to log in
            ERROR: [youtube] abc: Video unavailable
        """.trimIndent()
        check(FidyoError.VIDEO_UNAVAILABLE, output)
        check(FidyoError.UNKNOWN, "", "Traceback: iets onverwachts")
    }
}
