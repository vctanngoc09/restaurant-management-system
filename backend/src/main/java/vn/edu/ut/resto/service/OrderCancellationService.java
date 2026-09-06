package vn.edu.ut.resto.service;

import vn.edu.ut.resto.model.Order;

public interface OrderCancellationService {

    Order cancelOrder(
            Long orderId,
            String reason
    );


    Order cancelAwaitingPaymentOrder(
            Long orderId,
            String reason
    );
}