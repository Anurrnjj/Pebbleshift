package com.example.habitflow.ui

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habitflow.data.AnnotationKind
import com.example.habitflow.data.AnnotationShape
import com.example.habitflow.data.BookAnnotation
import com.example.habitflow.data.Habit
import com.example.habitflow.data.PdfBook
import com.example.habitflow.reader.NormalizedRect
import com.example.habitflow.reader.PdfDocumentSession
import com.example.habitflow.reader.PdfStorage
import com.example.habitflow.reader.ReaderPaperTheme
import com.example.habitflow.reader.ReadingStats
import com.example.habitflow.reader.StrokeThickness
import com.example.habitflow.reader.TimerMode
import com.example.habitflow.reader.buildAnnotationRect
import com.example.habitflow.reader.clampPageIndex
import com.example.habitflow.reader.formatReadingDuration
import com.example.habitflow.reader.hitTestAnnotation
import com.example.habitflow.reader.parseBookmarkedPages
import com.example.habitflow.reader.readerHighlightSwatches
import com.example.habitflow.reader.readingProgressPercent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.WeakHashMap
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

internal enum class ReaderTool {
    READ,
    HIGHLIGHT,
    UNDERLINE
}

private data class PageDrawBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

private val sepiaColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.895f, 0f, 0f, 0f, 18f,
            0f, 0.870f, 0f, 0f, 14f,
            0f, 0f, 0.805f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private val nightColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.84f, 0f, 0f, 0f, 234f,
            0f, -0.84f, 0f, 0f, 234f,
            0f, 0f, -0.82f, 0f, 235f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private fun paperBackdropColor(theme: ReaderPaperTheme): Color = when (theme) {
    ReaderPaperTheme.LIGHT -> Color(0xFF141418)
    ReaderPaperTheme.SEPIA -> Color(0xFF1F1A14)
    ReaderPaperTheme.NIGHT -> Color(0xFF0A0A0E)
}

private fun paperSurfaceColor(theme: ReaderPaperTheme): Color = when (theme) {
    ReaderPaperTheme.LIGHT -> Color.White
    ReaderPaperTheme.SEPIA -> Color(0xFFF6ECD7)
    ReaderPaperTheme.NIGHT -> Color(0xFF14141A)
}

private fun colorFilterFor(theme: ReaderPaperTheme): ColorFilter? = when (theme) {
    ReaderPaperTheme.LIGHT -> null
    ReaderPaperTheme.SEPIA -> sepiaColorFilter
    ReaderPaperTheme.NIGHT -> nightColorFilter
}

private val readerCloseScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val keepScreenOnRefs = WeakHashMap<View, Int>()

