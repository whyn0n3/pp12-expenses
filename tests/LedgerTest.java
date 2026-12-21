package ru.goncharov.expenses;
import java.time.*;
import java.util.Arrays;
class LedgerTest {
    public static void main(String[] args){
        Ledger b=new Ledger(); b.seed();
        YearMonth march=YearMonth.of(2026,3);
        assert b.items.size()==8;
        assert Arrays.equals(b.totals(march),new long[]{558000,248000,186000,155000,93000});
        assert Arrays.stream(b.totals(march)).sum()==1240000;
        assert Ledger.parse("1,05")==105 && Ledger.parse("0.01")==1;
        for(String bad:new String[]{"","0","-1","1.333","abc","1000000000"}){
            try {Ledger.parse(bad);throw new AssertionError(bad);}
            catch(IllegalArgumentException expected){}
        }
        b.items.add(new Ledger.Item(march.plusMonths(1).atDay(1),2,123,""));
        assert b.totals(march.plusMonths(1))[2]==123;
        assert b.totals(march)[2]==186000;
        System.out.println("OK");
    }
}
