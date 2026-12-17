import { useEffect, useState } from "react";
import { toast } from "react-toastify";
import productService from "../services/productService";
import staffService from "../services/staffService";

function usePagedOptions(service, message) {
  const [options, setOptions] = useState([]);
  useEffect(() => {
    let active = true;
    async function load() {
      const rows = [];
      for (let page = 0; active; page += 1) {
        const { data } = await service.getAll({ page, size: 50 });
        if (!active) return;
        rows.push(...data.content);
        if (page + 1 >= (data.totalPages || 1) || !data.content.length) break;
      }
      if (active) setOptions(rows);
    }
    load().catch(() => {
      if (active) toast.error(message);
    });
    return () => { active = false; };
  }, [service, message]);
  return options;
}

export function useStaffOptions() {
  return usePagedOptions(staffService, "Không thể tải danh sách nhân viên.");
}

export function useProductOptions() {
  return usePagedOptions(productService, "Không thể tải danh sách món.");
}
