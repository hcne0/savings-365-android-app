package com.vault365.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/** Light tick for keypad digits, filters and single-tile saves. */
internal fun View.keyTick() {
    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
}

/** Crisp confirmation for committing a batch. */
internal fun View.confirmTick() {
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.LONG_PRESS
    }
    performHapticFeedback(constant)
}
