import { useState, type FormEvent } from 'react';
import { KeyRound, ShieldCheck } from 'lucide-react';
import { api, errorMessage } from '../api';
import { useAuth } from '../auth';
import { Badge, Card, Field, PageHeader } from '../components/ui';

export default function Profile() {
  const { user } = useAuth();
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);

  const permissions = Array.from(
    new Set((user?.roles ?? []).flatMap((role) => role.permissions ?? []))
  ).sort();

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError('');
    setNotice('');
    if (form.newPassword !== form.confirmPassword) {
      setError('New password and confirmation do not match.');
      return;
    }
    if (form.newPassword.length < 8) {
      setError('New password must contain at least 8 characters.');
      return;
    }
    setBusy(true);
    try {
      await api.put('/auth/password', {
        currentPassword: form.currentPassword,
        newPassword: form.newPassword
      });
      setForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setNotice('Password changed successfully.');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeader title="My profile" subtitle="Account identity, assigned roles and effective permissions." />

      <div className="grid-2">
        <Card>
          <div className="profile-head">
            <div className="avatar">
              {(user?.firstName?.[0] || '') + (user?.lastName?.[0] || '')}
            </div>
            <div>
              <h2>{user?.fullName}</h2>
              <p>{user?.email}</p>
              <div className="role-tags" style={{ marginTop: 8 }}>
                {user?.roles?.map((role) => (
                  <Badge key={role.id} value={role.name.replace('ROLE_', '')} />
                ))}
              </div>
            </div>
          </div>

          <div className="detail-grid">
            <div className="detail-item"><span>Username</span><strong>{user?.username}</strong></div>
            <div className="detail-item"><span>Phone</span><strong>{user?.phone || '—'}</strong></div>
            <div className="detail-item"><span>Status</span><strong>{user?.enabled ? 'Enabled' : 'Disabled'}</strong></div>
            <div className="detail-item"><span>Last login</span><strong>{user?.lastLoginAt ? new Date(user.lastLoginAt).toLocaleString() : '—'}</strong></div>
            <div className="detail-item"><span>Member since</span><strong>{user?.createdAt ? new Date(user.createdAt).toLocaleDateString() : '—'}</strong></div>
            <div className="detail-item"><span>Permissions</span><strong>{permissions.length}</strong></div>
          </div>
        </Card>

        <Card>
          <div className="card-head">
            <div>
              <h3>Change password</h3>
              <p className="card-sub">Use at least 8 characters. This does not sign you out.</p>
            </div>
            <KeyRound size={17} color="var(--cyan)" />
          </div>
          {error && <div className="error-box">{error}</div>}
          {notice && <div className="notice notice-good" style={{ marginBottom: 12 }}>{notice}</div>}
          <form className="form-grid" onSubmit={submit}>
            <Field label="Current password">
              <input type="password" required value={form.currentPassword} onChange={(event) => setForm({ ...form, currentPassword: event.target.value })} />
            </Field>
            <Field label="New password">
              <input type="password" required minLength={8} value={form.newPassword} onChange={(event) => setForm({ ...form, newPassword: event.target.value })} />
            </Field>
            <Field label="Confirm new password">
              <input type="password" required minLength={8} value={form.confirmPassword} onChange={(event) => setForm({ ...form, confirmPassword: event.target.value })} />
            </Field>
            <div className="form-actions">
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving...' : 'Update password'}</button>
            </div>
          </form>
        </Card>
      </div>

      <Card className="section-gap">
        <div className="card-head">
          <div>
            <h3>Effective permissions</h3>
            <p className="card-sub">Permissions granted through your assigned roles</p>
          </div>
          <ShieldCheck size={17} color="var(--green)" />
        </div>
        <div className="role-tags">
          {permissions.map((permission) => <Badge key={permission} value={permission} />)}
          {!permissions.length && <span className="tiny">No permissions resolved.</span>}
        </div>
      </Card>
    </>
  );
}
