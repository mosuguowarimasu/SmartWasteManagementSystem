package com.wms.server.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class SessionStoreTest {

    private static final Duration TTL = Duration.ofHours(1);

    private final User alex = new User("alex", Role.COLLECTOR, new byte[16], new byte[32]);
    private TestClock clock;
    private SessionStore store;

    @BeforeEach
    void setUp() {
        clock = new TestClock();
        store = new SessionStore(clock, TTL);
    }

    @Test
    void createdTokenFindsUser() {
        String token = store.create(alex);

        assertEquals("alex", store.find(token).orElseThrow().login());
        assertEquals(Role.COLLECTOR, store.find(token).orElseThrow().role());
    }

    @Test
    void tokensAreUniqueForSameUser() {
        assertNotEquals(store.create(alex), store.create(alex));
    }

    @Test
    void tokenIsLongEnoughToNotBeGuessed() {
        // 32 random bytes in base64 = 43 chars
        assertTrue(store.create(alex).length() >= 40);
    }

    @Test
    void unknownTokenNotFound() {
        store.create(alex);

        assertTrue(store.find("made-up-token").isEmpty());
    }

    @Test
    void nullTokenNotFound() {
        assertTrue(store.find(null).isEmpty());
    }

    @Test
    void removedTokenNotFound() {
        String token = store.create(alex);

        store.remove(token);

        assertTrue(store.find(token).isEmpty());
    }

    @Test
    void removeUnknownOrNullTokenDoesNothing() {
        String token = store.create(alex);

        store.remove("made-up-token");
        store.remove(null);

        assertTrue(store.find(token).isPresent());
    }

    @Test
    void tokenWorksJustBeforeExpiry() {
        String token = store.create(alex);

        clock.advance(TTL.minusSeconds(1));

        assertTrue(store.find(token).isPresent());
    }

    @Test
    void expiredTokenNotFound() {
        String token = store.create(alex);

        clock.advance(TTL);

        assertTrue(store.find(token).isEmpty());
    }

    /** clock that stands still until the test moves it */
    private static class TestClock extends Clock {
        private Instant now = Instant.parse("2026-12-15T10:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
