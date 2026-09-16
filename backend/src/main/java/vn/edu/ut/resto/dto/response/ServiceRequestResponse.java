package vn.edu.ut.resto.dto.response;


import java.time.LocalDateTime;


public record ServiceRequestResponse(

        Long id,

        Long tableId,

        String tableNumber,

        String areaName,

        String type,

        String status,

        LocalDateTime createdAt,

        LocalDateTime resolvedAt
) {
}