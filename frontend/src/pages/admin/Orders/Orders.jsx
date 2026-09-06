import { useCallback, useEffect, useRef, useState } from "react";

import { toast } from "react-toastify";

import Pagination from "../../../components/common/Pagination/Pagination";

import AdminPageHeader from "../../../features/admin/components/common/AdminPageHeader/AdminPageHeader";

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

  const totalAmount = Number(receipt?.totalAmount ?? order.totalPrice ?? 0);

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

    paymentMethod: receipt?.paymentMethod || null,

    paidAt: receipt?.paidAt || null,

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

function Orders() {
  // ==================================================
  // DATA
  // ==================================================

  const [orders, setOrders] = useState([]);

  const [loading, setLoading] = useState(true);

  // ==================================================
  // FILTER
  // ==================================================

  const [searchQuery, setSearchQuery] = useState("");

  const [debouncedSearch, setDebouncedSearch] = useState("");

  const [statusFilter, setStatusFilter] = useState("all");

  const [typeFilter, setTypeFilter] = useState("all");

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

    hasNext,

    hasPrevious,

    setPage,

    resetPage,

    updatePagination,
  } = usePagination({
    initialPage: 0,

    initialSize: 8,
  });

  // ==================================================
  // SEARCH DEBOUNCE
  // ==================================================

  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      setDebouncedSearch(searchQuery.trim());

      resetPage();
    }, 350);

    return () => {
      window.clearTimeout(timeoutId);
    };
  }, [searchQuery, resetPage]);

  // ==================================================
  // FETCH ORDERS
  // ==================================================

  const fetchOrders = useCallback(
    async ({ showLoading = false } = {}) => {
      try {
        if (showLoading) {
          setLoading(true);
        }

        const backendStatus =
          statusFilter === "all" ? undefined : STATUS_TO_BACKEND[statusFilter];

        const backendType =
          typeFilter === "all" ? undefined : TYPE_TO_BACKEND[typeFilter];

        const response = await adminOrderService.getAll({
          page,

          size,

          keyword: debouncedSearch,

          status: backendStatus,

          orderType: backendType,
        });

        const pageData = response.data;

        const normalizedOrders = (pageData?.content || []).map((order) =>
          normalizeOrder(order),
        );

        setOrders(normalizedOrders);

        updatePagination(pageData);
      } catch (error) {
        console.error(error);

        toast.error(
          error.response?.data?.message || "Không thể tải danh sách đơn hàng.",
        );
      } finally {
        if (showLoading) {
          setLoading(false);
        }
      }
    },
    [page, size, debouncedSearch, statusFilter, typeFilter, updatePagination],
  );

  // ==================================================
  // INITIAL / PAGINATION / FILTER FETCH
  // ==================================================

  useEffect(() => {
    fetchOrders({
      showLoading: true,
    });
  }, [fetchOrders]);

  // ==================================================
  // FILTER HANDLERS
  // ==================================================

  const handleStatusChange = (value) => {
    setStatusFilter(value);

    resetPage();
  };

  const handleTypeChange = (value) => {
    setTypeFilter(value);

    resetPage();
  };

  // ==================================================
  // DETAILS
  // ==================================================

  const handleViewOrder = async (order) => {
    try {
      const response = await adminOrderService.getById(order.backendId);

      const detail = response.data;

      let receipt = null;

      /*
       * Payment có thể đã SUCCESS nhưng order
       * TAKE_AWAY / DELIVERY chưa COMPLETED.
       *
       * Vì vậy thử lấy receipt cho mọi loại order.
       */

      try {
        const receiptResponse = await adminOrderService.getReceipt(
          order.backendId,
        );

        receipt = receiptResponse.data;
      } catch (receiptError) {
        /*
         * 404 ở đây chỉ có nghĩa:
         * order chưa thanh toán.
         *
         * Không cần báo lỗi cho user.
         */

        if (receiptError.response?.status !== 404) {
          console.error(receiptError);
        }
      }

      setSelectedOrder(normalizeOrder(detail, receipt));
    } catch (error) {
      console.error(error);

      toast.error(
        error.response?.data?.message || "Không thể tải chi tiết đơn hàng.",
      );
    }
  };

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
  // Không còn fake setState nữa.
  //
  // Backend hiện chưa có nghiệp vụ cancel order.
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
      await fetchOrders({
        showLoading: false,
      });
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
        fetchOrders({
          showLoading: false,
        });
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
  }, []);

  // ==================================================
  // RENDER
  // ==================================================

  return (
    <div className={styles.page}>
      <AdminPageHeader title="Danh Sách Quản Lý Đơn Hàng" />

      <section className={styles.panel}>
        <div className={styles.panelHeader}>
          <div>
            <h2>Quản Lý Tất Cả Đơn Hàng</h2>

            <p>Tra cứu và theo dõi đơn hàng theo thời gian thực</p>
          </div>

          <OrderFilters
            searchQuery={searchQuery}
            onSearchChange={setSearchQuery}
            statusFilter={statusFilter}
            onStatusChange={handleStatusChange}
            typeFilter={typeFilter}
            onTypeChange={handleTypeChange}
          />
        </div>

        <div className={styles.resultInfo}>
          <span>
            {loading ? (
              "Đang tải danh sách đơn hàng..."
            ) : (
              <>
                Hiển thị <strong>{orders.length}</strong>
                {" / "}
                {totalElements} đơn hàng
              </>
            )}
          </span>
        </div>

        <OrderTable
          orders={orders}
          onView={handleViewOrder}
          onPrint={handlePrintOrder}
          onCancel={handleCancelOrder}
        />

        <Pagination
          page={page}
          totalPages={totalPages}
          hasNext={hasNext}
          hasPrevious={hasPrevious}
          onPageChange={setPage}
        />
      </section>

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

export default Orders;
