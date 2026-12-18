package lab.bots.mixin;

import carpet.CarpetSettings;
import lab.bots.Extension;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import java.util.ArrayList;

@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ShulkerSyncMixin {
    @Unique
    private static ItemStack labDisplay(ItemStack stack) {
        if(stack.isEmpty() || !(stack.getItem() instanceof BlockItem block)
                || !(block.getBlock() instanceof ShulkerBoxBlock)
                || stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).itemCopies().findAny().isPresent()
                || stack.has(DataComponents.MAX_DAMAGE)) return stack;
        int limit=CarpetSettings.shulkerBoxStackSize;
        if(stack.getOrDefault(DataComponents.MAX_STACK_SIZE,1)==limit) return stack;
        ItemStack copy=stack.copy();
        copy.set(DataComponents.MAX_STACK_SIZE,limit);
        return copy;
    }

    @ModifyVariable(method="send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
        at=@At("HEAD"),argsOnly=true)
    private Packet<?> labInventory(Packet<?> packet) {
        if(!Extension.syncEmptyShulkers || CarpetSettings.shulkerBoxStackSize<=1) return packet;
        if(packet instanceof ClientboundContainerSetSlotPacket p) {
            ItemStack item=labDisplay(p.getItem());
            if(item!=p.getItem()) return new ClientboundContainerSetSlotPacket(p.getContainerId(),p.getStateId(),p.getSlot(),item);
        } else if(packet instanceof ClientboundSetCursorItemPacket p) {
            ItemStack item=labDisplay(p.contents());
            if(item!=p.contents()) return new ClientboundSetCursorItemPacket(item);
        } else if(packet instanceof ClientboundSetPlayerInventoryPacket p) {
            ItemStack item=labDisplay(p.contents());
            if(item!=p.contents()) return new ClientboundSetPlayerInventoryPacket(p.slot(),item);
        } else if(packet instanceof ClientboundContainerSetContentPacket p) {
            ArrayList<ItemStack> changed=null;
            for(int i=0;i<p.items().size();i++) {
                ItemStack original=p.items().get(i);
                ItemStack item=labDisplay(original);
                if(item==original) continue;
                if(changed==null) changed=new ArrayList<>(p.items());
                changed.set(i,item);
            }
            ItemStack carried=labDisplay(p.carriedItem());
            if(changed!=null || carried!=p.carriedItem())
                return new ClientboundContainerSetContentPacket(p.containerId(),p.stateId(),changed==null?p.items():changed,carried);
        }
        return packet;
    }
}
