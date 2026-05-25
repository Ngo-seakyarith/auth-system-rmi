package auth;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface AuthService extends Remote {
    LoginResult login(String username, String password) throws RemoteException;

    boolean validateSession(String username, String sessionToken) throws RemoteException;
}

