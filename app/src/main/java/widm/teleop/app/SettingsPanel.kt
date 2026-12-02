package widm.teleop.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import widm.teleop.app.ui.theme.TeleopColors
import widm.teleop.app.ui.theme.TeleopMetrics
import widm.teleop.app.ui.theme.TeleopType

/**
 * 開發用的設定頁（Figma S6 的縮小版）：只有「Control → Mode」。只在 debug build 從齒輪打開。
 * 蓋在頂部列＋操作區上面；間隙和 STOP 不在這裡面，照常可以按。數值都不縮放（S6 沒有乘 scale）。
 */
@Composable
fun SettingsPanel(
    mode: ControlMode,
    onSelect: (ControlMode) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .background(TeleopColors.settingsBg)
            // 吃掉點擊：點到空白處不會穿過去按到下面的按鍵
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header：Settings（左）、Done（右，56 × 48 的點擊框）
        Row(
            Modifier
                .fillMaxWidth()
                .height(TeleopMetrics.settingsHeader)
                .padding(horizontal = TeleopMetrics.margin),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Settings",
                style = TeleopType.plain,
                color = TeleopColors.band,
                fontSize = TeleopType.settingsTitle,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .width(TeleopMetrics.settingsDoneWidth)
                    .fillMaxHeight()
                    .clickable(role = Role.Button, onClick = onDone),
                contentAlignment = Alignment.Center
            ) {
                Text("Done", style = TeleopType.plain, color = TeleopColors.primary, fontSize = TeleopType.settingsDone)
            }
        }

        // 表單：區段標題 Control → 白色卡片
        Column(
            Modifier
                .fillMaxSize()
                .background(TeleopColors.settingsForm)
                .padding(
                    top = TeleopMetrics.settingsFormTop,
                    start = TeleopMetrics.margin,
                    end = TeleopMetrics.margin
                )
        ) {
            Text(
                "Control",
                style = TeleopType.plain,
                color = TeleopColors.band,
                fontSize = TeleopType.settingsRow,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .padding(horizontal = TeleopMetrics.settingsRowPadding)
                    .semantics { heading() }
            )
            Spacer(Modifier.height(TeleopMetrics.settingsHeaderGap))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(TeleopMetrics.settingsCardCorner))
                    .background(Color.White)
                    .padding(bottom = TeleopMetrics.settingsSeparator)
            ) {
                // 標題列：Mode
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(TeleopMetrics.settingsRow)
                        .padding(horizontal = TeleopMetrics.settingsRowPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsText("Mode", Modifier.semantics { heading() })
                }
                // 三個選項是一組單選鈕：TalkBack 唸「Buttons，已選取」；B 不能選，唸成停用
                Column(Modifier.selectableGroup()) {
                    Separator()
                    ModeRow("Screen turns (A)", selected = mode == ControlMode.Camera) { onSelect(ControlMode.Camera) }
                    Separator()
                    ModeRow("Key turns (B)", selected = false, enabled = false) { }   // Android 沒有 B 模式
                    Separator()
                    ModeRow("Buttons", selected = mode == ControlMode.Buttons) { onSelect(ControlMode.Buttons) }
                }
            }
        }
    }
}

// 一個選項：高 51、左右 20；選中的右邊一個藍色打勾。點已選的那一列什麼都不做
@Composable
private fun ModeRow(label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(TeleopMetrics.settingsRow)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = { if (!selected) onClick() }
            )
            .padding(horizontal = TeleopMetrics.settingsRowPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsText(label, color = if (enabled) TeleopColors.band else TeleopColors.settingsDisabled)
        Spacer(Modifier.weight(1f))
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,   // 「已選取」由 selectable 說
                tint = TeleopColors.settingsCheck,
                modifier = Modifier.size(TeleopMetrics.settingsCheck)
            )
        }
    }
}

// 分隔線：1 高、左右各縮 20
@Composable
private fun Separator() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = TeleopMetrics.settingsRowPadding)
            .height(TeleopMetrics.settingsSeparator)
            .background(TeleopColors.settingsSeparator)
    )
}

@Composable
private fun SettingsText(text: String, modifier: Modifier = Modifier, color: Color = TeleopColors.band) {
    Text(text, style = TeleopType.plain, color = color, fontSize = TeleopType.settingsRow, modifier = modifier)
}

@Preview(widthDp = 412, heightDp = 700)
@Composable
private fun SettingsPanelPreview() {
    SettingsPanel(mode = ControlMode.Buttons, onSelect = {}, onDone = {}, modifier = Modifier.fillMaxSize())
}
