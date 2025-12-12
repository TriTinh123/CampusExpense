package com.example.campusexpense.ui.fragments;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusexpense.R;
import com.example.campusexpense.data.database.AppDatabase;
import com.example.campusexpense.data.database.BudgetDao;
import com.example.campusexpense.data.database.CategoryDao;
import com.example.campusexpense.data.database.ExpenseDao;
import com.example.campusexpense.data.model.Budget;
import com.example.campusexpense.data.model.Category;
import com.example.campusexpense.data.model.Expense;
import com.example.campusexpense.ui.expense.CategoryExpenseAdapter;
import com.example.campusexpense.ui.expense.ExpenseRecyclerAdapter;
import com.example.campusexpense.utils.NetworkUtils;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;

public class ExpenseFragment extends Fragment {

    private RecyclerView recyclerView;
    private CategoryExpenseAdapter categoryAdapter;
    private ExpenseRecyclerAdapter expenseAdapter;
    private List<CategoryExpenseAdapter.CategoryExpenseItem> categoryExpenseList = new ArrayList<>();
    private List<Expense> expenseList = new ArrayList<>();
    private List<Category> categoryList = new ArrayList<>();

    private TabLayout tabLayout;
    private Spinner monthSpinner, categoryFilterSpinner;
    private TextView totalExpenseText, expenseCountText, emptyView, offlineBanner;
    private SearchView searchView;
    private FloatingActionButton fabAddExpense;

    private ExpenseDao expenseDao;
    private CategoryDao categoryDao;
    private BudgetDao budgetDao;

    private int currentUserId = -1;
    private int currentTab = 0;
    private int currentMonth, currentYear;
    private int selectedCategoryId = -1;
    private BottomSheetDialog currentBottomSheet;

    public ExpenseFragment() { }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppDatabase db = AppDatabase.getInstance(requireContext());
        expenseDao = db.expenseDao();
        categoryDao = db.categoryDao();
        budgetDao = db.budgetDao();

