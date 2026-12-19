package com.finmate.FinMate.service;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.Budget;
import com.finmate.FinMate.entity.FamilyGroup;
import com.finmate.FinMate.entity.FinancialAccount;
import com.finmate.FinMate.entity.TransactionRecord;
import com.finmate.FinMate.repository.AppUserRepository;
import com.finmate.FinMate.repository.BudgetRepository;
import com.finmate.FinMate.repository.FinancialAccountRepository;
import com.finmate.FinMate.repository.TransactionRecordRepository;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final AppUserRepository userRepo;
    private final FinancialAccountRepository accountRepo;
    private final TransactionRecordRepository txRepo;
    private final BudgetRepository budgetRepo;
    private final FamilyService familyService;

    private static final Map<String, String> CATEGORY_COLORS = Map.of(
        "Ăn uống", "#ef4444",
        "Nhà ở", "#4f46e5",
        "Di chuyển", "#f59e0b",
        "Giải trí", "#10b981",
        "Mua sắm", "#8b5cf6",
        "Sức khỏe", "#06b6d4",
        "Giáo dục", "#ec4899",
        "Tiết kiệm", "#0d9488",
        "Khác", "#64748b"
    );

    private static final Map<String, String> CATEGORY_ICONS = Map.of(
        "Ăn uống", "utensils",
        "Nhà ở", "home",
        "Di chuyển", "car",
        "Giải trí", "film",
        "Mua sắm", "shopping-bag",
        "Sức khỏe", "heart-pulse",
        "Giáo dục", "graduation-cap",
        "Tiết kiệm", "piggy-bank",
        "Thu nhập", "banknote",
        "Khác", "receipt"
    );

    public DashboardService(AppUserRepository userRepo,
                            FinancialAccountRepository accountRepo,
                            TransactionRecordRepository txRepo,
                            BudgetRepository budgetRepo,
                            FamilyService familyService) {
        this.userRepo = userRepo;
        this.accountRepo = accountRepo;
        this.txRepo = txRepo;
        this.budgetRepo = budgetRepo;
        this.familyService = familyService;
    }

    @Transactional
    public AppUser getOrCreateUser(OAuth2User principal) {
        Map<String, Object> attrs = principal.getAttributes();
        String zaloId = Objects.toString(attrs.get("id"), "");
        String name = attrs.get("name") != null
                ? Objects.toString(attrs.get("name"))
                : "Zalo User";
        String avatar = attrs.get("avatar") != null
                ? Objects.toString(attrs.get("avatar"))
                : null;

        AppUser user = userRepo.findByZaloId(zaloId).orElseGet(() -> {
            AppUser created = userRepo.save(new AppUser(zaloId, name, avatar));
            accountRepo.save(new FinancialAccount(created, "Ví chính", 0L));
            return created;
        });

        boolean changed = false;
        if (!Objects.equals(user.getName(), name)) {
            user.setName(name);
            changed = true;
        }
        if (!Objects.equals(user.getAvatar(), avatar)) {
            user.setAvatar(avatar);
            changed = true;
        }
        if (changed) {
            user = userRepo.save(user);
        }

        if (accountRepo.findByUser(user).isEmpty()) {
            accountRepo.save(new FinancialAccount(user, "Ví chính", 0L));
        }

        return user;
    }

    @Transactional
    public Map<String, Object> getDashboardData(AppUser user, String period, String monthStr) {
        return getDashboardData(user, period, monthStr, "personal");
    }

    @Transactional
    public Map<String, Object> getDashboardData(AppUser user, String period, String monthStr, String scope) {
        try {
            System.out.println("🔍 getDashboardData called for user: " + user.getName() + " (ID: " + user.getId() + "), scope=" + scope);

            Optional<FamilyGroup> familyOpt = familyService.resolveFamilyForUser(user);
            boolean isFamilyScope = "family".equalsIgnoreCase(scope) && familyOpt.isPresent();
            List<AppUser> targetUsers = isFamilyScope
                    ? familyService.getActiveFamilyUsers(familyOpt.get())
                    : List.of(user);

            LocalDate today = LocalDate.now();
            YearMonth selectedYm;
            try {
                selectedYm = (monthStr != null && !monthStr.isBlank()) ? YearMonth.parse(monthStr) : YearMonth.from(today);
            } catch (Exception e) {
                selectedYm = YearMonth.from(today);
            }

            LocalDate periodStart;
            LocalDate periodEnd;

            if ("year".equalsIgnoreCase(period)) {
                periodStart = LocalDate.of(selectedYm.getYear(), 1, 1);
                periodEnd = LocalDate.of(selectedYm.getYear(), 12, 31);
            } else if ("quarter".equalsIgnoreCase(period)) {
                int firstMonthOfQuarter = ((selectedYm.getMonthValue() - 1) / 3) * 3 + 1;
                periodStart = LocalDate.of(selectedYm.getYear(), firstMonthOfQuarter, 1);
                periodEnd = periodStart.plusMonths(3).minusDays(1);
            } else {
                periodStart = selectedYm.atDay(1);
                periodEnd = selectedYm.atEndOfMonth();
            }

            System.out.println("📅 Period: " + periodStart + " to " + periodEnd);

            List<FinancialAccount> accounts = new ArrayList<>();
            List<TransactionRecord> periodTxs = new ArrayList<>();
            List<TransactionRecord> allRecentTxs = new ArrayList<>();
            List<Budget> rawBudgets = new ArrayList<>();
            for (AppUser target : targetUsers) {
                accounts.addAll(accountRepo.findByUserOrderByIdAsc(target));
                periodTxs.addAll(txRepo.findByUserAndOccurredAtBetween(target, periodStart, periodEnd));
                allRecentTxs.addAll(txRepo.findByUserOrderByOccurredAtDescIdDesc(target));
                rawBudgets.addAll(budgetRepo.findByUser(target));
            }
            System.out.println("💰 Found " + accounts.size() + " accounts across " + targetUsers.size() + " user(s)");

            long totalBalance = accounts.stream().mapToLong(FinancialAccount::getBalance).sum();
            System.out.println("💵 Total balance: " + totalBalance);

        long totalIncome = periodTxs.stream()
                .filter(t -> t.getType() == TransactionRecord.Type.INCOME)
                .mapToLong(TransactionRecord::getAmount)
                .sum();
        long totalExpense = periodTxs.stream()
                .filter(t -> t.getType() == TransactionRecord.Type.EXPENSE)
                .mapToLong(TransactionRecord::getAmount)
                .sum();
        long totalSaving = totalIncome - totalExpense;
        double savingRate = totalIncome > 0 ? Math.round((totalSaving * 1000.0) / totalIncome) / 10.0 : 0.0;

        // 6 months chart (anchored at selected month)
        List<String> monthLabels = new ArrayList<>();
        List<Long> monthIncome = new ArrayList<>();
        List<Long> monthExpense = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = selectedYm.minusMonths(i);
            monthLabels.add("Th" + ym.getMonthValue() + "/" + (ym.getYear() % 100));
            long inc = allRecentTxs.stream()
                    .filter(t -> YearMonth.from(t.getOccurredAt()).equals(ym) && t.getType() == TransactionRecord.Type.INCOME)
                    .mapToLong(TransactionRecord::getAmount).sum();
            long exp = allRecentTxs.stream()
                    .filter(t -> YearMonth.from(t.getOccurredAt()).equals(ym) && t.getType() == TransactionRecord.Type.EXPENSE)
                    .mapToLong(TransactionRecord::getAmount).sum();
            monthIncome.add(inc);
            monthExpense.add(exp);
        }

        // 6 years chart
        int anchorYear = Math.max(today.getYear(), selectedYm.getYear());
        List<String> yearLabels = new ArrayList<>();
        List<Long> yearIncome = new ArrayList<>();
        List<Long> yearExpense = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            int y = anchorYear - i;
            yearLabels.add(String.valueOf(y));
            long inc = allRecentTxs.stream()
                    .filter(t -> t.getOccurredAt().getYear() == y && t.getType() == TransactionRecord.Type.INCOME)
                    .mapToLong(TransactionRecord::getAmount).sum();
            long exp = allRecentTxs.stream()
                    .filter(t -> t.getOccurredAt().getYear() == y && t.getType() == TransactionRecord.Type.EXPENSE)
                    .mapToLong(TransactionRecord::getAmount).sum();
            yearIncome.add(inc);
            yearExpense.add(exp);
        }

        // Category breakdown (selected month expenses)
        LocalDate monthStart = selectedYm.atDay(1);
        LocalDate monthEnd = selectedYm.atEndOfMonth();
        List<TransactionRecord> monthExpenses = allRecentTxs.stream()
                .filter(t -> !t.getOccurredAt().isBefore(monthStart)
                        && !t.getOccurredAt().isAfter(monthEnd)
                        && t.getType() == TransactionRecord.Type.EXPENSE)
                .toList();

        long monthExpenseTotal = monthExpenses.stream().mapToLong(TransactionRecord::getAmount).sum();
        Map<String, Long> expenseByCategory = monthExpenses.stream()
                .collect(Collectors.groupingBy(TransactionRecord::getCategory, Collectors.summingLong(TransactionRecord::getAmount)));

        List<Map<String, Object>> categoryBreakdown = expenseByCategory.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", e.getKey());
                    item.put("amount", e.getValue());
                    item.put("color", CATEGORY_COLORS.getOrDefault(e.getKey(), "#64748b"));
                    int pct = monthExpenseTotal > 0 ? (int) Math.round((e.getValue() * 100.0) / monthExpenseTotal) : 0;
                    item.put("percent", pct);
                    return item;
                })
                .toList();

        // Budgets
        Map<String, Long> expenseCountByCategory = monthExpenses.stream()
                .collect(Collectors.groupingBy(TransactionRecord::getCategory, Collectors.counting()));
        List<Map<String, Object>> budgetList;
        if (isFamilyScope) {
            Map<String, Long> mergedLimits = new LinkedHashMap<>();
            Map<String, Long> firstIds = new LinkedHashMap<>();
            for (Budget b : rawBudgets) {
                mergedLimits.merge(b.getCategory(), b.getLimitAmount(), Long::sum);
                firstIds.putIfAbsent(b.getCategory(), b.getId());
            }
            budgetList = mergedLimits.entrySet().stream().map(e -> {
                String cat = e.getKey();
                long limit = e.getValue();
                long spent = expenseByCategory.getOrDefault(cat, 0L);
                long txCount = expenseCountByCategory.getOrDefault(cat, 0L);
                int pct = limit > 0 ? (int) Math.round((spent * 100.0) / limit) : 0;
                String status = pct >= 100 ? "EXCEEDED" : (pct >= 80 ? "WARNING" : "SAFE");
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", firstIds.get(cat));
                item.put("name", cat);
                item.put("spent", spent);
                item.put("limit", limit);
                item.put("remaining", limit - spent);
                item.put("percent", pct);
                item.put("txCount", txCount);
                item.put("status", status);
                item.put("color", CATEGORY_COLORS.getOrDefault(cat, "#64748b"));
                item.put("icon", CATEGORY_ICONS.getOrDefault(cat, "tag"));
                return item;
            }).toList();
        } else {
            budgetList = rawBudgets.stream().map(b -> {
                long spent = expenseByCategory.getOrDefault(b.getCategory(), 0L);
                long txCount = expenseCountByCategory.getOrDefault(b.getCategory(), 0L);
                long limit = b.getLimitAmount();
                int pct = limit > 0 ? (int) Math.round((spent * 100.0) / limit) : 0;
                String status = pct >= 100 ? "EXCEEDED" : (pct >= 80 ? "WARNING" : "SAFE");
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", b.getId());
                item.put("name", b.getCategory());
                item.put("spent", spent);
                item.put("limit", limit);
                item.put("remaining", limit - spent);
                item.put("percent", pct);
                item.put("txCount", txCount);
                item.put("status", status);
                item.put("color", CATEGORY_COLORS.getOrDefault(b.getCategory(), "#64748b"));
                item.put("icon", CATEGORY_ICONS.getOrDefault(b.getCategory(), "tag"));
                return item;
            }).toList();
        }

        // Transactions filtered by selected period (month by default)
        List<Map<String, Object>> recentList = periodTxs.stream()
                .sorted(Comparator.comparing(TransactionRecord::getOccurredAt).reversed()
                        .thenComparing(Comparator.comparing(TransactionRecord::getId).reversed()))
                .map(t -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", t.getId());
                    item.put("name", t.getTitle());
                    item.put("category", t.getCategory());
                    item.put("type", t.getType().name());
                    item.put("date", String.format("%02d/%02d/%d",
                            t.getOccurredAt().getDayOfMonth(),
                            t.getOccurredAt().getMonthValue(),
                            t.getOccurredAt().getYear()));
                    item.put("occurredAt", t.getOccurredAt().toString());
                    FinancialAccount txAccount = t.getAccount();
                    item.put("accountId", txAccount != null ? txAccount.getId() : null);
                    item.put("accountName", txAccount != null ? txAccount.getName() : "");
                    item.put("ownerName", t.getUser().getName());
                    item.put("isOwn", t.getUser().getId().equals(user.getId()));
                    long signedAmount = t.getType() == TransactionRecord.Type.INCOME ? t.getAmount() : -t.getAmount();
                    item.put("amount", signedAmount);
                    item.put("icon", CATEGORY_ICONS.getOrDefault(t.getCategory(),
                            t.getType() == TransactionRecord.Type.INCOME ? "banknote" : "receipt"));
                    return item;
                })
                .toList();

        // Accounts list
        List<Map<String, Object>> accountList = accounts.stream().map(a -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", a.getId());
            item.put("name", a.getName());
            item.put("balance", a.getBalance());
            item.put("ownerName", a.getUser().getName());
            item.put("isOwn", a.getUser().getId().equals(user.getId()));
            return item;
        }).toList();

        // Smart Insights generated from real user data
        List<Map<String, String>> insights = generateInsights(
                totalBalance, totalIncome, totalExpense, totalSaving, savingRate,
                categoryBreakdown, budgetList, allRecentTxs.size()
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", Map.of(
                "zaloId", user.getZaloId(),
                "name", user.getName(),
                "avatar", user.getAvatar() != null ? user.getAvatar() : ""
        ));
        result.put("scope", isFamilyScope ? "family" : "personal");
        result.put("family", familyService.getFamilyData(user));
        result.put("selectedMonth", selectedYm.toString());
        result.put("totalBalance", totalBalance);
        result.put("totalIncome", totalIncome);
        result.put("totalExpense", totalExpense);
        result.put("totalSaving", totalSaving);
        result.put("savingRate", savingRate);
        result.put("accounts", accountList);
        result.put("monthlyChart", Map.of(
                "labels", monthLabels,
                "income", monthIncome,
                "expense", monthExpense
        ));
        result.put("yearlyChart", Map.of(
                "labels", yearLabels,
                "income", yearIncome,
                "expense", yearExpense
        ));
        result.put("categories", categoryBreakdown);
        result.put("budgets", budgetList);
        result.put("transactions", recentList);
        result.put("insights", insights);
        
        System.out.println("✅ getDashboardData completed successfully");
        return result;
        
        } catch (Exception e) {
            System.err.println("❌ Error in getDashboardData: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to load dashboard data: " + e.getMessage(), e);
        }
    }

    private List<Map<String, String>> generateInsights(
            long totalBalance,
            long totalIncome,
            long totalExpense,
            long totalSaving,
            double savingRate,
            List<Map<String, Object>> categories,
            List<Map<String, Object>> budgets,
            int totalTxCount) {

        List<Map<String, String>> list = new ArrayList<>();

        if (totalTxCount == 0 && totalBalance == 0) {
            list.add(insight("sparkles", "Tài khoản mới sẵn sàng",
                    "Bạn chưa có giao dịch nào. Hãy cập nhật số dư tài khoản hoặc thêm giao dịch đầu tiên để FinMate bắt đầu phân tích.",
                    "info"));
            list.add(insight("target", "Thiết lập ngân sách tháng",
                    "Đặt hạn mức chi tiêu cho các nhóm như Ăn uống, Nhà ở, Di chuyển để theo dõi tiến độ tự động.",
                    "tip"));
            return list;
        }

        if (totalIncome > 0) {
            if (savingRate >= 20) {
                list.add(insight("shield-check", "Tỷ lệ tiết kiệm tích cực (" + savingRate + "%)",
                        "Bạn đã giữ lại được " + String.format("%,d ₫", totalSaving).replace(',', '.') + " trong kỳ này. Duy trì mức trên 20% rất tốt cho quỹ dự phòng.",
                        "success"));
            } else if (totalSaving >= 0) {
                list.add(insight("target", "Tỷ lệ tiết kiệm còn thấp (" + savingRate + "%)",
                        "Chi tiêu đang chiếm phần lớn thu nhập. Hãy thử đặt mục tiêu tiết kiệm tối thiểu 20% thu nhập.",
                        "warning"));
            } else {
                list.add(insight("alert-triangle", "Chi tiêu vượt thu nhập",
                        "Trong kỳ này bạn đang chi nhiều hơn thu " + String.format("%,d ₫", Math.abs(totalSaving)).replace(',', '.') + ". Cần rà soát lại các khoản chi lớn.",
                        "danger"));
            }
        }

        if (!categories.isEmpty()) {
            Map<String, Object> topCat = categories.get(0);
            list.add(insight("pie-chart", "Danh mục chi nhiều nhất: " + topCat.get("name"),
                    "Chiếm " + topCat.get("percent") + "% tổng chi tiêu tháng này (" +
                            String.format("%,d ₫", ((Number) topCat.get("amount")).longValue()).replace(',', '.') + ").",
                    "info"));
        }

        for (Map<String, Object> b : budgets) {
            long spent = ((Number) b.get("spent")).longValue();
            long limit = ((Number) b.get("limit")).longValue();
            if (limit > 0) {
                int pct = (int) Math.round((spent * 100.0) / limit);
                if (pct >= 100) {
                    list.add(insight("bell-ring", "Vượt ngân sách " + b.get("name") + " (" + pct + "%)",
                            "Bạn đã chi vượt hạn mức " + String.format("%,d ₫", limit).replace(',', '.') + " cho danh mục này.",
                            "danger"));
                } else if (pct >= 80) {
                    list.add(insight("alert-triangle", b.get("name") + " đã dùng " + pct + "% ngân sách",
                            "Hạn mức còn lại là " + String.format("%,d ₫", limit - spent).replace(',', '.') + ". Nên cân nhắc trước khi chi thêm.",
                            "warning"));
                }
            }
        }

        if (list.size() < 2) {
            list.add(insight("trending-up", "Số dư hiện tại: " + String.format("%,d ₫", totalBalance).replace(',', '.'),
                    "Dữ liệu đang được đồng bộ trực tiếp từ các tài khoản và giao dịch thực tế của bạn.",
                    "tip"));
        }

        return list;
    }

    private Map<String, String> insight(String icon, String title, String desc, String level) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("icon", icon);
        m.put("title", title);
        m.put("desc", desc);
        m.put("level", level);
        return m;
    }

    @Transactional
    public TransactionRecord addTransaction(AppUser user, String typeStr, String title, String category, long amount, LocalDate occurredAt, Long accountId) {
        TransactionRecord.Type type = parseType(typeStr);
        List<FinancialAccount> accounts = accountRepo.findByUser(user);
        FinancialAccount targetAccount = resolveAccount(accounts, accountId);

        if (targetAccount != null) {
            applyBalance(targetAccount, type, amount, false);
            accountRepo.save(targetAccount);
        }

        LocalDate date = occurredAt != null ? occurredAt : LocalDate.now();
        String cat = normalizeCategory(type, category);
        return txRepo.save(new TransactionRecord(user, targetAccount, type, title.trim(), cat, amount, date));
    }

    @Transactional
    public TransactionRecord updateTransaction(AppUser user, Long txId, String typeStr, String title, String category, long amount, LocalDate occurredAt, Long accountId) {
        TransactionRecord tx = txRepo.findById(txId)
                .filter(t -> t.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giao dịch"));

        TransactionRecord.Type newType = parseType(typeStr);
        List<FinancialAccount> accounts = accountRepo.findByUser(user);
        FinancialAccount oldAccount = tx.getAccount() != null ? tx.getAccount() : (accounts.isEmpty() ? null : accounts.get(0));
        FinancialAccount newAccount = accountId != null ? resolveAccount(accounts, accountId) : oldAccount;

        if (oldAccount != null) {
            applyBalance(oldAccount, tx.getType(), tx.getAmount(), true);
        }
        if (newAccount != null) {
            applyBalance(newAccount, newType, amount, false);
        }
        if (oldAccount != null) {
            accountRepo.save(oldAccount);
        }
        if (newAccount != null && (oldAccount == null || !newAccount.getId().equals(oldAccount.getId()))) {
            accountRepo.save(newAccount);
        }

        tx.setType(newType);
        tx.setTitle(title.trim());
        tx.setCategory(normalizeCategory(newType, category));
        tx.setAmount(amount);
        tx.setOccurredAt(occurredAt != null ? occurredAt : tx.getOccurredAt());
        tx.setAccount(newAccount);
        return txRepo.save(tx);
    }

    @Transactional
    public void deleteTransaction(AppUser user, Long txId) {
        TransactionRecord tx = txRepo.findById(txId)
                .filter(t -> t.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giao dịch"));

        List<FinancialAccount> accounts = accountRepo.findByUser(user);
        FinancialAccount targetAccount = tx.getAccount() != null
                ? tx.getAccount()
                : (accounts.isEmpty() ? null : accounts.get(0));
        if (targetAccount != null) {
            applyBalance(targetAccount, tx.getType(), tx.getAmount(), true);
            accountRepo.save(targetAccount);
        }
        txRepo.delete(tx);
    }

    private TransactionRecord.Type parseType(String typeStr) {
        return "INCOME".equalsIgnoreCase(typeStr)
                ? TransactionRecord.Type.INCOME
                : TransactionRecord.Type.EXPENSE;
    }

    private FinancialAccount resolveAccount(List<FinancialAccount> accounts, Long accountId) {
        if (accounts.isEmpty()) {
            return null;
        }
        if (accountId == null) {
            return accounts.get(0);
        }
        return accounts.stream()
                .filter(a -> a.getId().equals(accountId))
                .findFirst()
                .orElse(accounts.get(0));
    }

    private void applyBalance(FinancialAccount account, TransactionRecord.Type type, long amount, boolean reverse) {
        long delta = (type == TransactionRecord.Type.INCOME) ? amount : -amount;
        if (reverse) {
            delta = -delta;
        }
        account.setBalance(account.getBalance() + delta);
    }

    private String normalizeCategory(TransactionRecord.Type type, String category) {
        if (category == null || category.isBlank()) {
            return type == TransactionRecord.Type.INCOME ? "Thu nhập" : "Khác";
        }
        return category.trim();
    }

    @Transactional
    public FinancialAccount upsertAccount(AppUser user, Long id, String name, long balance) {
        System.out.println("🔄 upsertAccount called - User: " + user.getName() + ", ID: " + id + ", Name: " + name + ", Balance: " + balance);
        
        FinancialAccount savedAccount;
        if (id != null) {
            Optional<FinancialAccount> existing = accountRepo.findById(id)
                    .filter(a -> a.getUser().getId().equals(user.getId()));
            if (existing.isPresent()) {
                FinancialAccount acc = existing.get();
                System.out.println("📝 Updating existing account ID: " + acc.getId());
                acc.setName(name.trim());
                acc.setBalance(balance);
                savedAccount = accountRepo.save(acc);
                System.out.println("✅ Account updated in database - ID: " + savedAccount.getId() + ", Balance: " + savedAccount.getBalance());
                return savedAccount;
            }
        }
        
        System.out.println("➕ Creating new account");
        savedAccount = accountRepo.save(new FinancialAccount(user, name.trim(), balance));
        System.out.println("✅ New account created in database - ID: " + savedAccount.getId() + ", Balance: " + savedAccount.getBalance());
        
        // Verify the save by reading back from database
        accountRepo.findById(savedAccount.getId()).ifPresentOrElse(
            verified -> System.out.println("✔️ VERIFIED: Account exists in database with balance: " + verified.getBalance()),
            () -> System.err.println("❌ ERROR: Account not found after save!")
        );
        
        return savedAccount;
    }

    @Transactional
    public void deleteAccount(AppUser user, Long id) {
        List<FinancialAccount> accounts = accountRepo.findByUser(user);
        if (accounts.size() <= 1) {
            throw new IllegalArgumentException("Phải giữ lại ít nhất 1 tài khoản");
        }
        FinancialAccount acc = accounts.stream()
                .filter(a -> a.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản"));
        txRepo.clearAccountReference(acc);
        accountRepo.delete(acc);
    }

    @Transactional
    public Budget upsertBudget(AppUser user, String category, long limitAmount) {
        String cat = category.trim();
        if (cat.isBlank() || limitAmount <= 0) {
            throw new IllegalArgumentException("Danh mục và hạn mức phải hợp lệ");
        }
        Budget budget = budgetRepo.findByUserAndCategory(user, cat)
                .orElseGet(() -> new Budget(user, cat, limitAmount));
        budget.setLimitAmount(limitAmount);
        return budgetRepo.save(budget);
    }

    @Transactional
    public Budget updateBudget(AppUser user, Long budgetId, String category, long limitAmount) {
        Budget budget = budgetRepo.findById(budgetId)
                .filter(b -> b.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy ngân sách"));

        String cat = category.trim();
        if (cat.isBlank() || limitAmount <= 0) {
            throw new IllegalArgumentException("Danh mục và hạn mức phải hợp lệ");
        }

        Optional<Budget> duplicate = budgetRepo.findByUserAndCategory(user, cat)
                .filter(b -> !b.getId().equals(budgetId));
        if (duplicate.isPresent()) {
            Budget existing = duplicate.get();
            existing.setLimitAmount(limitAmount);
            budgetRepo.delete(budget);
            return budgetRepo.save(existing);
        }

        budget.setCategory(cat);
        budget.setLimitAmount(limitAmount);
        return budgetRepo.save(budget);
    }

    @Transactional
    public void deleteBudget(AppUser user, Long budgetId) {
        Budget budget = budgetRepo.findById(budgetId)
                .filter(b -> b.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy ngân sách"));
        budgetRepo.delete(budget);
    }
}
