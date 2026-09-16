import { useCallback, useEffect, useState } from "react";

import { toast } from "react-toastify";

import publicTableService from "../services/publicTableService";

// ==================================================
// NORMALIZE REALTIME PAYLOAD
// ==================================================

function normalizeRealtimeRequest(data) {
  if (!data) {
    return null;
  }

  return {
    id: data.requestId,

    tableId: data.tableId,

    tableNumber: data.tableNumber,

    areaName: data.areaName,

    type: data.requestType,

    status: data.status,

    createdAt: data.createdAt,

    resolvedAt: data.resolvedAt,
  };
}

// ==================================================
// HOOK
// ==================================================

function usePublicWaiterRequest(qrToken) {
  const [pendingRequest, setPendingRequest] = useState(null);

  const [loading, setLoading] = useState(true);

  const [requesting, setRequesting] = useState(false);

  // ==================================================
  // LOAD PENDING
  // ==================================================

  const loadPendingRequest = useCallback(
    async ({ silent = false } = {}) => {
      if (!qrToken) {
        setPendingRequest(null);

        return null;
      }

      try {
        if (!silent) {
          setLoading(true);
        }

        const response =
          await publicTableService.getPendingServiceRequest(qrToken);

        const request = response?.data || null;

        setPendingRequest(request);

        return request;
      } catch (error) {
        console.error("LOAD SERVICE REQUEST ERROR:", error);

        return null;
      } finally {
        if (!silent) {
          setLoading(false);
        }
      }
    },
    [qrToken],
  );

  // ==================================================
  // SEND REQUEST
  // ==================================================

  const requestWaiter = useCallback(async () => {
    if (!qrToken) {
      toast.error("Mã QR không hợp lệ.");

      return null;
    }

    // ==============================================
    // ALREADY PENDING
    // ==============================================

    if (pendingRequest) {
      toast.info("Bạn đã gọi nhân viên. Vui lòng chờ nhân viên đến hỗ trợ.");

      return pendingRequest;
    }

    if (requesting) {
      return null;
    }

    try {
      setRequesting(true);

      const response = await publicTableService.requestOrderAssistance(qrToken);

      const request = response?.data || null;

      if (!request) {
        throw new Error("Backend không trả về yêu cầu phục vụ.");
      }

      setPendingRequest(request);

      toast.success(response?.message || "Đã gọi nhân viên phục vụ.");

      return request;
    } catch (error) {
      console.error("REQUEST WAITER ERROR:", error);

      toast.error(
        error.response?.data?.message ||
          error.message ||
          "Không thể gọi nhân viên phục vụ.",
      );

      return null;
    } finally {
      setRequesting(false);
    }
  }, [qrToken, pendingRequest, requesting]);

  // ==================================================
  // REALTIME
  // ==================================================

  const handleRealtimeEvent = useCallback((event) => {
    // ==============================================
    // CREATED
    // ==============================================

    if (event?.type === "SERVICE_REQUEST_CREATED") {
      setPendingRequest(normalizeRealtimeRequest(event.data));

      return;
    }

    // ==============================================
    // RESOLVED
    // ==============================================

    if (event?.type === "SERVICE_REQUEST_RESOLVED") {
      setPendingRequest(null);

      toast.success("Nhân viên đã nhận yêu cầu của bạn.");
    }
  }, []);

  // ==================================================
  // FIRST LOAD
  // ==================================================

  useEffect(() => {
    loadPendingRequest();
  }, [loadPendingRequest]);

  return {
    pendingRequest,

    loading,

    requesting,

    requestWaiter,

    reload: loadPendingRequest,

    handleRealtimeEvent,
  };
}

export default usePublicWaiterRequest;
