import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { AccessDenied, CategoryApi, SessionScope } from './categories/category-api.service';
import { buildTree, Category, CategoryNode, visibleRows } from './categories/category.model';

type State = 'loading' | 'signed-out' | 'ready' | 'error';

@Component({
  selector: 'lms-root',
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss',
})
export class AppComponent implements OnInit, OnDestroy {
  private readonly api = inject(CategoryApi);
  private generation = 0;
  readonly state = signal<State>('loading');
  readonly scope = signal<SessionScope | null>(null);
  readonly items = signal<readonly Category[]>([]);
  readonly roots = signal<readonly CategoryNode[]>([]);
  readonly collapsed = signal<ReadonlySet<number>>(new Set());
  readonly query = signal('');
  readonly message = signal('');
  readonly rows = computed(() => visibleRows(this.roots(), this.collapsed(), this.query()));
  readonly visibleCount = computed(() => this.items().filter(item => item.visible).length);
  readonly hiddenCount = computed(() => this.items().length - this.visibleCount());

  ngOnInit(): void { void this.refresh(); }
  ngOnDestroy(): void { this.generation++; }

  private reset(): void {
    this.scope.set(null);
    this.items.set([]);
    this.roots.set([]);
    this.query.set('');
    this.collapsed.set(new Set());
    this.message.set('');
  }

  async refresh(): Promise<void> {
    const current = ++this.generation;
    this.reset();
    this.state.set('loading');
    try {
      const scope = await this.api.session();
      if (current !== this.generation) return;
      const items = await this.api.categories(() => current === this.generation);
      if (current !== this.generation) return;
      const roots = buildTree(items);
      this.scope.set(scope);
      this.items.set(items);
      this.roots.set(roots);
      this.state.set('ready');
    } catch (error) {
      if (current !== this.generation) return;
      this.reset();
      if (error instanceof AccessDenied) {
        this.state.set('signed-out');
        this.message.set('Sua sessão não está disponível ou o acesso foi negado. Entre novamente pelo Moodle.');
      } else {
        this.state.set('error');
        this.message.set('Não foi possível confirmar o acesso ou carregar as categorias. Nenhum dado anterior foi mantido.');
      }
    }
  }

  toggle(id: number): void {
    const next = new Set(this.collapsed());
    if (next.has(id)) next.delete(id); else next.add(id);
    this.collapsed.set(next);
  }

  collapseAll(): void {
    this.collapsed.set(new Set(this.items().map(item => item.id)));
  }
  expandAll(): void { this.collapsed.set(new Set()); }

  async logout(): Promise<void> {
    const current = ++this.generation;
    this.reset();
    this.state.set('loading');
    try {
      await this.api.logout();
      if (current !== this.generation) return;
      this.state.set('signed-out');
      this.message.set('Sessão encerrada na central.');
    } catch {
      if (current !== this.generation) return;
      this.state.set('error');
      this.message.set('Não foi possível confirmar o encerramento da sessão. Os dados foram removidos da tela. Tente sair novamente.');
    }
  }
}
