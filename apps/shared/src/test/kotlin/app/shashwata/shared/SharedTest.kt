package app.shashwata.shared

import app.shashwata.engine.*
import kotlinx.serialization.json.*
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import kotlin.test.*

private val repo = File(System.getProperty("repo.dir"))

class SearchParityTest {
    @Test fun vectorsMatchThePythonIndex() {
        val idx = Json.parseToJsonElement(File(repo, "content/index.json").readText()).jsonObject
        val items = idx["items"]!!.jsonArray; var n = 0
        for (it in items) { val o = it.jsonObject; val v = o["v"]!!.jsonArray.map { x -> x.jsonPrimitive.int.toByte() }.toByteArray()
            val mine = Search.vector(o["kind"]!!.jsonPrimitive.content, o["id"]!!.jsonPrimitive.content)
            assertContentEquals(v, mine, "vector differs for ${o["id"]}"); n++ }
        println("search parity: $n vectors identical to content/index.json")
    }
    @Test fun aliasesMatchThePythonIndex() {
        val idx = Json.parseToJsonElement(File(repo, "content/index.json").readText()).jsonObject["aliases"]!!.jsonObject
        assertEquals(idx.keys, Search.aliases.keys)
        for ((k, v) in idx) assertEquals(v.jsonArray.map { it.jsonObject["kind"]!!.jsonPrimitive.content to it.jsonObject["id"]!!.jsonPrimitive.content }.toSet(), Search.aliases[k]!!.toSet(), k)
    }
    @Test fun findsAcrossScripts() {
        assertTrue(Search.search("ekadashi", Lang.En).any { it.id.contains("ekadashi") })
        assertTrue(Search.search("तिथि", Lang.Hi).any { it.id == "tithi" })
        assertTrue(Search.search("", Lang.En).isEmpty())
    }
}

class WhatsappTest {
    @Test fun messageBeginsViaTheApp() {
        assertTrue(Whatsapp.message().startsWith("Via the app"))
        assertTrue(Whatsapp.message("my question").startsWith("Via the app"))
        val u = Whatsapp.url("hello there"); assertTrue(u.startsWith("https://wa.me/$WHATSAPP_NUMBER?text=Via%20the%20app"), u)
    }
}

class StoreTest {
    @Test fun ticksAreLocalPerDate() {
        val c = Checklists(MemoryStore()); c.set("diwali", "2026-11-08", 2, true); c.set("diwali", "2026-11-08", 0, true)
        assertEquals(setOf(0, 2), c.ticked("diwali", "2026-11-08")); assertTrue(c.ticked("diwali", "2027-10-29").isEmpty())
        c.set("diwali", "2026-11-08", 0, false); assertEquals(setOf(2), c.ticked("diwali", "2026-11-08"))
    }
    @Test fun fileStoreSurvivesRestart() {
        val f = File.createTempFile("kvstore", ".json"); FileStore(f).put("a", "b"); assertEquals("b", FileStore(f).get("a")); f.delete()
    }
    @Test fun peopleRoundTrip() {
        val p = People(MemoryStore()); p.add(Person("1", "A", "death", 2001, 3, 4, 5, 6, "delhi")); assertEquals(1, p.all().size); p.remove("1"); assertEquals(0, p.all().size)
    }
}

