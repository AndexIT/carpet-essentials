package lab.bots.mixin;

import carpet.CarpetSettings;
import carpet.commands.PlayerCommand;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserNameToIdResolver;
import java.util.Optional;
import java.util.UUID;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.Group;
import carpet.patches.EntityPlayerMPFake;
import carpet.utils.Messenger;
import com.mojang.brigadier.context.CommandContext;
import lab.bots.Extension;
import net.minecraft.commands.CommandSourceStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Collection;

@Mixin(value=PlayerCommand.class,remap=false)
abstract class CommandsMixin {
    @WrapOperation(method="cantSpawn",at=@At(value="INVOKE",
        target="Lnet/minecraft/server/players/OldUsersConverter;convertMobOwnerIfNecessary(Lnet/minecraft/server/MinecraftServer;Ljava/lang/String;)Ljava/util/UUID;"))
    private static UUID labIsolatedId(MinecraftServer server, String name, Operation<UUID> original) {
        UUID id = Extension.isolatedId(name);
        return id == null ? original.call(server, name) : id;
    }

    @WrapOperation(method="cantSpawn",at=@At(value="INVOKE",
        target="Lnet/minecraft/server/players/UserNameToIdResolver;get(Ljava/util/UUID;)Ljava/util/Optional;"))
    private static Optional<NameAndId> labIsolatedProfile(UserNameToIdResolver cache, UUID id,
            Operation<Optional<NameAndId>> original, @Local(argsOnly=true) CommandContext<CommandSourceStack> context) {
        String name = context.getArgument("player", String.class);
        if (!id.equals(Extension.isolatedId(name))) return original.call(cache, id);
        return CarpetSettings.allowSpawningOfflinePlayers ? Optional.of(new NameAndId(id, name)) : Optional.empty();
    }

    @Inject(method="spawn",at=@At("RETURN"))
    private static void labSpawn(CommandContext<CommandSourceStack> c, CallbackInfoReturnable<Integer> result) {
        if(result.getReturnValueI()==1) Extension.requested(c.getSource().getPlayer(),c.getArgument("player", String.class));
    }
    @Group(name="labSuggestionOwnership", min=1, max=1)
    @Inject(method="getPlayerSuggestions(Lnet/minecraft/commands/CommandSourceStack;)Ljava/util/Collection;",
        at=@At("RETURN"),cancellable=true,require=0)
    private static void labNames(CommandSourceStack s,CallbackInfoReturnable<Collection<String>> result) {
        result.setReturnValue(Extension.suggestions(s,result.getReturnValue()));
    }
    @Group(name="labSuggestionOwnership", min=1, max=1)
    @ModifyArg(method="lambda$register$1",at=@At(value="INVOKE",remap=false,
        target="Lnet/minecraft/commands/suggestions/SuggestionContext;suggest(Ljava/lang/Iterable;Lcom/mojang/brigadier/suggestion/SuggestionsBuilder;)Ljava/util/concurrent/CompletableFuture;"),
        index=0,require=0)
    private static Iterable<String> labNames264(Iterable<String> names,
            @Local(argsOnly=true) CommandContext<?> context) {
        var original=new java.util.ArrayList<String>();
        names.forEach(original::add);
        return Extension.suggestForContext(context.getSource(),original);
    }

    @Inject(method={"cantSpawn","cantManipulate"},at=@At("HEAD"),cancellable=true,require=2)
    private static void labControl(CommandContext<CommandSourceStack> c,CallbackInfoReturnable<Boolean> result) {
        var source=c.getSource();
        String name=c.getArgument("player",String.class);
        if(!Extension.authorized(source,name)) {
            Messenger.m(source,"r Player "+name+" is not owned");
            result.setReturnValue(true);
        }
    }
    @Inject(method="cantReMove",at=@At("HEAD"),cancellable=true)
    private static void labPublicKill(CommandContext<CommandSourceStack> context, CallbackInfoReturnable<Boolean> result) {
        if(!Extension.publicBotKill) return;
        var player=context.getSource().getServer().getPlayerList()
            .getPlayerByName(context.getArgument("player",String.class));
        if(player instanceof EntityPlayerMPFake) result.setReturnValue(false);
    }
    @Inject(method="shadow",at=@At("HEAD"),cancellable=true)
    private static void labShadow(CommandContext<CommandSourceStack> c,CallbackInfoReturnable<Integer> result) {
        if(!Extension.allowBotSpawn || Extension.allowOnlyOwnedBots || Extension.loadBlocked()) {
            Messenger.m(c.getSource(),"r New fake players are disabled or temporarily paused.");
            result.setReturnValue(0);
        }
    }
    @Inject(method="cantSpawn",at=@At("HEAD"),cancellable=true,order=1100)
    private static void labCount(CommandContext<CommandSourceStack> c,CallbackInfoReturnable<Boolean> result) {
        var source=c.getSource();
        if(!Extension.allowBotSpawn) {
            Messenger.m(source,"r Fake player spawn is disabled.");
            result.setReturnValue(true);
            return;
        }
        if(Extension.loadBlocked()) {
            Messenger.m(source,"r High MSPT. New bot spawns temporarily paused.");
            result.setReturnValue(true);
            return;
        }
        if(Extension.limitBots<0) return;
        long count=source.getServer().getPlayerList().getPlayers().stream()
            .filter(EntityPlayerMPFake.class::isInstance).count();
        // Carpet reserves names synchronously, then adds players on the server thread.
        if (Extension.countPendingBots) {
            count += SpawnAccess.labPendingNames().size();
        }
        if(!Extension.policy(source).hasSlot(Extension.limitBots,count)) {
            Messenger.m(source,"r Reached bot limit of "+Extension.limitBots);
            result.setReturnValue(true);
        }
    }
}
