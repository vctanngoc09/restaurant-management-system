import api from "../../../services/api";

const CHEF_URL = "/api/chef";

const chefService = {
  // ==================================================
  // GET KDS BOARD
  // ==================================================

  async getBoard() {
    const response = await api.get(`${CHEF_URL}/tickets`);

    return response.data;
  },

  // ==================================================
  // START TICKET
  // ==================================================

  async startTicket(ticketId) {
    const response = await api.patch(`${CHEF_URL}/tickets/${ticketId}/start`);

    return response.data;
  },

  // ==================================================
  // UPDATE ITEM STATUS
  // ==================================================

  async updateItemStatus(orderItemId, status) {
    const response = await api.patch(
      `${CHEF_URL}/items/${orderItemId}/status`,
      {
        status,
      },
    );

    return response.data;
  },

  // ==================================================
  // COMPLETE TICKET
  // ==================================================

  async completeTicket(ticketId) {
    const response = await api.patch(`${CHEF_URL}/tickets/${ticketId}/ready`);

    return response.data;
  },

  // ==================================================
  // GET PRODUCTS
  //
  // GET /api/chef/products
  // ==================================================

  async getProducts() {
    const response = await api.get(`${CHEF_URL}/products`);

    return response.data;
  },

  // ==================================================
  // UPDATE PRODUCT AVAILABILITY
  //
  // PATCH
  // /api/chef/products/{productId}/availability
  //
  // AVAILABLE
  // OUT_OF_STOCK
  // ==================================================

  async updateProductAvailability(productId, status) {
    const response = await api.patch(
      `${CHEF_URL}/products/${productId}/availability`,
      {
        status,
      },
    );

    return response.data;
  },
};

export default chefService;
