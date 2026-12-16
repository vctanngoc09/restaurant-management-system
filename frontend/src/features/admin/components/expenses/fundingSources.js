export const fundingSources = {
  CASH_DRAWER: "Tiền mặt từ két",
  BANK_TRANSFER: "Chuyển khoản",
};

export function fundingSourceLabel(source) {
  return fundingSources[source] ?? "Chưa xác định";
}
