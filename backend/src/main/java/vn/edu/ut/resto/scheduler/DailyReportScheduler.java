package vn.edu.ut.resto.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.ut.resto.service.DailyReportService;

import java.time.LocalDate;

@Component
public class DailyReportScheduler {

    private static final Logger log = LoggerFactory.getLogger(DailyReportScheduler.class);

    @Autowired
    private DailyReportService dailyReportService;

    /**
     * Chốt sổ tự động DailyReport cho ngày hôm qua vào lúc 00:05 mỗi ngày.
     */
    @Scheduled(cron = "0 5 0 * * *")
    public void finalizeYesterdayDailyReport() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        try {
            dailyReportService.syncDailyReport(yesterday);
            log.info("Đã chốt sổ DailyReport cho ngày {}", yesterday);
        } catch (Exception ex) {
            log.error("Lỗi khi chốt sổ DailyReport cho ngày {}: {}", yesterday, ex.getMessage(), ex);
        }
    }
}
