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
public class PeakHourRangeResponse {

    private String startHour;
    private String endHour;
    private BigDecimal revenue;
    private Integer orders;
}
