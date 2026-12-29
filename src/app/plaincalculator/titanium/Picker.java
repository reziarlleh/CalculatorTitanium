package app.plaincalculator.titanium;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import java.util.*;
import static app.plaincalculator.titanium.Calculator.*;

public final class Picker extends Activity {
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        int id=getIntent().getIntExtra("id",0);
        Calculator calc=Widget.load(this,id);
        String key=getIntent().getStringExtra("key");
        if (key==null) { finish(); return; }
        String title;
        String[] choices;
        switch(key) {
            case "?mode": title="Режим"; choices=MODES; break;
            case "?word": title="Разрядность"; choices=WORDS; break;
            case "?shift": title="Сдвиг битов"; choices=SHIFTS; break;
            case "?logic": title="Побитовые"; choices="AND OR NOT NAND NOR XOR".split(" "); break;
            case "?trig": title="Тригонометрия"; choices="sin cos tan sec csc cot asin acos atan sinh cosh tanh".split(" "); break;
            case "?func": title="Функции"; choices="|x| ⌊x⌋ ⌈x⌉ rand →dms →deg".split(" "); break;
            default:
                title=key.equals("?from")?"Из":"В";
                choices=(calc.mode()==3 ? Units.LENGTH : calc.mode()==4 ? Units.VOLUME :
                    new Rates(this,calc.mode()).units).keySet().toArray(new String[0]);
                if (choices.length==0) {
                    new AlertDialog.Builder(this).setMessage("Сначала обновите курсы валют")
                        .setPositiveButton("ОК",null).setOnDismissListener(d->finish()).show();
                    return;
                }
        }
        String[] labels=choices.clone();
        if (calc.mode()>=5 && (key.equals("?from")||key.equals("?to"))) {
            for (int i=0;i<labels.length;i++) {
                try { labels[i]+="   "+Currency.getInstance(choices[i]).getDisplayName(new Locale("ru")); }
                catch (IllegalArgumentException ignored) {}
            }
        }
        new AlertDialog.Builder(this).setTitle(title).setItems(labels,(d,i)->{
            String action;
            switch(key) {
                case "?mode": case "?word": case "?shift": action=key.substring(1)+":"+i; break;
                case "?from": case "?to": action=key.substring(1)+":"+choices[i]; break;
                default: action=choices[i];
            }
            Widget.press(this,id,action);
        }).setOnDismissListener(d->finish()).show();
    }
}
