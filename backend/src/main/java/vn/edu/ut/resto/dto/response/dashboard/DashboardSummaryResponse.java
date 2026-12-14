package vn.edu.ut.resto.dto.response.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryResponse {

    private BigDecimal totalRevenue;
    private BigDecimal previousPeriodRevenue;
    private Double revenueGrowthPercent;

    private Integer totalOrders;
    private Long activeOrders;

    private BigDecimal averageBill;
    private Double averageItemsPerOrder;

    private Long occupiedTables;
    private Long availableTables;
    private Long totalTables;
    private Double occupancyRate;
}
