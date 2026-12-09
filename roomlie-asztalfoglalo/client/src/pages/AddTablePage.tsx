import { useState } from 'react';
import type { FormEvent } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { DndContext, useSensor, useSensors, PointerSensor, useDraggable } from '@dnd-kit/core';
import type { DragEndEvent } from '@dnd-kit/core';
import { CSS } from '@dnd-kit/utilities';
import { useAppSelector } from '../store/hooks';
import { useCreateTableMutation, useTablesQuery } from '../api/tables';
import { COLOR_OPTIONS, getFadedColor, getTypeName, checkConflicts } from '../utils/helpers';
import { TABLE_CONFIG, ROOM_SIZE } from '../utils/tableConfig';
import type { TableType, TableCategory, TableColor, TableItem } from '../types/Table';

const MINI_SCALE = 0.6;
const MINI_W = Math.round(ROOM_SIZE.width  * MINI_SCALE);
const MINI_H = Math.round(ROOM_SIZE.height * MINI_SCALE);

interface PreviewProps {
  type: TableType;
  color: TableColor;
  position: { x: number; y: number };
  hasConflict: boolean;
}

function PreviewTable({ type, color, position, hasConflict }: PreviewProps) {
  const cfg = TABLE_CONFIG[type];
  const w = Math.round(cfg.width  * MINI_SCALE);
  const h = Math.round(cfg.height * MINI_SCALE);
  const { attributes, listeners, setNodeRef, transform, isDragging } = useDraggable({ id: 'preview' });

  return (
    <div
      ref={setNodeRef}
      style={{
        position: 'absolute',
        width: w, height: h,
        left: Math.round(position.x * MINI_SCALE),
        top:  Math.round(position.y * MINI_SCALE),
        backgroundColor: getFadedColor(color, 7),
        borderRadius: 5,
        transform: CSS.Transform.toString(transform),
        opacity: isDragging ? 0.75 : 1,
        zIndex: 20,
        touchAction: 'none',
        cursor: isDragging ? 'grabbing' : 'grab',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        boxShadow: '0 2px 6px rgba(0,0,0,0.22)',
        outline: hasConflict ? '2px solid #e03131' : '2px solid rgba(29,78,216,0.7)',
        outlineOffset: 2,
        fontSize: 10,
        fontWeight: 700,
        color: 'rgba(255,255,255,0.95)',
        textShadow: '0 1px 3px rgba(0,0,0,0.35)',
        userSelect: 'none',
      }}
      {...listeners}
      {...attributes}
    >
      {getTypeName(type)}
    </div>
  );
}

function GhostTable({ table }: { table: TableItem }) {
  const cfg = TABLE_CONFIG[table.type];
  const w = Math.round(cfg.width  * MINI_SCALE);
  const h = Math.round(cfg.height * MINI_SCALE);
  return (
    <div style={{
      position: 'absolute',
      width: w, height: h,
      left: Math.round(table.position.x * MINI_SCALE),
      top:  Math.round(table.position.y * MINI_SCALE),
      backgroundColor: getFadedColor(table.color, table.status),
      borderRadius: 5,
      zIndex: 10,
      pointerEvents: 'none',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      fontSize: 9,
      fontWeight: 600,
      color: 'rgba(255,255,255,0.8)',
      textShadow: '0 1px 2px rgba(0,0,0,0.3)',
      userSelect: 'none',
    }}>
      {table.name || getTypeName(table.type)}
    </div>
  );
}

interface FormState {
  name: string;
  type: TableType;
  category: TableCategory;
  color: TableColor;
  status: number;
  isLocked: boolean;
}

