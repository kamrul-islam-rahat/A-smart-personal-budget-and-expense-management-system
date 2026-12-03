
import java.math.BigDecimal;
import java.time.LocalDate;

final class Income extends Transaction {

    Income(String description, BigDecimal amount, LocalDate date) {
        super(description, amount, date);
    }

    @Override
    BigDecimal balanceChange() {
        return getAmount();
    }
}
