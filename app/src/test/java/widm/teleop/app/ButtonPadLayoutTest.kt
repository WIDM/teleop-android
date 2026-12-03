package widm.teleop.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * buttonPadLayout() 對 Figma O17（320:154）的 Pad：412 × 595.3661499023438。
 * 期望值抄自 D:\Projects\Teleop_Project\figma\a25-figma-values.md 的「O17 按鈕／卡片（Pad 內）」。
 */
class ButtonPadLayoutTest {

    private val tolerance = 0.01f

    private fun assertRect(name: String, r: PadRect, x: Double, y: Double, w: Double, h: Double) {
        assertEquals("$name x", x.toFloat(), r.x, tolerance)
        assertEquals("$name y", y.toFloat(), r.y, tolerance)
        assertEquals("$name width", w.toFloat(), r.width, tolerance)
        assertEquals("$name height", h.toFloat(), r.height, tolerance)
    }

    @Test
    fun figmaO17_everyRectMatches() {
        val l = buttonPadLayout(412f, 595.3661499023438f)

        assertRect("Forward", l.key(PadKey.Forward), 104.0, 83.68306732177734, 88.0, 88.0)
        assertRect("Back", l.key(PadKey.Back), 104.0, 259.6830749511719, 88.0, 88.0)
        assertRect("Left", l.key(PadKey.Left), 16.0, 171.6830596923828, 88.0, 88.0)
        assertRect("Right", l.key(PadKey.Right), 192.0, 171.6830596923828, 88.0, 88.0)
        assertRect("Up", l.key(PadKey.Up), 300.0, 79.68306732177734, 96.0, 128.0)
        assertRect("Down", l.key(PadKey.Down), 300.0, 223.6830596923828, 96.0, 128.0)
        assertRect("Open", l.key(PadKey.Open), 16.0, 367.6830749511719, 182.0, 72.0)
        assertRect("Close", l.key(PadKey.Close), 214.0, 367.6830749511719, 182.0, 72.0)

        // 軌道：Speed switch 16, 455.68, 380 × 60；Fine 區 0–190、Coarse 區 190–380（軌道內座標）
        assertRect("Speed switch", l.speedSwitch, 16.0, 455.6830749511719, 380.0, 60.0)
        assertRect("Fine segment", l.fineSegment, 16.0, 455.6830749511719, 190.0, 60.0)
        assertRect("Coarse segment", l.coarseSegment, 206.0, 455.6830749511719, 190.0, 60.0)

        // 速度小標籤：Figma 的膠囊寬度跟著文字（Coarse 65、Fine 47），版面只決定它畫在哪一格的中心。
        // md：「中心 x 148，中心 y 215.6830596923828」
        assertEquals("Speed label centre x", 148f, l.speedLabelCell.centerX, tolerance)
        assertEquals("Speed label centre y", 215.6830596923828f, l.speedLabelCell.centerY, tolerance)
        assertRect("Speed label cell", l.speedLabelCell, 104.0, 171.6830596923828, 88.0, 88.0)

        assertEquals(1f, buttonPadScale(412f, 595.3661499023438f), 0f)
    }

    @Test
    fun narrow380_fitsWithoutOverlap() {
        for (height in listOf(595f, 520f, 440f)) {
            val width = 380f
            val l = buttonPadLayout(width, height)
            val rects = l.keys.map { (k, r) -> k.name to r } + ("Speed switch" to l.speedSwitch)

            for ((name, r) in rects) {
                assertTrue("$name inside left/top at h=$height: $r", r.x >= 0f && r.y >= 0f)
                assertTrue("$name inside right at h=$height: $r", r.right <= width + tolerance)
                assertTrue("$name inside bottom at h=$height: $r", r.bottom <= height + tolerance)
                assertTrue("$name at least 60 at h=$height: $r", r.width >= 60f - tolerance && r.height >= 60f - tolerance)
            }
            for (i in rects.indices) for (j in i + 1 until rects.size) {
                val (na, a) = rects[i]
                val (nb, b) = rects[j]
                val overlap = a.x < b.right - tolerance && b.x < a.right - tolerance &&
                    a.y < b.bottom - tolerance && b.y < a.bottom - tolerance
                assertTrue("$na overlaps $nb at h=$height: $a / $b", !overlap)
            }
        }
    }

