import { TestBed } from '@angular/core/testing';
import { AppComponent } from './app.component';
import { AccessDenied, CategoryApi } from './categories/category-api.service';

describe('category workspace', () => {
  const api = {
    session: vi.fn(), categories: vi.fn(), logout: vi.fn(), operationHistory: vi.fn(), mutate: vi.fn(), reconcile: vi.fn(),
  };
  beforeEach(() => {
    vi.resetAllMocks();
    api.session.mockResolvedValue('category');
    api.categories.mockResolvedValue([
      { id: 1, parentId: null, name: 'Root', visible: true },
      { id: 2, parentId: 1, name: 'Child', visible: false },
    ]);
    api.logout.mockResolvedValue(undefined);
    api.operationHistory.mockResolvedValue(null);
    TestBed.configureTestingModule({providers: [{provide: CategoryApi, useValue: api}]});
  });

  it('renders authorized categories and clears data on logout', async () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    await vi.waitFor(() => expect(fixture.componentInstance.state()).toBe('ready'));
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Child');
    expect(fixture.componentInstance.items().length).toBe(2);
    await fixture.componentInstance.logout();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).not.toContain('Child');
    expect(fixture.componentInstance.items()).toEqual([]);
  });

  it('does not request category data when the session is denied', async () => {
    api.session.mockRejectedValue(new AccessDenied());
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    await vi.waitFor(() => expect(fixture.componentInstance.state()).toBe('signed-out'));
    fixture.detectChanges();
    expect(api.categories).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Entrar pelo Moodle');
  });

  it('requires confirmation for a scoped create and submits one opaque key', async () => {
    api.operationHistory.mockResolvedValue([]);
    api.mutate.mockImplementation(async command => ({ operationId: command.operationId, action: command.action,
      status: 'SUCCEEDED', categoryId: 3, createdAt: '2026-12-16T00:00:00Z', updatedAt: '2026-12-16T00:00:00Z' }));
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    await vi.waitFor(() => expect(fixture.componentInstance.state()).toBe('ready'));
    const c = fixture.componentInstance;
    c.openOperation('CREATE');
    c.selectParent('1');
    c.categoryName.set('Nova');
    expect(c.canSubmit()).toBe(false);
    c.confirmed.set(true);
    await c.submitOperation();
    expect(api.mutate).toHaveBeenCalledTimes(1);
    expect(api.mutate.mock.calls[0][0]).toMatchObject({action: 'CREATE', parentId: 1, name: 'Nova'});
    expect(c.operationNotice()).toContain('concluída');
  });

  it('discards stale data on refresh failure', async () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    await vi.waitFor(() => expect(fixture.componentInstance.state()).toBe('ready'));
    api.categories.mockRejectedValue(new Error('Failure'));
    await fixture.componentInstance.refresh();
    fixture.detectChanges();
    expect(fixture.componentInstance.items()).toEqual([]);
    expect(fixture.componentInstance.state()).toBe('error');
  });
});
