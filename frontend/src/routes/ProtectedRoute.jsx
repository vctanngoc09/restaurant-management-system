import { Navigate, Outlet } from "react-router-dom";

import useAuth from "../hooks/useAuth";

function ProtectedRoute() {
  const { isAuthenticated, sessionKey } = useAuth();

  return isAuthenticated ? <Outlet key={sessionKey} /> : <Navigate to="/login" replace />;
}

export default ProtectedRoute;
