package widm.teleop.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import widm.teleop.app.ui.theme.TeleopColors
import widm.teleop.app.ui.theme.TeleopMetrics
import widm.teleop.app.ui.theme.TeleopType

/**
 * 連線頁（Figma S1d；連不上時 S1；連線中斷時 S1a；STOP 還沒送到時 S1c）：輸入 server 位址、Connect、Back；Practice without a robot 先不能按；最下面一樣有 STOP。
 * 全螢幕，不是蓋在操作畫面上的面板。數值都不縮放（S1 的 STOP 是 72 高、字 26）。
 *
 * 只負責畫和回報按了什麼；連線、存位址、什麼時候回操作畫面都由 ControlScreen 決定。
 */
@Composable
fun ConnectScreen(
    address: String,
    error: Boolean,
    connectionLost: Boolean,
    blockedNote: String?,
    practiceDimmed: Boolean,
    onAddressChange: (String) -> Unit,
    onConnect: () -> Unit,
    onBack: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 按 Connect（或鍵盤的 Go）時順手收起鍵盤，才看得到結果
    val keyboard = LocalSoftwareKeyboardController.current
    val connect = { keyboard?.hide(); onConnect() }

    // 淺色的頁面：狀態列和導覽列的圖示改成深色，離開這一頁時恢復
    LightSystemBars(statusBar = true, navigationBar = true)

    // 鍵盤出來時整頁往上縮，STOP 跟著留在鍵盤上面，一直按得到
    Column(modifier.fillMaxSize().background(TeleopColors.settingsBg).imePadding()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = TeleopMetrics.margin,
                    end = TeleopMetrics.margin,
                    top = TeleopMetrics.connectTop
                ),
            verticalArrangement = Arrangement.spacedBy(TeleopMetrics.connectGap)
        ) {
            Text(
                "Connect",
                style = TeleopType.plain,
                color = TeleopColors.band,
                fontSize = TeleopType.connectTitle,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )

            // S1a：連線中斷（紅字）。自動跳到這一頁時 TalkBack 會主動唸出來
            if (connectionLost) {
                Text(
                    "Connection lost. The arm stopped. Connect again to continue.",
                    style = TeleopType.plain,
                    color = TeleopColors.emergency,
                    fontSize = TeleopType.connectNotice,
                    lineHeight = TeleopType.connectNoticeLine,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            // 白色卡片：Server address、位址欄、Connect／Back
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(TeleopMetrics.corner))
                    .background(Color.White)
                    .padding(TeleopMetrics.cardPadding),
                verticalArrangement = Arrangement.spacedBy(TeleopMetrics.cardGap)
            ) {
                Text(
                    "Server address",
                    style = TeleopType.plain,
                    color = TeleopColors.textSecondary,
                    fontSize = TeleopType.fieldLabel
                )
                AddressField(address, onAddressChange, onGo = connect, error = error)
                // S1：連不上（橘字，在位址欄下面）。出現時 TalkBack 會主動唸出來
                if (error) {
                    Text(
                        "Could not connect to that address.",
                        style = TeleopType.plain,
                        color = TeleopColors.statusAmber,
                        fontSize = TeleopType.fieldLabel,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = TeleopMetrics.connectButtonsTop),
                    horizontalArrangement = Arrangement.spacedBy(TeleopMetrics.cardGap)
                ) {
                    PageButton(
                        "Connect", onClick = connect, modifier = Modifier.weight(1f),
                        fill = TeleopColors.primary, textColor = Color.White
                    )
                    PageButton(
                        "Back", onClick = onBack, modifier = Modifier.weight(1f),
                        fill = Color.White, textColor = TeleopColors.band, border = TeleopColors.keyBorder
                    )
                }
            }

            // 練習模式還沒做：樣子照 S1d（紫色），但不能按，TalkBack 唸成停用；急停時整顆 40%（S1c，iOS 急停時都這樣）
            PageButton(
                "Practice without a robot", onClick = {}, enabled = false, dimmed = practiceDimmed,
                modifier = Modifier.fillMaxWidth(),
                fill = Color.White, textColor = TeleopColors.practice, border = TeleopColors.practiceBorder
            )
            // S1c：急停時說明為什麼不能按
            if (blockedNote != null) {
                Text(
                    blockedNote,
                    style = TeleopType.plain,
                    color = TeleopColors.textSecondary,
                    fontSize = TeleopType.fieldLabel,
                    lineHeight = TeleopType.fieldLabelLine
                )
            }
        }

        // STOP：72 高、字 26（scale = 1 就是不縮放）；上面沒有間隙
        StopBand(scale = 1f, onClick = onStop)
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

