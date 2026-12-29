package app.plaincalculator.titanium;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.widget.FrameLayout;

public final class Main extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private FrameLayout host;
    private final Runnable redraw=this::draw;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        host=new FrameLayout(this);
        host.setBackgroundColor(0xffaebcc7);
        if (Build.VERSION.SDK_INT>=30) configureInsets();
        host.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,or,ob)->{
            if (r-l!=or-ol || bottom-t!=ob-ot) schedule();
        });
        setContentView(host);
    }
    @android.annotation.TargetApi(30)
    private void configureInsets() {
        getWindow().setDecorFitsSystemWindows(false);
        host.setOnApplyWindowInsetsListener((v,i)->{
            Insets pads=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(pads.left,pads.top,pads.right,pads.bottom);
            schedule();
            return i;
        });
    }
    private void schedule() {
        host.removeCallbacks(redraw);
        host.post(redraw);
    }
    private void draw() {
        float density=getResources().getDisplayMetrics().density;
        float w=(host.getWidth()-host.getPaddingLeft()-host.getPaddingRight())/density;
        float h=(host.getHeight()-host.getPaddingTop()-host.getPaddingBottom())/density;
        if (w<=0 || h<=0) return;
        host.removeAllViews();
        host.addView(new Panel(this,0,w,h).render().apply(this,host));
    }
    @Override public void onSharedPreferenceChanged(SharedPreferences prefs,String key) { schedule(); }
    @Override protected void onStart() {
        super.onStart(); Widget.prefs(this,0).registerOnSharedPreferenceChangeListener(this); schedule();
    }
    @Override protected void onStop() {
        Widget.prefs(this,0).unregisterOnSharedPreferenceChangeListener(this); super.onStop();
    }
}