class LicenceTest {
    private val kp = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
    private val pub = Base64.getEncoder().encodeToString(kp.public.encoded)
    private fun file(l: Licence, tamper: Boolean = false): String {
        val sig = Signature.getInstance("Ed25519").run { initSign(kp.private); update(Licensing.message(l).toByteArray()); sign() }
        val holder = if (tamper) "someone else" else l.holder
        return buildJsonObject { put("v", 1); put("product", l.product); put("holder", holder); put("issued", l.issued); put("expires", l.expires); put("sig", Base64.getEncoder().encodeToString(sig)) }.toString()
    }
    @Test fun validLicencePasses() { assertIs<LicenceStatus.Licensed>(Licensing.verify(file(Licence("workbench", "A", "2026-01-01", "")), pub, "workbench", "2026-06-01")) }
    @Test fun bundleCoversEveryProduct() { assertIs<LicenceStatus.Licensed>(Licensing.verify(file(Licence("bundle", "A", "2026-01-01", "")), pub, "panchang", "2026-06-01")) }
    @Test fun tamperedFails() { assertIs<LicenceStatus.Invalid>(Licensing.verify(file(Licence("workbench", "A", "2026-01-01", ""), tamper = true), pub, "workbench", "2026-06-01")) }
    @Test fun wrongProductFails() { assertIs<LicenceStatus.Invalid>(Licensing.verify(file(Licence("panchang", "A", "2026-01-01", "")), pub, "workbench", "2026-06-01")) }
    @Test fun expiredFails() { assertIs<LicenceStatus.Invalid>(Licensing.verify(file(Licence("workbench", "A", "2026-01-01", "2026-03-01")), pub, "workbench", "2026-06-01")) }
    @Test fun otherKeyFails() {
        val other = Base64.getEncoder().encodeToString(KeyPairGenerator.getInstance("Ed25519").generateKeyPair().public.encoded)
        assertIs<LicenceStatus.Invalid>(Licensing.verify(file(Licence("workbench", "A", "2026-01-01", "")), other, "workbench", "2026-06-01"))
    }
    @Test fun emptyShippedKeyRejectsEverything() { assertIs<LicenceStatus.Invalid>(Licensing.verify(file(Licence("workbench", "A", "2026-01-01", "")), Licensing.PUBLIC_KEY_BASE64, "workbench", "2026-06-01")) }
    @Test fun garbageIsInvalidNotACrash() { assertIs<LicenceStatus.Invalid>(Licensing.verify("hello", pub, "workbench", "2026-06-01")); assertIs<LicenceStatus.Invalid>(Licensing.verify("{}", pub, "workbench", "2026-06-01")) }
    @Test fun trialLastsFourteenDays() {
        val s = MemoryStore()
        assertEquals(LicenceStatus.Trial(14), Licensing.status(s, "workbench", pub, "2026-06-01"))
        assertEquals(LicenceStatus.Trial(1), Licensing.status(s, "workbench", pub, "2026-06-14"))
        assertEquals(LicenceStatus.TrialEnded, Licensing.status(s, "workbench", pub, "2026-06-15"))
        assertIs<LicenceStatus.Licensed>(Licensing.enter(s, file(Licence("workbench", "A", "2026-01-01", "")), "workbench", pub, "2026-06-20"))
        assertIs<LicenceStatus.Licensed>(Licensing.status(s, "workbench", pub, "2026-06-21"))
    }
    @Test fun invalidEntryIsNotStored() { val s = MemoryStore(); Licensing.enter(s, "nope", "workbench", pub, "2026-06-01"); assertNull(s.get("licence")) }
}

class VaultTest {
    private val rec = ChartRecord("1", "Test", 1990, 5, 17, 6, 30, 0, "Delhi", 28.61, 77.21, "Asia/Kolkata", notes = "n")
    @Test fun encryptsAndRoundTrips() {
        val f = File.createTempFile("vaultfile", ".shv"); f.delete()
        EncryptedVault(f, "correct horse".toCharArray()).put(rec)
        val raw = f.readBytes(); assertFalse(String(raw, Charsets.ISO_8859_1).contains("Test"), "name must not appear in plain text")
        assertEquals(listOf(rec), EncryptedVault(f, "correct horse".toCharArray()).list())
        assertFailsWith<EncryptedVault.WrongPassphrase> { EncryptedVault(f, "wrong".toCharArray()).unlock() }
        val v = EncryptedVault(f, "correct horse".toCharArray()); v.delete("1"); assertTrue(EncryptedVault(f, "correct horse".toCharArray()).list().isEmpty()); f.delete()
    }
    @Test fun importExportRoundTrip() {
        assertEquals(listOf(rec), ChartFormat.import(ChartFormat.export(listOf(rec))))
    }
    @Test fun badImportsSayWhy() {
        assertFailsWith<IllegalArgumentException> { ChartFormat.import("[]") }
        assertFailsWith<IllegalArgumentException> { ChartFormat.import("""{"format":"other","version":1,"charts":[]}""") }
        assertFailsWith<IllegalArgumentException> { ChartFormat.import("""{"format":"shashwata-charts","version":9,"charts":[]}""") }
        val e = assertFailsWith<IllegalArgumentException> { ChartFormat.import(ChartFormat.export(listOf(rec.copy(m = 13)))) }; assertTrue(e.message!!.contains("impossible"))
    }
    @Test fun documentedExampleParses() { val t = File(repo, "docs/methods/chart-format.example.json").readText(); assertTrue(ChartFormat.import(t).isNotEmpty()) }
}

