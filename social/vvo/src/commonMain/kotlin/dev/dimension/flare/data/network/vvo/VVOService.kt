package dev.dimension.flare.data.network.vvo

import de.jensklingenberg.ktorfit.converter.ResponseConverterFactory
import dev.dimension.flare.common.JSON
import dev.dimension.flare.common.UploadMedia
import dev.dimension.flare.common.decodeJson
import dev.dimension.flare.data.model.ProxyRef
import dev.dimension.flare.data.network.appendMedia
import dev.dimension.flare.data.network.isWeiboDirectMessageAttachment
import dev.dimension.flare.data.network.ktorClient
import dev.dimension.flare.data.network.nullableFallbackJson
import dev.dimension.flare.data.network.vvo.api.ConfigApi
import dev.dimension.flare.data.network.vvo.api.DirectMessageApi
import dev.dimension.flare.data.network.vvo.api.StatusApi
import dev.dimension.flare.data.network.vvo.api.TimelineApi
import dev.dimension.flare.data.network.vvo.api.UserApi
import dev.dimension.flare.data.network.vvo.api.createConfigApi
import dev.dimension.flare.data.network.vvo.api.createDirectMessageApi
import dev.dimension.flare.data.network.vvo.api.createStatusApi
import dev.dimension.flare.data.network.vvo.api.createTimelineApi
import dev.dimension.flare.data.network.vvo.api.createUserApi
import dev.dimension.flare.data.network.vvo.model.Config
import dev.dimension.flare.data.network.vvo.model.ContainerInfo
import dev.dimension.flare.data.network.vvo.model.EditHistoryStatus
import dev.dimension.flare.data.network.vvo.model.EmojiData
import dev.dimension.flare.data.network.vvo.model.HotflowData
import dev.dimension.flare.data.network.vvo.model.StatusLiker
import dev.dimension.flare.data.network.vvo.model.UploadResponse
import dev.dimension.flare.data.network.vvo.model.VVOResponse
import dev.dimension.flare.data.platform.VVO_PLATFORM_ID
import dev.dimension.flare.data.platform.VVoCredential
import dev.dimension.flare.data.repository.LoginExpiredException
import dev.dimension.flare.data.repository.SilentCookieRenewRequest
import dev.dimension.flare.data.repository.SilentCookieRenewResult
import dev.dimension.flare.data.repository.SilentWebCookieRenewer
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.model.vvoHost
import dev.dimension.flare.model.vvoHostLong
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.accept
import io.ktor.client.request.forms.append
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Instant
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.longOrNull
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

private val baseUrl = "https://$vvoHost/"
private val desktopBaseUrl = "https://$vvoHostLong/"
private val mWeiboRootUrl = Url(baseUrl)
private val configUrl = Url("${baseUrl}api/config")
private val webCommentsUrl = Url("https://$vvoHostLong/ajax/statuses/buildComments")
private val statusEditHistoryUrl = Url("https://$vvoHostLong/ajax/statuses/editHistory")
private val statusLikersUrl = Url("${baseUrl}api/attitudes/show")
private val emptyDetailMessages = setOf("暂无数据", "暂无内容", "这里还没有内容", "还没有内容", "没有更多")

internal const val DEFAULT_VVO_USER_AGENT: String =
    "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1"

// weibo.com 桌面端接口（编辑历史等）要求的桌面 UA。
private const val DESKTOP_USER_AGENT: String =
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

// SUB rotates well before the ALF session window ends, so refresh proactively
// while the app is in use instead of waiting a full day.
private val chocolateRefreshInterval = 6.hours
private val silentWebViewSkipCooldown = 2.minutes
private val defaultConfigLoginRetryDelay = 500.milliseconds
private const val CONFIG_LOGIN_RETRY_LIMIT = 5
private val silentRenewAllowedHosts = setOf("weibo.cn", "weibo.com", "login.sina.com.cn")
private val silentRenewAllowedSuffixes = setOf("weibo.cn", "weibo.com")

// m.weibo.cn bounces an expired SUB through visitor/passport/sina SSO hops to re-sign it.
private const val REFRESH_REDIRECT_LIMIT = 8

// 统计用户媒体总量时，退化分页统计的最大页数。
private const val USER_MEDIA_COUNT_MAX_PAGES = 20

private typealias VVOHttpClientFactory = (HttpClientConfig<*>.() -> Unit) -> HttpClient

private fun vvoKtorfit(
    credentialProvider: suspend () -> VVoCredential?,
    nowEpochMillis: () -> Long,
    httpClientFactory: VVOHttpClientFactory,
) = de.jensklingenberg.ktorfit.ktorfit {
    baseUrl(mWeiboRootUrl.toString())
    httpClient(
        httpClientFactory {
            install(ContentNegotiation) {
                nullableFallbackJson(JSON)
            }
            install(VVOHeaderPlugin) {
                this.credentialProvider = credentialProvider
                this.nowEpochMillis = nowEpochMillis
            }
        },
    )
    converterFactories(
        VVOResponseConverterFactory(),
        ResponseConverterFactory(),
    )
}

private class VVOApis(
    credentialProvider: suspend () -> VVoCredential?,
    nowEpochMillis: () -> Long,
    httpClientFactory: VVOHttpClientFactory,
) {
    private val ktorfit =
        vvoKtorfit(
            credentialProvider = credentialProvider,
            nowEpochMillis = nowEpochMillis,
            httpClientFactory = httpClientFactory,
        )
    val timelineApi: TimelineApi = ktorfit.createTimelineApi()
    val userApi: UserApi = ktorfit.createUserApi()
    val configApi: ConfigApi = ktorfit.createConfigApi()
    val statusApi: StatusApi = ktorfit.createStatusApi()
    val directMessageApi: DirectMessageApi by lazy {
        vvoKtorfit(
            credentialProvider = credentialProvider,
            nowEpochMillis = nowEpochMillis,
        ) { config ->
            httpClientFactory {
                config()
                followRedirects = false
                expectSuccess = true
            }
        }.createDirectMessageApi()
    }
}

