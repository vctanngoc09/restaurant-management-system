package vn.edu.ut.resto.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.ut.resto.exception.GlobalExceptionHandler;
import vn.edu.ut.resto.mapper.OrderMapper;
import vn.edu.ut.resto.mapper.PaymentMapper;
import vn.edu.ut.resto.model.Order;
import vn.edu.ut.resto.model.Category;
import vn.edu.ut.resto.model.OrderItem;
import vn.edu.ut.resto.model.Product;
import vn.edu.ut.resto.model.enums.EOrderItemStatus;
import vn.edu.ut.resto.model.enums.EProductStatus;
import vn.edu.ut.resto.model.RestaurantSetting;
import vn.edu.ut.resto.service.impl.AdminReceiptServiceImpl;
import vn.edu.ut.resto.model.Payment;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.model.enums.EOrderStatus;
import vn.edu.ut.resto.model.enums.EOrderType;
import vn.edu.ut.resto.model.enums.EPaymentMethod;
import vn.edu.ut.resto.model.enums.EPaymentStatus;
import vn.edu.ut.resto.realtime.RealtimePublisher;
import vn.edu.ut.resto.service.CurrentUserService;
import vn.edu.ut.resto.service.OrderCancellationService;
import vn.edu.ut.resto.service.impl.OrderServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DataJpaTest(showSql = false, properties = {
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import({AdminOrderController.class, OrderServiceImpl.class, OrderMapper.class,
        AdminReceiptController.class, AdminReceiptServiceImpl.class, PaymentMapper.class})
class AdminOrderFilterTest {
    @Autowired private TestEntityManager entities;
    @Autowired private AdminOrderController controller;
    @MockBean private CurrentUserService currentUser;
    @MockBean private OrderCancellationService cancellation;
    @MockBean private RealtimePublisher publisher;

    @Autowired private AdminReceiptController receipts;
    private Long paidId;
    private Long failedId;
    private MockMvc mvc;
    private User waiter;
    private User cashier;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(controller, receipts)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        waiter = entities.persist(new User("waiter", "test", "Waiter", null));
        cashier = entities.persist(new User("cashier", "test", "Cashier", null));
        Order paid = addOrder("2026-12-16T23:55:59");
        failedId = pay(paid, EPaymentStatus.FAILED, waiter).getId();
        paidId = pay(paid, EPaymentStatus.SUCCESS, cashier).getId();
        pay(addOrder("2026-12-16T12:00"), EPaymentStatus.PENDING, cashier);
        pay(addOrder("2026-12-17T00:00"), EPaymentStatus.SUCCESS, null);
        addOrder("2026-12-15T23:59");
        entities.flush();
        entities.clear();
    }

    private Order addOrder(String date) {
        Order order = new Order();
        order.setCreatedAt(LocalDateTime.parse(date));
        order.setOrderType(EOrderType.TAKE_AWAY);
        order.setStatus(EOrderStatus.PENDING);
        order.setUser(waiter);
        order.setTotalPrice(1000.0);
        return entities.persist(order);
    }

    private Payment pay(Order order, EPaymentStatus status, User operator) {
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setSubtotal(BigDecimal.valueOf(1000));
        payment.setAmount(BigDecimal.valueOf(1080));
        payment.setPaymentStatus(status);
        payment.setPaymentMethod(EPaymentMethod.VIETQR);
        if (status == EPaymentStatus.SUCCESS) payment.setPaidAt(order.getCreatedAt().plusMinutes(15));
        payment.setCashier(operator);
        payment.setCashierName(operator == null ? "legacy" : operator.getFullName());
        return entities.persist(payment);
    }

    @Test
    void filtersByCreationMinuteAndSuccessfulPayment() throws Exception {
        mvc.perform(get("/api/admin/orders")
                        .param("startDate", "2026-12-16").param("endDate", "2026-12-16")
                        .param("startTime", "22:00").param("endTime", "23:55")
                        .param("minAmount", "1080").param("maxAmount", "1080")
                        .param("staffId", waiter.getId().toString())
                        .param("cashierId", cashier.getId().toString()).param("keyword", "cash"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].cashierId").value(cashier.getId()))
                .andExpect(jsonPath("$.data.content[0].staffName").value("Waiter"))
                .andExpect(jsonPath("$.data.content[0].paymentMethod").value("VIETQR"))
                .andExpect(jsonPath("$.data.content[0].paidAmount").value(1080));
    }

    @Test
    void countsOrdersOnceAndPreservesLegacyNames() throws Exception {
        mvc.perform(get("/api/admin/orders").param("size", "1")
                        .param("startTime", "22:00").param("endTime", "02:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.content[0].cashierName").value("legacy"))
                .andExpect(jsonPath("$.data.content[0].cashierId").isEmpty());
        mvc.perform(get("/api/admin/orders").param("maxAmount", "1000"))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].cashierName").isEmpty());
        mvc.perform(get("/api/admin/orders").param("cashierId", waiter.getId().toString()))
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void cashRecordsTheCashierSeparatelyFromTheOrderCreator() throws Exception {
        Order order = addOrder("2026-12-18T11:00");
        BigDecimal total = BigDecimal.valueOf(1000);
        Payment payment = new PaymentMapper().toCashPayment(order, null, total, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, total, total, BigDecimal.ZERO, cashier);
        entities.persistAndFlush(payment);
        cashier.setFullName("Renamed");
        entities.flush();
        entities.clear();

        mvc.perform(get("/api/admin/orders").param("keyword", "#" + order.getId())
                        .param("staffId", waiter.getId().toString())
                        .param("cashierId", cashier.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].cashierName").value("Cashier"))
                .andExpect(jsonPath("$.data.content[0].paymentMethod").value("CASH"));
    }

    @Test
    void rejectsInvertedBounds() throws Exception {
        mvc.perform(get("/api/admin/orders").param("minAmount", "2").param("maxAmount", "1"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/orders").param("startDate", "2026-12-17").param("endDate", "2026-12-16"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void receiptsFollowPaymentDayAndOvernightShift() throws Exception {
        mvc.perform(get("/api/admin/receipts").param("paymentStatus", "SUCCESS").param("endDate", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
        mvc.perform(get("/api/admin/receipts").param("paymentStatus", "SUCCESS").param("startDate", "2026-12-17")
                        .param("endDate", "2026-12-17").param("cashierId", cashier.getId().toString())
                        .param("paymentMethod", "VIETQR").param("receiptCode", "hd000" + paidId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].paymentId").value(paidId))
                .andExpect(jsonPath("$.data.vietQrAmount").value(1080));
        mvc.perform(get("/api/admin/receipts").param("paymentStatus", "SUCCESS").param("startDate", "2026-12-16")
                        .param("endDate", "2026-12-16").param("startTime", "22:00").param("endTime", "00:10"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].paymentId").value(paidId));
    }

    @Test
    void reconcilesAcrossPagesAndExcludesUnsuccessfulPayments() throws Exception {
        pay(addOrder("2026-12-17T09:00"), EPaymentStatus.SUCCESS, cashier).setPaymentMethod(EPaymentMethod.CASH);
        entities.flush();
        mvc.perform(get("/api/admin/receipts").param("paymentStatus", "SUCCESS").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.totalPages").value(3))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].paymentMethod").value("CASH"))
                .andExpect(jsonPath("$.data.cashAmount").value(1080))
                .andExpect(jsonPath("$.data.vietQrAmount").value(2160))
                .andExpect(jsonPath("$.data.totalAmount").value(3240));
        mvc.perform(get("/api/admin/receipts").param("paymentMethod", "CASH"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.vietQrAmount").value(0));
        mvc.perform(get("/api/admin/receipts").param("receiptCode", "HDinvalid"))
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void printsOnlyTheSelectedSuccessfulPayment() throws Exception {
        RestaurantSetting restaurant = new RestaurantSetting();
        restaurant.setName("Test");
        restaurant.setVatRate(BigDecimal.ZERO);
        entities.persistAndFlush(restaurant);
        mvc.perform(get("/api/admin/receipts/{id}", paidId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.receiptCode").value(String.format("HD%06d", paidId)))
                .andExpect(jsonPath("$.data.totalAmount").value(1080));
        mvc.perform(get("/api/admin/receipts/{id}", failedId))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsEveryAttemptButOnlySumsSuccessfulPayments() throws Exception {
        Order retry = addOrder("2026-12-16T12:00");
        pay(retry, EPaymentStatus.CANCELLED, cashier);
        pay(retry, EPaymentStatus.EXPIRED, cashier);
        entities.flush();
        mvc.perform(get("/api/admin/receipts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(6))
                .andExpect(jsonPath("$.data.totalAmount").value(2160));
        mvc.perform(get("/api/admin/receipts").param("paymentStatus", "FAILED,CANCELLED,EXPIRED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.totalAmount").value(0));
        mvc.perform(get("/api/admin/receipts").param("receiptCode", "HD" + failedId))
                .andExpect(jsonPath("$.data.totalElements").value(0));
        mvc.perform(get("/api/admin/receipts").param("receiptCode", "GD" + failedId))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].paymentStatus").value("FAILED"));
        mvc.perform(get("/api/admin/receipts").param("paymentStatus", "PENDING"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].createdAt").exists())
                .andExpect(jsonPath("$.data.content[0].paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.totalAmount").value(0));
    }

    @Test
    void matchesBothFiltersOnTheSameItemWithoutMultiplyingRows() throws Exception {
        Category food = entities.persist(new Category("Food", null));
        Category drinks = entities.persist(new Category("Drinks", null));
        Product tea = entities.persist(new Product("Tea", 200.0, EProductStatus.AVAILABLE, null, drinks));
        Product rice = entities.persist(new Product("Rice", 600.0, EProductStatus.AVAILABLE, null, food));
        Order order = addOrder("2026-12-17T11:00");
        for (Product product : java.util.List.of(tea, tea, rice)) {
            entities.persist(new OrderItem(product.getPrice(), 1, null, EOrderItemStatus.SERVED, order, product));
        }
        pay(order, EPaymentStatus.SUCCESS, cashier);
        entities.flush();
        entities.clear();
        for (String url : java.util.List.of("/api/admin/orders", "/api/admin/receipts")) {
            mvc.perform(get(url).param("categoryId", drinks.getId().toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalElements").value(1));
            mvc.perform(get(url).param("productId", tea.getId().toString()))
                    .andExpect(jsonPath("$.data.totalElements").value(1));
            mvc.perform(get(url).param("categoryId", food.getId().toString())
                            .param("productId", tea.getId().toString()))
                    .andExpect(jsonPath("$.data.totalElements").value(0));
        }
        mvc.perform(get("/api/admin/receipts").param("categoryId", drinks.getId().toString())
                        .param("productId", tea.getId().toString()))
                .andExpect(jsonPath("$.data.totalAmount").value(1080));
    }
}
