@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.aurova.music.ui.navigation

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.account.AccountScreen
import com.aurova.music.ui.account.LoginScreen
import com.aurova.music.ui.collection.CollectionScreen
import com.aurova.music.ui.components.LocalBottomInset
import com.aurova.music.ui.components.LocalMenus
import com.aurova.music.ui.components.LocalNavActions
import com.aurova.music.ui.components.LocalOverlay
import com.aurova.music.ui.components.MenuFactory
import com.aurova.music.ui.components.MiniPlayer
import com.aurova.music.ui.components.NavActions
import com.aurova.music.ui.components.OverlayController
import com.aurova.music.ui.components.OverlayHost
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.components.isLandscape
import com.aurova.music.ui.glass.GlassBackdrop
import com.aurova.music.ui.glass.GlassStyle
import com.aurova.music.ui.glass.glassSource
import com.aurova.music.ui.glass.liquidGlass
import com.aurova.music.ui.glass.rememberGlassBackdrop
import com.aurova.music.ui.home.HomeScreen
import com.aurova.music.ui.library.LibraryGridScreen
import com.aurova.music.ui.library.LibraryScreen
import com.aurova.music.ui.library.SongListScreen
import com.aurova.music.ui.player.NowPlayingScreen
import com.aurova.music.ui.radio.RadioScreen
import com.aurova.music.ui.search.SearchScreen
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.chromeGlass
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.aurova.music.ui.theme.tr
import kotlin.math.roundToInt

private enum class Tab(val icon: ImageVector) {
    Home(Icons.Rounded.Home),
    Library(Icons.Rounded.LibraryMusic),
    You(Icons.Rounded.Person),
    Search(Icons.Rounded.Search);

        fun label(): String = when (this) {
        Home -> tr("Home", "Ana Sayfa")
        Library -> tr("Library", "Kitaplık")
        You -> tr("You", "Sen")
        Search -> tr("Search", "Ara")
    }
}

/** Tabs shown inside the capsule; Search has its own round button. */
private val BAR_TABS = Tab.entries.filter { it != Tab.Search }
private const val ROOT = "root"

private val BarHeight = 66.dp      // expanded tab bar / search button
private val CompactHeight = 56.dp  // minimized row: tab circle, mini-player, search
private val MiniHeight = 60.dp     // mini-player above the expanded bar
private val ChromeGap = 10.dp
private val ChromeMargin = 18.dp

private val RailWidth = 68.dp       // landscape: vertical tab rail / search button
private val RailItem = 58.dp        // one tab in the rail
private val RailMargin = 14.dp
private val LandMiniHeight = 58.dp

private val PushEasing = CubicBezierEasing(0.2f, 0.9f, 0.1f, 1f)
private val TabSpring = spring<Float>(dampingRatio = 0.94f, stiffness = 340f)
// Smooth, slightly springy screen changes: a soft slide with a light fade and scale.
private val SlideSpring = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.88f, stiffness = 320f)
private val FadeSpring = spring<Float>(dampingRatio = 1f, stiffness = 420f)
private val ScaleSpring = spring<Float>(dampingRatio = 0.86f, stiffness = 340f)

