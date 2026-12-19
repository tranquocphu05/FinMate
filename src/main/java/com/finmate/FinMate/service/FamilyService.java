package com.finmate.FinMate.service;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.FamilyGroup;
import com.finmate.FinMate.entity.FamilyMember;
import com.finmate.FinMate.entity.FinancialAccount;
import com.finmate.FinMate.entity.TransactionRecord;
import com.finmate.FinMate.repository.AppUserRepository;
import com.finmate.FinMate.repository.FamilyGroupRepository;
import com.finmate.FinMate.repository.FamilyMemberRepository;
import com.finmate.FinMate.repository.FinancialAccountRepository;
import com.finmate.FinMate.repository.TransactionRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class FamilyService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final FamilyGroupRepository familyRepo;
    private final FamilyMemberRepository memberRepo;
    private final AppUserRepository userRepo;
    private final FinancialAccountRepository accountRepo;
    private final TransactionRecordRepository txRepo;

    public FamilyService(FamilyGroupRepository familyRepo,
                         FamilyMemberRepository memberRepo,
                         AppUserRepository userRepo,
                         FinancialAccountRepository accountRepo,
                         TransactionRecordRepository txRepo) {
        this.familyRepo = familyRepo;
        this.memberRepo = memberRepo;
        this.userRepo = userRepo;
        this.accountRepo = accountRepo;
        this.txRepo = txRepo;
    }

    public static String normalizePhone(String raw) {
        if (raw == null) return null;
        String cleaned = raw.replaceAll("[\\s.\\-()]", "");
        if (cleaned.startsWith("+84")) {
            cleaned = "0" + cleaned.substring(3);
        } else if (cleaned.startsWith("84") && cleaned.length() >= 11) {
            cleaned = "0" + cleaned.substring(2);
        }
        if (!cleaned.matches("^0\\d{9,10}$")) {
            return null;
        }
        return cleaned;
    }

    @Transactional
    public void autoLinkInvitedUser(AppUser user) {
        if (user == null) return;
        boolean alreadyInFamily = familyRepo.findFirstByOwnerOrderByIdAsc(user).isPresent()
                || memberRepo.findFirstByMemberUserOrderByIdAsc(user).isPresent();
        if (alreadyInFamily) return;

        if (user.getZaloId() != null && !user.getZaloId().isBlank()) {
            List<FamilyMember> byZaloId = memberRepo.findByTargetZaloIdAndMemberUserIsNull(user.getZaloId().trim());
            if (!byZaloId.isEmpty()) {
                FamilyMember m = byZaloId.get(0);
                m.setMemberUser(user);
                m.setStatus("ACTIVE");
                if (m.getPhone() != null && (user.getPhone() == null || user.getPhone().isBlank())) {
                    user.setPhone(m.getPhone());
                    userRepo.save(user);
                }
                memberRepo.save(m);
                return;
            }
        }

        if (user.getPhone() != null && !user.getPhone().isBlank()) {
            String normPhone = normalizePhone(user.getPhone());
            if (normPhone != null) {
                List<FamilyMember> byPhone = memberRepo.findByPhoneAndMemberUserIsNullOrderByIdDesc(normPhone);
                if (!byPhone.isEmpty()) {
                    FamilyMember m = byPhone.get(0);
                    m.setMemberUser(user);
                    m.setStatus("ACTIVE");
                    if (m.getTargetZaloId() == null || m.getTargetZaloId().isBlank()) {
                        m.setTargetZaloId(user.getZaloId());
                    }
                    memberRepo.save(m);
                }
            }
        }
    }

    @Transactional
    public Optional<FamilyGroup> resolveFamilyForUser(AppUser user) {
        autoLinkInvitedUser(user);
        Optional<FamilyGroup> owned = familyRepo.findFirstByOwnerOrderByIdAsc(user);
        if (owned.isPresent()) return owned;
        return memberRepo.findFirstByMemberUserOrderByIdAsc(user).map(FamilyMember::getFamily);
    }

    @Transactional
    public List<AppUser> getActiveFamilyUsers(FamilyGroup family) {
        Map<Long, AppUser> uniqueUsers = new LinkedHashMap<>();
        uniqueUsers.put(family.getOwner().getId(), family.getOwner());
        for (FamilyMember m : memberRepo.findByFamilyOrderByIdAsc(family)) {
            if (m.getMemberUser() != null && "ACTIVE".equalsIgnoreCase(m.getStatus())) {
                uniqueUsers.put(m.getMemberUser().getId(), m.getMemberUser());
            }
        }
        return new ArrayList<>(uniqueUsers.values());
    }

    @Transactional
    public FamilyGroup getOrCreateOwnedFamily(AppUser owner, String customName) {
        Optional<FamilyGroup> existing = resolveFamilyForUser(owner);
        if (existing.isPresent()) {
            return existing.get();
        }
        String name = (customName != null && !customName.isBlank())
                ? customName.trim()
                : ("Gia đình " + owner.getName());
        return familyRepo.save(new FamilyGroup(name, generateInviteCode(), owner));
    }

    private String generateInviteCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("FM-");
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            String code = sb.toString();
            if (familyRepo.findByInviteCodeIgnoreCase(code).isEmpty()) {
                return code;
            }
        }
        return "FM-" + System.currentTimeMillis();
    }

    @Transactional
    public Map<String, Object> getFamilyData(AppUser user) {
        Optional<FamilyGroup> familyOpt = resolveFamilyForUser(user);
        Map<String, Object> res = new LinkedHashMap<>();
        if (familyOpt.isEmpty()) {
            res.put("inFamily", false);
            res.put("hasPendingInvites", memberRepo.existsByMemberUserIsNull());
            res.put("myPhone", user.getPhone() != null ? user.getPhone() : "");
            res.put("myZaloId", user.getZaloId());
            res.put("myName", user.getName());
            return res;
        }

        FamilyGroup family = familyOpt.get();
        boolean isOwner = family.getOwner().getId().equals(user.getId());
        List<FamilyMember> members = memberRepo.findByFamilyOrderByIdAsc(family);

        String myRole = isOwner ? "Owner" : members.stream()
                .filter(m -> m.getMemberUser() != null && m.getMemberUser().getId().equals(user.getId()))
                .map(FamilyMember::getRole)
                .findFirst()
                .orElse("Thành viên");
        boolean canManage = isOwner || "Quản trị viên".equalsIgnoreCase(myRole);

        List<AppUser> activeUsers = getActiveFamilyUsers(family);
        YearMonth nowYm = YearMonth.now();
        LocalDate monthStart = nowYm.atDay(1);
        LocalDate monthEnd = nowYm.atEndOfMonth();

        long familyTotalBalance = 0;
        long familyMonthlyIncome = 0;
        long familyMonthlyExpense = 0;
        Map<Long, Long> userBalanceMap = new HashMap<>();

        for (AppUser u : activeUsers) {
            long uBal = accountRepo.findByUserOrderByIdAsc(u).stream()
                    .mapToLong(FinancialAccount::getBalance).sum();
            userBalanceMap.put(u.getId(), uBal);
            familyTotalBalance += uBal;

            List<TransactionRecord> txs = txRepo.findByUserAndOccurredAtBetween(u, monthStart, monthEnd);
            familyMonthlyIncome += txs.stream().filter(t -> t.getType() == TransactionRecord.Type.INCOME).mapToLong(TransactionRecord::getAmount).sum();
            familyMonthlyExpense += txs.stream().filter(t -> t.getType() == TransactionRecord.Type.EXPENSE).mapToLong(TransactionRecord::getAmount).sum();
        }

        Map<String, Object> ownerMap = new LinkedHashMap<>();
        ownerMap.put("id", family.getOwner().getId());
        ownerMap.put("name", family.getOwner().getName());
        ownerMap.put("zaloId", family.getOwner().getZaloId());
        ownerMap.put("phone", family.getOwner().getPhone() != null ? family.getOwner().getPhone() : "");
        ownerMap.put("avatar", family.getOwner().getAvatar() != null ? family.getOwner().getAvatar() : "");
        ownerMap.put("balance", userBalanceMap.getOrDefault(family.getOwner().getId(), 0L));

        List<Map<String, Object>> memberList = new ArrayList<>();
        for (FamilyMember m : members) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", m.getId());
            item.put("name", m.getDisplayName());
            item.put("phone", m.getPhone() != null ? m.getPhone() : "");
            item.put("targetZaloId", m.getTargetZaloId() != null ? m.getTargetZaloId() : "");
            item.put("relation", m.getRelation());
            item.put("role", m.getRole());
            item.put("monthlyContribution", m.getMonthlyContribution());
            item.put("status", m.getStatus());
            AppUser linked = m.getMemberUser();
            item.put("linkedUserId", linked != null ? linked.getId() : null);
            item.put("linkedZaloId", linked != null ? linked.getZaloId() : null);
            item.put("linkedName", linked != null ? linked.getName() : null);
            item.put("linkedBalance", linked != null ? userBalanceMap.getOrDefault(linked.getId(), 0L) : null);
            memberList.add(item);
        }

        res.put("inFamily", true);
        res.put("familyId", family.getId());
        res.put("familyName", family.getName());
        res.put("inviteCode", family.getInviteCode());
        res.put("isOwner", isOwner);
        res.put("canManage", canManage);
        res.put("myRole", myRole);
        res.put("myZaloId", user.getZaloId());
        res.put("owner", ownerMap);
        res.put("members", memberList);
        res.put("activeUsersCount", activeUsers.size());
        res.put("familyTotalBalance", familyTotalBalance);
        res.put("familyMonthlyIncome", familyMonthlyIncome);
        res.put("familyMonthlyExpense", familyMonthlyExpense);
        return res;
    }

    @Transactional
    public Map<String, Object> upsertMember(AppUser actor, Long memberId, String rawPhone, String targetZaloId,
                                            String name, String relation, String role, long monthlyContribution) {
        String phone = (rawPhone != null && !rawPhone.isBlank()) ? normalizePhone(rawPhone) : null;
        if (rawPhone != null && !rawPhone.isBlank() && phone == null) {
            throw new IllegalArgumentException("Số điện thoại Zalo không hợp lệ (VD: 0901234567)");
        }
        String cleanZaloId = targetZaloId != null ? targetZaloId.trim() : "";
        if ((phone == null || phone.isBlank()) && cleanZaloId.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập số điện thoại Zalo hoặc Zalo ID của thành viên");
        }
        String cleanName = name != null ? name.trim() : "";
        if (cleanName.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập họ tên thành viên");
        }

        FamilyGroup family = getOrCreateOwnedFamily(actor, null);
        boolean isOwner = family.getOwner().getId().equals(actor.getId());
        boolean isAdmin = isOwner || memberRepo.findByFamilyOrderByIdAsc(family).stream()
                .anyMatch(m -> m.getMemberUser() != null && m.getMemberUser().getId().equals(actor.getId())
                        && "Quản trị viên".equalsIgnoreCase(m.getRole()));
        if (!isAdmin) {
            throw new IllegalArgumentException("Chỉ Chủ hộ hoặc Quản trị viên mới có quyền thêm/sửa thành viên");
        }

        FamilyMember member;
        if (memberId != null) {
            member = memberRepo.findById(memberId)
                    .filter(m -> m.getFamily().getId().equals(family.getId()))
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thành viên"));
        } else {
            member = new FamilyMember();
            member.setFamily(family);
            member.setStatus("PENDING");
        }

        if (phone != null) {
            Optional<FamilyMember> dup = memberRepo.findFirstByFamilyAndPhone(family, phone)
                    .filter(existing -> member.getId() == null || !existing.getId().equals(member.getId()));
            if (dup.isPresent()) {
                throw new IllegalArgumentException("Số điện thoại Zalo " + phone + " đã tồn tại trong gia đình");
            }
        }

        member.setPhone(phone);
        member.setTargetZaloId(cleanZaloId.isBlank() ? null : cleanZaloId);
        member.setDisplayName(cleanName);
        member.setRelation((relation != null && !relation.isBlank()) ? relation.trim() : "Thành viên");
        member.setRole((role != null && !role.isBlank()) ? role.trim() : "Thành viên");
        member.setMonthlyContribution(Math.max(0L, monthlyContribution));

        if (member.getMemberUser() == null && !cleanZaloId.isBlank()) {
            userRepo.findByZaloId(cleanZaloId).ifPresent(targetUser -> {
                if (!targetUser.getId().equals(family.getOwner().getId())
                        && memberRepo.findFirstByMemberUserOrderByIdAsc(targetUser).isEmpty()) {
                    member.setMemberUser(targetUser);
                    member.setStatus("ACTIVE");
                }
            });
        }
        if (member.getMemberUser() == null && phone != null) {
            userRepo.findFirstByPhone(phone).ifPresent(targetUser -> {
                if (!targetUser.getId().equals(family.getOwner().getId())
                        && memberRepo.findFirstByMemberUserOrderByIdAsc(targetUser).isEmpty()) {
                    member.setMemberUser(targetUser);
                    member.setStatus("ACTIVE");
                }
            });
        }

        memberRepo.save(member);
        return getFamilyData(actor);
    }

    @Transactional
    public Map<String, Object> deleteMember(AppUser actor, Long memberId) {
        FamilyGroup family = resolveFamilyForUser(actor)
                .orElseThrow(() -> new IllegalArgumentException("Bạn chưa thuộc gia đình nào"));
        boolean isOwner = family.getOwner().getId().equals(actor.getId());
        boolean isAdmin = isOwner || memberRepo.findByFamilyOrderByIdAsc(family).stream()
                .anyMatch(m -> m.getMemberUser() != null && m.getMemberUser().getId().equals(actor.getId())
                        && "Quản trị viên".equalsIgnoreCase(m.getRole()));
        if (!isAdmin) {
            throw new IllegalArgumentException("Chỉ Chủ hộ hoặc Quản trị viên mới có quyền xóa thành viên");
        }
        FamilyMember member = memberRepo.findById(memberId)
                .filter(m -> m.getFamily().getId().equals(family.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thành viên"));
        memberRepo.delete(member);
        return getFamilyData(actor);
    }

    @Transactional
    public Map<String, Object> joinFamily(AppUser user, String rawPhone, String rawInviteCode) {
        if (resolveFamilyForUser(user).isPresent()) {
            return getFamilyData(user);
        }

        String phone = (rawPhone != null && !rawPhone.isBlank()) ? normalizePhone(rawPhone) : null;
        if (rawPhone != null && !rawPhone.isBlank() && phone == null) {
            throw new IllegalArgumentException("Số điện thoại Zalo không hợp lệ (VD: 0901234567)");
        }
        String code = rawInviteCode != null ? rawInviteCode.trim().toUpperCase() : "";

        if (phone != null) {
            user.setPhone(phone);
            userRepo.save(user);
            List<FamilyMember> byPhone = memberRepo.findByPhoneAndMemberUserIsNullOrderByIdDesc(phone);
            if (!byPhone.isEmpty()) {
                FamilyMember m = byPhone.get(0);
                if (!m.getFamily().getOwner().getId().equals(user.getId())) {
                    m.setMemberUser(user);
                    m.setStatus("ACTIVE");
                    m.setTargetZaloId(user.getZaloId());
                    memberRepo.save(m);
                    return getFamilyData(user);
                }
            }
        }

        if (!code.isBlank()) {
            FamilyGroup group = familyRepo.findByInviteCodeIgnoreCase(code)
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy gia đình với mã mời " + code));
            if (group.getOwner().getId().equals(user.getId())) {
                return getFamilyData(user);
            }
            if (phone != null) {
                Optional<FamilyMember> byFamilyPhone = memberRepo.findFirstByFamilyAndPhone(group, phone);
                if (byFamilyPhone.isPresent() && byFamilyPhone.get().getMemberUser() == null) {
                    FamilyMember m = byFamilyPhone.get();
                    m.setMemberUser(user);
                    m.setStatus("ACTIVE");
                    m.setTargetZaloId(user.getZaloId());
                    memberRepo.save(m);
                    return getFamilyData(user);
                }
            }
            FamilyMember joined = new FamilyMember();
            joined.setFamily(group);
            joined.setMemberUser(user);
            joined.setPhone(phone != null ? phone : user.getPhone());
            joined.setTargetZaloId(user.getZaloId());
            joined.setDisplayName(user.getName());
            joined.setRelation("Thành viên");
            joined.setRole("Thành viên");
            joined.setMonthlyContribution(0L);
            joined.setStatus("ACTIVE");
            memberRepo.save(joined);
            return getFamilyData(user);
        }

        throw new IllegalArgumentException("Không tìm thấy lời mời khớp với số điện thoại này. Hãy kiểm tra lại SĐT hoặc nhập Mã mời gia đình.");
    }

    @Transactional
    public Map<String, Object> createFamily(AppUser owner, String familyName) {
        getOrCreateOwnedFamily(owner, familyName);
        return getFamilyData(owner);
    }
}
