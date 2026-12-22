package app.shashwata.engine

import kotlinx.serialization.json.*
import kotlin.test.*

class LocalTimeTest {
    @Test fun timeZoneEdgeCasesMatchFixtures() {
        var n = 0
        for (c in Fixtures.load("charts.json")["charts"]!!.jsonArray) {
            val o = c.jsonObject; if (o["category"]!!.jsonPrimitive.content != "timezone") continue
            val id = o["id"]!!.jsonPrimitive.content; val local = o["local"]!!.jsonPrimitive.content
            val dt = local.split('T'); val d = dt[0].split('-').map { it.toInt() }; val tm = dt[1].split(':').map { it.toInt() }
            val r = LocalTime.resolve(o["place"]!!.jsonObject["tz"]!!.jsonPrimitive.content, d[0], d[1], d[2], tm[0], tm[1], tm[2])
            assertEquals(java.time.Instant.parse(o["utc"]!!.jsonPrimitive.content).toEpochMilli(), r.instant.epochMillis, "$id utc ($local)")
            assertEquals(o["utc_offset_min"]!!.jsonPrimitive.int, r.offsetMinutes, "$id offset")
            assertEquals(o["local_status"]!!.jsonPrimitive.content.replaceFirstChar { it.uppercase() }, r.status.name, "$id status")
            n++
        }
        assertEquals(20, n)
    }
    @Test fun civilCalendar() {
        assertEquals(0L, Civil.daysFromCivil(1970, 1, 1)); assertEquals(Triple(2000, 2, 29), Civil.civilFromDays(Civil.daysFromCivil(2000, 2, 29)))
        assertEquals(2, Civil.weekday(Civil.daysFromCivil(2000, 2, 29)))   // Tuesday
        assertEquals(0, Civil.weekday(Civil.daysFromCivil(2026, 12, 13)))  // Sunday
    }
}
