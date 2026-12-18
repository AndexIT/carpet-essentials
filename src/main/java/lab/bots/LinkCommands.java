package lab.bots;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.builder.*;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.function.Predicate;

final class LinkCommands {
    interface Change<S> {
        void run(S source, String owner, String bot, boolean add);
    }
    @SuppressWarnings("unchecked")
    static <S> ArgumentType<String> nameArgument(CommandDispatcher<S> dispatcher) {
        var root=dispatcher.getRoot().getChild("player");
        if(root!=null && root.getChild("player") instanceof ArgumentCommandNode<?,?> node)
            return (ArgumentType<String>)node.getType();
        throw new IllegalStateException("Carpet /player <player> missing");
    }

    static <S> void install(CommandDispatcher<S> dispatcher, Predicate<S> admin,
                           SuggestionProvider<S> suggestions, Change<S> change) {
        var root = dispatcher.getRoot().getChild("player");
        if (root == null || root.getChild("player") == null)
            throw new IllegalStateException("Carpet /player <player> missing");
        for (boolean add : new boolean[]{true, false}) {
            var alt = RequiredArgumentBuilder.<S,String>argument("alt", nameArgument(dispatcher));
            if (!add) alt.suggests(suggestions);
            alt.executes(c -> {
                change.run(c.getSource(), c.getArgument("player", String.class),
                    c.getArgument("alt", String.class), add);
                // The original embedded Silk DSL returns zero even on success.
                return 0;
            });
            root.getChild("player").addChild(LiteralArgumentBuilder.<S>literal(add ? "link" : "unlink")
                .requires(admin).then(alt).build());
        }
    }
}
