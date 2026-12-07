package local.reareyes.offline;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

public class Launch extends Activity {
    private static final int BG = 0xff111315, PANEL = 0xff202428, BORDER = 0xff383e43;
    private static final int TEXT = 0xffedf2f4, ACCENT = 0xff9dddcf;
    private static final String[] COLORS = {Appearance.ORIGINAL, "#72BAFF", "#76E0B5", "#FFBB65", "#FC93B3", "#BBA2FF"};
    private static final String[] NAMES = {"原色", "冰蓝", "薄荷", "琥珀", "玫瑰", "淡紫"};
    private final TextView[] colors = new TextView[COLORS.length];
    private final TextView[] moods = new TextView[Appearance.Mood.values().length];
    private SharedPreferences prefs;
    private LinearLayout page;
    private TextView custom;
    private Button retry;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(Appearance.STORE, MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        getWindow().setDecorFitsSystemWindows(false);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(14), dp(20), dp(24));
        scroll.addView(page);
        setContentView(scroll);

        heading("背屏设置", 28, 0);
        Face preview = new Face(this, true);
        preview.setBackground(shape(Color.BLACK, BORDER, 14));
        preview.setClipToOutline(true);
        LinearLayout.LayoutParams previewBox = new LinearLayout.LayoutParams(-1, -2);
        previewBox.topMargin = dp(14);
        page.addView(preview, previewBox);

        addBrightnessControls();
        heading("眼睛与眉毛颜色", 18, 20);
        LinearLayout row = null;
        for (int i = 0; i < colors.length; i++) {
            if (i % 3 == 0) row = row();
            String value = COLORS[i];
            TextView option = option(row, NAMES[i]);
            GradientDrawable dot = shape(i == 0 ? 0xff9eafbd : Color.parseColor(value), BORDER, 8);
            dot.setBounds(0, 0, dp(14), dp(14));
            option.setCompoundDrawables(dot, null, null, null);
            option.setCompoundDrawablePadding(dp(4));
            option.setOnClickListener(v -> save(Appearance.COLOR_KEY, value));
            colors[i] = option;
        }

        custom = option(row(), "自定义颜色");
        custom.setOnClickListener(v -> editColor());
        heading("心情模式", 18, 20);
        for (Appearance.Mood mood : Appearance.Mood.values()) {
            if (mood.ordinal() % 2 == 0) row = row();
            TextView option = option(row, mood.label);
            option.setOnClickListener(v -> save(Appearance.MOOD_KEY, mood.name()));
            moods[mood.ordinal()] = option;
        }

