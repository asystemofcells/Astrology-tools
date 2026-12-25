package app.shashwata.workbench.android

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.shashwata.shared.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

private val ctx: Context get() = ApplicationProvider.getApplicationContext()
private fun clean() { ctx.filesDir.listFiles()?.forEach { if (it.isFile) it.delete() }; ctx.getSharedPreferences("shashwata", Context.MODE_PRIVATE).edit().clear().commit() }

/** From an empty phone to a chart, a dasha and a locked file, with the phone's own cryptography and disk. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class WorkbenchOnAPhoneTest {
    private val ui = createAndroidComposeRule<MainActivity>()
    @get:Rule val order: RuleChain = RuleChain.outerRule(object : ExternalResource() { override fun before() = clean(); override fun after() = clean() }).around(ui)
    private fun see(text: String) = ui.waitUntilAtLeastOneExists(hasText(text, substring = true), 60_000)
    private fun type(label: String, v: String) { ui.onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextReplacement(v) }
    private fun press(t: String) { ui.onAllNodes(hasText(t) and hasClickAction()).onFirst().let { runCatching { it.performScrollTo() }; it.performClick() } }

    @Test fun fromTheFirstPasswordToADasha() {
        see("Password again"); type("Password", "long enough"); type("Password again", "long enough"); press("Create"); see("New client")
        press("New client"); see("How sure"); type("Name", "Ananya"); type("Day", "17"); type("Month", "5"); type("Year", "1990"); press("Exact"); type("Hour (0 to 23)", "6"); type("Minute", "30"); press("Save and open"); see("Birth chart (D1)")
        press("Dasha"); see("running now"); ui.activityRule.scenario.recreate(); see("running now")           // a rotation keeps the charts open
        val raw = ctx.filesDir.listFiles()!!.first { it.name == "charts.shv" }.readBytes(); assertEquals("SHV1", String(raw, 0, 4)); assertFalse("no name in the clear", String(raw, Charsets.ISO_8859_1).contains("Ananya"))
        assertEquals("Ananya", EncryptedVault(FolderDisk(ctx.filesDir), "charts.shv", "long enough").list().single().name)
        press("More"); see("About"); press("Lock"); see("Unlock"); type("Password", "not this one"); press("Unlock"); see("Wrong password"); type("Password", "long enough"); press("Unlock"); see("Ananya")
    }
    @Test fun itAsksForNoPermission() { val p = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions?.toList().orEmpty(); assertTrue(p.toString(), p.none { it.startsWith("android.permission.") }) }
}
