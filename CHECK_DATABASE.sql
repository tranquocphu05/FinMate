-- Kiểm tra database FinMate

-- 1. Kiểm tra users
SELECT 'USERS:' as info;
SELECT id, zalo_id, name, created_at FROM app_users;

-- 2. Kiểm tra accounts
SELECT 'ACCOUNTS:' as info;
SELECT id, user_id, name, balance FROM financial_accounts;

-- 3. Kiểm tra transactions
SELECT 'TRANSACTIONS:' as info;
SELECT COUNT(*) as total_transactions FROM transaction_records;

-- 4. Tổng số dư
SELECT 'TOTAL BALANCE:' as info, SUM(balance) as total FROM financial_accounts;

-- 5. Nếu không có data, chạy các lệnh sau để insert:

-- Insert hoặc update account với số dư 10 triệu
DO $$
DECLARE
    v_user_id BIGINT;
    v_account_id BIGINT;
BEGIN
    -- Lấy user ID đầu tiên
    SELECT id INTO v_user_id FROM app_users ORDER BY id LIMIT 1;
    
    IF v_user_id IS NOT NULL THEN
        -- Kiểm tra xem đã có account chưa
        SELECT id INTO v_account_id FROM financial_accounts WHERE user_id = v_user_id LIMIT 1;
        
        IF v_account_id IS NOT NULL THEN
            -- Update account hiện có
            UPDATE financial_accounts 
            SET balance = 10000000, 
                updated_at = CURRENT_TIMESTAMP
            WHERE id = v_account_id;
            
            RAISE NOTICE 'Updated account ID % with balance 10000000', v_account_id;
        ELSE
            -- Tạo account mới
            INSERT INTO financial_accounts (user_id, name, balance, created_at, updated_at)
            VALUES (v_user_id, 'Ví chính', 10000000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
            
            RAISE NOTICE 'Created new account for user %', v_user_id;
        END IF;
    ELSE
        RAISE NOTICE 'No user found in database!';
    END IF;
END $$;

-- 6. Kiểm tra lại sau khi insert
SELECT 'AFTER INSERT:' as info;
SELECT * FROM financial_accounts;
