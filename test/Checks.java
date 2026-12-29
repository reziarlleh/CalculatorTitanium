package app.plaincalculator.titanium;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Properties;

public final class Checks {
    private static int count;
    private static void check(String keys,String expected) {
        Calculator calc=new Calculator(new Properties());
        for (String key:keys.split(" ")) calc.press(key);
        if (!expected.equals(calc.display())) throw new AssertionError(keys+" -> "+calc.display()+" expected "+expected);
        count++;
    }
    private static void convert(Map<String,BigDecimal> units,String a,String b,String expected) {
        BigDecimal actual=Units.convert(BigDecimal.ONE,units,a,b);
        if (actual.compareTo(new BigDecimal(expected))!=0) throw new AssertionError(a+" -> "+b+" "+actual);
        count++;
    }
    public static void main(String[] args) {
        check("0 , 1 + 0 , 2 =","0,3");
        check("2 + 3 × 4 =","20");
        check("1 0 0 + 1 5 % =","115");
        check("8 × 5 0 % =","4");
        check("8 ÷ 0 =","Ошибка");
        check("8 ÷ 0 = 5 + 4 =","9");
        check("8 + 2 CE 4 =","12");
        check("9 MS 5 M+ C MR","14");
        check("4 1/x","0,25");
        check("2 + 9 √x =","5");
        check("mode:1 2 + 3 × 4 =","14");
        check("mode:1 ( 2 + 3 ) × 4 =","20");
        check("mode:1 7 × ( 2 + 3 ) =","35");
        check("mode:1 3 0 sin","0,5");
        check("mode:1 9 0 tan","Ошибка");
        check("mode:1 9 0 cos","0");
        check("mode:1 8 ± ʸ√x 3 =","-2");
        check("mode:1 5 n!","120");
        check("mode:1 2 xʸ 1 0 =","1024");
        check("mode:1 1 0 exp 2 =","1000");
        check("mode:2 1 0 base:0","A");
        check("mode:2 base:0 C A F E base:1","51966");
        check("mode:2 word:3 1 2 7 + 1 =","-128");
        check("mode:2 base:3 1 0 2","10");
        check("mode:2 8 OR 3 =","11");
        check("mode:2 7 XOR 3 =","4");
        check("mode:2 8 AND 3 =","0");
        check("mode:2 1 ≪ 3 =","8");
        check("mode:2 1 ≪ 1 ± =","Ошибка");
        check("mode:2 1 ≪ 2 1 4 7 4 8 3 6 4 8 =","Ошибка");
        check("mode:2 1 ≪ 2 1 4 7 4 8 3 6 4 7 =","0");
        check("mode:2 word:3 1 ± ≫ 1 =","-1");
        check("mode:2 word:3 shift:1 1 ± ≫ 1 =","127");
        check("mode:2 word:3 shift:2 1 ≫ 1 =","-128");
        check("mode:2 word:3 bit:7 bit:0","-127");
        check("mode:2 9 ÷ 2 =","4");
        convert(Units.LENGTH,"Миля","Метр","1609.344");
        convert(Units.LENGTH,"Аршин","Вершок","16");
        convert(Units.VOLUME,"Галлон (США)","Миллилитр","3785.411784");
        convert(Units.VOLUME,"Галлон (брит.)","Литр","4.54609");
        System.out.println("Passed "+count+" checks");
    }
}
