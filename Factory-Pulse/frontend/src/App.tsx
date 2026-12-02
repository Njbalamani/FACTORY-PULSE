import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import type { ReactElement } from 'react';
import { useAuth } from './auth';
import Layout from './components/Layout';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import WorkOrders from './pages/WorkOrders';
import Machines from './pages/Machines';
import Maintenance from './pages/Maintenance';
import Quality from './pages/Quality';
import Inventory from './pages/Inventory';
import Employees from './pages/Employees';
import Analytics from './pages/Analytics';
import Notifications from './pages/Notifications';
import Audit from './pages/Audit';
import Profile from './pages/Profile';

function Protected({ children, permission }: { children: ReactElement; permission?: string }) {
  const { token, user, can } = useAuth();
  const location = useLocation();
  if (!token || !user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  if (permission && !can(permission)) {
    return (
      <Layout>
        <div className="empty-state">
          <h2>Access denied</h2>
          <p>Your role does not include this permission.</p>
        </div>
      </Layout>
    );
  }
  return children;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route
        path="/"
        element={
          <Protected>
            <Layout>
              <Dashboard />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/work-orders"
        element={
          <Protected permission="WORK_ORDER_READ">
            <Layout>
              <WorkOrders />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/machines"
        element={
          <Protected permission="MACHINE_READ">
            <Layout>
              <Machines />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/maintenance"
        element={
          <Protected permission="MAINTENANCE_READ">
            <Layout>
              <Maintenance />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/quality"
        element={
          <Protected permission="QUALITY_READ">
            <Layout>
              <Quality />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/inventory"
        element={
          <Protected permission="INVENTORY_READ">
            <Layout>
              <Inventory />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/employees"
        element={
          <Protected permission="EMPLOYEE_READ">
            <Layout>
              <Employees />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/analytics"
        element={
          <Protected permission="ANALYTICS_READ">
            <Layout>
              <Analytics />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/notifications"
        element={
          <Protected permission="NOTIFICATION_READ">
            <Layout>
              <Notifications />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/audit"
        element={
          <Protected permission="AUDIT_READ">
            <Layout>
              <Audit />
            </Layout>
          </Protected>
        }
      />
      <Route
        path="/profile"
        element={
          <Protected>
            <Layout>
              <Profile />
            </Layout>
          </Protected>
        }
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
