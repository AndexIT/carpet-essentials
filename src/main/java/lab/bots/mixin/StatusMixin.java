package lab.bots.mixin;

import carpet.patches.EntityPlayerMPFake;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import lab.bots.Extension;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(MinecraftServer.class)
abstract class StatusMixin {
    @ModifyExpressionValue(
        method = "buildPlayerStatus",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;getPlayers()Ljava/util/List;")
    )
    private List<ServerPlayer> labStatusPlayers(List<ServerPlayer> players) {
        if (!Extension.humanOnlyPing) {
            return players;
        }
        // Vanilla counts and samples this list, including its existing privacy checks.
        return players.stream().filter(player -> !(player instanceof EntityPlayerMPFake)).toList();
    }
}
