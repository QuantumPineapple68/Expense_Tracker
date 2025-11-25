package com.nachiket.expensetracker;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements ExpenseAdapter.OnExpenseClickListener {

    private MaterialToolbar toolbar;
    private TextView tvTotalAmount, tvExpenseCount, tvNoExpenses;
    private RecyclerView rvExpenses, rvCategorySummary;
    private FloatingActionButton fabAddExpense;
    private ProgressBar progressBar;
    private Spinner spinnerCategory;
    private MaterialButton btnDateFilter, btnClearFilter;
    private MaterialCardView cardCategorySummary;

    private ExpenseAdapter expenseAdapter;
    private CategorySummaryAdapter categorySummaryAdapter;
    private ExpenseRepository expenseRepository;
    private FirebaseAuth mAuth;

    private List<Expense> allExpenses = new ArrayList<>();
    private String selectedCategory = "All Categories";
    private Timestamp startDate = null;
    private Timestamp endDate = null;

    private static final String[] CATEGORIES = {
            "All Categories", "Food", "Transport", "Shopping",
            "Entertainment", "Bills", "Health", "Education", "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        expenseRepository = new ExpenseRepository();

        initViews();
        setupToolbar();
        setupRecyclerViews();
        setupSpinner();
        setupClickListeners();
        loadExpenses();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvExpenseCount = findViewById(R.id.tvExpenseCount);
        tvNoExpenses = findViewById(R.id.tvNoExpenses);
        rvExpenses = findViewById(R.id.rvExpenses);
        rvCategorySummary = findViewById(R.id.rvCategorySummary);
        fabAddExpense = findViewById(R.id.fabAddExpense);
        progressBar = findViewById(R.id.progressBar);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        btnDateFilter = findViewById(R.id.btnDateFilter);
        btnClearFilter = findViewById(R.id.btnClearFilter);
        cardCategorySummary = findViewById(R.id.cardCategorySummary);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
    }

    private void setupRecyclerViews() {
        // Expenses RecyclerView
        expenseAdapter = new ExpenseAdapter(this, this);
        rvExpenses.setLayoutManager(new LinearLayoutManager(this));
        rvExpenses.setAdapter(expenseAdapter);

        // Category Summary RecyclerView
        categorySummaryAdapter = new CategorySummaryAdapter();
        rvCategorySummary.setLayoutManager(new LinearLayoutManager(this));
        rvCategorySummary.setAdapter(categorySummaryAdapter);
    }

    private void setupSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                CATEGORIES
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);

        spinnerCategory.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                selectedCategory = CATEGORIES[position];
                applyFilters();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
    }

    private void setupClickListeners() {
        fabAddExpense.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditExpenseActivity.class);
            startActivity(intent);
        });

        btnDateFilter.setOnClickListener(v -> showDateRangePicker());

        btnClearFilter.setOnClickListener(v -> {
            selectedCategory = "All Categories";
            startDate = null;
            endDate = null;
            spinnerCategory.setSelection(0);
            applyFilters();
            Toast.makeText(this, "Filters cleared", Toast.LENGTH_SHORT).show();
        });
    }

    private void showDateRangePicker() {
        Calendar calendar = Calendar.getInstance();

        // Start Date Picker
        DatePickerDialog startDatePicker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    Calendar startCal = Calendar.getInstance();
                    startCal.set(year, month, dayOfMonth, 0, 0, 0);
                    startDate = new Timestamp(startCal.getTime());

                    // End Date Picker
                    DatePickerDialog endDatePicker = new DatePickerDialog(
                            this,
                            (view1, year1, month1, dayOfMonth1) -> {
                                Calendar endCal = Calendar.getInstance();
                                endCal.set(year1, month1, dayOfMonth1, 23, 59, 59);
                                endDate = new Timestamp(endCal.getTime());
                                applyFilters();
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH)
                    );
                    endDatePicker.setTitle("Select End Date");
                    endDatePicker.show();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        startDatePicker.setTitle("Select Start Date");
        startDatePicker.show();
    }

    private void loadExpenses() {
        showLoading(true);
        expenseRepository.getAllExpenses(new ExpenseRepository.OnExpenseListListener() {
            @Override
            public void onSuccess(List<Expense> expenses) {
                showLoading(false);
                allExpenses = expenses;
                applyFilters();
            }

            @Override
            public void onFailure(String error) {
                showLoading(false);
                Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void applyFilters() {
        List<Expense> filteredExpenses = new ArrayList<>();

        for (Expense expense : allExpenses) {
            boolean matchesCategory = selectedCategory.equals("All Categories") ||
                    expense.getCategory().equals(selectedCategory);

            boolean matchesDate = true;
            if (startDate != null && endDate != null) {
                long expenseTime = expense.getDate().toDate().getTime();
                long startTime = startDate.toDate().getTime();
                long endTime = endDate.toDate().getTime();
                matchesDate = expenseTime >= startTime && expenseTime <= endTime;
            }

            if (matchesCategory && matchesDate) {
                filteredExpenses.add(expense);
            }
        }

        updateUI(filteredExpenses);
    }

    private void updateUI(List<Expense> expenses) {
        if (expenses.isEmpty()) {
            tvNoExpenses.setVisibility(View.VISIBLE);
            rvExpenses.setVisibility(View.GONE);
            cardCategorySummary.setVisibility(View.GONE);
        } else {
            tvNoExpenses.setVisibility(View.GONE);
            rvExpenses.setVisibility(View.VISIBLE);
            cardCategorySummary.setVisibility(View.VISIBLE);
        }

        expenseAdapter.setExpenses(expenses);

        // Calculate totals
        double totalAmount = 0;
        for (Expense expense : expenses) {
            totalAmount += expense.getAmount();
        }

        tvTotalAmount.setText(String.format(Locale.getDefault(), "₹%.2f", totalAmount));
        tvExpenseCount.setText(String.format(Locale.getDefault(), "%d expense%s",
                expenses.size(), expenses.size() == 1 ? "" : "s"));

        // Update category summary
        updateCategorySummary(expenses);
    }

    private void updateCategorySummary(List<Expense> expenses) {
        Map<String, Double> categoryTotals = new HashMap<>();

        for (Expense expense : expenses) {
            String category = expense.getCategory();
            double currentTotal = categoryTotals.getOrDefault(category, 0.0);
            categoryTotals.put(category, currentTotal + expense.getAmount());
        }

        List<CategorySummary> summaries = new ArrayList<>();
        for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
            summaries.add(new CategorySummary(entry.getKey(), entry.getValue()));
        }

        // Sort by amount descending
        summaries.sort((a, b) -> Double.compare(b.getTotalAmount(), a.getTotalAmount()));

        categorySummaryAdapter.setSummaries(summaries);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onExpenseClick(Expense expense) {
        Intent intent = new Intent(MainActivity.this, AddEditExpenseActivity.class);
        intent.putExtra("expense_id", expense.getId());
        intent.putExtra("amount", expense.getAmount());
        intent.putExtra("description", expense.getDescription());
        intent.putExtra("category", expense.getCategory());
        intent.putExtra("date", expense.getDate().toDate().getTime());
        startActivity(intent);
    }

    @Override
    public void onDeleteClick(Expense expense) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Delete Expense")
                .setMessage("Are you sure you want to delete this expense?")
                .setPositiveButton("Delete", (dialog, which) -> deleteExpense(expense))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteExpense(Expense expense) {
        showLoading(true);
        expenseRepository.deleteExpense(expense.getId(), new ExpenseRepository.OnCompleteListener() {
            @Override
            public void onSuccess(String message) {
                showLoading(false);
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
                loadExpenses();
            }

            @Override
            public void onFailure(String error) {
                showLoading(false);
                Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            logout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void logout() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    mAuth.signOut();
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}