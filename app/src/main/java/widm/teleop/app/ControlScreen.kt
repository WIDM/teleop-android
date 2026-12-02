package widm.teleop.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.Icon
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import widm.teleop.app.ui.theme.TeleopIcons
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.LifecycleStartEffect
import widm.teleop.app.ui.theme.TeleopColors
import widm.teleop.app.ui.theme.TeleopMetrics
import widm.teleop.app.ui.theme.TeleopType
import widm.teleop.app.ui.theme.scaled
import widm.teleop.app.ui.theme.scaledSp

// 顏色集中處，之後要改色只改這邊
private val StandbyBlue = Color(0xFF2563EB)
private val ConnectedGreen = Color(0xFF16A34A)
private val TextDark = Color(0xFF111827)
private val BorderGray = Color(0xFFE5E7EB)
private val CameraBg = Color(0xFF1E293B)
private val BaseStripBg = Color(0xFF0F172A)
private val PlateBg = Color(0xFFE2E8F0)
private val TextMuted = Color(0xFF64748B)
private val TextOnDark = Color(0xFFCBD5E1)
private val StopRed = Color(0xFFDC2626)
private val StopYellow = Color(0xFFFACC15)
private val PageBg = Color(0xFFF5F7FA)
private val PanelBg = Color(0xFFF8FAFC)
private val CloseGray = Color(0xFFE2E8F0)
private val EStopRed = Color(0xFFDC2626)
private val EStopPink = Color(0xFFFEF2F2)
private val EStopPinkBorder = Color(0xFFFCA5A5)
private val HoldOrange = Color(0xFFF59E0B)
private val PadText = Color(0xFF0F172A)

// 中間區域的操作模式
enum class ControlMode(val label: String) {
    Buttons("Buttons"),
    Camera("Camera")
}

