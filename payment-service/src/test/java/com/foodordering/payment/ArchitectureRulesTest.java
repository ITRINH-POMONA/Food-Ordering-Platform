package com.foodordering.payment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Static checks of this service's own source and configuration. They read files
 * only, so they need no broker, database or internet (NFR-9).
 */
class ArchitectureRulesTest {

    private static final Path MAIN_JAVA = Path.of("src/main/java");
    private static final Path CONFIG = Path.of("src/main/resources/application.yml");

    @Test
    @Tag("NFR-1")
    @DisplayName("NFR-1: Payment Service code imports no other service's code, only the shared contracts")
    void noOtherServiceCode() throws IOException {
        List<String> otherServices = List.of(
                "com.foodordering.menu",
                "com.foodordering.order",
                "com.foodordering.kitchen");
        assertThat(sourceLinesContainingAny(otherServices)).isEmpty();
    }

    @Test
    @Tag("NFR-2")
    @DisplayName("NFR-2: Payment Service connects only to its own database (payment_db)")
    void ownDatabaseOnly() throws IOException {
        String config = Files.readString(CONFIG);
        assertThat(config).contains("payment_db");
        for (String otherDb : List.of("menu_db", "order_db", "kitchen_db")) {
            assertThat(config).doesNotContain(otherDb);
        }
        assertThat(sourceLinesContainingAny(List.of("menu_db", "order_db", "kitchen_db"))).isEmpty();
    }

    @Test
    @Tag("NFR-11")
    @DisplayName("NFR-11: Payment Service credentials come from environment variables with no default in the code")
    void credentialsFromEnvironment() throws IOException {
        Pattern secret = Pattern.compile("^\\s*(password|username|api-key)\\s*:\\s*(.*)$", Pattern.MULTILINE);
        Matcher m = secret.matcher(Files.readString(CONFIG));
        int found = 0;
        while (m.find()) {
            found++;
            String key = m.group(1);
            String value = m.group(2).trim();
            assertThat(value).as(key).startsWith("${").endsWith("}");
            if (!key.equals("api-key")) {
                // no fallback value after a colon, e.g. ${DB_PASSWORD} not ${DB_PASSWORD:secret}
                assertThat(value).as(key).doesNotContain(":");
            }
        }
        assertThat(found).isPositive();
        assertThat(sourceLinesContainingAny(List.of("password=", "PASSWORD = \""))).isEmpty();
    }

    private static List<String> sourceLinesContainingAny(List<String> needles) throws IOException {
        try (Stream<Path> files = Files.walk(MAIN_JAVA)) {
            return files.filter(p -> p.toString().endsWith(".java"))
                    .flatMap(ArchitectureRulesTest::lines)
                    .filter(line -> needles.stream().anyMatch(line::contains))
                    .toList();
        }
    }

    private static Stream<String> lines(Path p) {
        try {
            return Files.readAllLines(p).stream().map(l -> p.getFileName() + ": " + l);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
