import { BellRing, ChevronRight, Clock3, MapPin } from "lucide-react";

import styles from "./WaiterServiceRequestPanel.module.css";

// ==================================================
// TIME
// ==================================================

function formatTime(value) {
  if (!value) {
    return "";
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return "";
  }

  return new Intl.DateTimeFormat("vi-VN", {
    hour: "2-digit",

    minute: "2-digit",
  }).format(date);
}

// ==================================================
// COMPONENT
// ==================================================

function WaiterServiceRequestPanel({
  requests = [],

  resolvingId,

  onAccept,
}) {
  if (requests.length === 0) {
    return null;
  }

  return (
    <section className={styles.panel}>
      {/* ==================================================
          HEADER
      ================================================== */}

      <header className={styles.header}>
        <div className={styles.title}>
          <div className={styles.titleIcon}>
            <BellRing size={18} />
          </div>

          <div>
            <strong>Yêu cầu từ khách</strong>

            <span>{requests.length} yêu cầu đang chờ</span>
          </div>
        </div>

        <span className={styles.count}>{requests.length}</span>
      </header>

      {/* ==================================================
          REQUESTS
      ================================================== */}

      <div className={styles.list}>
        {requests.map((request) => {
          const resolving = String(resolvingId) === String(request.id);

          return (
            <article key={request.id} className={styles.card}>
              <div className={styles.requestInfo}>
                <div className={styles.bell}>
                  <BellRing size={18} />
                </div>

                <div className={styles.info}>
                  <strong>Bàn {request.tableNumber}</strong>

                  <p>Khách đang muốn gọi thêm món</p>

                  <div className={styles.meta}>
                    <span>
                      <MapPin size={12} />

                      {request.areaName || "Chưa phân khu"}
                    </span>

                    <span>
                      <Clock3 size={12} />

                      {formatTime(request.createdAt)}
                    </span>
                  </div>
                </div>
              </div>

              <button
                type="button"
                disabled={resolving}
                onClick={() => onAccept?.(request)}
              >
                {resolving ? "Đang nhận..." : "Nhận & mở bàn"}

                {!resolving && <ChevronRight size={15} />}
              </button>
            </article>
          );
        })}
      </div>
    </section>
  );
}

export default WaiterServiceRequestPanel;