// 整頁：由上到下 ① 頂部列 ② 分頁 ③ 按鈕模式／視角區 ④ 三個按鈕 ⑤ STOP
@Composable
fun ControlScreen(modifier: Modifier = Modifier) {
    var showConnection by rememberSaveable { mutableStateOf(false) }
    var eStopped by rememberSaveable { mutableStateOf(false) }
    var mode by rememberSaveable { mutableStateOf(ControlMode.Buttons) }
    // 速度軌道選的是哪一邊。只改畫面：TeleopLink 送的 step 固定（方向鍵 fine、夾爪 coarse），之後另開票接上
    var speed by rememberSaveable { mutableStateOf(ButtonSpeed.Fine) }
    // 急停的原因（O13 You pressed stop／O17b The server stopped the arm）；沒急停時是 null
    var stopCause by rememberSaveable { mutableStateOf<StopCause?>(null) }
    val link = remember { TeleopLink() }

    // Connect while the app is on screen; going to the background closes the link (and stops any hold).
    LifecycleStartEffect(link) {
        link.connect(DEFAULT_SERVER_URL)
        onStopOrDispose { link.close() }
    }

    // The server can stop on its own (another client, a safety rule): show the E-stop screen then too.
    // A counter, not the flag, so two quick changes within one frame still trigger it.
    LaunchedEffect(link.serverEstopCount) {
        if (link.serverEstopCount > 0) {
            showConnection = false
            // 已經是急停（例如自己按了 STOP、server 回報 estop）就不改原因
            if (!eStopped) stopCause = StopCause.Server
            eStopped = true
        }
    }

    // 操作區的顏色和狀態文字從同一個地方來
    val screen = screenStateOf(
        eStopped = eStopped,
        status = link.status,
        address = link.address,
        holding = link.holding,
        holdKey = link.holdKey,
        resetting = link.resetting,
        stopCause = stopCause
    )

    // 整個畫面從最上面畫到最下面，包含系統狀態列和導覽列的後面
    BoxWithConstraints(modifier.fillMaxSize().background(TeleopColors.band)) {
        // 跟 iOS 一樣：螢幕高度 / 874。Pixel 8 大約是 1.046
        val scale = maxHeight.value / TeleopMetrics.referenceHeight

        Column(Modifier.fillMaxSize()) {
            // ①② 頂部列＋操作區包在同一個 Box，遮罩才能兩個一起蓋（跟改之前一樣，只有 STOP 露在外面）
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize()) {
                    // ① 頂部列：狀態列 + 64
                    TopBand(
                        scale = scale,
                        linkStatus = link.status,
                        mode = mode,
                        // 急停時也可以重置（Thomas，跟 iOS 一樣）；Release 等回覆時不行，免得兩個出口同時跑
                        canReset = link.status == LinkStatus.Connected && !link.holding && !link.resetting && !link.releasing,
                        onReset = {
                            if (eStopped) {
                                // 送出時就是急停：重置的 ok 回來才解除（PROTOCOL）。之後按 STOP 會丟掉這個 onDone
                                link.resetScene(onDone = { eStopped = false; stopCause = null })
                            } else {
                                // 急停前送出的重置：回來時不能解除急停，所以不傳 onDone
                                link.resetScene()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .height(TeleopMetrics.topBandExtra.scaled(scale))
                    )

                    // ② 操作區：顏色跟著狀態；裡面只留內容，遮罩和面板搬到外層
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(screen.color)
                    ) {
                        when {
                            // 按鈕模式（O17／O17a／O17b）：上面狀態列，下面接按鍵區。急停時按鍵還在，但按了不送東西
                            mode == ControlMode.Buttons -> Column(Modifier.fillMaxSize()) {
                                StateStrip(
                                    word = screen.word,
                                    details = screen.details,
                                    tapLabel = if (link.status == LinkStatus.Disconnected) "Tap here to choose a server"
                                               else "Open connection panel",
                                    // 急停時不能點（不開面板，也不是按鈕）
                                    onTap = if (eStopped) null else ({ showConnection = true }),
                                    scale = scale,
                                    release = if (!eStopped) null else ({
                                        ReleaseButton(
                                            scale = scale,
                                            onRelease = {
                                                link.estopReset(onReleased = { eStopped = false; stopCause = null })
                                            }
                                        )
                                    })
                                )
                                // 按鍵區：左右 16 和垂直置中都由 buttonPadLayout() 算
                                ButtonPad(
                                    holdKey = link.holdKey,
                                    // 急停時按下不送任何東西（iOS 一樣）。server 的急停可能已經被重置解除了，不能只靠 serverEstop
                                    onJogPress = { axis, dir -> if (!eStopped) link.jogStart(axis, dir) },
                                    onJogRelease = { axis, dir -> link.jogRelease(axis, dir) },
                                    onGripperPress = { if (!eStopped) link.gripperStart(it) },
                                    onGripperRelease = { link.gripperRelease(it) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    // 點了會切換顯示，但送出的速度不變（見上面 speed 的註解）
                                    speed = speed,
                                    onSpeed = { speed = it }
                                )
                            }
                            // Camera 模式現在進不去；急停時先維持舊的急停頁（之後做 O13）
                            eStopped -> Box(Modifier.fillMaxSize().padding(TeleopMetrics.margin)) {
                                EStopScreen(
                                    onRelease = { link.estopReset(onReleased = { eStopped = false; stopCause = null }) },
                                    note = null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            // Camera 模式現在進不去，維持原樣（之後改成 O13／O3b）
                            else -> Box(Modifier.fillMaxSize().padding(TeleopMetrics.margin)) {
                                CameraArea(Modifier.fillMaxSize())
                            }
                        }
                    }
                }

                if (showConnection) {
                    // 變暗遮罩：蓋住頂部列和操作區，點了關面板
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null      // 點了不要出現水波紋
                            ) { showConnection = false }
                    )
                    // 面板：貼底，左右留 16（跟改之前一樣）
                    ConnectionPanel(
                        onClose = { showConnection = false },
                        latencyMs = link.latencyMs,
                        stateAgeMs = link.stateAgeMs,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { /* 吃掉點擊，什麼都不做 */ }
                            .padding(horizontal = TeleopMetrics.margin)
                    )
                }
            }

            // ③ 間隙
            Spacer(Modifier.height(TeleopMetrics.gap.scaled(scale)))

            // ④ STOP 區
            StopBand(scale = scale, onClick = {
                showConnection = false   // 急停優先：順手關掉面板
                link.estop()
                if (!eStopped) stopCause = StopCause.Button   // 已經急停時不改原因（iOS 一樣）
                eStopped = true
            })

            // ⑤ 系統導覽列：只留空間，顏色就是外層的 band
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 840)
@Composable
private fun ControlScreenPreview() {
    ControlScreen()
}

// 急停的原因。iOS 有 5 種；Android 只分這兩種（Figma O13／O17b 畫的就是這兩種）
enum class StopCause { Button, Server }

// 操作區的狀態：顏色、大字、說明。順序照 iOS OperatingRules.state，文字照 Figma（沒畫的照 iOS）
data class ScreenState(val color: Color, val word: String, val details: List<String> = emptyList())

fun screenStateOf(
    eStopped: Boolean,
    status: LinkStatus,
    address: String,
    holding: Boolean,
    holdKey: String?,
    resetting: Boolean,
    stopCause: StopCause? = null
): ScreenState = when {
    // O17b。原因沒記到時照 iOS 當成按了 STOP；錄影提醒那行永遠顯示（照 Figma，D1）
    eStopped -> ScreenState(
        TeleopColors.stateRed,
        "STOPPED",
        listOf(
            if (stopCause == StopCause.Server) "The server stopped the arm" else "You pressed stop",
            "Hold the top edge to reset",
            "Recording, if any, stays off until a reset."
        )
    )
    status == LinkStatus.Disconnected ->
        ScreenState(TeleopColors.stateGrey, "Not connected", listOf("Tap here to choose a server"))
    status == LinkStatus.Connecting ->
        ScreenState(TeleopColors.stateGrey, "Connecting", if (address.isEmpty()) emptyList() else listOf(address))
    holding -> ScreenState(
        TeleopColors.stateBlue,
        when (holdKey) {
            gripperKeyOf("open") -> "Opening"
            gripperKeyOf("close") -> "Closing"
            else -> "Moving"
        }
    )
    resetting -> ScreenState(TeleopColors.stateAmber, "Wait", listOf("Resetting"))
    else -> ScreenState(TeleopColors.stateGreen, "Ready")
}

// 急停時狀態列的高（iOS OperatingDrawing.strip）：(96 + 34 + 44 + 12) × s + Release 按鈕的高
fun stopStripHeight(scale: Float): Dp =
    (TeleopMetrics.stripHeight + TeleopMetrics.stripStopExtra + TeleopMetrics.stripReleaseNoteExtra +
        TeleopMetrics.releaseGap).scaled(scale) + releaseHeight(scale)

fun releaseHeight(scale: Float): Dp = TeleopMetrics.releaseHeight.scaled(scale, min = TeleopMetrics.releaseMin)

// 按鈕模式的狀態列（Figma O17 State strip）：大字 + 說明。
// onTap 不是 null：整塊可以點開 Connection 面板。release 不是 null（急停，O17b）：加高，最下面放 Release 按鈕
@Composable
fun StateStrip(
    word: String,
    details: List<String>,
    tapLabel: String,
    onTap: (() -> Unit)?,
    scale: Float,
    modifier: Modifier = Modifier,
    release: (@Composable () -> Unit)? = null
) {
    Column(
        modifier
            .fillMaxWidth()
            .height(if (release == null) TeleopMetrics.stripHeight.scaled(scale) else stopStripHeight(scale))
            .padding(
                horizontal = TeleopMetrics.margin,
                vertical = TeleopMetrics.surfaceSpacing.scaled(scale)
            ),
        verticalArrangement = Arrangement.spacedBy(TeleopMetrics.stripSpacing.scaled(scale))
    ) {
        if (onTap != null) {
            // 點擊區：滿寬、比文字上下各多 8、最少 60 高（iOS）。往上移 8，文字才會留在 Figma 的位置
            Box(
                Modifier
                    .fillMaxWidth()
                    .offset(y = -TeleopMetrics.connectTapExtra)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,        // iOS 是透明按鈕，按了沒有變化
                        role = Role.Button,
                        onClick = onTap
                    )
                    .clearAndSetSemantics { contentDescription = tapLabel }
                    .heightIn(min = TeleopMetrics.connectTapMin)
                    .padding(vertical = TeleopMetrics.connectTapExtra),
                contentAlignment = Alignment.Center
            ) {
                StateWords(word, details, scale)
            }
        } else {
            // 不能點（急停）：文字直接貼在上內距下面
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                StateWords(word, details, scale)
            }
        }
        if (release != null) {
            Spacer(Modifier.weight(1f))
            release()
        }
    }
}

