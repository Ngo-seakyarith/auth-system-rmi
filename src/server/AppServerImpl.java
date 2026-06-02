package server;

import auth.AuthService;
import common.Database;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class AppServerImpl extends UnicastRemoteObject implements AppServer {
    private final AuthService authService;
    private final Database database;

    public AppServerImpl(AuthService authService, Database database) throws RemoteException {
        this.authService = authService;
        this.database = database;
    }

    @Override
    public String secureHello(String username, String sessionToken) throws RemoteException {
        boolean valid = authService.validateSession(username, sessionToken);
        if (!valid) {
            return "Access denied. Please login first.";
        }

        return "Hello " + username + ", your encrypted authentication token is valid.";
    }

    @Override
    public String getUserPublicKey(String username, String sessionToken, String targetUsername) throws RemoteException {
        requireValidSession(username, sessionToken);

        String sql = "SELECT public_key FROM users WHERE username = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, targetUsername);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new RemoteException("Receiver username does not exist: " + targetUsername);
                }

                return resultSet.getString("public_key");
            }
        } catch (SQLException exception) {
            throw new RemoteException("Could not load receiver public key.", exception);
        }
    }

    @Override
    public String sendMessage(
            String senderUsername,
            String sessionToken,
            String receiverUsername,
            byte[] encryptedMessage,
            byte[] encryptedAesKey,
            byte[] messageIv
    ) throws RemoteException {
        requireValidSession(senderUsername, sessionToken);

        String sql = """
                INSERT INTO messages (
                    sender_username,
                    receiver_username,
                    encrypted_message,
                    encrypted_aes_key,
                    message_iv
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, senderUsername);
            statement.setString(2, receiverUsername);
            statement.setString(3, Base64.getEncoder().encodeToString(encryptedMessage));
            statement.setString(4, Base64.getEncoder().encodeToString(encryptedAesKey));
            statement.setBytes(5, messageIv);
            statement.executeUpdate();
            return "Encrypted message sent from " + senderUsername + " to " + receiverUsername + ".";
        } catch (SQLException exception) {
            throw new RemoteException("Could not save encrypted message.", exception);
        }
    }

    @Override
    public List<EncryptedMessage> getInbox(String username, String sessionToken) throws RemoteException {
        requireValidSession(username, sessionToken);

        String sql = """
                SELECT id, sender_username, receiver_username, encrypted_message, encrypted_aes_key, message_iv, created_at
                FROM messages
                WHERE receiver_username = ?
                ORDER BY created_at ASC
                """;

        List<EncryptedMessage> messages = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    messages.add(new EncryptedMessage(
                            resultSet.getInt("id"),
                            resultSet.getString("sender_username"),
                            resultSet.getString("receiver_username"),
                            Base64.getDecoder().decode(resultSet.getString("encrypted_message")),
                            Base64.getDecoder().decode(resultSet.getString("encrypted_aes_key")),
                            resultSet.getBytes("message_iv"),
                            resultSet.getTimestamp("created_at").toString()
                    ));
                }
            }

            return messages;
        } catch (SQLException exception) {
            throw new RemoteException("Could not read inbox.", exception);
        }
    }

    private void requireValidSession(String username, String sessionToken) throws RemoteException {
        if (!authService.validateSession(username, sessionToken)) {
            throw new RemoteException("Access denied. Please login first.");
        }
    }
}
