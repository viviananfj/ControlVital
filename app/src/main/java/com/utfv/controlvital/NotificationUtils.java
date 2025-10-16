package com.utfv.controlvital;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import com.utfv.controlvital.R;

public class NotificationUtils {

    private static final String CHANNEL_ID = "MEDICAMENTO_CHANNEL";
    private static final int NOTIFICATION_ID = 1001;

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Recordatorios de Medicamentos";
            String description = "Alertas de tomas programadas";
            int importance = NotificationManager.IMPORTANCE_HIGH;

            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }


    public static void mostrarNotificacionToma(Context context, String id, String nombre, String hora24H) {
        createNotificationChannel(context);

        int uniqueNotificationId = NOTIFICATION_ID + (id + hora24H).hashCode();

        // abrir la app al tocar la notificación
        Intent resultIntent = new Intent(context, PantallaPrincipalActivity.class);
        resultIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent resultPendingIntent = PendingIntent.getActivity(
                context,
                uniqueNotificationId,
                resultIntent,
                PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.logo) // asegúrate de tener este recurso
                .setContentTitle("Toma de Medicamento Pendiente")
                .setContentText(nombre + " programado a las " + hora24H + " está pendiente.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(resultPendingIntent) // abre la app al tocar
                .setAutoCancel(true); // se cierra la notificación al tocarla

        // mostrar la notificación
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        notificationManager.notify(uniqueNotificationId, builder.build());
    }


    public static void cancelarNotificacion(Context context, int notificationId) {
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        notificationManager.cancel(notificationId);
    }
}


