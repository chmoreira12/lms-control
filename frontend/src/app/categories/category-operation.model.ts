export type CategoryAction = 'CREATE' | 'RENAME' | 'MOVE' | 'VISIBILITY';
export type OperationStatus = 'PENDING' | 'UNKNOWN' | 'SUCCEEDED' | 'REJECTED';
export type CategoryCommand =
  | { operationId: string; action: 'CREATE'; parentId: number; name: string }
  | { operationId: string; action: 'RENAME'; categoryId: number; name: string }
  | { operationId: string; action: 'MOVE'; categoryId: number; parentId: number }
  | { operationId: string; action: 'VISIBILITY'; categoryId: number; visible: boolean };
export interface CategoryOperation {
  operationId: string;
  action: CategoryAction;
  status: OperationStatus;
  categoryId: number | null;
  createdAt: string;
  updatedAt: string;
}
export const actionLabel: Record<CategoryAction, string> = {
  CREATE: 'Criar categoria', RENAME: 'Editar nome', MOVE: 'Mover categoria', VISIBILITY: 'Alterar visibilidade',
};
export const statusLabel: Record<OperationStatus, string> = {
  PENDING: 'Pendente', UNKNOWN: 'Resultado indeterminado', SUCCEEDED: 'Concluída', REJECTED: 'Negada',
};
export function parseOperation(value: unknown): CategoryOperation {
  if (typeof value !== 'object' || value === null || Array.isArray(value)) throw new Error('Invalid operation');
  const r = value as Record<string, unknown>;
  if (typeof r['operationId'] !== 'string' || !/^[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}$/.test(r['operationId']) ||
      typeof r['action'] !== 'string' || !Object.hasOwn(actionLabel, r['action']) ||
      typeof r['status'] !== 'string' || !Object.hasOwn(statusLabel, r['status']) ||
      !(r['categoryId'] === null || (typeof r['categoryId'] === 'number' && Number.isSafeInteger(r['categoryId']) && r['categoryId'] > 0)) ||
      (r['status'] === 'SUCCEEDED' ? r['categoryId'] === null : r['categoryId'] !== null) ||
      typeof r['createdAt'] !== 'string' || !Number.isFinite(Date.parse(r['createdAt'])) ||
      typeof r['updatedAt'] !== 'string' || !Number.isFinite(Date.parse(r['updatedAt']))) throw new Error('Invalid operation');
  return {operationId: r['operationId'], action: r['action'] as CategoryAction, status: r['status'] as OperationStatus,
    categoryId: r['categoryId'], createdAt: r['createdAt'], updatedAt: r['updatedAt']};
}
