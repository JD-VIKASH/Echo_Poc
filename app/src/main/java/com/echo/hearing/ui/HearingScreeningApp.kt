package com.echo.hearing.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echo.hearing.domain.model.Ear
import com.echo.hearing.domain.model.NoiseAssessment
import com.echo.hearing.domain.model.ScreeningOutcomeClassification
import com.echo.hearing.domain.model.ThresholdResult
import com.echo.hearing.domain.statemachine.SessionState
import com.echo.hearing.domain.threshold.StrategyType
import com.echo.hearing.ui.components.AudiogramView
import com.echo.hearing.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HearingScreeningApp(
    viewModel: HearingScreeningViewModel,
    onRequestMicrophonePermission: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var showSimPanel by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(Slate950)) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Cyan400, Sky500)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Hearing,
                                    contentDescription = null,
                                    tint = Slate950,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "ECHO",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.sp,
                                            color = Slate100
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Cyan400.copy(alpha = 0.15f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            "CLINICAL POC",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Cyan400,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                }
                                Text(
                                    "Adaptive Pure-Tone Screening",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Slate400,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                    },
                    actions = {
                        // Developer Simulation Toggle Pill
                        Surface(
                            onClick = { showSimPanel = !showSimPanel },
                            shape = RoundedCornerShape(20.dp),
                            color = if (uiState.isSimulationMode) Amber500.copy(alpha = 0.15f) else Slate850,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (uiState.isSimulationMode) Amber500 else Slate700
                            ),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (uiState.isSimulationMode) Amber500 else Slate500)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (uiState.isSimulationMode) "SIMULATION ACTIVE" else "DEV SIM",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.isSimulationMode) Amber500 else Slate400
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Slate950)
                )

                // Global Step Breadcrumbs / Progress Stepper
                ScreeningStageStepper(currentState = uiState.sessionState)
            }
        },
        containerColor = Slate950
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedContent(
                targetState = uiState.sessionState,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(200))
                },
                label = "SessionStateTransition"
            ) { state ->
                when (state) {
                    SessionState.NOT_STARTED, SessionState.ONBOARDING_CONSENT -> {
                        OnboardingScreen(
                            onConsentAgreed = { agreed ->
                                viewModel.onConsentAgreed(agreed)
                            }
                        )
                    }

                    SessionState.DEVICE_READINESS,
                    SessionState.CALIBRATION_GATE,
                    SessionState.ENVIRONMENTAL_NOISE_CHECK,
                    SessionState.TEST_PREP -> {
                        LaunchedEffect(uiState.sessionState) {
                            if (uiState.sessionState == SessionState.DEVICE_READINESS) {
                                onRequestMicrophonePermission()
                            }
                        }
                        PrecheckScreen(
                            uiState = uiState,
                            onRefreshDevice = { viewModel.refreshDeviceRoute() },
                            onContinue = { viewModel.onDevicePrecheckContinue() },
                            onSelectStrategy = { viewModel.selectStrategy(it) },
                            onStartPractice = { viewModel.onStartPractice() },
                            onStartScreening = { viewModel.onStartScreening() }
                        )
                    }

                    SessionState.PRACTICE_PRESENTATION,
                    SessionState.PRACTICE_FEEDBACK -> {
                        PracticeScreen(
                            uiState = uiState,
                            onPracticeHeardClicked = { viewModel.onPracticeHeardClicked() },
                            onPracticeNotHeardClicked = { viewModel.onPracticeNotHeardClicked() },
                            onTryAgain = { viewModel.onStartPractice() },
                            onContinueToScreening = { viewModel.onStartScreening() }
                        )
                    }

                    SessionState.STIMULUS_PRESENTATION,
                    SessionState.WAITING_FOR_RESPONSE,
                    SessionState.TRIAL_VALIDATION,
                    SessionState.AUTOMATIC_PAUSE_NOISE,
                    SessionState.AUTOMATIC_PAUSE_DEVICE,
                    SessionState.RECOVERY_RECHECK,
                    SessionState.THRESHOLD_ESTIMATION -> {
                        ScreeningActiveScreen(
                            uiState = uiState,
                            onUserHeardClicked = { viewModel.onUserHeardClicked() },
                            onUserNotHeardClicked = { viewModel.onUserNotHeardClicked() },
                            onPauseClicked = { viewModel.onPauseRequested() },
                            onResumeClicked = { viewModel.onResumeRequested() },
                            onCancelClicked = { viewModel.onCancelRequested() }
                        )
                    }

                    SessionState.RESULTS, SessionState.COMPLETED -> {
                        ResultsScreen(
                            uiState = uiState,
                            onRestartClicked = { viewModel.onRestartRequested() }
                        )
                    }

                    SessionState.CANCELLED, SessionState.ABORTED -> {
                        AbortedScreen(
                            uiState = uiState,
                            onTryAgain = { viewModel.onTryAgain() },
                            onResetConsent = { viewModel.onRestartRequested() }
                        )
                    }
                }
            }

            // Developer Simulation Bottom Drawer
            if (showSimPanel) {
                SimulationDrawer(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    isSimulationActive = uiState.isSimulationMode,
                    onToggleSimulationMode = { viewModel.toggleSimulationMode() },
                    onClose = { showSimPanel = false },
                    onInjectNoise = { assessment -> viewModel.simulateNoiseSpike(assessment) },
                    onDisconnectDevice = { viewModel.simulateDeviceDisconnect() },
                    onSimulateHeard = { viewModel.onUserHeardClicked() }
                )
            }
        }
    }
}

