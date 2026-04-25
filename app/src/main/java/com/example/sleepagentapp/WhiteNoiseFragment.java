package com.example.sleepagentapp;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class WhiteNoiseFragment extends Fragment {

    private MediaPlayer mediaPlayer;
    private MediaRecorder mediaRecorder;
    private AudioManager audioManager;
    private Handler handler = new Handler(Looper.getMainLooper());

    // STATE
    private boolean isPlaying = false;
    private boolean isSmartMode = false;
    private Calendar alarmTime = Calendar.getInstance();
    private boolean isAlarmSet = false;

    // UI Elements
    private Button btnManual, btnSmart;
    private TextView txtDecibel, txtStatus, txtSoundName, txtAlarmTime;
    private CardView soundCapsule;
    private View alarmContainer;
    private BlobView blobView;
    private BottomNavigationView bottomNav;

    // SOUNDS
    private static class SoundOption {
        String name;
        int resId;
        SoundOption(String name, int resId) { this.name = name; this.resId = resId; }
    }
    private List<SoundOption> soundList = new ArrayList<>();
    private SoundOption currentSound = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_white_noise, container, false);

        // Bind UI
        btnManual = view.findViewById(R.id.btn_manual_play);
        btnSmart = view.findViewById(R.id.btn_smart_play);
        txtDecibel = view.findViewById(R.id.txt_db_level);
        txtStatus = view.findViewById(R.id.txt_status);
        txtSoundName = view.findViewById(R.id.text_sound_name);
        soundCapsule = view.findViewById(R.id.sound_capsule);
        blobView = view.findViewById(R.id.windy_globe);
        txtAlarmTime = view.findViewById(R.id.alarm_time_display);
        alarmContainer = view.findViewById(R.id.alarm_container);

        // Target Bottom Nav specifically from Activity_Main
        if (getActivity() != null) {
            bottomNav = getActivity().findViewById(R.id.bottom_navigation);
        }

        audioManager = (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);

        // Default Alarm (7 AM)
        alarmTime.set(Calendar.HOUR_OF_DAY, 7);
        alarmTime.set(Calendar.MINUTE, 0);

        loadSounds();
        if (!soundList.isEmpty()) {
            currentSound = soundList.get(0);
            txtSoundName.setText(currentSound.name);
        }

        // Listeners
        soundCapsule.setOnClickListener(v -> showSoundMenu());
        alarmContainer.setOnClickListener(v -> showTimePicker());
        btnManual.setOnClickListener(v -> toggleManualPlay());
        btnSmart.setOnClickListener(v -> toggleSmartPlay());

        return view;
    }

    // --- IMMERSIVE MODE: Covers the whole screen & prevents sleep ---
    private void enterSleepMode() {
        if (getActivity() != null) {
            // Hide Bottom Navigation
            if (bottomNav != null) bottomNav.setVisibility(View.GONE);

            // Hide Activity Main Headers
            View header = getActivity().findViewById(R.id.global_header);
            View topBar = getActivity().findViewById(R.id.app_top_bar);
            if (header != null) header.setVisibility(View.GONE);
            if (topBar != null) topBar.setVisibility(View.GONE);

            // Fullscreen + Keep Screen Awake
            getActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            getActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void exitSleepMode() {
        if (getActivity() != null) {
            if (bottomNav != null) bottomNav.setVisibility(View.VISIBLE);

            View header = getActivity().findViewById(R.id.global_header);
            View topBar = getActivity().findViewById(R.id.app_top_bar);
            if (header != null) header.setVisibility(View.VISIBLE);
            if (topBar != null) topBar.setVisibility(View.VISIBLE);

            getActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            getActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    // --- PLAYBACK ---
    private void toggleManualPlay() {
        if (isPlaying && !isSmartMode) {
            stopAll();
        } else {
            stopAll();
            isSmartMode = false;
            startPlayback();
            txtStatus.setText("Playing Manually");
            updateButtons();
            enterSleepMode();
        }
    }

    private void toggleSmartPlay() {
        if (isPlaying && isSmartMode) {
            stopAll();
        } else {
            stopAll();
            if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 101);
            } else {
                startSmartMode();
            }
        }
    }

    private void startSmartMode() {
        isSmartMode = true;
        startPlayback();
        startMicListener();
        updateButtons();
        enterSleepMode();
    }

    private void startPlayback() {
        try {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer.create(getContext(), currentSound.resId);
                mediaPlayer.setLooping(true);
            }
            mediaPlayer.start();
            isPlaying = true;
        } catch (Exception e) {}
    }

    private void stopAll() {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.pause();
                mediaPlayer.release();
                mediaPlayer = null;
            }
            stopMicListener();
            isPlaying = false;
            isSmartMode = false;
            txtStatus.setText("Ready");
            txtDecibel.setText("0 dB");

            if(blobView != null) {
                blobView.animate().scaleX(1.0f).scaleY(1.0f).setDuration(300).start();
            }
            updateButtons();
            exitSleepMode();
        } catch (Exception e) {}
    }

    private void updateButtons() {
        if (!isPlaying) {
            btnManual.setText("Play");
            btnManual.setBackgroundColor(0xFFEEEEEE);
            btnSmart.setText("Smart 🛡️");
            btnSmart.setBackgroundColor(0xFF6200EE);
        } else {
            if (isSmartMode) {
                btnSmart.setText("STOP");
                btnSmart.setBackgroundColor(0xFFFF5252);
            } else {
                btnManual.setText("STOP");
                btnManual.setBackgroundColor(0xFFFF5252);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == 101 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startSmartMode();
        }
    }

    private void startMicListener() {
        if (mediaRecorder == null) {
            try {
                File tempFile = File.createTempFile("noise_tmp", ".3gp", getContext().getCacheDir());
                mediaRecorder = new MediaRecorder();
                // VOICE_COMMUNICATION enables Echo Cancellation
                mediaRecorder.setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION);
                mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
                mediaRecorder.setOutputFile(tempFile.getAbsolutePath());
                mediaRecorder.prepare();
                mediaRecorder.start();
            } catch (Exception e) {
                txtStatus.setText("Mic unavailable");
            }
        }
        handler.post(smartLoop);
    }

    private void stopMicListener() {
        handler.removeCallbacks(smartLoop);
        if (mediaRecorder != null) {
            try { mediaRecorder.stop(); mediaRecorder.release(); } catch (Exception e) {}
            mediaRecorder = null;
        }
    }

    private Runnable smartLoop = new Runnable() {
        @Override
        public void run() {
            if (!isPlaying || !isSmartMode) return;

            // Alarm Check
            if (isAlarmSet && Calendar.getInstance().after(alarmTime)) {
                stopAll();
                Toast.makeText(getContext(), "⏰ Waking up...", Toast.LENGTH_LONG).show();
                isAlarmSet = false;
                return;
            }

            // Adaptive Logic (Gradual Fade)
            if (mediaRecorder != null) {
                try {
                    double amplitude = mediaRecorder.getMaxAmplitude();
                    if (amplitude > 0) {
                        double db = 20 * Math.log10(amplitude);
                        int currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
                        int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);

                        int target;
                        if (db < 45) target = (int)(max * 0.3);
                        else if (db < 65) target = (int)(max * 0.6);
                        else target = max;

                        // Gradual transition
                        if (currentVol < target) audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, currentVol + 1, 0);
                        else if (currentVol > target) audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, currentVol - 1, 0);

                        txtDecibel.setText(String.format("%.0f dB", db));
                        txtStatus.setText(db > 60 ? "🛡️ Blocking" : "🌙 Masking");

                        if(blobView != null) {
                            float scale = 1.0f + (float)(db / 150.0);
                            blobView.animate().scaleX(scale).scaleY(scale).setDuration(150).start();
                        }
                    }
                } catch (Exception e) {}
            }
            handler.postDelayed(this, 500);
        }
    };

    private void loadSounds() {
        soundList.clear();
        soundList.add(new SoundOption("Ocean Waves", R.raw.ocean));
        soundList.add(new SoundOption("Heavy Rain", R.raw.rain));
        soundList.add(new SoundOption("Forest Stream", R.raw.stream));
        soundList.add(new SoundOption("Waterfall", R.raw.waterfall));
    }

    private void showSoundMenu() {
        PopupMenu popup = new PopupMenu(getContext(), soundCapsule);
        for (int i = 0; i < soundList.size(); i++) popup.getMenu().add(0, i, i, soundList.get(i).name);
        popup.setOnMenuItemClickListener(item -> {
            currentSound = soundList.get(item.getItemId());
            txtSoundName.setText(currentSound.name);
            if (isPlaying) { stopAll(); if(isSmartMode) startSmartMode(); else toggleManualPlay(); }
            return true;
        });
        popup.show();
    }

    private void showTimePicker() {
        Calendar now = Calendar.getInstance();
        new TimePickerDialog(getContext(), (view, h, m) -> {
            alarmTime.set(Calendar.HOUR_OF_DAY, h);
            alarmTime.set(Calendar.MINUTE, m);
            if (alarmTime.before(now)) alarmTime.add(Calendar.DAY_OF_YEAR, 1);
            String amPm = (h >= 12) ? "PM" : "AM";
            int h12 = (h > 12) ? h - 12 : (h == 0 ? 12 : h);
            txtAlarmTime.setText(String.format(Locale.getDefault(), "%02d:%02d %s", h12, m, amPm));
            isAlarmSet = true;
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopAll();
    }
}