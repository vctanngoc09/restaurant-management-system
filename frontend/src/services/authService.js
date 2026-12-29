import axios from "axios";
import { ROLES } from "../constants/roles";
import { createAuthSession, SESSION_MARKER } from "./authSession";

// Discard credentials left by the previous frontend. Never restore a user from storage.
for (const storage of [localStorage, sessionStorage]) {
  storage.removeItem("token");
  storage.removeItem("user");
}

// Separate client prevents a failed login/refresh/logout from recursively refreshing.
const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15000,
  withCredentials: true,
  headers: { "X-Requested-With": "XMLHttpRequest" },
});

const channel = typeof BroadcastChannel === "function"
  ? new BroadcastChannel(SESSION_MARKER)
  : null;

const authService = createAuthSession({
  client, storage: localStorage, channel, locks: navigator.locks,
});

function handleStorage(event) {
  if (event.key === SESSION_MARKER) authService.syncMarker();
}

window.addEventListener("storage", handleStorage);
if (import.meta.hot) {
  import.meta.hot.dispose(() => {
    window.removeEventListener("storage", handleStorage);
    channel?.close();
  });
}

authService.getHomeRedirectPath = (roles = []) => {
  if (roles.includes(ROLES.ADMIN)) return "/admin";
  if (roles.includes(ROLES.CASHIER)) return "/cashier";
  if (roles.includes(ROLES.CHEF)) return "/chef";
  if (roles.includes(ROLES.WAITER)) return "/waiter";
  return "/login";
};

export default authService;
