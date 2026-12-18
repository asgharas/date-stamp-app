package com.luminalabs.datestamp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.ui.theme.Palette

/** What the overflow menu can do. Built once in the app shell and passed to each screen. */
data class MenuActions(
    val isPro: Boolean,
    val privacyRequired: Boolean,
    val onPro: () -> Unit,
    val onRestore: () -> Unit,
    val onPrivacy: () -> Unit,
)

/**
 * The overflow menu. Pro and restore live here (not as banners) so the paid upgrade is
 * always one tap away without nagging. "Privacy choices" shows only where the consent
 * form says the user must be able to reopen it (EEA, UK and similar regions).
 */
@Composable
fun AppMenu(actions: MenuActions, tint: Color = Palette.Ink) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_menu), tint = tint)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = Palette.PrintWhite,
        ) {
            if (actions.isPro) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_pro_owned), color = Palette.InkMid) },
                    onClick = { open = false },
                    enabled = false,
                )
            } else {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_pro)) },
                    onClick = { open = false; actions.onPro() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_restore)) },
                    onClick = { open = false; actions.onRestore() },
                )
            }
            if (actions.privacyRequired) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_privacy)) },
                    onClick = { open = false; actions.onPrivacy() },
                )
            }
        }
    }
}
