import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom, timeout } from 'rxjs';
import { Category, CategoryPage } from './category.model';
import { CategoryCommand, CategoryOperation, parseOperation } from './category-operation.model';

export type SessionScope = 'system' | 'category';
export class AccessDenied extends Error {}
function record(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}
function validId(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value > 0 && value <= 9_999_999_999;
}
export function parsePage(value: unknown, after: number): CategoryPage {
  if (!record(value) || !Array.isArray(value['items']) || value['items'].length > 50 ||
      !Object.hasOwn(value, 'nextAfter')) throw new Error('Invalid category page');
  const items: Category[] = [];
  let previous = after;
  for (const item of value['items'] as unknown[]) {
    if (!record(item) || !validId(item['id']) || item['id'] <= previous ||
        !(item['parentId'] === null || validId(item['parentId'])) ||
        item['parentId'] === item['id'] || typeof item['name'] !== 'string' ||
        typeof item['visible'] !== 'boolean') throw new Error('Invalid category');
    items.push({ id: item['id'], parentId: item['parentId'], name: item['name'], visible: item['visible'] });
    previous = item['id'];
  }
  const next = value['nextAfter'];
  if (next !== null && (!validId(next) || items.length !== 50 || next !== previous))
    throw new Error('Invalid category cursor');
  return { items, nextAfter: next };
}

@Injectable({ providedIn: 'root' })
export class CategoryApi {
  private readonly http = inject(HttpClient);

  async session(): Promise<SessionScope> {
    const result = await this.get('/auth/lab/session');
    if (!record(result) || result['authenticated'] !== true ||
        (result['scope'] !== 'system' && result['scope'] !== 'category'))
      throw new Error('Invalid session response');
    return result['scope'];
  }

  async categories(active: () => boolean = () => true): Promise<readonly Category[]> {
    const items: Category[] = [];
    let after = 0;
    for (let page = 0; page < 25; page++) {
      if (!active()) throw new Error('Request superseded');
      const path = after === 0 ? '/api/v1/categories' : '/api/v1/categories?after=' + after;
      const response = parsePage(await this.get(path), after);
      items.push(...response.items);
      if (response.nextAfter === null) return items;
      after = response.nextAfter;
    }
    // Never show an incomplete tree as a successful full result.
    throw new Error('Category page limit exceeded');
  }

  async operationHistory(): Promise<readonly CategoryOperation[] | null> {
    try {
      const result = await this.get('/api/v1/categories/operations');
      if (!Array.isArray(result) || result.length > 50) throw new Error('Invalid history');
      return result.map(parseOperation);
    } catch (error) {
      // A disabled write route must not break the validated read-only workspace.
      if (error instanceof AccessDenied) return null;
      throw error;
    }
  }

  async mutate(command: CategoryCommand): Promise<CategoryOperation> {
    const result = await firstValueFrom(this.http.post<unknown>('/api/v1/categories/operations', command, {
      headers: new HttpHeaders({ 'X-LMS-CSRF': 'category-write' }),
    }).pipe(timeout(65_000)));
    const receipt = parseOperation(result);
    if (receipt.operationId !== command.operationId || receipt.action !== command.action)
      throw new Error('Mismatched operation receipt');
    return receipt;
  }

  async reconcile(id: string): Promise<CategoryOperation> {
    const result = parseOperation(await this.get('/api/v1/categories/operations?operationId=' + encodeURIComponent(id)));
    if (result.operationId !== id) throw new Error('Mismatched operation receipt');
    return result;
  }

  async logout(): Promise<void> {
    await firstValueFrom(this.http.post('/auth/lab/logout', null, {
      headers: new HttpHeaders({ 'X-LMS-CSRF': 'logout' }), observe: 'response',
    }).pipe(timeout(20_000)));
  }

  private async get(path: string): Promise<unknown> {
    try {
      return await firstValueFrom(this.http.get<unknown>(path, {
        headers: new HttpHeaders({ 'Cache-Control': 'no-cache' }),
      }).pipe(timeout(45_000)));
    } catch (error) {
      if (error instanceof HttpErrorResponse && (error.status === 401 || error.status === 403))
        throw new AccessDenied();
      throw error;
    }
  }
}
