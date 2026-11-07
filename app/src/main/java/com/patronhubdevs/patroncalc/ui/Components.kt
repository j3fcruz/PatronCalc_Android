package com.patronhubdevs.patroncalc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class KeyKind { NORMAL, OPERATOR, UTILITY, EQUALS, SCIENCE }

/** Calculator key: rounded surface, 1dp border, accent border while pressed or selected. */
@Composable
fun CalcKey(
    label: String,
    pal: Palette,
    modifier: Modifier = Modifier,
    kind: KeyKind = KeyKind.NORMAL,
    fontSize: TextUnit = 20.sp,
    enabled: Boolean = true,
    selected: Boolean = false,
    description: String? = null,
    hPad: Dp = 0.dp,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(13.dp)
    val (bg, fg) = when (kind) {
        KeyKind.NORMAL -> pal.button to pal.text
        KeyKind.OPERATOR, KeyKind.SCIENCE -> pal.op to pal.text
        KeyKind.UTILITY -> pal.util to pal.text
        KeyKind.EQUALS -> pal.accent to pal.onAccent
    }
    val borderColor = if (pressed || selected) pal.accent else pal.border
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.35f)
            .clip(shape)
            .background(bg)
            .border(if (pressed || selected) 2.dp else 1.dp, borderColor, shape)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, fontSize = fontSize, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(horizontal = hPad))
    }
}

@Composable
fun HeaderButton(text: String, pal: Palette, description: String? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .heightIn(min = 40.dp)
            .clip(shape)
            .background(pal.button)
            .border(1.dp, pal.border, shape)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Three-dot "more options" button; the dots are drawn, so it never depends on font glyph support. */
@Composable
fun DotsButton(pal: Palette, description: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .size(40.dp)
            .clip(shape)
            .background(pal.button)
            .border(1.dp, pal.border, shape)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(pal.text)) }
        }
    }
}
