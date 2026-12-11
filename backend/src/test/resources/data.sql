INSERT INTO roles (code) VALUES ('CUSTOMER'), ('ADMIN');
INSERT INTO vehicle_categories (code, display_name) VALUES ('BIKE', 'Bike'), ('SCOOTER', 'Scooter');
INSERT INTO branches (branch_code, name, city, address, active, created_at) VALUES
  ('BLR-CENTRAL', 'Bengaluru Central', 'Bengaluru', 'Test address', TRUE, CURRENT_TIMESTAMP),
  ('MYS-CENTRAL', 'Mysuru Central', 'Mysuru', 'Test address', TRUE, CURRENT_TIMESTAMP);
