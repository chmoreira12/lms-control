import { buildTree, visibleRows, Category } from './category.model';
const data: Category[] = [
  { id: 1, parentId: null, name: 'Educação', visible: true },
  { id: 2, parentId: 1, name: 'Formação', visible: true },
  { id: 3, parentId: null, name: 'Pesquisa', visible: false },
];
describe('category hierarchy', () => {
  it('builds parent relationships independent of arrival order', () => {
    const tree = buildTree([data[1], data[0], data[2]]);
    expect(tree[0].children[0].id).toBe(2);
    expect(visibleRows(tree, new Set(), '').map(row => row.category.id)).toEqual([1, 2, 3]);
  });
  it('collapses and retains ancestors in accent-insensitive search', () => {
    const tree = buildTree(data);
    expect(visibleRows(tree, new Set([1]), '').map(row => row.category.id)).toEqual([1, 3]);
    expect(visibleRows(tree, new Set([1]), 'formacao').map(row => row.category.id)).toEqual([1, 2]);
  });
  it('rejects duplicates, missing parents and cycles', () => {
    expect(() => buildTree([data[0], data[0]])).toThrow();
    expect(() => buildTree([data[1]])).toThrow();
    expect(() => buildTree([{ ...data[0], parentId: 2 }, data[1]])).toThrow();
  });
});
