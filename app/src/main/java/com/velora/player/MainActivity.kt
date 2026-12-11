package com.velora.player

import android.Manifest
import android.app.Activity
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = Prefs(this)
        setContent {
            var mode by remember { mutableIntStateOf(prefs.themeMode) }
            var accent by remember { mutableIntStateOf(prefs.accent) }
            VeloraTheme(mode, accent) {
                HomeScreen(
                    prefs, mode, accent,
                    onMode = { mode = it; prefs.themeMode = it },
                    onAccent = { accent = it; prefs.accent = it },
                )
            }
        }
    }
}

/** Opens the player with a soft zoom-fade instead of the default system slide. */
private fun launchPlayer(ctx: Context) {
    val opts = ActivityOptions.makeCustomAnimation(ctx, R.anim.player_enter, R.anim.main_hold)
    ctx.startActivity(Intent(ctx, PlayerActivity::class.java), opts.toBundle())
}

private data class Screen(val tab: Int, val folder: String?)

private val ICON_ALIASES = listOf("IconBlue", "IconLime1", "IconLime2")

/** Switch the launcher icon. Enables the new alias first, then disables the others. */
private fun applyIcon(ctx: Context, idx: Int) {
    val pm = ctx.packageManager
    ICON_ALIASES.forEachIndexed { i, n ->
        if (i == idx) pm.setComponentEnabledSetting(
            ComponentName(ctx.packageName, "com.velora.player.$n"), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP,
        )
    }
    ICON_ALIASES.forEachIndexed { i, n ->
        if (i != idx) pm.setComponentEnabledSetting(
            ComponentName(ctx.packageName, "com.velora.player.$n"), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP,
        )
    }
}

