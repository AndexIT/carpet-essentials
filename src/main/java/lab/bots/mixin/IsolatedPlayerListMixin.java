package lab.bots.mixin;

import carpet.patches.EntityPlayerMPFake;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import lab.bots.Extension;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.UserNameToIdResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
abstract class IsolatedPlayerListMixin {
    @Inject(method="placeNewPlayer",at=@At("HEAD"))
    private void labGiveHumanPriority(Connection connection, ServerPlayer player, CommonListenerCookie cookie,
            CallbackInfo callback) {
        if (player instanceof EntityPlayerMPFake) return;
        String name = player.getGameProfile().name();
        var id = Extension.isolatedId(name);
        if (id == null) return;
        var active = ((PlayerList)(Object)this).getPlayer(id);
        if (active instanceof EntityPlayerMPFake bot)
            bot.kill(Component.translatable("multiplayer.disconnect.duplicate_login"));
    }

    @WrapOperation(method="placeNewPlayer",at=@At(value="INVOKE",
        target="Lnet/minecraft/server/players/UserNameToIdResolver;add(Lnet/minecraft/server/players/NameAndId;)V"))
    private void labKeepBotOutOfAccountCache(UserNameToIdResolver cache, NameAndId profile,
            Operation<Void> original, @Local(argsOnly=true) ServerPlayer player) {
        if (!(player instanceof EntityPlayerMPFake) || !profile.id().equals(Extension.isolatedId(profile.name())))
            original.call(cache, profile);
    }
}
