import { useContext } from "react";
import { AuthContext } from "../context/authState";

function useAuth() {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error("useAuth phải được sử dụng bên trong AuthProvider");
  }

  return context;
}

export default useAuth;