@Composable
internal fun PdfBookReaderView(
    book: PdfBook,
    readerVm: ReaderViewModel,
    activeHabits: List<Habit>,
    preferences: ReaderPreferences,
    readingStats: ReadingStats,
    backHandlerEnabled: Boolean,
    onCreateReadingHabit: (Habit) -> Unit,
    onBack: () -> Unit
) {
    val palette = PebbleTheme.palette
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val settingsPrefs = remember(context) { context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    fun notifyUser(message: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }

    fun triggerHaptic() {
        if (settingsPrefs.getBoolean("haptics", true)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    var currentPage by remember(book.id) {
        mutableIntStateOf(clampPageIndex(book.currentPage, book.pageCount))
    }
    var session by remember(book.id, book.storagePath) { mutableStateOf<PdfDocumentSession?>(null) }
    var openError by remember(book.id, book.storagePath) { mutableStateOf<String?>(null) }
    var isOpening by remember(book.id, book.storagePath) { mutableStateOf(true) }

    LaunchedEffect(book.id, book.storagePath) {
        isOpening = true
        openError = null
        var openedSession: PdfDocumentSession? = null
        try {
            val doc = withContext(Dispatchers.IO) {
                coroutineContext.ensureActive()
                val file = PdfStorage.resolveBookFile(context, book.storagePath)
                if (file == null || !file.exists()) {
                    null
                } else {
                    PdfDocumentSession.openBlocking(file).also { openedSession = it }
                }
            }
            if (doc == null) {
                openError = "This PDF file is no longer available on the device."
                return@LaunchedEffect
            }
            session = doc
            openedSession = null
            val safePage = clampPageIndex(currentPage, doc.pageCount)
            currentPage = safePage
            readerVm.touchLastRead(book.id, safePage, doc.pageCount)
            readerVm.recordPageVisit(book.id, safePage)
        } catch (e: CancellationException) {
            openedSession?.let { toClose -> readerCloseScope.launch { toClose.close() } }
            throw e
        } catch (t: Throwable) {
            openedSession?.let { toClose -> readerCloseScope.launch { toClose.close() } }
            openError = t.localizedMessage?.takeIf { it.isNotBlank() } ?: "Couldn't open this PDF."
        } finally {
            isOpening = false
        }
    }

    DisposableEffect(session) {
        val toClose = session
        onDispose {
            if (toClose != null) {
                readerCloseScope.launch { toClose.close() }
            }
        }
    }

    val totalPages = (session?.pageCount ?: book.pageCount).coerceAtLeast(1)

    // Persist exact reading position on pause/stop and exit.
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestPage by rememberUpdatedState(currentPage)
    val latestTotal by rememberUpdatedState(totalPages)
    DisposableEffect(lifecycleOwner, book.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                readerVm.updateCurrentPage(book.id, latestPage, latestTotal)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            readerVm.updateCurrentPage(book.id, latestPage, latestTotal)
        }
    }

    // Keep screen awake while user reads if preference is enabled (especially handy with a timer).
    val isTimerRunning by remember(readerVm) {
        readerVm.timerState.map { it.isRunning }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val isTimerActive by remember(readerVm) {
        readerVm.timerState.map { it.isActive }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val keepAwake = preferences.keepScreenAwake && (isTimerRunning || session != null)
    DisposableEffect(view, keepAwake) {
        if (keepAwake) {
            val next = (keepScreenOnRefs[view] ?: 0) + 1
            keepScreenOnRefs[view] = next
            view.keepScreenOn = true
            onDispose {
                val remaining = (keepScreenOnRefs[view] ?: 1) - 1
                if (remaining <= 0) {
                    keepScreenOnRefs.remove(view)
                    view.keepScreenOn = false
                } else {
                    keepScreenOnRefs[view] = remaining
                }
            }
        } else {
            onDispose {}
        }
    }

    val allAnnotations by remember(book.id) {
        readerVm.observeAnnotations(book.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val annotationsByPage = remember(allAnnotations) {
        allAnnotations.groupBy { it.pageIndex }
    }
    val pageAnnotations = annotationsByPage[currentPage].orEmpty()
    val bookmarkedSet = remember(book.bookmarkedPages, totalPages) {
        parseBookmarkedPages(book.bookmarkedPages, totalPages)
    }
    val isCurrentBookmarked = currentPage in bookmarkedSet

    var activeTool by remember { mutableStateOf(ReaderTool.READ) }
    var activeShape by remember { mutableIntStateOf(AnnotationShape.SENTENCE) }
    var activeColorArgb by remember { mutableLongStateOf(readerHighlightSwatches.first().argb) }
    var activeThickness by remember { mutableStateOf(StrokeThickness.MEDIUM) }
    var showChrome by remember { mutableStateOf(true) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var editingAnnotation by remember { mutableStateOf<BookAnnotation?>(null) }

    // Keep zoom and horizontal alignment persistent across vertical page scrolling and page jumps.
    var zoom by remember(book.id) { mutableFloatStateOf(1f) }
    var panX by remember(book.id) { mutableFloatStateOf(0f) }
    var isPinching by remember(book.id) { mutableStateOf(false) }
    var activeDraftPage by remember(book.id, activeTool) { mutableIntStateOf(-1) }
    var draftRect by remember(book.id, activeTool) { mutableStateOf<NormalizedRect?>(null) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var defaultAspectRatio by remember(book.id) { mutableFloatStateOf(0.707f) }
    var programmaticTargetPage by remember(book.id) { mutableStateOf<Int?>(null) }
    var scrollJob by remember(book.id) { mutableStateOf<Job?>(null) }

    val initialPage = remember(book.id) { clampPageIndex(book.currentPage, book.pageCount) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage)
    val recentCreatedIds = remember(book.id) { mutableStateListOf<Long>() }

    LaunchedEffect(session, book.id) {
        val doc = session ?: return@LaunchedEffect
        val safePage = clampPageIndex(currentPage, doc.pageCount)
        defaultAspectRatio = doc.getPageAspectRatio(safePage)
        programmaticTargetPage = safePage
        try {
            listState.scrollToItem(safePage, 0)
        } finally {
            if (programmaticTargetPage == safePage) programmaticTargetPage = null
        }
    }

    val centeredVisiblePage by remember(listState, totalPages) {
        derivedStateOf {
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty()) return@derivedStateOf null
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            val best = visible.firstOrNull { mid in it.offset..(it.offset + it.size) }
                ?: visible.minByOrNull { abs((it.offset + it.size / 2) - mid) }
            best?.index?.coerceIn(0, totalPages - 1)
        }
    }

    LaunchedEffect(centeredVisiblePage, session) {
        if (session == null || programmaticTargetPage != null) return@LaunchedEffect
        val page = centeredVisiblePage ?: return@LaunchedEffect
        if (page != currentPage) {
            currentPage = page
            readerVm.updateCurrentPage(book.id, page, totalPages)
        }
    }

    LaunchedEffect(activeTool) {
        if (activeTool != ReaderTool.READ) {
            showChrome = true
        }
    }

    fun navigateToPage(target: Int, animate: Boolean = false) {
        val clamped = clampPageIndex(target, totalPages)
        currentPage = clamped
        activeDraftPage = -1
        draftRect = null
        readerVm.updateCurrentPage(book.id, clamped, totalPages)
        scrollJob?.cancel()
        programmaticTargetPage = clamped
        scrollJob = scope.launch {
            try {
                if (animate) {
                    listState.animateScrollToItem(clamped, 0)
                } else {
                    listState.scrollToItem(clamped, 0)
                }
            } finally {
                if (programmaticTargetPage == clamped) programmaticTargetPage = null
            }
        }
    }

    BackHandler(enabled = backHandlerEnabled) {
        when {
            editingAnnotation != null -> editingAnnotation = null
            showJumpDialog -> showJumpDialog = false
            showTimerSheet -> showTimerSheet = false
            showNotesSheet -> showNotesSheet = false
            activeTool != ReaderTool.READ -> activeTool = ReaderTool.READ
            else -> {
                readerVm.updateCurrentPage(book.id, currentPage, totalPages)
                onBack()
            }
        }
    }

    // Render visible pages (sharper when zoomed in, including 130%-140% reading).
    val density = LocalDensity.current
    val baseRenderWidth = remember(viewportSize.width) {
        val w = if (viewportSize.width > 0) viewportSize.width else 1080
        (w * 1.25f).roundToInt().coerceIn(768, 1664)
    }
    val zoomRenderTier by remember(book.id) {
        derivedStateOf {
            when {
                zoom >= 2.2f -> 2
                zoom >= 1.25f -> 1
                else -> 0
            }
        }
    }
    val desiredRenderWidth = remember(baseRenderWidth, zoomRenderTier) {
        when (zoomRenderTier) {
            2 -> (baseRenderWidth * 1.65f).roundToInt().coerceAtMost(2176)
            1 -> (baseRenderWidth * 1.35f).roundToInt().coerceAtMost(1920)
            else -> baseRenderWidth
        }
    }

    // Quietly prefetch the next/previous page ahead of vertical scrolling.
    LaunchedEffect(session, currentPage, baseRenderWidth, zoomRenderTier) {
        val doc = session ?: return@LaunchedEffect
        val prefetchWidth = if (zoomRenderTier == 0) baseRenderWidth else desiredRenderWidth
        if (currentPage + 1 < doc.pageCount) {
            doc.renderPage(currentPage + 1, prefetchWidth)
        }
        if (currentPage - 1 >= 0) {
            doc.renderPage(currentPage - 1, prefetchWidth)
        }
    }

    val paperTheme = preferences.paperTheme
    val backdrop = paperBackdropColor(paperTheme)
    val pageSurface = paperSurfaceColor(paperTheme)
    val pageColorFilter = colorFilterFor(paperTheme)
    val pagePaddingPx = with(density) { 8.dp.toPx() }
    val statusTopPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    fun clampHorizontalPan(vpWidthPx: Int, currentZoom: Float, rawPanX: Float): Float {
        if (vpWidthPx <= 0 || currentZoom <= 1f) return 0f
        val baseW = (vpWidthPx - pagePaddingPx * 2f).coerceAtLeast(1f)
        val drawW = baseW * currentZoom
        val maxX = ((drawW - vpWidthPx) / 2f + pagePaddingPx).coerceAtLeast(0f)
        return rawPanX.coerceIn(-maxX, maxX)
    }

    fun applyZoom(targetZoom: Float, oldFocalX: Float, oldFocalY: Float, focalX: Float, focalY: Float) {
        val vpW = viewportSize.width
        val oldZ = zoom
        val newZ = targetZoom.coerceIn(1f, 4f)
        val k = if (oldZ > 0f) newZ / oldZ else 1f
        val rawPx = if (vpW > 0) {
            val oldVx = oldFocalX - vpW / 2f
            val vx = focalX - vpW / 2f
            (panX - oldVx) * k + vx
        } else {
            0f
        }
        zoom = newZ
        panX = if (newZ <= 1.01f) 0f else clampHorizontalPan(vpW, newZ, rawPx)
        val dragDeltaY = focalY - oldFocalY
        val rawScrollY = oldFocalY * (k - 1f) - dragDeltaY
        if (abs(rawScrollY) > 0.01f) {
            listState.dispatchRawDelta(rawScrollY)
        }
    }

    val latestTool by rememberUpdatedState(activeTool)
    val latestShape by rememberUpdatedState(activeShape)
    val latestColorArgb by rememberUpdatedState(activeColorArgb)
    val latestThickness by rememberUpdatedState(activeThickness)
    val latestViewport by rememberUpdatedState(viewportSize)

    val progressPct = readingProgressPercent(currentPage, totalPages)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        // Main continuous vertical PDF reading surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { newSize ->
                    viewportSize = newSize
                    panX = if (zoom > 1f) clampHorizontalPan(newSize.width, zoom, panX) else 0f
                }
                .pointerInput(book.id) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var multiTouchUsed = false
                        var prevCentroid: Offset? = null
                        var prevSpan: Float? = null
                        var pinchId1: PointerId? = null
                        var pinchId2: PointerId? = null

                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break

                            if (pressed.size >= 2) {
                                if (!isPinching) isPinching = true
                                multiTouchUsed = true
                                activeDraftPage = -1
                                draftRect = null
                                val p1 = pressed[0]
                                val p2 = pressed[1]
                                val centroid = Offset(
                                    (p1.position.x + p2.position.x) / 2f,
                                    (p1.position.y + p2.position.y) / 2f
                                )
                                val span = hypot(
                                    p2.position.x - p1.position.x,
                                    p2.position.y - p1.position.y
                                ).coerceAtLeast(1f)
                                val samePointers =
                                    (p1.id == pinchId1 && p2.id == pinchId2) ||
                                        (p1.id == pinchId2 && p2.id == pinchId1)
                                val oldC = if (samePointers) prevCentroid else null
                                val oldS = if (samePointers) prevSpan else null
                                if (oldC != null && oldS != null && oldS > 10f) {
                                    val factor = (span / oldS).coerceIn(0.6f, 1.6f)
                                    applyZoom(
                                        targetZoom = zoom * factor,
                                        oldFocalX = oldC.x,
                                        oldFocalY = oldC.y,
                                        focalX = centroid.x,
                                        focalY = centroid.y
                                    )
                                }
                                pinchId1 = p1.id
                                pinchId2 = p2.id
                                prevCentroid = centroid
                                prevSpan = span
                                for (i in pressed.indices) pressed[i].consume()
                            } else if (multiTouchUsed) {
                                prevCentroid = null
                                prevSpan = null
                                pinchId1 = null
                                pinchId2 = null
                                for (i in pressed.indices) pressed[i].consume()
                            } else if (latestTool == ReaderTool.READ && zoom > 1.03f) {
                                val change = pressed[0]
                                val delta = change.positionChange()
                                if (abs(delta.x) > 0.1f) {
                                    panX = clampHorizontalPan(latestViewport.width, zoom, panX + delta.x)
                                    if (abs(delta.x) > abs(delta.y) * 1.35f) {
                                        change.consume()
                                    }
                                }
                            }
                        }

                        if (multiTouchUsed) {
                            isPinching = false
                            if (zoom < 1.03f) {
                                zoom = 1f
                                panX = 0f
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val activeDoc = session
            when {
                openError != null -> {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = palette.accentAmber,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Unable to open book",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.pureWhite
                        )
                        Text(
                            text = openError ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        BlackActionPill(onClick = onBack) {
                            Text("Back to library", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                isOpening || activeDoc == null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = palette.accentOrange,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Opening page ${currentPage + 1}…",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = activeTool == ReaderTool.READ && !isPinching,
                        contentPadding = PaddingValues(
                            top = statusTopPad + 64.dp,
                            bottom = navBottomPad + 116.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(count = activeDoc.pageCount, key = { it }) { pageIdx ->
                            PdfVerticalPageItem(
                                pageIndex = pageIdx,
                                session = activeDoc,
                                viewportWidthPx = viewportSize.width,
                                pagePaddingPx = pagePaddingPx,
                                defaultAspectRatio = defaultAspectRatio,
                                zoomProvider = { zoom },
                                panXProvider = { panX },
                                isPinchingProvider = { isPinching },
                                desiredRenderWidth = desiredRenderWidth,
                                paperTheme = paperTheme,
                                paperSurface = pageSurface,
                                pageColorFilter = pageColorFilter,
                                annotations = annotationsByPage[pageIdx].orEmpty(),
                                activeToolProvider = { latestTool },
                                activeShapeProvider = { latestShape },
                                activeColorArgbProvider = { latestColorArgb },
                                activeThicknessProvider = { latestThickness },
                                draftRect = if (activeDraftPage == pageIdx) draftRect else null,
                                onDraftChange = { rect ->
                                    activeDraftPage = if (rect != null) pageIdx else -1
                                    draftRect = rect
                                },
                                onCommitAnnotation = { rect, kind, shape, color ->
                                    triggerHaptic()
                                    currentPage = pageIdx
                                    readerVm.addAnnotation(
                                        bookId = book.id,
                                        pageIndex = pageIdx,
                                        kind = kind,
                                        shape = shape,
                                        left = rect.left,
                                        top = rect.top,
                                        right = rect.right,
                                        bottom = rect.bottom,
                                        colorArgb = color,
                                        onInserted = { insertedId ->
                                            recentCreatedIds.add(insertedId)
                                        }
                                    )
                                },
                                onTapAnnotation = { ann ->
                                    triggerHaptic()
                                    editingAnnotation = ann
                                },
                                onToggleChrome = { showChrome = !showChrome },
                                onDoubleTapAt = { tapX ->
                                    val midY = viewportSize.height / 2f
                                    if (zoom > 1.15f) {
                                        zoom = 1f
                                        panX = 0f
                                    } else {
                                        applyZoom(2.0f, tapX, midY, tapX, midY)
                                    }
                                },
                                accentColor = palette.accentOrange
                            )
                        }
                    }
                }
            }
        }

        // Compact floating mini timer when reading distraction-free with chrome hidden
        AnimatedVisibility(
            visible = !showChrome && isTimerActive,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        ) {
            FloatingMiniTimerPill(
                timerStateFlow = readerVm.timerState,
                currentPage = currentPage,
                totalPages = totalPages,
                onClick = { showTimerSheet = true }
            )
        }

        // Top reader toolbar
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.obsidian.copy(alpha = 0.90f))
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassIconCircle(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to library",
                        size = 40.dp,
                        iconSize = 19.dp,
                        onClick = {
                            readerVm.updateCurrentPage(book.id, currentPage, totalPages)
                            onBack()
                        }
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showJumpDialog = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.pureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Page ${currentPage + 1} of $totalPages · $progressPct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Optional habit timer button / live clock pill
                    TopBarTimerPill(
                        timerStateFlow = readerVm.timerState,
                        bookId = book.id,
                        onClick = { showTimerSheet = true }
                    )
                    LiquidGlassIconCircle(
                        icon = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (isCurrentBookmarked) "Remove page bookmark" else "Bookmark page",
                        size = 40.dp,
                        iconSize = 18.dp,
                        solidBlack = isCurrentBookmarked,
                        onClick = {
                            triggerHaptic()
                            readerVm.toggleBookmark(book, currentPage)
                            notifyUser(
                                if (isCurrentBookmarked) "Removed bookmark on page ${currentPage + 1}"
                                else "Bookmarked page ${currentPage + 1}"
                            )
                        }
                    )
                    LiquidGlassIconCircle(
                        icon = Icons.Default.FormatQuote,
                        contentDescription = "Highlights and bookmarks",
                        size = 40.dp,
                        iconSize = 18.dp,
                        badgeDot = allAnnotations.isNotEmpty() || bookmarkedSet.isNotEmpty(),
                        onClick = { showNotesSheet = true }
                    )
                }

                // Thin live timer progress strip under top bar when active
                if (isTimerActive) {
                    TopBarTimerProgressStrip(timerStateFlow = readerVm.timerState)
                } else {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }

                // Helpful inline annotation hint when Highlight or Underline tool is active
                AnimatedVisibility(
                    visible = activeTool != ReaderTool.READ,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val actionWord = if (activeTool == ReaderTool.UNDERLINE) "underline" else "highlight"
                    val hintText = if (activeShape == AnnotationShape.PARAGRAPH) {
                        "Drag across a paragraph to $actionWord · Tap a mark to edit · 2 fingers to scroll & zoom"
                    } else {
                        "Drag across a sentence to $actionWord · Tap a mark to edit · 2 fingers to scroll & zoom"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(activeColorArgb).copy(alpha = 0.14f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.pureWhite.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Bottom reader control dock
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.obsidian.copy(alpha = 0.92f))
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                // Expandable highlight / underline customization bar
                AnimatedVisibility(
                    visible = activeTool != ReaderTool.READ,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScopeChip(
                                label = "Sentence",
                                selected = activeShape == AnnotationShape.SENTENCE,
                                icon = Icons.Default.FormatUnderlined,
                                onClick = { activeShape = AnnotationShape.SENTENCE }
                            )
                            ScopeChip(
                                label = "Paragraph",
                                selected = activeShape == AnnotationShape.PARAGRAPH,
                                icon = Icons.Default.CropSquare,
                                onClick = { activeShape = AnnotationShape.PARAGRAPH }
                            )
                            if (activeShape == AnnotationShape.SENTENCE) {
                                Box(
                                    Modifier
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(Color.White.copy(alpha = 0.18f))
                                )
                                StrokeThickness.entries.forEach { sizeOption ->
                                    val selected = activeThickness == sizeOption
                                    Surface(
                                        onClick = { activeThickness = sizeOption },
                                        shape = CircleShape,
                                        color = if (selected) palette.pureWhite else Color.White.copy(alpha = 0.10f),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = sizeOption.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) palette.obsidian else palette.pureWhite
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                readerHighlightSwatches.forEach { swatch ->
                                    val selected = activeColorArgb == swatch.argb
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(swatch.argb))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) palette.pureWhite else Color.Black.copy(alpha = 0.35f),
                                                shape = CircleShape
                                            )
                                            .clickable { activeColorArgb = swatch.argb }
                                    )
                                }
                            }

                            val undoTargetId = recentCreatedIds.lastOrNull { id ->
                                pageAnnotations.any { it.id == id }
                            } ?: pageAnnotations.maxWithOrNull(
                                compareBy<BookAnnotation> { it.createdAt }.thenBy { it.id }
                            )?.id

                            Surface(
                                onClick = {
                                    if (undoTargetId != null) {
                                        recentCreatedIds.remove(undoTargetId)
                                        readerVm.deleteAnnotation(undoTargetId)
                                        triggerHaptic()
                                    }
                                },
                                enabled = undoTargetId != null,
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = if (undoTargetId != null) 0.12f else 0.05f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = if (undoTargetId != null) 0.24f else 0.08f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Undo,
                                        contentDescription = "Undo last mark",
                                        tint = palette.pureWhite.copy(alpha = if (undoTargetId != null) 0.95f else 0.35f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        "Undo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.pureWhite.copy(alpha = if (undoTargetId != null) 0.95f else 0.35f)
                                    )
                                }
                            }
                        }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    }
                }

                // Tool switcher + paper theme + zoom controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ToolTogglePill(
                        label = "Read",
                        icon = Icons.Default.MenuBook,
                        selected = activeTool == ReaderTool.READ,
                        onClick = { activeTool = ReaderTool.READ }
                    )
                    ToolTogglePill(
                        label = "Highlight",
                        icon = Icons.Default.BorderColor,
                        selected = activeTool == ReaderTool.HIGHLIGHT,
                        accentColor = Color(activeColorArgb),
                        onClick = {
                            activeTool = if (activeTool == ReaderTool.HIGHLIGHT) ReaderTool.READ else ReaderTool.HIGHLIGHT
                        }
                    )
                    ToolTogglePill(
                        label = "Underline",
                        icon = Icons.Default.FormatUnderlined,
                        selected = activeTool == ReaderTool.UNDERLINE,
                        accentColor = Color(activeColorArgb),
                        onClick = {
                            activeTool = if (activeTool == ReaderTool.UNDERLINE) ReaderTool.READ else ReaderTool.UNDERLINE
                        }
                    )
                    ToolTogglePill(
                        label = paperTheme.label,
                        icon = if (paperTheme == ReaderPaperTheme.NIGHT) Icons.Default.DarkMode else Icons.Default.LightMode,
                        selected = false,
                        onClick = { readerVm.setPaperTheme(paperTheme.next()) }
                    )
                    // One-handed zoom controls (10% precision steps, preserved across pages)
                    ReaderZoomControls(
                        zoomProvider = { zoom },
                        onZoomOut = {
                            val nextZ = ((zoom * 10f).roundToInt() - 1).coerceIn(10, 40) / 10f
                            val cx = viewportSize.width / 2f
                            val cy = viewportSize.height / 2f
                            applyZoom(nextZ, cx, cy, cx, cy)
                        },
                        onResetZoom = {
                            zoom = 1f
                            panX = 0f
                        },
                        onZoomIn = {
                            val nextZ = ((zoom * 10f).roundToInt() + 1).coerceIn(10, 40) / 10f
                            val cx = viewportSize.width / 2f
                            val cy = viewportSize.height / 2f
                            applyZoom(nextZ, cx, cy, cx, cy)
                        }
                    )
                }

                // Page scrubber row
                var scrubbingValue by remember(book.id) { mutableStateOf<Float?>(null) }
                val shownPage = scrubbingValue?.roundToInt()?.coerceIn(0, totalPages - 1) ?: currentPage
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { navigateToPage(currentPage - 1, animate = true) },
                        enabled = currentPage > 0,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = "Previous page",
                            tint = palette.pureWhite.copy(alpha = if (currentPage > 0) 0.95f else 0.30f)
                        )
                    }
                    Slider(
                        value = shownPage.toFloat(),
                        onValueChange = { scrubbingValue = it },
                        onValueChangeFinished = {
                            val target = scrubbingValue?.roundToInt()
                            scrubbingValue = null
                            if (target != null) navigateToPage(target)
                        },
                        enabled = totalPages > 1,
                        valueRange = 0f..(totalPages - 1).coerceAtLeast(1).toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.pureWhite,
                            activeTrackColor = palette.accentOrange,
                            inactiveTrackColor = Color.White.copy(alpha = 0.20f),
                            disabledThumbColor = Color.White.copy(alpha = 0.4f),
                            disabledActiveTrackColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${shownPage + 1}/$totalPages",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showJumpDialog = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                    IconButton(
                        onClick = { navigateToPage(currentPage + 1, animate = true) },
                        enabled = currentPage < totalPages - 1,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "Next page",
                            tint = palette.pureWhite.copy(alpha = if (currentPage < totalPages - 1) 0.95f else 0.30f)
                        )
                    }
                }
            }
        }

        // Snackbar positioned above bottom controls
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (showChrome) 118.dp else 18.dp, start = 16.dp, end = 16.dp)
        )

        // Habit Reading Timer Sheet
        if (showTimerSheet) {
            ReaderTimerSheetHost(
                book = book,
                currentPage = currentPage,
                timerStateFlow = readerVm.timerState,
                preferences = preferences,
                readingStats = readingStats,
                activeHabits = activeHabits,
                onStart = { mode, minutes ->
                    readerVm.startTimer(book, currentPage, mode, minutes)
                    showTimerSheet = false
                    notifyUser(
                        if (mode == TimerMode.COUNTDOWN) {
                            "Started $minutes min reading timer"
                        } else {
                            "Started reading stopwatch"
                        }
                    )
                },
                onPause = { readerVm.pauseTimer() },
                onResume = { readerVm.resumeTimer() },
                onReset = { readerVm.resetTimer() },
                onStopAndSave = {
                    readerVm.stopAndSaveSession { saved ->
                        if (saved > 0L) {
                            notifyUser("Saved ${formatReadingDuration(saved)} reading session")
                        } else {
                            notifyUser("Session too short to log (under 10s)")
                        }
                    }
                    showTimerSheet = false
                },
                onSelectLinkedHabit = { readerVm.setLinkedHabit(it) },
                onToggleAutoComplete = { readerVm.setAutoCompleteLinkedHabit(it) },
                onToggleKeepAwake = { readerVm.setKeepScreenAwake(it) },
                onUpdateDefaults = { mode, mins -> readerVm.setDefaultTimerConfig(mode, mins) },
                onCreateReadingHabit = { minutes ->
                    showTimerSheet = false
                    onCreateReadingHabit(
                        Habit(
                            name = "Read for $minutes min",
                            emoji = "📖",
                            note = "Open ${book.title.take(40)} and read 1 page to start",
                            identity = "a daily reader"
                        )
                    )
                },
                onDismiss = { showTimerSheet = false }
            )
        }

        // Highlights, Underlines & Bookmarks Drawer Sheet
        if (showNotesSheet) {
            BookAnnotationsSheet(
                bookTitle = book.title,
                annotations = allAnnotations,
                bookmarkedPages = bookmarkedSet.toList(),
                currentPage = currentPage,
                onJumpToPage = { target ->
                    showNotesSheet = false
                    navigateToPage(target)
                },
                onEditAnnotation = { ann ->
                    showNotesSheet = false
                    editingAnnotation = ann
                },
                onDeleteAnnotation = { ann ->
                    readerVm.deleteAnnotation(ann.id)
                },
                onRemoveBookmark = { pageIdx ->
                    readerVm.toggleBookmark(book, pageIdx)
                },
                onMessage = ::notifyUser,
                onDismiss = { showNotesSheet = false }
            )
        }

        // Edit existing highlight / underline dialog
        editingAnnotation?.let { targetAnn ->
            AnnotationEditorDialog(
                annotation = targetAnn,
                onSave = { updated ->
                    readerVm.updateAnnotation(updated)
                    editingAnnotation = null
                    notifyUser("Mark updated")
                },
                onDelete = {
                    readerVm.deleteAnnotation(targetAnn.id)
                    editingAnnotation = null
                    notifyUser("Mark removed")
                },
                onDismiss = { editingAnnotation = null }
            )
        }

        // Go to page dialog
        if (showJumpDialog) {
            GoToPageDialog(
                currentPage = currentPage,
                totalPages = totalPages,
                onJump = { pageIdx ->
                    showJumpDialog = false
                    navigateToPage(pageIdx)
                },
                onDismiss = { showJumpDialog = false }
            )
        }
    }
}

