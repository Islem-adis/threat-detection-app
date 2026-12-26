package backend;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Backend class that validates and reads a .csv file line by line
public class CsvReader {

    public static final class ValidationResult {
        public final boolean valid;
        public final int itemCount;
        public final String message;

        private ValidationResult(boolean valid, int itemCount, String message) {
            this.valid = valid;
            this.itemCount = itemCount;
            this.message = message;
        }

        public static ValidationResult ok(int itemCount) {
            return new ValidationResult(true, itemCount, null);
        }

        public static ValidationResult error(String message) {
            return new ValidationResult(false, 0, message);
        }
    }

    public ValidationResult validateCsv(File file) {
        if (file == null || !file.exists() || !file.isFile()) {
            return ValidationResult.error("Selected file does not exist.");
        }
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            return ValidationResult.error("Only .csv files are supported (\"" + file.getName() + "\" rejected).");
        }
        if (!file.canRead()) {
            return ValidationResult.error("Cannot read the selected CSV file.");
        }
        if (file.length() == 0) {
            return ValidationResult.error("The selected CSV file is empty.");
        }
        try {
            List<Item> items = readCsv(file);
            if (items.isEmpty()) {
                return ValidationResult.error("The CSV file contains no data rows (header only or blank).");
            }
            return ValidationResult.ok(items.size());
        } catch (IOException ex) {
            return ValidationResult.error("Could not read CSV file: " + ex.getMessage());
        }
    }

    public List<Item> readCsv(File file) throws IOException {
        List<Item> list = new ArrayList<>();

        // BufferedReader reads text from a file line by line
        try (BufferedReader br = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            String line;
            int rowNum = 0;

            while ((line = br.readLine()) != null) {
                rowNum++;
                if (rowNum == 1 && !line.isEmpty() && line.charAt(0) == '\uFEFF') {
                    line = line.substring(1); // strip UTF-8 BOM if present
                }
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] cols = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);

                // Skip the first header line ("id,input_type,content...")
                if (rowNum == 1 && cols[0].trim().equalsIgnoreCase("id")) {
                    continue;
                }

                if (cols.length >= 3) {
                    String id = cols[0].trim();
                    String type = cols[1].trim();
                    String text = cols[2].trim().replace("\"", "");
                    list.add(new Item(id, type, text));
                } else {
                    // Bad CSV row -> mark as invalid so Detector returns "Not Verified"
                    list.add(new Item(String.valueOf(rowNum), "BAD_ROW", ""));
                }
            }
        }
        return list;
    }
}
