package com.messenger.client;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ConsoleClient {
    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final boolean registerFirst;

    public ConsoleClient(String host, int port, String username, String password, boolean registerFirst) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.registerFirst = registerFirst;
    }

    public void start() throws IOException {
        try (Socket socket = new Socket(host, port);
             BufferedReader serverIn = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter serverOut = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
             BufferedReader console = new BufferedReader(new InputStreamReader(System.in))) {

            String authCommand = (registerFirst ? "REGISTER " : "LOGIN ") + username + " " + password;
            send(serverOut, authCommand);
            String response = serverIn.readLine();
            if (response == null || !response.startsWith("OK")) {
                throw new IllegalStateException("Authentication failed: " + response);
            }
            System.out.println(response.substring(3));
            Thread listener = new Thread(() -> listen(serverIn));
            listener.setDaemon(true);
            listener.start();
            System.out.println("Type /dm <user> <message>, /all <message>, /who, or /quit");
            String line;
            while ((line = console.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                if (line.equalsIgnoreCase("/quit")) {
                    send(serverOut, "QUIT");
                    break;
                }
                if (line.equalsIgnoreCase("/who")) {
                    send(serverOut, "WHO");
                    continue;
                }
                if (line.startsWith("/dm ")) {
                    String payload = line.substring(4);
                    int space = payload.indexOf(' ');
                    if (space <= 0) {
                        System.out.println("Usage: /dm <user> <message>");
                        continue;
                    }
                    String target = payload.substring(0, space);
                    String message = payload.substring(space + 1);
                    send(serverOut, "SEND " + target + " " + message);
                    continue;
                }
                if (line.startsWith("/all ")) {
                    send(serverOut, "BROADCAST " + line.substring(5));
                    continue;
                }
                send(serverOut, "BROADCAST " + line);
            }
        }
    }

    private void listen(BufferedReader serverIn) {
        try {
            String incoming;
            while ((incoming = serverIn.readLine()) != null) {
                if (incoming.startsWith("CHAT ")) {
                    String payload = incoming.substring(5);
                    int space = payload.indexOf(' ');
                    if (space > -1) {
                        String from = payload.substring(0, space);
                        String message = payload.substring(space + 1);
                        System.out.println(from + ": " + message);
                    } else {
                        System.out.println(payload);
                    }
                } else if (incoming.startsWith("INFO ")) {
                    System.out.println("[info] " + incoming.substring(5));
                } else if (incoming.startsWith("ERROR ")) {
                    System.err.println("[error] " + incoming.substring(6));
                } else if (incoming.startsWith("OK ")) {
                    System.out.println("[ok] " + incoming.substring(3));
                } else {
                    System.out.println(incoming);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private void send(BufferedWriter serverOut, String line) throws IOException {
        serverOut.write(line);
        serverOut.newLine();
        serverOut.flush();
    }
}
