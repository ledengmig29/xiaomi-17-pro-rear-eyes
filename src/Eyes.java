package local.reareyes.offline;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.*;

public class Eyes extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getDisplay() == null || getDisplay().getDisplayId() != 1) {
            finish();
            return;
        }
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams layout = getWindow().getAttributes();
        layout.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        getWindow().setAttributes(layout);
        prefs = getSharedPreferences(Appearance.STORE, MODE_PRIVATE);
        prefs.registerOnSharedPreferenceChangeListener(this);
        onSharedPreferenceChanged(prefs, null);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(new Face(this, false));
        hideBars();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
        if (key != null && !Appearance.AUTO_BRIGHTNESS_KEY.equals(key) && !Appearance.BRIGHTNESS_KEY.equals(key)) return;
        float brightness = Appearance.rearWindowBrightness(
            prefs.getBoolean(Appearance.AUTO_BRIGHTNESS_KEY, true),
            prefs.getInt(Appearance.BRIGHTNESS_KEY, Appearance.DEFAULT_BRIGHTNESS));
        WindowManager.LayoutParams layout = getWindow().getAttributes();
        if (layout.screenBrightness != brightness) {
            layout.screenBrightness = brightness;
            getWindow().setAttributes(layout);
        }
    }

    @Override protected void onDestroy() {
        if (prefs != null) prefs.unregisterOnSharedPreferenceChangeListener(this);
        super.onDestroy();
    }

    private void hideBars() {
        WindowInsetsController ctrl = getWindow().getInsetsController();
        if (ctrl != null) {
            ctrl.hide(WindowInsets.Type.systemBars());
            ctrl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) hideBars();
    }

}
