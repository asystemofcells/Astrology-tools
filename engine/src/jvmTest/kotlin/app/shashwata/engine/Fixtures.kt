package app.shashwata.engine

import kotlinx.serialization.json.*
import java.io.File

/** Test-side access to the committed fixtures. JVM only: tests run on the JVM; fixtures are plain JSON. */
object Fixtures {
    private val dir = File(System.getProperty("fixtures.dir") ?: error("fixtures.dir not set"))
    fun load(name: String): JsonObject = Json.parseToJsonElement(File(dir, name).readText()).jsonObject
}
