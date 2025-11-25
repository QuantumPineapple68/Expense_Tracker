package com.nachiket.expensetracker;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {

    private Context context;
    private List<Expense> expenses = new ArrayList<>();
    private OnExpenseClickListener listener;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());

    public interface OnExpenseClickListener {
        void onExpenseClick(Expense expense);
        void onDeleteClick(Expense expense);
    }

    public ExpenseAdapter(Context context, OnExpenseClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setExpenses(List<Expense> expenses) {
        this.expenses = expenses;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = expenses.get(position);

        holder.tvDescription.setText(expense.getDescription());
        holder.tvCategory.setText(expense.getCategory());
        holder.tvAmount.setText(String.format(Locale.getDefault(), "₹%.2f", expense.getAmount()));

        if (expense.getDate() != null) {
            holder.tvDate.setText(dateFormat.format(expense.getDate().toDate()));
        }

        // Set category icon
        holder.ivCategory.setImageResource(getCategoryIcon(expense.getCategory()));

        holder.itemView.setOnClickListener(v -> listener.onExpenseClick(expense));
        holder.ivDelete.setOnClickListener(v -> listener.onDeleteClick(expense));
    }

    @Override
    public int getItemCount() {
        return expenses.size();
    }

    private int getCategoryIcon(String category) {
        switch (category) {
            case "Food":
                return R.drawable.ic_food;
            case "Transport":
                return R.drawable.ic_transport;
            case "Shopping":
                return R.drawable.ic_shopping;
            case "Entertainment":
                return R.drawable.ic_entertainment;
            case "Bills":
                return R.drawable.ic_bills;
            case "Health":
                return R.drawable.ic_health;
            case "Education":
                return R.drawable.ic_education;
            default:
                return R.drawable.ic_other;
        }
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCategory, ivDelete;
        TextView tvDescription, tvCategory, tvAmount, tvDate;

        ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCategory = itemView.findViewById(R.id.ivCategory);
            ivDelete = itemView.findViewById(R.id.ivDelete);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }
}