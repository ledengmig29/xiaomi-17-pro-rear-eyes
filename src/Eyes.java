package local.reareyes.offline;

import android.app.Activity;
import android.os.Bundle;
import android.os.SystemClock;
import android.graphics.*;
import android.view.*;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Eyes extends Activity {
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
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(new Face());
        hideBars();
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

    private final class Face extends View {
        // Sprite centers in the 904 x 572 rear screen coordinate system.
        private final float[] centerX = {462.8f,669.5f,471.8f,685.1f};
        private final float[] centerY = {128.5f,108.5f,292.6f,277.1f};
        private final Bitmap[] sprites = new Bitmap[4];
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF dest = new RectF();
        private final SimpleDateFormat format = new SimpleDateFormat("HH:mm", Locale.ROOT);
        private final Date date = new Date();
        private final long start = SystemClock.uptimeMillis();
        private final RadialGradient glow = new RadialGradient(570,286,200,0xff171a1c,0xff000000,Shader.TileMode.CLAMP);
        private long tapped = -10000, minute = -1;
        private boolean winkLeft;
        private String clock = "";
        Face() {
            super(Eyes.this);
            setClickable(true);
            setContentDescription("背屏眼睛，轻点眨眼");
            for (int i=0; i<4; i++) {
                try (InputStream in = getAssets().open("face"+i+".png")) {
                    sprites[i] = BitmapFactory.decodeStream(in);
                } catch (IOException e) { throw new IllegalStateException(e); }
            }
        }

        private float pulse(float t, float at, float width) {
            float u = Math.abs(t-at)/width;
            return u<1 ? (float)(.5+.5*Math.cos(Math.PI*u)) : 0;
        }

        @Override protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float t=((now-start)%5760)/1000f;
            double a=t*2*Math.PI/5.76;
            float glance=pulse(t,1.38f,.85f)-.85f*pulse(t,3.9f,.82f);
            float blink=pulse(t,2.1f,.145f), wink=pulse(t,4.25f,.255f);
            float touch=pulse((now-tapped)/1000f,.20f,.20f);
            float lift=pulse(t,1.36f,.65f);
            c.drawColor(Color.BLACK);
            c.save();
            if (getHeight()>getWidth()) { c.translate(0,getHeight()); c.rotate(-90); }
            float w=Math.max(getWidth(),getHeight()), h=Math.min(getWidth(),getHeight());
            float scale=Math.min(w/904f,h/572f);
            c.translate((w-904*scale)/2,(h-572*scale)/2);
            c.scale(scale,scale);
            paint.setColor(Color.WHITE);
            paint.setShader(glow);
            c.drawRect(0,0,904,572,paint);
            paint.setShader(null);
            for (int i=0;i<4;i++) {
                boolean brow=i<2, left=(i%2)==0;
                float narrow=Math.max(left?0:wink, left==winkLeft?touch:0);
                float dx=glance*(brow?4:8);
                float dy=(float)(1.3*Math.sin(a)+.55*Math.sin(2*a));
                float angle=glance*(left?2.2f:1.6f);
                float sy=1+(float)(.012*Math.sin(a));
                if (brow) {
                    dy+=-lift*(left?12:4)+3*blink+7*narrow;
                    angle+=lift*(left?4:-1.5f);
                } else {
                    sy*=1-.94f*Math.max(blink,narrow);
                    dy+=2*(blink+narrow);
                }
                Bitmap sprite=sprites[i];
                float hw=sprite.getWidth()*.5f*(1+(float)(.009*Math.sin(a)));
                float hh=sprite.getHeight()*.5f*sy;
                dest.set(-hw,-hh,hw,hh);
                c.save();
                c.translate(centerX[i]+dx,centerY[i]+dy);
                c.rotate(-angle);
                c.drawBitmap(sprite,null,dest,paint);
                c.restore();
            }
            long wall=System.currentTimeMillis();
            if (minute!=wall/60000) {
                minute=wall/60000;
                date.setTime(wall);
                clock=format.format(date);
            }
            paint.setColor(0xff556067);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(13);
            c.drawText(clock,580,530,paint);
            c.restore();
            if (isShown()) postInvalidateDelayed(40);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction()==MotionEvent.ACTION_UP) {
                float x=getWidth()>=getHeight()?e.getX()/getWidth():1-e.getY()/getHeight();
                winkLeft=x<.645f;
                tapped=SystemClock.uptimeMillis();
                performClick();
                invalidate();
            }
            return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
