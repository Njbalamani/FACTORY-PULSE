import { useCallback, useEffect, useState } from 'react';
import { BarChart3, Download, Gauge, ShieldCheck, Timer } from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from 'recharts';
import { api, dateOffset, errorMessage, today } from '../api';
import type { DefectKpi } from '../types';
import { Badge, Card, DataTable, ErrorBox, fmt, PageHeader, Stat } from '../components/ui';

interface QualityReport {
  totalInspections: number;
  passed: number;
  failed: number;
  scheduled: number;
  passRatePercentage: number;
  rejectedQuantity: number;
  defectRatePercentage: number;
  defects: DefectKpi[];
}

interface MachineUtilization {
  machineId: number;
  machineCode: string;
  machineName: string;
  lineName?: string;
  status: string;
  downtimeMinutes: number;
  utilizationPercentage: number;
}

interface ShiftRow {
  shiftCode: string;
  shiftName: string;
  produced: number;
  rejected: number;
  rejectionPercentage: number;
  attendancePresent: number;
  attendanceTotal: number;
}

interface MaterialRow {
  materialId: number;
  materialCode: string;
  materialName: string;
  unit: string;
  consumedQuantity: number;
}

interface TrendPoint {
  date: string;
  produced: number;
  rejected: number;
  planned: number;
}

interface MonthlyReport {
  year: number;
  month: number;
  totalProduced: number;
  totalRejected: number;
  totalPlanned: number;
  targetAchievementPercentage: number;
  rejectionPercentage: number;
  defectRatePercentage: number;
  downtimePercentage: number;
  machineUtilizationPercentage: number;
  completedWorkOrders: number;
  qualityInspections: number;
  qualityFailures: number;
  dailyTrend: TrendPoint[];
}

