package ru.wbsurf.club.data

import kotlinx.serialization.Serializable

/*
 * Модели мобильного API (/api/mobile/v1). Поля повторяют ответы сервера
 * один в один; всё, что сервер может не прислать, — со значением по умолчанию.
 */

@Serializable data class PhoneBody(val phone: String)
@Serializable data class VerifyBody(val phone: String, val code: String, val deviceName: String, val appVersion: String)
@Serializable data class RefreshBody(val refreshToken: String)
@Serializable data class TextBody(val text: String)
@Serializable data class CoffeeBody(val interest: String)
@Serializable data class JoinBody(val name: String, val phone: String, val comment: String)
/** status: created — новая заявка, exists — уже у менеджера */
@Serializable data class JoinResponse(val status: String, val message: String)
@Serializable data class SettingsBody(val eventRemindersOff: Boolean)

@Serializable data class OtpResponse(val sentTo: String, val devCode: String? = null, val resendIn: Int = 60)
@Serializable data class TokenPair(val accessToken: String, val refreshToken: String, val expiresIn: Int = 900)

@Serializable data class ApiErrorBody(val error: ApiErrorInfo? = null)
@Serializable data class ApiErrorInfo(val code: String = "", val message: String = "")

@Serializable data class Group(val id: String, val name: String, val kind: String = "")

@Serializable
data class Profile(
    val id: String,
    val firstName: String,
    val lastName: String? = null,
    val phone: String? = null,
    val isStaff: Boolean = false,
    val tariff: String? = null,
    val paidUntil: String? = null,
    val membership: String = "none",
    val membershipLabel: String = "",
    val groups: List<Group> = emptyList(),
    val eventRemindersOff: Boolean = false,
    val hasTelegram: Boolean = false,
)

@Serializable data class Section(val key: String, val label: String)

@Serializable
data class AppConfig(
    val clubName: String = "Клуб",
    val sections: List<Section> = emptyList(),
    val botUsername: String? = null,
    val minVersion: Int = 1,
)

@Serializable
data class EventSummary(
    val id: String,
    val title: String,
    val category: String = "",
    val date: String,
    val location: String? = null,
    val imageUrl: String? = null,
    val isFree: Boolean = false,
    val price: Int = 0,
    val priceLabel: String = "",
    val seatsLeft: Int? = null,
    val seatsLabel: String = "",
    val status: String = "active",
    val myStatus: String? = null,
)

@Serializable data class EventsResponse(val events: List<EventSummary> = emptyList(), val categories: List<String> = emptyList())

@Serializable
data class EventDetail(
    val id: String,
    val title: String,
    val category: String = "",
    val date: String,
    val location: String? = null,
    val imageUrl: String? = null,
    val isFree: Boolean = false,
    val price: Int = 0,
    val priceLabel: String = "",
    val seatsLeft: Int? = null,
    val seatsLabel: String = "",
    val status: String = "active",
    val myStatus: String? = null,
    val description: String = "",
    val paymentLink: String? = null,
    val paymentImageUrl: String? = null,
    val calendarLink: String? = null,
    val hasProof: Boolean = false,
    /** registered | awaiting_payment | no_seats | register_and_pay | register | closed */
    val action: String = "closed",
)

@Serializable
data class RegisterResponse(
    val status: String,
    val title: String,
    val message: String,
    val needsManager: Boolean = false,
    val event: EventDetail,
)

@Serializable data class ProofResponse(val title: String, val message: String, val event: EventDetail)

@Serializable data class KCategory(val id: String, val name: String, val parentId: String? = null)
@Serializable data class KItem(val id: String, val name: String)
@Serializable data class KArticleItem(val id: String, val title: String)
@Serializable
data class KnowledgeResponse(
    val category: KCategory? = null,
    val categories: List<KItem> = emptyList(),
    val articles: List<KArticleItem> = emptyList(),
)
@Serializable
data class Article(
    val id: String,
    val title: String,
    val content: String = "",
    val categoryId: String = "",
    val linkUrl: String? = null,
    val fileUrl: String? = null,
)

@Serializable data class Album(val id: String, val title: String, val date: String, val coverUrl: String? = null, val albumUrl: String? = null)
@Serializable data class PhotosResponse(val albums: List<Album> = emptyList())

@Serializable data class CoffeeMatch(val name: String, val username: String? = null, val field: String? = null, val cardCode: String? = null)
/** state: off | waiting | matched | staff */
@Serializable data class Coffee(val state: String, val interest: String? = null, val match: CoffeeMatch? = null)

@Serializable
data class ChatMessage(
    val id: String,
    val text: String,
    /** me | bot | manager */
    val from: String,
    val fileUrl: String? = null,
    val fileType: String? = null,
    val createdAt: String,
)

@Serializable
data class DialogResponse(
    /** bot | needs_manager | manager */
    val status: String = "bot",
    val messages: List<ChatMessage> = emptyList(),
    val notice: String? = null,
    val eventIds: List<String> = emptyList(),
    val openKnowledge: Boolean = false,
    /** Кнопки-подсказки под последним ответом; null — сервер их не прислал, оставляем прежние */
    val suggestions: List<ChatSuggestion>? = null,
)

/**
 * Подсказка в чате. kind: reply — отправить текст (value или label),
 * event — открыть мероприятие value, section — открыть раздел value
 * (coffee, knowledge, photos, events…), manager — позвать менеджера
 */
@Serializable
data class ChatSuggestion(val label: String, val kind: String = "reply", val value: String = "")

@Serializable data class FeedItem(val id: String, val title: String, val text: String, val images: List<String> = emptyList(), val sentAt: String)
@Serializable data class FeedResponse(val items: List<FeedItem> = emptyList())

