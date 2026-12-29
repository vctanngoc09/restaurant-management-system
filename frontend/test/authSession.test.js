import test from "node:test";
import assert from "node:assert/strict";
import axios from "axios";
import { createAuthSession, SESSION_MARKER } from "../src/services/authSession.js";
import { installAuthInterceptors } from "../src/services/authInterceptors.js";

const user = { id: 2, username: "waiter", roles: ["ROLE_WAITER"] };
const credentials = { username: user.username, password: "test", rememberMe: true };

function issued(token, account = user) {
  const expiryTime = new Date(Date.now() + 900000).toISOString();
  return { data: { data: { user: account, token, expiryTime } } };
}

function failure(status, config) {
  return Object.assign(new Error("API error"), { response: { status }, config });
}

function fixture(post, adapter, channel) {
  const values = new Map();
  const storage = { getItem: (k) => values.get(k), setItem: (k, v) => values.set(k, v) };
  const session = createAuthSession({ client: { post }, storage, channel });
  const api = axios.create({ adapter });
  installAuthInterceptors(api, session);
  return { session, api, storage };
}

test("login passes rememberMe and only stores a non-secret marker", async () => {
  const { session, storage } = fixture(async (url, body) => {
    assert.equal(url, "/api/auth/login");
    assert.deepEqual(body, credentials);
    return issued("secret-token");
  });
  await session.login(credentials);
  assert.equal(session.getSnapshot().token, "secret-token");
  assert.doesNotMatch(storage.getItem(SESSION_MARKER), /secret-token|waiter/);
  assert.equal(storage.getItem("token"), undefined);
  assert.equal(storage.getItem("user"), undefined);
});

test("two bootstrap calls share one refresh, a server outage allows retry", async () => {
  let calls = 0;
  const { session } = fixture(async () => {
    if (++calls === 1) throw failure(503);
    return issued("new");
  });
  await Promise.allSettled([session.restore(), session.restore()]);
  assert.equal(calls, 1);
  assert.equal(session.getSnapshot().status, "unavailable");
  await session.restore();
  assert.equal(session.getSnapshot().token, "new");
});

test("concurrent and late 401s reuse one rotation and retry the original body once", async () => {
  let rotations = 0;
  const { session, api } = fixture(async (url) => {
    if (url.endsWith("/login")) return issued("old");
    rotations++;
    return issued("new");
  }, async (config) => {
    if (config.headers.Authorization === "Bearer old") {
      if (config.url.endsWith("/3")) await new Promise((resolve) => setTimeout(resolve, 10));
      throw failure(401, config);
    }
    assert.equal(config.headers.Authorization, "Bearer new");
    assert.equal(config.data, '{"quantity":2}');
    return { status: 200, config };
  });
  await session.login(credentials);
  await Promise.all([1, 2, 3].map((id) => api.post("/api/orders/" + id, { quantity: 2 })));
  assert.equal(rotations, 1);
});

test("a second 401 ends the session without another retry", async () => {
  let requests = 0;
  const { session, api } = fixture(async (url) => issued(url), async (config) => {
    requests++;
    throw failure(401, config);
  });
  await session.login(credentials);
  await assert.rejects(api.get("/api/orders"));
  assert.equal(requests, 2);
  assert.equal(session.getSnapshot().status, "anonymous");
});

test("403 and public QR errors never trigger refresh or sign out staff", async () => {
  let calls = 0;
  const { session, api } = fixture(async () => { calls++; return issued("current"); }, async (config) => {
    if (config.url.startsWith("/api/public/")) {
      assert.equal(config.headers.Authorization, undefined);
      throw failure(401, config);
    }
    throw failure(403, config);
  });
  await session.login(credentials);
  await assert.rejects(api.get("/api/public/tables/qr"), (error) => error.response?.status === 401);
  await assert.rejects(api.get("/api/admin/staff"), (error) => error.response?.status === 403);
  assert.equal(calls, 1);
  assert.equal(session.getSnapshot().token, "current");
});

test("a revoked cookie expires the session without retrying on reload", async () => {
  let calls = 0;
  const { session } = fixture(async (url) => {
    if (url.endsWith("/login")) return issued("current");
    calls++;
    throw failure(401);
  });
  await session.login(credentials);
  await session.refresh();
  await session.restore();
  assert.equal(calls, 1);
  assert.equal(session.getSnapshot().user, null);
  assert.match(session.getSnapshot().message, /hết hạn/);
});

test("late refresh cannot restore credentials after logout", async () => {
  const pending = Promise.withResolvers();
  const { session } = fixture(async (url, body, config) => {
    if (url.endsWith("/login")) return issued("old");
    if (url.endsWith("/logout")) {
      assert.equal(config.headers.Authorization, "Bearer old");
      return {};
    }
    return pending.promise;
  });
  await session.login(credentials);
  const rotation = session.refresh();
  await session.logout();
  pending.resolve(issued("late"));
  await rotation;
  assert.equal(session.getSnapshot().token, null);
});

test("offline logout clears local access and retries revocation before restoring", async () => {
  let attempts = 0;
  const { session } = fixture(async (url) => {
    if (url.endsWith("/login")) return issued("login");
    assert.equal(url, "/api/auth/logout");
    if (++attempts === 1) throw new Error("offline");
  });
  await session.login(credentials);
  await assert.rejects(session.logout());
  assert.equal(session.getSnapshot().token, null);
  await session.restore();
  assert.equal(attempts, 2);
  assert.equal(session.getSnapshot().status, "anonymous");
});

test("the final access token does not cause continuous refresh just before session expiry", async () => {
  const response = issued("last");
  const deadline = new Date(Date.now() + 20000).toISOString();
  response.data.data.expiryTime = deadline;
  response.data.data.refreshTokenExpiryTime = deadline;
  let calls = 0;
  const { session } = fixture(async () => { calls++; return response; });
  await session.login(credentials);
  await session.restore();
  assert.equal(calls, 1);
  assert.equal(session.getSnapshot().renewAt, Date.parse(deadline));
});

test("a delayed request is never replayed as a different employee", async () => {
  const { session, api } = fixture(async (url, body) => issued(body.username), async (config) => {
    await session.login({ ...credentials, username: "another" });
    throw failure(401, config);
  });
  await session.login(credentials);
  await assert.rejects(api.post("/api/orders", {}));
  assert.equal(session.getSnapshot().token, "another");
});
