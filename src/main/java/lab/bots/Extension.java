package lab.bots;

import carpet.*;
import lab.bots.mixin.SpawnAccess;
import carpet.patches.EntityPlayerMPFake;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import carpet.api.settings.*;
import carpet.utils.CommandHelper;
import carpet.utils.Messenger;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ModInitializer;
import net.minecraft.commands.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.io.*;

public final class Extension implements ModInitializer, CarpetExtension {
    @Rule(categories={"karpet","feature"})
    public static boolean allowOnlyOwnedBots = true;
    @Rule(categories={"karpet","feature"})
    public static boolean allowBotSpawn = true;
    @Rule(categories={"karpet","feature"})
    public static boolean publicBotKill = true;
    @Rule(categories={"karpet","feature"}, strict=false, options={"-1"}, validators={Limit.class})
    public static int limitBots = -1;
    @Rule(categories={"karpet","feature"})
    public static boolean noEndPillarFill = false;
    @Rule(categories={"karpet","feature"})
    public static boolean accurateBlockPlacement = true;
    @Rule(categories={"karpet","feature"})
    public static boolean countPendingBots = false;
    @Rule(categories={"karpet","feature"})
    public static boolean automaticBotNames = false;
    @Rule(categories={"karpet","feature"})
    public static boolean selfServiceBotLinks = false;
    @Rule(categories={"karpet","feature"}, strict=false, options={"1","3"}, validators={Seconds.class})
    public static int registeredBotsPerPlayer = 3;

    public static final class Limit extends Validator<Integer> {
        public Integer validate(CommandSourceStack src, CarpetRule<Integer> rule,Integer value,String input) {
            return Policy.validLimit(value) ? value : null;
        }
    }
    @Rule(categories={"karpet","feature"})
    public static boolean disconnectOfflineBots = false;
    @Rule(categories={"karpet","feature"}, strict=false, options={"900"}, validators={Seconds.class})
    public static int botOfflineTimeout = 900;
    @Rule(categories={"karpet","feature"})
    public static boolean disconnectAfkOwnersBots = false;
    @Rule(categories={"karpet","feature"}, strict=false, options={"36000"}, validators={Seconds.class})
    public static int botAfkTimeout = 36000;
    public static final class Seconds extends Validator<Integer> {
        public Integer validate(CommandSourceStack src, CarpetRule<Integer> rule,Integer value,String input) {
            return value >= 0 ? value : null;
        }
    }
    @Rule(categories={"karpet","feature"}, strict=false, options={"0","45","50"}, validators={Threshold.class})
    public static int botMsptLimit = 0;
    public static final class Threshold extends Validator<Integer> {
        public Integer validate(CommandSourceStack src, CarpetRule<Integer> rule,Integer value,String input) {
            return value == 0 || value > 5 ? value : null;
        }
    }
    private static final LoadGuard load = new LoadGuard();
    public static boolean loadBlocked() { return botMsptLimit>0 && load.blocked(); }
    private static void monitor(MinecraftServer server) {
        if(botMsptLimit==0) { load.reset(); return; }
        boolean before=load.blocked();
        boolean after=load.sample(server.getAverageTickTimeNanos()/1_000_000.0,botMsptLimit,System.nanoTime());
        if(before==after) return;
        String msg=after ? "High MSPT. New bot spawns paused. Please check your farms."
            : "Server load recovered. Bot spawns enabled.";
        System.out.println("Carpet Lab: "+msg);
        Set<UUID> owners=new HashSet<>(active.values());
        for(var player:server.getPlayerList().getPlayers()) {
            if(!(player instanceof EntityPlayerMPFake) &&
                    (owners.contains(player.getUUID()) || admin(player.createCommandSourceStack())))
                player.sendSystemMessage(Component.literal(msg));
        }
    }
    private static final LogoutTimers absent=new LogoutTimers();
    private static final Map<String,UUID> known=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private static Links directory;
    // Reserve requests before asynchronous spawn completion; track live entities by instance identity.
    private static final Map<String,UUID> pending = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private static final Map<EntityPlayerMPFake,UUID> active = new IdentityHashMap<>();

