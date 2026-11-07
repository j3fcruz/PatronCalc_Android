package com.patronhubdevs.patroncalc.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Colour tokens for one theme. [onAccent] is the label colour drawn on [accent] (the "=" key). */
@Immutable
class Palette(
    val bg: Color, val panel: Color, val border: Color, val text: Color, val muted: Color,
    val button: Color, val op: Color, val util: Color, val accent: Color,
    val onAccent: Color = Color.White,
    val dark: Boolean = true,
)

/** Hex helper: c(0x0B1120) -> opaque colour. */
private fun c(rgb: Long) = Color(0xFF000000 or rgb)

val DarkPalette = Palette(
    bg = c(0x0B1120), panel = c(0x151F35), border = c(0x293B59), text = c(0xF6F9FF), muted = c(0x92A9CE),
    button = c(0x1C2B45), op = c(0x243D5D), util = c(0x273249), accent = c(0x2279EA), dark = true,
)

val LightPalette = Palette(
    bg = c(0xF1F5FB), panel = c(0xFFFFFF), border = c(0xC8D5E6), text = c(0x17233A), muted = c(0x576B89),
    button = c(0xE4EBF6), op = c(0xCCE1F8), util = c(0xDBE5F2), accent = c(0x1765CC), dark = false,
)

val AmoledPalette = Palette(
    bg = c(0x000000), panel = c(0x0E0E11), border = c(0x26262C), text = c(0xFFFFFF), muted = c(0x9696A3),
    button = c(0x17171C), op = c(0x1B2740), util = c(0x202026), accent = c(0x4C94FF), onAccent = c(0x04112B), dark = true,
)

val OceanPalette = Palette(
    bg = c(0x06161F), panel = c(0x0C2431), border = c(0x164257), text = c(0xE8F7FB), muted = c(0x86BACB),
    button = c(0x0F2E3D), op = c(0x11465B), util = c(0x143848), accent = c(0x18C4D8), onAccent = c(0x03161C), dark = true,
)

val ForestPalette = Palette(
    bg = c(0x08140E), panel = c(0x0F2218), border = c(0x1F3B2B), text = c(0xEAF6EE), muted = c(0x8DB59D),
    button = c(0x14301F), op = c(0x1B4A31), util = c(0x183828), accent = c(0x3DDC84), onAccent = c(0x04140A), dark = true,
)

val SunsetPalette = Palette(
    bg = c(0x1A0F14), panel = c(0x261620), border = c(0x4A2B3A), text = c(0xFFF1EA), muted = c(0xC9A0A8),
    button = c(0x33202A), op = c(0x4A2A33), util = c(0x3A2530), accent = c(0xFF8A4C), onAccent = c(0x1F0D05), dark = true,
)

val AuroraPalette = Palette(
    bg = c(0x0F0B1F), panel = c(0x181331), border = c(0x2E2658), text = c(0xF3EFFF), muted = c(0xACA2DB),
    button = c(0x211A44), op = c(0x352B6E), util = c(0x2A2257), accent = c(0x9B7BFF), onAccent = c(0x120B2E), dark = true,
)

val RosePalette = Palette(
    bg = c(0xFFF5F7), panel = c(0xFFFFFF), border = c(0xF0CCD6), text = c(0x3A1F2A), muted = c(0x85596B),
    button = c(0xFBE6EC), op = c(0xF6CFDB), util = c(0xF3DCE4), accent = c(0xC2255C), dark = false,
)

val SandPalette = Palette(
    bg = c(0xF7F3EC), panel = c(0xFFFFFF), border = c(0xE2D8C6), text = c(0x2B2417), muted = c(0x72664F),
    button = c(0xEFE7D8), op = c(0xE3D6BC), util = c(0xE9DFCC), accent = c(0x8F5509), dark = false,
)
