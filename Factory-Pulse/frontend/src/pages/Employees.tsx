import { useCallback, useEffect, useMemo, useState } from 'react';
import { CalendarClock, UserCheck, Users, UserX } from 'lucide-react';
import { api, errorMessage } from '../api';
import type { Employee, Page } from '../types';
import { Badge, Card, DataTable, ErrorBox, fmt, PageHeader, Stat } from '../components/ui';

const employeeStatuses = ['ACTIVE', 'INACTIVE', 'ON_LEAVE', 'TERMINATED'];

export default function Employees() {
  const [rows, setRows] = useState<Employee[]>([]);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get<Page<Employee>>('/employees', {
        params: { search, status: status || undefined, size: 100, sort: 'employeeCode' }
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
      active: rows.filter((row) => row.status === 'ACTIVE').length,
      leave: rows.filter((row) => row.status === 'ON_LEAVE').length,
      inactive: rows.filter((row) => row.status !== 'ACTIVE').length,
      departments: new Set(rows.map((row) => row.departmentName).filter(Boolean)).size
    }),
    [rows]
  );

  return (
    <>
      <PageHeader title="People & shifts" subtitle="Workforce directory, department assignment and default shift coverage." />
      {error && <ErrorBox message={error} onRetry={load} />}

      <div className="stat-grid">
        <Stat label="Total employees" value={fmt(rows.length)} hint={`${counts.departments} departments`} tone="info" icon={<Users size={17} />} />
        <Stat label="Active" value={fmt(counts.active)} hint="Available for assignment" tone="good" icon={<UserCheck size={17} />} />
        <Stat label="On leave" value={fmt(counts.leave)} hint="Temporarily unavailable" tone="warn" icon={<CalendarClock size={17} />} />
        <Stat label="Inactive" value={fmt(counts.inactive)} hint="Inactive or terminated" tone="bad" icon={<UserX size={17} />} />
      </div>

      <Card>
        <div className="filter-bar">
          <input className="search-input" placeholder="Search name, code, email or designation..." value={search} onChange={(event) => setSearch(event.target.value)} />
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">All statuses</option>
            {employeeStatuses.map((item) => <option key={item}>{item}</option>)}
          </select>
          <button className="btn btn-small" onClick={load}>Apply</button>
        </div>

        <DataTable
          loading={loading}
          rows={rows}
          empty="No employees match the current filters."
          columns={[
            {
              key: 'employee',
              header: 'Employee',
              render: (row) => (
                <div>
                  <strong>{row.fullName}</strong>
                  <div className="tiny">{row.employeeCode} · {row.designation || 'No designation'}</div>
                </div>
              )
            },
            { key: 'department', header: 'Department', render: (row) => row.departmentName || '—' },
            { key: 'shift', header: 'Default shift', render: (row) => row.defaultShiftName || '—' },
            { key: 'email', header: 'Email', render: (row) => <span className="tiny">{row.email}</span> },
            { key: 'phone', header: 'Phone', render: (row) => row.phone || '—' },
            { key: 'username', header: 'Login', render: (row) => row.username ? <span className="mono">{row.username}</span> : '—' },
            { key: 'hire', header: 'Hire date', render: (row) => row.hireDate },
            { key: 'status', header: 'Status', render: (row) => <Badge value={row.status} /> }
          ]}
        />
      </Card>
    </>
  );
}
