package vn.edu.ut.resto.repository;


import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import org.springframework.stereotype.Repository;

import vn.edu.ut.resto.model.ServiceRequest;

import vn.edu.ut.resto.model.enums.EServiceRequestStatus;
import vn.edu.ut.resto.model.enums.EServiceRequestType;

import java.util.List;
import java.util.Optional;


@Repository
public interface ServiceRequestRepository
        extends JpaRepository<ServiceRequest, Long> {


    // ==================================================
    // PENDING REQUEST CỦA MỘT BÀN
    // ==================================================

    @EntityGraph(
            attributePaths = {
                    "table",
                    "table.area"
            }
    )
    Optional<ServiceRequest>
    findFirstByTable_IdAndTypeAndStatusOrderByCreatedAtDesc(

            Long tableId,

            EServiceRequestType type,

            EServiceRequestStatus status
    );


    // ==================================================
    // ALL PENDING REQUESTS
    // ==================================================

    @EntityGraph(
            attributePaths = {
                    "table",
                    "table.area"
            }
    )
    List<ServiceRequest>
    findAllByStatusOrderByCreatedAtAsc(
            EServiceRequestStatus status
    );


    // ==================================================
    // LOCK REQUEST WHEN RESOLVE
    // ==================================================

    @Lock(
            LockModeType.PESSIMISTIC_WRITE
    )
    @Query("""
            SELECT sr
            FROM ServiceRequest sr
            LEFT JOIN FETCH sr.table t
            LEFT JOIN FETCH t.area
            WHERE sr.id = :requestId
            """)
    Optional<ServiceRequest>
    findByIdForUpdate(
            @Param("requestId")
            Long requestId
    );
}