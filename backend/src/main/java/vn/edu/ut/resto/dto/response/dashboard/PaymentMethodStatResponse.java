package vn.edu.ut.resto.dto.response.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.edu.ut.resto.model.enums.EPaymentMethod;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentMethodStatResponse {

    private EPaymentMethod method;
    private String id;
    private String name;
    private String englishName;
    private String description;

    private BigDecimal amount;
    private Long orderCount;
    private Double revenuePercentage;
    private Double orderPercentage;
}
