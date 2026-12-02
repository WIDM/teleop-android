package widm.teleop.app

import androidx.compose.runtime.saveable.Saver

/** 手機上按的 STOP 現在到哪裡了（iOS AppModel 的 PressedStop，PROTOCOL「The emergency stop」）。 */
enum class PressedStop {
    /** estop 送到一條已經收到 welcome 的連線，server 還沒確認。 */
    Sent,
    /** 收到 server 讀到那個 estop 之後寫的 state，說 estop: true。 */
    Confirmed,
    /** 沒有到任何 server：機器人沒有停。下一次 welcome 後第一件事送 estop。 */
    Owed
}

/**
 * 這次急停裡，手機按的 STOP 送到了沒有。純資料、純函式，方便寫單元測試。
 * 只決定「畫面要不要顯示 STOPPED」；按鍵擋不擋看的是 eStopped，跟這裡無關。
 */
data class StopDelivery(
    /** null：沒急停，或急停是 server 自己來的（不是手機按的）。 */
    val pressed: PressedStop? = null,
    /** 這條連線上，從急停要求過重置：server 一讀到就解除急停（就算之後拒絕），所以之後的 state 都不能確認。 */
    val resetAsked: Boolean = false
) {
    val owed: Boolean get() = pressed == PressedStop.Owed

    /**
     * 按了 STOP（estop 每次都照送）。[alreadyStopped]：按之前就是急停。[reached]：送到收過 welcome 的連線。
     * 已經急停時再按不改，除非要求過重置：server 的急停可能已經解除，這一下要重新算。
     */
    fun stopPressed(alreadyStopped: Boolean, reached: Boolean): StopDelivery = when {
        !alreadyStopped || resetAsked ->
            StopDelivery(if (reached) PressedStop.Sent else PressedStop.Owed, resetAsked = false)
        else -> this
    }

    /** 收到能確認的 state（estop: true，而且 seq 不小於那個 estop 的 seq，見 [confirmsEstop]）。 */
    fun estopConfirmed(): StopDelivery =
        if (pressed == PressedStop.Sent && !resetAsked) copy(pressed = PressedStop.Confirmed) else this

    /** 從急停送出 reset_scene。 */
    fun resetSent(): StopDelivery =
        StopDelivery(if (pressed == PressedStop.Confirmed) PressedStop.Sent else pressed, resetAsked = true)

    /** 連線沒了（斷掉或自己關）。重置的回覆也不會在下一條連線上來。 */
    fun linkGone(): StopDelivery =
        StopDelivery(if (pressed == PressedStop.Sent) PressedStop.Owed else pressed, resetAsked = false)

    /** welcome 後先送了 estop（F4）：這個 server 還沒確認。server 自己的急停不變。 */
    fun estopSentAtWelcome(): StopDelivery = if (pressed != null) copy(pressed = PressedStop.Sent) else this

    /** 急停解除了。 */
    fun released(): StopDelivery = StopDelivery()

    companion object {
        /** 還原時原本的連線一定不在了，所以照 [linkGone] 算。 */
        val Saver: Saver<StopDelivery, String> = Saver(
            save = { it.pressed?.name ?: "" },
            restore = { name -> StopDelivery(PressedStop.entries.firstOrNull { it.name == name }).linkGone() }
        )
    }
}

/** 畫面要不要顯示 STOPPED：急停中，而且不是還沒送到。按鍵、跳頁、F4 看的是 eStopped，不是這個。 */
fun showsStopped(eStopped: Boolean, delivery: StopDelivery): Boolean = eStopped && !delivery.owed

/**
 * 這個 state 能不能確認 STOP。[stateSeq] 是 server 寫它的時候在這條連線上讀到的最新 seq，
 * 比 [estopSeq] 小就是按 STOP 之前寫的。[estopSeq] 是 null：這條連線上還沒送過 estop。
 */
fun confirmsEstop(estop: Boolean, stateSeq: Long, estopSeq: Long?): Boolean =
    estop && estopSeq != null && stateSeq >= estopSeq

/** 連線頁 Practice 下面那行（S1c；已經送到或 server 急停時照 iOS）。null：不顯示。 */
fun practiceBlockedNote(eStopped: Boolean, delivery: StopDelivery): String? = when {
    !eStopped -> null
    delivery.owed -> "Not while a STOP is waiting to reach the robot. Connect, then release the stop or reset."
    else -> "Not while the robot is stopped. Release the stop or reset first."
}
