package app.olauncher.day

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.os.CountDownTimer
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import app.olauncher.helper.DeepFocus
import app.olauncher.helper.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Keep one optional, downsampled photo per scene. No persistent gallery access,
// source URI, filenames or location metadata in the journal.
internal class ScenePhotos(private val activity: DayActivity) {
    var pending: String? = null
    private fun file(id: String) = File(activity.noBackupFilesDir, "scene-$id.jpg")

    private val choose = activity.registerForActivityResult(
        object : ActivityResultContracts.GetContent() {
            override fun createIntent(context: Context, input: String): Intent =
                super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
        }
    ) { uri ->
        val id = pending
        pending = null
        if (uri != null && id != null && uri.scheme == "content") activity.lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val picture = sample(uri)
                    val temp = File.createTempFile("photo", ".tmp", activity.noBackupFilesDir)
                    try {
                        check(temp.outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 86, it) })
                        check(temp.renameTo(file(id)))
                    } finally {
                        temp.delete()
                    }
                }.isSuccess
            }
            if (ok) activity.refresh() else activity.showToast("Couldn’t read that photo. Try a local JPEG.")
        }
    }

    private fun sample(uri: Uri): Bitmap {
        fun stream() = checkNotNull(activity.contentResolver.openInputStream(uri))
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inSampleSize = 1
        }
        stream().use { BitmapFactory.decodeStream(it, null, options) }
        require(options.outWidth > 0 && options.outHeight > 0)
        options.inSampleSize = photoSampleSize(options.outWidth, options.outHeight)
        options.inJustDecodeBounds = false
        val bitmap = checkNotNull(stream().use { BitmapFactory.decodeStream(it, null, options) })
        val exif = runCatching { stream().use { ExifInterface(it) } }.getOrNull() ?: return bitmap
        val matrix = Matrix().apply {
            if (exif.isFlipped) postScale(-1f, 1f)
            postRotate(exif.rotationDegrees.toFloat())
        }
        if (matrix.isIdentity) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun show(ui: DayViews, scene: Scene, edit: Boolean = true) {
        val picture = file(scene.id)
        if (picture.exists()) {
            val preview = ImageView(activity).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = scene.title
            }
            ui.addView(preview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                (activity.resources.displayMetrics.density * 168).toInt()))
            activity.lifecycleScope.launch {
                preview.setImageBitmap(withContext(Dispatchers.IO) { BitmapFactory.decodeFile(picture.path) })
            }
            if (edit) ui.link("Remove scene photo", "This removes the private copy for all dates.") {
                picture.delete()
                activity.refresh()
            }
        } else if (edit && !DeepFocus.isActive(activity)) {
            ui.link("Add a scene photo", "Optional   ·   One private copy for this scene across dates") {
                pending = scene.id
                try {
                    choose.launch("image/*")
                } catch (_: android.content.ActivityNotFoundException) {
                    pending = null
                    activity.showToast("A local image picker is unavailable.")
                }
            }
        }
    }
}

internal fun photoSampleSize(width: Int, height: Int): Int {
    var size = 1
    while (maxOf(width, height) / size > 1024) size *= 2
    return size
}

internal fun DayActivity.playScene() {
    val scenes = listOf(
        "My action" to (DayPlan.priorities(answers, book.day(date.minusDays(1))).first().ifBlank { scene.action }),
        "Why it matters" to (answers["outcome"] ?: scene.outcome),
        "The hard moment" to (answers["obstacle"] ?: scene.obstacle),
        "My response" to (answers["ifThen"] ?: scene.response)
    )
    val content = DayViews(this).apply { setBackgroundColor(ui.paper) }
    val scroll = ScrollView(this).apply { addView(content) }
    val dialog = AlertDialog.Builder(this).setView(scroll).setPositiveButton("Done", null).create()
    var current = -1
    val timer = object : CountDownTimer(60_000, 1000) {
        override fun onTick(left: Long) {
            val next = ((60_000 - left) / 15_000).toInt().coerceIn(scenes.indices)
            if (current == next) return
            current = next
            content.removeAllViews()
            content.section("${current + 1} of 4   ·   ${scenes[current].first}")
            content.progress(current + 1, scenes.size)
            photos.show(content, scene, edit = false)
            content.highlight(scenes[current].second)
            if (current == 3) content.note("Take the first step now.")
            scroll.scrollTo(0, 0)
            content.alpha = 0.55f
            content.animate().alpha(1f).setDuration(300).start()
        }
        override fun onFinish() { dialog.dismiss() }
    }
    val close = androidx.lifecycle.LifecycleEventObserver { _, event ->
        if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) dialog.dismiss()
    }
    lifecycle.addObserver(close)
    dialog.setOnDismissListener {
        timer.cancel()
        lifecycle.removeObserver(close)
    }
    dialog.show()
    timer.start()
}
