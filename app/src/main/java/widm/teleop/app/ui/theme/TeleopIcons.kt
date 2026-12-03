package widm.teleop.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * 按鍵區的 8 個圖示，從 Figma O17（檔案 PbV4H84uWe3P0MQvfljL1K）匯出的 SVG 照抄。
 * 都是 24 × 24、線寬 2.25、圓頭圓角的線條。顏色在這裡寫黑色，畫的時候用 Icon 的 tint 換成深色或白色。
 */
object TeleopIcons {
    /** Figma 圖示的線寬（以 24 × 24 的框為單位）。 */
    private const val STROKE = 2.25f

    private fun strokeIcon(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString(pathData).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = STROKE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ).build()

    // Figma node 320:178
    val ArrowUp = strokeIcon("arrow.up", "M12 20V4M19 11L12 4L5 11")
    // 320:182
    val ArrowDown = strokeIcon("arrow.down", "M12 4V20M19 13L12 20L5 13")
    // 320:186
    val ArrowLeft = strokeIcon("arrow.left", "M20 12H4M11 19L4 12L11 5")
    // 320:190
    val ArrowRight = strokeIcon("arrow.right", "M4 12H20M13 19L20 12L13 5")
    // 320:194
    val ArrowUpToLine = strokeIcon("arrow.up.to.line", "M4 3H20M12 21V8M18 14L12 8L6 14")
    // 320:198
    val ArrowDownToLine = strokeIcon("arrow.down.to.line", "M4 21H20M12 3V16M18 10L12 16L6 10")
    // 320:202（Open）
    val ArrowLeftAndRight = strokeIcon("arrow.left.and.right", "M3 12H21M7 16L3 12L7 8M17 16L21 12L17 8")
    // 320:206（Close）
    val ArrowsToLine = strokeIcon(
        "arrow.right.and.line.vertical.and.arrow.left",
        "M12 4V20M1 12H9M6 15L9 12L6 9M23 12H15M18 15L15 12L18 9"
    )
}
