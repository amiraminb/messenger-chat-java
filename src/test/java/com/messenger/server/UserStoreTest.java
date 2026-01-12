package com.messenger.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void registersAndAuthenticatesUser() throws IOException {
        Path storePath = tempDir.resolve("users.db");
        UserStore store = new UserStore(storePath);
        assertTrue(store.register("alice", "password"));
        assertTrue(store.authenticate("alice", "password"));
        assertFalse(store.authenticate("alice", "wrong"));
    }

    @Test
    void rejectsDuplicateUsers() throws IOException {
        Path storePath = tempDir.resolve("users.db");
        UserStore store = new UserStore(storePath);
        assertTrue(store.register("bob", "secret"));
        assertFalse(store.register("bob", "another"));
    }

    @Test
    void persistsToDisk() throws IOException {
        Path storePath = tempDir.resolve("users.db");
        UserStore store = new UserStore(storePath);
        assertTrue(store.register("carol", "pass"));

        UserStore reloaded = new UserStore(storePath);
        assertTrue(reloaded.authenticate("carol", "pass"));
    }
}
