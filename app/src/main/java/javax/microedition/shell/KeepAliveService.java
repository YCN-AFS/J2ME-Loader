package javax.microedition.shell;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import ru.playsoftware.j2meloader.R;

/**
 * Foreground service that lives in the process of one running MIDlet. Without it the system treats a game that is
 * not on screen as a cached process and may kill it at any time.
 */
public class KeepAliveService extends Service {
	private static final String CHANNEL_ID = "keep_alive";
	private static final String EXTRA_TITLE = "title";
	private static final int NOTIFICATION_ID_BASE = 7100;

	public static class Slot1 extends KeepAliveService {
		@Override
		int slot() {
			return 1;
		}
	}

	public static class Slot2 extends KeepAliveService {
		@Override
		int slot() {
			return 2;
		}
	}

	public static class Slot3 extends KeepAliveService {
		@Override
		int slot() {
			return 3;
		}
	}

	int slot() {
		return 0;
	}

	static void start(MicroActivity activity, String title) {
		Intent intent = new Intent(activity, MidletSlots.serviceClass(MidletSlots.slotOf(activity)));
		intent.putExtra(EXTRA_TITLE, title);
		ContextCompat.startForegroundService(activity, intent);
	}

	static void stop(MicroActivity activity) {
		activity.stopService(new Intent(activity, MidletSlots.serviceClass(MidletSlots.slotOf(activity))));
	}

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		String title = intent != null ? intent.getStringExtra(EXTRA_TITLE) : null;
		if (title == null) {
			title = getString(R.string.app_name);
		}
		NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
					getString(R.string.keep_alive_channel), NotificationManager.IMPORTANCE_LOW));
		}
		Intent open = new Intent(this, MidletSlots.activityClass(slot()));
		open.setAction(Intent.ACTION_MAIN);
		open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
		PendingIntent content = PendingIntent.getActivity(this, slot(), open,
				PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
		Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
				.setSmallIcon(R.drawable.ic_notification_game)
				.setContentTitle(title)
				.setContentText(getString(R.string.keep_alive_running))
				.setContentIntent(content)
				.setOngoing(true)
				.setOnlyAlertOnce(true)
				.setPriority(NotificationCompat.PRIORITY_LOW)
				.build();
		int id = NOTIFICATION_ID_BASE + slot();
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
		} else {
			startForeground(id, notification);
		}
		return START_NOT_STICKY;
	}

	@Nullable
	@Override
	public IBinder onBind(Intent intent) {
		return null;
	}
}
