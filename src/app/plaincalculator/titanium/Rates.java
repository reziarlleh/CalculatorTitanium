package app.plaincalculator.titanium;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Xml;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

final class Rates {
    static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    final Map<String,BigDecimal> units=new TreeMap<>();
    final Map<String,String> dates=new TreeMap<>();
    final SharedPreferences prefs;
    final int mode;

    Rates(Context c,int mode) {
        this.mode=mode;
        prefs=c.getSharedPreferences("rates"+mode,0);
        for (Map.Entry<String,?> e:prefs.getAll().entrySet()) {
            if (e.getKey().startsWith("@")) dates.put(e.getKey().substring(1),e.getValue().toString());
            else if (e.getKey().matches("[A-Z]{3}")) units.put(e.getKey(),new BigDecimal(e.getValue().toString()));
        }
    }
    String date(String a,String b) {
        String d=dates.containsKey(a)?dates.get(a):"", e=dates.containsKey(b)?dates.get(b):"";
        return d.isEmpty() || d.equals(e) ? e : e.isEmpty() ? d : d+" / "+e;
    }

    boolean refresh() {
        HttpURLConnection connection=null;
        try {
            URL url=new URL(mode==5 ? "https://nationalbank.kz/rss/rates_all.xml"
                : "https://api.frankfurter.dev/v2/rates");
            connection=(HttpURLConnection)url.openConnection();
            connection.setConnectTimeout(3500); connection.setReadTimeout(4000);
            if (connection.getResponseCode()!=200) return false;
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            try (InputStream in=connection.getInputStream()) {
                byte[] buf=new byte[4096];
                for (int n;(n=in.read(buf))!=-1;) {
                    if (data.size()+n>1000000) return false;
                    data.write(buf,0,n);
                }
            }
            String body=data.toString("UTF-8");
            units.clear(); dates.clear();
            if (mode==5) parseNBK(body); else parseWorld(body);
            if (!units.containsKey("USD") || !units.containsKey("EUR") || units.size()<5) return false;
            SharedPreferences.Editor store=prefs.edit().clear();
            for (Map.Entry<String,BigDecimal> row:units.entrySet())
                store.putString(row.getKey(),row.getValue().toString());
            for (Map.Entry<String,String> row:dates.entrySet())
                store.putString("@"+row.getKey(),row.getValue());
            return store.putLong("updated",System.currentTimeMillis()).commit();
        } catch (Exception ignored) {
            return false;
        } finally {
            if (connection!=null) connection.disconnect();
        }
    }
    void parseNBK(String data) throws Exception {
        units.put("KZT",BigDecimal.ONE);
        XmlPullParser xml=Xml.newPullParser();
        xml.setInput(new java.io.StringReader(data));
        String code=null,date="",rate="",quant="";
        boolean item=false;
        for (int event=xml.next();event!=XmlPullParser.END_DOCUMENT;event=xml.next()) {
            if (event==XmlPullParser.START_TAG) {
                if ("item".equals(xml.getName())) {
                    item=true; code=null; date=rate=quant="";
                } else if (item) switch(xml.getName()) {
                    case "title": code=xml.nextText().trim(); break;
                    case "pubDate": date=xml.nextText().trim(); break;
                    case "description": rate=xml.nextText().trim(); break;
                    case "quant": quant=xml.nextText().trim(); break;
                }
            } else if (event==XmlPullParser.END_TAG && "item".equals(xml.getName())) {
                item=false;
                if (code==null || !code.matches("[A-Z]{3}")) continue;
                BigDecimal kzt=new BigDecimal(rate.replace(',','.')).divide(new BigDecimal(quant),Calculator.MC);
                if (kzt.signum()>0) { units.put(code,kzt); dates.put(code,date); }
            }
        }
    }
    void parseWorld(String data) throws Exception {
        units.put("EUR",BigDecimal.ONE);
        JSONArray list=new JSONArray(data);
        for (int i=0;i<list.length();i++) {
            JSONObject row=list.getJSONObject(i);
            String code=row.getString("quote");
            if (!"EUR".equals(row.getString("base")) || !code.matches("[A-Z]{3}")) continue;
            try { java.util.Currency.getInstance(code); }
            catch (IllegalArgumentException e) { continue; }
            BigDecimal rate=new BigDecimal(row.getString("rate"));
            if (rate.signum()>0) {
                units.put(code,BigDecimal.ONE.divide(rate,Calculator.MC));
                dates.put(code,row.getString("date"));
            }
        }
    }
}
