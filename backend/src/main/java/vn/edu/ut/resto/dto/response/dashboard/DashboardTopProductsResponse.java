package vn.edu.ut.resto.dto.response.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardTopProductsResponse {

    private List<TopSellingProductResponse> items;
    private TopSellingProductResponse highestRevenueProduct;
}
