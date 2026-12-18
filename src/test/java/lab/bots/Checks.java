package lab.bots;

import java.util.*;
import com.mojang.brigadier.*;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.*;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.nio.file.*;
import java.io.IOException;

public class Checks {
    static int checks;
    static void check(boolean ok) {
        if(!ok) throw new AssertionError("Failed "+(checks+1));
        checks++;
    }
    public static void main(String[] args) throws Exception {
        LogoutTimersChecks.run();
        LoadGuardChecks.run();
        var id=UUID.randomUUID();
        var generated=AutoBots.names(id);
        check(generated.size()==3);
        check(generated.equals(AutoBots.names(UUID.fromString(id.toString()))));
        check(Collections.disjoint(generated,AutoBots.names(UUID.randomUUID())));
        check(generated.stream().allMatch(n -> n.matches("b-[0-9a-z]{14}")));
        var d=new CommandDispatcher<Boolean>();
        d.register(LiteralArgumentBuilder.<Boolean>literal("player")
            .then(RequiredArgumentBuilder.<Boolean,String>argument("player",StringArgumentType.word())
            .then(LiteralArgumentBuilder.<Boolean>literal("spawn").executes(c->42))));
        var calls=new ArrayList<String>();
        LinkCommands.install(d,Boolean::booleanValue,(c,b)->b.suggest("B").buildFuture(),
            (s,o,b,a)->calls.add(o+"/"+b+"/"+a));
        check(d.execute("player Alex spawn",false)==42);
        for(String sub:List.of("link","unlink")) {
            try { d.execute("player Alex "+sub+" B",false);throw new AssertionError(); }
            catch(CommandSyntaxException expected) {check(calls.isEmpty());}
        }
        check(d.execute("player Alex link B",true)==0);
        check(d.execute("player Alex unlink B",true)==0);
        check(calls.equals(List.of("Alex/B/true","Alex/B/false")));
        check(d.getCompletionSuggestions(d.parse("player Alex unlink ",true)).join().getList().getFirst().getText().equals("B"));
        var p=new Policy(true,false,"Alex",Set.of("TestBot"));
        check(p.controls("Alex"));
        check(p.controls("TestBot"));
        check(!p.controls("Other"));
        check(!p.controls("testbot"));
        check(!p.hasSlot(3,3));
        check(p.hasSlot(3,2));
        check(!p.hasSlot(0,0));
        check(p.hasSlot(-1,500));
        check(!Policy.validLimit(-2));
        check(Policy.validLimit(-1));
        check(Policy.validLimit(1));
        check(p.suggestions(List.of("Other")).equals(Set.of("Alex","TestBot")));
        for(var bypass:List.of(new Policy(true,true,"Op",Set.of()),new Policy(true,false,null,Set.of()),new Policy(false,false,"Alex",Set.of()))) {
            check(bypass.hasSlot(0,4));
            check(bypass.controls("Other"));
        }
        Path dir=Files.createTempDirectory(Path.of("build"),"fixture-");
        Path file=dir.resolve("related-accounts.json");
        try {
            var store=new Links(file);
            check(store.change("Alex","B",true));
            check(!store.change("Alex","B",true));
            check(store.change("Alex","C",true));
            check(store.change("Steve","B",true));
            var copy=new Links(file);
            check(copy.get("Alex").equals(Set.of("B","C")));
            check(copy.change("Alex","B",false));
            check(!copy.change("Alex","B",false));
            check(copy.change("Alex","C",false));
            check(!Files.readString(file).contains("Alex"));
            check(new Links(file).get("Steve").equals(Set.of("B")));
            Files.writeString(file,"{");
            try { new Links(file); throw new AssertionError(); }
            catch(IOException expected) {check(Files.readString(file).equals("{"));}
        } finally { Files.deleteIfExists(file); Files.delete(dir); }
        System.out.println("PASS: "+checks+" checks");
    }
}
