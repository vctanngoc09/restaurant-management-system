import { FileSpreadsheet } from "lucide-react";
import { toast } from "react-toastify";
import DateRangePicker from "./DateRangePicker";
import styles from "./AdminPageHeader.module.css";

function AdminPageHeader({
  title,
  dateText = "01/08/2026 - 07/08/2026",
  dayCount = "7 ngày",
  startDate,
  endDate,
  onDateRangeChange,
  onExport,
  exporting = false,
  showActions = true,
}) {
  const handleExport = () => {
    if (exporting) {
      return;
    }

    if (onExport) {
      onExport();
      return;
    }

    toast.info("Chức năng xuất Excel hiện chỉ áp dụng tại trang Tổng Quan.");
  };

  return (
    <section className={styles.header}>
      <div>
        <h1>{title}</h1>
      </div>

      {showActions && (
        <div className={styles.actions}>
          <DateRangePicker
            dateText={dateText}
            dayCount={dayCount}
            startDate={startDate}
            endDate={endDate}
            onDateRangeChange={onDateRangeChange}
          />

          <button
            type="button"
            className={styles.exportButton}
            onClick={handleExport}
            disabled={exporting}
          >
            <FileSpreadsheet size={16} />

            <span>
              {exporting ? "Đang xuất Excel..." : "Xuất Báo Cáo (Excel)"}
            </span>
          </button>
        </div>
      )}
    </section>
  );
}

export default AdminPageHeader;
