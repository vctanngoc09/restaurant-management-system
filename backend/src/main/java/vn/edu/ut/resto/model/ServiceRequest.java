package vn.edu.ut.resto.model;


import jakarta.persistence.*;

import vn.edu.ut.resto.model.enums.EServiceRequestStatus;
import vn.edu.ut.resto.model.enums.EServiceRequestType;

import java.time.LocalDateTime;


@Entity
@Table(
        name = "service_requests",

        indexes = {

                @Index(
                        name = "idx_service_request_status_created",
                        columnList = "request_status, created_at"
                ),

                @Index(
                        name = "idx_service_request_table_status",
                        columnList = "table_id, request_status"
                )
        }
)
public class ServiceRequest {


    // ==================================================
    // ID
    // ==================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    private Long id;


    // ==================================================
    // TABLE
    // ==================================================

    @ManyToOne(
            fetch = FetchType.LAZY
    )
    @JoinColumn(
            name = "table_id",
            nullable = false
    )
    private RestaurantTable table;


    // ==================================================
    // TYPE
    // ==================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "request_type",
            nullable = false,
            length = 30
    )
    private EServiceRequestType type;


    // ==================================================
    // STATUS
    // ==================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "request_status",
            nullable = false,
            length = 20
    )
    private EServiceRequestStatus status;


    // ==================================================
    // CREATED AT
    // ==================================================

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;


    // ==================================================
    // RESOLVED AT
    // ==================================================

    @Column(
            name = "resolved_at"
    )
    private LocalDateTime resolvedAt;


    // ==================================================
    // CONSTRUCTOR
    // ==================================================

    public ServiceRequest() {
    }


    public ServiceRequest(
            RestaurantTable table,
            EServiceRequestType type
    ) {

        this.table =
                table;

        this.type =
                type;

        this.status =
                EServiceRequestStatus.PENDING;
    }


    // ==================================================
    // PRE PERSIST
    // ==================================================

    @PrePersist
    protected void onCreate() {

        if (createdAt == null) {

            createdAt =
                    LocalDateTime.now();
        }


        if (status == null) {

            status =
                    EServiceRequestStatus.PENDING;
        }
    }


    // ==================================================
    // RESOLVE
    // ==================================================

    public void resolve() {

        this.status =
                EServiceRequestStatus.RESOLVED;

        this.resolvedAt =
                LocalDateTime.now();
    }


    // ==================================================
    // GETTER / SETTER
    // ==================================================

    public Long getId() {
        return id;
    }


    public void setId(
            Long id
    ) {
        this.id = id;
    }


    public RestaurantTable getTable() {
        return table;
    }


    public void setTable(
            RestaurantTable table
    ) {
        this.table = table;
    }


    public EServiceRequestType getType() {
        return type;
    }


    public void setType(
            EServiceRequestType type
    ) {
        this.type = type;
    }


    public EServiceRequestStatus getStatus() {
        return status;
    }


    public void setStatus(
            EServiceRequestStatus status
    ) {
        this.status = status;
    }


    public LocalDateTime getCreatedAt() {
        return createdAt;
    }


    public void setCreatedAt(
            LocalDateTime createdAt
    ) {
        this.createdAt = createdAt;
    }


    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }


    public void setResolvedAt(
            LocalDateTime resolvedAt
    ) {
        this.resolvedAt = resolvedAt;
    }
}