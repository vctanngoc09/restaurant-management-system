import {
  DollarSign,
  Layers3,
  ShoppingBag,
  Soup,
  TrendingDown,
  TrendingUp,
} from "lucide-react";

import { formatCurrency } from "../../../../../utils/formatCurrency";

import KpiCard from "../KpiCard/KpiCard";

import styles from "./DashboardKpis.module.css";

function DashboardKpis({ summary, dayCount = 1, isToday = true, loading = false }) {
  const totalRevenue = summary?.totalRevenue ?? 0;
  const revenueGrowth = summary?.revenueGrowthPercent ?? 0;
  const totalOrders = summary?.totalOrders ?? 0;
  const activeOrders = summary?.activeOrders ?? 0;
  const averageBill = summary?.averageBill ?? 0;
  const averageItems = summary?.averageItemsPerOrder ?? 0;
  const occupiedTables = summary?.occupiedTables ?? 0;
  const availableTables = summary?.availableTables ?? 0;
  const totalTables = summary?.totalTables ?? 0;
  const occupancyRate = Math.round(summary?.occupancyRate ?? 0);

  const isNegativeGrowth = revenueGrowth < 0;
  const growthPrefix = revenueGrowth > 0 ? "+" : "";
  const comparisonText =
    dayCount === 1
      ? isToday
        ? "so với hôm qua"
        : "so với ngày trước đó"
      : `so với ${dayCount} ngày trước`;

  const revenueLabel =
    dayCount === 1 && isToday
      ? "Doanh Thu Hôm Nay"
      : dayCount === 1
        ? "Doanh Thu Trong Ngày"
        : `Doanh Thu (${dayCount} Ngày)`;

  return (
    <section className={styles.grid}>
      <KpiCard
        label={revenueLabel}
        value={loading && !summary ? "..." : formatCurrency(totalRevenue)}
        description={`${growthPrefix}${revenueGrowth}% ${comparisonText}`}
        descriptionType={isNegativeGrowth ? "danger" : "success"}
        descriptionIcon={isNegativeGrowth ? TrendingDown : TrendingUp}
        icon={DollarSign}
        iconType="indigo"
      />

      <KpiCard
        label="Tổng Đơn Đã Phục Vụ"
        value={loading && !summary ? "..." : `${totalOrders} đơn`}
        description={`${activeOrders} đơn đang phục vụ trên máy`}
        descriptionType="primary"
        icon={ShoppingBag}
        iconType="purple"
      />

      <KpiCard
        label="Trung Bình / Đơn"
        value={loading && !summary ? "..." : formatCurrency(averageBill)}
        description={`${averageItems} món / đơn`}
        descriptionType="success"
        icon={Soup}
        iconType="green"
      />

      <KpiCard
        label="Tỷ Lệ Bàn Có Khách"
        value={
          loading && !summary
            ? "..."
            : `${occupiedTables}/${totalTables} bàn (${occupancyRate}%)`
        }
        description={`${availableTables} bàn trống sẵn sàng`}
        descriptionType="warning"
        icon={Layers3}
        iconType="orange"
      />
    </section>
  );
}

export default DashboardKpis;
