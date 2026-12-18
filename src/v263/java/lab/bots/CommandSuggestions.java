package lab.bots;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import java.util.function.Function;

final class CommandSuggestions {
    static CommandSourceStack source(Object context) {
        return context instanceof CommandSourceStack stack ? stack : null;
    }
    static java.util.function.Predicate<CommandSourceStack> autoPermission() {
        return s -> Extension.allowBotSpawn && Extension.automaticBotNames && Extension.allowOnlyOwnedBots;
    }
    static java.util.function.Predicate<CommandSourceStack> adminPermission() {
        return Extension::assignmentAdmin;
    }

    static SuggestionProvider<CommandSourceStack> links(Function<String,Iterable<String>> names) {
        return (context, builder) -> {
            names.apply(context.getArgument("player", String.class)).forEach(builder::suggest);
            return builder.buildFuture();
        };
    }
}