/**
 * Visual multi-stage breadcrumb bar displayed below the top app bar.
 */
@Composable
private fun ScreeningStageStepper(currentState: SessionState) {
    val currentStep = when (currentState) {
        SessionState.NOT_STARTED, SessionState.ONBOARDING_CONSENT -> 0
        SessionState.DEVICE_READINESS, SessionState.CALIBRATION_GATE,
        SessionState.ENVIRONMENTAL_NOISE_CHECK, SessionState.TEST_PREP -> 1
        SessionState.PRACTICE_PRESENTATION, SessionState.PRACTICE_FEEDBACK -> 2
        SessionState.STIMULUS_PRESENTATION, SessionState.WAITING_FOR_RESPONSE,
        SessionState.TRIAL_VALIDATION, SessionState.AUTOMATIC_PAUSE_NOISE,
        SessionState.AUTOMATIC_PAUSE_DEVICE, SessionState.RECOVERY_RECHECK,
        SessionState.THRESHOLD_ESTIMATION -> 3
        SessionState.RESULTS, SessionState.COMPLETED -> 4
        SessionState.CANCELLED, SessionState.ABORTED -> 1
    }

    val steps = listOf("Consent", "Setup", "Practice", "Screening", "Results")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, title ->
            val isCurrent = index == currentStep
            val isDone = index < currentStep

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDone -> Emerald500
                                isCurrent -> Cyan400
                                else -> Slate800
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Slate950,
                            modifier = Modifier.size(12.dp)
                        )
                    } else {
                        Text(
                            "${index + 1}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) Slate950 else Slate500
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    title,
                    fontSize = 11.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        isCurrent -> Cyan400
                        isDone -> Slate300
                        else -> Slate600
                    }
                )
            }

            if (index < steps.size - 1) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(1.dp)
                        .background(if (index < currentStep) Emerald500.copy(alpha = 0.5f) else Slate800)
                )
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    onConsentAgreed: (Boolean) -> Unit
) {
    var consentChecked by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Header Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(20.dp),
            border = borderStroke(Cyan400.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Cyan400.copy(alpha = 0.15f))
                        .border(1.dp, Cyan400.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Hearing,
                        contentDescription = null,
                        tint = Cyan400,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Welcome to ECHO",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = Slate100,
                        letterSpacing = (-0.5).sp
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Self-administered pure-tone hearing screening using clinical psychoacoustic protocols.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Slate400,
                        lineHeight = 22.sp
                    )
                )
            }
        }

        // Feature Value Props (2x2 Grid)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureHighlightCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Headphones,
                title = "Binaural Test",
                description = "Independent left & right ear pure-tone sweeps."
            )
            FeatureHighlightCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Shield,
                title = "Noise Guard",
                description = "Auto-pauses if ambient noise spikes."
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureHighlightCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Analytics,
                title = "Clinical Method",
                description = "Modified Hughson-Westlake staircase."
            )
            FeatureHighlightCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Lock,
                title = "Private & Local",
                description = "100% on-device. Zero cloud telemetry."
            )
        }

        // What to Expect Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "WHAT TO EXPECT (5–8 MINUTES)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Cyan400,
                        letterSpacing = 1.sp
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                ExpectationStep(number = "1", text = "Connect wired or Bluetooth stereo headphones.")
                ExpectationStep(number = "2", text = "Find a quiet room. Active noise guard verifies room acoustics.")
                ExpectationStep(number = "3", text = "Quick practice trial to confirm volume and button responsiveness.")
                ExpectationStep(number = "4", text = "Tones play across low, mid, and high frequencies.")
                ExpectationStep(number = "5", text = "Tap 'I Hear It' as soon as you detect a tone, even if faint.")
            }
        }

        // Clinical Disclaimer Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(18.dp),
            border = borderStroke(Amber500.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Amber500)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "Clinical Limitations Notice",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Amber500
                        )
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "• ECHO is a self-administered research proof-of-concept, NOT a certified medical device.\n" +
                            "• Output levels are digital attenuation steps (dBFS), not calibrated clinical dB HL.\n" +
                            "• This test does NOT substitute diagnostic audiometry by an ENT doctor or audiologist.\n" +
                            "• If you have acute hearing loss, ear pain, or sudden tinnitus, seek immediate medical care.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Slate300, lineHeight = 20.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Interactive Consent Card
        Surface(
            onClick = { consentChecked = !consentChecked },
            shape = RoundedCornerShape(14.dp),
            color = if (consentChecked) Slate850 else Slate900,
            border = borderStroke(if (consentChecked) Cyan400 else Slate800),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp)
            ) {
                Checkbox(
                    checked = consentChecked,
                    onCheckedChange = { consentChecked = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = Cyan400,
                        checkmarkColor = Slate950,
                        uncheckedColor = Slate500
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "I understand this is a non-diagnostic proof of concept using digital dBFS attenuation steps.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (consentChecked) Slate100 else Slate400,
                        fontWeight = if (consentChecked) FontWeight.SemiBold else FontWeight.Normal
                    )
                )
            }
        }

        // Action Button
        Button(
            onClick = { onConsentAgreed(true) },
            enabled = consentChecked,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Cyan400,
                contentColor = Slate950,
                disabledContainerColor = Slate800,
                disabledContentColor = Slate600
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Agree & Continue to Setup", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun FeatureHighlightCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Slate900),
        shape = RoundedCornerShape(16.dp),
        border = borderStroke(Slate800)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Cyan400.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Cyan400, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.Bold, color = Slate100, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(description, color = Slate400, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun ExpectationStep(number: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Slate800),
            contentAlignment = Alignment.Center
        ) {
            Text(number, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Cyan400)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodySmall.copy(color = Slate300, lineHeight = 18.sp))
    }
}

