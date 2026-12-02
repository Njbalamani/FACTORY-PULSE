import { useState, type FormEvent } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Activity, ArrowRight, LockKeyhole, UserRound } from 'lucide-react';
import { errorMessage } from '../api';
import { useAuth } from '../auth';

const demoUsers = [
  { username: 'admin', password: 'Admin@123', label: 'Administrator' },
  { username: 'manager', password: 'Manager@123', label: 'Plant Manager' },
  { username: 'supervisor', password: 'Supervisor@123', label: 'Supervisor' },
  { username: 'quality', password: 'Quality@123', label: 'Quality Engineer' },
  { username: 'maintenance', password: 'Maintenance@123', label: 'Maintenance Tech' },
  { username: 'warehouse', password: 'Warehouse@123', label: 'Warehouse Clerk' },
  { username: 'operator', password: 'Operator@123', label: 'Machine Operator' }
];

export default function Login() {
  const { login, token } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('Admin@123');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  if (token) return <Navigate to="/" replace />;

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError('');
    try {
      await login(username.trim(), password);
      const from = (location.state as { from?: string } | null)?.from || '/';
      navigate(from, { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  function useDemo(user: (typeof demoUsers)[number]) {
    setUsername(user.username);
    setPassword(user.password);
    setError('');
  }

  return (
    <div className="auth-page">
      <section className="auth-hero">
        <div className="auth-brand">
          <div className="brand-mark">
            <Activity size={25} />
          </div>
          <div>
            <strong>FactoryPulse</strong>
            <span>Manufacturing Intelligence</span>
          </div>
        </div>

        <div className="auth-copy">
          <span className="eyebrow">Smart MES + QMS</span>
          <h1>
            Run the plant.
            <br />
            <span>See every pulse.</span>
          </h1>
          <p>
            One command center for work orders, machine health, quality inspection, maintenance and material flow —
            with simulated live telemetry for a safe, reproducible demo.
          </p>
        </div>

        <div className="auth-metrics">
          <div>
            <strong>OEE-ready</strong>
            <span>Production, quality & downtime KPIs</span>
          </div>
          <div>
            <strong>Closed loop</strong>
            <span>Inspection → corrective action</span>
          </div>
          <div>
            <strong>Role-aware</strong>
            <span>Seven seeded operational personas</span>
          </div>
        </div>
      </section>

      <section className="auth-form-side">
        <div className="auth-form-card">
          <h2>Sign in</h2>
          <p>Use one of the seeded demo accounts or the credentials provided by your administrator.</p>

          {error && <div className="error-box">{error}</div>}

          <form className="auth-form" onSubmit={submit}>
            <label className="field">
              <span>Username</span>
              <div style={{ position: 'relative' }}>
                <UserRound
                  size={15}
                  style={{ position: 'absolute', left: 12, top: 13, color: 'var(--muted-2)' }}
                />
                <input
                  value={username}
                  onChange={(event) => setUsername(event.target.value)}
                  autoComplete="username"
                  style={{ paddingLeft: 34 }}
                  required
                />
              </div>
            </label>
            <label className="field">
              <span>Password</span>
              <div style={{ position: 'relative' }}>
                <LockKeyhole
                  size={15}
                  style={{ position: 'absolute', left: 12, top: 13, color: 'var(--muted-2)' }}
                />
                <input
                  type="password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  autoComplete="current-password"
                  style={{ paddingLeft: 34 }}
                  required
                />
              </div>
            </label>
            <button className="btn btn-primary" disabled={busy}>
              {busy ? 'Signing in...' : 'Enter command center'} <ArrowRight size={15} />
            </button>
          </form>

          <div className="demo-box">
            <strong>Demo accounts</strong>
            <div className="demo-grid">
              {demoUsers.map((user) => (
                <button key={user.username} type="button" onClick={() => useDemo(user)}>
                  <b>{user.label}</b>
                  <span>{user.username}</span>
                </button>
              ))}
            </div>
          </div>

          <p className="auth-note">
            Telemetry is <b>simulated</b> by the backend scheduler. No real PLC, SCADA or IoT hardware is connected.
            Seeded credentials are for local demonstration only.
          </p>
        </div>
      </section>
    </div>
  );
}
