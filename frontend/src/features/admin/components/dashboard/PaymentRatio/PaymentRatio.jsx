import { CreditCard, DollarSign, QrCode } from "lucide-react";

import { formatCurrency } from "../../../../../utils/formatCurrency";

import styles from "./PaymentRatio.module.css";

const PAYMENT_ICONS = {
  cash: DollarSign,
  vietqr: QrCode,
};

const PAYMENT_COLOR_CLASSES = {
  cash: "cash",
  vietqr: "vietqr",
};

const EMPTY_METHODS = [
  {
    id: "cash",
    method: "CASH",
    name: "Tiền Mặt",
    englishName: "Cash",
    description: "Thanh toán trực tiếp tại két",
    amount: 0,
    orderCount: 0,
    revenuePercentage: 0,
    orderPercentage: 0,
  },
  {
    id: "vietqr",
    method: "VIETQR",
    name: "Chuyển Khoản VietQR",
    englishName: "",
    description: "Mã QR tự động khớp lệnh",
    amount: 0,
    orderCount: 0,
    revenuePercentage: 0,
    orderPercentage: 0,
  },
];

function PaymentRatio({ paymentRatio, loading = false }) {
  const totalRevenue = paymentRatio?.totalRevenue ?? 0;
  const methods =
    paymentRatio?.methods?.length > 0 ? paymentRatio.methods : EMPTY_METHODS;

  return (
    <section className={styles.panel}>
      <div className={styles.header}>
        <div>
          <h2>
            <CreditCard size={17} />
            Tỷ Lệ Phương Thức Thanh Toán (Payment Method Ratio)
          </h2>

          <p>
            Phân bổ cơ cấu doanh thu theo tiền mặt và chuyển khoản VietQR
          </p>
        </div>

        <strong className={styles.total}>
          Tổng Doanh Thu:{" "}
          {loading && !paymentRatio ? "..." : formatCurrency(totalRevenue)}
        </strong>
      </div>

      <div className={styles.bar}>
        {methods.map((method) => {
          const methodKey = (method.id || method.method || "").toLowerCase();
          return (
            <span
              key={method.method || method.id}
              className={styles[PAYMENT_COLOR_CLASSES[methodKey] || "cash"]}
              style={{
                width: `${method.revenuePercentage ?? 0}%`,
              }}
            />
          );
        })}
      </div>

      <div className={styles.grid}>
        {methods.map((method) => {
          const methodKey = (method.id || method.method || "").toLowerCase();
          const Icon = PAYMENT_ICONS[methodKey] || DollarSign;
          const revenuePct = method.revenuePercentage ?? 0;
          const orderPct = method.orderPercentage ?? 0;
          const orderCount = method.orderCount ?? 0;

          return (
            <article key={method.method || method.id} className={styles.card}>
              <div className={styles.cardHeader}>
                <div>
                  <Icon size={16} />

                  <strong>
                    {method.name}

                    {method.englishName ? ` (${method.englishName})` : ""}
                  </strong>
                </div>

                <span>{revenuePct}%</span>
              </div>

              <strong className={styles.amount}>
                {formatCurrency(method.amount ?? 0)}
              </strong>

              <div className={styles.progress}>
                <span
                  className={styles[PAYMENT_COLOR_CLASSES[methodKey] || "cash"]}
                  style={{
                    width: `${revenuePct}%`,
                  }}
                />
              </div>

              <div className={styles.description}>
                <span>{method.description}</span>

                <span>
                  {orderPct}% tổng đơn ({orderCount} đơn)
                </span>
              </div>
            </article>
          );
        })}
      </div>
    </section>
  );
}

export default PaymentRatio;
