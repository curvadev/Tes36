package com.curva.ppob;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        Map<String, String> dataPayload = remoteMessage.getData();

        // Pengaman khusus APK Admin: blokir semua notifikasi saat posisi LOGOUT
        if (getPackageName().toLowerCase().contains("admin")) {
            SharedPreferences prefs = getSharedPreferences("CurvaPrefs", MODE_PRIVATE);
            boolean isAdminLoggedIn = prefs.getBoolean("is_admin_logged_in", false);
            if (!isAdminLoggedIn) {
                return;
            }

            // Pastikan notifikasi sesuai dengan tenant yang sedang aktif login
            if (dataPayload != null && dataPayload.containsKey("tenant_id")) {
                String incomingTid = dataPayload.get("tenant_id");
                String savedTid = prefs.getString("admin_tenant_id", "");
                if (incomingTid != null && !incomingTid.isEmpty()
                        && savedTid != null && !savedTid.isEmpty()
                        && !savedTid.equals(incomingTid)) {
                    return;
                }
            }
        }

        String title = "";
        String body = "";

        if (remoteMessage.getNotification() != null) {
            title = remoteMessage.getNotification().getTitle();
            body = remoteMessage.getNotification().getBody();
        }

        if (dataPayload != null && dataPayload.size() > 0) {
            if (title == null || title.isEmpty()) title = dataPayload.get("title");
            if (body == null || body.isEmpty()) body = dataPayload.get("body");
        }

        if (title != null && !title.isEmpty() && body != null && !body.isEmpty()) {
            sendNotification(title, body, dataPayload);
        }
    }

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
    }

    private Bitmap getBitmapFromUrl(String imageUrl) {
        try {
            URL url = new URL(imageUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setDoInput(true);
            connection.connect();
            InputStream input = connection.getInputStream();
            return BitmapFactory.decodeStream(input);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private int getNotificationIcon() {
        int iconId = getResources().getIdentifier("ic_launcher", "mipmap", getPackageName());
        if (iconId == 0) {
            iconId = getResources().getIdentifier("ic_launcher", "drawable", getPackageName());
        }
        if (iconId == 0) {
            iconId = android.R.drawable.ic_dialog_info;
        }
        return iconId;
    }

    private void sendNotification(String title, String messageBody, Map<String, String> data) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        String imageUrl = "";
        if (data != null) {
            for (Map.Entry<String, String> entry : data.entrySet()) {
                intent.putExtra(entry.getKey(), entry.getValue());
            }
            if (data.containsKey("image_url")) {
                imageUrl = data.get("image_url");
            }
        }

        Bitmap imageBitmap = null;
        if (imageUrl != null && !imageUrl.isEmpty()) {
            imageBitmap = getBitmapFromUrl(imageUrl);
        }

        int pendingFlags = PendingIntent.FLAG_ONE_SHOT;
        if (Build.VERSION.SDK_INT >= 23) {
            pendingFlags = PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE;
        }
        int requestCode = (int) (System.currentTimeMillis() & 0xfffffff);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, requestCode, intent, pendingFlags);

        String channelId = getPackageName() + "_popup_v1";
        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        int smallIcon = getNotificationIcon();
        Notification notification;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Notifikasi Transaksi", NotificationManager.IMPORTANCE_HIGH);
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 500, 200, 500});
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }

            android.app.Notification.Builder builder = new android.app.Notification.Builder(this, channelId)
                .setSmallIcon(smallIcon)
                .setContentTitle(title)
                .setContentText(messageBody)
                .setAutoCancel(true)
                .setSound(defaultSoundUri)
                .setContentIntent(pendingIntent);

            if (imageBitmap != null) {
                builder.setStyle(new android.app.Notification.BigPictureStyle()
                                 .bigPicture(imageBitmap)
                                 .bigLargeIcon((Bitmap) null));
            } else {
                builder.setStyle(new android.app.Notification.BigTextStyle()
                                 .bigText(messageBody));
            }
            notification = builder.build();
        } else {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(smallIcon)
                .setContentTitle(title)
                .setContentText(messageBody)
                .setAutoCancel(true)
                .setSound(defaultSoundUri)
                .setVibrate(new long[]{0, 500, 200, 500})
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(pendingIntent);

            if (imageBitmap != null) {
                builder.setStyle(new NotificationCompat.BigPictureStyle()
                                 .bigPicture(imageBitmap)
                                 .bigLargeIcon((Bitmap) null));
            } else {
                builder.setStyle(new NotificationCompat.BigTextStyle()
                                 .bigText(messageBody));
            }
            notification = builder.build();
        }

        if (notificationManager != null) {
            notificationManager.notify(requestCode, notification);
        }
    }
}