@Composable
private fun FloatingMiniTimerPill(
    timerStateFlow: StateFlow<ReadingTimerState>,
    currentPage: Int,
    totalPages: Int,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    val timerState by timerStateFlow.collectAsStateWithLifecycle()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = palette.obsidian.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, palette.accentRimBorder),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (timerState.isRunning) palette.accentOrange else palette.textMuted)
            )
            Text(
                text = timerState.displayClock,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.pureWhite
            )
            Text(
                text = "· ${currentPage + 1}/$totalPages",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun TopBarTimerPill(
    timerStateFlow: StateFlow<ReadingTimerState>,
    bookId: Long,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    val timerState by timerStateFlow.collectAsStateWithLifecycle()
    val isTimerOnThisBook = timerState.isActive && timerState.activeBookId == bookId
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (timerState.isActive) palette.obsidian else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(
            1.dp,
            if (timerState.isActive) palette.accentRimBorder else palette.glassSubtleBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (timerState.isActive) 10.dp else 9.dp,
                vertical = 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = "Reading timer",
                tint = if (isTimerOnThisBook && timerState.isRunning) palette.accentOrange else palette.pureWhite,
                modifier = Modifier.size(17.dp)
            )
            if (timerState.isActive) {
                Text(
                    text = timerState.displayClock,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.pureWhite,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun TopBarTimerProgressStrip(
    timerStateFlow: StateFlow<ReadingTimerState>
) {
    val palette = PebbleTheme.palette
    val timerState by timerStateFlow.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(Color.White.copy(alpha = 0.08f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(timerState.progress.coerceIn(0f, 1f))
                .background(palette.accentOrange)
        )
    }
}

@Composable
private fun ReaderZoomControls(
    zoomProvider: () -> Float,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onZoomIn: () -> Unit
) {
    val palette = PebbleTheme.palette
    val zoom = zoomProvider()
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(
                onClick = onZoomOut,
                enabled = zoom > 1.01f,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Default.ZoomOut,
                    contentDescription = "Zoom out",
                    tint = palette.pureWhite.copy(alpha = if (zoom > 1.01f) 0.92f else 0.35f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = "${(zoom * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.pureWhite,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onResetZoom)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            )
            IconButton(
                onClick = onZoomIn,
                enabled = zoom < 3.99f,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Default.ZoomIn,
                    contentDescription = "Zoom in",
                    tint = palette.pureWhite.copy(alpha = if (zoom < 3.99f) 0.92f else 0.35f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ReaderTimerSheetHost(
    book: PdfBook,
    currentPage: Int,
    timerStateFlow: StateFlow<ReadingTimerState>,
    preferences: ReaderPreferences,
    readingStats: ReadingStats,
    activeHabits: List<Habit>,
    onStart: (TimerMode, Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onStopAndSave: () -> Unit,
    onSelectLinkedHabit: (Long?) -> Unit,
    onToggleAutoComplete: (Boolean) -> Unit,
    onToggleKeepAwake: (Boolean) -> Unit,
    onUpdateDefaults: (TimerMode, Int) -> Unit,
    onCreateReadingHabit: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val timerState by timerStateFlow.collectAsStateWithLifecycle()
    ReadingTimerSheet(
        book = book,
        currentPage = currentPage,
        timerState = timerState,
        preferences = preferences,
        readingStats = readingStats,
        activeHabits = activeHabits,
        onStart = onStart,
        onPause = onPause,
        onResume = onResume,
        onReset = onReset,
        onStopAndSave = onStopAndSave,
        onSelectLinkedHabit = onSelectLinkedHabit,
        onToggleAutoComplete = onToggleAutoComplete,
        onToggleKeepAwake = onToggleKeepAwake,
        onUpdateDefaults = onUpdateDefaults,
        onCreateReadingHabit = onCreateReadingHabit,
        onDismiss = onDismiss
    )
}

private fun DrawScope.drawPageAnnotation(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    pageWidth: Float,
    kind: Int,
    shape: Int,
    colorArgb: Long,
    paperTheme: ReaderPaperTheme,
    hasNote: Boolean,
    isDraft: Boolean
) {
    val w = (right - left).coerceAtLeast(2f)
    val h = (bottom - top).coerceAtLeast(2f)
    val base = Color(colorArgb)
    val isNight = paperTheme == ReaderPaperTheme.NIGHT

    if (kind == AnnotationKind.HIGHLIGHT) {
        val blend = if (isNight) BlendMode.SrcOver else BlendMode.Multiply
        val alpha = when {
            isNight && shape == AnnotationShape.PARAGRAPH -> if (isDraft) 0.34f else 0.26f
            isNight -> if (isDraft) 0.42f else 0.32f
            shape == AnnotationShape.PARAGRAPH -> if (isDraft) 0.50f else 0.42f
            else -> if (isDraft) 0.66f else 0.58f
        }
        val corner = if (shape == AnnotationShape.PARAGRAPH) {
            (pageWidth * 0.010f).coerceIn(4f, 14f)
        } else {
            (h * 0.28f).coerceIn(2f, 10f)
        }
        drawRoundRect(
            color = base.copy(alpha = alpha),
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(corner, corner),
            blendMode = blend
        )
        if (shape == AnnotationShape.PARAGRAPH) {
            val barColor = if (isNight) base.copy(alpha = 0.85f) else lerp(base, Color(0xFF1E1A0C), 0.28f).copy(alpha = 0.82f)
            drawLine(
                color = barColor,
                start = Offset(left + 2f, top + corner * 0.5f),
                end = Offset(left + 2f, bottom - corner * 0.5f),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    } else {
        val strokeColor = if (isNight) {
            base.copy(alpha = 0.95f)
        } else {
            lerp(base, Color(0xFF1A160A), 0.26f).copy(alpha = 0.94f)
        }
        if (shape == AnnotationShape.SENTENCE) {
            val midY = (top + bottom) / 2f
            val strokeW = (h * 0.68f).coerceIn(2.2.dp.toPx(), 6.dp.toPx())
            drawLine(
                color = strokeColor,
                start = Offset(left, midY),
                end = Offset(right, midY),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        } else {
            // Paragraph underline: whisper tint + vertical margin accent + crisp bottom rule
            val corner = (pageWidth * 0.008f).coerceIn(3f, 10f)
            drawRoundRect(
                color = base.copy(alpha = if (isNight) 0.12f else 0.14f),
                topLeft = Offset(left, top),
                size = Size(w, h),
                cornerRadius = CornerRadius(corner, corner),
                blendMode = if (isNight) BlendMode.SrcOver else BlendMode.Multiply
            )
            drawLine(
                color = strokeColor,
                start = Offset(left, top + 2f),
                end = Offset(left, bottom),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = strokeColor,
                start = Offset(left, bottom),
                end = Offset(right, bottom),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    if (isDraft) {
        val guideColor = if (isNight) Color.White.copy(alpha = 0.85f) else Color(0xFF141418).copy(alpha = 0.65f)
        if (shape == AnnotationShape.SENTENCE) {
            val tickH = 9.dp.toPx()
            val midY = (top + bottom) / 2f
            drawLine(guideColor, Offset(left, midY - tickH), Offset(left, midY + tickH), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            drawLine(guideColor, Offset(right, midY - tickH), Offset(right, midY + tickH), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        } else {
            drawRect(
                color = guideColor.copy(alpha = 0.55f),
                topLeft = Offset(left, top),
                size = Size(w, h),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }

    if (hasNote && !isDraft) {
        val dotCenter = Offset((right - 2f).coerceAtLeast(left + 4f), (top + 2f).coerceAtMost(bottom))
        val r = 4.dp.toPx()
        drawCircle(color = if (isNight) Color(0xFF14141A) else Color.White, radius = r + 1.4.dp.toPx(), center = dotCenter)
        drawCircle(color = lerp(base, Color(0xFF1A160A), if (isNight) 0f else 0.25f), radius = r, center = dotCenter)
    }
}

@Composable
private fun ToolTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color = PebbleTheme.palette.accentOrange,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    val bg by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
        label = "reader tool bg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(
            1.dp,
            if (selected) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.18f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accentColor else palette.pureWhite,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = palette.pureWhite,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ScopeChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) palette.pureWhite else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, if (selected) palette.pureWhite else Color.White.copy(alpha = 0.20f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) palette.obsidian else palette.pureWhite,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) palette.obsidian else palette.pureWhite
            )
        }
    }
}

@Composable
private fun GoToPageDialog(
    currentPage: Int,
    totalPages: Int,
    onJump: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf((currentPage + 1).toString()) }
    val parsed = input.trim().toIntOrNull()
    val valid = parsed != null && parsed in 1..totalPages

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Jump to page") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter a page between 1 and $totalPages.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw -> input = raw.filter { it.isDigit() }.take(6) },
                    singleLine = true,
                    label = { Text("Page number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = input.isNotBlank() && !valid,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onJump(0) }) { Text("First (1)") }
                    TextButton(onClick = { onJump(totalPages - 1) }) { Text("Last ($totalPages)") }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { parsed?.let { onJump(it - 1) } }
            ) {
                Text("Go")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PdfVerticalPageItem(
    pageIndex: Int,
    session: PdfDocumentSession,
    viewportWidthPx: Int,
    pagePaddingPx: Float,
    defaultAspectRatio: Float,
    zoomProvider: () -> Float,
    panXProvider: () -> Float,
    isPinchingProvider: () -> Boolean,
    desiredRenderWidth: Int,
    paperTheme: ReaderPaperTheme,
    paperSurface: Color,
    pageColorFilter: ColorFilter?,
    annotations: List<BookAnnotation>,
    activeToolProvider: () -> ReaderTool,
    activeShapeProvider: () -> Int,
    activeColorArgbProvider: () -> Long,
    activeThicknessProvider: () -> StrokeThickness,
    draftRect: NormalizedRect?,
    onDraftChange: (NormalizedRect?) -> Unit,
    onCommitAnnotation: (NormalizedRect, Int, Int, Long) -> Unit,
    onTapAnnotation: (BookAnnotation) -> Unit,
    onToggleChrome: () -> Unit,
    onDoubleTapAt: (Float) -> Unit,
    accentColor: Color
) {
    val density = LocalDensity.current
    var bitmap by remember(session, pageIndex) {
        mutableStateOf(session.peekBestCachedPage(pageIndex, desiredRenderWidth))
    }
    var aspectRatio by remember(session, pageIndex, defaultAspectRatio) {
        mutableFloatStateOf(session.peekPageAspectRatio(pageIndex) ?: defaultAspectRatio)
    }

    LaunchedEffect(session, pageIndex, desiredRenderWidth) {
        val cached = session.peekBestCachedPage(pageIndex, desiredRenderWidth)
        if (cached != null) {
            bitmap = cached
            aspectRatio = (cached.width.toFloat() / cached.height.toFloat()).coerceIn(0.35f, 3.0f)
        } else if (session.peekPageAspectRatio(pageIndex) == null) {
            aspectRatio = session.getPageAspectRatio(pageIndex, defaultAspectRatio)
        }
        val fresh = session.renderPage(pageIndex, desiredRenderWidth)
        if (fresh != null) {
            bitmap = fresh
            aspectRatio = (fresh.width.toFloat() / fresh.height.toFloat()).coerceIn(0.35f, 3.0f)
        }
    }

    val imageBitmap: ImageBitmap? = remember(bitmap) { bitmap?.asImageBitmap() }
    val zoom = zoomProvider()
    val vpW = (if (viewportWidthPx > 0) viewportWidthPx else 1080).toFloat()
    val baseW = (vpW - pagePaddingPx * 2f).coerceAtLeast(1f)
    val pageW = baseW * zoom
    val pageH = (pageW / aspectRatio.coerceIn(0.35f, 3.0f)).coerceAtLeast(120f)
    val pageHeightDp = with(density) { pageH.toDp() }
    val isReadMode = activeToolProvider() == ReaderTool.READ

    val latestAnnotations by rememberUpdatedState(annotations)
    val latestVpW by rememberUpdatedState(vpW)
    val latestPageH by rememberUpdatedState(pageH)
    val latestDraft by rememberUpdatedState(draftRect)

    fun hitTestAt(pos: Offset): BookAnnotation? {
        val curW = (latestVpW - pagePaddingPx * 2f).coerceAtLeast(1f) * zoomProvider()
        val curH = latestPageH
        if (curW <= 1f || curH <= 1f) return null
        val left = (latestVpW - curW) / 2f + panXProvider()
        val nx = (pos.x - left) / curW
        val ny = pos.y / curH
        if (nx !in -0.02f..1.02f || ny !in -0.02f..1.02f) return null
        return hitTestAnnotation(latestAnnotations, nx, ny)
    }

    val gestureModifier = if (isReadMode) {
        Modifier.pointerInput(session, pageIndex, true) {
            detectTapGestures(
                onDoubleTap = { pos ->
                    if (!isPinchingProvider()) onDoubleTapAt(pos.x)
                },
                onLongPress = { pos ->
                    if (!isPinchingProvider()) {
                        hitTestAt(pos)?.let(onTapAnnotation)
                    }
                },
                onTap = { pos ->
                    if (!isPinchingProvider()) {
                        val hit = hitTestAt(pos)
                        if (hit != null && hit.note.isNotBlank()) {
                            onTapAnnotation(hit)
                        } else {
                            onToggleChrome()
                        }
                    }
                }
            )
        }
    } else {
        Modifier.pointerInput(session, pageIndex, false) {
            val slop = viewConfiguration.touchSlop * 0.55f
            awaitEachGesture {
                val firstDown = awaitFirstDown(requireUnconsumed = false)
                if (firstDown.isConsumed || isPinchingProvider()) return@awaitEachGesture
                val downPos = firstDown.position
                var abortedByMultiTouch = false
                var annotating = false

                while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break
                    if (pressed.size >= 2 || isPinchingProvider() || pressed.any { it.isConsumed }) {
                        abortedByMultiTouch = true
                        if (annotating) {
                            annotating = false
                            onDraftChange(null)
                        }
                        continue
                    }
                    if (abortedByMultiTouch) continue
                    val change = pressed[0]
                    val currPos = change.position
                    val dist = hypot(currPos.x - downPos.x, currPos.y - downPos.y)
                    if (!annotating && dist > slop) {
                        val curW = (latestVpW - pagePaddingPx * 2f).coerceAtLeast(1f) * zoomProvider()
                        val curH = latestPageH
                        val left = (latestVpW - curW) / 2f + panXProvider()
                        val margin = 24f
                        if (downPos.x in (left - margin)..(left + curW + margin) &&
                            downPos.y in -margin..(curH + margin)
                        ) {
                            annotating = true
                        }
                    }
                    if (annotating) {
                        val curW = (latestVpW - pagePaddingPx * 2f).coerceAtLeast(1f) * zoomProvider()
                        val curH = latestPageH.coerceAtLeast(1f)
                        val left = (latestVpW - curW) / 2f + panXProvider()
                        val tool = activeToolProvider()
                        val kind = if (tool == ReaderTool.UNDERLINE) {
                            AnnotationKind.UNDERLINE
                        } else {
                            AnnotationKind.HIGHLIGHT
                        }
                        val rect = buildAnnotationRect(
                            startX = (downPos.x - left) / curW,
                            startY = downPos.y / curH,
                            endX = (currPos.x - left) / curW,
                            endY = currPos.y / curH,
                            shape = activeShapeProvider(),
                            kind = kind,
                            thickness = activeThicknessProvider()
                        )
                        onDraftChange(rect)
                        change.consume()
                    }
                }

                if (abortedByMultiTouch) {
                    onDraftChange(null)
                    return@awaitEachGesture
                }
                if (annotating) {
                    val committed = latestDraft
                    onDraftChange(null)
                    if (committed != null) {
                        val tool = activeToolProvider()
                        val kind = if (tool == ReaderTool.UNDERLINE) {
                            AnnotationKind.UNDERLINE
                        } else {
                            AnnotationKind.HIGHLIGHT
                        }
                        onCommitAnnotation(
                            committed,
                            kind,
                            activeShapeProvider(),
                            activeColorArgbProvider()
                        )
                    }
                } else {
                    hitTestAt(downPos)?.let(onTapAnnotation)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(pageHeightDp)
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            val drawW = (size.width - pagePaddingPx * 2f).coerceAtLeast(1f) * zoomProvider()
            val drawH = size.height
            val drawLeft = (size.width - drawW) / 2f + panXProvider()

            // Subtle drop shadow behind the page
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.42f),
                topLeft = Offset(drawLeft + 2f, 4f),
                size = Size(drawW, drawH),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // Paper placeholder backdrop while high-res bitmap renders
            drawRect(
                color = paperSurface,
                topLeft = Offset(drawLeft, 0f),
                size = Size(drawW, drawH)
            )

            val img = imageBitmap
            if (img != null) {
                drawImage(
                    image = img,
                    dstOffset = IntOffset(drawLeft.roundToInt(), 0),
                    dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                    colorFilter = pageColorFilter,
                    filterQuality = FilterQuality.Medium
                )
            }

            clipRect(
                left = drawLeft,
                top = 0f,
                right = drawLeft + drawW,
                bottom = drawH
            ) {
                for (i in annotations.indices) {
                    val ann = annotations[i]
                    drawPageAnnotation(
                        left = drawLeft + ann.left * drawW,
                        top = ann.top * drawH,
                        right = drawLeft + ann.right * drawW,
                        bottom = ann.bottom * drawH,
                        pageWidth = drawW,
                        kind = ann.kind,
                        shape = ann.shape,
                        colorArgb = ann.colorArgb,
                        paperTheme = paperTheme,
                        hasNote = ann.note.isNotBlank(),
                        isDraft = false
                    )
                }
                val preview = draftRect
                val tool = activeToolProvider()
                if (preview != null && tool != ReaderTool.READ) {
                    val draftKind = if (tool == ReaderTool.UNDERLINE) {
                        AnnotationKind.UNDERLINE
                    } else {
                        AnnotationKind.HIGHLIGHT
                    }
                    drawPageAnnotation(
                        left = drawLeft + preview.left * drawW,
                        top = preview.top * drawH,
                        right = drawLeft + preview.right * drawW,
                        bottom = preview.bottom * drawH,
                        pageWidth = drawW,
                        kind = draftKind,
                        shape = activeShapeProvider(),
                        colorArgb = activeColorArgbProvider(),
                        paperTheme = paperTheme,
                        hasNote = false,
                        isDraft = true
                    )
                }
            }
        }

        if (imageBitmap == null) {
            CircularProgressIndicator(
                color = accentColor,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
