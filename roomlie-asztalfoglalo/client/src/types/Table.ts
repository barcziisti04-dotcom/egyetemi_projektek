export type TableType = 'snooker' | 'air-hockey' | 'foosball';
export type TableCategory = 'competition' | 'normal' | 'kids';
export type TableColor = 'red' | 'green' | 'blue' | 'yellow' | 'purple';

export interface Position {
  x: number;
  y: number;
}

export interface TableItem {
  id: number;
  name: string;
  type: TableType;
  category: TableCategory;
  color: TableColor;
  status: number;
  position: Position;
  isLocked: boolean;
  hasConflict?: boolean;
}
