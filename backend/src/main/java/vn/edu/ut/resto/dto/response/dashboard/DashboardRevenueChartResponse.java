package vn.edu.ut.resto.dto.response.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.edu.ut.resto.model.enums.EDashboardTimeframe;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardRevenueChartResponse {

    private EDashboardTimeframe timeframe;
    private LocalDate startDate;
    private LocalDate endDate;

    private BigDecimal totalRevenue;
    private Integer totalOrders;

    private List<RevenueChartPointResponse> points;
    private List<PeakHourRangeResponse> peakHours;
}
