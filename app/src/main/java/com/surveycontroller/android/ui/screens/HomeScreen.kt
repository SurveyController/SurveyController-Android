package com.surveycontroller.android.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surveycontroller.android.provider.SurveyProviderType
import com.surveycontroller.android.ui.MainViewModel
import com.surveycontroller.android.ui.components.StudioCard
import com.surveycontroller.android.ui.components.StudioEmblem
import com.surveycontroller.android.ui.design.Button
import com.surveycontroller.android.ui.design.CircularProgressIndicator
import com.surveycontroller.android.ui.design.HorizontalDivider
import com.surveycontroller.android.ui.design.Icon
import com.surveycontroller.android.ui.design.OutlinedTextField
import com.surveycontroller.android.ui.design.Text
import com.surveycontroller.android.ui.design.TextButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HomeScreen(viewModel: MainViewModel, onConfigure: () -> Unit, onScan: () -> Unit) {
    val state by viewModel.workbench.collectAsState()
    val recent by viewModel.recentSurveys.collectAsState()
    val importConfig = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importConfig(uri)
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 品牌标题区：不再把所有内容都塞进一张“大卡片”，让首屏有呼吸感。
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                StudioEmblem(Icons.Filled.Description)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "SURVEYCONTROLLER",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                    Text("问卷工作台", style = MaterialTheme.typography.headlineLarge)
                }
            }
            Text(
                "粘贴问卷链接，或从二维码 / 配置文件载入。",
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )

            StudioCard(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    OutlinedTextField(
                        value = state.url,
                        onValueChange = viewModel::setUrl,
                        label = { Text("问卷链接") },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                    )
                    val input = state.url.trim()
                    val supported = input.isNotEmpty() && viewModel.supportedUrl(input)
                    if (input.isNotEmpty()) {
                        Text(
                            if (supported) "已识别 · ${platformLabel(SurveyProviderType.detect(input).id)}" else "请使用问卷星、腾讯问卷或 Credamo 见数的链接",
                            color = if (supported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Button(
                        onClick = viewModel::parse,
                        enabled = !state.parsing && input.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    ) {
                        if (state.parsing) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Box(Modifier.size(8.dp))
                        }
                        Text(if (state.parsing) "正在解析" else "解析问卷")
                        if (!state.parsing) {
                            Box(Modifier.size(7.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }

            state.error?.let { error ->
                StudioCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.errorContainer) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Text(error, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                    }
                }
            }

            state.draft?.let { draft ->
                StudioCard(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onConfigure)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StudioEmblem(Icons.Filled.CheckCircle)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                draft.definition.title.ifBlank { "已解析问卷" },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${platformLabel(draft.definition.provider.id)} · ${draft.questions.size} 题 · 点击继续配置",
                                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // 两个快捷入口：同一视觉语言，但比正文卡片更“可点”。
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SourceTile(
                    title = "扫描二维码",
                    subtitle = "用相机快速载入",
                    icon = Icons.Filled.QrCodeScanner,
                    modifier = Modifier.weight(1f),
                    onClick = onScan,
                )
                SourceTile(
                    title = "导入配置",
                    subtitle = "读取本地 JSON",
                    icon = Icons.Filled.FolderOpen,
                    modifier = Modifier.weight(1f),
                ) { importConfig.launch(arrayOf("application/json", "text/plain")) }
            }

            if (recent.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("最近问卷", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = viewModel::clearHistory) { Text("清空") }
                }
                StudioCard(Modifier.fillMaxWidth()) {
                    recent.forEachIndexed { index, entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.useRecent(entry.url) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            StudioEmblem(Icons.Filled.History)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    entry.title.ifBlank { entry.url },
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${platformLabel(entry.provider)} · ${entry.questionCount} 题 · ${formatTime(entry.timestamp)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        if (index != recent.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            )
                        }
                    }
                }
            }
            Text(
                "仅供已获授权的问卷测试使用。",
                style = MaterialTheme.typography.bodySmall,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun SourceTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    StudioCard(modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick)) {
        Column(Modifier.padding(horizontal = 15.dp, vertical = 15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioEmblem(icon)
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatTime(timestamp: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))

private fun platformLabel(id: String): String = when (id) {
    "wjx" -> "问卷星"
    "qq" -> "腾讯问卷"
    "credamo" -> "Credamo 见数"
    else -> id
}
