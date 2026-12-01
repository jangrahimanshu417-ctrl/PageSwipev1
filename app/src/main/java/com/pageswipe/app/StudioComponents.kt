package com.pageswipe.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.window.layout.FoldingFeature
import coil.compose.SubcomposeAsyncImage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun NightSkyBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier.background(Color.Black)) {
        val columns = maxOf(1, (size.width / 72.dp.toPx()).toInt())
        val rows = maxOf(1, (size.height / 92.dp.toPx()).toInt())
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val seed = row * 31 + column * 17
                val x = (column + 0.15f + (seed % 7) * 0.1f) * size.width / columns
                val y = (row + 0.18f + (seed % 5) * 0.13f) * size.height / rows
                drawCircle(Color(0xFFD8E6FF).copy(alpha = 0.25f + (seed % 3) * 0.12f),
                    radius = (0.7f + (seed % 3) * 0.2f).dp.toPx(), center = Offset(x, y))
            }
        }
    }
}

@Composable
fun AdaptiveStudio(fold: FoldingFeature?, left: @Composable () -> Unit, right: @Composable () -> Unit) {
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 16.dp).onGloballyPositioned { origin = it.positionInWindow() }) {
        val contentWidth = with(density) { maxWidth.toPx() }
        val contentHeight = with(density) { maxHeight.toPx() }
        val vertical = fold?.takeIf { it.orientation == FoldingFeature.Orientation.VERTICAL &&
            it.bounds.left > origin.x && it.bounds.right < origin.x + contentWidth }
        val horizontal = fold?.takeIf { it.orientation == FoldingFeature.Orientation.HORIZONTAL &&
            it.bounds.top > origin.y && it.bounds.bottom < origin.y + contentHeight }
        if (horizontal != null) {
            val top = with(density) { (horizontal.bounds.top - origin.y).toDp() }.coerceIn(0.dp, maxHeight)
            val bottom = with(density) { (horizontal.bounds.bottom - origin.y).toDp() }.coerceIn(top, maxHeight)
            Column {
                Box(Modifier.fillMaxWidth().height(top).verticalScroll(rememberScrollState()).padding(8.dp)) { left() }
                Spacer(Modifier.height(bottom - top))
                Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(8.dp)) { right() }
            }
        } else if (maxWidth >= 600.dp || vertical != null) {
            val leftWidth = if (vertical != null) with(density) { (vertical.bounds.left - origin.x).toDp() }.coerceIn(0.dp, maxWidth)
                else (maxWidth * 0.32f).coerceAtLeast(220.dp)
            val gap = if (vertical != null) with(density) { vertical.bounds.width().toDp() } else 20.dp
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(leftWidth).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) { left() }
                Spacer(Modifier.width(gap))
                Box(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) { right() }
            }
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            left()
            right()
        }
    }
}

