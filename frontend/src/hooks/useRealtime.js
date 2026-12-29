import { useContext } from "react";

import { RealtimeContext } from "../context/realtimeState";

function useRealtime() {
  const context = useContext(RealtimeContext);

  if (!context) {
    throw new Error("useRealtime phải được sử dụng bên trong RealtimeProvider");
  }

  return context;
}

export default useRealtime;
