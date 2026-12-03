package widm.teleop.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import widm.teleop.app.PressedStop.Confirmed
import widm.teleop.app.PressedStop.Owed
import widm.teleop.app.PressedStop.Sent

/** 沒送到的 STOP（G5）：a25-step3-7c-plan.md 第 4 節的表，一列一個測試。 */
class PressedStopTest {
    private val none = StopDelivery()
    private fun of(p: PressedStop?) = StopDelivery(p)

    @Test
    fun pressedAfterTheWelcomeIsSent() {
        assertEquals(Sent, none.stopPressed(alreadyStopped = false, reached = true).pressed)
    }

    @Test
    fun pressedWithNoLinkOrBeforeTheWelcomeIsOwed() {
        assertEquals(Owed, none.stopPressed(alreadyStopped = false, reached = false).pressed)
    }

    @Test
    fun pressedAgainWhileStoppedChangesNothing() {
        for (p in listOf(null, Sent, Confirmed, Owed)) for (reached in listOf(true, false)) {
            assertEquals(of(p), of(p).stopPressed(alreadyStopped = true, reached = reached))
        }
    }

    @Test
    fun pressedAgainAfterAskingForAResetCountsAnew() {
        for (p in listOf(null, Sent, Confirmed)) {
            assertEquals(of(Sent), of(p).resetSent().stopPressed(alreadyStopped = true, reached = true))
            assertEquals(of(Owed), of(p).resetSent().stopPressed(alreadyStopped = true, reached = false))
        }
    }

    @Test
    fun aMatchingStateConfirmsOnlyASentStop() {
        assertEquals(Confirmed, of(Sent).estopConfirmed().pressed)
        assertEquals(Owed, of(Owed).estopConfirmed().pressed)
        assertNull(of(null).estopConfirmed().pressed)
    }

    @Test
    fun aStateFromBeforeTheEstopCannotConfirm() {
        assertFalse(confirmsEstop(estop = true, stateSeq = 41, estopSeq = 42))
        assertTrue(confirmsEstop(estop = true, stateSeq = 42, estopSeq = 42))
        assertTrue(confirmsEstop(estop = true, stateSeq = 43, estopSeq = 42))
        assertFalse(confirmsEstop(estop = false, stateSeq = 43, estopSeq = 42))
        assertFalse(confirmsEstop(estop = true, stateSeq = 43, estopSeq = null))   // 這條連線沒送過 estop
        assertFalse(confirmsEstop(estop = true, stateSeq = -1, estopSeq = 1))      // state 沒有 seq
    }

    @Test
    fun askingForAResetMakesItOnlySentAndNothingConfirmsItAfterThat() {
        val asked = of(Confirmed).resetSent()
        assertEquals(Sent, asked.pressed)
        assertEquals(asked, asked.estopConfirmed())
        // 再按一次 STOP 就又能確認
        assertEquals(Confirmed, asked.stopPressed(alreadyStopped = true, reached = true).estopConfirmed().pressed)
    }

    @Test
    fun losingTheLinkOwesASentStopOnly() {
        assertEquals(Owed, of(Sent).linkGone().pressed)
        assertEquals(Confirmed, of(Confirmed).linkGone().pressed)
        assertEquals(Owed, of(Owed).linkGone().pressed)
        assertNull(of(null).linkGone().pressed)
        assertEquals(of(Owed), of(Confirmed).resetSent().linkGone())   // 要求過重置的也沒人確認過
    }

    @Test
    fun theNextWelcomeSendsItAgain() {
        for (p in listOf(Sent, Confirmed, Owed)) assertEquals(Sent, of(p).estopSentAtWelcome().pressed)
        assertNull(of(null).estopSentAtWelcome().pressed)   // server 自己的急停：照送 estop，但不是手機按的
        assertEquals(Confirmed, of(Owed).estopSentAtWelcome().estopConfirmed().pressed)
    }

    @Test
    fun releasingClearsIt() {
        for (p in listOf(null, Sent, Confirmed, Owed)) assertEquals(none, of(p).resetSent().released())
    }

    @Test
    fun onlyAnOwedStopHidesStopped() {
        for (p in listOf(null, Sent, Confirmed)) assertTrue(showsStopped(eStopped = true, of(p)))
        assertFalse(showsStopped(eStopped = true, of(Owed)))
        assertFalse(showsStopped(eStopped = false, none))
    }

    @Test
    fun anOwedStopShowsTheLinkAndLeadsWhereTheLinkDoes() {
        fun word(p: PressedStop?, status: LinkStatus, lost: Boolean = false) = screenStateOf(
            eStopped = showsStopped(true, of(p)), status = status, address = "", holding = false,
            holdKey = null, resetting = false, connectionLost = lost
        ).word
        assertEquals("Not connected", word(Owed, LinkStatus.Disconnected))
        assertEquals("Link lost", word(Owed, LinkStatus.Disconnected, lost = true))
        assertEquals("Connecting", word(Owed, LinkStatus.Connecting))
        for (p in listOf(null, Sent, Confirmed)) for (status in LinkStatus.entries) assertEquals("STOPPED", word(p, status))

        fun tap(lost: Boolean) = stateTapOf(showsStopped(true, of(Owed)), LinkStatus.Disconnected, lost)
        assertEquals(StateTap.ConnectPage, tap(lost = false))
        assertEquals(StateTap.Settings, tap(lost = true))
    }

    @Test
    fun connectPageNote() {
        assertNull(practiceBlockedNote(eStopped = false, none))
        assertEquals(
            "Not while a STOP is waiting to reach the robot. Connect, then release the stop or reset.",
            practiceBlockedNote(eStopped = true, of(Owed))
        )
        for (p in listOf(null, Sent, Confirmed)) assertEquals(
            "Not while the robot is stopped. Release the stop or reset first.",
            practiceBlockedNote(eStopped = true, of(p))
        )
    }
}
