package lab.bots.mixin;

import carpet.patches.EntityPlayerMPFake;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.authlib.GameProfile;
import lab.bots.Extension;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Mixin(value=EntityPlayerMPFake.class, remap=false)
abstract class FakeProfileMixin {
    @WrapOperation(method="createFake",at=@At(value="INVOKE",
        target="Lnet/minecraft/server/players/OldUsersConverter;convertMobOwnerIfNecessary(Lnet/minecraft/server/MinecraftServer;Ljava/lang/String;)Ljava/util/UUID;"))
    private static UUID labUseIsolatedId(MinecraftServer server, String name, Operation<UUID> original) {
        UUID id = Extension.isolatedId(name);
        return id == null ? original.call(server, name) : id;
    }

    @WrapOperation(method="createFake",at=@At(value="INVOKE",
        target="Lcarpet/patches/EntityPlayerMPFake;fetchGameProfile(Lnet/minecraft/server/MinecraftServer;Ljava/util/UUID;)Ljava/util/concurrent/CompletableFuture;"))
    private static CompletableFuture<GameProfile> labKeepLocalProfile(MinecraftServer server, UUID id,
            Operation<CompletableFuture<GameProfile>> original, @Local(argsOnly=true) String name) {
        if (!id.equals(Extension.isolatedId(name))) return original.call(server, id);
        return CompletableFuture.completedFuture(new GameProfile(id, name));
    }

    @Inject(method="lambda$createFake$0",at=@At("HEAD"),cancellable=true)
    private static void labRecheckBeforeJoin(String name, GameProfile original, MinecraftServer server,
            ServerLevel level, Vec3 position, double yaw, double pitch, GameType mode, ResourceKey<Level> dimension,
            boolean flying, GameProfile fetched, Throwable failure, CallbackInfo callback) {
        if (original.id().equals(Extension.isolatedId(name))
                && (Extension.recordedOwner(name) == null || Extension.realName(server, name))) {
            SpawnAccess.labPendingNames().remove(name);
            callback.cancel();
        }
    }
}