internal class VVOService private constructor(
    private val credentialFlow: Flow<VVoCredential>,
    private val accountKey: MicroBlogKey?,
    private val proxy: ProxyRef,
    private val silentCookieRenewer: SilentWebCookieRenewer?,
    private val nowEpochMillis: () -> Long,
    private val refreshCookieWhenStale: Boolean,
    private val configLoginRetryDelay: Duration,
    private val replaceCredential: suspend (VVoCredential, VVoCredential) -> Boolean,
    private val httpClientFactory: VVOHttpClientFactory,
    private val apis: VVOApis,
) : TimelineApi by apis.timelineApi,
    UserApi by apis.userApi,
    ConfigApi by apis.configApi,
    StatusApi by apis.statusApi {
    constructor(
        credentialFlow: Flow<VVoCredential>,
        accountKey: MicroBlogKey? = null,
        silentCookieRenewer: SilentWebCookieRenewer? = null,
        nowEpochMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
        refreshCookieWhenStale: Boolean = false,
        configLoginRetryDelay: Duration = defaultConfigLoginRetryDelay,
        replaceCredential: suspend (VVoCredential, VVoCredential) -> Boolean = { _, _ -> false },
        proxy: ProxyRef = ProxyRef.Global,
        httpClientFactory: (HttpClientConfig<*>.() -> Unit) -> HttpClient = { ktorClient(proxy, config = it) },
    ) : this(
        credentialFlow = credentialFlow,
        accountKey = accountKey,
        proxy = proxy,
        silentCookieRenewer = silentCookieRenewer,
        nowEpochMillis = nowEpochMillis,
        refreshCookieWhenStale = refreshCookieWhenStale,
        configLoginRetryDelay = configLoginRetryDelay,
        replaceCredential = replaceCredential,
        httpClientFactory = httpClientFactory,
        apis =
            VVOApis(
                credentialProvider = { credentialFlow.firstOrNull() },
                nowEpochMillis = nowEpochMillis,
                httpClientFactory = httpClientFactory,
            ),
    )

    private val refreshMutex = Mutex()
    private var terminalExpiredCredential: VVoCredential? = null
    private var nextWebViewAttemptEpochMillis: Long = 0L
    private var desktopWebViewCooldown: Pair<VVoCredential, Long>? = null
    private var lastProactiveAttempt: Pair<VVoCredential, Long>? = null
    private val webClient by lazy {
        httpClientFactory {
            followRedirects = false
            expectSuccess = false
            install(ContentNegotiation) { nullableFallbackJson(JSON) }
        }
    }

    fun directMessageApi(): DirectMessageApi = apis.directMessageApi

    suspend fun directMessageImageHeaders(url: String): Map<String, String> {
        require(Url(url).isWeiboDirectMessageAttachment())
        val cookie = activeCredential()?.chocolate
        return if (cookie.isNullOrBlank()) emptyMap() else mapOf(HttpHeaders.Cookie to cookie)
    }

    suspend fun extensionAuthHeaders(url: String): Map<String, String> {
        val target = Url(url)
        require(target.protocol == URLProtocol.HTTPS && target.port == 443 && target.host in setOf("m.weibo.cn", "weibo.com")) {
            "Unsupported Weibo authentication origin"
        }
        require(target.user.isNullOrEmpty() && target.password.isNullOrEmpty()) { "URL credentials are not allowed" }
        val credential = activeCredential() ?: error("Weibo login is required")
        check(credential.hasCookies()) { "Weibo login is required" }
        return authHeaders(target, credential)
    }

    private fun authHeaders(
        target: Url,
        credential: VVoCredential?,
    ): Map<String, String> {
        val cookie = credential?.cookieHeaderFor(target)
        val xsrfToken =
            cookie
                ?.split(';')
                ?.mapNotNull { it.toCookieNameValueOrNull() }
                ?.firstOrNull { it.first == "XSRF-TOKEN" }
                ?.second
        return buildMap {
            cookie?.let { put(HttpHeaders.Cookie, it) }
            put(HttpHeaders.Referrer, "https://${target.host}/")
            put(HttpHeaders.UserAgent, effectiveUserAgent(credential))
            xsrfToken?.let { put("X-XSRF-TOKEN", it) }
        }
    }

    companion object {
        fun checkChocolates(chocolate: String): Boolean =
            chocolate
                .split(';')
                .mapNotNull { it.toCookieNameValueOrNull() }
                .toMap()
                .let(::hasValidMWeiboLoginCookies)
    }

    internal suspend fun activeCredential(): VVoCredential? {
        refreshProactivelyIfStale()
        return currentCredential()
    }

    suspend fun config(): VVOResponse<Config> {
        refreshProactivelyIfStale()?.let { return it }
        val attempted = currentCredential()
        val initial = readAndSaveConfig(attempted)
        if (initial.isLoggedInForExpectedAccount() || attempted == null || !attempted.hasCookies()) {
            return initial.sanitizedForExpectedAccount()
        }

        return refreshMutex.withLock {
            val latest = currentCredential() ?: return@withLock initial
            val response =
                if (latest.hasSameSessionMaterialAs(attempted)) initial else readAndSaveConfig(latest)
            if (response.isVerifiedRenewalForExpectedAccount()) return@withLock response
            renewSessionLocked(latest, response)
        }
    }

    private suspend fun renewSessionLocked(
        baseline: VVoCredential,
        initialResponse: VVOResponse<Config>,
        expectedUid: String? = accountKey?.id,
        desktopRecovery: Boolean = false,
        acceptsCredential: (VVoCredential) -> Boolean = { true },
    ): VVOResponse<Config> {
        if (!baseline.hasCookies() || baseline.hasSameSessionMaterialAs(terminalExpiredCredential)) {
            return initialResponse.sanitizedAfterRenewalCheck(expectedUid)
        }
        terminalExpiredCredential = null
        var terminalResponse = initialResponse
        var stageBaseline = baseline
        var workingCredential = stageBaseline
        val startUrl = if (desktopRecovery) desktopBaseUrl else baseUrl
        for (attempt in 0 until CONFIG_LOGIN_RETRY_LIMIT) {
            val candidate = attemptStage1HttpRefresh(workingCredential, nowEpochMillis(), startUrl) ?: break
            if (candidate.chocolate.isBlank() || candidate.hasSameSessionMaterialAs(workingCredential)) {
                break
            }
            workingCredential = candidate
            delayConfigLoginRetry()
            val reply = fetchConfig(candidate)
            terminalResponse = reply.response
            if (reply.response.isVerifiedRenewalForExpectedAccount(expectedUid)) {
                val renewed = reply.mergeCookiesInto(candidate)
                terminalResponse = acceptRenewal(stageBaseline, renewed, reply.response, expectedUid, recordAttempt = !desktopRecovery)
                if (acceptsCredential(renewed)) return terminalResponse
                stageBaseline = currentCredential() ?: return terminalResponse
                if (acceptsCredential(stageBaseline)) return terminalResponse
                break
            }
        }

        val renewer = silentCookieRenewer
        val stage2Now = nowEpochMillis()
        val desktopCooldown = desktopWebViewCooldown
        val desktopThrottled =
            desktopRecovery && desktopCooldown != null && stage2Now < desktopCooldown.second &&
                stageBaseline.hasSameSessionMaterialAs(desktopCooldown.first)
        if (renewer != null && stage2Now >= nextWebViewAttemptEpochMillis && !desktopThrottled) {
            val baseJar = VVoCookieJar.fromCredential(stageBaseline)
            val previousSub = baseJar.cookieMapFor(mWeiboRootUrl, stage2Now)["SUB"]
            val renewRequest =
                SilentCookieRenewRequest(
                    accountKey = accountKey ?: MicroBlogKey(id = "unknown", host = vvoHost),
                    proxyRef = proxy,
                    startUrl = baseUrl,
                    probeUrls = VVO_COOKIE_PROBE_URLS,
                    allowedHosts = silentRenewAllowedHosts,
                    allowedHostSuffixes = silentRenewAllowedSuffixes,
                    seedCookies = baseJar.toSilentSeedCookies(stage2Now),
                    userAgent = stageBaseline.userAgent,
                    previousSubCookie = previousSub,
                )
            val renewResult =
                try {
                    renewer.renew(renewRequest)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    SilentCookieRenewResult.Skipped("renewer-exception")
                }
            val completedNow = nowEpochMillis()
            when (renewResult) {
                is SilentCookieRenewResult.Renewed -> {
                    val mergedJar = baseJar.copy()
                    mergedJar.mergeSilentSeedCookies(renewResult.cookies, completedNow, previousSub, renewResult.domainsInferred)
                    val candidate =
                        mergedJar.toCredential(
                            base = stageBaseline,
                            userAgent = renewResult.userAgent ?: stageBaseline.userAgent,
                            nowEpochMillis = completedNow,
                        )
                    if (candidate.chocolate.isNotBlank()) {
                        delayConfigLoginRetry()
                        val reply = fetchConfig(candidate)
                        terminalResponse = reply.response
                        if (reply.response.isVerifiedRenewalForExpectedAccount(expectedUid)) {
                            val renewed = reply.mergeCookiesInto(candidate)
                            val response = acceptRenewal(stageBaseline, renewed, reply.response, expectedUid)
                            val active = currentCredential()
                            if (desktopRecovery && active != null && !acceptsCredential(active)) {
                                desktopWebViewCooldown = active to (completedNow + silentWebViewSkipCooldown.inWholeMilliseconds)
                            }
                            return response
                        }
                    }
                    recordWebViewFailure(stageBaseline, desktopRecovery, completedNow)
                }

                SilentCookieRenewResult.InteractiveLoginRequired -> {
                    recordWebViewFailure(stageBaseline, desktopRecovery, completedNow)
                }

                is SilentCookieRenewResult.Skipped -> {
                    nextWebViewAttemptEpochMillis = completedNow + silentWebViewSkipCooldown.inWholeMilliseconds
                }
            }
        }
        return terminalResponse.sanitizedAfterRenewalCheck(expectedUid)
    }

    private fun recordWebViewFailure(
        credential: VVoCredential,
        desktopRecovery: Boolean,
        now: Long,
    ) {
        if (desktopRecovery) {
            desktopWebViewCooldown = credential to (now + silentWebViewSkipCooldown.inWholeMilliseconds)
        } else {
            terminalExpiredCredential = credential
        }
    }

    internal suspend fun recoverSession(
        expectedAccountKey: MicroBlogKey? = accountKey,
        failedCredential: VVoCredential? = null,
        failedUrl: Url? = null,
    ): Boolean {
        val baseline = failedCredential ?: currentCredential() ?: return false
        val expectedUid = expectedAccountKey?.id ?: accountKey?.id
        if (accountKey != null && expectedUid != accountKey.id) return false

        fun changedForRequest(credential: VVoCredential): Boolean =
            if (failedUrl == null) {
                !credential.hasSameSessionMaterialAs(baseline)
            } else {
                val headers = credential.cookieHeaderFor(failedUrl)
                headers != null && headers != baseline.cookieHeaderFor(failedUrl)
            }
        return tryRenew {
            refreshMutex.withLock {
                val latest = currentCredential() ?: return@withLock false
                val response =
                    if (changedForRequest(latest)) {
                        fetchConfig(latest).response
                    } else {
                        renewSessionLocked(
                            latest,
                            VVOResponse(data = Config(login = false)),
                            expectedUid,
                            desktopRecovery = failedUrl?.host == vvoHostLong,
                            acceptsCredential = ::changedForRequest,
                        )
                    }
                response.isVerifiedRenewalForExpectedAccount(expectedUid) &&
                    currentCredential()?.let(::changedForRequest) == true
            }
        } ?: false
    }

    suspend fun getContainerIndexRecovering(
        accountKey: MicroBlogKey,
        containerId: String,
        sinceId: String? = null,
        page: Int? = null,
    ): VVOResponse<ContainerInfo> {
        val attemptedCredential = currentCredential()
        val firstResponse =
            try {
                getContainerIndex(containerId = containerId, sinceId = sinceId, page = page)
            } catch (error: ClientRequestException) {
                if (error.response.status == HttpStatusCode.Unauthorized) {
                    if (recoverSession(accountKey, attemptedCredential)) {
                        return retryContainerIndexAfterRecovery(
                            accountKey = accountKey,
                            containerId = containerId,
                            sinceId = sinceId,
                            page = page,
                        )
                    }
                    throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
                }
                throw error
            }
        if (firstResponse.ok == -100L || firstResponse.httpCode == 401L) {
            if (recoverSession(accountKey, attemptedCredential)) {
                return retryContainerIndexAfterRecovery(
                    accountKey = accountKey,
                    containerId = containerId,
                    sinceId = sinceId,
                    page = page,
                )
            }
            throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        }
        return firstResponse
    }

    private suspend fun retryContainerIndexAfterRecovery(
        accountKey: MicroBlogKey,
        containerId: String,
        sinceId: String?,
        page: Int?,
    ): VVOResponse<ContainerInfo> {
        val retried =
            try {
                getContainerIndex(containerId = containerId, sinceId = sinceId, page = page)
            } catch (error: ClientRequestException) {
                if (error.response.status == HttpStatusCode.Unauthorized) {
                    throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
                }
                throw error
            }
        if (retried.ok == -100L || retried.httpCode == 401L) {
            throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        }
        return retried
    }

    /**
     * 统计该用户发布过的媒体总量（相册图片 + 视频），用于个人主页“媒体 N”tab 标题。
     *
     * 优先读取相册/视频容器 `cardlistInfo.total` 的服务端总数；两路都不可用时，
     * 退化为按用户全部微博分页统计包含媒体的微博数（上限 [USER_MEDIA_COUNT_MAX_PAGES] 页）。
     */
    suspend fun userMediaCount(uid: String): Long? {
        val photoTotal = containerTotal("107803${uid}_-_photoall")
        val videoTotal = containerTotal("230413${uid}_-_WEIBO_SECOND_PROFILE_WEIBO_VIDEO")
        if (photoTotal != null || videoTotal != null) {
            return (photoTotal ?: 0L) + (videoTotal ?: 0L)
        }
        return countUserMediaByPaging(uid)
    }

    private suspend fun containerTotal(containerid: String): Long? =
        runCatching {
            getContainerIndex(containerId = containerid)
                .data
                ?.cardlistInfo
                ?.total
                ?.takeIf { it > 0 }
        }.getOrNull()

    private suspend fun countUserMediaByPaging(uid: String): Long? {
        var page = 1
        var count = 0L
        var lastTotal: Long? = null
        while (page <= USER_MEDIA_COUNT_MAX_PAGES) {
            val response =
                runCatching {
                    getContainerIndex(containerId = "107603$uid", page = page)
                }.getOrNull() ?: break
            val cards = response.data?.cards.orEmpty()
            if (cards.isEmpty()) break
            for (card in cards) {
                val mblogs = buildList {
                    card.mblog?.let(::add)
                    addAll(card.cardGroup?.mapNotNull { it.mblog }.orEmpty())
                }
                for (mblog in mblogs) {
                    val hasMedia = (mblog.picsList?.size ?: 0) > 0 || mblog.pageInfo?.type == "video"
                    if (hasMedia) count += 1
                }
            }
            lastTotal = response.data?.cardlistInfo?.total
            val sinceId = response.data?.cardlistInfo?.sinceID
            if (sinceId == null || sinceId <= 0L) break
            page++
        }
        return count.takeIf { it > 0 } ?: lastTotal?.takeIf { it > 0 }
    }

    private suspend inline fun <T> withLoginExpiredRecovery(
        accountKey: MicroBlogKey,
        url: Url,
        block: (VVoCredential?) -> T,
    ): T {
        val attemptedCredential = activeCredential()
        return try {
            block(attemptedCredential)
        } catch (expired: LoginExpiredException) {
            if (recoverSession(accountKey, attemptedCredential, url)) {
                block(currentCredential())
            } else {
                throw expired
            }
        }
    }

    suspend fun getWebComments(
        id: String,
        flow: Int,
        maxId: Long?,
        accountKey: MicroBlogKey,
    ): HotflowData =
        withLoginExpiredRecovery(accountKey, webCommentsUrl) { credential ->
            executeGetWebComments(id = id, flow = flow, maxId = maxId, accountKey = accountKey, credential = credential)
        }

    private suspend fun executeGetWebComments(
        id: String,
        flow: Int,
        maxId: Long?,
        accountKey: MicroBlogKey,
        credential: VVoCredential?,
    ): HotflowData {
        val authHeaders = authHeaders(webCommentsUrl, credential)
        if (HttpHeaders.Cookie !in authHeaders) throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        val response =
            webClient.get(webCommentsUrl) {
                authHeaders.forEach { (name, value) -> header(name, value) }
                headers[HttpHeaders.Referrer] = "https://$vvoHostLong/detail/${id.encodeURLPathPart()}"
                header("X-Requested-With", "XMLHttpRequest")
                accept(ContentType.Application.Json)
                parameter("id", id)
                parameter("is_reload", 1)
                parameter("is_show_bulletin", 2)
                parameter("is_mix", 0)
                parameter("fetch_level", 0)
                parameter("flow", flow)
                parameter("count", 20)
                maxId?.let { parameter("max_id", it) }
            }
        if (response.status == HttpStatusCode.Unauthorized) {
            throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        }
        check(response.status.isSuccess()) { "Could not load Weibo comments (HTTP ${response.status.value})" }

        val envelope = response.bodyAsText().decodeJson<JsonObject>()
        val page = (envelope["data"] as? JsonObject) ?: envelope
        if ((envelope["http_code"] as? JsonPrimitive)?.longOrNull == 401L) throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        val errorCode =
            (envelope["ok"] as? JsonPrimitive)?.longOrNull?.takeUnless { it == 1L }
                ?: (page["ok"] as? JsonPrimitive)?.longOrNull?.takeUnless { it == 1L }
        if (errorCode != null) {
            val message = ((envelope["msg"] ?: page["msg"]) as? JsonPrimitive)?.contentOrNull?.trim()
            if (errorCode == -100L) throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
            if (errorCode == 0L && message in emptyDetailMessages) return HotflowData()
            error(message ?: "Could not load Weibo comments")
        }
        check(page["data"] is JsonArray) { "Weibo comments response is missing its comments array" }
        return JSON.decodeFromJsonElement<HotflowData>(page)
    }

    suspend fun getStatusLikers(
        id: String,
        page: Int,
        accountKey: MicroBlogKey,
    ): List<StatusLiker> =
        withLoginExpiredRecovery(accountKey, statusLikersUrl) { credential ->
            executeGetStatusLikers(id = id, page = page, accountKey = accountKey, credential = credential)
        }

    private suspend fun executeGetStatusLikers(
        id: String,
        page: Int,
        accountKey: MicroBlogKey,
        credential: VVoCredential?,
    ): List<StatusLiker> {
        val authHeaders = authHeaders(statusLikersUrl, credential)
        if (HttpHeaders.Cookie !in authHeaders) throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        val response =
            webClient.get(statusLikersUrl) {
                authHeaders.forEach { (name, value) -> header(name, value) }
                headers[HttpHeaders.Referrer] = "https://$vvoHost/detail/${id.encodeURLPathPart()}"
                header("X-Requested-With", "XMLHttpRequest")
                header("MWeibo-Pwa", "1")
                accept(ContentType.Application.Json)
                parameter("id", id)
                parameter("page", page)
            }
        if (response.status == HttpStatusCode.Unauthorized) {
            throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        }
        check(response.status.isSuccess()) { "Could not load Weibo likes (HTTP ${response.status.value})" }
        val body = response.bodyAsText()
        if (body.trimStart().startsWith("<") && body.isVvoNoDataHtml()) return emptyList()

        val envelope = body.decodeJson<JsonObject>()
        val code = (envelope["ok"] as? JsonPrimitive)?.longOrNull
        val message = (envelope["msg"] as? JsonPrimitive)?.contentOrNull?.trim()
        if (code == -100L || (envelope["http_code"] as? JsonPrimitive)?.longOrNull == 401L) {
            throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        }
        if (code == 0L && message in emptyDetailMessages) return emptyList()
        check(code == 1L) { message ?: "Could not load Weibo likes" }
        val rows = (envelope["data"] as? JsonObject)?.get("data")
        check(rows is JsonArray) { "Weibo likes response is missing its user list" }
        return JSON.decodeFromJsonElement<List<StatusLiker>>(rows)
    }

    /**
     * 微博编辑历史（「已编辑」博文）：走 weibo.com 桌面端 `ajax/statuses/editHistory`。
     * 参考 COBO：该接口拒绝移动端 Referer，必须使用桌面 UA + `Referer: https://weibo.com/`。
     */
    suspend fun statusEditHistory(
        id: String,
        accountKey: MicroBlogKey,
    ): List<EditHistoryRow> =
        withLoginExpiredRecovery(accountKey, statusEditHistoryUrl) { credential ->
            executeStatusEditHistory(id = id, accountKey = accountKey, credential = credential)
        }

    private suspend fun executeStatusEditHistory(
        id: String,
        accountKey: MicroBlogKey,
        credential: VVoCredential?,
    ): List<EditHistoryRow> {
        val authHeaders = authHeaders(statusEditHistoryUrl, credential)
        if (HttpHeaders.Cookie !in authHeaders) throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        val response =
            webClient.get(statusEditHistoryUrl) {
                authHeaders.forEach { (name, value) -> header(name, value) }
                // 桌面 UA：移动端 UA 会直接被该接口拒绝（COBO 同款处理）。
                headers[HttpHeaders.UserAgent] = DESKTOP_USER_AGENT
                headers[HttpHeaders.Referrer] = "https://$vvoHostLong/"
                header("X-Requested-With", "XMLHttpRequest")
                accept(ContentType.Application.Json)
                parameter("mid", id)
                parameter("page", 1)
            }
        if (response.status == HttpStatusCode.Unauthorized) {
            throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        }
        check(response.status.isSuccess()) { "Could not load Weibo edit history (HTTP ${response.status.value})" }
        val body = response.bodyAsText()
        if (body.trimStart().startsWith("<") && body.isVvoNoDataHtml()) return emptyList()
        val envelope = body.decodeJson<JsonObject>()
        val code = (envelope["ok"] as? JsonPrimitive)?.longOrNull
        if (code == -100L || (envelope["http_code"] as? JsonPrimitive)?.longOrNull == 401L) {
            throw LoginExpiredException(accountKey, VVO_PLATFORM_ID)
        }
        val rows = envelope["statuses"]
        if (rows !is JsonArray) return emptyList()
        // 容错解析：不同接口版本/场景下附图字段名不一致（pic_ids / pics / pic_infos），
        // 单一 @SerialName 映射会静默丢图（用户反馈「编辑记录里看不到附图」）。
        // 同时把每行顶层字段与图片收集结果写进调试日志，便于接口字段变化时排查。
        return rows.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val parsed =
                runCatching { JSON.decodeFromJsonElement<EditHistoryStatus>(obj) }.getOrNull()
                    ?: return@mapNotNull null
            val images = obj.editHistoryImageUrls()
            runCatching {
                dev.dimension.flare.data.repository.DebugRepository.log(
                    "[editHistory] row keys=${obj.keys} historyType=${parsed.historyType} " +
                        "images=${images.size} $images",
                )
            }
            EditHistoryRow(
                createdAt = parsed.createdAt,
                text = parsed.text,
                historyType = parsed.historyType,
                images = images,
            )
        }
    }

    suspend fun getUid(screenName: String): String? {        val response =
            httpClientFactory {
                followRedirects = false
                install(VVOHeaderPlugin) {
                    credentialProvider = ::currentCredential
                    nowEpochMillis = this@VVOService.nowEpochMillis
                }
            }.get("https://$vvoHost/n/$screenName")
        return response.headers["Location"]?.let {
            return it.split('/').last()
        }
    }

    suspend fun uploadPic(
        st: String,
        media: UploadMedia,
        xsrfToken: String = st,
        type: String = "json",
    ): UploadResponse =
        coroutineScope {
            httpClientFactory {
                install(HttpTimeout) {
                    connectTimeoutMillis = 2.minutes.inWholeMilliseconds
                    requestTimeoutMillis = 2.minutes.inWholeMilliseconds
                    socketTimeoutMillis = 2.minutes.inWholeMilliseconds
                }
                install(VVOHeaderPlugin) {
                    credentialProvider = ::currentCredential
                    nowEpochMillis = this@VVOService.nowEpochMillis
                }
            }.submitFormWithBinaryData(
                url = "https://$vvoHost/api/statuses/uploadPic",
                formData =
                    formData {
                        append("type", type)
                        appendMedia("pic", media, this@coroutineScope)
                        append("st", st)
                    },
                block = {
                    header("X-Xsrf-Token", xsrfToken)
                },
            ).bodyAsText()
                .decodeJson<UploadResponse>()
        }

    suspend fun emojis(): EmojiData =
        httpClientFactory {
            install(ContentNegotiation) {
                nullableFallbackJson(JSON)
            }
        }.get("https://flareapp.moe/emoji.json")
            .body()

    private fun VVOResponse<Config>.isLoggedInForExpectedAccount(): Boolean {
        val configData = data ?: return false
        if (configData.login != true) return false
        val expectedUid = accountKey?.id
        val actualUid = configData.uid
        return expectedUid == null || actualUid == null || actualUid == expectedUid
    }

    private fun VVOResponse<Config>.isVerifiedRenewalForExpectedAccount(expectedUid: String? = accountKey?.id): Boolean {
        val configData = data ?: return false
        if (configData.login != true || configData.uid.isNullOrBlank()) return false
        return expectedUid == null || configData.uid == expectedUid
    }

    private fun VVOResponse<Config>.sanitizedForExpectedAccount(): VVOResponse<Config> {
        val configData = data ?: return this
        if (configData.login == true && !isLoggedInForExpectedAccount()) {
            return copy(data = configData.copy(login = false, st = null))
        }
        return this
    }

    private fun VVOResponse<Config>.sanitizedAfterRenewalCheck(expectedUid: String?): VVOResponse<Config> {
        val configData = data ?: return this
        if (configData.login == true && !isVerifiedRenewalForExpectedAccount(expectedUid)) {
            return copy(data = configData.copy(login = false, st = null))
        }
        return this
    }

    private fun VVoCredential.hasSameSessionMaterialAs(other: VVoCredential?): Boolean =
        other != null &&
            chocolate == other.chocolate &&
            VVoCookieJar.fromCredential(this).toStoredCookies(0L) ==
            VVoCookieJar.fromCredential(other).toStoredCookies(0L)

    private fun VVoCredential.hasCookies(): Boolean = chocolate.isNotBlank() || cookies.isNotEmpty()

    private fun VVoCredential.cookieHeaderFor(target: Url): String? = cookieHeaderFor(target, nowEpochMillis())

    private suspend fun delayConfigLoginRetry() {
        if (configLoginRetryDelay > Duration.ZERO) {
            delay(configLoginRetryDelay)
        }
    }

    private data class ConfigReply(
        val response: VVOResponse<Config>,
        val setCookies: List<String> = emptyList(),
    )

    private suspend fun fetchConfig(credential: VVoCredential?): ConfigReply {
        val response = getSessionPage(configUrl, credential?.cookieHeaderFor(configUrl), effectiveUserAgent(credential))
        if (response.status == HttpStatusCode.Unauthorized || response.status.value in 300..399) {
            return ConfigReply(VVOResponse(data = Config(login = false), httpCode = response.status.value.toLong()))
        }
        check(response.status.isSuccess()) { "Weibo config request failed (HTTP ${response.status.value})" }
        val body = response.decodeVvoBodyOrEmpty({ VVOResponse<Config>() }) { response.body<VVOResponse<Config>>() }
        if (body.ok == -100L || body.httpCode == 401L) {
            return ConfigReply(body.copy(data = body.data?.copy(login = false, st = null)))
        }
        return ConfigReply(body, response.headers.getAll(HttpHeaders.SetCookie).orEmpty())
    }

    private suspend fun readAndSaveConfig(credential: VVoCredential?): VVOResponse<Config> {
        val reply = fetchConfig(credential)
        if (credential == null || !reply.response.isVerifiedRenewalForExpectedAccount()) return reply.response
        val updated = reply.mergeCookiesInto(credential)
        if (updated != credential && !replaceCredential(credential, updated.withRenewalTimeFrom(credential, nowEpochMillis()))) {
            return fetchConfig(currentCredential()).response
        }
        return reply.response
    }

    private fun ConfigReply.mergeCookiesInto(credential: VVoCredential): VVoCredential {
        if (setCookies.isEmpty()) return credential
        val now = nowEpochMillis()
        val jar = VVoCookieJar.fromCredential(credential)
        if (!jar.applySetCookies(configUrl, setCookies, now) || !hasValidMWeiboLoginCookies(jar.cookieMapFor(configUrl, now))) {
            return credential
        }
        return jar.toCredential(base = credential, nowEpochMillis = now)
    }

    private suspend fun acceptRenewal(
        baseline: VVoCredential,
        candidate: VVoCredential,
        response: VVOResponse<Config>,
        expectedUid: String?,
        recordAttempt: Boolean = true,
    ): VVOResponse<Config> {
        val now = nowEpochMillis()
        val updated =
            candidate
                .withRenewalTimeFrom(baseline, now)
                .copy(lastCookieRefreshAttemptEpochMillis = if (recordAttempt) now else baseline.lastCookieRefreshAttemptEpochMillis)
        if (!replaceCredential(baseline, updated)) {
            return fetchConfig(currentCredential()).response.sanitizedAfterRenewalCheck(expectedUid)
        }
        terminalExpiredCredential = null
        nextWebViewAttemptEpochMillis = 0L
        return response
    }

    private fun VVoCredential.withRenewalTimeFrom(
        previous: VVoCredential,
        now: Long,
    ): VVoCredential {
        val sub = VVoCookieJar.fromCredential(this).cookieMapFor(configUrl, now)["SUB"]
        val oldSub = VVoCookieJar.fromCredential(previous).cookieMapFor(configUrl, now)["SUB"]
        val expiry = cookieHeaderFor(configUrl, now)?.let(::vvoSessionExpiryEpochMillis)
        val oldExpiry = previous.cookieHeaderFor(configUrl, now)?.let(::vvoSessionExpiryEpochMillis)
        val renewed = !sub.isNullOrBlank() && (sub != oldSub || (expiry != null && expiry > maxOf(oldExpiry ?: now, now)))
        return copy(lastCookieRefreshEpochMillis = if (renewed) now else previous.lastCookieRefreshEpochMillis)
    }

    private fun VVoCredential.isDueForRefresh(now: Long): Boolean =
        shouldRefreshVvoCookie(listOfNotNull(lastCookieRefreshEpochMillis, lastCookieRefreshAttemptEpochMillis).maxOrNull(), now)

    private suspend fun refreshProactivelyIfStale(): VVOResponse<Config>? {
        if (!refreshCookieWhenStale || currentCredential()?.isDueForRefresh(nowEpochMillis()) != true) return null
        return tryRenew {
            refreshMutex.withLock {
                val current = currentCredential() ?: return@withLock null
                val now = nowEpochMillis()
                if (!current.isDueForRefresh(now) || current.hasSameSessionMaterialAs(terminalExpiredCredential)) return@withLock null
                val lastAttempt = lastProactiveAttempt
                if (lastAttempt?.first == current && now - lastAttempt.second < silentWebViewSkipCooldown.inWholeMilliseconds) {
                    return@withLock null
                }
                lastProactiveAttempt = current to now
                val candidate = attemptStage1HttpRefresh(current, now) ?: return@withLock null
                val mobileCookies = VVoCookieJar.fromCredential(candidate).cookieMapFor(configUrl, now)
                if (!hasValidMWeiboLoginCookies(mobileCookies)) return@withLock null
                val checked = if (candidate.hasSameSessionMaterialAs(current)) current else candidate
                val reply = fetchConfig(checked)
                if (!reply.response.isVerifiedRenewalForExpectedAccount()) return@withLock null
                val renewed = reply.mergeCookiesInto(checked)
                acceptRenewal(current, renewed, reply.response, accountKey?.id).takeIf { it.isVerifiedRenewalForExpectedAccount() }
            }
        }
    }

    private suspend fun attemptStage1HttpRefresh(
        credential: VVoCredential,
        refreshedAtEpochMillis: Long,
        startUrl: String = baseUrl,
    ): VVoCredential? {
        if (credential.chocolate.isBlank() && credential.cookies.isEmpty()) {
            return null
        }
        val jar = VVoCookieJar.fromCredential(credential)
        // Only short-circuit on m.weibo.cn ALF if neither cross-domain SSO cookies nor Stage 2 renewer exist.
        if (startUrl == baseUrl && silentCookieRenewer == null &&
            !jar.hasLongLivedSsoCookies(refreshedAtEpochMillis) &&
            isVvoSessionExpired(credential.chocolate, refreshedAtEpochMillis)
        ) {
            return null
        }

        val updatedJar =
            followRefreshRedirects(
                startUrl = startUrl,
                initialJar = jar,
                userAgent = effectiveUserAgent(credential),
                nowEpochMillis = refreshedAtEpochMillis,
            )

        return updatedJar.toCredential(
            base = credential,
            userAgent = credential.userAgent,
            nowEpochMillis = refreshedAtEpochMillis,
        )
    }

    private suspend fun followRefreshRedirects(
        startUrl: String,
        initialJar: VVoCookieJar,
        userAgent: String,
        nowEpochMillis: Long,
    ): VVoCookieJar {
        val jar = initialJar.copy()
        val pendingUrls = ArrayDeque<String>()
        pendingUrls.addLast(startUrl)
        var visitorRestoreAttempted = false
        var hops = 0

        while (pendingUrls.isNotEmpty() && hops <= REFRESH_REDIRECT_LIMIT) {
            val currentUrl = pendingUrls.removeFirst()
            val parsedUrl = runCatching { Url(currentUrl) }.getOrNull() ?: continue
            hops++

            val hopCookieHeader = jar.cookieHeaderFor(parsedUrl, nowEpochMillis)
            val response = getSessionPage(parsedUrl, hopCookieHeader, userAgent)

            jar.applySetCookies(
                requestUrl = parsedUrl,
                setCookieHeaders = response.headers.getAll(HttpHeaders.SetCookie).orEmpty(),
                nowEpochMillis = nowEpochMillis,
            )

            val location = response.headers[HttpHeaders.Location]
            if (isRefreshRedirect(response.status.value, location)) {
                val resolved = resolveRefreshRedirectUrl(current = currentUrl, location = location!!)
                if (resolved != null) {
                    pendingUrls.addFirst(resolved)
                }
                continue
            }

            if (response.status.isSuccess()) {
                val host = parsedUrl.host.lowercase()
                if (!visitorRestoreAttempted &&
                    host == "visitor.passport.weibo.cn" &&
                    parsedUrl.encodedPath.startsWith("/visitor/visitor") &&
                    parsedUrl.parameters["a"] != "restore"
                ) {
                    val visitorCookies = jar.cookieMapFor(parsedUrl, nowEpochMillis)
                    if (!visitorCookies["SRF"].isNullOrBlank()) {
                        visitorRestoreAttempted = true
                        val restoreUrl =
                            "https://visitor.passport.weibo.cn/visitor/visitor?a=restore&cb=restore_back&from=weibo&_rand=$nowEpochMillis"
                        val restoreParsedUrl = Url(restoreUrl)
                        val restoreCookieHeader = jar.cookieHeaderFor(restoreParsedUrl, nowEpochMillis)
                        val restoreResponse = getSessionPage(restoreParsedUrl, restoreCookieHeader, userAgent, referrer = currentUrl)
                        jar.applySetCookies(
                            requestUrl = restoreParsedUrl,
                            setCookieHeaders = restoreResponse.headers.getAll(HttpHeaders.SetCookie).orEmpty(),
                            nowEpochMillis = nowEpochMillis,
                        )
                        val payload = parseVisitorRestoreJsonp(restoreResponse.bodyAsText())
                        if (payload?.retcode == 20_000_000L && !payload.alt.isNullOrBlank()) {
                            val ssoV2Url =
                                "https://passport.weibo.com/sso/v2/login?entry=sso&source=visitor_restore&type=3" +
                                    "&alt=${payload.alt.encodeURLParameter()}&url=${baseUrl.encodeURLParameter()}"
                            pendingUrls.addFirst(ssoV2Url)
                        }
                    }
                } else if (host == "passport.weibo.com" && parsedUrl.encodedPath == "/sso/v2/login") {
                    val bodyText = tryRenew { response.bodyAsText() }.orEmpty()
                    val ssoTargets = extractTrustedSsoLocations(body = bodyText, baseUrl = currentUrl)
                    ssoTargets.asReversed().forEach { pendingUrls.addFirst(it) }
                }
            }
        }
        return jar
    }

    private suspend fun getSessionPage(
        url: Url,
        cookie: String?,
        userAgent: String,
        referrer: String = baseUrl,
    ): HttpResponse =
        webClient.get(url) {
            cookie?.let { header(HttpHeaders.Cookie, it) }
            header(HttpHeaders.UserAgent, userAgent)
            header(HttpHeaders.Referrer, referrer)
        }

    private suspend fun currentCredential(): VVoCredential? = credentialFlow.firstOrNull()
}

