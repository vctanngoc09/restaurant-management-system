import { formatCurrency } from "../../../../../utils/formatCurrency";

import styles from "./TopSellingPanel.module.css";

function TopSellingPanel({ topProducts, dayCount = 1, loading = false }) {
  const items = topProducts?.items ?? [];
  const highestRevenueProduct = topProducts?.highestRevenueProduct ?? items[0];

  return (
    <article className={styles.panel}>
      <div>
        <h2>Top Món Bán Chạy Nhất</h2>

        <p className={styles.subtitle}>
          {dayCount === 1
            ? "Xếp hạng theo sản lượng bán ra trong ngày"
            : `Xếp hạng theo sản lượng bán ra trong ${dayCount} ngày`}
        </p>

        <div className={styles.list}>
          {loading && items.length === 0 ? (
            <p className={styles.subtitle}>Đang tải danh sách món bán chạy...</p>
          ) : items.length === 0 ? (
            <p className={styles.subtitle}>
              Chưa có món nào được bán trong khoảng thời gian này.
            </p>
          ) : (
            items.map((dish, index) => (
              <div key={dish.productId ?? dish.name} className={styles.item}>
                <div className={styles.name}>
                  <span
                    className={`${styles.rank} ${
                      index === 0 ? styles.first : ""
                    }`}
                  >
                    {index + 1}
                  </span>

                  <strong>{dish.name}</strong>
                </div>

                <div className={styles.value}>
                  <strong>{dish.quantitySold} phần</strong>

                  <span>{formatCurrency(dish.revenue)}</span>
                </div>
              </div>
            ))
          )}
        </div>
      </div>

      {highestRevenueProduct && (
        <footer className={styles.footer}>
          <span>Doanh thu món cao nhất:</span>

          <strong>{highestRevenueProduct.name}</strong>
        </footer>
      )}
    </article>
  );
}

export default TopSellingPanel;
