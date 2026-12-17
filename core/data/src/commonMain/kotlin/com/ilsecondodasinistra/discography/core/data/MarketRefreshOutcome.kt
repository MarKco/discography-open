package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.discogs.DiscogsException

/** What the price refresh does after Discogs failed on a release. */
internal enum class RefreshOutcome {
    /** Try the whole run again later (backoff). */
    Retry,

    /** Leave this release and go on with the next. */
    Skip,

    /** Nothing more to do and nothing to report (no token). */
    Stop,

    /** It keeps failing: end the run as failed instead of retrying for ever. */
    GiveUp,
}

internal const val MAX_REFRESH_ATTEMPTS = 5
internal const val MAX_CONSECUTIVE_SERVER_ERRORS = 5

/**
 * Rate limits and network problems are worth a retry, but only [MAX_REFRESH_ATTEMPTS] times; a server error
 * (HTTP 4xx/5xx) concerns one release, so it is skipped, until [MAX_CONSECUTIVE_SERVER_ERRORS] in a row say that
 * it isn't about the release (an invalid token, Discogs down).
 */
internal fun refreshFailureOutcome(reason: DiscogsException.Reason, runAttemptCount: Int, consecutiveServerErrors: Int): RefreshOutcome =
    when (reason) {
        DiscogsException.Reason.NoToken -> RefreshOutcome.Stop
        DiscogsException.Reason.NotFound -> RefreshOutcome.Skip
        DiscogsException.Reason.RateLimited, DiscogsException.Reason.Network ->
            if (runAttemptCount + 1 >= MAX_REFRESH_ATTEMPTS) RefreshOutcome.GiveUp else RefreshOutcome.Retry
        DiscogsException.Reason.Server ->
            if (consecutiveServerErrors >= MAX_CONSECUTIVE_SERVER_ERRORS) RefreshOutcome.GiveUp else RefreshOutcome.Skip
    }
