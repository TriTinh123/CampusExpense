package com.example.campusexpense.data.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.campusexpense.data.model.Expense;

import java.util.List;

@Dao
public interface ExpenseDao {

    @Insert
    long insert(Expense expense);

    @Update
    void update(Expense expense);

    @Delete
    void delete(Expense expense);

    @Query("SELECT * FROM expenses WHERE userId = :userId ORDER BY date DESC, createdAt DESC")
    List<Expense> getAllExpensesByUser(int userId);

    @Query("SELECT * FROM expenses WHERE userId = :userId AND categoryId = :categoryId ORDER BY date DESC, createdAt DESC")
    List<Expense> getExpensesByCategoryAndUser(int userId, int categoryId);

    @Query("SELECT * FROM expenses WHERE userId = :userId AND date BETWEEN :startDate AND :endDate ORDER BY date DESC, createdAt DESC")
    List<Expense> getExpensesByDateRange(int userId, long startDate, long endDate);

    @Query("SELECT * FROM expenses WHERE userId = :userId AND categoryId = :categoryId AND date BETWEEN :startDate AND :endDate ORDER BY date DESC, createdAt DESC")
    List<Expense> getExpensesByCategoryAndDateRange(int userId, int categoryId, long startDate, long endDate);

    @Query("SELECT IFNULL(SUM(amount), 0) FROM expenses " +
            "WHERE userId = :userId AND date BETWEEN :startDate AND :endDate")
    Double getTotalExpensesByDateRange(int userId, long startDate, long endDate);

    @Query("SELECT IFNULL(SUM(amount), 0) FROM expenses " +
            "WHERE userId = :userId AND categoryId = :categoryId AND date BETWEEN :startDate AND :endDate")
    Double getTotalExpensesByCategoryAndDateRange(int userId, int categoryId, long startDate, long endDate);

    @Query("SELECT IFNULL(SUM(amount), 0) FROM expenses WHERE userId = :userId")
    double getTotalExpense(int userId);

    @Query("SELECT IFNULL(SUM(amount), 0) FROM expenses WHERE userId = :userId AND categoryId = :categoryId")
    double getTotalExpenseByCategory(int userId, int categoryId);

    @Query("SELECT IFNULL(SUM(e.amount), 0) " +
            "FROM expenses e JOIN categories c ON e.categoryId = c.id " +
            "WHERE e.userId = :userId AND c.name = :categoryName")
    double getTotalExpenseByCategoryName(int userId, String categoryName);

    @Query("SELECT COUNT(*) FROM expenses WHERE userId = :userId")
    int getTransactionCount(int userId);

    @Query("SELECT IFNULL(SUM(amount), 0) * 1.0 / COUNT(DISTINCT date(date / 1000, 'unixepoch')) " +
            "FROM expenses WHERE userId = :userId")
    double getAverageExpensePerDay(int userId);

    @Query("SELECT id FROM categories WHERE name = :name LIMIT 1")
    int getCategoryIdByName(String name);

    @Query("SELECT * FROM expenses WHERE id = :id")
    Expense getExpenseById(int id);

    @Query("SELECT COUNT(*) FROM expenses WHERE userId = :userId AND date BETWEEN :startDate AND :endDate")
    int getExpenseCountByDateRange(int userId, long startDate, long endDate);

    /**
     * Searches for expenses where the description or the category name matches the query.
     * It also filters by date range and optionally by a specific category.
     */
    @Query("SELECT e.* FROM expenses e JOIN categories c ON e.categoryId = c.id " +
           "WHERE e.userId = :userId AND e.date BETWEEN :startDate AND :endDate " +
           "AND (:selectedCategoryId = -1 OR e.categoryId = :selectedCategoryId) " + 
           "AND (e.description LIKE '%' || :query || '%' OR c.name LIKE '%' || :query || '%')")
    List<Expense> searchExpenses(int userId, String query, long startDate, long endDate, int selectedCategoryId);
}
