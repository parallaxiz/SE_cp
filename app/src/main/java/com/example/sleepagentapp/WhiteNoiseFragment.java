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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class WhiteNoiseFragment extends Fragment {

    public static WhiteNoiseFragment instance; // Singleton for agent interaction
    private MediaPlayer mediaPlayer;
    private MediaRecorder mediaRecorder;
    private AudioManager audioManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    // STATE
    private boolean isPlaying = false;
    private boolean isSmartMode = false;
    private final Calendar alarmTime = Calendar.getInstance();
    private boolean isAlarmSet = false;

    // UI Elements
    private Button btnManual, btnSmart;
    private TextView txtDecibel, txtStatus, txtSoundName, txtAlarmTime;
    private CardView soundCapsule;
    private BlobView blobView;
    private BottomNavigationView bottomNav;

    // SOUNDS
    private static class SoundOption {
        String name;
        int resId;
        SoundOption(String name, int resId) { this.name = name; this.resId = resId; }
    }
    private final List<SoundOption> soundList = new ArrayList<>();
    private SoundOption currentSound = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_white_noise, container, false);
        instance = this;

        // Bind UI
        btnManual = view.findViewById(R.id.btn_manual_play);
        btnSmart = view.findViewById(R.id.btn_smart_play);
        txtDecibel = view.findViewById(R.id.txt_db_level);
        txtStatus = view.findViewById(R.id.txt_status);
        txtSoundName = view.findViewById(R.id.text_sound_name);
        soundCapsule = view.findViewById(R.id.sound_capsule);
        blobView = view.findViewById(R.id.windy_globe);
        txtAlarmTime = view.findViewById(R.id.alarm_time_display);
        View alarmContainer = view.findViewById(R.id.alarm_container);

        // Target Bottom Nav specifically from Activity_Main
        if (getActivity() != null) {
            bottomNav = getActivity().findViewById(R.id.bottom_navigation);
        }

        Context context = getContext();
        if (context != null) {
            audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        }

        // Default Alarm (7 AM)
        alarmTime.set(Calendar.HOUR_OF_DAY, 7);
        alarmTime.set(Calendar.MINUTE, 0);

        loadSounds();
        if (!soundList.isEmpty()) {
            currentSound = soundList.get(0);
            if (txtSoundName != null) txtSoundName.setText(currentSound.name);
        }

        // Listeners
        if (soundCapsule != null) {
            soundCapsule.setOnClickListener(v -> showSoundMenu());
        }
        if (alarmContainer != null) {
            alarmContainer.setOnClickListener(v -> showTimePicker());
        }
        if (btnManual != null) {
            btnManual.setOnClickListener(v -> toggleManualPlay());
        }
        if (btnSmart != null) {
            btnSmart.setOnClickListener(v -> toggleSmartPlay());
        }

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
            if (txtStatus != null) txtStatus.setText("Playing Manually");
            updateButtons();
            enterSleepMode();
        }
    }

    private void toggleSmartPlay() {
        if (isPlaying && isSmartMode) {
            stopAll();
        } else {
            stopAll();
            Context context = getContext();
            if (context != null && ActivityCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 101);
            } else {
                startSmartMode();
            }
        }
    }

    public void startSmartMode() {
        isSmartMode = true;
        startPlayback();
        startMicListener();
        updateButtons();
        enterSleepMode();
    }

    public boolean isSmartModeActive() {
        return isSmartMode && isPlaying;
    }

    private void startPlayback() {
        try {
            Context context = getContext();
            if (mediaPlayer == null && context != null && currentSound != null) {
                mediaPlayer = MediaPlayer.create(context, currentSound.resId);
                mediaPlayer.setLooping(true);
            }
            if (mediaPlayer != null) {
                mediaPlayer.start();
                isPlaying = true;
            }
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
            if (txtStatus != null) txtStatus.setText("Ready");
            if (txtDecibel != null) txtDecibel.setText("0 dB");

            if(blobView != null) {
                blobView.animate().scaleX(1.0f).scaleY(1.0f).setDuration(300).start();
            }
            updateButtons();
            exitSleepMode();
        } catch (Exception e) {}
    }

    private void updateButtons() {
        Context context = getContext();
        if (context == null) return;

        if (!isPlaying) {
            if (btnManual != null) {
                btnManual.setText("Play");
                btnManual.setBackgroundColor(ContextCompat.getColor(context, R.color.surface_card));
                btnManual.setTextColor(ContextCompat.getColor(context, R.color.text_high_emphasis));
            }
            if (btnSmart != null) {
                btnSmart.setText("Smart \uD83D\uDEE1\uFE0F");
                btnSmart.setBackgroundColor(ContextCompat.getColor(context, R.color.primary_purple));
                btnSmart.setTextColor(ContextCompat.getColor(context, R.color.white));
            }
        } else {
            if (isSmartMode) {
                if (btnSmart != null) {
                    btnSmart.setText("STOP");
                    btnSmart.setBackgroundColor(ContextCompat.getColor(context, R.color.error_red));
                    btnSmart.setTextColor(ContextCompat.getColor(context, R.color.white));
                }
            } else {
                if (btnManual != null) {
                    btnManual.setText("STOP");
                    btnManual.setBackgroundColor(ContextCompat.getColor(context, R.color.error_red));
                    btnManual.setTextColor(ContextCompat.getColor(context, R.color.white));
                }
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
        Context context = getContext();
        if (mediaRecorder == null && context != null) {
            try {
                File tempFile = File.createTempFile("noise_tmp", ".3gp", context.getCacheDir());
                mediaRecorder = new MediaRecorder();
                // VOICE_COMMUNICATION enables Echo Cancellation
                mediaRecorder.setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION);
                mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
                mediaRecorder.setOutputFile(tempFile.getAbsolutePath());
                mediaRecorder.prepare();
                mediaRecorder.start();
            } catch (Exception e) {
                if (txtStatus != null) txtStatus.setText("Mic unavailable");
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

    private final Runnable smartLoop = new Runnable() {
        @Override
        public void run() {
            if (!isPlaying || !isSmartMode) return;

            // Alarm Check
            if (isAlarmSet && Calendar.getInstance().after(alarmTime)) {
                stopAll();
                Context context = getContext();
                if (context != null) {
                    Toast.makeText(context, "\u23F0 Waking up...", Toast.LENGTH_LONG).show();
                }
                isAlarmSet = false;
                return;
            }

            // Adaptive Logic (Gradual Fade)
            if (mediaRecorder != null && audioManager != null) {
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

                        if (txtDecibel != null) txtDecibel.setText(String.format(Locale.getDefault(), "%.0f dB", db));
                        if (txtStatus != null) txtStatus.setText(db > 60 ? "\uD83D\uDEE1\uFE0F Blocking" : "\uD83C\uDF19 Masking");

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
        Context context = getContext();
        if (context == null) return;
        PopupMenu popup = new PopupMenu(context, soundCapsule);
        for (int i = 0; i < soundList.size(); i++) popup.getMenu().add(0, i, i, soundList.get(i).name);
        popup.setOnMenuItemClickListener(item -> {
            currentSound = soundList.get(item.getItemId());
            if (txtSoundName != null) txtSoundName.setText(currentSound.name);
            if (isPlaying) { stopAll(); if(isSmartMode) startSmartMode(); else toggleManualPlay(); }
            return true;
        });
        popup.show();
    }

    private void showTimePicker() {
        Context context = getContext();
        if (context == null) return;
        Calendar now = Calendar.getInstance();
        new TimePickerDialog(context, (view, h, m) -> {
            alarmTime.set(Calendar.HOUR_OF_DAY, h);
            alarmTime.set(Calendar.MINUTE, m);
            if (alarmTime.before(now)) alarmTime.add(Calendar.DAY_OF_YEAR, 1);
            String amPm = (h >= 12) ? "PM" : "AM";
            int h12 = (h > 12) ? h - 12 : (h == 0 ? 12 : h);
            if (txtAlarmTime != null) {
                txtAlarmTime.setText(String.format(Locale.getDefault(), "%02d:%02d %s", h12, m, amPm));
            }
            isAlarmSet = true;
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        instance = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopAll();
    }
}
