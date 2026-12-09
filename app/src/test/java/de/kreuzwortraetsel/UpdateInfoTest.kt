package de.kreuzwortraetsel

import de.kreuzwortraetsel.domain.model.UpdateInfo
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UpdateInfoTest {

    @Test
    fun `update json enthaelt gueltige deutsche Versionsinformationen`() {
        val datei = listOf(File("update.json"), File("../update.json"), File("../../update.json"))
            .firstOrNull { it.exists() } ?: error("update.json wurde nicht gefunden")
        val info = Json.decodeFromString<UpdateInfo>(datei.readText(Charsets.UTF_8))
        assertTrue(info.versionCode >= 1)
        assertTrue(info.versionName.matches(Regex("\\d+(\\.\\d+)+")))
        assertTrue(info.apkUrl.startsWith("https://"))
        assertTrue(info.apkUrl.endsWith(".apk"))
        assertTrue(info.changes.isNotBlank())
    }
}
