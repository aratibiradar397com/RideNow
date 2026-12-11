CREATE TABLE roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(32) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_roles_code UNIQUE (code)
) ENGINE=InnoDB;

INSERT INTO roles (code) VALUES ('CUSTOMER'), ('ADMIN');

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone_number VARCHAR(32) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    account_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_phone UNIQUE (phone_number),
    CONSTRAINT ck_users_account_status CHECK (account_status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED')),
    INDEX ix_users_account_status (account_status)
) ENGINE=InnoDB;

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
) ENGINE=InnoDB;

CREATE TABLE branches (
    id BIGINT NOT NULL AUTO_INCREMENT,
    branch_code VARCHAR(32) NOT NULL,
    name VARCHAR(120) NOT NULL,
    city VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_branches_code UNIQUE (branch_code),
    INDEX ix_branches_city_active (city, active)
) ENGINE=InnoDB;

INSERT INTO branches (branch_code, name, city, address)
VALUES
    ('BLR-CENTRAL', 'Bengaluru Central', 'Bengaluru', 'Sample branch address, update before operation'),
    ('MYS-CENTRAL', 'Mysuru Central', 'Mysuru', 'Sample branch address, update before operation'),
    ('VJP-CENTRAL', 'Vijayapura Central', 'Vijayapura', 'Sample branch address, update before operation'),
    ('HBL-CENTRAL', 'Hubballi Central', 'Hubballi', 'Sample branch address, update before operation');

CREATE TABLE vehicle_categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(32) NOT NULL,
    display_name VARCHAR(80) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_vehicle_categories_code UNIQUE (code)
) ENGINE=InnoDB;

INSERT INTO vehicle_categories (code, display_name)
VALUES ('BIKE', 'Bike'), ('SCOOTER', 'Scooter');

CREATE TABLE vehicles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    vehicle_code VARCHAR(64) NOT NULL,
    vehicle_name VARCHAR(160) NOT NULL,
    brand VARCHAR(100) NOT NULL,
    model VARCHAR(120) NOT NULL,
    category_id BIGINT NOT NULL,
    fuel_type VARCHAR(16) NOT NULL,
    registration_number VARCHAR(32) NOT NULL,
    description TEXT NOT NULL,
    price_per_hour DECIMAL(10,2) NOT NULL,
    daily_rental_cap DECIMAL(10,2) NOT NULL,
    deposit_amount DECIMAL(10,2) NOT NULL,
    branch_id BIGINT NOT NULL,
    availability_status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_vehicles_code UNIQUE (vehicle_code),
    CONSTRAINT uq_vehicles_registration UNIQUE (registration_number),
    CONSTRAINT fk_vehicles_category FOREIGN KEY (category_id) REFERENCES vehicle_categories (id),
    CONSTRAINT fk_vehicles_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT ck_vehicles_fuel_type CHECK (fuel_type IN ('PETROL', 'ELECTRIC')),
    CONSTRAINT ck_vehicles_availability CHECK (availability_status IN ('AVAILABLE', 'RENTED', 'MAINTENANCE')),
    CONSTRAINT ck_vehicles_price CHECK (price_per_hour > 0 AND daily_rental_cap > 0 AND deposit_amount >= 0),
    INDEX ix_vehicles_search (active, branch_id, category_id, fuel_type, availability_status)
) ENGINE=InnoDB;

CREATE TABLE vehicle_images (
    id BIGINT NOT NULL AUTO_INCREMENT,
    vehicle_id BIGINT NOT NULL,
    image_url VARCHAR(2048) NOT NULL,
    alt_text VARCHAR(255) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_vehicle_images_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    INDEX ix_vehicle_images_order (vehicle_id, sort_order)
) ENGINE=InnoDB;

CREATE TABLE vehicle_specifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    vehicle_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    spec_value VARCHAR(255) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT fk_vehicle_specifications_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    INDEX ix_vehicle_specifications_order (vehicle_id, sort_order)
) ENGINE=InnoDB;

CREATE TABLE bookings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_number VARCHAR(40) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    pickup_branch_id BIGINT NOT NULL,
    return_branch_id BIGINT NOT NULL,
    pickup_at DATETIME(6) NOT NULL,
    return_at DATETIME(6) NOT NULL,
    rental_duration_hours DECIMAL(10,4) NOT NULL,
    started_hours INT NOT NULL,
    rental_amount DECIMAL(10,2) NOT NULL,
    deposit_amount DECIMAL(10,2) NOT NULL,
    payment_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    booking_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    hold_expires_at DATETIME(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_bookings_number UNIQUE (booking_number),
    CONSTRAINT uq_bookings_idempotency UNIQUE (idempotency_key),
    CONSTRAINT fk_bookings_customer FOREIGN KEY (customer_id) REFERENCES users (id),
    CONSTRAINT fk_bookings_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT fk_bookings_pickup_branch FOREIGN KEY (pickup_branch_id) REFERENCES branches (id),
    CONSTRAINT fk_bookings_return_branch FOREIGN KEY (return_branch_id) REFERENCES branches (id),
    CONSTRAINT ck_bookings_period CHECK (return_at > pickup_at AND started_hours > 0),
    CONSTRAINT ck_bookings_amount CHECK (rental_amount >= 0 AND deposit_amount >= 0),
    CONSTRAINT ck_bookings_payment_status CHECK (payment_status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED')),
    CONSTRAINT ck_bookings_status CHECK (booking_status IN ('PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED', 'PENDING_PAYMENT')),
    INDEX ix_bookings_vehicle_period (vehicle_id, booking_status, pickup_at, return_at),
    INDEX ix_bookings_customer_created (customer_id, created_at),
    INDEX ix_bookings_status_created (booking_status, created_at)
) ENGINE=InnoDB;

CREATE TABLE payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    provider VARCHAR(32) NOT NULL,
    provider_payment_id VARCHAR(128) NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    payment_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_payments_idempotency UNIQUE (idempotency_key),
    CONSTRAINT uq_payments_provider_id UNIQUE (provider, provider_payment_id),
    CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT ck_payments_amount CHECK (amount >= 0),
    CONSTRAINT ck_payments_status CHECK (payment_status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED')),
    INDEX ix_payments_booking (booking_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE deposits (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    provider VARCHAR(32) NOT NULL,
    provider_authorization_id VARCHAR(128) NULL,
    amount DECIMAL(10,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    deposit_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    authorized_at DATETIME(6) NULL,
    released_at DATETIME(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_deposits_booking UNIQUE (booking_id),
    CONSTRAINT uq_deposits_provider_authorization UNIQUE (provider, provider_authorization_id),
    CONSTRAINT fk_deposits_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT ck_deposits_amount CHECK (amount >= 0),
    CONSTRAINT ck_deposits_status CHECK (deposit_status IN ('PENDING', 'AUTHORIZED', 'FAILED', 'RELEASED', 'CAPTURED')),
    INDEX ix_deposits_status (deposit_status, created_at)
) ENGINE=InnoDB;

CREATE TABLE booking_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    changed_by_user_id BIGINT NULL,
    old_status VARCHAR(24) NULL,
    new_status VARCHAR(24) NOT NULL,
    note VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_booking_history_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT fk_booking_history_user FOREIGN KEY (changed_by_user_id) REFERENCES users (id),
    INDEX ix_booking_history_booking (booking_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE revoked_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    token_id VARCHAR(64) NOT NULL,
    user_id BIGINT NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_revoked_tokens_token_id UNIQUE (token_id),
    CONSTRAINT fk_revoked_tokens_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX ix_revoked_tokens_expiry (expires_at)
) ENGINE=InnoDB;
