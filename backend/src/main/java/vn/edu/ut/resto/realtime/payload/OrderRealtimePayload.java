package vn.edu.ut.resto.realtime.payload;

import vn.edu.ut.resto.model.enums.EOrderStatus;
import vn.edu.ut.resto.model.enums.EOrderType;

public record OrderRealtimePayload(

        Long orderId,

        Long tableId,

        EOrderType orderType,

        EOrderStatus status

) {
}