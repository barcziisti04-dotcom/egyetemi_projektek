import type { TableType, TableCategory, TableColor } from '../types/Table';
import { getTypeName, getCategoryName, getFadedColor, COLOR_OPTIONS } from '../utils/helpers';

interface Props {
  form: {
    name: string;
    type: TableType;
    category: TableCategory;
    color: TableColor;
    status: number;
    isLocked: boolean;
  };
  onChange: (form: Props['form']) => void;
  isPlacingMode: boolean;
  onStartPlacing: () => void;
  onCancelPlacing: () => void;
}

export default function AddTableForm({ form, onChange, isPlacingMode, onStartPlacing, onCancelPlacing }: Props) {
  const set = (patch: Partial<Props['form']>) => onChange({ ...form, ...patch });

  return (
    <div>
      <h2 className="panel-title">Új asztal</h2>
      <div className="preview-card">
        <div className="preview-swatch" style={{ backgroundColor: getFadedColor(form.color, form.status) }} />
        <div>
          <div className="preview-name">{getTypeName(form.type)}</div>
          <div className="preview-meta">
            {getCategoryName(form.category)} | {COLOR_OPTIONS.find(c => c.value === form.color)?.label ?? form.color} | {form.status}/10
          </div>
        </div>
      </div>

      <div className="field">
        <label className="field-label">Név</label>
        <input className="field-input" type="text" value={form.name}
          onChange={e => set({ name: e.target.value })} />
      </div>

      <div className="field">
        <label className="field-label">Típus</label>
        <div className="select-wrap">
          <select className="field-select" value={form.type}
            onChange={e => set({ type: e.target.value as TableType })}>
            <option value="snooker">Biliárd</option>
            <option value="air-hockey">Léghoki</option>
            <option value="foosball">Csocsó</option>
          </select>
        </div>
      </div>

      <div className="field">
        <label className="field-label">Kategória</label>
        <div className="select-wrap">
          <select className="field-select" value={form.category}
            onChange={e => set({ category: e.target.value as TableCategory })}>
            <option value="competition">Verseny</option>
            <option value="normal">Normál</option>
            <option value="kids">Gyerek</option>
          </select>
        </div>
      </div>

      <div className="field">
        <label className="field-label">Szín</label>
        <div className="select-wrap">
          <select className="field-select" value={form.color}
            onChange={e => set({ color: e.target.value as TableColor })}>
            {COLOR_OPTIONS.map(({ label, value }) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
        </div>
      </div>

      <div className="field">
        <div className="slider-header">
          <label className="field-label">Állapot</label>
          <span className="slider-value">{form.status} / 10</span>
        </div>
        <input className="slider" type="range" min={1} max={10} value={form.status}
          onChange={e => set({ status: Number(e.target.value) })} />
        <div className="slider-labels">
          <span>Rossz</span>
          <span>Kiváló</span>
        </div>
      </div>

      <label className="checkbox-row">
        <input type="checkbox" checked={form.isLocked}
          onChange={e => set({ isLocked: e.target.checked })} />
        <span>Rögzített</span>
        <span className="checkbox-hint">(nem mozgatható)</span>
      </label>

      <div className="btn-stack">
        {isPlacingMode ? (
          <>
            <button className="btn btn-primary btn-placing">Kattints a teremre...</button>
            <button className="btn btn-outline" onClick={onCancelPlacing}>Mégse</button>
          </>
        ) : (
          <button className="btn btn-primary" onClick={onStartPlacing}>Lehelyezés a terembe</button>
        )}
      </div>
    </div>
  );
}