// 位址欄：高 48、圓角 12、左右 12、淡灰底（連不上時橘色）
@Composable
private fun AddressField(value: String, onValueChange: (String) -> Unit, onGo: () -> Unit, error: Boolean) {
    AddressTextField(
        value, onValueChange, onGo,
        boxModifier = Modifier
            .fillMaxWidth()
            .height(TeleopMetrics.fieldHeight)
            .clip(RoundedCornerShape(TeleopMetrics.corner))
            .background(if (error) TeleopColors.fieldError else TeleopColors.fieldBg)   // S1：橘色 15%
            .padding(horizontal = TeleopMetrics.fieldPadding)
    )
}

// 打位址的欄位，連線頁和設定頁共用：等寬字 16；沒打字時灰色提示 192.168.0.10:8765。外框由 boxModifier 決定。
// onGo 不是 null：鍵盤右下角是 Go，等於按 Connect（連線頁）；null：是 Done，只收起鍵盤（設定頁，iOS 一樣）
@Composable
internal fun AddressTextField(
    value: String,
    onValueChange: (String) -> Unit,
    onGo: (() -> Unit)?,
    boxModifier: Modifier
) {
    val textStyle = TeleopType.plain.copy(
        color = TeleopColors.band,
        fontSize = TeleopType.connectButton,
        fontFamily = FontFamily.Monospace
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(TeleopColors.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Uri,     // 有數字、點、冒號
            imeAction = if (onGo != null) ImeAction.Go else ImeAction.Done
        ),
        keyboardActions = if (onGo != null) KeyboardActions(onGo = { onGo() }) else KeyboardActions.Default,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Server address" },
        decorationBox = { inner ->
            Box(boxModifier, contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text("192.168.0.10:8765", style = textStyle.copy(color = TeleopColors.fieldPlaceholder))
                }
                inner()
            }
        }
    )
}

// 連線頁和設定頁的按鈕：高 48、圓角 12、字 Medium 16 置中；border 不是 null 就畫 1.5 的內框；dimmed 時整顆 40%（預設跟著不能按）
@Composable
internal fun PageButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fill: Color,
    textColor: Color,
    border: Color? = null,
    enabled: Boolean = true,
    dimmed: Boolean = !enabled
) {
    val shape = RoundedCornerShape(TeleopMetrics.corner)
    Box(
        modifier
            .height(TeleopMetrics.fieldHeight)
            .alpha(if (dimmed) TeleopColors.disabledAlpha else 1f)
            .clip(shape)
            .background(fill)
            .then(if (border != null) Modifier.border(TeleopMetrics.keyBorder, border, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = TeleopType.plain,
            color = textColor,
            fontSize = TeleopType.connectButton,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Preview(widthDp = 412, heightDp = 879)
@Composable
private fun ConnectScreenPreview() {
    ConnectScreen(address = "", error = false, connectionLost = false, blockedNote = null, practiceDimmed = false, onAddressChange = {}, onConnect = {}, onBack = {}, onStop = {})
}

@Preview(widthDp = 412, heightDp = 879)
@Composable
private fun ConnectFailedPreview() {
    ConnectScreen(
        address = "192.168.0.10:8765", error = true, connectionLost = false,
        blockedNote = practiceBlockedNote(eStopped = true, StopDelivery(PressedStop.Owed)), practiceDimmed = true,
        onAddressChange = {}, onConnect = {}, onBack = {}, onStop = {}
    )
}

@Preview(widthDp = 412, heightDp = 879)
@Composable
private fun ConnectLostPreview() {
    ConnectScreen(
        address = "192.168.0.10:8765", error = false, connectionLost = true, blockedNote = null, practiceDimmed = false,
        onAddressChange = {}, onConnect = {}, onBack = {}, onStop = {}
    )
}
