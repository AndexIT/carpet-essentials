package lab.bots.mixin;

import carpet.patches.EntityPlayerMPFake;
import lab.bots.Extension;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
abstract class BotLabelMixin {
    @Inject(method="getTabListDisplayName", at=@At("RETURN"), cancellable=true)
    private void labLabel(CallbackInfoReturnable<Component> result) {
        if(Extension.labelBotsInTab && (Object)this instanceof EntityPlayerMPFake bot) {
            var original=result.getReturnValue();
            result.setReturnValue(Component.literal("[bot] ").append(original==null ? bot.getName() : original));
        }
    }
}
