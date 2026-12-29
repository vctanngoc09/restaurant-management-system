import { useEffect, useSyncExternalStore } from "react";
import { useMatch } from "react-router-dom";
import authService from "../services/authService";
import { AuthContext } from "./authState";
import SessionStatus from "../features/auth/components/SessionStatus";

const noRoles = [];

function restore() {
  // The session store exposes recoverable outages as a retry screen.
  return authService.restore().catch(() => {});
}

export function AuthProvider({ children }) {
  const guest = !!useMatch("/table/:qrToken");
  const session = useSyncExternalStore(authService.subscribe, authService.getSnapshot);
  const { status, token, user, renewAt } = session;

  useEffect(() => {
    if (guest) return;
    void restore();
    const onVisible = () => {
      if (document.visibilityState === "visible") void restore();
    };
    window.addEventListener("online", restore);
    window.addEventListener("pageshow", restore);
    document.addEventListener("visibilitychange", onVisible);
    return () => {
      window.removeEventListener("online", restore);
      window.removeEventListener("pageshow", restore);
      document.removeEventListener("visibilitychange", onVisible);
    };
  }, [guest]);

  // Refresh even when the only activity on the kitchen screen is STOMP.
  useEffect(() => {
    if (guest || status !== "authenticated") return;
    let disposed = false;
    let timer;
    const renew = async () => {
      if (authService.getSnapshot().token !== token) return;
      try {
        await authService.refresh();
      } catch {
        if (!disposed) timer = setTimeout(renew, 15000);
      }
    };
    timer = setTimeout(renew, Math.max(0, renewAt - Date.now()));
    return () => {
      disposed = true;
      clearTimeout(timer);
    };
  }, [guest, status, token, renewAt]);

  if (!guest && (status === "checking" || status === "unavailable")) {
    return <SessionStatus unavailable={status === "unavailable"} onRetry={restore} />;
  }

  const value = {
    user: guest ? null : user,
    token: guest ? null : token,
    sessionKey: session.key,
    roles: !guest && user ? user.roles : noRoles,
    isAuthenticated: !guest && status === "authenticated",
    sessionMessage: session.message,
    login: authService.login,
    logout: authService.logout,
    clearRevokedSession: authService.revoked,
    updateCurrentUser: authService.updateCurrentUser,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
