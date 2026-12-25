package dev.dimension.flare.data.platform

import dev.dimension.flare.data.datasource.microblog.ComposeType
import dev.dimension.flare.data.datasource.microblog.MicroblogDataSource
import dev.dimension.flare.data.datasource.vvo.VVODataSource
import dev.dimension.flare.data.model.tab.TimelineSpec
import dev.dimension.flare.data.model.tab.TimelineSpecIds
import dev.dimension.flare.data.model.tab.accountLoader
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.ComposeInitialTextContext
import dev.dimension.flare.model.InitialText
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.model.PlatformCapability
import dev.dimension.flare.model.PlatformDataSourceContext
import dev.dimension.flare.model.PlatformDeepLink
import dev.dimension.flare.model.PlatformMetadata
import dev.dimension.flare.model.PlatformSpec
import dev.dimension.flare.model.vvo
import dev.dimension.flare.ui.model.UiIcon
import dev.dimension.flare.ui.model.UiStrings
import dev.dimension.flare.ui.model.asType
import dev.dimension.flare.ui.presenter.login.LoginPlatformProvider
import dev.dimension.flare.ui.presenter.login.VVOLoginProvider
import dev.dimension.flare.ui.route.DeeplinkRoute
import kotlinx.serialization.Serializable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.native.HiddenFromObjC

internal const val VVO_PLATFORM_ID: String = "VVo"
private const val VVO_GROUP_TIMELINE_SPEC_ID: String = "vvo.group"
private const val VVO_CIRCLE_TIMELINE_SPEC_ID: String = "vvo.circle"
private const val VVO_PRIVATE_TIMELINE_SPEC_ID: String = "vvo.private"