        retry = new Button(this);
        retry.setText("重新启动背屏");
        retry.setOnClickListener(v -> startRear());
        page.addView(retry);
        refresh();
        startRear();
    }

    private void addBrightnessControls() {
        heading("背屏亮度", 18, 20);
        Switch followSystem = new Switch(this);
        followSystem.setText("跟随系统");
        followSystem.setTextColor(TEXT);
        followSystem.setMinHeight(dp(48));
        followSystem.setChecked(prefs.getBoolean(Appearance.AUTO_BRIGHTNESS_KEY, true));
        page.addView(followSystem);

        LinearLayout controls = row();
        controls.setGravity(Gravity.CENTER_VERTICAL);
        SeekBar slider = new SeekBar(this);
        slider.setContentDescription("手动背屏亮度");
        slider.setMin(1);
        slider.setMax(100);
        slider.setProgress(prefs.getInt(Appearance.BRIGHTNESS_KEY, Appearance.DEFAULT_BRIGHTNESS));
        slider.setProgressTintList(ColorStateList.valueOf(ACCENT));
        slider.setThumbTintList(ColorStateList.valueOf(ACCENT));
        controls.addView(slider, new LinearLayout.LayoutParams(0, dp(48), 1));
        TextView value = new TextView(this);
        value.setGravity(Gravity.END);
        value.setTextColor(TEXT);
        value.setText(slider.getProgress() + "%");
        controls.addView(value, new LinearLayout.LayoutParams(dp(50), -2));
        controls.setVisibility(followSystem.isChecked() ? View.GONE : View.VISIBLE);

        followSystem.setOnCheckedChangeListener((button, checked) -> {
            controls.setVisibility(checked ? View.GONE : View.VISIBLE);
            prefs.edit().putBoolean(Appearance.AUTO_BRIGHTNESS_KEY, checked).apply();
        });
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                value.setText(progress + "%");
                if (fromUser) prefs.edit().putInt(Appearance.BRIGHTNESS_KEY, progress).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
    }

    private void startRear() {
        retry.setVisibility(View.GONE);
        try {
            ActivityOptions opts = ActivityOptions.makeBasic().setLaunchDisplayId(1);
            startActivity(new Intent(this, Eyes.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), opts.toBundle());
        } catch (SecurityException | IllegalArgumentException ex) {
            retry.setVisibility(View.VISIBLE);
            Toast.makeText(this, "背屏暂时无法启动，请唤醒背屏后重试。", Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private GradientDrawable shape(int fill, int edge, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setStroke(dp(1), edge);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private void heading(String text, int size, int margin) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(TEXT);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setAccessibilityHeading(true);
        LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-1, -2);
        box.topMargin = dp(margin);
        page.addView(label, box);
    }

    private LinearLayout row() {
        LinearLayout group = new LinearLayout(this);
        LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-1, -2);
        box.topMargin = dp(8);
        page.addView(group, box);
        return group;
    }

    private TextView option(LinearLayout group, String title) {
        Button option = new Button(this, null, android.R.attr.borderlessButtonStyle);
        option.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
        option.setAllCaps(false);
        option.setText(title);
        option.setTextSize(15);
        option.setGravity(Gravity.CENTER);
        option.setMinWidth(0);
        option.setPadding(dp(12), dp(5), dp(12), dp(5));
        option.setMinHeight(dp(48));
        LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(0, -2, 1);
        if (group.getChildCount() > 0) box.leftMargin = dp(8);
        group.addView(option, box);
        return option;
    }

    private void mark(TextView view, boolean selected) {
        view.setSelected(selected);
        view.setStateDescription(selected ? "已选中" : null);
        view.setTextColor(selected ? ACCENT : TEXT);
        GradientDrawable background = shape(selected ? 0xff233732 : PANEL, selected ? ACCENT : BORDER, 12);
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x335caaa0), background, null));
    }

    private void refresh() {
        String color = prefs.getString(Appearance.COLOR_KEY, Appearance.ORIGINAL);
        boolean preset = false;
        for (int i = 0; i < colors.length; i++) {
            boolean matches = COLORS[i].equals(color);
            mark(colors[i], matches);
            preset |= matches;
        }
        String hex = Appearance.hexColor(color);
        custom.setText(!preset && hex != null ? "自定义颜色  " + hex : "自定义颜色");
        mark(custom, !preset && hex != null);
        Appearance.Mood current = Appearance.Mood.fromId(prefs.getString(Appearance.MOOD_KEY, ""));
        for (Appearance.Mood mood : Appearance.Mood.values()) mark(moods[mood.ordinal()], mood == current);
    }

    private void save(String key, String value) {
        prefs.edit().putString(key, value).apply();
        refresh();
    }

    private void editColor() {
        EditText input = new EditText(this);
        input.setSingleLine();
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setHint("#RRGGBB");
        input.setContentDescription("六位十六进制颜色");
        String current = Appearance.hexColor(prefs.getString(Appearance.COLOR_KEY, ""));
        input.setText(current == null ? "#9EAFBD" : current);
        input.setSelectAllOnFocus(true);
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(24), dp(4), dp(24), 0);
        box.addView(input);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("自定义颜色").setView(box)
            .setNegativeButton("取消", null).setPositiveButton("应用", null).create();
        dialog.setOnShowListener(ignore -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String hex = Appearance.hexColor(input.getText().toString());
            if (hex == null) {
                input.setError("请输入六位颜色值，例如 #76E0B5");
                return;
            }
            save(Appearance.COLOR_KEY, hex);
            dialog.dismiss();
        }));
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            return true;
        });
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        input.requestFocus();
        dialog.show();
    }
}
