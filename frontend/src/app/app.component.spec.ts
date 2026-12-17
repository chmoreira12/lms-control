import { TestBed } from '@angular/core/testing';
import { AppComponent } from './app.component';
import { AccessDenied, CategoryApi } from './categories/category-api.service';

describe('category workspace', () => {
  const api = {
    session: vi.fn(), categories: vi.fn(), logout: vi.fn(),
  };
  beforeEach(() => {
    vi.resetAllMocks();
    api.session.mockResolvedValue('category');
    api.categories.mockResolvedValue([
      { id: 1, parentId: null, name: 'Root', visible: true },
      { id: 2, parentId: 1, name: 'Child', visible: false },
    ]);
    api.logout.mockResolvedValue(undefined);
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
