package com.example.abhikpaul;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private EditText editCity;
    private TextView txtCondition;
    private TextView txtTemp;
    private TextView txtHumidity;
    private TextView txtWind;
    private ProgressBar progressBar;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Read from BuildConfig (set via local.properties)
    private static final String API_KEY = BuildConfig.OPENWEATHERMAP_API_KEY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editCity = findViewById(R.id.editCity);
        txtCondition = findViewById(R.id.txtCondition);
        txtTemp = findViewById(R.id.txtTemp);
        txtHumidity = findViewById(R.id.txtHumidity);
        txtWind = findViewById(R.id.txtWind);
        progressBar = findViewById(R.id.progress);
        Button btnSearch = findViewById(R.id.btnSearch);

        btnSearch.setOnClickListener(v -> {
            String city = editCity.getText() != null ? editCity.getText().toString().trim() : "";
            if (TextUtils.isEmpty(city)) {
                editCity.setError("Enter a city");
                return;
            }
            fetchWeather(city);
        });
    }

    private void fetchWeather(String city) {
        setLoading(true);
        executor.execute(() -> {
            try {
                String encodedCity = URLEncoder.encode(city, StandardCharsets.UTF_8.name());
                String urlStr = String.format(Locale.US,
                        "https://api.openweathermap.org/data/2.5/weather?q=%s&appid=%s&units=metric",
                        encodedCity, API_KEY);
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestMethod("GET");
                int code = conn.getResponseCode();
                InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
                BufferedReader br = new BufferedReader(new InputStreamReader(is));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                br.close();
                conn.disconnect();

                if (code >= 200 && code < 300) {
                    parseAndDisplay(sb.toString());
                } else {
                    showError("Error: " + code + "\n" + sb);
                }
            } catch (Exception e) {
                showError(e.getMessage());
            } finally {
                runOnUiThread(() -> setLoading(false));
            }
        });
    }

    private void parseAndDisplay(String json) {
        try {
            JSONObject obj = new JSONObject(json);
            JSONArray weatherArr = obj.getJSONArray("weather");
            String condition = weatherArr.length() > 0 ? weatherArr.getJSONObject(0).getString("main") : "-";
            JSONObject main = obj.getJSONObject("main");
            double temp = main.getDouble("temp");
            int humidity = main.getInt("humidity");
            JSONObject wind = obj.getJSONObject("wind");
            double windSpeed = wind.getDouble("speed");

            runOnUiThread(() -> {
                txtCondition.setText("Condition: " + condition);
                txtTemp.setText("Temperature: " + String.format(Locale.US, "%.1f°C", temp));
                txtHumidity.setText("Humidity: " + humidity + "%");
                txtWind.setText("Wind: " + String.format(Locale.US, "%.1f m/s", windSpeed));
            });
        } catch (Exception e) {
            showError("Parsing error: " + e.getMessage());
        }
    }

    private void showError(String message) {
        runOnUiThread(() -> {
            txtCondition.setText("Condition: -");
            txtTemp.setText("Temperature: -");
            txtHumidity.setText("Humidity: -");
            txtWind.setText("Wind: -");
            if (!TextUtils.isEmpty(message)) {
                txtCondition.setText("Error: " + message);
            }
        });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}