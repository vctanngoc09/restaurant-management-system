import Pagination from "./Pagination";
import styles from "./Pagination.module.css";

const defaultPageSizes = [10, 20, 50];

export default function PaginationFooter({
  page,
  size,
  totalPages,
  totalElements,
  itemLabel = "bản ghi",
  pageSizes = defaultPageSizes,
  loading = false,
  onPageChange,
  onPageSizeChange,
}) {
  const first = page * size + 1;
  const last = Math.min(first + size - 1, totalElements);

  return (
    <footer className={styles.footer}>
      <div className={styles.pageInfo}>
        <span aria-live="polite">
          {loading && "Đang cập nhật..."}
          {!loading && totalElements === 0 && `0 ${itemLabel}`}
          {!loading && totalElements > 0 && (
            <>
              Hiển thị <strong>{first}–{last}</strong>
              {" trong "}<strong>{totalElements}</strong> {itemLabel}
            </>
          )}
        </span>
        <select
          aria-label="Số dòng mỗi trang"
          value={size}
          onChange={(event) => onPageSizeChange(Number(event.target.value))}
        >
          {pageSizes.map((count) => (
            <option key={count} value={count}>{count} dòng / trang</option>
          ))}
        </select>
      </div>
      <Pagination
        showSinglePage
        page={page}
        totalPages={totalPages}
        hasPrevious={page > 0}
        hasNext={page < totalPages - 1}
        disabled={loading}
        onPageChange={onPageChange}
      />
    </footer>
  );
}
