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
    @Test fun encryptsAndRoundTrips() { val d = MemoryDisk()
        EncryptedVault(d, "v", "correct horse").put(rec)
        assertFalse(String(d.read("v")!!, Charsets.ISO_8859_1).contains("Test"), "name must not appear in plain text"); assertEquals(listOf(rec), EncryptedVault(d, "v", "correct horse").list())
        assertFailsWith<EncryptedVault.WrongPassphrase> { EncryptedVault(d, "v", "wrong").unlock() }
        val v = EncryptedVault(d, "v", "correct horse"); v.changePassphrase("battery staple"); assertFailsWith<EncryptedVault.WrongPassphrase> { EncryptedVault(d, "v", "correct horse").unlock() }
        val copy = v.backup(); v.delete("1"); assertTrue(EncryptedVault(d, "v", "battery staple").list().isEmpty()); assertTrue(EncryptedVault.isBackup(copy)); assertEquals(EncryptedVault.Merged(1, 0, 0), v.restore(copy, "battery staple", "(backup)")); assertEquals(listOf(rec), v.list())
    }
    @Test fun aFailedSaveLeavesTheOldChartsAsTheyWere() { var full = false; val m = MemoryDisk(); val d = object : Disk by m { override fun write(name: String, bytes: ByteArray) { if (full) throw java.io.IOException("disk full"); m.write(name, bytes) } }
        val v = EncryptedVault(d, "v", "correct horse"); v.put(rec); full = true; assertFails { v.put(rec.copy(id = "2")) }; assertEquals(listOf(rec), v.list()); assertEquals(listOf(rec), EncryptedVault(m, "v", "correct horse").list()) }
    @Test fun aVaultFromTheFirstDesktopVersionStillOpens() { // the layout is fixed: mark, 16 bytes of salt, 12 of nonce, then AES-256-GCM under a PBKDF2-SHA256 key, all from the JDK here
        val salt = ByteArray(16) { it.toByte() }; val iv = ByteArray(12) { (it * 7).toByte() }; val k = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(javax.crypto.spec.PBEKeySpec("old words".toCharArray(), salt, 210_000, 256)).encoded
        val c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding").apply { init(1, javax.crypto.spec.SecretKeySpec(k, "AES"), javax.crypto.spec.GCMParameterSpec(128, iv)) }.doFinal("""{"format":"shashwata-charts","version":1,"charts":[{"id":"1","name":"Test","y":1990,"m":5,"d":17,"hh":6,"mm":30,"ss":0,"placeName":"Delhi","lat":28.61,"lon":77.21,"tz":"Asia/Kolkata","notes":"n"}]}""".toByteArray())
        val d = MemoryDisk(); d.write("v", "SHV1".toByteArray() + salt + iv + c); assertEquals(listOf(rec), EncryptedVault(d, "v", "old words").list()) }
    @Test fun importExportRoundTrip() {
        assertEquals(listOf(rec), ChartFormat.import(ChartFormat.export(listOf(rec))))
    }
    @Test fun badImportsSayWhy() {
        assertFailsWith<Readable> { ChartFormat.import("[]") }
        assertFailsWith<Readable> { ChartFormat.import("""{"format":"other","version":1,"charts":[]}""") }
        assertFailsWith<Readable> { ChartFormat.import("""{"format":"shashwata-charts","version":9,"charts":[]}""") }
        val e = assertFailsWith<Readable> { ChartFormat.import(ChartFormat.export(listOf(rec.copy(m = 13)))) }; for (l in Lang.entries) assertTrue(e.text(l).contains("Test"), e.text(l))
    }
    @Test fun documentedExampleParses() { val t = File(repo, "docs/methods/chart-format.example.json").readText(); assertTrue(ChartFormat.import(t).isNotEmpty()) }
}

class RemindersTest {
    private val place = Content.city("indore").place(); private val alm = Almanac(place, Lang.En)
    private fun choice(f: Boolean = false, e: Boolean = false, v: Boolean = false, o: Boolean = false, w: String = "both", h: Int = 7, bells: Map<String, Boolean> = emptyMap()) = ReminderChoice(f, e, v, o, w, h, bells)
    private fun at(y: Int, m: Int, d: Int, h: Int) = LocalTime.resolve(place.tzId, y, m, d, h, 0).instant.epochMillis
    private val asha = Person("p1", "Asha", "death", 2015, 9, 20, 10, 0, "indore")

    @Test fun diwaliIsSaidTheEveningBeforeAndThatMorning() {
        val r = Reminders.plan(alm, emptyList(), choice(f = true), Triple(2026, 11, 6), 5); assertEquals(r.size, r.map { it.key }.toSet().size); assertEquals(r.sortedBy { it.atMillis }, r)
        assertEquals(at(2026, 11, 7, 19), r.first { it.key == "obs/diwali/2026-11-08/eve" }.atMillis); assertEquals(at(2026, 11, 8, 7), r.first { it.key == "obs/diwali/2026-11-08/day" }.atMillis)
        assertTrue(r.first { it.key.endsWith("diwali/2026-11-08/eve") }.title.startsWith("Tomorrow"))
        assertTrue(Reminders.plan(alm, emptyList(), choice(f = true, w = "eve"), Triple(2026, 11, 6), 5).none { it.key.endsWith("/day") }); assertTrue(Reminders.plan(alm, emptyList(), choice(f = true, w = "day"), Triple(2026, 11, 6), 5).none { it.key.endsWith("/eve") })
    }
    @Test fun kindsAreAskedForOneByOneAndABellCountsMore() { val from = Triple(2026, 11, 1)
        fun ids(c: ReminderChoice) = Reminders.plan(alm, emptyList(), c, from, 45).map { it.key.split('/')[1] }.toSet()
        assertTrue(ids(choice()).isEmpty()); assertTrue(ids(choice(e = true)).all { ReminderChoice.bellId(it) == "ekadashi" } && ids(choice(e = true)).isNotEmpty()); assertTrue(ids(choice(v = true)).none { ReminderChoice.bellId(it) == "ekadashi" })
        assertEquals(setOf("diwali"), ids(choice(bells = mapOf("diwali" to true)))); assertFalse("diwali" in ids(choice(f = true, bells = mapOf("diwali" to false)))); assertTrue(ids(choice(bells = mapOf("tulsivivah" to true))).isNotEmpty(), "a small observance can be asked for by its own bell")
    }
    @Test fun yearlyPersonRemindersFireEveAndDay() { val r = Reminders.forPeople(listOf(asha), place, Triple(2027, 1, 1), Lang.En, 7); val day = r.first { it.key.endsWith("/day") }; val eve = r.first { it.key.endsWith("/eve") }
        assertEquals(86_400_000L, day.atMillis - eve.atMillis); assertTrue(eve.body.startsWith("Tomorrow, ")); assertTrue(r.any { it.title.contains("Pitru") }, "the day in Pitru Paksha is said too: " + r.map { it.title })
        assertTrue(Reminders.forPeople(listOf(asha.copy(remind = false)), place, Triple(2027, 1, 1), Lang.En, 7).isEmpty()) }
    /** The fast ends after the sunrise that follows it, after Ekadashi and Hari Vasara, and within Dwadashi; the day and its reason agree with where the tithi stands. */
    @Test fun theTimeToBreakAnEkadashiFastIsPossible() { val pc = Panchang(); var early = 0; var late = 0
        for (e in (2026..2030).flatMap { y -> alm.entries(y, 1, 1, 364) }.filter { it.rule == "ekadashi" }) { val (y, m, d) = dayOf(e.date); val rise = alm.day(y, m, d); val t = alm.times(e); val notes = alm.notes(e); val end = pc.tithiAt(AstroTime.fromEpochMillis(e.to).addDays(0.01)).end; val hari = e.to + (end.epochMillis - e.to) / 4
            assertEquals(1, t.count { it.key.startsWith("parana") }, e.date); val from = maxOf(rise.nextSunrise.epochMillis, hari); val line = t.first { it.key.startsWith("parana") }
            if (line.key == "parana_time") assertTrue(line.text.startsWith(localHm(place, AstroTime.fromEpochMillis(from), dayOf(e.date)).substringBefore(",")), e.date + " " + line.text) else assertTrue(end.epochMillis - from <= 300_000, e.date)
            if (hari > rise.nextSunrise.epochMillis) late++; assertEquals(hari > rise.nextSunrise.epochMillis, notes.any { it.startsWith("Hari Vasara") }, e.date)
            if (notes.any { it.startsWith("The next sunrise has") }) early++; assertEquals(rise.tithi.num % 15 == 11, notes.any { it.startsWith("Kept on the day that has Ekadashi") }, e.date) }
        assertTrue(early in 3..12 && late in 15..45, "$early $late")
        val g = alm.entries(2027, 1, 18, 1).first { it.rule == "ekadashi" }; assertEquals("2027-01-18", g.date); assertTrue(alm.times(g).last().text.startsWith("1"), alm.times(g).last().text) }
    @Test fun oneDateIsSaidOnce() { fun t(d: Int, h: Int, m: Int) = LocalTime.resolve("Asia/Kolkata", 2026, 12, d, h, m).instant
        assertEquals("2:03 – 3:43 AM, 21 Dec", localSpan(place, Window(t(21, 2, 3), t(21, 3, 43)), Triple(2026, 12, 20), Lang.En, false)); assertEquals("10:03 PM – 3:43 AM, 21 Dec", localSpan(place, Window(t(20, 22, 3), t(21, 3, 43)), Triple(2026, 12, 20), Lang.En, false)); assertEquals("1:40 – 3:01 PM", localSpan(place, Window(t(20, 13, 40), t(20, 15, 1)), Triple(2026, 12, 20), Lang.En, false)) }
    @Test fun theDayFinderLeavesOutKharmasUnlessAsked() { val from = Triple(2026, 12, 17); assertTrue(MuhurtaView.find(place, from, 20, MuhurtaView.Wish(), null).isEmpty()); assertTrue(MuhurtaView.find(place, from, 20, MuhurtaView.Wish(noKharmas = false), null).isNotEmpty()) }
    @Test fun nothingLaterThanTheWindowIsPlanned() { val end = at(2026, 11, 11, 23); assertTrue(Reminders.plan(alm, listOf(asha), choice(true, true, true, true), Triple(2026, 11, 8), 3).all { it.atMillis <= end }) }
}

class PanelsTest {
    private val delhi = Content.cities.first { it.id == "delhi" }
    private val chart = Chart(LocalTime.resolve("Asia/Kolkata", 1990, 5, 17, 6, 30).instant, delhi.place())
    private val panels = ChartPanels(chart, Lang.En)
    @Test fun planetTableEqualsEngine() {
        val t = panels.planets(); assertEquals(listOf(Content.rashi(chart.lagnaSign, Lang.En), "1"), listOf(t.rows[0][1], t.rows[0][5]))
        Graha.entries.forEachIndexed { i, g -> val p = chart[g]; val r = t.rows[i + 1]
            assertEquals(Content.rashi(p.sign, Lang.En), r[1]); assertEquals(dms(p.degreeInSign), r[2]); assertEquals(chart.houseOf(g).toString(), r[5]); assertEquals(panels.dignityLabel(chart.dignity(g)), r[6]); assertTrue(Dignity.entries.all { Content.terms.containsKey("dignity_" + it.name.replace(Regex("([a-z])([A-Z])"), "$1_$2").lowercase()) }) }
    }
    @Test fun vargaEqualsEngine() { val (lag, s) = Vargas.chart(chart, 9); val t = panels.varga(9)
        assertEquals(Content.rashi(lag, Lang.En), t.rows[0][1]); Graha.entries.forEachIndexed { i, g -> assertEquals(Content.rashi(s.getValue(g), Lang.En), t.rows[i + 1][1]) } }
    @Test fun ashtakavargaEqualsEngine() { val r = Ashtakavarga.compute(chart); val t = panels.ashtakavarga()
        assertEquals(r.sarva.map { it.toString() }, t.rows.last().subList(1, 13)); assertEquals(337, r.sarva.sum()); assertEquals("337", t.rows.last().last())
        Graha.seven.forEachIndexed { i, g -> assertEquals(r.bhinna.getValue(g).map { it.toString() }, t.rows[i].subList(1, 13)) } }
    @Test fun shadbalaEqualsEngine() { val r = Shadbala().compute(chart); val t = panels.shadbala()
        Graha.seven.forEachIndexed { i, g -> assertEquals("%.2f".format(r.getValue(g).rupas), t.rows[i][7]); assertEquals(if (r.getValue(g).total >= Shadbala.required.getValue(g)) "yes" else "less", t.rows[i][9]) } }
    @Test fun aSentenceNamesWhatItCounts() { val m = Matching.MangalDosha(true, true, true, emptyList())
        assertEquals("Present, counted from the lagna, the Moon and Venus.", ChartPanels.mangalLine(m, Lang.En)); assertEquals("Present, counted from the Moon and Venus.", ChartPanels.mangalLine(m, Lang.En, timeKnown = false))
        val makara = 9; val now = LocalTime.resolve("Asia/Kolkata", 2026, 12, 24, 12, 0).instant; val w = SadeSati.windows(makara, now, now.addDays(3000.0)).first(); val line = ChartPanels.sadeSatiLine(w, now.epochMillis, delhi.place(), Lang.En)
        assertEquals(SadeSati.Phase.Fourth, w.phase); assertTrue(line.startsWith("Neither Sade Sati nor Dhaiya now. Next: Dhaiya (4th from the Moon), from "), line) }
    @Test fun aYogaOfAnyPlanetNamesIt() { for (y in 1980..1999) { val c = Chart(LocalTime.resolve("Asia/Kolkata", y, 5, 17, 6, 30).instant, delhi.place()); for (r in Yogas.present(c)) if (r.def.id in listOf("vargottama", "yogakaraka")) assertTrue(Yogas.who(c, r.def).isNotEmpty(), "${r.def.id} $y") } }
    @Test fun dashaEqualsEngine() { val now = LocalTime.resolve("Asia/Kolkata", 2026, 12, 10, 12, 0).instant
        val run = Dashas.running(Dashas.vimshottari(chart.instant, chart[Graha.Moon].lon, 5), now); val t = panels.dashaPanel(now, 5)
        assertEquals(run.map { it.lord }, t.rows.map { it[1] }); assertEquals(5, run.size) }
    @Test fun kpAndLalKitabAndYogas() {
        val k = panels.kp(); Graha.entries.forEachIndexed { i, g -> assertEquals(Content.graha(Kp.lords(panels.kpChart[g].lon).sub, Lang.En), k.rows[i][2]) }; assertEquals("Placidus", panels.kpChart.settings.houseSystem.name); assertEquals(12, panels.kpCusps().rows.size); assertEquals(12, panels.kpHouses().rows.size)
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
        for (l in Lang.entries) { val doc = Report.build(rec, ChartPanels(chart, l), l, listOf("planets", "dasha"), chart.instant, by = Brand.full(l)); val h = Report.html(doc)
            assertTrue(h.contains("lang=\"${l.code}\"")); assertTrue(h.contains(Brand.full(l))); assertTrue(h.contains("<table>")); assertEquals(2, Regex("<svg").findAll(h).count()) }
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
        val d = MuhurtaView.day(rec.place(), 2026, 12, 10, rec.chart()); assertEquals(16, d.choghadiya.size); assertEquals(24, d.horas.size); assertNotNull(d.tara); assertNotNull(d.chandrabala); assertTrue(d.lagnas.size in 12..14, "${d.lagnas.size} rising signs"); assertEquals(d.panchang.sunrise.ut, d.lagnas.first().start.ut)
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
        assertTrue(doc.subtitle.contains("100% test")); assertNull(doc.sections.first { it.id == "planets" }.text); assertEquals(Content.ui("rules_pending", Lang.En), doc.sections.first { it.id == "yogas" }.text)
    }
}

class ReminderChoicesTest {
    @Test fun aNewInstallRemindsOfNothingUntilAsked() { val s = Settings(MemoryStore()); assertFalse(s.remindObservances); assertFalse(s.setupDone); assertEquals("indore", s.placeId); assertEquals("system", s.theme) }
}

class SafeFileTest {
    @Test fun replacesWholeAndLeavesNothingBehind() { val d = kotlin.io.path.createTempDirectory("safe").toFile(); val f = File(d, "a.json"); SafeFile.write(f, "one".toByteArray()); SafeFile.write(f, "two".toByteArray()); assertEquals("two", f.readText()); assertEquals(listOf("a.json"), d.list()!!.toList()); d.deleteRecursively() }
}

/** The Kotlin-only cryptography that iPhone and Ubuntu Touch use must give exactly what the JDK gives, or a chart file could not move between a phone and a computer. */
class SoftCryptoTest {
    private val r = java.util.Random(7); private fun bytes(n: Int) = ByteArray(n).also { r.nextBytes(it) }
    @Test fun hashAndKeyMatchTheJdk() { for (n in listOf(0, 1, 55, 56, 63, 64, 65, 200, 5000)) { val m = bytes(n); assertContentEquals(java.security.MessageDigest.getInstance("SHA-256").digest(m), SoftCrypto.sha256(m), "$n bytes") }
        for ((p, rounds) in listOf("correct horse" to 1000, "श्री गणेश" to 777, "x".repeat(100) to 50)) { val salt = bytes(16); assertContentEquals(VaultCrypto.key(p, salt, rounds), SoftCrypto.pbkdf2(p.encodeToByteArray(), salt, rounds), p) } }
    @Test fun sealedByOneOpensInTheOther() { for (n in listOf(0, 1, 15, 16, 17, 100, 40_000)) { val k = bytes(32); val iv = bytes(12); val m = bytes(n); val a = VaultCrypto.seal(k, iv, m); assertContentEquals(a, SoftCrypto.seal(k, iv, m), "$n bytes"); assertContentEquals(m, SoftCrypto.open(k, iv, a)); assertContentEquals(m, VaultCrypto.open(k, iv, SoftCrypto.seal(k, iv, m)))
        val bad = a.copyOf(); bad[bad.size / 2] = (bad[bad.size / 2] + 1).toByte(); assertNull(SoftCrypto.open(k, iv, bad), "a changed byte must be noticed") } }
}

class GlanceTest {
    private val alm = Almanac(Content.city("indore").place(), Lang.En)
    @Test fun theMomentsOfADayFollowOneAnotherWithoutAGap() { for (d in listOf(Triple(2026, 12, 10), Triple(2026, 11, 8), Triple(2027, 6, 1))) { val g = Glances.day(alm, d, true); assertTrue(g.size in 3..9, "${g.size}"); assertEquals(alm.place.midnight(d.first, d.second, d.third).epochMillis, g.first().from)
        g.zipWithNext().forEach { (a, b) -> assertEquals(a.until, b.from) }; g.forEach { assertTrue(it.tithi.isNotEmpty() && it.rahu.isNotEmpty() && it.spoken.length > 20 && it.until > it.from, "$it") }; assertEquals(1, g.count { it.rahuNow }) } }
    /** Swift reads every one of these by name and gives up when one is missing. */
    @Test fun theWidgetsFileHasEveryFieldSwiftReads() { val o = kotlinx.serialization.json.Json.parseToJsonElement(Glances.file(alm, Triple(2026, 12, 25), 2, true, 1L)) as kotlinx.serialization.json.JsonObject; val swift = java.io.File(System.getProperty("repo.dir"), "apps/ios/Shared").walk().filter { it.extension == "swift" }.joinToString("\n") { it.readText() }
        fun fields(s: String) = Regex("let ([^=\n{}]*?): [A-Z]").findAll(swift.substringAfter("struct $s: Codable").substringBefore("}")).flatMap { m -> m.groupValues[1].split(",").map { it.trim().substringBefore(":") } } + Regex(", (\\w+): [A-Z]").findAll(swift.substringAfter("struct $s: Codable").substringBefore("}")).map { it.groupValues[1] }
        for (k in fields("GlanceFile")) assertTrue(k in o, k); val m = (o.getValue("moments") as kotlinx.serialization.json.JsonArray).first() as kotlinx.serialization.json.JsonObject; val inOne = fields("Glance").toSet(); assertTrue(inOne.size >= 18, "$inOne"); for (k in inOne) assertTrue(k in m, k) }
    @Test fun diwaliIsOnTheWidgetThatDay() { val g = Glances.day(alm, Triple(2026, 11, 8), false); assertTrue(g.all { it.observance.contains("Diwali") }, g.first().observance); assertTrue(Glances.day(alm, Triple(2026, 11, 5), false).all { it.next.isNotEmpty() }) }
}

class FamilyDatesTest {
    private val home = Content.city("indore").place(); private val f = FamilyDates()
    @Test fun everyYearHasADay() { for (k in listOf("birth", "death")) for (d in listOf(3, 11, 20, 27)) { val p = Person("1", "A", k, 1984, 3, d, 23, 40, "indore"); for (y in 2026..2032) assertTrue(f.inYear(p, y, home).isNotEmpty(), "$k $d $y") } }
    @Test fun aDateWithTwoTithisSaysSo() { val t = f.tithisOf(2015, 9, 20, home); assertTrue(t.size in 1..3); assertNull(t.last().untilMinutes); assertTrue(t.dropLast(1).all { it.untilMinutes in 0..1439 }) }
    @Test fun aTithiKnownWithoutADateGivesTheSameDays() { val p = Person("1", "A", "death", 2015, 9, 20, 10, 0, "indore"); val (m, t) = f.lunar(p); val q = Person("2", "A", "death", 0, 0, 0, 0, 0, "indore", month = m, tithi = t); assertEquals(f.inYear(p, 2027, home), f.inYear(q, 2027, home)) }
}

class ChartWordsTest {
    /** Every planet in one house is the hardest case: all the words stay inside the square and none lies over another. */
    @Test fun aCrowdedHouseIsStillReadable() { val all = listOf("Su", "Mo", "Ma", "Me*", "Ju", "Ve", "Sa*", "Ra", "Ke")
        for (st in ChartLayout.Style.entries) for (sign in 0..11) for (cell in ChartLayout.fill(st, 4, mapOf(sign to all))) { val w = ChartLayout.words(st, cell, "As", .044f) { t, z -> t.length * z * .6f }; if (cell.sign == sign) assertEquals(9, w.sumOf { x -> if (x.kind == ChartLayout.Kind.Sign || x.kind == ChartLayout.Kind.Lagna) 0 else x.text.split(' ').count { it.isNotEmpty() } }, "$st $sign: " + w.map { it.text })
            val boxes = w.map { x -> val h = x.text.length * x.size * .3f; floatArrayOf(x.x - h, x.y, x.x + h, x.y + x.size) }
            boxes.forEach { assertTrue(it[0] >= -.001f && it[1] >= -.001f && it[2] <= 1.001f && it[3] <= 1.03f, "$st $sign outside") }
            for (i in boxes.indices) for (j in 0 until i) { val a = boxes[i]; val b = boxes[j]; assertTrue(minOf(a[2], b[2]) - maxOf(a[0], b[0]) < .012f || minOf(a[3], b[3]) - maxOf(a[1], b[1]) < .012f, "$st $sign: '${w[i].text}' over '${w[j].text}'") } } }
}

class UnknownTimeTest {
    @Test fun withoutATimeNothingThatNeedsOneIsShown() { val c = ChartRecord("1", "T", 1990, 5, 17, 12, 0, 0, "Indore", 22.7196, 75.8577, "Asia/Kolkata", time = "unknown"); val p = c.panels(WorkbenchSettings(), Lang.En)
        val ids = p.all(AstroTime.fromEpochMillis(0)).map { it.id }; for (x in listOf("shadbala", "bhavabala", "kp", "varga9", "ashtakavarga")) assertFalse(x in ids, x); assertEquals(p.chart[Graha.Moon].sign, p.occupants().first, "counted from the Moon"); val d = Report.build(c, p, Lang.En, Report.SECTIONS, AstroTime.fromEpochMillis(0)); assertEquals(1, d.sections.first().figures.size)
        val r = c.copy(time = "about", give = 45).lagnaRange(WorkbenchSettings()); assertTrue(r.size >= 1) }
    /** What an astrologer wrote since the backup must still be there after it is brought back. */
    @Test fun aBackupNeverReplacesANewerChart() { val a = ChartRecord("1", "Asha", 1990, 5, 17, 6, 30, 0, "Indore", 22.7196, 75.8577, "Asia/Kolkata"); val b = a.copy(id = "2", name = "Bharat"); val gone = a.copy(id = "3", name = "Chitra"); val v = EncryptedVault(MemoryDisk(), "v", "long enough"); v.putAll(listOf(a, b, gone)); val old = v.backup()
        val newer = a.copy(notes = "asked about the house in June", hh = 6, mm = 42); v.put(newer); v.put(b.copy(opened = 99)); v.delete("3"); assertEquals(EncryptedVault.Merged(1, 1, 1), v.restore(old, "long enough", "(from the backup)"))
        val now = v.list(); assertEquals(newer, now.single { it.id == "1" }); assertEquals(99, now.single { it.id == "2" }.opened); assertEquals("Chitra", now.single { it.id == "3" }.name); val second = now.single { it.name == "Asha (from the backup)" }; assertEquals(30, second.mm); assertNotEquals("1", second.id); assertEquals(4, now.size)
        assertEquals(EncryptedVault.Merged(0, 3, 0), v.restore(old, "long enough", "(from the backup)"), "the same backup twice adds nothing"); assertFailsWith<EncryptedVault.WrongPassphrase> { v.restore(old, "another one", "x") }; assertEquals(4, v.list().size) }
    @Test fun theOldPasswordOpensNeitherFileNorCopy() { val d = MemoryDisk(); val v = EncryptedVault(d, "v", "first password"); v.put(ChartRecord("1", "Asha", 1990, 5, 17, 6, 30, 0, "Indore", 22.7196, 75.8577, "Asia/Kolkata")); v.changePassphrase("second password")
        for (n in listOf("v", "v.bak")) { assertFailsWith<EncryptedVault.WrongPassphrase> { EncryptedVault(d, n, "first password").unlock() }; assertEquals(1, EncryptedVault(d, n, "second password").list().size) } }
    /** Where the night or the evening decides here, the page names the other day as well (known-differences.md, D-003 and D-014). */
    @Test fun aDisputedDayNamesTheOtherOne() { val alm = Almanac(Content.city("indore").place(), Lang.En); fun note(id: String, y: Int, m: Int) = alm.entries(y, m, 1, 30).first { it.id == id }.let { it.date to alm.notes(it).joinToString(" ") }
        note("janmashtami", 2027, 8).let { (d, n) -> assertEquals("2027-08-24", d); assertTrue("25 August 2027" in n, n) }; note("sharadpurnima", 2027, 10).let { (d, n) -> assertEquals("2027-10-14", d); assertTrue("15 October 2027" in n, n) }
        note("kartikpurnima", 2027, 11).let { (d, n) -> assertEquals("2027-11-13", d); assertTrue("14 November 2027" in n, n) }; note("holika", 2026, 3).let { (d, n) -> assertEquals("2026-03-02", d); assertTrue("3 March 2026" in n, n) }
        // Bhadra over before midnight: the fire is lit the same night, and neither page speaks of another day
        note("holika", 2025, 3).let { (_, n) -> assertTrue("the same night" in n && "14 March" !in n, n) }; note("holi", 2025, 3).let { (_, n) -> assertEquals("", n) }; note("holi", 2027, 3).let { (d, n) -> assertEquals("2027-03-22", d); assertTrue("23 March 2027" in n, n) } }
    @Test fun devUthaniStandsOnceUnderItsName() { for (l in Lang.entries) { val e = Almanac(Content.city("indore").place(l), l).entries(2026, 11, 20, 0).filter { it.rule == "ekadashi" }; assertEquals("devuthani", e.single().id); assertNotEquals("devuthani", e.single().label) }
        val c = ReminderChoice(false, true, false, false, "both", 7); assertTrue(c.wants(Almanac(Content.city("indore").place(), Lang.En).entries(2026, 11, 20, 0).single { it.id == "devuthani" })) }
    private fun cards(y: Int, m: Int, d: Int, days: Int, vararg l: Lang = arrayOf(Lang.En)) = Greetings.upcoming(Almanac(Content.city("indore").place(), l[0]), Triple(y, m, d), days, l.toSet())
    @Test fun daysFoundFromAnotherHaveTheirOwnCard() { fun on(date: String, vararg l: Lang = arrayOf(Lang.En)) = dayOf(date).let { cards(it.first, it.second, it.third, 0, *l) }.map { it.id }
        on("2026-01-14").let { assertTrue("makarsankranti" in it && "pongal" in it && "sankranti" !in it, "$it") }; assertTrue("lohri" in on("2026-01-13")); assertTrue(on("2027-04-07").containsAll(listOf("ugadi", "chaitranavratri")), "${on("2027-04-07")}")
        on("2027-11-14").let { assertTrue("gurunanak" in it && "purnima" !in it, "$it") }; assertTrue("panasankranti" in on("2027-04-14", Lang.En, Lang.Or)); assertTrue("panasankranti" !in on("2027-04-14") && "baisakhi" in on("2027-04-14")); assertTrue("kalipuja" in on("2026-11-08", Lang.Bn)); assertTrue("purnima" !in on("2026-07-29"), "Guru Purnima is not a full moon as well") }
    @Test fun noMonthlyCardInTheAncestorsFortnight() { val l = cards(2026, 9, 26, 14); assertTrue(l.none { it.kind == "vrata" }, "$l"); assertTrue(cards(2026, 9, 1, 24).any { it.kind == "vrata" }); val alm = Almanac(Content.city("indore").place(), Lang.En)
        assertFalse(Greetings.offered(alm.entries(2026, 9, 26, 13, minor = true).first { it.id == "pradosh_k" }, alm)); assertTrue(Greetings.offered(alm.entries(2026, 12, 1, 30, minor = true).first { it.id == "pradosh_k" }, alm)) }
    @Test fun anEkadashiCardHasTheNameOfTheEkadashi() { val g = Greetings.card("ekadashi")!!; assertEquals("Mokshada Ekadashi", Greetings.title(g, "Mokshada", Lang.En)); assertEquals("मोक्षदा एकादशी", Greetings.title(g, "Mokshada", Lang.Hi)); assertEquals("पार्श्व एकादशी", Greetings.title(g, "Parsva", Lang.Hi)); assertEquals(g.title(Lang.Bn), Greetings.title(g, "Mokshada", Lang.Bn)) }
    @Test fun aChangedCardIsRememberedAndClientsAreNot() { val s = MemoryStore(); val b = GreetingBook(s); val d = CardDraft("lotus", "", true, mapOf("hi" to CardWords("क", "ख", "ग"))); b.keep("diwali", d); assertEquals(d, GreetingBook(s).draft("diwali")); b.keep("diwali", CardDraft()); assertEquals(CardDraft(), b.draft("diwali"))
        repeat(50) { b.keep("c$it", d) }; assertEquals(CardDraft(), b.draft("c0")); assertEquals(d, b.draft("c49")); b.done("diwali 2026-11-08", "id1"); b.done("diwali 2026-11-08", "id2"); assertEquals(setOf("id1", "id2"), GreetingBook(s).done("diwali 2026-11-08")); assertFalse(b.second) }
}
