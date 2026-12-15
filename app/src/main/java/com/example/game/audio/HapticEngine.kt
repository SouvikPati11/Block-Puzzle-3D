package com.example.game.audio

import android.view.HapticFeedbackConstants
import android.view.View

class HapticEngine {
  @Volatile var vibrationEnabled: Boolean = true

  fun triggerTap(view: View?) {
    if (!vibrationEnabled || view == null) return
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
  }

  fun triggerPlace(view: View?) {
    if (!vibrationEnabled || view == null) return
    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
  }

  fun triggerClear(view: View?) {
    if (!vibrationEnabled || view == null) return
    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
  }
}
