package ca.hcmc.uvic.staticsearch.saxon;

import net.sf.saxon.Configuration;
import net.sf.saxon.lib.Initializer;

/**
 * Registers staticSearch Saxon extension functions.
 */
public final class StaticSearchInitializer implements Initializer {
    @Override
    public void initialize(Configuration configuration) {
        configuration.registerExtensionFunction(new IcuTokenizerJsonFunction());
    }
}
