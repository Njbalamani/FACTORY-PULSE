import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertTriangle,
  Boxes,
  CheckCircle2,
  ClipboardList,
  Factory,
  Gauge,
  ShieldCheck,
  Timer,
  Wrench
} from 'lucide-react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from 'recharts';
import { api, dateOffset, errorMessage, today } from '../api';
import type { Dashboard as DashboardData, LiveLine } from '../types';
import { Badge, Card, ErrorBox, fmt, PageHeader, Progress, Stat } from '../components/ui';

export default function Dashboard() {
  const [data, setData] = useState<DashboardData | null>(null);
  const [lines, setLines] = useState<LiveLine[]>([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [dashboard, live] = await Promise.all([
        api.get<DashboardData>('/analytics/dashboard', {
          params: { from: dateOffset(-14), to: today() }
        }),
        api.get<LiveLine[]>('/production-lines/live').catch(() => ({ data: [] as LiveLine[] }))
      ]);
      setData(dashboard.data);
      setLines(live.data);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const running = lines.filter((line) => line.status === 'RUNNING').length;
  const alerts = data
    ? [
        { label: 'Machines down', value: data.machinesDown, icon: Factory, link: '/machines', tone: 'bad' },
        { label: 'Low-stock materials', value: data.lowStockItems, icon: Boxes, link: '/inventory', tone: 'warn' },
        { label: 'Pending inspections', value: data.pendingInspections, icon: ShieldCheck, link: '/quality', tone: 'warn' },
        {
          label: 'Open maintenance',
          value: data.openMaintenanceOrders,
          icon: Wrench,
          link: '/maintenance',
          tone: 'info'
        }
      ].filter((alert) => alert.value > 0)
    : [];

  return (
    <>
      <PageHeader
        title="Operations overview"
        subtitle={`Rolling 14-day manufacturing pulse · ${today()}`}
        actions={
          <button className="btn" onClick={load} disabled={loading}>
            <Activity size={14} /> {loading ? 'Refreshing...' : 'Refresh'}
          </button>
        }
      />

      {error && <ErrorBox message={error} onRetry={load} />}

      {data && (
        <>
          <div className="stat-grid">
            <Stat
              label="Total produced"
              value={fmt(data.totalProduced, 0)}
              hint={`${fmt(data.targetAchievementPercentage, 1)}% of plan`}
              tone="info"
              icon={<Gauge size={18} />}
            />
            <Stat
              label="Quality yield"
              value={`${(100 - Number(data.rejectionPercentage || 0)).toFixed(1)}%`}
              hint={`${fmt(data.totalRejected, 0)} rejected · ${fmt(data.defectRatePercentage, 1)}% defect rate`}
              tone={Number(data.rejectionPercentage) > 5 ? 'warn' : 'good'}
              icon={<ShieldCheck size={18} />}
            />
            <Stat
              label="Active work orders"
              value={fmt(data.activeWorkOrders)}
              hint={`${fmt(data.inProgressWorkOrders)} in progress`}
              tone="good"
              icon={<ClipboardList size={18} />}
            />
            <Stat
              label="Machine utilization"
              value={`${fmt(data.machineUtilizationPercentage, 1)}%`}
              hint={`${fmt(data.totalMachines - data.machinesDown)} of ${fmt(data.totalMachines)} available`}
              tone={Number(data.machineUtilizationPercentage) > 70 ? 'good' : 'warn'}
              icon={<Factory size={18} />}
            />
            <Stat
              label="Lines active"
              value={fmt(data.activeLines)}
              hint={`${running} running now in live feed`}
              tone="info"
              icon={<Activity size={18} />}
            />
            <Stat
              label="Downtime"
              value={`${fmt(data.downtimePercentage, 1)}%`}
              hint={`${fmt(data.totalDowntimeMinutes)} minutes recorded`}
              tone={Number(data.downtimePercentage) > 10 ? 'bad' : 'warn'}
              icon={<Timer size={18} />}
            />
            <Stat
              label="Open maintenance"
              value={fmt(data.openMaintenanceOrders)}
              hint={`${fmt(data.machinesDown)} machine${data.machinesDown === 1 ? '' : 's'} down`}
              tone={data.machinesDown > 0 ? 'bad' : 'good'}
              icon={<Wrench size={18} />}
            />
            <Stat
              label="Corrective actions"
              value={fmt(data.openCorrectiveActions)}
              hint={`${fmt(data.pendingInspections)} inspections pending`}
              tone={data.openCorrectiveActions > 0 ? 'warn' : 'good'}
              icon={<CheckCircle2 size={18} />}
            />
          </div>

          <div className="grid-main">
            <Card>
              <div className="card-head">
                <div>
                  <h3>Production trend</h3>
                  <p className="card-sub">Produced vs. rejected vs. planned output by day</p>
                </div>
                <Badge value={data.telemetrySimulated ? 'SIMULATED' : 'LIVE'} />
              </div>
              <div className="chart-wrap">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={data.productionTrend} margin={{ top: 8, right: 6, left: -18, bottom: 0 }}>
                    <defs>
                      <linearGradient id="produced" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#22d3ee" stopOpacity={0.36} />
                        <stop offset="95%" stopColor="#22d3ee" stopOpacity={0.02} />
                      </linearGradient>
                      <linearGradient id="planned" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#3b82f6" stopOpacity={0.2} />
                        <stop offset="95%" stopColor="#3b82f6" stopOpacity={0} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} />
                    <XAxis dataKey="date" tickFormatter={(value) => String(value).slice(5)} tickLine={false} axisLine={false} />
                    <YAxis tickLine={false} axisLine={false} width={52} />
                    <Tooltip
                      contentStyle={{ background: '#0c1a2c', border: '1px solid rgba(148,180,214,.22)', borderRadius: 9 }}
                      labelStyle={{ color: '#8ba1bb', fontSize: 10 }}
                    />
                    <Area type="monotone" dataKey="planned" stroke="#3b82f6" strokeWidth={1.4} fill="url(#planned)" strokeDasharray="4 4" />
                    <Area type="monotone" dataKey="produced" stroke="#22d3ee" strokeWidth={2} fill="url(#produced)" />
                    <Area type="monotone" dataKey="rejected" stroke="#f87171" strokeWidth={1.4} fill="transparent" />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </Card>

            <Card>
              <div className="card-head">
                <div>
                  <h3>Attention required</h3>
                  <p className="card-sub">Open operational exceptions</p>
                </div>
                <AlertTriangle size={16} color="var(--amber)" />
              </div>
              {alerts.length ? (
                <div className="kpi-list">
                  {alerts.map((alert) => {
                    const Icon = alert.icon;
                    return (
                      <Link key={alert.label} to={alert.link} className="kpi-row" style={{ gridTemplateColumns: '28px 1fr auto' }}>
                        <Icon size={16} color={`var(--${alert.tone === 'bad' ? 'red' : alert.tone === 'warn' ? 'amber' : 'cyan'})`} />
                        <span>{alert.label}</span>
                        <strong>{fmt(alert.value)}</strong>
                      </Link>
                    );
                  })}
                </div>
              ) : (
                <div className="notice notice-good">No open exceptions. The plant is within thresholds.</div>
              )}

              <div className="section-gap">
                <h3 style={{ marginBottom: 10 }}>Live line state</h3>
                <div className="kpi-list">
                  {lines.slice(0, 4).map((line) => (
                    <div key={line.lineId}>
                      <div className="kpi-row">
                        <span>
                          {line.name} <Badge value={line.status} />
                        </span>
                        <strong>{fmt(line.efficiencyPercentage, 0)}%</strong>
                      </div>
                      <div className="kpi-bar">
                        <div style={{ width: `${Math.min(100, Number(line.efficiencyPercentage) || 0)}%` }} />
                      </div>
                    </div>
                  ))}
                  {!lines.length && <div className="tiny">Live line feed requires LINE_READ permission.</div>}
                </div>
              </div>
            </Card>
          </div>

          <div className="grid-3 section-gap">
            <Card>
              <div className="card-head">
                <div>
                  <h3>Line performance</h3>
                  <p className="card-sub">Output and defect rate</p>
                </div>
              </div>
              <div className="chart-wrap" style={{ height: 210 }}>
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={data.linePerformance} margin={{ top: 5, right: 5, left: -22, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} />
                    <XAxis dataKey="lineName" tickLine={false} axisLine={false} />
                    <YAxis tickLine={false} axisLine={false} />
                    <Tooltip contentStyle={{ background: '#0c1a2c', border: '1px solid rgba(148,180,214,.22)', borderRadius: 9 }} />
                    <Bar dataKey="produced" radius={[5, 5, 0, 0]}>
                      {data.linePerformance.map((entry, index) => (
                        <Cell key={entry.lineId} fill={index % 2 === 0 ? '#22d3ee' : '#3b82f6'} />
                      ))}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </Card>

            <Card>
              <div className="card-head">
                <div>
                  <h3>Shift performance</h3>
                  <p className="card-sub">Produced quantity by shift</p>
                </div>
              </div>
              <div className="kpi-list">
                {data.shiftPerformance.map((shift) => (
                  <div key={shift.shiftCode}>
                    <div className="kpi-row">
                      <span>{shift.shiftName}</span>
                      <strong>{fmt(shift.produced, 0)}</strong>
                    </div>
                    <div className="kpi-bar">
                      <div style={{ width: `${Math.min(100, Number(shift.defectRatePercentage) * 8 + 20)}%`, background: 'linear-gradient(90deg,#2563eb,#a78bfa)' }} />
                    </div>
                  </div>
                ))}
                {!data.shiftPerformance.length && <div className="tiny">No shift output in this period.</div>}
              </div>
            </Card>

            <Card>
              <div className="card-head">
                <div>
                  <h3>Top downtime machines</h3>
                  <p className="card-sub">Minutes lost in period</p>
                </div>
              </div>
              {data.topDowntimeMachines.length ? (
                <div className="kpi-list">
                  {data.topDowntimeMachines.map((machine) => (
                    <div key={machine.machineId}>
                      <div className="kpi-row">
                        <span>{machine.machineName}</span>
                        <strong>{fmt(machine.downtimeMinutes)} min</strong>
                      </div>
                      <div className="kpi-bar">
                        <div
                          style={{
                            width: `${Math.min(100, (Number(machine.downtimeMinutes) / Math.max(1, Number(data.topDowntimeMachines[0]?.downtimeMinutes || 1))) * 100)}%`,
                            background: 'linear-gradient(90deg,#d97706,#f87171)'
                          }}
                        />
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="notice notice-good">No downtime recorded in this period.</div>
              )}
            </Card>
          </div>

          <Card className="section-gap">
            <div className="card-head">
              <div>
                <h3>Live production lines</h3>
                <p className="card-sub">Last simulator snapshot · telemetry is explicitly simulated</p>
              </div>
              <div className="flex-between">
                <Badge value={`${running} running`} />
                <Badge value="SIMULATED" />
              </div>
            </div>
            <div className="grid-3">
              {lines.map((line) => (
                <div className="line-card" key={line.lineId}>
                  <div className="flex-between">
                    <h4>{line.name}</h4>
                    <Badge value={line.status} />
                  </div>
                  <span className="tiny">{line.code} · {line.machineCount} machines</span>
                  <Progress value={line.efficiencyPercentage} tone={Number(line.efficiencyPercentage) > 80 ? 'good' : 'warn'} />
                  <div className="line-meta">
                    <div>
                      <span>Produced</span>
                      <strong>{fmt(line.producedToday, 0)}</strong>
                    </div>
                    <div>
                      <span>Rejected</span>
                      <strong>{fmt(line.rejectedToday, 0)}</strong>
                    </div>
                    <div>
                      <span>Running</span>
                      <strong>{line.runningMachines}/{line.machineCount}</strong>
                    </div>
                  </div>
                </div>
              ))}
              {!lines.length && <div className="tiny">No live line snapshots available.</div>}
            </div>
          </Card>
        </>
      )}

      {!data && !error && <div className="table-loading">Loading plant telemetry...</div>}
    </>
  );
}
