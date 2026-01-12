package com.messenger.server;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Set;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ChatServer server;
    private BufferedReader reader;
    private BufferedWriter writer;
    private String username;

    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            if (!authenticate()) {
                return;
            }
            server.broadcastSystem(username + " joined the chat");
            listen();
        } catch (IOException e) {
            sendError("Connection error: " + e.getMessage());
        } finally {
            cleanup();
        }
    }

    private boolean authenticate() throws IOException {
        while (true) {
            String line = reader.readLine();
            if (line == null) {
                return false;
            }
            if (line.startsWith("REGISTER ")) {
                String[] parts = line.split("\\s+", 3);
                if (parts.length < 3) {
                    sendError("Usage: REGISTER <username> <password>");
                    continue;
                }
                if (!server.registerUser(parts[1], parts[2])) {
                    sendError("Username already exists or invalid");
                    continue;
                }
                if (!server.addClient(parts[1], this)) {
                    sendError("User already online");
                    continue;
                }
                username = parts[1];
                sendOk("Registered and signed in as " + username);
                return true;
            } else if (line.startsWith("LOGIN ")) {
                String[] parts = line.split("\\s+", 3);
                if (parts.length < 3) {
                    sendError("Usage: LOGIN <username> <password>");
                    continue;
                }
                if (!server.authenticateUser(parts[1], parts[2])) {
                    sendError("Invalid username or password");
                    continue;
                }
                if (!server.addClient(parts[1], this)) {
                    sendError("User already online");
                    continue;
                }
                username = parts[1];
                sendOk("Signed in as " + username);
                return true;
            } else {
                sendError("Authenticate first using REGISTER or LOGIN");
            }
        }
    }

    private void listen() throws IOException {
        while (true) {
            String line = reader.readLine();
            if (line == null) {
                break;
            }
            if (line.isBlank()) {
                continue;
            }
            if (line.equalsIgnoreCase("QUIT")) {
                sendInfo("Goodbye");
                break;
            }
            if (line.equalsIgnoreCase("WHO")) {
                Set<String> online = server.onlineUsers();
                sendInfo("Online: " + String.join(", ", online));
                continue;
            }
            if (line.startsWith("SEND ")) {
                String[] parts = line.split("\\s+", 3);
                if (parts.length < 3) {
                    sendError("Usage: SEND <username> <message>");
                    continue;
                }
                boolean delivered = server.sendDirect(username, parts[1], parts[2]);
                if (!delivered) {
                    sendError("User not online: " + parts[1]);
                }
                continue;
            }
            if (line.startsWith("BROADCAST ")) {
                String message = line.substring("BROADCAST ".length());
                server.broadcast(username, message);
                continue;
            }
            sendError("Unknown command");
        }
    }

    public void sendChat(String from, String message) {
        sendLine("CHAT " + from + " " + message);
    }

    public void sendInfo(String message) {
        sendLine("INFO " + message);
    }

    public void sendOk(String message) {
        sendLine("OK " + message);
    }

    public void sendError(String message) {
        sendLine("ERROR " + message);
    }

    private void sendLine(String line) {
        synchronized (this) {
            try {
                writer.write(line);
                writer.newLine();
                writer.flush();
            } catch (IOException ignored) {
            }
        }
    }

    private void cleanup() {
        if (username != null) {
            server.removeClient(username, this);
        }
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
