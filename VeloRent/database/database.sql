CREATE DATABASE IF NOT EXISTS velorent CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE velorent;

CREATE TABLE IF NOT EXISTS users (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(190) NOT NULL UNIQUE,
    address VARCHAR(255) NULL,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role ENUM('admin','inspector','user') NOT NULL DEFAULT 'user',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS vehicles (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    plate VARCHAR(20) NOT NULL UNIQUE,
    type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'Available',
    seat_capacity INT NOT NULL DEFAULT 5,
    image_path VARCHAR(255),
    model_path VARCHAR(255),
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rentals (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_name VARCHAR(120) NOT NULL,
    vehicle_id INT NOT NULL,
    rental_date DATE NOT NULL,
    return_date DATE NOT NULL,
    status ENUM('Ongoing','Returned','Overdue') NOT NULL DEFAULT 'Ongoing',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    returned_at TIMESTAMP NULL DEFAULT NULL,
    INDEX idx_rentals_status_date (status, return_date),
    CONSTRAINT fk_rentals_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS rental_requests (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id INT UNSIGNED NOT NULL,
    customer_name VARCHAR(120) NOT NULL,
    vehicle_id INT NOT NULL,
    rental_date DATE NOT NULL,
    return_date DATE NOT NULL,
    status ENUM('Pending','Approved','Declined') NOT NULL DEFAULT 'Pending',
    daily_rate DECIMAL(10,2) NULL,
    total_amount DECIMAL(10,2) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP NULL DEFAULT NULL,
    INDEX idx_rental_request_status (status, created_at),
    CONSTRAINT fk_request_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_request_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS vehicle_reports (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id INT UNSIGNED NOT NULL,
    vehicle_id INT NOT NULL,
    description TEXT NOT NULL,
    status ENUM('Open','In Progress','Resolved') NOT NULL DEFAULT 'Open',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_vehicle_reports_status (status, created_at),
    CONSTRAINT fk_vehicle_report_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_vehicle_report_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE RESTRICT
);

-- Seed credentials (change after first login):
-- admin / Admin@12345
-- inspector / Inspect@12345
-- Hash format: PBKDF2-HMAC-SHA256, 210000 iterations, 16-byte salt, 256-bit output.
INSERT INTO users (name, email, username, password, role) VALUES
('VeloRent Administrator', 'admin@velorent.local', 'admin', 'pbkdf2$210000$YWJjZGVmZ2hpamtsbW5vcA$W1HxFdawdLMyvxG+zj6c32PPckBrTu4x77FWv3GjUq4', 'admin'),
('VeloRent Inspector', 'inspector@velorent.local', 'inspector', 'pbkdf2$210000$cXdlcnR5dWlvcGFzZGZnaA$EG3CW6UQCmgwlwlF7gqiRFwJC+PMAM1Y8WPX2bB1L+M', 'inspector')
ON DUPLICATE KEY UPDATE name=VALUES(name);
