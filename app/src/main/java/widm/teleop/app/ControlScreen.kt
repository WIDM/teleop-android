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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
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
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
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
private val PlateBg = Color(0xFFE2E8F0)
private val TextMuted = Color(0xFF64748B)
private val StopRed = Color(0xFFDC2626)
private val StopYellow = Color(0xFFFACC15)
private val PanelBg = Color(0xFFF8FAFC)
private val CloseGray = Color(0xFFE2E8F0)
private val EStopRed = Color(0xFFDC2626)
private val HoldOrange = Color(0xFFF59E0B)

// 中間區域的操作模式
enum class ControlMode(val label: String) {
    Buttons("Buttons"),
    Camera("Camera")
}

// 整頁：由上到下 ① 頂部列 ② 分頁 ③ 按鈕模式／視角區 ④ 三個按鈕 ⑤ STOP
@Composable
fun ControlScreen(modifier: Modifier = Modifier) {
    var showConnection by rememberSaveable { mutableStateOf(false) }
    // 連線頁（S1d）：全螢幕，蓋掉操作畫面
    var showConnect by rememberSaveable { mutableStateOf(false) }
    // 連線頁和設定頁位址欄裡的字（還沒按 Connect 前不存）
    var addressText by rememberSaveable { mutableStateOf("") }
    // 連線頁的「連不上」（S1）：從連線頁按 Connect 開始的嘗試，失敗了就顯示（3-7b）
    var attempt by remember { mutableStateOf(ConnectAttempt()) }
    // 連線中斷（S1a、Link lost），和「操作畫面是不是從連線頁回來的」
    var loss by rememberSaveable(stateSaver = LinkLoss.Saver) { mutableStateOf(LinkLoss()) }
    // 設定頁（Mode、Server）
    var showSettings by rememberSaveable { mutableStateOf(false) }
    // 在設定頁按了 Disconnect：切背景再回來也不要自動連，直到再按 Connect
    var userDisconnected by rememberSaveable { mutableStateOf(false) }
    var eStopped by rememberSaveable { mutableStateOf(false) }
    var mode by rememberSaveable { mutableStateOf(ControlMode.Buttons) }
    // 速度軌道選的是哪一邊。只改畫面：TeleopLink 送的 step 固定（方向鍵 fine、夾爪 coarse），之後另開票接上
    var speed by rememberSaveable { mutableStateOf(ButtonSpeed.Fine) }
    // 急停的原因（O13 You pressed stop／O17b The server stopped the arm）；沒急停時是 null
    var stopCause by rememberSaveable { mutableStateOf<StopCause?>(null) }
    // 手機按的 STOP 送到了沒有；還沒送到（owed）時畫面不顯示 STOPPED（G5）
    var delivery by rememberSaveable(stateSaver = StopDelivery.Saver) { mutableStateOf(StopDelivery()) }
    val link = remember { TeleopLink() }
    val view = LocalView.current
    val context = LocalContext.current
    val addressStore = remember { ServerAddressStore.forContext(context) }

    // 剛變成「還沒送到」就讓 TalkBack 唸一次（畫面不顯示這句，H1）
    fun updateDelivery(next: StopDelivery) {
        if (next.owed && !delivery.owed) view.announceForAccessibility("No link. Not stopped.")
        delivery = next
    }

    // 手機在急停時，連上任何 server（換 server、回前景重連）都先送 estop（PROTOCOL，Thomas F4）
    // 直接讀 eStopped：經過 rememberUpdatedState 要等重組，剛按 STOP 的那一刻會讀到舊值
    SideEffect {
        link.isPhoneStopped = { eStopped }
        link.onEstopSentAtWelcome = { updateDelivery(delivery.estopSentAtWelcome()) }
        link.onEstopConfirmed = { updateDelivery(delivery.estopConfirmed()) }
        link.onLost = { wasConnected, serverStopped ->
            attempt = attempt.lost(wasConnected)
            loss = loss.lost(wasConnected)
            updateDelivery(delivery.linkGone())
            // 連著斷掉、沒急停、不是從連線頁回來的：關掉面板和設定頁，跳到連線頁 S1a（F2、G4、H2）
            if (loss.jumpsToConnect(wasConnected, phoneStopped = eStopped, serverStopped = serverStopped) && !showConnect) {
                showConnection = false
                showSettings = false
                addressText = addressStore.load()
                showConnect = true
            }
        }
    }

    // Connect while the app is on screen; going to the background closes the link (and stops any hold).
    // 用存下來的位址連；沒存過就不連，操作畫面顯示 Not connected（iOS 一樣，Thomas F5）
    LifecycleStartEffect(link) {
        autoConnectAddress(addressStore.load(), userDisconnected)?.let { link.connect(it) }
        onStopOrDispose {
            // 自己關的：不算中斷，也不再等連線頁那次嘗試，所以回來不會有 S1a 或 S1
            loss = loss.leftForeground()
            attempt = attempt.stopWaiting()
            delivery = delivery.linkGone()   // 離開畫面時不用唸；回來的 welcome 會先補送 estop
            link.close()
        }
    }

    // 在連線頁按了 Connect：真的連上（Connected）才回操作畫面；連線中留在連線頁（iOS 一樣）
    LaunchedEffect(link.status) {
        if (link.status == LinkStatus.Connected) {
            attempt = attempt.connected()
            loss = loss.connected()
            if (showConnect) {
                loss = loss.returnedFromConnect()
                showConnect = false
            }
        }
    }

    // 離開連線頁就不再等那次嘗試的結果（之後失敗也不算 S1）
    LaunchedEffect(showConnect) {
        if (!showConnect) attempt = attempt.stopWaiting()
    }

    // 連線頁的 Back 和系統返回手勢：回操作畫面，連線狀態不變
    fun backFromConnect() {
        loss = loss.returnedFromConnect()
        showConnect = false
    }
    BackHandler(enabled = showConnect) { backFromConnect() }

    // 沒連上時點狀態文字（Tap here to choose a server）：打開連線頁，位址欄放上次存的位址（Thomas F1）
    fun openConnect() {
        showConnection = false
        showSettings = false
        addressText = addressStore.load()
        showConnect = true
    }

    // 齒輪、Link lost（G2）、急停而且沒連線（G3）都打開設定頁，位址欄放上次存的位址
    fun openSettings() {
        showConnection = false
        addressText = addressStore.load()
        showSettings = true
    }

    // 急停解除了（Release，或急停中的重置）
    fun leaveStop() {
        eStopped = false
        stopCause = null
        delivery = delivery.released()
        loss = loss.returnedAnotherWay()
    }

    // 設定頁的 Connect：留在設定頁，連不上也不顯示錯誤（S1 只看連線頁按的 Connect）
    fun connectFromSettings() {
        if (link.connect(addressText)) {
            updateDelivery(delivery.linkGone())   // 舊的連線關掉了
            addressStore.save(addressText)
            userDisconnected = false
            attempt = ConnectAttempt()   // 位址讀得懂的 Connect 會清掉連線頁留著的錯誤（iOS 一樣）
        }
    }

    // 設定頁的 Disconnect：自己關連線，打開連線頁，不帶錯誤。位址欄留著剛剛打的字（iOS 一樣）
    fun disconnectFromSettings() {
        userDisconnected = true
        attempt = ConnectAttempt()
        loss = loss.disconnected()
        link.close()
        updateDelivery(delivery.linkGone())
        showSettings = false
        showConnect = true
    }

    // STOP（操作畫面和連線頁同一個）：急停優先，順手關掉面板、設定頁、連線頁
    fun pressStop() {
        showConnection = false
        showSettings = false
        showConnect = false
        val reached = link.estop()
        updateDelivery(delivery.stopPressed(alreadyStopped = eStopped, reached = reached))
        if (!eStopped) stopCause = StopCause.Button   // 已經急停時不改原因（iOS 一樣）
        eStopped = true
    }

    // The server can stop on its own (another client, a safety rule): show the E-stop screen then too.
    // A counter, not the flag, so two quick changes within one frame still trigger it.
    LaunchedEffect(link.serverEstopCount) {
        // 已經是急停就什麼都不改：不改原因，也不關設定頁（急停時在設定頁按 Connect，F4 會讓 server 再回報一次 estop）
        if (link.serverEstopCount > 0 && !eStopped) {
            showConnection = false
            showSettings = false
            showConnect = false      // 急停畫面不能被蓋住（iOS 一樣）
            stopCause = StopCause.Server
            eStopped = true
        }
    }

    // 操作區的顏色和狀態文字從同一個地方來
    // STOP 還沒送到時顯示連線狀態，不顯示 STOPPED；按鍵還是用 eStopped 擋
    val stoppedShown = showsStopped(eStopped, delivery)
    val screen = screenStateOf(
        eStopped = stoppedShown,
        status = link.status,
        address = link.address,
        holding = link.holding,
        holdKey = link.holdKey,
        resetting = link.resetting,
        stopCause = stopCause,
        mode = mode,
        connectionLost = loss.connectionLost
    )

    // 點狀態文字去哪裡（null = 不能點）。tapLabel 是 null 時 TalkBack 照唸畫面上的字（STOPPED、Link lost 不能被蓋掉）
    val stateTap = stateTapOf(stoppedShown, link.status, loss.connectionLost)
    val onStateTap: (() -> Unit)? = when (stateTap) {
        StateTap.None -> null
        StateTap.ConnectPage -> ({ openConnect() })
        StateTap.Settings -> ({ openSettings() })
        StateTap.Panel -> ({ showConnection = true })
    }
    val stateTapLabel: String? = when (stateTap) {
        StateTap.ConnectPage -> "Tap here to choose a server"
        StateTap.Panel -> "Open connection panel"
        StateTap.None, StateTap.Settings -> null
    }

    // 整個畫面從最上面畫到最下面，包含系統狀態列和導覽列的後面
    BoxWithConstraints(modifier.fillMaxSize().background(TeleopColors.band)) {
        // 跟 iOS 一樣：螢幕高度 / 874。Pixel 8 大約是 1.046
        val scale = maxHeight.value / TeleopMetrics.referenceHeight

        if (showConnect) {
            // 連線頁（S1d／S1）：位址讀得懂才連、才存；讀不懂或這次沒連上，顯示 S1 的錯誤
            ConnectScreen(
                address = addressText,
                error = attempt.error,
                connectionLost = loss.connectionLost,
                blockedNote = practiceBlockedNote(eStopped, delivery),
                onAddressChange = { addressText = it },   // 改字不清錯誤（iOS 一樣）
                onConnect = {
                    val accepted = link.connect(addressText)
                    attempt = attempt.pressedConnect(accepted)
                    if (accepted) {
                        updateDelivery(delivery.linkGone())   // 舊的連線關掉了
                        addressStore.save(addressText)
                        userDisconnected = false
                    }
                },
                onBack = { backFromConnect() },
                onStop = { pressStop() }
            )
        } else {
            // 設定頁開著時跟著鍵盤往上縮：位址欄捲得到，STOP 留在鍵盤上面（跟連線頁一樣）
            Column(Modifier.fillMaxSize().then(if (showSettings) Modifier.imePadding() else Modifier)) {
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
                                    val sent = link.resetScene(onDone = { leaveStop() })
                                    if (sent) updateDelivery(delivery.resetSent())
                                } else {
                                    // 急停前送出的重置：回來時不能解除急停，所以不傳 onDone
                                    link.resetScene()
                                }
                            },
                            // 齒輪：打開設定頁；按住按鍵時不開（iOS 一樣）
                            onGear = { if (!link.holding) openSettings() },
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
                                        tapLabel = stateTapLabel,
                                        onTap = onStateTap,
                                        scale = scale,
                                        release = if (!stoppedShown) null else ({
                                            ReleaseButton(
                                                scale = scale,
                                                onRelease = {
                                                    link.estopReset(onReleased = { leaveStop() })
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
                                // Camera 模式（O1／O2／O3b／O13 的手機模式版面）：只有狀態文字，示意圖的位置先空著。
                                // 沒有按鍵，急停也沒有 Release（照 O13，Thomas E5）
                                else -> PhoneSurface(
                                    word = screen.word,
                                    details = screen.details,
                                    tapLabel = stateTapLabel,
                                    onTap = onStateTap,
                                    scale = scale
                                )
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

                    if (showSettings) {
                        // 設定頁：蓋住頂部列和操作區；間隙和 STOP 在外面，照常可以按
                        SettingsPanel(
                            mode = mode,
                            onSelect = { mode = it },
                            stopped = stoppedShown,
                            address = addressText,
                            onAddressChange = { addressText = it },
                            onConnect = { connectFromSettings() },
                            onDisconnect = { disconnectFromSettings() },
                            onDone = {
                                loss = loss.returnedAnotherWay()
                                showSettings = false
                            },
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }

                // ③ 間隙
                Spacer(Modifier.height(TeleopMetrics.gap.scaled(scale)))

                // ④ STOP 區
                StopBand(scale = scale, onClick = { pressStop() })

                // ⑤ 系統導覽列：只留空間，顏色就是外層的 band
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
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
    stopCause: StopCause? = null,
    mode: ControlMode = ControlMode.Buttons,
    connectionLost: Boolean = false
): ScreenState = when {
    // 原因沒記到時照 iOS 當成按了 STOP。
    // Buttons 模式照 O17b：有 Release，所以加錄影提醒（D1）；Camera 模式照 O13：只能重置，沒有那行（E5）
    eStopped -> ScreenState(
        TeleopColors.stateRed,
        "STOPPED",
        listOfNotNull(
            if (stopCause == StopCause.Server) "The server stopped the arm" else "You pressed stop",
            "Hold the top edge to reset",
            if (mode == ControlMode.Buttons) "Recording, if any, stays off until a reset." else null
        )
    )
    status == LinkStatus.Connecting ->
        ScreenState(TeleopColors.stateGrey, "Connecting", if (address.isEmpty()) emptyList() else listOf(address))
    // O14：本來連著、後來斷了
    status == LinkStatus.Disconnected && connectionLost ->
        ScreenState(TeleopColors.stateDarkGrey, "Link lost", listOf("Connect again in Settings"))
    status == LinkStatus.Disconnected ->
        ScreenState(TeleopColors.stateGrey, "Not connected", listOf("Tap here to choose a server"))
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
// onTap 不是 null：整塊可以點。release 不是 null（急停，O17b）：加高，最下面放 Release 按鈕
@Composable
fun StateStrip(
    word: String,
    details: List<String>,
    tapLabel: String?,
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
        StateWordsArea(
            word, details, tapLabel, onTap,
            wordSize = TeleopType.stateWordButtons.scaledSp(scale, min = TeleopType.stateWordButtonsMin),
            detailSize = TeleopType.stateDetailButtons.scaledSp(scale, min = TeleopType.stateDetailButtonsMin)
        )
        if (release != null) {
            Spacer(Modifier.weight(1f))
            release()
        }
    }
}

// Camera 模式（手機模式）的操作區，照 iOS PhoneSurface：上下內距 10 × s、左右 16、間距 8 × s。
// 狀態文字用大的字級（44／20）；下面本來是示意圖和讀數，之後另開票，現在空著（跟 iOS 沒有手臂資料時一樣）。
// 不顯示 Thumb + turn… 那行：Android 沒有手機移動控制
@Composable
fun PhoneSurface(
    word: String,
    details: List<String>,
    tapLabel: String?,
    onTap: (() -> Unit)?,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .padding(
                horizontal = TeleopMetrics.margin,
                vertical = TeleopMetrics.surfacePadding.scaled(scale)
            ),
        verticalArrangement = Arrangement.spacedBy(TeleopMetrics.surfaceSpacing.scaled(scale))
    ) {
        StateWordsArea(
            word, details, tapLabel, onTap,
            wordSize = TeleopType.stateWord.scaledSp(scale, min = TeleopType.stateWordMin),
            detailSize = TeleopType.stateDetail.scaledSp(scale, min = TeleopType.stateDetailMin)
        )
        Spacer(Modifier.weight(1f))   // 示意圖的位置
    }
}

// 狀態文字那一塊。onTap 不是 null：可以點（滿寬、比文字上下各多 8、最少 60 高，iOS）。
// tapLabel 不是 null：TalkBack 用它代替畫面上的字；null：照唸畫面上的字，再說可以打開設定頁
@Composable
private fun StateWordsArea(
    word: String,
    details: List<String>,
    tapLabel: String?,
    onTap: (() -> Unit)?,
    wordSize: TextUnit,
    detailSize: TextUnit
) {
    if (onTap != null) {
        // 往上移 8，文字才會留在 Figma 的位置
        Box(
            Modifier
                .fillMaxWidth()
                .offset(y = -TeleopMetrics.connectTapExtra)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,        // iOS 是透明按鈕，按了沒有變化
                    role = Role.Button,
                    onClickLabel = if (tapLabel == null) "Open Settings" else null,
                    onClick = onTap
                )
                .then(if (tapLabel != null) Modifier.clearAndSetSemantics { contentDescription = tapLabel } else Modifier)
                .heightIn(min = TeleopMetrics.connectTapMin)
                .padding(vertical = TeleopMetrics.connectTapExtra),
            contentAlignment = Alignment.Center
        ) {
            StateWords(word, details, wordSize, detailSize)
        }
    } else {
        // 不能點（急停）：文字直接貼在上內距下面
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            StateWords(word, details, wordSize, detailSize)
        }
    }
}

// 狀態大字 + 說明各行：白色、置中、間距 4
@Composable
private fun StateWords(word: String, details: List<String>, wordSize: TextUnit, detailSize: TextUnit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TeleopMetrics.wordsSpacing)
    ) {
        Text(
            word,
            style = TeleopType.plain,
            color = Color.White,
            fontSize = wordSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        details.forEach { line ->
            Text(
                line,
                style = TeleopType.plain,
                color = Color.White,
                fontSize = detailSize,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

// Release, keep scene（O17b）：按住 1 秒送 estop_reset。手勢跟 A-24 的 hold-to-release 一樣，只換外觀：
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
    modifier: Modifier = Modifier,
    onGear: (() -> Unit)? = null
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnReset by rememberUpdatedState(onReset)

    Box(modifier) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            // 齒輪：onGear 不是 null 就能點（打開設定頁）。不在長按重置的範圍裡
            val gearTap = if (onGear != null) Modifier.clickable(role = Role.Button, onClick = onGear) else Modifier
            Box(
                Modifier.size(TeleopMetrics.gear.scaled(scale)).then(gearTap),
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
