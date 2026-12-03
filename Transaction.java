
import java.math.BigDecimal;
import java.time.LocalDate;

abstract class Transaction {
    private final String description;
    private final BigDecimal amount;
    private final LocalDate date;

    Transaction(String description, BigDecimal amount, LocalDate date) {
        if (description.isBlank()) {
            throw new IllegalArgumentException("Enter a transaction description.");
        }
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }

        this.description = description.strip();
        this.amount = amount;
        this.date = date;
    }

    String getDescription() {
        return description;
    }

    BigDecimal getAmount() {
        return amount;
    }

    LocalDate getDate() {
        return date;
    }

    abstract BigDecimal balanceChange();
}
