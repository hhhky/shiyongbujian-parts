package com.hhhky.floatswipe;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** 自动划屏部件：授权引导 + 悬浮球开关。 */
public class MainActivity extends Activity {

    private TextView pillOverlay;
    private TextView pillAccess;
    private TextView btnOverlay;
    private TextView btnAccess;
    private TextView btnFloat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        getWindow().setStatusBarColor(0xFFEFF1F6);
        buildUi();
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void buildUi() {
        FrameLayout root = Ui.pageRoot(this);
        LinearLayout content = Ui.content(this, root);

        content.addView(Ui.header(this, "自动划屏"));

        TextView subtitle = new TextView(this);
        subtitle.setText("悬浮球控制，进快手后点「开始」，每 30 秒自动上滑。");
        subtitle.setTextSize(12);
        subtitle.setTextColor(Ui.SUB);
        subtitle.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Ui.dp(this, 10);
        content.addView(subtitle, subtitleLp);

        // ① 悬浮窗权限
        LinearLayout card1 = stepCard("① 悬浮窗权限");
        pillOverlay = Ui.pill(this);
        ((LinearLayout) card1.getChildAt(0)).addView(pillOverlay);
        card1.addView(desc("允许显示在其他应用的上层，这样才能浮在快手上面。"));
        btnOverlay = actionButton("去授权");
        btnOverlay.setOnClickListener(v -> {
            if (Settings.canDrawOverlays(this)) {
                return;
            }
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        });
        card1.addView(btnOverlay, buttonLp());
        content.addView(card1);

        // ② 无障碍服务
        LinearLayout card2 = stepCard("② 无障碍服务");
        pillAccess = Ui.pill(this);
        ((LinearLayout) card2.getChildAt(0)).addView(pillAccess);
        card2.addView(desc("系统不允许普通 App 模拟触摸，需要开启无障碍服务来执行上滑手势（免 Root）。只有点悬浮球里的「开始」后才会执行。"));
        btnAccess = actionButton("去开启");
        btnAccess.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        card2.addView(btnAccess, buttonLp());
        content.addView(card2);

        // ③ 悬浮球
        LinearLayout card3 = stepCard("③ 开启悬浮球");
        card3.addView(desc("悬浮球显示后可以随意拖动。进快手 → 点悬浮球 → 点「开始」；再点「暂停」即可停止。"));
        btnFloat = actionButton("开启悬浮球");
        btnFloat.setOnClickListener(v -> toggleFloat());
        card3.addView(btnFloat, buttonLp());
        content.addView(card3);

        TextView tip = new TextView(this);
        tip.setText("提示：悬浮面板里的 － / ＋ 可以调整上滑间隔（5～300 秒），设置会自动保存。中途切到别的应用记得先暂停。");
        tip.setTextSize(11);
        tip.setTextColor(Ui.TERTIARY);
        tip.setLineSpacing(Ui.dp(this, 4), 1f);
        LinearLayout.LayoutParams tipLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tipLp.topMargin = Ui.dp(this, 18);
        content.addView(tip, tipLp);

        setContentView(root);
    }

    private LinearLayout stepCard(String title) {
        LinearLayout card = Ui.card(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 14);
        card.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Ui.INK);
        head.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(head);
        return card;
    }

    private TextView desc(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(12);
        t.setTextColor(Ui.SUB);
        t.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        t.setLayoutParams(lp);
        return t;
    }

    private TextView actionButton(String text) {
        return Ui.primaryButton(this, text, Ui.VIOLET_1, Ui.VIOLET_2);
    }

    private LinearLayout.LayoutParams buttonLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 44));
        lp.topMargin = Ui.dp(this, 14);
        return lp;
    }

    private void refresh() {
        boolean overlayOk = Settings.canDrawOverlays(this);
        boolean accessOk = isAccessibilityEnabled();
        boolean running = FloatService.isRunning();

        setPill(pillOverlay, overlayOk, "已授权", "未开启");
        setPill(pillAccess, accessOk, "已开启", "未开启");

        btnOverlay.setText(overlayOk ? "已授权" : "去授权");
        btnOverlay.setAlpha(overlayOk ? 0.55f : 1f);

        btnAccess.setText(accessOk ? "已开启" : "去开启");
        btnAccess.setAlpha(accessOk ? 0.55f : 1f);

        btnFloat.setText(running ? "关闭悬浮球" : "开启悬浮球");
        btnFloat.setBackground(running
                ? Ui.gradient(this, 0xFFF87171, 0xFFDC2626, 14)
                : Ui.gradient(this, Ui.VIOLET_1, Ui.VIOLET_2, 14));
        btnFloat.setAlpha(overlayOk ? 1f : 0.55f);
    }

    private void setPill(TextView v, boolean ok, String yes, String no) {
        v.setText(ok ? yes : no);
        v.setTextColor(ok ? 0xFF047857 : 0xFFB91C1C);
        v.setBackground(Ui.solid(this, ok ? 0xFFDDF5EA : 0xFFFDE8E8, 999));
    }

    private void toggleFloat() {
        if (FloatService.isRunning()) {
            Intent stop = new Intent(this, FloatService.class).setAction(FloatService.ACTION_STOP);
            startService(stop);
            btnFloat.postDelayed(this::refresh, 300);
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            toast("请先授权悬浮窗权限");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        if (!isAccessibilityEnabled()) {
            toast("请先开启无障碍服务");
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            return;
        }
        startForegroundService(new Intent(this, FloatService.class));
        btnFloat.postDelayed(this::refresh, 500);
        toast("悬浮球已开启，返回桌面即可看到");
    }

    private boolean isAccessibilityEnabled() {
        if (SwipeAccessibilityService.isConnected()) {
            return true;
        }
        int enabled = 0;
        try {
            enabled = Settings.Secure.getInt(getContentResolver(),
                    Settings.Secure.ACCESSIBILITY_ENABLED);
        } catch (Exception ignored) {
        }
        if (enabled != 1) {
            return false;
        }
        String list = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null) {
            return false;
        }
        String full = getPackageName() + "/" + SwipeAccessibilityService.class.getName();
        String shortName = getPackageName() + "/." + SwipeAccessibilityService.class.getSimpleName();
        return list.contains(full) || list.contains(shortName);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
