package ru.wbsurf.club.ui

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.wbsurf.club.data.ApiException
import ru.wbsurf.club.data.apiCall
import ru.wbsurf.club.data.toUserMessage

/** Состояние загрузки экрана */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ready<T>(val data: T) : Load<T>
    data class Failed(val message: String, val sessionEnded: Boolean = false) : Load<Nothing>
}

/** `refreshing` — повторная загрузка поверх уже показанных данных (pull-to-refresh) */
class Loader<T>(val state: Load<T>, val refreshing: Boolean, val reload: () -> Unit, val set: (T) -> Unit)

/**
 * Загрузка данных экрана с повтором. `key` — что перезапускает загрузку
 * (например, id раздела).
 */
@Composable
fun <T> rememberLoad(key: Any? = Unit, block: suspend () -> T): Loader<T> {
    var state by remember(key) { mutableStateOf<Load<T>>(Load.Loading) }
    var attempt by remember(key) { mutableIntStateOf(0) }
    var refreshing by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, attempt) {
        if (state is Load.Ready) refreshing = true else state = Load.Loading
        apiCall { block() }
            .onSuccess { state = Load.Ready(it) }
            .onFailure { e ->
                // Обновление не удалось — оставляем то, что уже показано
                if (state !is Load.Ready) state = Load.Failed(e.toUserMessage(), (e as? ApiException)?.httpStatus == 401)
            }
        refreshing = false
    }
    return Loader(state, refreshing, reload = { attempt++ }, set = { state = Load.Ready(it) })
}

/** Для экранов со своей вёрсткой (не Page): загрузка и ошибка на весь экран */
@Composable
fun <T> LoadContent(loader: Loader<T>, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    when (val s = loader.state) {
        is Load.Loading -> Box(modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) { LoadingBlock() }
        is Load.Failed -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ErrorState(s.message, onRetry = loader.reload) }
        is Load.Ready -> content(s.data)
    }
}

/** Ссылки открываем во встроенной вкладке браузера — в тёмных тонах приложения */
fun openUrl(context: Context, url: String) {
    val dark = CustomTabColorSchemeParams.Builder().setToolbarColor(0xFFF3F1EE.toInt()).build()
    runCatching {
        CustomTabsIntent.Builder()
            .setColorScheme(CustomTabsIntent.COLOR_SCHEME_DARK)
            .setDefaultColorSchemeParams(dark)
            .build()
            .launchUrl(context, Uri.parse(url))
    }
}
