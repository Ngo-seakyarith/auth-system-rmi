package server;

import auth.AuthService;
import common.AppConfig;
import common.Database;
import common.RmiNames;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.concurrent.CountDownLatch;

public class AppServerMain {
    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.load();
        Registry registry = LocateRegistry.getRegistry(config.rmiHost(), config.rmiRegistryPort());
        AuthService authService = (AuthService) registry.lookup(RmiNames.AUTH_SERVICE);

        AppServer appServer = new AppServerImpl(authService, new Database(config));
        registry.rebind(RmiNames.APP_SERVER, appServer);

        System.out.println("Application server is running.");
        System.out.println("Press Ctrl+C to stop.");

        new CountDownLatch(1).await();
    }
}