@Composable
fun PrecheckScreen(
    uiState: HearingScreeningUiState,
    onRefreshDevice: () -> Unit,
    onContinue: () -> Unit,
    onSelectStrategy: (StrategyType) -> Unit,
    onStartPractice: () -> Unit,
    onStartScreening: () -> Unit
) {
    val route = uiState.audioRoute
    val isHeadphone = uiState.isHeadphoneConnected
    val noise = uiState.noiseReading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                "Device & Environment Readiness",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Black,
                    color = Slate100,
                    letterSpacing = (-0.5).sp
                )
            )
            Text(
                "Verify audio output, ambient noise, and choose your threshold algorithm.",
                style = MaterialTheme.typography.bodySmall.copy(color = Slate400)
            )
        }

        // Precheck Warning / Pause Reason Banner
        uiState.pauseReason?.let { reason ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate900),
                shape = RoundedCornerShape(16.dp),
                border = borderStroke(Rose500),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Rose500)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        reason,
                        style = MaterialTheme.typography.bodyMedium.copy(color = Slate200)
                    )
                }
            }
        }

        // 1. Audio Output Route Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(18.dp),
            border = borderStroke(if (isHeadphone) Emerald500.copy(alpha = 0.4f) else Rose500.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isHeadphone) Emerald500.copy(alpha = 0.15f) else Rose500.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isHeadphone) Icons.Default.Headphones else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = if (isHeadphone) Emerald400 else Rose400,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "AUDIO OUTPUT ROUTE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Slate400,
                                    letterSpacing = 1.sp
                                )
                            )
                            Text(
                                route?.deviceName ?: "Detecting audio hardware...",
                                fontWeight = FontWeight.Bold,
                                color = Slate100,
                                fontSize = 14.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefreshDevice,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Slate800)
                            .size(36.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Route", tint = Cyan400, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isHeadphone) Emerald500.copy(alpha = 0.1f) else Rose500.copy(alpha = 0.1f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isHeadphone) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (isHeadphone) Emerald400 else Rose400,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isHeadphone) "Supported Headphones Connected (${route?.routeType?.displayName ?: "Headphones"})"
                            else "WARNING: Loudspeaker active. Plug in or pair headphones to proceed.",
                            color = if (isHeadphone) Emerald400 else Rose400,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 2. Ambient Noise Monitor & Live VU Decibel Meter
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(18.dp),
            border = borderStroke(
                when (noise.assessment) {
                    NoiseAssessment.VALID -> Emerald500.copy(alpha = 0.4f)
                    NoiseAssessment.SUSPECT -> Amber500.copy(alpha = 0.5f)
                    NoiseAssessment.INVALID -> Rose500.copy(alpha = 0.6f)
                    NoiseAssessment.UNAVAILABLE -> Slate800
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Cyan400.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, tint = Cyan400, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "AMBIENT NOISE SENSOR",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Slate400,
                                    letterSpacing = 1.sp
                                )
                            )
                            Text(
                                if (noise.assessment == NoiseAssessment.UNAVAILABLE) "Awaiting Sensor Data"
                                else "${String.format("%.1f", noise.levelDbFs)} dBFS (RMS)",
                                fontWeight = FontWeight.Bold,
                                color = Slate100,
                                fontSize = 14.sp
                            )
                        }
                    }

                    // Assessment Status Chip
                    val (badgeColor, badgeText) = when (noise.assessment) {
                        NoiseAssessment.VALID -> Emerald400 to "QUIET (READY)"
                        NoiseAssessment.SUSPECT -> Amber400 to "MODERATE NOISE"
                        NoiseAssessment.INVALID -> Rose400 to "TOO LOUD"
                        NoiseAssessment.UNAVAILABLE -> Slate400 to "PENDING"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(badgeText, color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live Visual VU Decibel Meter Bar
                // Range from -90 dBFS (very quiet) to -20 dBFS (loud)
                val normalizedLevel = if (noise.assessment == NoiseAssessment.UNAVAILABLE) 0f
                else ((noise.levelDbFs - (-90.0)) / ((-20.0) - (-90.0))).toFloat().coerceIn(0f, 1f)

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("-90 dBFS (Silent)", fontSize = 9.sp, color = Slate500)
                        Text("-50 dB (Quiet Gate)", fontSize = 9.sp, color = Emerald400)
                        Text("-20 dBFS (Loud)", fontSize = 9.sp, color = Slate500)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Slate800)
                    ) {
                        // Colored progress fill
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(normalizedLevel)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when (noise.assessment) {
                                        NoiseAssessment.VALID -> Emerald500
                                        NoiseAssessment.SUSPECT -> Amber500
                                        else -> Rose500
                                    }
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Real-time room noise guard passively pauses trials if ambient sounds interfere with faint tones.",
                    color = Slate400,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // 3. Algorithm Strategy Selection Cards
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    "THRESHOLD ESTIMATION ALGORITHM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Slate400,
                        letterSpacing = 1.sp
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Algorithm 1: Modified Hughson-Westlake
                AlgorithmSelectionCard(
                    title = "Modified Hughson–Westlake",
                    badge = "Clinical Gold Standard",
                    description = "Down-10 dB / Up-5 dB ascending staircase. Requires 2 confirmations at threshold. Highest clinical reliability.",
                    isSelected = uiState.strategyType == StrategyType.MODIFIED_HUGHSON_WESTLAKE,
                    onClick = { onSelectStrategy(StrategyType.MODIFIED_HUGHSON_WESTLAKE) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Algorithm 2: Binary Search
                AlgorithmSelectionCard(
                    title = "Binary Search Refinement",
                    badge = "Fast / Algorithmic",
                    description = "Interval bracket halving with discrete grid snapping. Faster test duration; fewer overall presentations.",
                    isSelected = uiState.strategyType == StrategyType.BINARY_SEARCH_REFINEMENT,
                    onClick = { onSelectStrategy(StrategyType.BINARY_SEARCH_REFINEMENT) }
                )
            }
        }

        // 4. Practice Round Preview Card (in TEST_PREP)
        if (uiState.sessionState == SessionState.TEST_PREP) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate900),
                shape = RoundedCornerShape(18.dp),
                border = borderStroke(Cyan400.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = Cyan400)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Familiarization Practice Round",
                            fontWeight = FontWeight.Bold,
                            color = Cyan400,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Test a sample 1000 Hz tone to check your headphone volume and familiarize yourself with the response button.",
                        color = Slate300,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onStartPractice,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = borderStroke(Cyan400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan400)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Try Sample Tone (Zero Risk)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Continue / Start Formal Screening CTA
        if (uiState.sessionState == SessionState.DEVICE_READINESS) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan400, contentColor = Slate950)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Validate Environment & Continue", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            val canStart = isHeadphone && noise.assessment == NoiseAssessment.VALID
            Button(
                onClick = onStartScreening,
                enabled = canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Emerald500,
                    contentColor = Slate950,
                    disabledContainerColor = Slate800,
                    disabledContentColor = Slate600
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start Formal Screening", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
            if (!canStart) {
                Text(
                    text = if (!isHeadphone) "Please connect headphones before beginning."
                    else "Waiting for room ambient noise to quiet down...",
                    color = Slate500,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun AlgorithmSelectionCard(
    title: String,
    badge: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) Slate850 else Slate950,
        border = borderStroke(if (isSelected) Cyan400 else Slate800),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = isSelected,
                        onClick = onClick,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = Cyan400,
                            unselectedColor = Slate600
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(title, fontWeight = FontWeight.Bold, color = Slate100, fontSize = 13.sp)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isSelected) Cyan400.copy(alpha = 0.2f) else Slate800)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        badge,
                        color = if (isSelected) Cyan400 else Slate400,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                description,
                color = Slate400,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(start = 36.dp)
            )
        }
    }
}

