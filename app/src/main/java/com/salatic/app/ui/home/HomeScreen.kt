package com.salatic.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salatic.app.R
import com.salatic.app.data.calculator.PrayerTimeCalculator
import com.salatic.app.data.model.ActivePrayerStatus
import com.salatic.app.data.model.AlertMode
import com.salatic.app.data.model.PrayerTimeItem
import com.salatic.app.data.model.PrayerType
import com.salatic.app.service.NotificationHelper
import com.salatic.app.service.PlaybackState
import com.salatic.app.ui.HomeUiState
import com.salatic.app.ui.theme.EmeraldDark
import com.salatic.app.ui.theme.EmeraldPrimary
import com.salatic.app.ui.theme.GoldAccent
import com.salatic.app.ui.theme.GoldSoft
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    playbackState: PlaybackState,
    onOpenSettings: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onDetectLocation: () -> Unit,
    onCycleAlertMode: (PrayerType) -> Unit,
    onStopAudio: () -> Unit,
    onClearFeedback: () -> Unit
) {
    val context = LocalContext.current
    val isArabic = LocalConfiguration.current.locales[0].language == "ar"
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.locationFeedback) {
        val fb = state.locationFeedback ?: return@LaunchedEffect
        val message = if (fb == "__FAILED__") {
            context.getString(R.string.location_failed)
        } else {
            context.getString(R.string.location_updated, fb)
        }
        snackbarHostState.showSnackbar(message)
        onClearFeedback()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { onOpenCityPicker() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = state.preferences.displayCity(isArabic),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                actions = {
                    if (state.isDetectingLocation) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = onDetectLocation) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.detect_location)
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val activePrayer = when (val status = state.activeStatus) {
            is ActivePrayerStatus.IqamaCountdown -> status.prayer
            is ActivePrayerStatus.NextAdhan -> status.prayer
            null -> null
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live Playback / Flip-to-Silence Banner
            if (playbackState is PlaybackState.Playing) {
                item(key = "playback_banner") {
                    ActivePlaybackBanner(onStopAudio = onStopAudio)
                }
            }

            // Hero Card: Next Prayer OR Iqama Countdown
            item(key = "hero_card") {
                HeroPrayerCard(
                    state = state,
                    isArabic = isArabic
                )
            }

            item(key = "spacer_top") {
                Spacer(Modifier.height(4.dp))
            }

            // Prayer Times List
            val items = state.today?.items.orEmpty()
            items(items, key = { it.type.key }) { item ->
                PrayerRowCard(
                    item = item,
                    isHighlighted = item.type == activePrayer,
                    isIqamaActive = state.activeStatus is ActivePrayerStatus.IqamaCountdown &&
                        state.activeStatus.prayer == item.type,
                    isArabic = isArabic,
                    onCycleAlertMode = { onCycleAlertMode(item.type) }
                )
            }

            item(key = "bottom_pad") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ActivePlaybackBanner(onStopAudio: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF991B1B)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.flip_hint_active),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onStopAudio,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF991B1B)
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.stop_sound), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HeroPrayerCard(
    state: HomeUiState,
    isArabic: Boolean
) {
    val context = LocalContext.current
    val status = state.activeStatus
    val isIqama = status is ActivePrayerStatus.IqamaCountdown

    val gradientColors = if (isIqama) {
        listOf(Color(0xFFB45309), Color(0xFF78350F))
    } else {
        listOf(EmeraldPrimary, EmeraldDark)
    }

    val hijriText = remember(state.currentDate, isArabic) {
        PrayerTimeCalculator.formatHijriDate(state.currentDate, isArabic)
    }
    val gregorianText = remember(state.currentDate, isArabic) {
        PrayerTimeCalculator.formatGregorianDate(state.currentDate, isArabic)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradientColors))
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Dates Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = hijriText,
                    color = GoldSoft,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = gregorianText,
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(Modifier.height(16.dp))

            when (status) {
                is ActivePrayerStatus.IqamaCountdown -> {
                    val prayerName = NotificationHelper.prayerLabel(context, status.prayer)
                    Text(
                        text = stringResource(R.string.iqama_countdown_title, prayerName),
                        color = GoldSoft,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.countdownText,
                        color = Color.White,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                is ActivePrayerStatus.NextAdhan -> {
                    val prayerName = NotificationHelper.prayerLabel(context, status.prayer)
                    val targetFormatted = PrayerTimeCalculator.formatTime(
                        status.targetTime,
                        ZoneId.systemDefault(),
                        isArabic
                    )
                    Text(
                        text = stringResource(R.string.next_prayer),
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = prayerName,
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = targetFormatted,
                                color = GoldSoft,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.remaining_time),
                                color = Color.White.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = state.countdownText,
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                null -> Unit
            }
        }
    }
}

@Composable
private fun PrayerRowCard(
    item: PrayerTimeItem,
    isHighlighted: Boolean,
    isIqamaActive: Boolean,
    isArabic: Boolean,
    onCycleAlertMode: () -> Unit
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val prayerName = NotificationHelper.prayerLabel(context, item.type)
    val adhanFormatted = PrayerTimeCalculator.formatTime(item.adhanTime, zone, isArabic)
    val iqamaFormatted = item.iqamaTime?.let { PrayerTimeCalculator.formatTime(it, zone, isArabic) }

    val containerColor = when {
        isIqamaActive -> MaterialTheme.colorScheme.secondaryContainer
        isHighlighted -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHighlighted) 2.dp else 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Indicator dot
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isIqamaActive -> GoldAccent
                            isHighlighted -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    )
            )
            Spacer(Modifier.width(12.dp))

            // Prayer Name & Iqama subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = prayerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (iqamaFormatted != null) {
                    Text(
                        text = stringResource(R.string.iqama_label, iqamaFormatted),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Adhan Time
            Text(
                text = adhanFormatted,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.width(12.dp))

            // Alert Mode Quick Toggle Chip
            val alertText = when (item.alertMode) {
                AlertMode.ADHAN -> stringResource(R.string.alert_adhan)
                AlertMode.TAKBIR -> stringResource(R.string.alert_takbir)
                AlertMode.SILENT -> stringResource(R.string.alert_silent)
                AlertMode.OFF -> stringResource(R.string.alert_off)
            }
            val alertChipBg = when (item.alertMode) {
                AlertMode.ADHAN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                AlertMode.TAKBIR -> GoldAccent.copy(alpha = 0.16f)
                AlertMode.SILENT -> MaterialTheme.colorScheme.surfaceVariant
                AlertMode.OFF -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            }
            val alertChipFg = when (item.alertMode) {
                AlertMode.ADHAN -> MaterialTheme.colorScheme.primary
                AlertMode.TAKBIR -> GoldAccent
                AlertMode.SILENT -> MaterialTheme.colorScheme.onSurfaceVariant
                AlertMode.OFF -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = alertChipBg,
                modifier = Modifier.clickable { onCycleAlertMode() }
            ) {
                Text(
                    text = alertText,
                    color = alertChipFg,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
