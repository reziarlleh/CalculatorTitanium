package app.plaincalculator.titanium;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.SizeF;
import android.widget.RemoteViews;
import java.util.*;

public final class Widget extends AppWidgetProvider {
    static SharedPreferences prefs(Context c,int id) { return c.getSharedPreferences("panel"+id,0); }
    static Calculator load(Context c,int id) {
        Properties props=new Properties();
        props.putAll(prefs(c,id).getAll());
        return new Calculator(props);
    }
    static void save(Context c,int id,Calculator state) {
        SharedPreferences.Editor edit=prefs(c,id).edit().clear();
        for (String k:state.p.stringPropertyNames()) edit.putString(k,state.p.getProperty(k));
        edit.apply();
        if (id!=0) update(c,id);
    }
    static void press(Context c,int id,String key) {
        Calculator state=load(c,id);
        state.press(key);
        if (key.startsWith("mode:")) state.p.remove("notice");
        save(c,id,state);
    }
    private static void update(Context ctx,int id) {
        AppWidgetManager manager=AppWidgetManager.getInstance(ctx);
        Bundle opts=manager.getAppWidgetOptions(id);
        ArrayList<SizeF> sizes=Build.VERSION.SDK_INT>=31
            ? opts.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES) : null;
        if (Build.VERSION.SDK_INT>=31 && sizes!=null && !sizes.isEmpty() && sizes.size()<=4) {
            Map<SizeF,RemoteViews> views=new LinkedHashMap<>();
            for (SizeF size:sizes)
                views.put(size,new Panel(ctx,id,size.getWidth(),size.getHeight()).render());
            manager.updateAppWidget(id,new RemoteViews(views));
        } else {
            int minW=opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,270);
            int maxH=opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,340);
            int maxW=opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,minW);
            int minH=opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,maxH);
            RemoteViews portrait=new Panel(ctx,id,minW,maxH).render();
            manager.updateAppWidget(id,minW==maxW && minH==maxH ? portrait :
                new RemoteViews(new Panel(ctx,id,maxW,minH).render(),portrait));
        }
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids) {
        for (int id:ids) update(c,id);
    }
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle opts) {
        update(c,id);
    }
    @Override public void onDeleted(Context c,int[] ids) {
        for (int id:ids) {
            if (Build.VERSION.SDK_INT>=24) c.deleteSharedPreferences("panel"+id);
            else prefs(c,id).edit().clear().apply();
        }
    }
    @Override public void onReceive(Context ctx,Intent intent) {
        if (!"app.plaincalculator.titanium.KEY".equals(intent.getAction())) {
            super.onReceive(ctx,intent); return;
        }
        int id=intent.getIntExtra("id",0);
        String key=intent.getStringExtra("key");
        if (key==null) return;
        if (!key.equals("refresh")) { press(ctx,id,key); return; }
        Calculator calc=load(ctx,id);
        if (calc.mode()<5) return;
        calc.p.put("notice","Загрузка…"); save(ctx,id,calc);
        Context app=ctx.getApplicationContext();
        PendingResult pending=goAsync();
        Rates.NETWORK.execute(()->{
            boolean ok=new Rates(app,calc.mode()).refresh();
            new Handler(Looper.getMainLooper()).post(()->{
                try {
                    Calculator current=load(app,id);
                    if (current.mode()==calc.mode()) {
                        if (ok) current.p.remove("notice");
                        else current.p.put("notice","Ошибка сети · Повторить");
                        save(app,id,current);
                    }
                } finally { pending.finish(); }
            });
        });
    }
}
