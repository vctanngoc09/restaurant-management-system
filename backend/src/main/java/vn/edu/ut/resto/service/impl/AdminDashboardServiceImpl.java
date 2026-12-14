package vn.edu.ut.resto.service.impl;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.dto.response.dashboard.*;
import vn.edu.ut.resto.exception.InvalidOperationException;
import vn.edu.ut.resto.model.DailyReport;
import vn.edu.ut.resto.model.enums.*;
import vn.edu.ut.resto.repository.OrderItemRepository;
import vn.edu.ut.resto.repository.OrderRepository;
import vn.edu.ut.resto.repository.PaymentRepository;
import vn.edu.ut.resto.repository.RestaurantTableRepository;
import vn.edu.ut.resto.service.AdminDashboardService;
import vn.edu.ut.resto.service.DailyReportService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private static final List<EOrderStatus> ACTIVE_ORDER_STATUSES = List.of(
            EOrderStatus.PENDING,
            EOrderStatus.PROCESSING,
            EOrderStatus.AWAITING_PAYMENT
    );

    private static final DateTimeFormatter SHORT_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FULL_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Autowired
    private DailyReportService dailyReportService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private RestaurantTableRepository tableRepository;

    // ==================================================
    // 1. OVERVIEW (KPI SUMMARY + TOP PRODUCTS + PAYMENT RATIO)
    // ==================================================

    @Override
    @Transactional
    public DashboardOverviewResponse getOverview(LocalDate startDate, LocalDate endDate, int topLimit) {
        LocalDate[] range = resolveDateRange(startDate, endDate, LocalDate.now(), LocalDate.now());
        LocalDate start = range[0];
        LocalDate end = range[1];
        long dayCount = ChronoUnit.DAYS.between(start, end) + 1;

        int safeTopLimit = Math.max(1, Math.min(topLimit, 50));

        // Current period aggregated from DailyReport (past from DB, today synced live)
        List<DailyReport> currentReports = dailyReportService.getOrSyncReportsInRange(start, end);
        PeriodTotals current = sumReports(currentReports);

        // Previous period of equal length (for 1 day -> yesterday; for 7 days -> previous 7 days)
        LocalDate prevEnd = start.minusDays(1);
        LocalDate prevStart = prevEnd.minusDays(dayCount - 1);
        List<DailyReport> prevReports = dailyReportService.getOrSyncReportsInRange(prevStart, prevEnd);
        PeriodTotals previous = sumReports(prevReports);

        double revenueGrowth = calculateGrowthPercent(current.totalRevenue, previous.totalRevenue);

        BigDecimal averageBill = current.totalOrders > 0
                ? current.totalRevenue.divide(BigDecimal.valueOf(current.totalOrders), 0, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        double averageItems = current.totalOrders > 0
                ? round1((double) current.totalItemsSold / current.totalOrders)
                : 0.0;

        long activeOrders = orderRepository.countByStatusIn(ACTIVE_ORDER_STATUSES);
        long occupiedTables = tableRepository.countByStatus(ETableStatus.OCCUPIED);
        long availableTables = tableRepository.countByStatus(ETableStatus.AVAILABLE);
        long totalTables = occupiedTables + availableTables;
        double occupancyRate = totalTables > 0
                ? round1((occupiedTables * 100.0) / totalTables)
                : 0.0;

        DashboardSummaryResponse summary = DashboardSummaryResponse.builder()
                .totalRevenue(current.totalRevenue)
                .previousPeriodRevenue(previous.totalRevenue)
                .revenueGrowthPercent(revenueGrowth)
                .totalOrders(current.totalOrders)
                .activeOrders(activeOrders)
                .averageBill(averageBill)
                .averageItemsPerOrder(averageItems)
                .occupiedTables(occupiedTables)
                .availableTables(availableTables)
                .totalTables(totalTables)
                .occupancyRate(occupancyRate)
                .build();

        DashboardTopProductsResponse topProducts = buildTopProducts(start, end, safeTopLimit);
        DashboardPaymentRatioResponse paymentRatio = buildPaymentRatio(current);

        return DashboardOverviewResponse.builder()
                .startDate(start)
                .endDate(end)
                .dayCount(dayCount)
                .summary(summary)
                .topProducts(topProducts)
                .paymentRatio(paymentRatio)
                .build();
    }

    // ==================================================
    // 2. REVENUE CHART (HOURLY / WEEKLY / MONTHLY)
    // ==================================================

    @Override
    @Transactional
    public DashboardRevenueChartResponse getRevenueChart(
            EDashboardTimeframe timeframe,
            LocalDate date,
            LocalDate startDate,
            LocalDate endDate,
            Integer year
    ) {
        EDashboardTimeframe effectiveTimeframe = timeframe != null ? timeframe : EDashboardTimeframe.HOURLY;

        return switch (effectiveTimeframe) {
            case HOURLY -> buildHourlyChart(date != null ? date : LocalDate.now());
            case WEEKLY -> buildWeeklyChart(startDate, endDate);
            case MONTHLY -> buildMonthlyChart(year != null ? year : LocalDate.now().getYear());
        };
    }

    // ==================================================
    // 3. DAILY REPORTS LIST & MANUAL SYNC
    // ==================================================

    @Override
    @Transactional
    public List<DailyReportResponse> getDailyReports(LocalDate startDate, LocalDate endDate) {
        LocalDate today = LocalDate.now();
        LocalDate[] range = resolveDateRange(startDate, endDate, today.minusDays(6), today);
        return dailyReportService.getOrSyncReportsInRange(range[0], range[1])
                .stream()
                .map(this::toDailyReportResponse)
                .toList();
    }

    @Override
    @Transactional
    public DailyReportResponse syncDailyReport(LocalDate date) {
        DailyReport report = dailyReportService.syncDailyReport(date != null ? date : LocalDate.now());
        return toDailyReportResponse(report);
    }

    // ==================================================
    // 4. EXCEL EXPORT (.xlsx)
    // ==================================================

    @Override
    @Transactional
    public byte[] exportDashboardExcel(LocalDate startDate, LocalDate endDate) {
        LocalDate today = LocalDate.now();
        LocalDate[] range = resolveDateRange(startDate, endDate, today.minusDays(6), today);
        LocalDate start = range[0];
        LocalDate end = range[1];

        List<DailyReport> reports = dailyReportService.getOrSyncReportsInRange(start, end);
        PeriodTotals totals = sumReports(reports);
        DashboardTopProductsResponse topProducts = buildTopProducts(start, end, 20);
        DashboardPaymentRatioResponse paymentRatio = buildPaymentRatio(totals);

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle titleStyle = createTitleStyle(workbook);
            CellStyle currencyStyle = createCurrencyStyle(workbook);

            // Sheet 1: Tong quan & Doanh thu theo ngay
            Sheet overviewSheet = workbook.createSheet("Doanh thu theo ngay");
            int rowIdx = 0;

            Row titleRow = overviewSheet.createRow(rowIdx++);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(
                    "BÁO CÁO DOANH THU (" + start.format(FULL_DATE_FORMAT) + " - " + end.format(FULL_DATE_FORMAT) + ")"
            );
            titleCell.setCellStyle(titleStyle);

            rowIdx++; // empty row

            String[] dailyHeaders = {
                    "Ngày", "Tổng đơn", "Tổng món bán", "Tổng doanh thu (VNĐ)",
                    "Tiền mặt (VNĐ)", "Đơn tiền mặt", "VietQR (VNĐ)", "Đơn VietQR",
                    "Giảm giá (VNĐ)", "Thuế VAT (VNĐ)"
            };
            Row headerRow = overviewSheet.createRow(rowIdx++);
            for (int i = 0; i < dailyHeaders.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(dailyHeaders[i]);
                cell.setCellStyle(headerStyle);
            }

            for (DailyReport report : reports) {
                Row row = overviewSheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(report.getReportDate().format(FULL_DATE_FORMAT));
                row.createCell(1).setCellValue(report.getTotalOrders());
                row.createCell(2).setCellValue(report.getTotalItemsSold());
                setCurrencyCell(row.createCell(3), report.getTotalRevenue(), currencyStyle);
                setCurrencyCell(row.createCell(4), report.getCashRevenue(), currencyStyle);
                row.createCell(5).setCellValue(report.getCashOrders());
                setCurrencyCell(row.createCell(6), report.getVietqrRevenue(), currencyStyle);
                row.createCell(7).setCellValue(report.getVietqrOrders());
                setCurrencyCell(row.createCell(8), report.getTotalDiscount(), currencyStyle);
                setCurrencyCell(row.createCell(9), report.getTotalVat(), currencyStyle);
            }

            Row totalRow = overviewSheet.createRow(rowIdx);
            Cell totalLabel = totalRow.createCell(0);
            totalLabel.setCellValue("TỔNG CỘNG");
            totalLabel.setCellStyle(headerStyle);
            totalRow.createCell(1).setCellValue(totals.totalOrders);
            totalRow.createCell(2).setCellValue(totals.totalItemsSold);
            setCurrencyCell(totalRow.createCell(3), totals.totalRevenue, currencyStyle);
            setCurrencyCell(totalRow.createCell(4), totals.cashRevenue, currencyStyle);
            totalRow.createCell(5).setCellValue(totals.cashOrders);
            setCurrencyCell(totalRow.createCell(6), totals.vietqrRevenue, currencyStyle);
            totalRow.createCell(7).setCellValue(totals.vietqrOrders);
            setCurrencyCell(totalRow.createCell(8), totals.totalDiscount, currencyStyle);
            setCurrencyCell(totalRow.createCell(9), totals.totalVat, currencyStyle);

            int[] dailyWidths = {14, 12, 15, 22, 18, 15, 18, 14, 18, 18};
            for (int i = 0; i < dailyWidths.length; i++) {
                overviewSheet.setColumnWidth(i, dailyWidths[i] * 256);
            }

            // Sheet 2: Top mon ban chay
            Sheet topSheet = workbook.createSheet("Top mon ban chay");
            String[] topHeaders = {"Hạng", "Mã món", "Tên món", "Số lượng bán", "Doanh thu (VNĐ)"};
            Row topHeaderRow = topSheet.createRow(0);
            for (int i = 0; i < topHeaders.length; i++) {
                Cell cell = topHeaderRow.createCell(i);
                cell.setCellValue(topHeaders[i]);
                cell.setCellStyle(headerStyle);
            }

            int rank = 1;
            for (TopSellingProductResponse item : topProducts.getItems()) {
                Row row = topSheet.createRow(rank);
                row.createCell(0).setCellValue(rank);
                row.createCell(1).setCellValue(item.getProductId());
                row.createCell(2).setCellValue(item.getName());
                row.createCell(3).setCellValue(item.getQuantitySold());
                setCurrencyCell(row.createCell(4), item.getRevenue(), currencyStyle);
                rank++;
            }
            int[] topWidths = {8, 12, 32, 15, 22};
            for (int i = 0; i < topWidths.length; i++) {
                topSheet.setColumnWidth(i, topWidths[i] * 256);
            }

            // Sheet 3: Phuong thuc thanh toan (CASH & VIETQR)
            Sheet paymentSheet = workbook.createSheet("Phuong thuc thanh toan");
            String[] payHeaders = {"Phương thức", "Số đơn", "Tỷ lệ đơn (%)", "Doanh thu (VNĐ)", "Tỷ lệ doanh thu (%)"};
            Row payHeaderRow = paymentSheet.createRow(0);
            for (int i = 0; i < payHeaders.length; i++) {
                Cell cell = payHeaderRow.createCell(i);
                cell.setCellValue(payHeaders[i]);
                cell.setCellStyle(headerStyle);
            }

            int pRowIdx = 1;
            for (PaymentMethodStatResponse stat : paymentRatio.getMethods()) {
                Row row = paymentSheet.createRow(pRowIdx++);
                row.createCell(0).setCellValue(stat.getName());
                row.createCell(1).setCellValue(stat.getOrderCount());
                row.createCell(2).setCellValue(stat.getOrderPercentage());
                setCurrencyCell(row.createCell(3), stat.getAmount(), currencyStyle);
                row.createCell(4).setCellValue(stat.getRevenuePercentage());
            }
            int[] payWidths = {24, 12, 16, 22, 20};
            for (int i = 0; i < payWidths.length; i++) {
                paymentSheet.setColumnWidth(i, payWidths[i] * 256);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Không thể xuất báo cáo Excel.", e);
        }
    }

    // ==================================================
    // INTERNAL HELPERS
    // ==================================================

    private DashboardTopProductsResponse buildTopProducts(LocalDate start, LocalDate end, int limit) {
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endTime = end.plusDays(1).atStartOfDay();

        List<Object[]> topRows = orderItemRepository.findTopSellingProductsByPaidRange(
                EPaymentStatus.SUCCESS,
                startTime,
                endTime,
                PageRequest.of(0, limit)
        );

        List<TopSellingProductResponse> items = topRows.stream()
                .map(this::mapTopProduct)
                .toList();

        List<Object[]> topRevenueRows = orderItemRepository.findTopRevenueProductsByPaidRange(
                EPaymentStatus.SUCCESS,
                startTime,
                endTime,
                PageRequest.of(0, 1)
        );

        TopSellingProductResponse highestRevenue = topRevenueRows.isEmpty()
                ? null
                : mapTopProduct(topRevenueRows.get(0));

        return DashboardTopProductsResponse.builder()
                .items(items)
                .highestRevenueProduct(highestRevenue)
                .build();
    }

    private TopSellingProductResponse mapTopProduct(Object[] row) {
        Long productId = row[0] != null ? ((Number) row[0]).longValue() : null;
        String name = row[1] != null ? row[1].toString() : "";
        String imageUrl = row[2] != null ? row[2].toString() : null;
        Long quantity = row[3] != null ? ((Number) row[3]).longValue() : 0L;
        BigDecimal revenue = toBigDecimal(row[4]).setScale(2, RoundingMode.HALF_UP);

        return TopSellingProductResponse.builder()
                .productId(productId)
                .name(name)
                .imageUrl(imageUrl)
                .quantitySold(quantity)
                .revenue(revenue)
                .build();
    }

    private DashboardPaymentRatioResponse buildPaymentRatio(PeriodTotals totals) {
        BigDecimal totalRevenue = totals.totalRevenue;
        long totalOrders = totals.totalOrders;

        double cashRevenuePct = 0.0;
        double vietqrRevenuePct = 0.0;
        if (totalRevenue.compareTo(BigDecimal.ZERO) > 0) {
            cashRevenuePct = round1(
                    totals.cashRevenue
                            .multiply(BigDecimal.valueOf(100))
                            .divide(totalRevenue, 4, RoundingMode.HALF_UP)
                            .doubleValue()
            );
            vietqrRevenuePct = round1(100.0 - cashRevenuePct);
        }

        double cashOrderPct = 0.0;
        double vietqrOrderPct = 0.0;
        if (totalOrders > 0) {
            cashOrderPct = round1((totals.cashOrders * 100.0) / totalOrders);
            vietqrOrderPct = round1(100.0 - cashOrderPct);
        }

        PaymentMethodStatResponse cashStat = PaymentMethodStatResponse.builder()
                .method(EPaymentMethod.CASH)
                .id("cash")
                .name("Tiền Mặt")
                .englishName("Cash")
                .description("Thanh toán trực tiếp tại két")
                .amount(totals.cashRevenue)
                .orderCount((long) totals.cashOrders)
                .revenuePercentage(cashRevenuePct)
                .orderPercentage(cashOrderPct)
                .build();

        PaymentMethodStatResponse vietqrStat = PaymentMethodStatResponse.builder()
                .method(EPaymentMethod.VIETQR)
                .id("vietqr")
                .name("Chuyển Khoản VietQR")
                .englishName("")
                .description("Mã QR tự động khớp lệnh")
                .amount(totals.vietqrRevenue)
                .orderCount((long) totals.vietqrOrders)
                .revenuePercentage(vietqrRevenuePct)
                .orderPercentage(vietqrOrderPct)
                .build();

        return DashboardPaymentRatioResponse.builder()
                .totalRevenue(totalRevenue)
                .totalOrders(totalOrders)
                .methods(List.of(cashStat, vietqrStat))
                .build();
    }

    private DashboardRevenueChartResponse buildHourlyChart(LocalDate targetDate) {
        LocalDateTime start = targetDate.atStartOfDay();
        LocalDateTime end = targetDate.plusDays(1).atStartOfDay();

        List<Object[]> paymentRows = paymentRepository.findPaidPaymentMetricsInRange(
                EPaymentStatus.SUCCESS,
                start,
                end
        );

        // 2-hour buckets: 00, 02, 04, ..., 22
        Map<Integer, BigDecimal> bucketRevenue = new TreeMap<>();
        Map<Integer, Integer> bucketOrders = new TreeMap<>();

        // Always show standard operating hours 06:00 -> 22:00
        for (int h = 6; h <= 22; h += 2) {
            bucketRevenue.put(h, BigDecimal.ZERO);
            bucketOrders.put(h, 0);
        }

        BigDecimal totalRevenue = BigDecimal.ZERO;
        int totalOrders = 0;

        for (Object[] row : paymentRows) {
            LocalDateTime paidAt = (LocalDateTime) row[0];
            if (paidAt == null) {
                continue;
            }
            BigDecimal amount = toBigDecimal(row[2]);
            int bucketStart = (paidAt.getHour() / 2) * 2;

            bucketRevenue.merge(bucketStart, amount, BigDecimal::add);
            bucketOrders.merge(bucketStart, 1, Integer::sum);

            totalRevenue = totalRevenue.add(amount);
            totalOrders += 1;
        }

        List<RevenueChartPointResponse> points = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal> entry : bucketRevenue.entrySet()) {
            int h = entry.getKey();
            String label = String.format("%02d:00", h);
            points.add(RevenueChartPointResponse.builder()
                    .key(String.format("%02d", h))
                    .label(label)
                    .revenue(entry.getValue().setScale(2, RoundingMode.HALF_UP))
                    .orders(bucketOrders.getOrDefault(h, 0))
                    .build());
        }

        // Top 2 peak 2-hour ranges (with revenue > 0), sorted chronologically
        List<PeakHourRangeResponse> peakHours = bucketRevenue.entrySet().stream()
                .filter(e -> e.getValue().compareTo(BigDecimal.ZERO) > 0)
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(2)
                .sorted(Comparator.comparingInt(Map.Entry::getKey))
                .map(e -> {
                    int h = e.getKey();
                    int endH = Math.min(24, h + 2);
                    return PeakHourRangeResponse.builder()
                            .startHour(String.format("%02d:00", h))
                            .endHour(String.format("%02d:00", endH))
                            .revenue(e.getValue().setScale(2, RoundingMode.HALF_UP))
                            .orders(bucketOrders.getOrDefault(h, 0))
                            .build();
                })
                .toList();

        return DashboardRevenueChartResponse.builder()
                .timeframe(EDashboardTimeframe.HOURLY)
                .startDate(targetDate)
                .endDate(targetDate)
                .totalRevenue(totalRevenue.setScale(2, RoundingMode.HALF_UP))
                .totalOrders(totalOrders)
                .points(points)
                .peakHours(peakHours)
                .build();
    }

    private DashboardRevenueChartResponse buildWeeklyChart(LocalDate startDate, LocalDate endDate) {
        LocalDate today = LocalDate.now();
        LocalDate end = endDate != null ? endDate : today;
        LocalDate start = startDate != null ? startDate : end.minusDays(6);

        if (start.isAfter(end)) {
            throw new InvalidOperationException("Ngày bắt đầu không được lớn hơn ngày kết thúc.");
        }

        long dayCount = ChronoUnit.DAYS.between(start, end) + 1;
        List<DailyReport> reports = dailyReportService.getOrSyncReportsInRange(start, end);

        Map<LocalDate, DailyReport> reportMap = new HashMap<>();
        for (DailyReport report : reports) {
            reportMap.put(report.getReportDate(), report);
        }

        List<RevenueChartPointResponse> points = new ArrayList<>();
        BigDecimal totalRevenue = BigDecimal.ZERO;
        int totalOrders = 0;

        for (LocalDate cursor = start; !cursor.isAfter(end); cursor = cursor.plusDays(1)) {
            DailyReport r = reportMap.get(cursor);
            BigDecimal rev = r != null ? r.getTotalRevenue() : BigDecimal.ZERO;
            int ord = r != null ? r.getTotalOrders() : 0;

            String label = dayCount <= 7
                    ? toVietnameseDayOfWeek(cursor.getDayOfWeek())
                    : cursor.format(SHORT_DATE_FORMAT);

            points.add(RevenueChartPointResponse.builder()
                    .key(cursor.toString())
                    .label(label)
                    .revenue(rev.setScale(2, RoundingMode.HALF_UP))
                    .orders(ord)
                    .build());

            totalRevenue = totalRevenue.add(rev);
            totalOrders += ord;
        }

        return DashboardRevenueChartResponse.builder()
                .timeframe(EDashboardTimeframe.WEEKLY)
                .startDate(start)
                .endDate(end)
                .totalRevenue(totalRevenue.setScale(2, RoundingMode.HALF_UP))
                .totalOrders(totalOrders)
                .points(points)
                .peakHours(Collections.emptyList())
                .build();
    }

    private DashboardRevenueChartResponse buildMonthlyChart(int year) {
        LocalDate start = LocalDate.of(year, 1, 1);
        LocalDate end = LocalDate.of(year, 12, 31);

        List<DailyReport> reports = dailyReportService.getOrSyncReportsInRange(start, end);

        BigDecimal[] monthRevenue = new BigDecimal[13];
        int[] monthOrders = new int[13];
        Arrays.fill(monthRevenue, BigDecimal.ZERO);

        BigDecimal totalRevenue = BigDecimal.ZERO;
        int totalOrders = 0;

        for (DailyReport r : reports) {
            int month = r.getReportDate().getMonthValue();
            monthRevenue[month] = monthRevenue[month].add(r.getTotalRevenue());
            monthOrders[month] += r.getTotalOrders();

            totalRevenue = totalRevenue.add(r.getTotalRevenue());
            totalOrders += r.getTotalOrders();
        }

        List<RevenueChartPointResponse> points = new ArrayList<>(12);
        for (int m = 1; m <= 12; m++) {
            points.add(RevenueChartPointResponse.builder()
                    .key(String.format("%04d-%02d", year, m))
                    .label("Tháng " + m)
                    .revenue(monthRevenue[m].setScale(2, RoundingMode.HALF_UP))
                    .orders(monthOrders[m])
                    .build());
        }

        return DashboardRevenueChartResponse.builder()
                .timeframe(EDashboardTimeframe.MONTHLY)
                .startDate(start)
                .endDate(end)
                .totalRevenue(totalRevenue.setScale(2, RoundingMode.HALF_UP))
                .totalOrders(totalOrders)
                .points(points)
                .peakHours(Collections.emptyList())
                .build();
    }

    private LocalDate[] resolveDateRange(
            LocalDate startDate,
            LocalDate endDate,
            LocalDate defaultStart,
            LocalDate defaultEnd
    ) {
        LocalDate start;
        LocalDate end;
        if (startDate == null && endDate == null) {
            start = defaultStart;
            end = defaultEnd;
        } else if (startDate != null && endDate == null) {
            start = startDate;
            end = startDate;
        } else if (startDate == null) {
            start = endDate;
            end = endDate;
        } else {
            start = startDate;
            end = endDate;
        }

        if (start.isAfter(end)) {
            throw new InvalidOperationException("Ngày bắt đầu không được lớn hơn ngày kết thúc.");
        }
        return new LocalDate[]{start, end};
    }

    private PeriodTotals sumReports(List<DailyReport> reports) {
        PeriodTotals totals = new PeriodTotals();
        for (DailyReport r : reports) {
            totals.totalRevenue = totals.totalRevenue.add(r.getTotalRevenue());
            totals.totalOrders += r.getTotalOrders();
            totals.totalItemsSold += r.getTotalItemsSold();
            totals.cashRevenue = totals.cashRevenue.add(r.getCashRevenue());
            totals.cashOrders += r.getCashOrders();
            totals.vietqrRevenue = totals.vietqrRevenue.add(r.getVietqrRevenue());
            totals.vietqrOrders += r.getVietqrOrders();
            totals.totalDiscount = totals.totalDiscount.add(r.getTotalDiscount());
            totals.totalVat = totals.totalVat.add(r.getTotalVat());
        }
        totals.totalRevenue = totals.totalRevenue.setScale(2, RoundingMode.HALF_UP);
        totals.cashRevenue = totals.cashRevenue.setScale(2, RoundingMode.HALF_UP);
        totals.vietqrRevenue = totals.vietqrRevenue.setScale(2, RoundingMode.HALF_UP);
        totals.totalDiscount = totals.totalDiscount.setScale(2, RoundingMode.HALF_UP);
        totals.totalVat = totals.totalVat.setScale(2, RoundingMode.HALF_UP);
        return totals;
    }

    private double calculateGrowthPercent(BigDecimal current, BigDecimal previous) {
        if (previous.compareTo(BigDecimal.ZERO) == 0) {
            return current.compareTo(BigDecimal.ZERO) > 0 ? 100.0 : 0.0;
        }
        BigDecimal diff = current.subtract(previous);
        return round1(
                diff.multiply(BigDecimal.valueOf(100))
                        .divide(previous, 4, RoundingMode.HALF_UP)
                        .doubleValue()
        );
    }

    private DailyReportResponse toDailyReportResponse(DailyReport r) {
        return DailyReportResponse.builder()
                .id(r.getId())
                .reportDate(r.getReportDate())
                .totalRevenue(r.getTotalRevenue())
                .totalOrders(r.getTotalOrders())
                .totalItemsSold(r.getTotalItemsSold())
                .cashRevenue(r.getCashRevenue())
                .cashOrders(r.getCashOrders())
                .vietqrRevenue(r.getVietqrRevenue())
                .vietqrOrders(r.getVietqrOrders())
                .totalDiscount(r.getTotalDiscount())
                .totalVat(r.getTotalVat())
                .updatedAt(r.getUpdatedAt())
                .build();
    }

    private String toVietnameseDayOfWeek(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "Thứ 2";
            case TUESDAY -> "Thứ 3";
            case WEDNESDAY -> "Thứ 4";
            case THURSDAY -> "Thứ 5";
            case FRIDAY -> "Thứ 6";
            case SATURDAY -> "Thứ 7";
            case SUNDAY -> "Chủ Nhật";
        };
    }

    private double round1(double value) {
        return BigDecimal.valueOf(value)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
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

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private CellStyle createTitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 13);
        style.setFont(font);
        return style;
    }

    private CellStyle createCurrencyStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("#,##0"));
        return style;
    }

    private void setCurrencyCell(Cell cell, BigDecimal value, CellStyle style) {
        cell.setCellValue(value != null ? value.doubleValue() : 0.0);
        cell.setCellStyle(style);
    }

    private static class PeriodTotals {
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
