package auth;

import common.Database;
import crypto.CryptoUtils;

import javax.crypto.SecretKey;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

public class AuthServiceImpl extends UnicastRemoteObject implements AuthService {
    private final Database database;

    public AuthServiceImpl(Database database) throws RemoteException {
        this.database = database;
    }

    @Override
    public LoginResult login(String username, String password) throws RemoteException {
        try (Connection connection = database.getConnection()) {
            UserAuthData user = findUser(connection, username);
            if (user == null) {
                return failed("Unknown username.");
            }

            byte[] attemptedHash = CryptoUtils.sha256(user.passwordSalt(), password);
            if (!CryptoUtils.constantTimeEquals(user.passwordHash(), attemptedHash)) {
                return failed("Wrong password.");
            }

            SecretKey aesKey = CryptoUtils.generateAesKey();
            String token = HexFormat.of().formatHex(CryptoUtils.randomBytes(32));
            Instant expiresAt = Instant.now().plus(30, ChronoUnit.MINUTES);

            saveSession(connection, username, token, aesKey.getEncoded(), expiresAt);

            PublicKey publicKey = CryptoUtils.publicKeyFromBase64(user.publicKeyBase64());
            byte[] encryptedAesKey = CryptoUtils.encryptWithPublicKey(aesKey.getEncoded(), publicKey);

            return new LoginResult(true, "Login successful.", username, token, encryptedAesKey);
        } catch (SQLException | GeneralSecurityException exception) {
            throw new RemoteException("Login failed because the authentication service had an error.", exception);
        }
    }

    @Override
    public boolean validateSession(String username, String sessionToken) throws RemoteException {
        String sql = """
                SELECT token
                FROM sessions
                WHERE username = ? AND token = ? AND expires_at > CURRENT_TIMESTAMP
                """;

        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, sessionToken);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new RemoteException("Could not validate session.", exception);
        }
    }

    private UserAuthData findUser(Connection connection, String username) throws SQLException {
        String sql = """
                SELECT password_salt, password_hash, public_key
                FROM users
                WHERE username = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }

                return new UserAuthData(
                        resultSet.getBytes("password_salt"),
                        resultSet.getBytes("password_hash"),
                        resultSet.getString("public_key")
                );
            }
        }
    }

    private void saveSession(Connection connection, String username, String token, byte[] aesKey, Instant expiresAt) throws SQLException {
        String sql = """
                INSERT INTO sessions (token, username, aes_key, expires_at)
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, token);
            statement.setString(2, username);
            statement.setBytes(3, aesKey);
            statement.setTimestamp(4, Timestamp.from(expiresAt));
            statement.executeUpdate();
        }
    }

    private LoginResult failed(String message) {
        return new LoginResult(false, message, null, null, null);
    }

    private record UserAuthData(byte[] passwordSalt, byte[] passwordHash, String publicKeyBase64) {
    }
}

