package screen;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.media.audiofx.AcousticEchoCanceler;
import android.media.audiofx.AutomaticGainControl;
import android.media.audiofx.NoiseSuppressor;
import android.os.Build;
import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

/**
 * Launches the Android application for Army 2.
 */
public class AndroidLauncher extends AndroidApplication {
    private static volatile AndroidLauncher instance;
    private static final int REQ_RECORD_AUDIO = 9001;
    private static final Object VOICE_MODE_LOCK = new Object();
    private static int activeVoiceUsers = 0;
    private static int savedAudioMode = AudioManager.MODE_NORMAL;
    private static boolean savedSpeakerphone = false;

    private static final class VoiceAecRecorder {
        AudioRecord record;
        AcousticEchoCanceler aec;
        NoiseSuppressor ns;
        AutomaticGainControl agc;
        boolean hardwareAecEnabled;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instance = this;
        AndroidApplicationConfiguration configuration = new AndroidApplicationConfiguration();
        configuration.useImmersiveMode = true;
        configuration.useWakelock = true;
        initialize(ScreenManager.instance.gameScreen, configuration);
    }

    /** Kiem tra va xin quyen Micro tren Android 6+ khi nguoi choi bam nut ghi am. */
    public static boolean ensureRecordAudioPermission() {
        AndroidLauncher act = instance;
        if (act == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true;
        }
        if (act.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            return true;
        }
        act.runOnUiThread(() -> act.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO));
        return false;
    }

    @SuppressWarnings("deprecation")
    private static void acquireVoiceCommMode() {
        AndroidLauncher act = instance;
        if (act == null) {
            return;
        }
        synchronized (VOICE_MODE_LOCK) {
            if (activeVoiceUsers == 0) {
                try {
                    AudioManager am = (AudioManager) act.getSystemService(Context.AUDIO_SERVICE);
                    if (am != null) {
                        savedAudioMode = am.getMode();
                        savedSpeakerphone = am.isSpeakerphoneOn();
                        am.setMode(AudioManager.MODE_IN_COMMUNICATION);
                        boolean headset = am.isWiredHeadsetOn() || am.isBluetoothA2dpOn() || am.isBluetoothScoOn();
                        am.setSpeakerphoneOn(!headset);
                    }
                } catch (Throwable ignored) {
                }
            }
            activeVoiceUsers++;
        }
    }

    @SuppressWarnings("deprecation")
    private static void releaseVoiceCommMode() {
        AndroidLauncher act = instance;
        if (act == null) {
            return;
        }
        synchronized (VOICE_MODE_LOCK) {
            if (activeVoiceUsers > 0) {
                activeVoiceUsers--;
            }
            if (activeVoiceUsers == 0) {
                try {
                    AudioManager am = (AudioManager) act.getSystemService(Context.AUDIO_SERVICE);
                    if (am != null) {
                        am.setSpeakerphoneOn(savedSpeakerphone);
                        am.setMode(savedAudioMode);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** Mo AudioRecord che do VOICE_COMMUNICATION + bat loc vong phan cung (AEC / NS / AGC). */
    public static Object openVoiceRecorder(int sampleRate, int frameSamples) {
        if (!ensureRecordAudioPermission()) {
            return null;
        }
        boolean acquiredMode = false;
        AudioRecord rec = null;
        AcousticEchoCanceler aec = null;
        NoiseSuppressor ns = null;
        AutomaticGainControl agc = null;
        try {
            acquireVoiceCommMode();
            acquiredMode = true;

            int minBuf = AudioRecord.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
            );
            int bufSize = Math.max(minBuf, frameSamples * 4);
            rec = new AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufSize
            );
            if (rec.getState() != AudioRecord.STATE_INITIALIZED) {
                rec.release();
                releaseVoiceCommMode();
                return null;
            }

            boolean hwAec = false;
            int sessionId = rec.getAudioSessionId();
            try {
                if (AcousticEchoCanceler.isAvailable()) {
                    aec = AcousticEchoCanceler.create(sessionId);
                    if (aec != null) {
                        aec.setEnabled(true);
                        hwAec = aec.getEnabled();
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                if (NoiseSuppressor.isAvailable()) {
                    ns = NoiseSuppressor.create(sessionId);
                    if (ns != null) {
                        ns.setEnabled(true);
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                if (AutomaticGainControl.isAvailable()) {
                    agc = AutomaticGainControl.create(sessionId);
                    if (agc != null) {
                        agc.setEnabled(true);
                    }
                }
            } catch (Throwable ignored) {
            }

            rec.startRecording();
            VoiceAecRecorder holder = new VoiceAecRecorder();
            holder.record = rec;
            holder.aec = aec;
            holder.ns = ns;
            holder.agc = agc;
            holder.hardwareAecEnabled = hwAec;
            return holder;
        } catch (Throwable t) {
            if (aec != null) {
                try { aec.release(); } catch (Throwable ignored) {}
            }
            if (ns != null) {
                try { ns.release(); } catch (Throwable ignored) {}
            }
            if (agc != null) {
                try { agc.release(); } catch (Throwable ignored) {}
            }
            if (rec != null) {
                try { rec.release(); } catch (Throwable ignored) {}
            }
            if (acquiredMode) {
                releaseVoiceCommMode();
            }
            return null;
        }
    }

    public static boolean hasHardwareAec(Object handle) {
        return (handle instanceof VoiceAecRecorder) && ((VoiceAecRecorder) handle).hardwareAecEnabled;
    }

    public static int readVoiceRecorder(Object handle, short[] dst, int offset, int count) {
        if (!(handle instanceof VoiceAecRecorder) || dst == null || count <= 0) {
            return -1;
        }
        AudioRecord rec = ((VoiceAecRecorder) handle).record;
        if (rec == null) {
            return -1;
        }
        int total = 0;
        while (total < count) {
            int n = rec.read(dst, offset + total, count - total);
            if (n <= 0) {
                break;
            }
            total += n;
        }
        return total;
    }

    public static void closeVoiceRecorder(Object handle) {
        if (!(handle instanceof VoiceAecRecorder)) {
            return;
        }
        VoiceAecRecorder h = (VoiceAecRecorder) handle;
        if (h.aec != null) {
            try { h.aec.release(); } catch (Throwable ignored) {}
            h.aec = null;
        }
        if (h.ns != null) {
            try { h.ns.release(); } catch (Throwable ignored) {}
            h.ns = null;
        }
        if (h.agc != null) {
            try { h.agc.release(); } catch (Throwable ignored) {}
            h.agc = null;
        }
        if (h.record != null) {
            try { h.record.stop(); } catch (Throwable ignored) {}
            try { h.record.release(); } catch (Throwable ignored) {}
            h.record = null;
        }
        releaseVoiceCommMode();
    }

    /** Mo AudioTrack kenh VOICE_COMMUNICATION de phoi hop chuan voi bo loc vong phan cung (AEC). */
    public static Object openVoicePlayer(int sampleRate, int frameSamples) {
        boolean acquiredMode = false;
        AudioTrack track = null;
        try {
            acquireVoiceCommMode();
            acquiredMode = true;

            int minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
            );
            int bufSize = Math.max(minBuf, frameSamples * 4);
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build();
            AudioFormat fmt = new AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build();
            track = new AudioTrack(
                    attrs,
                    fmt,
                    bufSize,
                    AudioTrack.MODE_STREAM,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
            );
            if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                track.release();
                releaseVoiceCommMode();
                return null;
            }
            track.play();
            return track;
        } catch (Throwable t) {
            if (track != null) {
                try { track.release(); } catch (Throwable ignored) {}
            }
            if (acquiredMode) {
                releaseVoiceCommMode();
            }
            return null;
        }
    }

    public static void writeVoicePlayer(Object handle, short[] pcm, int offset, int count) {
        if (handle instanceof AudioTrack && pcm != null && count > 0) {
            try {
                ((AudioTrack) handle).write(pcm, offset, count);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void closeVoicePlayer(Object handle) {
        if (!(handle instanceof AudioTrack)) {
            return;
        }
        AudioTrack track = (AudioTrack) handle;
        try { track.stop(); } catch (Throwable ignored) {}
        try { track.release(); } catch (Throwable ignored) {}
        releaseVoiceCommMode();
    }
}