export default function AddTablePage() {
  const { user, token } = useAppSelector(state => state.auth);
  const navigate = useNavigate();
  const createTable = useCreateTableMutation(token ?? '');
  const { data: existingTables = [] } = useTablesQuery();

  const [form, setForm] = useState<FormState>({
    name: '', type: 'snooker', category: 'normal', color: 'blue', status: 7, isLocked: false,
  });
  const [position, setPosition] = useState({ x: 30, y: 30 });
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);

  if (!user || user.role !== 'admin') return <Navigate to="/" replace />;

  const previewItem: TableItem = {
    id: -1, name: form.name || getTypeName(form.type),
    type: form.type, category: form.category, color: form.color,
    status: form.status, position, isLocked: false,
  };
  const allItems = [...existingTables, previewItem];
  const checked = checkConflicts(allItems, ROOM_SIZE.width, ROOM_SIZE.height);
  const previewChecked = checked.find(t => t.id === -1);
  const hasConflict = previewChecked?.hasConflict ?? false;

  const sensors = useSensors(useSensor(PointerSensor, { activationConstraint: { distance: 4 } }));

  const handleDragEnd = ({ delta }: DragEndEvent) => {
    if (!delta.x && !delta.y) return;
    setPosition(prev => ({
      x: Math.round(prev.x + delta.x / MINI_SCALE),
      y: Math.round(prev.y + delta.y / MINI_SCALE),
    }));
  };

  const setField = <K extends keyof FormState>(key: K, value: FormState[K]) =>
    setForm(prev => ({ ...prev, [key]: value }));

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (hasConflict) return;
    setFeedback(null);
    try {
      await createTable.mutateAsync({
        name: form.name || undefined,
        type: form.type,
        category: form.category,
        color: form.color,
        status: form.status,
        isLocked: form.isLocked,
        position,
      });
      setFeedback({ type: 'ok', msg: 'Asztal sikeresen létrehozva!' });
      setTimeout(() => void navigate('/'), 1200);
    } catch (err) {
      setFeedback({ type: 'err', msg: err instanceof Error ? err.message : 'Létrehozás sikertelen' });
    }
  };

  return (
    <div className="page-container">
      <h1 className="page-title">Új asztal hozzáadása</h1>

      <div className="add-table-room-wrap">
        <DndContext sensors={sensors} onDragEnd={handleDragEnd}>
          <div className="add-table-room" style={{ width: MINI_W, height: MINI_H }}>

            {existingTables.map(t => <GhostTable key={t.id} table={t} />)}

            <PreviewTable
              type={form.type}
              color={form.color}
              position={position}
              hasConflict={hasConflict}
            />
          </div>
        </DndContext>
        <p className="drag-hint">Húzd az asztalt a kívánt helyre.</p>
        {hasConflict && (
          <p className="auth-error" style={{ marginTop: 4 }}>
            Az asztal ütközik egy másik asztallal vagy a fallal. Helyezd máshová.
          </p>
        )}
      </div>

      <form className="add-table-form" onSubmit={e => void handleSubmit(e)}>
        <div className="field">
          <label className="field-label">Név (opcionális)</label>
          <input className="field-input" type="text" value={form.name}
            onChange={e => setField('name', e.target.value)}
            placeholder={getTypeName(form.type)} />
        </div>

        <div className="field">
          <label className="field-label">Típus</label>
          <div className="select-wrap">
            <select className="field-select" value={form.type}
              onChange={e => setField('type', e.target.value as TableType)}>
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
              onChange={e => setField('category', e.target.value as TableCategory)}>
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
              onChange={e => setField('color', e.target.value as TableColor)}>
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
            onChange={e => setField('status', Number(e.target.value))} />
          <div className="slider-labels"><span>Rossz</span><span>Kiváló</span></div>
        </div>

        <label className="checkbox-row">
          <input type="checkbox" checked={form.isLocked}
            onChange={e => setField('isLocked', e.target.checked)} />
          <span>Rögzített</span>
          <span className="checkbox-hint">(nem mozgatható a teremben)</span>
        </label>

        {feedback && (
          <p className={feedback.type === 'ok' ? 'admin-feedback-ok' : 'auth-error'}
             style={{ marginTop: 12 }}>
            {feedback.msg}
          </p>
        )}

        <div className="btn-stack" style={{ marginTop: 16 }}>
          <button className="btn btn-primary" type="submit"
            disabled={createTable.isPending || hasConflict}>
            {createTable.isPending ? 'Létrehozás...' : 'Asztal létrehozása'}
          </button>
          <button className="btn btn-outline" type="button" onClick={() => void navigate('/')}>
            Mégse
          </button>
        </div>
      </form>
    </div>
  );
}