@Composable
fun PracticeScreen(
    uiState: HearingScreeningUiState,
    onPracticeHeardClicked: () -> Unit,
    onPracticeNotHeardClicked: () -> Unit,
    onTryAgain: () -> Unit,
    onContinueToScreening: () -> Unit
) {
    // Pulse animation during practice tone playback
    val infiniteTransition = rememberInfiniteTransition(label = "PracticePulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (uiState.practiceTonePlaying) 1.25f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(24.dp),
            border = borderStroke(Cyan400.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Cyan400.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("PRACTICE TRIAL", color = Cyan400, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Familiarization Tone",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = Slate100)
                )
                Text(
                    "1000 Hz Demo Tone (Left Ear)",
                    style = MaterialTheme.typography.bodyMedium.copy(color = Slate400)
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Tone Sphere Indicator with Ripple Waves
                if (uiState.sessionState == SessionState.PRACTICE_PRESENTATION) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (uiState.practiceTonePlaying) {
                                Box(
                                    modifier = Modifier
                                        .size(140.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(Cyan400.copy(alpha = 0.15f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(110.dp)
                                    .clip(CircleShape)
                                    .background(if (uiState.practiceTonePlaying) Cyan400.copy(alpha = 0.25f) else Slate800)
                                    .border(3.dp, if (uiState.practiceTonePlaying) Cyan400 else Slate700, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Hearing,
                                    contentDescription = if (uiState.practiceTonePlaying) "Tone Active" else "Listening",
                                    tint = if (uiState.practiceTonePlaying) Cyan400 else Slate400,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }

                        Text(
                            if (uiState.practiceTonePlaying) "DEMO TONE ACTIVE IN LEFT EAR..." else "RESPOND WHEN READY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (uiState.practiceTonePlaying) Cyan400 else Slate400,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onPracticeHeardClicked,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(58.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Cyan400, contentColor = Slate950)
                            ) {
                                Text("I HEAR IT", fontWeight = FontWeight.Black, fontSize = 15.sp)
                            }
                            OutlinedButton(
                                onClick = onPracticeNotHeardClicked,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = borderStroke(Rose500.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose500)
                            ) {
                                Text("CAN'T HEAR", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                } else {
                    // Practice Feedback State
                    Icon(
                        imageVector = if (uiState.practiceHeard == true) Icons.Default.CheckCircle else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (uiState.practiceHeard == true) Emerald500 else Amber500,
                        modifier = Modifier.size(68.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        uiState.practiceFeedbackMessage ?: "Practice tone completed.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Slate100,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )
                    )
                    if (uiState.practiceLatencyMs != null && uiState.practiceHeard == true) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Response Latency: ${uiState.practiceLatencyMs} ms",
                            color = Emerald400,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTryAgain,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = borderStroke(Slate700)
                        ) {
                            Text("Try Again")
                        }
                        Button(
                            onClick = onContinueToScreening,
                            enabled = uiState.practiceHeard == true,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Emerald500,
                                contentColor = Slate950,
                                disabledContainerColor = Slate800,
                                disabledContentColor = Slate600
                            )
                        ) {
                            Text("Start Test", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScreeningActiveScreen(
    uiState: HearingScreeningUiState,
    onUserHeardClicked: () -> Unit,
    onUserNotHeardClicked: () -> Unit,
    onPauseClicked: () -> Unit,
    onResumeClicked: () -> Unit,
    onCancelClicked: () -> Unit
) {
    val earColor = if (uiState.currentEar == Ear.LEFT) EarLeftBlue else EarRightRed

    // Concentric expanding ripple animations for stimulus playback
    val infiniteTransition = rememberInfiniteTransition(label = "StimulusWave")
    val waveScale1 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (uiState.isTonePlaying) 1.55f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WaveScale1"
    )
    val waveAlpha1 by infiniteTransition.animateFloat(
        initialValue = if (uiState.isTonePlaying) 0.5f else 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WaveAlpha1"
    )

    val waveScale2 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (uiState.isTonePlaying) 1.35f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, delayMillis = 350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WaveScale2"
    )
    val waveAlpha2 by infiniteTransition.animateFloat(
        initialValue = if (uiState.isTonePlaying) 0.6f else 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, delayMillis = 350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WaveAlpha2"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Target Header & Multi-Step Progress Matrix
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(20.dp),
            border = borderStroke(earColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(earColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    if (uiState.currentEar == Ear.LEFT) "LEFT EAR (AS)" else "RIGHT EAR (AD)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        color = earColor,
                                        letterSpacing = 1.sp
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${uiState.currentFrequencyHz} Hz Tone",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = Slate100,
                                letterSpacing = (-0.5).sp
                            )
                        )
                    }

                    // Algorithm Badge Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Slate800)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (uiState.strategyType == StrategyType.MODIFIED_HUGHSON_WESTLAKE) "Hughson–Westlake" else "Binary Search",
                            color = Slate300,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Multi-step Progress Bar
                LinearProgressIndicator(
                    progress = { (uiState.completedTargets.toFloat() / uiState.totalTargets.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = earColor,
                    trackColor = Slate800
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Target ${uiState.completedTargets + 1} of ${uiState.totalTargets}",
                        style = MaterialTheme.typography.bodySmall.copy(color = Slate400, fontWeight = FontWeight.Medium)
                    )
                    Text(
                        "Current Attenuation: ${uiState.currentLevelDb} dBFS",
                        style = MaterialTheme.typography.bodySmall.copy(color = Slate400, fontSize = 11.sp)
                    )
                }
            }
        }

        // Center Interaction Sphere / Tone State / Response Controls
        if (uiState.isNoisePaused) {
            // Enhanced Noise Paused Card (Overhauling lines 790-824!)
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate900),
                shape = RoundedCornerShape(22.dp),
                border = borderStroke(Amber500),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Amber500.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.MicOff,
                            contentDescription = null,
                            tint = Amber500,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        "Screening Auto-Paused",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = Amber500
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        uiState.pauseReason ?: "Noise disturbance detected. The current trial was discarded to preserve clinical accuracy.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = Slate300, textAlign = TextAlign.Center, lineHeight = 20.sp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Auto-resume countdown ring/pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Slate850)
                            .border(1.dp, Amber500.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                progress = { (3 - uiState.recoveryCountdownSeconds).toFloat() / 3f },
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.5.dp,
                                color = Amber500,
                                trackColor = Slate700
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Auto-resuming in ${uiState.recoveryCountdownSeconds}s of quiet...",
                                style = MaterialTheme.typography.bodySmall.copy(color = Slate200, fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Ambient Level: ${String.format("%.1f", uiState.noiseReading.levelDbFs)} dBFS",
                        color = Slate400,
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Stimulus Sphere with Concentric Animated Ripple Waves
                Box(contentAlignment = Alignment.Center) {
                    if (uiState.isTonePlaying) {
                        // Outer ripple wave 1
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .scale(waveScale1)
                                .clip(CircleShape)
                                .background(earColor.copy(alpha = waveAlpha1))
                        )
                        // Outer ripple wave 2
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .scale(waveScale2)
                                .clip(CircleShape)
                                .background(earColor.copy(alpha = waveAlpha2))
                        )
                    }

                    // Main interactive sphere
                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    uiState.isTonePlaying -> earColor.copy(alpha = 0.22f)
                                    uiState.isWaitingForResponse -> Cyan400.copy(alpha = 0.12f)
                                    else -> Slate900
                                }
                            )
                            .border(
                                3.dp,
                                when {
                                    uiState.isTonePlaying -> earColor
                                    uiState.isWaitingForResponse -> Cyan400
                                    else -> Slate800
                                },
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                uiState.isTonePlaying -> Icons.Default.Hearing
                                uiState.isWaitingForResponse -> Icons.Default.TouchApp
                                else -> Icons.Default.HourglassEmpty
                            },
                            contentDescription = if (uiState.isTonePlaying) "Tone playing" else "Ready for response",
                            tint = when {
                                uiState.isTonePlaying -> earColor
                                uiState.isWaitingForResponse -> Cyan400
                                else -> Slate500
                            },
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }

                // Dynamic Status Prompt Label
                Text(
                    text = when {
                        uiState.isTonePlaying -> "PLAYING TONE STIMULUS (LISTEN CLOSELY)"
                        uiState.isWaitingForResponse -> "DID YOU HEAR A TONE? TAP BELOW"
                        else -> "PREPARING NEXT TRIAL..."
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = when {
                            uiState.isTonePlaying -> earColor
                            uiState.isWaitingForResponse -> Cyan400
                            else -> Slate500
                        },
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    )
                )

                // High-Ergonomic Dual Response Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Primary Response Button: I HEAR IT
                    Button(
                        onClick = onUserHeardClicked,
                        enabled = uiState.isWaitingForResponse,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(68.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Cyan400,
                            contentColor = Slate950,
                            disabledContainerColor = Slate850,
                            disabledContentColor = Slate600
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "I HEAR IT",
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = if (uiState.isWaitingForResponse) Slate950 else Slate600
                            )
                            Text(
                                "Tone detected",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.isWaitingForResponse) Slate900.copy(alpha = 0.8f) else Slate600
                            )
                        }
                    }

                    // Secondary Response Button: I CAN'T HEAR IT
                    OutlinedButton(
                        onClick = onUserNotHeardClicked,
                        enabled = uiState.isWaitingForResponse,
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = borderStroke(if (uiState.isWaitingForResponse) Rose500.copy(alpha = 0.7f) else Slate800),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Rose500,
                            disabledContentColor = Slate600
                        )
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "CAN'T HEAR",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (uiState.isWaitingForResponse) Rose400 else Slate600
                            )
                            Text(
                                "No tone heard",
                                fontSize = 10.sp,
                                color = if (uiState.isWaitingForResponse) Rose400.copy(alpha = 0.7f) else Slate600
                            )
                        }
                    }
                }
            }
        }

        // Live Environmental Noise Guard Bar
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val color = when (uiState.noiseReading.assessment) {
                        NoiseAssessment.VALID -> Emerald500
                        NoiseAssessment.SUSPECT -> Amber500
                        NoiseAssessment.INVALID -> Rose500
                        NoiseAssessment.UNAVAILABLE -> Slate400
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Room Noise: ${String.format("%.1f", uiState.noiseReading.levelDbFs)} dBFS",
                        style = MaterialTheme.typography.bodySmall.copy(color = Slate300, fontWeight = FontWeight.Medium)
                    )
                }
                Text(
                    if (uiState.noiseReading.assessment == NoiseAssessment.VALID) "QUIET (VALID)" else uiState.noiseReading.assessment.name,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (uiState.noiseReading.assessment == NoiseAssessment.VALID) Emerald400 else Amber400,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        // Bottom Utility Controls (Pause & Cancel)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onPauseClicked,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(46.dp),
                border = borderStroke(Slate700)
            ) {
                Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pause Test", color = Slate300)
            }
            OutlinedButton(
                onClick = onCancelClicked,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(46.dp),
                border = borderStroke(Rose500.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400)
            ) {
                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cancel")
            }
        }
    }
}

