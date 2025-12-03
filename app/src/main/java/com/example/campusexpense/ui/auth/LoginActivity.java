package com.example.campusexpense.ui.auth;

import static android.provider.Settings.System.getString;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.campusexpense.MainActivity;
import com.example.campusexpense.R;
import com.example.campusexpense.data.database.AppDatabase;
import com.example.campusexpense.data.database.UserDao;
import com.example.campusexpense.data.model.User;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.security.MessageDigest;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText usernameInput;
    private TextInputEditText passwordInput;
    private TextInputLayout usernameLayout;
    private TextInputLayout passwordLayout;
    private Button loginButton;
    private SharedPreferences SharedPreferences;
    private UserDao userDao;


    private TextView registerText;

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return password;
        }
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        registerText = findViewById(R.id.registerText);
        registerText.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
        });
        usernameLayout = findViewById(R.id.usernameLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        usernameInput = findViewById(R.id.usernameInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);
        AppDatabase database = AppDatabase.getInstance(this);
         userDao = database.userDao();
        SharedPreferences = getSharedPreferences("UserSession", MODE_PRIVATE);
        loginButton.setOnClickListener(v -> login());
        if (isLoggedIn()) {
            goToMainActivity();
            return;
        }
    }

    private boolean isLoggedIn() {
        return SharedPreferences.getBoolean("isLoggedIn", false);
    }

    private void goToMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void login() {
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        usernameLayout.setError(null);
        passwordLayout.setError(null);
        if (username.isEmpty()) {
            usernameLayout.setError(getString(R.string.error_empty_username));
            return;
        }
        if (password.isEmpty()) {
            passwordLayout.setError(getString(R.string.error_empty_password));
            return;
        }
        loginButton.setEnabled(false);
        loginButton.setText("Logging in...");


        new Thread(() -> {
            String hashedPassword = hashPassword(password);
            User user = userDao.login(username, hashedPassword);

            runOnUiThread(() -> {
                loginButton.setEnabled(true);
                loginButton.setText(R.string.login);

                if (user != null) {
                    SharedPreferences.Editor editor = SharedPreferences.edit();
                    editor.putBoolean("isLoggedIn", true);
                    editor.putInt("userId", user.getId());
                    editor.putString("username", user.getUsername());
                    editor.apply();
                    Toast.makeText(this, R.string.login_success, Toast.LENGTH_SHORT).show();
                    goToMainActivity();
                } else {
                    passwordLayout.setError(getString(R.string.error_invalid_credentials));
                }
            });
        }).start();
    }
}
