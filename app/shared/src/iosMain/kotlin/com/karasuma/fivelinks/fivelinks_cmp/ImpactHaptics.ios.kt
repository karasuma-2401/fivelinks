@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.karasuma.fivelinks.fivelinks_cmp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy
import platform.UIKit.UIImpactFeedbackStyle.UIImpactFeedbackStyleLight
import platform.UIKit.UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium

@Composable
actual fun rememberImpactHaptics(): ImpactHaptics {
    val scope = rememberCoroutineScope()
    return remember(scope) { IosImpactHaptics(scope) }
}

private class IosImpactHaptics(private val scope: CoroutineScope) : ImpactHaptics {
    private val light = UIImpactFeedbackGenerator(UIImpactFeedbackStyleLight)
    private val medium = UIImpactFeedbackGenerator(UIImpactFeedbackStyleMedium)
    private val heavy = UIImpactFeedbackGenerator(UIImpactFeedbackStyleHeavy)

    override fun strike() = light.impactOccurred()

    override fun shatter() {
        medium.impactOccurred()
        scope.launch {
            medium.prepare()
            delay(70)
            medium.impactOccurred()
        }
    }

    override fun quake() {
        heavy.impactOccurred()
        scope.launch {
            heavy.prepare()
            delay(100)
            heavy.impactOccurred()
            medium.prepare()
            delay(100)
            medium.impactOccurred()
        }
    }
}