class RemindersTest {
    private val delhi = Content.cities.first { it.id == "delhi" }
    @Test fun observanceRemindersAreInTheFutureOnly() {
        val f = Festivals(); val place = delhi.place()
        val from = place.midnight(2026, 1, 1); val to = place.midnight(2026, 12, 31)
        val obs = f.between(from, to, place)
        val now = place.midnight(2026, 6, 1).epochMillis
        val r = Reminders.forObservances(obs, place, Lang.En, 7, now)
        assertTrue(r.isNotEmpty()); assertTrue(r.all { it.atMillis > now }); assertEquals(r.size, r.map { it.key }.toSet().size)
        val diwali = obs.first { it.id == "diwali" }
        val d = r.first { it.key == "obs/diwali/${diwali.date}" }
        val (y, m, dd) = diwali.date.split('-').map { it.toInt() }
        assertEquals(LocalTime.resolve(place.tzId, y, m, dd, 7, 0).instant.epochMillis, d.atMillis)
    }
    @Test fun yearlyPersonRemindersFireEveAndDay() {
        val people = listOf(Person("p1", "Asha", "death", 2015, 9, 20, 10, 0, "delhi"))
        val r = Reminders.forPeople(people, Content.cities.associateBy { it.id }, 2027, Lang.En, 7, 0L)
        assertTrue(r.any { it.key.endsWith("/eve") }); assertTrue(r.any { it.key.endsWith("/day") })
        val day = r.first { it.key.endsWith("/day") }; val eve = r.first { it.key.endsWith("/eve") }
        assertEquals(86_400_000L, day.atMillis - eve.atMillis)
        assertTrue(r.all { it.key.contains("-") && it.key.contains("2027") })
    }
    @Test fun switchedOffPeopleGetNone() = assertTrue(Reminders.forPeople(listOf(Person("p", "A", "birth", 2000, 1, 1, 1, 1, "delhi", remind = false)), Content.cities.associateBy { it.id }, 2027, Lang.En, 7, 0L).isEmpty())
}

