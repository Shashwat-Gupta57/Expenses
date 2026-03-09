package org.flexstudios.expenses;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class TotalsActivity extends AppCompatActivity {

    private PieChart pieChart;
    private BarChart barChart;
    private LinearLayout llPaymentText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_totals);
// Inside onCreate, before setContentView
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        if (Heart.currentTrip == null) {
            finish();
            return;
        }

        pieChart = findViewById(R.id.pieChart);
        barChart = findViewById(R.id.barChart);
        llPaymentText = findViewById(R.id.llPaymentText);

        setupPieChart();
        setupBarChart();
    }

    private void setupPieChart() {
        Map<String, Double> payerTotals = new HashMap<>();
        for (Expense expense : Heart.currentTrip.expenses) {
            payerTotals.put(expense.payer, payerTotals.getOrDefault(expense.payer, 0.0) + expense.amount);
        }

        List<PieEntry> entries = new ArrayList<>();
        llPaymentText.removeAllViews();

        for (Map.Entry<String, Double> entry : payerTotals.entrySet()) {
            String name = entry.getKey().equals(Heart.userID) ? "You" : entry.getKey();
            entries.add(new PieEntry(entry.getValue().floatValue(), name));

            TextView tv = new TextView(this);
            tv.setText(String.format("%s paid ₹%.2f", name, entry.getValue()));
            tv.setPadding(0, 8, 0, 8);
            llPaymentText.addView(tv);
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(12f);

        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        pieChart.getDescription().setEnabled(false);
        pieChart.setCenterText("Total Payments");
        pieChart.animateY(1000);
        pieChart.invalidate();
    }

    private void setupBarChart() {
        // Group expenses by date
        // Date String -> Map<Payer, Amount>
        TreeMap<String, Map<String, Double>> dailyData = new TreeMap<>();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM", Locale.getDefault());

        for (Expense expense : Heart.currentTrip.expenses) {
            String dateKey = sdf.format(new Date(expense.expenseStamp));
            Map<String, Double> payersOnDay = dailyData.computeIfAbsent(dateKey, k -> new HashMap<>());
            payersOnDay.put(expense.payer, payersOnDay.getOrDefault(expense.payer, 0.0) + expense.amount);
        }

        List<String> dates = new ArrayList<>(dailyData.keySet());
        List<String> allParticipants = Heart.currentTrip.participants;
        List<BarEntry> entries = new ArrayList<>();

        for (int i = 0; i < dates.size(); i++) {
            Map<String, Double> payersOnDay = dailyData.get(dates.get(i));
            float[] values = new float[allParticipants.size()];
            for (int j = 0; j < allParticipants.size(); j++) {
                values[j] = payersOnDay.getOrDefault(allParticipants.get(j), 0.0).floatValue();
            }
            entries.add(new BarEntry(i, values));
        }

        BarDataSet dataSet = new BarDataSet(entries, "Daily Spending");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        
        // Stack labels for legend
        String[] labels = new String[allParticipants.size()];
        for (int i = 0; i < allParticipants.size(); i++) {
            labels[i] = allParticipants.get(i).equals(Heart.userID) ? "You" : allParticipants.get(i);
        }
        dataSet.setStackLabels(labels);

        BarData data = new BarData(dataSet);
        barChart.setData(data);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(dates));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setCenterAxisLabels(false);

        barChart.getDescription().setEnabled(false);
        barChart.setFitBars(true);
        barChart.animateY(1000);
        barChart.invalidate();
    }
}