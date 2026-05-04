package fi.mielivihko.app.util

import android.view.HapticFeedbackConstants
import android.view.View

fun View.hapticConfirm() {
    performHapticFeedback(HapticFeedbackConstants.CONFIRM)
}

fun View.hapticTick() {
    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}

fun View.hapticGestureEnd() {
    performHapticFeedback(HapticFeedbackConstants.GESTURE_END)
}