private fun effectiveUserAgent(credential: VVoCredential?): String =
    credential?.userAgent?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_VVO_USER_AGENT

private fun VVoCredential.cookieHeaderFor(
    target: Url,
    now: Long,
): String? {
    if (cookies.isEmpty()) return chocolate.takeIf { it.isNotBlank() }
    val scoped = VVoCookieJar.fromCredential(this).cookieMapFor(target, now).toMutableMap()
    // 参考 COBO CookieVault.authHeader：目标域没有 SUB/SUBP 时，从其它微博域
    // 的同一账号 Cookie 里补齐，避免网页登录只种下 m.weibo.cn 时 weibo.com 掉登录。
    if (target.host.endsWith("weibo.cn") ||
        target.host.endsWith("weibo.com") ||
        target.host.endsWith("sina.com.cn")
    ) {
        for (name in listOf("SUB", "SUBP")) {
            if (!scoped[name].isNullOrBlank()) continue
            cookies
                .firstOrNull {
                    it.name == name &&
                        it.value.isNotBlank() &&
                        (it.expiresAtEpochMillis == null || it.expiresAtEpochMillis > now)
                }?.let { scoped[name] = it.value }
        }
    }
    if (legacyDesktopCookieFallback && target.host == vvoHostLong && scoped["SUB"].isNullOrBlank()) {
        return chocolate.takeIf { it.isNotBlank() }
    }
    return scoped.entries.takeIf { it.isNotEmpty() }?.joinToString("; ") { (name, value) -> "$name=$value" }
}

