// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.data

/** The subset of AliveSmusic's Song that the rear-screen UI renders. */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val artwork: String = "",
) {
    val key: String get() = id.toString()
}

enum class ColorExtractionMode(val prefValue: String) {
    OFF("off"),
    OKLAB("oklab"),
    MONET("monet");
}

enum class AppGlassMaterial(val preferenceValue: String) {
    GLASS("glass"),
    HYPER_GLASS("hyper_glass"),
    SOFT_GLASS("soft_glass"),
    ALIVE("alive"),
    SOLID("solid");
}

enum class LiquidGlassVersion(val number: Int) {
    V26(26),
    V27(27);
}
