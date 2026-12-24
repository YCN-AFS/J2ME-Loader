package javax.microedition.shell;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.util.List;

import ru.playsoftware.j2meloader.R;
import ru.playsoftware.j2meloader.config.Config;

import static ru.playsoftware.j2meloader.util.Constants.KEY_MIDLET_NAME;
import static ru.playsoftware.j2meloader.util.Constants.KEY_START_ARGUMENTS;

/**
 * A MIDlet runtime keeps its state in statics and is killed together with its process, so every game that runs
 * at the same time needs a process of its own. Each slot is an activity + foreground service pair declared in
 * the manifest with its own process and task.
 */
public final class MidletSlots {
	public static final int COUNT = 4;
	private static final String[] PROCESS_SUFFIXES = {":midlet", ":midlet1", ":midlet2", ":midlet3"};

	public static class Activity1 extends MicroActivity {}

	public static class Activity2 extends MicroActivity {}

	public static class Activity3 extends MicroActivity {}

	private static final Class<?>[] ACTIVITIES = {
			MicroActivity.class, Activity1.class, Activity2.class, Activity3.class};
	private static final Class<?>[] SERVICES = {
			KeepAliveService.class, KeepAliveService.Slot1.class,
			KeepAliveService.Slot2.class, KeepAliveService.Slot3.class};

	private MidletSlots() {}

	static int slotOf(MicroActivity activity) {
		for (int i = 0; i < COUNT; i++) {
			if (ACTIVITIES[i] == activity.getClass()) {
				return i;
			}
		}
		return 0;
	}

	static Class<?> activityClass(int slot) {
		return ACTIVITIES[slot];
	}

	static Class<?> serviceClass(int slot) {
		return SERVICES[slot];
	}

	/** The task of the next running game after this one, or null when no other game is running. */
	private static ActivityManager.AppTask nextGameTask(Context context, int ownSlot) {
		ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
		if (am == null) {
			return null;
		}
		List<ActivityManager.AppTask> tasks = am.getAppTasks();
		for (int k = 1; k < COUNT; k++) {
			String className = ACTIVITIES[(ownSlot + k) % COUNT].getName();
			for (ActivityManager.AppTask task : tasks) {
				Intent base = task.getTaskInfo().baseIntent;
				if (base != null && base.getComponent() != null && className.equals(base.getComponent().getClassName())) {
					return task;
				}
			}
		}
		return null;
	}

	static boolean hasOtherGame(MicroActivity activity) {
		return nextGameTask(activity, slotOf(activity)) != null;
	}

	/** One tap switch: brings the next running game to the front. */
	static void switchToNextGame(MicroActivity activity) {
		ActivityManager.AppTask task = nextGameTask(activity, slotOf(activity));
		if (task != null) {
			task.moveToFront();
		}
	}

	/** Starts the MIDlet in a free slot. If it is already running its task is brought to the front instead. */
	public static void launch(Context context, String name, Uri path, String arguments) {
		ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
		if (am == null) {
			return;
		}
		for (ActivityManager.AppTask task : am.getAppTasks()) {
			Intent base = task.getTaskInfo().baseIntent;
			if (base != null && base.getComponent() != null && path.equals(base.getData())
					&& isSlotActivity(base.getComponent().getClassName())) {
				task.moveToFront();
				return;
			}
		}
		int slot = freeSlot(context, am);
		if (slot < 0) {
			Toast.makeText(context, context.getString(R.string.message_all_slots_busy, COUNT),
					Toast.LENGTH_LONG).show();
			return;
		}
		Intent intent = new Intent(Intent.ACTION_DEFAULT, path, context, ACTIVITIES[slot]);
		intent.putExtra(KEY_MIDLET_NAME, name);
		intent.putExtra(KEY_START_ARGUMENTS, arguments);
		intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
		context.startActivity(intent);
	}

	private static boolean hasTask(ActivityManager am, String className) {
		for (ActivityManager.AppTask task : am.getAppTasks()) {
			Intent base = task.getTaskInfo().baseIntent;
			if (base != null && base.getComponent() != null && className.equals(base.getComponent().getClassName())) {
				return true;
			}
		}
		return false;
	}

	private static boolean isSlotActivity(String className) {
		for (Class<?> c : ACTIVITIES) {
			if (c.getName().equals(className)) {
				return true;
			}
		}
		return false;
	}

	private static int freeSlot(Context context, ActivityManager am) {
		List<ActivityManager.RunningAppProcessInfo> running = am.getRunningAppProcesses();
		for (int i = 0; i < COUNT; i++) {
			String process = context.getPackageName() + PROCESS_SUFFIXES[i];
			boolean busy = hasTask(am, ACTIVITIES[i].getName());
			if (!busy && running != null) {
				for (ActivityManager.RunningAppProcessInfo info : running) {
					if (process.equals(info.processName)) {
						busy = true;
						break;
					}
				}
			}
			if (!busy) {
				return i;
			}
		}
		return -1;
	}
}
