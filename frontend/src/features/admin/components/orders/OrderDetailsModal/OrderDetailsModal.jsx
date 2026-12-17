import {
  AlertTriangle,
  CreditCard,
  MapPin,
  MessageSquareText,
  Phone,
  Printer,
  UserRound,
  X,
} from "lucide-react";

import { formatCurrency } from "../../../../../utils/formatCurrency";

import OrderStatusBadge from "../OrderStatusBadge/OrderStatusBadge";

import styles from "./OrderDetailsModal.module.css";

// ==================================================
// ORDER TYPE
// ==================================================

function getOrderTypeLabel(type) {
  switch (type) {
    case "dine_in":
      return "Tại chỗ";

    case "take_away":
      return "Mang về";

    case "delivery":
      return "Giao hàng";

    default:
      return type || "Không xác định";
  }
}

// ==================================================
// PAYMENT METHOD
// ==================================================

function getPaymentMethodLabel(paymentMethod) {
  switch (paymentMethod) {
    case "CASH":
      return "Tiền mặt";

    case "VIETQR":
      return "VietQR";

    default:
      return paymentMethod || "—";
  }
}

// ==================================================
// DATE TIME
// ==================================================

function formatPaymentDate(value) {
  if (!value) {
    return "—";
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",

    hour: "2-digit",
    minute: "2-digit",
  }).format(date);
}

// ==================================================
// COMPONENT
// ==================================================

