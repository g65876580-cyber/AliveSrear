// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.content.Context
import btm.m.auraplayer.AuraApplication
import btm.m.auraplayer.AuraViewModel
import btm.m.auraplayer.rearui.RearUiHostView

/** One media-session model shared by every mounted rear page in this process. */
internal object RearUiRuntime {
    private const val MODULE_PACKAGE = "btm.m.alivesmusic.rearhook"

    private var auraApp: AuraApplication? = null
    private var model: AuraViewModel? = null
    private var mediaHub: RearMediaHub? = null
    private var settingsBridge: RearSettingsBridge? = null

    fun hostView(context: Context): RearUiHostView {
        ensure(context)
        settingsBridge?.reload()
        return RearUiHostView(
            hostContext = context,
            modulePackage = MODULE_PACKAGE,
            auraApp = aurApp(),
            model = model(),
        )
    }

    private fun ensure(context: Context) {
        if (auraApp != null) return
        val app = AuraApplication()
        app.attachHost(context.applicationContext)
        val viewModel = AuraViewModel()
        auraApp = app
        model = viewModel
        mediaHub = RearMediaHub(context.applicationContext, viewModel) { packageName ->
            app.applyMediaPackage(packageName)
        }.also { it.start() }
        settingsBridge = RearSettingsBridge(context.applicationContext, app) { config ->
            mediaHub?.updateModuleConfig(config)
        }.also { it.start() }
    }

    private fun aurApp(): AuraApplication = requireNotNull(auraApp)

    private fun model(): AuraViewModel = requireNotNull(model)
}
