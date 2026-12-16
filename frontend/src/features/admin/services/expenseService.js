import api from "../../../services/api";

const EXPENSE_URL = "/api/expenses";

const expenseService = {
  // =========================
  // GET ALL + PAGINATION
  // =========================

  async getAll(filters = {}, signal) {
    const params = Object.fromEntries(
      Object.entries(filters).filter(([, value]) => value !== "" && value != null),
    );
    const response = await api.get(EXPENSE_URL, { params, signal });
    return response.data;
  },

  // =========================
  // GET BY ID
  // =========================

  async getById(id) {
    const response = await api.get(`${EXPENSE_URL}/${id}`);

    return response.data;
  },

  // =========================
  // CREATE
  // =========================

  async create(data) {
    const response = await api.post(EXPENSE_URL, data);

    return response.data;
  },

  // =========================
  // UPDATE
  // =========================

  async update(id, data) {
    const response = await api.put(`${EXPENSE_URL}/${id}`, data);

    return response.data;
  },

  // =========================
  // DELETE
  // =========================

  async remove(id) {
    const response = await api.delete(`${EXPENSE_URL}/${id}`);

    return response.data;
  },
};

export default expenseService;
