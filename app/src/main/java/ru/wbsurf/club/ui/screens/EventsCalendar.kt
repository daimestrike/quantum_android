package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.theme.scaled
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import ru.wbsurf.club.ui.GlassTint
import ru.wbsurf.club.ui.liquidGlass
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.wbsurf.club.data.EventSummary
import ru.wbsurf.club.data.absoluteUrl
import ru.wbsurf.club.ui.Msk
import ru.wbsurf.club.ui.NoCover
import ru.wbsurf.club.ui.Panel
import ru.wbsurf.club.ui.formatTime
import ru.wbsurf.club.ui.theme.Brand
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/*
 * Календарь мероприятий: неделя полосой, месяц сеткой. Дни с мероприятиями
 * отмечены точками, выбранный день — оранжевым, ниже — что в этот день.
 * Даты — по Москве, как в боте и панели.
 */

private val ru = Locale.forLanguageTag("ru")

fun todayMsk(): LocalDate = LocalDate.now(Msk)

/** Мероприятия по дням */
fun eventsByDay(events: List<EventSummary>): Map<LocalDate, List<EventSummary>> =
    events.mapNotNull { e -> runCatching { Instant.parse(e.date).atZone(Msk).toLocalDate() }.getOrNull()?.let { it to e } }
        .groupBy({ it.first }, { it.second })

/** С какого дня открыть календарь: сегодня, если в нём что-то есть, иначе ближайший день с мероприятием */
fun defaultDay(days: Map<LocalDate, List<EventSummary>>): LocalDate {
    val today = todayMsk()
    return days.keys.filter { !it.isBefore(today) }.minOrNull() ?: today
}

/** Первый день с мероприятиями в промежутке, иначе — его начало (или сегодня, если он внутри) */
fun pickIn(days: Map<LocalDate, List<EventSummary>>, from: LocalDate, to: LocalDate): LocalDate {
    val today = todayMsk()
    val start = if (!today.isBefore(from) && !today.isAfter(to)) today else from
    return days.keys.filter { !it.isBefore(start) && !it.isAfter(to) }.minOrNull() ?: start
}

private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
private fun weekdayShort(d: LocalDate) = cap(d.dayOfWeek.getDisplayName(TextStyle.SHORT, ru)).take(2)

/** «Среда, 18 ноября» */
fun dayTitle(d: LocalDate): String = cap(d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", ru)))

// ─── Неделя ──────────────────────────────────────────────────────────────────

@Composable
fun WeekCalendar(days: Map<LocalDate, List<EventSummary>>, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val monday = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val sunday = monday.plusDays(6)
    val title = if (monday.month == sunday.month) "${monday.dayOfMonth}–${sunday.dayOfMonth} ${sunday.format(DateTimeFormatter.ofPattern("MMMM", ru))}"
    else "${monday.format(DateTimeFormatter.ofPattern("d MMM", ru))} – ${sunday.format(DateTimeFormatter.ofPattern("d MMM", ru))}"

    Panel {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
            CalendarHeader(
                title,
                onPrev = { val m = monday.minusWeeks(1); onSelect(pickIn(days, m, m.plusDays(6))) },
                onNext = { val m = monday.plusWeeks(1); onSelect(pickIn(days, m, m.plusDays(6))) },
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (0L..6L).forEach { i ->
                    val d = monday.plusDays(i)
                    DayCell(d, selected, days[d].orEmpty().size, Modifier.weight(1f).height(72.dp.scaled()), weekday = weekdayShort(d)) { onSelect(d) }
                }
            }
        }
    }
}

// ─── Месяц ───────────────────────────────────────────────────────────────────

