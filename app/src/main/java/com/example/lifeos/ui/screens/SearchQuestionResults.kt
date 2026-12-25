package com.example.lifeos.ui.screens

import androidx.compose.runtime.mutableLongStateOf
import com.example.lifeos.domain.WorkAvailability
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.PlanAvailabilityFinder
import com.example.lifeos.domain.PlanInterval
import com.example.lifeos.domain.SearchQuestion
import com.example.lifeos.domain.SearchQuestionRules
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun WaitingQuestionResults(
    question: SearchQuestion.Waiting,
    tasks: List<Task>,
    people: List<Person>,
    onOpenTask: (Task) -> Unit,
) {
    var fromDay by rememberSaveable { mutableLongStateOf(question.from.toEpochDay()) }
    var throughDay by rememberSaveable { mutableLongStateOf(question.through.toEpochDay()) }
    var person by rememberSaveable { mutableStateOf(question.person) }
    val filters = SearchQuestion.Waiting(
        LocalDate.ofEpochDay(fromDay),
        LocalDate.ofEpochDay(throughDay),
        person,
    )
    val results = remember(filters, tasks, people) {
        SearchQuestionRules.waitingResults(filters, tasks, people)
    }
    val dayFormat = questionDateFormat()

    LazyColumn {
        item {
            QuestionControls(R.string.search_question_waiting) {
                QuestionDateField(R.string.search_question_from, filters.from) { fromDay = it.toEpochDay() }
                QuestionDateField(R.string.search_question_through, filters.through) { throughDay = it.toEpochDay() }
                OutlinedTextField(
                    value = person,
                    onValueChange = { person = it },
                    label = { Text(stringResource(R.string.search_question_person)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (filters.through < filters.from) {
            item { QuestionMessage(R.string.search_question_date_order) }
        } else if (results.isEmpty()) {
            item { QuestionMessage(R.string.search_question_no_waiting) }
        }
        items(results, key = { it.task.id }) { result ->
            val name = result.person?.displayName ?: stringResource(R.string.search_question_unknown_person)
            TextButton(onClick = { onOpenTask(result.task) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Text(result.task.title)
                    Text(
                        stringResource(
                            R.string.search_question_waiting_detail,
                            name,
                            result.task.date?.format(dayFormat).orEmpty(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
internal fun AvailabilityQuestionResults(
    question: SearchQuestion.Availability,
    tasks: List<Task>,
    onOpenSlot: (PlanInterval, Int) -> Unit,
    workAvailability: WorkAvailability,
) {
    var epochDay by rememberSaveable { mutableLongStateOf(question.date.toEpochDay()) }
    var duration by rememberSaveable { mutableStateOf(question.minutes.toString()) }
    val date = LocalDate.ofEpochDay(epochDay)
    val minutes = duration.toIntOrNull()?.takeIf { it in 1..SearchQuestionRules.MAX_DURATION_MINUTES }
    val intervals = remember(tasks, date, minutes, workAvailability) {
        minutes?.let { PlanAvailabilityFinder.forDay(tasks, date, it, 0, 0, workAvailability).availableIntervals }.orEmpty()
    }
    val locale = LocalConfiguration.current.locales[0]
    val timeFormat = remember(locale) { DateTimeFormatter.ofPattern("HH:mm", locale) }

    LazyColumn {
        item {
            QuestionControls(R.string.plan_availability_slots) {
                QuestionDateField(R.string.plan_availability_date, date) { epochDay = it.toEpochDay() }
                AvailabilityMinutesField(R.string.plan_availability_duration, duration, minutes == null) {
                    duration = it
                }
            }
        }
        if (minutes == null) {
            item { QuestionMessage(R.string.search_question_invalid_duration) }
        } else {
            if (intervals.isEmpty()) item { QuestionMessage(R.string.plan_availability_no_slots) }
            items(intervals, key = { it.start.toString() }) { interval ->
                TextButton(
                    onClick = { onOpenSlot(interval, minutes) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(R.string.search_question_open_slot, interval.display(timeFormat)),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionControls(title: Int, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun QuestionMessage(message: Int) {
    Text(stringResource(message), Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
}

@Composable
private fun QuestionDateField(label: Int, date: LocalDate, onDateChange: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val format = questionDateFormat()
    TextButton(onClick = { picking = true }) {
        Text(stringResource(label, date.format(format)))
    }
    if (picking) {
        PlanAvailabilityDatePicker(
            date = date,
            onDateChange = {
                onDateChange(it)
                picking = false
            },
            onClose = { picking = false },
        )
    }
}

@Composable
private fun questionDateFormat(): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
}
