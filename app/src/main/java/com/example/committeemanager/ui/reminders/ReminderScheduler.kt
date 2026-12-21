package com.example.committeemanager.ui.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.committeemanager.R
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.ui.committee.CommitteeDetailsActivity
import com.example.committeemanager.ui.qura.QuraLogic
import java.util.Calendar

/** What the user picked on the Reminders screen. */
data class ReminderSettings(
    val twoDaysBefore: Boolean = true,
    val oneDayBefore: Boolean = true,
    val quraDay: Boolean = true,
    val hour: Int = 9,
    val minute: Int = 0,
) {
    val anyEnabled get() = twoDaysBefore || oneDayBefore || quraDay

    /** Days before the due date that should ring. */
    val offsets: List<Int>
        get() = listOfNotNull(2.takeIf { twoDaysBefore }, 1.takeIf { oneDayBefore }, 0.takeIf { quraDay })

    companion object {
        private const val PREFS = "reminder_settings"

        fun load(context: Context): ReminderSettings {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return ReminderSettings(
                twoDaysBefore = p.getBoolean("two_days", true),
                oneDayBefore = p.getBoolean("one_day", true),
                quraDay = p.getBoolean("qura_day", true),
                hour = p.getInt("hour", 9),
                minute = p.getInt("minute", 0),
            )
        }

        fun save(context: Context, settings: ReminderSettings) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("two_days", settings.twoDaysBefore)
                .putBoolean("one_day", settings.oneDayBefore)
                .putBoolean("qura_day", settings.quraDay)
                .putInt("hour", settings.hour)
                .putInt("minute", settings.minute)
                .apply()
        }
    }
}

/**
 * Keeps one alarm set: the next reminder across all committees. When it rings, the receiver
 * posts the notification and schedules the following one.
 */
object ReminderScheduler {

    private const val CHANNEL_ID = "payment_reminders"
    private const val REQUEST_CODE = 4100
    const val EXTRA_COMMITTEE_ID = "extra_committee_id"
    const val EXTRA_DAYS_BEFORE = "extra_days_before"

    private data class Next(val time: Long, val committeeId: String, val daysBefore: Int)

    fun scheduleNext(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val settings = ReminderSettings.load(context)
        alarmManager.cancel(pendingIntent(context, null))
        if (!settings.anyEnabled) return

        val now = System.currentTimeMillis()
        var next: Next? = null
        CommitteeRepository(context).getCommittees().forEach { committee ->
            val firstMonth = QuraLogic.currentMonthIndex(committee)
            for (month in firstMonth until QuraLogic.monthCount(committee)) {
                for (days in settings.offsets) {
                    val at = QuraLogic.dueDate(committee, month).apply {
                        add(Calendar.DAY_OF_MONTH, -days)
                        set(Calendar.HOUR_OF_DAY, settings.hour)
                        set(Calendar.MINUTE, settings.minute)
                    }.timeInMillis
                    if (at > now && (next == null || at < next!!.time)) next = Next(at, committee.id, days)
                }
                // Months are in order, so the first month with a future reminder is enough.
                if (next?.committeeId == committee.id) break
            }
        }
        val target = next ?: return
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.time, pendingIntent(context, target))
    }

    private fun pendingIntent(context: Context, next: Next?): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        if (next != null) {
            intent.putExtra(EXTRA_COMMITTEE_ID, next.committeeId)
            intent.putExtra(EXTRA_DAYS_BEFORE, next.daysBefore)
        }
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT)
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    fun notify(context: Context, committeeId: String, daysBefore: Int) {
        val committee = CommitteeRepository(context).getCommittees().firstOrNull { it.id == committeeId } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val title = when (daysBefore) {
            0 -> context.getString(R.string.notif_due_today)
            1 -> context.getString(R.string.notif_due_tomorrow)
            else -> context.getString(R.string.notif_due_in_days, daysBefore)
        }
        val month = QuraLogic.currentMonthIndex(committee)
        val body = context.getString(
            R.string.reminder_preview_body,
            committee.name,
            QuraLogic.formatRs(QuraLogic.monthlyAmount(committee)),
            QuraLogic.format(QuraLogic.dueDate(committee, month), "d MMM"),
        )
        val open = PendingIntent.getActivity(
            context, committeeId.hashCode(),
            Intent(context, CommitteeDetailsActivity::class.java)
                .putExtra(CommitteeDetailsActivity.EXTRA_COMMITTEE_ID, committeeId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(committeeId.hashCode() + daysBefore, notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val committeeId = intent.getStringExtra(ReminderScheduler.EXTRA_COMMITTEE_ID)
        if (committeeId != null) {
            ReminderScheduler.notify(context, committeeId, intent.getIntExtra(ReminderScheduler.EXTRA_DAYS_BEFORE, 1))
        }
        ReminderScheduler.scheduleNext(context)
    }
}

/** Alarms are cleared on reboot; set the next one again. */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) ReminderScheduler.scheduleNext(context)
    }
}
