import { DollarSign, TrendingDown, Wallet } from "lucide-react";

import { formatCurrency } from "../../../../../utils/formatCurrency";

import styles from "./ExpenseSummary.module.css";

const colors = ["#5146e5", "#0d9488", "#e99427", "#db6598", "#94a3b8"];

function Breakdown({ categories, total }) {
  if (!total || !categories.length) return null;

  const segments = [...categories];
  const other = total - categories.reduce((sum, category) => sum + category.amount, 0);
  if (other > 0.005) segments.push({ categoryName: "Khác", amount: other });

  return (
    <section className={styles.breakdown}>
      <h2>Cơ cấu chi phí</h2>
      <div className={styles.bar} aria-hidden="true">
        {segments.map(({ amount }, index) => (
          <span key={index} style={{ flex: amount, background: colors[index] }} />
        ))}
      </div>
      <ul className={styles.legend}>
        {segments.map(({ categoryName, amount }, index) => {
          const share = amount / total * 100;
          return (
            <li key={index} title={formatCurrency(amount)}>
              <i style={{ background: colors[index] }} />
              {categoryName}
              <strong>{share < 0.1 ? "<0,1" : share.toLocaleString("vi-VN", { maximumFractionDigits: 1 })}%</strong>
            </li>
          );
        })}
      </ul>
    </section>
  );
}

function ExpenseSummary({ summary, breakdown, period }) {
  const { totalRevenue, totalExpenses, netProfit, expenseCount } = summary;

  const profitMargin =
    totalRevenue > 0 ? Math.round((netProfit / totalRevenue) * 100) : 0;

  return (
    <>
      <section className={styles.grid}>
        {/* TOTAL REVENUE */}
        <article className={styles.card}>
          <div>
            <span className={styles.label}>Tổng Thu (Total Revenue)</span>

            <strong className={styles.value}>
              {formatCurrency(totalRevenue)}
            </strong>

            <span className={styles.description}>{period}</span>
          </div>

          <div className={`${styles.icon} ${styles.revenueIcon}`}>
            <DollarSign size={25} />
          </div>
        </article>

        {/* TOTAL EXPENSE */}
        <article className={styles.card}>
          <div>
            <span className={styles.label}>Tổng Chi (Total Expenses)</span>

            <strong className={`${styles.value} ${styles.expenseValue}`}>
              {formatCurrency(totalExpenses)}
            </strong>

            <span className={styles.description}>
              {expenseCount} khoản chi trong kỳ
            </span>
          </div>

          <div className={`${styles.icon} ${styles.expenseIcon}`}>
            <TrendingDown size={25} />
          </div>
        </article>

        {/* NET PROFIT */}
        <article className={`${styles.profitCard} ${netProfit < 0 ? styles.loss : ""}`}>
          <div>
            <span className={styles.profitLabel}>
              Lợi Nhuận Ròng (Net Profit)
            </span>

            <strong className={styles.profitValue}>
              {formatCurrency(netProfit)}
            </strong>

            <span className={styles.profitRate}>
              Tỷ suất lợi nhuận: {totalRevenue ? `${profitMargin}%` : "—"}
            </span>
          </div>

          <div className={styles.profitIcon}>
            <Wallet size={25} />
          </div>
        </article>
      </section>
      <Breakdown categories={breakdown} total={totalExpenses} />
    </>
  );
}

export default ExpenseSummary;
