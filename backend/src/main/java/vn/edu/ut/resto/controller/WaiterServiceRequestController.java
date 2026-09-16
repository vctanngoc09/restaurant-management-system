package vn.edu.ut.resto.controller;


import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.ServiceRequestResponse;

import vn.edu.ut.resto.service.ServiceRequestService;

import java.util.List;


@RestController
@RequestMapping(
        "/api/waiter/service-requests"
)
@PreAuthorize(
        "hasAnyRole('WAITER', 'ADMIN')"
)
public class WaiterServiceRequestController {


    @Autowired
    private ServiceRequestService
            serviceRequestService;


    // ==================================================
    // GET PENDING REQUESTS
    // ==================================================

    @GetMapping(
            "/pending"
    )
    public ResponseEntity<
            ApiResponse<List<ServiceRequestResponse>>
            >
    getPendingRequests() {


        List<ServiceRequestResponse> requests =
                serviceRequestService
                        .getPendingRequests();


        return ResponseEntity.ok(

                new ApiResponse<>(

                        200,

                        "Lấy yêu cầu phục vụ thành công!",

                        requests
                )
        );
    }


    // ==================================================
    // RESOLVE REQUEST
    // ==================================================

    @PatchMapping(
            "/{requestId}/resolve"
    )
    public ResponseEntity<
            ApiResponse<ServiceRequestResponse>
            >
    resolveRequest(

            @PathVariable
            Long requestId
    ) {


        ServiceRequestResponse response =
                serviceRequestService
                        .resolveRequest(
                                requestId
                        );


        return ResponseEntity.ok(

                new ApiResponse<>(

                        200,

                        "Đã nhận yêu cầu của khách!",

                        response
                )
        );
    }
}