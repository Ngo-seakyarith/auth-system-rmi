# Java RMI Authentication System

Small Java project for the class requirement:

- Java client/server system using RMI
- Separate authentication service
- Authentication data stored in local MySQL
- RSA asymmetric encryption for protecting session keys
- Small encrypted messaging service using AES + RSA

## Architecture

```text
Client -> App Server -> Authentication Service -> MySQL
   |            |                |
   +------------+----------------+
        Java RMI remote calls
```

The client signs in with a username and password. The authentication service checks the password hash in MySQL, creates an AES session key, encrypts that session key with the user's RSA public key, and returns it to the client. The client decrypts the key using its private key and uses the session token to call the application server.

The messaging service uses hybrid encryption. For each message, the client generates a new AES key, encrypts the message with AES, encrypts that AES key with the receiver's RSA public key, and sends only encrypted data to the server.

## Requirements

- JDK 17 or newer
- Maven
- Local MySQL server

Maven downloads MySQL Connector/J automatically.

## Setup

1. Create the database in MySQL:

```sql
source database/schema.sql;
```

If your MySQL tool does not support `source`, open `database/schema.sql` and run the SQL manually.

2. Create your local config file:

```cmd
copy config.example.properties config.properties
```

Then edit `config.properties` if your MySQL username or password is different.

Default values:

```properties
db.url=jdbc:mysql://localhost:3306/auth_system
db.user=root
db.password=
```

3. Compile:

```cmd
mvn clean compile
```

4. Create a demo user:

```cmd
mvn exec:java "-Dexec.mainClass=tools.UserCreator" "-Dexec.args=alice password123"
```

This creates the MySQL user row and writes Alice's private key to:

```text
keys/alice_private.key
```

5. Start the authentication service:

```cmd
mvn exec:java "-Dexec.mainClass=auth.AuthServiceMain"
```

6. In another terminal, start the app server:

```cmd
mvn exec:java "-Dexec.mainClass=server.AppServerMain"
```

7. In another terminal, run the client:

```cmd
mvn exec:java "-Dexec.mainClass=client.ClientApp" "-Dexec.args=alice password123"
```

Expected result:

```text
Login succeeded for alice
Server response: Hello alice, your encrypted authentication token is valid.
```

## Encrypted Messaging Demo

Create a second user:

```cmd
mvn exec:java "-Dexec.mainClass=tools.UserCreator" "-Dexec.args=bob password456"
```

Send an encrypted message from Alice to Bob:

```cmd
mvn exec:java "-Dexec.mainClass=client.ClientApp" "-Dexec.args=alice password123 send bob Hello Bob"
```

Read Bob's inbox and decrypt the message:

```cmd
mvn exec:java "-Dexec.mainClass=client.ClientApp" "-Dexec.args=bob password456 inbox"
```

The database stores only encrypted message content and the encrypted AES message key.

## Main Files

- `src/auth/AuthServiceImpl.java` - authentication service and encryption logic
- `src/server/AppServerImpl.java` - protected server endpoint
- `src/client/ClientApp.java` - client login and server call
- `src/server/EncryptedMessage.java` - encrypted message data sent over RMI
- `src/tools/UserCreator.java` - creates users and RSA keys
- `database/schema.sql` - MySQL tables
- `config.example.properties` - safe config template
- `config.properties` - local database settings, ignored because it can contain your password