export default function Analytics() {
  const [days, setDays] = useState(30);
  const [quality, setQuality] = useState<QualityReport | null>(null);
  const [machines, setMachines] = useState<MachineUtilization[]>([]);
  const [shifts, setShifts] = useState<ShiftRow[]>([]);
  const [materials, setMaterials] = useState<MaterialRow[]>([]);
  const [monthly, setMonthly] = useState<MonthlyReport | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    const range = { from: dateOffset(-days), to: today() };
    try {
      const [qualityResponse, machineResponse, shiftResponse, materialResponse, monthlyResponse] = await Promise.all([
        api.get<QualityReport>('/analytics/quality', { params: range }),
        api.get<MachineUtilization[]>('/analytics/machines', { params: range }),
        api.get<ShiftRow[]>('/analytics/shifts', { params: range }),
        api.get<MaterialRow[]>('/analytics/materials', { params: range }),
        api.get<MonthlyReport>('/analytics/monthly')
      ]);
      setQuality(qualityResponse.data);
      setMachines(machineResponse.data);
      setShifts(shiftResponse.data);
      setMaterials(materialResponse.data);
      setMonthly(monthlyResponse.data);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [days]);

  useEffect(() => {
    load();
  }, [load]);

  function exportCsv() {
    if (!quality) return;
    const lines = [
      ['Metric', 'Value'],
      ['Period', `${dateOffset(-days)} to ${today()}`],
      ['Inspections', String(quality.totalInspections)],
      ['Passed', String(quality.passed)],
      ['Failed', String(quality.failed)],
      ['Pass rate %', String(quality.passRatePercentage)],
      ['Rejected quantity', String(quality.rejectedQuantity)],
      ['Defect rate %', String(quality.defectRatePercentage)]
    ];
    const blob = new Blob([lines.map((line) => line.join(',')).join('\n')], { type: 'text/csv' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `factorypulse-quality-${today()}.csv`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  return (
    <>
      <PageHeader
        title="Analytics & reports"
        subtitle="Quality, machine utilization, shift performance and material consumption — calculated from recorded transactions."
        actions={
          <>
            <select value={days} onChange={(event) => setDays(Number(event.target.value))} style={{ width: 140 }}>
              <option value={7}>Last 7 days</option>
              <option value={30}>Last 30 days</option>
              <option value={90}>Last 90 days</option>
            </select>
            <button className="btn" onClick={exportCsv} disabled={!quality}>
              <Download size={14} /> Export CSV
            </button>
          </>
        }
      />

      {error && <ErrorBox message={error} onRetry={load} />}

      {quality && (
        <div className="stat-grid">
          <Stat label="Quality pass rate" value={`${fmt(quality.passRatePercentage, 1)}%`} hint={`${fmt(quality.passed)} passed / ${fmt(quality.failed)} failed`} tone={Number(quality.passRatePercentage) >= 95 ? 'good' : 'warn'} icon={<ShieldCheck size={17} />} />
          <Stat label="Defect rate" value={`${fmt(quality.defectRatePercentage, 2)}%`} hint={`${fmt(quality.rejectedQuantity)} rejected units`} tone={Number(quality.defectRatePercentage) > 3 ? 'bad' : 'good'} />
          <Stat label="Inspections" value={fmt(quality.totalInspections)} hint={`${fmt(quality.scheduled)} still scheduled`} tone="info" icon={<BarChart3 size={17} />} />
          <Stat label="Machine availability" value={`${fmt(monthly?.machineUtilizationPercentage, 1)}%`} hint={`Downtime ${fmt(monthly?.downtimePercentage, 1)}% this month`} tone="warn" icon={<Gauge size={17} />} />
        </div>
      )}

      <div className="grid-2">
        <Card>
          <div className="card-head">
            <div>
              <h3>Defect breakdown</h3>
              <p className="card-sub">Occurrences by defect category</p>
            </div>
            <Badge value={`${days} days`} />
          </div>
          {quality?.defects?.length ? (
            <div className="chart-wrap">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={quality.defects} margin={{ top: 8, right: 8, left: -20, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" vertical={false} />
                  <XAxis dataKey="category" tickLine={false} axisLine={false} />
                  <YAxis tickLine={false} axisLine={false} />
                  <Tooltip contentStyle={{ background: '#0c1a2c', border: '1px solid rgba(148,180,214,.22)', borderRadius: 9 }} />
                  <Bar dataKey="occurrences" radius={[5, 5, 0, 0]}>
                    {quality.defects.map((entry, index) => (
                      <Cell key={entry.category} fill={['#22d3ee', '#3b82f6', '#a78bfa', '#fbbf24', '#f87171', '#34d399', '#60a5fa', '#f472b6'][index % 8]} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <div className="empty-state compact">No defects recorded in this period.</div>
          )}
        </Card>

        <Card>
          <div className="card-head">
            <div>
              <h3>Machine utilization</h3>
              <p className="card-sub">Uptime percentage by asset</p>
            </div>
            <Timer size={16} color="var(--cyan)" />
          </div>
          {machines.length ? (
            <div className="chart-wrap">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={machines} layout="vertical" margin={{ top: 4, right: 18, left: 20, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" horizontal={false} />
                  <XAxis type="number" domain={[0, 100]} tickLine={false} axisLine={false} />
                  <YAxis type="category" dataKey="machineCode" width={58} tickLine={false} axisLine={false} />
                  <Tooltip contentStyle={{ background: '#0c1a2c', border: '1px solid rgba(148,180,214,.22)', borderRadius: 9 }} />
                  <Bar dataKey="utilizationPercentage" radius={[0, 5, 5, 0]} fill="#22d3ee" />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <div className="empty-state compact">No machine utilization data.</div>
          )}
        </Card>
      </div>

      {monthly && (
        <Card className="section-gap">
          <div className="card-head">
            <div>
              <h3>Monthly operating report · {monthly.month}/{monthly.year}</h3>
              <p className="card-sub">Production, quality and maintenance summary</p>
            </div>
            <Badge value="MONTHLY" />
          </div>
          <div className="stat-grid" style={{ marginBottom: 8 }}>
            <Stat label="Produced" value={fmt(monthly.totalProduced)} hint={`${fmt(monthly.targetAchievementPercentage, 1)}% of plan`} tone="info" />
            <Stat label="Completed orders" value={fmt(monthly.completedWorkOrders)} hint="Closed this month" tone="good" />
            <Stat label="Rejection" value={`${fmt(monthly.rejectionPercentage, 2)}%`} hint={`${fmt(monthly.totalRejected)} rejected`} tone={Number(monthly.rejectionPercentage) > 3 ? 'bad' : 'good'} />
            <Stat label="Quality failures" value={fmt(monthly.qualityFailures)} hint={`${fmt(monthly.qualityInspections)} inspections`} tone="warn" />
          </div>
          {monthly.dailyTrend?.length > 0 && (
            <div className="chart-wrap" style={{ height: 230 }}>
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={monthly.dailyTrend} margin={{ top: 8, right: 8, left: -20, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" vertical={false} />
                  <XAxis dataKey="date" tickFormatter={(value) => String(value).slice(5)} tickLine={false} axisLine={false} />
                  <YAxis tickLine={false} axisLine={false} />
                  <Tooltip contentStyle={{ background: '#0c1a2c', border: '1px solid rgba(148,180,214,.22)', borderRadius: 9 }} />
                  <Line type="monotone" dataKey="produced" stroke="#22d3ee" strokeWidth={2} dot={false} />
                  <Line type="monotone" dataKey="rejected" stroke="#f87171" strokeWidth={1.4} dot={false} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>
      )}

      <div className="grid-2 section-gap">
        <Card>
          <div className="card-head">
            <div>
              <h3>Shift performance</h3>
              <p className="card-sub">Output, rejection and attendance</p>
            </div>
          </div>
          <DataTable
            loading={loading}
            rows={shifts}
            empty="No shift data for this period."
            columns={[
              { key: 'shift', header: 'Shift', render: (row) => <><strong>{row.shiftName}</strong><div className="tiny">{row.shiftCode}</div></> },
              { key: 'produced', header: 'Produced', render: (row) => fmt(row.produced, 0) },
              { key: 'rejected', header: 'Rejected', render: (row) => fmt(row.rejected, 0) },
              { key: 'rejection', header: 'Rejection', render: (row) => `${fmt(row.rejectionPercentage, 2)}%` },
              { key: 'attendance', header: 'Attendance', render: (row) => `${fmt(row.attendancePresent)} / ${fmt(row.attendanceTotal)}` }
            ]}
          />
        </Card>

        <Card>
          <div className="card-head">
            <div>
              <h3>Material consumption</h3>
              <p className="card-sub">Highest consumption in period</p>
            </div>
          </div>
          <DataTable
            loading={loading}
            rows={materials}
            empty="No material consumption recorded."
            columns={[
              { key: 'material', header: 'Material', render: (row) => <><strong className="mono">{row.materialCode}</strong><div className="tiny">{row.materialName}</div></> },
              { key: 'quantity', header: 'Consumed', render: (row) => `${fmt(row.consumedQuantity, 2)} ${row.unit}` }
            ]}
          />
        </Card>
      </div>
    </>
  );
}
