package ru.wbsurf.club.ui.screens

import ru.wbsurf.club.ui.zoomSource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Ballot
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.ui.popIn
import ru.wbsurf.club.data.SurveyAnswer
import ru.wbsurf.club.data.SurveyAnswersBody
import ru.wbsurf.club.data.SurveyDetail
import ru.wbsurf.club.data.SurveyQuestion
import ru.wbsurf.club.data.apiCall
import ru.wbsurf.club.data.toUserMessage
import ru.wbsurf.club.ui.ClubField
import ru.wbsurf.club.ui.EmptyState
import ru.wbsurf.club.ui.Page
import ru.wbsurf.club.ui.Panel
import ru.wbsurf.club.ui.PillButton
import ru.wbsurf.club.ui.PillStyle
import ru.wbsurf.club.ui.loaded
import ru.wbsurf.club.ui.rememberLoad
import ru.wbsurf.club.ui.theme.Brand
import ru.wbsurf.club.ui.theme.displayStyle

// ─── Список ──────────────────────────────────────────────────────────────────

@Composable
fun SurveysScreen(container: AppContainer, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val loader = rememberLoad { container.api.surveys() }
    Page("Опросы", onBack = onBack, refreshing = loader.refreshing, onRefresh = loader.reload) {
        loaded(loader) { data ->
            if (data.surveys.isEmpty()) item {
                EmptyState("Открытых опросов сейчас нет. Когда клуб спросит ваше мнение, опрос появится здесь и в боте.", Icons.Rounded.Ballot)
            }
            items(data.surveys, key = { it.id }) { s ->
                val done = s.state == "completed"
                Panel(Modifier.zoomSource("survey/${s.id}"), onClick = { onOpen(s.id) }) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val (label, color) = when (s.state) {
                                "completed" -> "ПРОЙДЕН" to Brand.Green
                                "started" -> "НАЧАТ" to Brand.Amber
                                else -> "НОВЫЙ" to Brand.Orange
                            }
                            Text(label, style = MaterialTheme.typography.labelSmall, color = color,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 4.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(questionsLabel(s.questions), style = MaterialTheme.typography.bodySmall, color = Brand.Text3)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(s.title, style = MaterialTheme.typography.titleLarge, color = if (done) Brand.Text2 else Brand.Text)
                        if (s.intro.isNotBlank() && !done) {
                            Text(s.intro, style = MaterialTheme.typography.bodyMedium, color = Brand.Text2, maxLines = 3, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun questionsLabel(n: Int): String {
    val w = when { n % 10 == 1 && n % 100 != 11 -> "вопрос"; n % 10 in 2..4 && n % 100 !in 12..14 -> "вопроса"; else -> "вопросов" }
    return "$n $w"
}

// ─── Прохождение ─────────────────────────────────────────────────────────────

/** Ответ на один вопрос, пока человек проходит опрос */
private class Draft(selected: List<Int>, text: String) {
    val picked = mutableStateMapOf<Int, Boolean>().apply { selected.forEach { put(it, true) } }
    var text by mutableStateOf(text)
    fun options() = picked.filterValues { it }.keys.sorted()
}

/**
 * Опрос по одному вопросу на экран, как в боте, только с «Назад».
 * Ответы уходят разом в конце — в те же таблицы, что у бота.
 */
@Composable
fun SurveyScreen(container: AppContainer, id: String, onBack: () -> Unit) {
    val loader = rememberLoad(id) { container.api.survey(id) }
    Page("Опрос", onBack = onBack) {
        loaded(loader) { s ->
            item(key = "survey") { SurveyBody(container, s, onBack) }
        }
    }
}

@Composable
private fun SurveyBody(container: AppContainer, s: SurveyDetail, onBack: () -> Unit) {
    val drafts = remember(s.id) { s.questions.associate { it.id to Draft(it.selected, it.answerText.orEmpty()) } }
    var step by remember(s.id) { mutableIntStateOf(0) }
    var thanks by remember(s.id) { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(s.title, style = displayStyle(28), color = Brand.Text)

        when {
            thanks != null || s.completed -> Done(thanks ?: s.thanks.ifBlank { "Вы уже прошли этот опрос — спасибо!" }, onBack)
            s.closed -> Text("Опрос завершён — ответы больше не принимаются.", style = MaterialTheme.typography.bodyLarge, color = Brand.Text2)
            s.questions.isEmpty() -> Text("В опросе пока нет вопросов.", color = Brand.Text2)
            else -> {
                if (step == 0 && s.intro.isNotBlank()) Text(s.intro, style = MaterialTheme.typography.bodyLarge, color = Brand.Text2)
                if (s.anonymous) Text("Опрос анонимный: в панели ответы не связаны с вашим именем.", style = MaterialTheme.typography.bodySmall, color = Brand.Text3)

                val total = s.questions.size
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { (step + 1f) / total }, modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                        color = Brand.Orange, trackColor = Brand.CardHigh, drawStopIndicator = {},
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("${step + 1} из $total", style = MaterialTheme.typography.bodySmall, color = Brand.Text2)
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally { it / 4 * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 * dir } + fadeOut())
                    },
                    label = "question",
                ) { i ->
                    val q = s.questions[i]
                    QuestionCard(q, drafts.getValue(q.id))
                }

                val q = s.questions[step]
                val d = drafts.getValue(q.id)
                val answered = d.options().isNotEmpty() || d.text.isNotBlank()
                error?.let { Text(it, color = Brand.Red, style = MaterialTheme.typography.bodyMedium) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (step > 0) PillButton("Назад", { error = null; step-- }, Modifier.weight(1f), style = PillStyle.Glass)
                    val last = step == total - 1
                    PillButton(
                        when { last -> "Отправить"; !answered && q.optional -> "Пропустить"; else -> "Далее" },
                        {
                            error = null
                            if (!last) step++
                            else {
                                sending = true
                                val body = SurveyAnswersBody(s.questions.map { qq ->
                                    val dd = drafts.getValue(qq.id)
                                    SurveyAnswer(qq.id, dd.options(), dd.text.trim().ifBlank { null })
                                })
                                scope.launch {
                                    apiCall { container.api.answerSurvey(s.id, body) }
                                        .onSuccess { thanks = it.thanks }
                                        .onFailure { error = it.toUserMessage() }
                                    sending = false
                                }
                            }
                        },
                        Modifier.weight(1f), enabled = answered || q.optional, loading = sending,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(q: SurveyQuestion, d: Draft) {
    Panel {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(q.text, style = MaterialTheme.typography.titleLarge, color = Brand.Text)
            Text(
                when (q.kind) { "multi" -> "Можно выбрать несколько"; "rating" -> "Оцените"; "text" -> "Ответьте своими словами"; else -> "Выберите один вариант" } +
                    if (q.optional) " · необязательно" else "",
                style = MaterialTheme.typography.bodySmall, color = Brand.Text3,
            )
            Spacer(Modifier.height(2.dp))
            when (q.kind) {
                "rating" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    q.options.forEachIndexed { i, label ->
                        val on = d.picked[i] == true
                        Box(
                            Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(16.dp))
                                .background(if (on) Brand.Orange else Brand.CardHigh)
                                .clickable { d.picked.clear(); d.picked[i] = true },
                            contentAlignment = Alignment.Center,
                        ) { Text(label, style = displayStyle(20), color = if (on) Color.White else Brand.Text) }
                    }
                }
                "text" -> ClubField(
                    d.text, { d.text = it.take(2000) }, "Ваш ответ", Modifier.fillMaxWidth(), singleLine = false, minLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                else -> {
                    val multi = q.kind == "multi"
                    q.options.forEachIndexed { i, label ->
                        Option(label, d.picked[i] == true, multi) {
                            if (multi) d.picked[i] = d.picked[i] != true
                            else { d.picked.clear(); d.picked[i] = true; d.text = "" }
                        }
                    }
                }
            }
            // «Другое» — свой вариант. В одиночном выборе заменяет вариант из списка
            if (q.allowOther && q.kind != "text") {
                ClubField(
                    d.text,
                    { d.text = it.take(2000); if (q.kind != "multi" && it.isNotBlank()) d.picked.clear() },
                    "Другое — свой вариант", Modifier.fillMaxWidth(), singleLine = false,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
        }
    }
}

@Composable
private fun Option(label: String, on: Boolean, multi: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (on) Brand.Orange.copy(alpha = 0.16f) else Brand.CardHigh)
            .then(if (on) Modifier.border(1.dp, Brand.Orange, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(if (multi) RoundedCornerShape(6.dp) else CircleShape)
                .background(if (on) Brand.Orange else Color.Transparent)
                .then(if (on) Modifier else Modifier.border(1.5.dp, Brand.Text3, if (multi) RoundedCornerShape(6.dp) else CircleShape)),
            contentAlignment = Alignment.Center,
        ) { if (on) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Brand.Text, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal)
    }
}

@Composable
private fun Done(text: String, onBack: () -> Unit) {
    Panel {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.CheckCircle, null, tint = Brand.Green, modifier = Modifier.size(56.dp).popIn(250))
            Spacer(Modifier.height(14.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = Brand.Text, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            PillButton("Готово", onBack, Modifier.fillMaxWidth(), style = PillStyle.Glass)
        }
    }
}
