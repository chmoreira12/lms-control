export interface Category {
  readonly id: number;
  readonly parentId: number | null;
  readonly name: string;
  readonly visible: boolean;
}
export interface CategoryPage {
  readonly items: readonly Category[];
  readonly nextAfter: number | null;
}
export interface CategoryNode extends Category {
  readonly children: readonly CategoryNode[];
}
export interface CategoryRow {
  readonly category: CategoryNode;
  readonly depth: number;
}
export function buildTree(items: readonly Category[]): readonly CategoryNode[] {
  const byId = new Map<number, Category & { children: CategoryNode[] }>();
  for (const item of items) {
    if (byId.has(item.id)) throw new Error('Duplicate category');
    byId.set(item.id, { ...item, children: [] });
  }
  const roots: CategoryNode[] = [];
  for (const node of byId.values()) {
    if (node.parentId === null) roots.push(node);
    else {
      const parent = byId.get(node.parentId);
      if (!parent) throw new Error('Missing parent');
      parent.children.push(node);
    }
  }
  // Iterative traversal prevents stack overflow and detects disconnected cycles.
  const seen = new Set<number>();
  const pending = [...roots];
  while (pending.length) {
    const node = pending.pop()!;
    if (seen.has(node.id)) throw new Error('Invalid category graph');
    seen.add(node.id);
    pending.push(...node.children);
  }
  if (seen.size !== items.length) throw new Error('Invalid category graph');
  return roots;
}
function normalized(value: string): string {
  return value.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLocaleLowerCase('pt-BR').trim();
}
export function visibleRows(roots: readonly CategoryNode[], collapsed: ReadonlySet<number>, query: string): CategoryRow[] {
  const search = normalized(query);
  const all: CategoryRow[] = [];
  const stack = roots.slice().reverse().map(category => ({ category, depth: 0 }));
  while (stack.length) {
    const row = stack.pop()!;
    all.push(row);
    if (search || !collapsed.has(row.category.id)) {
      for (const child of row.category.children.slice().reverse()) {
        stack.push({ category: child, depth: row.depth + 1 });
      }
    }
  }
  if (!search) return all;
  // Match descendants and retain their ancestor path, even when collapsed.
  const keep = new Set<number>();
  for (const {category} of all.slice().reverse()) {
    if (normalized(category.name).includes(search) || keep.has(category.id)) {
      keep.add(category.id);
      if (category.parentId !== null) keep.add(category.parentId);
    }
  }
  return all.filter(row => keep.has(row.category.id));
}
