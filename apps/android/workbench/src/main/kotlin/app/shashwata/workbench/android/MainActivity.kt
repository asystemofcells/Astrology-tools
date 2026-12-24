package app.shashwata.workbench.android

import android.app.Application
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.AndroidViewModel
import app.shashwata.device.*
import app.shashwata.shared.FolderDisk
import app.shashwata.ui.*
import kotlinx.coroutines.delay

/** Keeps the open charts through a rotation. When the system ends the app they are gone from memory and the password is asked for again. */
class WbModel(app: Application) : AndroidViewModel(app) { val state = WbState(FolderDisk(app.filesDir), AndroidStore(app), phoneLang(app)) }

/** The Jyotish Workbench on a phone or tablet: the same screens as on a computer (apps/ui, WorkbenchApp) and the same encrypted chart file. */
class MainActivity : AppActivity() {
    private val model: WbModel by viewModels()
    override val lang get() = model.state.lang
    override val canRemind get() = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)          // no client's chart in the list of recent apps
        val s = model.state
        setContent {
            LaunchedEffect(Unit) { while (true) { s.now = System.currentTimeMillis(); lockIfIdle(); delay(20_000) } }
            Frame(s.theme) { insets, typing -> WorkbenchApp(s, this, insets, typing) }
        }
    }
    override fun onStart() { super.onStart(); lockIfIdle() }
    override fun dispatchTouchEvent(e: MotionEvent): Boolean { model.state.used = System.currentTimeMillis(); return super.dispatchTouchEvent(e) }
    override fun onUserInteraction() { super.onUserInteraction(); model.state.used = System.currentTimeMillis() }
    private fun lockIfIdle() { val s = model.state; if (s.vault != null && System.currentTimeMillis() - s.used > IDLE) s.lock() }
    companion object { const val IDLE = 15 * 60_000L }
}
