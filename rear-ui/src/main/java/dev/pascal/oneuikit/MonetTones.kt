// SPDX-License-Identifier: AGPL-3.0-or-later
package dev.pascal.oneuikit

/** Minimal One-UI palette carrier used by the cloned player UI. */
class MonetTones(
    val background: Int,
    val card: Int,
    val cardAlt: Int,
    val text: Int,
    val subText: Int,
    val divider: Int,
    val accent: Int,
    val accentDeep: Int,
    val onAccent: Int,
    val chip: Int,
    val onChip: Int,
    val track: Int,
    val segmentTrack: Int = track,
    val segmentThumb: Int = accent,
) {
    companion object {
        fun fromSeed(seed: Int, dark: Boolean): MonetTones = MonetTones(
            background = if (dark) 0xFF121212.toInt() else 0xFFF7F7F9.toInt(),
            card = if (dark) 0xFF1F1F1F.toInt() else 0xFFFFFFFF.toInt(),
            cardAlt = if (dark) 0xFF2A2A2A.toInt() else 0xFFF0F0F4.toInt(),
            text = if (dark) 0xFFF0F0F0.toInt() else 0xFF1A1A1A.toInt(),
            subText = if (dark) 0xFFA8A8A8.toInt() else 0xFF6B6B6B.toInt(),
            divider = if (dark) 0xFF333333.toInt() else 0xFFE0E0E0.toInt(),
            accent = seed or 0xFF000000.toInt(),
            accentDeep = seed or 0xFF000000.toInt(),
            onAccent = 0xFFFFFFFF.toInt(),
            chip = if (dark) 0xFF2E2E2E.toInt() else 0xFFE8E8EC.toInt(),
            onChip = if (dark) 0xFFF0F0F0.toInt() else 0xFF1A1A1A.toInt(),
            track = if (dark) 0xFF3A3A3A.toInt() else 0xFFD8D8D8.toInt(),
        )
    }
}
