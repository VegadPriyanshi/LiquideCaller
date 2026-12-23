
package com.liquidcaller.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import java.util.concurrent.Executors
import kotlin.math.max

object WallpaperLoader {

    private val executor = Executors.newFixedThreadPool(2)

    private val mainHandler = Handler(Looper.getMainLooper())

    private val memoryCache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()
    ) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    fun loadInto(
        context: Context,
        imageView: ImageView,
        drawableRes: Int
    ) {
        imageView.post {

            val targetWidth = imageView.width.coerceAtLeast(1)
            val targetHeight = imageView.height.coerceAtLeast(1)

            val cacheKey =
                "${drawableRes}_${targetWidth}_${targetHeight}"

            imageView.tag = cacheKey

            val cachedBitmap = memoryCache.get(cacheKey)

            if (cachedBitmap != null) {
                imageView.setImageBitmap(cachedBitmap)
                return@post
            }

            imageView.setImageDrawable(null)

            val appContext = context.applicationContext

            executor.execute {

                try {
                    val options = BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }

                    BitmapFactory.decodeResource(
                        appContext.resources,
                        drawableRes,
                        options
                    )

                    options.inSampleSize = calculateSampleSize(
                        options.outWidth,
                        options.outHeight,
                        targetWidth,
                        targetHeight
                    )

                    options.inJustDecodeBounds = false
                    options.inPreferredConfig = Bitmap.Config.RGB_565

                    val bitmap = BitmapFactory.decodeResource(
                        appContext.resources,
                        drawableRes,
                        options
                    )

                    if (bitmap != null) {

                        memoryCache.put(cacheKey, bitmap)

                        mainHandler.post {

                            if (imageView.tag == cacheKey) {
                                imageView.setImageBitmap(bitmap)
                            }
                        }
                    }

                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun calculateSampleSize(
        imageWidth: Int,
        imageHeight: Int,
        targetWidth: Int,
        targetHeight: Int
    ): Int {

        var sampleSize = 1

        if (imageWidth <= 0 || imageHeight <= 0) {
            return sampleSize
        }

        while (
            imageWidth / (sampleSize * 2) >= targetWidth &&
            imageHeight / (sampleSize * 2) >= targetHeight
        ) {
            sampleSize *= 2
        }

        return max(1, sampleSize)
    }
}
