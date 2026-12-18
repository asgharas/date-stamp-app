package com.luminalabs.datestamp.ui.style

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.ui.components.AluDialog
import com.luminalabs.datestamp.ui.components.LcdDigits
import com.luminalabs.datestamp.ui.components.LcdWindow
import com.luminalabs.datestamp.ui.components.Rocker
import com.luminalabs.datestamp.ui.components.rememberDetent
import com.luminalabs.datestamp.ui.pick.DateLabels
import com.luminalabs.datestamp.ui.theme.EngravedLabel
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Sets one date for the photos that have none, the way a 2000s camera sets its clock:
 * year, month and day each in an LCD window with a − / + rocker (hold to repeat).
 * No calendar grid to hunt through, and no day after today can be chosen, since no photo
 * was taken in the future.
 */
@Composable
fun DateSetDialog(initial: LocalDate?, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val today = remember { LocalDate.now() }
    var epochDay by rememberSaveable { mutableStateOf((initial ?: today).toEpochDay()) }
    val date = LocalDate.ofEpochDay(epochDay)
    val context = LocalContext.current
    val detent = rememberDetent()

    fun set(next: LocalDate) {
        val clamped = when {
            next.isAfter(today) -> today
            next.year < MIN_YEAR -> LocalDate.of(MIN_YEAR, 1, 1)
            else -> next
        }
        if (clamped.toEpochDay() != epochDay) {
            detent()
            epochDay = clamped.toEpochDay()
        }
    }

    AluDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.date_title),
        body = stringResource(R.string.date_body),
        confirmLabel = stringResource(R.string.date_set),
        onConfirm = { onPick(date) },
        dismissLabel = stringResource(R.string.cancel),
    ) {
        Spacer(Modifier.height(4.dp))
        Text(
            DateLabels.full(context, date.atTime(12, 0)),
            fontFamily = UiFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = Palette.Engrave,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(14.dp))
        val year = stringResource(R.string.date_year)
        val month = stringResource(R.string.date_month)
        val day = stringResource(R.string.date_day)
        DateRow(
            label = year,
            value = date.year.toString(),
            spoken = date.year.toString(),
            canEarlier = date.year > MIN_YEAR,
            canLater = date.year < today.year,
            onEarlier = { set(date.minusYears(1)) },
            onLater = { set(date.plusYears(1)) },
        )
        DateRow(
            label = month,
            value = date.monthValue.toString().padStart(2, '0'),
            spoken = date.month.getDisplayName(TextStyle.FULL, Locale.getDefault()),
            canEarlier = date.year > MIN_YEAR || date.monthValue > 1,
            canLater = date.plusMonths(1).withDayOfMonth(1).let { !it.isAfter(today) },
            onEarlier = { set(date.minusMonths(1)) },
            onLater = { set(date.plusMonths(1)) },
        )
        DateRow(
            label = day,
            value = date.dayOfMonth.toString().padStart(2, '0'),
            spoken = date.dayOfMonth.toString(),
            canEarlier = date.isAfter(LocalDate.of(MIN_YEAR, 1, 1)),
            canLater = date.isBefore(today),
            onEarlier = { set(date.minusDays(1)) },
            onLater = { set(date.plusDays(1)) },
        )
    }
}

@Composable
private fun DateRow(
    label: String,
    value: String,
    spoken: String,
    canEarlier: Boolean,
    canLater: Boolean,
    onEarlier: () -> Unit,
    onLater: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label.uppercase(), style = EngravedLabel, modifier = Modifier.width(56.dp))
        LcdWindow(
            Modifier
                .widthIn(min = 72.dp)
                .semantics { contentDescription = "$label $spoken" },
        ) { LcdDigits(value, fontSize = 20.sp) }
        Spacer(Modifier.weight(1f))
        Rocker(
            onDecrease = onEarlier,
            onIncrease = onLater,
            canDecrease = canEarlier,
            canIncrease = canLater,
            decreaseLabel = stringResource(R.string.cd_earlier, label),
            increaseLabel = stringResource(R.string.cd_later, label),
        )
    }
}

private const val MIN_YEAR = 1900
