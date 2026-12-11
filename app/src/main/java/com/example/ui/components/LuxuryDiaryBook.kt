package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.JournalEntry
import com.example.ui.theme.DisplaySerifFontFamily
import com.example.ui.theme.GoldFoilDeep
import com.example.ui.theme.GoldFoilLight
import com.example.ui.theme.GoldFoilMid
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFontChoice
import com.example.ui.theme.diaryProseTextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val DIARY_PAGE_CAPACITY_CHARS = 320

@Composable
fun LuxuryLeatherCoverStage(
    entryCount: Int,
    streakDays: Int,
    onOpenDiary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()

    var isOpening by remember { mutableStateOf(false) }
    val coverAngle by animateFloatAsState(
        targetValue = if (isOpening) -112f else 0f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "cover_hinge_angle"
    )
    val coverFade by animateFloatAsState(
        targetValue = if (isOpening) 0.12f else 1f,
        animationSpec = tween(durationMillis = 680),
        label = "cover_fade"
    )

    fun triggerOpen() {
        if (isOpening) return
        isOpening = true
        scope.launch {
            delay(540)
            onOpenDiary()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        diaryColors.subtleGlow.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "PRIVATE STUDIO EDITION",
                style = MaterialTheme.typography.labelSmall,
                color = diaryColors.goldAccent,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your leather-bound sanctuary",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 3D Diary Book Stack + Animated Leather Cover
            Box(
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .fillMaxWidth(0.84f)
                    .height(350.dp),
                contentAlignment = Alignment.Center
            ) {
                // Inner Paper Pages Base (visible as 3D page thickness on right & bottom + revealed when cover opens)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, top = 6.dp)
                        .shadow(22.dp, RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp, topStart = 6.dp, bottomStart = 6.dp))
                        .clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp, topStart = 6.dp, bottomStart = 6.dp))
                        .background(diaryColors.paperSheet)
                        .border(
                            1.dp,
                            diaryColors.cardBorder,
                            RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp, topStart = 6.dp, bottomStart = 6.dp)
                        )
                ) {
                    // Ruled paper hint inside when cover swings open
                    val ruleColor = diaryColors.paperRuleLine
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val edgeStripeX = size.width - 8.dp.toPx()
                        drawLine(
                            color = ruleColor,
                            start = Offset(edgeStripeX, 0f),
                            end = Offset(edgeStripeX, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                        var y = 44.dp.toPx()
                        while (y < size.height - 28.dp.toPx()) {
                            drawLine(
                                color = ruleColor.copy(alpha = 0.65f),
                                start = Offset(24.dp.toPx(), y),
                                end = Offset(size.width - 24.dp.toPx(), y),
                                strokeWidth = 1.dp.toPx()
                            )
                            y += 28.dp.toPx()
                        }
                    }
                }

                // Woven Silk Ribbon Bookmark peeking out at bottom
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = 34.dp, y = 18.dp)
                        .width(18.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(GoldFoilDeep, GoldFoilMid)
                            )
                        )
                )

                // Hinged 3D Leather Cover
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 8.dp, bottom = 6.dp)
                        .graphicsLayer {
                            cameraDistance = 16f * density
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            rotationY = coverAngle
                            alpha = coverFade
                        }
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 18.dp, bottomEnd = 18.dp)
                        )
                        .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 18.dp, bottomEnd = 18.dp))
                        .clickable { triggerOpen() }
                        .testTag("diary_3d_leather_cover")
                ) {
                    val leatherBase = diaryColors.leatherBase
                    val leatherHighlight = diaryColors.leatherHighlight

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Leather gradient cover
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(leatherHighlight, leatherBase, leatherBase),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height)
                            )
                        )

                        // Spine ribbed bands on the left
                        val spineW = 28.dp.toPx()
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.42f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.28f)
                                ),
                                startX = 0f,
                                endX = spineW
                            ),
                            size = Size(spineW, size.height)
                        )
                        listOf(0.18f, 0.36f, 0.64f, 0.82f).forEach { frac ->
                            val bandY = size.height * frac
                            drawLine(
                                color = GoldFoilMid.copy(alpha = 0.38f),
                                start = Offset(3.dp.toPx(), bandY),
                                end = Offset(spineW - 3.dp.toPx(), bandY),
                                strokeWidth = 2.dp.toPx()
                            )
                        }

                        // Subtle leather grain speckles
                        var gx = 38.dp.toPx()
                        while (gx < size.width - 14.dp.toPx()) {
                            var gy = 18.dp.toPx()
                            while (gy < size.height - 18.dp.toPx()) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.025f),
                                    radius = 1.dp.toPx(),
                                    center = Offset(gx + ((gy.toInt() % 7) - 3), gy)
                                )
                                gy += 14.dp.toPx()
                            }
                            gx += 14.dp.toPx()
                        }

                        // Stitched leather border
                        val pad = 16.dp.toPx()
                        drawRoundRect(
                            color = GoldFoilMid.copy(alpha = 0.48f),
                            topLeft = Offset(spineW + 10.dp.toPx(), pad),
                            size = Size(size.width - spineW - 26.dp.toPx(), size.height - pad * 2),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )

                        // Gold foil embossed center frame
                        val frameLeft = spineW + 26.dp.toPx()
                        val frameW = size.width - frameLeft - 26.dp.toPx()
                        val frameTop = size.height * 0.25f
                        val frameH = size.height * 0.34f
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(GoldFoilLight, GoldFoilMid, GoldFoilDeep)
                            ),
                            topLeft = Offset(frameLeft, frameTop),
                            size = Size(frameW, frameH),
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                    }

                    // Gold-foil embossed title & crest
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 40.dp, end = 24.dp, top = 40.dp, bottom = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "EST. 2026",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldFoilLight.copy(alpha = 0.72f),
                            letterSpacing = 2.5.sp
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = GoldFoilLight,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Farhan\nDiary",
                                style = TextStyle(
                                    fontFamily = DisplaySerifFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 31.sp,
                                    lineHeight = 36.sp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(GoldFoilLight, GoldFoilMid, GoldFoilLight)
                                    )
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "PERSONAL REFLECTIONS",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldFoilLight.copy(alpha = 0.75f),
                                letterSpacing = 1.6.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.28f),
                            modifier = Modifier.border(
                                1.dp,
                                GoldFoilMid.copy(alpha = 0.4f),
                                RoundedCornerShape(50)
                            )
                        ) {
                            Text(
                                text = "$entryCount pages • ${streakDays}d streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldFoilLight,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Gold leather clasp tab on right edge
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(24.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(GoldFoilDeep, GoldFoilMid)
                                )
                            )
                            .border(
                                1.dp,
                                GoldFoilLight.copy(alpha = 0.6f),
                                RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(GoldFoilLight)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // "Diary Khulun" / "Open Diary" Action Button
            Button(
                onClick = { triggerOpen() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = diaryColors.goldAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                modifier = Modifier
                    .shadow(10.dp, RoundedCornerShape(50), ambientColor = diaryColors.goldAccent)
                    .testTag("open_diary_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Diary Khulun • Open Diary",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
fun LuxuryPageFlipBook(
    entries: List<JournalEntry>,
    onPlayPageSound: () -> Unit,
    onSavePageEntry: (JournalEntry) -> Unit,
    onOpenFullDetail: (JournalEntry) -> Unit,
    onOpenCalendarHistory: () -> Unit,
    selectedPageIndex: Int,
    onPageIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current
    val fontChoice = LocalDiaryFontChoice.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()

    val safeEntries = entries
    val clampedIndex = selectedPageIndex.coerceIn(0, (safeEntries.size - 1).coerceAtLeast(0))
    val currentEntry = safeEntries.getOrNull(clampedIndex)

    var isWriteMode by remember { mutableStateOf(false) }
    var isAutoTurning by remember { mutableStateOf(false) }
    var draftTitle by remember(currentEntry?.id) { mutableStateOf(currentEntry?.title ?: "") }
    var draftBody by remember(currentEntry?.id) { mutableStateOf(currentEntry?.content ?: "") }
    var autoFlipBanner by remember { mutableStateOf<String?>(null) }

    val flipRotation = remember { Animatable(0f) }
    var flipPivotRight by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val proseStyle = diaryProseTextStyle(fontChoice)
    val charCount = if (isWriteMode) draftBody.length else (currentEntry?.content?.length ?: 0)
    val fillFraction = (charCount.toFloat() / DIARY_PAGE_CAPACITY_CHARS.toFloat()).coerceIn(0f, 1f)
    val fillPercent = (fillFraction * 100).toInt()

    fun animateFlipTo(targetIdx: Int, forward: Boolean) {
        if (targetIdx < 0 || targetIdx >= safeEntries.size || targetIdx == clampedIndex) return
        scope.launch {
            onPlayPageSound()
            flipPivotRight = !forward
            flipRotation.animateTo(
                targetValue = if (forward) -86f else 86f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
            onPageIndexChange(targetIdx)
            flipRotation.snapTo(if (forward) 72f else -72f)
            flipRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    fun triggerAutoPageTurnForFullPage() {
        if (isAutoTurning) return
        isAutoTurning = true
        val overflowText = if (draftBody.length > DIARY_PAGE_CAPACITY_CHARS) {
            draftBody.substring(DIARY_PAGE_CAPACITY_CHARS).trimStart()
        } else {
            ""
        }
        val filledBody = draftBody.take(DIARY_PAGE_CAPACITY_CHARS).trimEnd()
        val entryToSave = if (currentEntry != null) {
            currentEntry.copy(
                title = draftTitle.trim().ifBlank { currentEntry.title },
                content = filledBody
            )
        } else {
            JournalEntry(
                title = draftTitle.trim().ifBlank { "Diary Page" },
                content = filledBody,
                timestamp = System.currentTimeMillis(),
                mood = "Reflective",
                tagsCsv = "Reflective,Journal",
                harmonyScore = 85
            )
        }
        onSavePageEntry(entryToSave)

        // Create a fresh new page and turn 3D page smoothly to it!
        val freshPage = JournalEntry(
            title = "Continued Reflection",
            content = overflowText,
            timestamp = System.currentTimeMillis(),
            mood = entryToSave.mood,
            tagsCsv = entryToSave.tagsCsv,
            harmonyScore = 84
        )
        draftTitle = freshPage.title
        draftBody = freshPage.content
        scope.launch {
            onPlayPageSound()
            flipPivotRight = false
            flipRotation.animateTo(-88f, tween(240, easing = FastOutSlowInEasing))
            onSavePageEntry(freshPage)
            onPageIndexChange(0)
            autoFlipBanner = "Page reached 100% capacity — turned to a fresh page"
            flipRotation.snapTo(72f)
            flipRotation.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
            )
            isAutoTurning = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Capacity & Mode Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (safeEntries.isEmpty()) "Fresh Page" else "Page ${clampedIndex + 1} of ${safeEntries.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = diaryColors.goldAccent
                )
                Text(
                    text = "• $fillPercent% full",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (fillPercent >= 95) diaryColors.roseAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenCalendarHistory)
                        .testTag("book_calendar_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Entry calendar history",
                            tint = diaryColors.cyanAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "History",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isWriteMode) diaryColors.goldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (isWriteMode) diaryColors.goldAccent else diaryColors.cardBorder,
                            RoundedCornerShape(50)
                        )
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            if (isWriteMode && currentEntry != null) {
                                onSavePageEntry(
                                    currentEntry.copy(
                                        title = draftTitle.trim().ifBlank { currentEntry.title },
                                        content = draftBody
                                    )
                                )
                            }
                            isWriteMode = !isWriteMode
                        }
                        .testTag("book_write_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isWriteMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = diaryColors.goldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isWriteMode) "Done" else "Write",
                            style = MaterialTheme.typography.labelSmall,
                            color = diaryColors.goldAccent
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { fillFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50)),
            color = if (fillPercent >= 95) diaryColors.roseAccent else diaryColors.goldAccent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
        )

        AnimatedVisibility(
            visible = autoFlipBanner != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LaunchedEffect(autoFlipBanner) {
                delay(2800)
                autoFlipBanner = null
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = diaryColors.goldAccent.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = autoFlipBanner.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = diaryColors.goldAccent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // 3D Textured Paper Page
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 390.dp, max = 460.dp)
                .graphicsLayer {
                    cameraDistance = 16f * density
                    transformOrigin = if (flipPivotRight) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)
                    rotationY = flipRotation.value
                }
                .shadow(14.dp, RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp, topStart = 6.dp, bottomStart = 6.dp))
                .clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp, topStart = 6.dp, bottomStart = 6.dp))
                .background(diaryColors.paperSheet)
                .border(
                    1.dp,
                    diaryColors.cardBorder,
                    RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp, topStart = 6.dp, bottomStart = 6.dp)
                )
                .pointerInput(clampedIndex, safeEntries.size, isWriteMode) {
                    if (!isWriteMode) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccum = 0f },
                            onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                            onDragEnd = {
                                if (dragAccum < -70f && clampedIndex < safeEntries.lastIndex) {
                                    animateFlipTo(clampedIndex + 1, forward = true)
                                } else if (dragAccum > 70f && clampedIndex > 0) {
                                    animateFlipTo(clampedIndex - 1, forward = false)
                                }
                            }
                        )
                    }
                }
                .testTag("luxury_diary_page")
        ) {
            val ruleColor = diaryColors.paperRuleLine
            val goldColor = diaryColors.goldAccent
            val shadowColor = Color.Black.copy(alpha = if (diaryColors.isDark) 0.35f else 0.12f)

            // Procedural Ruled Paper + Spine Gutter + Bottom-Right Page Curl
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Binding gutter shadow on left
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(shadowColor, Color.Transparent),
                        startX = 0f,
                        endX = 22.dp.toPx()
                    ),
                    size = Size(22.dp.toPx(), size.height)
                )

                // Subtle vertical margin line
                val marginX = 36.dp.toPx()
                drawLine(
                    color = goldColor.copy(alpha = 0.22f),
                    start = Offset(marginX, 18.dp.toPx()),
                    end = Offset(marginX, size.height - 20.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )

                // Ruled horizontal lines
                var y = 84.dp.toPx()
                while (y < size.height - 34.dp.toPx()) {
                    drawLine(
                        color = ruleColor.copy(alpha = 0.7f),
                        start = Offset(18.dp.toPx(), y),
                        end = Offset(size.width - 18.dp.toPx(), y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += 29.dp.toPx()
                }

                // Bottom-Right Page Curl (Dog-ear fold)
                val curlSize = 36.dp.toPx()
                val curlUnderPath = Path().apply {
                    moveTo(size.width - curlSize, size.height)
                    lineTo(size.width, size.height - curlSize)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(
                    path = curlUnderPath,
                    color = shadowColor.copy(alpha = 0.28f)
                )
                val curlFlapPath = Path().apply {
                    moveTo(size.width - curlSize, size.height)
                    lineTo(size.width - curlSize + 4.dp.toPx(), size.height - curlSize + 4.dp.toPx())
                    lineTo(size.width, size.height - curlSize)
                    close()
                }
                drawPath(
                    path = curlFlapPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            goldColor.copy(alpha = 0.28f),
                            ruleColor
                        ),
                        start = Offset(size.width - curlSize, size.height - curlSize),
                        end = Offset(size.width, size.height)
                    )
                )
            }

            // Page Content
            if (currentEntry == null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Your leather diary is ready for its first page.",
                        style = proseStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 44.dp, end = 22.dp, top = 20.dp, bottom = 36.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
                                .format(Date(currentEntry.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = moodAccentColor(currentEntry.mood).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = currentEntry.mood,
                                style = MaterialTheme.typography.labelSmall,
                                color = moodAccentColor(currentEntry.mood),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (isWriteMode) {
                        BasicTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it },
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(diaryColors.goldAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("book_page_title_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        BasicTextField(
                            value = draftBody,
                            onValueChange = { updated ->
                                draftBody = updated
                                if (updated.length >= DIARY_PAGE_CAPACITY_CHARS) {
                                    triggerAutoPageTurnForFullPage()
                                }
                            },
                            textStyle = proseStyle.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(diaryColors.goldAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 210.dp)
                                .testTag("book_page_body_input")
                        )
                    } else {
                        Text(
                            text = currentEntry.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = proseStyle.fontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.clickable { onOpenFullDetail(currentEntry) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (!currentEntry.imageUri.isNullOrBlank()) {
                            JournalThumbnail(
                                imageUri = currentEntry.imageUri,
                                contentDescription = currentEntry.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(115.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenFullDetail(currentEntry) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Text(
                            text = formatRichDiaryText(currentEntry.content),
                            style = proseStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.clickable { onOpenFullDetail(currentEntry) }
                        )

                        if (!currentEntry.locationTag.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Place,
                                    contentDescription = null,
                                    tint = diaryColors.cyanAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = currentEntry.locationTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = diaryColors.cyanAccent
                                )
                            }
                        }
                    }
                }
            }

            // Invisible tactile tap target on the bottom-right page curl
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(56.dp)
                    .clickable(enabled = clampedIndex < safeEntries.lastIndex) {
                        animateFlipTo(clampedIndex + 1, forward = true)
                    }
                    .testTag("page_curl_tap")
            )
        }

        // Previous Page / Next Page Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { animateFlipTo(clampedIndex - 1, forward = false) },
                enabled = clampedIndex > 0,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("previous_page_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Previous Page")
            }

            if (currentEntry != null) {
                Text(
                    text = "Tap entry to expand",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable { onOpenFullDetail(currentEntry) }
                )
            }

            Button(
                onClick = { animateFlipTo(clampedIndex + 1, forward = true) },
                enabled = clampedIndex < safeEntries.lastIndex,
                colors = ButtonDefaults.buttonColors(
                    containerColor = diaryColors.goldAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("next_page_button")
            ) {
                Text("Next Page")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
