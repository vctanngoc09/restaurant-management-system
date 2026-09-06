package vn.edu.ut.resto.realtime.payload;

public record OrderItemRealtimePayload(

        Long orderItemId,

        Long orderId,

        Long kitchenTicketId,

        String status

) {
}