class PanelsTest {
    private val delhi = Content.cities.first { it.id == "delhi" }
    private val chart = Chart(LocalTime.resolve("Asia/Kolkata", 1990, 5, 17, 6, 30).instant, delhi.place())
    private val panels = ChartPanels(chart, Lang.En)
    @Test fun planetTableEqualsEngine() {
        val t = panels.planets()
        Graha.entries.forEachIndexed { i, g -> val p = chart[g]; val r = t.rows[i]
            assertEquals(Content.rashi(p.sign, Lang.En), r[1]); assertEquals(dms(p.degreeInSign), r[2]); assertEquals(chart.houseOf(g).toString(), r[5]); assertEquals(panels.dignityLabel(chart.dignity(g)), r[6]); assertTrue(Dignity.entries.all { Content.terms.containsKey("dignity_" + it.name.replace(Regex("([a-z])([A-Z])"), "$1_$2").lowercase()) }) }
    }
    @Test fun vargaEqualsEngine() { val (lag, s) = Vargas.chart(chart, 9); val t = panels.varga(9)
        assertEquals(Content.rashi(lag, Lang.En), t.rows[0][1]); Graha.entries.forEachIndexed { i, g -> assertEquals(Content.rashi(s.getValue(g), Lang.En), t.rows[i + 1][1]) } }
    @Test fun ashtakavargaEqualsEngine() { val r = Ashtakavarga.compute(chart); val t = panels.ashtakavarga()
        assertEquals(r.sarva.map { it.toString() }, t.rows.last().subList(1, 13)); assertEquals(337, r.sarva.sum()); assertEquals("337", t.rows.last().last())
        Graha.seven.forEachIndexed { i, g -> assertEquals(r.bhinna.getValue(g).map { it.toString() }, t.rows[i].subList(1, 13)) } }
    @Test fun shadbalaEqualsEngine() { val r = Shadbala().compute(chart); val t = panels.shadbala()
        Graha.seven.forEachIndexed { i, g -> assertEquals("%.2f".format(r.getValue(g).rupas), t.rows[i].last()) } }
    @Test fun dashaEqualsEngine() { val now = LocalTime.resolve("Asia/Kolkata", 2026, 12, 10, 12, 0).instant
        val run = Dashas.running(Dashas.vimshottari(chart.instant, chart[Graha.Moon].lon, 5), now); val t = panels.dashaPanel(now, 5)
        assertEquals(run.map { it.lord }, t.rows.map { it[1] }); assertEquals(5, run.size) }
    @Test fun kpAndLalKitabAndYogas() {
        val k = panels.kp(); Graha.entries.forEachIndexed { i, g -> assertEquals(Content.graha(Kp.lords(chart[g].lon).sub, Lang.En), k.rows[i][2]) }
        assertEquals(12, panels.lalKitab().rows.size); assertEquals(Yogas.present(chart).size, panels.yogas().rows.size)
    }
    @Test fun everyPanelHasATermAndAMethodPage() {
        for (p in panels.all(chart.instant)) {
            assertTrue(File(repo, "docs/methods/${p.method}.md").exists(), "method page for ${p.id}")
            assertTrue(Content.terms.containsKey(p.term) || Content.guide.any { it.id == p.term }, "explain entry for ${p.id}: ${p.term}")
        }
    }
    @Test fun occupantsPlaceEveryGrahaOnce() { val (_, m) = panels.occupants(); assertEquals(9, m.values.sumOf { it.size }); val (_, m9) = panels.occupants(9); assertEquals(9, m9.values.sumOf { it.size }) }
}

class LayoutTest {
    @Test fun twelveDistinctCellsPerStyle() {
        for (s in ChartLayout.Style.entries) { val f = ChartLayout.fill(s, 4, emptyMap()); assertEquals(12, f.size, s.name)
            assertEquals(12, f.map { it.cell.cx to it.cell.cy }.toSet().size, "$s cells overlap"); assertEquals(12, f.map { it.sign }.toSet().size)
            assertEquals(1, f.count { it.isLagna }); assertEquals(4, f.first { it.isLagna }.sign) }
        assertEquals(1, ChartLayout.fill(ChartLayout.Style.North, 4, emptyMap()).first { it.isLagna }.house)
        assertTrue(ChartLayout.north().all { it.cx in 0.0..1.0 && it.cy in 0.0..1.0 })
    }
}

