package vn.edu.ut.resto.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import vn.edu.ut.resto.security.websocket.EmployeeMessageGuard;
import vn.edu.ut.resto.security.websocket.WebSocketAuthInterceptor;
import vn.edu.ut.resto.realtime.RealtimeTopics;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.model.enums.ERole;
import vn.edu.ut.resto.repository.AuthSessionRepository;
import vn.edu.ut.resto.repository.RoleRepository;
import vn.edu.ut.resto.repository.UserRepository;
import vn.edu.ut.resto.scheduler.AuthSessionCleanup;
import vn.payos.PayOS;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {
    @MockBean PayOS payOS;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired AuthSessionRepository sessions;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;
    @Autowired AuthSessionCleanup cleanup;
    @Autowired WebSocketAuthInterceptor socketAuth;
    @Autowired EmployeeMessageGuard messages;
    @Autowired ApplicationEventPublisher events;

    private static final String API = "/api/auth";
    private static final String PASSWORD = "OriginalPass1!";
    private User staff;

    @BeforeEach
    void setup() {
        staff = new User("u" + UUID.randomUUID().toString().substring(0, 8), encoder.encode(PASSWORD), "Waiter", null);
        staff.setRoles(Set.of(roles.findByName(ERole.ROLE_WAITER).orElseThrow()));
        staff = users.save(staff);
    }

    @Test
    void loginAndRotateOnceWithHttpOnlyCookie() throws Exception {
        Pair first = login();
        var session = sessions.findById(first.id).orElseThrow();
        assertThat(session.getRefreshHash()).hasSize(64).isNotEqualTo(first.cookie.getValue());
        assertThat(users.findById(staff.getId()).orElseThrow().getLastLoginAt()).isNotNull();
        mvc.perform(get(API + "/me").header("Authorization", first.bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.username").value(staff.getUsername()))
                .andExpect(jsonPath("$.data.roles[0]").value("ROLE_WAITER"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
        mvc.perform(get(API + "/me").cookie(first.cookie)).andExpect(status().isUnauthorized());
        mvc.perform(get(API + "/me").header("Authorization", "Bearer " + first.cookie.getValue()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/staff").header("Authorization", first.bearer)).andExpect(status().isForbidden());
        mvc.perform(post(API + "/refresh-token").cookie(first.cookie)).andExpect(status().isForbidden());
        mvc.perform(refresh(first.cookie).header("Origin", "https://untrusted.example")).andExpect(status().isForbidden());
        Pair second = pair(mvc.perform(refresh(first.cookie).header("Authorization", "Bearer expired"))
                .andExpect(status().isOk()).andReturn());
        assertThat(second.cookie.getValue()).isNotEqualTo(first.cookie.getValue());
        assertThat(second.id).isEqualTo(first.id);
        assertThat(sessions.findById(first.id).orElseThrow().getExpiresAt()).isEqualTo(session.getExpiresAt());
        rejected(first);
        mvc.perform(post(API + "/logout").header("Authorization", second.bearer))
                .andExpect(status().isOk()).andExpect(cookie().maxAge("resto_refresh", 0));
        rejected(second);
    }

    @Test
    void simultaneousRefreshHasOneWinner() throws Exception {
        Pair pair = login();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);
        try {
            Callable<Integer> rotate = () -> {
                start.await(5, TimeUnit.SECONDS);
                return mvc.perform(refresh(pair.cookie)).andReturn().getResponse().getStatus();
            };
            var first = executor.submit(rotate);
            var second = executor.submit(rotate);
            assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 401);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void logoutByCookieAndManageOnlyOwnSessions() throws Exception {
        Pair first = login();
        Pair second = login();
        Pair admin = admin();
        mvc.perform(get(API + "/sessions").header("Authorization", second.bearer))
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].refreshHash").doesNotExist());
        mvc.perform(delete(API + "/sessions/" + admin.id).header("Authorization", second.bearer))
                .andExpect(status().isNotFound());
        mvc.perform(delete(API + "/sessions/" + first.id).header("Authorization", second.bearer))
                .andExpect(status().isOk());
        rejected(first);
        mvc.perform(post(API + "/logout").cookie(second.cookie)
                        .header("Authorization", "Bearer expired").header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isOk());
        rejected(second);
        Pair third = login();
        Pair fourth = login();
        mvc.perform(post(API + "/logout-all").header("Authorization", third.bearer)).andExpect(status().isOk());
        rejected(third);
        rejected(fourth);
        mvc.perform(get(API + "/me").header("Authorization", admin.bearer)).andExpect(status().isOk());
    }

    @Test
    void temporaryLockSurvivesFailedTransactionsThenResets() throws Exception {
        for (int i = 0; i < 4; ++i) {
            mvc.perform(loginRequest(staff.getUsername(), "wrong", false)).andExpect(status().isUnauthorized());
        }
        mvc.perform(loginRequest(staff.getUsername(), "wrong", false)).andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        mvc.perform(loginRequest(staff.getUsername(), PASSWORD, false)).andExpect(status().isTooManyRequests());
        jdbc.update("update users set locked_until = current_timestamp where id = ?", staff.getId());
        mvc.perform(loginRequest(staff.getUsername(), PASSWORD, false)).andExpect(status().isOk())
                .andExpect(cookie().maxAge("resto_refresh", -1));
        assertThat(users.findById(staff.getId()).orElseThrow().getFailedLoginAttempts()).isZero();
    }

    @Test
    void employeeCannotResetOwnPasswordThroughStaffManagement() throws Exception {
        Pair employee = login();
        mvc.perform(put("/api/admin/staff/" + staff.getId()).header("Authorization", employee.bearer)
                .contentType("application/json").content(mapper.writeValueAsString(Map.of(
                        "fullName", "Employee", "username", staff.getUsername(), "password", "Changed123!",
                        "phone", "0912345678", "roles", List.of("waiter")))))
                .andExpect(status().isForbidden());
        mvc.perform(loginRequest(staff.getUsername(), PASSWORD, false)).andExpect(status().isOk());
    }

    @Test
    void adminDisableRestoreAndPasswordResetNeverReactivateOldSessions() throws Exception {
        Pair admin = admin();
        Pair first = login();
        String url = "/api/admin/staff/" + staff.getId();
        mvc.perform(delete(url).header("Authorization", admin.bearer)).andExpect(status().isOk());
        rejected(first);
        mvc.perform(loginRequest(staff.getUsername(), PASSWORD, false)).andExpect(status().isForbidden());
        mvc.perform(patch(url + "/restore").header("Authorization", admin.bearer)).andExpect(status().isOk());
        rejected(first);
        Pair restored = login();
        mvc.perform(put(url).header("Authorization", admin.bearer).contentType("application/json")
                .content(mapper.writeValueAsString(Map.of("fullName", "Employee", "username", staff.getUsername(),
                        "password", "AdminReset!1", "phone", "0912345678", "roles", List.of("waiter")))))
                .andExpect(status().isOk());
        rejected(restored);
        mvc.perform(loginRequest(staff.getUsername(), "AdminReset!1", false)).andExpect(status().isOk());
    }

    @Test
    void existingSocketStopsReceivingEmployeeMessagesAfterLogout() throws Exception {
        Pair employee = login();
        var connect = StompHeaderAccessor.create(StompCommand.CONNECT);
        connect.setSessionId("existing-socket");
        connect.addNativeHeader("Authorization", employee.bearer);
        connect.setLeaveMutable(true);
        var request = MessageBuilder.createMessage(new byte[0], connect.getMessageHeaders());
        socketAuth.preSend(request, null);
        events.publishEvent(new SessionConnectEvent(this, request, connect.getUser()));
        var headers = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        headers.setSessionId("existing-socket");
        headers.setDestination(RealtimeTopics.WAITER);
        var outbound = MessageBuilder.createMessage(new byte[0], headers.getMessageHeaders());
        assertThat(messages.preSend(outbound, null)).isSameAs(outbound);
        mvc.perform(post(API + "/logout").header("Authorization", employee.bearer)).andExpect(status().isOk());
        assertThat(messages.preSend(outbound, null)).isNull();
        org.junit.jupiter.api.Assertions.assertThrows(
                vn.edu.ut.resto.exception.InvalidSessionException.class, () -> socketAuth.preSend(request, null));
    }

    @Test
    void changingRoleRevokesExistingSessionsAndLoginGetsNewRole() throws Exception {
        Pair first = login();
        Pair admin = admin();
        mvc.perform(put("/api/admin/staff/" + staff.getId()).header("Authorization", admin.bearer)
                .contentType("application/json").content(mapper.writeValueAsString(Map.of(
                        "fullName", "Employee", "username", staff.getUsername(),
                        "phone", "0912131415", "roles", List.of("chef"))))).andExpect(status().isOk());
        rejected(first);
        mvc.perform(loginRequest(staff.getUsername(), PASSWORD, false))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.user.roles[0]").value("ROLE_CHEF"));
    }

    @Test
    void expiredSessionIsRejectedAndCleanedUp() throws Exception {
        Pair expired = login();
        Pair active = login();
        jdbc.update("update auth_sessions set expires_at = current_timestamp where id = ?", expired.id);
        rejected(expired);
        cleanup.deleteExpired();
        assertThat(sessions.existsById(expired.id)).isFalse();
        assertThat(sessions.existsById(active.id)).isTrue();
    }

    private record Pair(String bearer, Cookie cookie, UUID id) {}

    private Pair pair(MvcResult result) throws Exception {
        var response = result.getResponse();
        String token = mapper.readTree(response.getContentAsByteArray()).at("/data/token").asText();
        var info = mvc.perform(get(API + "/sessions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse();
        for (var item : mapper.readTree(info.getContentAsByteArray()).path("data")) {
            if (item.path("current").asBoolean()) {
                return new Pair("Bearer " + token, response.getCookie("resto_refresh"), UUID.fromString(item.path("id").asText()));
            }
        }
        throw new AssertionError("Missing current session");
    }

    private Pair login() throws Exception {
        return pair(mvc.perform(loginRequest(staff.getUsername(), PASSWORD, true))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.type").value("Bearer"))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andExpect(jsonPath("$.data.expiryTime").isNotEmpty())
                .andExpect(cookie().httpOnly("resto_refresh", true))
                .andExpect(cookie().secure("resto_refresh", true))
                .andExpect(cookie().maxAge("resto_refresh", greaterThan(600000)))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Strict"))).andReturn());
    }

    private Pair admin() throws Exception {
        return pair(mvc.perform(loginRequest("test-owner", "TestAdminPassword!", false))
                .andExpect(status().isOk()).andReturn());
    }

    private MockHttpServletRequestBuilder loginRequest(String username, String password, boolean remember) throws Exception {
        return post(API + "/login").contentType("application/json").content(mapper.writeValueAsString(
                Map.of("username", username, "password", password, "rememberMe", remember)));
    }

    private MockHttpServletRequestBuilder refresh(Cookie cookie) {
        return post(API + "/refresh-token").cookie(cookie).header("X-Requested-With", "XMLHttpRequest");
    }

    private void rejected(Pair pair) throws Exception {
        mvc.perform(get(API + "/me").header("Authorization", pair.bearer)).andExpect(status().isUnauthorized());
        mvc.perform(refresh(pair.cookie)).andExpect(status().isUnauthorized());
    }
}
