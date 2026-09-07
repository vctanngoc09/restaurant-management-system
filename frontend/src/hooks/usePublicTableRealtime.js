import { useEffect, useRef, useState } from "react";

import { Client } from "@stomp/stompjs";

// ==================================================
// WS URL
// ==================================================

function resolveWebSocketUrl() {
  const explicit = import.meta.env.VITE_WS_URL?.trim();

  if (explicit) {
    return explicit;
  }

  const apiBaseUrl = import.meta.env.VITE_API_BASE_URL?.trim();

  if (!apiBaseUrl) {
    return "ws://localhost:8080/ws";
  }

  try {
    const url = new URL(apiBaseUrl);

    url.protocol = url.protocol === "https:" ? "wss:" : "ws:";

    url.pathname = "/ws";

    url.search = "";

    url.hash = "";

    return url.toString().replace(/\/$/, "");
  } catch {
    return "ws://localhost:8080/ws";
  }
}

// ==================================================
// PUBLIC REALTIME
// ==================================================

function usePublicTableRealtime({
  qrToken,

  onTableEvent,

  onMenuEvent,

  enabled = true,
}) {
  const [connected, setConnected] = useState(false);

  const tableHandlerRef = useRef(onTableEvent);

  const menuHandlerRef = useRef(onMenuEvent);

  useEffect(() => {
    tableHandlerRef.current = onTableEvent;
  }, [onTableEvent]);

  useEffect(() => {
    menuHandlerRef.current = onMenuEvent;
  }, [onMenuEvent]);

  useEffect(() => {
    if (!enabled || !qrToken) {
      setConnected(false);

      return undefined;
    }

    let disposed = false;

    const tableTopic = `/topic/public/tables/${qrToken}`;

    const menuTopic = "/topic/public/menu";

    // ==================================================
    // IMPORTANT
    //
    // Không Authorization.
    // Đây là Guest STOMP client.
    // ==================================================

    const client = new Client({
      brokerURL: resolveWebSocketUrl(),

      reconnectDelay: 3000,

      heartbeatIncoming: 10000,

      heartbeatOutgoing: 10000,
    });

    client.debug = (message) => {
      if (import.meta.env.DEV) {
        console.debug("[PUBLIC STOMP]", message);
      }
    };

    client.onConnect = () => {
      if (disposed) {
        return;
      }

      setConnected(true);

      console.log("✅ PUBLIC STOMP CONNECTED", tableTopic);

      // ==============================================
      // TABLE
      // ==============================================

      client.subscribe(tableTopic, (frame) => {
        try {
          const event = JSON.parse(frame.body);

          if (import.meta.env.DEV) {
            console.log("🔥 PUBLIC TABLE REALTIME", event);
          }

          tableHandlerRef.current?.(event);
        } catch (error) {
          console.error("INVALID PUBLIC TABLE EVENT:", error);
        }
      });

      // ==============================================
      // MENU
      // ==============================================

      client.subscribe(menuTopic, (frame) => {
        try {
          const event = JSON.parse(frame.body);

          if (import.meta.env.DEV) {
            console.log("🔥 PUBLIC MENU REALTIME", event);
          }

          menuHandlerRef.current?.(event);
        } catch (error) {
          console.error("INVALID PUBLIC MENU EVENT:", error);
        }
      });
    };

    client.onStompError = (frame) => {
      console.error(
        "❌ PUBLIC STOMP ERROR:",
        frame.headers?.message,
        frame.body,
      );

      setConnected(false);
    };

    client.onWebSocketError = (error) => {
      console.error("❌ PUBLIC WEBSOCKET ERROR:", error);
    };

    client.onWebSocketClose = () => {
      if (!disposed) {
        setConnected(false);
      }
    };

    client.activate();

    return () => {
      disposed = true;

      setConnected(false);

      void client.deactivate();
    };
  }, [qrToken, enabled]);

  return {
    connected,
  };
}

export default usePublicTableRealtime;
