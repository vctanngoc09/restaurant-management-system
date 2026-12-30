package vn.edu.ut.resto.service;

import org.springframework.data.domain.Page;
import vn.edu.ut.resto.dto.request.RestaurantTableRequest;
import vn.edu.ut.resto.model.RestaurantTable;
import vn.edu.ut.resto.model.enums.ETableStatus;
import vn.edu.ut.resto.repository.OrderRepository.TableOrderSummary;

import java.util.Collection;
import java.util.Map;

public interface RestaurantTableService {

    RestaurantTable createTable(RestaurantTableRequest request);

    RestaurantTable updateTable(
            Long id,
            RestaurantTableRequest request
    );

    RestaurantTable getTableById(Long id);

    Page<RestaurantTable> getAllTables(
            int page,
            int size,
            String keyword,
            Long areaId,
            ETableStatus status
    );

    // Đơn đang mở của từng bàn, key là ID bàn. Bàn không có đơn thì không có key.
    Map<Long, TableOrderSummary> getActiveOrderSummaries(
            Collection<Long> tableIds
    );

    void deleteTable(Long id);

    RestaurantTable restoreTable(Long id);

    RestaurantTable maintenanceTable(Long id);
}