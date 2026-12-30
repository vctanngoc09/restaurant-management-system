import { REALTIME_EVENTS as E } from "../../constants/realtime.js";
import { ROLES } from "../../constants/roles.js";

export function changesInbox({ type, data } = {}) {
  switch (type) {
    case E.ORDER_STATUS_CHANGED: return data?.status === "CANCELLED";
    case E.ORDER_ITEM_STATUS_CHANGED: return data?.status === "READY";
    case E.PRODUCT_AVAILABILITY_CHANGED: return data?.status === "OUT_OF_STOCK";
    default: return [
      E.ORDER_CREATED, E.KITCHEN_TICKET_CREATED, E.PAYMENT_REQUESTED,
      E.PAYMENT_COMPLETED, E.SERVICE_REQUEST_CREATED, E.SERVICE_REQUEST_RESOLVED,
    ].includes(type);
  }
}

export function destination(item, roles, path) {
  const admin = roles.includes(ROLES.ADMIN);
  const waiter = roles.includes(ROLES.WAITER);
  if (item.type === E.KITCHEN_TICKET_CREATED) return { path: "/chef" };
  if (item.requestId || item.type === E.ORDER_ITEM_STATUS_CHANGED) {
    if (waiter && (!admin || path === "/waiter" || !item.requestId)) {
      return { path: "/waiter", state: { openWaiterTableId: item.tableId } };
    }
    return { path: "/admin/tables" };
  }
  if (admin && (path.startsWith("/admin") || item.type === E.ORDER_CREATED || !roles.includes(ROLES.CASHIER))) {
    if (item.type === E.PRODUCT_AVAILABILITY_CHANGED) return { path: "/admin/menu" };
    return { path: "/admin/orders", state: { notificationOrderId: item.orderId, paid: item.type === E.PAYMENT_COMPLETED } };
  }
  if (roles.includes(ROLES.CASHIER) && (path === "/cashier" || !waiter || item.type.startsWith("PAYMENT_"))) {
    return { path: "/cashier", state: item.type === E.PAYMENT_REQUESTED ? { notificationOrderId: item.orderId } : null };
  }
  return { path: waiter ? "/waiter" : "/chef" };
}

export function mergePage(previous, page, more) {
  if (more) {
    const ids = new Set(previous.items.map(item => item.id));
    return { ...page, items: [...previous.items, ...page.items.filter(item => !ids.has(item.id))] };
  }
  // A live stream must not keep extending the first page indefinitely.
  // Retain older rows only after the user explicitly opened another page.
  if (previous.items.length <= page.items.length || !page.hasMore) return page;
  const last = page.items.at(-1);
  const overlap = previous.items.findIndex(item => item.id === last?.id);
  if (overlap < 0) return page;
  const items = [...page.items, ...previous.items.slice(overlap + 1)];
  return {
    ...page,
    items: items.slice(0, previous.items.length),
    hasMore: previous.hasMore || items.length > previous.items.length,
  };
}
