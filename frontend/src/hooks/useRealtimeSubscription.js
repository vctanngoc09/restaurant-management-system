import { useEffect, useRef } from "react";

import useRealtime from "./useRealtime";

function useRealtimeSubscription(topic, handler, enabled = true) {
  const { subscribe } = useRealtime();

  const handlerRef = useRef(handler);

  useEffect(() => {
    handlerRef.current = handler;
  }, [handler]);

  useEffect(() => {
    if (!enabled || !topic) {
      return undefined;
    }

    return subscribe(topic, (event) => {
      handlerRef.current?.(event);
    });
  }, [topic, enabled, subscribe]);
}

export default useRealtimeSubscription;
