package local.airswipe;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.content.res.Configuration;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.PowerManager;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

public final class SwipeService extends AccessibilityService {
    static SwipeService current;
    private Targets targets = new Targets(java.util.Collections.emptySet());

    @Override protected void onServiceConnected() {
        updateTargets(AppSelection.load(this));
        current = this;
    }

    void updateTargets(Targets selection) {
        targets = selection;
        var info = getServiceInfo();
        // An empty platform filter would mean all apps. Use only our own package when disabled.
        info.packageNames = selection.apps.isEmpty() ? new String[]{getPackageName()}
                : selection.apps.toArray(new String[0]);
        setServiceInfo(info);
    }
    @Override public void onDestroy() {
        if (current == this) current = null;
        super.onDestroy();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent ignored) {}
    @Override public void onInterrupt() { stopService(new android.content.Intent(this, CameraSession.class)); }

    String activeTarget() { return activeTarget(null); }

    private String activeTarget(SwipePath requested) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;
        CharSequence pkg = root.getPackageName();
        Rect bounds = new Rect();
        root.getBoundsInScreen(bounds);
        root.recycle();
        Rect display = getSystemService(WindowManager.class).getMaximumWindowMetrics().getBounds();
        String name = pkg == null ? null : pkg.toString();
        SwipePath path = SwipePath.forApp(targets, name, Motion.Result.PREVIOUS, display.width(), display.height());
        if (path == null || !path.fits(bounds.left,bounds.top,bounds.right,bounds.bottom)) return null;
        if (requested != null && !requested.fits(bounds.left,bounds.top,bounds.right,bounds.bottom)) return null;
        return targets.eligible(name,
                getSystemService(PowerManager.class).isInteractive()
                && !getSystemService(KeyguardManager.class).isKeyguardLocked(),
                getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT);
    }

    boolean swipe(String target, Motion.Result direction, SwipeStats stats) {
        Rect screen = getSystemService(WindowManager.class).getMaximumWindowMetrics().getBounds();
        SwipePath plan = SwipePath.forApp(targets, target,direction,screen.width(),screen.height());
        if (plan == null || !targets.allow(target, activeTarget(plan), true, true)) return false;
        Path path = new Path();
        path.moveTo(plan.x,plan.start);
        path.lineTo(plan.x,plan.end);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path,0,plan.duration)).build();
        return dispatchGesture(gesture, new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription g) { stats.completed++; }
            @Override public void onCancelled(GestureDescription g) { stats.cancelled++; }
        }, null);
    }
}
