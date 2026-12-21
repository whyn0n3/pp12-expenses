package ru.goncharov.expenses;
import java.time.*;
import java.util.*;
import java.math.BigDecimal;

class Ledger {
    static final String[] names={"Еда","Транспорт","Учёба","Развлечения","Другое"};
    static final String demo="26,0,620;24,1,1240;21,3,1550;19,0,2340;15,4,930;12,2,1860;8,1,1240;3,0,2620";
    static long parse(String input){
        String s=input.trim().replace(',','.');
        if(!s.matches("[0-9]{1,9}([.][0-9]{1,2})?")) throw new IllegalArgumentException();
        long value=new BigDecimal(s).movePointRight(2).longValueExact();
        if(value<=0) throw new IllegalArgumentException();
        return value;
    }
    static class Item {
        final LocalDate date;
        final int cat;
        final long amount;
        final String note;
        Item(LocalDate d,int c,long a,String n){ date=d; cat=c; amount=a; note=n; }
    }
    final List<Item> items=new ArrayList<>();
    void seed(){
        for(String row:demo.split(";")){
            String[] p=row.split(",");
            items.add(new Item(LocalDate.of(2026,3,Integer.parseInt(p[0])),Integer.parseInt(p[1]),parse(p[2]),""));
        }
    }
    long[] totals(YearMonth month){
        long[] result=new long[names.length];
        for(Item i:items) if(month.equals(YearMonth.from(i.date))) result[i.cat]+=i.amount;
        return result;
    }
}
