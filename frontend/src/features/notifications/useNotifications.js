import { useCallback, useEffect, useRef, useState } from "react";
import { toast } from "react-toastify";
import { REALTIME_TOPICS, REALTIME_EVENTS } from "../../constants/realtime";
import useRealtime from "../../hooks/useRealtime";
import api from "../../services/api";
import { changesInbox, mergePage } from "./notificationRules";
import { playNotificationSound } from "./playNotificationSound";

const URL = "/api/notifications";
const empty = { items: [], unreadCount: 0, hasMore: false };

export default function useNotifications(open, sound, kitchenScreen) {
  const { subscribe, connected } = useRealtime();
  const [inbox, setInbox] = useState(empty);
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState(false);
  const request = useRef(null);
  const awaiting = useRef(new Set());
  const audio = useRef({ sound, kitchenScreen });
  useEffect(() => { audio.current = { sound, kitchenScreen }; }, [sound, kitchenScreen]);

  const refresh = useCallback(async (before) => {
    request.current?.abort();
    request.current = new AbortController();
    const { signal } = request.current;
    // Events received during this request need the next snapshot, not this one.
    const liveIds = before ? new Set() : new Set(awaiting.current);
    setBusy(true);
    try {
      const { data } = await api.get(URL, { params: { before }, signal });
      if (signal.aborted) return;
      const page = data.data;
      if (!before) {
        // Only ring for a live event that actually belongs to this account.
        const ring = page.items.some(item => liveIds.has(item.eventId) && !item.readAt &&
          !(audio.current.kitchenScreen && item.type === REALTIME_EVENTS.KITCHEN_TICKET_CREATED));
        liveIds.forEach(id => awaiting.current.delete(id));
        if (ring && audio.current.sound) playNotificationSound();
      }
      setInbox(prev => mergePage(prev, page, Boolean(before)));
      setError(false);
    } catch {
      if (!signal.aborted) setError(true);
    } finally {
      if (!signal.aborted) setBusy(false);
    }
  }, []);

  useEffect(() => {
    let timer;
    const seen = new Set();
    const onEvent = event => {
      if (!changesInbox(event)) return;
      if (event.eventId) {
        if (seen.has(event.eventId)) return;
        seen.add(event.eventId);
        if (seen.size > 500) seen.delete(seen.values().next().value);
        awaiting.current.add(event.eventId);
        if (awaiting.current.size > 500) awaiting.current.delete(awaiting.current.values().next().value);
      }
      if (!timer) timer = setTimeout(() => {
        timer = null;
        void refresh();
      }, 120);
    };
    const cleanup = Object.values(REALTIME_TOPICS).map(topic => subscribe(topic, onEvent));
    const onFocus = () => { if (!document.hidden) void refresh(); };
    document.addEventListener("visibilitychange", onFocus);
    window.addEventListener("online", onFocus);
    return () => {
      request.current?.abort();
      clearTimeout(timer);
      cleanup.forEach(unsubscribe => unsubscribe());
      document.removeEventListener("visibilitychange", onFocus);
      window.removeEventListener("online", onFocus);
    };
  }, [subscribe, refresh]);

  useEffect(() => {
    // Also recover missed events after reconnect, token renewal or opening the bell.
    const timer = setTimeout(() => void refresh(), 0);
    return () => clearTimeout(timer);
  }, [connected, open, refresh]);

  async function markRead(item) {
    if (item?.readAt || !inbox.unreadCount) return;
    const through = inbox.items[0]?.id;
    if (!through) return;
    try {
      if (item) await api.patch(`${URL}/${item.id}/read`);
      else await api.patch(`${URL}/read-all`, null, { params: { through } });
      const now = new Date().toISOString();
      setInbox(prev => ({
        ...prev,
        items: prev.items.map(row => (item ? row.id === item.id : row.id <= through)
          ? { ...row, readAt: row.readAt || now } : row),
      }));
      await refresh();
    } catch {
      toast.error("Không thể đánh dấu đã đọc. Vui lòng thử lại.");
    }
  }

  return { ...inbox, busy, error, refresh, markRead };
}
