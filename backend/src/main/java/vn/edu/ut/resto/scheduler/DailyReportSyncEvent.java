package vn.edu.ut.resto.scheduler;

import java.time.LocalDate;

public record DailyReportSyncEvent(LocalDate reportDate) {
}
