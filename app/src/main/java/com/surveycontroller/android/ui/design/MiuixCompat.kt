package com.surveycontroller.android.ui.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.Slider as MiuixSlider
import top.yukonga.miuix.kmp.basic.Surface as MiuixSurface
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.extra.SuperDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtil
import top.yukonga.miuix.kmp.utils.SmoothRoundedCornerShape

/** Miuix 控件没有 contentColor 概念，这里保留 Material 的局部前景色语义。 */
val LocalStudioContentColor = staticCompositionLocalOf { Color.Unspecified }

@Composable
private fun studioContentColor(): Color =
    LocalStudioContentColor.current.takeIf { it.isSpecified } ?: MiuixTheme.colorScheme.onBackground

/** Miuix Text 的轻量兼容层：默认取当前内容前景色，且保留现有调用签名。 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = MiuixTheme.textStyles.main,
) {
    MiuixText(
        text = text,
        modifier = modifier,
        color = if (color.isSpecified) color else studioContentColor(),
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
    )
}

@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    MiuixIcon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = if (tint.isSpecified) tint else studioContentColor(),
    )
}

@Composable
fun Icon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    MiuixIcon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = if (tint.isSpecified) tint else studioContentColor(),
    )
}

/** Miuix 的主按钮沿用 Material 调用方的参数结构，视觉完全由 Miuix 提供。 */
data class StudioButtonColors(
    val containerColor: Color,
    val contentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
)

object ButtonDefaults {
    @Composable
    fun buttonColors(
        containerColor: Color = MaterialTheme.colorScheme.primary,
        contentColor: Color = MaterialTheme.colorScheme.onPrimary,
        disabledContainerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
        disabledContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
    ) = StudioButtonColors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = disabledContainerColor,
        disabledContentColor = disabledContentColor,
    )
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: StudioButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    val foreground = if (enabled) colors.contentColor else colors.disabledContentColor
    CompositionLocalProvider(LocalStudioContentColor provides foreground) {
        MiuixButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            cornerRadius = 16.dp,
            minHeight = 46.dp,
            insideMargin = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
            colors = MiuixButtonDefaults.buttonColors(
                color = colors.containerColor,
                disabledColor = colors.disabledContainerColor,
            ),
            content = content,
        )
    }
}

/** Miuix 的灰色胶囊按钮，承接原来的 OutlinedButton 层级。 */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = ButtonDefaults.buttonColors(
        containerColor = MiuixTheme.colorScheme.secondaryContainerVariant,
        contentColor = MiuixTheme.colorScheme.primary,
        disabledContainerColor = MiuixTheme.colorScheme.disabledSecondaryVariant,
        disabledContentColor = MiuixTheme.colorScheme.disabledOnSecondaryVariant,
    )
    CompositionLocalProvider(
        LocalStudioContentColor provides if (enabled) colors.contentColor else colors.disabledContentColor,
    ) {
        MiuixButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            cornerRadius = 14.dp,
            minHeight = 42.dp,
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
            colors = MiuixButtonDefaults.buttonColors(
                color = colors.containerColor,
                disabledColor = colors.disabledContainerColor,
            ),
            content = content,
        )
    }
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val foreground = if (enabled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.disabledOnSecondaryVariant
    CompositionLocalProvider(LocalStudioContentColor provides foreground) {
        MiuixSurface(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = SmoothRoundedCornerShape(12.dp),
            color = Color.Transparent,
        ) {
            Row(
                modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val container = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.secondaryContainerVariant
    val foreground = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSecondaryVariant
    CompositionLocalProvider(LocalStudioContentColor provides if (enabled) foreground else MiuixTheme.colorScheme.disabledOnSecondaryVariant) {
        MiuixSurface(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = SmoothRoundedCornerShape(18.dp),
            color = if (enabled) container else MiuixTheme.colorScheme.disabledSecondaryVariant,
        ) {
            Row(
                modifier = Modifier.defaultMinSize(minHeight = 34.dp)
                    .padding(horizontal = 13.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) { label() }
        }
    }
}

@Composable
fun FilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalStudioContentColor provides if (enabled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.disabledOnSecondaryVariant,
    ) {
        MiuixIconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            backgroundColor = if (enabled) MiuixTheme.colorScheme.secondaryContainerVariant else MiuixTheme.colorScheme.disabledSecondaryVariant,
            content = content,
        )
    }
}

/**
 * Miuix 风格的三段式切换条，用于配置工作区的「题目 / 运行参数 / 检查」。
 */
@Composable
fun StudioSegmentedTabs(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    MiuixSurface(
        modifier = modifier,
        shape = SmoothRoundedCornerShape(16.dp),
        color = MiuixTheme.colorScheme.secondaryContainerVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                MiuixSurface(
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                    shape = SmoothRoundedCornerShape(12.dp),
                    color = if (selected) MiuixTheme.colorScheme.primary else Color.Transparent,
                ) {
                    CompositionLocalProvider(
                        LocalStudioContentColor provides if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceSecondary,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 38.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    MiuixSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    MiuixSlider(
        progress = value,
        onProgressChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        minValue = valueRange.start,
        maxValue = valueRange.endInclusive,
        effect = true,
        decimalPlaces = 2,
    )
}

@Composable
fun Surface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp),
    color: Color = MiuixTheme.colorScheme.surface,
    contentColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalStudioContentColor provides contentColor) {
        MiuixSurface(
            modifier = modifier,
            shape = shape,
            color = color,
            border = border,
            content = content,
        )
    }
}

@Composable
fun HorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Box(
        modifier = modifier.fillMaxWidth().height(thickness).background(color),
    )
}

/**
 * 文本输入框兼容层。
 *
 * Miuix 的 TextField 使用浮动标签；这里将调用方的标签统一提升到输入框上方，
 * 形成更清晰的“字段名 + 圆角输入区”层次，并继续使用 Miuix 的输入框本体。
 */
data class StudioTextFieldColors(
    val focusedContainerColor: Color,
    val unfocusedContainerColor: Color,
    val unfocusedBorderColor: Color,
    val focusedBorderColor: Color,
)

object OutlinedTextFieldDefaults {
    @Composable
    fun colors(
        focusedContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        unfocusedContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        unfocusedBorderColor: Color = MiuixTheme.colorScheme.outline,
        focusedBorderColor: Color = MiuixTheme.colorScheme.primary,
    ) = StudioTextFieldColors(
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        unfocusedBorderColor = unfocusedBorderColor,
        focusedBorderColor = focusedBorderColor,
    )
}

@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    suffix: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: StudioTextFieldColors = OutlinedTextFieldDefaults.colors(),
) {
    val fieldBackground = when {
        !enabled -> MiuixTheme.colorScheme.disabledSecondaryVariant
        isError -> MaterialTheme.colorScheme.errorContainer
        else -> colors.unfocusedContainerColor
    }
    val labelColor = if (isError) MaterialTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceSecondary

    Column(modifier = modifier) {
        label?.let {
            CompositionLocalProvider(LocalStudioContentColor provides labelColor) {
                Box(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 6.dp)) { it() }
            }
        }
        val leading: (@Composable () -> Unit)? = leadingIcon?.let { icon ->
            {
                Box(Modifier.padding(start = 12.dp)) {
                    CompositionLocalProvider(LocalStudioContentColor provides MiuixTheme.colorScheme.onSurfaceSecondary) {
                        icon()
                    }
                }
            }
        }
        val trailing: (@Composable () -> Unit)? = if (trailingIcon != null || suffix != null) {
            {
                Row(
                    modifier = Modifier.padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    suffix?.invoke()
                    trailingIcon?.invoke()
                }
            }
        } else {
            null
        }
        MiuixTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            insideMargin = DpSize(16.dp, if (singleLine) 13.dp else 15.dp),
            backgroundColor = fieldBackground,
            cornerRadius = 16.dp,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = textStyle.copy(
                color = if (textStyle.color.isSpecified) textStyle.color else MiuixTheme.colorScheme.onBackground,
            ),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            leadingIcon = leading,
            trailingIcon = trailing,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            visualTransformation = visualTransformation,
        )
        (supportingText ?: placeholder)?.let { extra ->
            CompositionLocalProvider(
                LocalStudioContentColor provides if (isError) MaterialTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceSecondary,
            ) {
                Box(Modifier.fillMaxWidth().padding(start = 4.dp, top = 6.dp)) { extra() }
            }
        }
    }
}

