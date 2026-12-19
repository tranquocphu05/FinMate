# 🔧 FIX: Dashboard hiển thị 0₫

## ✅ Giải pháp tự động (Dễ nhất!)

### Bước 1: Rebuild & Run app

**Trong IntelliJ IDEA:**

1. **Build** menu → **Rebuild Project** (hoặc Ctrl+Shift+F9)
2. Đợi build xong
3. **Run app** (Shift+F10)
4. Đợi đến khi thấy log: `Started FinMateApplication`

### Bước 2: Tạo dữ liệu mẫu tự động

**Mở browser và vào:**

```
http://localhost:8081/seed.html
```

**Click nút "Tạo dữ liệu mẫu"**

Endpoint sẽ tự động:
- ✅ Tạo tài khoản "Ví chính" với số dư 10,000,000 ₫
- ✅ Tạo 2 giao dịch mẫu (thu nhập + chi tiêu)
- ✅ Hiển thị kết quả chi tiết

### Bước 3: Xem dashboard

**Click link "Quay về Dashboard"** hoặc vào:

```
http://localhost:8081/dashboard
```

Dashboard sẽ hiển thị:
- 💰 Tổng số dư: **10,000,000 ₫**
- 📈 Thu nhập tháng này: **15,000,000 ₫**
- 📉 Chi tiêu tháng này: **5,000,000 ₫**
- 💎 Số tiền tiết kiệm: **10,000,000 ₫**

---

## 🔍 Giải pháp thủ công (Nếu tự động không work)

### Cách 1: Thêm dữ liệu qua Dashboard UI

1. Vào dashboard: `http://localhost:8081/dashboard`
2. Click nút **"+ Thêm ví mới"**
3. Nhập:
   - Tên: `Ví chính`
   - Số dư: `10000000`
4. Click **"Lưu số dư"**

### Cách 2: Thêm dữ liệu qua SQL (pgAdmin)

**Mở pgAdmin → Query Tool → Chạy:**

```sql
-- Thêm hoặc update số dư cho account
UPDATE financial_accounts 
SET balance = 10000000, updated_at = CURRENT_TIMESTAMP
WHERE user_id = (SELECT id FROM app_users ORDER BY id LIMIT 1);

-- Nếu chưa có account, tạo mới
INSERT INTO financial_accounts (user_id, name, balance, created_at, updated_at)
SELECT id, 'Ví chính', 10000000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM app_users
WHERE NOT EXISTS (SELECT 1 FROM financial_accounts WHERE user_id = app_users.id)
LIMIT 1;

-- Kiểm tra kết quả
SELECT * FROM financial_accounts;
SELECT SUM(balance) as total_balance FROM financial_accounts;
```

---

## 🚨 Debug nếu vẫn lỗi

### 1. Kiểm tra API trả về gì

**Mở browser:**
```
http://localhost:8081/api/dashboard
```

**Nếu thấy:**
```json
{
  "totalBalance": 0,
  "accounts": []
}
```
→ Database trống, dùng `/seed.html` để tạo data

**Nếu thấy:**
```json
{
  "error": "..."
}
```
→ Check IntelliJ console log để xem exception

### 2. Kiểm tra IntelliJ Console

**Tìm các dòng log:**
```
🔍 getDashboardData called for user: ...
💰 Found X accounts
💵 Total balance: ...
✅ getDashboardData completed successfully
```

**Nếu có lỗi:**
```
❌ Error in getDashboardData: ...
```
→ Copy full stack trace và báo dev

### 3. Kiểm tra Browser Console

**Nhấn F12 → Console tab**

**Xem có lỗi:**
- `Failed to fetch` → Backend không chạy
- `500 Internal Server Error` → Check IntelliJ log
- `401 Unauthorized` → User chưa login

---

## 📋 Tóm tắt các endpoints mới

| Endpoint | Method | Mô tả |
|----------|--------|-------|
| `/seed.html` | GET | Trang web tạo dữ liệu mẫu |
| `/api/seed-data` | GET | API tự động seed data |
| `/api/debug/database-stats` | GET | Xem stats database |
| `/api/dashboard` | GET | Lấy dữ liệu dashboard |

---

## ✅ Kết quả mong đợi

Sau khi làm theo hướng dẫn, dashboard sẽ hiển thị:

```
╔════════════════════════════════════════╗
║  TỔNG SỐ DƯ: 10,000,000 ₫            ║
║  THU NHẬP THÁNG NÀY: 15,000,000 ₫    ║
║  CHI TIÊU THÁNG NÀY: 5,000,000 ₫     ║
║  SỐ TIỀN TIẾT KIỆM: 10,000,000 ₫     ║
╚════════════════════════════════════════╝
```

🎉 **Dashboard hoạt động hoàn hảo!**
