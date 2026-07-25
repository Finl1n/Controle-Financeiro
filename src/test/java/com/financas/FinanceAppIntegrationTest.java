package com.financas;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FinanceAppIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        var loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"admin123"}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        token = objectMapper.readTree(loginResponse).get("token").asText();
    }

    @Test
    void shouldAuthenticateAndReturnDashboard() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").exists())
                .andExpect(jsonPath("$.totalExpense").exists())
                .andExpect(jsonPath("$.monthlyHistory.length()").value(6))
                .andExpect(jsonPath("$.goals").isArray());
    }

    @Test
    void shouldFilterIncomesBySearch() throws Exception {
        var month = YearMonth.now().toString();

        mockMvc.perform(get("/api/incomes")
                        .header("Authorization", "Bearer " + token)
                        .param("month", month)
                        .param("search", "Pagamento"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldCreateExpenseAndFilterByRecurring() throws Exception {
        var categoryResponse = mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Assinaturas","nature":"DESPESA","color":"#9333ea"}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        var categoryId = objectMapper.readTree(categoryResponse).get("id").asLong();

        mockMvc.perform(post("/api/expenses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description":"Plano de software",
                                  "amount":79.9,
                                  "date":"%s",
                                  "categoryId":%d,
                                  "paymentMethod":"Cartão",
                                  "recurring":true
                                }
                                """.formatted(LocalDate.now(), categoryId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/expenses")
                        .header("Authorization", "Bearer " + token)
                        .param("recurring", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldExportPdfAndExcel() throws Exception {
        var month = YearMonth.now().toString();

        var pdf = mockMvc.perform(get("/api/reports/export/monthly.pdf")
                        .header("Authorization", "Bearer " + token)
                        .param("month", month))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        var xlsx = mockMvc.perform(get("/api/reports/export/monthly.xlsx")
                        .header("Authorization", "Bearer " + token)
                        .param("month", month))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertThat(pdf.length).isGreaterThan(0);
        assertThat(xlsx.length).isGreaterThan(0);
    }
}
