package vn.edu.ut.resto.realtime.payload;

public record KitchenTicketRealtimePayload(

        Long ticketId,

        Long orderId,

        Integer batchNumber,

        String status

) {
}