package ru.dryclean.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Интеграционные тесты REST API (MockMvc + H2 с миграциями Flyway): доступ по ролям,
 * валидация, коды ошибок и полный цикл заказа.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    @Test
    void guestSeesCatalogWithFilters() throws Exception {
        mvc.perform(get("/api/services").param("category", "1").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.content[0].name").value("Чистка пуховика"));
    }

    @Test
    void guestCanTrackOrder() throws Exception {
        mvc.perform(get("/api/orders/track").param("number", "DC-00007").param("phone", "+79000000004"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("READY"));
        mvc.perform(get("/api/orders/track").param("number", "DC-00007").param("phone", "+70000000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void guestCannotOpenStaffApi() throws Exception {
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/stats")).andExpect(status().isUnauthorized());
    }

    @Test
    void postWithoutCsrfIsForbidden() throws Exception {
        mvc.perform(post("/api/callbacks").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Иван\",\"phone\":\"+79001112233\",\"consent\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void callbackValidation() throws Exception {
        mvc.perform(post("/api/callbacks").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"phone\":\"abc\",\"consent\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").exists())
                .andExpect(jsonPath("$.fields.phone").exists())
                .andExpect(jsonPath("$.fields.consent").exists());
        mvc.perform(post("/api/callbacks").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Иван\",\"phone\":\"+79001112233\",\"consent\":true}"))
                .andExpect(status().isCreated());
    }

    @Test
    void registerValidatesAndRejectsDuplicates() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Тест\",\"phone\":\"+79005550000\",\"email\":\"client@dryclean.ru\",\"password\":\"password123\",\"consent\":true}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Тест\",\"phone\":\"+79005550000\",\"email\":\"new@dryclean.ru\",\"password\":\"short\",\"consent\":true}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.password").exists());
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Тест\",\"phone\":\"+79005550000\",\"email\":\"new@dryclean.ru\",\"password\":\"password123\",\"consent\":true}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("CLIENT"));
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@dryclean.ru\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithUserDetails("client@dryclean.ru")
    void clientCannotOpenAdminApi() throws Exception {
        mvc.perform(get("/api/users")).andExpect(status().isForbidden());
        mvc.perform(get("/api/orders")).andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("client@dryclean.ru")
    void clientSeesOnlyOwnOrders() throws Exception {
        mvc.perform(get("/api/my/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].clientName", everyItem(is("Смирнов Алексей Викторович"))));
    }

    @Test
    @WithUserDetails("client@dryclean.ru")
    void requestDateInPastIsRejected() throws Exception {
        String body = "{\"branchId\":1,\"dropOffDate\":\"2020-01-01\",\"items\":[{\"serviceId\":1,\"quantity\":1}]}";
        mvc.perform(post("/api/my/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.dropOffDate").exists());
    }

    @Test
    @WithUserDetails("admin@dryclean.ru")
    void serviceInUseCannotBeDeleted() throws Exception {
        mvc.perform(delete("/api/services/2").with(csrf())).andExpect(status().isConflict());
    }

    @Test
    @WithUserDetails("admin@dryclean.ru")
    void missingOrderReturns404() throws Exception {
        mvc.perform(get("/api/orders/99999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Заказ не найден"));
    }

    @Test
    @WithUserDetails("admin@dryclean.ru")
    void statsAndCsv() throws Exception {
        mvc.perform(get("/api/stats").param("from", "2026-01-01").param("to", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.ordersCount").value(14))
                .andExpect(jsonPath("$.topServices", hasSize(lessThanOrEqualTo(5))));
        mvc.perform(get("/api/stats/export.csv").param("from", "2026-01-01").param("to", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }

    @Test
    @WithUserDetails("master@dryclean.ru")
    void technicianCanEditFabricsButNotServices() throws Exception {
        mvc.perform(post("/api/fabrics").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Тестовая ткань\",\"careRecommendations\":\"Бережно\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/services").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"categoryId\":1,\"name\":\"X\",\"price\":1,\"turnaroundDays\":1,\"active\":true}"))
                .andExpect(status().isForbidden());
    }

    /** Полный цикл: заявка клиента → приём и оплата → работа мастера → выдача. */
    @Test
    void fullOrderLifecycle() throws Exception {
        String req = "{\"branchId\":1,\"dropOffDate\":\"" + LocalDate.now().plusDays(1)
                + "\",\"items\":[{\"serviceId\":1,\"quantity\":2}]}";
        String created = mvc.perform(post("/api/my/orders").with(csrf()).with(user(details("client@dryclean.ru")))
                        .contentType(MediaType.APPLICATION_JSON).content(req))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andExpect(jsonPath("$.totalAmount").value(2400.0))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();

        var reception = user(details("reception@dryclean.ru"));
        var master = user(details("master@dryclean.ru"));

        mvc.perform(post("/api/orders/" + id + "/status").with(csrf()).with(reception)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACCEPTED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED"));
        // Мастер не может сразу поставить READY
        mvc.perform(post("/api/orders/" + id + "/status").with(csrf()).with(master)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"READY\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/orders/" + id + "/status").with(csrf()).with(master)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"IN_PROGRESS\",\"comment\":\"Начал\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/orders/" + id + "/status").with(csrf()).with(master)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"READY\"}"))
                .andExpect(status().isOk());
        // Мастер не может принимать оплату
        mvc.perform(post("/api/orders/" + id + "/payment").with(csrf()).with(master)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":2400}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/orders/" + id + "/deliver").with(csrf()).with(reception))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/orders/" + id + "/payment").with(csrf()).with(reception)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":2400}"))
                .andExpect(status().isOk());
        String delivered = mvc.perform(post("/api/orders/" + id + "/deliver").with(csrf()).with(reception))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andReturn().getResponse().getContentAsString();
        JsonNode history = json.readTree(delivered).get("history");
        org.assertj.core.api.Assertions.assertThat(history).hasSize(5);
    }

    @Autowired
    private ru.dryclean.security.AppUserDetailsService uds;

    /** Загружает данные пользователя из БД для подстановки в запрос. */
    private org.springframework.security.core.userdetails.UserDetails details(String email) {
        return uds.loadUserByUsername(email);
    }
}
