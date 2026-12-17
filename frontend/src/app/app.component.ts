import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { AccessDenied, CategoryApi, SessionScope } from './categories/category-api.service';
import { buildTree, Category, CategoryNode, visibleRows } from './categories/category.model';

import { CategoryAction, CategoryCommand, CategoryOperation, actionLabel, statusLabel } from './categories/category-operation.model';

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
  readonly history = signal<readonly CategoryOperation[] | null>(null);
  readonly operationNotice = signal('');
  readonly action = signal<CategoryAction | null>(null);
  readonly targetId = signal<number | null>(null);
  readonly parentId = signal<number | null>(null);
  readonly categoryName = signal('');
  readonly desiredVisibility = signal(true);
  readonly confirmed = signal(false);
  readonly writing = signal(false);
  readonly unresolvedId = signal<string | null>(null);
  readonly actionLabel = actionLabel;
  readonly statusLabel = statusLabel;
  readonly visibleCount = computed(() => this.items().filter(item => item.visible).length);
  readonly hiddenCount = computed(() => this.items().length - this.visibleCount());

  ngOnInit(): void { void this.refresh(); }
  ngOnDestroy(): void { this.generation++; }

  private reset(): void {
    this.scope.set(null);
    this.history.set(null);
    this.action.set(null);
    this.confirmed.set(false);
    this.writing.set(false);
    this.operationNotice.set('');
    this.unresolvedId.set(null);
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
      const history = await this.api.operationHistory();
      if (current !== this.generation) return;
      this.history.set(history);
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

  openOperation(action: CategoryAction): void {
    if (this.history() === null || this.writing()) return;
    this.action.set(action);
    this.targetId.set(null);
    this.parentId.set(this.scope() === 'system' ? 0 : null);
    this.categoryName.set('');
    this.desiredVisibility.set(true);
    this.confirmed.set(false);
    this.operationNotice.set('');
  }

  selectTarget(value: string): void {
    const id = Number(value);
    const selected = this.items().find(item => item.id === id);
    this.targetId.set(selected?.id ?? null);
    if (this.action() === 'RENAME') this.categoryName.set(selected?.name ?? '');
    if (this.action() === 'VISIBILITY') this.desiredVisibility.set(!(selected?.visible ?? false));
    this.confirmed.set(false);
  }

  selectParent(value: string): void {
    const id = value === '' ? null : Number(value);
    this.parentId.set(id);
    this.confirmed.set(false);
  }

  canSubmit(): boolean {
    const action = this.action();
    const name = this.categoryName().trim();
    if (!action || !this.confirmed() || this.writing()) return false;
    if ((action === 'CREATE' || action === 'RENAME') &&
        (!name || [...name].length > 100 || /[<>]/.test(name))) return false;
    if (action !== 'CREATE' && !this.targetId()) return false;
    if ((action === 'CREATE' || action === 'MOVE') && this.parentId() === null) return false;
    if (action === 'MOVE' && this.parentId() === this.targetId()) return false;
    if ((action === 'MOVE' || action === 'VISIBILITY') && this.scope() !== 'system') return false;
    return true;
  }

  async submitOperation(): Promise<void> {
    if (!this.canSubmit()) return;
    const current = this.generation;
    const operationId = crypto.randomUUID();
    const action = this.action()!;
    let command: CategoryCommand;
    switch (action) {
      case 'CREATE': command = {operationId, action, parentId: this.parentId()!, name: this.categoryName().trim()}; break;
      case 'RENAME': command = {operationId, action, categoryId: this.targetId()!, name: this.categoryName().trim()}; break;
      case 'MOVE': command = {operationId, action, categoryId: this.targetId()!, parentId: this.parentId()!}; break;
      case 'VISIBILITY': command = {operationId, action, categoryId: this.targetId()!, visible: this.desiredVisibility()}; break;
    }
    this.writing.set(true);
    this.confirmed.set(false);
    try {
      const receipt = await this.api.mutate(command);
      if (current !== this.generation) return;
      this.action.set(null);
      await this.refresh();
      if (this.state() === 'ready') {
        this.operationNotice.set(receipt.status === 'SUCCEEDED' ? 'Alteração concluída no Moodle.'
          : receipt.status === 'REJECTED' ? 'Operação negada pelas permissões ou regras do Moodle.'
          : 'Resultado indeterminado. Consulte o histórico antes de tentar outra alteração.');
        if (receipt.status === 'UNKNOWN' || receipt.status === 'PENDING') this.unresolvedId.set(operationId);
      }
    } catch {
      if (current !== this.generation) return;
      this.action.set(null);
      await this.refresh();
      if (this.state() === 'ready') {
        this.unresolvedId.set(operationId);
        this.operationNotice.set('Não foi possível confirmar o resultado. Consulte o histórico; não repita a operação automaticamente.');
      }
    }
  }

  async checkOperation(id: string): Promise<void> {
    if (this.writing()) return;
    const current = this.generation;
    this.writing.set(true);
    try {
      const receipt = await this.api.reconcile(id);
      if (current !== this.generation) return;
      await this.refresh();
      if (this.state() === 'ready') {
        this.operationNotice.set('Resultado consultado: ' + statusLabel[receipt.status] + '.');
        if (receipt.status === 'UNKNOWN' || receipt.status === 'PENDING') this.unresolvedId.set(id);
      }
    } catch {
      if (current !== this.generation) return;
      this.writing.set(false);
      this.operationNotice.set('Ainda não foi possível confirmar a operação. Nenhuma escrita foi repetida.');
    }
  }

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
