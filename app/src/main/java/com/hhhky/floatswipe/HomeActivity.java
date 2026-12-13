package com.hhhky.floatswipe;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 首页：两个部件入口 + 版本更新。 */
public class HomeActivity extends Activity {

    private TextView versionText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        getWindow().setStatusBarColor(0xFFEFF1F6);
        buildUi();
        new Handler(Looper.getMainLooper())
                .postDelayed(() -> UpdateChecker.check(this, false, null), 800);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (versionText != null) {
            versionText.setText("v" + UpdateChecker.appVersion(this));
        }
    }

    private void buildUi() {
        FrameLayout root = Ui.pageRoot(this);
        LinearLayout content = Ui.content(this, root);

        TextView brand = new TextView(this);
        brand.setText("实用部件");
        brand.setTextSize(12);
        brand.setLetterSpacing(0.08f);
        brand.setTextColor(Ui.TERTIARY);
        content.addView(brand);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams titleRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleRowLp.topMargin = Ui.dp(this, 8);
        content.addView(titleRow, titleRowLp);

        TextView title = new TextView(this);
        title.setText("我的部件");
        title.setTextSize(27);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.INK);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.gradientText(title, Ui.VIOLET_2, Ui.BLUE_2);

        TextView count = Ui.pill(this);
        count.setText("2 个部件");
        count.setTextColor(0xFF5A5A66);
        count.setBackground(Ui.solid(this, 0x40FFFFFF, 999));
        titleRow.addView(count);

        TextView subtitle = new TextView(this);
        subtitle.setText("点击部件进入使用");
        subtitle.setTextSize(12);
        subtitle.setTextColor(Ui.SUB);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Ui.dp(this, 4);
        content.addView(subtitle, subtitleLp);

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        grid.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gridLp.topMargin = Ui.dp(this, 20);
        content.addView(grid, gridLp);

        LinearLayout swipeCard = widgetCard(R.drawable.ic_widget_swipe, Ui.VIOLET_2,
                "自动划屏", "悬浮球浮在应用上层，每 30 秒自动上滑，间隔可调。",
                () -> startActivity(new Intent(this, MainActivity.class)));
        grid.addView(swipeCard, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View gap = new View(this);
        LinearLayout.LayoutParams gapLp = new LinearLayout.LayoutParams(Ui.dp(this, 12), 1);
        grid.addView(gap, gapLp);

        LinearLayout watermarkCard = widgetCard(R.drawable.ic_widget_nowm, 0xFF0EA5E9,
                "视频去水印", "复制抖音分享链接，一键解析并保存无水印视频。",
                () -> startActivity(new Intent(this, WatermarkActivity.class)));
        grid.addView(watermarkCard, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        content.addView(buildVersionCard());
        setContentView(root);
    }

    private LinearLayout widgetCard(int iconRes, int accent, String name, String desc,
                                    Runnable action) {
        LinearLayout card = Ui.card(this);
        card.setMinimumHeight(Ui.dp(this, 178));
        card.setClickable(true);
        card.setOnClickListener(v -> action.run());
        Ui.tap(card);

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(accent);
        int p = Ui.dp(this, 10);
        icon.setPadding(p, p, p, p);
        icon.setBackground(Ui.solid(this, (accent & 0x00FFFFFF) | 0x1F000000, 14));
        card.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

        TextView title = new TextView(this);
        title.setText(name);
        title.setTextSize(15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.INK);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(this, 14);
        card.addView(title, titleLp);

        TextView descView = new TextView(this);
        descView.setText(desc);
        descView.setTextSize(11);
        descView.setTextColor(Ui.SUB);
        descView.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descLp.topMargin = Ui.dp(this, 6);
        card.addView(descView, descLp);
        return card;
    }

    private LinearLayout buildVersionCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 15), Ui.dp(this, 14), Ui.dp(this, 15));
        card.setBackground(Ui.glass(this, 22));
        card.setElevation(Ui.dp(this, 6));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = Ui.dp(this, 18);
        card.setLayoutParams(cardLp);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        TextView label = new TextView(this);
        label.setText("版本更新");
        label.setTextSize(14);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextColor(Ui.INK);
        left.addView(label);

        versionText = new TextView(this);
        versionText.setText("v" + UpdateChecker.appVersion(this));
        versionText.setTextSize(12);
        versionText.setTextColor(Ui.SUB);
        LinearLayout.LayoutParams versionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        versionLp.topMargin = Ui.dp(this, 2);
        left.addView(versionText, versionLp);
        card.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView check = new TextView(this);
        check.setText("检查更新");
        check.setTextSize(13);
        check.setTypeface(Typeface.DEFAULT_BOLD);
        check.setTextColor(Ui.VIOLET_2);
        int p = Ui.dp(this, 10);
        check.setPadding(p, p, p, p);
        check.setClickable(true);
        Ui.tap(check);
        check.setOnClickListener(v -> {
            check.setEnabled(false);
            check.setText("检查中…");
            UpdateChecker.check(this, true, () -> {
                check.setEnabled(true);
                check.setText("检查更新");
            });
        });
        card.addView(check);
        return card;
    }
}
