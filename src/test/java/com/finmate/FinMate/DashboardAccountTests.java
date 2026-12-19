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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardAccountTests {

    @Autowired
    private MockMvc mockMvc;

    private SecurityMockMvcRequestPostProcessors.OAuth2LoginRequestPostProcessor testUser() {
        return SecurityMockMvcRequestPostProcessors.oauth2Login()
                .attributes(attrs -> {
                    attrs.put("id", "test_wallet_user_999");
                    attrs.put("name", "Test User");
                });
    }

    @Test
    void unauthenticatedApiRequestReturns401InsteadOfRedirect() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(post("/api/dashboard/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ví test\",\"balance\":500000}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createWalletAppearsInDashboardData() throws Exception {
        mockMvc.perform(post("/api/dashboard/accounts")
                        .with(testUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":null,\"name\":\"Ví ZaloPay\",\"balance\":1500000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.account.name").value("Ví ZaloPay"))
                .andExpect(jsonPath("$.account.balance").value(1500000));

        mockMvc.perform(get("/api/dashboard?period=month")
                        .with(testUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalance").value(1500000))
                .andExpect(jsonPath("$.accounts[*].name", hasItem("Ví ZaloPay")))
                .andExpect(jsonPath("$.monthlyChart.labels.length()").value(6))
                .andExpect(jsonPath("$.yearlyChart.labels.length()").value(6));
    }

    @Test
    void transactionsPopulateIncomeExpenseCharts() throws Exception {
        mockMvc.perform(post("/api/dashboard/transactions")
                        .with(testUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"INCOME\",\"title\":\"Lương\",\"category\":\"Thu nhập\",\"amount\":5000000,\"occurredAt\":\"2026-12-10\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/dashboard/transactions")
                        .with(testUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPENSE\",\"title\":\"Ăn trưa\",\"category\":\"Ăn uống\",\"amount\":120000,\"occurredAt\":\"2026-12-15\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard?period=month&month=2026-12")
                        .with(testUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(5000000))
                .andExpect(jsonPath("$.totalExpense").value(120000))
                .andExpect(jsonPath("$.monthlyChart.labels[5]").value("Th12/26"))
                .andExpect(jsonPath("$.monthlyChart.income[5]").value(5000000))
                .andExpect(jsonPath("$.monthlyChart.expense[5]").value(120000))
                .andExpect(jsonPath("$.yearlyChart.labels[5]").value("2026"))
                .andExpect(jsonPath("$.yearlyChart.income[5]").value(5000000))
                .andExpect(jsonPath("$.yearlyChart.expense[5]").value(120000));
    }

    @Test
    void savingGoalContributionDeductsSelectedWallet() throws Exception {
        mockMvc.perform(post("/api/dashboard/accounts")
                        .with(testUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":null,\"name\":\"Ví tiết kiệm\",\"balance\":5000000}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/dashboard/transactions")
                        .with(testUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPENSE\",\"title\":\"Trích mục tiêu: Mua xe\",\"category\":\"Tiết kiệm\",\"amount\":2000000,\"occurredAt\":\"2026-12-18\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard?period=month&month=2026-12")
                        .with(testUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalance").value(3000000))
                .andExpect(jsonPath("$.transactions[0].category").value("Tiết kiệm"));
    }

    @Test
    void invalidWalletPayloadReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/dashboard/accounts")
                        .with(testUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":null,\"name\":\"   \",\"balance\":1000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(post("/api/dashboard/accounts")
                        .with(testUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":null,\"name\":\"Ví A\",\"balance\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
