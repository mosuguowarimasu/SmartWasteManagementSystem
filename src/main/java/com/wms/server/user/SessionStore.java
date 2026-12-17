package com.wms.server.user;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** keeps logged in users: token -> user. lives in memory, so restart logs everyone out */
public class SessionStore {

    public static final Duration DEFAULT_TTL = Duration.ofHours(1);
    private static final int TOKEN_BYTES = 32;

    // concurrent map because the http server handles requests in several threads
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final Clock clock;
    private final Duration ttl;

    public SessionStore() {
        this(Clock.systemUTC(), DEFAULT_TTL);
    }

    // clock is a parameter so tests can move time forward
    public SessionStore(Clock clock, Duration ttl) {
        this.clock = clock;
        this.ttl = ttl;
    }

    public String create(User user) {
        // securerandom, not random: tokens must be unpredictable
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Session(user, clock.instant().plus(ttl)));
        return token;
    }

    public Optional<User> find(String token) {
        if (token == null) {
            return Optional.empty();
        }
        Session session = sessions.get(token);
        if (session == null) {
            return Optional.empty();
        }
        if (!clock.instant().isBefore(session.expiresAt())) {
            sessions.remove(token); // expired, clean up
            return Optional.empty();
        }
        return Optional.of(session.user());
    }

    public void remove(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    /** logs the user out everywhere, e.g. after their role changed */
    public void removeAllFor(String login) {
        sessions.values().removeIf(session -> session.user().login().equalsIgnoreCase(login));
    }

    private record Session(User user, Instant expiresAt) {
    }
}
