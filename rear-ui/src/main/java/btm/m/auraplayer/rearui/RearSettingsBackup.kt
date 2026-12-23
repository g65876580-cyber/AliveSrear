// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.content.Context
import android.net.Uri
import btm.m.auraplayer.rear.RearScreenCodec
import btm.m.auraplayer.rear.RearScreenConfig
import org.json.JSONObject

data class RearSettingsBackup(
    val rearConfig: RearScreenConfig,
    val moduleConfig: RearModuleConfig,
)

/** JSON backup of user settings only: no font binary, lyric cache or signing material. */
object RearSettingsBackupCodec {
    private const val APP_ID = "AliveSrear"
    private const val SCHEMA = 1

    fun encode(rearConfig: RearScreenConfig, moduleConfig: RearModuleConfig): String {
        // The font file is intentionally not exported; never restore a dangling font revision.
        val portableRear = rearConfig.copy(lyricFontName = "", lyricFontRevision = 0L)
        val portableModule = moduleConfig.copy(lyricSearchRevision = 0L)
        return JSONObject()
            .put("app", APP_ID)
            .put("schema", SCHEMA)
            .put("exportedAt", System.currentTimeMillis())
            .put("rearScreen", JSONObject(RearScreenCodec.encode(portableRear)))
            .put("moduleConfig", JSONObject(RearModuleConfigCodec.encode(portableModule)))
            .toString(2)
    }

    /** Null for anything that is not an AliveSrear settings backup of a supported schema. */
    fun decode(text: String): RearSettingsBackup? {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return null
        if (root.optString("app") != APP_ID) return null
        if (root.optInt("schema", -1) !in 1..SCHEMA) return null
        val rear = root.optJSONObject("rearScreen") ?: return null
        val module = root.optJSONObject("moduleConfig") ?: return null
        return RearSettingsBackup(
            rearConfig = RearScreenCodec.decode(rear.toString()),
            moduleConfig = RearModuleConfigCodec.decode(module.toString()),
        )
    }
}

/** Reads and validates a picked backup without trusting its size or contents. */
fun readSettingsBackup(context: Context, uri: Uri): RearSettingsBackup? = runCatching {
    val text = context.contentResolver.openInputStream(uri)
        ?.bufferedReader(Charsets.UTF_8)
        ?.use { reader ->
            val out = StringBuilder()
            val buffer = CharArray(4096)
            var total = 0
            while (true) {
                val count = reader.read(buffer)
                if (count < 0) break
                total += count
                if (total > MAX_SETTINGS_BACKUP_CHARS) return@runCatching null
                out.append(buffer, 0, count)
            }
            out.toString()
        } ?: return@runCatching null
    RearSettingsBackupCodec.decode(text)
}.getOrNull()

private const val MAX_SETTINGS_BACKUP_CHARS = 512 * 1024
