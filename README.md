# Messenger

Course chat project.

## Features

- Authenticated login and registration backed by a disk-based user store
- Concurrent TCP server with per-client isolation and explicit command protocol
- Console client with direct messages, broadcast, online user list, and graceful quit
- Maven build with unit tests for credential persistence

## Quick start

Requirements: Java 17+ and Maven.

### Build

```bash
mvn clean package
```

### Run the server

```bash
java -jar target/messenger-1.0.0.jar [port]
```

If no port is provided, the server uses `PORT` env or defaults to `8280`. User data is stored in `data/users.db` relative to the working directory.

### Run the console client

```bash
java -cp target/messenger-1.0.0.jar com.messenger.client.ChatClientApp \
  --username alice --password pass123 [--host 127.0.0.1] [--port 8280] [--register]
```

Use `--register` on first run to create the account. Without it, the client attempts to log in.

While connected:

- `/dm <user> <message>` sends a direct message
- `/all <message>` broadcasts to everyone
- `/who` lists online users
- `/quit` disconnects cleanly
- Any other text broadcasts to everyone

## Protocol (server-facing)

Client commands are newline-delimited:

- `REGISTER <username> <password>`
- `LOGIN <username> <password>`
- `SEND <username> <message>`
- `BROADCAST <message>`
- `WHO`
- `QUIT`

Server responses:

- `OK <message>`
- `ERROR <message>`
- `INFO <message>`
- `CHAT <sender> <message>`

