package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiLoadState
import com.example.ai.EntryReflectionData
import com.example.data.JournalEntry
import com.example.ui.components.AVAILABLE_MOODS
import com.example.ui.components.DIARY_PAGE_CAPACITY_CHARS
import com.example.ui.components.JournalThumbnail
import com.example.ui.components.moodAccentColor
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFontChoice
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.diaryProseFontFamily
import com.example.ui.theme.diaryProseTextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

private val COMPANION_PROMPTS = listOf(
    "What quiet moment brought you clarity or peace today?",
    "What is one small detail you noticed today that others might have rushed past?",
    "What felt heavy earlier this week, and how does it look from here?",
    "Describe a moment today when you felt genuinely creative or grateful.",
    "What intention would make tomorrow feel calm and unhurried?"
)

private val PRESET_TAGS = listOf("Reflective", "Calm", "Nature", "Peaceful", "Creative", "Grateful", "Productive", "Mindfulness")
private val PRESET_LOCATIONS = listOf("Study Desk", "Balcony", "Lakeside Walk", "Home Studio", "Morning Trail", "Quiet Cafe")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewEntryScreen(
    existingEntry: JournalEntry?,
    allEntries: List<JournalEntry>,
    initialPrompt: String?,
    reflectionState: AiLoadState<EntryReflectionData>,
    onClearInitialPrompt: () -> Unit,
    onRequestAiReflection: (title: String, body: String, mood: String, tags: List<String>, excludeId: Long?) -> Unit,
    onSaveEntry: (JournalEntry) -> Unit,
    onCancel: (() -> Unit)? = null,
    onOpenRelatedEntry: (JournalEntry) -> Unit = {},
    onPlayPageSound: () -> Unit = {},
    onAutoTurnSavePage: ((JournalEntry) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val diaryColors = LocalDiaryColors.current

    var title by remember(existingEntry?.id) { mutableStateOf(existingEntry?.title ?: "") }
    var body by remember(existingEntry?.id) { mutableStateOf(existingEntry?.content ?: "") }
    var selectedMood by remember(existingEntry?.id) { mutableStateOf(existingEntry?.mood ?: "Reflective") }
    val selectedTags = remember(existingEntry?.id) {
        mutableStateListOf<String>().apply {
            addAll(existingEntry?.tags?.ifEmpty { listOf("Reflective") } ?: listOf("Reflective"))
        }
    }
    var attachedImageUri by remember(existingEntry?.id) { mutableStateOf(existingEntry?.imageUri) }
    var locationTag by remember(existingEntry?.id) { mutableStateOf(existingEntry?.locationTag ?: "") }
    var hasVoiceNote by remember(existingEntry?.id) { mutableStateOf(existingEntry?.hasVoiceNote ?: false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceSeconds by remember(existingEntry?.id) { mutableIntStateOf(existingEntry?.voiceDurationSec ?: 0) }
    var harmonyScore by remember(existingEntry?.id) { mutableIntStateOf(existingEntry?.harmonyScore ?: 82) }
    var savedAiReflection by remember(existingEntry?.id) { mutableStateOf(existingEntry?.aiReflection) }
    var connectedIds by remember(existingEntry?.id) { mutableStateOf(existingEntry?.connectedIds ?: emptyList()) }

    var promptIndex by remember { mutableIntStateOf(0) }
    var showCompanion by remember { mutableStateOf(true) }
    var activePromptText by remember { mutableStateOf(initialPrompt ?: COMPANION_PROMPTS[0]) }

    var showCustomTagDialog by remember { mutableStateOf(false) }
    var customTagInput by remember { mutableStateOf("") }
    var showLocationDialog by remember { mutableStateOf(false) }
    var customLocationInput by remember { mutableStateOf(locationTag) }

    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            activePromptText = initialPrompt
            showCompanion = true
            onClearInitialPrompt()
        }
    }

    LaunchedEffect(isRecordingVoice) {
        while (isRecordingVoice) {
            delay(1000L)
            voiceSeconds++
        }
    }

    LaunchedEffect(reflectionState) {
        if (reflectionState is AiLoadState.Success) {
            val data = reflectionState.data
            savedAiReflection = data.reflection
            harmonyScore = data.harmonyScore
            connectedIds = data.relatedEntryIds
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Temporary URI permission still works for current session
                }
                attachedImageUri = uri.toString()
            }
        }
    )

    val dateTimeHeader = remember(existingEntry?.timestamp) {
        val ts = existingEntry?.timestamp ?: System.currentTimeMillis()
        SimpleDateFormat("EEEE, MMM d • h:mm a", Locale.getDefault()).format(Date(ts))
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("new_entry_list"),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onCancel != null) {
                            IconButton(
                                onClick = onCancel,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        }
                        Column {
                            Text(
                                text = dateTimeHeader.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = diaryColors.goldAccent
                            )
                            Text(
                                text = if (existingEntry == null) "New Reflection" else "Edit Reflection",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    IconButton(
                        onClick = { showCompanion = !showCompanion },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(diaryColors.goldAccent.copy(alpha = if (showCompanion) 0.2f else 0.08f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = "Toggle Writing Companion",
                            tint = diaryColors.goldAccent
                        )
                    }
                }
            }

            // Writing Companion Prompt Helper
            item {
                AnimatedVisibility(visible = showCompanion) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, diaryColors.goldAccent.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        color = diaryColors.goldAccent.copy(alpha = 0.09f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Writing Companion",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = diaryColors.goldAccent
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            promptIndex = (promptIndex + 1) % COMPANION_PROMPTS.size
                                            activePromptText = COMPANION_PROMPTS[promptIndex]
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Next prompt",
                                            tint = diaryColors.goldAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { showCompanion = false },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Hide Writing Companion",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = activePromptText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = SerifFontFamily,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    body = if (body.isBlank()) "$activePromptText\n\n" else "$body\n\n$activePromptText\n"
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Insert prompt into page", color = diaryColors.goldAccent)
                            }
                        }
                    }
                }
            }

            // Title Field
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = {
                        Text(
                            "Give this reflection a title...",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = diaryColors.goldAccent,
                        unfocusedBorderColor = diaryColors.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("entry_title_input")
                )
            }

            // Mood & Tag Pills
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Mood",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AVAILABLE_MOODS.forEach { mood ->
                            val accent = moodAccentColor(mood)
                            FilterChip(
                                selected = selectedMood == mood,
                                onClick = { selectedMood = mood },
                                label = { Text(mood) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = accent
                                )
                            )
                        }
                    }

                    Text(
                        text = "Tags",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (PRESET_TAGS + selectedTags).distinct().forEach { tag ->
                            val active = tag in selectedTags
                            FilterChip(
                                selected = active,
                                onClick = {
                                    if (active && selectedTags.size > 1) selectedTags.remove(tag)
                                    else if (!active) selectedTags.add(tag)
                                },
                                label = { Text("#$tag") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = diaryColors.indigoAccent.copy(alpha = 0.2f),
                                    selectedLabelColor = diaryColors.indigoAccent
                                )
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showCustomTagDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Tag", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Writing Editor + Formatting/Media Toolbar
            item {
                val fontChoice = LocalDiaryFontChoice.current
                val proseStyle = diaryProseTextStyle(fontChoice)
                val density = LocalDensity.current.density
                val scope = rememberCoroutineScope()
                val editorFlipAngle = remember { Animatable(0f) }
                var pageNumber by remember { mutableIntStateOf(1) }
                var isAutoTurning by remember { mutableStateOf(false) }
                val fillFraction = (body.length.toFloat() / DIARY_PAGE_CAPACITY_CHARS.toFloat()).coerceIn(0f, 1f)
                val fillPct = (fillFraction * 100).toInt()

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            cameraDistance = 16f * density
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            rotationY = editorFlipAngle.value
                        }
                        .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = diaryColors.paperSheet
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sheet $pageNumber • $fillPct% full",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fillPct >= 95) diaryColors.roseAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = fontChoice.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = diaryColors.goldAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { fillFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (fillPct >= 95) diaryColors.roseAccent else diaryColors.goldAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Formatting & Media Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ToolbarChipButton(
                                icon = Icons.Rounded.FormatBold,
                                contentDesc = "Insert bold text",
                                onClick = {
                                    body = if (body.isBlank()) "**bold thought**" else "$body **bold**"
                                }
                            )
                            ToolbarChipButton(
                                icon = Icons.Rounded.FormatItalic,
                                contentDesc = "Insert italic text",
                                onClick = {
                                    body = if (body.isBlank()) "*italic note*" else "$body *italic*"
                                }
                            )
                            ToolbarChipButton(
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDesc = "Insert bullet list item",
                                onClick = {
                                    body = if (body.isBlank()) "- " else "$body\n- "
                                }
                            )
                            ToolbarChipButton(
                                icon = Icons.Rounded.Image,
                                contentDesc = "Attach photo",
                                isActive = !attachedImageUri.isNullOrBlank(),
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                            ToolbarChipButton(
                                icon = Icons.Rounded.GraphicEq,
                                contentDesc = "Toggle voice note",
                                isActive = hasVoiceNote || isRecordingVoice,
                                onClick = {
                                    if (!hasVoiceNote && !isRecordingVoice) {
                                        hasVoiceNote = true
                                        isRecordingVoice = true
                                        if (voiceSeconds == 0) voiceSeconds = 1
                                    } else if (isRecordingVoice) {
                                        isRecordingVoice = false
                                    } else {
                                        hasVoiceNote = false
                                        voiceSeconds = 0
                                    }
                                }
                            )
                            ToolbarChipButton(
                                icon = Icons.Rounded.Place,
                                contentDesc = "Add location tag",
                                isActive = locationTag.isNotBlank(),
                                onClick = {
                                    customLocationInput = locationTag
                                    showLocationDialog = true
                                }
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            // AI Reflection Button
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = diaryColors.goldAccent.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .border(1.dp, diaryColors.goldAccent.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        onRequestAiReflection(
                                            title,
                                            body,
                                            selectedMood,
                                            selectedTags.toList(),
                                            existingEntry?.id
                                        )
                                    }
                                    .testTag("ai_reflection_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = diaryColors.goldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "AI Reflection",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = diaryColors.goldAccent
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = body,
                            onValueChange = { updated ->
                                if (!isAutoTurning && existingEntry == null && onAutoTurnSavePage != null && updated.length >= DIARY_PAGE_CAPACITY_CHARS) {
                                    isAutoTurning = true
                                    val filledEntry = JournalEntry(
                                        id = 0L,
                                        title = title.trim().ifBlank { "Reflection (Page $pageNumber)" },
                                        content = updated.take(DIARY_PAGE_CAPACITY_CHARS).trimEnd(),
                                        timestamp = System.currentTimeMillis(),
                                        mood = selectedMood,
                                        tagsCsv = selectedTags.distinct().joinToString(","),
                                        imageUri = attachedImageUri,
                                        locationTag = locationTag.trim().takeIf { it.isNotBlank() },
                                        hasVoiceNote = hasVoiceNote,
                                        voiceDurationSec = if (hasVoiceNote) voiceSeconds.coerceAtLeast(1) else 0,
                                        harmonyScore = harmonyScore,
                                        aiReflection = savedAiReflection,
                                        connectedIdsCsv = connectedIds.joinToString(",")
                                    )
                                    val overflow = updated.substring(DIARY_PAGE_CAPACITY_CHARS).trimStart()
                                    body = overflow
                                    attachedImageUri = null
                                    scope.launch {
                                        onPlayPageSound()
                                        editorFlipAngle.animateTo(-84f, tween(210, easing = FastOutSlowInEasing))
                                        onAutoTurnSavePage(filledEntry)
                                        pageNumber++
                                        editorFlipAngle.snapTo(68f)
                                        editorFlipAngle.animateTo(
                                            0f,
                                            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                                        )
                                        isAutoTurning = false
                                    }
                                } else if (!isAutoTurning) {
                                    body = updated
                                }
                            },
                            placeholder = {
                                Text(
                                    "Pour your thoughts here... Reaching 100% turns smoothly to a fresh page.",
                                    style = proseStyle
                                )
                            },
                            textStyle = proseStyle.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 170.dp)
                                .testTag("entry_body_input")
                        )

                        // Attached Media Previews
                        if (!attachedImageUri.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(modifier = Modifier.fillMaxWidth()) {
                                JournalThumbnail(
                                    imageUri = attachedImageUri,
                                    contentDescription = "Attached journal photo",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                IconButton(
                                    onClick = { attachedImageUri = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.6f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove image",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (hasVoiceNote) {
                            Spacer(modifier = Modifier.height(10.dp))
                            VoiceWaveformBanner(
                                isRecording = isRecordingVoice,
                                durationSec = voiceSeconds,
                                onToggleRecording = { isRecordingVoice = !isRecordingVoice },
                                onRemove = {
                                    isRecordingVoice = false
                                    hasVoiceNote = false
                                    voiceSeconds = 0
                                }
                            )
                        }

                        if (locationTag.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = diaryColors.cyanAccent.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Place,
                                        contentDescription = null,
                                        tint = diaryColors.cyanAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = locationTag,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = diaryColors.cyanAccent
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove location",
                                        tint = diaryColors.cyanAccent,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { locationTag = "" }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Reflection & Connection ("Neural Resonance") Panel
            item {
                AiReflectionPanel(
                    reflectionState = reflectionState,
                    savedReflection = savedAiReflection,
                    allEntries = allEntries,
                    connectedIds = connectedIds,
                    onApplyMood = { mood -> selectedMood = mood },
                    onAddTag = { tag -> if (tag !in selectedTags) selectedTags.add(tag) },
                    onOpenRelatedEntry = onOpenRelatedEntry
                )
            }

            // Save Button
            item {
                Button(
                    onClick = {
                        val finalEntry = JournalEntry(
                            id = existingEntry?.id ?: 0L,
                            title = title.trim().ifBlank { "Evening Reflection" },
                            content = body.trim().ifBlank { "Quietly checking in with myself today." },
                            timestamp = existingEntry?.timestamp ?: System.currentTimeMillis(),
                            mood = selectedMood,
                            tagsCsv = selectedTags.distinct().joinToString(","),
                            imageUri = attachedImageUri,
                            locationTag = locationTag.trim().takeIf { it.isNotBlank() },
                            hasVoiceNote = hasVoiceNote,
                            voiceDurationSec = if (hasVoiceNote) voiceSeconds.coerceAtLeast(1) else 0,
                            harmonyScore = harmonyScore,
                            aiReflection = savedAiReflection,
                            connectedIdsCsv = connectedIds.joinToString(",")
                        )
                        onSaveEntry(finalEntry)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = diaryColors.goldAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_journal_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (existingEntry == null) "Save to My Journal" else "Update Reflection",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    if (showCustomTagDialog) {
        AlertDialog(
            onDismissRequest = { showCustomTagDialog = false },
            title = { Text("Add Custom Tag") },
            text = {
                OutlinedTextField(
                    value = customTagInput,
                    onValueChange = { customTagInput = it },
                    placeholder = { Text("e.g. Gratitude, Travel, Poetry") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val clean = customTagInput.trim().removePrefix("#").replace(" ", "")
                    if (clean.isNotBlank() && clean !in selectedTags) {
                        selectedTags.add(clean)
                    }
                    customTagInput = ""
                    showCustomTagDialog = false
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTagDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showLocationDialog) {
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = { Text("Set Location Tag") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customLocationInput,
                        onValueChange = { customLocationInput = it },
                        placeholder = { Text("Study Desk, Garden, Cafe...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PRESET_LOCATIONS.forEach { preset ->
                            FilterChip(
                                selected = customLocationInput == preset,
                                onClick = { customLocationInput = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    locationTag = customLocationInput.trim()
                    showLocationDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ToolbarChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isActive) diaryColors.indigoAccent.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (isActive) diaryColors.indigoAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun VoiceWaveformBanner(
    isRecording: Boolean,
    durationSec: Int,
    onToggleRecording: () -> Unit,
    onRemove: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val transition = rememberInfiniteTransition(label = "voice_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = diaryColors.indigoAccent.copy(alpha = 0.12f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, diaryColors.indigoAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = diaryColors.goldAccent
            )
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
            ) {
                val barCount = 24
                val step = size.width / barCount
                val barW = (step * 0.5f).coerceAtLeast(2.dp.toPx())
                for (i in 0 until barCount) {
                    val amp = if (isRecording) {
                        0.3f + 0.7f * abs(sin(phase + i * 0.45f))
                    } else {
                        0.25f + 0.55f * abs(sin(i * 0.65f))
                    }
                    val h = size.height * amp
                    drawRoundRect(
                        color = if (isRecording) diaryColors.goldAccent else diaryColors.indigoAccent,
                        topLeft = Offset(i * step, (size.height - h) / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
            Text(
                text = if (isRecording) "Rec ${durationSec}s" else "${durationSec}s",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(
                onClick = onToggleRecording,
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) {
                Text(if (isRecording) "Pause" else "Resume", color = diaryColors.goldAccent)
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Delete voice note", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiReflectionPanel(
    reflectionState: AiLoadState<EntryReflectionData>,
    savedReflection: String?,
    allEntries: List<JournalEntry>,
    connectedIds: List<Long>,
    onApplyMood: (String) -> Unit,
    onAddTag: (String) -> Unit,
    onOpenRelatedEntry: (JournalEntry) -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val relatedEntries = remember(connectedIds, allEntries) {
        allEntries.filter { it.id in connectedIds }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Brush.linearGradient(
                    colors = listOf(
                        diaryColors.indigoAccent.copy(alpha = 0.45f),
                        diaryColors.cyanAccent.copy(alpha = 0.4f)
                    )
                ),
                RoundedCornerShape(20.dp)
            )
            .testTag("ai_reflection_panel"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = diaryColors.indigoAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "AI Reflection & Neural Resonance",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (reflectionState) {
                is AiLoadState.Idle -> {
                    if (!savedReflection.isNullOrBlank()) {
                        Text(
                            text = savedReflection,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        Text(
                            text = "Tap \"AI Reflection\" above to receive a thoughtful mirror on your draft and discover Neural Resonance with past entries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is AiLoadState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = diaryColors.indigoAccent
                        )
                        Text(
                            text = "Connecting your thoughts across past entries...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is AiLoadState.Error -> {
                    Text(
                        text = reflectionState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                is AiLoadState.Success -> {
                    val data = reflectionState.data
                    Text(
                        text = data.reflection,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onApplyMood(data.detectedMood) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                "Use mood: ${data.detectedMood}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        data.suggestedTags.forEach { tag ->
                            OutlinedButton(
                                onClick = { onAddTag(tag) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("+ #$tag", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (data.connectionReason.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Neural Resonance: ${data.connectionReason}",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = diaryColors.cyanAccent
                        )
                    }
                }
            }

            if (relatedEntries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    relatedEntries.forEach { related ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenRelatedEntry(related) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = related.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = related.mood,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = moodAccentColor(related.mood)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
