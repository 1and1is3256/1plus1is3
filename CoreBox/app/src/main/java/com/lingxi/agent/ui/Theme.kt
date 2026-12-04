package com.lingxi.agent.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * CoreBox 设计系统 v2 ——「纸与仪」。
 *
 * 取自两套设计方法论（Taste Skill 的 anti-slop、Impeccable 的 paper & instruments）：
 * 1. 纸墨中性：背景与文字不带色相；
 * 2. 颜色是珠宝：蓝只出现在主操作、选中态、状态点；
 * 3. 扁平：只有仪表有实体感，其余无阴影；
 * 4. 一个系统：圆角、间距、字号全部来自 token；
 * 5. 功能文字不小于 11sp，正文 15sp，行高 1.5。
 */
object Ink2 {
    val Paper = Color(0xFFFBFBFA)
    val PaperRaised = Color(0xFFFFFFFF)
    val PaperDeep = Color(0xFFF1F1F0)
    val Ink = Color(0xFF16161A)
    val Text = Color(0xFF2A2A2E)
    val Muted = Color(0xFF6E6E76)
    val Faint = Color(0xFF9A9AA2)
    val Rule = Color(0x1F16161A)
    val Accent = Color(0xFF1D5BFF)
    val AccentDeep = Color(0xFF1748CC)
    val AccentSoft = Color(0xFFEBF1FF)
    val Danger = Color(0xFFC7452F)
}

/** 兼容旧引用，避免三屏里的颜色常量全部失效 */
val BrandBlue = Ink2.Accent
val BrandBlueDeep = Ink2.AccentDeep
val BrandBlueSoft = Ink2.AccentSoft
val Ink = Ink2.Ink
val InkSoft = Ink2.Muted
val Paper = Ink2.Paper
val Line = Ink2.Rule

private val Colors = lightColorScheme(
    primary = Ink2.Accent,
    onPrimary = Color.White,
    primaryContainer = Ink2.AccentSoft,
    onPrimaryContainer = Ink2.AccentDeep,
    secondary = Ink2.Text,
    onSecondary = Color.White,
    background = Ink2.Paper,
    onBackground = Ink2.Text,
    surface = Ink2.PaperRaised,
    onSurface = Ink2.Ink,
    surfaceVariant = Ink2.PaperDeep,
    onSurfaceVariant = Ink2.Muted,
    outline = Ink2.Rule,
    outlineVariant = Ink2.Rule,
    error = Ink2.Danger,
    onError = Color.White
)

private val Shapes2 = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

private val Base = Typography()

private val Typo = Typography(
    displaySmall = Base.displaySmall.copy(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 34.sp, letterSpacing = (-0.4).sp),
    headlineSmall = Base.headlineSmall.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleLarge = Base.titleLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    titleMedium = Base.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp),
    bodyLarge = Base.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp, fontWeight = FontWeight.Normal),
    bodyMedium = Base.bodyMedium.copy(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = Base.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
    labelLarge = Base.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    labelSmall = Base.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp)
)

/** 等宽字体用于元信息（时间、计数、模型名） */
val MonoStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 0.4.sp)

@Composable
fun CoreBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, shapes = Shapes2, typography = Typo, content = content)
}
