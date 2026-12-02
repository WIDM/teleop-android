package widm.teleop.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import widm.teleop.app.LinkStatus.Connected
import widm.teleop.app.LinkStatus.Connecting
import widm.teleop.app.LinkStatus.Disconnected

/** 連線頁的 S1（連不上）：什麼時候出錯、什麼時候清掉。 */
class ConnectAttemptTest {

    @Test
    fun unreadableAddressFailsAtOnce() {
        assertTrue(ConnectAttempt().pressedConnect(accepted = false).error)
    }

    @Test
    fun attemptThatNeverConnectsFails() {
        val a = ConnectAttempt().pressedConnect(accepted = true)
        assertFalse(a.error)
        assertTrue(a.linkChanged(Disconnected, Connecting).linkChanged(Connecting, Disconnected).error)
    }

    @Test
    fun connectingClearsTheError() {
        val failed = ConnectAttempt(error = true)
        assertEquals(ConnectAttempt(), failed.linkChanged(Connecting, Connected))
        // 位址讀得懂的 Connect 也會先清掉（iOS AppModel.connect）
        assertFalse(failed.pressedConnect(accepted = true).error)
    }

    @Test
    fun automaticConnectFailureIsNotShown() {
        // App 打開／回前景的自動連：沒有從連線頁按 Connect
        assertFalse(ConnectAttempt().linkChanged(Connecting, Disconnected).error)
    }

    @Test
    fun failureAfterLeavingThePageIsNotShown() {
        val a = ConnectAttempt().pressedConnect(accepted = true).leftPage()
        assertFalse(a.linkChanged(Connecting, Disconnected).error)
    }

    @Test
    fun shownErrorStaysWhenLeavingAndComingBack() {
        assertTrue(ConnectAttempt(error = true).leftPage().error)
    }

    @Test
    fun losingAWorkingLinkIsNotThisError() {
        // 連上後才斷：那是 S1a（3-7c），不是 S1
        val a = ConnectAttempt().pressedConnect(accepted = true).linkChanged(Connecting, Connected)
        assertFalse(a.linkChanged(Connected, Disconnected).error)
    }
}
