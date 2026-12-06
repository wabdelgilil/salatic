package com.salatic.app.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.salatic.app.R
import com.salatic.app.data.local.CitiesRepository
import com.salatic.app.data.model.AdhanSoundOption
import com.salatic.app.data.model.CalculationMethodOption
import com.salatic.app.data.model.City
import com.salatic.app.data.model.LanguageOption
import com.salatic.app.data.model.MadhabOption
import com.salatic.app.data.model.PrayerType
import com.salatic.app.data.model.ThemeOption
import com.salatic.app.data.model.UserPreferences
import com.salatic.app.service.NotificationHelper
import com.salatic.app.service.PlaybackState
import com.salatic.app.service.PrayerAlarmScheduler

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    playbackState: PlaybackState,
    onBack: () -> Unit,
    onDetectLocation: () -> Unit,
    onSelectCity: (City) -> Unit,
    onSelectMethod: (CalculationMethodOption) -> Unit,
    onSelectMadhab: (MadhabOption) -> Unit,
    onSelectAdhanSound: (AdhanSoundOption) -> Unit,
    onPreviewAdhan: () -> Unit,
    onPreviewIqama: () -> Unit,
    onToggleIqama: (Boolean) -> Unit,
    onChangeIqamaMinutes: (PrayerType, Int) -> Unit,
    onChangeManualOffset: (PrayerType, Int) -> Unit,
    onToggleFlip: (Boolean) -> Unit,
    onToggleVibrate: (Boolean) -> Unit,
    onStartFlipTest: () -> Unit,
    onStopAudio: () -> Unit,
    onSelectTheme: (ThemeOption) -> Unit,
    onSelectLanguage: (LanguageOption) -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val isArabic = LocalConfiguration.current.locales[0].language == "ar"

    var showCityDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var showOffsetsDialog by remember { mutableStateOf(false) }

    val hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    val hasExactAlarmPermission = PrayerAlarmScheduler.canScheduleExactAlarms(context)
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val isIgnoringBatteryOpt = powerManager.isIgnoringBatteryOptimizations(context.packageName)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Flip to Silence (Signature Feature at Top!)
            item {
                SettingsSectionCard(title = stringResource(R.string.section_flip)) {
                    SwitchRow(
                        title = stringResource(R.string.enable_flip_to_silence),
                        subtitle = stringResource(R.string.flip_description),
                        checked = prefs.flipToSilenceEnabled,
                        onCheckedChange = onToggleFlip
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SwitchRow(
                        title = stringResource(R.string.vibrate_on_flip),
                        checked = prefs.vibrateOnFlip,
                        onCheckedChange = onToggleVibrate
                    )
                    Spacer(Modifier.height(10.dp))

                    when (playbackState) {
                        is PlaybackState.Playing -> {
                            Text(
                                text = stringResource(R.string.test_flip_active),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onStopAudio,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.stop_sound))
                            }
                        }

                        is PlaybackState.SilencedByFlip -> {
                            Text(
                                text = stringResource(R.string.test_flip_success),
                                color = Color(0xFF15803D),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = onStartFlipTest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.test_flip_button))
                            }
                        }

                        PlaybackState.Idle -> {
                            Button(
                                onClick = onStartFlipTest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.test_flip_button))
                            }
                        }
                    }
                }
            }

            // 2. Iqama Settings
            item {
                SettingsSectionCard(title = stringResource(R.string.section_iqama)) {
                    SwitchRow(
                        title = stringResource(R.string.enable_iqama),
                        checked = prefs.iqamaEnabled,
                        onCheckedChange = onToggleIqama
                    )
                    if (prefs.iqamaEnabled) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        PrayerType.obligatoryPrayers.forEach { prayer ->
                            val mins = prefs.iqamaMinutesFor(prayer)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = NotificationHelper.prayerLabel(context, prayer),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = { onChangeIqamaMinutes(prayer, (mins - 1).coerceAtLeast(0)) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("-")
                                    }
                                    Text(
                                        text = if (mins == 0) {
                                            stringResource(R.string.iqama_off)
                                        } else {
                                            stringResource(R.string.iqama_minutes_suffix, mins)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                    OutlinedButton(
                                        onClick = { onChangeIqamaMinutes(prayer, (mins + 1).coerceAtMost(60)) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("+")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Adhan & Audio
            item {
                SettingsSectionCard(title = stringResource(R.string.section_audio)) {
                    Text(
                        text = stringResource(R.string.adhan_sound),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.adhanSound == AdhanSoundOption.ADHAN_SOFT,
                            onClick = { onSelectAdhanSound(AdhanSoundOption.ADHAN_SOFT) },
                            label = { Text(stringResource(R.string.sound_adhan_soft)) }
                        )
                        FilterChip(
                            selected = prefs.adhanSound == AdhanSoundOption.TAKBIR_SHORT,
                            onClick = { onSelectAdhanSound(AdhanSoundOption.TAKBIR_SHORT) },
                            label = { Text(stringResource(R.string.sound_takbir_short)) }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPreviewAdhan,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.test_adhan_sound))
                        }
                        OutlinedButton(
                            onClick = onPreviewIqama,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.test_iqama_sound))
                        }
                    }
                }
            }

            // 4. Location & Calculation
            item {
                SettingsSectionCard(title = stringResource(R.string.section_location)) {
                    SettingsClickRow(
                        title = stringResource(R.string.current_city),
                        value = prefs.displayCity(isArabic),
                        onClick = { showCityDialog = true }
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDetectLocation,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.auto_detect_network))
                        }
                        OutlinedButton(
                            onClick = { showCityDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.choose_city_manual))
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingsClickRow(
                        title = stringResource(R.string.calculation_method),
                        value = methodLabel(prefs.calculationMethod),
                        onClick = { showMethodDialog = true }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text(
                        text = stringResource(R.string.madhab_label),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.madhab == MadhabOption.SHAFI,
                            onClick = { onSelectMadhab(MadhabOption.SHAFI) },
                            label = { Text(stringResource(R.string.madhab_shafi)) }
                        )
                        FilterChip(
                            selected = prefs.madhab == MadhabOption.HANAFI,
                            onClick = { onSelectMadhab(MadhabOption.HANAFI) },
                            label = { Text(stringResource(R.string.madhab_hanafi)) }
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingsClickRow(
                        title = stringResource(R.string.manual_adjustment),
                        value = "±",
                        onClick = { showOffsetsDialog = true }
                    )
                }
            }

            // 5. General & Permissions
            item {
                SettingsSectionCard(title = stringResource(R.string.section_general)) {
                    Text(
                        text = stringResource(R.string.language_label),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.language == LanguageOption.SYSTEM,
                            onClick = { onSelectLanguage(LanguageOption.SYSTEM) },
                            label = { Text(stringResource(R.string.language_system)) }
                        )
                        FilterChip(
                            selected = prefs.language == LanguageOption.AR,
                            onClick = { onSelectLanguage(LanguageOption.AR) },
                            label = { Text(stringResource(R.string.language_ar)) }
                        )
                        FilterChip(
                            selected = prefs.language == LanguageOption.EN,
                            onClick = { onSelectLanguage(LanguageOption.EN) },
                            label = { Text(stringResource(R.string.language_en)) }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    Text(
                        text = stringResource(R.string.theme_label),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.theme == ThemeOption.SYSTEM,
                            onClick = { onSelectTheme(ThemeOption.SYSTEM) },
                            label = { Text(stringResource(R.string.theme_system)) }
                        )
                        FilterChip(
                            selected = prefs.theme == ThemeOption.LIGHT,
                            onClick = { onSelectTheme(ThemeOption.LIGHT) },
                            label = { Text(stringResource(R.string.theme_light)) }
                        )
                        FilterChip(
                            selected = prefs.theme == ThemeOption.DARK,
                            onClick = { onSelectTheme(ThemeOption.DARK) },
                            label = { Text(stringResource(R.string.theme_dark)) }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    SettingsClickRow(
                        title = stringResource(R.string.notification_permission_title),
                        value = stringResource(
                            if (hasNotificationPermission) R.string.permission_granted else R.string.permission_needed
                        ),
                        onClick = {
                            if (!hasNotificationPermission) onRequestNotificationPermission()
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    SettingsClickRow(
                        title = stringResource(R.string.exact_alarm_permission_title),
                        value = stringResource(
                            if (hasExactAlarmPermission) R.string.permission_granted else R.string.permission_needed
                        ),
                        onClick = {
                            if (!hasExactAlarmPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    SettingsClickRow(
                        title = stringResource(R.string.battery_opt_title),
                        value = stringResource(
                            if (isIgnoringBatteryOpt) R.string.permission_granted else R.string.permission_needed
                        ),
                        onClick = {
                            if (!isIgnoringBatteryOpt) {
                                runCatching {
                                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showCityDialog) {
        CityPickerDialog(
            isArabic = isArabic,
            onDismiss = { showCityDialog = false },
            onSelectCity = {
                onSelectCity(it)
                showCityDialog = false
            }
        )
    }

    if (showMethodDialog) {
        AlertDialog(
            onDismissRequest = { showMethodDialog = false },
            title = { Text(stringResource(R.string.calculation_method)) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(CalculationMethodOption.entries) { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectMethod(option)
                                    showMethodDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.calculationMethod == option,
                                onClick = {
                                    onSelectMethod(option)
                                    showMethodDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(methodLabel(option))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMethodDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showOffsetsDialog) {
        AlertDialog(
            onDismissRequest = { showOffsetsDialog = false },
            title = { Text(stringResource(R.string.manual_adjustment)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrayerType.entries.forEach { prayer ->
                        val offset = prefs.manualOffsetFor(prayer)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(NotificationHelper.prayerLabel(context, prayer))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { onChangeManualOffset(prayer, offset - 1) },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.height(32.dp)
                                ) { Text("-") }
                                Text(
                                    text = if (offset > 0) "+$offset" else "$offset",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                                OutlinedButton(
                                    onClick = { onChangeManualOffset(prayer, offset + 1) },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.height(32.dp)
                                ) { Text("+") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOffsetsDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}

@Composable
fun CityPickerDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSelectCity: (City) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) { CitiesRepository.search(query) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_city_manual)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_city_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(filtered) { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCity(city) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = city.displayFull(isArabic),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsClickRow(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun methodLabel(option: CalculationMethodOption): String = when (option) {
    CalculationMethodOption.UMM_AL_QURA -> stringResource(R.string.method_umm_al_qura)
    CalculationMethodOption.EGYPTIAN -> stringResource(R.string.method_egyptian)
    CalculationMethodOption.MWL -> stringResource(R.string.method_mwl)
    CalculationMethodOption.KARACHI -> stringResource(R.string.method_karachi)
    CalculationMethodOption.ISNA -> stringResource(R.string.method_isna)
    CalculationMethodOption.DUBAI -> stringResource(R.string.method_dubai)
    CalculationMethodOption.QATAR -> stringResource(R.string.method_qatar)
    CalculationMethodOption.KUWAIT -> stringResource(R.string.method_kuwait)
    CalculationMethodOption.TURKEY -> stringResource(R.string.method_turkey)
}
