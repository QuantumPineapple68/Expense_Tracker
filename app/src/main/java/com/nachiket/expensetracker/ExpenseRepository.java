package com.nachiket.expensetracker;


import android.util.Log;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/* analyse my app. this is an expense tracker app partially created by Claude Sonnet 4.5 and i want you to compleate it. following is the original requirement:
• Add a new expense with the following fields: amount, description, date, and
category.
• Edit or delete existing expenses.
• Display a list of expenses with filtering options (by category and date).
• Provide a dashboard summarizing total spend per category and overall spending.
• Implement a modern Material Design UI with proper validation.
we are using firebase auth for authentication and firebase firestore for noSQL database. we are gonna use ExpenseRepository,java to communate with database. create missing files and compleate the project
 */


public class ExpenseRepository {
    private static final String TAG = "ExpenseRepository";
    private static final String COLLECTION_EXPENSES = "expenses";

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    public ExpenseRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    // Add new expense
    public void addExpense(Expense expense, OnCompleteListener listener) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            listener.onFailure("User not authenticated");
            return;
        }

        expense.setUserId(userId);

        Map<String, Object> expenseData = new HashMap<>();
        expenseData.put("amount", expense.getAmount());
        expenseData.put("description", expense.getDescription());
        expenseData.put("date", expense.getDate());
        expenseData.put("category", expense.getCategory());
        expenseData.put("userId", userId);

        db.collection(COLLECTION_EXPENSES)
                .add(expenseData)
                .addOnSuccessListener(documentReference -> {
                    expense.setId(documentReference.getId());
                    listener.onSuccess("Expense added successfully");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error adding expense", e);
                    listener.onFailure("Failed to add expense: " + e.getMessage());
                });
    }

    // Update expense
    public void updateExpense(Expense expense, OnCompleteListener listener) {
        if (expense.getId() == null || expense.getId().isEmpty()) {
            listener.onFailure("Invalid expense ID");
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("amount", expense.getAmount());
        updates.put("description", expense.getDescription());
        updates.put("date", expense.getDate());
        updates.put("category", expense.getCategory());

        db.collection(COLLECTION_EXPENSES)
                .document(expense.getId())
                .update(updates)
                .addOnSuccessListener(aVoid -> listener.onSuccess("Expense updated successfully"))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating expense", e);
                    listener.onFailure("Failed to update expense: " + e.getMessage());
                });
    }

    // Delete expense
    public void deleteExpense(String expenseId, OnCompleteListener listener) {
        if (expenseId == null || expenseId.isEmpty()) {
            listener.onFailure("Invalid expense ID");
            return;
        }

        db.collection(COLLECTION_EXPENSES)
                .document(expenseId)
                .delete()
                .addOnSuccessListener(aVoid -> listener.onSuccess("Expense deleted successfully"))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting expense", e);
                    listener.onFailure("Failed to delete expense: " + e.getMessage());
                });
    }

    // Get all expenses for current user
    public void getAllExpenses(OnExpenseListListener listener) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            listener.onFailure("User not authenticated");
            return;
        }

        db.collection(COLLECTION_EXPENSES)
                .whereEqualTo("userId", userId)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Expense> expenses = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Expense expense = documentToExpense(doc);
                        if (expense != null) {
                            expenses.add(expense);
                        }
                    }
                    listener.onSuccess(expenses);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching expenses", e);
                    listener.onFailure("Failed to fetch expenses: " + e.getMessage());
                });
    }

    // Filter expenses by category
    public void getExpensesByCategory(String category, OnExpenseListListener listener) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            listener.onFailure("User not authenticated");
            return;
        }

        db.collection(COLLECTION_EXPENSES)
                .whereEqualTo("userId", userId)
                .whereEqualTo("category", category)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Expense> expenses = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Expense expense = documentToExpense(doc);
                        if (expense != null) {
                            expenses.add(expense);
                        }
                    }
                    listener.onSuccess(expenses);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching expenses by category", e);
                    listener.onFailure("Failed to fetch expenses: " + e.getMessage());
                });
    }

    // Filter expenses by date range
    public void getExpensesByDateRange(Timestamp startDate, Timestamp endDate, OnExpenseListListener listener) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            listener.onFailure("User not authenticated");
            return;
        }

        db.collection(COLLECTION_EXPENSES)
                .whereEqualTo("userId", userId)
                .whereGreaterThanOrEqualTo("date", startDate)
                .whereLessThanOrEqualTo("date", endDate)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Expense> expenses = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Expense expense = documentToExpense(doc);
                        if (expense != null) {
                            expenses.add(expense);
                        }
                    }
                    listener.onSuccess(expenses);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching expenses by date", e);
                    listener.onFailure("Failed to fetch expenses: " + e.getMessage());
                });
    }

    // Helper method to convert DocumentSnapshot to Expense
    private Expense documentToExpense(DocumentSnapshot doc) {
        try {
            Expense expense = new Expense();
            expense.setId(doc.getId());
            expense.setAmount(doc.getDouble("amount") != null ? doc.getDouble("amount") : 0.0);
            expense.setDescription(doc.getString("description"));
            expense.setDate(doc.getTimestamp("date"));
            expense.setCategory(doc.getString("category"));
            expense.setUserId(doc.getString("userId"));
            return expense;
        } catch (Exception e) {
            Log.e(TAG, "Error converting document to expense", e);
            return null;
        }
    }

    // Callback interfaces
    public interface OnCompleteListener {
        void onSuccess(String message);
        void onFailure(String error);
    }

    public interface OnExpenseListListener {
        void onSuccess(List<Expense> expenses);
        void onFailure(String error);
    }
}
