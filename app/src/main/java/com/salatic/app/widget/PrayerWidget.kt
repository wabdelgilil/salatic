package com.salatic.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.salatic.app.MainActivity
import com.salatic.app.R
import com.salatic.app.data.calculator.PrayerTimeCalculator
import com.salatic.app.data.local.SettingsDataStore
import com.salatic.app.data.model.ActivePrayerStatus
import com.salatic.app.service.NotificationHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class PrayerWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = SettingsDataStore(context).getPreferences()
        val zone = ZoneId.systemDefault()
        val todayDate = LocalDate.now(zone)
        val today = PrayerTimeCalculator.calculateDay(todayDate, prefs)
        val tomorrow = PrayerTimeCalculator.calculateDay(todayDate.plusDays(1), prefs)
        val status = PrayerTimeCalculator.getActiveStatus(Instant.now(), today, tomorrow)
        val isArabic = context.resources.configuration.locales[0].language == "ar"

        val city = prefs.displayCity(isArabic)
        val (subtitle, prayerName, timeText) = when (status) {
            is ActivePrayerStatus.IqamaCountdown -> {
                val pName = NotificationHelper.prayerLabel(context, status.prayer)
                Triple(
                    context.getString(R.string.iqama_countdown_title, pName),
                    pName,
                    PrayerTimeCalculator.formatTime(status.iqamaTime, zone, isArabic)
                )
            }
            is ActivePrayerStatus.NextAdhan -> {
                val pName = NotificationHelper.prayerLabel(context, status.prayer)
                Triple(
                    context.getString(R.string.next_prayer),
                    pName,
                    PrayerTimeCalculator.formatTime(status.targetTime, zone, isArabic)
                )
            }
        }

        provideContent {
            WidgetContent(
                city = city,
                subtitle = subtitle,
                prayerName = prayerName,
                timeText = timeText,
                isIqama = status is ActivePrayerStatus.IqamaCountdown
            )
        }
    }

    @Composable
    private fun WidgetContent(
        city: String,
        subtitle: String,
        prayerName: String,
        timeText: String,
        isIqama: Boolean
    ) {
        val bgColor = if (isIqama) Color(0xFF78350F) else Color(0xFF1E3A8A)
        val accentColor = Color(0xFFFDE68A)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bgColor)
                .cornerRadius(16.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFDBEAFE)),
                        fontSize = 12.sp
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = city,
                    style = TextStyle(
                        color = ColorProvider(accentColor),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = prayerName,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.width(12.dp))
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = timeText,
                    style = TextStyle(
                        color = ColorProvider(accentColor),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

class PrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerWidget()
}

object PrayerWidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching {
            val manager = GlanceAppWidgetManager(context)
            if (manager.getGlanceIds(PrayerWidget::class.java).isNotEmpty()) {
                PrayerWidget().updateAll(context)
            }
            if (manager.getGlanceIds(FullScheduleWidget::class.java).isNotEmpty()) {
                FullScheduleWidget().updateAll(context)
            }
        }
    }
}
