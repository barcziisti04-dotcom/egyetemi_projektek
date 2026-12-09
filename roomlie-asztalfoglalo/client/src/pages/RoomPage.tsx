import React, { useState, useEffect } from 'react';
import { DndContext, useSensor, useSensors, PointerSensor, useDraggable } from '@dnd-kit/core';
import type { DragEndEvent } from '@dnd-kit/core';
import { CSS } from '@dnd-kit/utilities';
import type { TableItem, TableType } from '../types/Table';
import { ROOM_SIZE, TABLE_CONFIG } from '../utils/tableConfig';
import { checkConflicts, getFadedColor, getTypeName } from '../utils/helpers';
import { useTablesQuery } from '../api/tables';
import { useAppSelector } from '../store/hooks';
import Table from '../components/Table';
import Summary from '../components/Summary';
import TableDetails from '../components/TableDetails';
import TimeslotPanel from '../components/TimeslotPanel';
import AddTablePanel from '../components/AddTablePanel';
import type { NewTableDraft } from '../components/AddTablePanel';

const FIXED_ROOM = { width: ROOM_SIZE.width, height: ROOM_SIZE.height };

const DEFAULT_DRAFT: NewTableDraft = {
  name: '', type: 'snooker', category: 'normal', color: 'blue',
  status: 7, isLocked: false, position: { x: 30, y: 30 },
};

function NewTablePreview({ draft, hasConflict }: { draft: NewTableDraft; hasConflict: boolean }) {
  const cfg = TABLE_CONFIG[draft.type];
  const { attributes, listeners, setNodeRef, transform, isDragging } = useDraggable({ id: 'new' });

  return (
    <div
      ref={setNodeRef}
      style={{
        position: 'absolute',
        width: cfg.width,
        height: cfg.height,
        left: Math.round(draft.position.x),
        top: Math.round(draft.position.y),
        backgroundColor: getFadedColor(draft.color, draft.status),
        borderRadius: 8,
        transform: CSS.Transform.toString(transform),
        opacity: isDragging ? 0.8 : 1,
        zIndex: 30,
        touchAction: 'none',
        cursor: isDragging ? 'grabbing' : 'grab',
        userSelect: 'none',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        boxShadow: '0 2px 8px rgba(0,0,0,0.22)',
        outline: hasConflict ? '2.5px solid #e03131' : '2.5px solid #1d4ed8',
        outlineOffset: 3,
        border: '2px dashed rgba(255,255,255,0.6)',
      }}
      {...listeners}
      {...attributes}
    >
      <span style={{
        fontSize: 11, fontWeight: 700,
        color: 'rgba(255,255,255,0.95)',
        textShadow: '0 1px 3px rgba(0,0,0,0.35)',
        pointerEvents: 'none',
      }}>
        {draft.name || getTypeName(draft.type)}
      </span>
    </div>
  );
}