class ReportTest {
    @Test fun defaultTextNeverPredictsDeathIllnessOrDisaster() {
        val texts = ArrayList<String>()
        for (l in Lang.entries) { listOf("report_about", "report_note").forEach { texts += Content.ui(it, l) }
            Content.terms.values.filter { it.category == "yoga" || it.id.startsWith("house_") }.forEach { texts += it.definition(l).text } }
        val bad = texts.flatMap { t -> Report.FORBIDDEN.filter { f -> Report.mentions(t, f) }.map { it to t.take(60) } }
        assertTrue(bad.isEmpty(), "forbidden wording in default templates: $bad")
        assertTrue(texts.size > 8)
    }
    @Test fun htmlIsBuiltInEveryLanguage() {
        val chart = Chart(LocalTime.resolve("Asia/Kolkata", 1990, 5, 17, 6, 30).instant, Content.cities.first { it.id == "delhi" }.place())
        val rec = ChartRecord("1", "Test", 1990, 5, 17, 6, 30, 0, "Delhi", 28.61, 77.21, "Asia/Kolkata")
        for (l in Lang.entries) { val doc = Report.build(rec, ChartPanels(chart, l), l, listOf("planets", "dasha"), chart.instant); val h = Report.html(doc)
            assertTrue(h.contains("lang=\"${l.code}\"")); assertTrue(h.contains(Brand.full(l))); assertTrue(h.contains("<table>")) }
    }
}

class AlmanacTest {
    private val alm = Almanac(Content.cities.first { it.id == "indore" }.place(), Lang.En)
    @Test fun theEkadashisOfAnExtraMonthKeepTheirOwnNames() {
        val e = alm.entries(2026, 5, 1, 75).filter { it.id.startsWith("ekadashi") }.map { it.date to it.label.substringAfter(" · ") }
        assertEquals(1, e.count { it.second == "Nirjala" }, "$e"); assertTrue(e.any { it.second == "Padmini" } && e.any { it.second == "Parama" }, "$e")
        val hi = Almanac(Content.city("indore").place(Lang.Hi), Lang.Hi).entries(2026, 1, 1, 364).filter { it.id.startsWith("ekadashi") }
        assertTrue(hi.isNotEmpty() && hi.none { r -> r.label.any { it in 'a'..'z' } }, "every Ekadashi has its Hindi name")
    }
    @Test fun nextThreeAreInOrderAndInTheFuture() {
        val n = alm.next(2026, 12, 10, 3); assertEquals(3, n.size); assertTrue(n.all { it.date >= "2026-12-10" }); assertEquals(n.sortedBy { it.date }, n)
    }
    @Test fun monthGridHasEveryDayAndMarksADiwali() {
        val nov = alm.month(2026, 11); assertEquals(30, nov.size); assertEquals((1..30).toList(), nov.map { it.d })
        assertTrue(nov.any { it.marks.any { m -> m.contains("Diwali") } }, "Diwali should fall in November 2026")
        assertEquals(31, alm.month(2026, 12).size); assertEquals(29, alm.month(2028, 2).size)
    }
    @Test fun yearListHasTheMainKinds() {
        val e = alm.entries(2026, 1, 1, 365); val kinds = e.map { it.kind }.toSet()
        assertTrue(kinds.containsAll(setOf("festival", "vrata", "sankranti", "pitru", "eclipse")), "$kinds")
        assertEquals(12, e.count { it.kind == "sankranti" })
    }
    @Test fun dayMatchesTheEngine() {
        val p = alm.day(2026, 12, 10); val direct = Panchang().compute(2026, 12, 10, alm.place); assertEquals(direct.tithi.num, p.tithi.num); assertEquals(direct.sunrise.epochMillis, p.sunrise.epochMillis)
    }
}

class LaunchAtLoginTest {
    @Test fun writesAndRemovesPerSystem() {
        val home = kotlin.io.path.createTempDirectory("home").toFile()
        for (os in listOf(LaunchAtLogin.Os.Linux, LaunchAtLogin.Os.Mac)) {
            LaunchAtLogin.set(os, home, "app.shashwata.panchang", "Panchang", "/opt/panchang/bin/panchang", true)
            assertTrue(LaunchAtLogin.isOn(os, home, "app.shashwata.panchang")); assertTrue(LaunchAtLogin.file(os, home, "app.shashwata.panchang")!!.readText().contains("/opt/panchang/bin/panchang"))
            LaunchAtLogin.set(os, home, "app.shashwata.panchang", "Panchang", "x", false); assertFalse(LaunchAtLogin.isOn(os, home, "app.shashwata.panchang"))
        }
        val ran = ArrayList<List<String>>()
        LaunchAtLogin.set(LaunchAtLogin.Os.Windows, home, "Panchang", "Panchang", "C:\\P\\p.exe", true) { ran += it }
        LaunchAtLogin.set(LaunchAtLogin.Os.Windows, home, "Panchang", "Panchang", "", false) { ran += it }
        assertTrue(LaunchAtLogin.isOn(LaunchAtLogin.Os.Windows, home, "Panchang") { 0 }); assertFalse(LaunchAtLogin.isOn(LaunchAtLogin.Os.Windows, home, "Panchang") { 1 })
        assertEquals("add", ran[0][1]); assertEquals("delete", ran[1][1]); home.deleteRecursively()
    }
}

