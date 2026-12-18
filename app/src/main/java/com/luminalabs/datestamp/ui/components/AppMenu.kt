package com.luminalabs.datestamp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily

/** What the overflow menu can do. Built once in the app shell and passed to each screen. */
data class MenuActions(
    val isPro: Boolean,
    val privacyRequired: Boolean,
    val onPro: () -> Unit,
    val onRestore: () -> Unit,
    val onPrivacy: () -> Unit,
)

/**
 * The overflow menu: a round key on the body that opens a small dark screen menu. Pro and
 * restore live here (not as banners) so the paid upgrade is always one tap away without
 * nagging. "Privacy choices" shows only where the consent form says the user must be able
 * to reopen it (EEA, UK and similar regions).
 */
@Composable
fun AppMenu(actions: MenuActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        RoundKey(
            icon = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.action_menu),
            onClick = { open = true },
        )
        val shape = RoundedCornerShape(12.dp)
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = shape,
            containerColor = Palette.BezelMid,
            border = BorderStroke(1.dp, Palette.BezelRim),
        ) {
            if (actions.isPro) {
                MenuRow(stringResource(R.string.menu_pro_owned), enabled = false, lit = true) { open = false }
            } else {
                MenuRow(stringResource(R.string.menu_pro)) { open = false; actions.onPro() }
                MenuRow(stringResource(R.string.menu_restore)) { open = false; actions.onRestore() }
            }
            if (actions.privacyRequired) {
                MenuRow(stringResource(R.string.menu_privacy)) { open = false; actions.onPrivacy() }
            }
        }
    }
}

@Composable
private fun MenuRow(text: String, enabled: Boolean = true, lit: Boolean = false, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, fontFamily = UiFamily, fontSize = 15.sp) },
        onClick = onClick,
        enabled = enabled,
        leadingIcon = {
            LedDot(color = Palette.BlueLed, lit = lit, size = 7.dp)
        },
        colors = MenuDefaults.itemColors(
            textColor = Palette.Osd,
            disabledTextColor = Palette.OsdMid,
        ),
    )
}
