package local.airswipe;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.lang.ref.WeakReference;

public final class MainActivity extends Activity {
    private static WeakReference<MainActivity> foreground = new WeakReference<>(null);
    static MainActivity visible() { return foreground.get(); }
    private static final int INK = 0xff152e29, GREEN = 0xff085f53, MUTED = 0xff50645e, WHITE = Color.WHITE;
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView diagnostics, readout, service, result, counts, distance;
    private int displayed;
    private Button practice, standby, access, choose;
    private final List<Button> levels = new ArrayList<>();
    private int level;
    private String pending, authorized;
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }
    private void add(LinearLayout host, View v, int top) {
        var lp = new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin = dp(top);
        host.addView(v,lp);
    }
    private LinearLayout block(LinearLayout host, int bg) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),dp(17),dp(18),dp(17));
        box.setBackground(shape(bg,22));
        add(host,box,14);
        return box;
    }
    private TextView label(LinearLayout host, String s, int size, int color, boolean bold, int margin) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setLineSpacing(dp(2),1f);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        add(host,t,margin);
        return t;
    }
    private Button button(LinearLayout host, String text, int bg, int fg, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(fg);
        b.setBackground(shape(bg,15));
        b.setStateListAnimator(null);
        b.setOnClickListener(v -> action.run());
        b.setMinHeight(dp(50));
        add(host,b,12);
        return b;
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);
        scroll.setOnApplyWindowInsetsListener((v,w) -> {
            Insets safe = w.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            page.setPadding(dp(20)+safe.left, dp(20)+safe.top, dp(20)+safe.right, dp(26)+safe.bottom);
            return w;
        });
        label(page,"挥手翻页",30,INK,true,0);
        label(page,"手指或整掌 · 上挥下一条，下挥上一条",16,MUTED,false,3);
        LinearLayout card = block(page,GREEN);
        label(card,"01    手势练习",14,0xffd1fcad,true,0);
        readout = label(card,"等待开始",17,WHITE,true,9);
        result = label(card,"",25,0xffd1fcad,true,9);
        distance = label(card,"",16,WHITE,false,4);
        counts = label(card,"",16,WHITE,true,4);
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        label(card,"四指半弯，指尖垂直朝向屏幕。就绪后整掌上下移动，或保持掌心不动只挥手指。挥完轻轻回收，指尖朝向屏幕，停稳即可。拇指不参与。",14,0xffe4f3ed,false,8);
        practice = button(card,"开始练习",0xffd1fcad,INK,() -> {
            if (CameraSession.current != null) CameraSession.current.finishSession("已停止");
            else requestStart(Targets.PRACTICE);
        });
        LinearLayout control = block(page,WHITE);
        label(control,"挥动幅度",16,INK,true,0);
        LinearLayout row = new LinearLayout(this);
        row.setBackground(shape(0xffeef2ef,15));
        add(control,row,8);
        for (String name : new String[]{"小幅","标准","大幅"}) {
            int i = levels.size();
            Button b = button(row,name,WHITE,INK,() -> select(i));
            b.setLayoutParams(new LinearLayout.LayoutParams(0,dp(48),1));
            levels.add(b);
        }
        select(getPreferences(0).getInt("level",1));
        LinearLayout apps = block(page,WHITE);
        label(apps,"02    选择自动识别的应用",17,INK,true,0);
        choose = button(apps,"选择应用",0xffe8f2ed,GREEN, () ->
                new AppPicker(this,this::showSelection).show());
        showSelection();
        service = label(apps,"",14,MUTED,false,4);
        diagnostics = label(apps,"",14,MUTED,false,6);
        access = button(apps,"设置无障碍服务",0xffe8f2ed,GREEN,() ->
            new AlertDialog.Builder(this).setTitle("允许挥手翻页模拟滑动？")
                .setMessage(getString(R.string.description) + "\n\n在系统无障碍设置中找到「挥手翻页」并开启，然后返回这里。")
                .setNegativeButton("取消",null)
                .setPositiveButton("前往设置",(d,w) -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).show());
        standby = button(apps,"开启待机",GREEN,WHITE,() -> requestStart(Targets.AUTO));
        label(page,"待机时直接打开已选应用。更换应用前请先停止待机。离开时释放相机，返回自动恢复。锁屏暂停，解锁后返回视频应用自动恢复。点通知结束待机。请使用竖屏，评论和列表也可能滚动。",14,MUTED,false,16);
        label(page,"前置相机在识别期间持续工作，画面仅在本机处理。无联网权限，不录制视频。",14,MUTED,false,8);
        setContentView(scroll);
    }
    private void showSelection() {
        Set<String> apps = AppSelection.load(this).apps;
        String summary = apps.equals(Targets.DEFAULT.apps) ? "抖音、红果短剧" :
                apps.isEmpty() ? "尚未选择" : "已选 " + apps.size() + " 个";
        choose.setText(getString(R.string.selection_summary,summary));
    }
    private void select(int i) {
        level = i;
        getPreferences(0).edit().putInt("level",i).apply();
        for (int j = 0; j < levels.size(); j++) {
            Button b = levels.get(j);
            b.setBackground(shape(i == j ? GREEN : Color.TRANSPARENT,15));
            b.setTextColor(i == j ? WHITE : INK);
            b.setSelected(i == j);
        }
    }
    private void requestStart(String app) {
        if (CameraSession.current != null) return;
        if (Targets.AUTO.equals(app) && AppSelection.load(this).apps.isEmpty()) {
            message("请先勾选应用并保存");
            choose.performClick();
            return;
        }
        if (!Targets.PRACTICE.equals(app) && SwipeService.current == null) {
            access.performClick();
            return;
        }
        List<String> permissions = new ArrayList<>();
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.CAMERA);
        if (!Targets.PRACTICE.equals(app) && Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.POST_NOTIFICATIONS);
        if (!permissions.isEmpty()) {
            pending = app;
            requestPermissions(permissions.toArray(new String[0]),1);
            return;
        }
        if (!Targets.PRACTICE.equals(app) && !getSystemService(NotificationManager.class).areNotificationsEnabled()) {
            message("请开启通知，以便随时停止识别");
            return;
        }
        startForegroundService(new Intent(this,CameraSession.class)
                .putExtra("target",app).putExtra("distance",new float[]{.075f,.11f,.16f}[level]));
    }
    private void message(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (pending == null) return;
        String app = pending;
        pending = null;
        if (results.length == 0) return;
        for (int r : results) if (r != PackageManager.PERMISSION_GRANTED) {
            message("练习需要相机权限，跨应用使用还需开启停止通知");
            return;
        }
        if (visible() == this) requestStart(app);
        else authorized = app;
    }
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            boolean running = CameraSession.current != null;
            boolean connected = SwipeService.current != null;
            readout.setText(CameraSession.status);
            boolean training = running && CameraSession.current.practicing();
            PracticeFeedback feedback = CameraSession.feedback;
            boolean show = feedback != null && (training || !running);
            result.setVisibility(show ? View.VISIBLE : View.GONE);
            distance.setVisibility(show ? View.VISIBLE : View.GONE);
            counts.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show) {
                String latest = feedback.result();
                if (!latest.contentEquals(result.getText())) result.setText(latest);
                distance.setText(feedback.distance());
                counts.setText(feedback.counts());
                int total = feedback.total();
                if (training && total > displayed) {
                    result.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
                    result.setAlpha(.4f);
                    result.animate().alpha(1f).setDuration(250).start();
                }
                displayed = total;
            }
            practice.setText(training ? "结束练习" : running ? "停止待机" : "开始练习");
            service.setText(connected ? "无障碍已连接" : "跨应用滑动需要开启「挥手翻页」无障碍服务");
            SwipeStats stats = CameraSession.latest;
            diagnostics.setVisibility(stats == null ? View.GONE : View.VISIBLE);
            if (stats != null) diagnostics.setText(stats.summary());
            access.setVisibility(connected ? View.GONE : View.VISIBLE);
            for (Button b : Arrays.asList(standby,access,choose)) {
                b.setEnabled(!running);
                b.setAlpha(running ? .45f : 1f);
            }
            for (Button b : levels) b.setEnabled(!running);
            main.postDelayed(this,training ? 60 : 180);
        }
    };
    @Override protected void onResume() {
        super.onResume();
        foreground = new WeakReference<>(this);
        if (authorized != null) {
            String app = authorized;
            authorized = null;
            requestStart(app);
        }
        refresh.run();
    }
    @Override protected void onPause() {
        if (visible() == this) foreground.clear();
        main.removeCallbacks(refresh);
        super.onPause();
    }
}
