import { LoaderCircle, WifiOff } from "lucide-react";
import styles from "./SessionStatus.module.css";

export default function SessionStatus({ unavailable, onRetry }) {
  return (
    <main className={styles.screen}>
      <section className={styles.content} role="status" aria-live="polite">
        {unavailable ? (
          <>
            <WifiOff size={32} aria-hidden="true" />
            <h1>Chưa thể xác nhận phiên đăng nhập</h1>
            <p>Kiểm tra kết nối mạng rồi thử lại. Nếu lỗi vẫn tiếp diễn, hãy liên hệ quản lý.</p>
            <button type="button" onClick={onRetry}>Thử lại</button>
          </>
        ) : (
          <>
            <LoaderCircle className={styles.spinner} size={32} aria-hidden="true" />
            <p>Đang kiểm tra phiên đăng nhập…</p>
          </>
        )}
      </section>
    </main>
  );
}
