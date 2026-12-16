package vn.edu.ut.resto.dto.response;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@AllArgsConstructor
public class ExpensePageResponse {

    @JsonUnwrapped
    private final PageResponse<ExpenseResponse> expenses;

    private final LocalDate startDate;
    private final LocalDate endDate;
    private final Summary summary;
    private final BigDecimal filteredTotal;
    private final List<CategoryTotal> breakdown;

    public record CategoryTotal(String categoryName, BigDecimal amount) {}

    public record Summary(BigDecimal totalRevenue, BigDecimal totalExpenses, long expenseCount) {

        public BigDecimal getNetProfit() {
            return totalRevenue.subtract(totalExpenses);
        }
    }
}
