package widm.teleop.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Figma Mockup v3 的尺寸，存的是「基準值」。
 *
 * 操作畫面的區塊和大字會跟螢幕高度一起縮放（跟 iOS 一樣）：
 *   實際大小 = 基準值 × scale，scale = 螢幕高度 / 874
 * Figma 的 Android frame 高 915，所以 Figma 上看到的是基準值 × 1.0469，
 * 例如 STOP 區 72 → 75.38、間隙 16 → 16.75。
 * 按鍵和按鍵上的字不縮放，直接用 dp / sp。
 */
object TeleopMetrics {
    val referenceHeight = 874f

    // ── 會縮放的：用 .scaled(scale) ──
    val topBandExtra = 64f     // 頂部列在系統狀態列下面的高度
    val gear = 56f             // 齒輪按鈕的邊長
    val gap = 16f              // 操作區和 STOP 之間的深色條
    val stopBand = 72f         // STOP 區高度
    val countdown = 6f         // 重置倒數條的高度
    val surfacePadding = 10f   // 操作區上下內距
    val surfaceSpacing = 8f    // 操作區裡各塊之間；按鈕模式狀態列的上下內距
    val stripSpacing = 6f      // 按鈕模式狀態列裡各塊之間
    val statusRowSpacing = 3f  // REC 那行和 Hold to reset 那行之間
    val releaseHeight = 60f    // Release, keep scene 按鈕的高度
    val stripHeight = 96f      // 按鈕模式的狀態列（Ready、Moving…那塊）
    // 急停時狀態列加高（iOS OperatingDrawing.strip）：+34，錄影提醒那行 +44，Release 按鈕 + 12
    val stripStopExtra = 34f
    val stripReleaseNoteExtra = 44f
    val releaseGap = 12f

    // ── 不縮放的：直接是 dp ──
    val margin = 16.dp         // 左右邊界；按鍵之間
    val corner = 12.dp         // 按鍵、Fine/Coarse 軌道、Release 按鈕
    val key = 88.dp            // 十字鍵
    val upDownWidth = 96.dp
    val upDownHeight = 128.dp
    val gripperHeight = 72.dp
    val switchHeight = 60.dp   // Fine/Coarse 軌道
    val switchInset = 3.dp     // 選中的滑塊離軌道邊
    val switchCorner = 9.dp    // 選中的滑塊
    val keyBorder = 1.5.dp
    val iconToLabel = 6.dp     // 按鍵裡圖示和字之間
    val linkDot = 12.dp
    val chipHeight = 22.dp
    val chipPaddingH = 8.dp    // 模式標籤左右內距
    val chipPaddingV = 2.dp    // 模式標籤上下內距
    val gearToRow = 4.dp       // 齒輪右緣 → 狀態列
    val bandEnd = 12.dp        // 狀態列右緣 → 螢幕右緣
    val hintRowSpacing = 8.dp  // Hold to reset、圓點、模式標籤之間
    val wordsSpacing = 4.dp    // 狀態大字和說明之間、說明各行之間
    val connectTapMin = 60.dp  // 點狀態文字開面板：點擊區最少這麼高
    val connectTapExtra = 8.dp // 點擊區比文字上下各多出這麼多（iOS 文字高 + 16）

    // 按鍵區（ButtonPadLayout.kt，照 iOS ButtonPadLayout）
    val padRowGap = 16.dp          // Up↔Down、Down↔Open/Close、Open/Close↔軌道、Open↔Close
    val minTarget = 60.dp          // 縮小時每顆鍵最少這麼大
    val minColumnGap = 8.dp        // 縮小時十字和 Up/Down 之間最少留的空
    val keyIcon = 24.dp            // 按鍵圖示
    val keyPaddingH = 4.dp         // 按鍵左右內距
    val speedLabelPaddingH = 8.dp  // 十字中間的 Fine 小標籤
    val speedLabelPaddingV = 3.dp

    // Release, keep scene 按鈕
    val releaseMin = 60f           // 縮放後最少 60 高（iOS max(60, 60 × scale)）
    val releaseBorder = 1.dp

