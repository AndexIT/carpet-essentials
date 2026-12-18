package lab.bots;

import com.mojang.authlib.GameProfileRepository;
import com.mojang.authlib.ProfileLookupCallback;
import com.mojang.authlib.services.ProfileNotFoundException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

final class BotIdentity {
    private static final Pattern NAME = Pattern.compile("(?:[A-Za-z0-9_]{1,16}|bot-[A-Za-z0-9_]{1,12})");

    static boolean validName(String name) {
        return NAME.matcher(name).matches() && !name.equalsIgnoreCase("link");
    }

    static boolean prefixed(String name) {
        return name.regionMatches(true, 0, "bot-", 0, 4);
    }

    // A separate deterministic namespace prevents an unprefixed bot from sharing a real player UUID.
    static UUID id(String name) {
        return UUID.nameUUIDFromBytes(("CarpetLabBot:" + name.toLowerCase(Locale.ROOT))
            .getBytes(StandardCharsets.UTF_8));
    }
    static boolean availableProfileName(GameProfileRepository repository, String name) {
        // The single-name Authlib method collapses service failures into an empty result.
        boolean[] available = {false};
        repository.findProfilesByNames(new String[]{name}, new ProfileLookupCallback() {
            @Override
            public void onProfileLookupSucceeded(String found, UUID id) {
                available[0] = false;
            }

            @Override
            public void onProfileLookupFailed(String requested, Exception error) {
                if (!(error instanceof ProfileNotFoundException))
                    throw new IllegalStateException("Minecraft profile lookup failed", error);
                available[0] = true;
            }
        });
        return available[0];
    }
}