// ─── Визитка и знакомства ────────────────────────────────────────────────────

/**
 * Визитка резидента. tier решает сервер по статусу в клубе:
 * staff — команда, veteran — год и больше в клубе, resident — действующий,
 * member — членство не активно. От него зависит оформление.
 */
@Serializable
data class Card(
    val userId: String,
    val code: String,
    val shareUrl: String,
    val firstName: String,
    val lastName: String? = null,
    val avatarUrl: String? = null,
    val company: String = "",
    val position: String = "",
    val city: String = "",
    val bizField: String = "",
    val bizDescription: String = "",
    val about: String = "",
    val lookingFor: String = "",
    val canHelp: String = "",
    val website: String = "",
    val tier: String = "member",
    val tierLabel: String = "",
    val tariff: String? = null,
    val memberSince: Int = 0,
    val statusLabel: String = "",
    val openToMeet: Boolean = false,
    val phone: String? = null,
    val telegram: String? = null,
    val showPhone: Boolean? = null,
    val isMe: Boolean = false,
    val isContact: Boolean = false,
    val contactSource: String? = null,
) {
    val fullName get() = listOfNotNull(firstName, lastName).joinToString(" ").trim()
    val work get() = listOf(position, company).filter { it.isNotBlank() }.joinToString(" · ")
}

/** Правка визитки: отправляются только заданные поля */
@Serializable
data class CardUpdate(
    val company: String? = null,
    val position: String? = null,
    val city: String? = null,
    val bizField: String? = null,
    val bizDescription: String? = null,
    val about: String? = null,
    val lookingFor: String? = null,
    val canHelp: String? = null,
    val website: String? = null,
    val showPhone: Boolean? = null,
)

@Serializable data class ContactsResponse(val contacts: List<Card> = emptyList())
@Serializable data class CodeBody(val code: String)

// ─── Опросы ──────────────────────────────────────────────────────────────────

/** state: new | started | completed */
@Serializable
data class SurveySummary(val id: String, val title: String, val intro: String = "", val questions: Int = 0, val state: String = "new")
@Serializable data class SurveysResponse(val surveys: List<SurveySummary> = emptyList())

/** kind: single | multi | rating | text */
@Serializable
data class SurveyQuestion(
    val id: String,
    val text: String,
    val kind: String,
    val options: List<String> = emptyList(),
    val allowOther: Boolean = false,
    val optional: Boolean = false,
    val selected: List<Int> = emptyList(),
    val answerText: String? = null,
)

@Serializable
data class SurveyDetail(
    val id: String,
    val title: String,
    val intro: String = "",
    val thanks: String = "",
    val anonymous: Boolean = false,
    val closed: Boolean = false,
    val completed: Boolean = false,
    val questions: List<SurveyQuestion> = emptyList(),
)

@Serializable data class SurveyAnswer(val questionId: String, val options: List<Int> = emptyList(), val text: String? = null)
@Serializable data class SurveyAnswersBody(val answers: List<SurveyAnswer>)
@Serializable data class SurveyThanks(val thanks: String)

// ─── Календарь ───────────────────────────────────────────────────────────────

@Serializable
data class MyEvent(
    val id: String,
    val title: String,
    val start: String,
    val durationMinutes: Int = 120,
    val location: String = "",
    val description: String = "",
    val confirmed: Boolean = true,
)
@Serializable data class MyEventsResponse(val events: List<MyEvent> = emptyList())

// ─── Группы и мастермайнды ───────────────────────────────────────────────────

/** participation: registered | cancelled | none; attended: отметка из панели */
@Serializable
data class Meeting(
    val id: String,
    val title: String,
    val description: String = "",
    val date: String,
    val endDate: String? = null,
    val period: String? = null,
    val location: String = "",
    val participation: String = "none",
    val attended: Boolean? = null,
)

@Serializable
data class ClubGroup(
    val id: String,
    val name: String,
    val kind: String = "",
    val kindLabel: String = "",
    val city: String = "",
    val description: String = "",
    val curator: String? = null,
    val members: List<Card> = emptyList(),
    val meetings: List<Meeting> = emptyList(),
    val past: List<Meeting> = emptyList(),
)
@Serializable data class GroupsResponse(val groups: List<ClubGroup> = emptyList())

// ─── Членство ────────────────────────────────────────────────────────────────

/** state: none | active | expiring | expired | staff */
@Serializable
data class Membership(
    val state: String,
    val label: String = "",
    val paidUntil: String? = null,
    val daysLeft: Int? = null,
    val tariff: String? = null,
)

@Serializable data class KindBody(val kind: String, val comment: String = "")
@Serializable data class Notice(val notice: String)

// ─── Поиск резидентов ────────────────────────────────────────────────────────

@Serializable data class SearchBody(val query: String)
@Serializable data class FoundResident(val card: Card, val why: String = "")
@Serializable data class SearchResponse(val scanned: Int = 0, val results: List<FoundResident> = emptyList())
@Serializable data class IntroBody(val note: String = "")

/** Уведомление клуба: ответ менеджера, напоминание о встрече, анонс */
@Serializable data class AppNotice(
    val id: String,
    val kind: String = "news",
    val title: String,
    val body: String = "",
    /** chat | event:<id> | feed | surveys | survey:<id> | coffee | membership */
    val link: String = "",
    val createdAt: String = "",
)
@Serializable data class NoticesResponse(val items: List<AppNotice> = emptyList(), val cursor: String = "")
/** provider: fcm (Firebase) или rustore */
@Serializable data class PushTokenBody(val token: String, val provider: String = "fcm")
