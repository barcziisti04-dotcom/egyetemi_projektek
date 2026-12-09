import { useState, useEffect } from 'react';
import type { TableItem, TableType, TableCategory } from '../types/Table';
import { getTypeName, getCategoryName, getColorName, getFadedColor, COLOR_OPTIONS } from '../utils/helpers';
interface Props {
  table: TableItem | null;
  onUpdate: (table: TableItem) => void;
  onDelete: (id: number) => void;
}

export default function TableDetails({ table, onUpdate, onDelete }: Props) {
  const [isEditing, setIsEditing] = useState(false);
  const [draft, setDraft] = useState<Omit<TableItem, 'hasConflict'> | null>(null);

  useEffect(() => { setIsEditing(false); }, [table?.id]);

  if (!table) {
    return (
      <div className="empty-state">
        <p className="empty-text">Válassz ki egy asztalt a teremben a részletek megtekintéséhez</p>
      </div>
    );
  }

  const startEditing = () => {
    const { hasConflict: _, ...fields } = table;
    setDraft(fields);
    setIsEditing(true);
  };

  const handleSave = () => {
    if (draft) onUpdate(draft as TableItem);
    setIsEditing(false);
  };

  const setDraftField = (patch: Partial<typeof draft>) =>
    setDraft(prev => prev ? { ...prev, ...patch } : prev);

  if (isEditing && draft) {
    return (
      <div>
        <h2 className="panel-title">Szerkesztés</h2>

        <div className="preview-card">
          <div className="preview-swatch" style={{ backgroundColor: getFadedColor(draft.color, draft.status) }} />
          <div>
            <div className="preview-name">{getTypeName(draft.type)}</div>
            <div className="preview-meta">{getCategoryName(draft.category)} | {draft.status}/10</div>
          </div>
        </div>

        <div className="field">
          <label className="field-label">Név</label>
          <input className="field-input" type="text" value={draft.name || ''}
            onChange={e => setDraftField({ name: e.target.value })} />
        </div>

        <div className="field">
          <label className="field-label">Típus</label>
          <div className="select-wrap">
            <select className="field-select" value={draft.type}
              onChange={e => setDraftField({ type: e.target.value as TableType })}>
              <option value="snooker">Biliárd</option>
              <option value="air-hockey">Léghoki</option>
              <option value="foosball">Csocsó</option>
            </select>
          </div>
        </div>

        <div className="field">
          <label className="field-label">Kategória</label>
          <div className="select-wrap">
            <select className="field-select" value={draft.category}
              onChange={e => setDraftField({ category: e.target.value as TableCategory })}>
              <option value="competition">Verseny</option>
              <option value="normal">Normál</option>
              <option value="kids">Gyerek</option>
            </select>
          </div>
        </div>

        <div className="field">
          <label className="field-label">Szín</label>
          <div className="select-wrap">
            <select className="field-select" value={draft.color}
              onChange={e => setDraftField({ color: e.target.value })}>
              {COLOR_OPTIONS.map(({ label, value }) => (
                <option key={value} value={value}>{label}</option>
              ))}
            </select>
          </div>
        </div>

        <div className="field">
          <div className="slider-header">
            <label className="field-label">Állapot</label>
            <span className="slider-value">{draft.status} / 10</span>
          </div>
          <input className="slider" type="range" min={1} max={10} value={draft.status}
            onChange={e => setDraftField({ status: Number(e.target.value) })} />
        </div>

        <label className="checkbox-row">
          <input type="checkbox" checked={draft['is-locked']}
            onChange={e => setDraftField({ 'is-locked': e.target.checked })} />
          <span>Rögzített</span>
          <span className="checkbox-hint">(nem mozgatható)</span>
        </label>

        <div className="btn-stack">
          <button className="btn btn-primary" onClick={handleSave}>Mentés</button>
          <button className="btn btn-outline" onClick={() => setIsEditing(false)}>Mégse</button>
          <button className="btn btn-danger" onClick={() => onDelete(table.id)}>Asztal törlése</button>
        </div>
      </div>
    );
  }

  return (
    <div>
      <h2 className="panel-title">{table.name || getTypeName(table.type)}</h2>
      <div className="preview-card">
        <div className="preview-swatch" style={{ backgroundColor: getFadedColor(table.color, table.status) }} />
        <div>
          <div className="preview-name">{getTypeName(table.type)}</div>
          <div className="preview-meta">
            {getCategoryName(table.category)} | {getColorName(table.color)} | {table.status}/10
          </div>
        </div>
      </div>
      {table.hasConflict && (
        <div className="conflict-banner">
          ⚠ Az asztal helyigénye sérül.
        </div>
      )}
      <div className="detail-rows">
        <div className="detail-row">
          <span className="detail-key">Típus</span>
          <span className="detail-val">{getTypeName(table.type)}</span>
        </div>
        <div className="detail-row">
          <span className="detail-key">Kategória</span>
          <span className="detail-val">{getCategoryName(table.category)}</span>
        </div>
        <div className="detail-row">
          <span className="detail-key">Szín</span>
          <span className="detail-val">{getColorName(table.color)}</span>
        </div>
        <div className="detail-row">
          <span className="detail-key">Pozíció</span>
          <span className="detail-val">{Math.round(table.position.x)}, {Math.round(table.position.y)}</span>
        </div>
      </div>
      <div className="field" style={{ marginTop: 12 }}>
        <div className="slider-header">
          <label className="field-label">Állapot</label>
          <span className="slider-value">{table.status} / 10</span>
        </div>
        <input
          className="slider"
          type="range" min={1} max={10}
          value={table.status}
          onChange={e => onUpdate({ ...table, status: Number(e.target.value) })}
        />
        <div className="slider-labels">
          <span>Rossz</span>
          <span>Kiváló</span>
        </div>
      </div>
      <label className="checkbox-row" style={{ marginTop: 4 }}>
        <input type="checkbox" checked={table['is-locked']} readOnly />
        <span>Rögzített</span>
        <span className="checkbox-hint">(nem mozgatható)</span>
      </label>
      <div className="btn-stack">
        <button className="btn btn-outline" onClick={startEditing}>
          Asztal adatainak szerkesztése
        </button>
        <button className="btn btn-danger" onClick={() => onDelete(table.id)}>
          Asztal törlése
        </button>
      </div>

      <p className="drag-hint">Az asztal helyének megváltoztatásához húzd a kívánt pozícióba.</p>
    </div>
  );
}
