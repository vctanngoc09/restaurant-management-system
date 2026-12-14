import { useCallback, useEffect, useRef, useState } from "react";
import { toast } from "react-toastify";

import { REALTIME_EVENTS, REALTIME_TOPICS } from "../../../constants/realtime";
import useRealtimeSubscription from "../../../hooks/useRealtimeSubscription";
import AdminPageHeader from "../../../features/admin/components/common/AdminPageHeader/AdminPageHeader";
import DashboardKpis from "../../../features/admin/components/dashboard/DashboardKpis/DashboardKpis";
import RevenueChart from "../../../features/admin/components/dashboard/RevenueChart/RevenueChart";
import TopSellingPanel from "../../../features/admin/components/dashboard/TopSellingPanel/TopSellingPanel";
import PaymentRatio from "../../../features/admin/components/dashboard/PaymentRatio/PaymentRatio";
import QuickMenuStock from "../../../features/admin/components/dashboard/QuickMenuStock/QuickMenuStock";
import adminDashboardService from "../../../features/admin/services/adminDashboardService";

import styles from "./AdminDashboard.module.css";

const formatIsoDate = (date) => {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
};

const shiftIsoDate = (isoDate, daysDelta) => {
  const date = new Date(`${isoDate}T00:00:00`);
  date.setDate(date.getDate() + daysDelta);
  return formatIsoDate(date);
};

const buildChartParams = (timeframe, dateRange, fallbackToday) => {
  if (timeframe === "HOURLY") {
    return {
      timeframe: "HOURLY",
      date: dateRange.endDate,
    };
  }

  if (timeframe === "WEEKLY") {
    const isSingleDay = dateRange.startDate === dateRange.endDate;
    return {
      timeframe: "WEEKLY",
      startDate: isSingleDay
        ? shiftIsoDate(dateRange.endDate, -6)
        : dateRange.startDate,
      endDate: dateRange.endDate,
    };
  }

  return {
    timeframe: "MONTHLY",
    year: Number((dateRange.endDate || fallbackToday).slice(0, 4)),
  };
};

const DASHBOARD_REFRESH_EVENTS = new Set([
  REALTIME_EVENTS.PAYMENT_COMPLETED,
  REALTIME_EVENTS.ORDER_CREATED,
  REALTIME_EVENTS.ORDER_ITEMS_ADDED,
  REALTIME_EVENTS.ORDER_STATUS_CHANGED,
  REALTIME_EVENTS.TABLE_STATUS_CHANGED,
]);

