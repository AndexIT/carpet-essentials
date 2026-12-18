package lab.bots;

import java.util.*;

final class LogoutTimersChecks {
    static void run() {
        var t=new LogoutTimers();
        UUID a=UUID.randomUUID(), b=UUID.randomUUID();
        long s=1_000_000_000L, start=Long.MAX_VALUE-1;
        assert !t.due(a,false,false,1,start);
        assert !t.due(a,false,true,3,start+s);
        assert t.due(a,false,true,1,start+s);
        assert !t.due(a,false,false,1,start+2*s);
        assert !t.due(a,false,true,5,start+2*s);
        assert t.due(a,false,true,2,start+2*s);
        assert !t.due(b,false,true,1,start+2*s);
        assert !t.due(a,true,true,0,start+3*s);
        assert !t.due(a,false,true,2,start+4*s);
        t.retain(List.of(a));
        assert !t.due(b,false,true,1,start+5*s);
        assert t.due(a,false,true,2,start+6*s);
        t.clear();
        assert !t.due(a,false,true,900,0);
        assert !t.due(a,false,true,900,900*s-1);
        assert t.due(a,false,true,900,900*s);
        t.login(a);
        assert !t.due(a,false,true,300,901*s);
        assert t.due(a,false,true,0,901*s);
    }
}
