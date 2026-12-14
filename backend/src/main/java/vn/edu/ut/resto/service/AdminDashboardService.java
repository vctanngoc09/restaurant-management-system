package vn.edu.ut.resto.service;

import vn.edu.ut.resto.dto.response.dashboard.DailyReportResponse;
import vn.edu.ut.resto.dto.response.dashboard.DashboardOverviewResponse;
import vn.edu.ut.resto.dto.response.dashboard.DashboardRevenueChartResponse;
import vn.edu.ut.resto.model.enums.EDashboardTimeframe;

import java.time.LocalDate;
import java.util.List;

public interface AdminDashboardService {

    DashboardOverviewResponse getOverview(LocalDate startDate, LocalDate endDate, int topLimit);

    DashboardRevenueChartResponse getRevenueChart(
            EDashboardTimeframe timeframe,
            LocalDate date,
            LocalDate startDate,
            LocalDate endDate,
            Integer year
    );

    List<DailyReportResponse> getDailyReports(LocalDate startDate, LocalDate endDate);

    DailyReportResponse syncDailyReport(LocalDate date);

    byte[] exportDashboardExcel(LocalDate startDate, LocalDate endDate);
}