    /** O17b（320:548）：急停時狀態列 257.54 高，按鍵區剩 438.33；右手版 Open 在左（O17b 畫的是左手版）。 */
    @Test
    fun figmaO17b_stopStripAndShorterPad() {
        val s = 915f / 874f
        assertEquals("State strip height", 257.5400390625f, stopStripHeight(s).value, tolerance)
        assertEquals("Release height", 62.81464385986328f, releaseHeight(s).value, tolerance)

        val l = buttonPadLayout(412f, 438.32952880859375f)
        assertEquals(1f, buttonPadScale(412f, 438.32952880859375f), 0f)
        assertRect("Forward", l.key(PadKey.Forward), 104.0, 5.164759635925293, 88.0, 88.0)
        assertRect("Back", l.key(PadKey.Back), 104.0, 181.16476440429688, 88.0, 88.0)
        assertRect("Left", l.key(PadKey.Left), 16.0, 93.16475677490234, 88.0, 88.0)
        assertRect("Right", l.key(PadKey.Right), 192.0, 93.16475677490234, 88.0, 88.0)
        assertRect("Up", l.key(PadKey.Up), 300.0, 1.1647597551345825, 96.0, 128.0)
        assertRect("Down", l.key(PadKey.Down), 300.0, 145.16476440429688, 96.0, 128.0)
        assertRect("Open (right hand)", l.key(PadKey.Open), 16.0, 289.1647644042969, 182.0, 72.0)
        assertRect("Close (right hand)", l.key(PadKey.Close), 214.0, 289.1647644042969, 182.0, 72.0)
        assertRect("Speed switch", l.speedSwitch, 16.0, 377.1647644042969, 380.0, 60.0)
        assertEquals("Speed label centre y", 125.16475677490234f + 12f, l.speedLabelCell.centerY, tolerance)
    }

    /** O13／O17b 的急停文字，一字不差。 */
    @Test
    fun stoppedWords() {
        fun words(cause: StopCause?) = screenStateOf(
            eStopped = true, status = LinkStatus.Connected, address = "", holding = false,
            holdKey = null, resetting = true, stopCause = cause
        )
        val server = words(StopCause.Server)
        assertEquals("STOPPED", server.word)
        assertEquals(
            listOf("The server stopped the arm", "Hold the top edge to reset", "Recording, if any, stays off until a reset."),
            server.details
        )
        assertEquals("You pressed stop", words(StopCause.Button).details[0])
        assertEquals("You pressed stop", words(null).details[0])   // iOS: no cause recorded -> the button
    }

    /** Camera 模式的急停照 O13：只有原因和重置提示，沒有錄影提醒（E5）。Buttons 模式照舊（O17b）。 */
    @Test
    fun stoppedWordsByMode() {
        fun words(mode: ControlMode, cause: StopCause?) = screenStateOf(
            eStopped = true, status = LinkStatus.Connected, address = "", holding = false,
            holdKey = null, resetting = false, stopCause = cause, mode = mode
        ).details
        assertEquals(listOf("You pressed stop", "Hold the top edge to reset"), words(ControlMode.Camera, StopCause.Button))
        assertEquals(listOf("The server stopped the arm", "Hold the top edge to reset"), words(ControlMode.Camera, StopCause.Server))
        assertEquals(3, words(ControlMode.Buttons, StopCause.Button).size)
        // 沒急停時兩個模式的文字一樣（O1／O2／O3b 和 O17 共用）
        fun ready(mode: ControlMode) = screenStateOf(
            eStopped = false, status = LinkStatus.Disconnected, address = "", holding = false,
            holdKey = null, resetting = false, mode = mode
        )
        assertEquals(ready(ControlMode.Buttons), ready(ControlMode.Camera))
        assertEquals("Not connected", ready(ControlMode.Camera).word)
        assertEquals(listOf("Tap here to choose a server"), ready(ControlMode.Camera).details)
    }

    /** 左手版（Figma O17b）：只有 Open／Close 對調，十字鍵、Up/Down、軌道、小標籤都跟右手版一樣（iOS nearSideIsRight）。 */
    @Test
    fun leftHandSwapsOnlyOpenAndClose() {
        for ((w, h) in listOf(412f to 595.3661499023438f, 412f to 438.32952880859375f, 380f to 520f)) {
            val right = buttonPadLayout(w, h, Hand.Right)
            val left = buttonPadLayout(w, h, Hand.Left)
            assertEquals(right.key(PadKey.Open), left.key(PadKey.Close))
            assertEquals(right.key(PadKey.Close), left.key(PadKey.Open))
            for (k in PadKey.entries.filter { it != PadKey.Open && it != PadKey.Close }) {
                assertEquals("$k at $w × $h", right.key(k), left.key(k))
            }
            assertEquals(right.speedSwitch, left.speedSwitch)
            assertEquals(right.speedLabelCell, left.speedLabelCell)
        }
        // O17b（320:548）：Open x 214、Close x 16，y 289.16
        val o17b = buttonPadLayout(412f, 438.32952880859375f, Hand.Left)
        assertRect("Open (left hand)", o17b.key(PadKey.Open), 214.0, 289.1647644042969, 182.0, 72.0)
        assertRect("Close (left hand)", o17b.key(PadKey.Close), 16.0, 289.1647644042969, 182.0, 72.0)
        assertEquals(Hand.Right, Hand.entries.first())   // 預設參數是右手
    }
}