@Composable
fun ResultsScreen(
    uiState: HearingScreeningUiState,
    onRestartClicked: () -> Unit
) {
    val outcome = uiState.screeningOutcome

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                "Screening Results",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = Slate100,
                    letterSpacing = (-0.5).sp
                )
            )
            Text(
                "Pure-tone thresholds evaluated on ${java.text.SimpleDateFormat("MMM dd, yyyy • HH:mm", java.util.Locale.getDefault()).format(java.util.Date(uiState.startedAt))}",
                style = MaterialTheme.typography.bodySmall.copy(color = Slate400)
            )
        }

        // Overall Outcome Classification Banner
        val (bannerColor, bannerTitle, bannerDesc, bannerIcon) = when (outcome?.overallClassification) {
            ScreeningOutcomeClassification.PASS -> Quadruple(
                Emerald500,
                "PRELIMINARY SCREENING PASS",
                "Responses recorded within provisional screening range (≤ 25 dBFS) across tested frequencies in both ears.",
                Icons.Default.CheckCircle
            )
            ScreeningOutcomeClassification.REFER -> Quadruple(
                Amber500,
                "REFERRAL RECOMMENDED",
                "Elevated response thresholds detected at one or more frequencies. Formal diagnostic audiometry recommended.",
                Icons.Default.WarningAmber
            )
            else -> Quadruple(
                Slate400,
                "SCREENING INCONCLUSIVE",
                "Screening target was interrupted or incomplete before all frequencies could be established.",
                Icons.AutoMirrored.Filled.HelpOutline
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(20.dp),
            border = borderStroke(bannerColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(bannerColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(bannerIcon, contentDescription = null, tint = bannerColor, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        bannerTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, color = bannerColor)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    bannerDesc,
                    style = MaterialTheme.typography.bodySmall.copy(color = Slate200, lineHeight = 20.sp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Algorithm: ${uiState.strategyType.displayName}",
                        style = MaterialTheme.typography.labelSmall.copy(color = Slate400)
                    )
                    Text(
                        "Targets: ${uiState.thresholdResults.size} of ${uiState.totalTargets} complete",
                        style = MaterialTheme.typography.labelSmall.copy(color = Slate400)
                    )
                }
            }
        }

        // Clinical Audiogram Chart Composable
        AudiogramView(
            thresholdResults = uiState.thresholdResults,
            modifier = Modifier.fillMaxWidth()
        )

        // Separate Ear Summary Cards (Left & Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left Ear Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate900),
                shape = RoundedCornerShape(16.dp),
                border = borderStroke(EarLeftBlue.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "LEFT EAR (AS)",
                        fontWeight = FontWeight.Black,
                        color = EarLeftBlue,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        outcome?.leftEarSummary?.classification?.displayName ?: "Complete",
                        fontWeight = FontWeight.Bold,
                        color = Slate100,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val leftThresholds = uiState.thresholdResults.filter { it.ear == Ear.LEFT }
                    leftThresholds.forEach { t ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${t.frequencyHz} Hz", fontSize = 11.sp, color = Slate400)
                            Text("${t.thresholdDb} dBFS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate200)
                        }
                    }
                }
            }

            // Right Ear Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate900),
                shape = RoundedCornerShape(16.dp),
                border = borderStroke(EarRightRed.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "RIGHT EAR (AD)",
                        fontWeight = FontWeight.Black,
                        color = EarRightRed,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        outcome?.rightEarSummary?.classification?.displayName ?: "Complete",
                        fontWeight = FontWeight.Bold,
                        color = Slate100,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val rightThresholds = uiState.thresholdResults.filter { it.ear == Ear.RIGHT }
                    rightThresholds.forEach { t ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${t.frequencyHz} Hz", fontSize = 11.sp, color = Slate400)
                            Text("${t.thresholdDb} dBFS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate200)
                        }
                    }
                }
            }
        }

        // Test Integrity & Reliability Metrics Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("TEST INTEGRITY & RELIABILITY METRICS", fontWeight = FontWeight.Bold, color = Slate300, fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(12.dp))
                MetricRow(label = "Total Stimulus Trials Presented", value = "${uiState.trials.size}")
                MetricRow(label = "Noise-Contaminated Retries", value = "${uiState.trials.count { it.outcome == com.echo.hearing.domain.model.TrialOutcome.CONTAMINATED_BY_NOISE }}")
                MetricRow(label = "Environmental Pauses Triggered", value = "${uiState.noisePauseCount}")
                MetricRow(label = "Quality Profile", value = uiState.qualityFlags.joinToString { it.name })
            }
        }

        // Clinical Guidance Notice
        Card(
            colors = CardDefaults.cardColors(containerColor = Slate900),
            shape = RoundedCornerShape(16.dp),
            border = borderStroke(Amber500.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Amber500)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "Clinical Interpretation & Limitations",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Amber500
                        )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "• These numbers represent software digital attenuation steps (dBFS), NOT clinical Hearing Level (dB HL).\n" +
                            "• A normal screening does not guarantee absence of hearing disorders. Elevated thresholds may occur from headphone fit, ambient noise, or ear canal wax.\n" +
                            "• For clinical diagnosis or concerns regarding hearing loss, tinnitus, or balance, consult a licensed audiologist or ENT specialist.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Slate200, lineHeight = 20.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Restart Screening Action
        Button(
            onClick = onRestartClicked,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cyan400, contentColor = Slate950)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start New Screening Session", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Slate400, fontSize = 12.sp)
        Text(value, color = Slate200, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun AbortedScreen(
    uiState: HearingScreeningUiState,
    onTryAgain: () -> Unit,
    onResetConsent: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Rose500.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Cancel,
                contentDescription = null,
                tint = Rose500,
                modifier = Modifier.size(42.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            if (uiState.sessionState == SessionState.CANCELLED) "Screening Cancelled" else "Precheck Incomplete",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Black,
                color = Slate100
            )
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            uiState.cancelReason
                ?: uiState.pauseReason
                ?: "The screening session could not proceed because device or noise requirements were not met.",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = Slate400,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )
        )
        Spacer(modifier = Modifier.height(30.dp))
        Button(
            onClick = onTryAgain,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cyan400, contentColor = Slate950)
        ) {
            Text("Return to Setup", fontWeight = FontWeight.ExtraBold)
        }
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(
            onClick = onResetConsent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Restart from Beginning (Re-read Terms)", color = Slate400, fontSize = 12.sp)
        }
    }
}

