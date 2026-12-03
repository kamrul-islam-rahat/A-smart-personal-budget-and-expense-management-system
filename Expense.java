
import java.math.BigDecimal;
import java.time.LocalDate;

final class Expense extends Transaction {

    Expense(String description, BigDecimal amount, LocalDate date) {
        super(description, amount, date);
    }

    @Override
    BigDecimal balanceChange() {
        return getAmount().negate();
    }
}
