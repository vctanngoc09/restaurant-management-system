import { useEffect, useMemo, useRef, useState } from "react";

import {
  Bell,
  ChevronDown,
  ChevronRight,
  Clock3,
  Loader2,
  LogOut,
  MapPin,
  Volume2,
  VolumeX,
} from "lucide-react";

import { useLocation, useNavigate } from "react-router-dom";

import { toast } from "react-toastify";

import useAuth from "../../../hooks/useAuth";

import useWaiterServiceRequests from "../../../features/waiter/hooks/useWaiterServiceRequests";

import { ROLE_NAVIGATION } from "../../../constants/roleNavigation";

import { STAFF_ROLE_LABELS } from "../../../constants/staffRoles";

import logo3 from "../../../assets/images/logo3.png";

import styles from "./Header.module.css";

// ==================================================
// REQUEST TIME
// ==================================================

function formatRequestTime(value) {
  if (!value) {
    return "";
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return "";
  }

  return date.toLocaleTimeString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
  });
}

// ==================================================
// HEADER
// ==================================================

function Header() {
  const navigate = useNavigate();

  const location = useLocation();

  const { user, roles, logout } = useAuth();

  // ==================================================
  // BASIC UI STATE
  // ==================================================

  const [timeStr, setTimeStr] = useState("");

  const [soundEnabled, setSoundEnabled] = useState(true);

  const [showProfileMenu, setShowProfileMenu] = useState(false);

  const [showNotificationMenu, setShowNotificationMenu] = useState(false);

  // ==================================================
  // WRAPPER REFS
  // ==================================================

  const notificationWrapperRef = useRef(null);

  const profileWrapperRef = useRef(null);

  // ==================================================
  // ROLE
  //
  // Chỉ WAITER mới gọi API service-request.
  // Header vẫn dùng chung cho các role khác.
  // ==================================================

  const isWaiter = roles.includes("ROLE_WAITER");

  // ==================================================
  // WAITER SERVICE REQUESTS
  //
  // Guest -> /topic/waiter
  // Header nhận realtime và cập nhật badge.
  // ==================================================

  const serviceRequests = useWaiterServiceRequests({
    enabled: isWaiter,

    soundEnabled,
  });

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

  // ==================================================
  // NOTIFICATION COUNT
  // ==================================================

  const notificationCount = isWaiter ? serviceRequests.requests.length : 0;

  // ==================================================
  // OPEN NOTIFICATION
  // ==================================================

  const handleToggleNotification = () => {
    setShowNotificationMenu((prev) => !prev);

    setShowProfileMenu(false);
  };

  // ==================================================
  // ACCEPT REQUEST
  //
  // 1. Resolve request
  // 2. Đóng dropdown
  // 3. Điều hướng đến /waiter
  // 4. Gửi tableId qua router state
  //
  // WaiterDashboard sẽ mở đúng bàn.
  // ==================================================

  const handleAcceptServiceRequest = async (request) => {
    if (!request?.id || !request?.tableId) {
      return;
    }

    const resolved = await serviceRequests.resolveRequest(request.id);

    if (!resolved) {
      return;
    }

    setShowNotificationMenu(false);

    navigate("/waiter", {
      state: {
        openWaiterTableId: request.tableId,
      },
    });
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
        {/* ==================================================
            SOUND
        ================================================== */}

        <button
          type="button"
          className={styles.iconButton}
          title={
            soundEnabled ? "Tắt âm thanh thông báo" : "Bật âm thanh thông báo"
          }
          onClick={() => setSoundEnabled((prev) => !prev)}
        >
          {soundEnabled ? <Volume2 size={18} /> : <VolumeX size={18} />}
        </button>

        {/* ==================================================
            NOTIFICATION
        ================================================== */}

        <div
          ref={notificationWrapperRef}
          className={styles.notificationWrapper}
        >
          <button
            type="button"
            className={`${styles.iconButton} ${styles.notificationButton} ${
              showNotificationMenu ? styles.iconButtonActive : ""
            }`}
            aria-label="Thông báo"
            aria-expanded={showNotificationMenu}
            title="Thông báo"
            onClick={handleToggleNotification}
          >
            <Bell size={18} />

            {notificationCount > 0 && (
              <span className={styles.notificationBadge}>
                {notificationCount > 9 ? "9+" : notificationCount}
              </span>
            )}
          </button>

          {/* ==================================================
              NOTIFICATION DROPDOWN
          ================================================== */}

          {showNotificationMenu && (
            <div className={styles.notificationMenu}>
              {/* HEADER */}

              <div className={styles.notificationMenuHeader}>
                <div>
                  <strong>Thông báo</strong>

                  <span>
                    {isWaiter
                      ? notificationCount > 0
                        ? `${notificationCount} yêu cầu từ khách đang chờ`
                        : "Không có yêu cầu mới"
                      : "Không có thông báo mới"}
                  </span>
                </div>

                {notificationCount > 0 && (
                  <span className={styles.notificationHeaderCount}>
                    {notificationCount}
                  </span>
                )}
              </div>

              {/* BODY */}

              <div className={styles.notificationBody}>
                {isWaiter && serviceRequests.loading ? (
                  <div className={styles.notificationState}>
                    <Loader2 size={20} className={styles.notificationSpinner} />

                    <strong>Đang tải thông báo...</strong>
                  </div>
                ) : notificationCount === 0 ? (
                  <div className={styles.notificationState}>
                    <div className={styles.notificationEmptyIcon}>
                      <Bell size={20} />
                    </div>

                    <strong>Chưa có thông báo</strong>

                    <span>
                      {isWaiter
                        ? "Khi khách gọi nhân viên, yêu cầu sẽ xuất hiện tại đây."
                        : "Hiện tại không có thông báo dành cho vai trò này."}
                    </span>
                  </div>
                ) : (
                  <div className={styles.notificationList}>
                    {serviceRequests.requests.map((request) => {
                      const resolving =
                        String(serviceRequests.resolvingId) ===
                        String(request.id);

                      return (
                        <article
                          key={request.id}
                          className={styles.notificationItem}
                        >
                          <div className={styles.notificationItemTop}>
                            <div className={styles.notificationItemIcon}>
                              <Bell size={16} />
                            </div>

                            <div className={styles.notificationItemInfo}>
                              <div className={styles.notificationItemTitle}>
                                <strong>Bàn {request.tableNumber}</strong>

                                <span>Mới</span>
                              </div>

                              <p>Khách đang muốn gọi thêm món</p>

                              <div className={styles.notificationMeta}>
                                <span>
                                  <MapPin size={12} />

                                  {request.areaName || "Chưa phân khu"}
                                </span>

                                <span>
                                  <Clock3 size={12} />

                                  {formatRequestTime(request.createdAt)}
                                </span>
                              </div>
                            </div>
                          </div>

                          <button
                            type="button"
                            className={styles.notificationAction}
                            disabled={resolving}
                            onClick={() => handleAcceptServiceRequest(request)}
                          >
                            {resolving ? (
                              <>
                                <Loader2
                                  size={14}
                                  className={styles.notificationSpinner}
                                />
                                Đang nhận...
                              </>
                            ) : (
                              <>
                                Nhận & mở bàn
                                <ChevronRight size={14} />
                              </>
                            )}
                          </button>
                        </article>
                      );
                    })}
                  </div>
                )}
              </div>
            </div>
          )}
        </div>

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