@Composable
fun SimulationDrawer(
    modifier: Modifier = Modifier,
    isSimulationActive: Boolean,
    onToggleSimulationMode: () -> Unit,
    onClose: () -> Unit,
    onInjectNoise: (NoiseAssessment) -> Unit,
    onDisconnectDevice: () -> Unit,
    onSimulateHeard: () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Slate900),
        shape = RoundedCornerShape(20.dp),
        border = borderStroke(if (isSimulationActive) Amber500 else Slate700)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Developer Test Harness",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isSimulationActive) Amber500 else Slate300
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSimulationActive) Amber500.copy(alpha = 0.2f) else Slate800)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            if (isSimulationActive) "ACTIVE" else "OFF",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSimulationActive) Amber500 else Slate500
                        )
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Slate400)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Simulation mode toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Override Physical Hardware with Synthetic Data",
                    style = MaterialTheme.typography.bodySmall.copy(color = Slate400, fontSize = 12.sp),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = isSimulationActive,
                    onCheckedChange = { onToggleSimulationMode() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Amber500,
                        checkedTrackColor = Amber500.copy(alpha = 0.3f)
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onInjectNoise(NoiseAssessment.INVALID) },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500),
                    enabled = isSimulationActive,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Inject Noise", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onInjectNoise(NoiseAssessment.VALID) },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                    enabled = isSimulationActive,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear Noise", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onDisconnectDevice,
                    colors = ButtonDefaults.buttonColors(containerColor = Slate700),
                    enabled = isSimulationActive,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Unplug", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun borderStroke(color: Color) = androidx.compose.foundation.BorderStroke(1.dp, color)