    private static void reset() {
        absent.clear(); known.clear(); directory=null; FabricDisconnect.clear();
        pending.clear();
        active.clear();

    }
    public static void requested(ServerPlayer actor,String name) {
        pending.remove(name);

        UUID owner=recordedOwner(name);
        if(owner==null && actor!=null && !(actor instanceof EntityPlayerMPFake)) owner=actor.getUUID();
        if(owner!=null) pending.put(name,owner);
    }
    @Override public void onPlayerLoggedIn(ServerPlayer player) {
        if(exportBotStatsIds && stats!=null) {
            UUID id=player.getUUID();
            if(player instanceof EntityPlayerMPFake bot) {
                String name=player.getGameProfile().name();
                UUID offline=UUID.nameUUIDFromBytes(("OfflinePlayer:"+name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                UUID normalized=UUID.nameUUIDFromBytes(("OfflinePlayer:"+name.toLowerCase(Locale.ROOT)).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                if(!bot.isAShadow && (id.equals(offline) || id.equals(normalized) || id.equals(isolatedId(name)))) recordStat(id,true);
            } else recordStat(id,false);
        }
        if(!(player instanceof EntityPlayerMPFake)) {
            absent.login(player.getUUID());
            String name=player.getGameProfile().name();
            known.put(name,player.getUUID());
            if(directory!=null && !directory.get(player.getUUID().toString()).contains(name)) {
                try { directory.assign(player.getUUID().toString(),name); }
                catch(IOException e) { System.err.println("Carpet Lab owner cache: "+e); }
            }
        }
        FabricDisconnect.join(player.getUUID());
    }
    @Override public void onPlayerLoggedOut(ServerPlayer player) {
        if(player instanceof EntityPlayerMPFake bot) {
            active.remove(bot);
            if(completeFakeDisconnect) FabricDisconnect.complete(bot);
            else FabricDisconnect.defer(bot);
        }
    }
    @Override public void onTick(MinecraftServer server) {
        if(lastLabel!=labelBotsInTab) {
            lastLabel=labelBotsInTab;
            var list=server.getPlayerList();
            for(var p:list.getPlayers()) if(p instanceof EntityPlayerMPFake)
                list.broadcastAll(new ClientboundPlayerInfoUpdatePacket(
                    ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME,p));
        }
        monitor(server);
        FabricDisconnect.flush(server,completeFakeDisconnect);
        var players=server.getPlayerList();
        pending.entrySet().removeIf(entry -> {
            String name=entry.getKey();
            if(EntityPlayerMPFake.isSpawningPlayer(name)) return false;
            if(players.getPlayerByName(name) instanceof EntityPlayerMPFake bot && !bot.isAShadow) {
                active.put(bot,entry.getValue());
                var owner=players.getPlayer(entry.getValue());
                if(disconnectOfflineBots && owner!=null)
                    owner.sendSystemMessage(Component.literal(name+" will disconnect after logout: "+
                        botOfflineTimeout+"s. Stop sensitive farms first."));
            }
            return true;
        });
        long now=System.nanoTime();
        absent.retain(active.values());
        if(active.isEmpty()) return;
        for(var entry:new IdentityHashMap<>(active).entrySet()) {
            var bot=entry.getKey();
            UUID id=entry.getValue();
            var owner=players.getPlayer(id);
            boolean present=owner!=null && !(owner instanceof EntityPlayerMPFake);
            boolean offline=absent.due(id,present,disconnectOfflineBots,botOfflineTimeout,now);
            boolean afk=present && disconnectAfkOwnersBots && owner.getLastActionTime()>0 &&
                Util.getMillis()-owner.getLastActionTime()>=botAfkTimeout*1000L;
            if(!offline && !afk) continue;
            active.remove(bot);
            if(!bot.isAShadow && players.getPlayer(bot.getUUID())==bot)
                bot.kill(Component.literal(offline ? "Owner offline timeout" : "Owner AFK timeout"));
        }
    }
    @Rule(categories={"karpet","feature"})
    public static boolean humanOnlyPing = false;
    @Rule(categories={"karpet","feature"})
    public static boolean labelBotsInTab = false;
    @Rule(categories={"karpet","feature"})
    public static boolean completeFakeDisconnect = true;
    private static boolean lastLabel;
    @Rule(categories={"karpet","feature"})
    public static boolean syncEmptyShulkers = false;
    @Rule(categories={"karpet","feature"})
    public static boolean exportBotStatsIds = false;
    private static Links stats;
    private static Links links;
    private static Links registrations;
    private static final Set<String> nameChecks = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    public void onInitialize() { CarpetServer.manageExtension(this); }
    public void onGameStarted() { CarpetServer.settingsManager.parseSettingsClass(Extension.class); }
    public Map<String,String> canHasTranslations(String lang) {
        return Map.ofEntries(
            Map.entry("carpet.rule.accurateBlockPlacement.desc","Enable compatible directional placement requests (protocol v2)."),
            Map.entry("carpet.rule.selfServiceBotLinks.desc","Allow /player link <bot-name> for permanent registration."),
            Map.entry("carpet.rule.registeredBotsPerPlayer.desc","Maximum self-service bot registrations per account."),
            Map.entry("carpet.rule.completeFakeDisconnect.desc","Complete Fabric networking disconnect for fake players."),
            Map.entry("carpet.rule.labelBotsInTab.desc","Show a [bot] prefix in the player list."),
            Map.entry("carpet.rule.syncEmptyShulkers.desc","Experimental: advertise Carpet empty shulker limits in inventory packets."),
            Map.entry("carpet.rule.humanOnlyPing.desc","Exclude fake players from server list counts and samples."),
            Map.entry("carpet.rule.exportBotStatsIds.desc","Write offline bot UUIDs to carpet-lab-stats.json for external filters."),
            Map.entry("carpet.rule.botMsptLimit.desc","Pause new spawns after 10s of high average MSPT. 0 disables the guard."),
            Map.entry("carpet.rule.automaticBotNames.desc","Offer three stable names per UUID through /mybots when ownership is enabled."),
            Map.entry("carpet.rule.disconnectOfflineBots.desc","Disconnect bots spawned by players after their owner logs out."),
            Map.entry("carpet.rule.allowBotSpawn.desc","Allow Carpet fake player spawn and shadow commands."),
            Map.entry("carpet.rule.publicBotKill.desc","Let any user of /player kill a fake player."),
            Map.entry("carpet.rule.disconnectAfkOwnersBots.desc","Disconnect bots when their online owner remains idle."),
            Map.entry("carpet.rule.botAfkTimeout.desc","Owner inactivity in seconds before bot disconnection."),
            Map.entry("carpet.rule.botOfflineTimeout.desc","Seconds after owner logout before disconnecting their bots."),
            Map.entry("carpet.rule.countPendingBots.desc","Include pending Carpet spawns when enforcing limitBots."),
            Map.entry("carpet.rule.allowOnlyOwnedBots.desc","Restrict players to themselves and linked bots."),
            Map.entry("carpet.rule.limitBots.desc","Global bot limit when ownership is enabled. -1 disables the limit."),
            Map.entry("carpet.rule.noEndPillarFill.desc","Preserve surrounding blocks when regenerating End pillars."));
    }
    private static void recordStat(UUID id,boolean add) {
        try {
            if(stats.get("exclude").contains(id.toString())!=add)
                stats.change("exclude",id.toString(),add);
        } catch(IOException ex) { System.err.println("Carpet Lab: stats export failed: "+ex); }
    }
    public void onServerLoadedWorlds(MinecraftServer server) {
        directory=null;
        nameChecks.clear();
        try { directory=new Links(server.getWorldPath(LevelResource.ROOT).resolve("carpet-lab-owner-names.json")); }
        catch(IOException e) { System.err.println("Carpet Lab owner cache unavailable: "+e); }
        stats=null;
        try { stats=new Links(server.getWorldPath(LevelResource.ROOT).resolve("carpet-lab-stats.json")); }
        catch(IOException ex) { System.err.println("Carpet Lab: stats export unavailable: "+ex); }
        registrations=null;
        try { registrations=new Links(server.getWorldPath(LevelResource.ROOT).resolve("carpet-lab-bot-owners.json")); }
        catch(IOException ex) { System.err.println("Carpet Lab: registration storage unavailable: "+ex); }
        links = null;
        try { links = new Links(server.getWorldPath(LevelResource.ROOT).resolve("related-accounts.json")); }
        catch (IOException e) { System.err.println("Carpet Lab: links unavailable, file preserved: "+e); }
    }
    public void onServerClosed(MinecraftServer server) { links = null; registrations=null; stats=null; reset(); load.reset(); }
    static boolean admin(CommandSourceStack s) {
        return CommandHelper.canUseCommand(s,CarpetSettings.carpetCommandPermissionLevel);
    }
    static boolean assignmentAdmin(CommandSourceStack source) {
        return !(source.getPlayer() instanceof EntityPlayerMPFake)
            && CommandHelper.canUseCommand(source, "ops");
    }

    private static UUID resolve(String name) {
        UUID id=known.get(name);
        if(id!=null) return id;
        try { return UUID.fromString(name); }
        catch(IllegalArgumentException ex) {
            return directory==null ? null : directory.ownerOf(name).map(UUID::fromString).orElse(null);
        }
    }
    private static Set<String> names(String owner) {
        Set<String> result=new TreeSet<>();
        if(links!=null) result.addAll(links.get(owner));
        UUID id=resolve(owner);
        if(id!=null && registrations!=null) result.addAll(registrations.get(id.toString()));
        return result;
    }
    public static Policy policy(CommandSourceStack s) {
        var player=s.getPlayer();
        String owner=player==null ? null : player.getGameProfile().name();
        Set<String> allowed=new LinkedHashSet<>();
        if(player!=null && !(player instanceof EntityPlayerMPFake)) {
            if(links!=null) allowed.addAll(links.get(owner));
            if(canUseAuto(s)) allowed.addAll(automaticNames(s));
            if(registrations!=null) allowed.addAll(registrations.get(player.getUUID().toString()));
        }
        return new Policy(allowOnlyOwnedBots,admin(s),owner,allowed);
    }
    public static Collection<String> suggestForContext(Object context,Collection<String> original) {
        CommandSourceStack src=CommandSuggestions.source(context);
        return src==null ? original : suggestions(src,original);
    }
    public static Collection<String> suggestions(CommandSourceStack src,Collection<String> original) {
        Policy p=policy(src);
        var result=new LinkedHashSet<>(p.suggestions(original));
        if(p.admin() && directory!=null) result.addAll(directory.allNames());
        return result;
    }
    public static boolean authorized(CommandSourceStack source,String name) {
        Policy p=policy(source);
        if(registrations==null || links==null) return false;
        if(registrations.reserved(name))
            return !(registrations.isolated(name) && realName(source.getServer(), name)) && registrations.canonical(name).equals(name) && recordedOwner(name)!=null &&
                (p.admin() || source.getPlayer()!=null && source.getPlayer().getUUID().equals(recordedOwner(name)));
        if(name.regionMatches(true,0,"bot-",0,4) && (links==null || !links.reserved(name))) return false;
        if(links.reserved(name)) return links.canonical(name).equals(name) && (p.admin() || p.linked().contains(name));
        return p.controls(name);
    }
    private static int listBots(CommandSourceStack src,String owner) {
        UUID id=resolve(owner);
        if(id==null || registrations==null || (!admin(src) && !assignmentAdmin(src) &&
            (src.getPlayer()==null || !src.getPlayer().getUUID().equals(id)))) {
            Messenger.m(src,"r Unknown owner or access denied. Admins can use the owner UUID.");
            return 0;
        }
        var bots=registrations.get(id.toString());
        Messenger.m(src,"g "+owner+" "+bots.size()+"/"+registeredBotsPerPlayer);
        for(String name:new TreeSet<>(bots)) Messenger.m(src,"w "+name+" "+
            (src.getServer().getPlayerList().getPlayerByName(name) instanceof EntityPlayerMPFake ? "online":"offline"));
        return 1;
    }

    public static UUID isolatedId(String name) {
        return registrations != null && registrations.isolated(name) ? BotIdentity.id(name) : null;
    }

    public static boolean realName(MinecraftServer server, String name) {
        return known.containsKey(name) || directory != null && directory.reserved(name)
            || server.getPlayerList().getPlayers().stream().anyMatch(player ->
                !(player instanceof EntityPlayerMPFake) && player.getGameProfile().name().equalsIgnoreCase(name));
    }

    private static boolean inUse(MinecraftServer server, String name) {
        return server.getPlayerList().getPlayers().stream().anyMatch(player ->
            player.getGameProfile().name().equalsIgnoreCase(name))
            || SpawnAccess.labPendingNames().stream().anyMatch(name::equalsIgnoreCase);
    }

    private static int checkProfileName(CommandSourceStack source, String name, Runnable save) {
        MinecraftServer server = source.getServer();
        if (directory == null || realName(server, name)) {
            Messenger.m(source, "r That name is unavailable for a bot.");
            return 0;
        }
        if (!server.usesAuthentication()) {
            save.run();
            return 1;
        }
        if (nameChecks.size() >= 16 || !nameChecks.add(name)) {
            Messenger.m(source, "r A name check is already pending or the queue is full.");
            return 0;
        }
        Links current = registrations;
        ServerPlayer actor = source.getPlayer();
        CompletableFuture.supplyAsync(() -> BotIdentity.availableProfileName(server.services().profileRepository(), name), Util.ioPool())
            .whenComplete((available, error) -> server.execute(() -> {
                if (registrations != current) return;
                nameChecks.remove(name);
                if (actor != null && server.getPlayerList().getPlayer(actor.getUUID()) != actor) return;
                if (error != null) {
                    Messenger.m(source, "r Could not verify the name with Minecraft Services. Try again later.");
                } else if (!available || directory == null || realName(server, name)) {
                    Messenger.m(source, "r That name is unavailable for a bot.");
                } else {
                    save.run();
                }
            }));
        Messenger.m(source, "w Checking whether " + name + " is available.");
        return 1;
    }

    private static int registerBot(CommandSourceStack source, String name) {
        if (!canRegister(source, name)) return 0;
        if (BotIdentity.prefixed(name)) return saveRegistration(source, name);
        return checkProfileName(source, name, () -> {
            if (canRegister(source, name)) saveRegistration(source, name);
        });
    }

    private static boolean canRegister(CommandSourceStack source, String name) {
        if (!selfServiceBotLinks) {
            Messenger.m(source, "r Self-service registration disabled.");
            return false;
        }
        var owner = source.getPlayer();
        if (!allowBotSpawn || owner == null || owner instanceof EntityPlayerMPFake || registrations == null || links == null)
            return false;
        if (!BotIdentity.validName(name) || links.reserved(name) || registrations.reserved(name) || inUse(source.getServer(), name)) {
            Messenger.m(source, "r Choose an available name like FarmBot or bot-Farm (max 16 characters).");
            return false;
        }
        if (registrations.get(owner.getUUID().toString()).size() >= registeredBotsPerPlayer) {
            Messenger.m(source, "r Bot registration limit reached.");
            return false;
        }
        return true;
    }

    private static int saveRegistration(CommandSourceStack source, String name) {
        try {
            registrations.assign(source.getPlayer().getUUID().toString(), name, !BotIdentity.prefixed(name));
            Messenger.m(source, "g Registered " + name + ". Use /player " + name + " spawn.");
            return 1;
        } catch (IOException error) {
            System.err.println("Carpet Lab: registration failed: " + error);
            Messenger.m(source, "r Could not save bot registration.");
            return 0;
        }
    }

    public static UUID recordedOwner(String name) {
        if(registrations==null) return null;
        return registrations.ownerOf(name).filter(id -> !id.equals("retired")).map(UUID::fromString).orElse(null);
    }

    private static boolean canUseAuto(CommandSourceStack s) {
        return allowBotSpawn && automaticBotNames && allowOnlyOwnedBots && links!=null &&
            s.getPlayer()!=null && !(s.getPlayer() instanceof EntityPlayerMPFake);
    }
    private static Set<String> automaticNames(CommandSourceStack s) {
        var result = new LinkedHashSet<>(AutoBots.names(s.getPlayer().getUUID()));
        result.removeIf(links::reserved);
        return result;
    }
    public void registerCommands(CommandDispatcher<CommandSourceStack> d, CommandBuildContext context) {
        d.register(Commands.literal("mybots").requires(CommandSuggestions.autoPermission()).executes(c -> {
            if(!canUseAuto(c.getSource())) {
                Messenger.m(c.getSource(),"r Automatic bot names unavailable.");
                return 0;
            }
            var source=c.getSource();
            var bots=automaticNames(source);
            Messenger.m(source,"g /player <name> spawn: "+String.join(", ",bots));
            return bots.size();
        }));
        var playerRoot=d.getRoot().getChild("player");
        if(playerRoot==null) throw new IllegalStateException("Carpet /player not installed");
        playerRoot.addChild(Commands.literal("link")

            .then(Commands.argument("botName",LinkCommands.nameArgument(d))
                .executes(c -> registerBot(c.getSource(),c.getArgument("botName",String.class)))).build());
        playerRoot.getChild("player").addChild(Commands.literal("list")
            .executes(c -> listBots(c.getSource(),c.getArgument("player",String.class))).build());
        LinkCommands.install(d, CommandSuggestions.adminPermission(), CommandSuggestions.links(Extension::names), this::update);
    }
    private void update(CommandSourceStack source, String owner, String bot, boolean add) {
        if (!assignmentAdmin(source)) return;
        if (add && bot.equalsIgnoreCase("link")) {
            Messenger.m(source, "r That name is reserved by a command.");
            return;
        }
        if (add && registrations != null && links != null && BotIdentity.validName(bot)
                && !BotIdentity.prefixed(bot) && !registrations.reserved(bot) && !links.reserved(bot)) {
            if (resolve(owner) == null) {
                Messenger.m(source, "r Specify the UUID or name of a connected owner.");
                return;
            }
            checkProfileName(source, bot, () -> saveAssignment(source, owner, bot, true, true));
            return;
        }
        saveAssignment(source, owner, bot, add, false);
    }

    private void saveAssignment(CommandSourceStack source, String owner, String bot, boolean add, boolean isolate) {
        if (!assignmentAdmin(source)) return;
        try {
            if ((registrations != null && registrations.reserved(bot))
                    || (BotIdentity.validName(bot) && (links == null || !links.reserved(bot)))) {
                if(registrations==null) throw new IOException("Registrations unavailable");
                var player=source.getServer().getPlayerList().getPlayerByName(owner);
                String id=player!=null && !(player instanceof EntityPlayerMPFake) ?
                    player.getUUID().toString() : Optional.ofNullable(resolve(owner)).orElseThrow(IllegalArgumentException::new).toString();
                bot=registrations.canonical(bot);
                if (inUse(source.getServer(), bot)) {
                    Messenger.m(source,"r Disconnect the bot before changing ownership.");
                    return;
                }
                if(add) {
                    if(links==null || links.reserved(bot)) {
                        Messenger.m(source,"r Bot name is reserved by a historical link.");
                        return;
                    }
                    var previous=registrations.ownerOf(bot);
                    if(previous.isPresent() && !previous.get().equals(id) && !previous.get().equals("retired")) {
                        Messenger.m(source,"r Disconnect and unlink the existing registration first. Review saved inventory before reassigning.");
                        return;
                    }
                    if (registrations.isolated(bot) && realName(source.getServer(), bot)) {
                        Messenger.m(source, "r That name is unavailable for a bot.");
                        return;
                    }
                    registrations.assign(id, bot, isolate && previous.isEmpty());
                } else {
                    if(!registrations.get(id).contains(bot)) {
                        Messenger.m(source,"r Registration not found.");
                        return;
                    }
                    registrations.assign("retired",bot);
                }
                Messenger.m(source,"g Bot registration updated.");
                return;
            }
            if(links==null) throw new IOException("Links unavailable");
            if (inUse(source.getServer(), bot)) {
                Messenger.m(source,"r Disconnect the bot before changing ownership.");
                return;
            }
            if(registrations==null || registrations.reserved(bot) || (add && links.reserved(bot)) ||
                (bot.regionMatches(true,0,"bot-",0,4) && (add || !links.get(owner).contains(bot)))) {
                Messenger.m(source,"r Reserved bot name."); return;
            }
            if(!add && links.get(owner).contains(bot) && BotIdentity.prefixed(bot) && BotIdentity.validName(bot)) {
                // Reserve the identity first. A failed second write must never expose saved data.
                registrations.assign("retired",bot);
            }
            boolean ok=links.change(owner,bot,add);
            String msg=add ? (ok ? "Linked "+bot+" to "+owner : bot+" is already linked to "+owner)
                           : (ok ? "Unlinked "+bot+" from "+owner : bot+" is not linked to "+owner);
            Messenger.m(source, (ok?"g ":"r ")+msg);
        } catch(IllegalArgumentException ex) {
            Messenger.m(source,"r Specify the UUID or name of a connected owner.");
        } catch(IOException e) {
            Messenger.m(source,"r Could not save links. Check the server log.");
            System.err.println("Carpet Lab: "+e);
        }
    }
}
