import api from "../../../services/api";

const CASHIER_PROMOTION_URL = "/api/cashier/promotions";

const cashierPromotionService = {
  // ==================================================
  // GET AVAILABLE PROMOTIONS
  // ==================================================

  async getAll() {
    const response = await api.get(CASHIER_PROMOTION_URL);

    return response.data;
  },
};

export default cashierPromotionService;
