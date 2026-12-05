package app.ondea.ui

import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.CheckCircle
import app.ondea.data.Settings
import app.ondea.domain.OvulationAdvice
import app.ondea.domain.SignsCheck
import app.ondea.domain.acceptAdvice
import app.ondea.domain.keepOwnDay

import app.ondea.domain.isAfter
import app.ondea.domain.isBefore
import app.ondea.domain.minusDays
import app.ondea.domain.plusDays
import app.ondea.domain.toEpochDay
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.ondea.feedback.CrashLog
import app.ondea.feedback.Feedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.ondea.R
import app.ondea.domain.CycleEngine
import app.ondea.domain.FertilityChance
import app.ondea.domain.Detail
import app.ondea.domain.Forecast
import app.ondea.domain.Headline
import app.ondea.domain.Source
import app.ondea.domain.StatusTone
import app.ondea.domain.todayStatus
import app.ondea.domain.OvulationSource
import app.ondea.domain.PredictionBasis
import app.ondea.domain.Waiting
import app.ondea.ui.theme.CycleColors

@Composable
fun TodayScreen(vm: MainViewModel, s: UiState.Ready) {
    val engine = s.engine
    val today = engine.today
    val forecast = engine.forecast
    val entry = engine.dayInfo(today).entry
    var pickStart by rememberSaveable { mutableStateOf(false) }
    var confirmStop by rememberSaveable { mutableStateOf(false) }
    var suggestNew by rememberSaveable { mutableStateOf(false) }
    var explain by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CrashBanner()

        Text(
            today.long(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )

        val ringDescription = forecast?.let {
            stringResource(R.string.cycle_day, it.cycleDay) + ". " +
                stringResource(R.string.of_days, CycleEngine.days(engine.current!!.start, it.nextPeriod))
        } ?: stringResource(R.string.not_tracking_title)
        CycleRing(engine, Modifier.size(250.dp).clearAndSetSemantics { contentDescription = ringDescription }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (forecast != null) {
                    Text(stringResource(R.string.cycle_day_label), style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(forecast.cycleDay.toString(), style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        stringResource(R.string.of_days, CycleEngine.days(engine.current!!.start, forecast.nextPeriod)),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text("–", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.outline)
                }
            }
        }

        if (forecast == null) {
            Text(stringResource(R.string.not_tracking_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.not_tracking_text), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { pickStart = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(stringResource(R.string.new_cycle))
            }
        } else {
            Status(engine, forecast, onExplain = { explain = true })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val palette = CycleColors.current
                StatTile(stringResource(R.string.stat_fertile), forecast.fertileStart.dayMonth() + "–" + forecast.fertileEnd.dayMonth(), palette.fertile, weight = 1.6f)
                StatTile(stringResource(R.string.stat_ovulation), forecast.ovulation.dayMonth(), palette.ovulation)
                StatTile(stringResource(R.string.stat_next_period), forecast.nextPeriod.dayMonth(), palette.period)
            }
            engine.signsCheck()?.let { SignsCard(it) }
            engine.advice()?.let { AdviceCard(it, vm::updateSettings) }
            if (forecast.daysLate == 0) FertilityCard(forecast)
        }

        SectionCard(title = stringResource(R.string.morning_temperature), icon = Icons.Outlined.Thermostat) {
            key(today) {
                TemperatureInput(
                    date = today,
                    savedC = entry?.tempC,
                    fahrenheit = s.data.settings.fahrenheit,
                    lastTempC = engine.lastTemperature(),
                    onSave = { c -> vm.editEntry(today, R.string.msg_saved) { it.copy(tempC = c) } },
                )
            }
        }

        SectionCard(title = stringResource(R.string.todays_observations), icon = Icons.Outlined.EditNote) {
            DayDetails(entry) { change ->
                val before = entry?.flow ?: 0
                vm.editEntry(today, change = change)
                // A real period (not spotting) late in the cycle almost always means a new cycle.
                val after = change(entry ?: app.ondea.data.DayEntry(today.toEpochDay())).flow
                if (after >= 2 && before < 2 && (forecast == null || forecast.cycleDay > 10)) suggestNew = true
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(onClick = { pickStart = true }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.new_cycle))
            }
            if (forecast != null) {
                TextButton(onClick = { confirmStop = true }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.pause_tracking))
                }
            }
        }

        Text(
            stringResource(R.string.disclaimer_short),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
    }

    if (pickStart) {
        PastDatePickerDialog(today, today, onPicked = vm::startCycle, onDismiss = { pickStart = false })
    }
    if (explain && forecast != null) {
        OvulationSheet(
            engine = engine,
            onChange = vm::updateSettings,
            onDismiss = { explain = false },
        )
    }
    if (suggestNew) {
        ConfirmDialog(
            stringResource(R.string.new_cycle), stringResource(R.string.new_cycle_suggest),
            stringResource(R.string.start), onConfirm = { vm.startCycle(today) }, onDismiss = { suggestNew = false },
        )
    }
    if (confirmStop) {
        ConfirmDialog(
            stringResource(R.string.pause_tracking), stringResource(R.string.pause_confirm),
            stringResource(R.string.pause), onConfirm = vm::stopTracking, onDismiss = { confirmStop = false },
        )
    }
}

