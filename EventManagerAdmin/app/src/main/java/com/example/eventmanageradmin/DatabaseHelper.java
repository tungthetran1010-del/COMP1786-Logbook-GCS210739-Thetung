package com.example.eventmanageradmin;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "EventManager.db";
    private static final int DATABASE_VERSION = 3;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createEventTable = "CREATE TABLE events (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, " +
                "date TEXT, " +
                "location TEXT, " +
                "description TEXT, " +
                "email TEXT, " +
                "phone TEXT, " +
                "status TEXT DEFAULT 'Upcoming')";
        db.execSQL(createEventTable);

        String createSessionTable = "CREATE TABLE sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "event_id INTEGER, " +
                "name TEXT, " +
                "time TEXT, " +
                "speaker TEXT, " +
                "room TEXT, " +
                "type TEXT, " +
                "description TEXT, " +
                "FOREIGN KEY(event_id) REFERENCES events(id) ON DELETE CASCADE)";
        db.execSQL(createSessionTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS sessions");
        db.execSQL("DROP TABLE IF EXISTS events");
        onCreate(db);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    public boolean insertEvent(String name, String date, String location, String description, String email, String phone) {
        return insertEvent(name, date, location, description, email, phone, "Upcoming");
    }

    public boolean insertEvent(String name, String date, String location, String description, String email, String phone, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("date", date);
        values.put("location", location);
        values.put("description", description);
        values.put("email", email);
        values.put("phone", phone);
        values.put("status", (status == null || status.isEmpty()) ? "Upcoming" : status);
        return db.insert("events", null, values) != -1;
    }

    // Lấy thông tin chi tiết của 1 Event theo ID
    public HashMap<String, String> getEventById(int eventId) {
        HashMap<String, String> map = new HashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM events WHERE id = ?", new String[]{String.valueOf(eventId)});
        if (cursor.moveToFirst()) {
            map.put("id", cursor.getString(cursor.getColumnIndexOrThrow("id")));
            map.put("name", cursor.getString(cursor.getColumnIndexOrThrow("name")));
            map.put("date", cursor.getString(cursor.getColumnIndexOrThrow("date")));
            map.put("location", cursor.getString(cursor.getColumnIndexOrThrow("location")));
            String email = cursor.getString(cursor.getColumnIndexOrThrow("email"));
            map.put("email", email != null ? email : "");
            String status = cursor.getString(cursor.getColumnIndexOrThrow("status"));
            map.put("status", status != null ? status : "Upcoming");
        }
        cursor.close();
        return map;
    }

    // Cập nhật toàn bộ thông tin Event
    public boolean updateEvent(int eventId, String name, String date, String location, String email, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("date", date);
        values.put("location", location);
        values.put("email", email);
        values.put("status", status);
        return db.update("events", values, "id = ?", new String[]{String.valueOf(eventId)}) > 0;
    }

    // Cập nhật nhanh trạng thái (Upcoming / Completed / Cancelled)
    public boolean updateEventStatus(int eventId, String newStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("status", newStatus);
        return db.update("events", values, "id = ?", new String[]{String.valueOf(eventId)}) > 0;
    }

    public boolean isEventExists(String name, String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM events WHERE LOWER(name) = LOWER(?) AND date = ?", new String[]{name, date});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public ArrayList<HashMap<String, String>> getAllEvents() {
        ArrayList<HashMap<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT e.*, COUNT(s.id) AS total_sessions FROM events e " +
                "LEFT JOIN sessions s ON e.id = s.event_id " +
                "GROUP BY e.id ORDER BY e.id DESC";
        Cursor cursor = db.rawQuery(query, null);

        if (cursor.moveToFirst()) {
            do {
                HashMap<String, String> map = new HashMap<>();
                map.put("id", cursor.getString(cursor.getColumnIndexOrThrow("id")));
                map.put("name", cursor.getString(cursor.getColumnIndexOrThrow("name")));
                map.put("date", cursor.getString(cursor.getColumnIndexOrThrow("date")));
                map.put("location", cursor.getString(cursor.getColumnIndexOrThrow("location")));
                String email = cursor.getString(cursor.getColumnIndexOrThrow("email"));
                map.put("email", email != null ? email : "");
                String status = cursor.getString(cursor.getColumnIndexOrThrow("status"));
                map.put("status", status != null ? status : "Upcoming");
                map.put("total_sessions", cursor.getString(cursor.getColumnIndexOrThrow("total_sessions")));
                list.add(map);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public boolean deleteEvent(int eventId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete("events", "id = ?", new String[]{String.valueOf(eventId)}) > 0;
    }

    public boolean insertSession(int eventId, String name, String time, String speaker, String room, String type, String description) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("event_id", eventId);
        values.put("name", name);
        values.put("time", time);
        values.put("speaker", speaker);
        values.put("room", room);
        values.put("type", type);
        values.put("description", description);
        return db.insert("sessions", null, values) != -1;
    }

    // Cập nhật thông tin Session
    public boolean updateSession(int sessionId, String name, String time, String speaker, String room, String type, String description) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("time", time);
        values.put("speaker", speaker);
        values.put("room", room);
        values.put("type", type);
        values.put("description", description);
        return db.update("sessions", values, "id = ?", new String[]{String.valueOf(sessionId)}) > 0;
    }

    public ArrayList<HashMap<String, String>> getSessionsByEvent(int eventId) {
        ArrayList<HashMap<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM sessions WHERE event_id = ?", new String[]{String.valueOf(eventId)});

        if (cursor.moveToFirst()) {
            do {
                HashMap<String, String> map = new HashMap<>();
                map.put("id", cursor.getString(cursor.getColumnIndexOrThrow("id")));
                map.put("name", cursor.getString(cursor.getColumnIndexOrThrow("name")));
                map.put("time", cursor.getString(cursor.getColumnIndexOrThrow("time")));
                map.put("type", cursor.getString(cursor.getColumnIndexOrThrow("type")));
                map.put("speaker", cursor.getString(cursor.getColumnIndexOrThrow("speaker")));
                map.put("room", cursor.getString(cursor.getColumnIndexOrThrow("room")));
                String desc = cursor.getString(cursor.getColumnIndexOrThrow("description"));
                map.put("description", desc != null ? desc : "");
                list.add(map);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public ArrayList<HashMap<String, String>> searchEvents(String query) {
        ArrayList<HashMap<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String sql = "SELECT e.*, COUNT(s.id) AS total_sessions FROM events e " +
                "LEFT JOIN sessions s ON e.id = s.event_id " +
                "WHERE e.name LIKE ? OR e.description LIKE ? " +
                "GROUP BY e.id ORDER BY e.id DESC";
        String searchPattern = "%" + query + "%";
        Cursor cursor = db.rawQuery(sql, new String[]{searchPattern, searchPattern});

        if (cursor.moveToFirst()) {
            do {
                HashMap<String, String> map = new HashMap<>();
                map.put("id", cursor.getString(cursor.getColumnIndexOrThrow("id")));
                map.put("name", cursor.getString(cursor.getColumnIndexOrThrow("name")));
                map.put("date", cursor.getString(cursor.getColumnIndexOrThrow("date")));
                map.put("location", cursor.getString(cursor.getColumnIndexOrThrow("location")));
                String email = cursor.getString(cursor.getColumnIndexOrThrow("email"));
                map.put("email", email != null ? email : "");
                String status = cursor.getString(cursor.getColumnIndexOrThrow("status"));
                map.put("status", status != null ? status : "Upcoming");
                map.put("total_sessions", cursor.getString(cursor.getColumnIndexOrThrow("total_sessions")));
                list.add(map);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public ArrayList<HashMap<String, String>> advancedSearchEvents(String date, String location) {
        ArrayList<HashMap<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String sql = "SELECT e.*, COUNT(s.id) AS total_sessions FROM events e " +
                "LEFT JOIN sessions s ON e.id = s.event_id " +
                "WHERE e.date LIKE ? AND e.location LIKE ? " +
                "GROUP BY e.id ORDER BY e.id DESC";
        Cursor cursor = db.rawQuery(sql, new String[]{"%" + date + "%", "%" + location + "%"});

        if (cursor.moveToFirst()) {
            do {
                HashMap<String, String> map = new HashMap<>();
                map.put("id", cursor.getString(cursor.getColumnIndexOrThrow("id")));
                map.put("name", cursor.getString(cursor.getColumnIndexOrThrow("name")));
                map.put("date", cursor.getString(cursor.getColumnIndexOrThrow("date")));
                map.put("location", cursor.getString(cursor.getColumnIndexOrThrow("location")));
                String email = cursor.getString(cursor.getColumnIndexOrThrow("email"));
                map.put("email", email != null ? email : "");
                String status = cursor.getString(cursor.getColumnIndexOrThrow("status"));
                map.put("status", status != null ? status : "Upcoming");
                map.put("total_sessions", cursor.getString(cursor.getColumnIndexOrThrow("total_sessions")));
                list.add(map);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public ArrayList<HashMap<String, String>> searchSessions(int eventId, String query) {
        ArrayList<HashMap<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String sql = "SELECT * FROM sessions WHERE event_id = ? AND (name LIKE ? OR description LIKE ?)";
        String searchPattern = "%" + query + "%";
        Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(eventId), searchPattern, searchPattern});

        if (cursor.moveToFirst()) {
            do {
                HashMap<String, String> map = new HashMap<>();
                map.put("id", cursor.getString(cursor.getColumnIndexOrThrow("id")));
                map.put("name", cursor.getString(cursor.getColumnIndexOrThrow("name")));
                map.put("time", cursor.getString(cursor.getColumnIndexOrThrow("time")));
                map.put("type", cursor.getString(cursor.getColumnIndexOrThrow("type")));
                map.put("speaker", cursor.getString(cursor.getColumnIndexOrThrow("speaker")));
                map.put("room", cursor.getString(cursor.getColumnIndexOrThrow("room")));
                String desc = cursor.getString(cursor.getColumnIndexOrThrow("description"));
                map.put("description", desc != null ? desc : "");
                list.add(map);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public boolean deleteSession(int sessionId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete("sessions", "id = ?", new String[]{String.valueOf(sessionId)}) > 0;
    }

    public JSONArray getEventsAndSessionsJson() {
        JSONArray eventsArray = new JSONArray();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor eventCursor = db.rawQuery("SELECT * FROM events", null);
        if (eventCursor.moveToFirst()) {
            do {
                try {
                    JSONObject eventObject = new JSONObject();
                    int eventId = eventCursor.getInt(eventCursor.getColumnIndexOrThrow("id"));
                    eventObject.put("id", eventId);
                    eventObject.put("name", eventCursor.getString(eventCursor.getColumnIndexOrThrow("name")));
                    eventObject.put("date", eventCursor.getString(eventCursor.getColumnIndexOrThrow("date")));
                    eventObject.put("location", eventCursor.getString(eventCursor.getColumnIndexOrThrow("location")));
                    eventObject.put("description", eventCursor.getString(eventCursor.getColumnIndexOrThrow("description")));
                    eventObject.put("email", eventCursor.getString(eventCursor.getColumnIndexOrThrow("email")));
                    eventObject.put("phone", eventCursor.getString(eventCursor.getColumnIndexOrThrow("phone")));
                    String status = eventCursor.getString(eventCursor.getColumnIndexOrThrow("status"));
                    eventObject.put("status", status != null ? status : "Upcoming");

                    JSONArray sessionsArray = new JSONArray();
                    Cursor sessionCursor = db.rawQuery("SELECT * FROM sessions WHERE event_id = ?", new String[]{String.valueOf(eventId)});
                    if (sessionCursor.moveToFirst()) {
                        do {
                            JSONObject sessionObject = new JSONObject();
                            sessionObject.put("id", sessionCursor.getInt(sessionCursor.getColumnIndexOrThrow("id")));
                            sessionObject.put("name", sessionCursor.getString(sessionCursor.getColumnIndexOrThrow("name")));
                            sessionObject.put("time", sessionCursor.getString(sessionCursor.getColumnIndexOrThrow("time")));
                            sessionObject.put("speaker", sessionCursor.getString(sessionCursor.getColumnIndexOrThrow("speaker")));
                            sessionObject.put("room", sessionCursor.getString(sessionCursor.getColumnIndexOrThrow("room")));
                            sessionObject.put("type", sessionCursor.getString(sessionCursor.getColumnIndexOrThrow("type")));
                            sessionObject.put("description", sessionCursor.getString(sessionCursor.getColumnIndexOrThrow("description")));
                            sessionsArray.put(sessionObject);
                        } while (sessionCursor.moveToNext());
                    }
                    sessionCursor.close();

                    eventObject.put("sessions", sessionsArray);
                    eventsArray.put(eventObject);

                } catch (Exception e) {
                    e.printStackTrace();
                }
            } while (eventCursor.moveToNext());
        }
        eventCursor.close();
        return eventsArray;
    }
}