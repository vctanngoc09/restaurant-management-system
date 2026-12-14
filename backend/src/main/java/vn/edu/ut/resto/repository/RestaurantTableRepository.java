package vn.edu.ut.resto.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import org.springframework.stereotype.Repository;

import vn.edu.ut.resto.model.RestaurantTable;
import vn.edu.ut.resto.model.enums.ETableStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface RestaurantTableRepository
        extends JpaRepository<RestaurantTable, Long> {

    boolean existsByTableNumber(String tableNumber);

    boolean existsByTableNumberAndIdNot(
            String tableNumber,
            Long id
    );

    boolean existsByAreaId(Long areaId);

    boolean existsByQrToken(String qrToken);

    Optional<RestaurantTable> findByQrToken(String qrToken);

    long countByStatus(ETableStatus status);

    // ==================================================
    // FIND BY QR + LOCK
    //
    // Dùng khi khách tạo service request.
    //
    // Mục đích:
    // 2 request cùng lúc của cùng một bàn
    // không tạo thành 2 row PENDING.
    // ==================================================

    @Lock(
            LockModeType.PESSIMISTIC_WRITE
    )
    @Query("""
        SELECT t
        FROM RestaurantTable t
        LEFT JOIN FETCH t.area
        WHERE t.qrToken = :qrToken
        """)
    Optional<RestaurantTable>
    findByQrTokenForUpdate(
            @Param("qrToken")
            String qrToken
    );

    // =========================
    // PAGINATION - STEP 1
    // GET IDS ONLY
    // =========================

    @Query(
            value = """
                    SELECT t.id
                    FROM RestaurantTable t
                    WHERE LOWER(t.tableNumber)
                          LIKE LOWER(CONCAT('%', :keyword, '%'))
                    AND (
                        :areaId IS NULL
                        OR t.area.id = :areaId
                    )
                    AND (
                        :status IS NULL
                        OR t.status = :status
                    )
                    ORDER BY t.id DESC
                    """,

            countQuery = """
                    SELECT COUNT(t.id)
                    FROM RestaurantTable t
                    WHERE LOWER(t.tableNumber)
                          LIKE LOWER(CONCAT('%', :keyword, '%'))
                    AND (
                        :areaId IS NULL
                        OR t.area.id = :areaId
                    )
                    AND (
                        :status IS NULL
                        OR t.status = :status
                    )
                    """
    )
    Page<Long> findTableIds(
            @Param("keyword") String keyword,
            @Param("areaId") Long areaId,
            @Param("status") ETableStatus status,
            Pageable pageable
    );


    // =========================
    // PAGINATION - STEP 2
    // GET TABLE + AREA
    // =========================

    @Query("""
            SELECT t
            FROM RestaurantTable t
            LEFT JOIN FETCH t.area
            WHERE t.id IN :ids
            """)
    List<RestaurantTable> findTablesByIdsWithArea(
            @Param("ids") List<Long> ids
    );
}