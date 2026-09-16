package vn.edu.ut.resto.service.impl;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.ut.resto.dto.response.ServiceRequestResponse;

import vn.edu.ut.resto.exception.InvalidOperationException;
import vn.edu.ut.resto.exception.ResourceNotFoundException;

import vn.edu.ut.resto.model.RestaurantTable;
import vn.edu.ut.resto.model.ServiceRequest;

import vn.edu.ut.resto.model.enums.EServiceRequestStatus;
import vn.edu.ut.resto.model.enums.EServiceRequestType;
import vn.edu.ut.resto.model.enums.ETableStatus;

import vn.edu.ut.resto.realtime.RealtimeEventType;
import vn.edu.ut.resto.realtime.RealtimePublisher;
import vn.edu.ut.resto.realtime.RealtimeTopics;

import vn.edu.ut.resto.realtime.payload.ServiceRequestRealtimePayload;

import vn.edu.ut.resto.repository.RestaurantTableRepository;
import vn.edu.ut.resto.repository.ServiceRequestRepository;

import vn.edu.ut.resto.service.ServiceRequestService;

import java.util.List;
import java.util.Optional;


@Service
public class ServiceRequestServiceImpl
        implements ServiceRequestService {


    @Autowired
    private RestaurantTableRepository
            tableRepository;


    @Autowired
    private ServiceRequestRepository
            serviceRequestRepository;


    @Autowired
    private RealtimePublisher
            realtimePublisher;


    // ==================================================
    // GUEST - REQUEST ORDER ASSISTANCE
    // ==================================================

    @Override
    @Transactional
    public ServiceRequestResponse requestOrderAssistance(
            String qrToken
    ) {


        String normalizedQrToken =
                normalizeQrToken(
                        qrToken
                );


        // ==================================================
        // LOCK TABLE
        //
        // Chống double request.
        // ==================================================

        RestaurantTable table =
                tableRepository
                        .findByQrTokenForUpdate(
                                normalizedQrToken
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Mã QR không hợp lệ hoặc bàn không tồn tại."
                                )
                        );


        // ==================================================
        // STATUS GUARD
        // ==================================================

        validateTableCanRequest(
                table
        );


        // ==================================================
        // EXISTING PENDING
        //
        // Idempotent:
        //
        // Nếu đã gọi rồi thì trả request cũ.
        // Không tạo duplicate.
        // ==================================================

        Optional<ServiceRequest> existing =
                serviceRequestRepository
                        .findFirstByTable_IdAndTypeAndStatusOrderByCreatedAtDesc(

                                table.getId(),

                                EServiceRequestType.ORDER_ASSISTANCE,

                                EServiceRequestStatus.PENDING
                        );


        if (existing.isPresent()) {

            return toResponse(
                    existing.get()
            );
        }


        // ==================================================
        // CREATE
        // ==================================================

        ServiceRequest request =
                new ServiceRequest(

                        table,

                        EServiceRequestType.ORDER_ASSISTANCE
                );


        ServiceRequest savedRequest =
                serviceRequestRepository
                        .saveAndFlush(
                                request
                        );


        // ==================================================
        // REALTIME
        //
        // AFTER COMMIT:
        //
        // Waiter:
        // /topic/waiter
        //
        // Public current table:
        // /topic/public/tables/{qrToken}
        //
        // Admin:
        // /topic/admin
        // ==================================================

        publishCreated(
                savedRequest
        );


        return toResponse(
                savedRequest
        );
    }


    // ==================================================
    // GUEST - CURRENT PENDING REQUEST
    // ==================================================

    @Override
    @Transactional(
            readOnly = true
    )
    public ServiceRequestResponse getPendingOrderAssistance(
            String qrToken
    ) {


        String normalizedQrToken =
                normalizeQrToken(
                        qrToken
                );


        RestaurantTable table =
                tableRepository
                        .findByQrToken(
                                normalizedQrToken
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Mã QR không hợp lệ hoặc bàn không tồn tại."
                                )
                        );


        return serviceRequestRepository
                .findFirstByTable_IdAndTypeAndStatusOrderByCreatedAtDesc(

                        table.getId(),

                        EServiceRequestType.ORDER_ASSISTANCE,

                        EServiceRequestStatus.PENDING
                )

                .map(
                        this::toResponse
                )

                .orElse(
                        null
                );
    }


    // ==================================================
    // WAITER - GET PENDING
    // ==================================================

    @Override
    @Transactional(
            readOnly = true
    )
    public List<ServiceRequestResponse> getPendingRequests() {


        return serviceRequestRepository
                .findAllByStatusOrderByCreatedAtAsc(
                        EServiceRequestStatus.PENDING
                )
                .stream()
                .map(
                        this::toResponse
                )
                .toList();
    }


    // ==================================================
    // WAITER - RESOLVE
    // ==================================================

    @Override
    @Transactional
    public ServiceRequestResponse resolveRequest(
            Long requestId
    ) {


        if (requestId == null) {

            throw new InvalidOperationException(
                    "ID yêu cầu không hợp lệ."
            );
        }


        ServiceRequest request =
                serviceRequestRepository
                        .findByIdForUpdate(
                                requestId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Không tìm thấy yêu cầu phục vụ."
                                )
                        );


        // ==================================================
        // IDEMPOTENT
        // ==================================================

        if (
                request.getStatus()
                        == EServiceRequestStatus.RESOLVED
        ) {

            return toResponse(
                    request
            );
        }


        // ==================================================
        // RESOLVE
        // ==================================================

        request.resolve();


        ServiceRequest savedRequest =
                serviceRequestRepository
                        .saveAndFlush(
                                request
                        );


        // ==================================================
        // REALTIME
        // ==================================================

        publishResolved(
                savedRequest
        );


        return toResponse(
                savedRequest
        );
    }


    // ==================================================
    // TABLE VALIDATION
    // ==================================================

    private void validateTableCanRequest(
            RestaurantTable table
    ) {


        if (
                table.getStatus()
                        == ETableStatus.INACTIVE
        ) {

            throw new InvalidOperationException(
                    "Bàn này hiện đã ngừng hoạt động."
            );
        }


        if (
                table.getStatus()
                        == ETableStatus.MAINTENANCE
        ) {

            throw new InvalidOperationException(
                    "Bàn này hiện đang bảo trì."
            );
        }


        // AVAILABLE hoặc OCCUPIED
        // đều được gọi nhân viên.
    }


    // ==================================================
    // QR
    // ==================================================

    private String normalizeQrToken(
            String qrToken
    ) {


        if (
                qrToken == null
                        ||
                        qrToken.isBlank()
        ) {

            throw new ResourceNotFoundException(
                    "Mã QR không hợp lệ hoặc bàn không tồn tại."
            );
        }


        return qrToken.trim();
    }


    // ==================================================
    // RESPONSE
    // ==================================================

    private ServiceRequestResponse toResponse(
            ServiceRequest request
    ) {


        RestaurantTable table =
                request.getTable();


        String areaName =
                table.getArea() != null

                        ? table.getArea()
                        .getName()

                        : null;


        return new ServiceRequestResponse(

                request.getId(),

                table.getId(),

                table.getTableNumber(),

                areaName,

                request.getType()
                        .name(),

                request.getStatus()
                        .name(),

                request.getCreatedAt(),

                request.getResolvedAt()
        );
    }


    // ==================================================
    // REALTIME PAYLOAD
    // ==================================================

    private ServiceRequestRealtimePayload toRealtimePayload(
            ServiceRequest request
    ) {


        RestaurantTable table =
                request.getTable();


        String areaName =
                table.getArea() != null

                        ? table.getArea()
                        .getName()

                        : null;


        return new ServiceRequestRealtimePayload(

                request.getId(),

                table.getId(),

                table.getTableNumber(),

                areaName,

                request.getType()
                        .name(),

                request.getStatus()
                        .name(),

                request.getCreatedAt(),

                request.getResolvedAt()
        );
    }


    // ==================================================
    // CREATED
    // ==================================================

    private void publishCreated(
            ServiceRequest request
    ) {


        realtimePublisher.publish(

                RealtimeEventType
                        .SERVICE_REQUEST_CREATED,

                toRealtimePayload(
                        request
                ),

                RealtimeTopics.WAITER,

                RealtimeTopics.ADMIN,

                RealtimeTopics.publicTable(
                        request
                                .getTable()
                                .getQrToken()
                )
        );
    }


    // ==================================================
    // RESOLVED
    // ==================================================

    private void publishResolved(
            ServiceRequest request
    ) {


        realtimePublisher.publish(

                RealtimeEventType
                        .SERVICE_REQUEST_RESOLVED,

                toRealtimePayload(
                        request
                ),

                RealtimeTopics.WAITER,

                RealtimeTopics.ADMIN,

                RealtimeTopics.publicTable(
                        request
                                .getTable()
                                .getQrToken()
                )
        );
    }
}