@HiddenFromObjC
public data object VvoPlatformSpec :
    PlatformSpec,
    LoginPlatformProvider by VVOLoginProvider {
    public override val platformId: String = VVO_PLATFORM_ID
    public override val metadata: PlatformMetadata =
        PlatformMetadata(
            displayName = vvo,
            icon = UiIcon.Weibo.asType(),
            agentAliases = listOf("weibo", "sina weibo", "微博", "新浪微博"),
        )
    public override val order: Int = 70
    public override val capabilities: Set<PlatformCapability> = setOf(PlatformCapability.FirstEmbeddedQuoteTarget)

    override fun resolveInitialText(context: ComposeInitialTextContext): InitialText? {
        if (context.composeType != ComposeType.Quote || context.quotes.isEmpty()) return null
        return InitialText(
            text = "//@${context.post.user?.name?.raw}:${context.post.content.original.raw}",
            cursorPosition = 0,
        )
    }

    override fun deepLinks(accountKey: MicroBlogKey): ImmutableList<PlatformDeepLink<*>> =
        buildList {
            // 微博帖子：m.weibo.cn / weibo.com 的详情页、数字 mid 路径，以及微博客户端 scheme。
            // bid（base62）链接不在此列：没有可靠的 bid→mid 换算时宁可交给浏览器，也不打开错误帖子。
            val posts =
                listOf(
                    "https://m.weibo.cn/detail/{id}",
                    "https://m.weibo.cn/status/{id}",
                    "https://weibo.com/detail/{id}",
                    "https://www.weibo.com/detail/{id}",
                    "https://weibo.com/status/{id}",
                    "https://www.weibo.com/status/{id}",
                    "https://weibo.com/{uid}/{id}",
                    "https://www.weibo.com/{uid}/{id}",
                    "sinaweibo://detail?mblogid={id}",
                    "sinaweibo://status?mblogid={id}",
                    "weibo://detail?mblogid={id}",
                    "weibo://status?mblogid={id}",
                    "weibo://detail/{id}",
                    "weibo://status/{id}",
                )
            posts.forEach { pattern ->
                add(
                    PlatformDeepLink(
                        uriPattern = pattern,
                        serializer = VvoPostDeepLink.serializer(),
                        // 站点短链可能是 bid；只接受足够长的纯数字 mid，避免跳到不存在的帖子。
                        matcher = { data ->
                            data.id.length >= 8 &&
                                data.id.all { char -> char in '0'..'9' } &&
                                (data.uid.isEmpty() || data.uid.all { char -> char in '0'..'9' })
                        },
                        callback = { data ->
                            DeeplinkRoute.Status.Detail(
                                accountType = AccountType.Specific(accountKey),
                                statusKey = MicroBlogKey(data.id, accountKey.host),
                            )
                        },
                    ),
                )
            }
            // 微博用户页：weibo.com/u/{id}、m.weibo.cn/u/{id}。
            listOf("https://weibo.com/u/{id}", "https://m.weibo.cn/u/{id}").forEach { pattern ->
                add(
                    PlatformDeepLink(
                        uriPattern = pattern,
                        serializer = VvoProfileDeepLink.serializer(),
                        matcher = { data -> data.id.all { char -> char in '0'..'9' } },
                        callback = { data ->
                            DeeplinkRoute.Profile.User(
                                accountType = AccountType.Specific(accountKey),
                                userKey = MicroBlogKey(data.id, accountKey.host),
                            )
                        },
                    ),
                )
            }
        }.toImmutableList()

    internal val favoriteTimelineSpec =
        TimelineSpec(
            id = TimelineSpecIds.VVO_FAVORITE,
            title = UiStrings.Bookmark,
            icon = UiIcon.Bookmark.asType(),
            serializer = TimelineSpec.AccountBasedData.serializer(),
            targetId = { it.accountKey.toString() },
            loaderFactory =
                accountLoader<VVODataSource, TimelineSpec.AccountBasedData> {
                    favouriteTimeline()
                },
        )

    internal val likedTimelineSpec =
        TimelineSpec(
            id = TimelineSpecIds.VVO_LIKED,
            title = UiStrings.Liked,
            icon = UiIcon.Heart.asType(),
            serializer = TimelineSpec.AccountBasedData.serializer(),
            targetId = { it.accountKey.toString() },
            loaderFactory =
                accountLoader<VVODataSource, TimelineSpec.AccountBasedData> {
                    likeRemoteMediator()
                },
        )

    internal val groupTimelineSpec =
        TimelineSpec(
            id = VVO_GROUP_TIMELINE_SPEC_ID,
            title = UiStrings.List,
            icon = UiIcon.List.asType(),
            serializer = TimelineSpec.AccountResourceData.serializer(),
            targetId = { "${it.accountKey}:${it.resourceId}" },
            loaderFactory =
                accountLoader<VVODataSource, TimelineSpec.AccountResourceData> {
                    groupTimeline(it.resourceId)
                },
        )

    internal val friendsCircleTimelineSpec =
        TimelineSpec(
            id = VVO_CIRCLE_TIMELINE_SPEC_ID,
            title = UiStrings.WeiboFriendsCircle,
            icon = UiIcon.Follow.asType(),
            serializer = TimelineSpec.AccountBasedData.serializer(),
            targetId = { it.accountKey.toString() },
            loaderFactory =
                accountLoader<VVODataSource, TimelineSpec.AccountBasedData> {
                    friendsCircleTimeline()
                },
        )

    internal val privateFollowingTimelineSpec =
        TimelineSpec(
            id = VVO_PRIVATE_TIMELINE_SPEC_ID,
            title = UiStrings.WeiboPrivateFollowing,
            icon = UiIcon.Eye.asType(),
            serializer = TimelineSpec.AccountBasedData.serializer(),
            targetId = { it.accountKey.toString() },
            loaderFactory =
                accountLoader<VVODataSource, TimelineSpec.AccountBasedData> {
                    privateFollowingTimeline()
                },
        )

    override val timelineSpecs: ImmutableList<TimelineSpec<out TimelineSpec.Data>> =
        persistentListOf(
            CommonTimelineSpecs.home,
            CommonTimelineSpecs.discover,
            favoriteTimelineSpec,
            likedTimelineSpec,
            groupTimelineSpec,
            friendsCircleTimelineSpec,
            privateFollowingTimelineSpec,
        )

    override fun createDataSource(context: PlatformDataSourceContext): MicroblogDataSource =
        VVODataSource(
            accountKey = context.accountKey,
            credentialFlow = context.credentialFlow(VVoCredential.serializer()),
            replaceCredential = { expected, updated ->
                context.mutateCredential(VVoCredential.serializer()) { current ->
                    updated.takeIf { current == expected }
                } != null
            },
        )

    override fun guestDataSource(
        host: String,
        locale: String,
    ): MicroblogDataSource = throw UnsupportedOperationException("$platformId guest data source is not supported yet")
}

@Serializable
private data class VvoPostDeepLink(
    val id: String,
    val uid: String = "",
)

@Serializable
private data class VvoProfileDeepLink(
    val id: String,
)
