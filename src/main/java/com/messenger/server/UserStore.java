package com.messenger.server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class UserStore {
    private final Path storePath;
    private final Map<String, UserRecord> users = new ConcurrentHashMap<>();

    public UserStore(Path storePath) throws IOException {
        this.storePath = storePath;
        Path parent = storePath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        if (Files.exists(storePath)) {
            load();
        } else {
            Files.createFile(storePath);
        }
    }

    public synchronized boolean register(String username, String password) throws IOException {
        if (username.isBlank() || password.isBlank()) {
            return false;
        }
        if (users.containsKey(username)) {
            return false;
        }
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash(password, salt);
        users.put(username, new UserRecord(username, salt, hash));
        persist();
        return true;
    }

    public boolean authenticate(String username, String password) {
        UserRecord record = users.get(username);
        if (record == null) {
            return false;
        }
        return PasswordHasher.matches(password, record.salt(), record.passwordHash());
    }

    public Set<String> usernames() {
        return new TreeSet<>(users.keySet());
    }

    private void load() throws IOException {
        for (String line : Files.readAllLines(storePath, StandardCharsets.UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split(":");
            if (parts.length == 3) {
                users.put(parts[0], new UserRecord(parts[0], parts[1], parts[2]));
            }
        }
    }

    private void persist() throws IOException {
        List<String> lines = users.values().stream()
                .sorted((a, b) -> a.username().compareToIgnoreCase(b.username()))
                .map(record -> record.username() + ":" + record.salt() + ":" + record.passwordHash())
                .collect(Collectors.toList());
        Files.write(storePath, lines, StandardCharsets.UTF_8, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);
    }
}
