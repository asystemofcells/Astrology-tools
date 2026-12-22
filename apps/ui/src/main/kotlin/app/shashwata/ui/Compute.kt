package app.shashwata.ui

import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext

/** One lane for the calculations: the ephemeris fills its tables as it goes, so two threads must not run it at once. */
object Calc { @OptIn(ExperimentalCoroutinesApi::class) val lane = Dispatchers.Default.limitedParallelism(1) }

/** True in the picture tests, which draw a few frames and cannot wait for another thread. */
val LocalInline = staticCompositionLocalOf { false }

/**
 * Runs [block] away from the screen's thread, so a year of dates or the first search never freezes the app. Null until the first answer;
 * when a key changes the previous answer stays until the new one is ready.
 */
@Composable fun <T : Any> computed(vararg keys: Any?, block: () -> T): T? {
    if (LocalInline.current) return remember(*keys) { block() }
    var out by remember { mutableStateOf<T?>(null) }
    LaunchedEffect(*keys) { out = withContext(Calc.lane) { block() } }
    return out
}

/** What the system's Back does inside a screen. The phone app plugs Android's own handler in here; the desktop has no such button. */
val LocalBack = staticCompositionLocalOf<@Composable (Boolean, () -> Unit) -> Unit> { { _, _ -> } }
@Composable fun OnBack(enabled: Boolean, action: () -> Unit) = LocalBack.current(enabled, action)