function AdminDashboard() {
  const todayIso = formatIsoDate(new Date());

  const [dateRange, setDateRange] = useState({
    startDate: todayIso,
    endDate: todayIso,
  });
  const [timeframe, setTimeframe] = useState("HOURLY");

  const [overview, setOverview] = useState(null);
  const [loadingOverview, setLoadingOverview] = useState(true);

  const [chartData, setChartData] = useState(null);
  const [loadingChart, setLoadingChart] = useState(true);

  const [quickProducts, setQuickProducts] = useState([]);
  const [loadingProducts, setLoadingProducts] = useState(true);
  const [togglingIds, setTogglingIds] = useState(() => new Set());

  const [exporting, setExporting] = useState(false);

  const refreshTimerRef = useRef(null);

  const refreshOverviewSilent = useCallback(async () => {
    try {
      const res = await adminDashboardService.getOverview({
        startDate: dateRange.startDate,
        endDate: dateRange.endDate,
        topLimit: 5,
      });
      setOverview(res?.data ?? null);
    } catch {
      // Silent realtime refresh failure should not spam toasts
    }
  }, [dateRange.startDate, dateRange.endDate]);

  const refreshChartSilent = useCallback(async () => {
    try {
      const params = buildChartParams(timeframe, dateRange, todayIso);
      const res = await adminDashboardService.getRevenueChart(params);
      setChartData(res?.data ?? null);
    } catch {
      // Silent realtime refresh failure should not spam toasts
    }
  }, [timeframe, dateRange, todayIso]);

  const refreshQuickProductsSilent = useCallback(async () => {
    try {
      const res = await adminDashboardService.getQuickMenuProducts();
      setQuickProducts(Array.isArray(res?.data) ? res.data : []);
    } catch {
      // Silent realtime refresh failure should not spam toasts
    }
  }, []);

  useEffect(() => {
    let cancelled = false;

    const loadOverview = async () => {
      try {
        const res = await adminDashboardService.getOverview({
          startDate: dateRange.startDate,
          endDate: dateRange.endDate,
          topLimit: 5,
        });
        if (!cancelled) {
          setOverview(res?.data ?? null);
        }
      } catch (error) {
        if (!cancelled) {
          toast.error(
            error?.response?.data?.message ||
              "Không thể tải dữ liệu tổng quan dashboard.",
          );
        }
      } finally {
        if (!cancelled) {
          setLoadingOverview(false);
        }
      }
    };

    loadOverview();
    return () => {
      cancelled = true;
    };
  }, [dateRange.startDate, dateRange.endDate]);

  useEffect(() => {
    let cancelled = false;

    const loadChart = async () => {
      try {
        const params = buildChartParams(timeframe, dateRange, todayIso);
        const res = await adminDashboardService.getRevenueChart(params);
        if (!cancelled) {
          setChartData(res?.data ?? null);
        }
      } catch (error) {
        if (!cancelled) {
          toast.error(
            error?.response?.data?.message ||
              "Không thể tải dữ liệu biểu đồ doanh thu.",
          );
        }
      } finally {
        if (!cancelled) {
          setLoadingChart(false);
        }
      }
    };

    loadChart();
    return () => {
      cancelled = true;
    };
  }, [timeframe, dateRange, todayIso]);

  useEffect(() => {
    let cancelled = false;

    const loadProducts = async () => {
      try {
        const res = await adminDashboardService.getQuickMenuProducts();
        if (!cancelled) {
          setQuickProducts(Array.isArray(res?.data) ? res.data : []);
        }
      } catch (error) {
        if (!cancelled) {
          toast.error(
            error?.response?.data?.message ||
              "Không thể tải danh sách món tại bếp.",
          );
        }
      } finally {
        if (!cancelled) {
          setLoadingProducts(false);
        }
      }
    };

    loadProducts();
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    return () => {
      if (refreshTimerRef.current) {
        clearTimeout(refreshTimerRef.current);
      }
    };
  }, []);

  const scheduleRealtimeRefresh = useCallback(() => {
    if (refreshTimerRef.current) {
      clearTimeout(refreshTimerRef.current);
    }

    refreshTimerRef.current = setTimeout(() => {
      refreshOverviewSilent();
      refreshChartSilent();
    }, 400);
  }, [refreshOverviewSilent, refreshChartSilent]);

  useRealtimeSubscription(REALTIME_TOPICS.ADMIN, (event) => {
    const eventType = event?.type || event?.eventType;

    if (eventType === REALTIME_EVENTS.PRODUCT_AVAILABILITY_CHANGED) {
      const payload = event?.data || event?.payload;
      if (payload?.productId != null && payload?.status) {
        setQuickProducts((prev) =>
          prev.map((item) =>
            item.id === payload.productId
              ? { ...item, status: payload.status }
              : item,
          ),
        );
      } else {
        refreshQuickProductsSilent();
      }
      return;
    }

    if (DASHBOARD_REFRESH_EVENTS.has(eventType)) {
      scheduleRealtimeRefresh();
    }
  });

  const handleDateRangeChange = (nextRange) => {
    setLoadingOverview(true);
    setLoadingChart(true);
    setDateRange(nextRange);
  };

  const handleTimeframeChange = (nextTimeframe) => {
    if (nextTimeframe === timeframe) {
      return;
    }
    setLoadingChart(true);
    setTimeframe(nextTimeframe);
  };

  const handleToggleProductStock = async (productId) => {
    setTogglingIds((prev) => {
      const next = new Set(prev);
      next.add(productId);
      return next;
    });

    try {
      const res = await adminDashboardService.toggleProductAvailability(productId);
      const updated = res?.data;

      if (updated?.id != null) {
        setQuickProducts((prev) =>
          prev.map((item) =>
            item.id === updated.id ? { ...item, status: updated.status } : item,
          ),
        );
      }

      toast.success(res?.message || "Đã cập nhật tình trạng món.");
    } catch (error) {
      toast.error(
        error?.response?.data?.message ||
          "Không thể cập nhật tình trạng món tại bếp.",
      );
    } finally {
      setTogglingIds((prev) => {
        const next = new Set(prev);
        next.delete(productId);
        return next;
      });
    }
  };

  const handleExportExcel = async () => {
    setExporting(true);
    try {
      const { blob, filename } = await adminDashboardService.exportExcel({
        startDate: dateRange.startDate,
        endDate: dateRange.endDate,
      });

      const downloadUrl = window.URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = downloadUrl;
      link.download = filename;
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(downloadUrl);

      toast.success("Xuất báo cáo Excel thành công!");
    } catch (error) {
      toast.error(
        error?.response?.data?.message || "Không thể xuất báo cáo Excel.",
      );
    } finally {
      setExporting(false);
    }
  };

  const dayCount = overview?.dayCount ?? 1;
  const isTodaySelected =
    dateRange.startDate === todayIso && dateRange.endDate === todayIso;

  return (
    <div className={styles.dashboard}>
      <AdminPageHeader
        title="Bảng Điều Khiển & Tổng Quan Doanh Thu"
        startDate={dateRange.startDate}
        endDate={dateRange.endDate}
        onDateRangeChange={handleDateRangeChange}
        onExport={handleExportExcel}
        exporting={exporting}
      />

      <DashboardKpis
        summary={overview?.summary}
        dayCount={dayCount}
        isToday={isTodaySelected}
        loading={loadingOverview}
      />

      <section className={styles.analytics}>
        <RevenueChart
          timeframe={timeframe}
          onTimeframeChange={handleTimeframeChange}
          chartData={chartData}
          loading={loadingChart}
        />

        <TopSellingPanel
          topProducts={overview?.topProducts}
          dayCount={dayCount}
          loading={loadingOverview}
        />
      </section>

      <PaymentRatio
        paymentRatio={overview?.paymentRatio}
        loading={loadingOverview}
      />

      <QuickMenuStock
        products={quickProducts}
        loading={loadingProducts}
        togglingIds={togglingIds}
        onToggleStock={handleToggleProductStock}
      />
    </div>
  );
}

export default AdminDashboard;
