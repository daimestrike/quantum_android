package ru.wbsurf.club.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import ru.wbsurf.club.ui.theme.Brand
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Все времена — по Москве, как в боте и панели */
val Msk: ZoneId = ZoneId.of("Europe/Moscow")
private val ru = Locale.forLanguageTag("ru")

private fun parse(iso: String) = runCatching { Instant.parse(iso).atZone(Msk) }.getOrNull()
private fun fmt(iso: String, pattern: String) = parse(iso)?.format(DateTimeFormatter.ofPattern(pattern, ru)) ?: ""

/** «17 ноября, пн · 19:00» */
fun formatEventDate(iso: String): String = fmt(iso, "d MMMM, EE · HH:mm")
/** «понедельник, 19:00» */
fun formatWeekdayTime(iso: String): String = fmt(iso, "EEEE, HH:mm")
fun formatDay(iso: String): String = fmt(iso, "d MMMM yyyy")
fun formatDayMonth(iso: String): String = fmt(iso, "d MMMM")
fun formatTime(iso: String): String = fmt(iso, "HH:mm")
fun formatShort(iso: String): String = fmt(iso, "d MMM")
fun formatDayNumber(iso: String): String = fmt(iso, "d")
/** «НОЯ» — три буквы месяца для плитки с датой */
fun formatMonthShort(iso: String): String = fmt(iso, "LLL").replace(".", "").take(3).uppercase()
fun epochMillis(iso: String): Long? = runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()

private val linkStyle = TextLinkStyles(SpanStyle(color = Brand.OrangeInk, textDecoration = TextDecoration.None))

/**
 * Тексты из панели — Telegram-HTML (b, i, a, code…) или просто текст с
 * переносами. Переносы строк в HTML схлопываются, поэтому превращаем их в <br>.
 */
fun richText(raw: String): AnnotatedString {
    val hasTags = Regex("<(b|i|u|s|a|code|pre|blockquote|strong|em|br|tg-spoiler)\\b", RegexOption.IGNORE_CASE).containsMatchIn(raw)
    val html = if (hasTags) raw else raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    return AnnotatedString.fromHtml(html.replace("\n", "<br>"), linkStyles = linkStyle)
}