// 狀態大字 + 說明各行：白色、置中、間距 4
@Composable
private fun StateWords(word: String, details: List<String>, scale: Float) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TeleopMetrics.wordsSpacing)
    ) {
        Text(
            word,
            style = TeleopType.plain,
            color = Color.White,
            fontSize = TeleopType.stateWordButtons.scaledSp(scale, min = TeleopType.stateWordButtonsMin),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        details.forEach { line ->
            Text(
                line,
                style = TeleopType.plain,
                color = Color.White,
                fontSize = TeleopType.stateDetailButtons.scaledSp(scale, min = TeleopType.stateDetailButtonsMin),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

// Release, keep scene（O17b）：按住 1 秒送 estop_reset。手勢跟舊的 HoldToReleaseButton 一樣，只換外觀：
// 白底、1 的框（#475569 25%）、按住時從左往右填一層橘色 35%（iOS HoldButton）
@Composable
fun ReleaseButton(scale: Float, onRelease: () -> Unit, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }      // 0f ~ 1f，會動的數字
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(TeleopMetrics.corner)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(releaseHeight(scale))
            .clip(shape)
            .background(Color.White)
            .border(TeleopMetrics.releaseBorder, TeleopColors.releaseBorder, shape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        // ① 手指按下：開始跑 1 秒的進度
                        val job = scope.launch {
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 1000, easing = LinearEasing)
                            )
                            // ③ 跑滿了才會執行到這裡
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onRelease()
                        }
                        // ② 在這裡等，直到手指放開
                        tryAwaitRelease()
                        // ④ 手指放開了：如果還沒跑完就取消，進度歸零
                        job.cancel()
                        progress.snapTo(0f)
                    }
                )
            }
            .semantics(mergeDescendants = true) { role = Role.Button },
        contentAlignment = Alignment.Center
    ) {
        // 進度：從左邊長到右邊
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(progress.value)
                .background(TeleopColors.releaseProgress)
        )
        BasicText(
            "Release, keep scene (hold 1 s)",
            style = TeleopType.plain.copy(color = TeleopColors.band, fontWeight = FontWeight.Medium),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = TeleopType.key * TeleopType.releaseAutoSizeMin,
                maxFontSize = TeleopType.key
            )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFB91C1C, widthDp = 412, heightDp = 258)
