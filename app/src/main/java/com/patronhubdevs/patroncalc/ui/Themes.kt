package com.patronhubdevs.patroncalc.ui

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme

/** [palette] is null for themes resolved at runtime (System default, Material You). */
class ThemeSpec(val id: String, val name: String, val note: String, val palette: Palette?)

object Themes {
    const val SYSTEM = "system"
    const val DYNAMIC = "dynamic"
    /** Id used by installs from before themes existed ("dark" / "light" stay valid). */
    const val DEFAULT = "dark"

    val all: List<ThemeSpec> = listOf(
        ThemeSpec(SYSTEM, "System default", "Follows your device’s light / dark setting", null),
        ThemeSpec(DYNAMIC, "Material You", "Colours from your wallpaper (Android 12+)", null),
        ThemeSpec("dark", "Midnight", "Deep navy with electric blue", DarkPalette),
        ThemeSpec("amoled", "AMOLED Black", "True black, saves battery on OLED", AmoledPalette),
        ThemeSpec("ocean", "Ocean", "Deep sea with cyan highlights", OceanPalette),
        ThemeSpec("forest", "Forest", "Evergreen with fresh mint", ForestPalette),
        ThemeSpec("sunset", "Sunset", "Dusky plum with warm amber", SunsetPalette),
        ThemeSpec("aurora", "Aurora", "Night sky with violet glow", AuroraPalette),
        ThemeSpec("light", "Light", "Clean and bright", LightPalette),
        ThemeSpec("rose", "Rosé", "Soft blush with raspberry", RosePalette),
        ThemeSpec("sand", "Sand", "Warm paper with bronze", SandPalette),
    )

    val dynamicSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    /** Themes offered in the picker on this device. */
    fun available(): List<ThemeSpec> = all.filter { it.id != DYNAMIC || dynamicSupported }

    fun isValid(id: String): Boolean = all.any { it.id == id }

    fun nameOf(id: String): String = all.firstOrNull { it.id == id }?.name ?: "Midnight"

    /** Whether the resolved palette is dark; used for system-bar icon contrast. */
    fun isDark(id: String, systemDark: Boolean): Boolean = when (id) {
        SYSTEM, DYNAMIC -> systemDark
        else -> all.firstOrNull { it.id == id }?.palette?.dark ?: true
    }

    fun resolve(id: String, systemDark: Boolean, context: Context): Palette = when (id) {
        SYSTEM -> if (systemDark) DarkPalette else LightPalette
        DYNAMIC ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamic(context, systemDark)
            else if (systemDark) DarkPalette else LightPalette
        else -> all.firstOrNull { it.id == id }?.palette ?: DarkPalette
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun dynamic(context: Context, dark: Boolean): Palette {
        val s = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return Palette(
            bg = s.surface, panel = s.surfaceContainer, border = s.outlineVariant, text = s.onSurface,
            muted = s.onSurfaceVariant, button = s.surfaceContainerHigh, op = s.secondaryContainer,
            util = s.surfaceContainerHighest, accent = s.primary, onAccent = s.onPrimary, dark = dark,
        )
    }
}