class ReminderRunnerTest {
    @Test fun eachReminderIsShownOnceAndStaleOnesAreDropped() {
        val st = MemoryStore(); val r = ReminderRunner(st); val plan = listOf(Reminder("a", 1000, "A", ""), Reminder("b", 5000, "B", ""), Reminder("old", -10000, "O", ""))
        assertEquals(listOf("a"), r.due(plan, 2000, graceMillis = 5000).map { it.key })
        assertTrue(r.due(plan, 2000, graceMillis = 5000).isEmpty(), "second call must not repeat")
        assertEquals(listOf("b"), ReminderRunner(st).due(plan, 6000, graceMillis = 5000).map { it.key }, "a new runner on the same store still remembers")
    }
    @Test fun planCoversTodayAndLookahead() {
        val place = Content.cities.first { it.id == "indore" }; val alm = Almanac(place.place(), Lang.En)
        val plan = ReminderRunner(MemoryStore()).plan(alm, emptyList(), Lang.En, 7, Triple(2026, 11, 7), 0L, 3)
        assertTrue(plan.any { it.key.startsWith("obs/diwali") }, plan.map { it.key }.toString())
    }
}

class WorkbenchModelTest {
    private val rec = ChartRecord("1", "T", 1990, 5, 17, 6, 30, 0, "Indore", 22.7196, 75.8577, "Asia/Kolkata")
    @Test fun settingsChangeTheChart() {
        val a = rec.chart(WorkbenchSettings()); val b = rec.chart(WorkbenchSettings(ayanamsa = "raman")); val c = rec.chart(WorkbenchSettings(trueNode = true))
        assertTrue(Math.abs(a[Graha.Sun].lon - b[Graha.Sun].lon) > 0.5, "Raman differs from Lahiri by about 1.4 degrees")
        assertNotEquals(a[Graha.Rahu].lon, c[Graha.Rahu].lon)
    }
    @Test fun transitRowsMatchAChartAtThatInstant() {
        val natal = rec.chart(); val t = LocalTime.resolve("Asia/Kolkata", 2026, 12, 10, 12, 0).instant.epochMillis
        val rows = TransitView.rows(natal, t, WorkbenchSettings(), Lang.En); val direct = Chart(AstroTime.fromEpochMillis(t), natal.place)
        Graha.entries.forEachIndexed { i, g -> assertEquals(Content.rashi(direct[g].sign, Lang.En), rows[i][1]) }
        val (lag, occ) = TransitView.occupants(natal, t, WorkbenchSettings()); assertEquals(natal.lagnaSign, lag); assertEquals(9, occ.values.sumOf { it.size })
    }
    @Test fun matchingEqualsEngine() {
        val b = rec.chart(); val g = rec.copy(id = "2", y = 1992, m = 8, d = 3, hh = 14).chart()
        val r = MatchingView.compute(b, g); val direct = Matching.ashtakoot(Matching.Person(b[Graha.Moon].lon), Matching.Person(g[Graha.Moon].lon))
        assertEquals(direct.total, r.ashtakoot.total); assertEquals(36.0, r.ashtakoot.max); assertEquals(Matching.mangalDosha(b).fromLagna, r.boyMangal.fromLagna)
    }
    @Test fun muhurtaDayHasEightPartsEach() {
        val d = MuhurtaView.day(rec.place(), 2026, 12, 10, rec.chart()); assertEquals(16, d.choghadiya.size); assertEquals(24, d.horas.size); assertNotNull(d.tara); assertNotNull(d.chandrabala)
    }
    @Test fun everyMethodPageIsBundled() { for (s in MethodDocs.slugs()) assertNotNull(MethodDocs.load(s), s) }
}

