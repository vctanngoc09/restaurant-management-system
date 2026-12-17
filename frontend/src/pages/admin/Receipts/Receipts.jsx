import { useEffect, useState } from "react";
import { Banknote, RefreshCw, Printer, QrCode, RotateCcw, Wallet } from "lucide-react";
import { toast } from "react-toastify";
import PaginationFooter from "../../../components/common/Pagination/PaginationFooter";
import SearchInput from "../../../components/common/SearchInput/SearchInput";
import DateRangePicker from "../../../features/admin/components/common/AdminPageHeader/DateRangePicker";
import ReceiptPrintModal from "../../../features/cashier/components/modals/ReceiptPrintModal/ReceiptPrintModal";
import adminOrderService from "../../../features/admin/services/adminOrderService";
import useRealtimeSubscription from "../../../hooks/useRealtimeSubscription";
import { REALTIME_EVENTS, REALTIME_TOPICS } from "../../../constants/realtime";
import { formatCurrency } from "../../../utils/formatCurrency";
import filters from "../../../features/admin/components/orders/OrderFilters/OrderFilters.module.css";
import table from "../../../features/admin/components/orders/OrderTable/OrderTable.module.css";
import MenuFilters from "../../../features/admin/components/orders/OrderFilters/MenuFilters";
import { useStaffOptions } from "../../../features/admin/hooks/useFilterOptions";
import styles from "./Receipts.module.css";

const statusLabels = {
  SUCCESS: "Thành công",
  PENDING: "Đang chờ",
  FAILED: "Thất bại",
  CANCELLED: "Đã hủy",
  EXPIRED: "Hết hạn",
};

function todayFilters() {
  const today = new Intl.DateTimeFormat("sv-SE", { timeZone: "Asia/Ho_Chi_Minh" }).format(new Date());
  return {
    startDate: today, endDate: today, startTime: "", endTime: "",
    categoryId: "", productId: "", paymentStatus: "",
    paymentMethod: "", cashierId: "", receiptCode: "", page: 0, size: 10,
  };
}

const dateTime = new Intl.DateTimeFormat("vi-VN", {
  day: "2-digit", month: "2-digit", year: "numeric",
  hour: "2-digit", minute: "2-digit", second: "2-digit",
});

