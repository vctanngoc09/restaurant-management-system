import api from "../../../services/api";

const DASHBOARD_URL = "/api/admin/dashboard";
const POS_MENU_URL = "/api/menu/products";
const ADMIN_PRODUCT_URL = "/api/admin/products";

const extractFilename = (contentDisposition, fallbackName) => {
  if (!contentDisposition) {
    return fallbackName;
  }

  const utf8Match = contentDisposition.match(/filename\*=UTF-8''([^;]+)/i);
  if (utf8Match?.[1]) {
    try {
      return decodeURIComponent(utf8Match[1].trim());
    } catch {
      return utf8Match[1].trim();
    }
  }

  const asciiMatch = contentDisposition.match(/filename="?([^";]+)"?/i);
  if (asciiMatch?.[1]) {
    return asciiMatch[1].trim();
  }

  return fallbackName;
};

const adminDashboardService = {
  async getOverview({ startDate, endDate, topLimit = 5 } = {}) {
    const params = { topLimit };

    if (startDate) {
      params.startDate = startDate;
    }

    if (endDate) {
      params.endDate = endDate;
    }

    const response = await api.get(`${DASHBOARD_URL}/overview`, { params });
    return response.data;
  },

  async getRevenueChart({
    timeframe = "HOURLY",
    date,
    startDate,
    endDate,
    year,
  } = {}) {
    const params = { timeframe };

    if (date) {
      params.date = date;
    }

    if (startDate) {
      params.startDate = startDate;
    }

    if (endDate) {
      params.endDate = endDate;
    }

    if (year) {
      params.year = year;
    }

    const response = await api.get(`${DASHBOARD_URL}/revenue-chart`, { params });
    return response.data;
  },

  async getDailyReports({ startDate, endDate } = {}) {
    const params = {};

    if (startDate) {
      params.startDate = startDate;
    }

    if (endDate) {
      params.endDate = endDate;
    }

    const response = await api.get(`${DASHBOARD_URL}/daily-reports`, { params });
    return response.data;
  },

  async syncDailyReport(date) {
    const params = date ? { date } : {};
    const response = await api.post(`${DASHBOARD_URL}/daily-reports/sync`, null, {
      params,
    });
    return response.data;
  },

  async exportExcel({ startDate, endDate } = {}) {
    const params = {};

    if (startDate) {
      params.startDate = startDate;
    }

    if (endDate) {
      params.endDate = endDate;
    }

    const response = await api.get(`${DASHBOARD_URL}/export`, {
      params,
      responseType: "blob",
    });

    const fallback = `bao-cao-doanh-thu-${startDate || "today"}-den-${endDate || "today"}.xlsx`;
    const filename = extractFilename(
      response.headers?.["content-disposition"],
      fallback,
    );

    return {
      blob: response.data,
      filename,
    };
  },

  async getQuickMenuProducts() {
    const response = await api.get(POS_MENU_URL);
    return response.data;
  },

  async toggleProductAvailability(productId) {
    const response = await api.patch(
      `${ADMIN_PRODUCT_URL}/${productId}/availability`,
    );
    return response.data;
  },
};

export default adminDashboardService;
