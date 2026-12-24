package com.pastafps.feature.gamingspace.state

import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.launch.LaunchOutcome

/** Maps a launch outcome to the message the user sees. Pure, so it can be unit tested. */
fun launchMessage(outcome: LaunchOutcome, token: Long): UiMessage = when (outcome) {
    is LaunchOutcome.Started -> UiMessage(
        kind = if (outcome.historyRecorded) MessageKind.LAUNCHED else MessageKind.HISTORY_NOT_SAVED,
        token = token,
    )
    is LaunchOutcome.Unavailable -> UiMessage(
        kind = MessageKind.LAUNCH_UNAVAILABLE,
        token = token,
        availability = outcome.status,
    )
    is LaunchOutcome.Failed -> UiMessage(
        kind = if (outcome.code == FailureCodes.NOT_VISIBLE) MessageKind.LAUNCH_NOT_VISIBLE else MessageKind.LAUNCH_FAILED,
        token = token,
    )
}
