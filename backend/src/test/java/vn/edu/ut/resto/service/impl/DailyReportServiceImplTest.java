package vn.edu.ut.resto.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.ut.resto.model.DailyReport;
import vn.edu.ut.resto.model.enums.EPaymentMethod;
import vn.edu.ut.resto.model.enums.EPaymentStatus;
import vn.edu.ut.resto.repository.DailyReportRepository;
import vn.edu.ut.resto.repository.OrderItemRepository;
import vn.edu.ut.resto.repository.PaymentRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DailyReportServiceImplTest {

    @Mock
    private DailyReportRepository dailyReportRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private DailyReportServiceImpl dailyReportService;

    @Test
    void syncDailyReport_aggregatesCashAndVietqrPaymentsAndItems() {
        LocalDate date = LocalDate.now().minusDays(1);

        List<Object[]> paymentAgg = List.of(
                new Object[]{EPaymentMethod.CASH, 3L, new BigDecimal("300000"), new BigDecimal("10000"), new BigDecimal("24000")},
                new Object[]{EPaymentMethod.VIETQR, 2L, new BigDecimal("200000"), BigDecimal.ZERO, new BigDecimal("16000")}
        );
        when(paymentRepository.aggregateByPaymentMethodInPaidRange(eq(EPaymentStatus.SUCCESS), any(), any()))
                .thenReturn(paymentAgg);
        when(orderItemRepository.sumSoldQuantityByPaidRange(eq(EPaymentStatus.SUCCESS), any(), any()))
                .thenReturn(12L);
        when(dailyReportRepository.findByReportDate(date)).thenReturn(Optional.empty());
        when(dailyReportRepository.save(any(DailyReport.class))).thenAnswer(inv -> inv.getArgument(0));

        DailyReport saved = dailyReportService.syncDailyReport(date);

        assertEquals(date, saved.getReportDate());
        assertEquals(new BigDecimal("500000.00"), saved.getTotalRevenue());
        assertEquals(5, saved.getTotalOrders());
        assertEquals(12, saved.getTotalItemsSold());
        assertEquals(new BigDecimal("300000.00"), saved.getCashRevenue());
        assertEquals(3, saved.getCashOrders());
        assertEquals(new BigDecimal("200000.00"), saved.getVietqrRevenue());
        assertEquals(2, saved.getVietqrOrders());
        assertEquals(new BigDecimal("10000.00"), saved.getTotalDiscount());
        assertEquals(new BigDecimal("40000.00"), saved.getTotalVat());
    }

    @Test
    void getOrSyncReportsInRange_backfillsMissingPastDaysInBatch() {
        LocalDate d1 = LocalDate.now().minusDays(2);
        LocalDate d2 = LocalDate.now().minusDays(1);

        DailyReport existingD1 = new DailyReport(d1);
        existingD1.setTotalRevenue(new BigDecimal("150000.00"));
        existingD1.setTotalOrders(2);

        when(dailyReportRepository.findByReportDateBetweenOrderByReportDateAsc(d1, d2))
                .thenReturn(List.of(existingD1));

        List<Object[]> paymentRows = List.<Object[]>of(
                new Object[]{LocalDateTime.of(d2, java.time.LocalTime.of(12, 0)), EPaymentMethod.VIETQR, new BigDecimal("250000"), BigDecimal.ZERO, BigDecimal.ZERO}
        );
        List<Object[]> itemRows = List.<Object[]>of(
                new Object[]{LocalDateTime.of(d2, java.time.LocalTime.of(12, 0)), 4}
        );

        when(paymentRepository.findPaidPaymentMetricsInRange(eq(EPaymentStatus.SUCCESS), any(), any()))
                .thenReturn(paymentRows);
        when(orderItemRepository.findSoldItemQuantitiesWithPaidAtInRange(eq(EPaymentStatus.SUCCESS), any(), any()))
                .thenReturn(itemRows);
        when(dailyReportRepository.findByReportDate(d2)).thenReturn(Optional.empty());
        when(dailyReportRepository.save(any(DailyReport.class))).thenAnswer(inv -> inv.getArgument(0));

        List<DailyReport> reports = dailyReportService.getOrSyncReportsInRange(d1, d2);

        assertEquals(2, reports.size());
        assertEquals(d1, reports.get(0).getReportDate());
        assertEquals(new BigDecimal("150000.00"), reports.get(0).getTotalRevenue());
        assertEquals(d2, reports.get(1).getReportDate());
        assertEquals(new BigDecimal("250000.00"), reports.get(1).getTotalRevenue());
        assertEquals(4, reports.get(1).getTotalItemsSold());
        assertEquals(1, reports.get(1).getVietqrOrders());
    }
}
