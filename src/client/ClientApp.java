package client;

import auth.AuthService;
import auth.LoginResult;
import common.AppConfig;
import common.RmiNames;
import crypto.CryptoUtils;
import server.AppServer;
import server.EncryptedMessage;

import javax.crypto.SecretKey;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.security.PublicKey;
import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.util.Base64;
import java.util.List;

public class ClientApp {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Usage:");
            System.out.println("  java client.ClientApp <username> <password>");
            System.out.println("  java client.ClientApp <username> <password> send <receiver> <message>");
            System.out.println("  java client.ClientApp <username> <password> inbox");
            return;
        }

        String username = args[0];
        String password = args[1];

        AppConfig config = AppConfig.load();
        Registry registry = LocateRegistry.getRegistry(config.rmiHost(), config.rmiRegistryPort());
        AuthService authService = (AuthService) registry.lookup(RmiNames.AUTH_SERVICE);
        AppServer appServer = (AppServer) registry.lookup(RmiNames.APP_SERVER);

        LoginResult login = authService.login(username, password);
        if (!login.isSuccess()) {
            System.out.println("Login failed: " + login.getMessage());
            return;
        }

        PrivateKey privateKey = readPrivateKey(username);
        byte[] aesBytes = CryptoUtils.decryptWithPrivateKey(login.getEncryptedAesKey(), privateKey);
        SecretKey sessionKey = CryptoUtils.aesKeyFromBytes(aesBytes);

        System.out.println("Login succeeded for " + username);
        System.out.println("Decrypted AES session key: " + Base64.getEncoder().encodeToString(sessionKey.getEncoded()));

        if (args.length >= 3 && "send".equalsIgnoreCase(args[2])) {
            if (args.length < 5) {
                System.out.println("Usage: java client.ClientApp <username> <password> send <receiver> <message>");
                return;
            }

            String receiver = args[3];
            String message = joinArgs(args, 4);
            sendEncryptedMessage(appServer, login, receiver, message);
            return;
        }

        if (args.length >= 3 && "inbox".equalsIgnoreCase(args[2])) {
            readEncryptedInbox(appServer, login, privateKey);
            return;
        }

        String response = appServer.secureHello(login.getUsername(), login.getSessionToken());
        System.out.println("Server response: " + response);
    }

    private static PrivateKey readPrivateKey(String username) throws Exception {
        Path keyPath = Path.of("keys", username + "_private.key");
        String base64 = Files.readString(keyPath).trim();
        return CryptoUtils.privateKeyFromBase64(base64);
    }

    private static void sendEncryptedMessage(AppServer appServer, LoginResult login, String receiver, String message) throws Exception {
        String receiverPublicKeyBase64 = appServer.getUserPublicKey(
                login.getUsername(),
                login.getSessionToken(),
                receiver
        );

        PublicKey receiverPublicKey = CryptoUtils.publicKeyFromBase64(receiverPublicKeyBase64);
        SecretKey messageKey = CryptoUtils.generateAesKey();
        byte[] iv = CryptoUtils.randomBytes(12);
        byte[] encryptedMessage = CryptoUtils.encryptWithAes(
                message.getBytes(StandardCharsets.UTF_8),
                messageKey,
                iv
        );
        byte[] encryptedMessageKey = CryptoUtils.encryptWithPublicKey(messageKey.getEncoded(), receiverPublicKey);

        String result = appServer.sendMessage(
                login.getUsername(),
                login.getSessionToken(),
                receiver,
                encryptedMessage,
                encryptedMessageKey,
                iv
        );

        System.out.println(result);
    }

    private static void readEncryptedInbox(AppServer appServer, LoginResult login, PrivateKey privateKey) throws Exception {
        List<EncryptedMessage> messages = appServer.getInbox(login.getUsername(), login.getSessionToken());
        if (messages.isEmpty()) {
            System.out.println("Inbox is empty.");
            return;
        }

        for (EncryptedMessage message : messages) {
            byte[] messageKeyBytes = CryptoUtils.decryptWithPrivateKey(message.getEncryptedAesKey(), privateKey);
            SecretKey messageKey = CryptoUtils.aesKeyFromBytes(messageKeyBytes);
            byte[] plainBytes = CryptoUtils.decryptWithAes(
                    message.getEncryptedMessage(),
                    messageKey,
                    message.getMessageIv()
            );

            System.out.println("[" + message.getCreatedAt() + "] " + message.getSenderUsername() + " -> " + message.getReceiverUsername());
            System.out.println(new String(plainBytes, StandardCharsets.UTF_8));
        }
    }

    private static String joinArgs(String[] args, int startIndex) {
        StringBuilder builder = new StringBuilder();
        for (int index = startIndex; index < args.length; index++) {
            if (index > startIndex) {
                builder.append(' ');
            }
            builder.append(args[index]);
        }
        return builder.toString();
    }
}