private inline fun <T> tryRenew(block: () -> T): T? =
    try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

internal fun shouldRefreshVvoCookie(
    lastRefreshEpochMillis: Long?,
    nowEpochMillis: Long = Clock.System.now().toEpochMilliseconds(),
): Boolean =
    lastRefreshEpochMillis == null ||
        nowEpochMillis - lastRefreshEpochMillis > chocolateRefreshInterval.inWholeMilliseconds

internal fun isRefreshRedirect(
    statusCode: Int,
    location: String?,
): Boolean = statusCode in 300..399 && !location.isNullOrBlank()

internal fun resolveRefreshRedirectUrl(
    current: String,
    location: String,
): String? =
    runCatching {
        URLBuilder()
            .takeFrom(current)
            .apply {
                parameters.clear()
                takeFrom(location)
            }.build()
    }.getOrNull()
        ?.takeIf {
            val host = it.host.lowercase()
            it.protocol == URLProtocol.HTTPS &&
                it.port == URLProtocol.HTTPS.defaultPort &&
                it.user == null &&
                it.password == null &&
                (
                    host == "weibo.cn" || host.endsWith(".weibo.cn") ||
                        host == "weibo.com" || host.endsWith(".weibo.com") ||
                        host == "login.sina.com.cn"
                )
        }?.toString()

