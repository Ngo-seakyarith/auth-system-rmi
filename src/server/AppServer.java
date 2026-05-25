package server;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface AppServer extends Remote {
    String secureHello(String username, String sessionToken) throws RemoteException;
}

