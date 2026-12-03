package widm.teleop.app

/**
 * 連線頁的「連不上」（Figma S1）：要不要把位址欄變橘、顯示 Could not connect to that address.
 *
 * 照 iOS（`AppModel.connect`、`TeleopSession` 的 `linkUp`／`linkLost`）：
 * - 按 Connect 時位址讀不懂 → 馬上出錯。
 * - 按 Connect、位址讀得懂 → 錯誤先清掉，開始這一次嘗試。
 * - 這次嘗試還沒連上就斷了（`TeleopLink.onLost(wasConnected = false)`）→ 出錯。自己關的不算。
 * - 連上（不管是哪一次連線）→ 清掉。
 * - 使用者改位址欄的字 → **不清**（iOS 沒有清）。
 *
 * 跟 iOS 的一個差別（Thomas 的規則：只有在連線頁按 Connect 的失敗才算）：iOS 是「人在連線頁時任何一次失敗」，
 * 這裡只看「從連線頁按 Connect 開始的那一次」。離開連線頁或 App 離開前景，就不再等它的結果（[stopWaiting]）。
 * 所以 App 打開時、回前景時的自動連失敗，都不會顯示這個錯誤。
 *
 * 純資料、純函式，方便寫單元測試。
 */
data class ConnectAttempt(
    /** 從連線頁按 Connect 開始的嘗試還在等結果。 */
    val pending: Boolean = false,
    /** 連線頁要顯示 S1 的錯誤。 */
    val error: Boolean = false
) {
    /** 按了 Connect。[accepted]：位址讀得懂，真的開始連了。 */
    fun pressedConnect(accepted: Boolean): ConnectAttempt =
        if (accepted) ConnectAttempt(pending = true, error = false) else ConnectAttempt(pending = false, error = true)

    /** 連上了（不管是哪一次連線）：清掉。 */
    fun connected(): ConnectAttempt = ConnectAttempt()

    /** 斷掉了。連上後才斷的是 S1a（LinkLoss），不是這個錯誤。 */
    fun lost(wasConnected: Boolean): ConnectAttempt = when {
        wasConnected -> connected()
        pending -> ConnectAttempt(pending = false, error = true)
        else -> this
    }

    /** 離開連線頁（Back、返回手勢、STOP、連上）或 App 離開前景：不再等這次嘗試；已經顯示的錯誤留著（iOS 一樣）。 */
    fun stopWaiting(): ConnectAttempt = copy(pending = false)
}
