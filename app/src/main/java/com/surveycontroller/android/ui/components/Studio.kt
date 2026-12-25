package com.surveycontroller.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.surveycontroller.android.ui.design.Icon
import com.surveycontroller.android.ui.design.Surface
import com.surveycontroller.android.ui.design.Text
import com.surveycontroller.android.ui.theme.ChromeDarkColors
import com.surveycontroller.android.ui.theme.LocalChromeDarkTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SmoothRoundedCornerShape

internal val distributionColors = listOf(
    Color(0xFF4D68C9), Color(0xFF63A6A1), Color(0xFFC28A66), Color(0xFF748392),
    Color(0xFF8D73B1), Color(0xFFB89F77), Color(0xFF55738C), Color(0xFFAD8296),
)

@Composable
internal fun studioSuccessColor(): Color =
    if (LocalChromeDarkTheme.current) ChromeDarkColors.success else Color(0xFF237246)

@Composable
internal fun Modifier.studioFeature(): Modifier =
    background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(24.dp))

/**
 * Miuix 卡片，统一应用的圆角、留白和层级。
 *
 * @param color 卡片底色；报警或强调场景可传入错误色容器。
 */
@Composable
internal fun StudioCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = if (border != null) {
            modifier.border(border.width, border.brush, SmoothRoundedCornerShape(22.dp))
        } else {
            modifier
        },
        cornerRadius = 22.dp,
        insideMargin = PaddingValues(0.dp),
        color = color,
        content = content,
    )
}

@Composable
internal fun StudioEmblem(icon: ImageVector) {
    val chromeDark = LocalChromeDarkTheme.current
    val background = if (chromeDark) ChromeDarkColors.emblem else MaterialTheme.colorScheme.primaryContainer
    val foreground = if (chromeDark) ChromeDarkColors.emblemInk else MaterialTheme.colorScheme.onPrimaryContainer
    Box(
        Modifier.size(42.dp).background(background, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
internal fun StudioHeading(title: String, subtitle: String? = null, icon: ImageVector? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) StudioEmblem(icon)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            if (subtitle != null) {
                Text(
                    subtitle,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/**
 * 统一的沉浸式双层标题栏：返回键 + 标题 +（可选）副标题 + 右侧操作。
 */
@Composable
internal fun StudioTopBar(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f).padding(start = 2.dp, end = 8.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    content = actions,
                )
            }
        }
    }
}
