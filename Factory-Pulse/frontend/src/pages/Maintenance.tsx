import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { AlertOctagon, CalendarPlus, Play, Plus, Wrench } from 'lucide-react';
import { api, dateOffset, errorMessage, today } from '../api';
import { useAuth } from '../auth';
import type { Machine, MaintenanceOrder, Page } from '../types';
import { Badge, Card, DataTable, ErrorBox, Field, fmt, Modal, PageHeader, Stat } from '../components/ui';

interface Summary {
  scheduled: number;
  inProgress: number;
  completed: number;
  overdue: number;
  breakdowns: number;
}

const types = ['PREVENTIVE', 'CORRECTIVE', 'BREAKDOWN', 'PREDICTIVE'];
const priorities = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const statuses = ['SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'OVERDUE'];

export default function Maintenance() {
  const { can } = useAuth();
  const canWrite = can('MAINTENANCE_WRITE');
  const [rows, setRows] = useState<MaintenanceOrder[]>([]);
  const [machines, setMachines] = useState<Machine[]>([]);
  const [summary, setSummary] = useState<Summary>({ scheduled: 0, inProgress: 0, completed: 0, overdue: 0, breakdowns: 0 });
  const [status, setStatus] = useState('');
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [breakdownOpen, setBreakdownOpen] = useState(false);
  const [completeOrder, setCompleteOrder] = useState<MaintenanceOrder | null>(null);
  const [createForm, setCreateForm] = useState({
    machineId: '',
    type: 'PREVENTIVE',
    priority: 'MEDIUM',
    description: '',
    scheduledDate: dateOffset(1),
    notes: ''
  });
  const [breakdownForm, setBreakdownForm] = useState({
    machineId: '',
    description: '',
    priority: 'HIGH',
    notes: ''
  });
  const [completeForm, setCompleteForm] = useState({ resolution: '', cost: '0', downtimeMinutes: '30' });
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [page, summaryResponse, machineResponse] = await Promise.all([
        api.get<Page<MaintenanceOrder>>('/maintenance', {
          params: { search, status: status || undefined, size: 100, sort: 'scheduledDate,desc' }
        }),
        api.get<Summary>('/maintenance/summary'),
        api.get<Page<Machine>>('/machines', { params: { size: 100 } })
      ]);
      setRows(page.data.content);
      setSummary(summaryResponse.data);
      setMachines(machineResponse.data.content);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [search, status]);

  useEffect(() => {
    load();
  }, [load]);

  async function action(order: MaintenanceOrder, verb: string) {
    setBusy(true);
    setError('');
    try {
      await api.post(`/maintenance/${order.id}/${verb}`);
      setNotice(`${order.orderNumber}: ${verb} recorded`);
      window.setTimeout(() => setNotice(''), 3500);
      await load();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function createOrder(event: FormEvent, mode: 'schedule' | 'breakdown') {
    event.preventDefault();
    setBusy(true);
    setFormError('');
    try {
      if (mode === 'schedule') {
        await api.post('/maintenance', {
          machineId: Number(createForm.machineId),
          type: createForm.type,
          priority: createForm.priority,
          description: createForm.description,
          scheduledDate: createForm.scheduledDate,
          notes: createForm.notes || undefined
        });
        setCreateOpen(false);
        setCreateForm({ ...createForm, machineId: '', description: '', notes: '' });
        setNotice('Maintenance order scheduled');
      } else {
        await api.post('/maintenance/breakdown', {
          machineId: Number(breakdownForm.machineId),
          description: breakdownForm.description,
          priority: breakdownForm.priority,
          notes: breakdownForm.notes || undefined
        });
        setBreakdownOpen(false);
        setBreakdownForm({ machineId: '', description: '', priority: 'HIGH', notes: '' });
        setNotice('Breakdown reported and maintenance order opened');
      }
      window.setTimeout(() => setNotice(''), 3500);
      await load();
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function complete(event: FormEvent) {
    event.preventDefault();
    if (!completeOrder) return;
    setBusy(true);
    setFormError('');
    try {
      await api.post(`/maintenance/${completeOrder.id}/complete`, {
        resolution: completeForm.resolution,
        cost: Number(completeForm.cost || 0),
        downtimeMinutes: Number(completeForm.downtimeMinutes || 0)
      });
      setCompleteOrder(null);
      setCompleteForm({ resolution: '', cost: '0', downtimeMinutes: '30' });
      setNotice(`${completeOrder.orderNumber} completed`);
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
        title="Maintenance"
        subtitle="Preventive schedules, breakdown response and maintenance close-out with downtime tracking."
        actions={
          canWrite && (
            <>
              <button className="btn" onClick={() => { setBreakdownOpen(true); setFormError(''); }}>
                <AlertOctagon size={14} /> Report breakdown
              </button>
              <button className="btn btn-primary" onClick={() => { setCreateOpen(true); setFormError(''); }}>
                <CalendarPlus size={14} /> Schedule service
              </button>
            </>
          )
        }
      />

      {error && <ErrorBox message={error} onRetry={load} />}
      {notice && <div className="notice notice-good" style={{ marginBottom: 12 }}>{notice}</div>}

      <div className="stat-grid">
        <Stat label="Scheduled" value={fmt(summary.scheduled)} hint="Upcoming service" tone="info" icon={<CalendarPlus size={17} />} />
        <Stat label="In progress" value={fmt(summary.inProgress)} hint="Technicians working" tone="warn" icon={<Wrench size={17} />} />
        <Stat label="Completed" value={fmt(summary.completed)} hint="Closed orders" tone="good" icon={<Play size={17} />} />
        <Stat label="Overdue / breakdowns" value={`${fmt(summary.overdue)} / ${fmt(summary.breakdowns)}`} hint="Needs attention" tone="bad" icon={<AlertOctagon size={17} />} />
      </div>

      <Card>
        <div className="filter-bar">
          <input className="search-input" placeholder="Search order, machine or description..." value={search} onChange={(event) => setSearch(event.target.value)} />
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">All statuses</option>
            {statuses.map((item) => <option key={item}>{item}</option>)}
          </select>
          <button className="btn btn-small" onClick={load}>Apply</button>
        </div>

        <DataTable
          loading={loading}
          rows={rows}
          empty="No maintenance orders match the current filters."
          columns={[
            {
              key: 'order',
              header: 'Order',
              render: (row) => (
                <div>
                  <strong className="mono">{row.orderNumber}</strong>
                  <div className="tiny">{row.description}</div>
                </div>
              )
            },
            { key: 'machine', header: 'Machine', render: (row) => row.machineName },
            { key: 'type', header: 'Type', render: (row) => <Badge value={row.type} /> },
            { key: 'priority', header: 'Priority', render: (row) => <Badge value={row.priority} /> },
            { key: 'status', header: 'Status', render: (row) => <Badge value={row.status} /> },
            { key: 'date', header: 'Scheduled', render: (row) => row.scheduledDate },
            { key: 'assignee', header: 'Assignee', render: (row) => row.assignedToName || 'Unassigned' },
            {
              key: 'actions',
              header: 'Actions',
              render: (row) =>
                canWrite ? (
                  <div className="button-row">
                    {(row.status === 'SCHEDULED' || row.status === 'OVERDUE') && (
                      <button className="btn btn-small btn-good" disabled={busy} onClick={() => action(row, 'start')}>
                        <Play size={11} /> Start
                      </button>
                    )}
                    {row.status === 'IN_PROGRESS' && (
                      <button className="btn btn-small btn-good" onClick={() => { setCompleteOrder(row); setFormError(''); }}>
                        Complete
                      </button>
                    )}
                    {!['COMPLETED', 'CANCELLED'].includes(row.status) && (
                      <button className="btn btn-small btn-danger" disabled={busy} onClick={() => action(row, 'cancel')}>Cancel</button>
                    )}
                    {row.status === 'COMPLETED' && <span className="tiny">{row.downtimeMinutes ? `${fmt(row.downtimeMinutes)} min` : 'Closed'}</span>}
                  </div>
                ) : (
                  <span className="tiny">Read only</span>
                )
            }
          ]}
        />
      </Card>

      {createOpen && (
        <Modal title="Schedule maintenance" onClose={() => setCreateOpen(false)} wide>
          <form className="form-grid" onSubmit={(event) => createOrder(event, 'schedule')}>
            <Field label="Machine">
              <select required value={createForm.machineId} onChange={(event) => setCreateForm({ ...createForm, machineId: event.target.value })}>
                <option value="">Select machine</option>
                {machines.map((machine) => <option key={machine.id} value={machine.id}>{machine.code} · {machine.name}</option>)}
              </select>
            </Field>
            <Field label="Type">
              <select value={createForm.type} onChange={(event) => setCreateForm({ ...createForm, type: event.target.value })}>
                {types.map((item) => <option key={item}>{item}</option>)}
              </select>
            </Field>
            <Field label="Priority">
              <select value={createForm.priority} onChange={(event) => setCreateForm({ ...createForm, priority: event.target.value })}>
                {priorities.map((item) => <option key={item}>{item}</option>)}
              </select>
            </Field>
            <Field label="Scheduled date">
              <input type="date" required value={createForm.scheduledDate} onChange={(event) => setCreateForm({ ...createForm, scheduledDate: event.target.value })} />
            </Field>
            <Field label="Description">
              <textarea required value={createForm.description} onChange={(event) => setCreateForm({ ...createForm, description: event.target.value })} />
            </Field>
            <Field label="Notes">
              <textarea value={createForm.notes} onChange={(event) => setCreateForm({ ...createForm, notes: event.target.value })} />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setCreateOpen(false)}>Cancel</button>
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Scheduling...' : 'Create order'}</button>
            </div>
          </form>
        </Modal>
      )}

      {breakdownOpen && (
        <Modal title="Report machine breakdown" onClose={() => setBreakdownOpen(false)}>
          <form className="form-grid" onSubmit={(event) => createOrder(event, 'breakdown')}>
            <Field label="Machine">
              <select required value={breakdownForm.machineId} onChange={(event) => setBreakdownForm({ ...breakdownForm, machineId: event.target.value })}>
                <option value="">Select machine</option>
                {machines.map((machine) => <option key={machine.id} value={machine.id}>{machine.code} · {machine.name}</option>)}
              </select>
            </Field>
            <Field label="Priority">
              <select value={breakdownForm.priority} onChange={(event) => setBreakdownForm({ ...breakdownForm, priority: event.target.value })}>
                {priorities.map((item) => <option key={item}>{item}</option>)}
              </select>
            </Field>
            <Field label="What happened?">
              <textarea required value={breakdownForm.description} onChange={(event) => setBreakdownForm({ ...breakdownForm, description: event.target.value })} />
            </Field>
            <Field label="Notes">
              <textarea value={breakdownForm.notes} onChange={(event) => setBreakdownForm({ ...breakdownForm, notes: event.target.value })} />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setBreakdownOpen(false)}>Cancel</button>
              <button className="btn btn-danger" disabled={busy}>{busy ? 'Reporting...' : 'Open breakdown order'}</button>
            </div>
          </form>
        </Modal>
      )}

      {completeOrder && (
        <Modal title={`Complete maintenance · ${completeOrder.orderNumber}`} onClose={() => setCompleteOrder(null)}>
          <form className="form-grid" onSubmit={complete}>
            <div className="full notice notice-info">
              {completeOrder.machineName} · {completeOrder.description}
            </div>
            <Field label="Resolution">
              <textarea required value={completeForm.resolution} onChange={(event) => setCompleteForm({ ...completeForm, resolution: event.target.value })} />
            </Field>
            <Field label="Cost">
              <input type="number" min="0" value={completeForm.cost} onChange={(event) => setCompleteForm({ ...completeForm, cost: event.target.value })} />
            </Field>
            <Field label="Downtime minutes">
              <input type="number" min="0" value={completeForm.downtimeMinutes} onChange={(event) => setCompleteForm({ ...completeForm, downtimeMinutes: event.target.value })} />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setCompleteOrder(null)}>Cancel</button>
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Completing...' : 'Complete order'}</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