@Composable
fun StudioPanel(title: String, paper: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        color = if (paper) colors.primaryContainer else colors.surface,
        tonalElevation = 2.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
fun FallbackSpine(book: BookVolume, modifier: Modifier = Modifier) {
    val binding = when (book.style) {
        BookThemeStyle.FICTION_MAGIC -> Color(0xFF244C3B)
        BookThemeStyle.THRILLERS_TWISTS -> Color(0xFF4B354F)
        BookThemeStyle.EMOTIONAL_HISTORICAL -> Color(0xFF753D35)
        BookThemeStyle.LEADERSHIP_MIND -> Color(0xFF635239)
        BookThemeStyle.SCIFI_BIG_IDEAS -> Color(0xFF304B60)
        BookThemeStyle.FICTION -> Color(0xFF584440)
        BookThemeStyle.SELF_HELP -> Color(0xFF456157)
        BookThemeStyle.PSYCHOLOGY -> Color(0xFF4B506F)
        BookThemeStyle.MENTALISM -> Color(0xFF493554)
    }
    Box(modifier.background(Brush.horizontalGradient(listOf(Color.Black, binding, binding))).padding(14.dp)) {
        Column(
            Modifier.fillMaxSize().border(1.dp, Color(0xFFC6A568), RoundedCornerShape(2.dp)).padding(12.dp),
            verticalArrangement = Arrangement.SpaceAround, horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("PAGESWIPE", color = Color(0xFFD7BF8A), fontSize = 9.sp)
            Text(book.title, color = Color(0xFFE0CD9B), fontFamily = FontFamily.Serif, fontSize = 20.sp, textAlign = TextAlign.Center, maxLines = 5)
            Canvas(Modifier.size(36.dp)) {
                val foil = Color(0xFFC6A568)
                drawCircle(foil, style = Stroke(1.dp.toPx()))
                drawLine(foil, Offset(size.width / 2, 3f), Offset(size.width / 2, size.height - 3f), 1.dp.toPx())
                drawLine(foil, Offset(3f, size.height / 2), Offset(size.width - 3f, size.height / 2), 1.dp.toPx())
            }
            Text(book.author, color = Color(0xFFD7BF8A), fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 3)
        }
    }
}

@Composable
fun BookCover(book: BookVolume, modifier: Modifier = Modifier) {
    Box(modifier.width(160.dp).height(218.dp)) {
        Box(Modifier.fillMaxSize().offset(x = 7.dp, y = 3.dp)
            .background(Brush.horizontalGradient(listOf(Color(0xFFDED2B9), Color(0xFFAC9976))), RoundedCornerShape(5.dp)))
        val coverModifier = Modifier.fillMaxSize().graphicsLayer { rotationY = -10f; cameraDistance = 14 * density; shadowElevation = 10.dp.toPx() }
        SubcomposeAsyncImage(
            model = book.coverUrl, contentDescription = "${book.title}, ${book.author}", modifier = coverModifier,
            contentScale = ContentScale.Crop,
            loading = { FallbackSpine(book, Modifier.fillMaxSize()) },
            error = { FallbackSpine(book, Modifier.fillMaxSize()) }
        )
    }
}

@Composable
fun BookSwipe3DDeckCard(book: BookVolume, match: Int?, reason: String?, onWant: () -> Unit, onPass: () -> Unit) {
    val offset = remember(book.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var width by remember { mutableFloatStateOf(1f) }
    var flying by remember(book.id) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(340.dp).padding(6.dp).graphicsLayer { rotationZ = 2f; scaleX = .97f }
            .background(if (colors.background == Color.Black) Color.Black else colors.primary.copy(alpha = .15f), RoundedCornerShape(16.dp)))
        Surface(
            modifier = Modifier.fillMaxWidth().onGloballyPositioned { width = it.size.width.toFloat() }
                .graphicsLayer {
                    translationX = offset.value
                    rotationY = (offset.value / width * 20).coerceIn(-20f, 20f)
                    rotationZ = (offset.value / width * 10).coerceIn(-10f, 10f)
                    cameraDistance = 14 * density
                }.pointerInput(book.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (!flying) scope.launch {
                                if (kotlin.math.abs(offset.value) > width * .28f) {
                                    flying = true
                                    val want = offset.value > 0
                                    offset.animateTo(if (want) width * 1.4f else -width * 1.4f, tween(220))
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (want) onWant() else onPass()
                                } else offset.animateTo(0f, spring())
                            }
                        },
                        onDragCancel = { scope.launch { if (!flying) offset.animateTo(0f, spring()) } },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            if (!flying) scope.launch { offset.snapTo(offset.value + amount) }
                        }
                    )
                }, shape = RoundedCornerShape(16.dp), tonalElevation = 3.dp
        ) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (match != null) Text("$match% match", color = colors.primary, style = MaterialTheme.typography.labelLarge)
                if (kotlin.math.abs(offset.value) > width * .08f) Text(
                    if (offset.value > 0) "WANT TO READ" else "NOT INTERESTED",
                    color = colors.primary, style = MaterialTheme.typography.labelLarge
                )
                BookCover(book)
                Text(book.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(book.author, style = MaterialTheme.typography.bodyMedium)
                Text("${book.pages?.let { "$it pages" } ?: "Pages unavailable"} / ${book.pacing?.label ?: "Pace unknown"}", style = MaterialTheme.typography.bodySmall)
                if (reason != null) Text(reason, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun RadarChart(baseline: ReadingDna, live: ReadingDna) {
    val accent = MaterialTheme.colorScheme.primary
    val gray = MaterialTheme.colorScheme.onSurface.copy(alpha = .35f)
    Canvas(Modifier.fillMaxWidth().height(230.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = minOf(size.width, size.height) * .42f
        fun point(index: Int, fraction: Float): Offset {
            val angle = -PI / 2 + index * 2 * PI / 5
            return center + Offset((cos(angle) * radius * fraction).toFloat(), (sin(angle) * radius * fraction).toFloat())
        }
        fun polygon(values: List<Double>): Path = Path().apply {
            values.forEachIndexed { index, value ->
                val p = point(index, value.toFloat() / 100)
                if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        for (level in 1..4) drawPath(polygon(List(5) { level * 25.0 }), gray.copy(alpha = .3f), style = Stroke(1.dp.toPx()))
        repeat(5) { drawLine(gray, center, point(it, 1f), 1.dp.toPx()) }
        drawPath(polygon(baseline.values()), gray.copy(alpha = .14f))
        drawPath(polygon(baseline.values()), gray, style = Stroke(2.dp.toPx()))
        drawPath(polygon(live.values()), accent.copy(alpha = .2f))
        drawPath(polygon(live.values()), accent, style = Stroke(2.dp.toPx()))
    }
}

@Composable
fun VinylStage(playing: Boolean) {
    val transition = rememberInfiniteTransition(label = "turntable")
    val rotation by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "vinyl")
    val accent = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(110.dp).graphicsLayer { rotationZ = if (playing) rotation else 0f }) {
        drawCircle(Color(0xFF171512))
        for (ring in 2..12) drawCircle(Color(0xFF39332A), radius = size.minDimension * ring / 26, style = Stroke(1.dp.toPx()))
        drawCircle(accent, radius = size.minDimension * .12f)
        drawCircle(Color.Black, radius = 3.dp.toPx())
        drawLine(accent, center, center + Offset(size.width * .35f, 0f), 1.dp.toPx())
    }
}
