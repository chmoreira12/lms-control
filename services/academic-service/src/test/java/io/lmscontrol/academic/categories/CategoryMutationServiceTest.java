package io.lmscontrol.academic.categories;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@Testcontainers
@SpringBootTest
class CategoryMutationServiceTest {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.6");
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired CategoryOperationJournal journal;
    @Autowired JdbcTemplate jdbc;
    private IdentityCategoryMutationClient authority;
    private CategoryMutationService service;
    private CategoryCommand command;
    private static final long ACTOR = 42;
    private static final String TOKEN = "x".repeat(43);

    @BeforeEach void reset() {
        jdbc.update("DELETE FROM academic_operation");
        authority = mock(IdentityCategoryMutationClient.class);
        service = new CategoryMutationService(journal, authority);
        command = CategoryCommand.parse("""
                {"operationId":"%s","action":"CREATE","parentId":0,"name":"Lab"}
                """.formatted(UUID.randomUUID()));
    }

    @Test void successfulReplayDoesNotDispatchAgainAndPayloadConflictIsDenied() {
        when(authority.execute(TOKEN, command)).thenReturn(new IdentityCategoryMutationClient.Receipt("SUCCEEDED", 99L));
        var first = service.execute(ACTOR, TOKEN, command);
        assertThat(first.status()).isEqualTo("SUCCEEDED");
        assertThat(first.categoryId()).isEqualTo(99L);
        assertThat(service.execute(ACTOR, TOKEN, command)).isEqualTo(first);
        assertThatThrownBy(() -> service.execute(ACTOR, TOKEN, CategoryCommand.parse(command.json().replace("Lab", "Other"))))
                .isInstanceOf(CategoryMutationService.Conflict.class);
        assertThatThrownBy(() -> service.execute(43, TOKEN, command)).isInstanceOf(CategoryMutationService.Conflict.class);
        verify(authority, times(1)).execute(TOKEN, command);
        verifyNoMoreInteractions(authority);
        assertThat(service.recent(ACTOR)).containsExactly(first);
        assertThat(service.recent(43)).isEmpty();
    }

    @Test void ambiguousWriteUsesReceiptLookupNeverReplay() {
        when(authority.execute(TOKEN, command)).thenReturn(new IdentityCategoryMutationClient.Receipt("UNKNOWN", null));
        when(authority.status(TOKEN, command.id())).thenReturn(new IdentityCategoryMutationClient.Receipt("UNKNOWN", null),
                new IdentityCategoryMutationClient.Receipt("SUCCEEDED", 99L));
        assertThat(service.execute(ACTOR, TOKEN, command).status()).isEqualTo("UNKNOWN");
        assertThat(service.execute(ACTOR, TOKEN, command).status()).isEqualTo("UNKNOWN");
        assertThat(service.status(ACTOR, TOKEN, command.id()).status()).isEqualTo("SUCCEEDED");
        verify(authority, times(1)).execute(TOKEN, command);
        verify(authority, times(2)).status(TOKEN, command.id());
        assertThatThrownBy(() -> service.status(43, TOKEN, command.id())).isInstanceOf(CategoryMutationService.Conflict.class);
    }

    @Test void rejectedReceiptIsTerminal() {
        when(authority.execute(TOKEN, command)).thenReturn(new IdentityCategoryMutationClient.Receipt("REJECTED", null));
        assertThat(service.execute(ACTOR, TOKEN, command).status()).isEqualTo("REJECTED");
        assertThat(service.execute(ACTOR, TOKEN, command).status()).isEqualTo("REJECTED");
        verify(authority, times(1)).execute(TOKEN, command);
        verifyNoMoreInteractions(authority);
    }

    @Test void concurrentReplayReservesOnlyOneDispatch() throws Exception {
        var dispatched = new CountDownLatch(1);
        var finish = new CountDownLatch(1);
        when(authority.execute(TOKEN, command)).thenAnswer(invocation -> {
            dispatched.countDown();
            if (!finish.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Test timeout");
            return new IdentityCategoryMutationClient.Receipt("SUCCEEDED", 99L);
        });
        when(authority.status(TOKEN, command.id())).thenReturn(new IdentityCategoryMutationClient.Receipt("UNKNOWN", null));
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = pool.submit(() -> service.execute(ACTOR, TOKEN, command));
            try {
                assertThat(dispatched.await(10, TimeUnit.SECONDS)).isTrue();
                var duplicate = pool.submit(() -> service.execute(ACTOR, TOKEN, command));
                assertThat(duplicate.get(10, TimeUnit.SECONDS).status()).isEqualTo("UNKNOWN");
            } finally {
                finish.countDown();
            }
            assertThat(first.get(10, TimeUnit.SECONDS).status()).isEqualTo("SUCCEEDED");
        }
        verify(authority, times(1)).execute(TOKEN, command);
        assertThat(service.recent(ACTOR)).hasSize(1);
    }

    @Test void abandonedIntentIsNeverAutomaticallyDispatched() {
        assertThat(journal.reserve(command, ACTOR)).isTrue();
        when(authority.status(TOKEN, command.id())).thenReturn(new IdentityCategoryMutationClient.Receipt("UNKNOWN", null));
        assertThat(service.execute(ACTOR, TOKEN, command).status()).isEqualTo("UNKNOWN");
        verify(authority, never()).execute(anyString(), any());
        verify(authority).status(TOKEN, command.id());
    }
}
