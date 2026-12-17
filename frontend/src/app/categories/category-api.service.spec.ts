import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AccessDenied, CategoryApi, parsePage } from './category-api.service';

describe('category authority client', () => {
  beforeEach(() => TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()],
  }));
  afterEach(() => {
    try { TestBed.inject(HttpTestingController).verify(); }
    finally { TestBed.resetTestingModule(); }
  });

  it('reads all pages using the last authorized cursor', async () => {
    const api = TestBed.inject(CategoryApi);
    const http = TestBed.inject(HttpTestingController);
    const result = api.categories();
    const items = Array.from({length: 50}, (_, i) => ({
      id: i + 1, parentId: null, name: 'Category', visible: true,
    }));
    http.expectOne('/api/v1/categories').flush({ items, nextAfter: 50 });
    const next = await vi.waitFor(() => http.expectOne('/api/v1/categories?after=50'));
    next.flush({
      items: [{ id: 51, parentId: 1, name: 'Child', visible: false }], nextAfter: null,
    });
    expect((await result).length).toBe(51);
  });

  it('rejects invalid or non-progressing cursor', () => {
    expect(() => parsePage({items: [], nextAfter: 1}, 0)).toThrow();
    expect(() => parsePage({items: [{id: 1, parentId: 1, name: 'A', visible: true}], nextAfter: null}, 0)).toThrow();
  });

  it('reconciles an unknown result with GET and never repeats the write', async () => {
    const api = TestBed.inject(CategoryApi);
    const http = TestBed.inject(HttpTestingController);
    const id = '00000000-0000-4000-8000-000000000001';
    const command = { operationId: id, action: 'CREATE' as const, parentId: 0, name: 'Lab' };
    const body = { operationId: id, action: 'CREATE', status: 'UNKNOWN', categoryId: null,
      createdAt: '2026-12-16T00:00:00Z', updatedAt: '2026-12-16T00:00:00Z' };
    const result = api.mutate(command);
    const request = http.expectOne('/api/v1/categories/operations');
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get('X-LMS-CSRF')).toBe('category-write');
    expect(request.request.body).toEqual(command);
    request.flush(body, { status: 202, statusText: 'Accepted' });
    expect((await result).status).toBe('UNKNOWN');
    const confirmed = api.reconcile(id);
    const lookup = http.expectOne('/api/v1/categories/operations?operationId=' + id);
    expect(lookup.request.method).toBe('GET');
    lookup.flush({...body, status: 'SUCCEEDED', categoryId: 5});
    expect((await confirmed).categoryId).toBe(5);
    http.expectNone(r => r.method === 'POST');
  });

  it('preserves read-only mode when the operations route is disabled', async () => {
    const result = TestBed.inject(CategoryApi).operationHistory();
    TestBed.inject(HttpTestingController).expectOne('/api/v1/categories/operations')
      .flush(null, { status: 403, statusText: 'Forbidden' });
    expect(await result).toBeNull();
  });

  it('maps denied session and keeps logout same-origin with CSRF header', async () => {
    const api = TestBed.inject(CategoryApi);
    const http = TestBed.inject(HttpTestingController);
    const denied = api.session();
    http.expectOne('/auth/lab/session').flush(null, {status: 401, statusText: 'Unauthorized'});
    await expect(denied).rejects.toBeInstanceOf(AccessDenied);
    const logout = api.logout();
    const req = http.expectOne('/auth/lab/logout');
    expect(req.request.method).toBe('POST');
    expect(req.request.headers.get('X-LMS-CSRF')).toBe('logout');
    req.flush(null, {status: 204, statusText: 'No Content'});
    await logout;
  });
});
