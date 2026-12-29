package app.plaincalculator.titanium;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.widget.RemoteViews;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Map;
import static app.plaincalculator.titanium.Calculator.*;

final class Panel {
    private static final int DP=TypedValue.COMPLEX_UNIT_DIP;
    private static final int WHITE=0xfff6fafc, INK=0xff182534, MUTED=0xffaac6db, GOLD=0xffffce83;
    private final Context context;
    private final Calculator c;
    private final int id;
    private final RemoteViews panel;
    private final float width, height;
    private final Paint measure=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayList<LegacyLine> legacyLines=new ArrayList<>();
    private static final class LegacyLine {
        final RemoteViews view;
        final float maxSize;
        LegacyLine(RemoteViews view,float maxSize) { this.view=view; this.maxSize=maxSize; }
    }
    private float displayHeight;
    private float cell;

    Panel(Context ctx,int widgetId,float w,float h) {
        context=ctx; id=widgetId;
        c=Widget.load(ctx,id);
        panel=view(R.layout.panel);
        width=w-12; height=h-20;
    }
    private RemoteViews view(int layout) { return new RemoteViews(context.getPackageName(),layout); }
    private PendingIntent action(String key) {
        boolean pick=key.startsWith("?");
        Intent intent=new Intent(context,pick ? Picker.class : Widget.class);
        intent.setAction("app.plaincalculator.titanium.KEY");
        intent.setData(Uri.fromParts("titanium",id+":"+key,null));
        intent.putExtra("id",id).putExtra("key",key);
        int flags=PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        return pick ? PendingIntent.getActivity(context,0,intent,flags)
                    : PendingIntent.getBroadcast(context,0,intent,flags);
    }
    RemoteViews render() {
        panel.removeAllViews(R.id.lcd); panel.removeAllViews(R.id.pad);
        panel.setTextViewText(R.id.title,"☰    "+MODES[c.mode()]+"  ▾");
        float titleHeight=Math.max(22,Math.min(44,height*.08f));
        displayHeight=height-titleHeight-3;
        sizeText(panel,R.id.title,titleHeight,Math.min(19,Math.max(12,width/22)));
        panel.setOnClickPendingIntent(R.id.title,action("?mode"));
        if (c.mode()>=3) converter();
        else {
            String memory=c.p.containsKey(c.mode()==2?"binaryMemory":"memory")?"M    ":"";
            String expr=c.p.getProperty("last",c.expr()).replace('.',',');
            if (!expr.isEmpty() || !memory.isEmpty()) line(memory+expr,null,MUTED,R.layout.detail);
            line(c.display(),null,WHITE,R.layout.line);
            if (c.mode()==0) simple();
            else if (c.mode()==1) scientific();
            else programmer();
        }
        if (!legacyLines.isEmpty()) {
            // Android 6 and 7 lack TextView auto-sizing. Fit each weighted LCD row.
            float rowSize=Math.max(8,displayHeight/legacyLines.size()*.78f);
            for (LegacyLine line:legacyLines) {
                line.view.setTextViewTextSize(R.id.line,DP,Math.min(rowSize,line.maxSize));
                panel.addView(R.id.lcd,line.view);
            }
        }
        return panel;
    }
    private void sizeText(RemoteViews view,int id,float h,float font) {
        view.setTextViewTextSize(id,DP,font);
        if (Build.VERSION.SDK_INT>=31) {
            view.setViewLayoutHeight(id,h,DP);
        } else {
            // Earlier RemoteViews can size a wrap_content TextView using pixel padding.
            float density=context.getResources().getDisplayMetrics().density;
            measure.setTextSize(font*density);
            int padding=Math.max(0,Math.round(h*density)-measure.getFontMetricsInt(null));
            view.setViewPadding(id,id==R.id.title?Math.round(5*density):0,padding/2,0,padding-padding/2);
        }
    }
    private void line(String label,String action,int color,int layout) {
        RemoteViews text=view(layout);
        text.setTextViewText(R.id.line,label);
        text.setTextColor(R.id.line,color);
        if (action!=null) text.setOnClickPendingIntent(R.id.line,action(action));
        if (Build.VERSION.SDK_INT>=26) panel.addView(R.id.lcd,text);
        else {
            float max=layout==R.layout.line ? 64 : layout==R.layout.amount ? 36 : 17;
            measure.setTextSize(max);
            float fit=max*(width-22)/Math.max(1,measure.measureText(label));
            legacyLines.add(new LegacyLine(text,Math.max(8,Math.min(max,fit))));
        }
    }
    private void simple() {
        cell=Math.min(width*.17f,height*.73f/6.65f);
        row(.65f,"MC MR M+ M− MS");
        row(1,"% CE C ⌫"); row(1,"1/x x² √x ÷");
        row(1,"7 8 9 ×"); row(1,"4 5 6 −"); row(1,"1 2 3 +"); row(1,"± 0 , =");
    }
    private void scientific() {
        boolean second=c.flag("second");
        cell=Math.min(width*.135f,height*.76f/9.25f);
        row(.75f,ANGLES[c.index("angle")]+"~Угол F-E ?trig ?func");
        row(.7f,"MC MR M+ M− MS");
        row(1,"2ⁿᵈ π e C ⌫");
        row(1,second ? "x³ 1/x |x| exp mod" : "x² 1/x |x| exp mod");
        row(1,second ? "∛x ( ) n! ÷" : "√x ( ) n! ÷");
        row(1,(second ? "ʸ√x":"xʸ")+" 7 8 9 ×");
        row(1,(second ? "2ˣ":"10ˣ")+" 4 5 6 −");
        row(1,(second ? "logᵧ":"log")+" 1 2 3 +");
        row(1,(second ? "eˣ":"ln")+" ± 0 , =");
    }
    private void programmer() {
        boolean bits=c.flag("bits");
        BigInteger v=c.value().toBigInteger();
        for (int i=0;i<4;i++) {
            boolean active=c.base()==RADIX[i];
            line((active?"▸  ":"")+BASES[i]+"    "+c.digits(v,RADIX[i]),"base:"+i,active?GOLD:MUTED,R.layout.detail);
        }
        cell=Math.min(width*.126f,height*.57f/7.5f);
        row(.8f,(bits?"Клавиши":"Биты")+" "+WORDS[c.index("word")]+"~?word MS MR MC");
        if (!bits) {
            row(.8f,"?logic ?shift");
            row(1,"A ≪ ≫ AC ⌫"); row(1,"B ( ) % ÷"); row(1,"C 7 8 9 ×");
            row(1,"D 4 5 6 −"); row(1,"E 1 2 3 +"); row(1,"F ± 0 · =");
        } else {
            for (int top=c.width()-1; top>=0;top-=16) {
                StringBuilder keys=new StringBuilder(), labels=new StringBuilder();
                for (int i=top;i>=Math.max(top-15,0);i--) {
                    keys.append(v.testBit(i)?"1":"0").append("~bit:").append(i).append(' ');
                    if (i%4==0) labels.append(i).append("~label ");
                }
                row(1.1f,keys.toString()); row(.55f,labels.toString());
            }
        }
    }
    private void converter() {
        Rates rates=c.mode()>=5 ? new Rates(context,c.mode()) : null;
        Map<String,BigDecimal> map=rates!=null ? rates.units : c.mode()==3 ? Units.LENGTH : Units.VOLUME;
        String a=c.from(), b=c.to();
        boolean ok=map.containsKey(a)&&map.containsKey(b);
        line(c.display(),null,WHITE,R.layout.amount);
        line(a+"  ▾","?from",MUTED,R.layout.detail);
        line(ok?format(Units.convert(c.value(),map,a,b)):"—",null,GOLD,R.layout.amount);
        line(b+"  ▾","?to",MUTED,R.layout.detail);
        if (rates!=null) {
            String note=ok?"1 "+a+" = "+format(Units.convert(BigDecimal.ONE,map,a,b))+" "+b+"   "+rates.date(a,b):"Загрузите курсы";
            line(note,"refresh",MUTED,R.layout.detail);
            line("↻   "+c.p.getProperty("notice","Обновить курсы"),"refresh",GOLD,R.layout.detail);
        }
        cell=Math.min(width*.18f,height*(rates==null?.62f:.51f)/5);
        row(1,"⇅ CE ⌫"); row(1,"7 8 9"); row(1,"4 5 6"); row(1,"1 2 3"); row(1,"± 0 ,");
    }
    private void row(float scale,String items) {
        RemoteViews r=view(R.layout.row);
        String[] list=items.split(" ");
        float h=Math.max(10,cell*scale-2), w=width/list.length-3;
        displayHeight-=h+2;
        for (String token:list) {
            String[] split=token.split("~");
            String label=split[0],key=split[split.length-1];
            switch (key) {
                case "?trig": label="Триг. ▾"; break;
                case "?func": label="Функц. ▾"; break;
                case "?logic": label="Побитовые ▾"; break;
                case "?shift": label="Сдвиг битов ▾"; break;
            }
            boolean num=label.length()==1 && "0123456789ABCDEF".contains(label);
            boolean off="·".equals(label) || c.mode()==2 && num && !key.startsWith("bit:") && Character.digit(label.charAt(0),c.base())<0;
            boolean op=label.length()==1 && "÷×−+".contains(label);
            boolean active=label.equals("=") || (key.startsWith("bit:") && label.equals("1"))
                || (key.equals("2ⁿᵈ") && c.flag("second")) || (key.equals("F-E") && c.flag("fe"));
            boolean caption=key.equals("label");
            int bg=caption?0:active?R.drawable.gold:op?R.drawable.op:off?0:num?R.drawable.digit:R.drawable.aux_key;
            int ink=off?0xff8895a1:op?WHITE:(key.equals("AC")||key.equals("C")&&c.mode()!=2)?0xff9b382c:INK;
            RemoteViews button=view(R.layout.key);
            button.setInt(R.id.key,"setBackgroundResource",bg);
            button.setTextViewText(R.id.key,label);
            button.setTextColor(R.id.key,ink);
            float font=Math.min(h*(caption?.76f:num||op||active?.53f:.43f),w/(.69f*label.length()+.15f));
            sizeText(button,R.id.key,h,Math.min(38,font));
            if (!caption && !off) button.setOnClickPendingIntent(R.id.key,action(key));
            r.addView(R.id.row,button);
        }
        panel.addView(R.id.pad,r);
    }
}
