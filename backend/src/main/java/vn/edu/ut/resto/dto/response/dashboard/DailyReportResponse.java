package vn.edu.ut.resto.dto.response.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyReportResponse {

    private Long id;
    private LocalDate reportDate;
    private BigDecimal totalRevenue;
    private Integer totalOrders;
    private Integer totalItemsSold;
    private BigDecimal cashRevenue;
    private Integer cashOrders;
    private BigDecimal vietqrRevenue;
    private Integer vietqrOrders;
    private BigDecimal totalDiscount;
    private BigDecimal totalVat;
    private LocalDateTime updatedAt;
}
