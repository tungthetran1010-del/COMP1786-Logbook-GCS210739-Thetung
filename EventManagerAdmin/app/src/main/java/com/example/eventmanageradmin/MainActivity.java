package com.example.eventmanageradmin;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Locale;
import java.util.Scanner;

public class MainActivity extends AppCompatActivity {

    private EditText edtName, edtDate, edtLocation, edtEmail;
    private RadioGroup rgStatus;
    private Button btnSave, btnViewList, btnUploadCloud;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        edtName = findViewById(R.id.edtName);
        edtDate = findViewById(R.id.edtDate);
        edtLocation = findViewById(R.id.edtLocation);
        edtEmail = findViewById(R.id.edtEmail);
        rgStatus = findViewById(R.id.rgStatus);
        btnSave = findViewById(R.id.btnSave);
        btnViewList = findViewById(R.id.btnViewList);
        btnUploadCloud = findViewById(R.id.btnUploadCloud);

        edtDate.setFocusable(false);
        edtDate.setClickable(true);
        edtDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                String formattedDate = String.format(Locale.US, "%02d/%02d/%04d", dayOfMonth, month + 1, year);
                edtDate.setText(formattedDate);
                edtDate.setError(null);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        btnViewList.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, EventListActivity.class);
            startActivity(intent);
        });

        btnSave.setOnClickListener(v -> handleSaveEvent());

        btnUploadCloud.setOnClickListener(v -> uploadDataToCloud());
    }

    private void handleSaveEvent() {
        String name = edtName.getText().toString().trim();
        String date = edtDate.getText().toString().trim();
        String location = edtLocation.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();

        if (name.isEmpty()) {
            edtName.setError("Please enter event name!");
            edtName.requestFocus();
            return;
        }
        if (date.isEmpty()) {
            edtDate.setError("Please enter date!");
            edtDate.requestFocus();
            return;
        }
        if (location.isEmpty()) {
            edtLocation.setError("Please enter location!");
            edtLocation.requestFocus();
            return;
        }

        if (!date.matches("^\\d{2}/\\d{2}/\\d{4}$")) {
            edtDate.setError("Date format must be DD/MM/YYYY");
            edtDate.requestFocus();
            return;
        }

        if (!email.isEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Invalid email address!");
            edtEmail.requestFocus();
            return;
        }

        if (dbHelper.isEventExists(name, date)) {
            Toast.makeText(this, "Error: An event with the same name and date already exists!", Toast.LENGTH_LONG).show();
            return;
        }

        RadioButton selectedRb = findViewById(rgStatus.getCheckedRadioButtonId());
        String status = selectedRb != null ? selectedRb.getText().toString() : "Upcoming";

        String confirmMsg = "Name: " + name + "\nDate: " + date + "\nLocation: " + location +
                "\nEmail: " + (email.isEmpty() ? "None" : email) +
                "\nStatus: " + status;

        new AlertDialog.Builder(this)
                .setTitle("Confirm Details")
                .setMessage(confirmMsg)
                .setPositiveButton("Confirm & Save", (dialog, which) -> {
                    boolean success = dbHelper.insertEvent(name, date, location, "", email, "", status);
                    if (success) {
                        Toast.makeText(MainActivity.this, "Event saved successfully!", Toast.LENGTH_SHORT).show();
                        clearForm();
                    } else {
                        Toast.makeText(MainActivity.this, "Failed to save event!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Edit", null)
                .show();
    }


    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (connectivityManager == null) return false;
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }

    private void uploadDataToCloud() {
        if (!isNetworkAvailable()) {
            Toast.makeText(this, "Error: No internet connection! Please check Wi-Fi/Mobile Data.", Toast.LENGTH_LONG).show();
            return;
        }

        JSONArray jsonData = dbHelper.getEventsAndSessionsJson();
        if (jsonData == null || jsonData.length() == 0) {
            Toast.makeText(this, "No event data available to upload!", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Syncing data to Cloud...", Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            int successCount = 0;
            String errorDetail = "";

            try {
                URL getUrl = new URL("https://6afb26b6730c1d152f3334e9.mockapi.io/events");
                HttpURLConnection getConn = (HttpURLConnection) getUrl.openConnection();
                getConn.setRequestMethod("GET");
                if (getConn.getResponseCode() == 200) {
                    Scanner scanner = new Scanner(getConn.getInputStream()).useDelimiter("\\A");
                    String existingBody = scanner.hasNext() ? scanner.next() : "[]";
                    scanner.close();
                    JSONArray existingArray = new JSONArray(existingBody);
                    for (int k = 0; k < existingArray.length(); k++) {
                        String oldId = existingArray.getJSONObject(k).getString("id");
                        URL delUrl = new URL("https://6afb26b6730c1d152f3334e9.mockapi.io/events/" + oldId);
                        HttpURLConnection delConn = (HttpURLConnection) delUrl.openConnection();
                        delConn.setRequestMethod("DELETE");
                        delConn.getResponseCode();
                        delConn.disconnect();
                    }
                }
                getConn.disconnect();

                for (int i = 0; i < jsonData.length(); i++) {
                    JSONObject rawObj = jsonData.getJSONObject(i);

                    JSONObject eventToSend = rawObj.has("0") ? rawObj.getJSONObject("0") : rawObj;

                    JSONObject cleanObj = new JSONObject(eventToSend.toString());
                    cleanObj.remove("id");

                    URL url = new URL("https://6afb26b6730c1d152f3334e9.mockapi.io/events");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    conn.setDoOutput(true);

                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(cleanObj.toString().getBytes(StandardCharsets.UTF_8));
                    }

                    int responseCode = conn.getResponseCode();
                    if (responseCode == 200 || responseCode == 201) {
                        successCount++;
                    } else {
                        errorDetail = "HTTP Code: " + responseCode;
                    }
                    conn.disconnect();
                }

                int finalSuccessCount = successCount;
                String finalError = errorDetail;
                runOnUiThread(() -> {
                    if (finalSuccessCount > 0) {
                        Toast.makeText(MainActivity.this, "Successfully synced " + finalSuccessCount + " event(s) to Cloud!", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(MainActivity.this, "Cloud sync failed! (" + finalError + ")", Toast.LENGTH_LONG).show();
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void clearForm() {
        edtName.setText("");
        edtDate.setText("");
        edtLocation.setText("");
        edtEmail.setText("");
        rgStatus.check(R.id.rbUpcoming);
        edtName.requestFocus();
    }
}