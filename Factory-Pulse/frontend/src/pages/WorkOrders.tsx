import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { ClipboardList, Pause, Play, Plus, Square, TimerReset } from 'lucide-react';
import { api, dateOffset, errorMessage, today } from '../api';
import { useAuth } from '../auth';
import type { Page, ProductionLine, Product, WorkOrder } from '../types';
import { Badge, Card, DataTable, ErrorBox, Field, fmt, Modal, PageHeader, Progress, Stat } from '../components/ui';

const statuses = ['PLANNED', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'CANCELLED'];

const emptyCreate = {
  productId: '',
  lineId: '',
  plannedQuantity: '100',
  priority: 'MEDIUM',
  plannedStart: today(),
  plannedEnd: dateOffset(3),
  notes: ''
};

export default function WorkOrders() {
  const { can } = useAuth();
  const canWrite = can('WORK_ORDER_WRITE');
  const [rows, setRows] = useState<WorkOrder[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [lines, setLines] = useState<ProductionLine[]>([]);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [productionOrder, setProductionOrder] = useState<WorkOrder | null>(null);
  const [createForm, setCreateForm] = useState(emptyCreate);
  const [productionForm, setProductionForm] = useState({ quantityProduced: '10', quantityRejected: '0', notes: '' });
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get<Page<WorkOrder>>('/work-orders', {
        params: { search, status: status || undefined, size: 100, sort: 'plannedStart,desc' }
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

  useEffect(() => {
    Promise.all([
      api.get<Page<Product>>('/products/active').catch(() => ({ data: { content: [] } })),
      api.get<Page<ProductionLine>>('/production-lines', { params: { size: 50 } }).catch(() => ({ data: { content: [] } }))
    ]).then(([productResponse, lineResponse]) => {
      const productData = productResponse.data as unknown;
      const lineData = lineResponse.data as unknown;
      setProducts(Array.isArray(productData) ? productData : (productData as Page<Product>).content || []);
      setLines(Array.isArray(lineData) ? lineData : (lineData as Page<ProductionLine>).content || []);
    });
  }, []);

  const counts = useMemo(() => {
    return {
      active: rows.filter((row) => ['PLANNED', 'IN_PROGRESS', 'ON_HOLD'].includes(row.status)).length,
      inProgress: rows.filter((row) => row.status === 'IN_PROGRESS').length,
      completed: rows.filter((row) => row.status === 'COMPLETED').length,
      plannedQuantity: rows.reduce((sum, row) => sum + Number(row.plannedQuantity || 0), 0),
      completedQuantity: rows.reduce((sum, row) => sum + Number(row.completedQuantity || 0), 0)
    };
  }, [rows]);

  async function action(order: WorkOrder, verb: string) {
    setBusy(true);
    setError('');
    try {
      await api.post(`/work-orders/${order.id}/${verb}`);
      setNotice(`${order.orderNumber}: ${verb.replace('-', ' ')} recorded`);
      window.setTimeout(() => setNotice(''), 3500);
      await load();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function createOrder(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setFormError('');
    try {
      await api.post('/work-orders', {
        productId: Number(createForm.productId),
        lineId: Number(createForm.lineId),
        plannedQuantity: Number(createForm.plannedQuantity),
        priority: createForm.priority,
        plannedStart: createForm.plannedStart,
        plannedEnd: createForm.plannedEnd,
        notes: createForm.notes || undefined
      });
      setCreateOpen(false);
      setCreateForm(emptyCreate);
      setNotice('Work order created');
      window.setTimeout(() => setNotice(''), 3500);
      await load();
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function recordProduction(event: FormEvent) {
    event.preventDefault();
    if (!productionOrder) return;
    setBusy(true);
    setFormError('');
    try {
      await api.post(`/work-orders/${productionOrder.id}/production`, {
        quantityProduced: Number(productionForm.quantityProduced),
        quantityRejected: Number(productionForm.quantityRejected || 0),
        notes: productionForm.notes || undefined
      });
      setProductionOrder(null);
      setProductionForm({ quantityProduced: '10', quantityRejected: '0', notes: '' });
      setNotice('Production output recorded');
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
        title="Work orders"
        subtitle="Plan, release, execute and close manufacturing orders across production lines."
        actions={
          canWrite && (
            <button className="btn btn-primary" onClick={() => setCreateOpen(true)}>
              <Plus size={14} /> New work order
            </button>
          )
        }
      />

      {error && <ErrorBox message={error} onRetry={load} />}
      {notice && <div className="notice notice-good" style={{ marginBottom: 12 }}>{notice}</div>}

      <div className="stat-grid">
        <Stat label="Active orders" value={fmt(counts.active)} hint="Planned, running or on hold" tone="info" icon={<ClipboardList size={17} />} />
        <Stat label="In progress" value={fmt(counts.inProgress)} hint="Currently on the floor" tone="good" icon={<Play size={17} />} />
        <Stat label="Completed" value={fmt(counts.completed)} hint="Closed in current filter" tone="good" />
        <Stat
          label="Output completion"
          value={`${counts.plannedQuantity ? ((counts.completedQuantity / counts.plannedQuantity) * 100).toFixed(1) : '0.0'}%`}
          hint={`${fmt(counts.completedQuantity)} of ${fmt(counts.plannedQuantity)} units`}
          tone="warn"
        />
      </div>

      <Card>
        <div className="filter-bar">
          <input
            className="search-input"
            placeholder="Search order, product or line..."
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">All statuses</option>
            {statuses.map((item) => (
              <option key={item} value={item}>{item.replaceAll('_', ' ')}</option>
            ))}
          </select>
          <button className="btn btn-small" onClick={load}>Apply</button>
        </div>

        <DataTable
          loading={loading}
          rows={rows}
          empty="No work orders match the current filters."
          columns={[
            {
              key: 'order',
              header: 'Order',
              render: (row) => (
                <div>
                  <strong className="mono">{row.orderNumber}</strong>
                  <div className="tiny">{row.productName}</div>
                </div>
              )
            },
            { key: 'line', header: 'Line', render: (row) => row.lineName },
            { key: 'priority', header: 'Priority', render: (row) => <Badge value={row.priority} /> },
            { key: 'status', header: 'Status', render: (row) => <Badge value={row.status} /> },
            {
              key: 'progress',
              header: 'Progress',
              render: (row) => (
                <div style={{ minWidth: 130 }}>
                  <Progress value={row.completionPercentage} tone={Number(row.completionPercentage) >= 100 ? 'good' : undefined} />
                  <div className="tiny" style={{ marginTop: 3 }}>{fmt(row.completedQuantity)} / {fmt(row.plannedQuantity)} units</div>
                </div>
              )
            },
            { key: 'rejected', header: 'Rejected', render: (row) => fmt(row.rejectedQuantity) },
            { key: 'due', header: 'Planned end', render: (row) => row.plannedEnd || '—' },
            {
              key: 'actions',
              header: 'Actions',
              render: (row) =>
                canWrite ? (
                  <div className="button-row">
                    {row.status === 'PLANNED' && (
                      <button className="btn btn-small btn-good" disabled={busy} onClick={() => action(row, 'start')}>
                        <Play size={11} /> Start
                      </button>
                    )}
                    {row.status === 'IN_PROGRESS' && (
                      <>
                        <button className="btn btn-small" disabled={busy} onClick={() => setProductionOrder(row)}>
                          <Plus size={11} /> Output
                        </button>
                        <button className="btn btn-small" disabled={busy} onClick={() => action(row, 'hold')}>
                          <Pause size={11} /> Hold
                        </button>
                        <button className="btn btn-small btn-good" disabled={busy} onClick={() => action(row, 'complete')}>
                          Complete
                        </button>
                      </>
                    )}
                    {row.status === 'ON_HOLD' && (
                      <button className="btn btn-small" disabled={busy} onClick={() => action(row, 'resume')}>
                        <TimerReset size={11} /> Resume
                      </button>
                    )}
                    {!['COMPLETED', 'CANCELLED'].includes(row.status) && (
                      <button className="btn btn-small btn-danger" disabled={busy} onClick={() => action(row, 'cancel')}>
                        <Square size={10} /> Cancel
                      </button>
                    )}
                  </div>
                ) : (
                  <span className="tiny">Read only</span>
                )
            }
          ]}
        />
      </Card>

      {createOpen && (
        <Modal title="Create work order" onClose={() => setCreateOpen(false)} wide>
          <form className="form-grid" onSubmit={createOrder}>
            <Field label="Product">
              <select
                value={createForm.productId}
                required
                onChange={(event) => setCreateForm({ ...createForm, productId: event.target.value })}
              >
                <option value="">Select product</option>
                {products.map((product) => (
                  <option key={product.id} value={product.id}>{product.code} · {product.name}</option>
                ))}
              </select>
            </Field>
            <Field label="Production line">
              <select
                value={createForm.lineId}
                required
                onChange={(event) => setCreateForm({ ...createForm, lineId: event.target.value })}
              >
                <option value="">Select line</option>
                {lines.map((line) => (
                  <option key={line.id} value={line.id}>{line.code} · {line.name}</option>
                ))}
              </select>
            </Field>
            <Field label="Planned quantity">
              <input
                type="number"
                min="1"
                required
                value={createForm.plannedQuantity}
                onChange={(event) => setCreateForm({ ...createForm, plannedQuantity: event.target.value })}
              />
            </Field>
            <Field label="Priority">
              <select value={createForm.priority} onChange={(event) => setCreateForm({ ...createForm, priority: event.target.value })}>
                {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((item) => <option key={item}>{item}</option>)}
              </select>
            </Field>
            <Field label="Planned start">
              <input type="date" required value={createForm.plannedStart} onChange={(event) => setCreateForm({ ...createForm, plannedStart: event.target.value })} />
            </Field>
            <Field label="Planned end">
              <input type="date" required value={createForm.plannedEnd} onChange={(event) => setCreateForm({ ...createForm, plannedEnd: event.target.value })} />
            </Field>
            <Field label="Notes">
              <textarea value={createForm.notes} onChange={(event) => setCreateForm({ ...createForm, notes: event.target.value })} placeholder="Optional production instructions" />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setCreateOpen(false)}>Cancel</button>
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Creating...' : 'Create order'}</button>
            </div>
          </form>
        </Modal>
      )}

      {productionOrder && (
        <Modal title={`Record output · ${productionOrder.orderNumber}`} onClose={() => setProductionOrder(null)}>
          <form className="form-grid" onSubmit={recordProduction}>
            <div className="full notice notice-info">
              {fmt(productionOrder.completedQuantity)} of {fmt(productionOrder.plannedQuantity)} units already completed.
            </div>
            <Field label="Quantity produced">
              <input
                type="number"
                min="0"
                required
                value={productionForm.quantityProduced}
                onChange={(event) => setProductionForm({ ...productionForm, quantityProduced: event.target.value })}
              />
            </Field>
            <Field label="Quantity rejected">
              <input
                type="number"
                min="0"
                value={productionForm.quantityRejected}
                onChange={(event) => setProductionForm({ ...productionForm, quantityRejected: event.target.value })}
              />
            </Field>
            <Field label="Shift notes">
              <textarea
                className="full"
                value={productionForm.notes}
                onChange={(event) => setProductionForm({ ...productionForm, notes: event.target.value })}
                placeholder="Optional notes for this output record"
              />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setProductionOrder(null)}>Cancel</button>
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Recording...' : 'Record output'}</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