/** The real scripts in /licensing produce files the app accepts (skipped where openssl or bash is missing). */
class LicensingScriptsTest {
    private fun have(cmd: String) = try { ProcessBuilder(cmd, "version").redirectErrorStream(true).start().waitFor() == 0 } catch (e: Exception) { false }
    private fun run(vararg a: String): String { val p = ProcessBuilder(*a).redirectErrorStream(true).start(); val o = p.inputStream.readBytes().toString(Charsets.UTF_8); assertEquals(0, p.waitFor(), o); return o }
    @Test fun keygenThenIssueThenVerify() {
        if (!have("openssl")) { println("openssl missing: skipped"); return }
        val dir = kotlin.io.path.createTempDirectory("lic").toFile(); val keys = File(dir, "keys")
        val out = run("bash", File(repo, "licensing/keygen.sh").path, keys.path); val pub = File(keys, "public.b64").readText().trim(); assertTrue(out.contains(pub))
        val lic = run("bash", File(repo, "licensing/issue.sh").path, "workbench", "Ananya Sharma", "", File(keys, "private.pem").path)
        val s = Licensing.verify(lic, pub, "workbench", "2099-01-01"); assertIs<LicenceStatus.Licensed>(s); assertEquals("Ananya Sharma", (s as LicenceStatus.Licensed).licence.holder)
        assertIs<LicenceStatus.Invalid>(Licensing.verify(lic.replace("Ananya", "Someone"), pub, "workbench", "2099-01-01"))
        val again = ProcessBuilder("bash", File(repo, "licensing/keygen.sh").path, keys.path).redirectErrorStream(true).start(); again.inputStream.readBytes(); assertNotEquals(0, again.waitFor(), "must not overwrite an existing key")
        val inside = ProcessBuilder("bash", File(repo, "licensing/keygen.sh").path, File(repo, "licensing/tmpkeys").path).redirectErrorStream(true).start(); inside.inputStream.readBytes(); assertNotEquals(0, inside.waitFor(), "must refuse the repository")
        assertFalse(File(repo, "licensing/tmpkeys").exists()); dir.deleteRecursively()
    }
    @Test fun noPrivateKeyIsCommitted() {
        val bad = repo.walkTopDown().filter { it.isFile && !it.path.contains("/build/") && !it.path.contains("/node_modules/") && !it.path.contains("/.git/") && !it.path.contains("/.gradle/") }.filter { it.extension == "pem" || it.name.startsWith("private") }.toList()
        assertTrue(bad.isEmpty(), bad.toString())
    }
}

class PlacesAndCalendarTest {
    @Test fun everyPlaceIsUsableOffline() {
        val c = Content.cities; assertTrue(c.size > 900); assertEquals(c.size, c.map { it.id }.toSet().size); val zones = java.time.ZoneId.getAvailableZoneIds()
        c.forEach { assertTrue(it.tz in zones, it.name + " " + it.tz); assertTrue(it.lat in -60.0..60.0 && it.lon in -180.0..180.0, it.name) }
        assertEquals("Indore", Content.city("no such id").name); assertEquals(c.size, c.map { Triple(it.name, it.where, it.lat) }.toSet().size)
    }
    @Test fun searchFindsOldNamesAndOtherScripts() {
        for ((q, n) in listOf("bang" to "Bengaluru", "Gurgaon" to "Gurugram", "इन्दौर" to "Indore", "কলকাতা" to "Kolkata", "ujj" to "Ujjain", "banaras" to "Varanasi", "simla" to "Shimla")) assertTrue(Content.findCities(q).any { it.name == n }, "$q: " + Content.findCities(q).map { it.name })
        assertTrue(Content.findCities("").isEmpty()); assertEquals("Indore", Content.findCities("indo").first().name)
    }
    @Test fun theDayCanBeWorkedOutInEveryPlaceAndSeason() {
        val p = Panchang(); for (c in Content.cities.filterIndexed { i, _ -> i % 40 == 0 }) for (m in listOf(6, 12)) { val d = p.compute(2026, m, 21, c.place()); assertTrue(d.sunrise < d.sunset, c.name) }
    }
    @Test fun calendarNamesAreCompleteInFourLanguages() { for (l in Lang.entries) { assertEquals(12, (1..12).map { Content.civilMonth(it, l) }.toSet().size); assertEquals(7, (0..6).map { Content.weekday(it, l) }.toSet().size); assertEquals(27, (0..26).map { Content.yogaName(it, l) }.toSet().size); (0..59).forEach { assertTrue(Content.karana(it, l).isNotEmpty()) } } }
}

