package com.pokescan.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File

class PokeScanApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {

        val cacheDirectory = File(cacheDir, "pokemon_images")

        val okHttpClient = OkHttpClient.Builder()
            .cache(
                Cache(
                    directory = cacheDirectory,
                    maxSize = 200L * 1024 * 1024
                )
            )
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .crossfade(true)
            .build()
    }
}