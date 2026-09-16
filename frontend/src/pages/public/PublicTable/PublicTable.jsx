import {
  BellRing,
  ChefHat,
  CheckCircle2,
  Clock3,
  MapPin,
  RefreshCw,
  Search,
  ShoppingBag,
  Soup,
  UtensilsCrossed,
  X,
} from "lucide-react";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";

import { useParams } from "react-router-dom";

import { toast } from "react-toastify";

import publicTableService from "../../../services/publicTableService";

import usePublicTableRealtime from "../../../hooks/usePublicTableRealtime";

import usePublicWaiterRequest from "../../../hooks/usePublicWaiterRequest";

import styles from "./PublicTable.module.css";

// ==================================================
// MONEY
// ==================================================

function formatCurrency(value) {
  return new Intl.NumberFormat("vi-VN", {
    style: "currency",
    currency: "VND",
    maximumFractionDigits: 0,
  }).format(Number(value) || 0);
}

// ==================================================
// ITEM STATUS
// ==================================================

const ITEM_STATUS = {
  PENDING: {
    label: "Chờ chế biến",
    className: "pending",
  },

  COOKING: {
    label: "Đang chế biến",
    className: "cooking",
  },

  READY: {
    label: "Món đã sẵn sàng",
    className: "ready",
  },

  SERVED: {
    label: "Đã phục vụ",
    className: "served",
  },

  CANCELLED: {
    label: "Đã hủy",
    className: "cancelled",
  },
};

// ==================================================
// PUBLIC TABLE REALTIME EVENTS
// ==================================================

const TABLE_REALTIME_EVENTS = new Set([
  "ORDER_CREATED",
  "ORDER_ITEMS_ADDED",
  "ORDER_STATUS_CHANGED",
  "ORDER_ITEM_STATUS_CHANGED",
  "PAYMENT_COMPLETED",
  "TABLE_STATUS_CHANGED",
]);

// ==================================================
// STATUS ICON
// ==================================================

function ItemStatusIcon({ status }) {
  switch (status) {
    case "COOKING":
      return <ChefHat size={14} />;

    case "READY":
      return <BellRing size={14} />;

    case "SERVED":
      return <CheckCircle2 size={14} />;

    default:
      return <Clock3 size={14} />;
  }
}

// ==================================================
// COMPONENT
// ==================================================

