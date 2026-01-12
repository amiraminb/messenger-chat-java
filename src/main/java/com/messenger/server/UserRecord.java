package com.messenger.server;

public record UserRecord(String username, String salt, String passwordHash) {
}
