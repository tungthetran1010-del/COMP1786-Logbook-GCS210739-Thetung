package com.example.eventmanageradmin;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;

public class EventListActivity extends AppCompatActivity {

    private ListView listViewEvents;
    private SearchView searchViewEvent;
    private Button btnAdvancedSearch;
    private DatabaseHelper dbHelper;
    private ArrayList<HashMap<String, String>> eventList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_list);

        dbHelper = new DatabaseHelper(this);
        listViewEvents = findViewById(R.id.listViewEvents);
        searchViewEvent = findViewById(R.id.searchViewEvent);
        btnAdvancedSearch = findViewById(R.id.btnAdvancedSearch);

        loadEvents(dbHelper.getAllEvents());

        // 1. Quick search by name / description while typing
        searchViewEvent.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                loadEvents(dbHelper.searchEvents(query));
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                loadEvents(dbHelper.searchEvents(newText));
                return true;
            }
        });

        // 2. Open Advanced Search Dialog
        btnAdvancedSearch.setOnClickListener(v -> showAdvancedSearchDialog());

        // Click to view Session details
        listViewEvents.setOnItemClickListener((parent, view, position, id) -> {
            HashMap<String, String> selectedEvent = eventList.get(position);
            Intent intent = new Intent(EventListActivity.this, SessionActivity.class);
            intent.putExtra("EVENT_ID", Integer.parseInt(selectedEvent.get("id")));
            intent.putExtra("EVENT_NAME", selectedEvent.get("name"));
            startActivity(intent);
        });

        // Long press to Edit Event, Change Status, or Delete Event
        listViewEvents.setOnItemLongClickListener((parent, view, position, id) -> {
            HashMap<String, String> selectedEvent = eventList.get(position);
            int eventId = Integer.parseInt(selectedEvent.get("id"));
            String eventName = selectedEvent.get("name");

            String[] options = {
                    "Edit Event",
                    "Mark as Completed",
                    "Mark as Upcoming",
                    "Mark as Cancelled",
                    "Delete Event"
            };

            new AlertDialog.Builder(this)
                    .setTitle(eventName)
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            showEditEventDialog(selectedEvent);
                        } else if (which == 1) {
                            dbHelper.updateEventStatus(eventId, "Completed");
                            Toast.makeText(this, "Updated to Completed!", Toast.LENGTH_SHORT).show();
                            loadEvents(dbHelper.getAllEvents());
                        } else if (which == 2) {
                            dbHelper.updateEventStatus(eventId, "Upcoming");
                            Toast.makeText(this, "Updated to Upcoming!", Toast.LENGTH_SHORT).show();
                            loadEvents(dbHelper.getAllEvents());
                        } else if (which == 3) {
                            dbHelper.updateEventStatus(eventId, "Cancelled");
                            Toast.makeText(this, "Updated to Cancelled!", Toast.LENGTH_SHORT).show();
                            loadEvents(dbHelper.getAllEvents());
                        } else if (which == 4) {
                            confirmDeleteEvent(eventId, eventName);
                        }
                    })
                    .show();
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (dbHelper != null) {
            loadEvents(dbHelper.getAllEvents());
        }
    }

    private void showEditEventDialog(HashMap<String, String> event) {
        int eventId = Integer.parseInt(event.get("id"));

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Event");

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

        builder.setPositiveButton("Update", (dialog, which) -> {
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
                Toast.makeText(this, "Event updated successfully!", Toast.LENGTH_SHORT).show();
                loadEvents(dbHelper.getAllEvents());
            } else {
                Toast.makeText(this, "Failed to update event!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void confirmDeleteEvent(int eventId, String eventName) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Event")
                .setMessage("Are you sure you want to delete '" + eventName + "'?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (dbHelper.deleteEvent(eventId)) {
                        Toast.makeText(this, "Deleted successfully!", Toast.LENGTH_SHORT).show();
                        loadEvents(dbHelper.getAllEvents());
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAdvancedSearchDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Advanced Search");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20);

        final EditText edtSearchDate = new EditText(this);
        edtSearchDate.setHint("Date (e.g., 25/12/2026)");
        layout.addView(edtSearchDate);

        final EditText edtSearchLocation = new EditText(this);
        edtSearchLocation.setHint("Location / Organizer");
        layout.addView(edtSearchLocation);

        builder.setView(layout);

        builder.setPositiveButton("Search", (dialog, which) -> {
            String date = edtSearchDate.getText().toString().trim();
            String location = edtSearchLocation.getText().toString().trim();
            loadEvents(dbHelper.advancedSearchEvents(date, location));
        });

        builder.setNegativeButton("Reset (Show All)", (dialog, which) -> loadEvents(dbHelper.getAllEvents()));

        builder.show();
    }

    private void loadEvents(ArrayList<HashMap<String, String>> list) {
        eventList = list;
        ArrayList<CharSequence> displayList = new ArrayList<>();

        for (HashMap<String, String> event : eventList) {
            String status = event.get("status");
            if (status == null || status.isEmpty()) {
                status = "Upcoming";
            }

            String headerPart = event.get("name") + " (" + event.get("date") + ")\n" +
                    "Location: " + event.get("location") + "\n" +
                    "Total Sessions: " + event.get("total_sessions") + "\n" +
                    "Status: ";

            SpannableStringBuilder ssb = new SpannableStringBuilder(headerPart + status);

            int statusColor;
            switch (status) {
                case "Completed":
                    statusColor = Color.parseColor("#2E7D32"); // Xanh lá
                    break;
                case "Cancelled":
                    statusColor = Color.parseColor("#D32F2F"); // Đỏ
                    break;
                default: // Upcoming
                    statusColor = Color.parseColor("#EF6C00"); // Cam
                    break;
            }

            ssb.setSpan(new ForegroundColorSpan(statusColor),
                    headerPart.length(), ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ssb.setSpan(new StyleSpan(Typeface.BOLD),
                    headerPart.length(), ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            displayList.add(ssb);
        }

        ArrayAdapter<CharSequence> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        listViewEvents.setAdapter(adapter);
    }
}