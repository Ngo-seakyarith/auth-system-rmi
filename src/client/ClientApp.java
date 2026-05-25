package client;

import auth.AuthService;
import auth.LoginResult;
import common.AppConfig;
import common.RmiNames;
import crypto.CryptoUtils;
import server.AppServer;

import javax.crypto.SecretKey;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.security.PrivateKey;
import java.util.Base64;

public class ClientApp {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Usage: java client.ClientApp <username> <password>");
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

        String response = appServer.secureHello(login.getUsername(), login.getSessionToken());
        System.out.println("Server response: " + response);
    }

    private static PrivateKey readPrivateKey(String username) throws Exception {
        Path keyPath = Path.of("keys", username + "_private.key");
        String base64 = Files.readString(keyPath).trim();
        return CryptoUtils.privateKeyFromBase64(base64);
    }
}

