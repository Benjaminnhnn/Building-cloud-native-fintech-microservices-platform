INSERT INTO notification_templates (name, type, subject, body, description) VALUES
('WELCOME_EMAIL', 'EMAIL', 'Welcome to Fintech Platform', 'Hello {{name}},\nWelcome to our platform!', 'Welcome email template'),
('TRANSACTION_COMPLETED', 'PUSH', 'Transaction Completed', 'Your transaction of {{amount}} {{currency}} has been completed.', 'Transaction success push notification'),
('PAYMENT_RECEIPT', 'EMAIL', 'Payment Receipt', 'Your payment of {{amount}} is successful. Txn ID: {{transactionId}}', 'Payment receipt email'),
('PASSWORD_RESET', 'EMAIL', 'Password Reset Request', 'Click here to reset your password: {{resetLink}}', 'Password reset email'),
('ACCOUNT_FROZEN', 'SMS', NULL, 'Your account has been temporarily frozen. Please contact support.', 'Account frozen SMS alert');
