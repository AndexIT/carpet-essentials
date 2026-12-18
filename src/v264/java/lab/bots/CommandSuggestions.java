package lab.bots;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionProviders;
import java.util.function.Function;

final class CommandSuggestions {
    static CommandSourceStack source(Object context) {
        if(context instanceof CommandSourceStack stack) return stack;
        if(context instanceof net.minecraft.commands.suggestions.SuggestionContext suggestions
            && suggestions.entity() instanceof net.minecraft.server.level.ServerPlayer player)
            return player.createCommandSourceStack();
        return null;
    }
    static java.util.function.Predicate<CommandSourceStack> autoPermission() {
        return carpet.utils.CommandHelper.requireCondition(() -> Extension.allowBotSpawn && Extension.automaticBotNames && Extension.allowOnlyOwnedBots);
    }
    static java.util.function.Predicate<CommandSourceStack> adminPermission() {
        return carpet.utils.CommandHelper.commandPermission(() -> "ops");
    }

    static SuggestionProvider<CommandSourceStack> links(Function<String,Iterable<String>> names) {
        return SuggestionProviders.serverOnly((server, context, builder) -> {
            names.apply(context.getArgument("player", String.class)).forEach(builder::suggest);
            return builder.buildFuture();
        });
    }
}
