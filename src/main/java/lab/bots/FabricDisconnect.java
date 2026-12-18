package lab.bots;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import java.lang.reflect.Method;

/** Completes the Fabric network addon's disconnect lifecycle for Carpet bots. */
final class FabricDisconnect {
    private static final Deferred<ServerPlayer> pending=new Deferred<>();
    static void clear() { pending.clear(); }
    static void join(java.util.UUID id) { pending.join(id); }
    static void defer(ServerPlayer bot) {
        if(FabricLoader.getInstance().isModLoaded("fabric-networking-api-v1"))
            pending.add(bot.getUUID(),bot,System.nanoTime());
    }
    static void flush(net.minecraft.server.MinecraftServer server,boolean enabled) {
        pending.tick(System.nanoTime(),enabled,id -> server.getPlayerList().getPlayer(id)!=null,
            FabricDisconnect::complete);
    }
    private static volatile Hooks hooks;
    private static boolean unavailable;

    private record Hooks(Method getAddon, Method disconnect) {}

    static void complete(ServerPlayer bot) {
        if(unavailable || !FabricLoader.getInstance().isModLoaded("fabric-networking-api-v1")) return;
        try {
            Hooks current=hooks;
            if(current==null) {
                var extensions=Class.forName("net.fabricmc.fabric.impl.networking.PacketListenerExtensions");
                var addon=Class.forName("net.fabricmc.fabric.impl.networking.AbstractNetworkAddon");
                hooks=current=new Hooks(extensions.getMethod("getAddon"),addon.getMethod("handleDisconnect"));
            }
            Object addon=current.getAddon().invoke(bot.connection);
            if(addon!=null) current.disconnect().invoke(addon);
        } catch(ReflectiveOperationException | IllegalArgumentException | LinkageError failure) {
            unavailable=true;
            System.err.println("Carpet Lab: Fabric fake player disconnect bridge unavailable: "+failure);
        }
    }
}
