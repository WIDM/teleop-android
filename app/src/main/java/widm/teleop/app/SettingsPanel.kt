package widm.teleop.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import widm.teleop.app.ui.theme.TeleopColors
import widm.teleop.app.ui.theme.TeleopMetrics
import widm.teleop.app.ui.theme.TeleopType

/**
 * 設定頁（Figma S6、S6b、S6c）：目前有 Control（Mode、Hand）和 Server。所有 build 都從齒輪打開。
 * 蓋在頂部列＋操作區上面；間隙和 STOP 不在這裡面，照常可以按。數值都不縮放（S6 沒有乘 scale）。
 * 急停時（[stopped]）最上面有紅色提示，因為這一頁會蓋住操作畫面的 STOPPED。
 *
 * 只負責畫和回報按了什麼；連線、存位址、換頁都由 ControlScreen 決定。
 */
@Composable
fun SettingsPanel(
    mode: ControlMode,
    onSelect: (ControlMode) -> Unit,
    hand: Hand,
    onHand: (Hand) -> Unit,
    stopped: Boolean,
    address: String,
    onAddressChange: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    // 頂端是淺色：狀態列圖示改成深色，離開這一頁時恢復。導覽列不改：設定頁下面是操作畫面的深色條和 STOP
    LightSystemBars(statusBar = true, navigationBar = false)
    Column(
        modifier
            .background(TeleopColors.settingsBg)
            // 吃掉點擊：點到空白處不會穿過去按到下面的按鍵
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
    ) {
        // 最上面要讓開狀態列：急停時由紅色提示讓（紅色延伸到狀態列後面），平常由 Header 讓
        if (stopped) StoppedBand()
        // Header：Settings（左）、Done（右，56 × 48 的點擊框）
        Row(
            (if (stopped) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars))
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
                    .clickable(role = Role.Button, onClick = { keyboard?.hide(); onDone() }),
                contentAlignment = Alignment.Center
            ) {
                Text("Done", style = TeleopType.plain, color = TeleopColors.primary, fontSize = TeleopType.settingsDone)
            }
        }

        // 表單：一段一段的標題 → 白色卡片；放不下（例如鍵盤出來）就捲動，Header 和紅色提示不動
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(TeleopColors.settingsForm)
                .verticalScroll(rememberScrollState())
                .padding(
                    top = TeleopMetrics.settingsFormTop,
                    start = TeleopMetrics.margin,
                    end = TeleopMetrics.margin
                )
        ) {
            SectionTitle("Control")
            SettingsCard {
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
                Separator()
                HandRow(hand, onHand)
            }

            // Server（S6b）：位址欄、Connect、Disconnect。連上和沒連上長得一樣；連不上也不顯示錯誤（iOS）
            Spacer(Modifier.height(TeleopMetrics.settingsSectionGap))
            SectionTitle("Server")
            SettingsCard {
                AddressTextField(
                    address, onAddressChange, onGo = null,
                    boxModifier = Modifier
                        .fillMaxWidth()
                        .height(TeleopMetrics.settingsRow)
                        .padding(horizontal = TeleopMetrics.settingsRowPadding)
                )
                Separator()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = TeleopMetrics.settingsRowPadding,
                            vertical = TeleopMetrics.settingsButtonsPadding
                        ),
                    horizontalArrangement = Arrangement.spacedBy(TeleopMetrics.cardGap)
                ) {
                    PageButton(
                        "Connect", onClick = { keyboard?.hide(); onConnect() }, modifier = Modifier.weight(1f),
                        fill = TeleopColors.primary, textColor = Color.White
                    )
                    PageButton(
                        "Disconnect", onClick = { keyboard?.hide(); onDisconnect() }, modifier = Modifier.weight(1f),
                        fill = Color.White, textColor = TeleopColors.band, border = TeleopColors.keyBorder
                    )
                }
            }
        }
    }
}

// 急停的紅色提示（S6c）：紅底一直到螢幕最上面；TalkBack 一次唸完兩行
@Composable
private fun StoppedBand() {
    Column(
        Modifier
            .fillMaxWidth()
            .background(TeleopColors.stateRed)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = TeleopMetrics.margin, vertical = TeleopMetrics.stoppedBandPadding)
            .semantics(mergeDescendants = true) { },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TeleopMetrics.stoppedBandGap)
    ) {
        Text(
            "STOPPED",
            style = TeleopType.plain,
            color = Color.White,
            fontSize = TeleopType.stoppedWord,
            fontWeight = FontWeight.Black
        )
        Text(
            "The robot is stopped. Tap Done, then hold the top edge to reset.",
            style = TeleopType.plain,
            color = Color.White,
            fontSize = TeleopType.stoppedLine,
            lineHeight = TeleopType.stoppedLineHeight,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

// 區段標題（Control、Server）和它下面到卡片的 10
@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = TeleopType.plain,
        color = TeleopColors.band,
        fontSize = TeleopType.settingsRow,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .padding(horizontal = TeleopMetrics.settingsRowPadding)
            .semantics { heading() }
    )
    Spacer(Modifier.height(TeleopMetrics.settingsHeaderGap))
}

// 白色卡片：圓角 26，最下面多 1
@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TeleopMetrics.settingsCardCorner))
            .background(Color.White)
            .padding(bottom = TeleopMetrics.settingsSeparator)
    ) {
        content()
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

// Hand（S6）：上面一行字，下面 Right／Left 分段控制；兩半是一組單選鈕，點已選的那邊不做事
@Composable
private fun HandRow(hand: Hand, onHand: (Hand) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(
                start = TeleopMetrics.settingsRowPadding,
                end = TeleopMetrics.settingsRowPadding,
                top = TeleopMetrics.settingsHandTop,
                bottom = TeleopMetrics.settingsHandBottom
            ),
        verticalArrangement = Arrangement.spacedBy(TeleopMetrics.settingsHandGap)
    ) {
        SettingsText("Hand")
        Row(
            Modifier
                .fillMaxWidth()
                .height(TeleopMetrics.settingsSegmentHeight)
                .clip(RoundedCornerShape(TeleopMetrics.settingsSegmentCorner))
                .background(TeleopColors.settingsSegmentTrack)
                .selectableGroup()
        ) {
            for ((choice, label) in listOf(Hand.Right to "Right", Hand.Left to "Left")) {
                val selected = choice == hand
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { if (!selected) onHand(choice) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .padding(TeleopMetrics.settingsSegmentInset)
                                .background(Color.White, RoundedCornerShape(TeleopMetrics.settingsSegmentChosenCorner))
                        )
                    }
                    Text(
                        label,
                        style = TeleopType.plain,
                        color = TeleopColors.band,
                        fontSize = TeleopType.settingsSegment,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                    )
                }
            }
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
    SettingsPanel(
        mode = ControlMode.Buttons, onSelect = {}, hand = Hand.Right, onHand = {}, stopped = false, address = "192.168.0.10:8765",
        onAddressChange = {}, onConnect = {}, onDisconnect = {}, onDone = {}, modifier = Modifier.fillMaxSize()
    )
}

@Preview(widthDp = 412, heightDp = 700)
@Composable
private fun SettingsStoppedPreview() {
    SettingsPanel(
        mode = ControlMode.Buttons, onSelect = {}, hand = Hand.Left, onHand = {}, stopped = true, address = "",
        onAddressChange = {}, onConnect = {}, onDisconnect = {}, onDone = {}, modifier = Modifier.fillMaxSize()
    )
}
