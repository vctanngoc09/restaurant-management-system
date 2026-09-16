package vn.edu.ut.resto.service;


import vn.edu.ut.resto.dto.response.ServiceRequestResponse;

import java.util.List;


public interface ServiceRequestService {


    // ==================================================
    // GUEST
    // ==================================================

    ServiceRequestResponse requestOrderAssistance(
            String qrToken
    );


    ServiceRequestResponse getPendingOrderAssistance(
            String qrToken
    );


    // ==================================================
    // WAITER
    // ==================================================

    List<ServiceRequestResponse>
    getPendingRequests();


    ServiceRequestResponse resolveRequest(
            Long requestId
    );
}