package io.github.yuvrajtiwary.earlybird.sources;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.yuvrajtiwary.earlybird.persistence.Source;
import io.github.yuvrajtiwary.earlybird.sources.BoardValidator.Report;
import io.github.yuvrajtiwary.earlybird.sources.BoardValidator.Status;
import io.github.yuvrajtiwary.earlybird.sources.SeedBoards.SeedBoard;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ValidateBoardsCommandTest {

    @Test
    void writesValidationReportAsQuotedCsv(@TempDir Path dir) throws Exception {
        var commaCompany = new SeedBoard(Source.GREENHOUSE, "sift-stack", null, "Sift Stack, Inc.");
        var quotedMessage = new SeedBoard(Source.LEVER, "quote-co", null, "Quote Co");
        var multilineMessage = new SeedBoard(Source.ASHBY, "newline-co", null, "Newline Co");
        List<Report> reports = List.of(
                new Report(commaCompany, Status.OK, 3, 2, 42, ""),
                new Report(quotedMessage, Status.ERROR, 0, 0, 12, "Couldn't fetch, response \"bad\""),
                new Report(multilineMessage, Status.EMPTY, 0, 0, 7, "First line\nSecond line"));

        ValidateBoardsCommand.writeReports(dir, reports);

        List<List<String>> rows = parseCsv(Files.readString(dir.resolve("board-validation.csv")));
        assertThat(rows).hasSize(4);
        assertThat(rows).allSatisfy(columns -> assertThat(columns).hasSize(8));
        assertThat(rowFor(rows, "Sift Stack, Inc.").get(3)).isEqualTo("OK");
        assertThat(rowFor(rows, "Quote Co").get(7)).isEqualTo("Couldn't fetch, response \"bad\"");
        assertThat(rowFor(rows, "Newline Co").get(7)).isEqualTo("First line\nSecond line");
    }

    private static List<String> rowFor(List<List<String>> rows, String company) {
        return rows.stream().filter(row -> row.get(2).equals(company)).findFirst().orElseThrow();
    }

    private static List<List<String>> parseCsv(String csv) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < csv.length(); i++) {
            char current = csv.charAt(i);
            if (quoted) {
                if (current == '"') {
                    if (i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(current);
                }
            } else if (current == '"') {
                quoted = true;
            } else if (current == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (current == '\n' || current == '\r') {
                if (current == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(field.toString());
                rows.add(List.copyOf(row));
                row.clear();
                field.setLength(0);
            } else {
                field.append(current);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Unclosed quoted CSV field");
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(List.copyOf(row));
        }
        return rows;
    }
}
