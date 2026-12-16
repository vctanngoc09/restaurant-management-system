import { useEffect, useState } from "react";

import { toast } from "react-toastify";

import AddButton from "../../../components/common/AddButton";

import PaginationFooter from "../../../components/common/Pagination/PaginationFooter";

import ExpenseSummary from "../../../features/admin/components/expenses/ExpenseSummary/ExpenseSummary";

import ExpenseFilters from "../../../features/admin/components/expenses/ExpenseFilters/ExpenseFilters";

import ExpenseTable from "../../../features/admin/components/expenses/ExpenseTable/ExpenseTable";

import ExpenseFormModal from "../../../features/admin/components/expenses/ExpenseFormModal/ExpenseFormModal";

import ManageExpenseCategoriesButton from "../../../features/admin/components/expenses/ManageExpenseCategoriesButton/ManageExpenseCategoriesButton";

import ExpenseCategoryManagementModal from "../../../features/admin/components/expenses/ExpenseCategoryManagementModal/ExpenseCategoryManagementModal";

import expenseService from "../../../features/admin/services/expenseService";

import expenseCategoryService from "../../../features/admin/services/expenseCategoryService";

import staffService from "../../../features/admin/services/staffService";

import ExpenseDialog from "../../../features/admin/components/expenses/ExpenseDialog/ExpenseDialog";

import styles from "./Expenses.module.css";

// =============================
// HELPERS
// =============================

function getTodayDateString() {
  const now = new Date();

  const year = now.getFullYear();

  const month = String(now.getMonth() + 1).padStart(2, "0");

  const day = String(now.getDate()).padStart(2, "0");

  return `${year}-${month}-${day}`;
}

function formatExpenseDate(value) {
  if (!value) {
    return "—";
  }

  const parts = String(value).split("-");

  if (parts.length === 3) {
    return `${parts[2]}/${parts[1]}/${parts[0]}`;
  }

  return value;
}

function normalizeExpense(expense) {
  return {
    id: expense.id,

    code: `EXP${String(expense.id).padStart(2, "0")}`,

    expenseDate: expense.expenseDate || "",

    displayDate: formatExpenseDate(expense.expenseDate),

    categoryId: expense.categoryId,

    categoryName: expense.categoryName || expense.category || "—",

    amount: Number(expense.amount) || 0,

    fundingSource: expense.fundingSource ?? "",
    note: expense.note || "",

    spenderId: expense.spenderId ?? null,

    spenderName: expense.spenderName || "",

    createdBy: expense.createdBy ?? null,

    createdAt: expense.createdAt || null,
  };
}

function createEmptyExpenseForm(defaultCategoryId = "") {
  return {
    expenseDate: getTodayDateString(),

    categoryId: defaultCategoryId ? String(defaultCategoryId) : "",

    spenderId: "",

    amount: "",

    note: "",
    fundingSource: "",
  };
}

function initialFilters() {
  const today = getTodayDateString();
  return {
    startDate: today.slice(0, 8) + "01",
    endDate: today,
    categoryId: "",
    fundingSource: "",
    spenderId: "",
    createdById: "",
    minAmount: "",
    maxAmount: "",
    keyword: "",
    sortBy: "expenseDate",
    sortDir: "desc",
    page: 0,
    size: 10,
  };
}

function periodLabel({ startDate, endDate }) {
  if (!startDate) return "Tất cả thời gian";
  if (startDate === endDate) return formatExpenseDate(startDate);
  return `${formatExpenseDate(startDate)} – ${formatExpenseDate(endDate)}`;
}

