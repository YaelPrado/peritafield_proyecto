package com.personal.peritafield.features.notifications.data.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.personal.peritafield.MainActivity
import com.personal.peritafield.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Canal y notificaciones de los traspasos del flujo (cierre, asignación, entrega, conclusión). */
@Singleton
class NotificationHelper @Inject constructor(@ApplicationContext private val context: Context) {

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val channel = NotificationChannel(CHANNEL_ID, "Flujo de expedientes", NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = "Avisos cuando un expediente cambia de etapa" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** [caseId] llega en los datos del mensaje; al tocar la notificación, MainActivity lo recibe como extra. */
    fun show(title: String, body: String, caseId: String?) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return   // sin permiso: se omite en silencio

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            caseId?.let { putExtra(EXTRA_CASE_ID, it) }
        }
        val pending = PendingIntent.getActivity(
            context, caseId.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify((caseId ?: title).hashCode(), notification)
    }

    companion object {
        const val CHANNEL_ID = "case_flow"
        const val EXTRA_CASE_ID = "caseId"
    }
}