// ALF carries the session's absolute expiry as epoch seconds.
internal fun vvoSessionExpiryEpochMillis(cookieHeader: String): Long? =
    cookieHeader
        .split(';')
        .mapNotNull { it.toCookieNameValueOrNull() }
        .firstOrNull { it.first.equals("ALF", ignoreCase = true) }
        ?.second
        ?.toLongOrNull()
        ?.takeIf { it > 0 }
        ?.let { it * 1000 }

internal fun isVvoSessionExpired(
    cookieHeader: String,
    nowEpochMillis: Long = Clock.System.now().toEpochMilliseconds(),
): Boolean {
    val expiry = vvoSessionExpiryEpochMillis(cookieHeader) ?: return false
    return nowEpochMillis >= expiry
}

internal fun mergeVvoCookieHeader(
    currentCookieHeader: String,
    setCookieHeaders: List<String>,
): String? {
    if (setCookieHeaders.isEmpty()) {
        return null
    }

    val cookies = linkedMapOf<String, String>()
    currentCookieHeader
        .split(';')
        .mapNotNull { it.toCookieNameValueOrNull() }
        .forEach { (key, value) ->
            cookies[key] = value
        }

    var changed = false
    setCookieHeaders
        .mapNotNull { it.toSetCookiePairOrNull() }
        .forEach { (key, value) ->
            val previous = cookies.put(key, value)
            changed = previous != value || changed
        }

    if (!changed) {
        return null
    }
    return cookies.entries.joinToString("; ") { (key, value) -> "$key=$value" }
}

