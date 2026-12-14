package vn.edu.ut.resto.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.ut.resto.model.DailyReport;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyReportRepository extends JpaRepository<DailyReport, Long> {

    Optional<DailyReport> findByReportDate(LocalDate reportDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DailyReport d WHERE d.reportDate = :reportDate")
    Optional<DailyReport> findByReportDateForUpdate(@Param("reportDate") LocalDate reportDate);

    List<DailyReport> findByReportDateBetweenOrderByReportDateAsc(
            LocalDate startDate,
            LocalDate endDate
    );

    List<DailyReport> findAllByReportDateIn(Collection<LocalDate> reportDates);
}
