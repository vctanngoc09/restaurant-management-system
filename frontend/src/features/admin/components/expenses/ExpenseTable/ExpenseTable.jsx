import { ArrowDown, ArrowUp, ArrowUpDown } from "lucide-react";
import { fundingSourceLabel } from "../fundingSources";
import {
  ActionButton,
  ActionGroup,
} from "../../../../../components/common/ActionButton";

import { formatCurrency } from "../../../../../utils/formatCurrency";

import styles from "./ExpenseTable.module.css";

function SortHeader({ field, children, sortBy, sortDir, onSort }) {
  const active = sortBy === field;
  const ascending = sortDir === "asc";
  const Icon = active ? (ascending ? ArrowUp : ArrowDown) : ArrowUpDown;
  const direction = ascending ? "ascending" : "descending";

  return (
    <th aria-sort={active ? direction : "none"}>
      <button className={styles.sort} onClick={() => onSort(field)}>
        {children} <Icon size={14} />
      </button>
    </th>
  );
}

function ExpenseTable({
  expenses, sortBy, sortDir, onSort, onView, onDuplicate, duplicateDisabled, onEdit, onDelete,
}) {
  const sortProps = { sortBy, sortDir, onSort };
  return (
    <div className={styles.wrapper}>
      <table className={styles.table}>
        <thead>
          <tr>
            <th>Mã phiếu</th>
            <SortHeader field="expenseDate" {...sortProps}>Ngày</SortHeader>
            <th>Hạng Mục Chi</th>
            <th>Người chi</th>
            <th>Nguồn tiền</th>
            <SortHeader field="amount" {...sortProps}>Số tiền</SortHeader>
            <th>Ghi Chú</th>
            <th className={styles.actionsColumn}>Thao Tác</th>
          </tr>
        </thead>

        <tbody>
          {expenses.length === 0 ? (
            <tr>
              <td colSpan={8} className={styles.empty}>
                Chưa có khoản chi nào phù hợp với bộ lọc.
              </td>
            </tr>
          ) : (
            expenses.map((expense) => (
                <tr key={expense.id}>
                  <td>
                    <button className={styles.id} onClick={() => onView(expense)}>
                      {expense.code}
                    </button>
                  </td>

                  <td>{expense.displayDate}</td>

                  <td className={styles.category}>{expense.categoryName}</td>

                  <td>
                    {expense.spenderName ? (
                      expense.spenderName
                    ) : (
                      <span className={styles.commonSpender}>
                        Khoản chi chung
                      </span>
                    )}
                  </td>

                  <td>{fundingSourceLabel(expense.fundingSource)}</td>
                  <td className={styles.amount}>
                    -{formatCurrency(expense.amount)}
                  </td>

                  <td className={styles.note} title={expense.note || ""}>
                    {expense.note || "—"}
                  </td>

                  <td>
                    <ActionGroup>
                      <ActionButton
                        action="edit"
                        title="Sửa khoản chi"
                        onClick={() => onEdit(expense)}
                      />

                      <ActionButton
                        action="duplicate"
                        title="Nhân bản khoản chi"
                        disabled={duplicateDisabled}
                        onClick={() => onDuplicate(expense)}
                      />
                      <ActionButton
                        className={styles.delete}
                        action="delete"
                        title="Xóa khoản chi"
                        onClick={() => onDelete(expense)}
                      />
                    </ActionGroup>
                  </td>
                </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}

export default ExpenseTable;
