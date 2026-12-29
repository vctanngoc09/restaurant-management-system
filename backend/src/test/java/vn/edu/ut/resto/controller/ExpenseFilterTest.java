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
import vn.edu.ut.resto.mapper.ExpenseMapper;
import vn.edu.ut.resto.model.Expense;
import vn.edu.ut.resto.model.ExpenseCategory;
import vn.edu.ut.resto.model.Order;
import vn.edu.ut.resto.model.Payment;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.model.enums.EOrderStatus;
import vn.edu.ut.resto.model.enums.EOrderType;
import vn.edu.ut.resto.model.enums.EPaymentMethod;
import vn.edu.ut.resto.model.enums.EPaymentStatus;
import vn.edu.ut.resto.service.CurrentUserService;
import vn.edu.ut.resto.service.impl.DailyReportServiceImpl;
import vn.edu.ut.resto.service.impl.ExpenseServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.edu.ut.resto.model.enums.EExpenseFundingSource.BANK_TRANSFER;
import static vn.edu.ut.resto.model.enums.EExpenseFundingSource.CASH_DRAWER;

@DataJpaTest(showSql = false, properties = {
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import({ExpenseController.class, ExpenseServiceImpl.class, ExpenseMapper.class, DailyReportServiceImpl.class})
class ExpenseFilterTest {
    @Autowired private TestEntityManager entities;
    @Autowired private ExpenseController controller;
    @MockBean private CurrentUserService currentUserService;

    private final LocalDate day = LocalDate.now();
    private MockMvc mvc;
    private User creator;
    private User spender;
    private ExpenseCategory category;
    private Long cashId;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        creator = entities.persist(new User("admin", "test", "Admin", null));
        spender = entities.persist(new User("staff", "test", "Staff", null));
        category = entities.persist(new ExpenseCategory("Rau"));
        entities.persist(new Expense(day.minusDays(1), category, 100.0, null, null, null, creator));
        cashId = entities.persist(new Expense(day, category, 150.0, CASH_DRAWER, "Mua rau", spender, creator)).getId();
        entities.persist(new Expense(day, category, 300.0, BANK_TRANSFER, null, null, creator));
        addPayment(day, EPaymentStatus.SUCCESS);
        addPayment(day, EPaymentStatus.FAILED);
        addPayment(day.minusDays(1), EPaymentStatus.SUCCESS);
        entities.flush();
        entities.clear();
    }

    private void addPayment(LocalDate date, EPaymentStatus status) {
        Order order = new Order();
        order.setCreatedAt(date.atStartOfDay());
        order.setOrderType(EOrderType.TAKE_AWAY);
        order.setStatus(EOrderStatus.COMPLETED);
        order.setTotalPrice(1000.0);
        order.setUser(creator);
        Payment payment = new Payment();
        payment.setOrder(entities.persist(order));
        payment.setSubtotal(BigDecimal.valueOf(1000));
        payment.setAmount(BigDecimal.valueOf(1000));
        payment.setPaidAt(date.atStartOfDay());
        payment.setPaymentStatus(status);
        payment.setPaymentMethod(EPaymentMethod.CASH);
        payment.setCashierName(creator.getFullName());
        entities.persist(payment);
    }

    @Test
    void filtersLedgerButKeepsWholeDaySummary() throws Exception {
        mvc.perform(get("/api/expenses").param("startDate", day.toString())
                        .param("categoryId", category.getId().toString())
                        .param("spenderId", spender.getId().toString())
                        .param("createdById", creator.getId().toString())
                        .param("fundingSource", "CASH_DRAWER")
                        .param("minAmount", "150").param("maxAmount", "150"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.filteredTotal").value(150))
                .andExpect(jsonPath("$.data.breakdown[0].amount").value(450))
                .andExpect(jsonPath("$.data.content[0].amount").value(150.0))
                .andExpect(jsonPath("$.data.summary.expenseCount").value(2))
                .andExpect(jsonPath("$.data.summary.totalExpenses").value(450))
                .andExpect(jsonPath("$.data.summary.totalRevenue").value(1000))
                .andExpect(jsonPath("$.data.summary.netProfit").value(550));
    }

    @Test
    void paginatesAfterSortingAndIncludesLegacyRows() throws Exception {
        mvc.perform(get("/api/expenses").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.content[0].amount").value(300.0))
                .andExpect(jsonPath("$.data.summary.netProfit").value(1450));
        mvc.perform(get("/api/expenses").param("startDate", day.minusDays(1).toString())
                        .param("endDate", day.toString()).param("sortBy", "amount")
                        .param("sortDir", "asc").param("page", "1").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].amount").value(150.0))
                .andExpect(jsonPath("$.data.summary.totalRevenue").value(2000))
                .andExpect(jsonPath("$.data.summary.totalExpenses").value(550));
        mvc.perform(get("/api/expenses").param("sortBy", "expenseDate").param("sortDir", "asc"))
                .andExpect(jsonPath("$.data.content[0].amount").value(100.0));
        mvc.perform(get("/api/expenses").param("sortBy", "amount").param("sortDir", "desc"))
                .andExpect(jsonPath("$.data.content[0].amount").value(300.0));
    }

    @Test
    void searchAndTotalsIncludeEveryMatchingPage() throws Exception {
        mvc.perform(get("/api/expenses").param("keyword", "RAU").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.filteredTotal").value(550));
        for (String keyword : List.of("Mua", "Staff", "EXP" + String.format("%02d", cashId))) {
            mvc.perform(get("/api/expenses").param("keyword", keyword))
                    .andExpect(jsonPath("$.data.filteredTotal").value(150));
        }
    }

    @Test
    void breakdownRanksCategoriesAcrossPagesAndIncludesOtherSpendingInTotal() throws Exception {
        for (int index = 1; index <= 4; index++) {
            ExpenseCategory other = entities.persist(new ExpenseCategory("Hạng mục " + index));
            entities.persist(new Expense(day, other, 100.0 * index, CASH_DRAWER, null, null, creator));
        }
        mvc.perform(get("/api/expenses").param("startDate", day.toString())
                        .param("size", "1").param("categoryId", category.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.filteredTotal").value(450))
                .andExpect(jsonPath("$.data.summary.totalExpenses").value(1450))
                .andExpect(jsonPath("$.data.breakdown.length()").value(4))
                .andExpect(jsonPath("$.data.breakdown[0].categoryName").value("Rau"))
                .andExpect(jsonPath("$.data.breakdown[3].amount").value(200));
    }

    @Test
    void softDeleteKeepsAuditAndExcludesExpenseFromAllTotals() throws Exception {
        when(currentUserService.findCurrentUser()).thenReturn(Optional.of(creator));
        mvc.perform(delete("/api/expenses/{id}", cashId)).andExpect(status().isOk());
        entities.flush();
        entities.clear();
        mvc.perform(get("/api/expenses/{id}", cashId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/expenses"))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.filteredTotal").value(400))
                .andExpect(jsonPath("$.data.breakdown[0].amount").value(400))
                .andExpect(jsonPath("$.data.summary.totalExpenses").value(400));
        Object deletedBy = entities.getEntityManager().createNativeQuery(
                "select deleted_by from expenses where id = :id and deleted_at is not null")
                .setParameter("id", cashId).getSingleResult();
        assertEquals(creator.getId(), deletedBy);
    }

    @Test
    void emptyDayHasZeroTotals() throws Exception {
        mvc.perform(get("/api/expenses").param("endDate", day.minusDays(2).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.data.summary.netProfit").value(0));
    }

    @Test
    void rejectsInvalidFilters() throws Exception {
        for (String query : List.of("startDate=2026-12-16&endDate=2026-12-15",
                "minAmount=20&maxAmount=10", "sortBy=id", "sortDir=wrong",
                "size=51", "page=-1", "fundingSource=OTHER", "startDate=invalid")) {
            mvc.perform(get("/api/expenses?" + query)).andExpect(status().isBadRequest());
        }
    }
}
