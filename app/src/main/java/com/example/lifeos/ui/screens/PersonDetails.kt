package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonSpecialDay
import com.example.lifeos.domain.model.PersonSpecialDayKind
import com.example.lifeos.domain.model.PrivateGiftIdea
import com.example.lifeos.domain.model.annualSpecialDays
import java.text.NumberFormat
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency

@Composable
internal fun PersonDetails(person: Person, onEdit: () -> Unit) {
    val today = LocalDate.now()
    Text(stringResource(R.string.person_special_days), style = MaterialTheme.typography.labelLarge)
    person.annualSpecialDays().map { it to it.nextOnOrAfter(today) }.sortedBy { it.second }
        .forEach { (day, date) ->
            Text(stringResource(
                R.string.person_detail_pair,
                specialDayTitle(day, date),
                date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
            ))
        }
    Text(stringResource(R.string.person_private_gifts), style = MaterialTheme.typography.labelLarge)
    person.privateGiftIdeas.forEach { Text(giftSummary(it)) }
    TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
}

@Composable
internal fun specialDayTitle(day: PersonSpecialDay, date: LocalDate? = null): String {
    val title = day.label ?: stringResource(day.kind.labelRes)
    val age = date?.let(day::yearsElapsed)
    return if (day.kind == PersonSpecialDayKind.BIRTHDAY && age != null) {
        stringResource(R.string.person_birthday_age, title, age)
    } else title
}

private val PersonSpecialDayKind.labelRes: Int
    get() = when (this) {
        PersonSpecialDayKind.BIRTHDAY -> R.string.person_day_birthday
        PersonSpecialDayKind.ANNIVERSARY -> R.string.person_day_anniversary
        PersonSpecialDayKind.OTHER -> R.string.person_day_other
    }

@Composable
private fun giftSummary(gift: PrivateGiftIdea): String {
    val status = stringResource(if (gift.purchased) R.string.person_gift_purchased else R.string.person_gift_planned)
    val title = gift.budget?.let {
        val format = NumberFormat.getCurrencyInstance().apply { currency = Currency.getInstance("TRY") }
        stringResource(R.string.person_detail_pair, gift.title, format.format(it))
    } ?: gift.title
    return stringResource(R.string.person_detail_pair, title, status)
}

@Composable
internal fun PersonDetailsFields(
    specialDays: List<PersonSpecialDay>,
    gifts: List<PrivateGiftIdea>,
    onSpecialDaysChange: (List<PersonSpecialDay>) -> Unit,
    onGiftsChange: (List<PrivateGiftIdea>) -> Unit,
) {
    var dayIndex by remember { mutableStateOf<Int?>(null) }
    var giftIndex by remember { mutableStateOf<Int?>(null) }

    Text(stringResource(R.string.person_special_days), style = MaterialTheme.typography.titleSmall)
    specialDays.forEachIndexed { index, day ->
        TextButton(onClick = { dayIndex = index }) {
            val date = listOfNotNull(day.monthDay.dayOfMonth, day.monthDay.monthValue, day.year).joinToString("/")
            Text(stringResource(R.string.person_detail_pair, specialDayTitle(day), date))
        }
    }
    TextButton(onClick = { dayIndex = specialDays.size }) { Text(stringResource(R.string.person_add_special_day)) }
    Text(stringResource(R.string.person_private_gifts), style = MaterialTheme.typography.titleSmall)
    gifts.forEachIndexed { index, gift ->
        TextButton(onClick = { giftIndex = index }) { Text(giftSummary(gift)) }
    }
    TextButton(onClick = { giftIndex = gifts.size }) { Text(stringResource(R.string.person_add_gift)) }

    dayIndex?.let { index ->
        SpecialDayDialog(
            initial = specialDays.getOrNull(index),
            existingDays = specialDays.filterIndexed { i, _ -> i != index },
            onDismiss = { dayIndex = null },
            onChange = { day ->
                onSpecialDaysChange(specialDays.editDetail(index, day))
                dayIndex = null
            },
        )
    }
    giftIndex?.let { index ->
        GiftIdeaDialog(
            initial = gifts.getOrNull(index),
            onDismiss = { giftIndex = null },
            onChange = { gift ->
                onGiftsChange(gifts.editDetail(index, gift))
                giftIndex = null
            },
        )
    }
}

private fun <T : Any> List<T>.editDetail(index: Int, value: T?): List<T> = toMutableList().apply {
    when {
        value == null -> removeAt(index)
        index == size -> add(value)
        else -> set(index, value)
    }
}

