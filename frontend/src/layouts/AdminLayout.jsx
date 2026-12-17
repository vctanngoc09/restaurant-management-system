import { Outlet, useLocation } from "react-router-dom";

import AdminSidebar from "../features/admin/components/common/AdminSidebar/AdminSidebar";

import styles from "./AdminLayout.module.css";

function AdminLayout() {
  const { pathname } = useLocation();

  return (
    <div className={styles.adminLayout} data-admin-layout>
      <AdminSidebar />

      <main key={pathname} className={styles.adminContent}>
        <Outlet />
      </main>
    </div>
  );
}

export default AdminLayout;
