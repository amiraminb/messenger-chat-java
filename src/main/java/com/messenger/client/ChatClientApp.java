package com.messenger.client;

public class ChatClientApp {
    public static void main(String[] args) throws Exception {
        ClientOptions options = ClientOptions.fromArgs(args);
        ConsoleClient client = new ConsoleClient(options.host, options.port, options.username, options.password, options.register);
        client.start();
    }

    private record ClientOptions(String host, int port, String username, String password, boolean register) {
        static ClientOptions fromArgs(String[] args) {
            String host = "127.0.0.1";
            int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8280"));
            String username = null;
            String password = null;
            boolean register = false;
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--host" -> host = next(args, ++i, "--host requires a value");
                    case "--port" -> port = Integer.parseInt(next(args, ++i, "--port requires a value"));
                    case "--username" -> username = next(args, ++i, "--username requires a value");
                    case "--password" -> password = next(args, ++i, "--password requires a value");
                    case "--register" -> register = true;
                    default -> throw new IllegalArgumentException("Unknown argument: " + args[i]);
                }
            }
            if (username == null || password == null) {
                throw new IllegalArgumentException("Usage: --username <name> --password <password> [--host <host>] [--port <port>] [--register]");
            }
            return new ClientOptions(host, port, username, password, register);
        }

        private static String next(String[] args, int index, String message) {
            if (index >= args.length) {
                throw new IllegalArgumentException(message);
            }
            return args[index];
        }
    }
}
