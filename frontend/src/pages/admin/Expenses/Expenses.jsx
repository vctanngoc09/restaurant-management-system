import { useCallback, useEffect, useMemo, useState } from "react";

import { toast } from "react-toastify";

import AddButton from "../../../components/common/AddButton";

import Pagination from "../../../components/common/Pagination/Pagination";

import AdminPageHeader from "../../../features/admin/components/common/AdminPageHeader/AdminPageHeader";

import ExpenseSummary from "../../../features/admin/components/expenses/ExpenseSummary/ExpenseSummary";

import ExpenseFilters from "../../../features/admin/components/expenses/ExpenseFilters/ExpenseFilters";

import ExpenseTable from "../../../features/admin/components/expenses/ExpenseTable/ExpenseTable";

import ExpenseFormModal from "../../../features/admin/components/expenses/ExpenseFormModal/ExpenseFormModal";

import ManageExpenseCategoriesButton from "../../../features/admin/components/expenses/ManageExpenseCategoriesButton/ManageExpenseCategoriesButton";

import ExpenseCategoryManagementModal from "../../../features/admin/components/expenses/ExpenseCategoryManagementModal/ExpenseCategoryManagementModal";

import expenseService from "../../../features/admin/services/expenseService";

import expenseCategoryService from "../../../features/admin/services/expenseCategoryService";

import staffService from "../../../features/admin/services/staffService";

import usePagination from "../../../hooks/usePagination";

import { EXPENSE_TOTAL_REVENUE } from "../../../data/adminExpensesMock";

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
  };
}

