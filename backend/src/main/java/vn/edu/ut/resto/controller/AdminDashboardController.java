package vn.edu.ut.resto.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.dashboard.DailyReportResponse;
import vn.edu.ut.resto.dto.response.dashboard.DashboardOverviewResponse;
import vn.edu.ut.resto.dto.response.dashboard.DashboardRevenueChartResponse;
import vn.edu.ut.resto.model.enums.EDashboardTimeframe;
import vn.edu.ut.resto.service.AdminDashboardService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/dashboard")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    @Autowired
    private AdminDashboardService adminDashboardService;

    // ==================================================
    // 1. OVERVIEW (KPI SUMMARY + TOP PRODUCTS + PAYMENT RATIO)
    //
    // GET /api/admin/dashboard/overview
    //     ?startDate=2026-12-01&endDate=2026-12-07&topLimit=5
    // ==================================================

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<DashboardOverviewResponse>> getOverview(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(defaultValue = "5")
            int topLimit
    ) {
        DashboardOverviewResponse data = adminDashboardService.getOverview(
                startDate,
                endDate,
                topLimit
        );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Lấy tổng quan dashboard thành công!",
                        data
                )
        );
    }

    // ==================================================
    // 2. REVENUE CHART (HOURLY / WEEKLY / MONTHLY)
    //
    // GET /api/admin/dashboard/revenue-chart
    //     ?timeframe=HOURLY&date=2026-12-11
    //     ?timeframe=WEEKLY&startDate=2026-12-05&endDate=2026-12-11
    //     ?timeframe=MONTHLY&year=2026
    // ==================================================

    @GetMapping("/revenue-chart")
    public ResponseEntity<ApiResponse<DashboardRevenueChartResponse>> getRevenueChart(
            @RequestParam(defaultValue = "HOURLY")
            EDashboardTimeframe timeframe,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            Integer year
    ) {
        DashboardRevenueChartResponse data = adminDashboardService.getRevenueChart(
                timeframe,
                date,
                startDate,
                endDate,
                year
        );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Lấy dữ liệu biểu đồ doanh thu thành công!",
                        data
                )
        );
    }

    // ==================================================
    // 3. DAILY REPORTS LIST
    //
    // GET /api/admin/dashboard/daily-reports
    //     ?startDate=2026-12-05&endDate=2026-12-11
    // ==================================================

    @GetMapping("/daily-reports")
    public ResponseEntity<ApiResponse<List<DailyReportResponse>>> getDailyReports(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        List<DailyReportResponse> reports = adminDashboardService.getDailyReports(
                startDate,
                endDate
        );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Lấy danh sách báo cáo theo ngày thành công!",
                        reports
                )
        );
    }

    // ==================================================
    // 4. MANUAL SYNC / REBUILD DAILY REPORT
    //
    // POST /api/admin/dashboard/daily-reports/sync?date=2026-12-11
    // ==================================================

    @PostMapping("/daily-reports/sync")
    public ResponseEntity<ApiResponse<DailyReportResponse>> syncDailyReport(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {
        DailyReportResponse report = adminDashboardService.syncDailyReport(date);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Đồng bộ báo cáo ngày thành công!",
                        report
                )
        );
    }

    // ==================================================
    // 5. EXPORT EXCEL (.xlsx)
    //
    // GET /api/admin/dashboard/export
    //     ?startDate=2026-12-05&endDate=2026-12-11
    // ==================================================

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportDashboardExcel(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        LocalDate today = LocalDate.now();
        LocalDate effectiveEnd = endDate != null ? endDate : (startDate != null ? startDate : today);
        LocalDate effectiveStart = startDate != null ? startDate : effectiveEnd.minusDays(6);

        byte[] content = adminDashboardService.exportDashboardExcel(effectiveStart, effectiveEnd);
        String filename = "bao-cao-doanh-thu-" + effectiveStart + "-den-" + effectiveEnd + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(XLSX_MEDIA_TYPE)
                .body(content);
    }
}
