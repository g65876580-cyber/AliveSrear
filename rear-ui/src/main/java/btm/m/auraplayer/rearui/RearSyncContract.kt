// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

/** Shared contract between the module app UI and the injected back-screen process. */
object RearSyncContract {
    const val AUTHORITY = "btm.m.alivesmusic.rearhook.data"
    const val SETTINGS_URI = "content://$AUTHORITY/settings"
}
