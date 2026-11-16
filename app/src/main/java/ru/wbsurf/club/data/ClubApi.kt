package ru.wbsurf.club.data

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/** Мобильный API панели. Базовый адрес — <сервер>/api/mobile/v1/ */
interface ClubApi {
    @POST("auth/otp") suspend fun requestOtp(@Body body: PhoneBody): OtpResponse
    @POST("auth/verify") suspend fun verify(@Body body: VerifyBody): TokenPair
    @POST("auth/refresh") suspend fun refresh(@Body body: RefreshBody): TokenPair
    @POST("auth/logout") suspend fun logout(@Body body: RefreshBody)
    /** «Хочу в клуб» — заявка гостя, без входа */
    @POST("join") suspend fun join(@Body body: JoinBody): JoinResponse

    @GET("me") suspend fun me(): Profile
    @PATCH("me") suspend fun updateSettings(@Body body: SettingsBody): Profile
    @GET("config") suspend fun config(): AppConfig

    @GET("events") suspend fun events(@Query("filter") filter: String = "all"): EventsResponse
    @GET("events/{id}") suspend fun event(@Path("id") id: String): EventDetail
    @POST("events/{id}/register") suspend fun register(@Path("id") id: String): RegisterResponse
    @Multipart @POST("events/{id}/proof")
    suspend fun proof(@Path("id") id: String, @Part file: MultipartBody.Part): ProofResponse

    @GET("knowledge") suspend fun knowledge(@Query("categoryId") categoryId: String? = null): KnowledgeResponse
    @GET("knowledge/articles/{id}") suspend fun article(@Path("id") id: String): Article
    @GET("photos") suspend fun photos(): PhotosResponse

    @GET("coffee") suspend fun coffee(): Coffee
    @PUT("coffee") suspend fun coffeeJoin(@Body body: CoffeeBody): Coffee
    @DELETE("coffee") suspend fun coffeeLeave(): Coffee

    @GET("dialog") suspend fun dialog(@Query("after") after: String? = null): DialogResponse
    @POST("dialog") suspend fun send(@Body body: TextBody): DialogResponse
    @POST("dialog/manager") suspend fun callManager(): DialogResponse
    @Multipart @POST("dialog/file")
    suspend fun sendFile(@Part file: MultipartBody.Part, @Part("caption") caption: RequestBody): DialogResponse

    @GET("feed") suspend fun feed(): FeedResponse

    @GET("me/card") suspend fun myCard(): Card
    @PATCH("me/card") suspend fun updateCard(@Body body: CardUpdate): Card
    @Multipart @POST("me/avatar") suspend fun uploadAvatar(@Part file: MultipartBody.Part): Card
    @DELETE("me/avatar") suspend fun deleteAvatar(): Card
    @GET("cards/{code}") suspend fun card(@Path("code") code: String): Card
    @GET("contacts") suspend fun contacts(): ContactsResponse
    @POST("contacts") suspend fun addContact(@Body body: CodeBody): Card
    @DELETE("contacts/{id}") suspend fun removeContact(@Path("id") userId: String)

    @GET("surveys") suspend fun surveys(): SurveysResponse
    @GET("surveys/{id}") suspend fun survey(@Path("id") id: String): SurveyDetail
    @POST("surveys/{id}") suspend fun answerSurvey(@Path("id") id: String, @Body body: SurveyAnswersBody): SurveyThanks

    @GET("me/events") suspend fun myEvents(): MyEventsResponse

    @GET("me/groups") suspend fun groups(): GroupsResponse
    @POST("mastermind/{id}") suspend fun meetingRequest(@Path("id") id: String, @Body body: KindBody): Notice
    @GET("me/membership") suspend fun membership(): Membership
    @POST("me/membership") suspend fun membershipRequest(@Body body: KindBody): Notice
    @POST("residents/search") suspend fun findResidents(@Body body: SearchBody): SearchResponse
    @POST("residents/{id}/intro") suspend fun intro(@Path("id") id: String, @Body body: IntroBody): Notice

    /** Новые уведомления после отметки; без неё — только сама отметка «с этого места» */
    @GET("notifications") suspend fun notifications(@Query("after") after: String? = null): NoticesResponse
    /** Push-токен Firebase этого телефона; пустой — снять */
    @POST("push") suspend fun registerPush(@Body body: PushTokenBody)
}
