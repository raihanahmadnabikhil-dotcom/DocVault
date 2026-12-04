package com.example.docvault;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.util.List;

public class ExpiryReminderWorker extends Worker {
    private static final String CHANNEL = "expiry_reminders";
    public ExpiryReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) { super(context, params); }
    @NonNull @Override public Result doWork() {
        Context context = getApplicationContext();
        if (!context.getSharedPreferences("docvault_notifications", Context.MODE_PRIVATE).getBoolean("enabled", true)) return Result.success();
        if (android.os.Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return Result.success();
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (android.os.Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(new NotificationChannel(CHANNEL, "Document expiry reminders", NotificationManager.IMPORTANCE_DEFAULT));
        List<Document> docs = DocumentDatabase.getInstance(context).documentDao().getAll();
        for (Document doc : docs) {
            long days = ExpiryCalculator.daysRemaining(doc.expiryDate);
            if (days == 30 || days == 7 || days == 1 || days == 0) {
                int id = doc.id * 10 + (int) days;
                manager.notify(id, new NotificationCompat.Builder(context, CHANNEL).setSmallIcon(com.example.docvault.R.mipmap.ic_launcher).setContentTitle("DocVault — Document Reminder").setContentText("A document is approaching its expiry date. Open DocVault to review it.").setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_DEFAULT).build());
            }
        }
        return Result.success();
    }
}
