package tools;

import common.AppConfig;
import common.Database;
import crypto.CryptoUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.sql.Connection;
import java.sql.PreparedStatement;

public class UserCreator {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Usage: java tools.UserCreator <username> <password>");
            return;
        }

        String username = args[0];
        String password = args[1];

        byte[] salt = CryptoUtils.randomBytes(16);
        byte[] passwordHash = CryptoUtils.sha256(salt, password);
        KeyPair keyPair = CryptoUtils.generateRsaKeyPair();

        String publicKeyBase64 = CryptoUtils.publicKeyToBase64(keyPair.getPublic());
        String privateKeyBase64 = CryptoUtils.privateKeyToBase64(keyPair.getPrivate());

        AppConfig config = AppConfig.load();
        Database database = new Database(config);

        String sql = """
                INSERT INTO users (username, password_salt, password_hash, public_key)
                VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    password_salt = VALUES(password_salt),
                    password_hash = VALUES(password_hash),
                    public_key = VALUES(public_key)
                """;

        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setBytes(2, salt);
            statement.setBytes(3, passwordHash);
            statement.setString(4, publicKeyBase64);
            statement.executeUpdate();
        }

        Files.createDirectories(Path.of("keys"));
        Path privateKeyPath = Path.of("keys", username + "_private.key");
        Files.writeString(privateKeyPath, privateKeyBase64);

        System.out.println("Created or updated user: " + username);
        System.out.println("Private key saved to: " + privateKeyPath);
    }
}