@Composable
fun AppScaffold(connection: PlayerConnection) {
    val backdrop = rememberGlassBackdrop()
    val screenBackdrop = rememberGlassBackdrop() // everything, for menus and sheets
    val current by connection.current.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.aurova.music.data.AppConfig.refresh() } }
    com.aurova.music.ui.account.AnnouncementHost()
    var nowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    // Follow-the-finger player sheet: pullY = offset from fully open (0) down to closed (playerHeightPx).
    var pullY by remember { mutableFloatStateOf(0f) }
    var pullActive by remember { mutableStateOf(false) }
    var playerHeightPx by remember { mutableFloatStateOf(0f) }
    val pullScope = rememberCoroutineScope()
    fun openPlayer() {
        pullY = 0f
        pullActive = false
        nowPlayingOpen = true
    }
    fun settlePlayer(close: Boolean, velocityPxPerSec: Float = 0f) {
        val target = if (close) playerHeightPx else 0f
        pullScope.launch {
            Animatable(pullY).animateTo(target, spring(dampingRatio = 0.86f, stiffness = 400f), initialVelocity = velocityPxPerSec) { pullY = value }
            pullActive = false
            if (close) nowPlayingOpen = false
        }
    }
    fun pullPlayer(dy: Float) {
        if (!pullActive) {
            if (nowPlayingOpen) {
                if (dy <= 0f) return
                pullActive = true
            } else {
                if (dy >= 0f || playerHeightPx <= 0f) return
                pullActive = true
                nowPlayingOpen = true
                pullY = playerHeightPx
            }
        }
        pullY = (pullY + dy).coerceIn(0f, playerHeightPx)
    }
    fun endPullPlayer(velocityPxPerMs: Float = 0f) {
        if (!pullActive) return
        val close = when {
            velocityPxPerMs < -0.6f -> false   // flick up: open fully
            velocityPxPerMs > 0.6f -> true     // flick down: close fully
            else -> pullY > playerHeightPx * 0.5f
        }
        settlePlayer(close, velocityPxPerMs * 1000f)
    }
    var minimized by remember { mutableStateOf(false) }
    val c = AppTheme.colors
    val scope = rememberCoroutineScope()

    // Each tab is a page with its own navigation stack, like iOS.
    val pagerState = rememberPagerState { Tab.entries.size }
    val controllers = Tab.entries.map { rememberNavController() }
    val currentController = controllers[pagerState.currentPage]
    val currentEntry by currentController.currentBackStackEntryAsState()
    val atRoot = currentEntry == null || currentEntry?.destination?.route == ROOT

    LaunchedEffect(pagerState) { snapshotFlow { pagerState.currentPage }.collect { minimized = false } }
    LaunchedEffect(current) { if (current == null) minimized = false }

    fun selectTab(index: Int) {
        if (index == pagerState.currentPage) {
            controllers[index].popBackStack(ROOT, inclusive = false)
        } else {
            scope.launch {
                // A critically-damped spring sweeps through the tabs in between, so the
                // direction always reads right; long jumps travel faster, not longer.
                pagerState.animateScrollToPage(index, animationSpec = TabSpring)
            }
        }
    }

    val scrollConnection = remember(current) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (current == null) {
                    minimized = false
                    return Offset.Zero
                }
                if (available.y < -8f) minimized = true
                else if (available.y > 8f) minimized = false
                return Offset.Zero
            }
        }
    }

    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val hasSong = current != null
    val landscape = isLandscape()
    // Landscape: the tabs move to a vertical rail on the left; the mini-player floats bottom-right.
    val sideInsets = WindowInsets.displayCutout.union(WindowInsets.navigationBars).asPaddingValues()
    val startInset = sideInsets.calculateStartPadding(LayoutDirection.Ltr)
    val endInset = sideInsets.calculateEndPadding(LayoutDirection.Ltr)
    val railSpace = startInset + RailMargin + RailWidth + 4.dp
    val bottomInset = if (landscape) {
        navInset + (if (hasSong) LandMiniHeight + 10.dp else 0.dp) + 16.dp
    } else {
        navInset + 8.dp + BarHeight + (if (hasSong) MiniHeight + ChromeGap else 0.dp) + 20.dp
    }

    val navActions = remember(controllers) {
        NavActions(
            openCollection = { id ->
                if (id.startsWith("VLlocal:")) controllers[pagerState.currentPage].navigate("localplaylist/${id.removePrefix("VLlocal:")}")
                else controllers[pagerState.currentPage].navigate("collection/$id")
            },
            openAccount = { scope.launch { pagerState.animateScrollToPage(Tab.You.ordinal, animationSpec = TabSpring) } },
            openSection = { ref, title ->
                val e = { v: String -> android.net.Uri.encode(v) }
                controllers[pagerState.currentPage].navigate("section/${e(ref.browseId)}?params=${e(ref.params.orEmpty())}&title=${e(title)}")
            },
            openAddSongs = { id, title ->
                val e = { v: String -> android.net.Uri.encode(v) }
                controllers[pagerState.currentPage].navigate("playlist-add/${e(id.removePrefix("VL"))}?title=${e(title)}")
            },
        )
    }
    // Opened from a notification: go to that album/single.
    LaunchedEffect(Unit) {
        PendingNav.collection.collect { id ->
            if (id != null) {
                nowPlayingOpen = false
                navActions.openCollection(id)
                PendingNav.collection.value = null
            }
        }
    }
    LaunchedEffect(Unit) {
        PendingNav.openChat.collect { go ->
            if (go) {
                PendingNav.openChat.value = false
                nowPlayingOpen = false
                pagerState.animateScrollToPage(Tab.You.ordinal, animationSpec = TabSpring)
                controllers[Tab.You.ordinal].navigate("chat") { launchSingleTop = true }
            }
        }
    }
    LaunchedEffect(Unit) {
        PendingNav.spotifyImport.collect { go ->
            if (go) pagerState.animateScrollToPage(Tab.Library.ordinal, animationSpec = TabSpring)
        }
    }
    // Room invite link: open the chat (it joins the room itself).
    LaunchedEffect(Unit) {
        PendingNav.room.collect { code ->
            if (code != null) {
                nowPlayingOpen = false
                pagerState.animateScrollToPage(Tab.You.ordinal, animationSpec = TabSpring)
                controllers[Tab.You.ordinal].navigate("chat") { launchSingleTop = true }
            }
        }
    }
    // App-icon shortcut: jump to the Search tab.
    LaunchedEffect(Unit) {
        PendingNav.openSearch.collect { go ->
            if (go) {
                nowPlayingOpen = false
                pagerState.animateScrollToPage(Tab.Search.ordinal, animationSpec = TabSpring)
                PendingNav.openSearch.value = false
            }
        }
    }
    val appCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(8_000)
        runCatching { connection.library.saveStats() }
    }
    val overlay = remember { OverlayController() }
    val menus = remember(navActions, overlay) { MenuFactory(connection, navActions, overlay) }

    // Each tab's NavHost gets its own back dispatcher. The system back gesture is forwarded
    // (with its progress) to the visible tab only, so the page follows your finger.
    val lifecycleOwner = LocalLifecycleOwner.current
    val tabBack = remember(lifecycleOwner) {
        Tab.entries.map {
            object : OnBackPressedDispatcherOwner {
                override val onBackPressedDispatcher = OnBackPressedDispatcher()
                override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
            }
        }
    }

    CompositionLocalProvider(
        LocalPlayerConnection provides connection,
        LocalBottomInset provides bottomInset,
        com.aurova.music.ui.components.LocalCompactInset provides (navInset + 6.dp + (if (hasSong) CompactHeight else BarHeight) + 12.dp),
        LocalNavActions provides navActions,
        LocalOverlay provides overlay,
        LocalMenus provides menus,
    ) {
        SharedTransitionLayout(Modifier.fillMaxSize()) {
          Box(Modifier.fillMaxSize().background(c.background)) {
            // "Update available" sheet; shows itself when a newer Aurova is out.
            com.aurova.music.ui.components.UpdateSheet()
            // "Send a report?" after a crash.
            com.aurova.music.ui.components.CrashReportSheet()
            // First-launch walkthrough, over everything else, once per install.
            val onboardingSeen by connection.settings.onboardingSeen.collectAsStateWithLifecycle()
            if (!onboardingSeen) {
                Box(Modifier.fillMaxSize().zIndex(50f)) {
                    com.aurova.music.ui.onboarding.OnboardingFlow(onDone = { connection.settings.setOnboardingSeen() })
                }
            }
            // The whole screen is recorded for menus/sheets to blur only while one is open:
            // drawing through a recorded layer degrades Now Playing's progressive blur.
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (overlay.isActive) Modifier.glassSource(screenBackdrop, c.background) else Modifier),
            ) {
                // Each tab page. Upright the pages slide sideways; in landscape they move up and
                // down, the same direction as the tab rail.
                val tabPage: @Composable androidx.compose.foundation.pager.PagerScope.(Int) -> Unit = { page ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Tab switch: pages travel side by side (stacked in landscape,
                                // following the rail) as rounded cards that shrink and dim
                                // slightly in flight, then settle full-bleed.
                                val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                val d = abs(offset).coerceAtMost(1f)
                                val inFlight = (d * 2f).coerceAtMost(1f) * (1f - (d - 0.5f).coerceAtLeast(0f))
                                val s = 1f - 0.07f * (d * 2f).coerceAtMost(1f)
                                scaleX = s
                                scaleY = s
                                alpha = 1f - 0.4f * d
                                if (d > 0.001f) {
                                    shape = RoundedCornerShape((34f * inFlight.coerceAtLeast(0.6f)).dp)
                                    clip = true
                                } else {
                                    clip = false
                                }
                            },
                    ) {
                        CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides tabBack[page]) {
                            TabNavHost(Tab.entries[page], controllers[page])
                        }
                    }
                }
                if (landscape) {
                    androidx.compose.foundation.pager.VerticalPager(
                    state = pagerState,
                    userScrollEnabled = false,
                    beyondViewportPageCount = Tab.entries.size,
                    key = { it },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (landscape) Modifier.padding(start = railSpace, end = endInset) else Modifier)
                        .nestedScroll(scrollConnection)
                        .glassSource(backdrop, c.background),
                        pageContent = tabPage,
                    )
                } else {
                    HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = false,
                    beyondViewportPageCount = Tab.entries.size,
                    key = { it },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (landscape) Modifier.padding(start = railSpace, end = endInset) else Modifier)
                        .nestedScroll(scrollConnection)
                        .glassSource(backdrop, c.background),
                        pageContent = tabPage,
                    )
                }

                // Scroll-edge effects: content dissolves under the status bar and behind the chrome.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(statusInset + 22.dp)
                        .background(Brush.verticalGradient(listOf(c.background, c.background.copy(alpha = 0.85f), Color.Transparent))),
                )
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(navInset + if (landscape) 70.dp else 110.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, c.background.copy(alpha = 0.35f), c.background.copy(alpha = 0.6f)))),
                )

                AnimatedContent(
                    targetState = nowPlayingOpen && hasSong,
                    modifier = Modifier.fillMaxSize().onSizeChanged { playerHeightPx = it.height.toFloat() },
                    transitionSpec = {
                        if (pullActive || pullY != 0f) EnterTransition.None togetherWith ExitTransition.None
                        else fadeIn(tween(300, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(220))
                    },
                    label = "nowPlaying",
                ) { open ->
                    val boundsSpec = spring<Rect>(dampingRatio = 0.86f, stiffness = 360f)
                    val container = Modifier.sharedBounds(
                        rememberSharedContentState("np-container"),
                        animatedVisibilityScope = this@AnimatedContent,
                        boundsTransform = { _, _ -> boundsSpec },
                        clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(30.dp)),
                    )
                    val art = Modifier.sharedElement(
                        rememberSharedContentState("np-art"),
                        animatedVisibilityScope = this@AnimatedContent,
                        boundsTransform = { _, _ -> boundsSpec },
                    )
                    if (open) {
                        NowPlayingScreen(
                            connection = connection,
                            onCollapse = { settlePlayer(close = true) },
                            containerModifier = container.graphicsLayer {
                                translationY = pullY
                                val grow = 0.92f + 0.08f * (1f - (pullY / playerHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f))
                                scaleX = grow; scaleY = grow
                            },
                            artModifier = art,
                            shown = this@AnimatedContent.transition.targetState == androidx.compose.animation.EnterExitState.Visible,
                        )
                    } else if (landscape) {
                        SideChrome(
                            pagerState = pagerState,
                            backdrop = backdrop,
                            connection = connection,
                            hasSong = hasSong,
                            minimized = minimized,
                            onSelect = ::selectTab,
                            onPreview = { index ->
                                scope.launch { pagerState.animateScrollToPage(index, animationSpec = TabSpring) }
                            },
                            onOpenPlayer = ::openPlayer,
                            onPull = ::pullPlayer,
                            onPullEnd = ::endPullPlayer,
                            miniModifier = container,
                            miniArtModifier = art,
                        )
                    } else {
                        BottomChrome(
                            pagerState = pagerState,
                            backdrop = backdrop,
                            connection = connection,
                            hasSong = hasSong,
                            minimized = minimized || (hasSong && com.aurova.music.ui.components.ChromeControl.compactRequested),
                            onSelect = ::selectTab,
                            onPreview = { index ->
                                scope.launch { pagerState.animateScrollToPage(index, animationSpec = TabSpring) }
                            },
                            onExpandBar = { minimized = false },
                            onOpenPlayer = ::openPlayer,
                            onPull = ::pullPlayer,
                            onPullEnd = ::endPullPlayer,
                            miniModifier = container,
                            miniArtModifier = art,
                        )
                    }
                }

                if (nowPlayingOpen && hasSong) {
                    // Drag handle strip: pull the open player down to close it, following the finger.
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(36.dp)
                            .graphicsLayer { translationY = pullY }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = { endPullPlayer() },
                                    onDragCancel = { endPullPlayer() },
                                ) { change, dragAmount ->
                                    change.consume()
                                    pullPlayer(dragAmount)
                                }
                            },
                    ) {
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp)
                                .size(width = 44.dp, height = 5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.7f)),
                        )
                    }
                }
            }

            val ambient by connection.ambientOpen.collectAsStateWithLifecycle()
            androidx.compose.animation.AnimatedVisibility(ambient && hasSong, enter = fadeIn(tween(500)), exit = fadeOut(tween(300))) {
                com.aurova.music.ui.player.AmbientScreen(onClose = { connection.ambientOpen.value = false })
            }
            OverlayHost(overlay, connection, screenBackdrop)
          }
        }
    }

    // Menus, sheets and dialogs take back first (their own handlers live in OverlayHost).
    val free = !nowPlayingOpen && !overlay.isActive
    PredictiveBackHandler(enabled = nowPlayingOpen && !overlay.isActive) { progress ->
        var began = false
        try {
            progress.collect { event ->
                if (!began) {
                    began = true
                    pullActive = true
                }
                pullY = playerHeightPx * event.progress
            }
            settlePlayer(close = true)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            if (began) settlePlayer(close = false)
            throw ce
        }
    }
    BackHandler(enabled = free && atRoot && pagerState.currentPage != 0) { selectTab(0) }
    PredictiveBackHandler(enabled = free && !atRoot) { progress ->
        val dispatcher = tabBack[pagerState.currentPage].onBackPressedDispatcher
        var started = false
        try {
            progress.collect { event ->
                if (!started) {
                    dispatcher.dispatchOnBackStarted(event)
                    started = true
                } else {
                    dispatcher.dispatchOnBackProgressed(event)
                }
            }
            dispatcher.onBackPressed()
        } catch (e: kotlinx.coroutines.CancellationException) {
            if (started) dispatcher.dispatchOnBackCancelled()
            throw e
        }
    }
}

