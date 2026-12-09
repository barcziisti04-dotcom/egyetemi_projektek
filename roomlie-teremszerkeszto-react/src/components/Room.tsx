import React from 'react';
import type { TableItem } from '../types/Table';
import Table from './Table';

interface Props {
  tables: TableItem[];
  roomSize: { width: number; height: number };
  selectedId: number | null;
  isPlacingMode: boolean;
  placeError: string | null;
  onRoomClick: (x: number, y: number) => void;
  onTableClick: (e: React.MouseEvent, id: number) => void;
  onClearSelection: () => void;
}

export default function Room({
  tables, roomSize, selectedId,
  isPlacingMode, placeError,
  onRoomClick, onTableClick, onClearSelection,
}: Props) {
  const handleClick = (e: React.MouseEvent<HTMLDivElement>) => {
    if (isPlacingMode) {
      onRoomClick(e.nativeEvent.offsetX, e.nativeEvent.offsetY);
    } else {
      onClearSelection();
    }
  };

  return (
    <div className="room-wrap">
      <div
        className={`room${isPlacingMode ? ' placing' : ''}`}
        style={{ width: roomSize.width, height: roomSize.height }}
        onClick={handleClick}
      >
        {tables.map(table => (
          <Table
            key={table.id}
            table={table}
            isSelected={table.id === selectedId}
            onClick={onTableClick}
          />
        ))}

        {isPlacingMode && (
          <div className="room-hint">
            {placeError
              ? <span className="room-hint-error">⚠ {placeError}</span>
              : 'Kattints a lehelyezéshez'}
          </div>
        )}
      </div>
    </div>
  );
}
