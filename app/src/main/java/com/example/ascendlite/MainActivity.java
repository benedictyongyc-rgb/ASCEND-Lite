package com.example.ascendlite;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Objects;

public class MainActivity extends AppCompatActivity {
    private RelativeLayout topUserBar;
    private DatabaseHelper dbHelper;
    private TextView topUsername, topRankLevel, topStreakText;

    public MediaPlayer lobbyMusic;
    private SoundPool soundPool;
    private int soundConfirmTap, soundLevelUp;
    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);
        topUserBar = findViewById(R.id.topUserBar);
        topUsername = findViewById(R.id.topUsername);
        topRankLevel = findViewById(R.id.topRankLevel);
        topStreakText = findViewById(R.id.topStreakText);

        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        initAudio();

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();

            if (id == R.id.nav_home) {
                selectedFragment = new HomeFragment();
                topUserBar.setVisibility(View.GONE);
            } else if (id == R.id.nav_quests) {
                selectedFragment = new QuestFragment();
                topUserBar.setVisibility(View.VISIBLE);
                refreshTopBarData();
            } else if (id == R.id.nav_analytics) {
                selectedFragment = new AnalyticsFragment();
                topUserBar.setVisibility(View.VISIBLE);
                refreshTopBarData();
            } else if (id == R.id.nav_glossary) {
                selectedFragment = new GlossaryFragment();
                topUserBar.setVisibility(View.VISIBLE);
                refreshTopBarData();
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
            }
            return true;
        });

        // Initialize App State
        checkOnboardingStatus();
        requestNotificationPermission();
        AlarmHelper.scheduleRefreshAlarm(this);

        // Default View Context Initialization
        bottomNav.setSelectedItemId(R.id.nav_home);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    private void initAudio() {
        PlayerProfile profile = dbHelper.getPlayerProfile();
        float vol = 0.5f;
        if (profile != null) {
            vol = profile.musicVolume / 100f;
        }

        // Background Music
        lobbyMusic = MediaPlayer.create(this, R.raw.lobby_smooth_music);
        if (lobbyMusic != null) {
            lobbyMusic.setLooping(true);
            lobbyMusic.setVolume(vol, vol);
        }

        // Sound Effects
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(5)
                .setAudioAttributes(audioAttributes)
                .build();
        soundConfirmTap = soundPool.load(this, R.raw.confirm_tap, 1);
        soundLevelUp = soundPool.load(this, R.raw.level_up, 1);
    }

    public void updateLobbyVolume() {
        PlayerProfile profile = dbHelper.getPlayerProfile();
        if (profile != null && lobbyMusic != null) {
            float vol = profile.musicVolume / 100f;
            lobbyMusic.setVolume(vol, vol);
        }
    }

    public void playSoundEffect(int soundId) {
        if (soundPool != null) {
            soundPool.play(soundId, 1, 1, 0, 0, 1);
        }
    }

    public void playConfirmSound() {
        playSoundEffect(soundConfirmTap);
    }

    public void playLevelUpSound() {
        playSoundEffect(soundLevelUp);
    }

    public void triggerVibration() {
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(50);
            }
        }
    }

    public void applyStandardFeedback() {
        playConfirmSound();
        triggerVibration();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lobbyMusic != null && !lobbyMusic.isPlaying()) {
            lobbyMusic.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (lobbyMusic != null && lobbyMusic.isPlaying()) {
            lobbyMusic.pause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (lobbyMusic != null) {
            lobbyMusic.release();
            lobbyMusic = null;
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
    }

    @SuppressLint("SetTextI18n")
    public void refreshTopBarData() {
        PlayerProfile profile = dbHelper.getPlayerProfile();
        if (profile != null) {
            topUsername.setText(profile.name);
            topRankLevel.setText(profile.rank + "-Rank | LV. " + profile.level);
            topStreakText.setText("🔥 " + profile.streak + " Days");

            ImageView ivTopProfile = findViewById(R.id.iv_top_profile);
            if (ivTopProfile != null && profile.profileImage != null) {
                Glide.with(this).load(android.net.Uri.parse(profile.profileImage)).circleCrop().into(ivTopProfile);
            } else if (ivTopProfile != null) {
                ivTopProfile.setImageResource(R.drawable.rounded_account_circle_default_profile);
            }
        }
    }

    private void checkOnboardingStatus() {
        SharedPreferences prefs = getSharedPreferences("AscendPrefs", MODE_PRIVATE);
        boolean isRegistered = prefs.getBoolean("is_player_registered", false);
        if (!isRegistered) {
            showSystemInvitationDialog();
        }
    }

    @SuppressLint("SetTextI18n")
    private void showSystemInvitationDialog() {
        Dialog inviteDialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        inviteDialog.setContentView(R.layout.dialog_system_onboarding);
        Objects.requireNonNull(inviteDialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);
        inviteDialog.setCancelable(false);

        TextView tvMessage = inviteDialog.findViewById(R.id.tv_onboarding_message);
        if (tvMessage != null) {
            tvMessage.setText("You have acquired the qualifications to be a Player. Will you accept?");
        }

        Button btnAccept = inviteDialog.findViewById(R.id.btn_accept_system);
        Button btnDecline = inviteDialog.findViewById(R.id.btn_decline_system);

        btnAccept.setOnClickListener(v -> {
            applyStandardFeedback();
            inviteDialog.dismiss();
            showNameRegistrationDialog();
        });

        btnDecline.setOnClickListener(v -> {
            applyStandardFeedback();
            finishAffinity();
        });
        inviteDialog.show();
    }

    private void showNameRegistrationDialog() {
        Dialog nameDialog = new Dialog(this);
        nameDialog.setContentView(R.layout.dialog_name_registration);
        Objects.requireNonNull(nameDialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);
        nameDialog.setCancelable(false);

        EditText etName = nameDialog.findViewById(R.id.et_player_name);
        Button btnConfirmName = nameDialog.findViewById(R.id.btn_confirm_name);

        btnConfirmName.setOnClickListener(v -> {
            applyStandardFeedback();
            String enteredName = etName.getText().toString().trim();
            if (!enteredName.isEmpty()) {
                SQLiteDatabase db = dbHelper.getWritableDatabase();
                ContentValues cv = new ContentValues();
                cv.put("name", enteredName);
                db.update("player", cv, "id=1", null);

                getSharedPreferences("AscendPrefs", MODE_PRIVATE).edit()
                        .putBoolean("is_player_registered", true).apply();
                nameDialog.dismiss();
                refreshTopBarData();
            }
        });
        nameDialog.show();
    }
}