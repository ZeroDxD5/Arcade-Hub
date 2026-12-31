package com.arcadehub.app.utils

import android.view.KeyEvent
import android.view.MotionEvent

object GamepadEventBus {
    @Volatile
    var isTesterActive: Boolean = false

    @Volatile
    var onKeyEvent: ((KeyEvent) -> Boolean)? = null

    @Volatile
    var onMotionEvent: ((MotionEvent) -> Boolean)? = null
}
