package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.zoomSource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.data.EventSummary
import ru.wbsurf.club.data.absoluteUrl
import ru.wbsurf.club.ui.Badge
import ru.wbsurf.club.ui.DateBadge
import ru.wbsurf.club.ui.EmptyState
import ru.wbsurf.club.ui.Page
import ru.wbsurf.club.ui.Panel
import ru.wbsurf.club.ui.Segmented
import ru.wbsurf.club.ui.formatWeekdayTime
import ru.wbsurf.club.ui.loaded
import ru.wbsurf.club.ui.rememberLoad
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle
import java.time.LocalDate

private val filters = listOf("all" to "Все", "week" to "Неделя", "month" to "Месяц")

@Composable
fun EventsScreen(container: AppContainer, onOpen: (String) -> Unit) {
    var filter by rememberSaveable { mutableStateOf("all") }
    // Выбранный день календаря (epochDay); null — подберём сами, когда придут данные
    var picked by rememberSaveable { mutableStateOf<Long?>(null) }
    // Отметки «Вы записаны» зависят от входа — перезагружаем при входе и выходе.
    // Неделю и месяц считаем по датам сами: загружаем всё ближайшее
    val loggedIn = ru.wbsurf.club.ui.LocalAuth.current.loggedIn
    val loader = rememberLoad(loggedIn) { container.api.events("all") }

    Page("Мероприятия", refreshing = loader.refreshing, onRefresh = loader.reload) {
        item(key = "filters") { Segmented(filters, filter, { filter = it }, Modifier.padding(bottom = 4.dp)) }
        loaded(loader) { data ->
            if (filter == "all") {
                if (data.events.isEmpty()) item { EmptyState("Пока ничего не запланировано — следите за обновлениями.", Icons.Rounded.EventBusy) }
                else items(data.events, key = { it.id }) { EventCard(it, Modifier.zoomSource("event/${it.id}")) { onOpen(it.id) } }
            } else {
                val days = eventsByDay(data.events)
                val selected = picked?.let { LocalDate.ofEpochDay(it) } ?: defaultDay(days)
                val select: (LocalDate) -> Unit = { picked = it.toEpochDay() }
                item(key = "calendar-$filter") {
                    if (filter == "week") WeekCalendar(days, selected, select) else MonthCalendar(days, selected, select)
                }
                item(key = "day-title") {
                    Text(
                        dayTitle(selected), style = MaterialTheme.typography.titleLarge, color = Brand.Text,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                    )
                }
                val list = days[selected].orEmpty().sortedBy { it.date }
                if (list.isEmpty()) item(key = "empty-day") {
                    EmptyDay(days.keys.filter { it.isAfter(selected) }.minOrNull()) { select(it) }
                }
                else items(list, key = { "day-" + it.id }) { Box(Modifier.zoomSource("event/${it.id}")) { AgendaRow(it) { onOpen(it.id) } } }
            }
        }
    }
}

/** Статус записи резидента — капсулой поверх фото */
@Composable
fun StatusBadge(myStatus: String?, modifier: Modifier = Modifier, onImage: Boolean = true) {
    when (myStatus) {
        "paid" -> Badge("Вы записаны", Brand.Green, modifier, onImage)
        "pending" -> Badge("Ждёт оплаты", Brand.Amber, modifier, onImage)
    }
}

/**
 * Карточка мероприятия: фото с затемнением и заголовком капслоком поверх,
 * как плитки на сайте. Без фото — фирменное свечение.
 */
@Composable
fun EventCard(e: EventSummary, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Panel(modifier, onClick = onClick) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
            val img = absoluteUrl(e.imageUrl)
            if (img != null) {
                AsyncImage(img, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color(0xE6000000))))
            } else ru.wbsurf.club.ui.NoCover(Modifier.fillMaxSize())

            DateBadge(e.date, Modifier.align(Alignment.TopStart).padding(12.dp))
            StatusBadge(e.myStatus, Modifier.align(Alignment.TopEnd).padding(12.dp))
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                // На оранжевой плашке без обложки оранжевая подпись не видна
                if (e.category.isNotBlank()) Text(e.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (img != null) Brand.Orange else Color.White.copy(alpha = 0.85f))
                Text(e.title.uppercase(), style = displayStyle(26), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(formatWeekdayTime(e.date).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, color = Brand.Text)
                val meta = listOfNotNull(e.location, e.seatsLabel.ifBlank { null }).joinToString(" · ")
                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = Brand.Text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                e.priceLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (e.isFree) Brand.Green else Brand.Text,
                modifier = Modifier.clip(CircleShape).background(Brand.CardHigh).padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}
