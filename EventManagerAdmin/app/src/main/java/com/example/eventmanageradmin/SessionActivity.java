package com.example.eventmanageradmin;

import android.app.DatePickerDialog;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;

import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;

public class SessionActivity extends AppCompatActivity {

    private int eventId;
    private String eventName;
    private DatabaseHelper dbHelper;

    private TextView tvEventTitle;
    private EditText edtSessionName, edtSessionTime, edtSpeaker, edtRoom, edtSessionDescription;
    private Spinner spinnerType;
    private Button btnAddSession, btnEditEvent;
    private ListView listViewSessions;
    private SearchView searchViewSession;

    private ArrayList<HashMap<String, String>> sessionList;
    private final String[] sessionTypes = {"Workshop", "Presentation", "Panel Discussion", "Networking", "Keynote", "Others"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_session);

        dbHelper = new DatabaseHelper(this);

        // Get Event info passed from EventListActivity
        eventId = getIntent().getIntExtra("EVENT_ID", -1);
        eventName = getIntent().getStringExtra("EVENT_NAME");

        // View Binding / Mapping
        tvEventTitle = findViewById(R.id.tvEventTitle);
        btnEditEvent = findViewById(R.id.btnEditEvent);
        edtSessionName = findViewById(R.id.edtSessionName);
        edtSessionTime = findViewById(R.id.edtSessionTime);
        edtSpeaker = findViewById(R.id.edtSpeaker);
        edtRoom = findViewById(R.id.edtRoom);
        edtSessionDescription = findViewById(R.id.edtSessionDescription);
        spinnerType = findViewById(R.id.spinnerType);
        btnAddSession = findViewById(R.id.btnAddSession);
        listViewSessions = findViewById(R.id.listViewSessions);
        searchViewSession = findViewById(R.id.searchViewSession);

        tvEventTitle.setText("Event: " + eventName);

        // Bấm nút Edit trên banner xanh hoặc chạm tiêu đề để mở hộp thoại Edit Event
        btnEditEvent.setOnClickListener(v -> showEditEventDialog());
        tvEventTitle.setOnClickListener(v -> showEditEventDialog());

