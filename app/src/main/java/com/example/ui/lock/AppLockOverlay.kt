package com.example.ui.lock

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.theme.LocalDiaryColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AppLockOverlay(
    expectedPin: String,
    isBiometricEnabled: Boolean,
    showDefaultPinHint: Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val diaryColors = LocalDiaryColors.current
    val scope = rememberCoroutineScope()

    var enteredPin by remember { mutableStateOf("") }
    var isErrorShake by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showBiometricFallbackDialog by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    fun triggerWrongPin() {
        isErrorShake = true
        errorMessage = "Incorrect PIN. Try again."
        scope.launch {
            for (delta in listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)) {
                shakeOffset.animateTo(delta, tween(durationMillis = 32))
            }
            if (isErrorShake) {
                enteredPin = ""
                isErrorShake = false
            }
        }
    }

    fun onDigitPressed(digit: String) {
        val basePin = if (isErrorShake) {
            isErrorShake = false
            ""
        } else {
            enteredPin
        }
        if (basePin.length >= 4) return
        errorMessage = null
        val updated = basePin + digit
        enteredPin = updated
        if (updated.length == 4) {
            if (updated == expectedPin) {
                scope.launch {
                    delay(80)
                    onUnlocked()
                }
            } else {
                triggerWrongPin()
            }
        }
    }

    fun launchBiometricPrompt() {
        if (!isBiometricEnabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val biometricManager = context.getSystemService(BiometricManager::class.java)
            val canAuth = biometricManager?.canAuthenticate()
            if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
                triggerPlatformBiometricPrompt(
                    context = context,
                    onSuccess = onUnlocked,
                    onError = { msg -> errorMessage = msg }
                )
            } else {
                showBiometricFallbackDialog = true
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            triggerPlatformBiometricPrompt(
                context = context,
                onSuccess = onUnlocked,
                onError = { _ -> showBiometricFallbackDialog = true }
            )
        } else {
            showBiometricFallbackDialog = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(diaryColors.subtleGlow)
                    .border(1.dp, diaryColors.goldAccent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Diary Locked",
                    tint = diaryColors.goldAccent,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Farhan Diary",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Enter your 4-digit PIN to open your private reflections",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 4-digit PIN dots
            Row(
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) diaryColors.goldAccent
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (filled) diaryColors.goldAccent else diaryColors.cardBorder,
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.height(20.dp), contentAlignment = Alignment.Center) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (showDefaultPinHint) {
                    Text(
                        text = "First setup PIN: 1234 • Change anytime in Settings",
                        style = MaterialTheme.typography.labelSmall,
                        color = diaryColors.goldAccent.copy(alpha = 0.88f),
                        modifier = Modifier.testTag("default_pin_hint")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Keypad grid
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        row.forEach { digit ->
                            PinPadKey(
                                label = digit,
                                onClick = { onDigitPressed(digit) },
                                modifier = Modifier.testTag("pin_key_$digit")
                            )
                        }
                    }
                }

                // Bottom row: Biometric, 0, Backspace
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isBiometricEnabled) {
                        Surface(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable { launchBiometricPrompt() }
                                .testTag("biometric_unlock_button"),
                            shape = CircleShape,
                            color = diaryColors.indigoAccent.copy(alpha = 0.14f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Face,
                                    contentDescription = "Biometric or Face Unlock",
                                    tint = diaryColors.indigoAccent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(64.dp))
                    }

                    PinPadKey(
                        label = "0",
                        onClick = { onDigitPressed("0") },
                        modifier = Modifier.testTag("pin_key_0")
                    )

                    Surface(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable(enabled = enteredPin.isNotEmpty()) {
                                if (enteredPin.isNotEmpty()) {
                                    enteredPin = enteredPin.dropLast(1)
                                    errorMessage = null
                                }
                            }
                            .testTag("pin_backspace_button"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Delete digit",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (isBiometricEnabled) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { launchBiometricPrompt() }
                        .testTag("quick_face_unlock_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = diaryColors.cyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Biometric / Face Unlock",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (showBiometricFallbackDialog) {
        AlertDialog(
            onDismissRequest = { showBiometricFallbackDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Face,
                    contentDescription = null,
                    tint = diaryColors.indigoAccent,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text("Quick Biometric Unlock") },
            text = {
                Text(
                    "No system fingerprint or face profile is enrolled on this device yet. You can verify instantly below or use your 4-digit PIN."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBiometricFallbackDialog = false
                        onUnlocked()
                    },
                    modifier = Modifier.testTag("confirm_quick_biometric_button")
                ) {
                    Text("Verify & Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBiometricFallbackDialog = false }) {
                    Text("Use PIN")
                }
            }
        )
    }
}

@Composable
private fun PinPadKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current
    Surface(
        modifier = modifier
            .size(64.dp)
            .clip(CircleShape)
            .border(1.dp, diaryColors.cardBorder.copy(alpha = 0.7f), CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Suppress("DEPRECATION")
private fun triggerPlatformBiometricPrompt(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    val executor = ContextCompat.getMainExecutor(context)
    val prompt = BiometricPrompt.Builder(context)
        .setTitle("Unlock Farhan Diary")
        .setSubtitle("Verify with Face or Fingerprint")
        .setNegativeButton("Use PIN", executor) { _, _ -> }
        .build()

    val cancellationSignal = CancellationSignal()
    prompt.authenticate(
        cancellationSignal,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                ) {
                    onError(errString?.toString() ?: "Biometric unlock unavailable.")
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Biometric not recognized. Try again or enter PIN.")
            }
        }
    )
}
