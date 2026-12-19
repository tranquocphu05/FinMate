-- Kiểm tra dữ liệu trong database

-- 1. Kiểm tra users
SELECT 'Users:' as info;
SELECT * FROM app_users;

-- 2. Kiểm tra financial accounts  
SELECT 'Financial Accounts:' as info;
SELECT * FROM financial_accounts;

-- 3. Kiểm tra transactions
SELECT 'Transactions:' as info;
SELECT * FROM transaction_records;

-- 4. Kiểm tra budgets
SELECT 'Budgets:' as info;
SELECT * FROM budgets;

-- 5. Tổng số dư
SELECT 'Total Balance:' as info;
SELECT SUM(balance) as total_balance FROM financial_accounts;
