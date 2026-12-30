package vn.edu.ut.resto.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.model.enums.*;
import vn.edu.ut.resto.realtime.RealtimePublisher;
import vn.edu.ut.resto.realtime.payload.*;
import vn.edu.ut.resto.repository.*;
import vn.payos.PayOS;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.ut.resto.model.enums.ERole.*;
import static vn.edu.ut.resto.realtime.RealtimeEventType.*;
import static vn.edu.ut.resto.realtime.RealtimeTopics.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class NotificationIntegrationTest {
    @MockBean PayOS payOS;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired PasswordEncoder encoder;
    @Autowired RealtimePublisher publisher;
    @Autowired TransactionTemplate transaction;
    private static final String API = "/api/notifications";

    private String account(ERole... permissions) throws Exception {
        String name = "n" + UUID.randomUUID().toString().substring(0, 8);
        var user = new User(name, encoder.encode("DemoPass123!"), name, null);
        for (var role : permissions) user.getRoles().add(roles.findByName(role).orElseThrow());
        users.save(user);
        var result = mvc.perform(post("/api/auth/login").contentType("application/json")
                .content(mapper.writeValueAsString(Map.of("username", name, "password", "DemoPass123!"))))
                .andExpect(status().isOk()).andReturn();
        return "Bearer " + mapper.readTree(result.getResponse().getContentAsString()).at("/data/token").asText();
    }

    private JsonNode inbox(String bearer) throws Exception {
        var result = mvc.perform(get(API).header("Authorization", bearer)).andExpect(status().isOk()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsByteArray()).get("data");
    }

    private void call(long id) {
        publisher.publish(SERVICE_REQUEST_CREATED,
                new ServiceRequestRealtimePayload(id, 5L, "05", "Sân", "CALL", "PENDING", null, null),
                WAITER, ADMIN, "/topic/public/tables/example");
    }

    @Test
    void privateHistoryAndReadStateSurviveFanoutAndConcurrentArrivals() throws Exception {
        String owner = account(ROLE_ADMIN, ROLE_WAITER);
        String waiter = account(ROLE_WAITER);
        String cashier = account(ROLE_CASHIER);
        mvc.perform(get(API)).andExpect(status().isUnauthorized());
        transaction.executeWithoutResult(tx -> { call(100L); tx.setRollbackOnly(); });
        assertThat(inbox(owner).get("items").size()).isZero();
        call(101L);
        var first = inbox(owner);
        assertThat(first.get("items").size()).isOne();
        assertThat(first.at("/items/0/detail").asText()).contains("05", "Sân");
        assertThat(first.at("/items/0/recipientId").isMissingNode()).isTrue();
        assertThat(inbox(cashier).get("unreadCount").asInt()).isZero();
        long id = first.at("/items/0/id").asLong();
        mvc.perform(patch(API + "/" + id + "/read").header("Authorization", waiter))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(0));
        assertThat(inbox(owner).get("unreadCount").asInt()).isOne();
        call(102L);
        mvc.perform(patch(API + "/read-all?through=" + id).header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(1));
        assertThat(inbox(owner).get("unreadCount").asInt()).isOne();
        assertThat(inbox(waiter).get("unreadCount").asInt()).isEqualTo(2);
        publisher.publish(SERVICE_REQUEST_RESOLVED,
                new ServiceRequestRealtimePayload(102L, 5L, "05", "Sân", "CALL", "RESOLVED", null, null),
                WAITER, ADMIN);
        assertThat(inbox(owner).get("unreadCount").asInt()).isZero();
        assertThat(inbox(waiter).at("/items/0/resolvedAt").isTextual()).isTrue();
    }

    @Test
    void filtersOperationalEventsAndPaginatesById() throws Exception {
        var admin = account(ROLE_ADMIN);
        var chef = account(ROLE_CHEF);
        var cashier = account(ROLE_CASHIER);
        var order = new OrderRealtimePayload(9L, null, EOrderType.TAKE_AWAY, EOrderStatus.PENDING);
        publisher.publish(ORDER_CREATED, order, ADMIN);
        publisher.publish(ORDER_STATUS_CHANGED, order, ADMIN, CASHIER);
        publisher.publish(PRODUCT_AVAILABILITY_CHANGED, new ProductRealtimePayload(3L, "AVAILABLE"), MENU);
        publisher.publish(KITCHEN_TICKET_CREATED, new KitchenTicketRealtimePayload(1L, 9L, 2, "WAITING"), KITCHEN);
        publisher.publish(PAYMENT_COMPLETED, new PaymentRealtimePayload(4L, 9L, null, "SUCCESS", "PENDING"), ADMIN, CASHIER);
        assertThat(inbox(admin).get("items").size()).isEqualTo(2);
        assertThat(inbox(chef).at("/items/0/title").asText()).contains("thêm món");
        var payment = inbox(cashier);
        assertThat(payment.get("items").size()).isOne();
        long id = payment.at("/items/0/id").asLong();
        mvc.perform(patch(API + "/" + id + "/read").header("Authorization", cashier))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(1));
        assertThat(inbox(cashier).get("unreadCount").asInt()).isZero();
        for (int i = 0; i < 20; i++) call(200L + i);
        var page = inbox(admin);
        assertThat(page.get("hasMore").asBoolean()).isTrue();
        mvc.perform(get(API + "?before=" + page.at("/items/19/id").asLong()).header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(2));
    }
}
