package server;

import java.io.Serializable;

public class EncryptedMessage implements Serializable {
    private final int id;
    private final String senderUsername;
    private final String receiverUsername;
    private final byte[] encryptedMessage;
    private final byte[] encryptedAesKey;
    private final byte[] messageIv;
    private final String createdAt;

    public EncryptedMessage(
            int id,
            String senderUsername,
            String receiverUsername,
            byte[] encryptedMessage,
            byte[] encryptedAesKey,
            byte[] messageIv,
            String createdAt
    ) {
        this.id = id;
        this.senderUsername = senderUsername;
        this.receiverUsername = receiverUsername;
        this.encryptedMessage = encryptedMessage;
        this.encryptedAesKey = encryptedAesKey;
        this.messageIv = messageIv;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public String getSenderUsername() {
        return senderUsername;
    }

    public String getReceiverUsername() {
        return receiverUsername;
    }

    public byte[] getEncryptedMessage() {
        return encryptedMessage;
    }

    public byte[] getEncryptedAesKey() {
        return encryptedAesKey;
    }

    public byte[] getMessageIv() {
        return messageIv;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}

