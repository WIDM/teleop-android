package widm.teleop.app

import widm.teleop.app.ui.theme.TeleopMetrics

/**
 * 按鍵區的排法，照 iOS 1.0.0 的 ButtonPadLayout.make（Figma O17 就是照它畫的）。
 *
 * 給按鍵區的寬高（dp），算出每顆鍵、十字中間的速度小標籤、Fine/Coarse 軌道的矩形。
 * 只用數字，不碰 Compose，所以可以直接寫單元測試對 Figma 的數值。
 *
 * - 放得下時用原尺寸（88、96×128、72），整組垂直置中；不會放大。
 * - 放不下時整組一起縮小，但每顆鍵不小於 60。
 * - 右手版：Open 在左、Close 在右；左手版只有這兩顆對調，十字鍵和 Up/Down 不動（iOS nearSideIsRight，Figma O17b）。
 */

/** 一個矩形，單位 dp，原點在按鍵區左上角。 */
data class PadRect(val x: Float, val y: Float, val width: Float, val height: Float) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width / 2
    val centerY: Float get() = y + height / 2
}

/** 拿手機的手（設定頁的 Hand）。名字照 iOS。 */
enum class Hand { Right, Left }

enum class PadKey { Forward, Back, Left, Right, Up, Down, Open, Close }

/** 方向鍵的速度（名字照 iOS ButtonSpeed）。A-25 只顯示，jogStart 還是固定送 "fine"。 */
enum class ButtonSpeed { Fine, Coarse }

data class PadLayout(
    val keys: Map<PadKey, PadRect>,
    /** 十字正中間那一格。小標籤畫在這格的中心，它不是按鍵。 */
    val speedLabelCell: PadRect,
    val speedSwitch: PadRect,
    val fineSegment: PadRect,
    val coarseSegment: PadRect
) {
    fun key(k: PadKey): PadRect = keys.getValue(k)
}

private val crossCell get() = TeleopMetrics.key.value
private val liftWidth get() = TeleopMetrics.upDownWidth.value
private val liftHeight get() = TeleopMetrics.upDownHeight.value
private val gripperHeight get() = TeleopMetrics.gripperHeight.value
private val rowGap get() = TeleopMetrics.padRowGap.value
private val margin get() = TeleopMetrics.margin.value
private val speedHeight get() = TeleopMetrics.switchHeight.value
private val minTarget get() = TeleopMetrics.minTarget.value
private val minColumnGap get() = TeleopMetrics.minColumnGap.value

/** 整組要縮多少（最多 1）。照 iOS ButtonPadLayout.scale。 */
fun buttonPadScale(width: Float, height: Float): Float {
    // Up/Down 那一欄（比十字高）、Open/Close 那一列、中間的間距：原尺寸是 376
    val scalingHeight = (2 * liftHeight + rowGap) + rowGap + gripperHeight + rowGap
    var scale = minOf(1f, (height - speedHeight) / scalingHeight)
    // Open/Close 會小於 60 的話：它固定 60，只縮十字和 Up/Down
    if (gripperHeight * scale < minTarget) {
        scale = (height - speedHeight - minTarget) / (scalingHeight - gripperHeight)
    }
    val byWidth = (width - 2 * margin - minColumnGap) / (3 * crossCell + liftWidth)
    return maxOf(0f, minOf(scale, byWidth))
}

fun buttonPadLayout(width: Float, height: Float, hand: Hand = Hand.Right): PadLayout {
    val s = buttonPadScale(width, height)
    val cell = maxOf(minTarget, crossCell * s)
    val liftW = maxOf(minTarget, liftWidth * s)
    val liftH = maxOf(minTarget, liftHeight * s)
    val gripperH = maxOf(minTarget, gripperHeight * s)
    val gap = rowGap * s

    val crossSize = 3 * cell
    val columnHeight = 2 * liftH + gap
    val topRow = maxOf(crossSize, columnHeight)
    val content = topRow + gap + gripperH + gap + speedHeight
    val top = maxOf(0f, (height - content) / 2)          // 整組垂直置中

    val crossX = margin
    val crossY = top + (topRow - crossSize) / 2
    fun cross(column: Int, row: Int) = PadRect(crossX + column * cell, crossY + row * cell, cell, cell)

    val liftX = width - margin - liftW
    val liftY = top + (topRow - columnHeight) / 2

    val gripperY = top + topRow + gap
    val gripperW = (width - 2 * margin - rowGap) / 2     // Open ↔ Close 固定 16，跟 iOS 一樣不縮
    val leftGripper = PadRect(margin, gripperY, gripperW, gripperH)
    val rightGripper = PadRect(margin + gripperW + rowGap, gripperY, gripperW, gripperH)

    val speedY = gripperY + gripperH + gap
    val speedW = width - 2 * margin
    return PadLayout(
        keys = mapOf(
            PadKey.Forward to cross(1, 0),
            PadKey.Left to cross(0, 1),
            PadKey.Right to cross(2, 1),
            PadKey.Back to cross(1, 2),
            PadKey.Up to PadRect(liftX, liftY, liftW, liftH),
            PadKey.Down to PadRect(liftX, liftY + liftH + gap, liftW, liftH),
            // Close 是靠近拿手機那隻手的那一顆
            PadKey.Open to if (hand == Hand.Right) leftGripper else rightGripper,
            PadKey.Close to if (hand == Hand.Right) rightGripper else leftGripper
        ),
        speedLabelCell = cross(1, 1),
        speedSwitch = PadRect(margin, speedY, speedW, speedHeight),
        fineSegment = PadRect(margin, speedY, speedW / 2, speedHeight),
        coarseSegment = PadRect(margin + speedW / 2, speedY, speedW / 2, speedHeight)
    )
}
