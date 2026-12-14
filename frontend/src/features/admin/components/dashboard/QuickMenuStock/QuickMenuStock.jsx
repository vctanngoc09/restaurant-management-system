import { useState } from "react";

import { Soup } from "lucide-react";

import StockToggleButton from "../../../../../components/common/StockToggleButton";
import SearchInput from "../../../../../components/common/SearchInput/SearchInput";
import { formatCurrency } from "../../../../../utils/formatCurrency";

import styles from "./QuickMenuStock.module.css";

const mapProductStatus = (backendStatus) =>
  backendStatus === "AVAILABLE" ? "in_stock" : "out_of_stock";

function QuickMenuStock({
  products = [],
  loading = false,
  togglingIds = new Set(),
  onToggleStock,
}) {
  const [searchQuery, setSearchQuery] = useState("");

  const normalizedQuery = searchQuery.trim().toLowerCase();
  const filteredMenuItems = products.filter((item) =>
    (item.name || "").toLowerCase().includes(normalizedQuery),
  );

  return (
    <section className={styles.panel}>
      <div className={styles.header}>
        <div>
          <h2>Bật / Tắt Tình Trạng Món Tại Bếp (Nhanh)</h2>

          <p>
            Đồng bộ tức thì trạng thái [Còn món / Hết món] tới Bếp & Thu Ngân
          </p>
        </div>

        <SearchInput
          value={searchQuery}
          onChange={setSearchQuery}
          placeholder="Tìm món nhanh..."
          className={styles.searchInput}
        />
      </div>

      {loading && products.length === 0 ? (
        <p style={{ marginTop: 16, fontSize: 12, color: "var(--color-text-secondary)" }}>
          Đang tải danh sách món ăn...
        </p>
      ) : filteredMenuItems.length === 0 ? (
        <p style={{ marginTop: 16, fontSize: 12, color: "var(--color-text-secondary)" }}>
          {normalizedQuery
            ? `Không tìm thấy món nào khớp với "${searchQuery}".`
            : "Chưa có món ăn nào đang mở bán."}
        </p>
      ) : (
        <div className={styles.grid}>
          {filteredMenuItems.map((item) => (
            <article key={item.id} className={styles.item}>
              <div className={styles.info}>
                <div className={styles.image}>
                  {item.urlImg ? (
                    <img src={item.urlImg} alt={item.name} />
                  ) : (
                    <Soup size={22} />
                  )}
                </div>

                <div>
                  <strong>{item.name}</strong>

                  <span>{formatCurrency(item.price)}</span>
                </div>
              </div>

              <StockToggleButton
                status={mapProductStatus(item.status)}
                disabled={togglingIds.has(item.id)}
                onClick={() => onToggleStock?.(item.id)}
              />
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

export default QuickMenuStock;
