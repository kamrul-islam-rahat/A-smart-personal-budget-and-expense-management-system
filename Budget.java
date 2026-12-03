
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Budget {

    private final List<Transaction> transactions = new ArrayList<>();
    private final Map<String, BigDecimal> limits = new HashMap<>();

    void setLimit(YearMonth month, BigDecimal limit) {
        if (limit.signum() < 0) {
            throw new IllegalArgumentException("Limit must be zero or more.");
        }
        limits.put(month.toString(), limit);
    }

    BigDecimal getLimit(YearMonth month) {
        return limits.get(month.toString());
    }

    Map<String, BigDecimal> getLimits() {
        return new HashMap<>(limits);
    }

    void add(Transaction transaction) {
        transactions.add(transaction);
    }

    void remove(int index) {
        transactions.remove(index);
    }

    List<Transaction> getTransactions() {
        return List.copyOf(transactions);
    }

    void setTransactions(List<Transaction> data) {
        transactions.clear();
        transactions.addAll(data);
    }

    BigDecimal totalIncome(YearMonth month) {
        BigDecimal total = BigDecimal.ZERO;

        for (Transaction t : transactions) {
            if (YearMonth.from(t.getDate()).equals(month)
                    && t.balanceChange().signum() > 0) {
                total = total.add(t.getAmount());
            }
        }
        return total;
    }

    BigDecimal totalSpending(YearMonth month) {
        BigDecimal total = BigDecimal.ZERO;

        for (Transaction t : transactions) {
            if (YearMonth.from(t.getDate()).equals(month)
                    && t.balanceChange().signum() < 0) {
                total = total.add(t.getAmount());
            }
        }
        return total;
    }

    BigDecimal balance(YearMonth month) {
        return totalIncome(month).subtract(totalSpending(month));
    }

    BigDecimal remainingLimit(YearMonth month) {
        BigDecimal limit = getLimit(month);
        if (limit == null) return BigDecimal.ZERO;

        return limit.subtract(totalSpending(month));
    }
}
