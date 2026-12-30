import { useCallback, useEffect, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";

import { toast } from "react-toastify";

import PaginationFooter from "../../../components/common/Pagination/PaginationFooter";

import OrderFilters from "../../../features/admin/components/orders/OrderFilters/OrderFilters";

import OrderTable from "../../../features/admin/components/orders/OrderTable/OrderTable";

import OrderDetailsModal from "../../../features/admin/components/orders/OrderDetailsModal/OrderDetailsModal";

import adminOrderService from "../../../features/admin/services/adminOrderService";

import usePagination from "../../../hooks/usePagination";

import useRealtimeSubscription from "../../../hooks/useRealtimeSubscription";

import { REALTIME_EVENTS, REALTIME_TOPICS } from "../../../constants/realtime";

import { ORDER_STATUS, ORDER_TYPE } from "../../../constants/orderStatus";

import ReceiptPrintModal from "../../../features/cashier/components/modals/ReceiptPrintModal/ReceiptPrintModal";

import CancelOrderModal from "../../../features/admin/components/orders/CancelOrderModal/CancelOrderModal";

import { useStaffOptions } from "../../../features/admin/hooks/useFilterOptions";
import styles from "./Orders.module.css";

// ==================================================
// FILTER -> BACKEND ENUM
// ==================================================

const STATUS_TO_BACKEND = {
  [ORDER_STATUS.NEW]: "PENDING",

  [ORDER_STATUS.COOKING]: "PROCESSING",

  [ORDER_STATUS.PENDING_PAYMENT]: "AWAITING_PAYMENT",

  [ORDER_STATUS.COMPLETED]: "COMPLETED",

  [ORDER_STATUS.CANCELLED]: "CANCELLED",
};

const TYPE_TO_BACKEND = {
  [ORDER_TYPE.DINE_IN]: "DINE_IN",

  [ORDER_TYPE.TAKE_AWAY]: "TAKE_AWAY",

  [ORDER_TYPE.DELIVERY]: "DELIVERY",
};

const CANCEL_REASON_MARKER = "[CANCEL_REASON]";

function parseOrderNote(value) {
  const raw = String(value || "");

  const markerIndex = raw.lastIndexOf(CANCEL_REASON_MARKER);

  // Không phải order bị hủy
  if (markerIndex < 0) {
    return {
      note: raw.trim(),

      cancelReason: "",
    };
  }

  return {
    note: raw.slice(0, markerIndex).trim(),

    cancelReason: raw.slice(markerIndex + CANCEL_REASON_MARKER.length).trim(),
  };
}

// ==================================================
// BACKEND -> FRONTEND STATUS
// ==================================================

function normalizeOrderStatus(status) {
  switch (status) {
    case "PENDING":
      return ORDER_STATUS.NEW;

    case "PROCESSING":
      return ORDER_STATUS.COOKING;

    case "AWAITING_PAYMENT":
      return ORDER_STATUS.PENDING_PAYMENT;

    case "COMPLETED":
      return ORDER_STATUS.COMPLETED;

    case "CANCELLED":
      return ORDER_STATUS.CANCELLED;

    default:
      return ORDER_STATUS.NEW;
  }
}

// ==================================================
// BACKEND -> FRONTEND TYPE
// ==================================================

function normalizeOrderType(type) {
  switch (type) {
    case "DINE_IN":
      return ORDER_TYPE.DINE_IN;

    case "TAKE_AWAY":
      return ORDER_TYPE.TAKE_AWAY;

    case "DELIVERY":
      return ORDER_TYPE.DELIVERY;

    default:
      return ORDER_TYPE.DINE_IN;
  }
}

// ==================================================
// STATUS LABEL
// ==================================================

function getStatusLabel(status) {
  switch (status) {
    case ORDER_STATUS.NEW:
      return "Mới tạo";

    case ORDER_STATUS.COOKING:
      return "Đang xử lý";

    case ORDER_STATUS.PENDING_PAYMENT:
      return "Chờ thanh toán";

    case ORDER_STATUS.COMPLETED:
      return "Đã hoàn thành";

    case ORDER_STATUS.CANCELLED:
      return "Đã hủy đơn";

    default:
      return "Không xác định";
  }
}

// ==================================================
// PROGRESS
// ==================================================

function getProgressPercentage(status) {
  switch (status) {
    case ORDER_STATUS.NEW:
      return 20;

    case ORDER_STATUS.COOKING:
      return 60;

    case ORDER_STATUS.PENDING_PAYMENT:
      return 90;

    case ORDER_STATUS.COMPLETED:
      return 100;

    case ORDER_STATUS.CANCELLED:
      return 0;

    default:
      return 0;
  }
}

// ==================================================
// DATE
// ==================================================

function formatDateTime(value) {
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
// NORMALIZE ITEM
// ==================================================

function normalizeOrderItem(item) {
  return {
    id: item.id,

    productId: item.productId,

    name: item.productName,

    price: Number(item.price) || 0,

    quantity: Number(item.quantity) || 0,

    note: item.note || "",

    status: item.status,

    lineTotal: Number(item.lineTotal) || 0,
  };
}

// ==================================================
// NORMALIZE ORDER
// ==================================================

function normalizeOrder(order, receipt = null) {
  const status = normalizeOrderStatus(order.status);

  const orderType = normalizeOrderType(order.orderType);

  const subtotal = Number(receipt?.subtotal ?? order.totalPrice ?? 0);

  const discountAmount = Number(receipt?.discountAmount ?? 0);

  const vatRate = Number(receipt?.vatRate ?? 0);

  const vatAmount = Number(receipt?.vatAmount ?? 0);

  const totalAmount = Number(receipt?.totalAmount ?? order.paidAmount ?? order.totalPrice ?? 0);

  const parsedNote = parseOrderNote(order.note);

  let tableName = "—";

  if (orderType === ORDER_TYPE.DINE_IN) {
    tableName = order.tableNumber ? `Bàn ${order.tableNumber}` : "Tại chỗ";
  } else if (orderType === ORDER_TYPE.TAKE_AWAY) {
    tableName = "Mang về";
  } else if (orderType === ORDER_TYPE.DELIVERY) {
    tableName = order.shippingDetail?.customerName
      ? order.shippingDetail.customerName
      : "Giao hàng";
  }

  return {
    // Backend ID
    backendId: order.id,

    // UI ID
    id: String(order.id),

    createdAt: formatDateTime(order.createdAt),

    rawCreatedAt: order.createdAt,

    orderType,

    status,

    progressPercentage: getProgressPercentage(status),

    progressLabel: getStatusLabel(status),

    note: parsedNote.note,

    cancelReason: parsedNote.cancelReason,

    tableId: order.tableId,

    tableName,

    waiterName: order.staffName || "—",

    staffId: order.staffId,

    customerName: order.shippingDetail?.customerName || "",

    customerPhone: order.shippingDetail?.customerPhone || "",

    shippingAddress: order.shippingDetail?.address || "",

    guestCount: null,

    items: (order.items || []).map(normalizeOrderItem),

    subtotal,

    discountAmount,

    vatRate,

    vatAmount,

    totalAmount,

    cashierName: receipt?.cashierName || order.cashierName || "—",
    isPaid: Boolean(receipt || order.paidAmount != null),
    paymentMethod: receipt?.paymentMethod || order.paymentMethod || null,

    paidAt: receipt?.paidAt || order.paidAt || null,
    paidTime: formatDateTime(receipt?.paidAt || order.paidAt),

    receiptCode: receipt?.receiptCode || null,
  };
}

// ==================================================
// REALTIME EVENTS AFFECTING ADMIN ORDER PAGE
// ==================================================

const ADMIN_ORDER_REALTIME_EVENTS = new Set([
  REALTIME_EVENTS.ORDER_CREATED,

  REALTIME_EVENTS.ORDER_ITEMS_ADDED,

  REALTIME_EVENTS.ORDER_STATUS_CHANGED,

  REALTIME_EVENTS.KITCHEN_TICKET_CREATED,

  REALTIME_EVENTS.KITCHEN_TICKET_UPDATED,

  REALTIME_EVENTS.ORDER_ITEM_STATUS_CHANGED,

  REALTIME_EVENTS.PAYMENT_REQUESTED,

  REALTIME_EVENTS.PAYMENT_COMPLETED,
]);

// ==================================================
// COMPONENT
// ==================================================

const initialFilters = {
  keyword: "", status: "all", orderType: "all",
  startDate: "", endDate: "", startTime: "", endTime: "",
  staffId: "", cashierId: "", categoryId: "", productId: "", minAmount: "", maxAmount: "",
};

export default function Orders() {
  const staff = useStaffOptions();
  // ==================================================
  // DATA
  // ==================================================

  const [orders, setOrders] = useState([]);

  const [loadedQuery, setLoadedQuery] = useState(null);

  // ==================================================
  // FILTER
  // ==================================================

  const [filters, setFilters] = useState(initialFilters);
  const [applied, setApplied] = useState(initialFilters);
  const requestId = useRef(0);
  const invalidAmount = filters.minAmount !== "" && filters.maxAmount !== "" &&
    Number(filters.minAmount) > Number(filters.maxAmount);

  // ==================================================
  // MODAL
  // ==================================================

  const [selectedOrder, setSelectedOrder] = useState(null);

  const [printOrder, setPrintOrder] = useState(null);

  const [cancelTarget, setCancelTarget] = useState(null);

  const [cancellingOrderId, setCancellingOrderId] = useState(null);

  // ==================================================
  // PAGINATION
  // ==================================================

  const {
    page,

    size,

    totalElements,

    totalPages,

    changeSize,

    setPage,

    resetPage,

    updatePagination,
  } = usePagination({
    initialPage: 0,

    initialSize: 10,
  });

  // ==================================================
  // Debounce typing and reset pagination together with the new query.
  // ==================================================

  useEffect(() => {
    if (invalidAmount || filters === applied) return;
    const timer = window.setTimeout(() => {
      setApplied(filters);
      resetPage();
    }, 300);
    return () => window.clearTimeout(timer);
  }, [filters, applied, invalidAmount, resetPage]);

  // ==================================================
  // FETCH ORDERS
  // ==================================================

  const loading = loadedQuery?.filters !== applied || loadedQuery?.page !== page || loadedQuery?.size !== size;
  const fetchOrders = useCallback(
    async () => {
      const id = ++requestId.current;
      try {
        const response = await adminOrderService.getAll({
          ...applied, page, size,
          status: STATUS_TO_BACKEND[applied.status],
          orderType: TYPE_TO_BACKEND[applied.orderType],
        });
        if (id !== requestId.current) return;

        const pageData = response.data;

        const normalizedOrders = (pageData?.content || []).map((order) =>
          normalizeOrder(order),
        );

        setOrders(normalizedOrders);

        updatePagination(pageData);
      } catch (error) {
        if (id !== requestId.current) return;
        setOrders([]);
        updatePagination({});
        console.error(error);

        toast.error(
          error.response?.data?.message || "Không thể tải danh sách đơn hàng.",
        );
      } finally {
        if (id === requestId.current) {
          setLoadedQuery({ filters: applied, page, size });
        }
      }
    },
    [page, size, applied, updatePagination],
  );

  // ==================================================
  // INITIAL / PAGINATION / FILTER FETCH
  // ==================================================

  useEffect(() => {
    const timer = window.setTimeout(fetchOrders, 0);
    return () => {
      window.clearTimeout(timer);
      requestId.current += 1;
    };
  }, [fetchOrders]);

  // ==================================================
  // DETAILS
  // ==================================================

  const handleViewOrder = useCallback(async (order) => {
    try {
      const response = await adminOrderService.getById(order.backendId);

      const detail = response.data;

      let receipt = null;

      if (order.isPaid) {
        const receiptResponse = await adminOrderService.getReceipt(order.backendId);
        receipt = receiptResponse.data;
      }

      setSelectedOrder(normalizeOrder(detail, receipt));
    } catch (error) {
      console.error(error);

      toast.error(
        error.response?.data?.message || "Không thể tải chi tiết đơn hàng.",
      );
    }
  }, []);

  const location = useLocation();
  const navigate = useNavigate();
  useEffect(() => {
    const id = location.state?.notificationOrderId;
    if (!id) return;
    const timer = setTimeout(() => {
      navigate(location.pathname, { replace: true, state: null });
      void handleViewOrder({ backendId: id, isPaid: location.state.paid });
    }, 0);
    return () => clearTimeout(timer);
  }, [location, navigate, handleViewOrder]);

  // ==================================================
  // PRINT
  // ==================================================

  // ==================================================
  // PRINT RECEIPT
  // ==================================================

  const handlePrintOrder = (order) => {
    if (!order?.backendId) {
      toast.error("Không xác định được mã đơn hàng.");

      return;
    }

    // ==============================================
    // Không cần GET tại đây.
    //
    // Mở modal trước.
    // Modal tự GET receipt và có loading state.
    // ==============================================

    setPrintOrder(order);
  };

  // ==================================================
  // CANCEL
  //
  // ==================================================

  const handleCancelOrder = (order) => {
    if (!order) {
      return;
    }

    if (
      order.status === ORDER_STATUS.COMPLETED ||
      order.status === ORDER_STATUS.CANCELLED
    ) {
      toast.warning("Đơn hàng này không thể hủy.");

      return;
    }

    setCancelTarget(order);
  };

  const handleConfirmCancelOrder = async (reason) => {
    if (!cancelTarget?.backendId) {
      return;
    }

    try {
      setCancellingOrderId(cancelTarget.backendId);

      await adminOrderService.cancel(cancelTarget.backendId, reason);

      toast.success(`Đã hủy đơn #${cancelTarget.id}.`);

      // Nếu Detail đang mở đúng order này
      // thì đóng lại.
      if (selectedOrder?.backendId === cancelTarget.backendId) {
        setSelectedOrder(null);
      }

      setCancelTarget(null);

      // Refresh ngay.
      // Không phụ thuộc WebSocket.
      await fetchOrders();
    } catch (error) {
      console.error("CANCEL ORDER ERROR:", error);

      toast.error(error.response?.data?.message || "Không thể hủy đơn hàng.");
    } finally {
      setCancellingOrderId(null);
    }
  };

  // ==================================================
  // REALTIME
  // ==================================================

  const realtimeRefreshTimerRef = useRef(null);

  const handleAdminRealtime = useCallback(
    (event) => {
      if (!ADMIN_ORDER_REALTIME_EVENTS.has(event?.type)) {
        return;
      }

      /*
       * Một action có thể phát nhiều event:
       *
       * PAYMENT_COMPLETED
       * ORDER_STATUS_CHANGED
       * TABLE_STATUS_CHANGED
       *
       * debounce để không gọi API liên tục.
       */

      if (realtimeRefreshTimerRef.current) {
        window.clearTimeout(realtimeRefreshTimerRef.current);
      }

      realtimeRefreshTimerRef.current = window.setTimeout(() => {
        fetchOrders();
      }, 150);
    },
    [fetchOrders],
  );

  useRealtimeSubscription(REALTIME_TOPICS.ADMIN, handleAdminRealtime, true);

  useEffect(() => {
    return () => {
      if (realtimeRefreshTimerRef.current) {
        window.clearTimeout(realtimeRefreshTimerRef.current);
      }
    };
  }, [fetchOrders]);

  // ==================================================
  // RENDER
  // ==================================================

  return (
    <div className={styles.page}>
      <header className={styles.panelHeader}><h2>Quản lý đơn hàng</h2></header>
      <section className={styles.panel} aria-label="Bộ lọc đơn hàng">
        <OrderFilters
          staff={staff}
          filters={filters}
          onChange={(changes) => setFilters((prev) => ({ ...prev, ...changes }))}
          onReset={() => setFilters(initialFilters)}
          invalidAmount={invalidAmount}
        />
      </section>

      <section className={styles.panel} aria-busy={loading}>
        <strong className={styles.resultInfo}>
          {loading ? "Đang tải đơn hàng…" : `${totalElements} đơn hàng`}
        </strong>
        <OrderTable
          orders={orders}
          onView={handleViewOrder}
          onPrint={handlePrintOrder}
          onCancel={handleCancelOrder}
        />
      </section>

      <div className={styles.panel}>
        <PaginationFooter
          page={page}
          size={size}
          totalElements={totalElements}
          totalPages={totalPages}
          itemLabel="đơn hàng"
          loading={loading}
          onPageChange={setPage}
          onPageSizeChange={changeSize}
        />
      </div>

      <OrderDetailsModal
        order={selectedOrder}
        onClose={() => setSelectedOrder(null)}
        onPrint={handlePrintOrder}
      />

      <ReceiptPrintModal
        open={Boolean(printOrder)}
        orderId={printOrder?.backendId}
        selectedOrder={printOrder}
        receiptLoader={adminOrderService.getReceipt}
        onClose={() => setPrintOrder(null)}
      />

      <CancelOrderModal
        open={Boolean(cancelTarget)}
        order={cancelTarget}
        loading={cancellingOrderId === cancelTarget?.backendId}
        onClose={() => {
          if (!cancellingOrderId) {
            setCancelTarget(null);
          }
        }}
        onConfirm={handleConfirmCancelOrder}
      />
    </div>
  );
}
