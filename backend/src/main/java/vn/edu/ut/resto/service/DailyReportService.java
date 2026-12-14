package vn.edu.ut.resto.service;

import vn.edu.ut.resto.model.DailyReport;

import java.time.LocalDate;
import java.util.List;

public interface DailyReportService {

    DailyReport syncDailyReport(LocalDate date);

    List<DailyReport> getOrSyncReportsInRange(LocalDate startDate, LocalDate endDate);
}
