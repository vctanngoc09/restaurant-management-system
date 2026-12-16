import { ChevronLeft, ChevronRight } from "lucide-react";

import styles from "./Pagination.module.css";

function Pagination({
  page,
  totalPages,
  hasNext,
  hasPrevious,
  onPageChange,
  showSinglePage = false,
  disabled = false,
}) {
  if (totalPages < 1 || (totalPages === 1 && !showSinglePage)) {
    return null;
  }

  // =========================
  // CREATE PAGE NUMBERS
  // =========================

  const createPageNumbers = () => {
    const pages = [];

    // Ít trang -> show hết
    if (totalPages <= 7) {
      for (let i = 0; i < totalPages; i += 1) {
        pages.push(i);
      }

      return pages;
    }

    // Nhiều trang
    pages.push(0);

    const last = totalPages - 1;
    const start = Math.max(1, Math.min(page - 1, last - 2));
    const end = Math.min(last - 1, Math.max(page + 1, 2));

    if (start === 2) {
      pages.push(1);
    } else if (start > 2) {
      pages.push("left-ellipsis");
    }

    for (let i = start; i <= end; i += 1) {
      pages.push(i);
    }

    if (end === last - 2) {
      pages.push(last - 1);
    } else if (end < last - 2) {
      pages.push("right-ellipsis");
    }

    pages.push(last);

    return pages;
  };

  const pageNumbers = createPageNumbers();

  return (
    <nav className={styles.pagination} aria-label="Phân trang">
      {/* PREVIOUS */}

      <button
        type="button"
        className={styles.navigationButton}
        disabled={disabled || !hasPrevious}
        onClick={() => onPageChange(page - 1)}
        aria-label="Trang trước"
      >
        <ChevronLeft size={17} />
      </button>

      {/* PAGE NUMBERS */}

      <div className={styles.pageList}>
        {pageNumbers.map((item) => {
          if (item === "left-ellipsis" || item === "right-ellipsis") {
            return (
              <span key={item} className={styles.ellipsis}>
                ...
              </span>
            );
          }

          const active = item === page;

          return (
            <button
              key={item}
              type="button"
              className={`${styles.pageButton} ${active ? styles.active : ""}`}
              disabled={disabled}
              onClick={() => !active && onPageChange(item)}
              aria-current={active ? "page" : undefined}
            >
              {item + 1}
            </button>
          );
        })}
      </div>

      {/* NEXT */}

      <button
        type="button"
        className={styles.navigationButton}
        disabled={disabled || !hasNext}
        onClick={() => onPageChange(page + 1)}
        aria-label="Trang sau"
      >
        <ChevronRight size={17} />
      </button>
    </nav>
  );
}

export default Pagination;
