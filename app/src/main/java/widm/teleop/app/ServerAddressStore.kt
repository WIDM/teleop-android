package widm.teleop.app

import android.content.Context
import android.content.SharedPreferences
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * 連線頁的 server 位址：存在手機上，下次打開 App 還在，而且一打開就用它連（iOS 存在 UserDefaults 的 serverAddress）。
 * 存的是使用者打的樣子（例如 `10.0.2.2:8766`），沒有 `ws://`。
 */
class ServerAddressStore(private val prefs: StringPref) {
    /** 沒存過就是空字串（連線頁顯示灰色提示 192.168.0.10:8765，App 打開時不自動連）。 */
    fun load(): String = prefs.read() ?: ""

    fun save(address: String) = prefs.write(address.trim())

    companion object {
        fun forContext(context: Context): ServerAddressStore =
            ServerAddressStore(SharedPrefsString.of(context, "serverAddress"))   // 跟 iOS UserDefaults 的 key 同名
    }
}

/** 設定頁的左右手：存在手機上，下次打開還在（iOS 存在 UserDefaults 的 hand，值是 "left"／"right"）。 */
class HandStore(private val prefs: StringPref) {
    /** 沒存過、或存了看不懂的值，都是右手（iOS 一樣）。 */
    fun load(): Hand = if (prefs.read() == "left") Hand.Left else Hand.Right

    fun save(hand: Hand) = prefs.write(if (hand == Hand.Left) "left" else "right")

    companion object {
        fun forContext(context: Context): HandStore = HandStore(SharedPrefsString.of(context, "hand"))
    }
}

/** 一個字串的存取。真的 App 用 SharedPreferences，單元測試用記憶體裡的。 */
interface StringPref {
    fun read(): String?
    fun write(value: String)
}

private class SharedPrefsString(private val prefs: SharedPreferences, private val key: String) : StringPref {
    override fun read(): String? = prefs.getString(key, null)
    override fun write(value: String) = prefs.edit().putString(key, value).apply()

    companion object {
        private const val FILE = "teleop"

        fun of(context: Context, key: String) =
            SharedPrefsString(context.getSharedPreferences(FILE, Context.MODE_PRIVATE), key)
    }
}

/**
 * 把使用者打的位址變成 WebSocket 網址；讀不懂就回 null（連線頁不能因為打錯字就讓 App 當掉：
 * OkHttp 的 Request.Builder().url() 遇到壞網址會丟例外）。
 *
 * 接受 `host:port`、`host`，前面有沒有 `ws://` 都可以；前後空白會去掉。其他的（路徑、http:// 等）都不收。
 */
fun serverUrlOf(address: String): String? {
    val text = address.trim().removePrefix("ws://")
    // 只接受「主機」或「主機:port」：有空白、/、?、@、# 的都不收（例如打成 http://… 或貼了一整段網址）
    if (text.isEmpty() || text.any { it.isWhitespace() || it in "/?@#" }) return null
    // 借 HTTP 網址的規則檢查主機和 port（ws 跟 http 的格式一樣）
    val parsed = "http://$text".toHttpUrlOrNull() ?: return null
    if (parsed.host.isEmpty()) return null
    return "ws://$text"
}

/**
 * App 打開或回前景時要自動連的位址；null 就不連。
 * 沒存過位址不連（F5）；使用者在設定頁按了 Disconnect 也不連，直到他自己再按 Connect。
 */
fun autoConnectAddress(saved: String, userDisconnected: Boolean): String? =
    if (saved.isEmpty() || userDisconnected) null else saved

/**
 * 收到 server 的 welcome 之後，第一件事要送的訊息（PROTOCOL「The emergency stop」）：
 * 手機在急停狀態時先送 `estop`，因為新的 server（或重新啟動過的 server）不知道有急停。
 * 連線頁換 server、App 回前景重連都算。
 */
fun firstMessagesAfterWelcome(phoneStopped: Boolean): List<String> =
    if (phoneStopped) listOf("estop") else emptyList()
