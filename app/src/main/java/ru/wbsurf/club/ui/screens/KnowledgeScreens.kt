package ru.wbsurf.club.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ru.wbsurf.club.AppContainer
import ru.wbsurf.club.data.absoluteUrl
import ru.wbsurf.club.ui.EmptyState
import ru.wbsurf.club.ui.GroupRow
import ru.wbsurf.club.ui.InsetGroup
import ru.wbsurf.club.ui.Load
import ru.wbsurf.club.ui.Page
import ru.wbsurf.club.ui.PillButton
import ru.wbsurf.club.ui.PillStyle
import ru.wbsurf.club.ui.loaded
import ru.wbsurf.club.ui.openUrl
import ru.wbsurf.club.ui.rememberLoad
import ru.wbsurf.club.ui.richText
import ru.wbsurf.club.ui.theme.Brand

@Composable
fun KnowledgeScreen(container: AppContainer, categoryId: String?, onBack: () -> Unit, onCategory: (String) -> Unit, onArticle: (String) -> Unit) {
    val loader = rememberLoad(categoryId) { container.api.knowledge(categoryId) }
    val title = (loader.state as? Load.Ready)?.data?.category?.name ?: "База знаний"
    Page(title, onBack = onBack, refreshing = loader.refreshing, onRefresh = loader.reload) {
        loaded(loader) { data ->
            if (data.categories.isEmpty() && data.articles.isEmpty()) {
                item { EmptyState("Здесь пока пусто.", Icons.AutoMirrored.Rounded.MenuBook) }
            }
            if (data.categories.isNotEmpty()) item(key = "cats") {
                InsetGroup(header = "Разделы", rows = data.categories.map { c ->
                    @Composable { GroupRow(c.name, Icons.Rounded.Folder, onClick = { onCategory(c.id) }) }
                })
            }
            if (data.articles.isNotEmpty()) item(key = "arts") {
                InsetGroup(header = "Материалы", rows = data.articles.map { a ->
                    @Composable { GroupRow(a.title, Icons.Rounded.Description, tint = Brand.Text2, onClick = { onArticle(a.id) }) }
                })
            }
        }
    }
}

@Composable
fun ArticleScreen(container: AppContainer, id: String, onBack: () -> Unit) {
    val loader = rememberLoad(id) { container.api.article(id) }
    val context = LocalContext.current
    val title = (loader.state as? Load.Ready)?.data?.title ?: ""
    Page(title, onBack = onBack) {
        loaded(loader) { a ->
            item {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(richText(a.content), style = MaterialTheme.typography.bodyLarge, color = Brand.Text.copy(alpha = 0.88f),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
                    a.linkUrl?.let { PillButton("Открыть ссылку", { openUrl(context, it) }, Modifier.fillMaxWidth().padding(top = 12.dp), style = PillStyle.Light, icon = Icons.Rounded.Link) }
                    absoluteUrl(a.fileUrl)?.let { PillButton("Открыть файл", { openUrl(context, it) }, Modifier.fillMaxWidth(), style = PillStyle.Glass, icon = Icons.Rounded.AttachFile) }
                }
            }
        }
    }
}
