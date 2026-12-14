package com.maloy.muzza

import com.maloy.muzza.ui.halo.HaloTopAppBar

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.content.Intent.ACTION_SEARCH
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.valentinilk.shimmer.LocalShimmerTheme
import com.maloy.innertube.YouTube
import com.maloy.innertube.models.SongItem
import com.maloy.innertube.models.WatchEndpoint
import com.maloy.innertube.utils.parseCookieString
import com.maloy.muzza.constants.AccountImageUrlKey
import com.maloy.muzza.constants.AdaptiveAtmosphereKey
import com.maloy.muzza.constants.AppBarHeight
import com.maloy.muzza.constants.HaloPreset
import androidx.datastore.preferences.core.edit
import com.maloy.muzza.constants.HaloPremiumDefaultAppliedKey
import com.maloy.muzza.constants.HaloPresetKey
import com.maloy.muzza.constants.HeroImageVersionKey
import com.maloy.muzza.constants.DarkMode
import com.maloy.muzza.constants.DarkModeKey
import com.maloy.muzza.constants.DefaultOpenTabKey
import com.maloy.muzza.constants.DisableScreenshotKey
import com.maloy.muzza.constants.DynamicThemeKey
import com.maloy.muzza.constants.FirstSetupPassed
import com.maloy.muzza.constants.InnerTubeCookieKey
import com.maloy.muzza.constants.ListenTogetherUsernameKey
import com.maloy.muzza.constants.MiniPlayerHeight
import com.maloy.muzza.constants.NavigationBarAnimationSpec
import com.maloy.muzza.constants.NavigationBarHeight
import com.maloy.muzza.constants.NavigationTab
import com.maloy.muzza.constants.PauseSearchHistoryKey
import com.maloy.muzza.constants.PureBlackKey
import com.maloy.muzza.constants.SearchSource
import com.maloy.muzza.constants.SearchSourceKey
import com.maloy.muzza.constants.SelectedThemeColorKey
import com.maloy.muzza.constants.SlimNavBarKey
import com.maloy.muzza.constants.StopMusicOnTaskClearKey
import com.maloy.muzza.db.MusicDatabase
import com.maloy.muzza.db.entities.SearchHistory
import com.maloy.muzza.extensions.toEnum
import com.maloy.muzza.models.toMediaMetadata
import com.maloy.muzza.playback.DownloadUtil
import com.maloy.muzza.playback.MusicService
import com.maloy.muzza.playback.MusicService.MusicBinder
import com.maloy.muzza.playback.PlayerConnection
import com.maloy.muzza.playback.queues.YouTubeQueue
import com.maloy.muzza.ui.component.BottomSheetMenu
import com.maloy.muzza.ui.component.IconButton
import com.maloy.muzza.ui.component.LocalMenuState
import com.maloy.muzza.ui.component.TopSearch
import com.maloy.muzza.ui.component.rememberBottomSheetState
import com.maloy.muzza.ui.component.shimmer.ShimmerTheme
import com.maloy.muzza.ui.halo.HaloHero
import com.maloy.muzza.ui.halo.HaloHomeLockup
import com.maloy.muzza.ui.halo.HaloNavBar
import com.maloy.muzza.ui.halo.HaloNavEntry
import com.maloy.muzza.ui.halo.HaloPaletteExtractor
import com.maloy.muzza.ui.halo.HaloSplash
import com.maloy.muzza.ui.halo.HaloTheme
import com.maloy.muzza.ui.menu.YouTubeSongMenu
import com.maloy.muzza.ui.player.BottomSheetPlayer
import com.maloy.muzza.ui.screens.Screens
import com.maloy.muzza.ui.screens.navigationBuilder
import com.maloy.muzza.ui.screens.search.LocalSearchScreen
import com.maloy.muzza.ui.screens.search.OnlineSearchScreen
import com.maloy.muzza.ui.screens.settings.checkForUpdates
import com.maloy.muzza.ui.screens.settings.isNewerVersion
import com.maloy.muzza.ui.theme.ColorSaver
import com.maloy.muzza.ui.halo.HaloOffWhite
import com.maloy.muzza.ui.theme.DefaultThemeColor
import com.maloy.muzza.ui.theme.MuzzaTheme
import com.maloy.muzza.ui.theme.extractThemeColor
import com.maloy.muzza.ui.wrap.HaloWrapEligibility
import com.maloy.muzza.ui.wrap.HaloWrapNotifier
import com.maloy.muzza.ui.wrap.HaloWrapRepository
import com.maloy.muzza.utils.SyncUtils
import com.maloy.muzza.ui.utils.appBarScrollBehavior
import com.maloy.muzza.ui.utils.backToMain
import com.maloy.muzza.ui.utils.resetHeightOffset
import com.maloy.muzza.utils.Updater
import com.maloy.muzza.utils.dataStore
import com.maloy.muzza.utils.get
import com.maloy.muzza.utils.rememberEnumPreference
import com.maloy.muzza.utils.rememberPreference
import com.maloy.muzza.utils.rememberVoiceInput
import com.maloy.muzza.utils.reportException
import com.maloy.muzza.utils.updateLanguage
import com.maloy.muzza.utils.urlEncode
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.net.URLDecoder
import javax.inject.Inject
import java.util.Locale
import kotlin.time.Duration.Companion.days

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils

    @Inject
    lateinit var listenTogetherManager: com.maloy.muzza.listentogether.ListenTogetherManager

    @Inject
    lateinit var wrapRepository: HaloWrapRepository

    private var playerConnection: PlayerConnection? = null
    private var playerConnectionSnapshot by mutableStateOf<PlayerConnection?>(null)
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service is MusicBinder) {
                playerConnection = PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                playerConnectionSnapshot = playerConnection
                listenTogetherManager.setPlayerConnection(playerConnection)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            listenTogetherManager.setPlayerConnection(null)
            playerConnection?.dispose()
        }
    }


    // storage permission helpers
    private val mediaPermissionLevel =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private val permissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}

    private var latestVersionName by mutableStateOf(BuildConfig.VERSION_NAME)

    override fun onStart() {
        super.onStart()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startService(Intent(this, MusicService::class.java))
        } else {
            startService(Intent(this, MusicService::class.java))
        }
        bindService(
            Intent(this, MusicService::class.java),
            serviceConnection,
            BIND_AUTO_CREATE
        )
    }

    override fun onStop() {
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) {
            listenTogetherManager.disconnect()
        }
        super.onDestroy()
        if (dataStore.get(
                StopMusicOnTaskClearKey,
                false
            ) && playerConnection?.isPlaying?.value == true && isFinishing
        ) {
            stopService(Intent(this, MusicService::class.java))
            unbindService(serviceConnection)
            playerConnection?.dispose()
            playerConnection = null
            playerConnectionSnapshot = null
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter", "ObsoleteSdkInt", "RememberReturnType")
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        listenTogetherManager.initialize()
        lifecycleScope.launch {
            dataStore.data
                .map { it[DisableScreenshotKey] ?: false }
                .distinctUntilChanged()
                .collectLatest {
                    if (it) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }

        val sharedPreferences = getSharedPreferences("app_settings",MODE_PRIVATE)
        val savedLanguage =
            sharedPreferences.getString("app_language", Locale.getDefault().language) ?: "en"
        updateLanguage(this, savedLanguage)

        setContent {

            var showBadge by remember { mutableStateOf(false) }
            var latestVersion by remember { mutableStateOf("") }
            LaunchedEffect(Unit) {
                val newVersion = checkForUpdates()
                if (newVersion != null && isNewerVersion(newVersion, BuildConfig.VERSION_NAME)) {
                    showBadge = true
                    latestVersion = newVersion
                } else {
                    showBadge = false
                }
            }

            LaunchedEffect(Unit) {
                if (System.currentTimeMillis() - Updater.lastCheckTime > 1.days.inWholeMilliseconds) {
                    Updater.getLatestVersionName().onSuccess {
                        latestVersionName = it
                    }
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            val enableDynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = true)
            val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
            val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
            val isSystemInDarkTheme = isSystemInDarkTheme()
            val (haloPresetName) = rememberPreference(HaloPresetKey, HaloPreset.PREMIUM.name)
            val haloPreset = remember(haloPresetName) { haloPresetName.toEnum(HaloPreset.PREMIUM) }

            // Premium is HALO's first impression now. An install that never picked a preset still
            // carries the old glass default, so it moves across once and only once; a preset the
            // listener actually chose is left alone.
            LaunchedEffect(Unit) {
                if (dataStore[HaloPremiumDefaultAppliedKey] != true) {
                    dataStore.edit { prefs ->
                        prefs[HaloPremiumDefaultAppliedKey] = true
                        if (prefs[HaloPresetKey] == null) {
                            prefs[HaloPresetKey] = HaloPreset.PREMIUM.name
                        }
                    }
                }
            }
            val (haloAdaptive) = rememberPreference(AdaptiveAtmosphereKey, false)
            val (haloHeroVersion) = rememberPreference(HeroImageVersionKey, 0L)
            var haloAdaptiveSeed by remember { mutableStateOf<Int?>(null) }

            LaunchedEffect(haloAdaptive, haloHeroVersion) {
                haloAdaptiveSeed = if (haloAdaptive && haloHeroVersion > 0L) {
                    HaloHero.fileFor(this@MainActivity, haloHeroVersion)?.let { file ->
                        HaloPaletteExtractor.extract(
                            this@MainActivity,
                            file,
                            "hero-$haloHeroVersion",
                        )
                    }
                } else {
                    null
                }
            }
            val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
                if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
            }
            LaunchedEffect(useDarkTheme) {
                setSystemBarAppearance(useDarkTheme)
            }
            val (selectedThemeColorInt) = rememberPreference(SelectedThemeColorKey, defaultValue = HaloOffWhite.toArgb())
            val selectedThemeColor = Color(selectedThemeColorInt)

            var themeColor by rememberSaveable(stateSaver = ColorSaver) {
                mutableStateOf(selectedThemeColor)
            }

            LaunchedEffect(selectedThemeColor) {
                if (!enableDynamicTheme) {
                    themeColor = selectedThemeColor
                }
            }

            LaunchedEffect(playerConnection, enableDynamicTheme, isSystemInDarkTheme, haloAdaptive) {
                // Adaptive Atmosphere owns the palette when it is on; song artwork must not
                // recolour the interface behind the user's chosen wallpaper.
                if (haloAdaptive) {
                    themeColor = selectedThemeColor
                    return@LaunchedEffect
                }
                val playerConnection = playerConnection
                if (!enableDynamicTheme || playerConnection == null) {
                    themeColor = selectedThemeColor
                    return@LaunchedEffect
                }
                playerConnection.service.currentMediaMetadata.collectLatest { song ->
                    themeColor = if (song != null) {
                        withContext(Dispatchers.IO) {
                            val result = imageLoader.execute(
                                ImageRequest.Builder(this@MainActivity)
                                    .data(song.thumbnailUrl)
                                    .allowHardware(false)
                                    .build()
                            )
                            (result.drawable as? BitmapDrawable)?.bitmap?.extractThemeColor()
                                ?: selectedThemeColor
                        }
                    } else selectedThemeColor
                }
            }
            if (checkSelfPermission(mediaPermissionLevel) == PackageManager.PERMISSION_DENIED) {
                permissionsLauncher.launch(arrayOf(mediaPermissionLevel))
            }
            // Only BLUETOOTH_CONNECT is declared and used: it lets the player receive the
            // connect/disconnect broadcast behind "auto-play when a Bluetooth device connects".
            // Scanning, advertising and location were requested but never part of the app.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionsLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    permissionsLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                }
            }

            HaloTheme(
                preset = haloPreset,
                accent = haloAdaptiveSeed?.let { Color(it) } ?: themeColor,
                darkTheme = useDarkTheme,
                pureBlack = pureBlack,
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    val context = LocalContext.current
                    val focusManager = LocalFocusManager.current
                    val density = LocalDensity.current
                    val windowsInsets = WindowInsets.systemBars
                    val bottomInset = with(density) { windowsInsets.getBottom(density).toDp() }

                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()

                    val (slimNav) = rememberPreference(SlimNavBarKey, defaultValue = true)
                    val navigationItems = remember { Screens.MainScreens }
                    val defaultOpenTab = remember {
                        dataStore[DefaultOpenTabKey].toEnum(defaultValue = NavigationTab.HOME)
                    }
                    val tabOpenedFromShortcut = remember {
                        when (intent?.action) {
                            ACTION_HOME -> NavigationTab.HOME
                            ACTION_EXPLORE -> NavigationTab.EXPLORE
                            ACTION_LIBRARY -> NavigationTab.LIBRARY
                            else -> null
                        }
                    }
                    val topLevelScreens = listOf(
                        Screens.Home.route,
                        Screens.Explore.route,
                        Screens.Library.route,
                        "settings"
                    )

                    val (query, onQueryChange) = rememberSaveable(stateSaver = TextFieldValue.Saver) {
                        mutableStateOf(TextFieldValue())
                    }
                    var voiceInputText by rememberSaveable(stateSaver = TextFieldValue.Saver) {
                        mutableStateOf(TextFieldValue())
                    }
                    val (startVoiceInput,isVoiceInputAvailable) = rememberVoiceInput(
                        onResult = { recognizedText ->
                            voiceInputText = TextFieldValue(recognizedText)
                        }
                    )
                    var active by rememberSaveable {
                        mutableStateOf(false)
                    }
                    val onActiveChange: (Boolean) -> Unit = { newActive ->
                        active = newActive
                        if (!newActive) {
                            focusManager.clearFocus()
                            if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                                onQueryChange(TextFieldValue())
                            }
                        }
                    }
                    var searchSource by rememberEnumPreference(SearchSourceKey, SearchSource.ONLINE)

                    val searchBarFocusRequester = remember { FocusRequester() }

                    val onSearch: (String) -> Unit = {
                        if (it.isNotEmpty()) {
                            onActiveChange(false)
                            navController.navigate("search/${it.urlEncode()}")
                            if (dataStore[PauseSearchHistoryKey] != true) {
                                database.query {
                                    insert(SearchHistory(query = it))
                                }
                            }
                        }
                    }

                    var openSearchImmediately: Boolean by remember {
                        mutableStateOf(intent?.action == ACTION_SEARCH)
                    }

                    val shouldShowSearchBar = remember(active, navBackStackEntry) {
                        (active || navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } || navBackStackEntry?.destination?.route?.startsWith(
                            "search/"
                        ) == true)
                    }
                    val shouldShowNavigationBar = remember(navBackStackEntry, active) {
                        navBackStackEntry?.destination?.route == null ||
                                navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } && !active
                    }
                    val navigationBarHeight by animateDpAsState(
                        targetValue = if (shouldShowNavigationBar) NavigationBarHeight else 0.dp,
                        animationSpec = NavigationBarAnimationSpec,
                        label = ""
                    )

                    // HALO WRAP owns the whole screen: the story is the page, so the mini player
                    // leaves while the recap is open and adds no inset under it. Playback is not
                    // touched - it lives in the service, not in this sheet.
                    val isWrapRoute = remember(navBackStackEntry) {
                        navBackStackEntry?.destination?.route?.startsWith("halo_wrap") == true
                    }

                    val playerBottomSheetState = rememberBottomSheetState(
                        dismissedBound = 0.dp,
                        collapsedBound = bottomInset +
                            (if (shouldShowNavigationBar) NavigationBarHeight else 0.dp) +
                            (if (isWrapRoute) 0.dp else MiniPlayerHeight),
                        expandedBound = maxHeight,
                    )

                    val playerAwareWindowInsets = remember(
                        bottomInset,
                        shouldShowNavigationBar,
                        isWrapRoute,
                        playerBottomSheetState.isDismissed
                    ) {
                        var bottom = bottomInset
                        if (shouldShowNavigationBar) bottom += NavigationBarHeight
                        if (!isWrapRoute && !playerBottomSheetState.isDismissed) {
                            bottom += MiniPlayerHeight
                        }
                        windowsInsets
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                            .add(WindowInsets(top = AppBarHeight, bottom = bottom))
                    }

                    val searchBarScrollBehavior = appBarScrollBehavior(
                        canScroll = {
                            navBackStackEntry?.destination?.route?.startsWith("search/") == false &&
                                    (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                        }
                    )
                    val TopAppBarScrollBehavior = appBarScrollBehavior(
                        canScroll = {
                            navBackStackEntry?.destination?.route?.startsWith("search/") == false &&
                                    (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                        }
                    )

                    var showOptionsDropdown by remember { mutableStateOf(false) }

                    val (firstSetupPassed) = rememberPreference(
                        FirstSetupPassed,
                        defaultValue = false
                    )

                    LaunchedEffect(Unit) {
                        // HALO opens straight on the feed: there is no welcome wizard in front of
                        // it any more, so a first launch just marks setup as done.
                        if (!firstSetupPassed) {
                            dataStore.edit { it[FirstSetupPassed] = true }
                        }
                    }

                    LaunchedEffect(voiceInputText.text) {
                        if (voiceInputText.text.isNotEmpty() && voiceInputText.text != query.text) {
                            onQueryChange(voiceInputText)
                        }
                    }

                    LaunchedEffect(navBackStackEntry) {
                        if (navBackStackEntry?.destination?.route?.startsWith("search/") == true) {
                            val searchQuery =
                                withContext(Dispatchers.IO) {
                                    if (navBackStackEntry
                                            ?.arguments
                                            ?.getString(
                                                "query",
                                            )!!
                                            .contains(
                                                "%",
                                            )
                                    ) {
                                        navBackStackEntry?.arguments?.getString(
                                            "query",
                                        )!!
                                    } else {
                                        URLDecoder.decode(
                                            navBackStackEntry?.arguments?.getString("query")!!,
                                            "UTF-8"
                                        )
                                    }
                                }
                            onQueryChange(
                                TextFieldValue(
                                    searchQuery,
                                    TextRange(searchQuery.length)
                                )
                            )
                        } else if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                            onQueryChange(TextFieldValue())
                        }
                        searchBarScrollBehavior.state.resetHeightOffset()
                        TopAppBarScrollBehavior.state.resetHeightOffset()
                    }
                    LaunchedEffect(active) {
                        if (active) {
                            searchBarScrollBehavior.state.resetHeightOffset()
                            TopAppBarScrollBehavior.state.resetHeightOffset()
                        }
                    }

                    LaunchedEffect(playerConnection) {
                        val player = playerConnection?.player ?: return@LaunchedEffect
                        if (player.currentMediaItem == null) {
                            if (!playerBottomSheetState.isDismissed) {
                                playerBottomSheetState.dismiss()
                            }
                        } else {
                            if (playerBottomSheetState.isDismissed) {
                                playerBottomSheetState.collapseSoft()
                            }
                        }
                    }

                    DisposableEffect(playerConnection, playerBottomSheetState) {
                        val player =
                            playerConnection?.player ?: return@DisposableEffect onDispose { }
                        val listener = object : Player.Listener {
                            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED && mediaItem != null && playerBottomSheetState.isDismissed) {
                                    playerBottomSheetState.collapseSoft()
                                }
                            }
                        }
                        player.addListener(listener)
                        onDispose {
                            player.removeListener(listener)
                        }
                    }

                    val coroutineScope = rememberCoroutineScope()
                    var sharedSong: SongItem? by remember {
                        mutableStateOf(null)
                    }
                    DisposableEffect(Unit) {
                        val listener = Consumer<Intent> { intent ->
                            val uri =
                                intent.data ?: intent.extras?.getString(Intent.EXTRA_TEXT)?.toUri()
                                ?: return@Consumer
                            val listenCode = uri.getQueryParameter("code")
                                ?: uri.getQueryParameter("room")
                                ?: uri.pathSegments.getOrNull(1)
                            val isListenLink = uri.pathSegments.firstOrNull() == "listen" || uri.host?.equals("listen", ignoreCase = true) == true
                            if (!listenCode.isNullOrBlank() && isListenLink) {
                                val username = dataStore.get(ListenTogetherUsernameKey, "").ifBlank { "Guest" }
                                listenTogetherManager.joinRoom(listenCode, username)
                                return@Consumer
                            }
                            when (val path = uri.pathSegments.firstOrNull()) {
                                "playlist" -> uri.getQueryParameter("list")?.let { playlistId ->
                                    if (playlistId.startsWith("OLAK5uy_")) {
                                        coroutineScope.launch {
                                            YouTube.albumSongs(playlistId).onSuccess { songs ->
                                                songs.firstOrNull()?.album?.id?.let { browseId ->
                                                    navController.navigate("album/$browseId")
                                                }
                                            }.onFailure {
                                                reportException(it)
                                            }
                                        }
                                    } else {
                                        navController.navigate("online_playlist/$playlistId")
                                    }
                                }

                                "channel", "c" -> uri.lastPathSegment?.let { artistId ->
                                    navController.navigate("artist/$artistId")
                                }

                                else -> when {
                                    path == "watch" -> uri.getQueryParameter("v")
                                    uri.host == "youtu.be" -> path
                                    else -> null
                                }?.let { videoId ->
                                    coroutineScope.launch {
                                        withContext(Dispatchers.IO) {
                                            YouTube.queue(listOf(videoId))
                                        }.onSuccess {
                                            playerConnection?.playQueue(
                                                YouTubeQueue(
                                                    title = it.firstOrNull()?.title!!,
                                                    endpoint = WatchEndpoint(
                                                        videoId = it.firstOrNull()?.id
                                                    ), preloadItem = it.firstOrNull()?.toMediaMetadata(),
                                                    context = context
                                                )
                                            )
                                        }.onFailure {
                                            reportException(it)
                                        }
                                    }
                                }
                            }
                        }

                        addOnNewIntentListener(listener)
                        onDispose { removeOnNewIntentListener(listener) }
                    }

                    // HALO WRAP deep link. The notification and any external link carry the
                    // edition, so one path works from a cold start, the background and the
                    // foreground.
                    LaunchedEffect(Unit) {
                        val target = HaloWrapNotifier.editionFrom(intent) ?: return@LaunchedEffect
                        // A link must never close the app, even if navigation is busy.
                        runCatching {
                            navController.navigate("halo_wrap/edition/$target") {
                                launchSingleTop = true
                            }
                        }
                    }
                    DisposableEffect(navController) {
                        val listener = Consumer<Intent> { newIntent ->
                            val target = HaloWrapNotifier.editionFrom(newIntent) ?: return@Consumer
                            runCatching {
                                navController.navigate("halo_wrap/edition/$target") {
                                    launchSingleTop = true
                                }
                            }
                        }
                        addOnNewIntentListener(listener)
                        onDispose { removeOnNewIntentListener(listener) }
                    }

                    // The yearly recap is offered once, when its year is over. The check runs
                    // when the app comes to the front, so a listener who already opened it is
                    // not interrupted again.
                    val wrapLifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(wrapLifecycleOwner) {
                        var offeredThisSession = false
                        val observer = LifecycleEventObserver { _, event ->
                            if (event != Lifecycle.Event.ON_RESUME || offeredThisSession) {
                                return@LifecycleEventObserver
                            }
                            coroutineScope.launch {
                                // The offer is a courtesy, never a reason to crash. A failed
                                // check or a busy navigation simply means no offer this time.
                                runCatching {
                                    val edition = HaloWrapEligibility.offeredEdition()
                                    if (!HaloWrapEligibility.shouldOffer(this@MainActivity, edition)) {
                                        return@runCatching
                                    }
                                    // An empty year is not worth an interruption.
                                    if (wrapRepository.playCount(edition) <
                                        HaloWrapEligibility.MIN_PLAYS
                                    ) {
                                        return@runCatching
                                    }
                                    offeredThisSession = true
                                    HaloWrapEligibility.markOffered(this@MainActivity, edition)
                                    navController.navigate("halo_wrap/edition/$edition") {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        }
                        wrapLifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { wrapLifecycleOwner.lifecycle.removeObserver(observer) }
                    }

                    // Maniac mode swaps the plain slide for a depth-zoom: the outgoing page
                    // recedes and fades while the incoming one springs forward. Read once here,
                    // so with the mode off the original transitions run untouched.
                    val (maniacMode) = rememberPreference(
                        com.maloy.muzza.constants.HaloExtra.ManiacModeKey, false
                    )

                    CompositionLocalProvider(
                        LocalDatabase provides database,
                        LocalContentColor provides contentColorFor(MaterialTheme.colorScheme.surface),
                        LocalPlayerConnection provides playerConnection,
                        LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                        LocalDownloadUtil provides downloadUtil,
                        LocalShimmerTheme provides ShimmerTheme,
                        LocalSyncUtils provides syncUtils,
                        LocalSnackbarHostState provides snackbarHostState,
                        LocalListenTogetherManager provides listenTogetherManager
                    ) {
                        // Maniac mode: the screen being left behind softens as it recedes. The
                        // pulse lives on an Animatable, so with the mode off it never runs.
                        val maniacBlur = remember { Animatable(0f) }
                        LaunchedEffect(navBackStackEntry?.id) {
                            if (maniacMode) {
                                maniacBlur.snapTo(9f)
                                maniacBlur.animateTo(
                                    0f,
                                    tween(durationMillis = 360, easing = FastOutSlowInEasing),
                                )
                            } else {
                                maniacBlur.snapTo(0f)
                            }
                        }

                        // The pulse is a render effect chosen from a prebuilt ladder and read in
                        // the layer phase. Reading the animatable in composition recomposed the
                        // whole nav host on every frame of the 360 ms fade.
                        val blurDensity = LocalDensity.current
                        val blurSteps: List<RenderEffect?> = remember(blurDensity) {
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                                emptyList()
                            } else {
                                val max = with(blurDensity) { 9.dp.toPx() }
                                (0..12).map { step ->
                                    if (step == 0) {
                                        null
                                    } else {
                                        val radius = max * step / 12f
                                        BlurEffect(radius, radius, TileMode.Clamp)
                                    }
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = when (tabOpenedFromShortcut ?: defaultOpenTab) {
                                NavigationTab.HOME -> Screens.Home
                                NavigationTab.EXPLORE -> Screens.Explore
                                NavigationTab.LIBRARY -> Screens.Library
                            }.route,
                            enterTransition = {
                                if (maniacMode) {
                                    fadeIn(tween(320)) + scaleIn(
                                        initialScale = 0.88f,
                                        animationSpec = spring(dampingRatio = 0.66f, stiffness = 420f),
                                    )
                                } else if (initialState.destination.route in topLevelScreens && targetState.destination.route in topLevelScreens) {
                                    fadeIn(tween(250))
                                } else {
                                    fadeIn(tween(250)) + slideInHorizontally { it / 2 }
                                }
                            },
                            exitTransition = {
                                if (maniacMode) {
                                    fadeOut(tween(260)) + scaleOut(
                                        targetScale = 1.08f,
                                        animationSpec = tween(300),
                                    )
                                } else if (initialState.destination.route in topLevelScreens && targetState.destination.route in topLevelScreens) {
                                    fadeOut(tween(200))
                                } else {
                                    fadeOut(tween(200)) + slideOutHorizontally { -it / 2 }
                                }
                            },
                            popEnterTransition = {
                                if (maniacMode) {
                                    fadeIn(tween(300)) + scaleIn(
                                        initialScale = 0.92f,
                                        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
                                    )
                                } else if ((initialState.destination.route in topLevelScreens || initialState.destination.route?.startsWith(
                                        "search/"
                                    ) == true) && targetState.destination.route in topLevelScreens
                                ) {
                                    fadeIn(tween(250))
                                } else {
                                    fadeIn(tween(250)) + slideInHorizontally { -it / 2 }
                                }
                            },
                            popExitTransition = {
                                if (maniacMode) {
                                    fadeOut(tween(240)) + scaleOut(
                                        targetScale = 1.05f,
                                        animationSpec = tween(280),
                                    )
                                } else if ((initialState.destination.route in topLevelScreens || initialState.destination.route?.startsWith(
                                        "search/"
                                    ) == true) && targetState.destination.route in topLevelScreens
                                ) {
                                    fadeOut(tween(200))
                                } else {
                                    fadeOut(tween(200)) + slideOutHorizontally { it / 2 }
                                }
                            },
                            modifier = Modifier
                                // Maniac mode's depth-of-field pulse on navigation; a no-op at 0dp.
                                .graphicsLayer {
                                    if (blurSteps.isNotEmpty()) {
                                        val step = (maniacBlur.value / 9f * 12f).toInt()
                                        renderEffect = blurSteps[step.coerceIn(0, blurSteps.lastIndex)]
                                    }
                                }
                                .nestedScroll(
                                    if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } ||
                                        navBackStackEntry?.destination?.route?.startsWith("search/") == true) {
                                        searchBarScrollBehavior.nestedScrollConnection
                                    } else {
                                        TopAppBarScrollBehavior.nestedScrollConnection
                                    }
                                )
                        ) {
                            navigationBuilder(navController, TopAppBarScrollBehavior)
                        }

                        val currentTitle = remember(navBackStackEntry) {
                            when (navBackStackEntry?.destination?.route) {
                                Screens.Home.route -> R.string.home
                                Screens.Explore.route -> R.string.explore
                                Screens.Library.route -> R.string.filter_library
                                else -> null
                            }
                        }

                        val accountImageUrl by rememberPreference(AccountImageUrlKey, "")
                        val (innerTubeCookie) = rememberPreference(
                            InnerTubeCookieKey, ""
                        )
                        val isLoggedIn = remember(innerTubeCookie) {
                            "SAPISID" in parseCookieString(innerTubeCookie)
                        }

                        if (!active && navBackStackEntry?.destination?.route in topLevelScreens && navBackStackEntry?.destination?.route != "settings") {
                            HaloTopAppBar(
                                // On Home the bar floats over the full-bleed wallpaper instead of
                                // painting a solid strip across the top of the photo.
                                colors = if (navBackStackEntry?.destination?.route == Screens.Home.route) {
                                    TopAppBarDefaults.centerAlignedTopAppBarColors(
                                        containerColor = Color.Transparent,
                                        scrolledContainerColor = Color.Transparent,
                                        titleContentColor = Color.White,
                                        navigationIconContentColor = Color.White,
                                        actionIconContentColor = Color.White,
                                    )
                                } else {
                                    TopAppBarDefaults.centerAlignedTopAppBarColors()
                                },
                                title = {
                                    val title = currentTitle?.let { stringResource(it) } ?: ""
                                    // Home carries its own lockup so the top of the screen belongs
                                    // to the photograph instead of a stock app-bar title.
                                    if (navBackStackEntry?.destination?.route == Screens.Home.route) {
                                        HaloHomeLockup()
                                    } else {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = {
                                            onActiveChange(true)
                                            coroutineScope.launch {
                                                delay(100)
                                                searchBarFocusRequester.requestFocus()
                                            }
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.search),
                                            contentDescription = stringResource(R.string.search)
                                        )
                                    }

                                    Box {
                                        BadgedBox(
                                            badge = {
                                                if (showBadge) {
                                                    Badge()
                                                }
                                            }
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    showOptionsDropdown = !showOptionsDropdown
                                                }
                                            ) {
                                                if (isLoggedIn && accountImageUrl.isNotEmpty()) {
                                                    AsyncImage(
                                                        model = accountImageUrl,
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                    )
                                                } else {
                                                    Icon(
                                                        painterResource(R.drawable.menu),
                                                        contentDescription = null
                                                    )
                                                }
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = showOptionsDropdown,
                                            onDismissRequest = { showOptionsDropdown = false },
                                        ) {
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        painterResource(R.drawable.history),
                                                        contentDescription = null
                                                    )
                                                },
                                                text = {
                                                    Text(stringResource(R.string.history))
                                                },
                                                onClick = {
                                                    showOptionsDropdown = false
                                                    navController.navigate("history")
                                                }
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        painterResource(R.drawable.trending_up),
                                                        contentDescription = null
                                                    )
                                                },
                                                text = {
                                                    Text(stringResource(R.string.stats))
                                                },
                                                onClick = {
                                                    showOptionsDropdown = false
                                                    navController.navigate("stats")
                                                }
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        painterResource(R.drawable.group),
                                                        contentDescription = null
                                                    )
                                                },
                                                text = {
                                                    Text(stringResource(R.string.listen_together))
                                                },
                                                onClick = {
                                                    showOptionsDropdown = false
                                                    navController.navigate("settings/account/listen_together")
                                                }
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        painterResource(R.drawable.settings),
                                                        contentDescription = null
                                                    )
                                                },
                                                text = {
                                                    Text(stringResource(R.string.settings))
                                                },
                                                onClick = {
                                                    showOptionsDropdown = false
                                                    navController.navigate("settings")
                                                }
                                            )
                                        }
                                    }
                                },
                                scrollBehavior = searchBarScrollBehavior
                            )
                        } else if (active || navBackStackEntry?.destination?.route?.startsWith("search/") == true) {
                            TopSearch(
                                query = query,
                                onQueryChange = onQueryChange,
                                onSearch = onSearch,
                                active = active,
                                onActiveChange = onActiveChange,
                                scrollBehavior = searchBarScrollBehavior,
                                placeholder = {
                                    Text(
                                        text = stringResource(
                                            when (searchSource) {
                                                SearchSource.LOCAL -> R.string.search_library
                                                SearchSource.ONLINE -> R.string.search_yt_music
                                            }
                                        )
                                    )
                                },
                                leadingIcon = {
                                    IconButton(
                                        onClick = {
                                            when {
                                                active -> onActiveChange(false)
                                                !navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } -> {
                                                    navController.navigateUp()
                                                }

                                                else -> onActiveChange(true)
                                            }
                                        },
                                        onLongClick = {
                                            when {
                                                active -> {}
                                                !navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } -> {
                                                    navController.backToMain()
                                                }

                                                else -> {}
                                            }
                                        }
                                    ) {
                                        Icon(
                                            painterResource(
                                                if (active || !navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                                                    R.drawable.arrow_back
                                                } else {
                                                    R.drawable.search
                                                }
                                            ),
                                            contentDescription = null
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (active) {
                                        if (query.text.isEmpty() && isVoiceInputAvailable) {
                                            IconButton(
                                                onClick = startVoiceInput
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.mic),
                                                    contentDescription = null
                                                )
                                            }
                                        }
                                        if (query.text.isNotEmpty()) {
                                            IconButton(
                                                onClick = { onQueryChange(TextFieldValue("")) }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.close),
                                                    contentDescription = null
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                searchSource = searchSource.toggle()
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(
                                                    when (searchSource) {
                                                        SearchSource.LOCAL -> R.drawable.library_music
                                                        SearchSource.ONLINE -> R.drawable.language
                                                    }
                                                ),
                                                contentDescription = null
                                            )
                                        }
                                    } else if (navBackStackEntry?.destination?.route in topLevelScreens) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable(onClick = { navController.navigate("settings") })
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (showBadge) {
                                                        Badge()
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.settings),
                                                    contentDescription = null
                                                )
                                            }
                                        }
                                    }
                                },
                                modifier =
                                    Modifier
                                        .focusRequester(searchBarFocusRequester)
                                        .align(Alignment.TopCenter),
                                focusRequester = searchBarFocusRequester
                            ) {
                                Crossfade(
                                    targetState = searchSource,
                                    label = "",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = if (!playerBottomSheetState.isDismissed) MiniPlayerHeight else 0.dp)
                                        .navigationBarsPadding()
                                ) { searchSource ->
                                    when (searchSource) {
                                        SearchSource.LOCAL -> LocalSearchScreen(
                                            query = query.text,
                                            navController = navController,
                                            onDismiss = { onActiveChange(false) },
                                            onQueryChange = { onQueryChange(TextFieldValue(it)) }
                                        )

                                        SearchSource.ONLINE -> OnlineSearchScreen(
                                            query = query.text,
                                            onQueryChange = onQueryChange,
                                            navController = navController,
                                            onSearch = {
                                                navController.navigate("search/${it.urlEncode()}")
                                                if (dataStore[PauseSearchHistoryKey] != true) {
                                                    database.query {
                                                        insert(SearchHistory(query = it))
                                                    }
                                                }
                                            },
                                            onDismiss = { onActiveChange(false) }
                                        )
                                    }
                                }
                            }
                        }
                        // Full-size host: the expanded player owns the whole window, including the
                        // strip behind the collapsed mini player and the navigation bar.
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (firstSetupPassed && !isWrapRoute) {
                                BottomSheetPlayer(
                                    state = playerBottomSheetState,
                                    navController = navController
                                )
                            }
                        }

                        // One piece of state for the Explore double-tap, hoisted out of the
                        // loop: it used to be declared inside a forEach, where every iteration
                        // fought for the same remember slot.
                        var lastExploreClickTime by remember { mutableLongStateOf(0L) }
                        val haloNavItems = navigationItems.map { screen ->
                            val isSelected =
                                navBackStackEntry?.destination?.hierarchy?.any { it.route == screen.route } == true
                            HaloNavEntry(
                                icon = screen.iconIdInactive,
                                iconActive = screen.iconIdActive,
                                label = stringResource(screen.titleId),
                                selected = isSelected,
                                onClick = {
                                    var handled = false
                                    if (screen.route == Screens.Explore.route) {
                                        val currentTime = System.currentTimeMillis()
                                        if (currentTime - lastExploreClickTime < 300L) {
                                            onActiveChange(true)
                                            coroutineScope.launch {
                                                delay(100)
                                                searchBarFocusRequester.requestFocus()
                                            }
                                            lastExploreClickTime = 0
                                            handled = true
                                        } else {
                                            lastExploreClickTime = currentTime
                                        }
                                    }
                                    if (!handled) {
                                        if (isSelected) {
                                            navController.currentBackStackEntry?.savedStateHandle?.set(
                                                "scrollToTop",
                                                true
                                            )
                                            coroutineScope.launch {
                                                searchBarScrollBehavior.state.resetHeightOffset()
                                            }
                                        } else {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.startDestinationId) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                },
                            )
                        }

                        HaloNavBar(
                            items = haloNavItems,
                            bottomInset = bottomInset,
                            trailing = HaloNavEntry(
                                icon = R.drawable.settings,
                                iconActive = R.drawable.settings,
                                label = stringResource(R.string.settings),
                                selected = navBackStackEntry?.destination?.hierarchy?.any {
                                    it.route == "settings"
                                } == true,
                                onClick = { navController.navigate("settings") },
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .offset {
                                    if (navigationBarHeight == 0.dp) {
                                        IntOffset(
                                            x = 0,
                                            y = (bottomInset + NavigationBarHeight).roundToPx(),
                                        )
                                    } else {
                                        val slideOffset =
                                            (bottomInset + NavigationBarHeight) * playerBottomSheetState.progress.coerceIn(
                                                0f,
                                                1f
                                            )
                                        val hideOffset =
                                            (bottomInset + NavigationBarHeight) * (1 - navigationBarHeight / NavigationBarHeight)
                                        IntOffset(
                                            x = 0,
                                            y = (slideOffset + hideOffset).roundToPx(),
                                        )
                                    }
                                }
                        )

                        BottomSheetMenu(
                            state = LocalMenuState.current,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )

                        sharedSong?.let { song ->
                            playerConnection?.let { _ ->
                                Dialog(
                                    onDismissRequest = { sharedSong = null },
                                    properties = DialogProperties(usePlatformDefaultWidth = false)
                                ) {
                                    Surface(
                                        modifier = Modifier.padding(24.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        color = AlertDialogDefaults.containerColor,
                                        tonalElevation = AlertDialogDefaults.TonalElevation
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            YouTubeSongMenu(
                                                song = song,
                                                navController = navController,
                                                onDismiss = { sharedSong = null }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // HALO launch cover, drawn above the app until the first content frame is
                    // ready, then faded out on the same warm black the system splash uses. It
                    // belongs to the launch of the process, not to every recreation of the
                    // activity, so rotating the phone no longer replays it over a playing song.
                    val splashStart = remember {
                        haloSplashStartAt ?: SystemClock.elapsedRealtime().also {
                            haloSplashStartAt = it
                        }
                    }
                    var showHaloSplash by remember {
                        mutableStateOf(
                            SystemClock.elapsedRealtime() - splashStart < HALO_SPLASH_MS
                        )
                    }
                    LaunchedEffect(Unit) {
                        val remaining = HALO_SPLASH_MS -
                            (SystemClock.elapsedRealtime() - splashStart)
                        if (remaining > 0) delay(remaining)
                        showHaloSplash = false
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showHaloSplash,
                        exit = fadeOut(tween(600)),
                    ) {
                        HaloSplash()
                    }

                    LaunchedEffect(shouldShowSearchBar, openSearchImmediately) {
                        if (shouldShowSearchBar && openSearchImmediately) {
                            onActiveChange(true)
                            try {
                                delay(100)
                                searchBarFocusRequester.requestFocus()
                            } catch (_: Exception) {
                            }
                            openSearchImmediately = false
                        }
                    }
                }
            }
        }
    }

    private fun setSystemBarAppearance(isDark: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView.rootView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }

    companion object {
        const val ACTION_HOME = "com.maloy.muzza.action.HOME"
        const val ACTION_EXPLORE = "com.maloy.muzza.action.EXPLORE"
        const val ACTION_LIBRARY = "com.maloy.muzza.action.LIBRARY"
    }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalPlayerConnection =
    staticCompositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }
val LocalPlayerAwareWindowInsets =
    compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }
val LocalSnackbarHostState =
    staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState provided") }

val LocalListenTogetherManager = staticCompositionLocalOf<com.maloy.muzza.listentogether.ListenTogetherManager?> { null }

/**
 * When this process first drew the HALO launch cover. A rotation recreates the activity, so the
 * cover has to remember that it has already been shown once and stay out of the way.
 */
private var haloSplashStartAt: Long? = null

private const val HALO_SPLASH_MS = 3700L