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
  // PUBLIC READ-ONLY MENU
  // ==================================================

  async getMenu(qrToken) {
    const response = await api.get(
      `${PUBLIC_TABLE_URL}/${encodeURIComponent(qrToken)}/menu`,
    );

    return response.data;
  },
};

export default publicTableService;