class ReviewStateTest {
    /** While she has not approved a text the app must say so. The state is read from the data, so approving is an edit to content/, not to code. */
    @Test fun nothingClaimsAReviewThatTheDataDoesNotRecord() {
        val terms = Json.parseToJsonElement(File(repo, "content/terms.json").readText()).jsonObject["terms"]!!.jsonArray.map { it.jsonObject }
        for (t in terms) { val id = t["id"]!!.jsonPrimitive.content; val r = t["review"]!!.jsonObject; for (l in listOf(Lang.En, Lang.Hi)) assertEquals(r[l.code]!!.jsonPrimitive.content == "approved", Content.termReviewed(id, l), "$id ${l.code}") }
        assertEquals("approved" in File(repo, "content/checklists.json").readText().substringBefore("checklists\":"), Content.checklistReviewed(Lang.En)); assertFalse(Content.termReviewed("no such term", Lang.En))
    }
    @Test fun aTableWithUncheckedRulesSaysSoInTheReport() {
        val rec = ChartRecord("1", "T", 1990, 5, 17, 6, 30, 0, "100% test", 22.7196, 75.8577, "Asia/Kolkata"); val doc = Report.build(rec, ChartPanels(rec.chart(), Lang.En), Lang.En, listOf("planets", "yogas"), AstroTime.fromEpochMillis(0))
        assertTrue(doc.subtitle.contains("100% test")); assertNull(doc.sections.first { it.id == "planets" }.text); assertTrue(doc.sections.first { it.id == "yogas" }.text!!.contains("not yet been checked"))
    }
}

class ReminderChoicesTest {
    private val alm = Almanac(Content.city("indore").place(), Lang.En)
    @Test fun observancesCanBeOffWhilePeopleStayOn() {
        val people = listOf(Person("p1", "Asha", "death", 2015, 9, 20, 10, 0, "indore")); val now = alm.place.midnight(2026, 11, 7).epochMillis
        val off = ReminderRunner(MemoryStore()).plan(alm, people, Lang.En, 7, Triple(2026, 11, 7), now, 3, observances = false); assertTrue(off.none { it.key.startsWith("obs/") }); assertTrue(off.any { it.key.startsWith("person/") })
        assertTrue(off.first { it.key.endsWith("/eve") }.body.startsWith("Tomorrow, "))
    }
    @Test fun aNewInstallRemindsOfNothingUntilAsked() { val s = Settings(MemoryStore()); assertFalse(s.remindObservances); assertFalse(s.setupDone); assertEquals("indore", s.placeId); assertEquals("system", s.theme) }
}

class SafeFileTest {
    @Test fun replacesWholeAndLeavesNothingBehind() { val d = kotlin.io.path.createTempDirectory("safe").toFile(); val f = File(d, "a.json"); SafeFile.write(f, "one".toByteArray()); SafeFile.write(f, "two".toByteArray()); assertEquals("two", f.readText()); assertEquals(listOf("a.json"), d.list()!!.toList()); d.deleteRecursively() }
}
