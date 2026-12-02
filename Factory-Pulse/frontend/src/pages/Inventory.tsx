import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { ArrowDownToLine, Boxes, PackageSearch, SlidersHorizontal } from 'lucide-react';
import { api, errorMessage } from '../api';
import { useAuth } from '../auth';
import type { InventoryTransaction, Material, Page } from '../types';
import { Badge, Card, DataTable, ErrorBox, Field, fmt, Modal, PageHeader, Stat } from '../components/ui';

export default function Inventory() {
  const { can } = useAuth();
  const canWrite = can('INVENTORY_WRITE');
  const [materials, setMaterials] = useState<Material[]>([]);
  const [transactions, setTransactions] = useState<InventoryTransaction[]>([]);
  const [tab, setTab] = useState<'materials' | 'transactions'>('materials');
  const [search, setSearch] = useState('');
  const [lowStockOnly, setLowStockOnly] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [stockMaterial, setStockMaterial] = useState<Material | null>(null);
  const [adjustMaterial, setAdjustMaterial] = useState<Material | null>(null);
  const [stockForm, setStockForm] = useState({ quantity: '50', reference: '', notes: '' });
  const [adjustForm, setAdjustForm] = useState({ newQuantity: '0', reason: '' });
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [materialPage, transactionPage] = await Promise.all([
        api.get<Page<Material>>('/materials', {
          params: { search, lowStock: lowStockOnly, size: 100, sort: 'name' }
        }),
        api.get<Page<InventoryTransaction>>('/inventory/transactions', { params: { size: 60, sort: 'transactionTime,desc' } })
      ]);
      setMaterials(materialPage.data.content);
      setTransactions(transactionPage.data.content);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [search, lowStockOnly]);

  useEffect(() => {
    load();
  }, [load]);

  const stats = useMemo(
    () => ({
      skus: materials.length,
      low: materials.filter((material) => material.lowStock).length,
      value: materials.reduce((sum, material) => sum + Number(material.quantityOnHand) * Number(material.unitCost), 0),
      received: transactions.filter((tx) => tx.type === 'STOCK_IN' || tx.type === 'RECEIPT').reduce((sum, tx) => sum + Number(tx.quantity), 0)
    }),
    [materials, transactions]
  );

  async function stockIn(event: FormEvent) {
    event.preventDefault();
    if (!stockMaterial) return;
    setBusy(true);
    setFormError('');
    try {
      await api.post('/inventory/stock-in', {
        materialId: stockMaterial.id,
        quantity: Number(stockForm.quantity),
        reference: stockForm.reference || undefined,
        notes: stockForm.notes || undefined
      });
      setStockMaterial(null);
      setStockForm({ quantity: '50', reference: '', notes: '' });
      setNotice(`Stock received for ${stockMaterial.name}`);
      window.setTimeout(() => setNotice(''), 3500);
      await load();
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function adjust(event: FormEvent) {
    event.preventDefault();
    if (!adjustMaterial) return;
    setBusy(true);
    setFormError('');
    try {
      await api.post('/inventory/adjust', {
        materialId: adjustMaterial.id,
        newQuantity: Number(adjustForm.newQuantity),
        reason: adjustForm.reason
      });
      setAdjustMaterial(null);
      setAdjustForm({ newQuantity: '0', reason: '' });
      setNotice(`Stock adjusted for ${adjustMaterial.name}`);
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
        title="Inventory"
        subtitle="Raw-material stock, reorder exposure and immutable inventory transaction history."
        actions={
          <button className="btn" onClick={load} disabled={loading}>
            <PackageSearch size={14} /> Refresh
          </button>
        }
      />

      {error && <ErrorBox message={error} onRetry={load} />}
      {notice && <div className="notice notice-good" style={{ marginBottom: 12 }}>{notice}</div>}

      <div className="stat-grid">
        <Stat label="Active SKUs" value={fmt(stats.skus)} hint="Materials in current filter" tone="info" icon={<Boxes size={17} />} />
        <Stat label="Low stock" value={fmt(stats.low)} hint="At or below reorder level" tone={stats.low ? 'bad' : 'good'} />
        <Stat label="Inventory value" value={`$${fmt(stats.value, 0)}`} hint="On-hand × unit cost" tone="good" />
        <Stat label="Recent receipts" value={fmt(stats.received)} hint="Units in latest transactions" tone="warn" icon={<ArrowDownToLine size={17} />} />
      </div>

      <Card>
        <div className="filter-bar">
          <div className="button-row" style={{ marginRight: 8 }}>
            <button className={`btn btn-small ${tab === 'materials' ? 'btn-primary' : ''}`} onClick={() => setTab('materials')}>Materials</button>
            <button className={`btn btn-small ${tab === 'transactions' ? 'btn-primary' : ''}`} onClick={() => setTab('transactions')}>Transactions</button>
          </div>
          {tab === 'materials' && (
            <>
              <input className="search-input" placeholder="Search code, name or category..." value={search} onChange={(event) => setSearch(event.target.value)} />
              <label className="flex-between tiny" style={{ gap: 6 }}>
                <input type="checkbox" checked={lowStockOnly} onChange={(event) => setLowStockOnly(event.target.checked)} style={{ width: 14 }} />
                Low stock only
              </label>
            </>
          )}
        </div>

        {tab === 'materials' ? (
          <DataTable
            loading={loading}
            rows={materials}
            empty="No materials match the current filters."
            columns={[
              {
                key: 'material',
                header: 'Material',
                render: (row) => (
                  <div>
                    <strong className="mono">{row.code}</strong>
                    <div className="tiny">{row.name} · {row.category}</div>
                  </div>
                )
              },
              { key: 'supplier', header: 'Supplier', render: (row) => row.supplierName || '—' },
              {
                key: 'stock',
                header: 'On hand',
                render: (row) => (
                  <div>
                    <strong>{fmt(row.quantityOnHand, 2)} {row.unit}</strong>
                    <div className="tiny">Reorder at {fmt(row.reorderLevel, 2)}</div>
                  </div>
                )
              },
              { key: 'value', header: 'Unit cost', render: (row) => `$${fmt(row.unitCost, 2)}` },
              { key: 'location', header: 'Location', render: (row) => row.storageLocation || '—' },
              { key: 'status', header: 'Status', render: (row) => <Badge value={row.lowStock ? 'LOW' : row.active ? 'IN_STOCK' : 'OFFLINE'} /> },
              {
                key: 'actions',
                header: 'Actions',
                render: (row) =>
                  canWrite ? (
                    <div className="button-row">
                      <button className="btn btn-small btn-good" onClick={() => { setStockMaterial(row); setStockForm({ quantity: '50', reference: '', notes: '' }); setFormError(''); }}>
                        <ArrowDownToLine size={11} /> Stock in
                      </button>
                      <button className="btn btn-small" onClick={() => { setAdjustMaterial(row); setAdjustForm({ newQuantity: String(row.quantityOnHand), reason: '' }); setFormError(''); }}>
                        <SlidersHorizontal size={11} /> Adjust
                      </button>
                    </div>
                  ) : (
                    <span className="tiny">Read only</span>
                  )
              }
            ]}
          />
        ) : (
          <DataTable
            loading={loading}
            rows={transactions}
            empty="No inventory transactions recorded."
            columns={[
              { key: 'time', header: 'Time', render: (row) => new Date(row.transactionTime).toLocaleString() },
              { key: 'material', header: 'Material', render: (row) => <><strong className="mono">{row.materialCode}</strong><div className="tiny">{row.materialName}</div></> },
              { key: 'type', header: 'Type', render: (row) => <Badge value={row.type} /> },
              { key: 'quantity', header: 'Quantity', render: (row) => `${fmt(row.quantity, 2)} ${row.unit}` },
              { key: 'before', header: 'Before', render: (row) => fmt(row.quantityBefore, 2) },
              { key: 'after', header: 'After', render: (row) => fmt(row.quantityAfter, 2) },
              { key: 'reference', header: 'Reference', render: (row) => row.referenceType || row.referenceId || '—' },
              { key: 'by', header: 'Performed by', render: (row) => row.performedBy || 'System' }
            ]}
          />
        )}
      </Card>

      {stockMaterial && (
        <Modal title={`Stock in · ${stockMaterial.name}`} onClose={() => setStockMaterial(null)}>
          <form className="form-grid" onSubmit={stockIn}>
            <div className="full notice notice-info">
              Current stock: {fmt(stockMaterial.quantityOnHand, 2)} {stockMaterial.unit} · reorder level {fmt(stockMaterial.reorderLevel, 2)}
            </div>
            <Field label={`Quantity (${stockMaterial.unit})`}>
              <input type="number" min="0.001" step="0.001" required value={stockForm.quantity} onChange={(event) => setStockForm({ ...stockForm, quantity: event.target.value })} />
            </Field>
            <Field label="Reference">
              <input value={stockForm.reference} onChange={(event) => setStockForm({ ...stockForm, reference: event.target.value })} placeholder="PO number / delivery note" />
            </Field>
            <Field label="Notes">
              <textarea value={stockForm.notes} onChange={(event) => setStockForm({ ...stockForm, notes: event.target.value })} />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setStockMaterial(null)}>Cancel</button>
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Posting...' : 'Post stock receipt'}</button>
            </div>
          </form>
        </Modal>
      )}

      {adjustMaterial && (
        <Modal title={`Adjust stock · ${adjustMaterial.name}`} onClose={() => setAdjustMaterial(null)}>
          <form className="form-grid" onSubmit={adjust}>
            <div className="full notice notice-warn">
              Adjustments are auditable. Current on-hand is {fmt(adjustMaterial.quantityOnHand, 2)} {adjustMaterial.unit}.
            </div>
            <Field label={`New quantity (${adjustMaterial.unit})`}>
              <input type="number" min="0" step="0.001" required value={adjustForm.newQuantity} onChange={(event) => setAdjustForm({ ...adjustForm, newQuantity: event.target.value })} />
            </Field>
            <Field label="Reason">
              <input required value={adjustForm.reason} onChange={(event) => setAdjustForm({ ...adjustForm, reason: event.target.value })} placeholder="Cycle count correction" />
            </Field>
            {formError && <div className="inline-error full">{formError}</div>}
            <div className="form-actions">
              <button type="button" className="btn" onClick={() => setAdjustMaterial(null)}>Cancel</button>
              <button className="btn btn-primary" disabled={busy}>{busy ? 'Adjusting...' : 'Apply adjustment'}</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
