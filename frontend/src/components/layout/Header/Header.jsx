import { useEffect, useMemo, useRef, useState } from "react";

import {
  ChevronDown,
  LogOut,
} from "lucide-react";

import { useLocation, useNavigate } from "react-router-dom";

import { toast } from "react-toastify";

import useAuth from "../../../hooks/useAuth";

import NotificationBell from "../../../features/notifications/NotificationBell";

import { ROLE_NAVIGATION } from "../../../constants/roleNavigation";

import { STAFF_ROLE_LABELS } from "../../../constants/staffRoles";

import logo3 from "../../../assets/images/logo3.png";

import styles from "./Header.module.css";

function Header() {
  const navigate = useNavigate();

  const location = useLocation();

  const { user, roles, logout } = useAuth();

  // ==================================================
  // BASIC UI STATE
  // ==================================================

  const [timeStr, setTimeStr] = useState("");

  const [showProfileMenu, setShowProfileMenu] = useState(false);

  const [showNotificationMenu, setShowNotificationMenu] = useState(false);

  // ==================================================
  // WRAPPER REFS
  // ==================================================

  const notificationWrapperRef = useRef(null);

  const profileWrapperRef = useRef(null);

  // ==================================================
  // ROLE LABEL
  // ==================================================

  const getRoleLabel = (role) => {
    const normalizedRole = role.replace("ROLE_", "").toLowerCase();

    return STAFF_ROLE_LABELS[normalizedRole] || normalizedRole;
  };

  // ==================================================
  // CLOCK
  // ==================================================

  useEffect(() => {
    const updateTime = () => {
      const now = new Date();

      setTimeStr(
        now.toLocaleTimeString("vi-VN", {
          hour: "2-digit",

          minute: "2-digit",

          second: "2-digit",
        }),
      );
    };

    updateTime();

    const interval = setInterval(updateTime, 1000);

    return () => clearInterval(interval);
  }, []);

  // ==================================================
  // CLICK OUTSIDE / ESC
  // ==================================================

  useEffect(() => {
    const handlePointerDown = (event) => {
      const notificationNode = notificationWrapperRef.current;

      const profileNode = profileWrapperRef.current;

      if (notificationNode && !notificationNode.contains(event.target)) {
        setShowNotificationMenu(false);
      }

      if (profileNode && !profileNode.contains(event.target)) {
        setShowProfileMenu(false);
      }
    };

    const handleKeyDown = (event) => {
      if (event.key === "Escape") {
        setShowNotificationMenu(false);

        setShowProfileMenu(false);
      }
    };

    document.addEventListener("mousedown", handlePointerDown);

    document.addEventListener("keydown", handleKeyDown);

    return () => {
      document.removeEventListener("mousedown", handlePointerDown);

      document.removeEventListener("keydown", handleKeyDown);
    };
  }, []);

  // ==================================================
  // ROLE NAVIGATION
  // ==================================================

  const availableNavigation = useMemo(
    () => ROLE_NAVIGATION.filter((item) => roles.includes(item.role)),

    [roles],
  );

  // ==================================================
  // USER
  // ==================================================

  const displayName = user?.fullName || user?.username || "Nhân viên";

  const avatarLetter = displayName.trim().charAt(0).toUpperCase();

  const handleToggleNotification = () => {
    setShowNotificationMenu((prev) => !prev);

    setShowProfileMenu(false);
  };

  // ==================================================
  // LOGOUT
  // ==================================================

  const handleLogout = async () => {
    setShowProfileMenu(false);
    setShowNotificationMenu(false);
    try {
      await logout();
      toast.success("Đăng xuất thành công!");
    } catch {
      toast.warning("Đã thoát trên thiết bị này. Hệ thống sẽ thử đăng xuất trên máy chủ khi có kết nối.");
    }
  };

  // ==================================================
  // RENDER
  // ==================================================

  return (
    <header className={styles.header}>
      {/* ==================================================
          LEFT
      ================================================== */}

      <div className={styles.leftSection}>
        {/* BRAND */}

        <button
          className={styles.brand}
          onClick={() => navigate("/")}
          type="button"
        >
          <div className={styles.logo}>
            <img src={logo3} alt="Hủ Tiếu RESTO Logo" />
          </div>

          <span className={styles.brandName}>Hủ Tiếu</span>

          <span className={styles.brandBadge}>RESTO POS</span>
        </button>

        {/* ROLE NAVIGATION */}

        <nav className={styles.roleNavigation}>
          {availableNavigation.map((item) => {
            const Icon = item.icon;

            const active =
              location.pathname === item.path ||
              location.pathname.startsWith(`${item.path}/`);

            return (
              <button
                key={item.role}
                type="button"
                className={`${styles.roleButton} ${
                  active ? styles.roleButtonActive : ""
                }`}
                onClick={() => navigate(item.path)}
              >
                <Icon size={16} />

                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>
      </div>

      {/* ==================================================
          RIGHT
      ================================================== */}

      <div className={styles.rightSection}>
        <NotificationBell
          key={JSON.stringify([user.id, roles])}
          wrapperRef={notificationWrapperRef}
          open={showNotificationMenu}
          onToggle={handleToggleNotification}
          onClose={() => setShowNotificationMenu(false)}
        />

        {/* ==================================================
            CLOCK
        ================================================== */}

        <div className={styles.clock}>{timeStr}</div>

        {/* ==================================================
            PROFILE
        ================================================== */}

        <div ref={profileWrapperRef} className={styles.profileWrapper}>
          <button
            type="button"
            className={styles.profileButton}
            onClick={() => {
              setShowProfileMenu((prev) => !prev);

              setShowNotificationMenu(false);
            }}
          >
            <div className={styles.avatar}>{avatarLetter}</div>

            <span className={styles.profileName}>NV: {displayName}</span>

            <ChevronDown
              size={14}
              className={showProfileMenu ? styles.chevronOpen : ""}
            />
          </button>

          {/* PROFILE DROPDOWN */}

          {showProfileMenu && (
            <div className={styles.profileMenu}>
              <div className={styles.profileInfo}>
                <strong>{displayName}</strong>

                <span>{user?.username || "staff"}</span>
              </div>

              <div className={styles.roleInfo}>
                <span>Vai trò</span>

                <div className={styles.roleBadges}>
                  {roles.map((role) => (
                    <span key={role} className={styles.roleBadge}>
                      {getRoleLabel(role)}
                    </span>
                  ))}
                </div>
              </div>

              <div className={styles.menuDivider} />

              <button
                type="button"
                className={styles.logoutButton}
                onClick={handleLogout}
              >
                <LogOut size={16} />

                <span>Đăng xuất</span>
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}

export default Header;
