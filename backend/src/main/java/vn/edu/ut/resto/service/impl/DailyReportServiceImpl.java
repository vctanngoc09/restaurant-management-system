package vn.edu.ut.resto.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.exception.InvalidOperationException;
import vn.edu.ut.resto.model.DailyReport;
import vn.edu.ut.resto.model.enums.EPaymentMethod;
import vn.edu.ut.resto.model.enums.EPaymentStatus;
import vn.edu.ut.resto.repository.DailyReportRepository;
import vn.edu.ut.resto.repository.OrderItemRepository;
import vn.edu.ut.resto.repository.PaymentRepository;
import vn.edu.ut.resto.service.DailyReportService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class DailyReportServiceImpl implements DailyReportService {

    @Autowired
    private DailyReportRepository dailyReportRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Override
    @Transactional
    public DailyReport syncDailyReport(LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        if (targetDate.isAfter(LocalDate.now())) {
            throw new InvalidOperationException("Không thể đồng bộ báo cáo cho ngày trong tương lai.");
        }

        LocalDateTime start = targetDate.atStartOfDay();
        LocalDateTime end = targetDate.plusDays(1).atStartOfDay();

        List<Object[]> paymentRows = paymentRepository.aggregateByPaymentMethodInPaidRange(
                EPaymentStatus.SUCCESS,
                start,
                end
        );

        Long itemsSold = orderItemRepository.sumSoldQuantityByPaidRange(
                EPaymentStatus.SUCCESS,
                start,
                end
        );

        DayAccumulator acc = new DayAccumulator();
        acc.totalItemsSold = itemsSold != null ? itemsSold.intValue() : 0;

        for (Object[] row : paymentRows) {
            EPaymentMethod method = (EPaymentMethod) row[0];
            int count = toInt(row[1]);
            BigDecimal amount = toBigDecimal(row[2]);
            BigDecimal discount = toBigDecimal(row[3]);
            BigDecimal vat = toBigDecimal(row[4]);

            acc.totalOrders += count;
            acc.totalRevenue = acc.totalRevenue.add(amount);
            acc.totalDiscount = acc.totalDiscount.add(discount);
            acc.totalVat = acc.totalVat.add(vat);

            if (method == EPaymentMethod.CASH) {
                acc.cashOrders += count;
                acc.cashRevenue = acc.cashRevenue.add(amount);
            } else if (method == EPaymentMethod.VIETQR) {
                acc.vietqrOrders += count;
                acc.vietqrRevenue = acc.vietqrRevenue.add(amount);
            }
        }

        return upsertReport(targetDate, acc);
    }

    @Override
    @Transactional
    public List<DailyReport> getOrSyncReportsInRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new InvalidOperationException("Ngày bắt đầu và ngày kết thúc không được để trống.");
        }
        if (startDate.isAfter(endDate)) {
            throw new InvalidOperationException("Ngày bắt đầu không được lớn hơn ngày kết thúc.");
        }

        LocalDate today = LocalDate.now();
        if (startDate.isAfter(today)) {
            return Collections.emptyList();
        }

        LocalDate effectiveEnd = endDate.isAfter(today) ? today : endDate;

        List<DailyReport> existingList = dailyReportRepository
                .findByReportDateBetweenOrderByReportDateAsc(startDate, effectiveEnd);

        Map<LocalDate, DailyReport> reportMap = new LinkedHashMap<>();
        for (DailyReport report : existingList) {
            reportMap.put(report.getReportDate(), report);
        }

        // Collect dates that need syncing: any missing past date + today (always refreshed)
        List<LocalDate> datesToSync = new ArrayList<>();
        for (LocalDate cursor = startDate; !cursor.isAfter(effectiveEnd); cursor = cursor.plusDays(1)) {
            if (!reportMap.containsKey(cursor) || cursor.equals(today)) {
                datesToSync.add(cursor);
            }
        }

        if (!datesToSync.isEmpty()) {
            LocalDate syncMin = datesToSync.get(0);
            LocalDate syncMax = datesToSync.get(datesToSync.size() - 1);
            Set<LocalDate> syncDateSet = new HashSet<>(datesToSync);

            LocalDateTime rangeStart = syncMin.atStartOfDay();
            LocalDateTime rangeEnd = syncMax.plusDays(1).atStartOfDay();

            Map<LocalDate, DayAccumulator> accumulators = new HashMap<>();
            for (LocalDate d : datesToSync) {
                accumulators.put(d, new DayAccumulator());
            }

            List<Object[]> paymentMetrics = paymentRepository.findPaidPaymentMetricsInRange(
                    EPaymentStatus.SUCCESS,
                    rangeStart,
                    rangeEnd
            );

            for (Object[] row : paymentMetrics) {
                LocalDateTime paidAt = (LocalDateTime) row[0];
                if (paidAt == null) {
                    continue;
                }
                LocalDate paidDate = paidAt.toLocalDate();
                if (!syncDateSet.contains(paidDate)) {
                    continue;
                }

                EPaymentMethod method = (EPaymentMethod) row[1];
                BigDecimal amount = toBigDecimal(row[2]);
                BigDecimal discount = toBigDecimal(row[3]);
                BigDecimal vat = toBigDecimal(row[4]);

                DayAccumulator acc = accumulators.get(paidDate);
                acc.totalOrders += 1;
                acc.totalRevenue = acc.totalRevenue.add(amount);
                acc.totalDiscount = acc.totalDiscount.add(discount);
                acc.totalVat = acc.totalVat.add(vat);

                if (method == EPaymentMethod.CASH) {
                    acc.cashOrders += 1;
                    acc.cashRevenue = acc.cashRevenue.add(amount);
                } else if (method == EPaymentMethod.VIETQR) {
                    acc.vietqrOrders += 1;
                    acc.vietqrRevenue = acc.vietqrRevenue.add(amount);
                }
            }

            List<Object[]> itemRows = orderItemRepository.findSoldItemQuantitiesWithPaidAtInRange(
                    EPaymentStatus.SUCCESS,
                    rangeStart,
                    rangeEnd
            );

            for (Object[] row : itemRows) {
                LocalDateTime paidAt = (LocalDateTime) row[0];
                if (paidAt == null) {
                    continue;
                }
                LocalDate paidDate = paidAt.toLocalDate();
                if (!syncDateSet.contains(paidDate)) {
                    continue;
                }
                int qty = toInt(row[1]);
                accumulators.get(paidDate).totalItemsSold += qty;
            }

            for (LocalDate d : datesToSync) {
                DailyReport saved = upsertReport(d, accumulators.get(d));
                reportMap.put(d, saved);
            }
        }

        List<DailyReport> orderedResult = new ArrayList<>();
        for (LocalDate cursor = startDate; !cursor.isAfter(effectiveEnd); cursor = cursor.plusDays(1)) {
            DailyReport report = reportMap.get(cursor);
            if (report != null) {
                orderedResult.add(report);
            }
        }
        return orderedResult;
    }

    private DailyReport upsertReport(LocalDate date, DayAccumulator acc) {
        DailyReport report = dailyReportRepository
                .findByReportDate(date)
                .orElseGet(() -> new DailyReport(date));

        applyAccumulator(report, acc);

        try {
            return dailyReportRepository.save(report);
        } catch (DataIntegrityViolationException ex) {
            DailyReport existing = dailyReportRepository
                    .findByReportDate(date)
                    .orElseThrow(() -> ex);
            applyAccumulator(existing, acc);
            return dailyReportRepository.save(existing);
        }
    }

    private void applyAccumulator(DailyReport report, DayAccumulator acc) {
        report.setTotalRevenue(acc.totalRevenue.setScale(2, RoundingMode.HALF_UP));
        report.setTotalOrders(acc.totalOrders);
        report.setTotalItemsSold(acc.totalItemsSold);
        report.setCashRevenue(acc.cashRevenue.setScale(2, RoundingMode.HALF_UP));
        report.setCashOrders(acc.cashOrders);
        report.setVietqrRevenue(acc.vietqrRevenue.setScale(2, RoundingMode.HALF_UP));
        report.setVietqrOrders(acc.vietqrOrders);
        report.setTotalDiscount(acc.totalDiscount.setScale(2, RoundingMode.HALF_UP));
        report.setTotalVat(acc.totalVat.setScale(2, RoundingMode.HALF_UP));
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        if (value instanceof Number num) {
            return BigDecimal.valueOf(num.doubleValue());
        }
        return new BigDecimal(value.toString());
    }

    private int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number num) {
            return num.intValue();
        }
        return Integer.parseInt(value.toString());
    }

    private static class DayAccumulator {
        BigDecimal totalRevenue = BigDecimal.ZERO;
        int totalOrders = 0;
        int totalItemsSold = 0;
        BigDecimal cashRevenue = BigDecimal.ZERO;
        int cashOrders = 0;
        BigDecimal vietqrRevenue = BigDecimal.ZERO;
        int vietqrOrders = 0;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal totalVat = BigDecimal.ZERO;
    }
}
