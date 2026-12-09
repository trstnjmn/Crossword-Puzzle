package de.kreuzwortraetsel.data.update

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import de.kreuzwortraetsel.domain.model.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Prüft auf neue Versionen, lädt die APK herunter und startet die Installation.
 *
 * Die Versionsinformation liegt als kleine JSON-Datei im GitHub-Repository. Ein
 * Update liegt vor, wenn `versionCode` größer als die installierte Version ist.
 * Android erlaubt keine stille Installation: Nach dem Download wird der
 * System-Installationsdialog geöffnet (Berechtigung `REQUEST_INSTALL_PACKAGES`).
 */
class UpdateRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(): UpdateInfo? = withContext(Dispatchers.IO) {
        val text = ladeText(MANIFEST_URL) ?: return@withContext null
        val info = runCatching { json.decodeFromString<UpdateInfo>(text) }.getOrNull()
            ?: return@withContext null
        val aktuelleVersion = PackageInfoCompat.getLongVersionCode(
            context.packageManager.getPackageInfo(context.packageName, 0),
        )
        if (info.versionCode > aktuelleVersion && info.apkUrl.startsWith("https://")) info else null
    }

    /** Lädt die APK atomar in den app-eigenen Download-Ordner; Fortschritt in Prozent. */
    suspend fun downloadApk(info: UpdateInfo, onProgress: (Int) -> Unit): File? = withContext(Dispatchers.IO) {
        val ordner = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "updates")
        if (!ordner.exists() && !ordner.mkdirs()) return@withContext null
        val ziel = File(ordner, "Kreuzwortraetsel-${info.versionCode}.apk")
        val temporaer = File(ordner, "${ziel.name}.tmp")
        var verbindung: HttpURLConnection? = null
        try {
            verbindung = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = true
                setRequestProperty("Cache-Control", "no-cache")
                connect()
            }
            if (verbindung.responseCode !in 200..299) return@withContext null
            val gesamt = verbindung.contentLengthLong
            var geladen = 0L
            var letzterFortschritt = -1
            verbindung.inputStream.use { eingang ->
                temporaer.outputStream().use { ausgang ->
                    val puffer = ByteArray(32 * 1024)
                    while (true) {
                        val gelesen = eingang.read(puffer)
                        if (gelesen < 0) break
                        ausgang.write(puffer, 0, gelesen)
                        geladen += gelesen
                        if (gesamt > 0) {
                            val fortschritt = (geladen * 100 / gesamt).toInt().coerceIn(0, 99)
                            if (fortschritt != letzterFortschritt) {
                                letzterFortschritt = fortschritt
                                onProgress(fortschritt)
                            }
                        }
                    }
                }
            }
            if (geladen == 0L) return@withContext null
            ziel.delete()
            if (!temporaer.renameTo(ziel)) return@withContext null
            onProgress(100)
            ziel
        } catch (fehler: Exception) {
            temporaer.delete()
            null
        } finally {
            verbindung?.disconnect()
        }
    }

    /** Öffnet den Android-Installationsdialog für die heruntergeladene APK. */
    fun installApk(datei: File): Boolean {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", datei)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newUri(context.contentResolver, "APK", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (fehler: ActivityNotFoundException) {
            false
        }
    }

    private fun ladeText(url: String): String? {
        var verbindung: HttpURLConnection? = null
        return try {
            verbindung = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
                connect()
            }
            if (verbindung.responseCode !in 200..299) return null
            verbindung.inputStream.bufferedReader().use { it.readText() }
        } catch (fehler: Exception) {
            null
        } finally {
            verbindung?.disconnect()
        }
    }

    private companion object {
        const val MANIFEST_URL =
            "https://raw.githubusercontent.com/trstnjmn/Crossword-Puzzle/main/update.json"
    }
}
