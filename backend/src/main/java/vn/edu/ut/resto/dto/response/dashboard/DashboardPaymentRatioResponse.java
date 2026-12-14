package vn.edu.ut.resto.dto.response.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardPaymentRatioResponse {

    private BigDecimal totalRevenue;
    private Long totalOrders;
    private List<PaymentMethodStatResponse> methods;
}