private fun String.toSetCookiePairOrNull(): Pair<String, String>? {
    val cookie = substringBefore(';').toCookieNameValueOrNull() ?: return null
    return cookie.takeUnless { isExpiredSetCookie() }
}

private fun String.isExpiredSetCookie(): Boolean =
    split(';')
        .drop(1)
        .map { it.trim().lowercase() }
        .any { attribute ->
            when {
                attribute.startsWith("max-age=") -> {
                    attribute.substringAfter("=").toLongOrNull()?.let { it <= 0 } == true
                }

                attribute.startsWith("expires=") -> {
                    parseVvoCookieExpiresEpochSeconds(attribute.substringAfter("="))
                        ?.let { it <= Clock.System.now().epochSeconds } == true
                }

                else -> {
                    false
                }
            }
        }

private class VVOHeaderConfig {
    var credentialProvider: (suspend () -> VVoCredential?)? = null
    var nowEpochMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() }
}

private val VVOHeaderPlugin =
    createClientPlugin("VVOHeaderPlugin", ::VVOHeaderConfig) {
        val credentialProvider = pluginConfig.credentialProvider
        val nowEpochMillis = pluginConfig.nowEpochMillis
        onRequest { request, _ ->
            val credential = credentialProvider?.invoke()
            val target = request.url.build()
            if (target.protocol == URLProtocol.HTTPS && target.host == vvoHost && target.port == 443) {
                credential?.cookieHeaderFor(target, nowEpochMillis())?.let {
                    request.headers.append(HttpHeaders.Cookie, it)
                }
            }
            if (request.headers[HttpHeaders.Referrer] == null) {
                request.headers.append(HttpHeaders.Referrer, "https://$vvoHost/")
            }
            if (request.headers[HttpHeaders.UserAgent] == null) {
                request.headers.append(HttpHeaders.UserAgent, effectiveUserAgent(credential))
            }
        }
    }


