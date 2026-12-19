-- Script để thêm dữ liệu test vào database FinMate

-- 1. Kiểm tra user hiện tại
SELECT * FROM app_users;

-- 2. Update số dư cho account hiện có (nếu có)
UPDATE financial_accounts 
SET balance = 10000000 
WHERE user_id = (SELECT id FROM app_users ORDER BY id LIMIT 1);

-- 3. Hoặc insert account mới nếu chưa có
INSERT INTO financial_accounts (user_id, name, balance, created_at, updated_at)
SELECT 
    u.id,
    'Ví tiền mặt',
    10000000,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM app_users u
WHERE NOT EXISTS (
    SELECT 1 FROM financial_accounts WHERE user_id = u.id
)
LIMIT 1;

-- 4. Thêm transaction test
INSERT INTO transaction_records (user_id, account_id, type, title, category, amount, occurred_at, created_at, updated_at)
SELECT 
    u.id,
    fa.id,
    'INCOME',
    'Lương tháng 12',
    'Thu nhập',
    15000000,
    CURRENT_DATE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM app_users u
CROSS JOIN financial_accounts fa
WHERE fa.user_id = u.id
LIMIT 1;

-- 5. Kiểm tra kết quả
SELECT 'Users' as table_name, COUNT(*) as count FROM app_users
UNION ALL
SELECT 'Accounts', COUNT(*) FROM financial_accounts
UNION ALL
SELECT 'Transactions', COUNT(*) FROM transaction_records;

SELECT 'Total Balance: ' || SUM(balance) FROM financial_accounts;
