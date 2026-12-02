import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { CheckCircle2, Eye, Plus, ShieldCheck, XCircle } from 'lucide-react';
import { api, errorMessage, today } from '../api';
import { useAuth } from '../auth';
import type { Inspection, Page, Product, WorkOrder } from '../types';
import { Badge, Card, DataTable, ErrorBox, Field, fmt, Modal, PageHeader, Stat } from '../components/ui';

const inspectionTypes = ['INCOMING', 'IN_PROCESS', 'FINAL'];
const inspectionStatuses = ['SCHEDULED', 'IN_PROGRESS', 'PASSED', 'FAILED', 'CANCELLED'];
const defectCategories = ['DIMENSIONAL', 'SURFACE', 'MATERIAL', 'ASSEMBLY', 'FUNCTIONAL', 'PACKAGING', 'DOCUMENTATION', 'OTHER'];

export default function Quality() {
  const { can } = useAuth();
  const canWrite = can('QUALITY_WRITE');
  const [rows, setRows] = useState<Inspection[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [workOrders, setWorkOrders] = useState<WorkOrder[]>([]);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [scheduleOpen, setScheduleOpen] = useState(false);
  const [completeInspection, setCompleteInspection] = useState<Inspection | null>(null);
  const [detail, setDetail] = useState<Inspection | null>(null);
  const [scheduleForm, setScheduleForm] = useState({
    type: 'IN_PROCESS',
    scheduledDate: today(),
    sampleSize: '5',
    workOrderId: '',
    productId: '',
    notes: ''
  });
  const [completeForm, setCompleteForm] = useState({ rejectedQuantity: '0', defectCategory: 'DIMENSIONAL', notes: '' });
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get<Page<Inspection>>('/quality/inspections', {
        params: { search, status: status || undefined, size: 100, sort: 'scheduledDate,desc' }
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
      api.get<Page<Product>>('/products/active').catch(() => ({ data: { content: [] as Product[] } })),
      api.get<Page<WorkOrder>>('/work-orders', { params: { size: 100 } }).catch(() => ({ data: { content: [] as WorkOrder[] } }))
    ]).then(([productResponse, workOrderResponse]) => {
      const productData = productResponse.data as unknown;
      const orderData = workOrderResponse.data as unknown;
      setProducts(Array.isArray(productData) ? productData : (productData as Page<Product>).content || []);
      setWorkOrders(Array.isArray(orderData) ? orderData : (orderData as Page<WorkOrder>).content || []);
    });
  }, []);

  const counts = useMemo(
    () => ({
      scheduled: rows.filter((row) => row.status === 'SCHEDULED').length,
      passed: rows.filter((row) => row.status === 'PASSED').length,
      failed: rows.filter((row) => row.status === 'FAILED').length,
      rejected: rows.reduce((sum, row) => sum + Number(row.rejectedQuantity || 0), 0)
    }),
    [rows]
  );

  async function schedule(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setFormError('');
    try {
      await api.post('/quality/inspections', {
        type: scheduleForm.type,
        scheduledDate: scheduleForm.scheduledDate,
        sampleSize: Number(scheduleForm.sampleSize),
        workOrderId: scheduleForm.workOrderId ? Number(scheduleForm.workOrderId) : undefined,
        productId: scheduleForm.productId ? Number(scheduleForm.productId) : undefined,
        notes: scheduleForm.notes || undefined
      });
      setScheduleOpen(false);
      setScheduleForm({ ...scheduleForm, workOrderId: '', productId: '', notes: '' });
      setNotice('Inspection scheduled');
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
    if (!completeInspection) return;
    setBusy(true);
    setFormError('');
    try {
      await api.post(`/quality/inspections/${completeInspection.id}/complete`, {
        rejectedQuantity: Number(completeForm.rejectedQuantity || 0),
        defectCategory: completeForm.defectCategory,
        notes: completeForm.notes || undefined
      });
      setCompleteInspection(null);
      setCompleteForm({ rejectedQuantity: '0', defectCategory: 'DIMENSIONAL', notes: '' });
      setNotice(`${completeInspection.inspectionNumber} completed`);
      window.setTimeout(() => setNotice(''), 3500);
      await load();
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function openDetail(inspection: Inspection) {
    setDetail(inspection);
    try {
      const { data } = await api.get<Inspection>(`/quality/inspections/${inspection.id}`);
      setDetail(data);
    } catch {
      /* list row already contains results */
    }
  }

  return (
    <>
      <PageHeader
        title="Quality management"
        subtitle="Schedule inspections, record results and close the loop with defect classification."
        actions={
          canWrite && (
            <button className="btn btn-primary" onClick={() => { setScheduleOpen(true); setFormError(''); }}>
              <Plus size={14} /> Schedule inspection
            </button>
          )
        }
      />

      {error && <ErrorBox message={error} onRetry={load} />}
      {notice && <div className="notice notice-good" style={{ marginBottom: 12 }}>{notice}</div>}

      <div className="stat-grid">
        <Stat label="Scheduled" value={fmt(counts.scheduled)} hint="Awaiting execution" tone="info" icon={<ShieldCheck size={17} />} />
        <Stat label="Passed" value={fmt(counts.passed)} hint="Conforming inspections" tone="good" icon={<CheckCircle2 size={17} />} />
        <Stat label="Failed" value={fmt(counts.failed)} hint="Non-conformance found" tone="bad" icon={<XCircle size={17} />} />
        <Stat label="Rejected units" value={fmt(counts.rejected)} hint="In current filter" tone="warn" />
      </div>

      <Card>
        <div className="filter-bar">
          <input className="search-input" placeholder="Search inspection, order or product..." value={search} onChange={(event) => setSearch(event.target.value)} />
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">All statuses</option>
            {inspectionStatuses.map((item) => <option key={item}>{item}</option>)}
          </select>
          <button className="btn btn-small" onClick={load}>Apply</button>
        </div>

        <DataTable
          loading={loading}
          rows={rows}
          empty="No inspections match the current filters."
          columns={[
            {
              key: 'inspection',
              header: 'Inspection',
              render: (row) => (
                <div>
                  <strong className="mono">{row.inspectionNumber}</strong>
                  <div className="tiny">{row.productName}</div>
                </div>
              )
            },
            { key: 'order', header: 'Work order', render: (row) => row.orderNumber || '—' },
            { key: 'type', header: 'Type', render: (row) => <Badge value={row.type} /> },
            { key: 'status', header: 'Status', render: (row) => <Badge value={row.status} /> },
            { key: 'date', header: 'Scheduled', render: (row) => row.scheduledDate },
            { key: 'sample', header: 'Sample', render: (row) => fmt(row.sampleSize) },
            { key: 'rejected', header: 'Rejected', render: (row) => fmt(row.rejectedQuantity) },
            {
              key: 'actions',
              header: 'Actions',
              render: (row) => (
                <div className="button-row">
                  <button className="btn btn-small" onClick={() => openDetail(row)}>
                    <Eye size={11} /> View
                  </button>
                  {canWrite && !['PASSED', 'FAILED', 'CANCELLED'].includes(row.status) && (
                    <button className="btn btn-small btn-good" onClick={() => { setCompleteInspection(row); setFormError(''); }}>
                      Complete
                    </button>
                  )}
                </div>
              )
            }
          ]}
        />
      </Card>

      {scheduleOpen && (
        <Modal title="Schedule quality inspection" onClose={() => setScheduleOpen(false)} wide>
          <form className="form-grid" onSubmit={schedule}>
            <Field label="Work order">
              <select value={scheduleForm.workOrderId} onChange={(event) => setScheduleForm({ ...scheduleForm, workOrderId: event.target.value })}>
                <option value="">Optional</option>
                {workOrders.map((order) => <option key={order.id} value={order.id}>{order.orderNumber} · {order.productName}</option>)}
              </select>
            </Field>
            <Field label="Product" hint="Required when no work order is selected">
              <select value={scheduleForm.productId} onChange={(event) => setScheduleForm({ ...scheduleForm, productId: event.target.value })}>
                <option value="">Optional</option>
                {products.map((product) => <option key={product.id} value={product.id}>{product.code} · {product.name}</option>)}
              </select>
            </Field>
            <Field label="Inspection type">
              <select value={scheduleForm.type} onChange={(event) => setScheduleForm({ ...scheduleForm, type: event.target.value })}>
                {inspectionTypes.map((item) => <option key={item}>{item}</option>)}
              </select>
            </Field>
            <Field label="Scheduled date">
              <input type="date" required value={scheduleForm.scheduledDate} onChange={(event) => setScheduleForm({ ...scheduleForm, scheduledDate: event.target.value })} />
            </Field>
            <Field label="Sample size">
              <input type="number" min="1" required value={scheduleForm.sampleSize} onChange={(event) => setScheduleForm({ ...scheduleForm, sampleSize: event.target.value })} />
            </Field>
            <Field label="Notes">
              <textarea value={scheduleForm.notes} onChange={(event) => setScheduleForm({ ...scheduleForm, notes: event.target.value })} />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setScheduleOpen(false)}>Cancel</button>
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Scheduling...' : 'Schedule inspection'}</button>
            </div>
          </form>
        </Modal>
      )}

      {completeInspection && (
        <Modal title={`Complete inspection · ${completeInspection.inspectionNumber}`} onClose={() => setCompleteInspection(null)}>
          <form className="form-grid" onSubmit={complete}>
            <div className="full notice notice-info">
              {completeInspection.productName} · sample size {completeInspection.sampleSize}
            </div>
            <Field label="Rejected quantity">
              <input type="number" min="0" value={completeForm.rejectedQuantity} onChange={(event) => setCompleteForm({ ...completeForm, rejectedQuantity: event.target.value })} />
            </Field>
            <Field label="Defect category">
              <select value={completeForm.defectCategory} onChange={(event) => setCompleteForm({ ...completeForm, defectCategory: event.target.value })}>
                {defectCategories.map((item) => <option key={item}>{item}</option>)}
              </select>
            </Field>
            <Field label="Notes">
              <textarea value={completeForm.notes} onChange={(event) => setCompleteForm({ ...completeForm, notes: event.target.value })} />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setCompleteInspection(null)}>Cancel</button>
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Completing...' : 'Complete inspection'}</button>
            </div>
          </form>
        </Modal>
      )}

      {detail && (
        <Modal title={`Inspection detail · ${detail.inspectionNumber}`} onClose={() => setDetail(null)} wide>
          <div className="detail-grid">
            <div className="detail-item"><span>Product</span><strong>{detail.productName}</strong></div>
            <div className="detail-item"><span>Work order</span><strong>{detail.orderNumber || '—'}</strong></div>
            <div className="detail-item"><span>Status</span><strong><Badge value={detail.status} /></strong></div>
            <div className="detail-item"><span>Type</span><strong>{detail.type}</strong></div>
            <div className="detail-item"><span>Sample size</span><strong>{fmt(detail.sampleSize)}</strong></div>
            <div className="detail-item"><span>Rejected</span><strong>{fmt(detail.rejectedQuantity)}</strong></div>
          </div>
          <div className="section-gap">
            <h3 style={{ marginBottom: 10 }}>Measured results</h3>
            {detail.results?.length ? (
              <DataTable
                rows={detail.results}
                columns={[
                  { key: 'parameter', header: 'Parameter', render: (row) => row.parameterName },
                  { key: 'value', header: 'Measured', render: (row) => `${fmt(row.measuredValue, 2)} ${row.unit || ''}` },
                  { key: 'range', header: 'Limits', render: (row) => `${fmt(row.minValue, 2)} – ${fmt(row.maxValue, 2)}` },
                  { key: 'result', header: 'Result', render: (row) => <Badge value={row.passed ? 'PASSED' : 'FAILED'} /> }
                ]}
              />
            ) : (
              <div className="notice notice-info">No parameter results recorded for this inspection.</div>
            )}
          </div>
          {detail.notes && <div className="notice notice-info section-gap">{detail.notes}</div>}
        </Modal>
      )}
    </>
  );
}
