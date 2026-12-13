package com.hhhky.floatswipe;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 与「卷王课桌」一致的玻璃拟态基础组件。 */
public final class Ui {

    public static final int INK = 0xFF1D1D1F;
    public static final int SUB = 0xFF5F5F6B;
    public static final int TERTIARY = 0xFF8A8A95;

    public static final int VIOLET_1 = 0xFFA78BFA;
    public static final int VIOLET_2 = 0xFF7C3AED;
    public static final int BLUE_1 = 0xFF22D3EE;
    public static final int BLUE_2 = 0xFF6366F1;

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static GradientDrawable glass(Context c, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0x4DFFFFFF, 0x26FFFFFF, 0x1AFFFFFF, 0x40FFFFFF});
        d.setCornerRadius(dp(c, radiusDp));
        d.setStroke(Math.max(dp(c, 1), 1), 0x80FFFFFF);
        return d;
    }

    public static GradientDrawable gradient(Context c, int from, int to, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{from, to});
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable solid(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable solidStroke(Context c, int color, float radiusDp, int strokeColor) {
        GradientDrawable d = solid(c, color, radiusDp);
        d.setStroke(Math.max(dp(c, 1), 1), strokeColor);
        return d;
    }

    /** 页面根：柔和渐变底色 + 两团柔光。 */
    public static FrameLayout pageRoot(Activity a) {
        FrameLayout root = new FrameLayout(a);
        root.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFFEFF1F6, 0xFFE6E9F0, 0xFFECEEF4}));

        BlobView pink = new BlobView(a, 0x59FFD9EA);
        FrameLayout.LayoutParams lp1 = new FrameLayout.LayoutParams(dp(a, 330), dp(a, 330));
        lp1.gravity = Gravity.TOP | Gravity.LEFT;
        lp1.leftMargin = -dp(a, 90);
        lp1.topMargin = -dp(a, 140);
        root.addView(pink, lp1);

        BlobView blue = new BlobView(a, 0x5CD8E6FF);
        FrameLayout.LayoutParams lp2 = new FrameLayout.LayoutParams(dp(a, 360), dp(a, 360));
        lp2.gravity = Gravity.TOP | Gravity.RIGHT;
        lp2.rightMargin = -dp(a, 120);
        lp2.topMargin = -dp(a, 150);
        root.addView(blue, lp2);

        BlobView violet = new BlobView(a, 0x40E9DCFF);
        FrameLayout.LayoutParams lp3 = new FrameLayout.LayoutParams(dp(a, 300), dp(a, 300));
        lp3.gravity = Gravity.BOTTOM | Gravity.RIGHT;
        lp3.rightMargin = -dp(a, 100);
        lp3.bottomMargin = -dp(a, 120);
        root.addView(violet, lp3);
        return root;
    }

    public static LinearLayout content(Activity a, FrameLayout root) {
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

        LinearLayout content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(a, 20), statusBarHeight(a) + dp(a, 18), dp(a, 20), dp(a, 30));
        scroll.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return content;
    }

    public static int statusBarHeight(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 24);
    }

    public static LinearLayout header(Activity a, String title) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView back = new ImageView(a);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(INK);
        back.setPadding(dp(a, 9), dp(a, 9), dp(a, 9), dp(a, 9));
        back.setBackground(solid(a, 0x40FFFFFF, 19));
        back.setClickable(true);
        back.setOnClickListener(v -> a.finish());
        tap(back);
        row.addView(back, new LinearLayout.LayoutParams(dp(a, 38), dp(a, 38)));

        TextView t = new TextView(a);
        t.setText(title);
        t.setTextSize(19);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(INK);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = dp(a, 12);
        row.addView(t, lp);
        return row;
    }

    public static LinearLayout card(Activity a) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(a, 18), dp(a, 18), dp(a, 18), dp(a, 18));
        c.setBackground(glass(a, 24));
        c.setElevation(dp(a, 6));
        return c;
    }

    public static TextView primaryButton(Activity a, String text, int from, int to) {
        TextView b = new TextView(a);
        b.setText(text);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(0xFFFFFFFF);
        b.setGravity(Gravity.CENTER);
        b.setBackground(gradient(a, from, to, 14));
        b.setClickable(true);
        b.setFocusable(true);
        b.setElevation(dp(a, 3));
        tap(b);
        return b;
    }

    public static TextView ghostButton(Activity a, String text) {
        TextView b = new TextView(a);
        b.setText(text);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(INK);
        b.setGravity(Gravity.CENTER);
        b.setBackground(solidStroke(a, 0x66FFFFFF, 14, 0x80FFFFFF));
        b.setClickable(true);
        b.setFocusable(true);
        tap(b);
        return b;
    }

    public static TextView pill(Activity a) {
        TextView t = new TextView(a);
        t.setTextSize(11);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(a, 9), dp(a, 4), dp(a, 9), dp(a, 4));
        return t;
    }

    public static void setPill(Activity a, TextView v, boolean ok) {
        v.setText(ok ? "已开启" : "未开启");
        v.setTextColor(ok ? 0xFF047857 : 0xFFB91C1C);
        v.setBackground(solid(a, ok ? 0xFFDDF5EA : 0xFFFDE8E8, 999));
    }

    /** 点击回弹，不影响原有 OnClickListener。 */
    public static void tap(View v) {
        v.setOnTouchListener((view, e) -> {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
            }
            return false;
        });
    }

    public static void gradientText(TextView tv, int from, int to) {
        tv.post(() -> {
            float w = tv.getPaint().measureText(String.valueOf(tv.getText()));
            tv.getPaint().setShader(new LinearGradient(
                    0, 0, Math.max(w, 1), 0, from, to, Shader.TileMode.CLAMP));
            tv.invalidate();
        });
    }

    private static final class BlobView extends View {
        private final int color;
        private Paint paint;

        BlobView(Context c, int color) {
            super(c);
            this.color = color;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            if (paint == null) {
                paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setShader(new RadialGradient(
                        w / 2f, h / 2f, Math.max(w, h) / 2f,
                        color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
            }
            canvas.drawCircle(w / 2f, h / 2f, Math.max(w, h) / 2f, paint);
        }
    }
}
