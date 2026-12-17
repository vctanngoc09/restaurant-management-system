package vn.edu.ut.resto.service.impl;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.dto.request.AdminReceiptFilter;
import vn.edu.ut.resto.dto.response.AdminReceiptPage;
import vn.edu.ut.resto.dto.response.PaymentReceiptResponse;
import vn.edu.ut.resto.exception.InvalidOperationException;
import vn.edu.ut.resto.exception.ResourceNotFoundException;
import vn.edu.ut.resto.mapper.PaymentMapper;
import vn.edu.ut.resto.model.Payment;
import vn.edu.ut.resto.model.enums.EPaymentMethod;
import vn.edu.ut.resto.model.enums.EPaymentStatus;
import vn.edu.ut.resto.repository.PaymentRepository;
import vn.edu.ut.resto.repository.RestaurantSettingRepository;
import vn.edu.ut.resto.service.AdminReceiptService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class AdminReceiptServiceImpl implements AdminReceiptService {

    private final PaymentRepository payments;
    private final RestaurantSettingRepository settings;
    private final PaymentMapper mapper;

    public AdminReceiptServiceImpl(PaymentRepository payments, RestaurantSettingRepository settings, PaymentMapper mapper) {
        this.payments = payments;
        this.settings = settings;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AdminReceiptPage getReceipts(int page, int size, AdminReceiptFilter filter) {
        if (filter.getStartDate() != null && filter.getEndDate() != null
                && filter.getStartDate().isAfter(filter.getEndDate())) {
            throw new InvalidOperationException("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
        }
        int from = filter.getStartTime() == null ? 0 : filter.getStartTime().toSecondOfDay() / 60;
        int to = filter.getEndTime() == null ? 1439 : filter.getEndTime().toSecondOfDay() / 60;
        // Với ca qua đêm, ngày chọn là ngày bắt đầu ca.
        LocalDateTime start = filter.getStartDate() == null ? null : filter.getStartDate().atStartOfDay().plusMinutes(from);
        LocalDateTime endExclusive = filter.getEndDate() == null ? null : filter.getEndDate()
                .plusDays(from > to ? 1 : 0).atStartOfDay().plusMinutes(to + 1);
        String code = filter.getReceiptCode() == null ? "" : filter.getReceiptCode().trim().toUpperCase(Locale.ROOT);
        Long paymentId = parseReceiptCode(code);
        List<EPaymentStatus> statuses = filter.getPaymentStatus() == null || filter.getPaymentStatus().isEmpty()
                ? List.of(EPaymentStatus.values()) : filter.getPaymentStatus();
        if (code.startsWith("HD") || code.startsWith("GD")) {
            boolean receipt = code.startsWith("HD");
            statuses = statuses.stream().filter(status -> (status == EPaymentStatus.SUCCESS) == receipt).toList();
        }
        int limit = Math.max(1, Math.min(size, 100));
        if (statuses.isEmpty()) {
            return new AdminReceiptPage(List.of(), 0, limit, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        var totals = payments.sumTransactions(start, endExclusive, from, to,
                filter.getPaymentMethod(), filter.getCashierId(), filter.getCategoryId(), filter.getProductId(), statuses, paymentId);
        long count = 0;
        BigDecimal cash = BigDecimal.ZERO;
        BigDecimal qr = BigDecimal.ZERO;
        for (var group : totals) {
            count += group.getQuantity();
            if (group.getMethod() == EPaymentMethod.CASH) cash = group.getAmount();
            if (group.getMethod() == EPaymentMethod.VIETQR) qr = group.getAmount();
        }
        int pages = (int) Math.ceil((double) count / limit);
        int index = Math.max(0, Math.min(page, pages - 1));
        List<AdminReceiptPage.Row> rows = count == 0 ? List.of() :
                payments.findTransactions(start, endExclusive, from, to,
                        filter.getPaymentMethod(), filter.getCashierId(), filter.getCategoryId(), filter.getProductId(),
                        statuses, paymentId, PageRequest.of(index, limit))
                        .stream().map(this::toRow).toList();
        return new AdminReceiptPage(rows, index, limit, count, pages, cash.add(qr), cash, qr);
    }

    private Long parseReceiptCode(String code) {
        if (code.isEmpty()) return null;
        String digits = code.replaceFirst("^(HD|GD)", "");
        if (!digits.matches("[0-9]{1,19}")) return -1L;
        try {
            return Long.valueOf(digits);
        } catch (NumberFormatException ex) {
            return -1L;
        }
    }

    private AdminReceiptPage.Row toRow(Payment payment) {
        String code = payment.getPaymentStatus() == EPaymentStatus.SUCCESS
                ? mapper.receiptCode(payment.getId()) : String.format(Locale.ROOT, "GD%06d", payment.getId());
        return new AdminReceiptPage.Row(payment.getId(), code,
                payment.getOrder().getId(), payment.getPaidAt(), payment.getCreatedAt(), payment.getPaymentStatus(),
                payment.getCashier() == null ? null : payment.getCashier().getId(),
                payment.getCashierName(), payment.getPaymentMethod(), payment.getAmount());
    }

    @Override
    public PaymentReceiptResponse getReceipt(Long paymentId) {
        Payment payment = payments.findByIdAndPaymentStatus(paymentId, EPaymentStatus.SUCCESS)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn đã thanh toán."));
        var restaurant = settings.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new ResourceNotFoundException("Nhà hàng chưa được cấu hình."));
        return mapper.toReceiptResponse(payment, restaurant);
    }
}