function Expenses() {
  // =============================
  // EXPENSE DATA
  // =============================

  const [expenses, setExpenses] = useState([]);

  const [loading, setLoading] = useState(true);

  const [submitting, setSubmitting] = useState(false);

  const [deletingId, setDeletingId] = useState(null);

  // =============================
  // CATEGORY DATA
  // =============================

  const [categories, setCategories] = useState([]);

  const [categoriesLoading, setCategoriesLoading] = useState(true);

  // =============================
  // STAFF DATA (SPENDER DROPDOWN)
  // =============================

  const [staffList, setStaffList] = useState([]);

  const [staffLoading, setStaffLoading] = useState(true);

  // =============================
  // FILTER
  // =============================

  const [selectedCategory, setSelectedCategory] = useState("all");

  const [searchQuery, setSearchQuery] = useState("");

  // =============================
  // MODAL
  // =============================

  const [isExpenseModalOpen, setIsExpenseModalOpen] = useState(false);

  const [editingExpense, setEditingExpense] = useState(null);

  const [expenseForm, setExpenseForm] = useState(() =>
    createEmptyExpenseForm(),
  );

  const [isCategoryModalOpen, setIsCategoryModalOpen] = useState(false);

  // =============================
  // PAGINATION
  // =============================

  const {
    page,

    size,

    totalElements,

    totalPages,

    hasNext,

    hasPrevious,

    setPage,

    updatePagination,
  } = usePagination({
    initialPage: 0,

    initialSize: 10,
  });

  // =============================
  // FETCH EXPENSE CATEGORIES
  // =============================

  const fetchCategories = useCallback(async () => {
    try {
      const response = await expenseCategoryService.getAll({
        activeOnly: false,
      });

      setCategories(response.data || []);
    } catch (error) {
      console.error(error);

      toast.error(
        error.response?.data?.message ||
          "Không thể tải danh sách danh mục chi phí.",
      );
    } finally {
      setCategoriesLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;

    const loadCategories = async () => {
      try {
        const response = await expenseCategoryService.getAll({
          activeOnly: false,
        });

        if (active) {
          setCategories(response.data || []);
        }
      } catch (error) {
        console.error(error);

        if (active) {
          toast.error(
            error.response?.data?.message ||
              "Không thể tải danh sách danh mục chi phí.",
          );
        }
      } finally {
        if (active) {
          setCategoriesLoading(false);
        }
      }
    };

    loadCategories();

    return () => {
      active = false;
    };
  }, []);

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

  // =============================
  // FETCH EXPENSES
  // =============================

  const fetchExpenses = useCallback(async () => {
    try {
      const response = await expenseService.getAll({
        page,
        size,
      });

      const pageData = response.data;

      const normalizedExpenses = (pageData?.content || []).map(
        normalizeExpense,
      );

      setExpenses(normalizedExpenses);

      updatePagination(pageData);
    } catch (error) {
      console.error(error);

      toast.error(
        error.response?.data?.message || "Không thể tải danh sách khoản chi.",
      );
    } finally {
      setLoading(false);
    }
  }, [page, size, updatePagination]);

  useEffect(() => {
    let active = true;

    const loadExpenses = async () => {
      try {
        const response = await expenseService.getAll({
          page,
          size,
        });

        const pageData = response.data;

        const normalizedExpenses = (pageData?.content || []).map(
          normalizeExpense,
        );

        if (active) {
          setExpenses(normalizedExpenses);

          updatePagination(pageData);
        }
      } catch (error) {
        console.error(error);

        if (active) {
          toast.error(
            error.response?.data?.message ||
              "Không thể tải danh sách khoản chi.",
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    loadExpenses();

    return () => {
      active = false;
    };
  }, [page, size, updatePagination]);

  const handlePageChange = (nextPage) => {
    if (nextPage === page) {
      return;
    }

    setLoading(true);

    setPage(nextPage);
  };

  // =============================
  // CATEGORY CHANGED
  // =============================

  const handleCategoriesChanged = async () => {
    await fetchCategories();

    await fetchExpenses();
  };

  // =============================
  // SUMMARY (CURRENT PAGE)
  // =============================

  const totalExpenses = useMemo(
    () => expenses.reduce((total, expense) => total + expense.amount, 0),
    [expenses],
  );

  // =============================
  // FILTER OPTIONS
  // =============================

  const filterCategories = useMemo(() => {
    const expenseCategoryIds = new Set(
      expenses.map((expense) => String(expense.categoryId)),
    );

    const visibleCategories = categories.filter(
      (category) =>
        category.active ||
        expenseCategoryIds.has(String(category.id)) ||
        selectedCategory === String(category.id),
    );

    return [
      {
        id: "all",
        label: "Tất Cả Khoản Chi",
      },
      ...visibleCategories.map((category) => ({
        id: String(category.id),
        label: category.active
          ? category.name
          : `${category.name} (Ngừng dùng)`,
      })),
    ];
  }, [categories, expenses, selectedCategory]);

  // =============================
  // FILTER EXPENSES
  // =============================

  const filteredExpenses = useMemo(() => {
    const keyword = searchQuery.trim().toLowerCase();

    return expenses.filter((expense) => {
      const matchesCategory =
        selectedCategory === "all" ||
        String(expense.categoryId) === selectedCategory;

      const spenderText = (
        expense.spenderName || "Khoản chi chung"
      ).toLowerCase();

      const matchesSearch =
        !keyword ||
        expense.categoryName.toLowerCase().includes(keyword) ||
        spenderText.includes(keyword) ||
        expense.note.toLowerCase().includes(keyword) ||
        expense.displayDate.includes(keyword) ||
        expense.expenseDate.includes(keyword) ||
        expense.code.toLowerCase().includes(keyword) ||
        String(expense.id).includes(keyword);

      return matchesCategory && matchesSearch;
    });
  }, [expenses, searchQuery, selectedCategory]);

  // =============================
  // OPEN ADD
  // =============================

  const handleOpenAdd = () => {
    const firstActiveCategory = categories.find((category) => category.active);

    setEditingExpense(null);

    setExpenseForm(createEmptyExpenseForm(firstActiveCategory?.id || ""));

    setIsExpenseModalOpen(true);
  };

  // =============================
  // OPEN EDIT
  // =============================

  const handleOpenEdit = (expense) => {
    setEditingExpense(expense);

    setExpenseForm({
      expenseDate: expense.expenseDate || getTodayDateString(),

      categoryId: expense.categoryId ? String(expense.categoryId) : "",

      spenderId: expense.spenderId ? String(expense.spenderId) : "",

      amount: expense.amount ?? "",

      note: expense.note || "",
    });

    setIsExpenseModalOpen(true);
  };

  // =============================
  // CLOSE MODAL
  // =============================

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

      if (!editingExpense && page !== 0) {
        handlePageChange(0);
      } else {
        await fetchExpenses();
      }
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

  // =============================
  // DELETE
  // =============================

  const handleDelete = async (expense) => {
    const confirmed = window.confirm(
      `Xác nhận xóa khoản chi [${expense.code} - ${expense.categoryName}]?`,
    );

    if (!confirmed) {
      return;
    }

    try {
      setDeletingId(expense.id);

      const response = await expenseService.remove(expense.id);

      toast.success(response.message || "Xóa khoản chi thành công!");

      if (expenses.length === 1 && page > 0) {
        handlePageChange(page - 1);
      } else {
        await fetchExpenses();
      }
    } catch (error) {
      console.error(error);

      toast.error(
        error.response?.data?.message || "Không thể xóa khoản chi.",
      );
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <div className={styles.page}>
      <AdminPageHeader title="Quản Lý Chi Phí Hoạt Động (Expenses)" />

      <ExpenseSummary
        totalRevenue={EXPENSE_TOTAL_REVENUE}
        totalExpenses={totalExpenses}
        expenseCount={totalElements}
      />

      <section className={styles.ledger}>
        <div className={styles.ledgerHeader}>
          <div>
            <h2>Sổ Sách Quản Lý Khoản Chi</h2>

            <p>
              Theo dõi chi tiết chi phí nhập hàng, điện nước, lương nhân viên &
              bảo trì
            </p>
          </div>

          <div className={styles.headerActions}>
            <ManageExpenseCategoriesButton
              onClick={() => setIsCategoryModalOpen(true)}
            />

            <AddButton onClick={handleOpenAdd}>Thêm Khoản Chi</AddButton>
          </div>
        </div>

        <ExpenseFilters
          categories={filterCategories}
          selectedCategory={selectedCategory}
          onCategoryChange={setSelectedCategory}
          searchQuery={searchQuery}
          onSearchChange={setSearchQuery}
        />

        <div className={styles.result}>
          {loading ? (
            <span>Đang tải danh sách khoản chi...</span>
          ) : (
            <span>
              Hiển thị <strong>{filteredExpenses.length}</strong>
              {" trên trang này • Tổng "}
              <strong>{totalElements}</strong>
              {" khoản chi"}
            </span>
          )}
        </div>

        {loading ? (
          <div className={styles.loadingState}>
            Đang tải danh sách khoản chi...
          </div>
        ) : (
          <ExpenseTable
            expenses={filteredExpenses}
            deletingId={deletingId}
            onEdit={handleOpenEdit}
            onDelete={handleDelete}
          />
        )}

        <Pagination
          page={page}
          totalPages={totalPages}
          hasNext={hasNext}
          hasPrevious={hasPrevious}
          onPageChange={handlePageChange}
        />
      </section>

      <ExpenseFormModal
        open={isExpenseModalOpen}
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
