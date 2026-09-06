import api from "../../../services/api";

// ==================================================
// ADMIN ORDER API
// ==================================================

const ADMIN_ORDER_URL = "/api/admin/orders";

const CASHIER_ORDER_URL = "/api/cashier/orders";

const adminOrderService = {
  // ==================================================
  // GET ALL + FILTER + PAGINATION
  // ==================================================

  async getAll({ page = 0, size = 8, keyword, status, orderType } = {}) {
    const params = {
      page,
      size,
    };

    if (keyword?.trim()) {
      params.keyword = keyword.trim();
    }

    if (status) {
      params.status = status;
    }

    if (orderType) {
      params.orderType = orderType;
    }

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
