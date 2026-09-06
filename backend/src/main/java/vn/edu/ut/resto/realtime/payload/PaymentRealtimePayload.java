package vn.edu.ut.resto.realtime.payload;

public record PaymentRealtimePayload(

        Long paymentId,

        Long orderId,

        Long tableId,

        String paymentStatus,

        String orderStatus

) {
}