function Expenses() {
  const [filters, setFilters] = useState(initialFilters);
  const [result, setResult] = useState(null);
  const [dialog, setDialog] = useState(null);
  const [duplicateCode, setDuplicateCode] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [categoryRevision, setCategoryRevision] = useState(0);
  const [categories, setCategories] = useState([]);
  const [categoriesLoading, setCategoriesLoading] = useState(true);
  const [staffList, setStaffList] = useState([]);
  const [staffLoading, setStaffLoading] = useState(true);
  const [isExpenseModalOpen, setIsExpenseModalOpen] = useState(false);
  const [editingExpense, setEditingExpense] = useState(null);
  const [expenseForm, setExpenseForm] = useState(createEmptyExpenseForm);
  const [isCategoryModalOpen, setIsCategoryModalOpen] = useState(false);
  const { size, sortBy, sortDir } = filters;
  const loading = result?.filters !== filters;
  const data = result?.data;
  const expenses = data?.content ?? [];

  const changeFilters = (changes) => {
    setFilters((current) => ({ ...current, page: 0, ...changes }));
  };

  const refresh = () => setFilters((current) => ({ ...current }));

  useEffect(() => {
    const controller = new AbortController();
    const load = async () => {
      try {
        const response = await expenseService.getAll(filters, controller.signal);
        if (controller.signal.aborted) return;

        const ledger = response.data;
        const lastPage = Math.max(0, ledger.totalPages - 1);
        if (filters.page > lastPage) {
          setFilters({ ...filters, page: lastPage });
          return;
        }
        setResult({ filters, data: { ...ledger, content: ledger.content.map(normalizeExpense) } });
      } catch (error) {
        if (!controller.signal.aborted) {
          setResult({ filters, error: error.response?.data?.message || "Không thể tải sổ chi." });
        }
      }
    };
    const timer = setTimeout(load, filters.keyword ? 250 : 0);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [filters]);

  const handleSort = (field) => {
    changeFilters({
      sortBy: field,
      sortDir: field === sortBy && sortDir === "desc" ? "asc" : "desc",
    });
  };

  useEffect(() => {
    let active = true;
    expenseCategoryService.getAll({ activeOnly: false })
      .then((response) => {
        if (active) setCategories(response.data || []);
      })
      .catch((error) => {
        if (active) toast.error(error.response?.data?.message || "Không thể tải hạng mục.");
      })
      .finally(() => {
        if (active) setCategoriesLoading(false);
      });
    return () => { active = false; };
  }, [categoryRevision]);

  // =============================
  // FETCH STAFF FOR SPENDER SELECT
  // =============================

  useEffect(() => {
    let active = true;

    const loadStaffList = async () => {
      try {
        const firstResponse = await staffService.getAll({
          page: 0,
          size: 50,
        });

        const firstPageData = firstResponse.data;

        let allStaff = firstPageData?.content || [];

        const staffTotalPages = firstPageData?.totalPages || 1;

        if (staffTotalPages > 1) {
          const remainingRequests = [];

          for (
            let pageIndex = 1;
            pageIndex < staffTotalPages;
            pageIndex += 1
          ) {
            remainingRequests.push(
              staffService.getAll({
                page: pageIndex,
                size: 50,
              }),
            );
          }

          const remainingResponses = await Promise.all(remainingRequests);

          remainingResponses.forEach((res) => {
            allStaff = allStaff.concat(res.data?.content || []);
          });
        }

        if (active) {
          setStaffList(allStaff);
        }
      } catch (error) {
        console.error(error);

        if (active) {
          toast.error(
            error.response?.data?.message ||
            "Không thể tải danh sách nhân viên.",
          );
        }
      } finally {
        if (active) {
          setStaffLoading(false);
        }
      }
    };

    loadStaffList();

    return () => {
      active = false;
    };
  }, []);

  const handleCategoriesChanged = () => {
    setCategoryRevision((revision) => revision + 1);
    refresh();
  };

  const handleOpenAdd = () => {
    const category = categories.find((item) => item.active && String(item.id) === filters.categoryId)
      ?? categories.find((item) => item.active);
    setEditingExpense(null);
    setDuplicateCode("");
    setExpenseForm(createEmptyExpenseForm(category?.id));
    setIsExpenseModalOpen(true);
  };

  const openForm = (expense, duplicate = false) => {
    const validCategory = categories.some((item) => item.id === expense.categoryId && item.active);
    const validStaff = staffList.some((person) => person.id === expense.spenderId &&
      (!person.status || person.status === "ACTIVE"));
    setEditingExpense(duplicate ? null : expense);
    setDuplicateCode(duplicate ? expense.code : "");
    setExpenseForm({
      expenseDate: duplicate ? getTodayDateString() : expense.expenseDate,
      categoryId: duplicate && !validCategory ? "" : String(expense.categoryId),
      spenderId: duplicate && !validStaff ? "" : String(expense.spenderId ?? ""),
      amount: expense.amount,
      note: expense.note,
      fundingSource: expense.fundingSource,
    });
    setIsExpenseModalOpen(true);
  };

  const handleCloseModal = () => {
    if (submitting) {
      return;
    }

    setIsExpenseModalOpen(false);

    setEditingExpense(null);

    setExpenseForm(createEmptyExpenseForm());
  };

  // =============================
  // SAVE (CREATE / UPDATE)
  // =============================

  const handleSave = async (event) => {
    event.preventDefault();
    if (submitting) return;

    const categoryId = Number(expenseForm.categoryId);

    const amount = Number(expenseForm.amount);

    const note = expenseForm.note.trim();

    const spenderId = expenseForm.spenderId
      ? Number(expenseForm.spenderId)
      : null;

    if (Number.isNaN(categoryId) || categoryId <= 0) {
      toast.error("Vui lòng chọn hạng mục chi phí.");

      return;
    }

    if (!Number.isFinite(amount) || amount <= 0) {
      toast.error("Số tiền phải là số hữu hạn lớn hơn 0.");

      return;
    }

    if (note.length > 500) {
      toast.error("Ghi chú không được vượt quá 500 ký tự.");

      return;
    }

    const payload = {
      expenseDate: expenseForm.expenseDate || null,

      categoryId,

      amount,

      note: note || null,
      fundingSource: expenseForm.fundingSource || null,

      spenderId,
    };

    try {
      setSubmitting(true);

      if (editingExpense) {
        const response = await expenseService.update(
          editingExpense.id,
          payload,
        );

        toast.success(response.message || "Cập nhật khoản chi thành công!");
      } else {
        const response = await expenseService.create(payload);

        toast.success(response.message || "Thêm khoản chi thành công!");
      }

      setIsExpenseModalOpen(false);

      setEditingExpense(null);

      setExpenseForm(createEmptyExpenseForm());

      if (editingExpense) refresh();
      else changeFilters({});
    } catch (error) {
      console.error(error);

      toast.error(
        error.response?.data?.message ||
        (editingExpense
          ? "Không thể cập nhật khoản chi."
          : "Không thể thêm khoản chi."),
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (deleting) return;
    try {
      setDeleting(true);
      const response = await expenseService.remove(dialog.expense.id);
      toast.success(response.message || "Đã xóa khoản chi.");
      setDialog(null);
      refresh();
    } catch (error) {
      toast.error(error.response?.data?.message || "Không thể xóa khoản chi.");
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className={styles.page}>
      {data && (
        <ExpenseSummary
          summary={data.summary}
          breakdown={data.breakdown}
          period={periodLabel(data)}
        />
      )}
      <header className={styles.ledgerHeader}>
        <h2>Sổ chi phí</h2>
        <div className={styles.headerActions}>
          <ManageExpenseCategoriesButton onClick={() => setIsCategoryModalOpen(true)} />
          <AddButton onClick={handleOpenAdd}>Thêm khoản chi</AddButton>
        </div>
      </header>

      <section className={styles.filterPanel} aria-label="Bộ lọc khoản chi">
        <ExpenseFilters
          filters={filters}
          categories={categories}
          staff={staffList}
          onChange={changeFilters}
          onReset={() => setFilters({ ...initialFilters(), size })}
        />
      </section>

      <section className={styles.ledger} aria-label="Danh sách khoản chi">
        {loading && !data && <div className={styles.loadingState}>Đang tải sổ chi...</div>}
        {result?.error && (
          <div role="alert" className={styles.loadingState}>
            {result.error} <button onClick={refresh}>Thử lại</button>
          </div>
        )}
        {data && (
          <>
            <h3>{data.totalElements} khoản chi</h3>
            <div aria-busy={loading} inert={loading}>
              <ExpenseTable
                expenses={expenses}
                sortBy={sortBy}
                sortDir={sortDir}
                onSort={handleSort}
                onView={(expense) => setDialog({ type: "view", expense })}
                duplicateDisabled={staffLoading || categoriesLoading}
                onEdit={(expense) => openForm(expense)}
                onDuplicate={(expense) => openForm(expense, true)}
                onDelete={(expense) => setDialog({ type: "delete", expense })}
              />
            </div>
          </>
        )}
      </section>

      {data && (
        <div className={styles.paginationPanel}>
          <PaginationFooter
            page={data.page}
            size={size}
            totalElements={data.totalElements}
            totalPages={data.totalPages}
            itemLabel="khoản chi"
            loading={loading}
            onPageChange={(nextPage) => changeFilters({ page: nextPage })}
            onPageSizeChange={(nextSize) => changeFilters({ size: nextSize })}
          />
        </div>
      )}

      {dialog && (
        <ExpenseDialog
          {...dialog}
          staff={staffList}
          deleting={deleting}
          onClose={() => setDialog(null)}
          onDelete={handleDelete}
        />
      )}

      <ExpenseFormModal
        open={isExpenseModalOpen}
        duplicateCode={duplicateCode}
        editingExpense={editingExpense}
        form={expenseForm}
        categories={categories}
        categoriesLoading={categoriesLoading}
        staffList={staffList}
        staffLoading={staffLoading}
        submitting={submitting}
        onChange={setExpenseForm}
        onClose={handleCloseModal}
        onSubmit={handleSave}
      />

      <ExpenseCategoryManagementModal
        open={isCategoryModalOpen}
        categories={categories}
        onClose={() => setIsCategoryModalOpen(false)}
        onChanged={handleCategoriesChanged}
      />
    </div>
  );
}

export default Expenses;
