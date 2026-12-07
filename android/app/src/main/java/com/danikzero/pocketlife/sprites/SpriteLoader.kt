package com.danikzero.pocketlife.sprites

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

object SpriteLoader {
    const val FRAME_COUNT = 10
    const val WALK_FRAME_COUNT = 4
    const val BLINK_FRAME_COUNT = 10
    const val PICKUP_FRAME_COUNT = 5
    const val DRAG_FRAME_COUNT = 4
    const val RELEASE_FRAME_COUNT = 3
    const val JUMP_FRAME_COUNT = 10
    const val LIE_FRAME_COUNT = 2
    const val SLEEP_FRAME_COUNT = 8
    const val WAKE_FRAME_COUNT = 8
    const val SIT_FRAME_COUNT = 6

    fun loadBitmap(context: Context, path: String): Bitmap =
        context.assets.open(path).use { stream ->
            requireNotNull(BitmapFactory.decodeStream(stream)) { "Sprite inválido: $path" }
        }

    fun loadFrames(
        context: Context,
        folder: String,
        prefix: String,
        frameCount: Int = FRAME_COUNT,
    ): List<Bitmap> =
        (0 until frameCount).map { index ->
            loadBitmap(context, "$folder/${prefix}_${index.toString().padStart(2, '0')}.png")
        }

    fun loadImageBitmap(context: Context, path: String): ImageBitmap =
        loadBitmap(context, path).asImageBitmap()

    fun loadImageFrames(context: Context, folder: String, prefix: String): List<ImageBitmap> =
        loadFrames(context, folder, prefix).map(Bitmap::asImageBitmap)

    fun loadImageFrames(context: Context, folder: String, prefix: String, frameCount: Int): List<ImageBitmap> =
        loadFrames(context, folder, prefix, frameCount).map(Bitmap::asImageBitmap)
}
