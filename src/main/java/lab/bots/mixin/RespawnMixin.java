package lab.bots.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import lab.bots.Extension;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import java.util.List;

@Mixin(targets="net.minecraft.world.level.dimension.end.DragonRespawnStage$3")
abstract class RespawnMixin {
    @ModifyExpressionValue(method="tick",at=@At(value="INVOKE",
        target="Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;"))
    private Iterable<BlockPos> labClear(Iterable<BlockPos> positions) {
        return Extension.noEndPillarFill ? List.of() : positions;
    }
}
