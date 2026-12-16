import { useEffect, useRef } from "react";
import { X } from "lucide-react";
import { formatCurrency } from "../../../../../utils/formatCurrency";
import { fundingSourceLabel } from "../fundingSources";
import styles from "./ExpenseDialog.module.css";

export default function ExpenseDialog({ type, expense, staff, deleting, onClose, onDelete }) {
  const dialog = useRef(null);
  const confirm = type === "delete";
  const creator = staff.find((person) => person.id === expense.createdBy);
  const amount = formatCurrency(expense.amount);

  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => element.close();
  }, []);

  return (
    <dialog
      ref={dialog}
      className={styles.modal}
      aria-labelledby="expense-title"
      onCancel={(event) => {
        event.preventDefault();
        if (!deleting) onClose();
      }}
    >
      <header>
        <h2 id="expense-title">{confirm ? "Xóa phiếu chi" : "Chi tiết phiếu chi"} {expense.code}</h2>
        <button aria-label="Đóng" disabled={deleting} onClick={onClose}><X size={18} /></button>
      </header>
      {confirm ? (
        <>
          <p>
            Bạn muốn xóa phiếu <strong>{expense.code}</strong> trị giá <strong>{amount}</strong>
            {" "}cho hạng mục <strong>{expense.categoryName}</strong> ngày {expense.displayDate}?
          </p>
          <footer>
            <button disabled={deleting} onClick={onClose}>Hủy</button>
            <button disabled={deleting} className={styles.danger} onClick={onDelete}>
              {deleting ? "Đang xóa..." : "Xóa phiếu"}
            </button>
          </footer>
        </>
      ) : (
        <>
          <strong className={styles.amount}>{amount}</strong>
          <dl>
            <dt>Ngày chi</dt><dd>{expense.displayDate}</dd>
            <dt>Hạng mục</dt><dd>{expense.categoryName}</dd>
            <dt>Nguồn tiền</dt><dd>{fundingSourceLabel(expense.fundingSource)}</dd>
            <dt>Người chi</dt><dd>{expense.spenderName || "Khoản chi chung"}</dd>
            <dt>Người tạo</dt><dd>{creator?.fullName ?? `#${expense.createdBy}`}</dd>
            <dt>Ghi chú</dt><dd>{expense.note || "—"}</dd>
          </dl>
        </>
      )}
    </dialog>
  );
}