export default function RoomPage() {
  const { user } = useAppSelector(state => state.auth);
  const role = user?.role ?? 'visitor';

  const { data: apiTables, isLoading, error } = useTablesQuery();

  const [localTables, setLocalTables] = useState<TableItem[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [dirtyId, setDirtyId] = useState<number | null>(null);

  const [addMode, setAddMode] = useState(false);
  const [newDraft, setNewDraft] = useState<NewTableDraft>(DEFAULT_DRAFT);

  useEffect(() => {
    if (apiTables) {
      setLocalTables(checkConflicts(apiTables, FIXED_ROOM.width, FIXED_ROOM.height));
    }
  }, [apiTables]);

  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 5 } })
  );

  const handleDragEnd = ({ active, delta }: DragEndEvent) => {
    if (!delta.x && !delta.y) return;

    if (active.id === 'new') {
      setNewDraft(prev => ({
        ...prev,
        position: {
          x: Math.round(prev.position.x + delta.x),
          y: Math.round(prev.position.y + delta.y),
        },
      }));
      return;
    }

    if (role !== 'admin') return;
    const id = parseInt(active.id as string, 10);
    setLocalTables(prev => {
      const table = prev.find(t => t.id === id);
      if (!table || table.isLocked) return prev;
      const moved = prev.map(t =>
        t.id === id
          ? { ...t, position: { x: Math.round(t.position.x + delta.x), y: Math.round(t.position.y + delta.y) } }
          : t
      );
      return checkConflicts(moved, FIXED_ROOM.width, FIXED_ROOM.height);
    });
    setDirtyId(id);
  };

  const handleTableClick = (e: React.MouseEvent, id: number) => {
    if (role === 'visitor' || addMode) return;
    e.stopPropagation();
    setSelectedId(prev => prev === id ? null : id);
  };

  const enterAddMode = () => {
    setSelectedId(null);
    setNewDraft(DEFAULT_DRAFT);
    setAddMode(true);
  };

  const exitAddMode = () => {
    setAddMode(false);
    setNewDraft(DEFAULT_DRAFT);
  };

  const handleCreated = () => {
    exitAddMode();
  };

  const previewItemForCheck: TableItem = {
    id: -1, name: newDraft.name || getTypeName(newDraft.type as TableType),
    type: newDraft.type, category: newDraft.category, color: newDraft.color,
    status: newDraft.status, position: newDraft.position, isLocked: false,
  };
  const previewConflict = addMode
    ? (checkConflicts([...localTables, previewItemForCheck], FIXED_ROOM.width, FIXED_ROOM.height)
        .find(t => t.id === -1)?.hasConflict ?? false)
    : false;

  const selectedTable = localTables.find(t => t.id === selectedId) ?? null;
  const showPanel = addMode || (role !== 'visitor' && selectedId !== null);

  if (isLoading) {
    return (
      <div className="room-status">
        <span className="room-status-text">Asztalok betöltése...</span>
      </div>
    );
  }

  if (error) {
    return (
      <div className="room-status">
        <span className="room-status-text room-status-error">
          Hiba az asztalok betöltésekor. Ellenőrizd, hogy a szerver fut-e.
        </span>
      </div>
    );
  }

  return (
    <DndContext sensors={sensors} onDragEnd={handleDragEnd}>
      <div className="main">
        <div className="canvas-col">
          <div className="room-wrap">
            <div
              className="room"
              style={{ width: FIXED_ROOM.width, height: FIXED_ROOM.height }}
              onClick={() => { if (!addMode) setSelectedId(null); }}
            >
              {localTables.map(table => (
                <Table
                  key={table.id}
                  table={table}
                  isSelected={table.id === selectedId}
                  onClick={handleTableClick}
                  dragEnabled={role === 'admin' && !addMode}
                />
              ))}
              {addMode && (
                <NewTablePreview draft={newDraft} hasConflict={previewConflict} />
              )}
            </div>
          </div>

          {role === 'admin' && !addMode && (
            <div style={{ marginTop: 10, display: 'flex', justifyContent: 'flex-end' }}>
              <button className="btn btn-primary btn-sm" onClick={enterAddMode}>
                + Asztal hozzáadása
              </button>
            </div>
          )}

          <Summary tables={localTables} />
        </div>

        {showPanel && (
          <div className="panel">
            <div className="panel-body">
              {addMode ? (
                <AddTablePanel
                  draft={newDraft}
                  onChange={patch => setNewDraft(prev => ({ ...prev, ...patch }))}
                  existingTables={localTables}
                  onCreated={handleCreated}
                  onCancel={exitAddMode}
                />
              ) : (
                selectedTable && (
                  <>
                    <TimeslotPanel table={selectedTable} />
                    {role === 'admin' && (
                      <>
                        <div className="panel-divider" />
                        <TableDetails
                          table={selectedTable}
                          positionDirty={dirtyId === selectedTable.id}
                          onPositionSaved={() => setDirtyId(null)}
                          onUpdate={updated =>
                            setLocalTables(prev =>
                              checkConflicts(
                                prev.map(t => t.id === updated.id ? updated : t),
                                FIXED_ROOM.width,
                                FIXED_ROOM.height
                              )
                            )
                          }
                          onDelete={id => {
                            setLocalTables(prev =>
                              checkConflicts(
                                prev.filter(t => t.id !== id),
                                FIXED_ROOM.width,
                                FIXED_ROOM.height
                              )
                            );
                            setSelectedId(null);
                            if (dirtyId === id) setDirtyId(null);
                          }}
                        />
                      </>
                    )}
                  </>
                )
              )}
            </div>
          </div>
        )}
      </div>
    </DndContext>
  );
}
