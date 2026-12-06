package com.example.ascendlite;

import android.annotation.SuppressLint;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.tabs.TabLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.components.XAxis;
import android.graphics.Color;

public class AnalyticsFragment extends Fragment {
    private View containerOverview, containerProgress, containerStats;
    private DatabaseHelper dbHelper;

    // Overview Stat Views
    private TextView tvLevel, tvRank, tvTodayXp, tvTotalXp, tvStreak, tvQuests, tvBestStreak;
    // Progress Views
    private ProgressBar progressLevel;
    // Stats Views
    private TextView tvTotalReps, tvWeeklyReps, tvMonthlyReps, tvAvgDayReps, tvCalendarMonth;
    private TextView tvTopQuestName, tvTopQuestCount;
    private androidx.recyclerview.widget.RecyclerView rvCalendar;
    private Calendar displayCal;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_analytics, container, false);
        dbHelper = new DatabaseHelper(getContext());

        TabLayout tabLayout = view.findViewById(R.id.analytics_tabs);
        containerOverview = view.findViewById(R.id.layout_container_overview);
        containerProgress = view.findViewById(R.id.layout_container_progress);
        containerStats = view.findViewById(R.id.layout_container_stats);

        // Initialize Overview Views
        tvLevel = view.findViewById(R.id.tv_stat_level);
        tvRank = view.findViewById(R.id.tv_stat_rank);
        tvTodayXp = view.findViewById(R.id.tv_stat_today_xp);
        tvTotalXp = view.findViewById(R.id.tv_stat_total_xp);
        tvStreak = view.findViewById(R.id.tv_stat_streak);
        tvQuests = view.findViewById(R.id.tv_stat_quests);
        tvBestStreak = view.findViewById(R.id.tv_stat_best_streak);

        // Progress
        progressLevel = view.findViewById(R.id.progress_level);

        // Stats
        tvTotalReps = view.findViewById(R.id.tv_total_reps);
        tvWeeklyReps = view.findViewById(R.id.tv_weekly_reps);
        tvMonthlyReps = view.findViewById(R.id.tv_monthly_reps);
        tvAvgDayReps = view.findViewById(R.id.tv_avg_day_reps);

        // Top Quest Views
        tvTopQuestName = view.findViewById(R.id.tv_top_quest_name);
        tvTopQuestCount = view.findViewById(R.id.tv_top_quest_count);

        // Stats Calendar
        tvCalendarMonth = view.findViewById(R.id.tv_stats_calendar_month);
        rvCalendar = view.findViewById(R.id.rv_stats_calendar);
        View btnPrev = view.findViewById(R.id.btn_stats_prev_month);
        View btnNext = view.findViewById(R.id.btn_stats_next_month);

        displayCal = Calendar.getInstance();
        rvCalendar.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(requireContext(), 7));
        rvCalendar.setNestedScrollingEnabled(false);

        btnPrev.setOnClickListener(v -> {
            displayCal.add(Calendar.MONTH, -1);
            updateStatsCalendar();
        });

        btnNext.setOnClickListener(v -> {
            displayCal.add(Calendar.MONTH, 1);
            updateStatsCalendar();
        });

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0: showLayouts(true, false, false); break;
                    case 1: showLayouts(false, true, false); break;
                    case 2: showLayouts(false, false, true); break;
                }
            }
            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}
            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        loadAnalyticsData(view);
        showLayouts(true, false, false);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            loadAnalyticsData(getView());
        }
    }

    @SuppressLint("SetTextI18n")
    private void loadAnalyticsData(View root) {
        if (root == null) return;
        PlayerProfile profile = dbHelper.getPlayerProfile();
        if (profile != null) {
            tvLevel.setText(String.valueOf(profile.level));
            tvRank.setText(profile.rank);
            tvTotalXp.setText(String.format(Locale.getDefault(), "%,d", profile.xp));
            tvStreak.setText(String.valueOf(profile.streak));
            tvBestStreak.setText(profile.maxStreak + " DAYS");
            
            // Calculate XP progress: Level 1 (0-999), Level 2 (1000-1999), etc.
            int nextLevelXp = profile.level * 1000;
            int currentLevelXp = (profile.level - 1) * 1000;
            int progress = ((profile.xp - currentLevelXp) * 100 / (nextLevelXp - currentLevelXp));
            progressLevel.setProgress(Math.max(0, Math.min(100, progress)));
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        
        // Count total completed quests
        Cursor questCursor = db.rawQuery("SELECT COUNT(*) FROM quests WHERE status = 1", null);
        if (questCursor.moveToFirst()) {
            tvQuests.setText(String.valueOf(questCursor.getInt(0)));
        }
        questCursor.close();

        // Load Chart Data
        loadLineCharts(db, profile, root);
        updateStatsCalendar();
        
        // Today's XP
        Cursor xpCursor = db.rawQuery("SELECT SUM(xp_gained) FROM performance_logs WHERE date = date('now', 'localtime')", null);
        if (xpCursor.moveToFirst()) {
            tvTodayXp.setText("+" + xpCursor.getInt(0));
        }
        xpCursor.close();

        // Update Stats section label with current month's success count
        Calendar startOfMonth = (Calendar) displayCal.clone();
        startOfMonth.set(Calendar.DAY_OF_MONTH, 1);
        String startDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", startOfMonth.get(Calendar.YEAR), startOfMonth.get(Calendar.MONTH) + 1, 1);
        String endDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", startOfMonth.get(Calendar.YEAR), startOfMonth.get(Calendar.MONTH) + 1, startOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH));
        
        Cursor successCountCursor = db.rawQuery("SELECT COUNT(*) FROM daily_records WHERE status = 1 AND date BETWEEN ? AND ?", new String[]{startDate, endDate});
        if (successCountCursor.moveToFirst()) {
            int count = successCountCursor.getInt(0);
            TextView tvCompletedLabel = root.findViewById(R.id.tv_stats_completed_count_label);
            if (tvCompletedLabel != null) {
                tvCompletedLabel.setText(getString(R.string.completedCountView) + ": " + count);
            }
        }
        successCountCursor.close();

        // Top Quest This Month
        Cursor topQuestCursor = db.rawQuery(
                "SELECT activity_name, COUNT(*) as cnt FROM performance_logs " +
                        "WHERE date BETWEEN ? AND ? GROUP BY activity_name ORDER BY cnt DESC LIMIT 1",
                new String[]{startDate, endDate});

        if (topQuestCursor.moveToFirst()) {
            String activityName = topQuestCursor.getString(0);
            int count = topQuestCursor.getInt(1);
            if (activityName != null) {
                tvTopQuestName.setText(activityName.toUpperCase());
            } else {
                tvTopQuestName.setText("UNKNOWN");
            }
            tvTopQuestCount.setText(count + " COMPLETED");
        } else {
            tvTopQuestName.setText("---");
            tvTopQuestCount.setText("0 COMPLETED");
        }
        topQuestCursor.close();
    }

    private void loadLineCharts(SQLiteDatabase db, PlayerProfile profile, View root) {
        if (root == null) return;

        // 1. Weekly Activity (Overview) - Sum of reps over last 7 days
        LineChart chartWeekly = root.findViewById(R.id.chart_weekly_activity);
        setupMPChart(chartWeekly, getChartData(db, "SELECT SUM(reps_done), date FROM performance_logs GROUP BY date ORDER BY date DESC LIMIT 7"), "#00D2FF");

        // 2. XP Growth Trend (Progress) - Sum of XP over last 14 days
        LineChart chartXP = root.findViewById(R.id.chart_xp_growth);
        setupMPChart(chartXP, getChartData(db, "SELECT SUM(xp_gained), date FROM performance_logs GROUP BY date ORDER BY date DESC LIMIT 14"), "#A336FF");

        // 3. Daily Reps (Stats) - Last 7 days reps
        LineChart chartDailyReps = root.findViewById(R.id.chart_daily_reps);
        setupMPChart(chartDailyReps, getChartData(db, "SELECT SUM(reps_done), date FROM performance_logs GROUP BY date ORDER BY date DESC LIMIT 7"), "#00FF41");

        // 4. Consistency (Overview) - Number of logs per day (1 or 0 essentially, but sum works if multiple entries)
        LineChart chartConsistency = root.findViewById(R.id.chart_consistency);
        setupMPChart(chartConsistency, getChartData(db, "SELECT COUNT(*), date FROM performance_logs GROUP BY date ORDER BY date DESC LIMIT 30"), "#FF9F0A");

        // Aggregate Stats
        Cursor totalRepsCursor = db.rawQuery("SELECT SUM(reps_done) FROM performance_logs", null);
        if (totalRepsCursor.moveToFirst()) {
            tvTotalReps.setText(String.valueOf(totalRepsCursor.getInt(0)));
        }
        totalRepsCursor.close();

        Cursor weeklyRepsCursor = db.rawQuery("SELECT SUM(reps_done) FROM performance_logs WHERE date >= date('now', '-7 days')", null);
        if (weeklyRepsCursor.moveToFirst()) {
            tvWeeklyReps.setText(String.valueOf(weeklyRepsCursor.getInt(0)));
        }
        weeklyRepsCursor.close();

        Cursor monthlyRepsCursor = db.rawQuery("SELECT SUM(reps_done) FROM performance_logs WHERE date >= date('now', '-30 days')", null);
        if (monthlyRepsCursor.moveToFirst()) {
            tvMonthlyReps.setText(String.valueOf(monthlyRepsCursor.getInt(0)));
        }
        monthlyRepsCursor.close();

        if (profile != null && profile.streak > 0) {
            Cursor avgCursor = db.rawQuery("SELECT SUM(reps_done) FROM performance_logs", null);
            if (avgCursor.moveToFirst()) {
                float avg = (float) avgCursor.getInt(0) / profile.streak;
                tvAvgDayReps.setText(String.format(Locale.getDefault(), "%.1f", avg));
            }
            avgCursor.close();
        } else {
            tvAvgDayReps.setText("0.0");
        }
    }

    private List<Entry> getChartData(SQLiteDatabase db, String query) {
        List<Entry> entries = new ArrayList<>();
        Cursor cursor = db.rawQuery(query, null);
        
        List<Float> values = new ArrayList<>();
        while (cursor.moveToNext()) {
            values.add(cursor.getFloat(0));
        }
        cursor.close();

        // Data is DESC (newest first), reverse it for chronological chart
        int size = values.size();
        for (int i = 0; i < size; i++) {
            entries.add(new Entry(i, values.get(size - 1 - i)));
        }

        if (entries.isEmpty()) entries.add(new Entry(0, 0));
        return entries;
    }

    private void updateStatsCalendar() {
        if (tvCalendarMonth == null || rvCalendar == null) return;

        SimpleDateFormat monthYearSdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        tvCalendarMonth.setText(monthYearSdf.format(displayCal.getTime()).toUpperCase());

        Calendar tempCal = (Calendar) displayCal.clone();
        tempCal.set(Calendar.DAY_OF_MONTH, 1);
        int firstDayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK) - 1; 
        int daysInMonth = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH);

        List<CalendarDay> days = new ArrayList<>();
        for (int i = 0; i < firstDayOfWeek; i++) {
            days.add(null);
        }
        for (int i = 1; i <= daysInMonth; i++) {
            days.add(new CalendarDay(i, tempCal.get(Calendar.MONTH) + 1, tempCal.get(Calendar.YEAR)));
        }

        // Pre-calculate statuses to avoid DB queries during scroll
        java.util.Map<String, Integer> statusMap = new java.util.HashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String start = String.format(Locale.getDefault(), "%04d-%02d-01", tempCal.get(Calendar.YEAR), tempCal.get(Calendar.MONTH) + 1);
        String end = String.format(Locale.getDefault(), "%04d-%02d-%02d", tempCal.get(Calendar.YEAR), tempCal.get(Calendar.MONTH) + 1, daysInMonth);
        Cursor cursor = db.rawQuery("SELECT date, status FROM daily_records WHERE date BETWEEN ? AND ?", new String[]{start, end});
        while (cursor.moveToNext()) {
            statusMap.put(cursor.getString(0), cursor.getInt(1));
        }
        cursor.close();

        rvCalendar.setAdapter(new CalendarAdapter(days, statusMap));
    }

    private static class CalendarDay {
        int day;
        int month;
        int year;

        CalendarDay(int day, int month, int year) {
            this.day = day;
            this.month = month;
            this.year = year;
        }

        String toIsoDate() {
            return String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month, day);
        }
    }

    private static class CalendarAdapter extends androidx.recyclerview.widget.RecyclerView.Adapter<CalendarAdapter.ViewHolder> {
        private final List<CalendarDay> days;
        private final java.util.Map<String, Integer> statusMap;

        CalendarAdapter(List<CalendarDay> days, java.util.Map<String, Integer> statusMap) {
            this.days = days;
            this.statusMap = statusMap;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            CalendarDay day = days.get(position);
            if (day == null) {
                holder.tvDay.setText("");
                holder.tvDay.setBackground(null);
            } else {
                holder.tvDay.setText(String.valueOf(day.day));
                
                Integer status = statusMap.get(day.toIsoDate());
                if (status != null) {
                    if (status == 1) { // Success
                        holder.tvDay.setBackgroundResource(R.drawable.bg_calendar_success);
                        holder.tvDay.setTextColor(Color.BLACK);
                    } else if (status == -1) { // Failed
                        holder.tvDay.setBackgroundResource(R.drawable.bg_calendar_failed);
                        holder.tvDay.setTextColor(Color.WHITE);
                    } else {
                        holder.tvDay.setBackground(null);
                        holder.tvDay.setTextColor(Color.WHITE);
                    }
                } else {
                    holder.tvDay.setBackground(null);
                    holder.tvDay.setTextColor(Color.WHITE);
                }
            }
        }

        @Override
        public int getItemCount() {
            return days.size();
        }

        static class ViewHolder extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            TextView tvDay;

            ViewHolder(View itemView) {
                super(itemView);
                tvDay = itemView.findViewById(R.id.tv_day);
            }
        }
    }

    private void setupMPChart(LineChart chart, List<Entry> entries, String colorStr) {
        if (chart == null) return;
        int color = Color.parseColor(colorStr);
        LineDataSet dataSet = new LineDataSet(entries, "");
        dataSet.setColor(color);
        dataSet.setCircleColor(color);
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawValues(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(color);
        dataSet.setFillAlpha(50);

        LineData lineData = new LineData(dataSet);
        chart.setData(lineData);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.getAxisRight().setEnabled(false);
        chart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        chart.getXAxis().setDrawGridLines(false);
        chart.getXAxis().setTextColor(Color.GRAY);
        chart.getAxisLeft().setTextColor(Color.GRAY);
        chart.getAxisLeft().setDrawGridLines(true);
        chart.getAxisLeft().setGridColor(Color.parseColor("#1F2C42"));
        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.invalidate();
    }

    private void showLayouts(boolean overview, boolean progress, boolean stats) {
        containerOverview.setVisibility(overview ? View.VISIBLE : View.GONE);
        containerProgress.setVisibility(progress ? View.VISIBLE : View.GONE);
        containerStats.setVisibility(stats ? View.VISIBLE : View.GONE);
    }
}
