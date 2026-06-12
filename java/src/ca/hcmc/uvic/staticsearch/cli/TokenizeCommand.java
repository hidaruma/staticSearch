package ca.hcmc.uvic.staticsearch.cli;

import ca.hcmc.uvic.staticsearch.saxon.IcuTokenizerJsonFunction;
import net.sf.saxon.s9api.Processor;
import net.sf.saxon.s9api.SaxonApiException;
import net.sf.saxon.s9api.Serializer;
import net.sf.saxon.s9api.XsltCompiler;
import net.sf.saxon.s9api.XsltExecutable;
import net.sf.saxon.s9api.XsltTransformer;

import javax.xml.transform.stream.StreamSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Applies tokenize.xsl across a collection using Saxon plus staticSearch extensions.
 */
public final class TokenizeCommand {
    private TokenizeCommand() {
    }

    public static void main(String[] args) throws Exception {
        final Arguments cli = Arguments.parse(args);
        final Processor processor = new Processor(false);
        processor.registerExtensionFunction(new IcuTokenizerJsonFunction());

        final XsltCompiler compiler = processor.newXsltCompiler();
        final XsltExecutable executable = compiler.compile(new StreamSource(cli.stylesheet().toFile()));

        final List<String> patterns = Files.readAllLines(cli.patternsetFile(), StandardCharsets.UTF_8).stream()
            .map(String::trim)
            .filter(line -> !line.isEmpty())
            .collect(Collectors.toList());

        final List<Path> sourceFiles = collectSourceFiles(cli.inputDir(), cli.tempFolderName(), patterns);
        for (Path sourceFile : sourceFiles) {
            transformOne(processor, executable, cli.inputDir(), cli.outputDir(), sourceFile);
        }
    }

    private static List<Path> collectSourceFiles(Path inputDir, String tempFolderName, List<String> patterns) throws IOException {
        try (Stream<Path> pathStream = Files.walk(inputDir)) {
            return pathStream
                .filter(Files::isRegularFile)
                .filter(path -> !isInsideTempFolder(inputDir, path, tempFolderName))
                .filter(path -> matchesAnyPattern(inputDir, path, patterns))
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.toCollection(ArrayList::new));
        }
    }

    private static boolean isInsideTempFolder(Path inputDir, Path path, String tempFolderName) {
        for (Path part : inputDir.relativize(path)) {
            if (tempFolderName.equals(part.toString())) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesAnyPattern(Path inputDir, Path path, List<String> patterns) {
        final String relativePath = inputDir.relativize(path).toString().replace('\\', '/');
        final Path relative = Path.of(relativePath);
        for (String pattern : patterns) {
            final String normalizedPattern = pattern.replace('\\', '/');
            if (relative.getFileSystem().getPathMatcher("glob:" + normalizedPattern).matches(relative)) {
                return true;
            }
            if (normalizedPattern.startsWith("**/")
                && relative.getFileSystem().getPathMatcher("glob:" + normalizedPattern.substring(3)).matches(relative)) {
                return true;
            }
        }
        return false;
    }

    private static void transformOne(Processor processor, XsltExecutable executable, Path inputDir, Path outputDir, Path sourceFile)
        throws SaxonApiException, IOException {
        final Path relativePath = inputDir.relativize(sourceFile);
        final Path outputFile = outputDir.resolve(rewriteOutputPath(relativePath));
        Files.createDirectories(outputFile.getParent());

        final XsltTransformer transformer = executable.load();
        transformer.setSource(new StreamSource(sourceFile.toFile()));

        final Serializer serializer = processor.newSerializer(outputFile.toFile());
        transformer.setDestination(serializer);
        transformer.transform();
    }

    private static Path rewriteOutputPath(Path relativePath) {
        final String fileName = relativePath.getFileName().toString();
        final int lastDot = fileName.lastIndexOf('.');
        final String rewritten = (lastDot >= 0 ? fileName.substring(0, lastDot) : fileName) + "_tokenized.html";
        return relativePath.getParent() == null ? Path.of(rewritten) : relativePath.getParent().resolve(rewritten);
    }

    private record Arguments(Path stylesheet, Path inputDir, Path outputDir, Path patternsetFile, String tempFolderName) {
        private static Arguments parse(String[] args) {
            Path stylesheet = null;
            Path inputDir = null;
            Path outputDir = null;
            Path patternsetFile = null;
            String tempFolderName = "ssTemp";

            for (String arg : args) {
                final int eq = arg.indexOf('=');
                if (eq <= 0) {
                    throw new IllegalArgumentException("Expected key=value argument, got: " + arg);
                }
                final String key = arg.substring(0, eq).toLowerCase(Locale.ROOT);
                final String value = arg.substring(eq + 1);
                switch (key) {
                    case "stylesheet" -> stylesheet = Path.of(value);
                    case "inputdir" -> inputDir = Path.of(value);
                    case "outputdir" -> outputDir = Path.of(value);
                    case "patternsetfile" -> patternsetFile = Path.of(value);
                    case "tempfoldername" -> tempFolderName = value;
                    default -> throw new IllegalArgumentException("Unknown argument: " + key);
                }
            }

            if (stylesheet == null || inputDir == null || outputDir == null || patternsetFile == null) {
                throw new IllegalArgumentException("Missing required arguments: stylesheet, inputDir, outputDir, patternsetFile");
            }

            return new Arguments(stylesheet, inputDir, outputDir, patternsetFile, tempFolderName);
        }
    }
}