@Composable
private fun StopStripPreview() {
    val scale = 915f / 874f
    StateStrip(
        word = "STOPPED",
        details = listOf("The server stopped the arm", "Hold the top edge to reset", "Recording, if any, stays off until a reset."),
        tapLabel = "",
        onTap = null,
        scale = scale,
        release = { ReleaseButton(scale = scale, onRelease = {}) }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF64748B, widthDp = 412, heightDp = 101)
@Composable
private fun StateStripPreview() {
    StateStrip(
        word = "Not connected",
        details = listOf("Tap here to choose a server"),
        tapLabel = "Tap here to choose a server",
        onTap = {},
        scale = 915f / 874f
    )
}

// ① 頂部列（Figma O1／O17）：齒輪｜REC 行 + Hold to reset、連線圓點、模式標籤。
// 齒輪以外的整塊按住 2 秒重置場景；倒數是貼在底部的橘色橫條（O3b）。
@Composable
fun TopBand(
    scale: Float,
    linkStatus: LinkStatus,
    mode: ControlMode,
    canReset: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnReset by rememberUpdatedState(onReset)

    Box(modifier) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            // 齒輪：之後開設定頁，現在按了不做事，也不在長按範圍裡
            Box(
                Modifier.size(TeleopMetrics.gear.scaled(scale)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(TeleopType.gearIcon.scaled(scale, min = TeleopType.gearIconMin))
                )
            }

            // 長按範圍：齒輪右邊整塊（含齒輪後的 4 和右邊界 12）
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(canReset) {
                        if (!canReset) return@pointerInput
                        detectTapGestures(onPress = {
                            val job = scope.launch {
                                progress.animateTo(1f, tween(durationMillis = 2000, easing = LinearEasing))
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                currentOnReset()
                            }
                            try {
                                tryAwaitRelease()
                            } finally {
                                job.cancel()
                                scope.launch { progress.snapTo(0f) }
                            }
                        })
                    }
                    .padding(start = TeleopMetrics.gearToRow, end = TeleopMetrics.bandEnd),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(TeleopMetrics.statusRowSpacing.scaled(scale))
                ) {
                    // REC 行：錄示範不在範圍內，放一個空白字，只為了保留高度
                    Text(
                        " ",
                        style = TeleopType.plain,
                        fontSize = TeleopType.hint.scaledSp(scale, min = TeleopType.hintMin)
                    )

                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(TeleopMetrics.hintRowSpacing)
                    ) {
                        Text(
                            "Hold to reset",
                            style = TeleopType.plain,
                            color = TeleopColors.bandText,
                            fontSize = TeleopType.holdToReset.scaledSp(scale, min = TeleopType.holdToResetMin)
                        )
                        Spacer(Modifier.weight(1f))
                        // 連線圓點：連上綠，連線中和沒連上都是灰（O1／O2／O17）
                        Box(
                            Modifier
                                .size(TeleopMetrics.linkDot)
                                .background(
                                    if (linkStatus == LinkStatus.Connected) TeleopColors.statusGreen
                                    else TeleopColors.bandText,
                                    CircleShape
                                )
                        )
                        // 模式標籤：Buttons 模式寫 Buttons；Camera 模式之後改成 O13／O3b，Figma 寫 A
                        Box(
                            Modifier
                                .background(Color.White, CircleShape)
                                .heightIn(min = TeleopMetrics.chipHeight)
                                .padding(horizontal = TeleopMetrics.chipPaddingH, vertical = TeleopMetrics.chipPaddingV),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                when (mode) {
                                    ControlMode.Buttons -> "Buttons"
                                    ControlMode.Camera -> "A"
                                },
                                style = TeleopType.plain,
                                color = TeleopColors.band,
                                fontSize = TeleopType.chip.scaledSp(scale, min = TeleopType.chipMin),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 重置倒數：頂部列最下面一條橘色，寬度 = 螢幕寬 × 進度
        if (progress.value > 0f) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(progress.value)
                    .height(TeleopMetrics.countdown.scaled(scale))
                    .background(TeleopColors.statusAmber)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F172A, widthDp = 412, heightDp = 67)
@Composable
private fun TopBandPreview() {
    TopBand(
        scale = 915f / 874f,
        linkStatus = LinkStatus.Connected,
        mode = ControlMode.Buttons,
        canReset = true,
        onReset = {},
        modifier = Modifier.fillMaxSize()
    )
}

// 舊頂部列：3-2 起不用了，最後清理再刪
@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    eStopped: Boolean = false,
    resetting: Boolean,
    resetFailed: Boolean,
    canReset: Boolean,
    linkStatus: LinkStatus,
    onReset: () -> Unit,
    onConnectedClick: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnReset by rememberUpdatedState(onReset)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(12.dp))
            .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左半邊：長按 2 秒重置場景（右邊 Connected 點一下還是開面板）
        Row(
            modifier = Modifier
                .weight(1f)
                .pointerInput(canReset) {
                    if (!canReset) return@pointerInput
                    detectTapGestures(onPress = {
                        val job = scope.launch {
                            progress.animateTo(1f, tween(durationMillis = 2000, easing = LinearEasing))
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            currentOnReset()
                        }
                        try {
                            tryAwaitRelease()
                        } finally {
                            job.cancel()
                            scope.launch { progress.snapTo(0f) }
                        }
                    })
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (pillText, pillColor) = when {
                eStopped -> "E-stopped" to EStopRed
                resetting -> "Resetting…" to HoldOrange
                progress.value > 0f -> "Hold to reset" to StandbyBlue
                resetFailed -> "Not reset" to EStopRed
                else -> "Standby" to StandbyBlue
            }
            Text(
                text = pillText,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .background(pillColor, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
            if (progress.value > 0f) {
                Spacer(Modifier.width(8.dp))
                CircularProgressIndicator(
                    progress = { progress.value },
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.5.dp,
                    color = StandbyBlue,
                    trackColor = CloseGray
                )
            }
        }

        // 狀態點 + 連線狀態 + 箭頭
        Row(
            modifier = Modifier.clickable { onConnectedClick() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (dotColor, linkText) = when (linkStatus) {
                LinkStatus.Connected -> ConnectedGreen to "Connected"
                LinkStatus.Connecting -> HoldOrange to "Connecting…"
                LinkStatus.Disconnected -> TextMuted to "Disconnected"
            }
            Box(Modifier.size(8.dp).background(dotColor, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(linkText, color = TextDark, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(12.dp))
            Text("›", color = TextDark, fontSize = 18.sp)
        }
    }
}

// 只在 Android Studio 預覽用，不會出現在 app 裡
@Preview(showBackground = true, backgroundColor = 0xFFF5F7FA)
@Composable
private fun TopBarPreview() {
    TopBar(
        Modifier.padding(16.dp),
        resetting = false,
        resetFailed = false,
        canReset = true,
        linkStatus = LinkStatus.Connected,
        onReset = {},
        onConnectedClick = {}
    )
}

// 分頁：切換中間區域的模式
@Composable
private fun ModeTabs(
    selected: ControlMode,
    onSelect: (ControlMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(PlateBg, RoundedCornerShape(10.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ControlMode.entries.forEach { m ->
            val isSelected = m == selected
            Text(
                text = m.label,
                color = if (isSelected) TextDark else TextMuted,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .background(
                        if (isSelected) Color.White else Color.Transparent,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { onSelect(m) }
                    .padding(vertical = 8.dp)
            )
        }
    }
}

// ② 視角區：深藍底，上面貼 4 樣東西
@Composable
fun CameraArea(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CameraBg, RoundedCornerShape(12.dp))
    ) {
        GripperPlate(Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
        AimMark(Modifier.align(Alignment.Center))
        BaseStrip(Modifier.align(Alignment.TopEnd).padding(top = 72.dp, end = 10.dp))
        HintCard(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
    }
}

// 按住才動的按鍵（Figma O17／O17a）：按下送 start，放開送 stop。手勢的部分跟 A-24 一字不差
@Composable
private fun JogButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnRelease by rememberUpdatedState(onRelease)
    // 沒按：白底、深色字、1.5 的框（#0F172A 40%）；按下：藍底、白字、沒有框
    val contentColor = if (active) Color.White else TeleopColors.band
    val shape = RoundedCornerShape(TeleopMetrics.corner)
    Column(
        modifier = modifier
            .background(if (active) TeleopColors.primary else Color.White, shape)
            .border(
                width = TeleopMetrics.keyBorder,
                color = if (active) Color.Transparent else TeleopColors.keyBorder,
                shape = shape
            )
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    currentOnPress()
                    try {
                        tryAwaitRelease()
                    } finally {
                        currentOnRelease()
                    }
                })
            }
            // 無障礙：圖示和字合併成一個元素，TalkBack 讀出按鍵上的字，並說它是按鈕
            .semantics(mergeDescendants = true) { role = Role.Button }
            .padding(horizontal = TeleopMetrics.keyPaddingH),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(TeleopMetrics.keyIcon))
        Spacer(Modifier.height(TeleopMetrics.iconToLabel))
        // 17 Medium；放不下時自動縮小，最小到 60%（跟 iOS minimumScaleFactor 0.6 一樣）
        BasicText(
            label,
            style = TeleopType.plain.copy(color = contentColor, fontWeight = FontWeight.Medium),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = TeleopType.key * TeleopType.autoSizeMin,
                maxFontSize = TeleopType.key
            )
        )
    }
}
// 上方：夾爪狀態牌
@Composable
private fun GripperPlate(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(PlateBg, RoundedCornerShape(8.dp))
            .padding(horizontal = 32.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Gripper: open", color = TextDark, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Text("Close: 1 pulse. Open: 2 pulses.", color = TextMuted, fontSize = 12.sp)
    }
}

// 正中間：十字 + Gripper aim
@Composable
private fun AimMark(modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("+", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Light)
        Text("Gripper aim", color = TextOnDark, fontSize = 13.sp)
    }
}

// 右側：Base 直條（只有左邊兩個角是圓的）
@Composable
private fun BaseStrip(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
    Column(
        modifier = modifier
            .width(72.dp)
            .fillMaxHeight(0.75f)
            .background(BaseStripBg, shape)
            .border(1.dp, Color(0x80FFFFFF), shape),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.OpenWith, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text("Base", color = Color.White, fontSize = 16.sp)
    }
}

// 下方：音量鍵提示卡（只是文字，不接音量鍵）
@Composable
private fun HintCard(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(Color(0x33FFFFFF), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.AutoMirrored.Outlined.VolumeUp,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text("Hold vol+: move arm", color = Color.White, fontSize = 13.sp)
            Text("Press vol−: gripper", color = Color.White, fontSize = 13.sp)
            Text("Hold right edge: move base", color = Color.White, fontSize = 13.sp)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F7FA, widthDp = 380)
@Composable
private fun CameraAreaPreview() {
    CameraArea(Modifier.padding(16.dp).height(600.dp))
}

// 按鈕模式的按鍵區（Figma O17）：位置由 buttonPadLayout() 算（照 iOS ButtonPadLayout），整組垂直置中
@Composable
fun ButtonPad(
    holdKey: String?,
    onJogPress: (axis: String, dir: Int) -> Unit,
    onJogRelease: (axis: String, dir: Int) -> Unit,
    onGripperPress: (action: String) -> Unit,
    onGripperRelease: (action: String) -> Unit,
    modifier: Modifier = Modifier,
    speed: ButtonSpeed = ButtonSpeed.Fine,
    onSpeed: ((ButtonSpeed) -> Unit)? = null
) {
    // 一顆方向鍵：axis/dir 決定按下送什麼，也決定什麼時候變藍
    @Composable
    fun Jog(label: String, icon: ImageVector, axis: String, dir: Int, modifier: Modifier) {
        JogButton(
            label = label,
            icon = icon,
            active = holdKey == jogKeyOf(axis, dir),
            onPress = { onJogPress(axis, dir) },
            onRelease = { onJogRelease(axis, dir) },
            modifier = modifier
        )
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val layout = buttonPadLayout(maxWidth.value, maxHeight.value)
        // 把一個算好的矩形變成「移到 (x, y)、大小 w × h」
        fun at(r: PadRect) = Modifier.offset(r.x.dp, r.y.dp).size(r.width.dp, r.height.dp)

        Jog("Forward", TeleopIcons.ArrowUp, "y", -1, at(layout.key(PadKey.Forward)))
        Jog("Left", TeleopIcons.ArrowLeft, "x", 1, at(layout.key(PadKey.Left)))
        Jog("Right", TeleopIcons.ArrowRight, "x", -1, at(layout.key(PadKey.Right)))
        Jog("Back", TeleopIcons.ArrowDown, "y", 1, at(layout.key(PadKey.Back)))
        Jog("Up", TeleopIcons.ArrowUpToLine, "z", 1, at(layout.key(PadKey.Up)))
        Jog("Down", TeleopIcons.ArrowDownToLine, "z", -1, at(layout.key(PadKey.Down)))
        // 夾爪按住才動；右手版 Open 在左、Close 在右
        JogButton(
            "Open", TeleopIcons.ArrowLeftAndRight,
            active = holdKey == gripperKeyOf("open"),
            onPress = { onGripperPress("open") },
            onRelease = { onGripperRelease("open") },
            modifier = at(layout.key(PadKey.Open))
        )
        JogButton(
            "Close", TeleopIcons.ArrowsToLine,
            active = holdKey == gripperKeyOf("close"),
            onPress = { onGripperPress("close") },
            onRelease = { onGripperRelease("close") },
            modifier = at(layout.key(PadKey.Close))
        )

        // 速度：小標籤和軌道吃同一個 speed。onSpeed 是 null 就只能看、不能點
        SpeedLabel(speed, at(layout.speedLabelCell))
        SpeedSwitch(selected = speed, onSelect = onSpeed, modifier = at(layout.speedSwitch))
    }
}

private fun speedName(speed: ButtonSpeed) = when (speed) {
    ButtonSpeed.Fine -> "Fine"
    ButtonSpeed.Coarse -> "Coarse"
}

// 十字中間的速度小標籤：白色 85% 的膠囊。不是按鍵；TalkBack 不讀它（軌道已經說了速度）
@Composable
private fun SpeedLabel(speed: ButtonSpeed, modifier: Modifier = Modifier) {
    Box(modifier.clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Text(
            speedName(speed),
            style = TeleopType.plain,
            color = TeleopColors.band,
            fontSize = TeleopType.speedLabel,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier
                .background(TeleopColors.speedLabelBg, CircleShape)
                .padding(horizontal = TeleopMetrics.speedLabelPaddingH, vertical = TeleopMetrics.speedLabelPaddingV)
        )
    }
}

// Fine/Coarse 軌道。
// onSelect == null：只顯示，不能點、沒有水波紋，TalkBack 只讀「Speed: Fine」。
// onSelect != null：兩半是一組單選鈕（selectableGroup + RadioButton），TalkBack 唸「Fine，已選取」；
//   點另一邊就呼叫 onSelect，點已經選中的那一邊什麼都不做（也沒有水波紋）。
@Composable
fun SpeedSwitch(
    selected: ButtonSpeed,
    modifier: Modifier = Modifier,
    onSelect: ((ButtonSpeed) -> Unit)? = null
) {
    val track = modifier.background(TeleopColors.switchTrack, RoundedCornerShape(TeleopMetrics.corner))
    val semantics = if (onSelect == null) {
        Modifier.clearAndSetSemantics { contentDescription = "Speed: ${speedName(selected)}" }
    } else {
        Modifier.selectableGroup()
    }
    Row(track.then(semantics)) {
        ButtonSpeed.entries.forEach { choice ->
            SpeedSegment(choice, selected = choice == selected, onSelect = onSelect)
        }
    }
}

// 軌道的一半：選中的那一半畫一塊離邊 3、圓角 9 的藍色滑塊
@Composable
private fun RowScope.SpeedSegment(choice: ButtonSpeed, selected: Boolean, onSelect: ((ButtonSpeed) -> Unit)?) {
    val tap = if (onSelect == null) {
        Modifier
    } else {
        Modifier.selectable(
            selected = selected,
            interactionSource = remember { MutableInteractionSource() },
            indication = if (selected) null else LocalIndication.current,   // 已選的那邊按了沒反應
            role = Role.RadioButton,
            onClick = { if (!selected) onSelect(choice) }
        )
    }
    Box(Modifier.weight(1f).fillMaxHeight().then(tap), contentAlignment = Alignment.Center) {
        if (selected) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(TeleopMetrics.switchInset)
                    .background(TeleopColors.primary, RoundedCornerShape(TeleopMetrics.switchCorner))
            )
        }
        Text(
            speedName(choice),
            style = TeleopType.plain,
            color = if (selected) Color.White else TeleopColors.band,
            fontSize = TeleopType.key,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF15803D, widthDp = 412, heightDp = 595)
@Composable
private fun ButtonPadPreview() {
    ButtonPad(holdKey = "y-", onJogPress = { _, _ -> }, onJogRelease = { _, _ -> }, onGripperPress = {}, onGripperRelease = {})
}

@Preview(showBackground = true, backgroundColor = 0xFF15803D, widthDp = 380, heightDp = 520)
@Composable
private fun ButtonPadNarrowPreview() {
    ButtonPad(holdKey = null, onJogPress = { _, _ -> }, onJogRelease = { _, _ -> }, onGripperPress = {}, onGripperRelease = {})
}

// ③ 底部三個按鈕（A-13 只做外觀，按了沒反應）
@Composable
fun BottomButtons(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionButton(label = "Record", highlighted = true, modifier = Modifier.weight(1f)) {
            Box(Modifier.size(14.dp).border(2.dp, StandbyBlue, CircleShape))
        }
        ActionButton(label = "Reset", modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        ActionButton(label = "Settings", modifier = Modifier.weight(1f)) {
            Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

// 三個按鈕長得差不多，寫成一個共用的函式
@Composable
private fun ActionButton(
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    icon: @Composable () -> Unit
) {
    val color = if (highlighted) StandbyBlue else TextDark
    OutlinedButton(
        onClick = { /* A-13 只做外觀 */ },
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            if (highlighted) 2.dp else 1.dp,
            if (highlighted) StandbyBlue else BorderGray
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = color
        ),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        icon()
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

// ④ STOP：黃色外框 + 紅色大按鈕（急停功能之後的票再做）
@Composable
fun StopButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(StopYellow, RoundedCornerShape(16.dp))
            .padding(8.dp)
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().height(72.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StopRed,
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Outlined.PanTool, contentDescription = null, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Text("STOP", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// STOP 區：滿版紅條，沒有圓角和黃框（Figma STOP band）
@Composable
fun StopBand(scale: Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TeleopMetrics.stopBand.scaled(scale))
            .background(TeleopColors.emergency)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "STOP 急停",
            color = Color.White,
            fontSize = TeleopType.stop.scaledSp(scale),
            fontWeight = FontWeight.Black
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F7FA, widthDp = 380)
@Composable
private fun BottomPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BottomButtons()
        StopButton(onClick = {})
    }
}

// ③ Connection 面板（假資料，寫死）
@Composable
fun ConnectionPanel(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    latencyMs: Long? = null,
    stateAgeMs: Long? = null
) {
    var serverAddress by remember { mutableStateOf(DEFAULT_SERVER_URL.removePrefix("ws://")) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PanelBg, RoundedCornerShape(16.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Connection", color = TextDark, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        StatusRow(
            label = "Latency",
            value = when {
                latencyMs == null -> "—"
                latencyMs < 400 -> "$latencyMs ms, normal"
                else -> "$latencyMs ms, slow"
            },
            ok = latencyMs != null && latencyMs < 400
        )
        StatusRow(
            label = "Robot heartbeat",
            value = when {
                stateAgeMs == null -> "Not received"
                stateAgeMs < 1000 -> "Received just now"
                else -> "${stateAgeMs / 1000} s ago"
            },
            ok = stateAgeMs != null && stateAgeMs < 1000
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Server address", color = TextMuted, fontSize = 12.sp)
            OutlinedTextField(
                value = serverAddress,
                onValueChange = { serverAddress = it },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TextMuted,
                    unfocusedBorderColor = CloseGray,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { /* 這期不做事 */ }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Change server", color = TextDark, fontSize = 15.sp,
                fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("›", color = TextDark, fontSize = 18.sp)
        }

        Button(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CloseGray,
                contentColor = TextDark
            )
        ) {
            Text("Close", fontSize = 16.sp)
        }
    }
}

// 綠點 + 粗體標籤 + 灰色說明
@Composable
private fun StatusRow(label: String, value: String, ok: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(if (ok) ConnectedGreen else StopRed, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(label, color = TextDark, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(8.dp))
        Text(value, color = TextMuted, fontSize = 14.sp)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F7FA)
@Composable
private fun ConnectionPanelPreview() {
    ConnectionPanel(onClose = {}, modifier = Modifier.padding(16.dp))
}

// ④ 急停頁：取代 CameraArea + BottomButtons
@Composable
fun EStopScreen(onRelease: () -> Unit, note: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        EStopCard()
        Spacer(Modifier.weight(1f))
        HoldToReleaseButton(onRelease = onRelease)
        if (note != null) {
            Spacer(Modifier.height(8.dp))
            Text(note, color = EStopRed, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Release early to cancel. A short buzz confirms release.",
            color = TextMuted, fontSize = 12.sp
        )
    }
}

@Composable
private fun EStopCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EStopPink, RoundedCornerShape(12.dp))
            .border(1.dp, EStopPinkBorder, RoundedCornerShape(12.dp))
            .padding(vertical = 20.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.PanTool,
            contentDescription = null,
            tint = EStopRed,
            modifier = Modifier.size(32.dp)
        )
        Text("E-stopped", color = EStopRed, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Arm stopped. All inputs are locked.", color = TextDark, fontSize = 15.sp)
        Text("Volume keys and on-screen controls are ignored.", color = TextMuted, fontSize = 12.sp)
    }
}

@Composable
private fun HoldToReleaseButton(onRelease: () -> Unit, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }      // 0f ~ 1f，會動的數字
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Color.White, RoundedCornerShape(10.dp))
            .border(1.dp, CloseGray, RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        // ① 手指按下：開始跑 1 秒的進度
                        val job = scope.launch {
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 1000, easing = LinearEasing)
                            )
                            // ③ 跑滿了才會執行到這裡
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onRelease()
                        }
                        // ② 在這裡等，直到手指放開
                        tryAwaitRelease()
                        // ④ 手指放開了：如果還沒跑完就取消，進度歸零
                        job.cancel()
                        progress.snapTo(0f)
                    }
                )
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            progress = { progress.value },
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.5.dp,
            color = HoldOrange,
            trackColor = CloseGray
        )
        Spacer(Modifier.width(10.dp))
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextDark, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Hold 1s to release", color = TextDark, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F7FA, heightDp = 600)
@Composable
private fun EStopScreenPreview() {
    EStopScreen(onRelease = {}, note = null, modifier = Modifier.padding(16.dp))
}