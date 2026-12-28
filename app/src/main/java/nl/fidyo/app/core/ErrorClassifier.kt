package nl.fidyo.app.core

/** Vertaalt de Engelse foutuitvoer van yt-dlp naar een fout die de app kan uitleggen. */
object ErrorClassifier {
    /** De volgorde telt: specifieke oorzaken staan boven algemene. */
    private val rules: List<Pair<FidyoError, Regex>> = listOf(
        FidyoError.NO_SPACE to rx("no space left on device|errno 28|enospc"),
        FidyoError.BOT_CHECK to rx("not a bot|captcha|fresh cookies|ip address is blocked"),
        FidyoError.PRIVATE_VIDEO to rx(
            "private video|video is private|account is( likely either)? private|" +
                "registered users who follow this account|do not have permission to view this post",
        ),
        FidyoError.GEO_BLOCKED to rx(
            "geo.?restrict|not available (in|from) your (country|location|region)|" +
                "not made this video available in your country",
        ),
        FidyoError.DRM_PROTECTED to rx("drm protected|drm.protection"),
        FidyoError.LIVE_STREAM to rx("live event will begin|premieres in|livestream|live stream|is not currently live"),
        FidyoError.RATE_LIMITED to rx("http error 429|too many requests|rate.?limit"),
        FidyoError.LOGIN_REQUIRED to rx(
            "confirm your age|age.?restricted|log ?in|logged.?in|sign in|members.only|join this channel|" +
                "registered users|empty media response|cookies",
        ),
        FidyoError.NO_VIDEO to rx("there is no video in this post|no video could be found|no video formats found"),
        FidyoError.NO_AUDIO to rx("unable to obtain file audio codec"),
        FidyoError.VIDEO_UNAVAILABLE to rx(
            "video unavailable|video (is )?not available|no longer available|has been removed|been terminated|" +
                "content is unreachable|page not found|http error 404|http error 410|video is unavailable|" +
                "video isn.t available",
        ),
        FidyoError.NO_INTERNET to rx(
            "failed to resolve|name or service not known|no address associated|network is unreachable|" +
                "temporary failure in name resolution|connection (refused|reset|aborted|timed out)|timed out|" +
                "unable to connect|software caused connection abort|incompleteread",
        ),
        FidyoError.INVALID_LINK to rx("unsupported url|is not a valid url"),
        FidyoError.OUTDATED to rx(
            "unable to extract|please report this issue|confirm you are on the latest version|" +
                "signature extraction failed|n challenge solving failed|requested format is not available|" +
                "http error 403|js challenge",
        ),
    )

    fun classify(output: String): FidyoError {
        // Waarschuwingen noemen vaak cookies of inloggen zonder dat dit de oorzaak is.
        val errors = output.lineSequence().filterNot { it.trimStart().startsWith("WARNING") }.joinToString("\n")
        return rules.firstOrNull { (_, pattern) -> pattern.containsMatchIn(errors) }?.first ?: FidyoError.UNKNOWN
    }

    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)
}
