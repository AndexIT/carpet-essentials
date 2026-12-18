package lab.bots.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import lab.bots.Extension;
import lab.bots.PlacementHint;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.BlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class PlacementPacketMixin {
    @Shadow public ServerPlayer player;

    @WrapMethod(method="handleUseItemOn")
    private void labPlacement(ServerboundUseItemOnPacket packet,Operation<Void> original) {
        if(!Extension.accurateBlockPlacement || !player.level().getServer().isSameThread() ||
                !(player.getItemInHand(packet.hand()).getItem() instanceof BlockItem)) {
            original.call(packet);
            return;
        }
        var hint=PlacementHint.decode(packet.hitResult());
        if(hint==null) {
            original.call(packet);
            return;
        }
        var previous=PlacementHint.CURRENT.get();
        try {
            PlacementHint.CURRENT.set(hint);
            // Vanilla still receives and validates the position, range, face, permissions and held item.
            original.call(new ServerboundUseItemOnPacket(packet.hand(),hint.normalized(),packet.sequence()));
        } finally {
            if(previous==null) PlacementHint.CURRENT.remove(); else PlacementHint.CURRENT.set(previous);
        }
    }
}
