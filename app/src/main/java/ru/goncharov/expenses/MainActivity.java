package ru.goncharov.expenses;
import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.content.SharedPreferences;
import android.text.InputType;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.json.*;
import static ru.goncharov.expenses.Ledger.*;

public class MainActivity extends Activity {
    final int ink=0xff142f31, green=0xff006957, light=0xffedf3f2, white=Color.WHITE;
    final int[] colors={0xff008571,0xff6361d9,0xfff7b347,0xffec7056,0xff7199af};
    final Locale ru=new Locale("ru","RU");
    Ledger book=new Ledger();
    SharedPreferences prefs;
    LinearLayout root,body;
    YearMonth month=YearMonth.of(2026,3);
    int screen,filter=-1,category;
    LocalDate day;
    EditText amount,note;

    public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("journal",MODE_PRIVATE);
        if(!prefs.contains("data")) book.seed();
        else {
            month=YearMonth.parse(prefs.getString("month","2026-03"));
            try {
                JSONArray rows=new JSONArray(prefs.getString("data","[]"));
                for(int i=0;i<rows.length();i++){
                    JSONArray r=rows.getJSONArray(i);
                    book.items.add(new Item(LocalDate.parse(r.getString(0)),r.getInt(1),r.getLong(2),r.getString(3)));
                }
            } catch(JSONException e){throw new IllegalStateException(e);}
        }
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(white);
        getWindow().getDecorView().setSystemUiVisibility(8192|16);
        getWindow().setStatusBarColor(white);
        getWindow().setNavigationBarColor(white);
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(dp(16),i.getSystemWindowInsetTop(),dp(16),i.getSystemWindowInsetBottom());
            return i;
        });
        setContentView(root);
        if(state!=null){
            month=YearMonth.parse(state.getString("month"));
            filter=state.getInt("filter");
            if(state.getInt("screen")==1){
                form(LocalDate.parse(state.getString("date")),state.getInt("cat"));
                amount.setText(state.getString("amount")); note.setText(state.getString("note"));return;
            }
            if(state.getInt("screen")==2){summary();return;}
        }
        list();
    }
    protected void onSaveInstanceState(Bundle s){
        super.onSaveInstanceState(s);
        s.putString("month",month.toString());s.putInt("filter",filter);s.putInt("screen",screen);
        if(screen==1){
            s.putString("date",day.toString());s.putInt("cat",category);
            s.putString("amount",amount.getText().toString());s.putString("note",note.getText().toString());
        }
    }
    public void onBackPressed(){if(screen!=0) list();else super.onBackPressed();}
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void bg(View v,int color){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(17));v.setBackground(g);
    }
    LinearLayout row(LinearLayout parent){
        LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);parent.addView(l,-1,-2);return l;
    }
    void add(LinearLayout p,View v){
        boolean h=p.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(h?0:-1,-2,h?1:0);
        lp.setMargins(dp(2),dp(4),dp(2),dp(4));p.addView(v,lp);
    }
    TextView label(LinearLayout p,String text,int size){
        TextView t=new TextView(this);t.setText(text);t.setTextColor(ink);t.setTextSize(size);
        t.setPadding(dp(6),dp(6),dp(6),dp(6));if(size>=18)t.setTypeface(null,1);add(p,t);return t;
    }
    TextView button(LinearLayout p,String text,boolean on,Runnable run){
        TextView t=label(p,text,15);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));
        bg(t,on?green:light);t.setTextColor(on?white:ink);t.setTypeface(null,1);
        t.setOnClickListener(v->run.run());return t;
    }
    String money(long n){return String.format(ru,"%,d",n/100)+(n%100==0?"":String.format(ru,",%02d",n%100))+" ₽";}
    String date(String pattern){return month.atDay(1).format(DateTimeFormatter.ofPattern(pattern,ru));}
    void start(int id,String title){
        screen=id;root.removeAllViews();label(root,title,26);
        ScrollView scroll=new ScrollView(this);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);scroll.addView(body);
    }
    void tabs(){
        LinearLayout r=row(root);
        button(r,"Расходы",screen==0,this::list);button(r,"Сводка",screen==2,this::summary);
    }
    void months(){
        LinearLayout r=row(body);
        button(r,"‹",false,()->shift(-1));
        TextView t=label(r,date("LLLL yyyy"),16);t.setGravity(Gravity.CENTER);
        ((LinearLayout.LayoutParams)t.getLayoutParams()).weight=3;
        button(r,"›",false,()->shift(1));
    }
    void shift(int n){
        month=month.plusMonths(n);filter=-1;
        if(screen==2)summary();else list();
    }
    void chips(boolean editing){
        LinearLayout r=row(body);
        final List<TextView> buttons=new ArrayList<>();
        for(int i=editing?0:-1;i<5;i++){
            if(i==2)r=row(body);
            final int k=i;
            TextView t=button(r,i<0?"Все":names[i],i==(editing?category:filter),()->{
                if(!editing){filter=k;list();return;}
                category=k;
                for(int j=0;j<buttons.size();j++){
                    bg(buttons.get(j),j==k?green:light);buttons.get(j).setTextColor(j==k?white:ink);
                }
            });
            t.setTextSize(13);buttons.add(t);
            if(i==3)((LinearLayout.LayoutParams)t.getLayoutParams()).weight=1.65f;
        }
    }
    void list(){
        start(0,"Расходы за "+date("LLLL"));months();
        long[] sums=book.totals(month);
        long total=filter<0?Arrays.stream(sums).sum():sums[filter];
        TextView t=label(body,money(total),32);bg(t,green);t.setTextColor(white);t.setPadding(dp(18),dp(18),dp(18),dp(18));
        chips(false);
        book.items.sort((a,b)->b.date.compareTo(a.date));
        for(Item i:book.items){
            if(!YearMonth.from(i.date).equals(month)||(filter>=0&&filter!=i.cat))continue;
            LinearLayout r=row(body);
            TextView dot=label(r,"●",14);dot.setTextColor(colors[i.cat]);((LinearLayout.LayoutParams)dot.getLayoutParams()).weight=.2f;
            TextView name=label(r,names[i.cat]+"\n"+i.date.format(DateTimeFormatter.ofPattern("d MMM",ru))+(i.note.isEmpty()?"":" · "+i.note),15);
            ((LinearLayout.LayoutParams)name.getLayoutParams()).weight=1.45f;
            label(r,money(i.amount),17).setGravity(Gravity.END);
        }
        if(total==0)label(body,"Нет расходов за этот период",16);
        button(root,"+ Добавить трату",true,()->form(month.equals(YearMonth.now())?LocalDate.now():month.atDay(Math.min(LocalDate.now().getDayOfMonth(),month.lengthOfMonth())),Math.max(0,filter)));
        tabs();
    }
    EditText field(String hint,int type){
        EditText e=new EditText(this);e.setInputType(type);e.setHint(hint);e.setTextColor(ink);e.setHintTextColor(0xff51696d);
        bg(e,light);e.setPadding(dp(14),dp(14),dp(14),dp(14));add(body,e);return e;
    }
    void form(LocalDate d,int c){
        day=d;category=c;start(1,"Новая трата");
        label(body,"Сумма",16);amount=field("0,00 ₽",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        label(body,"Категория",16);chips(true);
        label(body,"Дата",16);
        DateTimeFormatter f=DateTimeFormatter.ofPattern("d MMMM yyyy",ru);
        TextView date=label(body,day.format(f),18);bg(date,light);date.setMinHeight(dp(48));date.setGravity(Gravity.CENTER);
        date.setOnClickListener(v->new DatePickerDialog(this,(picker,y,m,n)->{
            day=LocalDate.of(y,m+1,n);date.setText(day.format(f));
        },day.getYear(),day.getMonthValue()-1,day.getDayOfMonth()).show());
        label(body,"Комментарий",16);note=field("Например, обед в кафе",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        button(body,"Сохранить",true,this::save);button(body,"Отмена",false,this::list);
    }
    void save(){
        long value;
        try{value=parse(amount.getText().toString());}
        catch(IllegalArgumentException ex){amount.setError("Введите сумму от 0,01 до 999 999 999,99 ₽");return;}
        month=YearMonth.from(day);filter=-1;
        book.items.add(0,new Item(day,category,value,note.getText().toString().trim()));
        JSONArray rows=new JSONArray();
        for(Item i:book.items)rows.put(new JSONArray().put(i.date.toString()).put(i.cat).put(i.amount).put(i.note));
        prefs.edit().putString("data",rows.toString()).putString("month",month.toString()).apply();
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(amount.getWindowToken(),0);
        list();
    }
    void summary(){
        start(2,"Сводка");months();
        long[] sums=book.totals(month);long total=Arrays.stream(sums).sum();
        if(total==0){label(body,"За этот месяц трат пока нет",18);tabs();return;}
        View chart=new View(this){
            protected void onDraw(Canvas canvas){
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy)-dp(4);
                float from=-90;
                for(int i=0;i<sums.length;i++){
                    float angle=360f*sums[i]/total;p.setColor(colors[i]);
                    canvas.drawArc(cx-r,cy-r,cx+r,cy+r,from,angle,true,p);from+=angle;
                }
                p.setColor(white);canvas.drawCircle(cx,cy,r*.72f,p);
                p.setTextAlign(Paint.Align.CENTER);p.setColor(ink);p.setTextSize(dp(21));p.setFakeBoldText(true);
                String text=money(total);p.setTextSize(p.getTextSize()*Math.min(1,r*1.3f/p.measureText(text)));
                canvas.drawText(text,cx,cy-(p.ascent()+p.descent())/2,p);
            }
        };
        chart.setContentDescription("Расходы за месяц: "+money(total));body.addView(chart,-1,dp(210));
        int max=0;
        for(int i=0;i<sums.length;i++){
            if(sums[i]>sums[max])max=i;
            LinearLayout r=row(body);
            TextView dot=label(r,"●",14);dot.setTextColor(colors[i]);((LinearLayout.LayoutParams)dot.getLayoutParams()).weight=.2f;
            label(r,names[i],14);
            TextView v=label(r,money(sums[i])+"  ·  "+String.format(ru,"%.1f%%",100.0*sums[i]/total),14);
            ((LinearLayout.LayoutParams)v.getLayoutParams()).weight=1.45f;v.setGravity(Gravity.END);
        }
        TextView result=label(body,"Самая затратная категория — "+names[max],17);bg(result,0xffdaf6e9);tabs();
    }
}
