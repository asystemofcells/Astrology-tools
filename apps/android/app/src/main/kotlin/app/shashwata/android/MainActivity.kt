package app.shashwata.android

import android.Manifest
import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.AndroidViewModel
import app.shashwata.shared.*
import app.shashwata.ui.*
import kotlinx.coroutines.delay

/** Keeps the app's state through a rotation. */
class AppModel(app: Application) : AndroidViewModel(app) {
    val state = MobileState(AndroidStore(app), Lang.of(app.resources.configuration.locales[0].language))
}

/**
 * The free Panchang app. The screens are the shared ones in apps/ui (MobileApp); this file is the phone's side of them: system bars, Back,
 * the 12 or 24 hour clock, the notification permission, opening WhatsApp, and planning the reminders again when something changes.
 */
class MainActivity : ComponentActivity(), MobileHost {
    private val model: AppModel by viewModels()
    override var notificationsOn by mutableStateOf(true)
        private set
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsOn = Notifications.allowed(this) }
    override val version: String by lazy { packageManager.getPackageInfo(packageName, 0).versionName ?: "" }

    @OptIn(ExperimentalTextApi::class)
    private val faces by lazy { Faces(
        FontFamily(Font("newsreader.ttf", assets, FontWeight.Normal), Font("newsreader.ttf", assets, FontWeight.Medium)),
        FontFamily(Font("hanken_grotesk.ttf", assets, FontWeight.Normal), Font("hanken_grotesk.ttf", assets, FontWeight.Medium), Font("hanken_grotesk.ttf", assets, FontWeight.Bold))) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val s = model.state
        if (savedInstanceState == null) { openFrom(intent); replan() }
        setContent {
            val dark = isDark(s.theme)
            LaunchedEffect(dark) { val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }; enableEdgeToEdge(bars, bars) }
            LaunchedEffect(Unit) { while (true) { s.now = System.currentTimeMillis(); delay(30_000) } }
            CompositionLocalProvider(LocalClock24 provides DateFormat.is24HourFormat(this), LocalBack provides { on, back -> BackHandler(on, back) }) {
                ShashwataTheme(dark, faces) { MobileApp(s, this, Modifier.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)), Modifier.imePadding()) }
            }
        }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); openFrom(intent) }
    override fun onResume() { super.onResume(); notificationsOn = Notifications.allowed(this); model.state.now = System.currentTimeMillis() }
    private fun openFrom(i: Intent?) { i?.getStringExtra(Notifications.KEY)?.let { if (model.state.setupDone) model.state.openReminder(it) } }

    override fun askForNotifications() {
        Notifications.ensureChannel(this, model.state.lang)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    override fun openNotificationSettings() { start(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) }
    override fun open(url: String): Boolean = start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    override fun replan() = Notifications.replanSoon(this)
    private fun start(i: Intent): Boolean = try { startActivity(i); true } catch (e: ActivityNotFoundException) { false }
}
