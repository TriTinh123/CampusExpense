package com.example.campusexpense.ui.fragments;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.campusexpense.R;
import com.example.campusexpense.data.database.AppDatabase;
import com.example.campusexpense.data.database.CategoryDao;
import com.example.campusexpense.data.database.ExpenseDao;
import com.example.campusexpense.data.model.Category;
import com.example.campusexpense.data.model.Expense;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AddFragment extends Fragment {

    private TextInputEditText etAmount, etDate, etNote;
    private AutoCompleteTextView actCategory;
    private Button btnSave;

    private Calendar selectedDate = Calendar.getInstance();
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    
    private ExpenseDao expenseDao;
    private CategoryDao categoryDao;
    private List<Category> categoryList;
    private int selectedCategoryId = -1;
    private int userId = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add, container, false);

        etAmount = view.findViewById(R.id.etAmount);
        etDate = view.findViewById(R.id.etDate);
        etNote = view.findViewById(R.id.etNote);
        actCategory = view.findViewById(R.id.actCategory);
        btnSave = view.findViewById(R.id.btnSave);

        AppDatabase db = AppDatabase.getInstance(requireContext());
        expenseDao = db.expenseDao();
        categoryDao = db.categoryDao();

        SharedPreferences sharedPreferences = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        userId = sharedPreferences.getInt("userId", -1);

        setupDatePicker();
        setupCategoryDropdown();
        
        btnSave.setOnClickListener(v -> saveExpense());

        return view;
    }

    private void setupDatePicker() {
        // Set current date as default
        etDate.setText(dateFormat.format(selectedDate.getTime()));

        etDate.setOnClickListener(v -> {
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    requireContext(),
                    (view, year, month, dayOfMonth) -> {
                        selectedDate.set(Calendar.YEAR, year);
                        selectedDate.set(Calendar.MONTH, month);
                        selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        etDate.setText(dateFormat.format(selectedDate.getTime()));
                    },
                    selectedDate.get(Calendar.YEAR),
                    selectedDate.get(Calendar.MONTH),
                    selectedDate.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        });
    }

    private void setupCategoryDropdown() {
        new Thread(() -> {
            if (userId != -1) {
                // Changed from getAll() to getCategoriesByUser(userId)
                categoryList = categoryDao.getCategoriesByUser(userId);
                
                List<String> categoryNames = new ArrayList<>();
                for (Category cat : categoryList) {
                    categoryNames.add(cat.getName());
                }

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, categoryNames);
                        actCategory.setAdapter(adapter);
                        actCategory.setOnItemClickListener((parent, view, position, id) -> {
                            selectedCategoryId = categoryList.get(position).getId();
                        });
                        
                        // Only pre-select if list is not empty
                        if (!categoryNames.isEmpty()) {
                             actCategory.setText(categoryNames.get(0), false);
                             selectedCategoryId = categoryList.get(0).getId();
                        } else {
                            actCategory.setText(""); // Clear text if empty
                            selectedCategoryId = -1;
                        }
                    });
                }
            }
        }).start();
    }

    private void saveExpense() {
        String amountStr = etAmount.getText().toString();
        String note = etNote.getText().toString();

        if (TextUtils.isEmpty(amountStr)) {
            etAmount.setError("Please enter amount");
            return;
        }

        if (selectedCategoryId == -1) {
            Toast.makeText(getContext(), "Please select a category (create one in Settings first if empty)", Toast.LENGTH_LONG).show();
            return;
        }

        double amount = Double.parseDouble(amountStr);

        Expense expense = new Expense();
        expense.setUserId(userId);
        expense.setCategoryId(selectedCategoryId);
        expense.setAmount(amount);
        expense.setDescription(note);
        expense.setDate(selectedDate.getTimeInMillis());
        expense.setCreatedAt(System.currentTimeMillis());

        new Thread(() -> {
            expenseDao.insert(expense);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), "Expense saved successfully!", Toast.LENGTH_SHORT).show();
                    // Clear fields
                    etAmount.setText("");
                    etNote.setText("");
                    
                    // Navigate to HomeFragment
                    getParentFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, new HomeFragment())
                            .commit();
                });
            }
        }).start();
    }
}