// --------------------------------------------------------------- per-tab nav

@Composable
private fun TabNavHost(tab: Tab, controller: NavHostController) {
    val motionOn = com.aurova.music.data.ExtraPrefs.bool(androidx.compose.ui.platform.LocalContext.current, "animTransitions", true)
    NavHost(
        navController = controller,
        startDestination = ROOT,
        modifier = Modifier.fillMaxSize(),
        // Settings › Tampilan › Animasi transisi: off means instant screen changes.
        enterTransition = { if (!motionOn) EnterTransition.None else slideInHorizontally(SlideSpring) { it / 4 } + fadeIn(FadeSpring) + scaleIn(ScaleSpring, initialScale = 0.96f) },
        exitTransition = { if (!motionOn) ExitTransition.None else slideOutHorizontally(SlideSpring) { -it / 5 } + fadeOut(FadeSpring, targetAlpha = 0.6f) + scaleOut(ScaleSpring, targetScale = 0.98f) },
        popEnterTransition = { if (!motionOn) EnterTransition.None else slideInHorizontally(SlideSpring) { -it / 5 } + fadeIn(FadeSpring, initialAlpha = 0.6f) + scaleIn(ScaleSpring, initialScale = 0.98f) },
        popExitTransition = { if (!motionOn) ExitTransition.None else slideOutHorizontally(SlideSpring) { it / 4 } + fadeOut(FadeSpring) + scaleOut(ScaleSpring, targetScale = 0.96f) },
    ) {
        composable(ROOT) {
          Page {
            when (tab) {
                Tab.Home -> HomeScreen()
                Tab.Library -> LibraryScreen(
                    onOpenList = { kind -> controller.navigate(if (kind == "replay") "replay" else "library/songs/$kind") },
                    onOpenLibrary = { kind -> controller.navigate("library/grid/$kind") },
                )
                Tab.You -> AccountScreen(onBack = {}, onSignIn = { controller.navigate("login") }, onSettings = { controller.navigate("account") { launchSingleTop = true } }, onChat = { controller.navigate("chat") { launchSingleTop = true } }, onOpen = { r -> controller.navigate(r) { launchSingleTop = true } }, part = 1)
                Tab.Search -> SearchScreen()
            }
          }
        }
        composable("library/songs/{kind}") { entry ->
            Page { SongListScreen(kind = entry.arguments?.getString("kind") ?: "recents", onBack = { controller.popBackStack() }) }
        }
        composable("replay") {
            Page { com.aurova.music.ui.library.ReplayScreen(onBack = { controller.popBackStack() }) }
        }
        composable("library/grid/{kind}") {
            Page { LibraryGridScreen(onBack = { controller.popBackStack() }) }
        }
        composable(
            "section/{browseId}?params={params}&title={title}",
            arguments = listOf(
                androidx.navigation.navArgument("params") { defaultValue = "" },
                androidx.navigation.navArgument("title") { defaultValue = "" },
            ),
        ) {
            Page { com.aurova.music.ui.collection.SectionScreen(onBack = { controller.popBackStack() }) }
        }
        composable(
            "playlist-add/{playlistId}?title={title}",
            arguments = listOf(androidx.navigation.navArgument("title") { defaultValue = "" }),
        ) {
            Page { com.aurova.music.ui.collection.AddSongsScreen(onBack = { controller.popBackStack() }) }
        }
        composable("collection/{browseId}") {
            Page { CollectionScreen(onBack = { controller.popBackStack() }) }
        }
        composable("localplaylist/{id}") { entry ->
            Page { com.aurova.music.ui.collection.LocalPlaylistScreen(id = entry.arguments?.getString("id").orEmpty(), onBack = { controller.popBackStack() }) }
        }
        composable("account") {
            Page { AccountScreen(onBack = { controller.popBackStack() }, onSignIn = { controller.navigate("login") }, onIsland = { controller.navigate("island") { launchSingleTop = true } }, onOpen = { r -> controller.navigate(r) { launchSingleTop = true } }, part = 2) }
        }
        composable("island") {
            Page { com.aurova.music.ui.island.IslandSettingsScreen(onBack = { controller.popBackStack() }) }
        }
        composable("adminpanel") {
            Page { com.aurova.music.ui.account.AdminScreen(onBack = { controller.popBackStack() }) }
        }
        composable("profile") {
            Page { com.aurova.music.ui.chat.ProfileScreen(onBack = { controller.popBackStack() }) }
        }
        composable("chat") {
            Page { com.aurova.music.ui.account.ChatOrOff(onBack = { controller.popBackStack() }, onSignIn = { controller.navigate("login") }, onOpenProfile = { controller.navigate("profile") { launchSingleTop = true } }) }
        }
        composable("login") {
            Page { LoginScreen(onDone = { controller.popBackStack() }) }
        }
        composable("musicaccount") {
            Page { com.aurova.music.ui.account.MusicAccountScreen(onBack = { controller.popBackStack() }, onConnect = { controller.navigate("login") }) }
        }
    }
}

