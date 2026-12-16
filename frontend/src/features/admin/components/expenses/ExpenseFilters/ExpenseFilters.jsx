import { useState } from "react";
import { RotateCcw, SlidersHorizontal } from "lucide-react";
import SearchInput from "../../../../../components/common/SearchInput/SearchInput";
import DateRangePicker from "../../common/AdminPageHeader/DateRangePicker";
import { fundingSources } from "../fundingSources";
import styles from "./ExpenseFilters.module.css";

function AdvancedFilters({ filters, staff, onApply }) {
  const [error, setError] = useState("");

  function submit(event) {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget));
    if (values.minAmount && values.maxAmount && Number(values.minAmount) > Number(values.maxAmount)) {
      setError("Số tiền tối thiểu phải nhỏ hơn hoặc bằng số tiền tối đa.");
      return;
    }
    onApply(values);
  }

  return (
    <form className={styles.advanced} onSubmit={submit}>
      {[["spenderId", "Người chi"], ["createdById", "Người tạo"]].map(([name, label]) => (
        <label key={name}>
          {label}
          <select name={name} defaultValue={filters[name]}>
            <option value="">Tất cả</option>
            {staff.map((person) => (
              <option key={person.id} value={person.id}>{person.fullName}</option>
            ))}
          </select>
        </label>
      ))}
      <label>
        Từ số tiền (đ)
        <input type="number" name="minAmount" min="0" step="any" placeholder="0" defaultValue={filters.minAmount} />
      </label>
      <label>
        Đến số tiền (đ)
        <input type="number" name="maxAmount" min="0" step="any" placeholder="Không giới hạn" defaultValue={filters.maxAmount} />
      </label>
      <button type="submit" className={styles.apply}>Áp dụng</button>
      {error && <span role="alert">{error}</span>}
    </form>
  );
}

export default function ExpenseFilters({ filters, categories, staff, onChange, onReset }) {
  const [expanded, setExpanded] = useState(false);
  const active = [filters.spenderId, filters.createdById, filters.minAmount, filters.maxAmount]
    .filter(Boolean).length;

  return (
    <div className={styles.filters}>
      <div className={styles.toolbar}>
        <DateRangePicker
          startDate={filters.startDate}
          endDate={filters.endDate}
          onDateRangeChange={onChange}
          allowAll
        />
        <select aria-label="Hạng mục" value={filters.categoryId}
          onChange={(event) => onChange({ categoryId: event.target.value })}>
          <option value="">Tất cả hạng mục</option>
          {categories.map((category) => (
            <option key={category.id} value={category.id}>
              {category.name}{category.active ? "" : " (Ngừng dùng)"}
            </option>
          ))}
        </select>
        <select aria-label="Nguồn tiền" value={filters.fundingSource}
          onChange={(event) => onChange({ fundingSource: event.target.value })}>
          <option value="">Tất cả nguồn tiền</option>
          {Object.entries(fundingSources).map(([code, label]) => (
            <option key={code} value={code}>{label}</option>
          ))}
        </select>
        <SearchInput
          className={styles.search}
          value={filters.keyword}
          onChange={(keyword) => onChange({ keyword })}
          placeholder="Tìm mã, người chi, ghi chú..."
        />
        <button className={styles.more} aria-expanded={expanded} onClick={() => setExpanded(!expanded)}>
          <SlidersHorizontal size={15} /> Lọc thêm{active > 0 && ` (${active})`}
        </button>
        <button className={styles.reset} title="Đặt lại bộ lọc" aria-label="Đặt lại bộ lọc"
          onClick={() => { setExpanded(false); onReset(); }}>
          <RotateCcw size={16} />
        </button>
      </div>
      {expanded && (
        <AdvancedFilters filters={filters} staff={staff} onApply={(values) => {
          onChange(values);
          setExpanded(false);
        }} />
      )}
    </div>
  );
}
