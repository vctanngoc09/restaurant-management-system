package vn.edu.ut.resto.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import vn.edu.ut.resto.service.DailyReportService;

import java.time.LocalDate;

@Component
public class DailyReportEventListener {

    private static final Logger log = LoggerFactory.getLogger(DailyReportEventListener.class);

    @Autowired
    private DailyReportService dailyReportService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onPaymentSucceeded(DailyReportSyncEvent event) {
        LocalDate targetDate = event != null && event.reportDate() != null
                ? event.reportDate()
                : LocalDate.now();
        try {
            dailyReportService.syncDailyReport(targetDate);
        } catch (Exception ex) {
            log.warn("Không thể tự động cập nhật DailyReport cho ngày {}: {}", targetDate, ex.getMessage());
        }
    }
}