/**
 * Every navigation destination is opaque: while a page slides away (back swipe), the
 * page underneath must not show through it.
 */
@Composable
private fun Page(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) { content() }
}

// ----------------------------------------------------------------- chrome

@Composable
private fun BottomChrome(
    pagerState: PagerState,
    backdrop: GlassBackdrop,
    connection: PlayerConnection,
    hasSong: Boolean,
    minimized: Boolean,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    onExpandBar: () -> Unit,
    onOpenPlayer: () -> Unit,
    onPull: (Float) -> Unit = {},
    onPullEnd: (Float) -> Unit = {},
    miniModifier: Modifier,
    miniArtModifier: Modifier,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = ChromeMargin, end = ChromeMargin, bottom = 6.dp),
        ) {
            val width = maxWidth
            val spring = spring<Dp>(dampingRatio = 0.8f, stiffness = 420f)
            val rowHeight by animateDpAsState(if (minimized) CompactHeight else BarHeight, spring, label = "rowH")
            val tabWidth by animateDpAsState(if (minimized) CompactHeight else width - BarHeight - ChromeGap, spring, label = "tabW")
            val miniX by animateDpAsState(if (minimized) CompactHeight + ChromeGap else 0.dp, spring, label = "miniX")
            val miniW by animateDpAsState(if (minimized) width - (CompactHeight + ChromeGap) * 2 else width, spring, label = "miniW")
            val miniH by animateDpAsState(if (minimized) CompactHeight else MiniHeight, spring, label = "miniH")
            val totalHeight = BarHeight + if (hasSong) MiniHeight + ChromeGap else 0.dp
            val miniY by animateDpAsState(if (minimized) totalHeight - CompactHeight else 0.dp, spring, label = "miniY")

            Box(Modifier.fillMaxWidth().height(totalHeight)) {
                AnimatedVisibility(
                    visible = hasSong,
                    enter = fadeIn() + scaleIn(initialScale = 0.9f),
                    exit = fadeOut() + scaleOut(targetScale = 0.9f),
                    modifier = Modifier.offset(x = miniX, y = miniY),
                ) {
                    MiniPlayer(
                        connection = connection,
                        backdrop = backdrop,
                        onExpand = onOpenPlayer,
                        onPull = onPull,
                        onPullEnd = onPullEnd,
                        modifier = miniModifier.width(miniW).height(miniH),
                        artModifier = miniArtModifier,
                        compact = minimized,
                    )
                }

                GlassTabBar(
                    backdrop = backdrop,
                    pagerState = pagerState,
                    compact = minimized,
                    onSelect = onSelect,
                    onPreview = onPreview,
                    onExpand = onExpandBar,
                    modifier = Modifier.align(Alignment.BottomStart).width(tabWidth).height(rowHeight),
                )

                GlassCircleButton(
                    backdrop = backdrop,
                    icon = Icons.Rounded.Search,
                    description = "Search",
                    selected = pagerState.targetPage == Tab.Search.ordinal,
                    onClick = { onSelect(Tab.Search.ordinal) },
                    modifier = Modifier.align(Alignment.BottomEnd).size(rowHeight),
                )
            }
        }
    }
}

