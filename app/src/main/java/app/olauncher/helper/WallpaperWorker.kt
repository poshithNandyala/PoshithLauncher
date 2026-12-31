package app.olauncher.helper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.MutableLiveData
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.olauncher.data.Constants
import app.olauncher.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.io.IOException
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.net.ssl.HttpsURLConnection

class WallpaperWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val prefs = Prefs(applicationContext)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!prefs.dailyWallpaper) return@withContext Result.success()
        val today = schedule(applicationContext, prefs)
        val target = imageFile(applicationContext)
        if (prefs.dailyWallpaperSlot == today.slot && target.isFile) return@withContext Result.success()

        val temp = File(target.parentFile, "$id.tmp")
        try {
            val start = Instant.ofEpochMilli(prefs.firstOpenTime).atZone(ZoneId.systemDefault()).toLocalDate()
            val feed = ByteArrayOutputStream()
            download(Constants.URL_WALLPAPERS, feed, 512 * 1024)
            val entry = JSONObject(feed.toString("UTF-8")).optJSONObject(today.feedKey(start))
            val url = entry?.optString(today.type).orEmpty().ifBlank {
                // Some calendar entries have no image for one of the themes.
                if (today.type == Constants.WALL_TYPE_DARK) Constants.URL_DEFAULT_DARK_WALLPAPER
                else Constants.URL_DEFAULT_LIGHT_WALLPAPER
            }
            ensureActive()
            temp.outputStream().use { download(url, it, 20 * 1024 * 1024) }
            // Validate a small preview before replacing the last good file.
            val preview = decode(temp, 128) ?: return@withContext Result.retry()
            preview.recycle()
            ensureActive()
            if (prefs.dailyWallpaper && today == schedule(applicationContext, prefs)) {
                if (!temp.renameTo(target)) return@withContext Result.retry()
                prefs.dailyWallpaperSlot = today.slot
                updated.postValue(Unit)
            }
            Result.success()
        } catch (_: IOException) {
            Result.retry()
        } catch (_: JSONException) {
            Result.retry()
        } finally {
            temp.delete()
        }
    }

    private fun download(address: String, output: OutputStream, limit: Int) {
        val connection = URL(address).openConnection() as? HttpsURLConnection
            ?: throw IOException("Wallpaper requires HTTPS")
        try {
            connection.connectTimeout = 12_000
            connection.readTimeout = 20_000
            if (connection.responseCode !in 200..299 || connection.contentLength > limit) {
                throw IOException("Wallpaper unavailable")
            }
            connection.inputStream.use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > limit) throw IOException("Wallpaper exceeds size limit")
                    output.write(buffer, 0, count)
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        val updated = MutableLiveData<Unit>()

        internal fun schedule(context: Context, prefs: Prefs): WallpaperSchedule {
            val dark = when (prefs.appTheme) {
                AppCompatDelegate.MODE_NIGHT_YES -> true
                AppCompatDelegate.MODE_NIGHT_NO -> false
                else -> context.isDarkThemeOn()
            }
            return WallpaperSchedule(LocalDate.now(), if (dark) Constants.WALL_TYPE_DARK else Constants.WALL_TYPE_LIGHT)
        }

        private fun imageFile(context: Context) = File(context.noBackupFilesDir, "daily-wallpaper")

        internal fun cachedImage(context: Context) = decode(imageFile(context))

        private fun decode(file: File, maxSide: Int = 2560): Bitmap? {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, options)
            if (options.outWidth <= 0 || options.outHeight <= 0) return null
            options.inJustDecodeBounds = false
            options.inSampleSize = 1
            while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > maxSide) {
                options.inSampleSize *= 2
            }
            return BitmapFactory.decodeFile(file.path, options)
        }
    }
}
