package app.plaincalculator.titanium;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Properties;

final class Calculator {
    static final String[] MODES = {"Обычный", "Инженерный", "Программист", "Длина", "Объём",
        "Нацбанк РК", "Все валюты"};
    static final String[] ANGLES = {"DEG", "RAD", "GRAD"};
    static final String[] WORDS = {"QWORD", "DWORD", "WORD", "BYTE"};
    static final String[] SHIFTS = {"Арифметический", "Логический", "Циклический", "Через перенос"};
    static final String[] BASES = {"HEX", "DEC", "OCT", "BIN"};
    static final int[] RADIX = {16, 10, 8, 2};
    static final MathContext MC = MathContext.DECIMAL128;
    static final String OPS = " + − × ÷ mod % exp xʸ ʸ√x logᵧ AND OR XOR NAND NOR ≪ ≫ ";
    final Properties p;
    Calculator(Properties state) { p = state; }
    int index(String name) { return Integer.parseInt(p.getProperty(name, "0")); }
    int mode() { return index("mode"); }
    int width() { return 64 >> index("word"); }
    int base() { return RADIX[Integer.parseInt(p.getProperty("base","1"))]; }
    String entry() { return p.getProperty("entry", "0"); }
    String expr() { return p.getProperty("expr", ""); }
    boolean flag(String key) { return "1".equals(p.getProperty(key)); }
    void toggle(String key) { p.put(key, flag(key) ? "0" : "1"); }
    String from() { return p.getProperty("from"+mode(), new String[]{"","","","Метр","Литр","USD","USD"}[mode()]); }
    String to() { return p.getProperty("to"+mode(), new String[]{"","","","Километр","Миллилитр","KZT","EUR"}[mode()]); }
    void clear() {
        for (String name : new String[]{"entry","expr","fresh","error","operand","last"}) p.remove(name);
    }
    static String format(BigDecimal num) {
        BigDecimal n = num.round(new MathContext(15)).stripTrailingZeros();
        int e = n.precision() - n.scale() - 1;
        return (e < -10 || e > 16 ? n.toString() : n.toPlainString()).replace('.',',');
    }
    String display() {
        if (flag("error")) return "Ошибка";
        if (mode()==2) return digits(value().toBigInteger(), base());
        if (mode()==1 && flag("fe")) return String.format(Locale.ROOT, "%.9E",value()).replace('.',',');
        return flag("fresh") ? format(value()) : entry().replace('.',',');
    }
    BigInteger wrap(BigInteger n) {
        BigInteger mod = BigInteger.ONE.shiftLeft(width());
        BigInteger u = n.mod(mod);
        return u.testBit(width()-1) ? u.subtract(mod) : u;
    }
    String digits(BigInteger n, int radix) {
        n = wrap(n);
        if (radix!=10) n=n.mod(BigInteger.ONE.shiftLeft(width()));
        return n.toString(radix).toUpperCase(Locale.ROOT);
    }
    BigDecimal value() {
        return mode()==2 ? new BigDecimal(wrap(new BigInteger(entry(), base()))) : new BigDecimal(entry());
    }
    void result(BigDecimal n) {
        if (Math.abs((long)n.scale())>10000) throw new ArithmeticException();
        p.put("operand","1");
        p.put("entry", mode()==2 ? digits(n.toBigInteger(), base()) : n.stripTrailingZeros().toString());
        p.put("fresh","1");
    }
    void press(String k) {
        try {
            if (flag("error")) clear();
            if (k.startsWith("mode:")) {
                clear(); p.put("mode",k.substring(5)); return;
            }
            if (k.startsWith("base:") || k.startsWith("word:")) {
                BigDecimal n = value();
                p.put(k.substring(0,4),k.substring(5));
                result(n); return;
            }
            if (k.startsWith("shift:")) { p.put("shift",k.substring(6)); return; }
            if (k.startsWith("bit:")) {
                p.remove("last");
                result(new BigDecimal(value().toBigInteger().flipBit(Integer.parseInt(k.substring(4)))));
                return;
            }
            if (k.startsWith("from:") || k.startsWith("to:")) {
                String[] pair=k.split(":",2);
                p.put(pair[0]+mode(),pair[1]); return;
            }
            String mem = mode()==2 ? "binaryMemory" : "memory";
            BigDecimal saved = new BigDecimal(p.getProperty(mem,"0"));
            switch (k) {
                case "AC": clear(); return;
                case "C": if (mode()!=2) { clear(); return; } break;
                case "CE": p.remove("last"); p.remove("entry"); p.remove("fresh"); p.remove("operand"); return;
                case "⇅":
                    String a = from(); p.put("from"+mode(),to()); p.put("to"+mode(),a); return;
                case "2ⁿᵈ": toggle("second"); return;
                case "F-E": toggle("fe"); return;
                case "Биты": case "Клавиши": toggle("bits"); return;
                case "Угол": p.put("angle",""+((index("angle")+1)%3)); return;
                case "MC": p.remove(mem); return;
                case "MR": result(saved); return;
                case "MS": p.put(mem,value().toString()); p.put("fresh","1"); return;
                case "M+": p.put(mem,saved.add(value(),MC).toString()); p.put("fresh","1"); return;
                case "M−": p.put(mem,saved.subtract(value(),MC).toString()); p.put("fresh","1"); return;
                case "⌫":
                    if (!flag("fresh")) {
                        String s=entry().substring(0,entry().length()-1);
                        p.put("entry",s.isEmpty()||s.equals("-") ? "0":s);
                    }
                    return;
                case "=":
                    if (expr().isEmpty()) { result(value()); return; }
                    String full=expr()+value().toString();
                    result(evaluate(full.trim()));
                    p.put("last",full.trim()+" ="); p.remove("expr"); p.remove("operand"); return;
                case "(":
                    if (expr().length()>1000) return;
                    p.remove("last");
                    p.put("expr",expr()+"( "); p.put("fresh","1"); p.remove("entry"); return;
                case ")":
                    int start=expr().lastIndexOf("( ");
                    if (start<0) return;
                    result(evaluate((expr().substring(start+2)+value()).trim()));
                    p.put("expr",expr().substring(0,start)); return;
                case "%":
                    if (mode()!=2) {
                        BigDecimal ratio=value().movePointLeft(2);
                        if (expr().endsWith("+ ") || expr().endsWith("− ")) {
                            String[] tokens=expr().trim().split(" ");
                            ratio=ratio.multiply(new BigDecimal(tokens[tokens.length-2]),MC);
                        }
                        result(ratio); return;
                    }
            }
            p.remove("last");
            if (k.length()==1 && "0123456789ABCDEF,".contains(k)) {
                String s=flag("fresh") ? "0":entry();
                if (k.equals(",")) {
                    if (mode()==2 || s.contains(".")) return;
                    s+=".";
                } else {
                    if (mode()==2 && Character.digit(k.charAt(0),base())<0) return;
                    s=s.equals("0")?k:s+k;
                }
                if (mode()==2) {
                    BigInteger x=new BigInteger(s,base());
                    if (x.bitLength()>width() || (base()==10 && x.bitLength()>=width())) return;
                } else if (s.length()>28) return;
                p.put("entry",s); p.remove("fresh"); return;
            }
            if (OPS.contains(" "+k+" ")) {
                if (expr().length()>1000) return;
                String before=expr();
                if (flag("fresh") && !before.isEmpty() && !before.endsWith("( ") && !flag("operand")) {
                    before=before.substring(0,before.trim().lastIndexOf(' ')+1);
                } else {
                    if (mode()==0 && !before.isEmpty()) {
                        result(evaluate(before+value())); before="";
                    }
                    before+=value()+" ";
                }
                p.put("expr",before+k+" "); p.put("fresh","1"); p.remove("operand"); return;
            }
            result(unary(k,value()));
            p.put("operand","1");
        } catch (ArithmeticException | IllegalArgumentException | java.util.NoSuchElementException e) {
            clear(); p.put("error","1");
        }
    }

