package com.wms.server.user;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

/** keeps logged in users: token -> user. lives in memory, so restart logs everyone out */
public class SessionStore {

    public static final Duration DEFAULT_TTL = Duration.ofHours(1);

    public SessionStore() {
        this(Clock.systemUTC(), DEFAULT_TTL);
    }

    // clock is a parameter so tests can move time forward
    public SessionStore(Clock clock, Duration ttl) {
    }

    public String create(User user) {
        throw new UnsupportedOperationException("not implemented");
    }

    public Optional<User> find(String token) {
        throw new UnsupportedOperationException("not implemented");
    }

    public void remove(String token) {
        throw new UnsupportedOperationException("not implemented");
    }
}
