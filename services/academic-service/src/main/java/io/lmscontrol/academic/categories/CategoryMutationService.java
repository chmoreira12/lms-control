package io.lmscontrol.academic.categories;

import java.util.List;
import java.util.UUID;

/** At most one dispatch for a journal key; recovery is receipt lookup, never replay. */
final class CategoryMutationService {
    static final class Conflict extends RuntimeException {}
    private final CategoryOperationJournal journal;
    private final IdentityCategoryMutationClient authority;
    CategoryMutationService(CategoryOperationJournal journal, IdentityCategoryMutationClient authority) {
        this.journal = journal;
        this.authority = authority;
    }
    CategoryOperationJournal.View execute(long actor, String token, CategoryCommand command) {
        boolean reserved = journal.reserve(command, actor);
        var entry = journal.find(command.id(), actor).orElseThrow(Conflict::new);
        if (!command.hash().equals(entry.hash())) throw new Conflict();
        if (reserved) {
            var result = authority.execute(token, command);
            journal.complete(command.id(), actor, result.status(), result.categoryId());
        } else if (pending(entry.status())) {
            // A crash may have happened before or after dispatch. Never submit again.
            reconcile(actor, token, command.id());
        }
        return journal.find(command.id(), actor).orElseThrow(Conflict::new).view();
    }
    CategoryOperationJournal.View status(long actor, String token, UUID id) {
        var entry = journal.find(id, actor).orElseThrow(Conflict::new);
        if (pending(entry.status())) reconcile(actor, token, id);
        return journal.find(id, actor).orElseThrow(Conflict::new).view();
    }
    List<CategoryOperationJournal.View> recent(long actor) { return journal.recent(actor); }
    private void reconcile(long actor, String token, UUID id) {
        var result = authority.status(token, id);
        journal.complete(id, actor, result.status(), result.categoryId());
    }
    private static boolean pending(String status) {
        return "PENDING".equals(status) || "UNKNOWN".equals(status);
    }
}
