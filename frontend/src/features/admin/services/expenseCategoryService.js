import api from "../../../services/api";

const EXPENSE_CATEGORY_URL = "/api/admin/expense-categories";

const expenseCategoryService = {
  // =========================
  // GET ALL
  // =========================

  async getAll({ activeOnly = true } = {}) {
    const response = await api.get(EXPENSE_CATEGORY_URL, {
      params: {
        activeOnly,
      },
    });

    return response.data;
  },

  // =========================
  // CREATE
  // =========================

  async create(data) {
    const response = await api.post(EXPENSE_CATEGORY_URL, data);

    return response.data;
  },

  // =========================
  // RENAME
  // =========================

  async update(id, data) {
    const response = await api.put(`${EXPENSE_CATEGORY_URL}/${id}`, data);

    return response.data;
  },

  // =========================
  // UPDATE STATUS
  // active: true | false
  // =========================

  async updateStatus(id, active) {
    const response = await api.patch(`${EXPENSE_CATEGORY_URL}/${id}/status`, {
      active,
    });

    return response.data;
  },
};

export default expenseCategoryService;
