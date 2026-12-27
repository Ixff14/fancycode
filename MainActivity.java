package com.abccollege.trackme;

import android.content.ContentValues;  // Holds a new row for the table
import android.content.Context;  // Information about the app
import android.content.res.Configuration;  // Tells us if the phone is dark or light
import android.database.Cursor;  // Reads the rows from the database
import android.database.sqlite.SQLiteDatabase;  // The database
import android.database.sqlite.SQLiteOpenHelper;  // Makes and opens the database
import android.os.Bundle;  // Saved information when the page opens
import android.view.View;  // Shows or hides things on the page
import android.widget.Button;  // A button we can press
import android.widget.EditText;  // A box we can write in
import android.widget.LinearLayout;  // Puts things in a line
import android.widget.TextView;  // Text on the page
import android.content.Intent;  // Opens another page

import androidx.appcompat.app.AppCompatActivity;  // Makes this file a page
import androidx.appcompat.app.AppCompatDelegate;  // Changes dark or light mode

import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;  // Scans the QR code

import java.text.SimpleDateFormat;  // Writes the date like 2026-03-13
import java.util.Calendar;  // Works with dates
import java.util.GregorianCalendar;  // Gives us the date of today
import java.util.Locale;  // Writes the date with English numbers

// ---------- THE PAGE ----------
public class MainActivity extends AppCompatActivity {

    private String equipmentId = "";   // the device we just scanned

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        DeviceDatabase database = new DeviceDatabase(this);

        // Find everything on the page
        Button scanButton = findViewById(R.id.scanButton);
        LinearLayout form = findViewById(R.id.form);
        TextView deviceText = findViewById(R.id.deviceText);
        TextView dateText = findViewById(R.id.dateText);
        EditText nameBox = findViewById(R.id.nameBox);
        Button saveButton = findViewById(R.id.saveButton);
        TextView messageText = findViewById(R.id.messageText);

        // Open the table page
        Button tableButton = findViewById(R.id.tableButton);
        tableButton.setOnClickListener(v ->
                startActivity(new Intent(this, TableActivity.class)));

        // Change between dark and light mode
        Button modeButton = findViewById(R.id.modeButton);
        modeButton.setOnClickListener(v -> {
            int mode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;

            if (mode == Configuration.UI_MODE_NIGHT_YES) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            }
        });

        // STEP 1: scan the QR code
        scanButton.setOnClickListener(v -> {
            form.setVisibility(View.GONE);
            messageText.setText("");

            GmsBarcodeScanning.getClient(this).startScan()
                    .addOnSuccessListener(barcode -> {
                        String scannedText = String.valueOf(barcode.getRawValue()).trim();

                        if (database.deviceExists(scannedText)) {
                            equipmentId = scannedText;
                            deviceText.setText("Device: " + equipmentId);
                            dateText.setText("Date borrowed: " + dateAfterMonths(0));
                            nameBox.setText("");
                            form.setVisibility(View.VISIBLE);
                        } else {
                            messageText.setText("Device not found: " + scannedText);
                        }
                    })
                    .addOnFailureListener(error ->
                            messageText.setText("Scanner is not ready. Wait a minute and try again."));
        });

        // STEP 2: type the name and save
        saveButton.setOnClickListener(v -> {
            String name = nameBox.getText().toString().trim();

            if (name.isEmpty()) {
                messageText.setText("Please write your name");
            } else {
                String today = dateAfterMonths(0);
                String dueDate = dateAfterMonths(2);

                database.signOut(equipmentId, name, today, dueDate);

                form.setVisibility(View.GONE);
                messageText.setText("Successfully! " + equipmentId
                        + " is signed out. Due date is " + dueDate);
            }
        });
    }

    // 0 = today, 2 = two months from today
    private String dateAfterMonths(int months) {
        Calendar calendar = new GregorianCalendar();
        calendar.add(Calendar.MONTH, months);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.getTime());
    }
}

// ---------- THE DATABASE (one table, saved inside the phone) ----------
class DeviceDatabase extends SQLiteOpenHelper {

    DeviceDatabase(Context context) {
        super(context, "trackme_loans.db", null, 1);
    }

    // Runs only once, the first time the app needs the database
    @Override
    public void onCreate(SQLiteDatabase db) {
        // The same columns as the Excel sheet
        db.execSQL("CREATE TABLE loans ("
                + "Firstname TEXT, "
                + "equipment_id TEXT, "
                + "date_borrowed TEXT, "
                + "length_of_loan_in_months INTEGER, "
                + "status TEXT, "
                + "due_date TEXT, "
                + "date_returned TEXT)");

        // The same rows as the Excel sheet
        db.execSQL("INSERT INTO loans VALUES ('Noura', 'tablet01', '2026-03-13', 2, 'returned', '2026-05-13', '2026-03-31')");
        db.execSQL("INSERT INTO loans VALUES ('Huda', 'tablet02', '2026-03-14', 2, 'returned', '2026-05-14', '2026-04-02')");
        db.execSQL("INSERT INTO loans VALUES ('Sara', 'tablet01', '2026-04-19', 2, 'out', '2026-06-19', NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Not needed for this simple app
    }

    // Is this device in our table?
    boolean deviceExists(String id) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT equipment_id FROM loans WHERE equipment_id = ?", new String[]{id});
        boolean found = cursor.moveToFirst();
        cursor.close();
        return found;
    }

    // Add a new row for this loan
    void signOut(String id, String name, String borrowed, String due) {
        ContentValues values = new ContentValues();
        values.put("Firstname", name);
        values.put("equipment_id", id);
        values.put("date_borrowed", borrowed);
        values.put("length_of_loan_in_months", 2);
        values.put("status", "out");
        values.put("due_date", due);
        getWritableDatabase().insertOrThrow("loans", null, values);
    }
}