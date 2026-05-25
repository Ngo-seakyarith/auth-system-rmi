package auth;

import common.AppConfig;
import common.Database;
import common.RmiNames;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.concurrent.CountDownLatch;

public class AuthServiceMain {
    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.load();
        Registry registry = LocateRegistry.createRegistry(config.rmiRegistryPort());
        AuthService authService = new AuthServiceImpl(new Database(config));
        registry.rebind(RmiNames.AUTH_SERVICE, authService);

        System.out.println("Authentication service is running on RMI port " + config.rmiRegistryPort());
        System.out.println("Press Ctrl+C to stop.");

        new CountDownLatch(1).await();
    }
}
