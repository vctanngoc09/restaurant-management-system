import { Armchair, Download, Hash, MapPin, QrCode, X } from "lucide-react";

import { useEffect, useState } from "react";

import { toast } from "react-toastify";

import tableService from "../../../services/tableService";

import styles from "./TableDetailModal.module.css";

// ==================================================
// STATUS
// ==================================================

const STATUS_LABELS = {
  AVAILABLE: "Bàn trống",

  OCCUPIED: "Đang có khách",

  MAINTENANCE: "Đang bảo trì",

  INACTIVE: "Ngừng hoạt động",
};

// ==================================================
// COMPONENT
// ==================================================

function TableDetailModal({ open, table, onClose }) {
  // ==================================================
  // DETAIL
  // ==================================================

  const [tableDetail, setTableDetail] = useState(null);

  // ==================================================
  // QR
  // ==================================================

  const [qrUrl, setQrUrl] = useState(null);

  const [qrBlob, setQrBlob] = useState(null);

  // ==================================================
  // LOADING
  // ==================================================

  const [loading, setLoading] = useState(false);

  // ==================================================
  // LOAD DETAIL + QR
  // ==================================================

  useEffect(() => {
    if (!open || !table?.id) {
      return undefined;
    }

    let objectUrl = null;

    let cancelled = false;

    const loadData = async () => {
      try {
        setLoading(true);

        setTableDetail(table);

        const [detailResponse, qrImageBlob] = await Promise.all([
          tableService.getById(table.id),

          tableService.getQrCode(table.id),
        ]);

        if (cancelled) {
          return;
        }

        const detail = detailResponse?.data || table;

        setTableDetail(detail);

        objectUrl = URL.createObjectURL(qrImageBlob);

        setQrBlob(qrImageBlob);

        setQrUrl(objectUrl);
      } catch (error) {
        console.error("LOAD TABLE DETAIL ERROR:", error);

        toast.error(
          error.response?.data?.message || "Không thể tải mã QR của bàn.",
        );
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    loadData();

    // ==============================================
    // CLEAN OBJECT URL
    // ==============================================

    return () => {
      cancelled = true;

      if (objectUrl) {
        URL.revokeObjectURL(objectUrl);
      }
    };
  }, [open, table?.id]);

  // ==================================================
  // CLOSE
  // ==================================================

  const handleClose = () => {
    if (loading) {
      return;
    }

    onClose?.();
  };

  // ==================================================
  // DOWNLOAD QR
  // ==================================================

  const handleDownloadQr = () => {
    if (!qrBlob || !qrUrl) {
      toast.error("Mã QR chưa sẵn sàng.");

      return;
    }

    const tableNumber =
      tableDetail?.tableNumber || table?.tableNumber || table?.id;

    const anchor = document.createElement("a");

    anchor.href = qrUrl;

    anchor.download = `QR-BAN-${tableNumber}.png`;

    document.body.appendChild(anchor);

    anchor.click();

    anchor.remove();

    toast.success(`Đã tải mã QR bàn ${tableNumber}.`);
  };

  // ==================================================
  // NOT OPEN
  // ==================================================

  if (!open || !table) {
    return null;
  }

  const currentTable = tableDetail || table;

  const statusLabel =
    STATUS_LABELS[currentTable.status] ||
    currentTable.status ||
    "Không xác định";

  const statusClass =
    currentTable.status === "AVAILABLE"
      ? styles.availableStatus
      : currentTable.status === "OCCUPIED"
        ? styles.occupiedStatus
        : currentTable.status === "MAINTENANCE"
          ? styles.maintenanceStatus
          : styles.inactiveStatus;

  return (
    <div className={styles.backdrop} onMouseDown={handleClose}>
      <section
        className={styles.modal}
        onMouseDown={(event) => event.stopPropagation()}
      >
        {/* ==================================================
            HEADER
        ================================================== */}

        <header className={styles.header}>
          <div className={styles.headerInfo}>
            <div className={styles.headerIcon}>
              <QrCode size={20} />
            </div>

            <div>
              <h2>Chi Tiết Bàn {currentTable.tableNumber}</h2>

              <p>Xem và tải mã QR dành riêng cho bàn</p>
            </div>
          </div>

          <button
            type="button"
            className={styles.closeButton}
            onClick={handleClose}
            title="Đóng"
          >
            <X size={19} />
          </button>
        </header>

        {/* ==================================================
            CONTENT
        ================================================== */}

        <div className={styles.content}>
          {/* ==============================================
              TABLE INFO
          ============================================== */}

          <div className={styles.infoPanel}>
            <div className={styles.tableHero}>
              <div className={styles.tableIcon}>
                <Armchair size={24} />
              </div>

              <div>
                <span>Bàn ăn</span>

                <strong>{currentTable.tableNumber}</strong>
              </div>
            </div>

            <div className={styles.infoGrid}>
              {/* ID */}

              <div className={styles.infoItem}>
                <div className={styles.infoIcon}>
                  <Hash size={16} />
                </div>

                <div>
                  <span>ID bàn</span>

                  <strong>#{currentTable.id}</strong>
                </div>
              </div>

              {/* AREA */}

              <div className={styles.infoItem}>
                <div className={styles.infoIcon}>
                  <MapPin size={16} />
                </div>

                <div>
                  <span>Khu vực</span>

                  <strong>{currentTable.areaName || "Chưa có khu vực"}</strong>
                </div>
              </div>
            </div>

            {/* STATUS */}

            <div className={styles.statusRow}>
              <span>Trạng thái hiện tại</span>

              <strong className={statusClass}>
                <i />

                {statusLabel}
              </strong>
            </div>

            <div className={styles.guideBox}>
              <strong>QR dùng để làm gì?</strong>

              <p>
                Mã QR này được gắn riêng với{" "}
                <b>bàn {currentTable.tableNumber}</b>. Admin có thể tải ảnh về
                máy, in hoặc photo và đặt trực tiếp trên bàn để khách quét.
              </p>
            </div>
          </div>

          {/* ==============================================
              QR PANEL
          ============================================== */}

          <div className={styles.qrPanel}>
            <div className={styles.qrTitle}>
              <QrCode size={17} />

              <div>
                <strong>QR Bàn {currentTable.tableNumber}</strong>

                <span>Quét để truy cập trang dành cho khách</span>
              </div>
            </div>

            <div className={styles.qrFrame}>
              {loading ? (
                <div className={styles.qrLoading}>
                  <div className={styles.spinner} />

                  <span>Đang tạo mã QR...</span>
                </div>
              ) : qrUrl ? (
                <img
                  src={qrUrl}
                  alt={`QR bàn ${currentTable.tableNumber}`}
                  className={styles.qrImage}
                />
              ) : (
                <div className={styles.qrError}>Không tải được mã QR.</div>
              )}
            </div>

            <div className={styles.qrTableLabel}>
              <span>HỦ TIẾU RESTO</span>

              <strong>BÀN {currentTable.tableNumber}</strong>

              <small>Quét mã để sử dụng dịch vụ tại bàn</small>
            </div>

            <button
              type="button"
              className={styles.downloadButton}
              disabled={loading || !qrUrl}
              onClick={handleDownloadQr}
            >
              <Download size={17} />
              Tải Mã QR PNG
            </button>

            <p className={styles.downloadHint}>
              File sẽ được lưu với tên:{" "}
              <strong>QR-BAN-{currentTable.tableNumber}.png</strong>
            </p>
          </div>
        </div>

        {/* ==================================================
            FOOTER
        ================================================== */}

        <footer className={styles.footer}>
          <span>Mỗi bàn sử dụng một mã QR riêng biệt.</span>

          <button
            type="button"
            className={styles.doneButton}
            onClick={handleClose}
          >
            Hoàn tất
          </button>
        </footer>
      </section>
    </div>
  );
}

export default TableDetailModal;
