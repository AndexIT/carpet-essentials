package lab.bots;

import java.util.*;
import java.nio.charset.StandardCharsets;
import java.math.BigInteger;
import java.security.*;

final class AutoBots {
    // The dash keeps generated names separate from ordinary Java account names.
    static Set<String> names(UUID owner) {
        try {
            var hash = MessageDigest.getInstance("SHA-256");
            var result = new LinkedHashSet<String>();
            for(int i=1;i<=3;i++) {
                byte[] bytes = hash.digest(("carpet-lab:"+owner+":"+i).getBytes(StandardCharsets.US_ASCII));
                String token = new BigInteger(1,bytes).toString(36);
                result.add("b-"+("00000000000000"+token).substring(token.length()));
            }
            return Collections.unmodifiableSet(result);
        } catch(NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
