package com.example.pa3_mobile_computing;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_CODE = 100;

    private TextView statusText, locationText, logText;
    private Button startButton, stopButton;
    private SharedPreferences sharedPreferences;

    private final BroadcastReceiver locationReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            double latitude = intent.getDoubleExtra("latitude", 0);
            double longitude = intent.getDoubleExtra("longitude", 0);

            saveLocation(latitude, longitude);
            locationText.setText("Latitude: " + latitude + "\nLongitude: " + longitude);
            loadSavedLog();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        locationText = findViewById(R.id.locationText);
        logText = findViewById(R.id.logText);
        startButton = findViewById(R.id.startButton);
        stopButton = findViewById(R.id.stopButton);

        sharedPreferences = getSharedPreferences("LocationData", MODE_PRIVATE);

        loadSavedLog();

        startButton.setOnClickListener(v -> {
            if (hasLocationPermission()) {
                startTracking();
            } else {
                requestLocationPermission();
            }
        });



        stopButton.setOnClickListener(v -> stopTracking());
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                LOCATION_PERMISSION_CODE
        );
    }

    private void startTracking() {
        Intent intent = new Intent(this, LocationService.class);

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }

        statusText.setText("Tracking Active");
        Toast.makeText(this, "Location tracking started", Toast.LENGTH_SHORT).show();
    }

    private void stopTracking() {
        Intent intent = new Intent(this, LocationService.class);
        stopService(intent);

        statusText.setText("Tracking Stopped");
        Toast.makeText(this, "Location tracking stopped", Toast.LENGTH_SHORT).show();
    }

    private void saveLocation(double latitude, double longitude) {
        String oldLog = sharedPreferences.getString("location_log", "");

        double roundedLat = Math.round(latitude * 10000.0) / 10000.0;
        double roundedLong = Math.round(longitude * 10000.0) / 10000.0;

        String locationOnly = "Lat: " + roundedLat + ", Long: " + roundedLong;

        String lastLocationOnly = sharedPreferences.getString("last_location_only", "");

        // Skip only if same as immediate previous location
        if (locationOnly.equals(lastLocationOnly)) {
            return;
        }

        String timestamp = new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.getDefault()
        ).format(new Date());

        String newEntry = timestamp + " | " + locationOnly + "\n";

        sharedPreferences.edit()
                .putString("latest_location", newEntry)
                .putString("last_location_only", locationOnly)
                .putString("location_log", oldLog + newEntry)
                .apply();
    }


    private void loadSavedLog() {
        String log = sharedPreferences.getString("location_log", "");
        String latest = sharedPreferences.getString("latest_location", "");

        logText.setText(log.isEmpty() ? "No saved entries yet." : log);

        if (!latest.isEmpty()) {
            locationText.setText("Latest Location:\n" + latest);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        IntentFilter filter = new IntentFilter("LOCATION_UPDATE");
        registerReceiver(locationReceiver, filter, Context.RECEIVER_NOT_EXPORTED);

        loadSavedLog();
    }

    @Override
    protected void onPause() {
        super.onPause();

        try {
            unregisterReceiver(locationReceiver);
        } catch (IllegalArgumentException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startTracking();
            } else {
                statusText.setText("Permission Denied");
                Toast.makeText(this, "Location permission is required for tracking", Toast.LENGTH_LONG).show();
            }
        }
    }
}