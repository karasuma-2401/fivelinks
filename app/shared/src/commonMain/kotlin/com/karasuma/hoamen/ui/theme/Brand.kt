package com.karasuma.hoamen.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import hoamen_cmp.app.shared.generated.resources.Res
import hoamen_cmp.app.shared.generated.resources.hoamen_app_icon
import org.jetbrains.compose.resources.painterResource

/** Họa Men Chu Đậu porcelain plate app icon for hosts that show one, e.g. desktop windows. */
@Composable
fun hoaMenAppIcon(): Painter = painterResource(Res.drawable.hoamen_app_icon)
