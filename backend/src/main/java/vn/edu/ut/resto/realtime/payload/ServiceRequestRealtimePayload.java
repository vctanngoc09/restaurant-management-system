package vn.edu.ut.resto.realtime.payload;


import java.time.LocalDateTime;


public record ServiceRequestRealtimePayload(

        Long requestId,

        Long tableId,

        String tableNumber,

        String areaName,

        String requestType,

        String status,

        LocalDateTime createdAt,

        LocalDateTime resolvedAt
) {
}