/**
 * Miuix SuperDialog 的兼容层：保留原 AlertDialog 的 title/text/action 插槽。
 *
 * SuperDialog 的显示状态由全局 MiuixPopupHost 持有，因此必须在返回、
 * 离开页面和点击遮罩时都显式调用 [MiuixPopupUtil.dismissDialog]，
 * 否则弹层会在页面返回后继续残留。
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
) {
    val show = remember { mutableStateOf(true) }
    fun dismiss() {
        MiuixPopupUtil.dismissDialog(show)
        onDismissRequest()
    }
    BackHandler(enabled = show.value) { dismiss() }
    DisposableEffect(Unit) {
        onDispose { MiuixPopupUtil.dismissDialog(show) }
    }
    SuperDialog(
        show = show,
        modifier = modifier,
        onDismissRequest = { dismiss() },
        insideMargin = DpSize(24.dp, 24.dp),
        content = {
            title?.let { titleContent ->
                CompositionLocalProvider(LocalStudioContentColor provides MiuixTheme.colorScheme.onSurface) {
                    Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) { titleContent() }
                }
            }
            text?.let { textContent ->
                CompositionLocalProvider(LocalStudioContentColor provides MiuixTheme.colorScheme.onSurfaceSecondary) {
                    Box(Modifier.fillMaxWidth().padding(bottom = 18.dp)) { textContent() }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dismissButton?.let { action ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { action() }
                } ?: Spacer(Modifier.weight(1f))
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { confirmButton() }
            }
        },
    )
}

@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    strokeWidth: Dp = 2.dp,
    trackColor: Color = Color.Unspecified,
) {
    val indicatorColor = if (color.isSpecified) color else MiuixTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "studioProgress")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "studioProgressAngle",
    )
    Canvas(modifier.size(22.dp)) {
        val stroke = strokeWidth.toPx().coerceAtLeast(1f)
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        if (trackColor.isSpecified) {
            drawArc(trackColor, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
        }
        drawArc(
            color = indicatorColor,
            startAngle = angle - 90f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
) {
    val track = MiuixTheme.colorScheme.secondaryContainerVariant
    val foreground = MiuixTheme.colorScheme.primary
    val animated by rememberInfiniteTransition(label = "studioLinearProgress").animateFloat(
        initialValue = 0.12f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "studioLinearProgressValue",
    )
    val fraction = progress?.invoke()?.coerceIn(0f, 1f) ?: animated
    Box(
        modifier = modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(track),
    ) {
        Box(
            Modifier.fillMaxWidth(fraction).fillMaxHeight().background(foreground),
        )
    }
}
