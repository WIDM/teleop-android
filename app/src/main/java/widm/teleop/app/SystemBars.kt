package widm.teleop.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * 這個畫面在的時候，狀態列（和導覽列）的圖示用深色，給淺色的頁面用（連線頁、設定頁）；離開時恢復原本的樣子。
 * App 平常是白色圖示（MainActivity 的 SystemBarStyle.dark），因為操作畫面的頂部列是深色。
 */
@Composable
fun LightSystemBars(statusBar: Boolean, navigationBar: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, statusBar, navigationBar) {
        // 找不到 Activity（例如 Android Studio 的預覽）就什麼都不做
        val window = view.context.findActivity()?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        val oldStatus = controller.isAppearanceLightStatusBars
        val oldNavigation = controller.isAppearanceLightNavigationBars
        if (statusBar) controller.isAppearanceLightStatusBars = true
        if (navigationBar) controller.isAppearanceLightNavigationBars = true
        onDispose {
            controller.isAppearanceLightStatusBars = oldStatus
            controller.isAppearanceLightNavigationBars = oldNavigation
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