@Composable
private fun Status(engine: CycleEngine, f: Forecast, onExplain: () -> Unit) {
    val palette = CycleColors.current
    // The message itself is decided in shared code, identical on Android and iOS.
    val status = engine.todayStatus() ?: return
    val accent: Color = when (status.tone) {
        StatusTone.PERIOD -> palette.period
        StatusTone.OVULATION -> palette.ovulation
        StatusTone.PEAK -> palette.peak
        StatusTone.FERTILE -> palette.fertile
        StatusTone.CONFIRMING -> palette.confirm
        StatusTone.NEUTRAL -> MaterialTheme.colorScheme.primary
    }
    val headline = when (status.headline) {
        Headline.PERIOD_LATE -> pluralStringResource(R.plurals.period_late, status.headlineCount, status.headlineCount)
        Headline.FERTILE_IN -> pluralStringResource(R.plurals.fertile_in, status.headlineCount, status.headlineCount)
        Headline.OVULATION_CONFIRMED -> stringResource(R.string.ovulation_confirmed)
        Headline.PEAK_FERTILITY -> stringResource(R.string.peak_fertility)
        Headline.FERTILE_WINDOW -> stringResource(R.string.fertile_window)
        Headline.WAITING_FOR_SHIFT -> stringResource(R.string.waiting_for_shift)
        Headline.CONFIRMING -> stringResource(R.string.ovulation_probably_over)
    }
    val dates = status.detailDates.map { it.dayMonth() }.toTypedArray()
    val detail = when (status.detail) {
        Detail.MAYBE_PREGNANT -> stringResource(R.string.maybe_pregnant, status.detailNumber ?: 0)
        Detail.LATE_HINT -> stringResource(R.string.late_hint)
        Detail.OVULATED_ON -> stringResource(R.string.ovulated_on, *dates)
        Detail.EGGWHITE_TODAY -> stringResource(R.string.eggwhite_today)
        Detail.WAITING_MUCUS -> stringResource(R.string.waiting_mucus, *dates)
        Detail.AFTER_LH -> stringResource(R.string.waiting_temperature_after_lh, *dates)
        Detail.AFTER_MUCUS_PEAK -> stringResource(R.string.waiting_temperature_after_peak, *dates)
        Detail.FERTILE_UNTIL -> stringResource(R.string.fertile_until_confirmed, *dates)
        Detail.OVULATION_EXPECTED -> stringResource(R.string.ovulation_expected, *dates)
        Detail.WAITING_FOR_SHIFT -> stringResource(R.string.waiting_for_shift_text)
        Detail.TEMP_RISING -> stringResource(R.string.temp_rising, status.detailNumber ?: 1, *dates)
        Detail.MUCUS_SUGGESTS -> stringResource(R.string.mucus_suggests, *dates)
        Detail.MUCUS_MOVED -> stringResource(R.string.mucus_moved, *dates)
        Detail.OVULATION_LATE -> stringResource(R.string.ovulation_late, *dates)
    }
    val source = when (status.source) {
        Source.TEMPERATURE -> R.string.source_temperature
        Source.LH_TEST -> R.string.source_lh
        Source.MUCUS -> R.string.source_mucus
        Source.OWN_DAY -> R.string.source_setting
        Source.LEARNED -> R.string.source_prediction
        Source.TYPICAL -> R.string.source_typical
        Source.TEMP_RISING -> R.string.source_temp_rising
        Source.MUCUS_SIGN -> R.string.source_mucus_sign
        Source.LATE -> R.string.source_late
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(headline, style = MaterialTheme.typography.headlineSmall, color = accent, textAlign = TextAlign.Center)
        Text(detail, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Why a day after ovulation still counts as fertile: the end is not confirmed yet.
        if (status.tone == StatusTone.CONFIRMING) {
            Text(
                stringResource(R.string.confirming_today),
                Modifier.background(palette.confirmSoft, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        // Tapping the source explains the date and lets the user change it.
        Surface(onClick = onExplain, shape = CircleShape, color = accent.copy(alpha = 0.12f)) {
            Row(
                Modifier.padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(source), style = MaterialTheme.typography.labelMedium, color = accent)
                Icon(Icons.Outlined.Tune, stringResource(R.string.why_title), Modifier.size(16.dp), tint = accent)
            }
        }
    }
}

/**
 * Conception chance by day relative to ovulation (Wilcox et al., NEJM 1995), with today highlighted.
 * Bars rather than a single number make the shape of the fertile window easy to grasp.
 */
@Composable
private fun FertilityCard(f: Forecast) {
    val palette = CycleColors.current
    val offset = f.offsetFromOvulation
    val level = if (f.closed && offset > 0) FertilityChance.Level.LOW else FertilityChance.level(offset)
    val (levelText, color) = when (level) {
        FertilityChance.Level.HIGH -> stringResource(R.string.chance_high) to palette.peak
        FertilityChance.Level.MEDIUM -> stringResource(R.string.chance_medium) to palette.fertile
        FertilityChance.Level.LOW -> stringResource(R.string.chance_low) to MaterialTheme.colorScheme.outline
    }
    val pct = (FertilityChance.probability(offset) * 100).roundToInt()
    val description = if (pct > 0) stringResource(R.string.chance_percent, pct) else stringResource(R.string.chance_outside)

    SectionCard(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        title = stringResource(R.string.chance_title),
        icon = Icons.Outlined.Favorite,
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text(levelText, style = MaterialTheme.typography.headlineSmall, color = color)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                Modifier.height(72.dp).clearAndSetSemantics {},
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                FertilityChance.BY_DAY.forEachIndexed { i, p ->
                    val isToday = i - 5 == offset
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.width(18.dp).height((p / 0.33 * 52).dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                .background(if (isToday) palette.peak else palette.fertile.copy(alpha = 0.3f)),
                        )
                        Text(
                            if (i == 5) stringResource(R.string.ovulation_short) else (i - 5).toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) palette.peak else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Text(
            stringResource(if (f.ovulationSource.firm) R.string.chance_source else R.string.chance_source_predicted),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * After a cycle with signs, Ondea's learnt ovulation day may differ from the day used so far.
 * The user chooses; nothing changes on its own.
 */
@Composable
private fun AdviceCard(a: OvulationAdvice, onChange: ((Settings) -> Settings) -> Unit) {
    SectionCard(title = stringResource(R.string.advice_title), icon = Icons.Outlined.AutoGraph) {
        Text(
            stringResource(if (a.fromUser) R.string.advice_text_own else R.string.advice_text_typical, a.settingDay, a.learnedDay),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onChange { it.acceptAdvice(a) } }) { Text(stringResource(R.string.advice_use, a.learnedDay)) }
            TextButton(onClick = { onChange { it.keepOwnDay(a) } }) { Text(stringResource(R.string.advice_keep, a.settingDay)) }
        }
    }
}

/** Do temperature and mucus point to the same ovulation this cycle? */
@Composable
private fun SignsCard(c: SignsCheck) {
    val id = when (c.key) {
        "signs_disagree" -> R.string.signs_disagree
        "signs_agree_later" -> R.string.signs_agree_later
        "signs_agree_earlier" -> R.string.signs_agree_earlier
        else -> R.string.signs_agree
    }
    SectionCard(title = stringResource(R.string.signs_title),
        icon = if (c.agree) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber) {
        Text(stringResource(id, *c.dates.map { it.dayMonth() }.toTypedArray()), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Shown after a crash: offers to report it. The report holds only the technical error. */
@Composable
private fun CrashBanner() {
    val context = LocalContext.current
    var report by remember { mutableStateOf(CrashLog.pending(context)) }
    var choose by remember { mutableStateOf(false) }
    val text = report ?: return
    if (choose) {
        ReportSheet(Feedback.Kind.BUG, crash = text,
            onSent = { CrashLog.clear(context); report = null }, onDismiss = { choose = false })
    }
    SectionCard(title = stringResource(R.string.crash_title), icon = Icons.Outlined.BugReport) {
        Text(stringResource(R.string.crash_text), style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { choose = true }) { Text(stringResource(R.string.crash_report)) }
            TextButton(onClick = {
                CrashLog.clear(context)
                report = null
            }) { Text(stringResource(R.string.crash_dismiss)) }
        }
    }
}
