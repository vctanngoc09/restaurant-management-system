import { useState } from "react";
import { RotateCcw, SlidersHorizontal } from "lucide-react";
import SearchInput from "../../../../../components/common/SearchInput/SearchInput";
import DateRangePicker from "../../common/AdminPageHeader/DateRangePicker";
import { ORDER_STATUS_OPTIONS, ORDER_TYPE_OPTIONS } from "../../../../../constants/orderStatus";
import MenuFilters from "./MenuFilters";
import styles from "./OrderFilters.module.css";

function OrderFilters({ staff, filters, onChange, onReset, invalidAmount }) {
  const [expanded, setExpanded] = useState(false);
  const extraCount = [filters.categoryId, filters.productId, filters.staffId, filters.cashierId, filters.minAmount || filters.maxAmount]
    .filter(Boolean).length;

  const bind = (name) => ({
    value: filters[name],
    onChange: (event) => onChange({ [name]: event.target.value }),
  });

  return (
    <div className={styles.filters}>
      <div className={styles.row}>
        <DateRangePicker
          allowAll
          startDate={filters.startDate}
          endDate={filters.endDate}
          onDateRangeChange={onChange}
        />
        <div className={styles.time}>
          <input type="time" aria-label="Tạo đơn từ giờ" {...bind("startTime")} />
          <span>–</span>
          <input type="time" aria-label="Tạo đơn đến giờ" {...bind("endTime")} />
        </div>
        <SearchInput
          value={filters.keyword}
          onChange={(keyword) => onChange({ keyword })}
          placeholder="Mã đơn, bàn, khách, SĐT, nhân viên…"
          className={styles.search}
        />
        {[
          ["status", "Trạng thái", ORDER_STATUS_OPTIONS],
          ["orderType", "Loại đơn", ORDER_TYPE_OPTIONS],
        ].map(([key, label, options]) => (
          <select key={key} aria-label={label} {...bind(key)}>
            {options.map(({ value, label }) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
        ))}
        <button type="button" className={styles.action} aria-expanded={expanded}
          onClick={() => setExpanded(!expanded)}>
          <SlidersHorizontal size={15} /> Lọc thêm{extraCount > 0 && ` (${extraCount})`}
        </button>
        <button type="button" className={styles.action} title="Đặt lại bộ lọc"
          aria-label="Đặt lại bộ lọc" onClick={onReset}>
          <RotateCcw size={16} />
        </button>
      </div>

      {expanded && (
        <div className={styles.extra}>
          <MenuFilters value={filters} onChange={onChange} />
          {[["staffId", "Phục vụ / Người tạo đơn"], ["cashierId", "Thu ngân"]].map(([key, label]) => (
            <label key={key}>{label}
              <select {...bind(key)}>
                <option value="">Tất cả nhân viên</option>
                {staff.map((person) => (
                  <option key={person.id} value={person.id}>{person.fullName} · #{person.id}</option>
                ))}
              </select>
            </label>
          ))}
          {[["minAmount", "Từ (đ)"], ["maxAmount", "Đến (đ)"]].map(([key, label]) => (
            <label key={key}>{label}
              <input inputMode="numeric" placeholder="Không giới hạn"
                value={filters[key]} aria-invalid={invalidAmount}
                onChange={(event) => onChange({ [key]: event.target.value.replace(/[^0-9]/g, "") })} />
            </label>
          ))}
        </div>
      )}
      {invalidAmount && <p role="alert">Số tiền từ phải nhỏ hơn hoặc bằng số tiền đến.</p>}
      <p>
        Lọc theo ngày và giờ tạo đơn.
        {filters.endTime && filters.startTime > filters.endTime &&
          ` Mỗi ngày lấy từ ${filters.startTime} đến hết ngày và từ đầu ngày đến ${filters.endTime}.`}
        {(expanded || filters.minAmount || filters.maxAmount) &&
          " Khoảng tiền tính theo thực thu với đơn đã thanh toán, theo tổng đơn với các đơn còn lại."}
      </p>
    </div>
  );
}

export default OrderFilters;
