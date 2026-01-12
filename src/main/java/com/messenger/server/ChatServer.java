package com.messenger.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatServer {
    private final int port;
    private final UserStore userStore;
    private final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private volatile boolean running = true;

    public ChatServer(int port, UserStore userStore) {
        this.port = port;
        this.userStore = userStore;
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : Integer.parseInt(System.getenv().getOrDefault("PORT", "8280"));
        UserStore store = new UserStore(Paths.get("data/users.db"));
        ChatServer server = new ChatServer(port, store);
        server.start();
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Chat server listening on port " + port);
            while (running) {
                Socket socket = serverSocket.accept();
                pool.submit(new ClientHandler(socket, this));
            }
        }
    }

    public boolean registerUser(String username, String password) throws IOException {
        return userStore.register(username, password);
    }

    public boolean authenticateUser(String username, String password) {
        return userStore.authenticate(username, password);
    }

    public boolean addClient(String username, ClientHandler handler) {
        return clients.putIfAbsent(username, handler) == null;
    }

    public void removeClient(String username, ClientHandler handler) {
        clients.remove(username, handler);
        broadcastSystem(username + " left the chat");
    }

    public boolean sendDirect(String from, String to, String message) {
        ClientHandler target = clients.get(to);
        if (target == null) {
            return false;
        }
        target.sendChat(from, message);
        return true;
    }

    public void broadcast(String from, String message) {
        clients.values().forEach(client -> client.sendChat(from, message));
    }

    public void broadcastSystem(String message) {
        clients.values().forEach(client -> client.sendInfo(message));
    }

    public Set<String> onlineUsers() {
        return Collections.unmodifiableSet(clients.keySet());
    }

    public void shutdown() {
        running = false;
        pool.shutdownNow();
    }
}
