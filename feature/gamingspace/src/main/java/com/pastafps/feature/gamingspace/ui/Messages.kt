package com.pastafps.feature.gamingspace.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.feature.gamingspace.R
import com.pastafps.feature.gamingspace.state.MessageKind
import com.pastafps.feature.gamingspace.state.UiMessage

/** Localized text for an availability result. Used by Game Focus and launch messages. */
@Composable
fun availabilityText(status: AppAvailability): String = stringResource(
    when (status) {
        AppAvailability.AVAILABLE -> R.string.gf_status_available
        AppAvailability.NOT_INSTALLED -> R.string.gf_status_not_installed
        AppAvailability.DISABLED -> R.string.gf_status_disabled
        AppAvailability.NOT_LAUNCHABLE -> R.string.gf_status_not_launchable
    },
)

/** Localized snackbar text for any [UiMessage]. Exhaustive, so a new kind fails to compile until handled. */
@Composable
fun messageText(message: UiMessage): String = when (message.kind) {
    MessageKind.ADDED -> stringResource(R.string.gs_msg_added)
    MessageKind.REMOVED -> stringResource(R.string.gs_msg_removed)
    MessageKind.SAVED -> stringResource(R.string.gs_msg_saved)
    MessageKind.LAUNCHED -> stringResource(R.string.gf_msg_launched)
    MessageKind.HISTORY_NOT_SAVED -> stringResource(R.string.gf_msg_history_not_saved)
    MessageKind.LAUNCH_UNAVAILABLE -> message.availability?.let { availabilityText(it) }
        ?: stringResource(R.string.gs_msg_error)
    MessageKind.LAUNCH_NOT_VISIBLE -> stringResource(R.string.gs_msg_launch_not_visible)
    MessageKind.LAUNCH_FAILED -> stringResource(R.string.gs_msg_launch_failed)
    MessageKind.CATEGORY_DUPLICATE -> stringResource(R.string.gs_msg_category_duplicate)
    MessageKind.CATEGORY_INVALID -> stringResource(R.string.gs_msg_category_invalid)
    MessageKind.ERROR -> stringResource(R.string.gs_msg_error)
}
