import {
  Area,
  AreaChart,
  CartesianGrid,
  ReferenceArea,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";

import { formatCurrency } from "../../../../../utils/formatCurrency";

import styles from "./RevenueChart.module.css";

const formatYAxisTick = (value) => {
  const num = Number(value) || 0;
  if (num >= 1_000_000) {
    const millions = num / 1_000_000;
    return `${Number.isInteger(millions) ? millions : millions.toFixed(1)}M`;
  }
  if (num >= 1_000) {
    return `${Math.round(num / 1_000)}K`;
  }
  return String(num);
};

function RevenueChart({
  timeframe = "HOURLY",
  onTimeframeChange,
  chartData,
  loading = false,
}) {
  const points = chartData?.points ?? [];
  const peakHours = chartData?.peakHours ?? [];

  const availableLabels = new Set(points.map((point) => point.label));
  const lastLabel = points.length > 0 ? points[points.length - 1].label : null;

  const peakSummaryText =
    peakHours.length > 0
      ? peakHours.map((p) => `${p.startHour} - ${p.endHour}`).join(" & ")
      : null;

  const title =
    timeframe === "HOURLY"
      ? "Thống Kê Doanh Thu Theo Giờ"
      : timeframe === "WEEKLY"
        ? "Thống Kê Doanh Thu Theo Ngày (1 Tuần)"
        : "Thống Kê Doanh Thu Theo Tháng";

  const subtitle =
    timeframe === "HOURLY"
      ? peakSummaryText
        ? `Khung giờ cao điểm nổi bật: ${peakSummaryText}`
        : "Chưa ghi nhận khung giờ cao điểm trong ngày đã chọn"
      : timeframe === "WEEKLY"
        ? `Tổng doanh thu kỳ biểu đồ: ${formatCurrency(chartData?.totalRevenue ?? 0)} (${chartData?.totalOrders ?? 0} đơn)`
        : `Tổng doanh thu cả năm: ${formatCurrency(chartData?.totalRevenue ?? 0)} (${chartData?.totalOrders ?? 0} đơn)`;

  return (
    <article className={styles.panel}>
      <div className={styles.header}>
        <div>
          <div className={styles.titleRow}>
            <h2>{title}</h2>

            {timeframe === "HOURLY" && peakHours.length > 0 && (
              <span className={styles.peakBadge}>🔥 Giờ cao điểm</span>
            )}
          </div>

          <p>{loading ? "Đang tải dữ liệu biểu đồ..." : subtitle}</p>
        </div>

        <div className={styles.tabs}>
          <button
            type="button"
            className={timeframe === "HOURLY" ? styles.activeTab : styles.tab}
            onClick={() => onTimeframeChange?.("HOURLY")}
          >
            Theo Giờ
          </button>

          <button
            type="button"
            className={timeframe === "WEEKLY" ? styles.activeTab : styles.tab}
            onClick={() => onTimeframeChange?.("WEEKLY")}
          >
            Trong 1 Tuần
          </button>

          <button
            type="button"
            className={timeframe === "MONTHLY" ? styles.activeTab : styles.tab}
            onClick={() => onTimeframeChange?.("MONTHLY")}
          >
            Trong 1 Tháng/Năm
          </button>
        </div>
      </div>

      <div className={styles.chart}>
        <ResponsiveContainer width="100%" height="100%">
          <AreaChart data={points}>
            <defs>
              <linearGradient id="revenueGradient" x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%" stopColor="#4f46e5" stopOpacity={0.38} />

                <stop offset="95%" stopColor="#4f46e5" stopOpacity={0} />
              </linearGradient>
            </defs>

            <CartesianGrid
              stroke="#e8edf4"
              strokeDasharray="3 3"
              vertical={false}
            />

            {timeframe === "HOURLY" &&
              peakHours.map((peak) => {
                const x1 = availableLabels.has(peak.startHour)
                  ? peak.startHour
                  : null;
                const x2 = availableLabels.has(peak.endHour)
                  ? peak.endHour
                  : lastLabel;

                if (!x1 || !x2) {
                  return null;
                }

                return (
                  <ReferenceArea
                    key={`${peak.startHour}-${peak.endHour}`}
                    x1={x1}
                    x2={x2}
                    fill="#fef3c7"
                    fillOpacity={0.55}
                    stroke="#f59e0b"
                    strokeDasharray="3 3"
                  />
                );
              })}

            <XAxis dataKey="label" tickLine={false} axisLine={false} />

            <YAxis
              tickLine={false}
              axisLine={false}
              tickFormatter={formatYAxisTick}
            />

            <Tooltip
              formatter={(value, _name, item) => [
                `${formatCurrency(value)} (${item?.payload?.orders ?? 0} đơn)`,
                "Doanh Thu",
              ]}
            />

            <Area
              type="monotone"
              dataKey="revenue"
              stroke="#4f46e5"
              strokeWidth={2.5}
              fill="url(#revenueGradient)"
            />
          </AreaChart>
        </ResponsiveContainer>
      </div>

      {timeframe === "HOURLY" && (
        <div className={styles.notice}>
          <div>
            <span />

            <strong>
              Vùng highlight màu vàng: Khung giờ cao điểm (Peak Hours)
            </strong>
          </div>

          <p>
            {peakSummaryText
              ? `Gợi ý: Tập trung nhân sự phục vụ & bếp trong khung giờ cao điểm ${peakSummaryText}`
              : "Hệ thống sẽ tự động làm nổi bật 2 khung giờ doanh thu cao nhất khi có đơn thanh toán trong ngày."}
          </p>
        </div>
      )}
    </article>
  );
}

export default RevenueChart;
