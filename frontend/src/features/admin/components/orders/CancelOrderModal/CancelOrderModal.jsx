import { useEffect, useState } from "react";

import { AlertTriangle, Ban, LoaderCircle, X } from "lucide-react";

import styles from "./CancelOrderModal.module.css";

const QUICK_REASONS = [
  "Khách đổi ý",
  "Nhập nhầm đơn",
  "Khách rời quán",
  "Không thể phục vụ món",
];

function CancelOrderModal({
  open,
  order,
  loading = false,
  onClose,
  onConfirm,
}) {
  const [reason, setReason] = useState("");

  useEffect(() => {
    if (open) {
      setReason("");
    }
  }, [open, order?.backendId]);

  if (!open || !order) {
    return null;
  }

  const normalizedReason = reason.trim();

  const handleSubmit = async (event) => {
    event.preventDefault();

    if (!normalizedReason || loading) {
      return;
    }

    await onConfirm(normalizedReason);
  };

  return (
    <div className={styles.overlay}>
      <form className={styles.modal} onSubmit={handleSubmit}>
        {/* ==============================================
            HEADER
        ============================================== */}

        <div className={styles.header}>
          <div className={styles.headerTitle}>
            <div className={styles.warningIcon}>
              <AlertTriangle size={20} />
            </div>

            <div>
              <h2>Xác Nhận Hủy Đơn</h2>

              <p>Thao tác này không thể hoàn tác</p>
            </div>
          </div>

          <button
            type="button"
            className={styles.closeButton}
            disabled={loading}
            onClick={onClose}
          >
            <X size={19} />
          </button>
        </div>

        {/* ==============================================
            BODY
        ============================================== */}

        <div className={styles.body}>
          <div className={styles.orderInfo}>
            <div>
              <span>Đơn hàng</span>

              <strong>#{order.id}</strong>
            </div>

            <div>
              <span>Vị trí</span>

              <strong>{order.tableName || "—"}</strong>
            </div>

            <div>
              <span>Tổng tiền</span>

              <strong>
                {Number(order.totalAmount || 0).toLocaleString("vi-VN")}đ
              </strong>
            </div>
          </div>

          <div className={styles.warningBox}>
            <AlertTriangle size={17} />

            <span>
              Hủy đơn sẽ giải phóng bàn, gỡ đơn khỏi màn hình bếp và hủy giao
              dịch VietQR đang chờ nếu có.
            </span>
          </div>

          {/* ==============================================
              QUICK REASON
          ============================================== */}

          <div className={styles.field}>
            <label>Lý do hủy nhanh</label>

            <div className={styles.quickReasons}>
              {QUICK_REASONS.map((item) => (
                <button
                  key={item}
                  type="button"
                  className={
                    reason === item ? styles.reasonActive : styles.reasonButton
                  }
                  onClick={() => setReason(item)}
                >
                  {item}
                </button>
              ))}
            </div>
          </div>

          {/* ==============================================
              TEXTAREA
          ============================================== */}

          <div className={styles.field}>
            <div className={styles.labelRow}>
              <label htmlFor="cancel-reason">
                Lý do hủy đơn
                <span>*</span>
              </label>

              <small>{reason.length}/200</small>
            </div>

            <textarea
              id="cancel-reason"
              value={reason}
              maxLength={200}
              rows={4}
              disabled={loading}
              placeholder="Ví dụ: Khách đổi ý, nhập nhầm đơn..."
              onChange={(event) => setReason(event.target.value)}
            />
          </div>
        </div>

        {/* ==============================================
            FOOTER
        ============================================== */}

        <div className={styles.footer}>
          <button
            type="button"
            className={styles.secondaryButton}
            disabled={loading}
            onClick={onClose}
          >
            Quay lại
          </button>

          <button
            type="submit"
            className={styles.dangerButton}
            disabled={!normalizedReason || loading}
          >
            {loading ? (
              <>
                <LoaderCircle size={17} className={styles.spinner} />
                Đang hủy...
              </>
            ) : (
              <>
                <Ban size={17} />
                Xác nhận hủy đơn
              </>
            )}
          </button>
        </div>
      </form>
    </div>
  );
}

export default CancelOrderModal;
