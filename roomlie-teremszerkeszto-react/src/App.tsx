import { useState } from 'react';
import { DndContext, useSensor, useSensors, PointerSensor } from '@dnd-kit/core';
import type { DragEndEvent } from '@dnd-kit/core';

import type { TableItem, TableType, TableCategory } from './types/Table';
import { TABLE_CONFIG } from './utils/tableConfig';
import { checkConflicts, isOutOfBounds } from './utils/helpers';
import initialData from './data/tables.json';

import Room from './components/Room';
import Summary from './components/Summary';
import AddTableForm from './components/AddTableForm';
import TableDetails from './components/TableDetails';
import './App.css';

type Tab = 'new' | 'details';

interface NewTableForm {
  name: string;
  type: TableType;
  category: TableCategory;
  color: string;
  status: number;
  isLocked: boolean;
}

const DEFAULT_ROOM = { width: 780, height: 500 };

const DEFAULT_FORM: NewTableForm = {
  name: 'Új asztal',
  type: 'foosball',
  category: 'normal',
  color: '#c0392b',
  status: 10,
  isLocked: false,
};

export default function App() {
  const [tables, setTables] = useState<TableItem[]>(
    checkConflicts(initialData as TableItem[], DEFAULT_ROOM.width, DEFAULT_ROOM.height)
  );
  const [roomSize, setRoomSize] = useState(DEFAULT_ROOM);
  const [widthInput, setWidthInput] = useState(DEFAULT_ROOM.width);
  const [heightInput, setHeightInput] = useState(DEFAULT_ROOM.height);

  const [activeTab, setActiveTab] = useState<Tab>('new');
  const [selectedId, setSelectedId] = useState<number | null>(null);

  const [isPlacing, setIsPlacing] = useState(false);
  const [placeError, setPlaceError] = useState<string | null>(null);
  const [newForm, setNewForm] = useState<NewTableForm>(DEFAULT_FORM);

  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 5 } })
  );

  const updateTables = (next: TableItem[]) =>
    setTables(checkConflicts(next, roomSize.width, roomSize.height));

  const selectTable = (id: number) => {
    setSelectedId(id);
    setActiveTab('details');
  };

  const clearSelection = () => {
    setSelectedId(null);
    setActiveTab('new');
  };

  const handleApplyResize = () => {
    setRoomSize({ width: widthInput, height: heightInput });
    setTables([]);
    clearSelection();
    setIsPlacing(false);
  };

  const handleRoomClick = (x: number, y: number) => {
    const { width, height } = TABLE_CONFIG[newForm.type];
    const pos = { x: Math.round(x - width / 2), y: Math.round(y - height / 2) };

    if (isOutOfBounds(newForm.type, pos.x, pos.y, roomSize.width, roomSize.height)) {
      setPlaceError('Nem helyezhető a pályán kívülre!');
      setTimeout(() => setPlaceError(null), 2500);
      return;
    }

    const newTable: TableItem = {
      id: Date.now(),
      name: newForm.name,
      type: newForm.type,
      category: newForm.category,
      color: newForm.color,
      status: newForm.status,
      position: pos,
      'is-locked': newForm.isLocked,
    };

    updateTables([...tables, newTable]);
    setIsPlacing(false);
    setPlaceError(null);
  };

  const handleDragEnd = ({ active, delta }: DragEndEvent) => {
    if (!delta.x && !delta.y) return;

    const id = parseInt(active.id as string, 10);
    setTables(prev => {
      const table = prev.find(t => t.id === id);
      if (!table || table['is-locked']) return prev;

      const moved = prev.map(t =>
        t.id === id
          ? { ...t, position: { x: Math.round(t.position.x + delta.x), y: Math.round(t.position.y + delta.y) } }
          : t
      );
      return checkConflicts(moved, roomSize.width, roomSize.height);
    });
  };

  const selectedTable = tables.find(t => t.id === selectedId) ?? null;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', minHeight: '100vh', background: '#fff' }}>
      <header className="header">
        <div className="header-left">
          <span className="logo">Roomlie</span>
          <div className="header-divider" />
          <div className="room-size-row">
            <span className="room-size-label">Terem mérete:</span>
            <input className="size-input" type="number" min={200} max={2000}
              value={widthInput} onChange={e => setWidthInput(Number(e.target.value))} />
            <span className="size-sep">×</span>
            <input className="size-input" type="number" min={200} max={2000}
              value={heightInput} onChange={e => setHeightInput(Number(e.target.value))} />
            <button className="btn btn-sm btn-outline" onClick={handleApplyResize}>Alkalmaz</button>
          </div>
        </div>
        <button className="btn btn-sm btn-ghost" onClick={() => {
          setTables(checkConflicts(initialData as TableItem[], roomSize.width, roomSize.height));
          clearSelection();
          setIsPlacing(false);
        }}>
          <span className="reset-icon">↺</span> Alaphelyzet
        </button>
      </header>
      <div className="main">
        <DndContext sensors={sensors} onDragEnd={handleDragEnd}>
          <div className="canvas-col">
            <Room
              tables={tables}
              roomSize={roomSize}
              selectedId={selectedId}
              isPlacingMode={isPlacing}
              placeError={placeError}
              onRoomClick={handleRoomClick}
              onTableClick={(e, id) => { e.stopPropagation(); selectTable(id); }}
              onClearSelection={clearSelection}
            />
            <Summary tables={tables} />
          </div>
        </DndContext>
        <div className="panel">
          <div className="panel-tabs">
            <button
              className={`tab${activeTab === 'new' ? ' tab-active' : ''}`}
              onClick={() => setActiveTab('new')}
            >Új asztal</button>
            <button
              className={`tab${activeTab === 'details' ? ' tab-active' : ''}`}
              onClick={() => setActiveTab('details')}
            >Asztal adatai</button>
          </div>

          <div className="panel-body">
            {activeTab === 'new' && (
              <AddTableForm
                form={newForm}
                onChange={setNewForm}
                isPlacingMode={isPlacing}
                onStartPlacing={() => { setIsPlacing(true); setPlaceError(null); }}
                onCancelPlacing={() => setIsPlacing(false)}
              />
            )}
            {activeTab === 'details' && (
              <TableDetails
                table={selectedTable}
                onUpdate={updated => updateTables(tables.map(t => t.id === updated.id ? updated : t))}
                onDelete={id => {
                  updateTables(tables.filter(t => t.id !== id));
                  clearSelection();
                }}
              />
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
