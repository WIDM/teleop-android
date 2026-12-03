package widm.teleop.app.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

/** Figma Mockup v3 的顏色。名字盡量跟 iOS 的 TeleopColors 一樣，方便對照。 */
object TeleopColors {
    // 頂部列、間隙、STOP 下方；也是按鍵上的深色字和圖示
    val band = Color(0xFF0F172A)
    // 頂部列的小字（Hold to reset）、未連線的點
    val bandText = Color(0xFF94A3B8)

    // 操作區：依狀態換顏色
    val stateGrey = Color(0xFF64748B)   // 未連線、連線中
    val stateGreen = Color(0xFF15803D)  // 就緒
    val stateBlue = Color(0xFF1D4ED8)   // 移動中
    val stateAmber = Color(0xFFB45309)  // 重置中（Figma 沒畫，照 iOS）
    val stateDarkGrey = Color(0xFF334155) // 連線中斷（Link lost，O14）
    val stateRed = Color(0xFFB91C1C)    // 急停

    val emergency = Color(0xFFDC2626)     // STOP 區
    val statusGreen = Color(0xFF16A34A)   // 已連線的點
    val statusAmber = Color(0xFFD97706)   // 重置倒數條
    val primary = Color(0xFF2563EB)       // 按下的鍵、選中的 Fine/Coarse
    val switchTrack = Color(0xFFE2E8F0)   // Fine/Coarse 的底
    val textSecondary = Color(0xFF475569) // Release 按鈕的框（用 25%）

    // 帶透明度的
    val keyBorder = band.copy(alpha = 0.4f)            // 沒按下的鍵的框
    val speedLabelBg = Color.White.copy(alpha = 0.85f) // 十字中間的 Coarse 小標籤
    val surfaceHint = Color.White.copy(alpha = 0.7f)   // Camera 模式的 Thumb + turn… 提示（O1／O2／O3b）
    val releaseBorder = textSecondary.copy(alpha = 0.25f)  // Release, keep scene 的框（O17b）
    val releaseProgress = statusAmber.copy(alpha = 0.35f)  // Release 按住時從左往右填的那層（iOS）

    // 設定頁（Figma S6、S6b、S6c）
    val settingsBg = Color(0xFFF8FAFC)         // 整頁、Header
    val settingsForm = Color(0xFFF2F2F7)       // 表單區
    val settingsSeparator = Color(0xFFE8E8E8)  // 列之間的線
    val settingsCheck = Color(0xFF0088FF)      // 選中的打勾
    val settingsSegmentTrack = Color(0xFFEEEEEF)   // Hand 的分段控制底（S6）
    val settingsDisabled = band.copy(alpha = 0.4f)  // 不能選的列（S6c 的 Start practice）

    // 連線頁（Figma S1d／S1／S1a）
    val fieldBg = textSecondary.copy(alpha = 0.08f)       // 位址欄底
    val fieldError = statusAmber.copy(alpha = 0.15f)      // 位址欄底，連不上時（S1，3-7b）
    val fieldPlaceholder = band.copy(alpha = 0.35f)       // 位址欄的灰色提示 192.168.0.10:8765
    val practice = Color(0xFF7C3AED)                      // Practice without a robot 的字
    val practiceBorder = practice.copy(alpha = 0.4f)      // Practice without a robot 的框
    const val disabledAlpha = 0.4f                        // 不能按的按鈕整顆的不透明度（S1c）
}