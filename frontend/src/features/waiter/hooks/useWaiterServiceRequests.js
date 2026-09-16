import { useCallback, useEffect, useState } from "react";

import { toast } from "react-toastify";

import useRealtimeSubscription from "../../../hooks/useRealtimeSubscription";

import { REALTIME_EVENTS, REALTIME_TOPICS } from "../../../constants/realtime";

import waiterServiceRequestService from "../services/waiterServiceRequestService";

// ==================================================
// NOTIFICATION SOUND
// ==================================================

function playNotificationSound() {
  try {
    const AudioContextClass = window.AudioContext || window.webkitAudioContext;

    if (!AudioContextClass) {
      return;
    }

    const context = new AudioContextClass();

    const oscillator = context.createOscillator();

    const gain = context.createGain();

    oscillator.connect(gain);

    gain.connect(context.destination);

    const now = context.currentTime;

    oscillator.type = "sine";

    oscillator.frequency.setValueAtTime(880, now);

    oscillator.frequency.setValueAtTime(1175, now + 0.13);

    gain.gain.setValueAtTime(0.0001, now);

    gain.gain.exponentialRampToValueAtTime(0.18, now + 0.02);

    gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.35);

    oscillator.start(now);

    oscillator.stop(now + 0.36);

    oscillator.onended = () => {
      void context.close();
    };
  } catch (error) {
    console.debug("NOTIFICATION SOUND BLOCKED:", error);
  }
}

// ==================================================
// HOOK
//
// enabled:
// - true  -> load + realtime
// - false -> không gọi API waiter
//
// soundEnabled:
// - điều khiển bởi nút loa trên Header
// ==================================================

function useWaiterServiceRequests({
  enabled = true,
  soundEnabled = true,
} = {}) {
  const [requests, setRequests] = useState([]);

  const [loading, setLoading] = useState(enabled);

  const [resolvingId, setResolvingId] = useState(null);

  // ==================================================
  // LOAD
  // ==================================================

  const loadRequests = useCallback(
    async (silent = false) => {
      if (!enabled) {
        setRequests([]);

        setLoading(false);

        return [];
      }

      try {
        if (!silent) {
          setLoading(true);
        }

        const response = await waiterServiceRequestService.getPending();

        const list = Array.isArray(response?.data) ? response.data : [];

        setRequests(list);

        return list;
      } catch (error) {
        console.error("LOAD SERVICE REQUESTS ERROR:", error);

        if (!silent) {
          toast.error(
            error.response?.data?.message || "Không thể tải yêu cầu từ khách.",
          );
        }

        return [];
      } finally {
        if (!silent) {
          setLoading(false);
        }
      }
    },
    [enabled],
  );

  // ==================================================
  // INITIAL / ROLE CHANGE
  // ==================================================

  useEffect(() => {
    if (!enabled) {
      setRequests([]);

      setLoading(false);

      return;
    }

    void loadRequests();
  }, [enabled, loadRequests]);

  // ==================================================
  // REALTIME
  //
  // Không còn toast.info nổi trên màn hình.
  //
  // Khi khách gọi:
  // - phát âm thanh nếu bật
  // - reload request
  // - Header badge tự tăng
  // ==================================================

  useRealtimeSubscription(
    REALTIME_TOPICS.WAITER,

    (event) => {
      if (!enabled) {
        return;
      }

      // ==============================================
      // CREATED
      // ==============================================

      if (event?.type === REALTIME_EVENTS.SERVICE_REQUEST_CREATED) {
        if (soundEnabled) {
          playNotificationSound();
        }

        void loadRequests(true);

        return;
      }

      // ==============================================
      // RESOLVED BY ANOTHER WAITER
      // ==============================================

      if (event?.type === REALTIME_EVENTS.SERVICE_REQUEST_RESOLVED) {
        void loadRequests(true);
      }
    },
  );

  // ==================================================
  // RESOLVE
  // ==================================================

  const resolveRequest = async (requestId) => {
    if (!enabled || !requestId || resolvingId) {
      return null;
    }

    try {
      setResolvingId(requestId);

      const response = await waiterServiceRequestService.resolve(requestId);

      const resolvedRequest = response?.data;

      if (!resolvedRequest) {
        throw new Error("Backend không trả về yêu cầu đã xử lý.");
      }

      setRequests((current) =>
        current.filter((request) => String(request.id) !== String(requestId)),
      );

      toast.success(response?.message || "Đã nhận yêu cầu của khách.");

      return resolvedRequest;
    } catch (error) {
      console.error("RESOLVE SERVICE REQUEST ERROR:", error);

      toast.error(
        error.response?.data?.message ||
          error.message ||
          "Không thể nhận yêu cầu.",
      );

      return null;
    } finally {
      setResolvingId(null);
    }
  };

  return {
    requests,

    loading,

    resolvingId,

    reload: loadRequests,

    resolveRequest,
  };
}

export default useWaiterServiceRequests;