package widm.teleop.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import widm.teleop.app.ui.theme.TeleopColors

/** 連線中斷（S1a、O14）：記號什麼時候設、什麼時候清，要不要跳頁，點狀態文字去哪裡。 */
class LinkLossTest {

    @Test
    fun onlyAWorkingLinkCountsAsLost() {
        assertTrue(LinkLoss().lost(wasConnected = true).connectionLost)
        assertFalse(LinkLoss().lost(wasConnected = false).connectionLost)
        // 中斷後重連失敗：還是中斷
        assertTrue(LinkLoss(connectionLost = true).lost(wasConnected = false).connectionLost)
    }

    @Test
    fun lossClearsWhenConnectedInTheBackgroundOrDisconnected() {
        val lost = LinkLoss(connectionLost = true, openedFromConnect = true)
        for (after in listOf(lost.connected(), lost.leftForeground(), lost.disconnected())) {
            assertEquals(LinkLoss(connectionLost = false, openedFromConnect = true), after)
        }
    }

    @Test
    fun jumpsOnlyWhenAWorkingLinkDropsWithNothingStopped() {
        fun jumps(wasConnected: Boolean = true, phone: Boolean = false, server: Boolean = false) =
            LinkLoss().jumpsToConnect(wasConnected, phone, server)
        assertTrue(jumps())
        assertFalse(jumps(wasConnected = false))
        assertFalse(jumps(phone = true))
        assertFalse(jumps(server = true))
    }

    @Test
    fun openedFromConnectStays() {
        val back = LinkLoss().returnedFromConnect()
        assertFalse(back.jumpsToConnect(wasConnected = true, phoneStopped = false, serverStopped = false))
        assertTrue(back.returnedAnotherWay().jumpsToConnect(wasConnected = true, phoneStopped = false, serverStopped = false))
    }

    @Test
    fun stateWordsLeadToTheRightPlace() {
        fun tap(stopped: Boolean, status: LinkStatus, lost: Boolean = false) = stateTapOf(stopped, status, lost)
        assertEquals(StateTap.ConnectPage, tap(false, LinkStatus.Disconnected))
        assertEquals(StateTap.Settings, tap(false, LinkStatus.Disconnected, lost = true))
        assertEquals(StateTap.Panel, tap(false, LinkStatus.Connecting, lost = true))
        assertEquals(StateTap.Panel, tap(false, LinkStatus.Connected))
        assertEquals(StateTap.Settings, tap(true, LinkStatus.Disconnected))
        assertEquals(StateTap.None, tap(true, LinkStatus.Connected))
        assertEquals(StateTap.None, tap(true, LinkStatus.Connecting))
    }

    @Test
    fun linkLostWordsAndOrder() {
        fun screen(status: LinkStatus, stopped: Boolean = false, lost: Boolean = true) = screenStateOf(
            eStopped = stopped, status = status, address = "10.0.2.2:8766", holding = false,
            holdKey = null, resetting = false, connectionLost = lost
        )
        assertEquals(
            ScreenState(TeleopColors.stateDarkGrey, "Link lost", listOf("Connect again in Settings")),
            screen(LinkStatus.Disconnected)
        )
        assertEquals("Not connected", screen(LinkStatus.Disconnected, lost = false).word)
        assertEquals("Connecting", screen(LinkStatus.Connecting).word)
        assertEquals("STOPPED", screen(LinkStatus.Disconnected, stopped = true).word)
    }
}
