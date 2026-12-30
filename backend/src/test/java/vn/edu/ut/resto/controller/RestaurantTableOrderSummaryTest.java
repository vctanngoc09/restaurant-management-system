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
import vn.edu.ut.resto.mapper.RestaurantTableMapper;
import vn.edu.ut.resto.model.Order;
import vn.edu.ut.resto.model.OrderItem;
import vn.edu.ut.resto.model.RestaurantTable;
import vn.edu.ut.resto.model.enums.EOrderItemStatus;
import vn.edu.ut.resto.model.enums.EOrderStatus;
import vn.edu.ut.resto.model.enums.EOrderType;
import vn.edu.ut.resto.model.enums.ETableStatus;
import vn.edu.ut.resto.service.QrCodeService;
import vn.edu.ut.resto.service.impl.RestaurantTableServiceImpl;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DataJpaTest(showSql = false, properties = {
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import({RestaurantTableController.class, PosTableController.class,
        RestaurantTableServiceImpl.class, RestaurantTableMapper.class})
class RestaurantTableOrderSummaryTest {
    @Autowired private TestEntityManager entities;
    @Autowired private RestaurantTableController controller;
    @Autowired private PosTableController posController;
    @MockBean private QrCodeService qrCodeService;

    private MockMvc mvc;
    private RestaurantTable empty;
    private RestaurantTable first;
    private RestaurantTable second;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(controller, posController).build();
        empty = addTable("T-01", ETableStatus.AVAILABLE);
        first = addTable("T-02", ETableStatus.OCCUPIED);
        second = addTable("N-01", ETableStatus.OCCUPIED);

        // Đơn đã đóng không được tính
        addOrder(empty, EOrderStatus.COMPLETED, "2026-12-16T10:00", 90000, 3);
        addOrder(first, EOrderStatus.CANCELLED, "2026-12-16T13:00", 70000, 2);
        // Hai món (1 + 2 phần) trong cùng một đơn
        addOrder(first, EOrderStatus.PROCESSING, "2026-12-16T12:00", 65000, 1, 2);
        // Nếu có hai đơn đang mở thì lấy đơn mới nhất, giống trang Thu ngân
        addOrder(second, EOrderStatus.PENDING, "2026-12-16T11:00", 10000, 5);
        addOrder(second, EOrderStatus.AWAITING_PAYMENT, "2026-12-16T12:00", 50000, 1);
        entities.flush();
        entities.clear();
    }

    private RestaurantTable addTable(String number, ETableStatus status) {
        RestaurantTable table = new RestaurantTable();
        table.setTableNumber(number);
        table.setStatus(status);
        table.setQrToken("token-" + number);
        return entities.persist(table);
    }

    private void addOrder(RestaurantTable table, EOrderStatus status, String date,
                          double total, int... quantities) {
        Order order = new Order();
        order.setCreatedAt(LocalDateTime.parse(date));
        order.setOrderType(EOrderType.DINE_IN);
        order.setStatus(status);
        order.setTable(table);
        order.setTotalPrice(total);
        entities.persist(order);
        for (int quantity : quantities) {
            entities.persist(new OrderItem(1000D, quantity, null, EOrderItemStatus.PENDING, order, null));
        }
    }

    @Test
    void listsRealItemCountAndTotalOfActiveOrders() throws Exception {
        // Danh sách sắp theo ID giảm dần: second, first, empty
        mvc.perform(get("/api/admin/tables"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].tableNumber").value("N-01"))
                .andExpect(jsonPath("$.data.content[0].itemCount").value(1))
                .andExpect(jsonPath("$.data.content[0].currentTotal").value(50000.0))
                .andExpect(jsonPath("$.data.content[1].tableNumber").value("T-02"))
                .andExpect(jsonPath("$.data.content[1].itemCount").value(3))
                .andExpect(jsonPath("$.data.content[1].currentTotal").value(65000.0))
                .andExpect(jsonPath("$.data.content[2].tableNumber").value("T-01"))
                .andExpect(jsonPath("$.data.content[2].itemCount").value(0))
                .andExpect(jsonPath("$.data.content[2].currentTotal").value(0.0));
    }

    @Test
    void detailIncludesActiveOrder() throws Exception {
        mvc.perform(get("/api/admin/tables/" + first.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.itemCount").value(3))
                .andExpect(jsonPath("$.data.currentTotal").value(65000.0));
    }

    @Test
    void emptyPageAndPosResponseAreUnchanged() throws Exception {
        mvc.perform(get("/api/admin/tables").param("keyword", "khong-co"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
        mvc.perform(get("/api/tables"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].itemCount").doesNotExist());
    }
}
