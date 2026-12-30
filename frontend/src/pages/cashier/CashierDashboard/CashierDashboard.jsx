import { useEffect, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { toast } from "react-toastify";

import useAuth from "../../../hooks/useAuth";

import useCashierState from "../../../features/cashier/hooks/useCashierState";

import CashierTabs from "../../../features/cashier/components/common/CashierTabs/CashierTabs";

import TableView from "../../../features/cashier/components/tables/TableView/TableView";

import OrderView from "../../../features/cashier/components/orders/OrderView/OrderView";

import NewOrderModal from "../../../features/cashier/components/modals/NewOrderModal/NewOrderModal";

import OrderingModal from "../../../features/cashier/components/modals/OrderingModal/OrderingModal";

import BillingModal from "../../../features/cashier/components/modals/BillingModal/BillingModal";

import ReceiptPrintModal from "../../../features/cashier/components/modals/ReceiptPrintModal/ReceiptPrintModal";

import CashierOrderDetailModal from "../../../features/cashier/components/modals/CashierOrderDetailModal/CashierOrderDetailModal";

import styles from "./CashierDashboard.module.css";

function CashierDashboard() {
  // ==================================================
  // AUTH
  // ==================================================

  const { user } = useAuth();

  // ==================================================
  // CASHIER STATE
  // ==================================================

  const cashier = useCashierState();
  const location = useLocation();
  const navigate = useNavigate();
  useEffect(() => {
    const id = location.state?.notificationOrderId;
    if (!id || cashier.tablesLoading) return;
    const timer = setTimeout(() => {
      const order = cashier.orders.find(row => String(row.backendId) === String(id));
      navigate(location.pathname, { replace: true, state: null });
      if (order) cashier.openOrderDetails(order);
      else toast.info("Đơn này không còn trong danh sách đang phục vụ.");
    }, 0);
    return () => clearTimeout(timer);
  }, [cashier, location, navigate]);

  // ==================================================
  // SERVING ITEM
  //
  // Chặn double click
  // READY -> SERVED
  // ==================================================

  const [servingItemId, setServingItemId] = useState(null);

  // ==================================================
  // ACTIVE ORDERS
  // ==================================================

  const activeOrders = cashier.orders.filter(
    (order) => order.status !== "completed" && order.status !== "cancelled",
  );

  const activeOrderCount = activeOrders.length;

  // ==================================================
  // READY COUNT
  // ==================================================

  const readyItemCount = activeOrders.reduce(
    (total, order) => {
      return (
        total + order.items.filter((item) => item.status === "ready").length
      );
    },

    0,
  );

  // ==================================================
  // CURRENT USER
  // ==================================================

  const currentUserName = user?.fullName || user?.username || "Thu ngân";

  // ==================================================
  // READY -> SERVED
  // ==================================================

  const handleServeItem = async (orderItemId) => {
    if (!orderItemId || servingItemId) {
      return null;
    }

    try {
      setServingItemId(orderItemId);

      return await cashier.serveItem(orderItemId);
    } finally {
      setServingItemId(null);
    }
  };

  // ==================================================
  // RENDER
  // ==================================================

  return (
    <div className={styles.cashierPage}>
      {/* ==================================================
          TABS
      ================================================== */}

      <CashierTabs
        activeTab={cashier.activeTab}
        onTabChange={cashier.setActiveTab}
        tableCount={cashier.tables.length}
        orderCount={activeOrderCount}
        readyItemCount={readyItemCount}
      />

      {/* ==================================================
          TABLES
      ================================================== */}

      {cashier.activeTab === "tables" && (
        <TableView
          tables={cashier.tables}
          orders={cashier.orders}
          onTableClick={cashier.openTable}
          onQuickChannelClick={cashier.openQuickChannel}
        />
      )}

      {/* ==================================================
          ORDERS
      ================================================== */}

      {cashier.activeTab === "orders" && (
        <OrderView
          orders={cashier.orders}
          servingItemId={servingItemId}
          onServeItem={handleServeItem}
          onViewDetail={cashier.openOrderDetails}
          onPayment={cashier.openBilling}
        />
      )}

      <CashierOrderDetailModal
        open={cashier.activeModal === "orderDetail"}
        order={cashier.selectedOrder}
        menuItems={cashier.menuItems}
        servingItemId={servingItemId}
        onServeItem={handleServeItem}
        onAddItems={cashier.openAddItems}
        onPayment={cashier.openBilling}
        onPrintReceipt={cashier.openReceipt}
        onClose={cashier.closeModal}
      />

      {/* ==================================================
          NEW ORDER
      ================================================== */}

      <NewOrderModal
        open={cashier.activeModal === "newOrder"}
        restaurantSetting={cashier.restaurantSetting}
        onClose={cashier.closeModal}
        onStart={cashier.startNewOrder}
      />

      {/* ==================================================
          ORDERING
      ================================================== */}

      <OrderingModal
        open={cashier.activeModal === "ordering"}
        selectedTable={cashier.selectedTable}
        selectedOrder={cashier.selectedOrder}
        orderType={cashier.draftOrderType}
        guestCount={cashier.draftGuestCount}
        shippingDetail={cashier.draftShippingDetail}
        menuItems={cashier.menuItems}
        restaurantSetting={cashier.restaurantSetting}
        promotions={cashier.promotions}
        onClose={cashier.closeModal}
        onSave={cashier.saveOrderItems}
        onCreatePrepaidOrder={cashier.createPrepaidOrder}
        onPayCash={cashier.payCash}
        onCreateVietQr={cashier.createVietQr}
        onGetVietQrStatus={cashier.getVietQrStatus}
        onCompleteVietQr={cashier.completeVietQr}
        onCancelOrder={cashier.cancelAwaitingPaymentOrder}
      />

      {/* ==================================================
          BILLING
      ================================================== */}

      <BillingModal
        open={cashier.activeModal === "billing"}
        selectedOrder={cashier.selectedOrder}
        preparing={cashier.billingPreparing}
        restaurantSetting={cashier.restaurantSetting}
        promotions={cashier.promotions}
        onPayCash={cashier.payCash}
        onCreateVietQr={cashier.createVietQr}
        onGetVietQrStatus={cashier.getVietQrStatus}
        onCompleteVietQr={cashier.completeVietQr}
        onCancelOrder={cashier.cancelAwaitingPaymentOrder}
        onClose={cashier.closeModal}
      />

      {/* ==================================================
          RECEIPT
      ================================================== */}

      <ReceiptPrintModal
        open={cashier.activeModal === "receipt"}
        orderId={cashier.selectedOrder?.backendId}
        selectedOrder={cashier.selectedOrder}
        currentUserName={currentUserName}
        restaurantSetting={cashier.restaurantSetting}
        onClose={cashier.closeModal}
      />
    </div>
  );
}

export default CashierDashboard;
