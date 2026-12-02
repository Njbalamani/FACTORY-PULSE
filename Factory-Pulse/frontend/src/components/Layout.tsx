import { useEffect, useState, type ReactNode } from 'react';
import { NavLink, useLocation, useNavigate } from 'react-router-dom';
import {
  Activity,
  BarChart3,
  Bell,
  Boxes,
  ClipboardList,
  Factory,
  Gauge,
  Menu,
  LogOut,
  ScrollText,
  ShieldCheck,
  UserCircle,
  Users,
  Wrench,
  X
} from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { api } from '../api';
import { useAuth } from '../auth';

interface NavItem {
  to: string;
  label: string;
  permission: string;
  icon: LucideIcon;
}

const navigation: NavItem[] = [
  { to: '/', label: 'Dashboard', permission: 'ANALYTICS_READ', icon: Gauge },
  { to: '/work-orders', label: 'Work Orders', permission: 'WORK_ORDER_READ', icon: ClipboardList },
  { to: '/machines', label: 'Machines', permission: 'MACHINE_READ', icon: Factory },
  { to: '/maintenance', label: 'Maintenance', permission: 'MAINTENANCE_READ', icon: Wrench },
  { to: '/quality', label: 'Quality', permission: 'QUALITY_READ', icon: ShieldCheck },
  { to: '/inventory', label: 'Inventory', permission: 'INVENTORY_READ', icon: Boxes },
  { to: '/employees', label: 'Employees', permission: 'EMPLOYEE_READ', icon: Users },
  { to: '/analytics', label: 'Analytics', permission: 'ANALYTICS_READ', icon: BarChart3 },
  { to: '/notifications', label: 'Notifications', permission: 'NOTIFICATION_READ', icon: Bell },
  { to: '/audit', label: 'Audit Trail', permission: 'AUDIT_READ', icon: ScrollText }
];

const pageTitles: Record<string, string> = {
  '/': 'Operations Dashboard',
  '/work-orders': 'Work Orders',
  '/machines': 'Machine Health',
  '/maintenance': 'Maintenance',
  '/quality': 'Quality Management',
  '/inventory': 'Inventory',
  '/employees': 'People & Shifts',
  '/analytics': 'Analytics & Reports',
  '/notifications': 'Notifications',
  '/audit': 'Audit Trail',
  '/profile': 'My Profile'
};

export default function Layout({ children }: { children: ReactNode }) {
  const { user, token, can, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [unread, setUnread] = useState(0);
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [liveMessage, setLiveMessage] = useState('');

  const visibleNavigation = navigation.filter((item) => can(item.permission));

  useEffect(() => {
    setSidebarOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    let cancelled = false;
    const load = () =>
      api
        .get<{ count: number }>('/notifications/unread-count')
        .then(({ data }) => !cancelled && setUnread(data.count))
        .catch(() => undefined);
    load();
    const timer = window.setInterval(load, 45000);
    return () => {
      cancelled = true;
      window.clearInterval(timer);
    };
  }, []);

  useEffect(() => {
    if (!token || !user) return;
    const client = new Client({
      webSocketFactory: () => new SockJS(import.meta.env.VITE_WS_URL || '/ws'),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 6000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        client.subscribe(`/topic/users/${user.username}/notifications`, () => {
          setUnread((count) => count + 1);
        });
        client.subscribe('/topic/dashboard', (frame) => {
          try {
            const payload = JSON.parse(frame.body) as { orderNumber?: string; completionPercentage?: number };
            if (payload.orderNumber) {
              setLiveMessage(`${payload.orderNumber} updated to ${Number(payload.completionPercentage ?? 0).toFixed(0)}%`);
              window.setTimeout(() => setLiveMessage(''), 5000);
            }
          } catch {
            /* ignore malformed broadcast */
          }
        });
      }
    });
    client.activate();
    return () => {
      client.deactivate();
    };
  }, [token, user]);

  function handleLogout() {
    logout();
    navigate('/login', { replace: true });
  }

  const title = pageTitles[location.pathname] || 'FactoryPulse';
  const roles = user?.roles?.map((role) => role.name.replace('ROLE_', '')).join(' · ');

  return (
    <div className="app-shell">
      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="brand">
          <div className="brand-mark">
            <Activity size={22} />
          </div>
          <div>
            <strong>FactoryPulse</strong>
            <span>Manufacturing Intelligence</span>
          </div>
          <button className="icon-button sidebar-close" onClick={() => setSidebarOpen(false)} aria-label="Close menu">
            <X size={18} />
          </button>
        </div>

        <nav>
          {visibleNavigation.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink key={item.to} to={item.to} end={item.to === '/'} className={({ isActive }) => (isActive ? 'active' : '')}>
                <Icon size={18} />
                <span>{item.label}</span>
                {item.to === '/notifications' && unread > 0 && <em>{unread > 99 ? '99+' : unread}</em>}
              </NavLink>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <div className="telemetry-pill">
            <span className="pulse-dot" />
            Live telemetry: simulated
          </div>
          <NavLink to="/profile" className="user-chip">
            <UserCircle size={22} />
            <div>
              <strong>{user?.fullName}</strong>
              <span>{roles}</span>
            </div>
          </NavLink>
          <button className="logout-button" onClick={handleLogout}>
            <LogOut size={16} /> Sign out
          </button>
        </div>
      </aside>

      {sidebarOpen && <div className="sidebar-overlay" onClick={() => setSidebarOpen(false)} />}

      <div className="main-area">
        <header className="topbar">
          <button className="icon-button menu-button" onClick={() => setSidebarOpen(true)} aria-label="Open menu">
            <Menu size={20} />
          </button>
          <div className="topbar-title">
            <span>FactoryPulse</span>
            <h2>{title}</h2>
          </div>
          <div className="topbar-actions">
            {liveMessage && <div className="live-toast">{liveMessage}</div>}
            <NavLink to="/notifications" className="icon-button notification-button" aria-label="Notifications">
              <Bell size={19} />
              {unread > 0 && <span className="notification-dot">{unread > 9 ? '9+' : unread}</span>}
            </NavLink>
            <div className="topbar-user">
              <span>{user?.firstName}</span>
              <small>{roles}</small>
            </div>
          </div>
        </header>
        <main className="content">{children}</main>
      </div>
    </div>
  );
}