/** 一条编辑历史记录（服务层内部模型）：正文 + 该版本的附图直链。 */
internal data class EditHistoryRow(
    val createdAt: Instant?,
    val text: String?,
    val historyType: Int?,
    val images: List<String>,
)

/**
 * 从 editHistory 的一行 JSON 里尽力收集附图直链。
 *
 * 微博这个接口在不同版本/不同博文下给图的字段并不统一（pic_ids / pics / pic_infos /
 * 甚至嵌在未知字段里），先按已知字段精确解析，再对整条 JSON 做**递归兜底扫描**：
 * 收集所有形似图片 URL / 图床文件名的字符串，统一归一化成 https 直链。
 */
private fun JsonObject.editHistoryImageUrls(): List<String> {
    val collected = mutableListOf<String>()

    fun addFrom(element: kotlinx.serialization.json.JsonElement?) {
        when (element) {
            is JsonPrimitive -> element.contentOrNull?.takeIf { it.isNotBlank() }?.let(collected::add)
            is JsonObject -> {
                listOf("large", "bmiddle", "url", "pic_id", "pid")
                    .firstNotNullOfOrNull { key -> element.imageField(key) }
                    ?.let(collected::add)
            }
            else -> Unit
        }
    }

    listOf("pic_ids", "picIds").forEach { key ->
        (get(key) as? JsonArray)?.forEach(::addFrom)
    }
    (get("pics") as? JsonArray)?.forEach(::addFrom)
    when (val infos = get("pic_infos") ?: get("picInfos")) {
        is JsonObject -> infos.values.forEach(::addFrom)
        is JsonArray -> infos.forEach(::addFrom)
        else -> Unit
    }
    val urls = collected.mapNotNull(::normalizeWeiboImageUrl).distinct().toMutableList()
    if (urls.isEmpty()) {
        // 兜底：已知字段全空时递归扫描整条 JSON，抓出任何形似图片资源的字符串。
        deepCollectImageUrls(this)
            .mapNotNull(::normalizeWeiboImageUrl)
            .distinct()
            .take(12)
            .forEach(urls::add)
    }
    return urls
}

