package com.expressive.keyboard

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Material Keyboard: video anime bawaan (assets/animes/animeN.mp4 + animeN.jpg sebagai gambar kecil).
 * Memilih satu menyalin videonya sebagai latar keyboard, lewat jalur yang sama dengan video dari galeri.
 */
internal object AnimeBackgrounds {
    val names: List<String> by lazy { listOf("anime1", "anime2", "anime3", "anime4", "anime5") }

    fun thumbnail(context: Context, name: String): ImageBitmap? = runCatching {
        context.assets.open("animes/$name.jpg").use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
    }.getOrNull()

    /** Menyalin video dari assets ke cache, lalu memasangnya sebagai latar. Dipanggil di luar thread UI. */
    fun apply(context: Context, name: String): Boolean = runCatching {
        val tmp = File(context.cacheDir, "anime_bg_$name.mp4")
        if (!tmp.exists() || tmp.length() < 1024) {
            context.assets.open("animes/$name.mp4").use { input -> tmp.outputStream().use { input.copyTo(it) } }
        }
        val ok = importBackgroundVideo(context, Uri.fromFile(tmp))
        tmp.delete()
        if (ok) KeyboardPrefs.setBackgroundImage(context, video = true)
        ok
    }.getOrDefault(false)
}

@Composable
internal fun AnimeBackgroundPicker() {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<String?>(null) }
    Text(
        tr("Anime video backgrounds"),
        style = MaterialTheme.typography.titleSmall,
        color = cs.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
    )
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(AnimeBackgrounds.names) { name ->
            val thumb by produceState<ImageBitmap?>(null, name) {
                value = withContext(Dispatchers.IO) { AnimeBackgrounds.thumbnail(context, name) }
            }
            Box(
                Modifier
                    .width(72.dp)
                    .height(128.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.dp, if (busy == name) cs.primary else cs.outlineVariant, RoundedCornerShape(16.dp))
                    .clickable(enabled = busy == null) {
                        busy = name
                        scope.launch {
                            val ok = withContext(Dispatchers.IO + NonCancellable) { AnimeBackgrounds.apply(context, name) }
                            busy = null
                            Toast.makeText(
                                context,
                                tr(if (ok) "Anime background set" else "Could not set the video background"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                thumb?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                if (busy == name) LoadingIndicator()
            }
        }
    }
}
