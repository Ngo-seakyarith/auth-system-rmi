package common;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public final class AppConfig {
    private final Properties properties = new Properties();

    private AppConfig() {
        try (FileInputStream input = new FileInputStream("config.properties")) {
            properties.load(input);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read config.properties", exception);
        }
    }

    public static AppConfig load() {
        return new AppConfig();
    }

    public String dbUrl() {
        return properties.getProperty("db.url", "jdbc:mysql://localhost:3306/auth_system");
    }

    public String dbUser() {
        return properties.getProperty("db.user", "root");
    }

    public String dbPassword() {
        return properties.getProperty("db.password", "");
    }

    public String rmiHost() {
        return properties.getProperty("rmi.host", "localhost");
    }

    public int rmiRegistryPort() {
        return Integer.parseInt(properties.getProperty("rmi.registry.port", "1099"));
    }
}

