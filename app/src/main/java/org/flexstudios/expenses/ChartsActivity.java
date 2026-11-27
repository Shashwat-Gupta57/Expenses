package org.flexstudios.expenses;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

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

public class ChartsActivity extends AppCompatActivity {

    private PieChart pieChart;
    private BarChart barChart;
    private LinearLayout llPaymentText;
    private int onSurface;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_charts);

        if (Heart.currentTrip == null) {
            finish();
            return;
        }

        pieChart = findViewById(R.id.pieChart);
        barChart = findViewById(R.id.barChart);
        llPaymentText = findViewById(R.id.llPaymentText);
        onSurface = com.google.android.material.color.MaterialColors.getColor(pieChart, com.google.android.material.R.attr.colorOnSurface);

        setupPieChart();
        setupBarChart();
    }

    private void setupPieChart() {
        Map<String, Double> payerTotals = new HashMap<>();
        for (Expense expense : Heart.currentTrip.expenses) {
            if (expense.isTransfer()) continue; // payments between friends aren't spending
            payerTotals.put(expense.payer, payerTotals.getOrDefault(expense.payer, 0.0) + expense.amount);
        }

        List<PieEntry> entries = new ArrayList<>();
        llPaymentText.removeAllViews();

        for (Map.Entry<String, Double> entry : payerTotals.entrySet()) {
            String name = entry.getKey().equals(Heart.userID) ? "You" : entry.getKey();
            entries.add(new PieEntry(entry.getValue().floatValue(), name));

            TextView tv = new TextView(this);
            tv.setText(name + " paid " + TripAdapter.money(entry.getValue()));
            tv.setPadding(0, 8, 0, 8);
            tv.setTextColor(onSurface);
            llPaymentText.addView(tv);
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);

        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        pieChart.setHoleColor(Color.TRANSPARENT);
        pieChart.setCenterTextColor(onSurface);
        pieChart.getLegend().setTextColor(onSurface);
        pieChart.setEntryLabelColor(Color.WHITE);
        if (entries.isEmpty()) { pieChart.setNoDataText("No spending yet"); pieChart.clear(); }
        pieChart.getDescription().setEnabled(false);
        pieChart.setCenterText("Total Payments");
        pieChart.animateY(1000);
        pieChart.invalidate();
    }

    private void setupBarChart() {
        // Keyed by the day's start time so days sort chronologically (a "dd/MM" string key sorted 02/04 before 15/03).
        TreeMap<Long, Map<String, Double>> dailyData = new TreeMap<>();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM", Locale.getDefault());

        for (Expense expense : Heart.currentTrip.expenses) {
            if (expense.isTransfer()) continue;
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTimeInMillis(expense.paidOn != 0 ? expense.paidOn : expense.expenseStamp);
            c.set(java.util.Calendar.HOUR_OF_DAY, 0); c.set(java.util.Calendar.MINUTE, 0);
            c.set(java.util.Calendar.SECOND, 0); c.set(java.util.Calendar.MILLISECOND, 0);
            Map<String, Double> payersOnDay = dailyData.computeIfAbsent(c.getTimeInMillis(), k -> new HashMap<>());
            payersOnDay.put(expense.payer, payersOnDay.getOrDefault(expense.payer, 0.0) + expense.amount);
        }

        List<Long> days = new ArrayList<>(dailyData.keySet());
        List<String> dates = new ArrayList<>();
        for (Long d : days) dates.add(sdf.format(new Date(d)));
        List<String> allParticipants = Heart.currentTrip.participants;
        List<BarEntry> entries = new ArrayList<>();

        for (int i = 0; i < dates.size(); i++) {
            Map<String, Double> payersOnDay = dailyData.get(days.get(i));
            float[] values = new float[allParticipants.size()];
            for (int j = 0; j < allParticipants.size(); j++) {
                values[j] = payersOnDay.getOrDefault(allParticipants.get(j), 0.0).floatValue();
            }
            entries.add(new BarEntry(i, values));
        }

        BarDataSet dataSet = new BarDataSet(entries, "Daily Spending");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        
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
        xAxis.setTextColor(onSurface);
        barChart.getAxisLeft().setTextColor(onSurface);
        barChart.getAxisRight().setEnabled(false);
        barChart.getLegend().setTextColor(onSurface);
        data.setValueTextColor(onSurface);
        if (entries.isEmpty()) { barChart.setNoDataText("No spending yet"); barChart.clear(); }
        barChart.setFitBars(true);
        barChart.animateY(1000);
        barChart.invalidate();
    }
}