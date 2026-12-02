import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { AlertOctagon, Factory, Plus, RotateCcw, Wrench } from 'lucide-react';
import { api, errorMessage } from '../api';
import { useAuth } from '../auth';
import type { Machine, Page } from '../types';
import { Badge, Card, DataTable, ErrorBox, Field, fmt, Modal, PageHeader, Stat } from '../components/ui';

const machineStatuses = ['AVAILABLE', 'RUNNING', 'UNDER_MAINTENANCE', 'BREAKDOWN', 'OFFLINE'];
const categories = ['PLANNED', 'UNPLANNED', 'SETUP', 'MAINTENANCE', 'QUALITY', 'MATERIAL_SHORTAGE', 'OPERATOR'];

export default function Machines() {
  const { can } = useAuth();
  const canWrite = can('MACHINE_WRITE');
  const [rows, setRows] = useState<Machine[]>([]);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [downtimeMachine, setDowntimeMachine] = useState<Machine | null>(null);
  const [statusMachine, setStatusMachine] = useState<Machine | null>(null);
  const [newStatus, setNewStatus] = useState('AVAILABLE');
  const [downtimeForm, setDowntimeForm] = useState({ reason: '', category: 'UNPLANNED', notes: '' });
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get<Page<Machine>>('/machines', {
        params: { search, status: status || undefined, size: 100, sort: 'code' }
      });
      setRows(data.content);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [search, status]);

  useEffect(() => {
    load();
  }, [load]);

  const counts = useMemo(
    () => ({
      running: rows.filter((row) => row.status === 'RUNNING').length,
      available: rows.filter((row) => row.status === 'AVAILABLE').length,
      maintenance: rows.filter((row) => row.status === 'UNDER_MAINTENANCE').length,
      down: rows.filter((row) => row.status === 'BREAKDOWN').length
    }),
    [rows]
  );

  async function reportDowntime(event: FormEvent) {
    event.preventDefault();
    if (!downtimeMachine) return;
    setBusy(true);
    setFormError('');
    try {
      await api.post(`/machines/${downtimeMachine.id}/downtime`, {
        reason: downtimeForm.reason,
        category: downtimeForm.category,
        notes: downtimeForm.notes || undefined
      });
      setDowntimeMachine(null);
      setDowntimeForm({ reason: '', category: 'UNPLANNED', notes: '' });
      setNotice(`Downtime reported for ${downtimeMachine.name}`);
      window.setTimeout(() => setNotice(''), 3500);
      await load();
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function resolveDowntime(machine: Machine) {
    setBusy(true);
    setError('');
    try {
      const { data } = await api.get<Array<{ id: number; endTime?: string }>>(`/machines/${machine.id}/downtime`);
      const open = data.find((item) => !item.endTime);
      if (!open) {
        setNotice(`No open downtime found for ${machine.name}`);
        window.setTimeout(() => setNotice(''), 3500);
        return;
      }
      await api.post(`/machines/downtime/${open.id}/end`);
      setNotice(`Downtime closed for ${machine.name}`);
      window.setTimeout(() => setNotice(''), 3500);
      await load();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function changeStatus(event: FormEvent) {
    event.preventDefault();
    if (!statusMachine) return;
    setBusy(true);
    setFormError('');
    try {
      await api.put(`/machines/${statusMachine.id}/status`, { status: newStatus });
      setStatusMachine(null);
      setNotice(`${statusMachine.name} set to ${newStatus.replaceAll('_', ' ').toLowerCase()}`);
      window.setTimeout(() => setNotice(''), 3500);
      await load();
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeader
        title="Machine health"
        subtitle="Monitor asset states, report unplanned downtime and track maintenance readiness."
        actions={
          <button className="btn" onClick={load} disabled={loading}>
            <RotateCcw size={14} /> Refresh
          </button>
        }
      />

      {error && <ErrorBox message={error} onRetry={load} />}
      {notice && <div className="notice notice-good" style={{ marginBottom: 12 }}>{notice}</div>}

      <div className="stat-grid">
        <Stat label="Running" value={fmt(counts.running)} hint="Currently producing" tone="good" icon={<Factory size={17} />} />
        <Stat label="Available" value={fmt(counts.available)} hint="Ready for assignment" tone="info" />
        <Stat label="Under maintenance" value={fmt(counts.maintenance)} hint="Planned service" tone="warn" icon={<Wrench size={17} />} />
        <Stat label="Breakdown" value={fmt(counts.down)} hint="Requires intervention" tone="bad" icon={<AlertOctagon size={17} />} />
      </div>

      <Card>
        <div className="filter-bar">
          <input className="search-input" placeholder="Search machine code, name or type..." value={search} onChange={(event) => setSearch(event.target.value)} />
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">All statuses</option>
            {machineStatuses.map((item) => <option key={item}>{item}</option>)}
          </select>
          <button className="btn btn-small" onClick={load}>Apply</button>
        </div>

        <DataTable
          loading={loading}
          rows={rows}
          empty="No machines match the current filters."
          columns={[
            {
              key: 'machine',
              header: 'Machine',
              render: (row) => (
                <div>
                  <strong className="mono">{row.code}</strong>
                  <div className="tiny">{row.name} · {row.type}</div>
                </div>
              )
            },
            { key: 'line', header: 'Line', render: (row) => row.lineName || '—' },
            { key: 'status', header: 'Status', render: (row) => <Badge value={row.status} /> },
            { key: 'capacity', header: 'Capacity/hr', render: (row) => fmt(row.capacityPerHour, 1) },
            { key: 'target', header: 'Availability target', render: (row) => `${fmt(row.availabilityTarget, 0)}%` },
            { key: 'next', header: 'Next service', render: (row) => row.nextMaintenanceDate || '—' },
            {
              key: 'actions',
              header: 'Actions',
              render: (row) =>
                canWrite ? (
                  <div className="button-row">
                    <button
                      className="btn btn-small"
                      onClick={() => {
                        setStatusMachine(row);
                        setNewStatus(row.status);
                        setFormError('');
                      }}
                    >
                      Set status
                    </button>
                    <button className="btn btn-small btn-danger" onClick={() => { setDowntimeMachine(row); setFormError(''); }}>
                      <Plus size={11} /> Downtime
                    </button>
                    <button className="btn btn-small btn-good" disabled={busy} onClick={() => resolveDowntime(row)}>
                      Resolve
                    </button>
                  </div>
                ) : (
                  <span className="tiny">Read only</span>
                )
            }
          ]}
        />
      </Card>

      {downtimeMachine && (
        <Modal title={`Report downtime · ${downtimeMachine.name}`} onClose={() => setDowntimeMachine(null)}>
          <form className="form-grid" onSubmit={reportDowntime}>
            <Field label="Reason">
              <input
                required
                value={downtimeForm.reason}
                onChange={(event) => setDowntimeForm({ ...downtimeForm, reason: event.target.value })}
                placeholder="e.g. Spindle vibration above tolerance"
              />
            </Field>
            <Field label="Category">
              <select value={downtimeForm.category} onChange={(event) => setDowntimeForm({ ...downtimeForm, category: event.target.value })}>
                {categories.map((item) => <option key={item}>{item}</option>)}
              </select>
            </Field>
            <Field label="Notes">
              <textarea value={downtimeForm.notes} onChange={(event) => setDowntimeForm({ ...downtimeForm, notes: event.target.value })} />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setDowntimeMachine(null)}>Cancel</button>
              <button className="btn btn-danger" disabled={busy}>{busy ? 'Reporting...' : 'Report downtime'}</button>
            </div>
          </form>
        </Modal>
      )}

      {statusMachine && (
        <Modal title={`Change status · ${statusMachine.name}`} onClose={() => setStatusMachine(null)}>
          <form className="form-grid" onSubmit={changeStatus}>
            <Field label="New machine status">
              <select value={newStatus} onChange={(event) => setNewStatus(event.target.value)}>
                {machineStatuses.map((item) => <option key={item}>{item}</option>)}
              </select>
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setStatusMachine(null)}>Cancel</button>
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving...' : 'Update status'}</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