    private int priority(String op) {
        switch(op) {
            case "(": return -1;
            case "OR": case "NOR": return 0;
            case "XOR": return 1;
            case "AND": case "NAND": return 2;
            case "≪": case "≫": return 3;
            case "+": case "−": return 4;
            case "×": case "÷": case "mod": case "%": return 5;
            default: return 6;
        }
    }
    private BigDecimal evaluate(String s) {
        ArrayDeque<BigDecimal> numbers=new ArrayDeque<>();
        ArrayDeque<String> ops=new ArrayDeque<>();
        for (String t:s.split(" +")) {
            if (t.equals("(")) ops.push(t);
            else if (OPS.contains(" "+t+" ")) {
                while (!ops.isEmpty() && (priority(ops.peek())>priority(t)
                        || priority(ops.peek())==priority(t) && priority(t)!=6)) {
                    reduce(numbers,ops.pop());
                }
                ops.push(t);
            } else numbers.push(new BigDecimal(t));
        }
        while (!ops.isEmpty()) {
            String op=ops.pop();
            if (!op.equals("(")) reduce(numbers,op);
        }
        return numbers.pop();
    }
    private void reduce(ArrayDeque<BigDecimal> nums, String op) {
        BigDecimal b=nums.pop(), a=nums.pop(), n;
        switch(op) {
            case "+": n=a.add(b,MC); break;
            case "−": n=a.subtract(b,MC); break;
            case "×": n=a.multiply(b,MC); break;
            case "÷": n=mode()==2 ? a.divideToIntegralValue(b) : a.divide(b,MC); break;
            case "mod": case "%": n=a.remainder(b); break;
            case "exp": if (b.abs().compareTo(BigDecimal.valueOf(9999))>0) throw new ArithmeticException(); n=a.scaleByPowerOfTen(b.intValueExact()); break;
            case "xʸ": n=BigDecimal.valueOf(Math.pow(a.doubleValue(),b.doubleValue())); break;
            case "ʸ√x":
                if (b.signum()==0) throw new ArithmeticException();
                boolean odd=b.stripTrailingZeros().scale()<=0 && b.toBigInteger().testBit(0);
                if (a.signum()<0 && !odd) throw new ArithmeticException();
                n=BigDecimal.valueOf(Math.copySign(Math.pow(a.abs().doubleValue(),1/b.doubleValue()),a.signum()));
                break;
            case "logᵧ": n=BigDecimal.valueOf(Math.log(a.doubleValue())/Math.log(b.doubleValue())); break;
            default: n=new BigDecimal(binary(a.toBigInteger(),b.toBigInteger(),op));
        }
        nums.push(mode()==2 ? new BigDecimal(wrap(n.toBigInteger())) : n);
    }
    private BigInteger binary(BigInteger a, BigInteger b,String op) {
        switch(op) {
            case "AND": return a.and(b);
            case "NAND": return a.and(b).not();
            case "OR": return a.or(b);
            case "NOR": return a.or(b).not();
            case "XOR": return a.xor(b);
        }
        int w=width(), shift=index("shift");
        if (b.signum()<0 || b.bitLength()>31) throw new ArithmeticException();
        int count=b.intValue();
        boolean left=op.equals("≪");
        BigInteger u=a.mod(BigInteger.ONE.shiftLeft(w));
        if (shift<2) {
            count=Math.min(count,w);
            return left ? a.shiftLeft(count) : (shift==0 ? a : u).shiftRight(count);
        }
        if (shift==3) {
            if (flag("carry")) u=u.setBit(w);
            w++;
        }
        count%=w;
        int rot=left ? count : w-count;
        BigInteger r=u.shiftLeft(rot).or(u.shiftRight(w-rot));
        if (shift==3) p.put("carry",r.testBit(width()) ? "1":"0");
        return r;
    }

