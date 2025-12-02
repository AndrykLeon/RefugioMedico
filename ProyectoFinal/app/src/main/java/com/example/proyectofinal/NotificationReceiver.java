package com.example.proyectofinal;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

public class NotificationReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationHelper.createNotificationChannel(context);


        String lastUploadTime = NotificationHelper.getLastUploadTime(context);


        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new NotificationCompat.Builder(context, "recordatorio_firebase_channel")
                .setSmallIcon(R.drawable.logofinal)
                .setContentTitle("Recordatorio de Firebase")
                .setContentText("No olvides subir tus datos a Firebase!!")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("No olvides subir tus datos a Firebase!!\n\n" +
                                "Tu última subida fue a las:\n" + lastUploadTime))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build();

        // Mostrar la notificación
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(NotificationHelper.NOTIFICATION_ID, notification);

        // Reprogramar para mañana a la misma hora
        NotificationHelper.scheduleDailyNotification(context);
    }
}