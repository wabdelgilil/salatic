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
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.salatic.app.MainActivity
import com.salatic.app.R
import com.salatic.app.data.calculator.PrayerTimeCalculator
import com.salatic.app.data.local.SettingsDataStore
import com.salatic.app.data.model.ActivePrayerStatus
import com.salatic.app.data.model.PrayerType
import com.salatic.app.service.NotificationHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WidgetPrayerColumn(
    val name: String,
    val time: String,
    val isHighlighted: Boolean
)

class FullScheduleWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = SettingsDataStore(context).getPreferences()
        val zone = ZoneId.systemDefault()
        val todayDate = LocalDate.now(zone)
        val today = PrayerTimeCalculator.calculateDay(todayDate, prefs)
        val tomorrow = PrayerTimeCalculator.calculateDay(todayDate.plusDays(1), prefs)
        val status = PrayerTimeCalculator.getActiveStatus(Instant.now(), today, tomorrow)
        val isArabic = context.resources.configuration.locales[0].language == "ar"

        val city = prefs.displayCity(isArabic)
        val hijri = PrayerTimeCalculator.formatHijriDate(todayDate, isArabic)
        val isIqama = status is ActivePrayerStatus.IqamaCountdown

        val activePrayer = when (status) {
            is ActivePrayerStatus.IqamaCountdown -> status.prayer
            is ActivePrayerStatus.NextAdhan -> status.prayer
        }

        val statusBanner = when (status) {
            is ActivePrayerStatus.IqamaCountdown -> {
                val pName = NotificationHelper.prayerLabel(context, status.prayer)
                val iqamaTime = PrayerTimeCalculator.formatTime(status.iqamaTime, zone, isArabic)
                context.getString(R.string.status_iqama_title, pName, iqamaTime)
            }
            is ActivePrayerStatus.NextAdhan -> {
                val pName = NotificationHelper.prayerLabel(context, status.prayer)
                val adhanTime = PrayerTimeCalculator.formatTime(status.targetTime, zone, isArabic)
                context.getString(R.string.status_next_prayer_title, pName, adhanTime)
            }
        }

        // Compact 12-hour format without AM/PM so all 5 prayers fit cleanly on one row
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val shortFormatter = DateTimeFormatter.ofPattern("h:mm", locale).withZone(zone)

        val columns = PrayerType.obligatoryPrayers.map { type ->
            val item = today.items.first { it.type == type }
            WidgetPrayerColumn(
                name = NotificationHelper.prayerLabel(context, type),
                time = shortFormatter.format(item.adhanTime),
                isHighlighted = type == activePrayer
            )
        }

        provideContent {
            FullScheduleContent(
                city = city,
                hijri = hijri,
                statusBanner = statusBanner,
                isIqama = isIqama,
                columns = columns
            )
        }
    }

    @Composable
    private fun FullScheduleContent(
        city: String,
        hijri: String,
        statusBanner: String,
        isIqama: Boolean,
        columns: List<WidgetPrayerColumn>
    ) {
        val bgColor = if (isIqama) Color(0xFF78350F) else Color(0xFF1E3A8A)
        val highlightBg = if (isIqama) Color(0xFF92400E) else Color(0xFF1D4ED8)
        val accentColor = Color(0xFFFDE68A)
        val softText = Color(0xFFDBEAFE)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bgColor)
                .cornerRadius(18.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Top Row: City + Hijri Date
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = city,
                    style = TextStyle(
                        color = ColorProvider(accentColor),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = hijri,
                    style = TextStyle(
                        color = ColorProvider(softText),
                        fontSize = 11.sp
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            // Status Banner (Next Prayer or Active Iqama)
            Text(
                text = statusBanner,
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            // 5 Obligatory Prayers Row
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                columns.forEach { col ->
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(if (col.isHighlighted) highlightBg else Color.Transparent)
                            .cornerRadius(10.dp)
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = col.name,
                            style = TextStyle(
                                color = ColorProvider(if (col.isHighlighted) accentColor else softText),
                                fontSize = 11.sp,
                                fontWeight = if (col.isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(3.dp))
                        Text(
                            text = col.time,
                            style = TextStyle(
                                color = ColorProvider(if (col.isHighlighted) Color.White else Color(0xFFE2E8F0)),
                                fontSize = 13.sp,
                                fontWeight = if (col.isHighlighted) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                }
            }
        }
    }
}

class FullScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FullScheduleWidget()
}