@Composable
private fun GlassTabBar(
    backdrop: GlassBackdrop,
    pagerState: PagerState,
    compact: Boolean,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier,
) {
    val c = AppTheme.colors
    var lift by remember { mutableFloatStateOf(0f) }
    Box(
        modifier
            .graphicsLayer {
                val s = 1f + 0.035f * lift
                scaleX = s
                scaleY = s
            }
            .shadow(24.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.35f), clip = false)
            .liquidGlass(backdrop, chromeGlass(c.isDark)),
    ) {
        Crossfade(compact, animationSpec = tween(180), label = "tabCompact") { isCompact ->
            if (isCompact) {
                val tab = BAR_TABS.getOrNull(pagerState.currentPage) ?: Tab.Home
                Box(
                    Modifier.fillMaxSize().bounceClick(pressedScale = 0.88f, onClick = onExpand),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tab.icon, tab.label(),
                        tint = if (pagerState.currentPage < BAR_TABS.size) c.accent else c.label,
                        modifier = Modifier.size(27.dp),
                    )
                }
            } else {
                TabRow(backdrop, pagerState, onSelect, onPreview) { lift = it }
            }
        }
    }
}

/**
 * Tab row with the iOS 26 lens: tap to switch; press-and-hold (or swipe) lifts a
 * magnifying glass bubble you can slide across the tabs, and the pages follow live.
 */
