package local.airswipe;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.*;
import java.text.Collator;
import java.util.*;

/** The chooser is the only place that queries launcher activities. */
final class AppPicker {
    private final Activity host;
    private final Runnable saved;
    private final Set<String> checked;
    private final Map<String,String> names = new LinkedHashMap<>();
    private final List<String> matches = new ArrayList<>();
    private final List<String> rows = new ArrayList<>();
    private final ListView list;
    private final ArrayAdapter<String> adapter;
    private AlertDialog dialog;

    AppPicker(Activity host, Runnable saved) {
        this.host = host;
        this.saved = saved;
        checked = new LinkedHashSet<>(AppSelection.load(host).apps);
        list = new ListView(host);
        adapter = new ArrayAdapter<>(host,android.R.layout.simple_list_item_multiple_choice,rows);
        list.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent,v,pos,id) -> {
            String pkg = matches.get(pos);
            if (list.isItemChecked(pos)) checked.add(pkg);
            else checked.remove(pkg);
            title();
        });
    }

    private void title() { dialog.setTitle("选择应用 · 已选 " + checked.size()); }

    void show() {
        LinearLayout layout = new LinearLayout(host);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(host.getResources().getDisplayMetrics().density*18);
        layout.setPadding(pad,0,pad,0);
        TextView warning = new TextView(host);
        warning.setText("待机时，打开勾选的应用会启用前置相机。请只选需要上下翻页的应用，避免选择支付、聊天等敏感应用。");
        layout.addView(warning);
        EditText search = new EditText(host);
        search.setSingleLine();
        search.setHint("正在读取桌面应用…");
        search.setEnabled(false);
        layout.addView(search);
        layout.addView(list, new LinearLayout.LayoutParams(-1,(int)(host.getWindowManager()
                .getCurrentWindowMetrics().getBounds().height()*.42f),1));
        dialog = new AlertDialog.Builder(host).setTitle("选择应用")
            .setView(layout).setNegativeButton("取消",null)
            .setNeutralButton("恢复默认",null)
            .setPositiveButton("保存",(d,w) -> {
                if (CameraSession.current != null) return;
                AppSelection.save(host,checked);
                saved.run();
            }).create();
        dialog.show();
        title();
        dialog.getWindow().setLayout(-1,-2);
        dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            checked.clear();
            checked.addAll(Targets.DEFAULT.apps);
            search.setText("");
            filter("");
        });
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {}
            public void afterTextChanged(Editable s) { filter(s.toString()); }
        });
        for (String pkg : checked) names.put(pkg,label(pkg));
        for (String pkg : Targets.DEFAULT.apps) names.put(pkg,label(pkg));
        filter("");
        new Thread(() -> {
            Map<String,String> found = new HashMap<>();
            try {
                PackageManager pm = host.getPackageManager();
                Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                for (ResolveInfo r : pm.queryIntentActivities(intent,0)) {
                    String pkg = r.activityInfo.packageName;
                    if (!Targets.selectable(pkg) || !r.activityInfo.exported) continue;
                    String name = r.loadLabel(pm).toString().replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").trim();
                    found.putIfAbsent(pkg,name.isEmpty() ? pkg : name);
                }
            } catch (RuntimeException ignored) {
                // Some devices restrict launcher queries. Keep previously selected apps editable.
            }
            host.runOnUiThread(() -> {
                if (host.isDestroyed() || host.isFinishing() || !dialog.isShowing()) return;
                names.putAll(found);
                search.setHint(found.isEmpty() ? "未读到其他桌面应用" : "搜索应用名称或包名");
                search.setEnabled(true);
                filter(search.getText().toString());
            });
        },"AirSwipe-AppPicker").start();
    }

    private static String label(String pkg) {
        if (Targets.DOUYIN.equals(pkg)) return "抖音";
        if (Targets.HONGGUO.equals(pkg)) return "红果短剧";
        return pkg;
    }

    private void filter(String text) {
        String key = text.trim().toLowerCase(Locale.ROOT);
        matches.clear();
        for (String pkg : names.keySet())
            if ((names.get(pkg)+" "+pkg).toLowerCase(Locale.ROOT).contains(key)) matches.add(pkg);
        Collator order = Collator.getInstance(Locale.CHINA);
        matches.sort(Comparator.<String,Boolean>comparing(p -> !checked.contains(p))
                .thenComparing(names::get,order));
        list.clearChoices();
        rows.clear();
        for (String pkg : matches) rows.add(names.get(pkg)+"\n"+pkg);
        adapter.notifyDataSetChanged();
        for (int i=0;i<matches.size();i++) list.setItemChecked(i,checked.contains(matches.get(i)));
        list.setSelection(0);
        title();
    }
}
