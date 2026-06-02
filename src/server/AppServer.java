package server;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface AppServer extends Remote {
    String secureHello(String username, String sessionToken) throws RemoteException;

    String getUserPublicKey(String username, String sessionToken, String targetUsername) throws RemoteException;

    String sendMessage(
            String senderUsername,
            String sessionToken,
            String receiverUsername,
            byte[] encryptedMessage,
            byte[] encryptedAesKey,
            byte[] messageIv
    ) throws RemoteException;

    List<EncryptedMessage> getInbox(String username, String sessionToken) throws RemoteException;
}
