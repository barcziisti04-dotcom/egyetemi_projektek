import React from 'react';
import { useDraggable } from '@dnd-kit/core';
import { CSS } from '@dnd-kit/utilities';
import type { TableItem } from '../types/Table';
import { TABLE_CONFIG } from '../utils/tableConfig';
import { getTypeName, getFadedColor } from '../utils/helpers';

interface Props {
  table: TableItem;
  isSelected: boolean;
  onClick: (e: React.MouseEvent, id: number) => void;
  dragEnabled?: boolean;
}

export default function Table({ table, isSelected, onClick, dragEnabled = false }: Props) {
  const { attributes, listeners, setNodeRef, transform, isDragging } = useDraggable({
    id: table.id.toString(),
    disabled: !dragEnabled || table.isLocked,
  });

  const { width, height } = TABLE_CONFIG[table.type];
  const bgColor = getFadedColor(table.color, table.status);

  const categoryBorder: React.CSSProperties =
    table.category === 'competition'
      ? { border: '3px solid rgba(0,0,0,0.35)' }
      : table.category === 'kids'
      ? { border: '3px dotted rgba(255,255,255,0.75)' }
      : { border: '1.5px solid rgba(0,0,0,0.12)' };

  const ring: React.CSSProperties = table.hasConflict
    ? { outline: '2.5px solid #e03131', outlineOffset: 2 }
    : isSelected
    ? { outline: '2.5px solid #1d4ed8', outlineOffset: 2 }
    : {};

  const cursor = dragEnabled && !table.isLocked
    ? isDragging ? 'grabbing' : 'grab'
    : 'default';

  return (
    <div
      ref={setNodeRef}
      onClick={e => onClick(e, table.id)}
      style={{
        position: 'absolute',
        width,
        height,
        left: Math.round(table.position.x),
        top: Math.round(table.position.y),
        backgroundColor: bgColor,
        borderRadius: 8,
        transform: CSS.Transform.toString(transform),
        opacity: isDragging ? 0.8 : 1,
        zIndex: isSelected || isDragging ? 20 : 10,
        touchAction: 'none',
        cursor,
        userSelect: 'none',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        boxShadow: '0 2px 6px rgba(0,0,0,0.18)',
        transition: 'background-color 0.3s',
        ...categoryBorder,
        ...ring,
      }}
      {...listeners}
      {...attributes}
    >
      <span style={{
        fontSize: 11,
        fontWeight: 700,
        color: 'rgba(255,255,255,0.95)',
        textShadow: '0 1px 3px rgba(0,0,0,0.35)',
        pointerEvents: 'none',
        overflow: 'hidden',
        textOverflow: 'ellipsis',
        whiteSpace: 'nowrap',
        maxWidth: '90%',
        textAlign: 'center',
        padding: '0 6px',
      }}>
        {table.name || getTypeName(table.type)}
      </span>
    </div>
  );
}
