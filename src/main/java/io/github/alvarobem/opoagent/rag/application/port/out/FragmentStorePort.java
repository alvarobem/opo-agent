package io.github.alvarobem.opoagent.rag.application.port.out;

import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;
import io.github.alvarobem.opoagent.rag.domain.Fragment;

import java.util.List;

/** Where fragments are kept and searched. */
public interface FragmentStorePort {

    /**
     * Makes {@code fragments} the only fragments of {@code version}: whatever was stored for that version is
     * replaced, so indexing the same version again, even with another size limit, leaves no stale or duplicate rows.
     */
    void replaceFragments(ArticleVersion version, List<Fragment> fragments);
}
