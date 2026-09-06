import {
  AlertTriangle,
  CheckCircle2,
  LoaderCircle,
  PackageX,
  X,
} from "lucide-react";

import styles from "./OutOfStockModal.module.css";

function OutOfStockModal({
  open,

  menuItems = [],

  loading = false,

  stockActionId = null,

  onToggleStock,

  onClose,
}) {
  if (!open) {
    return null;
  }

  return (
    <div className={styles.overlay} onMouseDown={onClose}>
      <div
        className={styles.modal}
        onMouseDown={(event) => event.stopPropagation()}
      >
        {/* HEADER */}

        <div className={styles.header}>
          <div>
            <AlertTriangle size={20} />

            <h2>Quản Lý Báo Hết Món Tức Thời</h2>
          </div>

          <button type="button" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        {/* BODY */}

        <div className={styles.body}>
          <p className={styles.description}>
            Bếp có thể báo hết món ngay lập tức. Món được báo hết sẽ không còn
            khả dụng khi nhân viên tạo đơn mới.
          </p>

          {loading ? (
            <div className={styles.description}>Đang tải danh sách món...</div>
          ) : menuItems.length === 0 ? (
            <div className={styles.description}>
              Không có món nào để hiển thị.
            </div>
          ) : (
            <div className={styles.menuList}>
              {menuItems.map((item) => {
                const outOfStock = item.status === "out_of_stock";

                const updating = String(stockActionId) === String(item.id);

                return (
                  <div key={item.id} className={styles.menuItem}>
                    <div>
                      <strong>{item.name}</strong>

                      <span>{item.price.toLocaleString("vi-VN")}đ</span>

                      <small
                        className={
                          outOfStock
                            ? styles.outOfStockStatus
                            : styles.availableStatus
                        }
                      >
                        {outOfStock ? "● Đang hết món" : "● Đang bán"}
                      </small>
                    </div>

                    <button
                      type="button"
                      disabled={updating}
                      className={
                        outOfStock ? styles.outButton : styles.availableButton
                      }
                      onClick={() => onToggleStock(item)}
                    >
                      {updating ? (
                        <>
                          <LoaderCircle size={15} />
                          Đang cập nhật...
                        </>
                      ) : outOfStock ? (
                        <>
                          <CheckCircle2 size={15} />
                          Bật bán lại
                        </>
                      ) : (
                        <>
                          <PackageX size={15} />
                          Báo hết
                        </>
                      )}
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* FOOTER */}

        <div className={styles.footer}>
          <button type="button" onClick={onClose}>
            Đóng
          </button>
        </div>
      </div>
    </div>
  );
}

export default OutOfStockModal;
