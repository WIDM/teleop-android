package widm.teleop.app

import androidx.compose.runtime.saveable.Saver

/**
 * 連線中斷（Figma S1a、O14）要記的兩件事。純資料、純函式，方便寫單元測試。
 *
 * 只有「真的斷掉」（TeleopLink.onLost）會呼叫 [lost]；自己關的（App 進背景、Connect 換 server、Disconnect）不會。
 */
data class LinkLoss(
    /** 本來連著、後來斷了，之後還沒連上：連線頁有紅字（S1a），操作畫面是 Link lost（O14）。 */
    val connectionLost: Boolean = false,
    /** 操作畫面是從連線頁回來的：這時斷線不跳頁（Figma 說明頁；iOS 的 route p5）。 */
    val openedFromConnect: Boolean = false
) {
    /** 斷掉了。還沒連上就斷不算中斷（那是 S1，見 ConnectAttempt）。 */
    fun lost(wasConnected: Boolean): LinkLoss = if (wasConnected) copy(connectionLost = true) else this

    fun connected(): LinkLoss = copy(connectionLost = false)

    /** App 離開前景：回來時絕對不能看到 S1a，所以清掉。 */
    fun leftForeground(): LinkLoss = copy(connectionLost = false)

    /** 設定頁的 Disconnect：自己關的，不帶中斷紅字。 */
    fun disconnected(): LinkLoss = copy(connectionLost = false)

    /** 從連線頁回操作畫面：Back、返回手勢、連上。按 STOP 離開不算（iOS 到 s4）。 */
    fun returnedFromConnect(): LinkLoss = copy(openedFromConnect = true)

    /** 用別的方式回到操作畫面：設定頁的 Done、Release 解除急停、急停中的重置解除急停（iOS 都回到 p4）。 */
    fun returnedAnotherWay(): LinkLoss = copy(openedFromConnect = false)

    /** 這次斷掉要不要跳到連線頁（S1a）。急停時不換畫面；server 急停看斷線前的最後一個 state。 */
    fun jumpsToConnect(wasConnected: Boolean, phoneStopped: Boolean, serverStopped: Boolean): Boolean =
        wasConnected && !phoneStopped && !serverStopped && !openedFromConnect

    companion object {
        /** 轉螢幕時只留 openedFromConnect；connectionLost 離開前景就清掉了。 */
        val Saver: Saver<LinkLoss, Boolean> =
            Saver(save = { it.openedFromConnect }, restore = { LinkLoss(openedFromConnect = it) })
    }
}

/** 點操作畫面的狀態文字去哪裡。 */
enum class StateTap { None, ConnectPage, Settings, Panel }

fun stateTapOf(eStopped: Boolean, status: LinkStatus, connectionLost: Boolean): StateTap = when {
    // 急停：連著時不能點；沒連線時打開設定頁，才有辦法重新連線（G3）
    eStopped -> if (status == LinkStatus.Disconnected) StateTap.Settings else StateTap.None
    status == LinkStatus.Disconnected -> if (connectionLost) StateTap.Settings else StateTap.ConnectPage   // G2、F1
    else -> StateTap.Panel
}
