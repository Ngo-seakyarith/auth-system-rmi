package server;

import auth.AuthService;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class AppServerImpl extends UnicastRemoteObject implements AppServer {
    private final AuthService authService;

    public AppServerImpl(AuthService authService) throws RemoteException {
        this.authService = authService;
    }

    @Override
    public String secureHello(String username, String sessionToken) throws RemoteException {
        boolean valid = authService.validateSession(username, sessionToken);
        if (!valid) {
            return "Access denied. Please login first.";
        }

        return "Hello " + username + ", your encrypted authentication token is valid.";
    }
}

