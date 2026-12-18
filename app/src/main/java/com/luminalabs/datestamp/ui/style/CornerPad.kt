package com.luminalabs.datestamp.ui.style

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.luminalabs.datestamp.stamp.StampPosition
import com.luminalabs.datestamp.ui.components.pressScale
import com.luminalabs.datestamp.ui.components.raisedKey
import com.luminalabs.datestamp.ui.components.rememberDetent
import com.luminalabs.datestamp.ui.theme.Palette

/**
 * Where the date sits, as a 3 × 3 pad of keys, like the multi-selector of a 2000s
 * compact. Each key shows a short bar in its own corner; the chosen key is pushed in and
 * its bar is lit LED orange. On a paper frame the date lives in the bottom border, so only
 * the bottom row can be pressed and the rows above stay dim.
 */
@Composable
fun CornerPad(
    selected: StampPosition,
    paperOnly: Boolean,
    onSelect: (StampPosition) -> Unit,
    modifier: Modifier = Modifier,
    key: Dp = 52.dp,
    gap: Dp = 6.dp,
) {
    Column(
        modifier
            .background(Brush.verticalGradient(listOf(Palette.AluLo, Palette.AluMid)), RoundedCornerShape(16.dp))
            .border(1.dp, Palette.AluEdge, RoundedCornerShape(16.dp))
            .padding(gap)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        (-1..1).forEach { v ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                (-1..1).forEach { h ->
                    val position = StampPosition.entries.first { it.h == h && it.v == v }
                    val enabled = !paperOnly || v == 1
                    val active = if (paperOnly) v == 1 && selected.h == h else selected == position
                    PadKey(
                        position = position,
                        active = active,
                        enabled = enabled,
                        size = key,
                        onClick = { onSelect(position) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PadKey(position: StampPosition, active: Boolean, enabled: Boolean, size: Dp, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val detent = rememberDetent()
    val label = stringResource(positionName(position))
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(size)
            .pressScale(interaction, 0.94f)
            .then(
                if (active) {
                    // Pushed in: dark well, lit bar.
                    Modifier
                        .background(Brush.verticalGradient(listOf(Palette.BezelLo, Palette.BezelMid)), shape)
                        .border(1.dp, Palette.SelectHi.copy(alpha = 0.7f), shape)
                } else {
                    Modifier.raisedKey(pressed, shape)
                },
            )
            .alpha(if (enabled) 1f else 0.38f)
            .selectable(
                selected = active,
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
            ) {
                if (!active) detent()
                onClick()
            }
            .semantics { contentDescription = label }
            .padding(9.dp),
        contentAlignment = BiasAlignment(position.h.toFloat(), position.v.toFloat()),
    ) {
        Box(
            Modifier
                .size(width = 16.dp, height = 4.dp)
                .then(if (active) Modifier.shadow(6.dp, RoundedCornerShape(2.dp), ambientColor = Palette.Led, spotColor = Palette.Led) else Modifier)
                .background(if (active) Palette.Led else Palette.EngraveLow, RoundedCornerShape(2.dp)),
        )
    }
}
