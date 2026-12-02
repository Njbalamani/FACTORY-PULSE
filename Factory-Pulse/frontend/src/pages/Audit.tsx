import { useCallback, useEffect, useState } from 'react';
import { ScrollText } from 'lucide-react';
import { api, errorMessage } from '../api';
import type { Page } from '../types';
import { Badge, Card, DataTable, ErrorBox, fmt, PageHeader } from '../components/ui';

interface AuditRow {
  id: number;
  username: string;
  action: string;
  entityType?: string;
  entityId?: string;
  details?: string;
  ipAddress?: string;
  httpMethod: string;
  path: string;
  statusCode: number;
  durationMs: number;
  createdAt: string;
}

export default function Audit() {
  const [rows, setRows] = useState<AuditRow[]>([]);
  const [search, setSearch] = useState('');
  const [username, setUsername] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get<Page<AuditRow>>('/audit', {
        params: { search, username: username || undefined, size: 100, sort: 'createdAt,desc' }
      });
      setRows(data.content);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [search, username]);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <>
      <PageHeader
        title="Audit trail"
        subtitle="Read-only record of mutating API activity, authentication events and request outcomes."
        actions={<button className="btn" onClick={load} disabled={loading}><ScrollText size={14} /> Refresh</button>}
      />
      {error && <ErrorBox message={error} onRetry={load} />}

      <Card>
        <div className="filter-bar">
          <input className="search-input" placeholder="Search action, path or entity..." value={search} onChange={(event) => setSearch(event.target.value)} />
          <input placeholder="Username" value={username} onChange={(event) => setUsername(event.target.value)} />
          <button className="btn btn-small" onClick={load}>Apply</button>
          <span className="tiny" style={{ marginLeft: 'auto' }}>{fmt(rows.length)} entries</span>
        </div>

        <DataTable
          loading={loading}
          rows={rows}
          empty="No audit events recorded yet."
          columns={[
            { key: 'time', header: 'Timestamp', render: (row) => <span className="tiny">{new Date(row.createdAt).toLocaleString()}</span> },
            { key: 'user', header: 'User', render: (row) => <strong>{row.username || 'anonymous'}</strong> },
            { key: 'action', header: 'Action', render: (row) => <Badge value={row.action} /> },
            {
              key: 'request',
              header: 'Request',
              render: (row) => (
                <div>
                  <span className="mono audit-action">{row.httpMethod} {row.path}</span>
                  <div className="tiny">{row.ipAddress || '—'} · {fmt(row.durationMs)} ms</div>
                </div>
              )
            },
            {
              key: 'status',
              header: 'Status',
              render: (row) => (
                <span className={row.statusCode >= 400 ? 'inline-error' : 'success-text'} style={{ marginTop: 0 }}>
                  {row.statusCode || '—'}
                </span>
              )
            },
            { key: 'entity', header: 'Entity', render: (row) => row.entityType ? `${row.entityType}${row.entityId ? ` #${row.entityId}` : ''}` : '—' },
            { key: 'details', header: 'Details', render: (row) => <div className="audit-details">{row.details || '—'}</div> }
          ]}
        />
      </Card>
    </>
  );
}
