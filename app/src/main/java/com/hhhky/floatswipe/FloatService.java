package com.hhhky.floatswipe;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 悬浮球服务：在所有应用上层显示悬浮球与面板，按设定间隔调用无障碍服务上滑。
 */
public class FloatService extends Service {

    public static final String ACTION_STOP = "com.hhhky.floatswipe.action.STOP";

    private static final String CHANNEL_ID = "float_run";
    private static final int NOTIFICATION_ID = 101;
    private static final int DEFAULT_INTERVAL = 30;

    private static final int COLOR_INK = 0xFF111827;
    private static final int COLOR_MUTED = 0xFF6B7280;
    private static final int COLOR_PRIMARY = 0xFF4F46E5;

    private static volatile boolean running;

    public static boolean isRunning() {
        return running;
    }

    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private FrameLayout root;
    private TextView bubble;
    private LinearLayout panel;
    private TextView tvStatus;
    private TextView tvInterval;
    private TextView btnToggle;
    private SharedPreferences prefs;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean started;
    private int intervalSec = DEFAULT_INTERVAL;
    private int remainSec = DEFAULT_INTERVAL;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!started) {
                return;
            }
            remainSec--;
            if (remainSec <= 0) {
                if (!SwipeAccessibilityService.performSwipeUp(FloatService.this)) {
                    started = false;
                    updateUi();
                    toast("无障碍服务未开启，自动划屏已暂停");
                    return;
                }
                remainSec = intervalSec;
            }
            updateUi();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences("cfg", MODE_PRIVATE);
        intervalSec = prefs.getInt("interval", DEFAULT_INTERVAL);
        remainSec = intervalSec;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startForeground(NOTIFICATION_ID, buildNotification());
        if (root == null) {
            if (!Settings.canDrawOverlays(this)) {
                toast("没有悬浮窗权限，无法显示悬浮球");
                stopSelf();
                return START_NOT_STICKY;
            }
            addOverlay();
        }
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        started = false;
        if (root != null && wm != null) {
            try {
                wm.removeView(root);
            } catch (Exception ignored) {
            }
            root = null;
        }
        running = false;
        super.onDestroy();
    }

    // ---------------- 悬浮窗 ----------------

    private void addOverlay() {
        root = new FrameLayout(this);

        bubble = new TextView(this);
        bubble.setText("划");
        bubble.setTextSize(20);
        bubble.setTypeface(Typeface.DEFAULT_BOLD);
        bubble.setTextColor(Color.WHITE);
        bubble.setGravity(Gravity.CENTER);
        GradientDrawable bubbleBg = new GradientDrawable();
        bubbleBg.setShape(GradientDrawable.OVAL);
        bubbleBg.setColor(COLOR_PRIMARY);
        bubble.setBackground(bubbleBg);
        bubble.setElevation(dp(8));
        root.addView(bubble, new FrameLayout.LayoutParams(dp(58), dp(58)));

        panel = buildPanel();
        panel.setVisibility(View.GONE);
        root.addView(panel, new FrameLayout.LayoutParams(dp(238), ViewGroup.LayoutParams.WRAP_CONTENT));

        params = new WindowManager.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = prefs.getInt("px", screenW() - dp(74));
        params.y = prefs.getInt("py", (int) (screenH() * 0.35f));
        wm.addView(root, params);

        installDrag(bubble, true);
        running = true;
        updateUi();
    }

    private LinearLayout buildPanel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(16), dp(12), dp(16), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), 0x1A0F172A);
        p.setBackground(bg);
        p.setElevation(dp(10));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("自动划屏");
        title.setTextSize(15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(COLOR_INK);
        header.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView collapse = new TextView(this);
        collapse.setText("收起");
        collapse.setTextSize(12);
        collapse.setTextColor(COLOR_MUTED);
        collapse.setPadding(dp(8), dp(6), dp(8), dp(6));
        collapse.setOnClickListener(v -> collapse());
        header.addView(collapse);

        TextView close = new TextView(this);
        close.setText("✕");
        close.setTextSize(15);
        close.setTextColor(COLOR_MUTED);
        close.setPadding(dp(8), dp(6), dp(2), dp(6));
        close.setOnClickListener(v -> stopSelf());
        header.addView(close);

        p.addView(header);
        installDrag(header, false);

        tvStatus = new TextView(this);
        tvStatus.setTextSize(13);
        tvStatus.setTextColor(0xFF4B5563);
        tvStatus.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(8);
        p.addView(tvStatus, slp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(14);
        p.addView(row, rlp);

        btnToggle = new TextView(this);
        btnToggle.setTextSize(14);
        btnToggle.setTypeface(Typeface.DEFAULT_BOLD);
        btnToggle.setTextColor(Color.WHITE);
        btnToggle.setGravity(Gravity.CENTER);
        btnToggle.setPadding(dp(14), dp(11), dp(14), dp(11));
        btnToggle.setOnClickListener(v -> toggle());
        row.addView(btnToggle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        row.addView(stepButton("－", v -> changeInterval(-5)));
        tvInterval = new TextView(this);
        tvInterval.setTextSize(13);
        tvInterval.setTextColor(COLOR_INK);
        tvInterval.setGravity(Gravity.CENTER);
        row.addView(tvInterval, new LinearLayout.LayoutParams(
                dp(44), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(stepButton("＋", v -> changeInterval(5)));

        return p;
    }

    private TextView stepButton(String text, View.OnClickListener listener) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(16);
        b.setTextColor(COLOR_INK);
        b.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFF1F2F6);
        bg.setCornerRadius(dp(10));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(32), dp(32));
        lp.leftMargin = dp(6);
        b.setLayoutParams(lp);
        b.setOnClickListener(listener);
        return b;
    }

    // ---------------- 拖动 ----------------

    private void installDrag(View v, boolean tapToExpand) {
        final int slop = dp(6);
        v.setOnTouchListener(new View.OnTouchListener() {
            float downRawX;
            float downRawY;
            int startX;
            int startY;
            boolean moved;

            @Override
            public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downRawX = e.getRawX();
                        downRawY = e.getRawY();
                        startX = params.x;
                        startY = params.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        int dx = (int) (e.getRawX() - downRawX);
                        int dy = (int) (e.getRawY() - downRawY);
                        if (Math.abs(dx) > slop || Math.abs(dy) > slop) {
                            moved = true;
                        }
                        if (moved) {
                            params.x = startX + dx;
                            params.y = startY + dy;
                            clampDrag();
                            wm.updateViewLayout(root, params);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (moved) {
                            prefs.edit().putInt("px", params.x).putInt("py", params.y).apply();
                        } else if (tapToExpand) {
                            expand();
                        }
                        return true;
                    default:
                        return true;
                }
            }
        });
    }

    private void clampDrag() {
        int w = Math.max(root.getWidth(), dp(58));
        int h = Math.max(root.getHeight(), dp(58));
        params.x = Math.max(0, Math.min(params.x, screenW() - w));
        params.y = Math.max(0, Math.min(params.y, screenH() - h));
    }

    private void expand() {
        bubble.setVisibility(View.GONE);
        panel.setVisibility(View.VISIBLE);
        params.x = Math.max(dp(6), Math.min(params.x, screenW() - dp(238) - dp(6)));
        wm.updateViewLayout(root, params);
    }

    private void collapse() {
        panel.setVisibility(View.GONE);
        bubble.setVisibility(View.VISIBLE);
        params.x = Math.max(dp(6), Math.min(params.x, screenW() - dp(58) - dp(6)));
        wm.updateViewLayout(root, params);
    }

    // ---------------- 计时与状态 ----------------

    private void toggle() {
        if (!started) {
            if (!SwipeAccessibilityService.isConnected()) {
                toast("请先在 App 内开启无障碍服务");
                openAccessibilitySettings();
                return;
            }
            started = true;
            remainSec = intervalSec;
            handler.removeCallbacks(tick);
            handler.postDelayed(tick, 1000);
        } else {
            started = false;
            handler.removeCallbacks(tick);
        }
        updateUi();
    }

    private void changeInterval(int delta) {
        intervalSec = Math.max(5, Math.min(300, intervalSec + delta));
        prefs.edit().putInt("interval", intervalSec).apply();
        remainSec = intervalSec;
        updateUi();
    }

    private void updateUi() {
        if (tvStatus == null) {
            return;
        }
        if (started) {
            tvStatus.setText("运行中 · " + remainSec + " 秒后上滑");
            btnToggle.setText("暂停");
            setPill(btnToggle, 0xFFDC2626);
        } else {
            tvStatus.setText("已暂停 · 每隔 " + intervalSec + " 秒上滑一次");
            btnToggle.setText("开始");
            setPill(btnToggle, 0xFF059669);
        }
        tvInterval.setText(intervalSec + "s");
    }

    private void setPill(TextView v, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(12));
        v.setBackground(bg);
    }

    // ---------------- 工具 ----------------

    private int screenW() {
        return screenBounds().width();
    }

    private int screenH() {
        return screenBounds().height();
    }

    private Rect screenBounds() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Rect r = wm.getCurrentWindowMetrics().getBounds();
            return new Rect(0, 0, r.width(), r.height());
        }
        DisplayMetrics dm = getResources().getDisplayMetrics();
        return new Rect(0, 0, dm.widthPixels, dm.heightPixels);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void openAccessibilitySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception ignored) {
        }
    }

    private Notification buildNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "悬浮球", NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        nm.createNotificationChannel(channel);

        Intent open = new Intent(this, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_swipe)
                .setContentTitle("自动划屏运行中")
                .setContentText("点按返回应用，可关闭悬浮球")
                .setContentIntent(pi)
                .setOngoing(true)
                .setShowWhen(false)
                .build();
    }
}
