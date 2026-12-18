package lab.bots.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import lab.bots.Extension;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EndSpikeFeature.class)
abstract class SpikeMixin {
    @WrapWithCondition(method="placeSpike",at=@At(value="INVOKE",ordinal=1,
        target="Lnet/minecraft/world/level/levelgen/feature/EndSpikeFeature;setBlock(Lnet/minecraft/world/level/LevelWriter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private boolean labFill(EndSpikeFeature feature,LevelWriter level,BlockPos pos,BlockState state) {
        return !Extension.noEndPillarFill || !state.isAir();
    }
}
