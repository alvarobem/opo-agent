package io.github.alvarobem.opoagent.rag.adapter.out.persistence;

import io.github.alvarobem.opoagent.rag.application.port.in.CorpusUnavailableException;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;

import java.util.function.Supplier;

/**
 * Where a store failure leaves this module: the callers of the input ports learn that the corpus did not answer,
 * not which infrastructure failed. A database that is down fails either on the statement
 * ({@link DataAccessException}) or when a transaction is opened ({@link TransactionException}).
 */
final class CorpusAccess {

    private CorpusAccess() {
    }

    static <T> T unavailableOnFailure(Supplier<T> access) {
        try {
            return access.get();
        } catch (DataAccessException | TransactionException e) {
            throw new CorpusUnavailableException("The corpus did not answer.", e);
        }
    }

    static void unavailableOnFailure(Runnable access) {
        unavailableOnFailure(() -> {
            access.run();
            return null;
        });
    }
}
