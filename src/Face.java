package local.reareyes.offline;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class Face extends View implements SharedPreferences.OnSharedPreferenceChangeListener {
    // Sprite centers in the 904 x 572 rear screen coordinate system.
    private final float[] centerX = {462.8f, 669.5f, 471.8f, 685.1f};
    private final float[] centerY = {128.5f, 108.5f, 292.6f, 277.1f};
    private final Bitmap[] sprites = new Bitmap[4];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF dest = new RectF();
    private final SimpleDateFormat format = new SimpleDateFormat("HH:mm", Locale.ROOT);
    private final Date date = new Date();
    private final long start = SystemClock.uptimeMillis();
    private final RadialGradient glow = new RadialGradient(570, 286, 200, 0xff171a1c, Color.BLACK, Shader.TileMode.CLAMP);
    private final SharedPreferences prefs;
    private final boolean preview;
    private Appearance.Mood mood = Appearance.Mood.CALM;
    private ColorFilter eyeColor;
    private long tapped = -10000, minute = -1;
    private boolean winkLeft;
    private String clock = "";

    Face(Context context, boolean preview) {
        super(context);
        this.preview = preview;
        prefs = context.getSharedPreferences(Appearance.STORE, Context.MODE_PRIVATE);
        setClickable(true);
        setContentDescription(preview ? "背屏实时预览，轻点眨眼" : "背屏眼睛，轻点眨眼");
        for (int i = 0; i < sprites.length; i++) {
            try (InputStream in = context.getAssets().open("face" + i + ".png")) {
                sprites[i] = BitmapFactory.decodeStream(in);
            } catch (IOException e) { throw new IllegalStateException(e); }
        }
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        if (!preview) {
            super.onMeasure(widthSpec, heightSpec);
            return;
        }
        int width = MeasureSpec.getSize(widthSpec);
        int maxHeight = Math.round(210 * getResources().getDisplayMetrics().density);
        setMeasuredDimension(width, Math.min(maxHeight, Math.round(width * 572f / 904)));
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        prefs.registerOnSharedPreferenceChangeListener(this);
        onSharedPreferenceChanged(prefs, null);
    }

    @Override protected void onDetachedFromWindow() {
        prefs.unregisterOnSharedPreferenceChangeListener(this);
        super.onDetachedFromWindow();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
        if (key == null || Appearance.MOOD_KEY.equals(key)) {
            mood = Appearance.Mood.fromId(prefs.getString(Appearance.MOOD_KEY, ""));
        }
        if (key == null || Appearance.COLOR_KEY.equals(key)) {
            String hex = Appearance.hexColor(prefs.getString(Appearance.COLOR_KEY, ""));
            eyeColor = null;
            if (hex != null) {
                int color = Color.parseColor(hex);
                // Scale the source luminance to retain the eye highlights and texture.
                float r = Color.red(color) / 196f, g = Color.green(color) / 196f, b = Color.blue(color) / 196f;
                eyeColor = new ColorMatrixColorFilter(new float[]{
                    .213f*r,.715f*r,.072f*r,0,0, .213f*g,.715f*g,.072f*g,0,0,
                    .213f*b,.715f*b,.072f*b,0,0, 0,0,0,1,0});
            }
        }
        invalidate();
    }

    private float pulse(float t, float at, float width) {
        float u = Math.abs(t - at) / width;
        return u < 1 ? (float)(.5 + .5 * Math.cos(Math.PI * u)) : 0;
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float phase = ((now - start) % mood.periodMs) / (float)mood.periodMs;
        float t = phase * 5.76f;
        double a = phase * 2 * Math.PI;
        float glance = pulse(t, 1.38f, .85f) - .85f * pulse(t, 3.9f, .82f);
        float blink = pulse(t, 2.1f, .145f), wink = pulse(t, 4.25f, .255f);
        float touch = pulse((now - tapped) / 1000f, .20f, .20f);
        float lift = pulse(t, 1.36f, .65f);
        c.drawColor(Color.BLACK);
        c.save();
        boolean rotated = !preview && getHeight() > getWidth();
        if (rotated) { c.translate(0, getHeight()); c.rotate(-90); }
        float w = rotated ? getHeight() : getWidth(), h = rotated ? getWidth() : getHeight();
        float scale = Math.min(w / 904f, h / 572f);
        c.translate((w - 904 * scale) / 2, (h - 572 * scale) / 2);
        c.scale(scale, scale);
        paint.setColor(Color.WHITE);
        paint.setShader(glow);
        c.drawRect(0, 0, 904, 572, paint);
        paint.setShader(null);
        for (int i = 0; i < sprites.length; i++) {
            boolean brow = i < 2, left = (i % 2) == 0;
            float narrow = Math.max(left ? 0 : wink, left == winkLeft ? touch : 0);
            float dx = glance * (brow ? 4 : 8);
            float dy = (float)(1.3 * Math.sin(a) + .55 * Math.sin(2 * a));
            float angle = glance * (left ? 2.2f : 1.6f);
            float sy = 1 + (float)(.012 * Math.sin(a));
            switch (mood) {
                case HAPPY:
                    dy -= 12 * (float)Math.abs(Math.sin(2 * a));
                    angle += left ? -8 : 8;
                    if (brow) { dy -= 13; sy *= .86f; }
                    else sy *= .76f;
                    break;
                case CURIOUS:
                    dx += 13 * glance;
                    angle += left ? 8 : -3;
                    if (brow) { dy += left ? -22 : 7; angle += left ? 5 : -3; }
                    else sy *= left ? 1.12f : .89f;
                    break;
                case SLEEPY:
                    dx *= .25f;
                    angle += left ? 5 : -5;
                    dy += brow ? 23 : 9;
                    if (brow) sy *= .72f; else sy *= .42f + .09f * (float)Math.cos(a);
                    break;
                default: break;
            }
            if (brow) {
                dy += -lift * (left ? 12 : 4) + 3 * blink + 7 * narrow;
                angle += lift * (left ? 4 : -1.5f);
            } else {
                sy *= 1 - .94f * Math.max(blink, narrow);
                dy += 2 * (blink + narrow);
            }
            Bitmap sprite = sprites[i];
            float hw = sprite.getWidth() * .5f * (1 + (float)(.009 * Math.sin(a)));
            float hh = sprite.getHeight() * .5f * sy;
            dest.set(-hw, -hh, hw, hh);
            c.save();
            c.translate(centerX[i] + dx, centerY[i] + dy);
            c.rotate(-angle);
            paint.setColorFilter(eyeColor);
            c.drawBitmap(sprite, null, dest, paint);
            c.restore();
        }
        paint.setColorFilter(null);
        long wall = System.currentTimeMillis();
        if (minute != wall / 60000) {
            minute = wall / 60000;
            date.setTime(wall);
            clock = format.format(date);
        }
        paint.setColor(0xff556067);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(13);
        c.drawText(clock, 580, 530, paint);
        c.restore();
        if (isShown()) postInvalidateDelayed(40);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP) {
            float x = preview || getWidth() >= getHeight() ? e.getX() / getWidth() : 1 - e.getY() / getHeight();
            winkLeft = x < .645f;
            tapped = SystemClock.uptimeMillis();
            performClick();
            invalidate();
        }
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }
}