@Composable
fun MonthCalendar(days: Map<LocalDate, List<EventSummary>>, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val month = YearMonth.from(selected)
    val first = month.atDay(1)
    val gridStart = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weeks = ((month.atEndOfMonth().toEpochDay() - gridStart.toEpochDay()) / 7 + 1).toInt()

    Panel {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
            CalendarHeader(
                cap(first.format(DateTimeFormatter.ofPattern("LLLL yyyy", ru))),
                onPrev = { val m = month.minusMonths(1); onSelect(pickIn(days, m.atDay(1), m.atEndOfMonth())) },
                onNext = { val m = month.plusMonths(1); onSelect(pickIn(days, m.atDay(1), m.atEndOfMonth())) },
            )
            Spacer(Modifier.height(10.dp))
            Row {
                (0L..6L).forEach { i ->
                    Text(
                        weekdayShort(gridStart.plusDays(i)), style = MaterialTheme.typography.labelMedium,
                        color = if (i >= 5) Brand.Orange.copy(alpha = 0.8f) else Brand.Text3,
                        modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            repeat(weeks) { w ->
                Row(Modifier.padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0L..6L).forEach { i ->
                        val d = gridStart.plusDays(w * 7L + i)
                        if (d.month != month.month) Spacer(Modifier.weight(1f).aspectRatio(1f))
                        else DayCell(d, selected, days[d].orEmpty().size, Modifier.weight(1f).aspectRatio(1f)) { onSelect(d) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarHeader(title: String, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Brand.Text, modifier = Modifier.weight(1f))
        ArrowButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Назад", onPrev)
        Spacer(Modifier.width(6.dp))
        ArrowButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Вперёд", onNext)
    }
}

@Composable
private fun ArrowButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val tap = remember { MutableInteractionSource() }
    Box(Modifier.size(38.dp).liquidGlass(CircleShape, GlassTint.Clear, tap).clickable(tap, null, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = Brand.Text, modifier = Modifier.size(22.dp))
    }
}

/**
 * День: выбранный — оранжевым, сегодня — оранжевой обводкой, прошедшие — бледнее.
 * Точки снизу — сколько мероприятий (до трёх)
 */
@Composable
private fun DayCell(d: LocalDate, selected: LocalDate, count: Int, modifier: Modifier, weekday: String? = null, onClick: () -> Unit) {
    val isSelected = d == selected
    val today = todayMsk()
    val past = d.isBefore(today)
    val pop by animateFloatAsState(if (isSelected) 1f else 0.6f, spring(dampingRatio = 0.5f, stiffness = 380f), label = "day")
    val fg = when {
        isSelected -> Color.White
        past -> Brand.Text3
        d == today -> Brand.Orange
        else -> Brand.Text
    }
    val tap = remember { MutableInteractionSource() }
    Column(
        modifier
            // Выбранный день — оранжевая капля стекла, «впрыгивает» на место
            .then(if (isSelected) Modifier.graphicsLayer { scaleX = pop; scaleY = pop }.liquidGlass(RoundedCornerShape(16.dp), GlassTint.Orange, tap) else Modifier.clip(RoundedCornerShape(16.dp)))
            .then(if (d == today && !isSelected) Modifier.border(1.5.dp, Brand.Orange.copy(alpha = 0.5f), RoundedCornerShape(16.dp)) else Modifier)
            .clickable(tap, ripple(color = Brand.Orange), onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        weekday?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = if (isSelected) Color.White.copy(alpha = 0.85f) else Brand.Text3)
            Spacer(Modifier.height(2.dp))
        }
        Text(d.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (count > 0 || isSelected) FontWeight.Bold else FontWeight.Medium), color = fg)
        Row(Modifier.height(8.dp).padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(count.coerceAtMost(3)) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(if (isSelected) Color.White else if (past) Brand.Text3 else Brand.Orange))
            }
        }
    }
}

// ─── Что в выбранный день ────────────────────────────────────────────────────

/** Мероприятие строкой: обложка, время и категория, название, место */
@Composable
fun AgendaRow(e: EventSummary, onClick: () -> Unit) {
    Panel(onClick = onClick) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(16.dp))) {
                val img = absoluteUrl(e.imageUrl)
                if (img != null) AsyncImage(img, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else NoCover(Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    listOf(formatTime(e.date), e.category).filter { it.isNotBlank() }.joinToString(" · ").uppercase(),
                    style = MaterialTheme.typography.labelSmall, color = Brand.OrangeInk, maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(e.title, style = MaterialTheme.typography.titleMedium, color = Brand.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                e.location?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = Brand.Text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.priceLabel, style = MaterialTheme.typography.labelMedium, color = if (e.isFree) Brand.Green else Brand.Text2)
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(e.myStatus, onImage = false)
                }
            }
        }
    }
}

/** В выбранный день пусто — подсказываем ближайший день с мероприятием */
@Composable
fun EmptyDay(next: LocalDate?, onJump: (LocalDate) -> Unit) {
    Panel(color = Brand.Card) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("В этот день мероприятий нет", style = MaterialTheme.typography.bodyLarge, color = Brand.Text2)
            next?.let { d ->
                Spacer(Modifier.height(12.dp))
                val tap = remember { MutableInteractionSource() }
                Row(
                    Modifier.liquidGlass(CircleShape, GlassTint.Clear, tap).clickable(tap, null) { onJump(d) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Ближайшее — ${d.format(DateTimeFormatter.ofPattern("d MMMM", ru))}", style = MaterialTheme.typography.labelLarge, color = Brand.OrangeInk)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Brand.Orange, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
