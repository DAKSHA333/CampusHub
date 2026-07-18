package com.campushub.community.session;

import com.campushub.community.repository.AnonymousSessionRepository;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class DisplayNameGenerator {

    private static final String[] ADJECTIVES = {"Calm", "Bright", "Quiet", "Kind", "Wise", "Steady", "Fresh", "Brave"};
    private static final String[] NOUNS = {"Maple", "Falcon", "Lotus", "River", "Comet", "Cedar", "Quartz", "Harbor"};

    private final SecureRandom random = new SecureRandom();
    private final AnonymousSessionRepository anonymousSessionRepository;

    public DisplayNameGenerator(AnonymousSessionRepository anonymousSessionRepository) {
        this.anonymousSessionRepository = anonymousSessionRepository;
    }

    public String generate() {
        for (int attempt = 0; attempt < 25; attempt++) {
            String value = ADJECTIVES[random.nextInt(ADJECTIVES.length)]
                    + NOUNS[random.nextInt(NOUNS.length)]
                    + (100 + random.nextInt(900));
            if (!anonymousSessionRepository.existsByDisplayNameIgnoreCase(value)) {
                return value;
            }
        }
        return "Campus" + Long.toUnsignedString(random.nextLong(), 36);
    }
}
