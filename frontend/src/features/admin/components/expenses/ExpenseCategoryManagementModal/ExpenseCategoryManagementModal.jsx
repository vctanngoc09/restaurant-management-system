import { useCallback, useEffect, useMemo, useState } from "react";

import { Plus, Save, Tags, X, XCircle } from "lucide-react";

import { toast } from "react-toastify";

import expenseCategoryService from "../../../services/expenseCategoryService";

import {
  ActionButton,
  ActionGroup,
} from "../../../../../components/common/ActionButton";

import styles from "./ExpenseCategoryManagementModal.module.css";

function ExpenseCategoryManagementModal({
  open,
  categories,
  onClose,
  onChanged,
}) {
  // =========================
  // STATE
  // =========================

  const [name, setName] = useState("");

  const [editingCategoryId, setEditingCategoryId] = useState(null);

  const [saving, setSaving] = useState(false);

  const [togglingId, setTogglingId] = useState(null);

  // =========================
  // SORT + COUNTS
  // =========================

  const sortedCategories = useMemo(() => {
    return [...categories].sort((a, b) => a.name.localeCompare(b.name, "vi"));
  }, [categories]);

  const activeCount = useMemo(
    () => categories.filter((category) => category.active).length,
    [categories],
  );

  // =========================
  // RESET FORM
  // =========================

  const resetForm = useCallback(() => {
    setName("");

    setEditingCategoryId(null);
  }, []);

  // =========================
  // CLOSE
  // =========================

  const handleClose = useCallback(() => {
    resetForm();

    onClose();
  }, [onClose, resetForm]);

  // =========================
  // ESC CLOSE
  // =========================

  useEffect(() => {
    if (!open) {
      return undefined;
    }

    const handleKeyDown = (event) => {
      if (event.key === "Escape") {
        handleClose();
      }
    };

    window.addEventListener("keydown", handleKeyDown);

    return () => {
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [open, handleClose]);

  if (!open) {
    return null;
  }

  // =========================
  // START EDIT
  // =========================

  const handleStartEdit = (category) => {
    setEditingCategoryId(category.id);

    setName(category.name || "");
  };

  // =========================
  // CANCEL EDIT
  // =========================

  const handleCancelEdit = () => {
    resetForm();
  };

  // =========================
  // CREATE / RENAME
  // =========================

  const handleSubmit = async (event) => {
    event.preventDefault();

    const normalizedName = name.trim();

    if (!normalizedName) {
      toast.error("Vui lòng nhập tên danh mục chi phí.");

      return;
    }

    if (normalizedName.length > 100) {
      toast.error("Tên danh mục chi phí không được vượt quá 100 ký tự.");

      return;
    }

    const duplicatedCategory = categories.find(
      (category) =>
        category.id !== editingCategoryId &&
        category.name?.trim().toLowerCase() === normalizedName.toLowerCase(),
    );

    if (duplicatedCategory) {
      toast.error("Tên danh mục chi phí đã tồn tại.");

      return;
    }

    const payload = {
      name: normalizedName,
    };

    try {
      setSaving(true);

      if (editingCategoryId) {
        await expenseCategoryService.update(editingCategoryId, payload);

        toast.success(`Đổi tên danh mục "${normalizedName}" thành công!`);
      } else {
        await expenseCategoryService.create(payload);

        toast.success(`Thêm danh mục "${normalizedName}" thành công!`);
      }

      resetForm();

      await onChanged?.();
    } catch (error) {
      console.error(error);

      toast.error(
        error.response?.data?.message ||
          (editingCategoryId
            ? "Không thể cập nhật danh mục chi phí."
            : "Không thể thêm danh mục chi phí."),
      );
    } finally {
      setSaving(false);
    }
  };

  // =========================
  // TOGGLE ACTIVE / INACTIVE
  // =========================

  const handleToggleStatus = async (category) => {
    const nextActive = !category.active;

    const confirmMessage = nextActive
      ? `Bạn có chắc muốn kích hoạt lại danh mục "${category.name}"?`
      : `Bạn có chắc muốn ngừng sử dụng danh mục "${category.name}"?\n\nCác khoản chi cũ vẫn được giữ nguyên nhưng không thể chọn danh mục này cho khoản chi mới.`;

    const confirmed = window.confirm(confirmMessage);

    if (!confirmed) {
      return;
    }

    try {
      setTogglingId(category.id);

      await expenseCategoryService.updateStatus(category.id, nextActive);

      toast.success(
        nextActive
          ? `Đã kích hoạt lại danh mục "${category.name}".`
          : `Đã ngừng sử dụng danh mục "${category.name}".`,
      );

      await onChanged?.();
    } catch (error) {
      console.error(error);

      toast.error(
        error.response?.data?.message ||
          `Không thể cập nhật trạng thái danh mục "${category.name}".`,
      );
    } finally {
      setTogglingId(null);
    }
  };

  return (
    <div className={styles.backdrop} onMouseDown={handleClose}>
      <section
        className={styles.modal}
        onMouseDown={(event) => event.stopPropagation()}
      >
        {/* =========================
            HEADER
        ========================= */}

        <header className={styles.header}>
          <div className={styles.headerTitle}>
            <div className={styles.headerIcon}>
              <Tags size={21} />
            </div>

            <div>
              <h2>Quản Lý Danh Mục Chi Phí</h2>

              <p>Thêm mới, đổi tên hoặc bật/tắt sử dụng danh mục chi phí.</p>
            </div>
          </div>

          <button
            type="button"
            className={styles.closeButton}
            onClick={handleClose}
            aria-label="Đóng"
          >
            <X size={20} />
          </button>
        </header>

        {/* =========================
            FORM
        ========================= */}

        <form className={styles.formSection} onSubmit={handleSubmit}>
          <div className={styles.formHeading}>
            {editingCategoryId
              ? "Đổi tên danh mục chi phí"
              : "Thêm danh mục chi phí mới"}
          </div>

          <div className={styles.field}>
            <label>Tên danh mục chi phí</label>

            <div className={styles.inputGroup}>
              <input
                type="text"
                value={name}
                onChange={(event) => setName(event.target.value)}
                placeholder="VD: Nhập nguyên liệu, Điện nước, Lương nhân viên..."
                maxLength={100}
                autoFocus
              />
              <div className={styles.formActions}>
                <button
                  type="submit"
                  className={styles.saveButton}
                  disabled={saving}
                >
                  {editingCategoryId ? <Save size={17} /> : <Plus size={17} />}

                  <span>
                    {saving
                      ? "Đang lưu..."
                      : editingCategoryId
                        ? "Cập Nhật"
                        : "Thêm Danh Mục"}
                  </span>
                </button>

                {editingCategoryId && (
                  <button
                    type="button"
                    className={styles.cancelEditButton}
                    onClick={handleCancelEdit}
                    disabled={saving}
                  >
                    <XCircle size={17} />
                    Hủy sửa
                  </button>
                )}
              </div>
            </div>
          </div>
        </form>

        <div className={styles.divider} />

        {/* =========================
            LIST
        ========================= */}

        <div className={styles.listSection}>
          <div className={styles.listHeader}>
            <div>
              <h3>Danh Sách Danh Mục</h3>

              <p>
                {categories.length} danh mục ({activeCount} đang sử dụng)
              </p>
            </div>
          </div>

          {sortedCategories.length === 0 ? (
            <div className={styles.emptyState}>
              <Tags size={30} />

              <strong>Chưa có danh mục chi phí nào</strong>

              <span>Hãy thêm danh mục đầu tiên để ghi nhận khoản chi.</span>
            </div>
          ) : (
            <div className={styles.categoryList}>
              {sortedCategories.map((category) => {
                const isEditing = editingCategoryId === category.id;

                const isToggling = togglingId === category.id;

                return (
                  <div
                    key={category.id}
                    className={`
                      ${styles.categoryItem}
                      ${isEditing ? styles.categoryItemEditing : ""}
                      ${!category.active ? styles.categoryItemInactive : ""}
                    `}
                  >
                    {/* INFO */}

                    <div className={styles.categoryInfo}>
                      <div className={styles.categoryIcon}>
                        <Tags size={17} />
                      </div>

                      <div className={styles.categoryText}>
                        <div className={styles.categoryNameRow}>
                          <strong>{category.name}</strong>

                          <span
                            className={
                              category.active
                                ? styles.activeBadge
                                : styles.inactiveBadge
                            }
                          >
                            {category.active ? "Đang sử dụng" : "Ngừng sử dụng"}
                          </span>
                        </div>

                        <small>ID: {category.id}</small>
                      </div>
                    </div>

                    {/* ACTION */}

                    <div className={styles.actions}>
                      <ActionGroup>
                        <ActionButton
                          action="edit"
                          title={`Đổi tên danh mục ${category.name}`}
                          onClick={() => handleStartEdit(category)}
                          disabled={saving || isToggling}
                        />

                        {category.active ? (
                          <ActionButton
                            action="delete"
                            title={`Ngừng sử dụng danh mục ${category.name}`}
                            onClick={() => handleToggleStatus(category)}
                            disabled={saving || isToggling}
                          />
                        ) : (
                          <ActionButton
                            action="restore"
                            title={`Kích hoạt lại danh mục ${category.name}`}
                            onClick={() => handleToggleStatus(category)}
                            disabled={saving || isToggling}
                          />
                        )}
                      </ActionGroup>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* =========================
            FOOTER
        ========================= */}

        <footer className={styles.footer}>
          <button
            type="button"
            className={styles.doneButton}
            onClick={handleClose}
          >
            Đóng
          </button>
        </footer>
      </section>
    </div>
  );
}

export default ExpenseCategoryManagementModal;
