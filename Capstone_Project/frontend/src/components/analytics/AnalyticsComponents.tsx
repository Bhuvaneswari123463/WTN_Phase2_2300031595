import { useState, type ReactNode } from 'react';
import { Calendar, Download, Loader2 } from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import type { DateRangeParams } from '../../api/analyticsApi';

export const ANALYTICS_COLORS = ['#4f46e5', '#10b981', '#0ea5e9', '#f59e0b', '#ef4444', '#64748b'];

export function AnalyticsCard({
  title,
  subtitle,
  action,
  children,
}: {
  title: string;
  subtitle?: string;
  action?: ReactNode;
  children: ReactNode;
}) {
  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
      <div className="mb-4 flex flex-wrap items-start justify-between gap-2">
        <div>
          <h3 className="text-sm font-bold text-slate-900">{title}</h3>
          {subtitle && <p className="mt-0.5 text-xs text-slate-500">{subtitle}</p>}
        </div>
        {action}
      </div>
      {children}
    </section>
  );
}

export function ChartEmptyState({ message = 'No recorded data for the selected range yet.' }: { message?: string }) {
  return (
    <div className="flex h-56 items-center justify-center rounded-xl border border-dashed border-slate-200 bg-slate-50/70 px-4 text-center text-xs text-slate-500">
      {message}
    </div>
  );
}

export function AnalyticsSkeleton() {
  return (
    <div className="space-y-6 animate-pulse" aria-label="Loading analytics">
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {[1, 2, 3, 4].map((i) => (
          <div key={i} className="h-24 rounded-2xl border border-slate-200 bg-white" />
        ))}
      </div>
      <div className="grid gap-5 lg:grid-cols-2">
        <div className="h-72 rounded-2xl border border-slate-200 bg-white" />
        <div className="h-72 rounded-2xl border border-slate-200 bg-white" />
      </div>
    </div>
  );
}

export type PresetKey = '7d' | '30d' | '90d' | 'year' | 'all' | 'custom';

function computePreset(preset: PresetKey): DateRangeParams {
  if (preset === 'all' || preset === 'custom') return {};
  const end = new Date();
  const start = new Date(end);
  if (preset === '7d') start.setUTCDate(end.getUTCDate() - 6);
  else if (preset === '30d') start.setUTCDate(end.getUTCDate() - 29);
  else if (preset === '90d') start.setUTCDate(end.getUTCDate() - 89);
  else if (preset === 'year') start.setUTCFullYear(end.getUTCFullYear() - 1);
  return {
    startDate: start.toISOString().slice(0, 10),
    endDate: end.toISOString().slice(0, 10),
  };
}

export function DateRangeFilter({
  value,
  onChange,
}: {
  value: { preset: PresetKey; range: DateRangeParams };
  onChange: (next: { preset: PresetKey; range: DateRangeParams }) => void;
}) {
  const presets: { key: PresetKey; label: string }[] = [
    { key: '7d', label: '7D' },
    { key: '30d', label: '30D' },
    { key: '90d', label: '90D' },
    { key: 'year', label: '1Y' },
    { key: 'all', label: 'All Time' },
    { key: 'custom', label: 'Custom' },
  ];

  return (
    <div className="flex flex-wrap items-center gap-2">
      <div className="inline-flex items-center gap-1 rounded-xl border border-slate-200 bg-white p-1 shadow-xs">
        <Calendar className="ml-1.5 h-3.5 w-3.5 text-slate-400" aria-hidden="true" />
        {presets.map((p) => {
          const active = value.preset === p.key;
          return (
            <button
              key={p.key}
              type="button"
              onClick={() => onChange({ preset: p.key, range: p.key === 'custom' ? value.range : computePreset(p.key) })}
              className={`rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                active ? 'bg-indigo-600 text-white' : 'text-slate-600 hover:bg-slate-100'
              }`}
            >
              {p.label}
            </button>
          );
        })}
      </div>
      {value.preset === 'custom' && (
        <div className="flex flex-wrap items-center gap-2">
          <input
            type="date"
            aria-label="Start date"
            value={value.range.startDate ?? ''}
            onChange={(e) => onChange({ preset: 'custom', range: { ...value.range, startDate: e.target.value || undefined } })}
            className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700"
          />
          <span className="text-xs text-slate-400">to</span>
          <input
            type="date"
            aria-label="End date"
            value={value.range.endDate ?? ''}
            onChange={(e) => onChange({ preset: 'custom', range: { ...value.range, endDate: e.target.value || undefined } })}
            className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700"
          />
        </div>
      )}
    </div>
  );
}

