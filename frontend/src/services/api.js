import axios from "axios";
import authService from "./authService";
import { installAuthInterceptors } from "./authInterceptors";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15000,
});

installAuthInterceptors(api, authService);

export default api;