    // 設定頁（Figma S6、S6b、S6c）：都不縮放
    val settingsHeader = 48.dp      // Settings／Done 那一列
    val settingsDoneWidth = 56.dp   // Done 的點擊框
    val settingsRow = 51.dp         // 每一列
    val settingsRowPadding = 20.dp  // 列的左右內距；分隔線左右縮排；區段標題縮排
    val settingsCardCorner = 26.dp
    val settingsFormTop = 9.67.dp   // 表單最上面的內距
    val settingsHeaderGap = 10.dp   // 區段標題 → 卡片
    val settingsCheck = 20.dp       // 選中的打勾
    val settingsSeparator = 1.dp
    val settingsSectionGap = 27.33.dp      // 卡片 → 下一個區段標題
    val settingsButtonsPadding = 15.33.dp  // Connect／Disconnect 的上下內距
    val stoppedBandPadding = 8.dp          // 急停紅色提示：狀態列下面、最下面
    val stoppedBandGap = 2.dp              // STOPPED 和說明之間
    val settingsHandTop = 15.33.dp         // Hand 那一列：上內距
    val settingsHandBottom = 12.67.dp      // 下內距
    val settingsHandGap = 6.dp             // Hand → 分段控制
    val settingsSegmentHeight = 32.dp      // 分段控制
    val settingsSegmentCorner = 16.dp
    val settingsSegmentInset = 2.dp        // 選中那塊離邊
    val settingsSegmentChosenCorner = 14.dp

    // 連線頁（Figma S1d）：都不縮放
    val connectTop = 12.dp         // 狀態列 → 標題
    val connectGap = 12.dp         // 標題 → 卡片 → Practice
    val cardPadding = 16.dp        // 卡片內距
    val cardGap = 8.dp             // 卡片裡各塊之間；Connect ↔ Back
    val fieldHeight = 48.dp        // 位址欄、按鈕
    val fieldPadding = 12.dp       // 位址欄左右
    val connectButtonsTop = 4.dp   // 位址欄 → 按鈕多出來的 4
}

/** 字級的基準值。 */
object TeleopType {
    // ── 會縮放的：用 .scaledSp(scale) ──
    val stateWord = 44f          // Not connected、Connecting
    val stateWordButtons = 34f   // 按鈕模式的 Ready、Moving、STOPPED
    val stateDetail = 20f        // Tap here to choose a server
    val stateDetailButtons = 16f // 按鈕模式急停時的說明
    val stop = 26f               // STOP 急停（Black 字重）
    val gearIcon = 26f
    val hint = 14f               // Thumb + turn… 提示、REC 那行
    val chip = 14f               // 右上角模式標籤（Bold）
    val holdToReset = 12f

    // 縮放後的最小值（跟 iOS 一樣，螢幕很矮時字不會小過這個）
    val gearIconMin = 20f
    val hintMin = 12f            // REC 那行
    val chipMin = 12f
    val holdToResetMin = 11f
    val stateWordButtonsMin = 24f
    val stateDetailButtonsMin = 13f
    val stateWordMin = 30f          // 手機模式（Camera／A）的大字：44 × scale，最小 30
    val stateDetailMin = 15f        // 手機模式的說明：20 × scale，最小 15

    // ── 不縮放的 ──
    val key = 17.sp              // 按鍵、Fine/Coarse、Release 按鈕
    val speedLabel = 15.sp
    val autoSizeMin = 0.6f       // 按鍵字放不下時最多縮到 60%（iOS minimumScaleFactor）
    val releaseAutoSizeMin = 0.8f // Release 按鈕的字最多縮到 80%（iOS HoldButton）

    // 設定頁（Figma S6、S6b、S6c）
    val settingsTitle = 20.sp       // Settings（Bold）
    val settingsDone = 16.sp        // Done（Regular）
    val settingsRow = 17.sp         // 列的字（Regular）、區段標題 Control、Server（Medium）
    val settingsSegment = 13.sp     // Right／Left（選中 Medium，沒選 Regular）
    val stoppedWord = 20.sp         // 急停紅色提示的 STOPPED（Black）
    val stoppedLine = 15.sp         // 急停紅色提示的說明（Medium）
    val stoppedLineHeight = 18.sp

    // 連線頁（Figma S1d）
    val connectTitle = 28.sp        // Connect（Bold）
    val connectButton = 16.sp       // 按鈕（Medium）、位址（等寬）
    val fieldLabel = 14.sp          // Server address（Regular）、S1c 的說明
    val fieldLabelLine = 17.sp      // S1c 的說明的行高
    val connectNotice = 15.sp       // S1a 的 Connection lost…（Medium）
    val connectNoticeLine = 18.sp

    // 頂部列的字用這個當底：不要 Material bodyLarge 的行高 24 和字距 0.5，行高交給字型自己決定（約 1.2 倍）
    val plain = TextStyle(letterSpacing = 0.sp)
}

/** 基準值 × scale，不會小於 min。 */
fun Float.scaled(scale: Float, min: Float = 0f): Dp = (this * scale).coerceAtLeast(min).dp
fun Float.scaledSp(scale: Float, min: Float = 0f): TextUnit = (this * scale).coerceAtLeast(min).sp