export function ReportExportButton({
  label,
  onExport,
}: {
  label: string;
  onExport: () => Promise<void>;
}) {
  const [loading, setLoading] = useState(false);

  const handleClick = async () => {
    setLoading(true);
    try {
      await onExport();
    } finally {
      setLoading(false);
    }
  };

  return (
    <button
      type="button"
      onClick={handleClick}
      disabled={loading}
      className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-indigo-300 hover:bg-indigo-50 hover:text-indigo-700 disabled:opacity-60"
    >
      {loading ? <Loader2 className="h-3.5 w-3.5 animate-spin" aria-hidden="true" /> : <Download className="h-3.5 w-3.5" aria-hidden="true" />}
      {label}
    </button>
  );
}

export function AnalyticsDonutChart({
  data,
  emptyMessage,
}: {
  data: { label: string; value: number }[];
  emptyMessage?: string;
}) {
  const filtered = data.filter((d) => d.value > 0);
  if (filtered.length === 0) return <ChartEmptyState message={emptyMessage} />;

  return (
    <div className="h-60 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            data={filtered}
            dataKey="value"
            nameKey="label"
            cx="50%"
            cy="50%"
            innerRadius={52}
            outerRadius={82}
            paddingAngle={2}
          >
            {filtered.map((_, idx) => (
              <Cell key={idx} fill={ANALYTICS_COLORS[idx % ANALYTICS_COLORS.length]} />
            ))}
          </Pie>
          <Tooltip contentStyle={{ borderRadius: 12, borderColor: '#e2e8f0', fontSize: 12 }} />
          <Legend wrapperStyle={{ fontSize: 12 }} />
        </PieChart>
      </ResponsiveContainer>
    </div>
  );
}

export function AnalyticsBarChart({
  data,
  xKey,
  bars,
  horizontal = false,
  unit = '',
  emptyMessage,
}: {
  data: object[];
  xKey: string;
  bars: { key: string; name: string; color?: string }[];
  horizontal?: boolean;
  unit?: string;
  emptyMessage?: string;
}) {
  if (!data || data.length === 0) return <ChartEmptyState message={emptyMessage} />;

  return (
    <div className="h-64 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart
          data={data}
          layout={horizontal ? 'vertical' : 'horizontal'}
          margin={{ top: 8, right: 16, left: horizontal ? 16 : 0, bottom: 8 }}
        >
          <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
          {horizontal ? (
            <>
              <XAxis type="number" tick={{ fontSize: 11, fill: '#64748b' }} unit={unit} />
              <YAxis type="category" dataKey={xKey} width={110} tick={{ fontSize: 11, fill: '#334155' }} />
            </>
          ) : (
            <>
              <XAxis dataKey={xKey} tick={{ fontSize: 11, fill: '#64748b' }} />
              <YAxis tick={{ fontSize: 11, fill: '#64748b' }} unit={unit} allowDecimals={false} />
            </>
          )}
          <Tooltip contentStyle={{ borderRadius: 12, borderColor: '#e2e8f0', fontSize: 12 }} />
          <Legend wrapperStyle={{ fontSize: 12 }} />
          {bars.map((b, i) => (
            <Bar
              key={b.key}
              dataKey={b.key}
              name={b.name}
              fill={b.color ?? ANALYTICS_COLORS[i % ANALYTICS_COLORS.length]}
              radius={horizontal ? [0, 6, 6, 0] : [6, 6, 0, 0]}
            />
          ))}
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}

export function AnalyticsLineChart({
  data,
  xKey,
  lines,
  unit = '',
  emptyMessage,
}: {
  data: object[];
  xKey: string;
  lines: { key: string; name: string; color?: string }[];
  unit?: string;
  emptyMessage?: string;
}) {
  if (!data || data.length === 0) return <ChartEmptyState message={emptyMessage} />;

  return (
    <div className="h-64 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <LineChart data={data} margin={{ top: 8, right: 16, left: 0, bottom: 8 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
          <XAxis dataKey={xKey} tick={{ fontSize: 11, fill: '#64748b' }} />
          <YAxis tick={{ fontSize: 11, fill: '#64748b' }} unit={unit} allowDecimals={false} />
          <Tooltip contentStyle={{ borderRadius: 12, borderColor: '#e2e8f0', fontSize: 12 }} />
          <Legend wrapperStyle={{ fontSize: 12 }} />
          {lines.map((l, i) => (
            <Line
              key={l.key}
              type="monotone"
              dataKey={l.key}
              name={l.name}
              stroke={l.color ?? ANALYTICS_COLORS[i % ANALYTICS_COLORS.length]}
              strokeWidth={2.5}
              dot={{ r: 3.5 }}
              activeDot={{ r: 5 }}
            />
          ))}
        </LineChart>
      </ResponsiveContainer>
    </div>
  );
}
