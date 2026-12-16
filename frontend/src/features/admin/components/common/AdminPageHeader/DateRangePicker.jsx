import { useEffect, useRef, useState } from "react";
import { CalendarDays } from "lucide-react";
import { toast } from "react-toastify";

import styles from "./AdminPageHeader.module.css";

const formatIsoDate = (date) => {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
};

const formatDisplayDate = (isoDate) => {
  if (!isoDate || typeof isoDate !== "string") {
    return "";
  }
  const [y, m, d] = isoDate.split("-");
  if (!y || !m || !d) {
    return isoDate;
  }
  return `${d}/${m}/${y}`;
};

const calculateDayCount = (startDate, endDate) => {
  if (!startDate || !endDate) {
    return 1;
  }
  const start = new Date(`${startDate}T00:00:00`);
  const end = new Date(`${endDate}T00:00:00`);
  const diff = Math.round((end - start) / (24 * 60 * 60 * 1000)) + 1;
  return diff > 0 ? diff : 1;
};

export default function DateRangePicker({
  allowAll = false,
  dateText = "Tất cả thời gian",
  dayCount = "7 ngày",
  startDate,
  endDate,
  onDateRangeChange,
}) {
  const [isDateMenuOpen, setIsDateMenuOpen] = useState(false);
  const [draftStart, setDraftStart] = useState(startDate || "");
  const [draftEnd, setDraftEnd] = useState(endDate || "");
  const datePickerRef = useRef(null);

  const hasInteractiveDatePicker =
    Boolean(onDateRangeChange) && (allowAll || (Boolean(startDate) && Boolean(endDate)));

  const todayIso = formatIsoDate(new Date());

  useEffect(() => {
    if (!isDateMenuOpen) {
      return undefined;
    }

    const handleEscape = (event) => {
      if (event.key === "Escape") setIsDateMenuOpen(false);
    };
    const handleClickOutside = (event) => {
      if (
        datePickerRef.current &&
        !datePickerRef.current.contains(event.target)
      ) {
        setIsDateMenuOpen(false);
      }
    };

    document.addEventListener("mousedown", handleClickOutside);
    document.addEventListener("keydown", handleEscape);
    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [isDateMenuOpen]);

  const resolvedDateText = hasInteractiveDatePicker && startDate && endDate
    ? startDate === endDate
      ? formatDisplayDate(startDate)
      : `${formatDisplayDate(startDate)} - ${formatDisplayDate(endDate)}`
    : dateText;

  const resolvedDayCount = hasInteractiveDatePicker
    ? `${calculateDayCount(startDate, endDate)} ngày`
    : dayCount;

  const applyPreset = (type) => {
    const now = new Date();
    const today = formatIsoDate(now);
    let nextStart = today;
    const nextEnd = today;

    if (type === "all") {
      onDateRangeChange({ startDate: "", endDate: "" });
      setIsDateMenuOpen(false);
      return;
    }
    if (type === "7days") {
      const start = new Date(now);
      start.setDate(start.getDate() - 6);
      nextStart = formatIsoDate(start);
    } else if (type === "30days") {
      const start = new Date(now);
      start.setDate(start.getDate() - 29);
      nextStart = formatIsoDate(start);
    } else if (type === "thisMonth") {
      nextStart = formatIsoDate(new Date(now.getFullYear(), now.getMonth(), 1));
    }

    onDateRangeChange({ startDate: nextStart, endDate: nextEnd });
    setIsDateMenuOpen(false);
  };

  const handleApplyCustomRange = (event) => {
    event.preventDefault();
    if (!draftStart || !draftEnd) {
      toast.warning("Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.");
      return;
    }
    if (draftStart > draftEnd) {
      toast.warning("Ngày bắt đầu không được lớn hơn ngày kết thúc.");
      return;
    }
    onDateRangeChange({ startDate: draftStart, endDate: draftEnd });
    setIsDateMenuOpen(false);
  };

  return (
    <div className={styles.datePickerWrapper} ref={datePickerRef}>
      <button
        type="button"
        className={styles.dateButton}
        aria-expanded={isDateMenuOpen}
        onClick={() => {
          if (!hasInteractiveDatePicker) return;
          if (!isDateMenuOpen) {
            setDraftStart(startDate || "");
            setDraftEnd(endDate || "");
          }
          setIsDateMenuOpen(!isDateMenuOpen);
        }}
      >
        <CalendarDays size={16} />

        <span>{resolvedDateText}</span>

        {!allowAll && <span className={styles.dateBadge}>{resolvedDayCount}</span>}
      </button>

      {hasInteractiveDatePicker && isDateMenuOpen && (
        <div className={allowAll ? styles.ledgerPopover : styles.datePopover}>
          <div className={styles.presetGrid}>
            <button
              type="button"
              className={styles.presetButton}
              onClick={() => applyPreset("today")}
            >
              Hôm nay
            </button>
            <button
              type="button"
              className={styles.presetButton}
              onClick={() => applyPreset("7days")}
            >
              7 ngày qua
            </button>
            <button
              type="button"
              className={styles.presetButton}
              onClick={() => applyPreset("30days")}
            >
              30 ngày qua
            </button>
            <button
              type="button"
              className={styles.presetButton}
              onClick={() => applyPreset("thisMonth")}
            >
              Tháng này
            </button>
            {allowAll && (
              <button type="button" className={styles.presetButton} onClick={() => applyPreset("all")}>
                Tất cả thời gian
              </button>
            )}
          </div>

          <form
            className={styles.customRangeForm}
            onSubmit={handleApplyCustomRange}
          >
            <label className={styles.dateField}>
              <span>Từ ngày</span>
              <input
                type="date"
                value={draftStart}
                max={todayIso}
                onChange={(e) => setDraftStart(e.target.value)}
              />
            </label>

            <label className={styles.dateField}>
              <span>Đến ngày</span>
              <input
                type="date"
                value={draftEnd}
                max={todayIso}
                onChange={(e) => setDraftEnd(e.target.value)}
              />
            </label>

            <button type="submit" className={styles.applyButton}>
              Áp dụng khoảng ngày
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
