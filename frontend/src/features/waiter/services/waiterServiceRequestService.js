import api from "../../../services/api";

const SERVICE_REQUEST_URL = "/api/waiter/service-requests";

const waiterServiceRequestService = {
  // ==================================================
  // GET PENDING
  // ==================================================

  async getPending() {
    const response = await api.get(`${SERVICE_REQUEST_URL}/pending`);

    return response.data;
  },

  // ==================================================
  // RESOLVE
  // ==================================================

  async resolve(requestId) {
    const response = await api.patch(
      `${SERVICE_REQUEST_URL}/${requestId}/resolve`,
    );

    return response.data;
  },
};

export default waiterServiceRequestService;
