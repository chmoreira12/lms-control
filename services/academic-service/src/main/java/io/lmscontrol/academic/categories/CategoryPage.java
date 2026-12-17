package io.lmscontrol.academic.categories;

import java.util.List;

/** A flat, authorized hierarchy projection. A null parent denotes a visible root. */
public record CategoryPage(List<Category> items, Long nextAfter) {
    public CategoryPage {
        items = List.copyOf(items);
    }

    public record Category(long id, Long parentId, String name, boolean visible) {}
}
