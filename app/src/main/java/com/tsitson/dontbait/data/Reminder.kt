package com.tsitson.dontbait.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tsitson.dontbait.BaitApp
import com.tsitson.dontbait.MainActivity
import com.tsitson.dontbait.R
import com.tsitson.dontbait.data.content.Story
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Вечернее напоминание: раз в сутки около семи вечера, и только если смена сегодня ещё не отработана.
 * Работает через WorkManager, поэтому переживает перезагрузку телефона.
 */
object Reminder {
    private const val WORK = "evening-shift"
    private const val CHANNEL = "shift"
    private const val HOUR = 19

    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        var at = now.toLocalDate().atTime(HOUR, 0)
        if (!at.isAfter(now)) at = at.plusDays(1)
        val request = PeriodicWorkRequestBuilder<ShiftWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(Duration.between(now, at).toMinutes(), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel(context: Context) = WorkManager.getInstance(context).cancelUniqueWork(WORK)

    fun canNotify(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Показать уведомление; текст зависит от того, какой день сюжета впереди. */
    fun show(context: Context, title: String, text: String) {
        if (!canNotify(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Смена", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Вечернее напоминание, если смена ещё не отработана"
        })
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, "shift").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setColor(0xFF0F6E6A.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(1, n)
    }

    /** Текст для игрока: сюжетный день или свободная смена. */
    fun message(storyDay: Int): Pair<String, String> {
        val next = Story.day(storyDay + 1)
        return if (next != null) "Капитан Рейес ждёт: день ${next.number}" to "«${next.title}». Пять минут, три документа и одна переписка."
        else "Ночная смена открыта" to "Мошенники не берут выходных. Три документа и одна переписка, пока не забылось."
    }
}

class ShiftWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = (applicationContext as BaitApp).repository
        if (!repo.prefs.reminder) return Result.success()
        val id = repo.prefs.session.value ?: return Result.success()
        val user = repo.observeUser(id).first() ?: return Result.success()
        if (user.shiftDoneDay == LocalDate.now().toEpochDay()) return Result.success()
        val (title, text) = Reminder.message(repo.prefs.storyDay(id))
        Reminder.show(applicationContext, title, text)
        return Result.success()
    }
}
