import type { TableItem, TableType } from '../types/Table';

const TYPE_CONFIG: { type: TableType; label: string; dot: string }[] = [
  { type: 'foosball',    label: 'Csocsó',  dot: '#c0392b' },
  { type: 'snooker',     label: 'Biliárd', dot: '#27ae60' },
  { type: 'air-hockey',  label: 'Léghoki', dot: '#2980b9' },
];

function getStats(tables: TableItem[], type: TableType) {
  const filtered = tables.filter(t => t.type === type);
  const avg = filtered.length
    ? (filtered.reduce((sum, t) => sum + t.status, 0) / filtered.length).toFixed(1)
    : '–';
  return { count: filtered.length, avg };
}

export default function Summary({ tables }: { tables: TableItem[] }) {
  return (
    <div className="summary">
      <div className="sum-total">
        <span className="sum-label">ÖSSZESÍTŐ</span>
        <div className="sum-total-val">
          <span className="sum-num">{tables.length}</span>
          <span className="sum-unit">asztal összesen</span>
        </div>
      </div>
      <div className="sum-types">
        {TYPE_CONFIG.map(({ type, label, dot }) => {
          const { count, avg } = getStats(tables, type);
          return (
            <div key={type} className="sum-chip">
              <span className="sum-dot" style={{ background: dot }} />
              <span className="sum-name">{label}</span>
              <span className="sum-count">{count} db</span>
              <span className="sum-avg">⌀ {avg}</span>
            </div>
          );
        })}
      </div>
    </div>
  );
}