        SharedPreferences sharedPreferences = requireActivity().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        currentUserId = sharedPreferences.getInt("userId", -1);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_expense, container, false);

        recyclerView = view.findViewById(R.id.recyclerView);
        tabLayout = view.findViewById(R.id.tabLayout);
        monthSpinner = view.findViewById(R.id.monthSpinner);
        categoryFilterSpinner = view.findViewById(R.id.categoryFilterSpinner);
        totalExpenseText = view.findViewById(R.id.totalExpenseText);
        expenseCountText = view.findViewById(R.id.expenseCountText);
        emptyView = view.findViewById(R.id.emptyView);
        searchView = view.findViewById(R.id.searchView);
        fabAddExpense = view.findViewById(R.id.fabAddExpense);
        offlineBanner = view.findViewById(R.id.offlineBanner);

        setupTabs();
        setupSpinners();
        setupRecyclerView();
        setupSearch();
        setupFab();
        
        checkNetworkStatus();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        checkNetworkStatus();
        refreshData();
    }
    
    private void checkNetworkStatus() {
        if (!NetworkUtils.isNetworkAvailable(requireContext())) {
            offlineBanner.setVisibility(View.VISIBLE);
        } else {
            offlineBanner.setVisibility(View.GONE);
        }
    }

    private void setupFab() {
        fabAddExpense.setOnClickListener(v -> {
            if (getActivity() != null) {
                getParentFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, new AddFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_by_category));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_by_date));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                refreshData();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                refreshData();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                refreshData();
                return true;
            }
        });
    }

    private void setupSpinners() {
        Calendar calendar = Calendar.getInstance();
        List<String> months = new ArrayList<>();
        int currentMonthIndex = calendar.get(Calendar.MONTH);
        int currentYearValue = calendar.get(Calendar.YEAR);

        for (int i = -6; i <= 6; i++) {
            calendar.set(currentYearValue, currentMonthIndex + i, 1);
            months.add(new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.getTime()));
        }

        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, months);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        monthSpinner.setAdapter(monthAdapter);
        monthSpinner.setSelection(6);
        monthSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                calendar.set(currentYearValue, currentMonthIndex + (position - 6), 1);
                currentMonth = calendar.get(Calendar.MONTH);
                currentYear = calendar.get(Calendar.YEAR);
                refreshData();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        List<String> categoryNames = new ArrayList<>();
        categoryNames.add(getString(R.string.all_categories));
        categoryList.clear();
        categoryList.addAll(categoryDao.getAll());
        for (Category cat : categoryList) {
            categoryNames.add(cat.getName());
        }

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, categoryNames);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoryFilterSpinner.setAdapter(categoryAdapter);
        categoryFilterSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    selectedCategoryId = -1;
                } else {
                    selectedCategoryId = categoryList.get(position - 1).getId();
                }
                refreshData();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));

        categoryAdapter = new CategoryExpenseAdapter(categoryExpenseList, (categoryId, categoryName) -> {
            showCategoryExpensesDialog(categoryId, categoryName);
        });
        categoryAdapter.setContext(requireContext());

        expenseAdapter = new ExpenseRecyclerAdapter(expenseList, categoryList,
                expense -> showEditDialog(expense),
                expense -> showDeleteDialog(expense));
        expenseAdapter.setContext(requireContext());
    }

    private void refreshData() {
        String query = searchView.getQuery().toString();
        Calendar calendar = Calendar.getInstance();
        calendar.set(currentYear, currentMonth, 1, 0, 0, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long startDate = calendar.getTimeInMillis();

        calendar.add(Calendar.MONTH, 1);
        calendar.add(Calendar.MILLISECOND, -1);
        long endDate = calendar.getTimeInMillis();

        new Thread(() -> {
            List<Expense> allExpensesInDateRange;
            if (!TextUtils.isEmpty(query)) {
                allExpensesInDateRange = expenseDao.searchExpenses(currentUserId, query, startDate, endDate, selectedCategoryId);
            } else {
                if (selectedCategoryId == -1) {
                    allExpensesInDateRange = expenseDao.getExpensesByDateRange(currentUserId, startDate, endDate);
                } else {
                    allExpensesInDateRange = expenseDao.getExpensesByCategoryAndDateRange(currentUserId, selectedCategoryId, startDate, endDate);
                }
            }

            getActivity().runOnUiThread(() -> {
                if (currentTab == 0) {
                    processCategoryData(allExpensesInDateRange, startDate, endDate);
                } else {
                    processDateData(allExpensesInDateRange, startDate, endDate);
                }
            });
        }).start();
    }

    private void processCategoryData(List<Expense> expenses, long startDate, long endDate) {
        categoryList.clear();
        categoryList.addAll(categoryDao.getAll());

        categoryExpenseList.clear();
        Map<Integer, CategoryExpenseAdapter.CategoryExpenseItem> itemMap = new HashMap<>();

        for (Expense expense : expenses) {
            CategoryExpenseAdapter.CategoryExpenseItem item = itemMap.get(expense.getCategoryId());
            if (item == null) {
                Category category = categoryDao.getById(expense.getCategoryId());
                if (category != null) {
                    item = new CategoryExpenseAdapter.CategoryExpenseItem(category.getId(), category.getName(), 0, 0, null);
                    itemMap.put(category.getId(), item);
                }
            }
            if (item != null) {
                item.totalExpense += expense.getAmount();
                item.expenseCount++;
            }
        }
        
        // Get budgets
        for(CategoryExpenseAdapter.CategoryExpenseItem item : itemMap.values()){
            item.budget = budgetDao.getBudgetByCategoryAndUser(currentUserId, item.categoryId);
        }

        categoryExpenseList.addAll(itemMap.values());

        recyclerView.setAdapter(categoryAdapter);
        categoryAdapter.notifyDataSetChanged();

        updateStatistics(expenses);
        updateEmptyView();
    }

    private void processDateData(List<Expense> expenses, long startDate, long endDate) {
        expenseList.clear();
        expenseList.addAll(expenses);

        categoryList.clear();
        categoryList.addAll(categoryDao.getAll());
        expenseAdapter.setCategoryList(categoryList);

        recyclerView.setAdapter(expenseAdapter);
        expenseAdapter.updateExpenses(expenseList);

        updateStatistics(expenses);
        updateEmptyView();
    }

    private void updateStatistics(List<Expense> expenses) {
        double totalExpense = 0;
        for (Expense e : expenses) {
            totalExpense += e.getAmount();
        }
        int count = expenses.size();

        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.getDefault());
        totalExpenseText.setText(currencyFormat.format(totalExpense));
        expenseCountText.setText(String.valueOf(count));
    }

    private void updateEmptyView() {
        boolean isEmpty = (currentTab == 0 && categoryExpenseList.isEmpty()) ||
                (currentTab == 1 && expenseList.isEmpty());

        if (isEmpty) {
            emptyView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }
    
    private void showCategoryExpensesDialog(int categoryId, String categoryName) {
        currentBottomSheet = new BottomSheetDialog(requireContext());
        View sheetView = LayoutInflater.from(requireContext()).inflate(R.layout.layout_category_expenses_sheet, null);

        TextView tvSheetTitle = sheetView.findViewById(R.id.tvSheetTitle);
        ImageButton btnCloseSheet = sheetView.findViewById(R.id.btnCloseSheet);
        RecyclerView rvCategoryExpenses = sheetView.findViewById(R.id.rvCategoryExpenses);
        TextView tvNoExpenses = sheetView.findViewById(R.id.tvNoExpenses);

        tvSheetTitle.setText(categoryName);
        btnCloseSheet.setOnClickListener(v -> currentBottomSheet.dismiss());

        // Setup RecyclerView inside Sheet
        rvCategoryExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        // Use a new adapter instance for the sheet
        ExpenseRecyclerAdapter sheetAdapter = new ExpenseRecyclerAdapter(new ArrayList<>(), categoryList, 
                expense -> {
                    // Handle item click inside sheet -> Edit
                    // We don't dismiss the sheet, but show edit dialog on top
                    // Or dismiss sheet then show edit dialog. Let's dismiss to keep it simple.
                    currentBottomSheet.dismiss();
                    showEditDialog(expense);
                },
                expense -> {
                    // Handle long click -> Delete
                     currentBottomSheet.dismiss();
                    showDeleteDialog(expense);
                });
        rvCategoryExpenses.setAdapter(sheetAdapter);

        // Fetch expenses for this category
        Calendar calendar = Calendar.getInstance();
        calendar.set(currentYear, currentMonth, 1, 0, 0, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long startDate = calendar.getTimeInMillis();

        calendar.add(Calendar.MONTH, 1);
        calendar.add(Calendar.MILLISECOND, -1);
        long endDate = calendar.getTimeInMillis();

        new Thread(() -> {
            List<Expense> catExpenses = expenseDao.getExpensesByCategoryAndDateRange(currentUserId, categoryId, startDate, endDate);
            
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (catExpenses.isEmpty()) {
                        tvNoExpenses.setVisibility(View.VISIBLE);
                        rvCategoryExpenses.setVisibility(View.GONE);
                    } else {
                        tvNoExpenses.setVisibility(View.GONE);
                        rvCategoryExpenses.setVisibility(View.VISIBLE);
                        sheetAdapter.updateExpenses(catExpenses);
                    }
                });
            }
        }).start();

        currentBottomSheet.setContentView(sheetView);
        currentBottomSheet.show();
    }

    private void showEditDialog(Expense expense) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_expense, null);
        
        EditText etAmount = view.findViewById(R.id.etEditAmount);
        Spinner spCategory = view.findViewById(R.id.spEditCategory);
        EditText etDate = view.findViewById(R.id.etEditDate);
        EditText etNote = view.findViewById(R.id.etEditNote);
        Button btnSave = view.findViewById(R.id.btnSaveEdit);
        Button btnCancel = view.findViewById(R.id.btnCancelEdit);

        // Fill data
        etAmount.setText(String.valueOf(expense.getAmount()));
        etNote.setText(expense.getDescription());
        
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(expense.getDate());
        etDate.setText(sdf.format(cal.getTime()));

        // Setup Spinner
        List<String> catNames = new ArrayList<>();
        int selectedIndex = 0;
        for (int i = 0; i < categoryList.size(); i++) {
            Category c = categoryList.get(i);
            catNames.add(c.getName());
            if (c.getId() == expense.getCategoryId()) {
                selectedIndex = i;
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, catNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(adapter);
        spCategory.setSelection(selectedIndex);

        // Setup Date Picker
        etDate.setOnClickListener(v -> {
            new DatePickerDialog(requireContext(), (view1, year, month, dayOfMonth) -> {
                cal.set(year, month, dayOfMonth);
                etDate.setText(sdf.format(cal.getTime()));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        builder.setView(view);
        AlertDialog dialog = builder.create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        
        btnSave.setOnClickListener(v -> {
            String amountStr = etAmount.getText().toString();
            if (TextUtils.isEmpty(amountStr)) {
                etAmount.setError("Required");
                return;
            }

            double newAmount = Double.parseDouble(amountStr);
            String newNote = etNote.getText().toString();
            int newCatIndex = spCategory.getSelectedItemPosition();
            int newCatId = categoryList.get(newCatIndex).getId();
            long newDate = cal.getTimeInMillis();

            expense.setAmount(newAmount);
            expense.setDescription(newNote);
            expense.setCategoryId(newCatId);
            expense.setDate(newDate);

            new Thread(() -> {
                expenseDao.update(expense);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        refreshData();
                        dialog.dismiss();
                        Toast.makeText(requireContext(), "Expense updated", Toast.LENGTH_SHORT).show();
                    });
                }
            }).start();
        });

        dialog.show();
    }

    private void showDeleteDialog(Expense expense) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Expense")
                .setMessage("Are you sure you want to delete this expense?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    new Thread(() -> {
                        expenseDao.delete(expense);
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                refreshData();
                                Toast.makeText(requireContext(), "Expense deleted", Toast.LENGTH_SHORT).show();
                            });
                        }
                    }).start();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