export default function Receipts() {
  const staff = useStaffOptions();
  const [query, setQuery] = useState(todayFilters);
  const [result, setResult] = useState(null);
  const [refresh, setRefresh] = useState(0);
  const [receipt, setReceipt] = useState(null);
  const [opening, setOpening] = useState(null);
  const loading = result?.query !== query;
  const data = loading ? null : result.data;

  useRealtimeSubscription(REALTIME_TOPICS.ADMIN, (event) => {
    if (event?.type === REALTIME_EVENTS.PAYMENT_COMPLETED) setRefresh((n) => n + 1);
  });

  useEffect(() => {
    let active = true;
    const timer = window.setTimeout(async () => {
      try {
        const response = await adminOrderService.getTransactions(query);
        if (active) setResult({ query, data: response.data });
      } catch (error) {
        if (!active) return;
        setResult({ query, data: null });
        toast.error(error.response?.data?.message || "Không thể tải lịch sử giao dịch.");
      }
    }, query.receiptCode ? 300 : 100);
    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, [query, refresh]);

  function change(values) {
    setQuery((previous) => ({ ...previous, page: 0, ...values }));
  }

  function bind(key) {
    return { value: query[key], onChange: (event) => change({ [key]: event.target.value }) };
  }

  async function viewReceipt(id) {
    try {
      setOpening(id);
      const response = await adminOrderService.getPaidReceipt(id);
      setReceipt(response.data);
    } catch (error) {
      toast.error(error.response?.data?.message || "Không thể mở hóa đơn.");
    } finally {
      setOpening(null);
    }
  }

  return (
    <div className={styles.page}>
      <header className={styles.panelHeader}>
        <div>
          <h2>Quản lý hóa đơn</h2>
          <p>Lịch sử giao dịch và đối soát thu ngân</p>
        </div>
        <button type="button" className={filters.action} onClick={() => setRefresh((n) => n + 1)}>
          <RefreshCw size={15} /> Làm mới
        </button>
      </header>
      <section className={styles.panel} aria-label="Bộ lọc hóa đơn">
        <div className={filters.filters}>
          <div className={filters.row}>
            <DateRangePicker allowAll startDate={query.startDate} endDate={query.endDate}
              onDateRangeChange={change} />
            <div className={filters.time}>
              <input type="time" aria-label="Giao dịch từ giờ" {...bind("startTime")} />
              <span>–</span>
              <input type="time" aria-label="Giao dịch đến giờ" {...bind("endTime")} />
            </div>
            <SearchInput className={filters.search} value={query.receiptCode}
              onChange={(receiptCode) => change({ receiptCode })}
              placeholder="Mã hóa đơn hoặc mã giao dịch" />
            <select aria-label="Trạng thái giao dịch" {...bind("paymentStatus")}>
              <option value="">Tất cả trạng thái</option>
              {Object.entries(statusLabels).map(([status, label]) => (
                <option key={status} value={status}>{label}</option>
              ))}
            </select>
            <button type="button" className={filters.action} aria-label="Đặt lại bộ lọc hóa đơn"
              title="Đặt lại về hôm nay" onClick={() => setQuery(todayFilters())}>
              <RotateCcw size={16} />
            </button>
          </div>
          <div className={filters.extra}>
            <MenuFilters value={query} onChange={change} />
            <label>Phương thức
              <select aria-label="Phương thức thanh toán" {...bind("paymentMethod")}>
                <option value="">Tất cả phương thức</option>
                <option value="CASH">Tiền mặt</option>
                <option value="VIETQR">VietQR</option>
              </select>
            </label>
            <label>Thu ngân
              <select aria-label="Thu ngân" {...bind("cashierId")}>
                <option value="">Tất cả thu ngân</option>
                {staff.map((person) => (
                  <option key={person.id} value={person.id}>{person.fullName} · #{person.id}</option>
                ))}
              </select>
            </label>
          </div>
          <p>Giao dịch thành công lọc theo giờ thanh toán. Các giao dịch khác lọc theo giờ tạo.
            {query.endTime && query.startTime > query.endTime &&
              ` Ca bắt đầu lúc ${query.startTime} mỗi ngày đã chọn và kết thúc lúc ${query.endTime} ngày hôm sau.`}
          </p>
          {(query.categoryId || query.productId) && (
            <p>Thực thu tính trên toàn bộ hóa đơn đã thanh toán có món phù hợp.</p>
          )}
        </div>
      </section>

      <section className={styles.totals} aria-label="Đối soát theo bộ lọc" aria-busy={loading}>
        {[
          ["Tổng thực thu", data?.totalAmount, Wallet],
          ["Tiền mặt", data?.cashAmount, Banknote],
          ["VietQR", data?.vietQrAmount, QrCode],
        ].map(([name, amount, Icon]) => (
          <div key={name} className={styles.panel}>
            <div>{name}<strong>{amount == null ? "—" : formatCurrency(amount)}</strong></div>
            <Icon size={22} />
          </div>
        ))}
      </section>

      <section className={styles.panel} aria-busy={loading}>
        <strong className={styles.resultInfo}>
          {loading ? "Đang tải giao dịch…" : data ? `${data.totalElements} giao dịch` : "Không thể tải giao dịch"}
        </strong>
        {!loading && !data && (
          <button className={styles.link} onClick={() => setRefresh((n) => n + 1)}>Thử lại</button>
        )}
        {data && (
          <div className={table.wrapper}>
            <table className={table.table}>
              <thead>
                <tr>
                  <th>Mã HĐ / GD</th><th>Mã đơn</th><th>Thời gian</th>
                  <th>Thu ngân</th><th>Phương thức</th><th>Số tiền</th><th>Trạng thái</th>
                  <th className={table.actionHeading}>Thao tác</th>
                </tr>
              </thead>
              <tbody>
                {data.content.length === 0 && (
                  <tr><td colSpan={8} className={table.empty}>Không có giao dịch phù hợp với bộ lọc.</td></tr>
                )}
                {data.content.map((row) => (
                  <tr key={row.paymentId}>
                    <td>
                      {row.paymentStatus === "SUCCESS" ? (
                        <button className={styles.link} disabled={opening != null}
                          onClick={() => viewReceipt(row.paymentId)}>{row.receiptCode}</button>
                      ) : row.receiptCode}
                    </td>
                    <td>#{row.orderId}</td>
                    <td>
                      {dateTime.format(new Date(row.paidAt || row.createdAt))}
                      <span className={table.orderMeta}>{row.paidAt ? "Thanh toán" : "Tạo giao dịch"}</span>
                    </td>
                    <td>{row.cashierName || "Chưa xác định"}</td>
                    <td>{row.paymentMethod === "CASH" ? "Tiền mặt" : "VietQR"}</td>
                    <td className={table.amount}>{formatCurrency(row.amount)}</td>
                    <td>
                      <span className={styles.badge} data-status={row.paymentStatus}>
                        {statusLabels[row.paymentStatus] ?? row.paymentStatus}
                      </span>
                    </td>
                    <td className={table.actionHeading}>
                      {row.paymentStatus === "SUCCESS" ? (
                        <button className={styles.link} disabled={opening != null}
                          aria-label={`Xem và in ${row.receiptCode}`} onClick={() => viewReceipt(row.paymentId)}>
                          <Printer size={15} /> {opening === row.paymentId ? "Đang mở…" : "Xem và in"}
                        </button>
                      ) : "—"}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
      {data && (
        <div className={styles.panel}>
          <PaginationFooter page={data.page} size={data.size} totalElements={data.totalElements}
            totalPages={data.totalPages} itemLabel="giao dịch" loading={loading}
            onPageChange={(page) => change({ page })} onPageSizeChange={(size) => change({ size })} />
        </div>
      )}
      {receipt && <ReceiptPrintModal open receipt={receipt} onClose={() => setReceipt(null)} />}
    </div>
  );
}
