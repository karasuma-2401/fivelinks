package com.karasuma.hoamen

import androidx.compose.runtime.Composable

// No system back button on this platform.
@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
