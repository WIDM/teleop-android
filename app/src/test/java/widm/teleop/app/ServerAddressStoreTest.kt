package widm.teleop.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerAddressStoreTest {

    /** 記憶體裡的 SharedPreferences 替身。 */
    private class MemoryPrefs(var value: String? = null) : AddressPrefs {
        override fun read() = value
        override fun write(value: String) { this.value = value }
    }

    @Test
    fun emptyUntilSaved() {
        val prefs = MemoryPrefs()
        val store = ServerAddressStore(prefs)
        assertEquals("", store.load())               // F5：沒存過就是空的
        store.save("  10.0.2.2:8766 ")
        assertEquals("10.0.2.2:8766", prefs.value)   // 前後空白去掉
        assertEquals("10.0.2.2:8766", ServerAddressStore(prefs).load())   // 下次打開（新的 store）還在
    }

    @Test
    fun goodAddressesBecomeWebSocketUrls() {
        assertEquals("ws://10.0.2.2:8766", serverUrlOf("10.0.2.2:8766"))
        assertEquals("ws://192.168.0.10:8765", serverUrlOf(" 192.168.0.10:8765 "))
        assertEquals("ws://10.0.2.2:8766", serverUrlOf("ws://10.0.2.2:8766"))
        assertEquals("ws://lab-pc.local:8765", serverUrlOf("lab-pc.local:8765"))
        assertEquals("ws://10.0.2.2", serverUrlOf("10.0.2.2"))
    }

    @Test
    fun unreadableAddressesAreRefusedNotThrown() {
        for (bad in listOf("", "   ", "10.0.2.2:99999", "10.0.2.2:abc", "10.0.2 .2:8766", "http://", "http://10.0.2.2:8766", "10.0.2.2:8766/x", ":8766", "a b")) {
            assertNull("\"$bad\" should be refused", serverUrlOf(bad))
        }
    }

    @Test
    fun estopGoesFirstAfterWelcomeOnlyWhileStopped() {
        assertEquals(listOf("estop"), firstMessagesAfterWelcome(phoneStopped = true))
        assertEquals(emptyList<String>(), firstMessagesAfterWelcome(phoneStopped = false))
    }

    @Test
    fun autoConnectsToTheSavedAddressUnlessTheUserDisconnected() {
        assertEquals("10.0.2.2:8766", autoConnectAddress("10.0.2.2:8766", userDisconnected = false))
        assertNull(autoConnectAddress("10.0.2.2:8766", userDisconnected = true))
        assertNull(autoConnectAddress("", userDisconnected = false))   // F5
    }
}
