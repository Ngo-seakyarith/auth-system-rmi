package auth;

import java.io.Serializable;

public class LoginResult implements Serializable {
    private final boolean success;
    private final String message;
    private final String username;
    private final String sessionToken;
    private final byte[] encryptedAesKey;

    public LoginResult(boolean success, String message, String username, String sessionToken, byte[] encryptedAesKey) {
        this.success = success;
        this.message = message;
        this.username = username;
        this.sessionToken = sessionToken;
        this.encryptedAesKey = encryptedAesKey;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getUsername() {
        return username;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public byte[] getEncryptedAesKey() {
        return encryptedAesKey;
    }
}

