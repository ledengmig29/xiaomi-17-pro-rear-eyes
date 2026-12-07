package local.reareyes.offline;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

public class Launch extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            // Xiaomi 17 Pro exposes its internal rear screen as logical display 1.
            ActivityOptions options = ActivityOptions.makeBasic().setLaunchDisplayId(1);
            startActivity(new Intent(this, Eyes.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options.toBundle());
        } catch (SecurityException | IllegalArgumentException ex) {
            Log.w("RearEyes", "Rear display launch unavailable", ex);
            Toast.makeText(this, "系统暂未开放背屏启动。可唤醒背屏后重试，或使用已保存的背屏壁纸。", Toast.LENGTH_LONG).show();
        } finally {
            finish();
        }
    }
}