@Composable
private fun TabRow(
    backdrop: GlassBackdrop,
    pagerState: PagerState,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    onLift: (Float) -> Unit,
) {
    val c = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val select by rememberUpdatedState(onSelect)
    val preview by rememberUpdatedState(onPreview)

    BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
        val count = BAR_TABS.size
        val itemWidth = maxWidth / count
        val itemPx = with(density) { itemWidth.toPx() }
        val widthPx = itemPx * count

        var dragging by remember { mutableStateOf(false) }
        var dragX by remember { mutableFloatStateOf(0f) }
        var hovered by remember { mutableIntStateOf(-1) }

        // Lift up fast with a little bounce; settle back quickly on release so the lens never lingers thick.
        val lift by animateFloatAsState(
            if (dragging) 1f else 0f,
            if (dragging) spring(dampingRatio = 0.55f, stiffness = 520f) else tween(durationMillis = 200),
            label = "lift",
        )
        LaunchedEffect(lift) { onLift(lift) }

        // The indicator rides the pager itself, so tabs, bar and pages move as one.
        val pagePos = pagerState.currentPage + pagerState.currentPageOffsetFraction
        val restCenter = (pagePos.coerceIn(0f, count - 1f) + 0.5f) * itemPx
        val center = if (dragging) dragX else restCenter
        val indicatorAlpha = if (dragging) 1f else (1f - (pagePos - (count - 1)).coerceIn(0f, 1f))

        fun indexAt(x: Float) = (x / itemPx).toInt().coerceIn(0, count - 1)

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(count, itemPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tapped = indexAt(down.position.x)
                        val outcome = withTimeoutOrNull(170L) {
                            awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: TapUp
                        }
                        if (outcome === TapUp) {
                            select(tapped)
                            return@awaitEachGesture
                        }
                        // Lens mode: long press or swipe.
                        dragging = true
                        dragX = down.position.x.coerceIn(itemPx / 2, widthPx - itemPx / 2)
                        hovered = tapped
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        drag(down.id) { change ->
                            change.consume()
                            dragX = change.position.x.coerceIn(itemPx / 2, widthPx - itemPx / 2)
                            val idx = indexAt(change.position.x)
                            if (idx != hovered) {
                                hovered = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                preview(idx)
                            }
                        }
                        val target = hovered
                        dragging = false
                        hovered = -1
                        select(target)
                    }
                },
        ) {
            // Glass lens / selection pill.
            // The lens: a round piece of real glass that bends what is behind it, with a bright rim (iOS 26 style).
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((center - itemPx / 2).roundToInt(), 0) }
                    // Like the reference bar: a capsule as wide as one tab and 7/8 of the bar's height.
                    .width(itemWidth)
                    .fillMaxHeight(0.875f)
                    .graphicsLayer {
                        alpha = indicatorAlpha
                        scaleX = 1f + 0.06f * lift
                        scaleY = 1f + 0.06f * lift
                    }
                    .shadow((8 * lift).dp, RoundedCornerShape(50), ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
                    .liquidGlass(backdrop, LensGlass(c.isDark), corner = 1000.dp),
            )

            Row(Modifier.fillMaxSize()) {
                BAR_TABS.forEachIndexed { i, tab ->
                    val itemCenter = (i + 0.5f) * itemPx
                    val closeness = (1f - abs(center - itemCenter) / itemPx).coerceIn(0f, 1f)
                    val selected = if (dragging) i == hovered else abs(pagePos - i) < 0.5f
                    val tint = c.label
                    val magnify = 1f + 0.28f * lift * closeness
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer { scaleX = magnify; scaleY = magnify },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(tab.icon, tab.label(), tint = tint, modifier = Modifier.size(27.dp))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            tab.label(),
                            style = AppTheme.type.caption2.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = tint,
                        )
                    }
                }
            }
        }
    }
}

