package lab.bots.mixin;

import lab.bots.PlacementHint;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class PlacementStateMixin {
    @Shadow protected abstract boolean canPlace(BlockPlaceContext context,BlockState state);

    @Inject(method="getPlacementState",at=@At("RETURN"),cancellable=true)
    private void labState(BlockPlaceContext context,CallbackInfoReturnable<BlockState> result) {
        var hint=PlacementHint.CURRENT.get();
        BlockState vanilla=result.getReturnValue();
        if(hint==null || vanilla==null || vanilla.getBlock() instanceof BedBlock) return;
        BlockState rotated=apply(vanilla,hint.value());
        if(rotated!=vanilla && canPlace(context,rotated)) result.setReturnValue(rotated);
    }

    private static BlockState apply(BlockState state,int encoded) {
        int direction=encoded&15;
        for(var property:state.getProperties()) {
            if(property instanceof EnumProperty<?> enumProperty &&
                    enumProperty.getPossibleValues().getFirst() instanceof Direction) {
                @SuppressWarnings("unchecked")
                EnumProperty<Direction> facing=(EnumProperty<Direction>)enumProperty;
                Direction requested=direction==6 ? state.getValue(facing).getOpposite()
                    : Direction.from3DDataValue(direction);
                if(facing.getPossibleValues().contains(requested)) state=state.setValue(facing,requested);
                break;
            }
        }
        if(state.hasProperty(BlockStateProperties.AXIS) && direction<3)
            state=state.setValue(BlockStateProperties.AXIS,Direction.Axis.values()[direction]);
        int extra=encoded>>>4;
        if(state.hasProperty(BlockStateProperties.DELAY) && extra>=1 && extra<=4)
            state=state.setValue(BlockStateProperties.DELAY,extra);
        if(extra==1 && state.hasProperty(BlockStateProperties.MODE_COMPARATOR))
            state=state.setValue(BlockStateProperties.MODE_COMPARATOR,
                net.minecraft.world.level.block.state.properties.ComparatorMode.SUBTRACT);
        return state;
    }
}
