package ca.hcmc.uvic.staticsearch.saxon;

import ca.hcmc.uvic.staticsearch.tokenization.IcuTokenizerService;
import net.sf.saxon.lib.ExtensionFunctionCall;
import net.sf.saxon.lib.ExtensionFunctionDefinition;
import net.sf.saxon.om.Sequence;
import net.sf.saxon.om.StructuredQName;
import net.sf.saxon.trans.XPathException;
import net.sf.saxon.value.SequenceType;
import net.sf.saxon.value.StringValue;

/**
 * Saxon extension wrapper around the ICU tokenizer service.
 */
public final class IcuTokenizerJsonFunction extends ExtensionFunctionDefinition {
    public static final String NAMESPACE = "http://hcmc.uvic.ca/ns/staticSearch/tokenizer";
    private final IcuTokenizerService tokenizerService = new IcuTokenizerService();

    @Override
    public StructuredQName getFunctionQName() {
        return new StructuredQName("sstok", NAMESPACE, "segment-text-json");
    }

    @Override
    public int getMinimumNumberOfArguments() {
        return 2;
    }

    @Override
    public int getMaximumNumberOfArguments() {
        return 2;
    }

    @Override
    public SequenceType[] getArgumentTypes() {
        return new SequenceType[]{SequenceType.SINGLE_STRING, SequenceType.SINGLE_STRING};
    }

    @Override
    public SequenceType getResultType(SequenceType[] suppliedArgumentTypes) {
        return SequenceType.SINGLE_STRING;
    }

    @Override
    public ExtensionFunctionCall makeCallExpression() {
        return new ExtensionFunctionCall() {
            @Override
            public Sequence call(net.sf.saxon.expr.XPathContext context, Sequence[] arguments) throws XPathException {
                final String input = arguments[0].head().getStringValue();
                final String locale = arguments[1].head().getStringValue();
                return new StringValue(tokenizerService.segmentAsJson(input, locale));
            }
        };
    }
}
