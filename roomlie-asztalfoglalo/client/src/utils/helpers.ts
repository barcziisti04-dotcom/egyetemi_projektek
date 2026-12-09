import type { TableItem, TableType, TableCategory, TableColor } from '../types/Table';
import { TABLE_CONFIG } from './tableConfig';

export const getTypeName = (type: TableType): string => {
  const names: Record<TableType, string> = {
    snooker: 'Biliárd',
    'air-hockey': 'Léghoki',
    foosball: 'Csocsó',
  };
  return names[type];
};

export const getCategoryName = (cat: TableCategory): string => {
  const names: Record<TableCategory, string> = {
    competition: 'Verseny',
    normal: 'Normál',
    kids: 'Gyerek',
  };
  return names[cat];
};

const COLOR_HEX: Record<TableColor, string> = {
  red:    '#c0392b',
  green:  '#27ae60',
  blue:   '#2980b9',
  yellow: '#d4ac0d',
  purple: '#7d3c98',
};

export const COLOR_OPTIONS: { label: string; value: TableColor }[] = [
  { label: 'Piros',  value: 'red' },
  { label: 'Zöld',   value: 'green' },
  { label: 'Kék',    value: 'blue' },
  { label: 'Sárga',  value: 'yellow' },
  { label: 'Lila',   value: 'purple' },
];

export const getColorName = (color: TableColor): string =>
  COLOR_OPTIONS.find(c => c.value === color)?.label ?? color;

export const getFadedColor = (color: TableColor, status: number): string => {
  const hex = COLOR_HEX[color] ?? '#888888';
  const alpha = Math.max(1, Math.min(10, status)) / 10;
  const r = parseInt(hex.slice(1, 3), 16);
  const g = parseInt(hex.slice(3, 5), 16);
  const b = parseInt(hex.slice(5, 7), 16);
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
};
export const isOutOfBounds = (
  type: TableType,
  x: number,
  y: number,
  roomWidth: number,
  roomHeight: number,
): boolean => {
  const { width, height, spacing } = TABLE_CONFIG[type];
  return x < spacing || y < spacing
    || x + width + spacing > roomWidth
    || y + height + spacing > roomHeight;
};

export const checkConflicts = (
  tables: TableItem[],
  roomWidth: number,
  roomHeight: number,
): TableItem[] =>
  tables.map(table => {
    const { width, height, spacing } = TABLE_CONFIG[table.type];

    const wallConflict =
      table.position.x < spacing ||
      table.position.y < spacing ||
      table.position.x + width + spacing > roomWidth ||
      table.position.y + height + spacing > roomHeight;

    const overlapConflict = !wallConflict && tables.some(other => {
      if (other.id === table.id) return false;
      const o = TABLE_CONFIG[other.type];
      return (
        other.position.x < table.position.x + width  + spacing &&
        other.position.x + o.width  > table.position.x - spacing &&
        other.position.y < table.position.y + height + spacing &&
        other.position.y + o.height > table.position.y - spacing
      );
    });

    return { ...table, hasConflict: wallConflict || overlapConflict };
  });