private val weiboImageIdRegex =
    Regex("^[0-9a-zA-Z/_-]+\\.(jpg|jpeg|png|gif|webp)$", RegexOption.IGNORE_CASE)

/**
 * 递归遍历 JSON 树收集形似图片资源的字符串：
 * - 含 `sinaimg.cn` 的 URL；
 * - 形如 `xxx.jpg` 的图床文件名（pic_ids 元素常见形态）。
 * 跳过纯数字/时间戳等明显非图片的值。
 */
private fun deepCollectImageUrls(element: kotlinx.serialization.json.JsonElement?): List<String> {
    val found = mutableListOf<String>()
    fun walk(node: kotlinx.serialization.json.JsonElement?) {
        when (node) {
            is JsonPrimitive -> {
                val value = node.contentOrNull ?: return
                if (value.length > 4096) return
                if (value.contains("sinaimg.cn", ignoreCase = true) || weiboImageIdRegex.matches(value)) {
                    found.add(value)
                }
            }
            is kotlinx.serialization.json.JsonArray -> node.forEach(::walk)
            is JsonObject -> node.values.forEach(::walk)
            else -> Unit
        }
    }
    walk(element)
    return found.distinct()
}

private fun JsonObject.imageField(key: String): String? =
    when (val value = get(key)) {
        is JsonPrimitive -> value.contentOrNull
        is JsonObject -> (value["url"] as? JsonPrimitive)?.contentOrNull
        else -> null
    }

/** 微博图床 ID / 相对路径 / 绝对 URL 统一成可加载的 https 直链。 */
private fun normalizeWeiboImageUrl(raw: String): String? {
    val value = raw.trim().substringBefore('?')
    if (value.isEmpty()) return null
    return when {
        value.startsWith("https://", ignoreCase = true) -> value
        value.startsWith("http://", ignoreCase = true) -> "https://" + value.removePrefix("http://")
        value.startsWith("//") -> "https:$value"
        value.contains('/') -> "https://$value"
        value.contains('.') -> "https://wx1.sinaimg.cn/large/$value"
        else -> "https://wx1.sinaimg.cn/large/$value.jpg"
    }
}
