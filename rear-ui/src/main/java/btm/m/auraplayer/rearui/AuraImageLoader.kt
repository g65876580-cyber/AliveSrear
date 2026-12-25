// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory

/** Gives the injected UI a Coil loader with both file fetchers and network support. */
internal object AuraImageLoader {
    @Volatile
    private var installed = false

    fun install() {
        if (installed) return
        synchronized(this) {
            if (installed) return
            installed = true
            runCatching {
                SingletonImageLoader.setSafe(object : SingletonImageLoader.Factory {
                    override fun newImageLoader(context: Context): ImageLoader {
                        val hasInternet = runCatching {
                            context.checkSelfPermission(Manifest.permission.INTERNET) ==
                                PackageManager.PERMISSION_GRANTED
                        }.getOrDefault(false)
                        return ImageLoader.Builder(context)
                            .components {
                                // The back-screen-center host has no INTERNET permission; letting
                                // Coil try a network artwork URL there crashes on DNS lookup.
                                if (hasInternet) add(OkHttpNetworkFetcherFactory())
                            }
                            .build()
                    }
                })
            }
        }
    }
}