private val TapUp = Any()

/** The glass of the tab lens: strong bend at its rim, a light tint and a bright rim line. */
private fun LensGlass(dark: Boolean) = GlassStyle(
    tint = Color.White.copy(alpha = if (dark) 0.07f else 0.14f),
    blur = 2.dp,
    refraction = 30.dp,
    band = 26.dp,
    chroma = 0.22f,
    sheen = if (dark) 0.16f else 0.30f,
    rim = 0.9f,
    edge = Color.White.copy(alpha = if (dark) 0.22f else 0.45f),
)

@Composable
private fun GlassCircleButton(
    backdrop: GlassBackdrop,
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val c = AppTheme.colors
    Box(
        modifier
            .shadow(24.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.35f))
            .liquidGlass(backdrop, chromeGlass(c.isDark))
            .bounceClick(pressedScale = 0.86f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = if (selected) c.accent else c.label, modifier = Modifier.size(28.dp))
    }
}

// ------------------------------------------------------------ landscape chrome

/**
 * Landscape chrome: the tab bar stands up as a glass rail on the left with Search under it,
 * and the mini-player floats in the bottom-right corner, so the content gets the full height.
 */
@Composable
private fun SideChrome(
    pagerState: PagerState,
    backdrop: GlassBackdrop,
    connection: PlayerConnection,
    hasSong: Boolean,
    minimized: Boolean,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    onOpenPlayer: () -> Unit,
    onPull: (Float) -> Unit = {},
    onPullEnd: (Float) -> Unit = {},
    miniModifier: Modifier,
    miniArtModifier: Modifier,
) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
                .padding(start = RailMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ChromeGap),
        ) {
            GlassTabRail(
                backdrop = backdrop,
                pagerState = pagerState,
                onSelect = onSelect,
                onPreview = onPreview,
                modifier = Modifier.width(RailWidth).height(RailItem * BAR_TABS.size + 8.dp),
            )
            GlassCircleButton(
                backdrop = backdrop,
                icon = Icons.Rounded.Search,
                description = "Search",
                selected = pagerState.targetPage == Tab.Search.ordinal,
                onClick = { onSelect(Tab.Search.ordinal) },
                modifier = Modifier.size(RailWidth),
            )
        }

        AnimatedVisibility(
            visible = hasSong,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Bottom))
                .padding(end = 18.dp, bottom = 8.dp),
        ) {
            val spring = spring<Dp>(dampingRatio = 0.8f, stiffness = 420f)
            val width by animateDpAsState(if (minimized) 250.dp else 380.dp, spring, label = "landMiniW")
            MiniPlayer(
                connection = connection,
                backdrop = backdrop,
                onExpand = onOpenPlayer,
                onPull = onPull,
                onPullEnd = onPullEnd,
                modifier = miniModifier.width(width).height(LandMiniHeight),
                artModifier = miniArtModifier,
                compact = minimized,
            )
        }
    }
}

