package com.mahraganelkraza.competition;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class SignUpActivity extends AppCompatActivity {

    private TextInputLayout calendarLayout;
    private TextInputEditText firstName, lastName, email, password, confirmPassword, phone, birthDate;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        firstName = findViewById(R.id.editTextfirstnameSignup);
        lastName = findViewById(R.id.editTextlastnameSignup);
        email = findViewById(R.id.editTextEmailSignup);
        password = findViewById(R.id.editTextPasswordSignup);
        confirmPassword = findViewById(R.id.editTextConfirmPasswordSignup);
        phone = findViewById(R.id.editTextPhoneSignup);
        birthDate = findViewById(R.id.date_input);
        calendarLayout = findViewById(R.id.calendar);

        calendarLayout.setEndIconOnClickListener(v -> showDatePicker());
        findViewById(R.id.buttonSignup).setOnClickListener(v -> attemptSignup());

        TextView textView2Signup = findViewById(R.id.textView2Signup);
        textView2Signup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void attemptSignup() {
        String fName = firstName.getText().toString().trim();
        String lName = lastName.getText().toString().trim();
        String mail = email.getText().toString().trim();
        String pass = password.getText().toString().trim();
        String confirm = confirmPassword.getText().toString().trim();
        String phoneText = phone.getText().toString().trim();
        String birth = birthDate.getText().toString().trim();

        if (TextUtils.isEmpty(fName) || TextUtils.isEmpty(lName) || TextUtils.isEmpty(mail) ||
                TextUtils.isEmpty(pass) || TextUtils.isEmpty(confirm) || TextUtils.isEmpty(phoneText) || TextUtils.isEmpty(birth)) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!pass.equals(confirm)) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isValidPassword(pass)) {
            Toast.makeText(this, "Password must be 8+ chars, with upper, lower, special chars", Toast.LENGTH_LONG).show();
            return;
        }

        auth.createUserWithEmailAndPassword(mail, pass).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                String uid = auth.getCurrentUser().getUid();
                Map<String, Object> user = new HashMap<>();
                user.put("first_name", fName);
                user.put("last_name", lName);
                user.put("email", mail);
                user.put("phone", phoneText);
                user.put("birth_date", birth);

                db.collection("users").document(uid).set(user)
                        .addOnSuccessListener(unused -> {
                            Toast.makeText(this, "Signup successful", Toast.LENGTH_SHORT).show();
                            // go to login or dashboard
                        });
            } else {
                Toast.makeText(this, "Signup failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private boolean isValidPassword(String password) {
        return password.length() >= 8 &&
                password.matches(".*[A-Z].*") &&
                password.matches(".*[a-z].*") &&
                password.matches(".*[!@#$%^&*+=?-].*");
    }
    private void showDatePicker() {
        // Get the current date
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        // Show DatePickerDialog
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                SignUpActivity.this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    // Update the TextInputEditText with the selected date
                    String selectedDate = selectedDay + "/" + (selectedMonth + 1) + "/" + selectedYear;
                    birthDate.setText(selectedDate);
                },
                year, month, day);
        datePickerDialog.show();
    }
}