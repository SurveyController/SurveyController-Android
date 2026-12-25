package com.surveycontroller.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.surveycontroller.android.ui.design.Icon
import com.surveycontroller.android.ui.design.Text
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SmoothRoundedCornerShape

/** 一个底部导航项。 */
data class StudioTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Miuix 风格的悬浮胶囊底栏。
 *
 * 与 Miuix 自带 NavigationBar 相比，这里保留了应用「只显示图标」的设置：
 * 切换时高度同步收紧，选中项使用柔和的主题容器色。
 */
@Composable
fun StudioBottomBar(
    items: List<StudioTabItem>,
    selectedRoute: String?,
    showLabels: Boolean,
    onSelect: (StudioTabItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 7.dp),
            shape = SmoothRoundedCornerShape(25.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 1.5f,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { tab ->
                    val selected = tab.route == selectedRoute
                    Surface(
                        onClick = { onSelect(tab) },
                        modifier = Modifier.weight(1f).height(if (showLabels) 54.dp else 44.dp),
                        shape = SmoothRoundedCornerShape(19.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            if (showLabels) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
