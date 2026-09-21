-- Insert Roles
INSERT INTO roles (name, description) VALUES ('ROLE_USER', 'Standard User');
INSERT INTO roles (name, description) VALUES ('ROLE_ADMIN', 'Administrator');
INSERT INTO roles (name, description) VALUES ('ROLE_MANAGER', 'Manager');

-- Insert Permissions
INSERT INTO permissions (name, description) VALUES ('USER_READ', 'Read users');
INSERT INTO permissions (name, description) VALUES ('USER_WRITE', 'Write users');
INSERT INTO permissions (name, description) VALUES ('USER_DELETE', 'Delete users');
INSERT INTO permissions (name, description) VALUES ('ACCOUNT_READ', 'Read accounts');
INSERT INTO permissions (name, description) VALUES ('ACCOUNT_WRITE', 'Write accounts');
INSERT INTO permissions (name, description) VALUES ('TRANSACTION_READ', 'Read transactions');
INSERT INTO permissions (name, description) VALUES ('TRANSACTION_WRITE', 'Write transactions');
INSERT INTO permissions (name, description) VALUES ('ADMIN_ACCESS', 'Admin access');

-- Assign permissions to roles
-- Admin gets all
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'ROLE_ADMIN';

-- User gets basic read
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'ROLE_USER' AND p.name IN ('USER_READ', 'ACCOUNT_READ', 'TRANSACTION_READ');
