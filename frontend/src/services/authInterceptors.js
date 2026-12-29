import { CanceledError } from "axios";

export function installAuthInterceptors(api, session) {
  api.interceptors.request.use(async (config) => {
    if (config.data instanceof FormData) config.headers.delete("Content-Type");
    // Public QR orders and external URLs must never receive employee credentials.
    if (!config.url.startsWith("/api/") || config.url.startsWith("/api/public/")) return config;

    let current = session.getSnapshot();
    const requestKey = config._sessionKey || current.key;
    if (current.token && current.expiresAt <= Date.now() && !config._retried) {
      current = await session.refresh();
    }
    if (!current.token || requestKey !== current.key) {
      throw new CanceledError("Phiên đăng nhập đã thay đổi.");
    }
    config._sessionKey = current.key;
    config.headers.set("Authorization", "Bearer " + current.token);
    return config;
  });

  api.interceptors.response.use(
    (response) => response,
    async (error) => {
      const { config, response } = error;
      if (response?.status !== 401 || !config?._sessionKey || config.signal?.aborted) throw error;

      let current = session.getSnapshot();
      if (current.key !== config._sessionKey) throw error;
      const sentCurrentToken = config.headers.get("Authorization") === "Bearer " + current.token;
      if (config._retried) {
        if (sentCurrentToken) session.invalidate();
        throw error;
      }

      // A late 401 from an old token can reuse the rotation that already completed.
      if (sentCurrentToken) current = await session.refresh();
      if (!current.token || current.key !== config._sessionKey) throw error;
      config._retried = true;
      return api.request(config);
    },
  );
}
