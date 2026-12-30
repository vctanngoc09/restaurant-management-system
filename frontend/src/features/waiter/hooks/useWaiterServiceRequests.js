import { useCallback, useEffect, useState } from "react";

import { toast } from "react-toastify";

import useRealtimeSubscription from "../../../hooks/useRealtimeSubscription";
import useRealtime from "../../../hooks/useRealtime";

import { REALTIME_EVENTS, REALTIME_TOPICS } from "../../../constants/realtime";

import waiterServiceRequestService from "../services/waiterServiceRequestService";

function useWaiterServiceRequests({ enabled = true } = {}) {
  const { connected } = useRealtime();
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
    const timer = setTimeout(() => void loadRequests(), 0);
    return () => clearTimeout(timer);
  }, [connected, loadRequests]);

  // ==================================================
  // The shared inbox handles audio for all roles.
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
