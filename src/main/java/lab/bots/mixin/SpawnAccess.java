package lab.bots.mixin;

import carpet.patches.EntityPlayerMPFake;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = EntityPlayerMPFake.class, remap = false)
public interface SpawnAccess {
    @Accessor("spawning")
    static Set<String> labPendingNames() {
        throw new AssertionError("Mixin accessor unavailable");
    }
}
