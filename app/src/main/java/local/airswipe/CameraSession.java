package local.airswipe;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import android.util.Size;
import android.view.Surface;
import android.widget.Toast;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.lifecycle.LifecycleService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class CameraSession extends LifecycleService {
    static final String CHANNEL = "camera";
    static CameraSession current;
    static PracticeFeedback feedback;
    static SwipeStats latest;
    private final SwipeStats stats = new SwipeStats();
    boolean practicing() { return practice; }
    static String status = "等待开始";
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private ProcessCameraProvider provider;
    private ImageAnalysis analysis;
    private HandTracker tracker;
    private String target;
    private boolean practice;
    private long lastHit, lastFrame;
    private volatile boolean closed, enabled;
    private volatile long frameAt;
    private volatile int generation;
    private int workerGeneration;

    private void suspendCamera() {
        main.removeCallbacks(checkWindow);
        enabled = false;
        generation++;
        if (provider != null && analysis != null && target != null) provider.unbind(analysis);
        target = null;
        status = "待机中，已暂停相机";
    }
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (closed || current == null) return;
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
                if (practice) finishSession("练习已停止");
                else suspendCamera();
            } else if (!practice && analysis != null) {
                main.removeCallbacks(checkWindow);
                main.post(checkWindow);
            }
        }
    };
    @Override public void onCreate() {
        super.onCreate();
        IntentFilter events = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        events.addAction(Intent.ACTION_USER_PRESENT);
        events.addAction(Intent.ACTION_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 33)
            registerReceiver(screenOff, events, RECEIVER_NOT_EXPORTED);
        else registerReceiver(screenOff, events);
    }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        super.onStartCommand(intent, flags, id);
        if (intent == null || "stop".equals(intent.getAction())) {
            finishSession("已停止");
            return START_NOT_STICKY;
        }
        if (current != null) return START_NOT_STICKY;
        target = intent.getStringExtra("target");
        practice = Targets.PRACTICE.equals(target);
        if (practice) feedback = new PracticeFeedback();
        if (!practice && !Targets.AUTO.equals(target)) {
            finishSession("请选择支持的应用");
            return START_NOT_STICKY;
        }
        if (!practice && AppSelection.load(this).apps.isEmpty()) {
            finishSession("请先选择应用");
            return START_NOT_STICKY;
        }
        current = this;
        if (!practice) latest = stats;
        status = "正在启动前置相机…";
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "挥手识别", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 1,
                new Intent(this, CameraSession.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        Notification note = new Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.icon)
                .setContentTitle(practice ? "挥手练习中" : "挥手翻页 · 待机已开启")
                .setContentText(practice ? "前置相机识别中，点此停止" : "进入已选应用时使用相机，点此停止").setContentIntent(stop)
                .setOngoing(true).addAction(new Notification.Action.Builder(null,"停止",stop).build()).build();
        try {
            startForeground(9, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA);
            float distance = intent.getFloatExtra("distance", .16f);
            worker.execute(() -> {
                try {
                    if (closed) return;
                    tracker = new HandTracker(this, distance);
                    main.post(this::bind);
                } catch (RuntimeException | LinkageError ex) {
                    main.post(() -> finishSession("手部模型未能启动"));
                }
            });
            main.postDelayed(() -> { if (analysis == null) finishSession("相机初始化超时"); }, 12000);
        } catch (RuntimeException ex) {
            finishSession("无法启动，请检查相机权限并从前台重试");
        }
        return START_NOT_STICKY;
    }

    private void bind() {
        if (closed) return;
        var future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            if (closed) return;
            try {
                provider = future.get();
                analysis = new ImageAnalysis.Builder().setTargetResolution(new Size(480,640))
                        .setTargetRotation(Surface.ROTATION_0)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).build();
                analysis.setAnalyzer(worker, this::analyze);
                target = null;
                main.post(checkWindow);
            } catch (Exception e) {
                finishSession("启动失败，请检查前置相机和目标应用");
            }
        }, getMainExecutor());
    }

    private final Runnable checkWindow = new Runnable() {
        @Override public void run() {
            if (closed) return;
            long now = SystemClock.elapsedRealtime();
            if (practice && MainActivity.visible() == null) { finishSession("练习已停止"); return; }
            if (!practice && SwipeService.current == null) { finishSession("无障碍已断开"); return; }
            if (getSystemService(KeyguardManager.class).isKeyguardLocked()
                    || !getSystemService(PowerManager.class).isInteractive()) {
                if (practice) finishSession("练习已停止");
                else suspendCamera();
                return;
            }
            String next = practice ? Targets.PRACTICE : SwipeService.current.activeTarget();
            if (!java.util.Objects.equals(next, target)) {
                enabled = false;
                generation++;
                if (target != null) provider.unbind(analysis);
                target = next;
                if (target != null) {
                    frameAt = now;
                    try {
                        provider.bindToLifecycle(CameraSession.this, CameraSelector.DEFAULT_FRONT_CAMERA, analysis);
                        enabled = true;
                    } catch (RuntimeException e) {
                        finishSession("相机启动失败，请检查相机权限");
                        return;
                    }
                }
            }
            if (!practice) status = enabled ? "识别中" : "待机中，打开已选应用即可使用";
            if (enabled && now - frameAt > 5500) { finishSession("未收到相机画面，请检查相机占用"); return; }
            main.postDelayed(this, enabled ? 400 : 1500);
        }
    };

    private void analyze(ImageProxy frame) {
        try {
            long now = SystemClock.elapsedRealtime();
            frameAt = now;
            Gestures g = tracker.gestures;
            if (closed || !enabled || now - lastFrame < (g.motion.ready() || g.fingers.ready() ? 38 : 65)) return;
            lastFrame = now;
            int epoch = generation;
            if (workerGeneration != epoch) {
                tracker.reset();
                workerGeneration = epoch;
            }
            Motion.Result result = tracker.read(frame, now);
            int progress = g.motion.progress();
            boolean fingerHit = g.fingerHit, held = g.returning();
            boolean centered = g.fingers.ready();
            int meter = centered && Math.abs(g.fingers.progress()) > Math.abs(progress)
                    ? g.fingers.progress() : progress;
            boolean ready = g.motion.ready(), palm = g.palm, seen = g.seen;
            main.post(() -> {
                if (closed || !enabled || epoch != generation || SystemClock.elapsedRealtime() - now > 350) return;
                if (practice) {
                    feedback.track(now, meter, result);
                    if (result != Motion.Result.NONE) {
                        feedback.accept(result, fingerHit);
                        lastHit = now;
                        status = "识别成功，请回到起始中位";
                    } else if (lastHit == 0 || now - lastHit >= Gestures.COOLDOWN_MS) {
                        status = held && seen ? "回到起始位置，指尖朝向屏幕"
                                : PracticeFeedback.hint(seen,palm,ready,centered);
                    }
                } else if (result != Motion.Result.NONE) {
                    stats.recognized++;
                    SwipeService service = SwipeService.current;
                    if (service == null || !service.swipe(target,result,stats)) stats.rejected++;
                }
            });
        } catch (RuntimeException | LinkageError e) {
            main.post(() -> finishSession("手势识别出错，已停止"));
        } finally {
            frame.close();
        }
    }
    void finishSession(String reason) {
        if (closed) return;
        closed = true;
        status = reason;
        if (MainActivity.visible() == null && !reason.startsWith("离开") && !reason.startsWith("已"))
            Toast.makeText(this, reason, Toast.LENGTH_SHORT).show();
        stopSelf();
    }
    @Override public void onDestroy() {
        closed = true;
        if (current == this) current = null;
        main.removeCallbacksAndMessages(null);
        unregisterReceiver(screenOff);
        if (analysis != null) {
            analysis.clearAnalyzer();
            if (provider != null) provider.unbind(analysis);
        }
        worker.execute(() -> { if (tracker != null) tracker.close(); });
        worker.shutdown();
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
