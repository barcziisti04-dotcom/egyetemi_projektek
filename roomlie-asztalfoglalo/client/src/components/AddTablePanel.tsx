import { useState } from 'react';
import type { FormEvent } from 'react';
import type { TableItem, TableType, TableCategory, TableColor } from '../types/Table';
import { getTypeName, checkConflicts, COLOR_OPTIONS, getFadedColor } from '../utils/helpers';
import { ROOM_SIZE } from '../utils/tableConfig';
import { useCreateTableMutation } from '../api/tables';
import { useAppSelector } from '../store/hooks';

export interface NewTableDraft {
  name: string;
  type: TableType;
  category: TableCategory;
  color: TableColor;
  status: number;
  isLocked: boolean;
  position: { x: number; y: number };
}

interface Props {
  draft: NewTableDraft;
  onChange: (patch: Partial<NewTableDraft>) => void;
  existingTables: TableItem[];
  onCreated: () => void;
  onCancel: () => void;
}

export default function AddTablePanel({ draft, onChange, existingTables, onCreated, onCancel }: Props) {
  const { token } = useAppSelector(state => state.auth);
  const createTable = useCreateTableMutation(token ?? '');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);

  // Conflict check: preview vs walls + existing tables
  const previewItem: TableItem = {
    id: -1,
    name: draft.name || getTypeName(draft.type),
    type: draft.type,
    category: draft.category,
    color: draft.color,
    status: draft.status,
    position: draft.position,
    isLocked: false,
  };
  const checked = checkConflicts([...existingTables, previewItem], ROOM_SIZE.width, ROOM_SIZE.height);
  const hasConflict = checked.find(t => t.id === -1)?.hasConflict ?? false;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (hasConflict) return;
    setFeedback(null);
    try {
      await createTable.mutateAsync({
        name: draft.name,
        type: draft.type,
        category: draft.category,
        color: draft.color,
        status: draft.status,
        isLocked: draft.isLocked,
        position: draft.position,
      });
      setFeedback({ type: 'ok', msg: 'Asztal sikeresen létrehozva!' });
      setTimeout(() => onCreated(), 1000);
    } catch (err) {
      setFeedback({ type: 'err', msg: err instanceof Error ? err.message : 'Létrehozás sikertelen' });
    }
  };

  return (
    <div>
      <h2 className="panel-title">Új asztal</h2>
      <div className="preview-card">
        <div className="preview-swatch"
          style={{ backgroundColor: getFadedColor(draft.color, draft.status) }} />
        <div>
          <div className="preview-name">{getTypeName(draft.type)}</div>
          <div className="preview-meta">{draft.status}/10</div>
        </div>
      </div>

      {hasConflict && (
        <div className="conflict-banner">
          ⚠ Az asztal ütközik egy másik asztallal vagy a fallal. Helyezd máshová a teremben.
        </div>
      )}

      <p className="drag-hint" style={{ marginBottom: 12 }}>
        Az asztalt húzd a kívánt helyre a teremben.
      </p>

      <form onSubmit={e => void handleSubmit(e)}>
        <div className="field">
          <label className="field-label">Név</label>
          <input className="field-input" type="text" value={draft.name} required
            onChange={e => onChange({ name: e.target.value })} />
        </div>

        <div className="field">
          <label className="field-label">Típus</label>
          <div className="select-wrap">
            <select className="field-select" value={draft.type}
              onChange={e => onChange({ type: e.target.value as TableType })}>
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
              onChange={e => onChange({ category: e.target.value as TableCategory })}>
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
              onChange={e => onChange({ color: e.target.value as TableColor })}>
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
            onChange={e => onChange({ status: Number(e.target.value) })} />
          <div className="slider-labels"><span>Rossz</span><span>Kiváló</span></div>
        </div>

        <label className="checkbox-row">
          <input type="checkbox" checked={draft.isLocked}
            onChange={e => onChange({ isLocked: e.target.checked })} />
          <span>Rögzített</span>
          <span className="checkbox-hint">(nem mozgatható)</span>
        </label>

        {feedback && (
          <p className={feedback.type === 'ok' ? 'admin-feedback-ok' : 'auth-error'}
             style={{ marginTop: 10 }}>{feedback.msg}</p>
        )}

        <div className="btn-stack" style={{ marginTop: 14 }}>
          <button className="btn btn-primary" type="submit"
            disabled={createTable.isPending || hasConflict}>
            {createTable.isPending ? 'Létrehozás...' : 'Asztal létrehozása'}
          </button>
          <button className="btn btn-outline" type="button" onClick={onCancel}>
            Mégse
          </button>
        </div>
      </form>
    </div>
  );
}
