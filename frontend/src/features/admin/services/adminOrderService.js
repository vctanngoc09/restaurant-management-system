import api from "../../../services/api";

// ==================================================
// ADMIN ORDER API
// ==================================================

const ADMIN_ORDER_URL = "/api/admin/orders";

const CASHIER_ORDER_URL = "/api/cashier/orders";

const RECEIPTS_URL = "/api/admin/receipts";

function listParams(page, size, filters) {
  const params = { page, size };
  for (const [key, value] of Object.entries(filters)) {
    const normalized = typeof value === "string" ? value.trim() : value;
    if (normalized != null && normalized !== "") params[key] = normalized;
  }
  return params;
}

const adminOrderService = {
  async getTransactions({ page = 0, size = 10, ...filters } = {}) {
    const response = await api.get(RECEIPTS_URL, { params: listParams(page, size, filters) });
    return response.data;
  },

  async getPaidReceipt(paymentId) {
    const response = await api.get(`${RECEIPTS_URL}/${paymentId}`);
    return response.data;
  },

  // ==================================================
  // GET ALL + FILTER + PAGINATION
  // ==================================================

  async getAll({ page = 0, size = 10, ...filters } = {}) {
    const params = listParams(page, size, filters);
    const response = await api.get(ADMIN_ORDER_URL, {
      params,
    });

    return response.data;
  },

  // ==================================================
  // DETAILS
  // ==================================================

  async getById(orderId) {
    const response = await api.get(`${ADMIN_ORDER_URL}/${orderId}`);

    return response.data;
  },

  // ==================================================
  // RECEIPT
  //
  // CashierController hiện cho phép:
  // CASHIER + ADMIN
  // nên Admin dùng lại API receipt này.
  // ==================================================

  async getReceipt(orderId) {
    const response = await api.get(`${CASHIER_ORDER_URL}/${orderId}/receipt`);

    return response.data;
  },

  async cancel(orderId, reason) {
    const response = await api.patch(
      `${ADMIN_ORDER_URL}/${orderId}/cancel`,

      {
        reason,
      },
    );

    return response.data;
  },
};

export default adminOrderService;
