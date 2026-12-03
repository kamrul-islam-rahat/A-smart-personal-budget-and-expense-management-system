
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class BudgetWise extends JPanel {

    private final Budget budget = new Budget();

    private final JTextField limitField = new JTextField(8);
    private final JTextField descriptionField = new JTextField(12);
    private final JTextField amountField = new JTextField(8);

    private final JTextField dateField =
            new JTextField(LocalDate.now().toString(), 10);

    private final JTextField monthField =
            new JTextField(YearMonth.now().toString(), 8);

    private final JLabel totalIncome = new JLabel();
    private final JLabel totalSpent = new JLabel();
    private final JLabel balance = new JLabel();
    private final JLabel budgetLeft = new JLabel();

    private boolean warningShown = false;

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Type", "Description", "Amount (BDT)", "Date"}, 0) {

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable table = new JTable(model);
    private final JButton deleteButton = new JButton("Delete Selected");

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("BudgetWise");

            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new BudgetWise());
            frame.setSize(1100, 620);
            frame.setMinimumSize(frame.getSize());
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    private BudgetWise() {

        super(new BorderLayout(0, 12));

        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        try {
            DataStorage.load(budget);
        } catch (RuntimeException error) {
            JOptionPane.showMessageDialog(
                    this,
                    error.getMessage(),
                    "Storage Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }

        add(createControls(), BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        add(new JScrollPane(table), BorderLayout.CENTER);

        deleteButton.setEnabled(false);

        table.getSelectionModel().addListSelectionListener(
                event -> deleteButton.setEnabled(table.getSelectedRow() >= 0)
        );

        deleteButton.addActionListener(event -> deleteSelected());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(deleteButton);

        add(footer, BorderLayout.SOUTH);

        refresh();
    }

    private JPanel createControls() {

        JPanel controls = new JPanel(new GridLayout(0, 1, 0, 7));

        // Monthly Budget Limit
        JPanel limitRow = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton setLimit = new JButton("Set Monthly Limit");
        JButton showMonth = new JButton("Show Month");

        setLimit.addActionListener(event -> updateLimit());
        showMonth.addActionListener(event -> changeMonth());

        limitRow.add(new JLabel("Monthly Limit (BDT):"));
        limitRow.add(limitField);
        limitRow.add(setLimit);

        limitRow.add(new JLabel("Month (YYYY-MM):"));
        limitRow.add(monthField);
        limitRow.add(showMonth);

        controls.add(limitRow);

        // Monthly Summary
        JPanel summary = new JPanel(new GridLayout(2, 2, 12, 6));

        summary.setBorder(
                BorderFactory.createTitledBorder("Monthly Summary")
        );

        summary.add(totalIncome);
        summary.add(totalSpent);
        summary.add(balance);
        summary.add(budgetLeft);

        controls.add(summary);

        // Transaction Entry
        JPanel entryRow = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton addIncome = new JButton("Add Income");
        JButton addExpense = new JButton("Add Expense");

        addIncome.addActionListener(event -> addTransaction(true));
        addExpense.addActionListener(event -> addTransaction(false));

        entryRow.add(new JLabel("Description:"));
        entryRow.add(descriptionField);

        entryRow.add(new JLabel("Amount:"));
        entryRow.add(amountField);

        entryRow.add(new JLabel("Date:"));
        entryRow.add(dateField);

        entryRow.add(addIncome);
        entryRow.add(addExpense);

        controls.add(entryRow);

        return controls;
    }

    private YearMonth selectedMonth() {

        try {
            return YearMonth.parse(monthField.getText().strip());

        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException(
                    "Enter month like 2026-12."
            );
        }
    }

    private void changeMonth() {

        try {
            selectedMonth();
            warningShown = false;
            refresh();

        } catch (IllegalArgumentException error) {
            showInputError(error);
        }
    }

    private void updateLimit() {

        try {
            YearMonth month = selectedMonth();

            BigDecimal limit = parseAmount(limitField.getText());

            budget.setLimit(month, limit);

            DataStorage.save(budget);

            warningShown = false;
            refresh();

            checkBudgetWarning(month);

        } catch (IllegalArgumentException error) {
            showInputError(error);
        }
    }

    private void addTransaction(boolean isIncome) {

        try {
            String description = descriptionField.getText();

            BigDecimal amount = parseAmount(amountField.getText());

            LocalDate date =
                    LocalDate.parse(dateField.getText().strip());

            YearMonth month = selectedMonth();

            if (!YearMonth.from(date).equals(month)) {
                throw new IllegalArgumentException(
                        "Transaction date must belong to selected month."
                );
            }

            Transaction transaction;

            if (isIncome) {
                transaction = new Income(description, amount, date);

            } else {
                transaction = new Expense(description, amount, date);

                // Check available balance before adding expense
                BigDecimal availableBalance = budget.balance(month);

                if (amount.compareTo(availableBalance) > 0) {
                    throw new IllegalArgumentException(
                            "Insufficient balance!\n"
                                    + "Available Balance: "
                                    + money(availableBalance.max(BigDecimal.ZERO))
                                    + "\nYou cannot spend more than your available balance."
                    );
                }
            }

            budget.add(transaction);

            DataStorage.save(budget);

            descriptionField.setText("");
            amountField.setText("");

            refresh();

            checkBudgetWarning(month);

            descriptionField.requestFocusInWindow();

        } catch (DateTimeParseException error) {

            showInputError(
                    new IllegalArgumentException(
                            "Enter date like 2026-12-03."
                    )
            );

        } catch (IllegalArgumentException error) {
            showInputError(error);
        }
    }

    // 80% Budget Warning
    private void checkBudgetWarning(YearMonth month) {

        BigDecimal limit = budget.getLimit(month);

        if (limit == null || limit.signum() <= 0 || warningShown) {
            return;
        }

        BigDecimal threshold =
                limit.multiply(new BigDecimal("0.80"));

        BigDecimal currentSpending =
                budget.totalSpending(month);

        if (currentSpending.compareTo(threshold) >= 0) {

            warningShown = true;

            JOptionPane.showMessageDialog(
                    this,
                    "Your monthly budget is almost reached!\n"
                            + "You have spent 80% or more of your budget.\n"
                            + "Remaining: "
                            + money(budget.remainingLimit(month)),
                    "Budget Warning",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    // Delete Transaction
    private void deleteSelected() {

        int row = table.getSelectedRow();

        if (row >= 0) {

            budget.remove(table.convertRowIndexToModel(row));

            DataStorage.save(budget);

            warningShown = false;

            refresh();
        }
    }

    // Refresh Monthly Data
    private void refresh() {

        YearMonth month;

        try {
            month = selectedMonth();

        } catch (IllegalArgumentException error) {
            return;
        }

        model.setRowCount(0);

        for (Transaction t : budget.getTransactions()) {

            if (!YearMonth.from(t.getDate()).equals(month)) {
                continue;
            }

            String type =
                    t.balanceChange().signum() > 0
                            ? "Income"
                            : "Expense";

            model.addRow(new Object[]{
                    type,
                    t.getDescription(),
                    signedAmount(t.balanceChange()),
                    t.getDate()
            });
        }

        totalIncome.setText(
                "Total income: " + money(budget.totalIncome(month))
        );

        totalSpent.setText(
                "Total spent: " + money(budget.totalSpending(month))
        );

        BigDecimal currentBalance = budget.balance(month);

        balance.setText(
                "Balance: " + money(currentBalance)
        );

        BigDecimal limit = budget.getLimit(month);

        if (limit == null) {

            budgetLeft.setText("Budget left: Set a limit");
            limitField.setText("");

        } else {

            BigDecimal remaining =
                    budget.remainingLimit(month);

            if (remaining.signum() < 0) {

                budgetLeft.setText(
                        "Over budget by: " + money(remaining.abs())
                );

            } else {

                budgetLeft.setText(
                        "Budget left: " + money(remaining)
                );
            }

            limitField.setText(limit.toPlainString());
        }
    }

    // Amount Validation
    private BigDecimal parseAmount(String input) {

        String text = input.strip();

        if (!text.matches("[0-9]+(\\.[0-9]{1,2})?")) {

            throw new IllegalArgumentException(
                    "Enter an amount like 120 or 120.50."
            );
        }

        BigDecimal amount = new BigDecimal(text);

        if (amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be greater than zero."
            );
        }

        return amount;
    }

    private String money(BigDecimal amount) {

        return String.format(
                Locale.ROOT,
                "%,.2f BDT",
                amount
        );
    }

    private String signedAmount(BigDecimal amount) {

        return String.format(
                Locale.ROOT,
                "%+,.2f",
                amount
        );
    }

    private void showInputError(IllegalArgumentException error) {

        JOptionPane.showMessageDialog(
                this,
                error.getMessage(),
                "Check your input",
                JOptionPane.WARNING_MESSAGE
        );
    }
}
