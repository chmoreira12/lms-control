package io.lmscontrol.academic.categories;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class IdentityCategoryClientTest {
    @Test void acceptsAuthorizedHierarchyProjection() {
        var page = IdentityCategoryClient.parse("""
                {"items":[{"id":1,"parentId":null,"name":"Root","visible":true},
                {"id":2,"parentId":1,"name":"Child","visible":false}],"nextAfter":null}
                """, 0);
        assertThat(page.items()).containsExactly(new CategoryPage.Category(1, null, "Root", true),
                new CategoryPage.Category(2, 1L, "Child", false));
        assertThat(page.nextAfter()).isNull();
    }

    @Test void rejectsUnknownFieldsAndNonMonotonicIds() {
        for (String body : java.util.List.of(
                "{\"items\":[{\"id\":1,\"parentId\":null,\"name\":\"Root\",\"visible\":true,\"actorId\":7}],\"nextAfter\":null}",
                "{\"items\":[{\"id\":1,\"parentId\":1,\"name\":\"Root\",\"visible\":true}],\"nextAfter\":null}",
                "{\"items\":[],\"nextAfter\":9}",
                "{\"items\":[{\"id\":0,\"parentId\":null,\"name\":\"Root\",\"visible\":true}],\"nextAfter\":null}")) {
            assertThatThrownBy(() -> IdentityCategoryClient.parse(body, 0))
                    .isInstanceOf(IdentityCategoryClient.Failure.class);
        }
    }
}
