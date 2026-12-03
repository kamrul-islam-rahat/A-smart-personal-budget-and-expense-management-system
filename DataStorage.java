
import com.google.gson.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

final class DataStorage {

    private static final String FILE_NAME = "budgetwise.json";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    static void save(Budget budget) {
        try {
            JsonObject root = new JsonObject();
            JsonArray array = new JsonArray();

            for (Transaction t : budget.getTransactions()) {
                JsonObject item = new JsonObject();

                item.addProperty("type",
                        t.balanceChange().signum() > 0 ? "Income" : "Expense");
                item.addProperty("description", t.getDescription());
                item.addProperty("amount", t.getAmount());
                item.addProperty("date", t.getDate().toString());

                array.add(item);
            }

            root.add("transactions", array);

            JsonObject limits = new JsonObject();
            for (Map.Entry<String, BigDecimal> entry :
                    budget.getLimits().entrySet()) {
                limits.addProperty(entry.getKey(), entry.getValue());
            }

            root.add("limits", limits);

            Files.writeString(
                    Path.of(FILE_NAME),
                    gson.toJson(root)
            );

        } catch (IOException error) {
            throw new RuntimeException("Could not save JSON data.", error);
        }
    }

    static void load(Budget budget) {
        Path path = Path.of(FILE_NAME);

        if (!Files.exists(path)) return;

        try {
            String json = Files.readString(path);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();

            List<Transaction> transactions = new ArrayList<>();

            JsonArray array = root.getAsJsonArray("transactions");

            if (array != null) {
                for (JsonElement element : array) {
                    JsonObject item = element.getAsJsonObject();

                    String type = item.get("type").getAsString();
                    String description = item.get("description").getAsString();
                    BigDecimal amount = item.get("amount").getAsBigDecimal();
                    LocalDate date = LocalDate.parse(
                            item.get("date").getAsString());

                    if (type.equals("Income")) {
                        transactions.add(
                                new Income(description, amount, date));
                    } else {
                        transactions.add(
                                new Expense(description, amount, date));
                    }
                }
            }

            budget.setTransactions(transactions);

            JsonObject limits = root.getAsJsonObject("limits");

            if (limits != null) {
                for (Map.Entry<String, JsonElement> entry :
                        limits.entrySet()) {
                    budget.setLimit(
                            java.time.YearMonth.parse(entry.getKey()),
                            entry.getValue().getAsBigDecimal());
                }
            }

        } catch (Exception error) {
            throw new RuntimeException("Could not load JSON data.", error);
        }
    }
}