/** The tab bar stood on its side: same lens (press-and-hold, then slide), moving vertically. */
@Composable
private fun GlassTabRail(
    backdrop: GlassBackdrop,
    pagerState: PagerState,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    modifier: Modifier,
) {
    val c = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val select by rememberUpdatedState(onSelect)
    val preview by rememberUpdatedState(onPreview)

    var dragging by remember { mutableStateOf(false) }
    val lift by animateFloatAsState(if (dragging) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 520f), label = "railLift")

    Box(
        modifier
            .graphicsLayer {
                val s = 1f + 0.035f * lift
                scaleX = s
                scaleY = s
            }
            .shadow(24.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.35f), clip = false)
            .liquidGlass(backdrop, chromeGlass(c.isDark)),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
            val count = BAR_TABS.size
            val itemHeight = maxHeight / count
            val itemPx = with(density) { itemHeight.toPx() }
            val heightPx = itemPx * count

            var dragY by remember { mutableFloatStateOf(0f) }
            var hovered by remember { mutableIntStateOf(-1) }

            val pagePos = pagerState.currentPage + pagerState.currentPageOffsetFraction
            val restCenter = (pagePos.coerceIn(0f, count - 1f) + 0.5f) * itemPx
            val center = if (dragging) dragY else restCenter
            val indicatorAlpha = if (dragging) 1f else (1f - (pagePos - (count - 1)).coerceIn(0f, 1f))

            fun indexAt(y: Float) = (y / itemPx).toInt().coerceIn(0, count - 1)

            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(count, itemPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val tapped = indexAt(down.position.y)
                            val outcome = withTimeoutOrNull(170L) {
                                awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: TapUp
                            }
                            if (outcome === TapUp) {
                                select(tapped)
                                return@awaitEachGesture
                            }
                            dragging = true
                            dragY = down.position.y.coerceIn(itemPx / 2, heightPx - itemPx / 2)
                            hovered = tapped
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            drag(down.id) { change ->
                                change.consume()
                                dragY = change.position.y.coerceIn(itemPx / 2, heightPx - itemPx / 2)
                                val idx = indexAt(change.position.y)
                                if (idx != hovered) {
                                    hovered = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    preview(idx)
                                }
                            }
                            val target = hovered
                            dragging = false
                            hovered = -1
                            select(target)
                        }
                    },
            ) {
                // Glass lens / selection pill.
                Box(
                    Modifier
                        .offset { IntOffset(0, (center - itemPx / 2).roundToInt()) }
                        .fillMaxWidth()
                        .height(itemHeight)
                        .graphicsLayer {
                            alpha = indicatorAlpha
                            scaleX = 1f + 0.32f * lift
                            scaleY = 1f + 0.22f * lift
                        }
                        .shadow((10 * lift).dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
                        .clip(CircleShape)
                        .background(
                            if (c.isDark) Color.White.copy(alpha = 0.16f + 0.08f * lift)
                            else Color.Black.copy(alpha = 0.08f - 0.04f * lift)
                        )
                        .border((0.8f * lift).dp, Color.White.copy(alpha = 0.6f * lift), CircleShape),
                )

                Column(Modifier.fillMaxSize()) {
                    BAR_TABS.forEachIndexed { i, tab ->
                        val itemCenter = (i + 0.5f) * itemPx
                        val closeness = (1f - abs(center - itemCenter) / itemPx).coerceIn(0f, 1f)
                        val selected = if (dragging) i == hovered else abs(pagePos - i) < 0.5f
                        val tint = c.label
                        val magnify = 1f + 0.28f * lift * closeness
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .graphicsLayer { scaleX = magnify; scaleY = magnify },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(tab.icon, tab.label(), tint = tint, modifier = Modifier.size(25.dp))
                            Spacer(Modifier.height(1.dp))
                            Text(
                                tab.label(),
                                style = AppTheme.type.caption2.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                color = tint,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Navigation requested from outside the UI (a notification tap). */
object PendingNav {
    val collection = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    /** App-icon shortcut asked to open Search. */
    val openSearch = kotlinx.coroutines.flow.MutableStateFlow(false)
    /** A room invite link was opened: the code to join (consumed by the chat screen). */
    val room = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    /** Home asked to open "Dengar Bersama". */
    val openChat = kotlinx.coroutines.flow.MutableStateFlow(false)
    /** Settings asked to start the Spotify playlist import (Library handles it). */
    val spotifyImport = kotlinx.coroutines.flow.MutableStateFlow(false)
}
