package app.shashwata.android

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import app.shashwata.device.*
import app.shashwata.shared.*
import app.shashwata.ui.*
import kotlinx.coroutines.delay

/** Keeps the app's state through a rotation. */
class AppModel(app: Application) : AndroidViewModel(app) { val state = MobileState(AndroidStore(app), phoneLang(app)) }

/** The free Panchang app. The screens are the shared ones in apps/ui (MobileApp); this file adds the notification permission, reminders and the widget. */
class MainActivity : AppActivity() {
    private val model: AppModel by viewModels()
    override val lang get() = model.state.lang
    override var notificationsOn by mutableStateOf(true)
        private set
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsOn = Notifications.allowed(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val s = model.state
        if (savedInstanceState == null) openFrom(intent) else if (s.tab == "today" && s.stack.isEmpty()) savedInstanceState.getString("tab")?.let { s.tab = it }      // the system had ended the app meanwhile
        setContent {
            LaunchedEffect(Unit) { delay(2_500); replan() }                         // after the first screen is drawn, so opening stays quick
            LaunchedEffect(Unit) { while (true) { s.now = System.currentTimeMillis(); delay(30_000) } }
            Frame(s.theme) { insets, typing -> MobileApp(s, this, insets, typing) }
        }
    }
    override fun onSaveInstanceState(out: Bundle) { super.onSaveInstanceState(out); out.putString("tab", model.state.tab) }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); openFrom(intent) }
    override fun onStart() { super.onStart(); model.state.returning() }
    override fun onStop() { if (!isChangingConfigurations) model.state.leaving(); super.onStop() }
    override fun onResume() { super.onResume(); notificationsOn = Notifications.allowed(this) }
    private fun openFrom(i: Intent?) { i?.getStringExtra(Notifications.KEY)?.let { if (model.state.setupDone) model.state.openReminder(it) } }

    override fun askForNotifications() {
        Notifications.ensureChannel(this, model.state.lang)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    override fun openNotificationSettings() { start(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) }
    override fun replan() = Notifications.replanSoon(this)
}