    private BigDecimal unary(String op, BigDecimal v) {
        double x=v.doubleValue(), factor=new double[]{Math.PI/180,1,Math.PI/200}[index("angle")];
        double r=x*factor, z;
        switch(op) {
            case "±": return v.negate();
            case "π": z=Math.PI; break;
            case "e": z=Math.E; break;
            case "1/x": return BigDecimal.ONE.divide(v,MC);
            case "x²": return v.multiply(v,MC);
            case "x³": return v.pow(3,MC);
            case "√x": z=Math.sqrt(x); break;
            case "∛x": z=Math.cbrt(x); break;
            case "10ˣ": z=Math.pow(10,x); break;
            case "2ˣ": z=Math.pow(2,x); break;
            case "eˣ": z=Math.exp(x); break;
            case "ln": z=Math.log(x); break;
            case "log": z=Math.log10(x); break;
            case "|x|": return v.abs();
            case "⌊x⌋": z=Math.floor(x); break;
            case "⌈x⌉": z=Math.ceil(x); break;
            case "rand": z=Math.random(); break;
            case "→dms": case "→deg":
                double unit=op.equals("→dms") ? 60:100;
                double d=Math.floor(Math.abs(x)), m=(Math.abs(x)-d)*unit;
                double out=160-unit;
                z=Math.copySign(d+Math.floor(m)/out+(m-Math.floor(m))*unit/(out*out),x);
                break;
            case "n!":
                int n=v.intValueExact();
                if (n<0 || n>1000) throw new ArithmeticException();
                BigDecimal f=BigDecimal.ONE;
                for (int i=2;i<=n;i++) f=f.multiply(BigDecimal.valueOf(i),MC);
                return f;
            case "NOT": return new BigDecimal(v.toBigInteger().not());
            case "sin": z=Math.sin(r); break;
            case "cos": z=Math.cos(r); break;
            case "tan": if (Math.abs(Math.cos(r))<1e-15) throw new ArithmeticException(); z=Math.tan(r); break;
            case "sec": if (Math.abs(Math.cos(r))<1e-15) throw new ArithmeticException(); z=1/Math.cos(r); break;
            case "csc": if (Math.abs(Math.sin(r))<1e-15) throw new ArithmeticException(); z=1/Math.sin(r); break;
            case "cot": if (Math.abs(Math.sin(r))<1e-15) throw new ArithmeticException(); z=1/Math.tan(r); break;
            case "asin": z=Math.asin(x)/factor; break;
            case "acos": z=Math.acos(x)/factor; break;
            case "atan": z=Math.atan(x)/factor; break;
            case "sinh": z=Math.sinh(x); break;
            case "cosh": z=Math.cosh(x); break;
            case "tanh": z=Math.tanh(x); break;
            default: throw new IllegalArgumentException(op);
        }
        if (("sin".equals(op)||"cos".equals(op)||"tan".equals(op)) && Math.abs(z)<1e-15) z=0;
        return BigDecimal.valueOf(z);
    }
}