function PublicTable() {
  const { qrToken } = useParams();

  // ==================================================
  // CALL WAITER
  // ==================================================

  const {
    pendingRequest,

    requesting: requestingWaiter,

    requestWaiter,

    handleRealtimeEvent: handleWaiterRequestRealtime,
  } = usePublicWaiterRequest(qrToken);

  // ==================================================
  // TABLE DATA
  // ==================================================

  const [tableData, setTableData] = useState(null);

  const [loading, setLoading] = useState(true);

  const [refreshing, setRefreshing] = useState(false);

  const [error, setError] = useState("");

  // ==================================================
  // MENU
  // ==================================================

  const [menuItems, setMenuItems] = useState([]);

  const [menuLoading, setMenuLoading] = useState(true);

  const [menuSearch, setMenuSearch] = useState("");

  const [categoryFilter, setCategoryFilter] = useState("all");

  // ==================================================
  // MOBILE ORDER DRAWER
  // ==================================================

  const [mobileOrderOpen, setMobileOrderOpen] = useState(false);

  // ==================================================
  // REALTIME DEBOUNCE TIMERS
  // ==================================================

  const tableReloadTimerRef = useRef(null);

  const menuReloadTimerRef = useRef(null);

  // ==================================================
  // LOAD TABLE
  //
  // GET
  // /api/public/tables/{qrToken}
  // ==================================================

  const loadTable = useCallback(
    async ({ silent = false } = {}) => {
      if (!qrToken) {
        setError("Mã QR không hợp lệ.");

        setLoading(false);

        return;
      }

      try {
        if (!silent) {
          setLoading(true);
        }

        setError("");

        const response = await publicTableService.getByQrToken(qrToken);

        setTableData(response?.data || null);
      } catch (error) {
        console.error("LOAD PUBLIC TABLE ERROR:", error);

        const message =
          error.response?.data?.message ||
          "Không thể tải thông tin bàn. Vui lòng quét lại mã QR.";

        setError(message);
      } finally {
        if (!silent) {
          setLoading(false);
        }
      }
    },
    [qrToken],
  );

  // ==================================================
  // LOAD MENU
  //
  // GET
  // /api/public/tables/{qrToken}/menu
  // ==================================================

  const loadMenu = useCallback(
    async ({ silent = false } = {}) => {
      if (!qrToken) {
        return;
      }

      try {
        if (!silent) {
          setMenuLoading(true);
        }

        const response = await publicTableService.getMenu(qrToken);

        setMenuItems(Array.isArray(response?.data) ? response.data : []);
      } catch (error) {
        console.error("LOAD PUBLIC MENU ERROR:", error);
      } finally {
        if (!silent) {
          setMenuLoading(false);
        }
      }
    },
    [qrToken],
  );

  // ==================================================
  // MANUAL REFRESH
  //
  // Refresh cả:
  // - thông tin bàn / order
  // - menu
  // ==================================================

  const handleManualRefresh = async () => {
    if (refreshing) {
      return;
    }

    try {
      setRefreshing(true);

      await Promise.allSettled([
        loadTable({
          silent: true,
        }),

        loadMenu({
          silent: true,
        }),
      ]);
    } finally {
      setRefreshing(false);
    }
  };

  // ==================================================
  // REALTIME TABLE RELOAD
  //
  // Một thao tác business có thể phát nhiều event.
  //
  // Ví dụ:
  // PAYMENT_COMPLETED
  // ORDER_STATUS_CHANGED
  // TABLE_STATUS_CHANGED
  //
  // Debounce để không spam REST API.
  // ==================================================

  const scheduleTableReload = useCallback(() => {
    window.clearTimeout(tableReloadTimerRef.current);

    tableReloadTimerRef.current = window.setTimeout(() => {
      loadTable({
        silent: true,
      });
    }, 120);
  }, [loadTable]);

  // ==================================================
  // REALTIME MENU RELOAD
  // ==================================================

  const scheduleMenuReload = useCallback(() => {
    window.clearTimeout(menuReloadTimerRef.current);

    menuReloadTimerRef.current = window.setTimeout(() => {
      loadMenu({
        silent: true,
      });
    }, 120);
  }, [loadMenu]);

  // ==================================================
  // PUBLIC WEBSOCKET
  //
  // Guest không cần JWT.
  //
  // Subscribe:
  //
  // /topic/public/tables/{qrToken}
  // /topic/public/menu
  // ==================================================

  const { connected: realtimeConnected } = usePublicTableRealtime({
    qrToken,

    // ==============================================
    // TABLE / ORDER EVENTS
    // ==============================================

    onTableEvent: (event) => {
      // ==============================================
      // SERVICE REQUEST
      // ==============================================

      handleWaiterRequestRealtime(event);

      // ==============================================
      // ORDER / TABLE
      // ==============================================

      if (TABLE_REALTIME_EVENTS.has(event?.type)) {
        scheduleTableReload();
      }
    },

    // ==============================================
    // MENU EVENTS
    // ==============================================

    onMenuEvent: (event) => {
      if (event?.type === "PRODUCT_AVAILABILITY_CHANGED") {
        scheduleMenuReload();
      }
    },
  });

  // ==================================================
  // CLEANUP TIMERS
  // ==================================================

  useEffect(() => {
    return () => {
      window.clearTimeout(tableReloadTimerRef.current);

      window.clearTimeout(menuReloadTimerRef.current);
    };
  }, []);

  // ==================================================
  // FIRST LOAD
  //
  // Không polling.
  //
  // Sau first load:
  // WebSocket chịu trách nhiệm cập nhật.
  // ==================================================

  useEffect(() => {
    loadTable();

    loadMenu();
  }, [loadTable, loadMenu]);

  // ==================================================
  // MOBILE DRAWER - LOCK BODY + ESC TO CLOSE
  // ==================================================

  useEffect(() => {
    if (!mobileOrderOpen) {
      return undefined;
    }

    const previousOverflow = document.body.style.overflow;

    document.body.style.overflow = "hidden";

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setMobileOrderOpen(false);
      }
    };

    window.addEventListener("keydown", handleEscape);

    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener("keydown", handleEscape);
    };
  }, [mobileOrderOpen]);

  // ==================================================
  // ORDER ITEMS
  // ==================================================

  const items = useMemo(() => {
    return Array.isArray(tableData?.items) ? tableData.items : [];
  }, [tableData?.items]);

  // ==================================================
  // TOTAL QUANTITY
  // ==================================================

  const totalQuantity = useMemo(() => {
    return items.reduce((total, item) => {
      return total + (Number(item.quantity) || 0);
    }, 0);
  }, [items]);

  // ==================================================
  // MENU CATEGORIES
  // ==================================================

  const categories = useMemo(() => {
    const values = menuItems.map((item) => item.categoryName).filter(Boolean);

    return ["all", ...Array.from(new Set(values))];
  }, [menuItems]);

  // ==================================================
  // FILTER MENU
  // ==================================================

  const filteredMenu = useMemo(() => {
    const keyword = menuSearch.trim().toLowerCase();

    return menuItems.filter((item) => {
      const matchCategory =
        categoryFilter === "all" || item.categoryName === categoryFilter;

      const productName = String(item.name || "").toLowerCase();

      const matchSearch = !keyword || productName.includes(keyword);

      return matchCategory && matchSearch;
    });
  }, [menuItems, menuSearch, categoryFilter]);

  // ==================================================
  // CALL WAITER
  // ==================================================

  const handleRequestOrder = async () => {
    if (tableData?.tableStatus === "INACTIVE") {
      toast.warning("Bàn này hiện đã ngừng hoạt động.");

      return;
    }

    if (tableData?.tableStatus === "MAINTENANCE") {
      toast.warning("Bàn này hiện đang bảo trì.");

      return;
    }

    if (pendingRequest) {
      toast.info("Bạn đã gọi nhân viên. Vui lòng chờ nhân viên đến hỗ trợ.");

      return;
    }

    await requestWaiter();
  };

  // ==================================================
  // LOADING
  // ==================================================

  if (loading) {
    return (
      <div className={styles.page}>
        <div className={styles.loadingScreen}>
          <div className={styles.logoMark}>
            <Soup size={28} />
          </div>

          <div className={styles.loader} />

          <strong>Hủ Tiếu RESTO</strong>

          <span>Đang tải thông tin bàn...</span>
        </div>
      </div>
    );
  }

  // ==================================================
  // ERROR
  // ==================================================

  if (error || !tableData) {
    return (
      <div className={styles.page}>
        <div className={styles.errorScreen}>
          <div className={styles.errorIcon}>
            <Soup size={28} />
          </div>

          <h1>Không thể mở bàn</h1>

          <p>{error || "Không tìm thấy thông tin bàn."}</p>

          <button type="button" onClick={() => loadTable()}>
            <RefreshCw size={16} />
            Thử lại
          </button>
        </div>
      </div>
    );
  }

  // ==================================================
  // DERIVED DATA
  // ==================================================

  const hasActiveOrder = Boolean(tableData.hasActiveOrder);

  const canRequestWaiter =
    tableData.tableStatus !== "INACTIVE" &&
    tableData.tableStatus !== "MAINTENANCE";

  // ==================================================
  // RENDER
  // ==================================================

  return (
    <div className={styles.page}>
      {/* ==================================================
          HEADER
      ================================================== */}

      <header className={styles.header}>
        <div className={styles.headerInner}>
          <div className={styles.brand}>
            <div className={styles.brandIcon}>
              <Soup size={24} />
            </div>

            <div>
              <strong>Hủ Tiếu</strong>

              <span>RESTO</span>
            </div>
          </div>

          <div className={styles.headerActions}>
            <button
              type="button"
              className={styles.mobileCartButton}
              onClick={() => setMobileOrderOpen(true)}
              aria-label={`Xem ${totalQuantity} món đã gọi`}
              title="Món đã gọi"
            >
              <ShoppingBag size={17} />

              <span className={styles.mobileCartBadge}>{totalQuantity}</span>
            </button>

            <button
              type="button"
              className={styles.refreshButton}
              disabled={refreshing}
              onClick={handleManualRefresh}
              title="Cập nhật dữ liệu"
            >
              <RefreshCw
                size={17}
                className={refreshing ? styles.spinning : ""}
              />
            </button>
          </div>
        </div>
      </header>

      {/* ==================================================
          MAIN
      ================================================== */}

      <main className={styles.main}>
        {/* ==================================================
            TABLE HERO
        ================================================== */}

        <section className={styles.tableHero}>
          <div className={styles.heroTop}>
            <div>
              <span className={styles.welcomeLabel}>Xin chào quý khách</span>

              <h1>Bàn {tableData.tableNumber}</h1>

              <div className={styles.area}>
                <MapPin size={13} />

                {tableData.areaName || "Khu vực nhà hàng"}
              </div>
            </div>

            <div className={styles.tableBadge}>
              <UtensilsCrossed size={21} />
            </div>
          </div>

          <p className={styles.heroMessage}>{tableData.message}</p>
        </section>

        {/* ==================================================
            REALTIME STATUS
        ================================================== */}

        <div className={styles.realtimeStatus}>
          <span
            className={
              realtimeConnected ? styles.realtimeOnline : styles.realtimeOffline
            }
          >
            <i />

            {realtimeConnected
              ? "Cập nhật trực tiếp"
              : "Đang kết nối realtime..."}
          </span>
        </div>

        {/* ==================================================
            CURRENT ORDER - DESKTOP / TABLET

            Mobile dùng nút giỏ hàng ở header + drawer bên phải.
        ================================================== */}

        <section className={styles.desktopOrderSection}>
          {hasActiveOrder ? (
            <>
              {/* ==============================================
                TITLE
            ============================================== */}

              <div className={styles.sectionHeader}>
                <div>
                  <h2>Món của bạn</h2>

                  <p>{totalQuantity} món trong đơn hiện tại</p>
                </div>

                <span className={styles.liveBadge}>Đang phục vụ</span>
              </div>

              {/* ==============================================
                ITEMS
            ============================================== */}

              <div className={styles.itemList}>
                {items.map((item, index) => {
                  const status = ITEM_STATUS[item.status] || {
                    label: item.status || "Đang xử lý",

                    className: "pending",
                  };

                  const lineTotal =
                    Number(item.lineTotal) ||
                    Number(item.price) * Number(item.quantity);

                  return (
                    <article
                      key={item.id ?? `${item.productName}-${index}`}
                      className={styles.itemCard}
                    >
                      {/* NUMBER */}

                      <div className={styles.itemNumber}>
                        {String(index + 1).padStart(2, "0")}
                      </div>

                      {/* INFO */}

                      <div className={styles.itemInfo}>
                        <div className={styles.itemTop}>
                          <div>
                            <h3>{item.productName}</h3>

                            <span className={styles.unitPrice}>
                              {formatCurrency(item.price)}

                              {" / món"}
                            </span>
                          </div>

                          <span className={styles.quantity}>
                            ×{item.quantity}
                          </span>
                        </div>

                        {/* NOTE */}

                        {item.note && (
                          <div className={styles.itemNote}>
                            Ghi chú: {item.note}
                          </div>
                        )}

                        {/* BOTTOM */}

                        <div className={styles.itemBottom}>
                          <span
                            className={`${styles.itemStatus} ${
                              styles[status.className]
                            }`}
                          >
                            <ItemStatusIcon status={item.status} />

                            {status.label}
                          </span>

                          <strong>{formatCurrency(lineTotal)}</strong>
                        </div>
                      </div>
                    </article>
                  );
                })}
              </div>

              {/* ==============================================
                TOTAL
            ============================================== */}

              <section className={styles.totalCard}>
                <div>
                  <span>Tổng tạm tính</span>

                  <small>{totalQuantity} món</small>
                </div>

                <strong>{formatCurrency(tableData.totalPrice)}</strong>
              </section>
            </>
          ) : (
            // ==================================================
            // EMPTY ORDER
            // ==================================================

            <section className={styles.emptyOrder}>
              <div className={styles.emptyOrderIcon}>
                <UtensilsCrossed size={28} />
              </div>

              <h2>Chưa có món trong bàn</h2>

              <p>{tableData.message || "Hiện tại bàn chưa có món ăn nào."}</p>
            </section>
          )}
        </section>

        {/* ==================================================
            PUBLIC MENU
        ================================================== */}

        <section className={styles.menuSection}>
          {/* ==============================================
              MENU HEADER
          ============================================== */}

          <div className={styles.menuHeader}>
            <div>
              <span className={styles.menuEyebrow}>THỰC ĐƠN</span>

              <h2>Khám Phá Món Ăn</h2>

              <p>
                Bạn có thể xem thực đơn tại đây. Khi muốn gọi thêm món, hãy gọi
                nhân viên phục vụ.
              </p>
            </div>
          </div>

          {/* ==============================================
              SEARCH
          ============================================== */}

          <div className={styles.menuSearch}>
            <Search size={16} />

            <input
              type="text"
              value={menuSearch}
              placeholder="Tìm món ăn..."
              onChange={(event) => setMenuSearch(event.target.value)}
            />
          </div>

          {/* ==============================================
              CATEGORY
          ============================================== */}

          <div className={styles.categoryList}>
            {categories.map((category) => (
              <button
                key={category}
                type="button"
                className={
                  categoryFilter === category
                    ? styles.categoryActive
                    : styles.categoryButton
                }
                onClick={() => setCategoryFilter(category)}
              >
                {category === "all" ? "Tất cả" : category}
              </button>
            ))}
          </div>

          {/* ==============================================
              MENU LIST
          ============================================== */}

          {menuLoading ? (
            <div className={styles.menuLoading}>Đang tải thực đơn...</div>
          ) : filteredMenu.length === 0 ? (
            <div className={styles.menuEmpty}>Không tìm thấy món phù hợp.</div>
          ) : (
            <div className={styles.menuGrid}>
              {filteredMenu.map((product) => {
                const available = product.status === "AVAILABLE";

                return (
                  <article
                    key={product.id}
                    className={`${styles.menuCard} ${
                      !available ? styles.menuCardUnavailable : ""
                    }`}
                  >
                    {/* ==================================
                          IMAGE
                      ================================== */}

                    <div className={styles.menuImageWrap}>
                      {product.urlImg ? (
                        <img
                          src={product.urlImg}
                          alt={product.name}
                          className={styles.menuImage}
                          loading="lazy"
                        />
                      ) : (
                        <div className={styles.menuImageFallback}>
                          <Soup size={28} />
                        </div>
                      )}

                      <span
                        className={
                          available
                            ? styles.availableBadge
                            : styles.outOfStockBadge
                        }
                      >
                        {available ? "Còn món" : "Tạm hết"}
                      </span>
                    </div>

                    {/* ==================================
                          PRODUCT
                      ================================== */}

                    <div className={styles.menuCardBody}>
                      <span className={styles.menuCategory}>
                        {product.categoryName || "Món ăn"}
                      </span>

                      <h3>{product.name}</h3>

                      <strong className={styles.menuPrice}>
                        {formatCurrency(product.price)}
                      </strong>

                      {/* ==================================
                            KHÔNG CÓ:
                            - nút +
                            - add cart
                            - quantity
                            - đặt món

                            Guest chỉ xem.
                        ================================== */}
                    </div>
                  </article>
                );
              })}
            </div>
          )}

          {/* ==============================================
              CALL WAITER

              Đây là nút duy nhất trên trang.
          ============================================== */}

          {canRequestWaiter && (
            <div className={styles.callWaiterBox}>
              <div className={styles.callWaiterContent}>
                <div className={styles.callWaiterIcon}>
                  {pendingRequest ? (
                    <Clock3 size={20} />
                  ) : (
                    <BellRing size={20} />
                  )}
                </div>

                <div>
                  <strong>
                    {pendingRequest
                      ? "Đã gọi nhân viên"
                      : "Bạn muốn gọi thêm món?"}
                  </strong>

                  <p>
                    {pendingRequest
                      ? "Yêu cầu đã được gửi. Vui lòng chờ nhân viên đến bàn."
                      : "Gọi nhân viên phục vụ để được hỗ trợ gọi món."}
                  </p>
                </div>
              </div>

              <button
                type="button"
                disabled={requestingWaiter || Boolean(pendingRequest)}
                onClick={handleRequestOrder}
              >
                {requestingWaiter ? (
                  <>
                    <RefreshCw size={17} className={styles.spinning} />
                    Đang Gửi...
                  </>
                ) : pendingRequest ? (
                  <>
                    <Clock3 size={17} />
                    Đã Gọi Nhân Viên
                  </>
                ) : (
                  <>
                    <BellRing size={17} />
                    Gọi Nhân Viên Để Gọi Món
                  </>
                )}
              </button>
            </div>
          )}
        </section>

        {/* ==================================================
            FOOTER MESSAGE
        ================================================== */}

        <p className={styles.autoRefreshText}>
          {realtimeConnected
            ? "Trạng thái món và thực đơn được cập nhật trực tiếp."
            : "Đang kết nối hệ thống cập nhật trực tiếp..."}
        </p>
      </main>

      {/* ==================================================
          MOBILE ORDER DRAWER

          Mobile only:
          - nút giỏ hàng nằm bên phải header
          - bấm vào mới xem danh sách món đã gọi
      ================================================== */}

      {mobileOrderOpen && (
        <div
          className={styles.mobileOrderOverlay}
          role="presentation"
          onClick={() => setMobileOrderOpen(false)}
        >
          <aside
            className={styles.mobileOrderDrawer}
            role="dialog"
            aria-modal="true"
            aria-label="Danh sách món đã gọi"
            onClick={(event) => event.stopPropagation()}
          >
            <header className={styles.mobileOrderDrawerHeader}>
              <div>
                <span>ĐƠN TẠI BÀN</span>
                <h2>Bàn {tableData.tableNumber}</h2>
              </div>

              <button
                type="button"
                onClick={() => setMobileOrderOpen(false)}
                aria-label="Đóng danh sách món"
              >
                <X size={19} />
              </button>
            </header>

            <div className={styles.mobileOrderSummary}>
              <div>
                <span>Món đã gọi</span>
                <strong>{totalQuantity} món</strong>
              </div>

              <div>
                <span>Tạm tính</span>
                <strong>{formatCurrency(tableData.totalPrice)}</strong>
              </div>
            </div>

            <div className={styles.mobileOrderDrawerBody}>
              {hasActiveOrder && items.length > 0 ? (
                <div className={styles.mobileOrderList}>
                  {items.map((item, index) => {
                    const status = ITEM_STATUS[item.status] || {
                      label: item.status || "Đang xử lý",
                      className: "pending",
                    };

                    const lineTotal =
                      Number(item.lineTotal) ||
                      Number(item.price) * Number(item.quantity);

                    return (
                      <article
                        key={item.id ?? `${item.productName}-${index}`}
                        className={styles.mobileOrderItem}
                      >
                        <div className={styles.mobileOrderItemTop}>
                          <div>
                            <span className={styles.mobileOrderIndex}>
                              {String(index + 1).padStart(2, "0")}
                            </span>

                            <div>
                              <h3>{item.productName}</h3>
                              <small>{formatCurrency(item.price)} / món</small>
                            </div>
                          </div>

                          <span className={styles.mobileOrderQuantity}>
                            ×{item.quantity}
                          </span>
                        </div>

                        {item.note && (
                          <p className={styles.mobileOrderNote}>
                            Ghi chú: {item.note}
                          </p>
                        )}

                        <div className={styles.mobileOrderItemBottom}>
                          <span
                            className={`${styles.itemStatus} ${
                              styles[status.className]
                            }`}
                          >
                            <ItemStatusIcon status={item.status} />
                            {status.label}
                          </span>

                          <strong>{formatCurrency(lineTotal)}</strong>
                        </div>
                      </article>
                    );
                  })}
                </div>
              ) : (
                <div className={styles.mobileOrderEmpty}>
                  <ShoppingBag size={28} />
                  <strong>Chưa có món đã gọi</strong>
                  <span>Khi nhân viên tạo đơn, món sẽ xuất hiện tại đây.</span>
                </div>
              )}
            </div>
          </aside>
        </div>
      )}

      {/* ==================================================
          MOBILE FIXED CALL BAR

          Không trượt theo menu.
          Desktop vẫn dùng callWaiterBox cũ.
      ================================================== */}

      {canRequestWaiter && (
        <div className={styles.mobileCallBar}>
          <button
            type="button"
            disabled={requestingWaiter || Boolean(pendingRequest)}
            onClick={handleRequestOrder}
          >
            {requestingWaiter ? (
              <>
                <RefreshCw size={17} className={styles.spinning} />
                Đang gửi yêu cầu...
              </>
            ) : pendingRequest ? (
              <>
                <Clock3 size={17} />
                Đã gọi nhân viên · Vui lòng chờ
              </>
            ) : (
              <>
                <BellRing size={17} />
                Gọi Nhân Viên Để Gọi Món
              </>
            )}
          </button>
        </div>
      )}
    </div>
  );
}

export default PublicTable;
