// The refresh cookie belongs to the browser. Only a non-secret coordination
// marker is persisted. Credentials and employee data live in memory.
export const SESSION_MARKER = "resto.auth.session";
const SIGNED_OUT = "signed-out";
const PENDING_LOGOUT = "pending-logout";
const anonymous = { status: "anonymous", token: null, user: null, key: null };
const expiredMessage = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";

// Local HTTP on a restaurant LAN may not expose crypto.randomUUID.
function newId() {
  return crypto.getRandomValues(new Uint32Array(4)).join("-");
}

export function createAuthSession({ client, storage, channel, locks }) {
  let state = { ...anonymous, status: "checking" };
  let refreshing;
  let signingOut;
  const listeners = new Set();
  const marker = () => storage.getItem(SESSION_MARKER);
  const exclusive = (task) => locks ? locks.request(SESSION_MARKER, task) : task();

  function setState(next) {
    state = next;
    listeners.forEach((notify) => notify());
  }

  function clear(message = "") {
    storage.setItem(SESSION_MARKER, SIGNED_OUT);
    setState({ ...anonymous, message });
    channel?.postMessage({ type: "logout", message });
  }

  function accept(data, key) {
    const expiresAt = Date.parse(data?.expiryTime);
    if (!data?.token || !data.user?.id || !Array.isArray(data.user.roles) ||
        !Number.isFinite(expiresAt) || expiresAt <= Date.now()) {
      throw new Error("Dữ liệu phiên đăng nhập không hợp lệ. Vui lòng kiểm tra giờ trên thiết bị.");
    }
    // The backend caps the final access token at the fixed end of the session.
    // Refreshing early in that window would keep rotating the same short lifetime.
    const finalToken = expiresAt >= Date.parse(data.refreshTokenExpiryTime);
    const renewAt = finalToken ? expiresAt : expiresAt - Math.min(30000, (expiresAt - Date.now()) / 2);
    const revision = newId();
    storage.setItem(SESSION_MARKER, key + "/" + revision);
    const next = {
      status: "authenticated", key, revision, token: data.token, user: data.user, expiresAt, renewAt,
    };
    setState(next);
    channel?.postMessage({ type: "session", session: next });
    return next;
  }

  function syncMarker() {
    const current = marker();
    if (current === SIGNED_OUT || current === PENDING_LOGOUT) {
      if (state.status !== "anonymous") setState(anonymous);
    } else if (state.key && state.key !== current?.split("/")[0]) {
      // Another account signed in. Never replay this tab's orders as that account.
      setState(anonymous);
    }
  }

  if (channel) {
    channel.onmessage = ({ data }) => {
      if (data.type === "logout" && marker() === SIGNED_OUT) {
        setState({ ...anonymous, message: data.message });
      }
      const next = data.session;
      if (data.type === "session" && marker() === next.key + "/" + next.revision &&
          next.expiresAt > Date.now()) {
        setState(next);
      }
    };
  }

  async function login({ username, password, rememberMe = false }) {
    return exclusive(async () => {
      const { data } = await client.post("/api/auth/login", { username, password, rememberMe });
      const next = accept(data.data, newId());
      return { user: next.user, message: data.message };
    });
  }

  function refresh() {
    if (refreshing) return refreshing;
    const before = state;
    refreshing = exclusive(async () => {
      syncMarker();
      if (state.status === "anonymous" || state.token !== before.token) return state;
      const previous = marker();
      const key = previous?.split("/")[0] || newId();
      try {
        const { data } = await client.post("/api/auth/refresh-token");
        if (marker() !== previous && marker()?.split("/")[0] !== key) return state;
        return accept(data.data, key);
      } catch (error) {
        if (marker() !== previous) return state;
        if (error.response?.status === 401) {
          clear(previous || before.user ? expiredMessage : "");
          return state;
        }
        // Network and server errors do not prove that a session has ended.
        if (!state.token || state.expiresAt <= Date.now()) {
          setState({ ...state, status: "unavailable" });
        }
        throw error;
      }
    }).finally(() => { refreshing = null; });
    return refreshing;
  }

  function logout() {
    if (signingOut) return signingOut;
    const token = state.token;
    // Block automatic cookie restoration even if logout is interrupted offline.
    storage.setItem(SESSION_MARKER, PENDING_LOGOUT);
    setState(anonymous);
    signingOut = exclusive(async () => {
      if (marker() !== PENDING_LOGOUT) return;
      try {
        const headers = token ? { Authorization: "Bearer " + token } : {};
        await client.post("/api/auth/logout", null, { headers });
      } catch (error) {
        if (![401, 404].includes(error.response?.status)) throw error;
      }
      if (marker() === PENDING_LOGOUT) clear();
    }).finally(() => { signingOut = null; });
    return signingOut;
  }

  async function restore() {
    syncMarker();
    if (marker() === PENDING_LOGOUT) return logout();
    if (state.status === "anonymous") return;
    if (state.status === "unavailable") setState({ ...state, status: "checking" });
    if (!state.token || state.renewAt <= Date.now()) await refresh();
  }

  function updateCurrentUser(user) {
    if (!state.user || user.id !== state.user.id) return;
    setState({ ...state, user });
    channel?.postMessage({ type: "session", session: state });
  }

  return {
    subscribe(notify) {
      listeners.add(notify);
      return () => listeners.delete(notify);
    },
    getSnapshot: () => state,
    login, logout, restore, refresh, updateCurrentUser, syncMarker,
    invalidate: () => clear(expiredMessage),
    revoked: () => clear(),
  };
}