@Composable
private fun HomeScreen(prefs: Prefs, mode: Int, accent: Int, onMode: (Int) -> Unit, onAccent: (Int) -> Unit) {
    val ctx = LocalContext.current
    val bg = MaterialTheme.colorScheme.background
    val dark = bg.luminance() < 0.5f
    val view = LocalView.current
    SideEffect {
        val w = (view.context as Activity).window
        WindowCompat.getInsetsController(w, view).isAppearanceLightStatusBars = !dark
        WindowCompat.getInsetsController(w, view).isAppearanceLightNavigationBars = !dark
    }

    // ---- permissions ----
    val perms = remember {
        if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.POST_NOTIFICATIONS)
        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    fun has(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
    fun hasAccess() = if (Build.VERSION.SDK_INT >= 33) has(Manifest.permission.READ_MEDIA_VIDEO) else has(Manifest.permission.READ_EXTERNAL_STORAGE)
    var granted by remember { mutableStateOf(hasAccess()) }
    var refresh by remember { mutableIntStateOf(0) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted = hasAccess(); refresh++ }
    LaunchedEffect(Unit) { if (!granted) permLauncher.launch(perms) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) { granted = hasAccess(); refresh++ } }
        lifecycle.addObserver(o)
        onDispose { lifecycle.removeObserver(o) }
    }

    // ---- data ----
    var all by remember { mutableStateOf<List<Video>>(emptyList()) }
    LaunchedEffect(refresh, granted) { if (granted) all = withContext(Dispatchers.IO) { Library.load(ctx) } }

    var tab by remember { mutableIntStateOf(0) } // 0 folders (default), 1 videos, 2 settings
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var sortKey by remember { mutableIntStateOf(0) }
    var statusF by remember { mutableIntStateOf(0) }  // 0 all, 1 not watched, 2 in progress, 3 finished
    var lengthF by remember { mutableIntStateOf(0) }  // 0 any, 1 < 10 min, 2 10-60 min, 3 > 1 h
    var sizeF by remember { mutableIntStateOf(0) }    // 0 any, 1 < 100 MB, 2 100 MB-1 GB, 3 > 1 GB
    var filterSheet by remember { mutableStateOf(false) }
    val filtersActive = statusF != 0 || lengthF != 0 || sizeF != 0
    var openFolder by remember { mutableStateOf<String?>(null) }
    var urlDialog by remember { mutableStateOf(false) }
    BackHandler(enabled = openFolder != null) { openFolder = null }

    fun sorted(l: List<Video>): List<Video> = when (sortKey) {
        1 -> l.sortedBy { it.dateAdded }
        2 -> l.sortedBy { it.title.lowercase() }
        3 -> l.sortedByDescending { it.title.lowercase() }
        4 -> l.sortedByDescending { it.durationMs }
        5 -> l.sortedBy { it.durationMs }
        6 -> l.sortedByDescending { it.sizeBytes }
        7 -> l.sortedBy { it.sizeBytes }
        else -> l.sortedByDescending { it.dateAdded }
    }
    fun passes(v: Video): Boolean {
        if (statusF != 0 && prefs.state(v) != statusF - 1) return false
        when (lengthF) {
            1 -> if (v.durationMs >= 600_000L) return false
            2 -> if (v.durationMs < 600_000L || v.durationMs > 3_600_000L) return false
            3 -> if (v.durationMs <= 3_600_000L) return false
        }
        val mb = v.sizeBytes / 1_048_576L
        when (sizeF) {
            1 -> if (mb >= 100L) return false
            2 -> if (mb < 100L || mb > 1024L) return false
            3 -> if (mb <= 1024L) return false
        }
        return true
    }
    val filteredAll = remember(all, statusF, lengthF, sizeF, refresh) { all.filter { passes(it) } }
    val videos = remember(filteredAll, query, sortKey) { sorted(filteredAll.filter { it.title.contains(query, true) }) }
    val recent = remember(all, refresh) { prefs.recent(all) }
    val last = remember(all, refresh) { prefs.last(all) }
    val folders = remember(filteredAll, query, sortKey) {
        val base = filteredAll.groupBy { it.folderPath }
            .map { (p, l) -> Folder(p, p.substringAfterLast('/').ifEmpty { "Other" }, l) }
            .filter { query.isEmpty() || it.name.contains(query, true) }
        when (sortKey) {
            1 -> base.sortedBy { f -> f.items.minOf { it.dateAdded } }
            3 -> base.sortedByDescending { it.name.lowercase() }
            4 -> base.sortedByDescending { f -> f.items.sumOf { it.durationMs } }
            5 -> base.sortedBy { f -> f.items.sumOf { it.durationMs } }
            6 -> base.sortedByDescending { f -> f.items.sumOf { it.sizeBytes } }
            7 -> base.sortedBy { f -> f.items.sumOf { it.sizeBytes } }
            else -> base.sortedBy { it.name.lowercase() } // newest / A-Z: folders stay alphabetical
        }
    }

    val loader = remember { ImageLoader.Builder(ctx).components { add(VideoFrameDecoder.Factory()) }.crossfade(true).build() }

    fun open(list: List<Video>, i: Int) {
        Queue.items = list; Queue.index = i
        launchPlayer(ctx)
    }
    fun openUris(us: List<Uri>) {
        if (us.isEmpty()) return
        Queue.items = us.map { u ->
            val t = ctx.contentResolver.getType(u) ?: ""
            Video(0, u, displayName(ctx, u), 0, 0, 0, isAudio = t.startsWith("audio") || isAudioExt(u.toString()))
        }
        Queue.index = 0
        launchPlayer(ctx)
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { openUris(it) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { openUris(it) }

    val full: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
    val foldersState = rememberLazyGridState()
    val videosState = rememberLazyGridState()

    Box(Modifier.fillMaxSize().background(bg)) {
        AnimatedContent(
            targetState = Screen(tab, openFolder),
            transitionSpec = {
                val dir = when {
                    targetState.tab != initialState.tab -> if (targetState.tab > initialState.tab) 1 else -1
                    targetState.folder != null && initialState.folder == null -> 1
                    else -> -1
                }
                val enter = slideInHorizontally(tween(360, easing = FastOutSlowInEasing)) { (it * 0.2f).toInt() * dir } + fadeIn(tween(300, delayMillis = 60))
                val exit = slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -(it * 0.2f).toInt() * dir } + fadeOut(tween(160))
                enter togetherWith exit
            },
            label = "screen",
        ) { sc ->
            if (sc.tab == 2) {
                SettingsScreen(prefs, mode, accent, onMode, onAccent)
            } else {
                val gridState = when {
                    sc.tab == 0 && sc.folder == null -> foldersState
                    sc.tab == 1 -> videosState
                    else -> remember(sc.folder) { LazyGridState() }
                }
                val folderVideos = remember(filteredAll, sc.folder, query, sortKey) { sorted(filteredAll.filter { it.folderPath == sc.folder && it.title.contains(query, true) }) }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(160.dp),
                    state = gridState,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 140.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize().statusBarsPadding(),
                ) {
                    item(span = full) { Box(Modifier.enterAnim(0)) { Header(searching, filtersActive, { filterSheet = true }, { searching = !searching; if (!searching) query = "" }, { filePicker.launch(arrayOf("video/*", "audio/*")) }, { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }, { urlDialog = true }) } }
                    item(span = full) {
                        AnimatedVisibility(visible = searching, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                            TextField(
                                value = query, onValueChange = { query = it }, placeholder = { Text("Search your videos") },
                                leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    when {
                        !granted -> item(span = full) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                VeloraMark(76.dp)
                                Spacer(Modifier.height(18.dp))
                                Text("Allow access to your videos so Velora can list them.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(16.dp))
                                Button(onClick = { permLauncher.launch(perms) }) { Text("Allow access") }
                            }
                        }

                        sc.tab == 0 && sc.folder == null -> {
                            if (recent.isNotEmpty() && query.isEmpty()) {
                                item(span = full) { Box(Modifier.enterAnim(1)) { ContinueSection(recent, loader) { v -> open(listOf(v), 0) } } }
                            }
                            item(span = full) { Box(Modifier.enterAnim(2)) { SectionTitle("Folders", "${folders.size}") } }
                            if (folders.isEmpty()) item(span = full) { Empty("No folders found") }
                            items(folders.size, key = { folders[it].path }, span = { GridItemSpan(maxLineSpan) }) { i ->
                                FolderRow(folders[i], Modifier.enterAnim(i + 3)) { openFolder = folders[i].path }
                            }
                        }

                        sc.tab == 0 -> {
                            val of = sc.folder ?: ""
                            item(span = full) {
                                Row(Modifier.enterAnim(1), verticalAlignment = Alignment.CenterVertically) {
                                    RoundIcon(Icons.Filled.ArrowBack, "Back") { openFolder = null }
                                    Text(of.substringAfterLast('/').ifEmpty { "Other" }, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(start = 12.dp).weight(1f))
                                    Text("${folderVideos.size}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (folderVideos.isEmpty()) item(span = full) { Empty("No videos here") }
                            items(folderVideos.size, key = { folderVideos[it].uri.toString() }) { i ->
                                VideoCard(folderVideos[i], loader, null, Modifier.enterAnim(i + 2)) { open(folderVideos, i) }
                            }
                        }

                        else -> {
                            if (recent.isNotEmpty() && query.isEmpty()) {
                                item(span = full) { Box(Modifier.enterAnim(1)) { ContinueSection(recent, loader) { v -> open(listOf(v), 0) } } }
                            }
                            item(span = full) { Box(Modifier.enterAnim(2)) { ListHeader("All videos", "${videos.size}", filtersActive) { statusF = 0; lengthF = 0; sizeF = 0 } } }
                            if (videos.isEmpty()) item(span = full) { Empty("No videos found") }
                            items(videos.size, key = { videos[it].uri.toString() }) { i ->
                                VideoCard(videos[i], loader, null, Modifier.enterAnim(i + 3)) { open(videos, i) }
                            }
                        }
                    }
                }
            }
        }

        // resume last played
        AnimatedVisibility(
            visible = last != null && granted && tab != 2,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 22.dp, bottom = 100.dp),
            enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 300f)) + fadeIn(), exit = scaleOut() + fadeOut(),
        ) {
            Box(
                Modifier.size(58.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).pressClick(0.9f) {
                    val v = last
                    if (v != null) { val i = videos.indexOfFirst { it.uri == v.uri }; if (i >= 0) open(videos, i) else open(listOf(v), 0) }
                },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.PlayArrow, "Play last played", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(32.dp)) }
        }

        PillNav(
            selected = tab,
            items = listOf(Icons.Filled.Folder to "Folders", Icons.Filled.VideoLibrary to "Videos", Icons.Filled.Settings to "Settings"),
            onSelect = { openFolder = null; tab = it },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp),
        )
    }

    if (filterSheet) {
        FilterSheet(
            sortKey, statusF, lengthF, sizeF,
            onSort = { sortKey = it }, onStatus = { statusF = it }, onLength = { lengthF = it }, onSize = { sizeF = it },
            onReset = { sortKey = 0; statusF = 0; lengthF = 0; sizeF = 0 },
            onDismiss = { filterSheet = false },
        )
    }

    if (urlDialog) {
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { urlDialog = false },
            title = { Text("Play network stream") },
            text = { TextField(value = url, onValueChange = { url = it }, placeholder = { Text("https://…") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val u = url.trim()
                    if (u.isNotEmpty()) {
                        Queue.items = listOf(Video(0, Uri.parse(u), u.substringBefore('?').substringAfterLast('/'), 0, 0, 0, isUrl = true, isAudio = isAudioExt(u)))
                        Queue.index = 0
                        launchPlayer(ctx)
                    }
                    urlDialog = false
                }) { Text("Play") }
            },
            dismissButton = { TextButton(onClick = { urlDialog = false }) { Text("Cancel") } },
        )
    }
}

