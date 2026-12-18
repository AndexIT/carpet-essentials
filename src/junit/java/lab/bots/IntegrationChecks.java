package lab.bots;

import com.mojang.authlib.GameProfileRepository;
import com.mojang.authlib.ProfileLookupCallback;
import com.mojang.authlib.services.ProfileNotFoundException;
import com.mojang.authlib.services.response.NameAndId;
import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.function.Consumer;
import java.util.*;
import static org.junit.Assert.*;

public class IntegrationChecks {
    @Test public void delayedDisconnect() {
        Deferred<String> q=new Deferred<>(); var a=UUID.randomUUID(); var b=UUID.randomUUID();
        List<String> events=new ArrayList<>();
        q.add(a,"old",0); q.join(a); q.add(b,"alive",0);
        q.tick(1,true,b::equals,events::add); assertTrue(events.isEmpty());
        q.add(a,"one",2); q.add(a,"two",3); q.tick(4,false,id->false,events::add);
        assertTrue(events.isEmpty()); q.tick(5,true,id->false,events::add);
        q.tick(6,true,id->false,events::add); assertEquals(List.of("two"),events);
        q.add(b,"closed",7); q.clear(); q.tick(8,true,id->false,events::add); assertEquals(1,events.size());
    }
    @Test public void stableName() throws Exception {
        var file=java.nio.file.Files.createTempDirectory("links").resolve("owners.json");
        var db=new Links(file); db.assign("first","bot-Mine");
        org.junit.Assert.assertEquals("first",db.ownerOf("BOT-mine").orElseThrow());
        db.assign("retired","bot-mine"); db=new Links(file);
        org.junit.Assert.assertTrue(db.get("first").isEmpty());
        org.junit.Assert.assertTrue(db.get("retired").contains("bot-Mine"));
        db.assign("second","BOT-MINE");
        org.junit.Assert.assertTrue(db.get("second").contains("bot-Mine"));
    }
    @Test public void optionalPrefixAndIsolatedIdentity() {
        for (String name : List.of("Filippo", "Pippo", "FarmBot", "bot-Filippo", "abcdefghijklmnop"))
            assertTrue(name, BotIdentity.validName(name));
        for (String name : List.of("", "bot-", "bot-abcdefghijklm", "a-b", "link", "abcdefghijklmnopq", "é"))
            assertFalse(name, BotIdentity.validName(name));
        UUID offline = UUID.nameUUIDFromBytes("OfflinePlayer:Filippo".getBytes(StandardCharsets.UTF_8));
        assertEquals(BotIdentity.id("Filippo"), BotIdentity.id("fILIPPO"));
        assertNotEquals(offline, BotIdentity.id("Filippo"));
    }

    @Test public void isolatedRegistrationSurvivesTransfer() throws Exception {
        var dir = Files.createTempDirectory("carpetlab-identities");
        var file = dir.resolve("owners.json");
        try {
            var links = new Links(file);
            links.assign("first", "bot-Filippo");
            links.assign("first", "Filippo", true);
            links.assign("retired", "filippo");
            links = new Links(file);
            assertEquals("Filippo", links.canonical("FILIPPO"));
            assertEquals("retired", links.ownerOf("filippo").orElseThrow());
            assertTrue(links.isolated("fILIPPO"));
            assertFalse(links.isolated("bot-Filippo"));
            links.assign("second", "FILIPPO");
            links = new Links(file);
            assertEquals(Set.of("Filippo"), links.get("second"));
            assertTrue(links.isolated("Filippo"));
            assertFalse(links.isolated("bot-Filippo"));
            assertEquals(Set.of("bot-Filippo"), links.get("first"));
        } finally {
            Files.deleteIfExists(file);
            Files.delete(dir);
        }
    }

    @Test public void requiresDefinitiveNegativeFromMinecraftServices() {
        assertTrue(BotIdentity.availableProfileName(repository(callback ->
            callback.onProfileLookupFailed("Filippo", new ProfileNotFoundException("Missing"))), "Filippo"));
        assertFalse(BotIdentity.availableProfileName(repository(callback ->
            callback.onProfileLookupSucceeded("Filippo", UUID.randomUUID())), "Filippo"));
        assertFalse(BotIdentity.availableProfileName(repository(callback -> {}), "Filippo"));
        assertThrows(IllegalStateException.class, () -> BotIdentity.availableProfileName(repository(callback ->
            callback.onProfileLookupFailed("Filippo", new java.io.IOException("Unavailable"))), "Filippo"));
    }

    private static GameProfileRepository repository(Consumer<ProfileLookupCallback> answer) {
        return new GameProfileRepository() {
            @Override
            public void findProfilesByNames(String[] names, ProfileLookupCallback callback) {
                assertArrayEquals(new String[]{"Filippo"}, names);
                answer.accept(callback);
            }

            @Override
            public Optional<NameAndId> findProfileByName(String name) {
                throw new AssertionError("This method hides service failures");
            }
        };
    }

    @Test public void existingPolicyAndPersistence() throws Exception { Checks.main(new String[0]); }
    @Test public void deadlinesAndReconnect() { LogoutTimersChecks.run(); }
    @Test public void loadThresholdsAndRecovery() { LoadGuardChecks.run(); }
    @Test public void pendingSlotsAndRollback() {
        var policy=new Policy(true,false,"owner",Set.of("A","B","C","D"));
        Set<String> pending=new LinkedHashSet<>();
        for(String name:List.of("A","B","C","D"))
            if(policy.controls(name) && policy.hasSlot(3,pending.size())) pending.add(name);
        assertEquals(Set.of("A","B","C"),pending);
        assertTrue(pending.remove("B"));
        assertTrue(policy.hasSlot(3,pending.size()));
        assertTrue(pending.add("D"));
        assertFalse(policy.hasSlot(3,pending.size()));
    }
    @Test public void generatedNames() {
        Set<String> used=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for(int i=1;i<=10000;i++)
            for(String name:AutoBots.names(new UUID(0,i))) assertTrue(used.add(name));
        assertEquals(30000,used.size());
    }
}
