package vn.edu.ut.resto.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import vn.edu.ut.resto.model.enums.EPaymentMethod;
import vn.edu.ut.resto.model.enums.EPaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
public class AdminReceiptPage {

    private final List<Row> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final int totalPages;
    private final BigDecimal totalAmount;
    private final BigDecimal cashAmount;
    private final BigDecimal vietQrAmount;

    @Getter
    @AllArgsConstructor
    public static class Row {

        private final Long paymentId;
        private final String receiptCode;
        private final Long orderId;
        private final LocalDateTime paidAt;
        private final LocalDateTime createdAt;
        private final EPaymentStatus paymentStatus;
        private final Long cashierId;
        private final String cashierName;
        private final EPaymentMethod paymentMethod;
        private final BigDecimal amount;
    }
}
