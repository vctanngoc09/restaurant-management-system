import api from "./api";

const PUBLIC_TABLE_URL = "/api/public/tables";

const publicTableService = {
  // ==================================================
  // TABLE + CURRENT ORDER
  // ==================================================

  async getByQrToken(qrToken) {
    const response = await api.get(
      `${PUBLIC_TABLE_URL}/${encodeURIComponent(qrToken)}`,
    );

    return response.data;
  },

  // ==================================================
  // PUBLIC MENU
  // ==================================================

  async getMenu(qrToken) {
    const response = await api.get(
      `${PUBLIC_TABLE_URL}/${encodeURIComponent(qrToken)}/menu`,
    );

    return response.data;
  },

  // ==================================================
  // GET PENDING WAITER REQUEST
  // ==================================================

  async getPendingServiceRequest(qrToken) {
    const response = await api.get(
      `${PUBLIC_TABLE_URL}/${encodeURIComponent(qrToken)}/service-requests/pending`,
    );

    return response.data;
  },

  // ==================================================
  // CALL WAITER
  // ==================================================

  async requestOrderAssistance(qrToken) {
    const response = await api.post(
      `${PUBLIC_TABLE_URL}/${encodeURIComponent(qrToken)}/service-requests`,
    );

    return response.data;
  },
};

export default publicTableService;
