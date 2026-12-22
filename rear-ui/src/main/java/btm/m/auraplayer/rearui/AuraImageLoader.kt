// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.content.Context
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
                    override fun newImageLoader(context: Context): ImageLoader =
                        ImageLoader.Builder(context)
                            .components { add(OkHttpNetworkFetcherFactory()) }
                            .build()
                })
            }
        }
    }
}
