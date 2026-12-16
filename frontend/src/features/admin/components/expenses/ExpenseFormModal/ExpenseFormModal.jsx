import { useEffect, useMemo } from "react";

import { X } from "lucide-react";

import { fundingSources } from "../fundingSources";
import styles from "./ExpenseFormModal.module.css";

function ExpenseFormModal({
  open,
  editingExpense,
  duplicateCode,
  form,
  categories = [],
  categoriesLoading = false,
  staffList = [],
  staffLoading = false,
  submitting = false,
  onChange,
  onClose,
  onSubmit,
}) {
  // =========================
  // ESC CLOSE
  // =========================

  useEffect(() => {
    if (!open) {
      return undefined;
    }

    const handleKeyDown = (event) => {
      if (event.key === "Escape" && !submitting) {
        onClose();
      }
    };

    window.addEventListener("keydown", handleKeyDown);

    return () => {
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [open, submitting, onClose]);

  // =========================
  // SELECTABLE CATEGORIES
  // =========================

  const selectableCategories = useMemo(() => {
    const activeCategories = categories.filter((category) => category.active);

    if (!editingExpense?.categoryId) {
      return activeCategories;
    }

    const hasCurrentCategory = activeCategories.some(
      (category) => Number(category.id) === Number(editingExpense.categoryId),
    );

    if (hasCurrentCategory) {
      return activeCategories;
    }

    const currentCategory = categories.find(
      (category) => Number(category.id) === Number(editingExpense.categoryId),
    ) || {
      id: editingExpense.categoryId,
      name: editingExpense.categoryName || `Danh mục #${editingExpense.categoryId}`,
      active: false,
    };

    return [currentCategory, ...activeCategories];
  }, [categories, editingExpense]);

  // =========================
  // SELECTABLE STAFF
  // =========================

  const selectableStaff = useMemo(() => {
    const activeStaff = staffList.filter(
      (staff) => !staff.status || staff.status === "ACTIVE",
    );

    if (!editingExpense?.spenderId) {
      return activeStaff;
    }

    const hasCurrentSpender = activeStaff.some(
      (staff) => Number(staff.id) === Number(editingExpense.spenderId),
    );

    if (hasCurrentSpender) {
      return activeStaff;
    }

    const currentSpender = staffList.find(
      (staff) => Number(staff.id) === Number(editingExpense.spenderId),
    ) || {
      id: editingExpense.spenderId,
      fullName: editingExpense.spenderName || `Nhân viên #${editingExpense.spenderId}`,
      status: "INACTIVE",
    };

    return [currentSpender, ...activeStaff];
  }, [staffList, editingExpense]);

  if (!open) {
    return null;
  }

  const updateField = (field, value) => {
    onChange({
      ...form,
      [field]: value,
    });
  };

  const handleBackdropMouseDown = () => {
    if (!submitting) {
      onClose();
    }
  };

  return (
    <div className={styles.backdrop} onMouseDown={handleBackdropMouseDown}>
      <div
        className={styles.modal}
        onMouseDown={(event) => event.stopPropagation()}
      >
        <header className={styles.header}>
          <h2>
            {duplicateCode ? `Nhân bản ${duplicateCode}` : editingExpense ? "Sửa khoản chi" : "Thêm khoản chi"}
          </h2>

          <button
            type="button"
            onClick={onClose}
            className={styles.closeButton}
            disabled={submitting}
            aria-label="Đóng"
          >
            <X size={20} />
          </button>
        </header>

        <form className={styles.form} onSubmit={onSubmit}>
          {/* DATE */}

          <div className={styles.field}>
            <label>Ngày Chi</label>

            <input
              type="date"
              value={form.expenseDate}
              onChange={(event) =>
                updateField("expenseDate", event.target.value)
              }
              disabled={submitting}
              required
            />
          </div>

          {/* CATEGORY */}

          <div className={styles.field}>
            <label>Hạng Mục Chi Phí</label>

            <select
              value={form.categoryId}
              onChange={(event) =>
                updateField("categoryId", event.target.value)
              }
              disabled={submitting || categoriesLoading}
              required
            >
              <option value="">
                {categoriesLoading
                  ? "Đang tải danh mục chi phí..."
                  : "-- Chọn hạng mục chi phí --"}
              </option>

              {selectableCategories.map((category) => (
                <option key={category.id} value={category.id}>
                  {category.active
                    ? category.name
                    : `${category.name} (Ngừng sử dụng)`}
                </option>
              ))}
            </select>

            {!categoriesLoading && selectableCategories.length === 0 && (
              <small className={styles.hintWarning}>
                Chưa có danh mục chi phí đang hoạt động. Vui lòng tạo danh mục
                trước.
              </small>
            )}
          </div>

          {/* SPENDER */}

          <div className={styles.field}>
            <label>Người Chi (Phê Duyệt)</label>

            <select
              value={form.spenderId}
              onChange={(event) => updateField("spenderId", event.target.value)}
              disabled={submitting || staffLoading}
            >
              <option value="">
                {staffLoading
                  ? "Đang tải danh sách nhân viên..."
                  : "-- Khoản chi chung (Không chọn nhân viên) --"}
              </option>

              {selectableStaff.map((staff) => (
                <option key={staff.id} value={staff.id}>
                  {staff.status === "INACTIVE"
                    ? `${staff.fullName} (Ngừng hoạt động)`
                    : staff.fullName}
                </option>
              ))}
            </select>
          </div>

          {/* AMOUNT */}

          <div className={styles.field}>
            <label>Số Tiền (VND / đ)</label>

            <input
              type="number"
              min="1"
              step="any"
              value={form.amount}
              onChange={(event) => updateField("amount", event.target.value)}
              placeholder="VD: 1200000"
              disabled={submitting}
              required
            />
          </div>

          <div className={styles.field}>
            <label htmlFor="expense-source">Nguồn tiền</label>
            <select
              id="expense-source"
              value={form.fundingSource}
              onChange={(event) => updateField("fundingSource", event.target.value)}
              required={!editingExpense || Boolean(editingExpense.fundingSource)}
              disabled={submitting}
            >
              <option value="" disabled={!editingExpense || Boolean(editingExpense.fundingSource)}>
                {editingExpense && !editingExpense.fundingSource ? "Chưa xác định" : "Chọn nguồn tiền"}
              </option>
              {Object.entries(fundingSources).map(([code, label]) => (
                <option key={code} value={code}>{label}</option>
              ))}
            </select>
          </div>

          {/* NOTE */}

          <div className={styles.field}>
            <label>Ghi Chú Chi Tiết</label>

            <textarea
              value={form.note}
              onChange={(event) => updateField("note", event.target.value)}
              placeholder="Nhập ghi chú hoặc hóa đơn kèm theo..."
              maxLength={500}
              disabled={submitting}
            />
          </div>

          <footer className={styles.footer}>
            <button
              type="button"
              onClick={onClose}
              className={styles.cancelButton}
              disabled={submitting}
            >
              Hủy Bỏ
            </button>

            <button
              type="submit"
              className={styles.saveButton}
              disabled={
                submitting ||
                categoriesLoading ||
                selectableCategories.length === 0
              }
            >
              {submitting
                ? "Đang lưu..."
                : editingExpense
                  ? "Cập Nhật"
                  : "Lưu Khoản Chi"}
            </button>
          </footer>
        </form>
      </div>
    </div>
  );
}

export default ExpenseFormModal;
