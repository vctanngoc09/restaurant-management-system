package vn.edu.ut.resto.dto.response.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardOverviewResponse {

    private LocalDate startDate;
    private LocalDate endDate;
    private Long dayCount;

    private DashboardSummaryResponse summary;
    private DashboardTopProductsResponse topProducts;
    private DashboardPaymentRatioResponse paymentRatio;
}
