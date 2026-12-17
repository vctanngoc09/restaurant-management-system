package vn.edu.ut.resto.service;

import vn.edu.ut.resto.dto.request.AdminReceiptFilter;
import vn.edu.ut.resto.dto.response.AdminReceiptPage;
import vn.edu.ut.resto.dto.response.PaymentReceiptResponse;

public interface AdminReceiptService {

    AdminReceiptPage getReceipts(int page, int size, AdminReceiptFilter filter);

    PaymentReceiptResponse getReceipt(Long paymentId);
}