        // Initialize Spinner for Session Type
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sessionTypes);
        spinnerType.setAdapter(typeAdapter);

        // Add Session button action
        btnAddSession.setOnClickListener(v -> addSession());

        // Handle search query changes
        searchViewSession.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                loadSessions(dbHelper.searchSessions(eventId, query));
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                loadSessions(dbHelper.searchSessions(eventId, newText));
                return true;
            }
        });

        // Short click on Session -> HIỆN QR CODE 3 GIÂY RỒI TỰ ĐỘNG MỞ CHI TIẾT
        listViewSessions.setOnItemClickListener((parent, view, position, id) -> {
            HashMap<String, String> selectedSession = sessionList.get(position);
            showQRCodeDialog(selectedSession);
        });

        // Long press on Session -> EDIT hoặc DELETE
        listViewSessions.setOnItemLongClickListener((parent, view, position, id) -> {
            HashMap<String, String> selectedSession = sessionList.get(position);
            int sessionId = Integer.parseInt(selectedSession.get("id"));
            String sName = selectedSession.get("name");

            String[] options = {"Edit Session", "Delete Session"};
            new AlertDialog.Builder(this)
                    .setTitle(sName)
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            showEditSessionDialog(selectedSession);
                        } else if (which == 1) {
                            new AlertDialog.Builder(this)
                                    .setTitle("Delete Session")
                                    .setMessage("Are you sure you want to delete session '" + sName + "'?")
                                    .setPositiveButton("Delete", (d, w) -> {
                                        if (dbHelper.deleteSession(sessionId)) {
                                            Toast.makeText(this, "Session deleted!", Toast.LENGTH_SHORT).show();
                                            loadSessions();
                                        }
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                        }
                    })
                    .show();
            return true;
        });

        loadSessions();
    }

    // --- HỘP THOẠI EDIT EVENT NGAY TRONG MÀN HÌNH SESSION ---
    private void showEditEventDialog() {
        HashMap<String, String> event = dbHelper.getEventById(eventId);
        if (event.isEmpty()) {
            Toast.makeText(this, "Event not found!", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Event Details");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 24, 50, 16);

        final EditText edtName = new EditText(this);
        edtName.setHint("Event name (*)");
        edtName.setText(event.get("name"));
        layout.addView(edtName);

        final EditText edtLocation = new EditText(this);
        edtLocation.setHint("Location (*)");
        edtLocation.setText(event.get("location"));
        layout.addView(edtLocation);

        final EditText edtDate = new EditText(this);
        edtDate.setHint("Date (DD/MM/YYYY) (*)");
        edtDate.setText(event.get("date"));
        edtDate.setFocusable(false);
        edtDate.setClickable(true);
        edtDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                String formattedDate = String.format(Locale.US, "%02d/%02d/%04d", dayOfMonth, month + 1, year);
                edtDate.setText(formattedDate);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });
        layout.addView(edtDate);

        final EditText edtEmail = new EditText(this);
        edtEmail.setHint("Contact email (optional)");
        edtEmail.setText(event.get("email"));
        layout.addView(edtEmail);

        TextView tvStatusLabel = new TextView(this);
        tvStatusLabel.setText("Event status:");
        tvStatusLabel.setPadding(0, 20, 0, 8);
        tvStatusLabel.setTypeface(null, Typeface.BOLD);
        layout.addView(tvStatusLabel);

        final RadioGroup rgStatus = new RadioGroup(this);
        rgStatus.setOrientation(LinearLayout.HORIZONTAL);

        final RadioButton rbUpcoming = new RadioButton(this);
        rbUpcoming.setText("Upcoming");
        final RadioButton rbCompleted = new RadioButton(this);
        rbCompleted.setText("Completed");
        final RadioButton rbCancelled = new RadioButton(this);
        rbCancelled.setText("Cancelled");

        rgStatus.addView(rbUpcoming);
        rgStatus.addView(rbCompleted);
        rgStatus.addView(rbCancelled);

        String currentStatus = event.get("status");
        if ("Completed".equals(currentStatus)) {
            rbCompleted.setChecked(true);
        } else if ("Cancelled".equals(currentStatus)) {
            rbCancelled.setChecked(true);
        } else {
            rbUpcoming.setChecked(true);
        }
        layout.addView(rgStatus);

        builder.setView(layout);

        builder.setPositiveButton("Update Event", (dialog, which) -> {
            String newName = edtName.getText().toString().trim();
            String newLocation = edtLocation.getText().toString().trim();
            String newDate = edtDate.getText().toString().trim();
            String newEmail = edtEmail.getText().toString().trim();

            if (newName.isEmpty() || newLocation.isEmpty() || newDate.isEmpty()) {
                Toast.makeText(this, "Name, location and date are required!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newEmail.isEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                Toast.makeText(this, "Invalid email address!", Toast.LENGTH_SHORT).show();
                return;
            }

            String newStatus = "Upcoming";
            if (rbCompleted.isChecked()) newStatus = "Completed";
            else if (rbCancelled.isChecked()) newStatus = "Cancelled";

            if (dbHelper.updateEvent(eventId, newName, newDate, newLocation, newEmail, newStatus)) {
                eventName = newName;
                tvEventTitle.setText("Event: " + eventName);
                Toast.makeText(this, "Event updated successfully!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Failed to update event!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    // --- HỘP THOẠI EDIT SESSION ---
    private void showEditSessionDialog(HashMap<String, String> session) {
        int sessionId = Integer.parseInt(session.get("id"));

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Session");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 24, 50, 16);

        final EditText edtName = new EditText(this);
        edtName.setHint("Session Name (*)");
        edtName.setText(session.get("name"));
        layout.addView(edtName);

        final Spinner spnEditType = new Spinner(this);
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sessionTypes);
        spnEditType.setAdapter(typeAdapter);
        String currentType = session.get("type");
        for (int i = 0; i < sessionTypes.length; i++) {
            if (sessionTypes[i].equals(currentType)) {
                spnEditType.setSelection(i);
                break;
            }
        }
        layout.addView(spnEditType);

        final EditText edtTime = new EditText(this);
        edtTime.setHint("Time, e.g. 09:00 - 10:30 (*)");
        edtTime.setText(session.get("time"));
        layout.addView(edtTime);

        final EditText edtEditRoom = new EditText(this);
        edtEditRoom.setHint("Room (optional)");
        edtEditRoom.setText(session.get("room"));
        layout.addView(edtEditRoom);

        final EditText edtEditSpeaker = new EditText(this);
        edtEditSpeaker.setHint("Speaker (optional)");
        edtEditSpeaker.setText(session.get("speaker"));
        layout.addView(edtEditSpeaker);

        final EditText edtEditDesc = new EditText(this);
        edtEditDesc.setHint("Description (optional)");
        edtEditDesc.setText(session.get("description") != null ? session.get("description") : "");
        layout.addView(edtEditDesc);

        builder.setView(layout);

        builder.setPositiveButton("Update", (dialog, which) -> {
            String newName = edtName.getText().toString().trim();
            String newTime = edtTime.getText().toString().trim();
            String newRoom = edtEditRoom.getText().toString().trim();
            String newSpeaker = edtEditSpeaker.getText().toString().trim();
            String newDesc = edtEditDesc.getText().toString().trim();
            String newType = spnEditType.getSelectedItem().toString();

            if (newName.isEmpty() || newTime.isEmpty()) {
                Toast.makeText(this, "Session name and time are required!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (dbHelper.updateSession(sessionId, newName, newTime, newSpeaker, newRoom, newType, newDesc)) {
                Toast.makeText(this, "Session updated!", Toast.LENGTH_SHORT).show();
                loadSessions();
            } else {
                Toast.makeText(this, "Failed to update session!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    // Hiện QR Code 3 giây rồi tự động mở nội dung chi tiết Session
    private void showQRCodeDialog(HashMap<String, String> session) {
        String speaker = (session.get("speaker") == null || session.get("speaker").isEmpty()) ? "N/A" : session.get("speaker");
        String room = (session.get("room") == null || session.get("room").isEmpty()) ? "N/A" : session.get("room");
        String desc = (session.get("description") == null || session.get("description").isEmpty()) ? "None" : session.get("description");

        String qrData = "Event: " + eventName +
                "\nSession ID: " + session.get("id") +
                "\nName: " + session.get("name") +
                "\nType: " + session.get("type") +
                "\nTime: " + session.get("time") +
                "\nSpeaker: " + speaker +
                "\nRoom: " + room +
                "\nDescription: " + desc;

        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(qrData, BarcodeFormat.QR_CODE, 500, 500);

            ImageView imageView = new ImageView(this);
            imageView.setImageBitmap(bitmap);
            imageView.setPadding(40, 40, 40, 40);

            Handler handler = new Handler(Looper.getMainLooper());

            AlertDialog qrDialog = new AlertDialog.Builder(this)
                    .setTitle("QR Code: " + session.get("name"))
                    .setMessage("Scanning QR code... Auto-opening details in 3s")
                    .setView(imageView)
                    .setPositiveButton("View Now", (d, w) -> showSessionDetailsDialog(session, qrData))
                    .setNegativeButton("Close", null)
                    .create();

            Runnable autoOpenRunnable = () -> {
                if (qrDialog.isShowing() && !isFinishing()) {
                    qrDialog.dismiss();
                    showSessionDetailsDialog(session, qrData);
                }
            };

            qrDialog.setOnDismissListener(d -> handler.removeCallbacks(autoOpenRunnable));
            qrDialog.show();

            // Tự động mở chi tiết sau 3 giây (3000ms)
            handler.postDelayed(autoOpenRunnable, 3000);

        } catch (Exception e) {
            Toast.makeText(this, "Error generating QR code: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // Hộp thoại hiển thị chi tiết sau khi quét QR xong
    private void showSessionDetailsDialog(HashMap<String, String> session, String detailText) {
        new AlertDialog.Builder(this)
                .setTitle("✓ Session Details: " + session.get("name"))
                .setMessage(detailText)
                .setPositiveButton("OK", null)
                .show();
    }

    private void addSession() {
        String name = edtSessionName.getText().toString().trim();
        String time = edtSessionTime.getText().toString().trim();
        String speaker = edtSpeaker.getText().toString().trim();
        String room = edtRoom.getText().toString().trim();
        String description = edtSessionDescription.getText().toString().trim();
        String type = spinnerType.getSelectedItem().toString();

        if (name.isEmpty()) {
            edtSessionName.setError("Please enter session name!");
            return;
        }
        if (time.isEmpty()) {
            edtSessionTime.setError("Please enter time!");
            return;
        }

        boolean success = dbHelper.insertSession(eventId, name, time, speaker, room, type, description);
        if (success) {
            Toast.makeText(this, "Session added successfully!", Toast.LENGTH_SHORT).show();
            clearSessionForm();
            loadSessions();
        } else {
            Toast.makeText(this, "Failed to add session!", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadSessions() {
        loadSessions(dbHelper.getSessionsByEvent(eventId));
    }

    private void loadSessions(ArrayList<HashMap<String, String>> list) {
        sessionList = list;
        ArrayList<String> displayList = new ArrayList<>();

        for (HashMap<String, String> session : sessionList) {
            String itemText = "• " + session.get("name") + " (" + session.get("type") + ")\n" +
                    "  Time: " + session.get("time") + "\n" +
                    "  Speaker: " + (session.get("speaker").isEmpty() ? "N/A" : session.get("speaker")) +
                    " | Room: " + (session.get("room").isEmpty() ? "N/A" : session.get("room"));
            displayList.add(itemText);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        listViewSessions.setAdapter(adapter);
    }

    private void clearSessionForm() {
        edtSessionName.setText("");
        edtSessionTime.setText("");
        edtSpeaker.setText("");
        edtRoom.setText("");
        edtSessionDescription.setText("");
        edtSessionName.requestFocus();
    }
}