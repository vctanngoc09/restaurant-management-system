import { useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import {
  Bell, BellRing, CheckCheck, ChevronRight, ChefHat, CircleCheck,
  CircleX, ClipboardList, CookingPot, Loader2, PackageX, Receipt, Volume2, VolumeX,
} from "lucide-react";
import useAuth from "../../hooks/useAuth";
import { ROLES } from "../../constants/roles";
import useWaiterServiceRequests from "../waiter/hooks/useWaiterServiceRequests";
import useNotificationSound from "./useNotificationSound";
import useNotifications from "./useNotifications";
import { destination } from "./notificationRules";
import styles from "../../components/layout/Header/Header.module.css";

const icons = {
  ORDER_CREATED: ClipboardList,
  KITCHEN_TICKET_CREATED: ChefHat,
  SERVICE_REQUEST_CREATED: BellRing,
  ORDER_ITEM_STATUS_CHANGED: CookingPot,
  PAYMENT_REQUESTED: Receipt,
  PAYMENT_COMPLETED: CircleCheck,
  ORDER_STATUS_CHANGED: CircleX,
  PRODUCT_AVAILABILITY_CHANGED: PackageX,
};

function timeLabel(value) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleString("vi-VN", {
    hour: "2-digit", minute: "2-digit", day: "2-digit", month: "2-digit",
  });
}

export default function NotificationBell({ wrapperRef, open, onToggle, onClose }) {
  const { roles } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [sound, toggleSound] = useNotificationSound();
  const inbox = useNotifications(open, sound, pathname === "/chef");
  const waiter = roles.includes(ROLES.WAITER);
  const service = useWaiterServiceRequests({ enabled: waiter });
  const [pendingOnly, setPendingOnly] = useState(false);
  const count = inbox.unreadCount;
  const pending = service.requests;
  const items = pendingOnly ? pending.map(request => ({
    id: "pending-" + request.id, requestId: request.id, tableId: request.tableId,
    title: "Khách gọi nhân viên", type: "SERVICE_REQUEST_CREATED",
    detail: ["Bàn " + request.tableNumber, request.areaName].filter(Boolean).join(" · "),
    occurredAt: request.createdAt,
  })) : inbox.items;

  function visit(item) {
    if (!pendingOnly) void inbox.markRead(item);
    const target = destination(item, roles, pathname);
    onClose();
    navigate(target.path, { state: target.state });
  }

  async function accept(item) {
    const resolved = await service.resolveRequest(item.requestId);
    void inbox.refresh();
    if (!resolved) {
      void service.reload(true);
      return;
    }
    onClose();
    navigate("/waiter", { state: { openWaiterTableId: item.tableId } });
  }

  return (
    <>
      <button type="button" className={styles.iconButton}
        title={sound ? "Tắt âm thanh thông báo" : "Bật âm thanh thông báo"}
        aria-pressed={sound} onClick={toggleSound}>
        {sound ? <Volume2 size={18} /> : <VolumeX size={18} />}
      </button>
      <div ref={wrapperRef} className={styles.notificationWrapper}>
        <button type="button" aria-label="Thông báo" title="Thông báo" aria-expanded={open}
          className={`${styles.iconButton} ${styles.notificationButton} ${open ? styles.iconButtonActive : ""}`}
          onClick={() => {
            if (!open && waiter) void service.reload(true);
            if (!open) setPendingOnly(false);
            onToggle();
          }}>
          <Bell size={18} />
          {count > 0 && <span aria-live="polite" className={styles.notificationBadge}>{count > 99 ? "99+" : count}</span>}
        </button>
        {open && (
          <section className={styles.notificationMenu} aria-label="Danh sách thông báo">
            <div className={styles.notificationMenuHeader}>
              <div>
                <strong>Thông báo</strong>
                <span>{count ? `${count} chưa đọc` : "Không có thông báo mới"}</span>
              </div>
              {count > 0 && (
                <button type="button" className={styles.inboxLink} onClick={() => void inbox.markRead()}>
                  <CheckCheck size={15} /> Đọc tất cả
                </button>
              )}
            </div>
            {waiter && (
              <div className={styles.inboxTabs}>
                <button type="button" aria-pressed={!pendingOnly} onClick={() => setPendingOnly(false)}>Tất cả</button>
                <button type="button" aria-pressed={pendingOnly} onClick={() => setPendingOnly(true)}>
                  Cần phục vụ ({pending.length})
                </button>
              </div>
            )}
            <div className={styles.notificationBody}>
              {inbox.error && !pendingOnly && (
                <button className={styles.inboxLink} type="button" onClick={() => void inbox.refresh()}>
                  Chưa tải được thông báo. Thử lại
                </button>
              )}
              {!items.length && (!inbox.error || pendingOnly) && (
                <div className={styles.notificationState}>
                  {(pendingOnly ? service.loading : inbox.busy)
                    ? <Loader2 className={styles.notificationSpinner} size={20} />
                    : <><Bell size={22} /><strong>{pendingOnly ? "Không có yêu cầu đang chờ" : "Chưa có thông báo"}</strong></>}
                </div>
              )}
              {items.map(item => {
                const Icon = icons[item.type] || Bell;
                const unread = !pendingOnly && !item.readAt;
                const actionable = waiter && item.requestId && !item.resolvedAt &&
                  pending.some(request => request.id === item.requestId);
                return (
                  <article key={item.id} className={styles.notificationItem} data-unread={unread}>
                    <button className={styles.notificationItemTop} type="button" onClick={() => visit(item)}>
                      <span className={styles.notificationItemIcon} data-type={item.type}><Icon size={18} /></span>
                      <span className={styles.notificationItemInfo}>
                        <span className={styles.notificationItemTitle}>
                          <strong>{item.title}</strong>
                          {unread && <span>Mới</span>}
                        </span>
                        <span className={styles.inboxDetail}>{item.detail}</span>
                        <span className={styles.notificationMeta}>
                          <span>{timeLabel(item.occurredAt)}{item.resolvedAt && " · Đã tiếp nhận"}</span>
                        </span>
                      </span>
                    </button>
                    {actionable && (
                      <button type="button" className={styles.notificationAction} disabled={Boolean(service.resolvingId)}
                        onClick={() => void accept(item)}>
                        {service.resolvingId === item.requestId ? "Đang nhận…" : "Nhận & mở bàn"} <ChevronRight size={14} />
                      </button>
                    )}
                  </article>
                );
              })}
              {!pendingOnly && inbox.hasMore && (
                <button type="button" className={styles.moreNotifications} disabled={inbox.busy}
                  onClick={() => void inbox.refresh(items.at(-1).id)}>
                  {inbox.busy ? "Đang tải…" : "Xem thêm"}
                </button>
              )}
            </div>
          </section>
        )}
      </div>
    </>
  );
}
