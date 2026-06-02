CREATE DATABASE IF NOT EXISTS auth_system;
USE auth_system;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_salt VARBINARY(32) NOT NULL,
    password_hash VARBINARY(32) NOT NULL,
    public_key TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sessions (
    token VARCHAR(64) PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    aes_key VARBINARY(32) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    INDEX idx_sessions_username (username),
    CONSTRAINT fk_sessions_username
        FOREIGN KEY (username) REFERENCES users(username)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS messages (
    id INT AUTO_INCREMENT PRIMARY KEY,
    sender_username VARCHAR(50) NOT NULL,
    receiver_username VARCHAR(50) NOT NULL,
    encrypted_message TEXT NOT NULL,
    encrypted_aes_key TEXT NOT NULL,
    message_iv VARBINARY(12) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_messages_sender (sender_username),
    INDEX idx_messages_receiver (receiver_username),
    CONSTRAINT fk_messages_sender
        FOREIGN KEY (sender_username) REFERENCES users(username)
        ON DELETE CASCADE,
    CONSTRAINT fk_messages_receiver
        FOREIGN KEY (receiver_username) REFERENCES users(username)
        ON DELETE CASCADE
);