function OrderDetailsModal({ order, onClose, onPrint }) {
  if (!order) {
    return null;
  }

  const isDelivery = order.orderType === "delivery";

  const hasExtraInfo = Boolean(
    order.note ||
    order.cancelReason ||
    order.customerName ||
    order.customerPhone ||
    order.shippingAddress,
  );

  const hasPaymentInfo = Boolean(
    order.paymentMethod || order.receiptCode || order.paidAt,
  );

  return (
    <div className={styles.backdrop} onMouseDown={onClose}>
      <div
        className={styles.modal}
        onMouseDown={(event) => event.stopPropagation()}
      >
        {/* ==================================================
            HEADER
        ================================================== */}

        <header className={styles.header}>
          <div>
            <span className={styles.badge}>Chi Tiết Đơn Hàng</span>

            <h2>
              Đơn #{order.id}
              {order.tableName &&
                order.tableName !== "—" &&
                ` (${order.tableName})`}
            </h2>
          </div>

          <button
            type="button"
            className={styles.closeButton}
            onClick={onClose}
            title="Đóng"
          >
            <X size={20} />
          </button>
        </header>

        {/* ==================================================
            ORDER INFORMATION
        ================================================== */}

        <section className={styles.infoGrid}>
          <div>
            <span>Thời gian tạo</span>

            <strong>{order.createdAt || "—"}</strong>
          </div>

          <div>
            <span>Nhân viên phục vụ</span>

            <strong>{order.waiterName || "—"}</strong>
          </div>

          <div>
            <span>Loại đơn</span>

            <strong>{getOrderTypeLabel(order.orderType)}</strong>
          </div>

          <div>
            <span>Vị trí / Bàn</span>

            <strong>{order.tableName || "—"}</strong>
          </div>

          <div className={styles.statusInfo}>
            <span>Trạng thái</span>

            <OrderStatusBadge
              status={order.status}
              label={order.progressLabel}
            />
          </div>
        </section>

        {/* ==================================================
            ADDITIONAL INFORMATION
        ================================================== */}

        {hasExtraInfo && (
          <section className={styles.extraInfo}>
            <div className={styles.sectionTitle}>
              <MessageSquareText size={16} />

              <h3>Thông Tin Bổ Sung</h3>
            </div>

            {/* ==============================================
                NORMAL ORDER NOTE
            ============================================== */}

            {order.note && (
              <div className={styles.noteBox}>
                <span className={styles.noteLabel}>Ghi chú đơn hàng</span>

                <p>{order.note}</p>
              </div>
            )}

            {/* ==============================================
                CANCEL REASON
            ============================================== */}

            {order.cancelReason && (
              <div className={styles.cancelReasonBox}>
                <div className={styles.cancelReasonTitle}>
                  <AlertTriangle size={15} />

                  <span>Lý do hủy đơn</span>
                </div>

                <p>{order.cancelReason}</p>
              </div>
            )}

            {/* ==============================================
                DELIVERY INFORMATION
            ============================================== */}

            {isDelivery && (
              <div className={styles.deliverySection}>
                <span className={styles.subTitle}>Thông tin giao hàng</span>

                <div className={styles.deliveryGrid}>
                  {order.customerName && (
                    <div className={styles.deliveryItem}>
                      <UserRound size={15} />

                      <div>
                        <span>Khách hàng</span>

                        <strong>{order.customerName}</strong>
                      </div>
                    </div>
                  )}

                  {order.customerPhone && (
                    <div className={styles.deliveryItem}>
                      <Phone size={15} />

                      <div>
                        <span>Số điện thoại</span>

                        <strong>{order.customerPhone}</strong>
                      </div>
                    </div>
                  )}

                  {order.shippingAddress && (
                    <div
                      className={`${styles.deliveryItem} ${styles.fullWidth}`}
                    >
                      <MapPin size={15} />

                      <div>
                        <span>Địa chỉ giao hàng</span>

                        <strong>{order.shippingAddress}</strong>
                      </div>
                    </div>
                  )}
                </div>
              </div>
            )}
          </section>
        )}

        {/* ==================================================
            ITEMS
        ================================================== */}

        <section className={styles.itemsSection}>
          <h3>Món Ăn Đã Đặt</h3>

          <div className={styles.items}>
            {order.items?.length > 0 ? (
              order.items.map((item) => (
                <div key={item.id} className={styles.item}>
                  <div>
                    <strong>
                      {item.name}
                      {" × "}
                      {item.quantity}
                    </strong>

                    {item.note && <span>Ghi chú: {item.note}</span>}

                    <small>
                      {formatCurrency(item.price)}

                      {" / món"}
                    </small>
                  </div>

                  <strong className={styles.itemAmount}>
                    {formatCurrency(
                      Number(item.lineTotal ?? item.price * item.quantity),
                    )}
                  </strong>
                </div>
              ))
            ) : (
              <div className={styles.emptyItems}>
                Không có món ăn trong đơn hàng.
              </div>
            )}
          </div>
        </section>

        {/* ==================================================
            PAYMENT INFORMATION
        ================================================== */}

        {hasPaymentInfo && (
          <section className={styles.paymentInfo}>
            <div className={styles.sectionTitle}>
              <CreditCard size={16} />

              <h3>Thông Tin Thanh Toán</h3>
            </div>

            <div className={styles.paymentGrid}>
              <div>
                <span>Thu ngân</span>
                <strong>{order.cashierName}</strong>
              </div>
              {order.paymentMethod && (
                <div>
                  <span>Phương thức</span>

                  <strong>{getPaymentMethodLabel(order.paymentMethod)}</strong>
                </div>
              )}

              {order.receiptCode && (
                <div>
                  <span>Mã hóa đơn</span>

                  <strong>{order.receiptCode}</strong>
                </div>
              )}

              {order.paidAt && (
                <div>
                  <span>Thanh toán lúc</span>

                  <strong>{formatPaymentDate(order.paidAt)}</strong>
                </div>
              )}
            </div>
          </section>
        )}

        {/* ==================================================
            BILL
        ================================================== */}

        <section className={styles.bill}>
          <div>
            <span>Tạm tính</span>

            <strong>{formatCurrency(order.subtotal || 0)}</strong>
          </div>

          {Number(order.discountAmount) > 0 && (
            <div className={styles.discountRow}>
              <span>Giảm giá</span>

              <strong>-{formatCurrency(order.discountAmount)}</strong>
            </div>
          )}

          <div>
            <span>
              Thuế VAT
              {Number(order.vatRate) > 0 ? ` (${order.vatRate}%)` : ""}
            </span>

            <strong>{formatCurrency(order.vatAmount || 0)}</strong>
          </div>

          <div className={styles.total}>
            <span>Tổng tiền</span>

            <strong>{formatCurrency(order.totalAmount || 0)}</strong>
          </div>
        </section>

        {/* ==================================================
            FOOTER
        ================================================== */}

        <footer className={styles.footer}>
          <button
            type="button"
            className={styles.secondaryButton}
            onClick={onClose}
          >
            Đóng
          </button>

          {order.isPaid && (
            <button type="button" className={styles.printButton} onClick={() => onPrint(order)}>
              <Printer size={16} />
              In Hóa Đơn
            </button>
          )}
        </footer>
      </div>
    </div>
  );
}

export default OrderDetailsModal;
