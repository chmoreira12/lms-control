package io.lmscontrol.academic.categories;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class CategoryCommandTest {
    private static final String ID = "00000000-0000-4000-8000-000000000001";
    @Test void canonicalizesFieldOrderAndRejectsUntrustedFields() {
        var a = CategoryCommand.parse("{\"operationId\":\""+ID+"\",\"action\":\"CREATE\",\"parentId\":0,\"name\":\"Lab\"}");
        var b = CategoryCommand.parse("{\"name\":\"Lab\",\"parentId\":0,\"action\":\"CREATE\",\"operationId\":\""+ID+"\"}");
        assertThat(a.hash()).isEqualTo(b.hash());
        assertThatThrownBy(() -> CategoryCommand.parse(a.json().replace("}",",\"actorId\":1}")))
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test void validatesOperationSpecificFields() {
        for (String body : java.util.List.of(
                "{\"action\":\"DELETE\",\"categoryId\":1}",
                "{\"action\":\"MOVE\",\"categoryId\":1,\"parentId\":-1}",
                "{\"action\":\"RENAME\",\"categoryId\":1,\"name\":\"<b>x</b>\"}",
                "{\"action\":\"VISIBILITY\",\"categoryId\":1,\"visible\":1}")) {
            assertThatThrownBy(() -> CategoryCommand.parse(body.replace("{","{\"operationId\":\""+ID+"\",")))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
