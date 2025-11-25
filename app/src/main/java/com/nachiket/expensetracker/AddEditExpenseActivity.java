package com.nachiket.expensetracker;


import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AddEditExpenseActivity extends AppCompatActivity {
    private TextInputEditText etAmount, etDescription;
    private Spinner spinnerCategory;
    private MaterialButton btnSelectDate, btnSave;
    private ProgressBar progressBar;
    private ExpenseRepository repository;
    private Date selectedDate;
    private String expenseId = null;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
    private static final String[] CATEGORIES = {"Food", "Transport", "Shopping", "Entertainment", "Bills", "Health", "Education", "Other"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_expense);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Add Expense");
        }

        repository = new ExpenseRepository();
        initViews();
        setupSpinner();
        loadExpenseData();
        setupClickListeners();
    }

    private void initViews() {
        etAmount = findViewById(R.id.etAmount);
        etDescription = findViewById(R.id.etDescription);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        btnSelectDate = findViewById(R.id.btnSelectDate);
        btnSave = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.progressBar);
        selectedDate = new Date();
        btnSelectDate.setText(dateFormat.format(selectedDate));
    }

    private void setupSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, CATEGORIES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    private void loadExpenseData() {
        expenseId = getIntent().getStringExtra("expense_id");
        if (expenseId != null) {
            if (getSupportActionBar() != null) getSupportActionBar().setTitle("Edit Expense");
            etAmount.setText(String.valueOf(getIntent().getDoubleExtra("amount", 0)));
            etDescription.setText(getIntent().getStringExtra("description"));
            String category = getIntent().getStringExtra("category");
            for (int i = 0; i < CATEGORIES.length; i++) {
                if (CATEGORIES[i].equals(category)) {
                    spinnerCategory.setSelection(i);
                    break;
                }
            }
            selectedDate = new Date(getIntent().getLongExtra("date", System.currentTimeMillis()));
            btnSelectDate.setText(dateFormat.format(selectedDate));
            btnSave.setText("Update Expense");
        }
    }

    private void setupClickListeners() {
        btnSelectDate.setOnClickListener(v -> showDatePicker());
        btnSave.setOnClickListener(v -> saveExpense());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        cal.setTime(selectedDate);
        new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, day);
            selectedDate = selected.getTime();
            btnSelectDate.setText(dateFormat.format(selectedDate));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void saveExpense() {
        String amountStr = etAmount.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();

        if (TextUtils.isEmpty(amountStr)) {
            etAmount.setError("Amount required");
            return;
        }
        if (TextUtils.isEmpty(description)) {
            etDescription.setError("Description required");
            return;
        }

        double amount = Double.parseDouble(amountStr);
        Expense expense = new Expense(expenseId, amount, description, new Timestamp(selectedDate), category, null);

        progressBar.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);

        if (expenseId == null) {
            repository.addExpense(expense, new ExpenseRepository.OnCompleteListener() {
                @Override
                public void onSuccess(String message) {
                    Toast.makeText(AddEditExpenseActivity.this, message, Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onFailure(String error) {
                    progressBar.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    Toast.makeText(AddEditExpenseActivity.this, error, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            repository.updateExpense(expense, new ExpenseRepository.OnCompleteListener() {
                @Override
                public void onSuccess(String message) {
                    Toast.makeText(AddEditExpenseActivity.this, message, Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onFailure(String error) {
                    progressBar.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    Toast.makeText(AddEditExpenseActivity.this, error, Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}