// =========================================================================================
//  Pieces
// =========================================================================================

@Composable
private fun Header(searching: Boolean, filterActive: Boolean, onFilter: () -> Unit, onSearch: () -> Unit, onFiles: () -> Unit, onPhotos: () -> Unit, onUrl: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        VeloraMark(42.dp)
        Text("Velora", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(start = 12.dp).weight(1f))
        RoundIcon(Icons.Filled.Search, "Search", active = searching, onClick = onSearch)
        Spacer(Modifier.width(8.dp))
        RoundIcon(Icons.Filled.FilterList, "Sort and filter", active = filterActive, onClick = onFilter)
        Spacer(Modifier.width(8.dp))
        Box {
            RoundIcon(Icons.Filled.Add, "Open") { menu = true }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Open from Files") }, leadingIcon = { Icon(Icons.Filled.FolderOpen, null) }, onClick = { menu = false; onFiles() })
                DropdownMenuItem(text = { Text("Pick from Photos") }, leadingIcon = { Icon(Icons.Filled.PhotoLibrary, null) }, onClick = { menu = false; onPhotos() })
                DropdownMenuItem(text = { Text("Play network URL") }, leadingIcon = { Icon(Icons.Filled.Link, null) }, onClick = { menu = false; onUrl() })
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, desc: String, active: Boolean = false, onClick: () -> Unit) {
    val bg by animateColorAsState(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, tween(250), label = "riBg")
    val fg by animateColorAsState(if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, tween(250), label = "riFg")
    Box(Modifier.size(42.dp).clip(CircleShape).background(bg).pressClick(0.88f, onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = fg, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SectionTitle(t: String, count: String) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(t, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text(count, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun ListHeader(title: String, count: String, filtersActive: Boolean, onClear: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text(count, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp).weight(1f))
        AnimatedVisibility(visible = filtersActive, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Text(
                "Clear filters", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary).pressClick(0.94f, onClear).padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun Empty(t: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 56.dp), contentAlignment = Alignment.Center) {
        Text(t, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VideoCard(v: Video, loader: ImageLoader, progress: Float?, modifier: Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    Column(modifier.pressClick(0.97f, onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            AsyncImage(
                model = ImageRequest.Builder(ctx).data(v.uri).videoFrameMillis(3000).crossfade(true).build(),
                imageLoader = loader, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            )
            if (v.durationMs > 0) Text(
                fmt(v.durationMs), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xB3000000)).padding(horizontal = 6.dp, vertical = 2.dp),
            )
            if (progress != null) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x66000000)))
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(progress.coerceIn(0f, 1f)).height(3.dp).background(MaterialTheme.colorScheme.primary))
            }
        }
        Text(v.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 7.dp))
        Text(humanSize(v.sizeBytes), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ContinueSection(recent: List<Pair<Video, Float>>, loader: ImageLoader, onOpen: (Video) -> Unit) {
    Column {
        SectionTitle("Continue watching", "${recent.size}")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(recent, key = { it.first.uri.toString() }) { (v, p) ->
                VideoCard(v, loader, p, Modifier.width(230.dp)) { onOpen(v) }
            }
        }
    }
}

@Composable
private fun FolderRow(f: Folder, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val now = System.currentTimeMillis() / 1000
    val fresh = f.items.count { now - it.dateAdded < 3 * 86400 }
    Row(modifier.fillMaxWidth().pressClick(0.98f, onClick), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 64.dp, height = 54.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Folder, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            if (fresh > 0) Text(
                "$fresh", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).clip(CircleShape).background(Color(0xFFE5484D)).padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            Text(f.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onBackground)
            Text("${f.items.size} videos", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Floating bottom bar. The accent pill stretches elastically as it moves; you can also drag across it. */
@Composable
private fun PillNav(selected: Int, items: List<Pair<ImageVector, String>>, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(36.dp)
    val inset = 6.dp
    var movingRight by remember { mutableStateOf(true) }
    val sel by rememberUpdatedState(selected)
    fun pick(i: Int) { if (i != sel) { movingRight = i > sel; onSelect(i) } }
    BoxWithConstraints(
        modifier.fillMaxWidth(0.9f).widthIn(max = 440.dp).height(68.dp).clip(shape).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .pointerInput(items.size) {
                val pad = inset.toPx()
                detectTapGestures { o -> pick(((o.x - pad) / (size.width - 2 * pad) * items.size).toInt().coerceIn(0, items.size - 1)) }
            }
            .pointerInput(items.size) {
                val pad = inset.toPx()
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    pick(((change.position.x - pad) / (size.width - 2 * pad) * items.size).toInt().coerceIn(0, items.size - 1))
                }
            },
    ) {
        // the selected pill and the item row share the same inner area, so they always line up
        val itemW = (maxWidth - inset * 2) / items.size
        val lead = spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.62f, stiffness = 520f)
        val lag = spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.62f, stiffness = 170f)
        val left by animateDpAsState(inset + itemW * selected, if (movingRight) lag else lead, label = "navL")
        val right by animateDpAsState(inset + itemW * (selected + 1), if (movingRight) lead else lag, label = "navR")
        Box(
            Modifier.offset(x = left).width((right - left).coerceAtLeast(0.dp)).fillMaxHeight()
                .padding(horizontal = 2.dp, vertical = inset).clip(RoundedCornerShape(30.dp)).background(MaterialTheme.colorScheme.primary),
        )
        Row(Modifier.fillMaxSize().padding(horizontal = inset)) {
            items.forEachIndexed { i, (icon, label) ->
                val on = i == selected
                val c by animateColorAsState(if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, tween(220), label = "navc")
                val sc by animateFloatAsState(if (on) 1.08f else 1f, spring(dampingRatio = 0.45f, stiffness = 400f), label = "navs")
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(icon, label, tint = c, modifier = Modifier.size(22.dp).graphicsLayer { scaleX = sc; scaleY = sc })
                    Spacer(Modifier.height(3.dp))
                    Text(label, color = c, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

// =========================================================================================
//  Settings
// =========================================================================================

private val SWATCHES = listOf(
    "Blue" to 0xFF2A7DF4, "Lime" to 0xFFC6F000, "Orange" to 0xFFF08440, "Purple" to 0xFF8B5CF6,
    "Pink" to 0xFFEC4899, "Teal" to 0xFF14B8A6, "Red" to 0xFFEF4444, "Gold" to 0xFFF5B301,
)

private val SORT_LABELS = listOf("Newest", "Oldest", "Name A–Z", "Name Z–A", "Longest", "Shortest", "Largest", "Smallest")
private val STATUS_LABELS = listOf("All", "Not watched", "In progress", "Finished")
private val LENGTH_LABELS = listOf("Any", "Under 10 min", "10–60 min", "Over 1 hour")
private val SIZE_LABELS = listOf("Any", "Under 100 MB", "100 MB–1 GB", "Over 1 GB")
private val QUICK_VALUES = listOf(0f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)
private val QUICK_LABELS = listOf("Off", "1.25x", "1.5x", "1.75x", "2x", "2.5x", "3x")

@Composable
private fun FilterSheet(
    sortKey: Int, statusF: Int, lengthF: Int, sizeF: Int,
    onSort: (Int) -> Unit, onStatus: (Int) -> Unit, onLength: (Int) -> Unit, onSize: (Int) -> Unit,
    onReset: () -> Unit, onDismiss: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sort & filter", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                TextButton(onClick = onReset) { Text("Reset") }
            }
            Label("Sort by")
            Spacer(Modifier.height(8.dp))
            ChipFlow(SORT_LABELS, sortKey, onSort)
            Label("Watch status")
            Spacer(Modifier.height(8.dp))
            ChipFlow(STATUS_LABELS, statusF, onStatus)
            Label("Length")
            Spacer(Modifier.height(8.dp))
            ChipFlow(LENGTH_LABELS, lengthF, onLength)
            Label("File size")
            Spacer(Modifier.height(8.dp))
            ChipFlow(SIZE_LABELS, sizeF, onSize)
            Spacer(Modifier.height(20.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Done") }
        }
    }
}

@Composable
private fun SettingsScreen(prefs: Prefs, mode: Int, accent: Int, onMode: (Int) -> Unit, onAccent: (Int) -> Unit) {
    val ctx = LocalContext.current
    var icon by remember { mutableIntStateOf(prefs.iconIdx) }
    var seek by remember { mutableIntStateOf(prefs.seekSec) }
    var hold by remember { mutableStateOf(prefs.holdSpeed) }
    var quick by remember { mutableFloatStateOf(prefs.quickSpeed) }
    var hex by remember { mutableStateOf(hexOf(accent).removePrefix("#")) }
    var hexError by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.enterAnim(0)) }

        item { Label("Appearance", Modifier.enterAnim(1)) }
        item {
            Row(Modifier.enterAnim(1).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp)) {
                listOf("System", "Light", "Dark").forEachIndexed { i, s ->
                    val on = mode == i
                    val segBg by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0f), tween(260), label = "segBg")
                    val segFg by animateColorAsState(if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, tween(260), label = "segFg")
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(segBg)
                            .pressClick(0.96f) { onMode(i) }.padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(s, fontWeight = FontWeight.SemiBold, color = segFg) }
                }
            }
        }

        item { Label("Theme colour (changes the app theme only)", Modifier.enterAnim(2)) }
        item {
            Column(Modifier.enterAnim(2).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(SWATCHES) { (name, argb) ->
                        val c = Color(argb.toInt())
                        val on = accent == argb.toInt()
                        val ring by animateColorAsState(if (on) MaterialTheme.colorScheme.onSurface else Color.Transparent, tween(240), label = "swRing")
                        val sc by animateFloatAsState(if (on) 1.12f else 1f, spring(dampingRatio = 0.5f, stiffness = 380f), label = "swScale")
                        Box(
                            Modifier.size(44.dp).graphicsLayer { scaleX = sc; scaleY = sc }.clip(CircleShape).background(c)
                                .border(BorderStroke(3.dp, ring), CircleShape)
                                .pressClick(0.88f) { onAccent(argb.toInt()); hex = hexOf(argb.toInt()).removePrefix("#"); hexError = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.animation.AnimatedVisibility(visible = on, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                                Icon(Icons.Filled.Check, name, tint = if (c.luminance() > 0.55f) Color.Black else Color.White)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Your own colour code", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = hex, onValueChange = { hex = it.removePrefix("#").take(6); hexError = false },
                        prefix = { Text("#") }, singleLine = true, isError = hexError, label = { Text("RRGGBB") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    val parsed = parseHex(hex)
                    val preview by animateColorAsState(parsed?.let { Color(it) } ?: Color.Transparent, tween(250), label = "hexPrev")
                    Box(Modifier.size(44.dp).clip(CircleShape).background(preview).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
                    Spacer(Modifier.width(12.dp))
                    Button(onClick = { val p = parseHex(hex); if (p == null) hexError = true else { onAccent(p); hexError = false } }) { Text("Apply") }
                }
                AnimatedVisibility(visible = hexError, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Text("Enter a 6-digit colour code, for example 2A7DF4", color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }

        item { Label("App icon", Modifier.enterAnim(3)) }
        item {
            Row(Modifier.enterAnim(3).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile("Play", icon == 0, Modifier.weight(1f)) { icon = 0; prefs.iconIdx = 0; applyIcon(ctx, 0) }
                IconTile("Velora 1", icon == 1, Modifier.weight(1f), R.drawable.lime1_preview) { icon = 1; prefs.iconIdx = 1; applyIcon(ctx, 1) }
                IconTile("Velora 2", icon == 2, Modifier.weight(1f), R.drawable.lime2_preview) { icon = 2; prefs.iconIdx = 2; applyIcon(ctx, 2) }
            }
        }
        item { Text("Velora 1 is the default icon. The launcher may take a few seconds to show a new icon.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.enterAnim(3)) }

        item { Label("Playback", Modifier.enterAnim(4)) }
        item {
            Column(Modifier.enterAnim(4).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp)) {
                Text("Skip step (double-tap the sides)", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                ChipRow(listOf("5 s", "10 s", "15 s", "30 s"), listOf(5, 10, 15, 30).indexOf(seek)) { seek = listOf(5, 10, 15, 30)[it]; prefs.seekSec = seek }
                Spacer(Modifier.height(16.dp))
                Text("Hold-to-speed (press and hold the video)", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                ChipRow(listOf("1.5x", "1.75x", "2x", "3x", "4x"), listOf(1.5f, 1.75f, 2f, 3f, 4f).indexOf(hold)) { hold = listOf(1.5f, 1.75f, 2f, 3f, 4f)[it]; prefs.holdSpeed = hold }
                Spacer(Modifier.height(16.dp))
                Text("Quick speed button in the player", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text("Pick a speed, or Off to remove the button. In the player, long-press it for a custom value.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                Spacer(Modifier.height(10.dp))
                ChipFlow(QUICK_LABELS, QUICK_VALUES.indexOfFirst { kotlin.math.abs(it - quick) < 0.01f }) { quick = QUICK_VALUES[it]; prefs.quickSpeed = quick }
            }
        }

        item { Label("About", Modifier.enterAnim(5)) }
        item { Text("Velora  ·  version 1.2", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.enterAnim(5)) }
    }
}

@Composable
private fun Label(t: String, modifier: Modifier = Modifier) {
    Text(t, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = modifier.padding(top = 12.dp))
}

@Composable
private fun IconTile(label: String, selected: Boolean, modifier: Modifier, res: Int? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val ring by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, tween(260), label = "tileRing")
    val sc by animateFloatAsState(if (selected) 1.05f else 1f, spring(dampingRatio = 0.55f, stiffness = 380f), label = "tileScale")
    Column(
        modifier.graphicsLayer { scaleX = sc; scaleY = sc }.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
            .border(2.dp, ring, shape)
            .pressClick(0.95f, onClick).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (res != null) Image(res) else Box(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF2A7DF4)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(36.dp))
        }
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Image(res: Int) {
    androidx.compose.foundation.Image(painterResource(res), null, Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)))
}

@Composable
private fun ChipRow(labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, s ->
            val on = selected == i
            val bg by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface, tween(240), label = "chipBg")
            val fg by animateColorAsState(if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, tween(240), label = "chipFg")
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(bg)
                    .pressClick(0.94f) { onPick(i) }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(s, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg) }
        }
    }
}

/** Wrapping chips for longer option lists. */
@Composable
private fun ChipFlow(labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, s ->
            val on = selected == i
            val bg by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, tween(240), label = "flowBg")
            val fg by animateColorAsState(if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, tween(240), label = "flowFg")
            Text(
                s, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(bg).pressClick(0.94f) { onPick(i) }.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}
