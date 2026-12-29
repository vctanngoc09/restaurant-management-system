import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { toast } from "react-toastify";
import { Eye, EyeOff, KeyRound, Lock, Soup, User } from "lucide-react";

import useAuth from "../../../../hooks/useAuth";
import authService from "../../../../services/authService";

import styles from "./LoginForm.module.css";

function LoginForm() {
  const navigate = useNavigate();
  const { login, logout, sessionMessage } = useAuth();
  const [employeeId, setEmployeeId] = useState("");
  const [password, setPassword] = useState("");
  const [rememberMe, setRememberMe] = useState(true);
  const [errorMsg, setErrorMsg] = useState("");
  const [loading, setLoading] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [lock, setLock] = useState(null);
  const waiting = lock?.username === employeeId.trim() && lock.seconds > 0;

  useEffect(() => {
    if (!lock) return;
    const timer = setTimeout(() => {
      const seconds = Math.ceil((lock.until - Date.now()) / 1000);
      setLock(seconds > 0 ? { ...lock, seconds } : null);
    }, 1000);
    return () => clearTimeout(timer);
  }, [lock]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (loading || waiting) return;

    setErrorMsg("");

    const username = employeeId.trim();

    if (!username || !password.trim()) {
      setErrorMsg("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
      return;
    }

    try {
      setLoading(true);

      const result = await login({
        username,
        password,
        rememberMe,
      });

      const redirectPath = authService.getHomeRedirectPath(result.user.roles);

      if (redirectPath === "/login") {
        await logout();

        setErrorMsg("Tài khoản chưa được cấp quyền truy cập.");

        return;
      }

      toast.success(result.message || "Đăng nhập thành công!");

      navigate(redirectPath, { replace: true });
    } catch (error) {
      if (error.response?.status === 429) {
        const seconds = Number(error.response.headers["retry-after"]) || 30;
        setLock({ username, seconds, until: Date.now() + seconds * 1000 });
      } else {
        setErrorMsg(error.response?.data?.message ||
          (error.isAxiosError ? "Không thể kết nối máy chủ. Vui lòng thử lại." : error.message));
      }
    } finally {
      setLoading(false);
    }
  };

  const handleForgotPassword = (e) => {
    e.preventDefault();

    alert("Vui lòng liên hệ Admin để khôi phục mật khẩu.");
  };

  return (
    <div className={styles.wrapper}>
      {/* Chỉ xuất hiện khi mobile */}
      <div className={styles.mobileBrand}>
        <div className={styles.mobileLogo}>
          <Soup size={25} />
        </div>

        <div>
          <strong>Hủ Tiếu RESTO</strong>
          <span>POS & Quản lý Nhà Hàng</span>
        </div>
      </div>

      <header className={styles.header}>
        <h2>Đăng Nhập Nhân Viên</h2>

        <p>
          Vui lòng nhập mã nhân viên hoặc tên đăng nhập để truy cập hệ thống.
        </p>
      </header>

      {waiting ? (
        <div className={styles.error} role="alert">
          Tài khoản tạm khóa do đăng nhập sai nhiều lần. Thử lại sau {lock.seconds} giây.
        </div>
      ) : (errorMsg || sessionMessage) && (
        <div className={styles.error} role="alert">{errorMsg || sessionMessage}</div>
      )}

      <form className={styles.form} onSubmit={handleSubmit}>
        <div className={styles.formGroup}>
          <label htmlFor="employeeId">Mã Nhân Viên / Tên Đăng Nhập</label>

          <div className={styles.inputWrapper}>
            <User size={17} />

            <input
              id="employeeId"
              type="text"
              value={employeeId}
              onChange={(e) => setEmployeeId(e.target.value)}
              placeholder="Nhập mã nhân viên hoặc tên đăng nhập"
              autoComplete="username"
            />
          </div>
        </div>

        <div className={styles.formGroup}>
          <label htmlFor="password">Mã PIN / Mật Khẩu</label>

          <div className={styles.inputWrapper}>
            <KeyRound size={17} />

            <input
              id="password"
              type={showPassword ? "text" : "password"}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Nhập mã PIN hoặc mật khẩu"
              autoComplete="current-password"
            />

            <button
              type="button"
              className={styles.togglePassword}
              onClick={() => setShowPassword((prev) => !prev)}
              aria-label={showPassword ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
            >
              {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
            </button>
          </div>
        </div>

        <div className={styles.options}>
          <label className={styles.remember}>
            <input
              type="checkbox"
              checked={rememberMe}
              onChange={(e) => setRememberMe(e.target.checked)}
            />

            <span>Ghi nhớ đăng nhập</span>
          </label>

          <a href="#forgot" onClick={handleForgotPassword}>
            Quên mã PIN?
          </a>
        </div>

        <button
          className={styles.submitButton}
          type="submit"
          disabled={loading || waiting}
        >
          <Lock size={17} />

          {loading ? "Đang đăng nhập..." : "Đăng Nhập Vào Ca"}
        </button>
      </form>
    </div>
  );
}

export default LoginForm;
