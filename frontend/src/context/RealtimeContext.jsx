import {
  createContext,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";

import { Client } from "@stomp/stompjs";

import useAuth from "../hooks/useAuth";

import AuthStorage from "../services/AuthStorage";

import { ROLES } from "../constants/roles";

import { REALTIME_TOPICS } from "../constants/realtime";

export const RealtimeContext = createContext(null);

// ==================================================
// WEBSOCKET URL
// ==================================================

function resolveWebSocketUrl() {
  const explicitUrl = import.meta.env.VITE_WS_URL?.trim();

  if (explicitUrl) {
    return explicitUrl;
  }

  const apiBaseUrl = import.meta.env.VITE_API_BASE_URL?.trim();

  if (!apiBaseUrl) {
    return "ws://localhost:8080/ws";
  }

  try {
    const url = new URL(apiBaseUrl);

    url.protocol = url.protocol === "https:" ? "wss:" : "ws:";

    // Dù API URL có /api hay không
    // WebSocket backend vẫn là /ws.
    url.pathname = "/ws";

    url.search = "";

    url.hash = "";

    return url.toString().replace(/\/$/, "");
  } catch {
    return "ws://localhost:8080/ws";
  }
}

// ==================================================
// TOPICS BY ROLE
// ==================================================

function getTopicsForRoles(roles = []) {
  const topics = new Set();

  // ==================================================
  // ADMIN
  // ==================================================

  if (roles.includes(ROLES.ADMIN)) {
    topics.add(REALTIME_TOPICS.ADMIN);
  }

  // ==================================================
  // CHEF
  // ==================================================

  if (roles.includes(ROLES.CHEF)) {
    topics.add(REALTIME_TOPICS.KITCHEN);
  }

  // ==================================================
  // WAITER
  // ==================================================

  if (roles.includes(ROLES.WAITER)) {
    topics.add(REALTIME_TOPICS.WAITER);

    topics.add(REALTIME_TOPICS.TABLES);

    topics.add(REALTIME_TOPICS.MENU);
  }

  // ==================================================
  // CASHIER
  // ==================================================

  if (roles.includes(ROLES.CASHIER)) {
    topics.add(REALTIME_TOPICS.CASHIER);

    topics.add(REALTIME_TOPICS.TABLES);

    topics.add(REALTIME_TOPICS.MENU);
  }

  return Array.from(topics);
}

// ==================================================
// PROVIDER
// ==================================================

export function RealtimeProvider({ children }) {
  const { isAuthenticated, roles } = useAuth();

  const [connected, setConnected] = useState(false);

  // ==================================================
  // ONE STOMP CLIENT
  // ==================================================

  const clientRef = useRef(null);

  // ==================================================
  // LOCAL SUBSCRIBERS
  //
  // topic -> Set(callback)
  // ==================================================

  const listenersRef = useRef(new Map());

  // ==================================================
  // DEDUPE
  // ==================================================

  const processedEventsRef = useRef(new Set());

  // ==================================================
  // LOCAL SUBSCRIBE
  // ==================================================

  const subscribe = useCallback((topic, listener) => {
    if (!topic || typeof listener !== "function") {
      return () => {};
    }

    let listeners = listenersRef.current.get(topic);

    if (!listeners) {
      listeners = new Set();

      listenersRef.current.set(topic, listeners);
    }

    listeners.add(listener);

    return () => {
      listeners.delete(listener);

      if (listeners.size === 0) {
        listenersRef.current.delete(topic);
      }
    };
  }, []);

  // ==================================================
  // EMIT TO REACT FEATURES
  // ==================================================

  const emit = useCallback((topic, event) => {
    const listeners = listenersRef.current.get(topic);

    if (!listeners) {
      return;
    }

    listeners.forEach((listener) => {
      try {
        listener(event);
      } catch (error) {
        console.error("REALTIME LISTENER ERROR:", error);
      }
    });
  }, []);

  // ==================================================
  // STOMP CONNECTION
  // ==================================================

  useEffect(() => {
    if (!isAuthenticated) {
      setConnected(false);

      return undefined;
    }

    const token = AuthStorage.getToken();

    if (!token) {
      setConnected(false);

      return undefined;
    }

    const topics = getTopicsForRoles(roles);

    if (topics.length === 0) {
      return undefined;
    }

    let disposed = false;

    const client = new Client({
      brokerURL: resolveWebSocketUrl(),

      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },

      reconnectDelay: 3000,

      heartbeatIncoming: 10000,

      heartbeatOutgoing: 10000,
    });

    clientRef.current = client;

    // ==================================================
    // DEBUG
    // ==================================================

    client.debug = (message) => {
      if (import.meta.env.DEV) {
        console.debug("[STOMP]", message);
      }
    };

    // ==================================================
    // CONNECTED
    // ==================================================

    client.onConnect = () => {
      if (disposed) {
        return;
      }

      console.log("✅ STOMP CONNECTED", topics);

      setConnected(true);

      topics.forEach((topic) => {
        client.subscribe(topic, (frame) => {
          let event;

          try {
            event = JSON.parse(frame.body);
          } catch (error) {
            console.error("INVALID REALTIME MESSAGE:", frame.body, error);

            return;
          }

          // ==========================================
          // DEDUPE
          //
          // cùng event + cùng topic
          // chỉ xử lý một lần.
          // ==========================================

          if (event?.eventId) {
            const dedupeKey = `${topic}:${event.eventId}`;

            if (processedEventsRef.current.has(dedupeKey)) {
              return;
            }

            processedEventsRef.current.add(dedupeKey);

            // tránh Set tăng mãi
            if (processedEventsRef.current.size > 500) {
              processedEventsRef.current.clear();
            }
          }

          if (import.meta.env.DEV) {
            console.log("🔥 REALTIME", topic, event);
          }

          emit(topic, event);
        });
      });
    };

    // ==================================================
    // STOMP ERROR
    // ==================================================

    client.onStompError = (frame) => {
      console.error("❌ STOMP ERROR:", frame.headers?.message, frame.body);

      setConnected(false);
    };

    // ==================================================
    // WS ERROR
    // ==================================================

    client.onWebSocketError = (error) => {
      console.error("❌ WEBSOCKET ERROR:", error);
    };

    // ==================================================
    // CLOSED
    // ==================================================

    client.onWebSocketClose = () => {
      if (!disposed) {
        setConnected(false);
      }
    };

    client.activate();

    // ==================================================
    // CLEANUP
    //
    // logout / role change / app unmount
    // ==================================================

    return () => {
      disposed = true;

      setConnected(false);

      clientRef.current = null;

      void client.deactivate();
    };
  }, [isAuthenticated, roles, emit]);

  const value = useMemo(
    () => ({
      connected,
      subscribe,
    }),
    [connected, subscribe],
  );

  return (
    <RealtimeContext.Provider value={value}>
      {children}
    </RealtimeContext.Provider>
  );
}