@Composable
private fun SpecialDayDialog(
    initial: PersonSpecialDay?,
    existingDays: List<PersonSpecialDay>,
    onDismiss: () -> Unit,
    onChange: (PersonSpecialDay?) -> Unit,
) {
    var kind by rememberSaveable { mutableStateOf(initial?.kind ?: PersonSpecialDayKind.BIRTHDAY) }
    var showKinds by remember { mutableStateOf(false) }
    var date by rememberSaveable {
        mutableStateOf(initial?.let { "${it.monthDay.dayOfMonth}/${it.monthDay.monthValue}" }.orEmpty())
    }
    var year by rememberSaveable { mutableStateOf(initial?.year?.toString().orEmpty()) }
    var label by rememberSaveable { mutableStateOf(initial?.label.orEmpty()) }

    val parsedDate = runCatching {
        val parts = date.trim().split('/')
        require(parts.size == 2)
        MonthDay.of(parts[1].toInt(), parts[0].toInt())
    }.getOrNull()
    val parsedYear = year.toIntOrNull()
    val invalidDate = date.isNotBlank() && parsedDate == null
    val invalidYear = year.isNotBlank() && (parsedYear == null || parsedYear !in 1..9999 ||
        parsedDate?.isValidYear(parsedYear) == false)
    val customLabel = label.trim().takeIf { kind == PersonSpecialDayKind.OTHER }
    val draft = parsedDate?.takeIf { !invalidYear && customLabel?.isBlank() != true }
        ?.let { PersonSpecialDay(kind, it, parsedYear, customLabel) }
    val duplicate = draft != null && existingDays.any {
        it.kind == draft.kind && it.monthDay == draft.monthDay && it.label == draft.label
    }

    DetailDialog(R.string.person_special_day, initial != null, draft != null && !duplicate, onDismiss,
        onRemove = { onChange(null) }, onSave = { onChange(draft) },
    ) {
        Box {
            TextButton(onClick = { showKinds = true }) { Text(stringResource(kind.labelRes)) }
            DropdownMenu(expanded = showKinds, onDismissRequest = { showKinds = false }) {
                PersonSpecialDayKind.entries.forEach { option ->
                    DropdownMenuItem(text = { Text(stringResource(option.labelRes)) }, onClick = {
                        kind = option
                        showKinds = false
                    })
                }
            }
        }
        if (kind == PersonSpecialDayKind.OTHER) {
            OutlinedTextField(label, { label = it }, label = {
                Text(stringResource(R.string.person_day_name))
            }, singleLine = true)
        }
        OutlinedTextField(date, { date = it }, label = {
            Text(stringResource(R.string.person_day_date))
        }, isError = invalidDate, singleLine = true)
        OutlinedTextField(year, { year = it.filter { char -> char in '0'..'9' }.take(4) }, label = {
            Text(stringResource(R.string.person_day_optional_year))
        }, isError = invalidYear, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        if (duplicate || invalidDate || invalidYear) {
            Text(
                stringResource(if (duplicate) R.string.person_day_duplicate else R.string.person_day_invalid),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun GiftIdeaDialog(
    initial: PrivateGiftIdea?,
    onDismiss: () -> Unit,
    onChange: (PrivateGiftIdea?) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var budget by rememberSaveable { mutableStateOf(initial?.budget?.toPlainString().orEmpty()) }
    var purchased by rememberSaveable { mutableStateOf(initial?.purchased ?: false) }
    val amountText = budget.trim().replace(',', '.')
    val amount = amountText.toBigDecimalOrNull()?.takeIf {
        it.signum() >= 0 && it.scale() in 0..2 && amountText.all { c -> c in '0'..'9' || c == '.' }
    }
    val validBudget = budget.isBlank() || amount != null

    DetailDialog(R.string.person_gift_idea, initial != null, title.isNotBlank() && validBudget, onDismiss,
        onRemove = { onChange(null) },
        onSave = { onChange(PrivateGiftIdea(title.trim(), amount, purchased)) },
    ) {
        OutlinedTextField(title, { title = it }, label = {
            Text(stringResource(R.string.person_gift_idea))
        }, singleLine = true)
        OutlinedTextField(
            value = budget,
            onValueChange = { budget = it },
            label = { Text(stringResource(R.string.person_gift_budget)) },
            supportingText = if (!validBudget) {
                { Text(stringResource(R.string.person_gift_invalid_budget)) }
            } else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = !validBudget,
            singleLine = true,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = purchased, onCheckedChange = { purchased = it })
            Text(stringResource(R.string.person_gift_purchased))
        }
    }
}

@Composable
private fun DetailDialog(
    titleRes: Int,
    canRemove: Boolean,
    canSave: Boolean,
    onDismiss: () -> Unit,
    onRemove: () -> Unit,
    onSave: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { content() }
        },
        confirmButton = {
            Button(onClick = onSave, enabled = canSave) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            if (canRemove) {
                TextButton(onClick = onRemove) { Text(stringResource(R.string.person_remove_detail)) }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
