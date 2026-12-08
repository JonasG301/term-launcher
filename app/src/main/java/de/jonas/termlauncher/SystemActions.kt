package de.jonas.termlauncher

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.WallpaperManager
import android.graphics.Bitmap
import android.app.role.RoleManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object SystemActions {

    private fun start(context: Context, intent: Intent): Boolean = runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    fun openAlarms(context: Context) = start(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))

    fun openCalendar(context: Context): Boolean {
        val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        ContentUris.appendId(uri, System.currentTimeMillis())
        return start(context, Intent(Intent.ACTION_VIEW, uri.build()))
    }

    fun setTimer(context: Context, minutes: Int) = start(
        context,
        Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
    )

    fun wifi(context: Context) = start(context, Intent(Settings.Panel.ACTION_WIFI))
    fun bluetooth(context: Context) = start(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun settings(context: Context) = start(context, Intent(Settings.ACTION_SETTINGS))
    fun chooseLauncher(context: Context) = start(context, Intent(Settings.ACTION_HOME_SETTINGS))

    fun isDefaultLauncher(context: Context): Boolean =
        context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) ?: true

    /** Nicht offizielles API, funktioniert aber auf Pixel-Geräten. */
    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotifications(context: Context) {
        runCatching {
            val service = context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager")
                .getMethod("expandNotificationsPanel")
                .invoke(service)
        }
    }

    /** "wecker 06:30" (heute/morgen) oder "wecker mo 06:30" */
    fun nextAlarm(context: Context): String? {
        val trigger = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime ?: return null
        val time = Instant.ofEpochMilli(trigger).atZone(ZoneId.systemDefault())
        val today = LocalDate.now()
        val clock = time.format(DateTimeFormatter.ofPattern("HH:mm"))
        return when (time.toLocalDate()) {
            today, today.plusDays(1) -> "wecker $clock"
            else -> "wecker " + time.format(DateTimeFormatter.ofPattern("EE", Locale.GERMAN)).lowercase().removeSuffix(".") + " $clock"
        }
    }

    /**
     * Setzt das Home-Hintergrundbild auf eine Vollfarbe, damit beim Öffnen
     * der App-Übersicht kein Foto aufblitzt. Der Sperrbildschirm bleibt unverändert.
     */
    fun setSolidWallpaper(context: Context, color: Int): Boolean = runCatching {
        val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        WallpaperManager.getInstance(context).setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
    }.isSuccess
}
