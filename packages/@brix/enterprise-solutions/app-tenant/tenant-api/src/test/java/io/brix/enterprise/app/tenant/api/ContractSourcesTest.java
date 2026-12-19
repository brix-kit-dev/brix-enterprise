package io.brix.enterprise.app.tenant.api;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import io.runtime.contract.generator.ContractSources;

/**
 * The published schemas are the ones {@code src/main/brix/contracts.api} pins: a published version never changes, a
 * change is a new version. {@code -Dbrix.contracts.write=true} writes the file again.
 */
class ContractSourcesTest {

    @Test
    void thePublishedContractsAreThePinnedOnes() {
        ContractSources.verify(Path.of(""), "io.brix.enterprise.app.tenant.api");
    }
}
