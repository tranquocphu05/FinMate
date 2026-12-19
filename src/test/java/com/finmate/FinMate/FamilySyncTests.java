package com.finmate.FinMate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FamilySyncTests {

    @Autowired
    private MockMvc mockMvc;

    private SecurityMockMvcRequestPostProcessors.OAuth2LoginRequestPostProcessor ownerUser() {
        return SecurityMockMvcRequestPostProcessors.oauth2Login()
                .attributes(attrs -> {
                    attrs.put("id", "owner_zalo_111");
                    attrs.put("name", "Phú Chủ Hộ");
                });
    }

    private SecurityMockMvcRequestPostProcessors.OAuth2LoginRequestPostProcessor memberUser() {
        return SecurityMockMvcRequestPostProcessors.oauth2Login()
                .attributes(attrs -> {
                    attrs.put("id", "member_zalo_222");
                    attrs.put("name", "Phú Thành Viên");
                });
    }

    @Test
    void invitedMemberByZaloIdAutomaticallySharesSameFamilyAndDashboardScope() throws Exception {
        mockMvc.perform(post("/api/dashboard/accounts")
                        .with(ownerUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":null,\"name\":\"Ví Chủ Hộ\",\"balance\":10000000}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/family/members")
                        .with(ownerUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"0901234567\",\"targetZaloId\":\"member_zalo_222\",\"name\":\"Minh Anh\",\"relation\":\"Vợ / Chồng\",\"role\":\"Thành viên\",\"monthlyContribution\":4000000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inFamily").value(true))
                .andExpect(jsonPath("$.members[0].phone").value("0901234567"));

        mockMvc.perform(post("/api/dashboard/accounts")
                        .with(memberUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":null,\"name\":\"Ví Thành Viên\",\"balance\":5000000}"))
                .andExpect(status().isOk());

        // Member immediately sees the exact same family and active status
        mockMvc.perform(get("/api/family").with(memberUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inFamily").value(true))
                .andExpect(jsonPath("$.isOwner").value(false))
                .andExpect(jsonPath("$.activeUsersCount").value(2))
                .andExpect(jsonPath("$.familyTotalBalance").value(15000000))
                .andExpect(jsonPath("$.members[0].status").value("ACTIVE"));

        // Family scope aggregates wallets of both accounts
        mockMvc.perform(get("/api/dashboard?period=month&scope=family").with(memberUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("family"))
                .andExpect(jsonPath("$.totalBalance").value(15000000))
                .andExpect(jsonPath("$.accounts[*].name", hasItem("Ví Chủ Hộ")))
                .andExpect(jsonPath("$.accounts[*].name", hasItem("Ví Thành Viên")));
    }

    @Test
    void invitedMemberByPhoneCanJoinAndSeeSameFamily() throws Exception {
        mockMvc.perform(post("/api/family/members")
                        .with(ownerUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+84908887777\",\"name\":\"Người Thân\",\"relation\":\"Con\",\"role\":\"Thành viên\",\"monthlyContribution\":2000000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[0].phone").value("0908887777"))
                .andExpect(jsonPath("$.members[0].status").value("PENDING"));

        // Member logs in: initially not linked until confirming phone or invite code
        mockMvc.perform(get("/api/family").with(memberUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inFamily").value(false))
                .andExpect(jsonPath("$.hasPendingInvites").value(true));

        // Member confirms their Zalo phone number
        mockMvc.perform(post("/api/family/join")
                        .with(memberUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"0908887777\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inFamily").value(true))
                .andExpect(jsonPath("$.members[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.members[0].phone").value("0908887777"));

        // Regular Member cannot add/remove other members
        mockMvc.perform(post("/api/family/members")
                        .with(memberUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"0901112222\",\"name\":\"X\",\"relation\":\"Khác\",\"role\":\"Chỉ xem\",\"monthlyContribution\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
