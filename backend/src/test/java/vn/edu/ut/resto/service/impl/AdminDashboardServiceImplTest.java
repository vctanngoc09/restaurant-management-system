package vn.edu.ut.resto.service.impl;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import vn.edu.ut.resto.dto.response.dashboard.DashboardOverviewResponse;
import vn.edu.ut.resto.dto.response.dashboard.DashboardRevenueChartResponse;
import vn.edu.ut.resto.model.DailyReport;
import vn.edu.ut.resto.model.enums.EDashboardTimeframe;
import vn.edu.ut.resto.model.enums.EPaymentMethod;
import vn.edu.ut.resto.model.enums.EPaymentStatus;
import vn.edu.ut.resto.model.enums.ETableStatus;
import vn.edu.ut.resto.repository.OrderItemRepository;
import vn.edu.ut.resto.repository.OrderRepository;
import vn.edu.ut.resto.repository.PaymentRepository;
import vn.edu.ut.resto.repository.RestaurantTableRepository;
import vn.edu.ut.resto.service.DailyReportService;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceImplTest {

    @Mock
    private DailyReportService dailyReportService;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private RestaurantTableRepository tableRepository;

    @InjectMocks
    private AdminDashboardServiceImpl dashboardService;

    @Test
    void getOverview_combinesSummaryTopProductsAndCashVietqrRatio() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 7);

        DailyReport day1 = report(LocalDate.of(2026, 12, 1), 600_000, 6, 15, 360_000, 4, 240_000, 2);
        DailyReport day2 = report(LocalDate.of(2026, 12, 2), 400_000, 4, 10, 240_000, 2, 160_000, 2);
        DailyReport prevDay = report(LocalDate.of(2026, 11, 28), 800_000, 8, 20, 500_000, 5, 300_000, 3);

        when(dailyReportService.getOrSyncReportsInRange(start, end))
                .thenReturn(List.of(day1, day2));
        when(dailyReportService.getOrSyncReportsInRange(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 30)))
                .thenReturn(List.of(prevDay));

        when(orderRepository.countByStatusIn(anyCollection())).thenReturn(3L);
        when(tableRepository.countByStatus(ETableStatus.OCCUPIED)).thenReturn(4L);
        when(tableRepository.countByStatus(ETableStatus.AVAILABLE)).thenReturn(4L);

        List<Object[]> topSelling = List.of(
                new Object[]{1L, "Trà Đá", null, 30L, 150_000.0},
                new Object[]{2L, "Hủ Tiếu Nam Vang", "img.png", 18L, 810_000.0}
        );
        List<Object[]> topRevenue = List.<Object[]>of(
                new Object[]{2L, "Hủ Tiếu Nam Vang", "img.png", 18L, 810_000.0}
        );

        when(orderItemRepository.findTopSellingProductsByPaidRange(
                eq(EPaymentStatus.SUCCESS), any(), any(), any(Pageable.class)))
                .thenReturn(topSelling);
        when(orderItemRepository.findTopRevenueProductsByPaidRange(
                eq(EPaymentStatus.SUCCESS), any(), any(), any(Pageable.class)))
                .thenReturn(topRevenue);

        DashboardOverviewResponse overview = dashboardService.getOverview(start, end, 5);

        assertEquals(7L, overview.getDayCount());
        assertEquals(new BigDecimal("1000000.00"), overview.getSummary().getTotalRevenue());
        assertEquals(25.0, overview.getSummary().getRevenueGrowthPercent());
        assertEquals(10, overview.getSummary().getTotalOrders());
        assertEquals(3L, overview.getSummary().getActiveOrders());
        assertEquals(new BigDecimal("100000"), overview.getSummary().getAverageBill());
        assertEquals(2.5, overview.getSummary().getAverageItemsPerOrder());
        assertEquals(4L, overview.getSummary().getOccupiedTables());
        assertEquals(8L, overview.getSummary().getTotalTables());
        assertEquals(50.0, overview.getSummary().getOccupancyRate());

        // Top products & highest revenue dish
        assertEquals(2, overview.getTopProducts().getItems().size());
        assertEquals("Trà Đá", overview.getTopProducts().getItems().get(0).getName());
        assertNotNull(overview.getTopProducts().getHighestRevenueProduct());
        assertEquals("Hủ Tiếu Nam Vang", overview.getTopProducts().getHighestRevenueProduct().getName());

        // Payment ratio: ONLY CASH and VIETQR
        assertEquals(2, overview.getPaymentRatio().getMethods().size());
        assertEquals(EPaymentMethod.CASH, overview.getPaymentRatio().getMethods().get(0).getMethod());
        assertEquals(60.0, overview.getPaymentRatio().getMethods().get(0).getRevenuePercentage());
        assertEquals(EPaymentMethod.VIETQR, overview.getPaymentRatio().getMethods().get(1).getMethod());
        assertEquals(40.0, overview.getPaymentRatio().getMethods().get(1).getRevenuePercentage());
    }

    @Test
    void getRevenueChart_hourlyDetectsPeakHoursAndMonthlyAggregatesDailyReports() {
        LocalDate today = LocalDate.of(2026, 12, 11);
        List<Object[]> paidMetrics = List.of(
                new Object[]{LocalDateTime.of(2026, 12, 11, 12, 15), EPaymentMethod.CASH, new BigDecimal("500000"), BigDecimal.ZERO, BigDecimal.ZERO},
                new Object[]{LocalDateTime.of(2026, 12, 11, 18, 30), EPaymentMethod.VIETQR, new BigDecimal("800000"), BigDecimal.ZERO, BigDecimal.ZERO},
                new Object[]{LocalDateTime.of(2026, 12, 11, 8, 10), EPaymentMethod.CASH, new BigDecimal("100000"), BigDecimal.ZERO, BigDecimal.ZERO}
        );
        when(paymentRepository.findPaidPaymentMetricsInRange(eq(EPaymentStatus.SUCCESS), any(), any()))
                .thenReturn(paidMetrics);

        DashboardRevenueChartResponse hourly = dashboardService.getRevenueChart(
                EDashboardTimeframe.HOURLY, today, null, null, null
        );
        assertEquals(new BigDecimal("1400000.00"), hourly.getTotalRevenue());
        assertEquals(3, hourly.getTotalOrders());
        assertEquals(2, hourly.getPeakHours().size());
        assertEquals("12:00", hourly.getPeakHours().get(0).getStartHour());
        assertEquals("18:00", hourly.getPeakHours().get(1).getStartHour());

        // Monthly aggregation from DailyReport
        DailyReport jan = report(LocalDate.of(2026, 1, 10), 1_000_000, 10, 20, 600_000, 6, 400_000, 4);
        DailyReport dec = report(LocalDate.of(2026, 12, 11), 2_500_000, 25, 50, 1_500_000, 15, 1_000_000, 10);
        when(dailyReportService.getOrSyncReportsInRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(jan, dec));

        DashboardRevenueChartResponse monthly = dashboardService.getRevenueChart(
                EDashboardTimeframe.MONTHLY, null, null, null, 2026
        );
        assertEquals(12, monthly.getPoints().size());
        assertEquals(new BigDecimal("1000000.00"), monthly.getPoints().get(0).getRevenue());
        assertEquals(new BigDecimal("2500000.00"), monthly.getPoints().get(11).getRevenue());
        assertEquals(new BigDecimal("3500000.00"), monthly.getTotalRevenue());
    }

    @Test
    void exportDashboardExcel_producesValidWorkbookWithThreeSheets() throws Exception {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 2);

        when(dailyReportService.getOrSyncReportsInRange(start, end))
                .thenReturn(List.of(
                        report(start, 500_000, 5, 12, 300_000, 3, 200_000, 2)
                ));
        when(orderItemRepository.findTopSellingProductsByPaidRange(eq(EPaymentStatus.SUCCESS), any(), any(), any(Pageable.class)))
                .thenReturn(List.<Object[]>of(new Object[]{1L, "Hủ Tiếu Nam Vang", null, 10L, 450_000.0}));
        when(orderItemRepository.findTopRevenueProductsByPaidRange(eq(EPaymentStatus.SUCCESS), any(), any(), any(Pageable.class)))
                .thenReturn(List.<Object[]>of(new Object[]{1L, "Hủ Tiếu Nam Vang", null, 10L, 450_000.0}));

        byte[] xlsxBytes = dashboardService.exportDashboardExcel(start, end);
        assertTrue(xlsxBytes.length > 0);

        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsxBytes))) {
            assertEquals(3, wb.getNumberOfSheets());
            assertEquals("Doanh thu theo ngay", wb.getSheetAt(0).getSheetName());
            assertEquals("Top mon ban chay", wb.getSheetAt(1).getSheetName());
            assertEquals("Phuong thuc thanh toan", wb.getSheetAt(2).getSheetName());
            // Header + CASH + VIETQR = 3 rows (lastRowNum == 2)
            assertEquals(2, wb.getSheetAt(2).getLastRowNum());
        }
    }

    private DailyReport report(
            LocalDate date,
            double totalRev, int totalOrd, int items,
            double cashRev, int cashOrd,
            double vietqrRev, int vietqrOrd
    ) {
        DailyReport r = new DailyReport(date);
        r.setTotalRevenue(BigDecimal.valueOf(totalRev));
        r.setTotalOrders(totalOrd);
        r.setTotalItemsSold(items);
        r.setCashRevenue(BigDecimal.valueOf(cashRev));
        r.setCashOrders(cashOrd);
        r.setVietqrRevenue(BigDecimal.valueOf(vietqrRev));
        r.setVietqrOrders(vietqrOrd);
        return r;
    }
}
