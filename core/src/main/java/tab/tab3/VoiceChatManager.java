package tab.tab3;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import javax.microedition.media.Control;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.media.control.VolumeControl;

/**
 * Quan ly ghi am, nen/giai nen IMA-ADPCM 8kHz mono va phat tin nhan thoai da nen tang:
 * - LibGDX (PC / Android / iOS): ghi am qua Gdx.audio.newAudioRecorder (hoac fallback JavaSound).
 * - J2ME (J2ME Loader Android / KEmulator / Nokia): ghi am qua MMAPI capture://audio + RecordControl.
 * - AngelChipEmulator (PC): fallback ghi am qua javax.sound.sampled.TargetDataLine neu JVM cho phep.
 * - Phat lai tren MOI nen tang: giai nen IMA-ADPCM -> WAV 8kHz 16-bit mono -> Manager.createPlayer("audio/x-wav").
 */
public final class VoiceChatManager {
    public static final int SAMPLE_RATE = 8000;
    public static final int MAX_DURATION_SEC = 12;
    public static final int MAX_RECORD_MS = MAX_DURATION_SEC * 1000;
    private static final int MAX_SAMPLES = SAMPLE_RATE * MAX_DURATION_SEC;

    private static final int[] IMA_INDEX_TABLE = new int[]{
        -1, -1, -1, -1, 2, 4, 6, 8,
        -1, -1, -1, -1, 2, 4, 6, 8
    };

    private static final int[] IMA_STEP_TABLE = new int[]{
        7, 8, 9, 10, 11, 12, 13, 14, 16, 17,
        19, 21, 23, 25, 28, 31, 34, 37, 41, 45,
        50, 55, 60, 66, 73, 80, 88, 97, 107, 118,
        130, 143, 157, 173, 190, 209, 230, 253, 279, 307,
        337, 371, 408, 449, 494, 544, 598, 658, 724, 796,
        876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
        2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358,
        5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
        15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767
    };

    public interface RecordCallback {
        void onVoiceRecorded(byte[] encodedData, int durationSec);
        void onVoiceRecordError(String message);
    }

    private static final Object REC_LOCK = new Object();
    private static volatile boolean recording = false;
    private static volatile boolean cancelRequested = false;
    private static volatile long recordStartMs = 0L;
    private static volatile int recordLevel = 0;
    private static Thread recordThread = null;

    private static final Object PLAY_LOCK = new Object();
    private static Player activePlayer = null;
    private static volatile int playingVoiceId = -1;
    private static volatile long playEndMs = 0L;

    private VoiceChatManager() {
    }

    // ------------------------------------------------------------------
    // Trang thai ghi am & phat lai
    // ------------------------------------------------------------------

    public static boolean isRecording() {
        return recording;
    }

    public static int getRecordingElapsedSec() {
        if (!recording || recordStartMs <= 0L) {
            return 0;
        }
        long ms = System.currentTimeMillis() - recordStartMs;
        if (ms < 0L) ms = 0L;
        int sec = (int) (ms / 1000L);
        return sec > MAX_DURATION_SEC ? MAX_DURATION_SEC : sec;
    }

    public static int getRecordingLevel() {
        return recording ? recordLevel : 0;
    }

    public static int getPlayingVoiceId() {
        return playingVoiceId;
    }

    public static boolean isPlaying(int voiceId) {
        return playingVoiceId > 0 && playingVoiceId == voiceId;
    }

    public static void tick() {
        if (playingVoiceId > 0 && playEndMs > 0L && System.currentTimeMillis() >= playEndMs) {
            stopPlayback();
        }
    }

    public static void resetSession() {
        cancelRecording();
        stopPlayback();
    }

    // ------------------------------------------------------------------
    // Ghi am (da nen tang: LibGDX -> JavaSound PC -> J2ME MMAPI)
    // ------------------------------------------------------------------

    public static boolean startRecording(final RecordCallback callback) {
        synchronized (REC_LOCK) {
            if (recording) {
                return false;
            }
            stopPlayback();
            recording = true;
            cancelRequested = false;
            recordStartMs = System.currentTimeMillis();
            recordLevel = 0;

            recordThread = new Thread(new Runnable() {
                public void run() {
                    runRecordingLoop(callback);
                }
            });
            recordThread.start();
            return true;
        }
    }

    public static void stopRecordingAndSend() {
        cancelRequested = false;
        recording = false;
    }

    public static void cancelRecording() {
        cancelRequested = true;
        recording = false;
    }

    private static void runRecordingLoop(RecordCallback callback) {
        try {
            // 0. Kiem tra quyen Micro tren Android 6+ (neu dang chay ban APK)
            if (!checkAndroidMicPermission()) {
                if (callback != null) {
                    callback.onVoiceRecordError("Vui l\u00f2ng c\u1ea5p quy\u1ec1n Micro r\u1ed3i b\u1ea5m ghi \u00e2m l\u1ea1i.");
                }
                return;
            }

            // 1. Thu LibGDX AudioRecorder (PC LWJGL / Android / iOS)
            byte[] encoded = tryRecordLibGdx();
            if (encoded != null) {
                finishRecordResult(encoded, callback);
                return;
            }
            if (cancelRequested) {
                return;
            }

            // 2. Thu JavaSound TargetDataLine qua Reflection (PC Desktop / AngelChipEmulator / KEmulator)
            encoded = tryRecordJavaSound();
            if (encoded != null) {
                finishRecordResult(encoded, callback);
                return;
            }
            if (cancelRequested) {
                return;
            }

            // 3. Thu chuan J2ME MMAPI capture://audio + RecordControl (J2ME Loader / may Java that)
            encoded = tryRecordMmapi();
            if (encoded != null) {
                finishRecordResult(encoded, callback);
                return;
            }
            if (cancelRequested) {
                return;
            }

            if (callback != null) {
                callback.onVoiceRecordError("Thi\u1ebft b\u1ecb/gi\u1ea3 l\u1eadp n\u00e0y kh\u00f4ng h\u1ed7 tr\u1ee3 ghi \u00e2m mic (v\u1eabn nghe voice b\u00ecnh th\u01b0\u1eddng).");
            }
        } catch (Throwable t) {
            if (!cancelRequested && callback != null) {
                callback.onVoiceRecordError("Kh\u00f4ng th\u1ec3 m\u1edf micro: " + t.getMessage());
            }
        } finally {
            recording = false;
            recordLevel = 0;
        }
    }

    private static void finishRecordResult(byte[] encoded, RecordCallback callback) {
        if (cancelRequested) {
            return;
        }
        long elapsedMs = System.currentTimeMillis() - recordStartMs;
        int sec = (int) ((elapsedMs + 500L) / 1000L);
        if (sec < 1) sec = 1;
        if (sec > MAX_DURATION_SEC) sec = MAX_DURATION_SEC;
        if (encoded.length < 12) {
            if (callback != null) {
                callback.onVoiceRecordError("\u0110o\u1ea1n tho\u1ea1i qu\u00e1 ng\u1eafn, h\u00e3y n\u00f3i l\u00e2u h\u01a1n 1 gi\u00e2y.");
            }
            return;
        }
        if (callback != null) {
            callback.onVoiceRecorded(encoded, sec);
        }
    }

    private static boolean checkAndroidMicPermission() {
        try {
            Class launcherCls = Class.forName("screen.AndroidLauncher");
            Method m = launcherCls.getMethod("ensureRecordAudioPermission", new Class[0]);
            Object res = m.invoke(null, new Object[0]);
            if (res instanceof Boolean) {
                return ((Boolean) res).booleanValue();
            }
        } catch (Throwable ignored) {
            // Khong phai ban Android
        }
        return true;
    }

    private static byte[] tryRecordLibGdx() {
        Object recorder = null;
        Method disposeMethod = null;
        try {
            Class gdxCls = Class.forName("com.badlogic.gdx.Gdx");
            Field audioField = gdxCls.getField("audio");
            Object audio = audioField.get(null);
            if (audio == null) {
                return null;
            }
            Method newRec = audio.getClass().getMethod("newAudioRecorder", new Class[]{Integer.TYPE, Boolean.TYPE});
            recorder = newRec.invoke(audio, new Object[]{Integer.valueOf(SAMPLE_RATE), Boolean.TRUE});
            if (recorder == null) {
                return null;
            }
            Method readMethod = recorder.getClass().getMethod("read", new Class[]{short[].class, Integer.TYPE, Integer.TYPE});
            disposeMethod = recorder.getClass().getMethod("dispose", new Class[0]);

            short[] all = new short[MAX_SAMPLES];
            short[] chunk = new short[400]; // 50ms
            int total = 0;
            recordStartMs = System.currentTimeMillis();

            while (recording && !cancelRequested && total < MAX_SAMPLES) {
                int toRead = Math.min(chunk.length, MAX_SAMPLES - total);
                readMethod.invoke(recorder, new Object[]{chunk, Integer.valueOf(0), Integer.valueOf(toRead)});
                System.arraycopy(chunk, 0, all, total, toRead);
                total += toRead;
                recordLevel = computeLevel(chunk, toRead);
                if (System.currentTimeMillis() - recordStartMs >= MAX_RECORD_MS) {
                    break;
                }
            }
            if (cancelRequested || total < SAMPLE_RATE / 4) {
                return cancelRequested ? null : new byte[0];
            }
            return encodePcm16ToAdpcm(all, total, SAMPLE_RATE);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (recorder != null && disposeMethod != null) {
                try {
                    disposeMethod.invoke(recorder, new Object[0]);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static byte[] tryRecordJavaSound() {
        Object line = null;
        try {
            Class fmtCls = Class.forName("javax.sound.sampled.AudioFormat");
            Class sysCls = Class.forName("javax.sound.sampled.AudioSystem");
            Class tdlCls = Class.forName("javax.sound.sampled.TargetDataLine");
            Class infoCls = Class.forName("javax.sound.sampled.DataLine$Info");
            Class lineInfoCls = Class.forName("javax.sound.sampled.Line$Info");

            Constructor fmtCtor = fmtCls.getConstructor(new Class[]{
                Float.TYPE, Integer.TYPE, Integer.TYPE, Boolean.TYPE, Boolean.TYPE
            });
            Object format = fmtCtor.newInstance(new Object[]{
                new Float((float) SAMPLE_RATE),
                Integer.valueOf(16),
                Integer.valueOf(1),
                Boolean.TRUE,
                Boolean.FALSE
            });

            Constructor infoCtor = infoCls.getConstructor(new Class[]{Class.class, fmtCls});
            Object dataLineInfo = infoCtor.newInstance(new Object[]{tdlCls, format});

            Method isSupported = sysCls.getMethod("isLineSupported", new Class[]{lineInfoCls});
            Boolean ok = (Boolean) isSupported.invoke(null, new Object[]{dataLineInfo});
            if (ok == null || !ok.booleanValue()) {
                return null;
            }

            Method getLine = sysCls.getMethod("getLine", new Class[]{lineInfoCls});
            line = getLine.invoke(null, new Object[]{dataLineInfo});
            if (line == null) {
                return null;
            }

            Method openM = tdlCls.getMethod("open", new Class[]{fmtCls, Integer.TYPE});
            Method startM = tdlCls.getMethod("start", new Class[0]);
            Method readM = tdlCls.getMethod("read", new Class[]{byte[].class, Integer.TYPE, Integer.TYPE});

            openM.invoke(line, new Object[]{format, Integer.valueOf(3200)});
            startM.invoke(line, new Object[0]);

            short[] all = new short[MAX_SAMPLES];
            byte[] buf = new byte[800]; // 400 samples = 50ms
            short[] chunk = new short[400];
            int total = 0;
            recordStartMs = System.currentTimeMillis();

            while (recording && !cancelRequested && total < MAX_SAMPLES) {
                int maxBytes = Math.min(buf.length, (MAX_SAMPLES - total) * 2);
                int n = ((Integer) readM.invoke(line, new Object[]{buf, Integer.valueOf(0), Integer.valueOf(maxBytes)})).intValue();
                if (n <= 0) {
                    break;
                }
                int samples = n / 2;
                for (int i = 0; i < samples; ++i) {
                    int lo = buf[i * 2] & 0xFF;
                    int hi = buf[i * 2 + 1];
                    short s = (short) ((hi << 8) | lo);
                    all[total++] = s;
                    if (i < chunk.length) {
                        chunk[i] = s;
                    }
                }
                recordLevel = computeLevel(chunk, Math.min(samples, chunk.length));
                if (System.currentTimeMillis() - recordStartMs >= MAX_RECORD_MS) {
                    break;
                }
            }

            if (cancelRequested || total < SAMPLE_RATE / 4) {
                return cancelRequested ? null : new byte[0];
            }
            return encodePcm16ToAdpcm(all, total, SAMPLE_RATE);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (line != null) {
                try {
                    Class tdlCls = Class.forName("javax.sound.sampled.TargetDataLine");
                    tdlCls.getMethod("stop", new Class[0]).invoke(line, new Object[0]);
                } catch (Throwable ignored) {
                }
                try {
                    Class tdlCls = Class.forName("javax.sound.sampled.TargetDataLine");
                    tdlCls.getMethod("close", new Class[0]).invoke(line, new Object[0]);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static byte[] tryRecordMmapi() {
        Player player = null;
        Object rc = null;
        try {
            String[] locators = new String[]{
                "capture://audio?encoding=pcm&rate=8000&bits=16&channels=1",
                "capture://audio?encoding=pcm",
                "capture://audio"
            };
            for (int i = 0; i < locators.length; ++i) {
                try {
                    Player p = Manager.createPlayer(locators[i]);
                    if (p != null) {
                        p.realize();
                        Object ctrl = p.getControl("RecordControl");
                        if (ctrl != null) {
                            player = p;
                            rc = ctrl;
                            break;
                        }
                        p.close();
                    }
                } catch (Throwable ignored) {
                }
            }
            if (player == null || rc == null) {
                return null;
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Method setStream = rc.getClass().getMethod("setRecordStream", new Class[]{OutputStream.class});
            Method startRec = rc.getClass().getMethod("startRecord", new Class[0]);
            Method commitRec = rc.getClass().getMethod("commit", new Class[0]);

            setStream.invoke(rc, new Object[]{baos});
            startRec.invoke(rc, new Object[0]);
            player.start();
            recordStartMs = System.currentTimeMillis();

            int tick = 0;
            while (recording && !cancelRequested) {
                if (System.currentTimeMillis() - recordStartMs >= MAX_RECORD_MS) {
                    break;
                }
                recordLevel = 35 + ((tick * 17) % 45);
                ++tick;
                try {
                    Thread.sleep(60L);
                } catch (InterruptedException ie) {
                    break;
                }
            }

            try {
                commitRec.invoke(rc, new Object[0]);
            } catch (Throwable ignored) {
            }
            try {
                player.stop();
            } catch (Throwable ignored) {
            }
            try {
                player.close();
            } catch (Throwable ignored) {
            }
            player = null;

            if (cancelRequested) {
                return null;
            }
            byte[] raw = baos.toByteArray();
            if (raw == null || raw.length < 44) {
                return new byte[0];
            }
            if (isWav(raw)) {
                byte[] adpcm = encodeWavToAdpcm(raw);
                if (adpcm != null && adpcm.length >= 12) {
                    return adpcm;
                }
            }
            return raw;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (player != null) {
                try {
                    player.stop();
                } catch (Throwable ignored) {
                }
                try {
                    player.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Phat lai tin nhan thoai (dung chung J2ME & LibGDX qua MMAPI Manager)
    // ------------------------------------------------------------------

    public static void playVoice(final int voiceId, final byte[] encodedData, final int durationSec) {
        if (encodedData == null || encodedData.length < 10) {
            return;
        }
        stopPlayback();
        final int safeDur = durationSec > 0 ? durationSec : 3;
        playingVoiceId = voiceId;
        playEndMs = System.currentTimeMillis() + (long) safeDur * 1000L + 500L;

        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    byte[] audioBytes;
                    String mime;
                    if (isAdpcm(encodedData)) {
                        audioBytes = decodeAdpcmToWav(encodedData);
                        mime = "audio/x-wav";
                    } else if (isWav(encodedData)) {
                        audioBytes = encodedData;
                        mime = "audio/x-wav";
                    } else if (isAmr(encodedData)) {
                        audioBytes = encodedData;
                        mime = "audio/amr";
                    } else {
                        audioBytes = encodedData;
                        mime = "audio/x-wav";
                    }
                    if (audioBytes == null || audioBytes.length < 12) {
                        stopPlayback();
                        return;
                    }
                    Player p = Manager.createPlayer(new ByteArrayInputStream(audioBytes), mime);
                    if (p == null) {
                        stopPlayback();
                        return;
                    }
                    synchronized (PLAY_LOCK) {
                        if (playingVoiceId != voiceId) {
                            try { p.close(); } catch (Throwable ignored) {}
                            return;
                        }
                        activePlayer = p;
                    }
                    p.realize();
                    p.prefetch();
                    try {
                        Control ctrl = p.getControl("VolumeControl");
                        if (ctrl instanceof VolumeControl) {
                            ((VolumeControl) ctrl).setLevel(100);
                        }
                    } catch (Throwable ignored) {
                    }
                    p.start();
                } catch (Throwable t) {
                    stopPlayback();
                }
            }
        });
        t.start();
    }

    public static void stopPlayback() {
        Player toClose;
        synchronized (PLAY_LOCK) {
            toClose = activePlayer;
            activePlayer = null;
            playingVoiceId = -1;
            playEndMs = 0L;
        }
        if (toClose != null) {
            try {
                toClose.stop();
            } catch (Throwable ignored) {
            }
            try {
                toClose.close();
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------------
    // IMA-ADPCM 4-bit Codec & WAV 8kHz 16-bit PCM Chuyen doi
    // ------------------------------------------------------------------

    public static boolean isAdpcm(byte[] b) {
        return b != null && b.length >= 10
                && b[0] == 'A' && b[1] == 'D' && b[2] == 'P' && b[3] == '1';
    }

    public static boolean isWav(byte[] b) {
        return b != null && b.length >= 44
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F';
    }

    public static boolean isAmr(byte[] b) {
        return b != null && b.length >= 6
                && b[0] == '#' && b[1] == '!' && b[2] == 'A' && b[3] == 'M' && b[4] == 'R';
    }

    /** Nen PCM 16-bit mono -> dinh dang ADP1 (IMA-ADPCM 4-bit, chi ~4 KB/giay). */
    public static byte[] encodePcm16ToAdpcm(short[] samples, int count, int sampleRate) {
        if (samples == null || count <= 0) {
            return new byte[0];
        }
        if (count > samples.length) {
            count = samples.length;
        }
        // Tu dong can bang am luong nhe de micro nho van nghe ro
        int peak = 0;
        for (int i = 0; i < count; ++i) {
            int a = samples[i] < 0 ? -samples[i] : samples[i];
            if (a > peak) peak = a;
        }
        int gainNum = 100;
        if (peak > 400 && peak < 18000) {
            gainNum = Math.min(400, (22000 * 100) / peak);
        }

        int dataLen = (count + 1) / 2;
        byte[] out = new byte[10 + dataLen];
        out[0] = 'A';
        out[1] = 'D';
        out[2] = 'P';
        out[3] = '1';
        out[4] = (byte) ((sampleRate >> 8) & 0xFF);
        out[5] = (byte) (sampleRate & 0xFF);
        out[6] = (byte) ((count >> 24) & 0xFF);
        out[7] = (byte) ((count >> 16) & 0xFF);
        out[8] = (byte) ((count >> 8) & 0xFF);
        out[9] = (byte) (count & 0xFF);

        int predictor = 0;
        int stepIndex = 0;
        int outPos = 10;
        int packed = 0;
        boolean highNibble = false;

        for (int i = 0; i < count; ++i) {
            int sample = samples[i];
            if (gainNum != 100) {
                sample = (sample * gainNum) / 100;
                if (sample > 32767) sample = 32767;
                else if (sample < -32768) sample = -32768;
            }
            int step = IMA_STEP_TABLE[stepIndex];
            int diff = sample - predictor;
            int nibble = 0;
            if (diff < 0) {
                nibble = 8;
                diff = -diff;
            }
            int delta = step >> 3;
            if (diff >= step) {
                nibble |= 4;
                diff -= step;
                delta += step;
            }
            step >>= 1;
            if (diff >= step) {
                nibble |= 2;
                diff -= step;
                delta += step;
            }
            step >>= 1;
            if (diff >= step) {
                nibble |= 1;
                delta += step;
            }
            if ((nibble & 8) != 0) {
                predictor -= delta;
            } else {
                predictor += delta;
            }
            if (predictor > 32767) predictor = 32767;
            else if (predictor < -32768) predictor = -32768;

            stepIndex += IMA_INDEX_TABLE[nibble & 0x0F];
            if (stepIndex < 0) stepIndex = 0;
            else if (stepIndex > 88) stepIndex = 88;

            if (!highNibble) {
                packed = nibble & 0x0F;
                highNibble = true;
            } else {
                out[outPos++] = (byte) (packed | ((nibble & 0x0F) << 4));
                highNibble = false;
            }
        }
        if (highNibble && outPos < out.length) {
            out[outPos] = (byte) packed;
        }
        return out;
    }

    /** Giai nen ADP1 (IMA-ADPCM 4-bit) -> file WAV 16-bit mono chuan de phat tren moi nen tang. */
    public static byte[] decodeAdpcmToWav(byte[] adpcm) {
        if (!isAdpcm(adpcm)) {
            return null;
        }
        int sampleRate = ((adpcm[4] & 0xFF) << 8) | (adpcm[5] & 0xFF);
        if (sampleRate < 4000 || sampleRate > 48000) {
            sampleRate = SAMPLE_RATE;
        }
        int count = ((adpcm[6] & 0xFF) << 24)
                | ((adpcm[7] & 0xFF) << 16)
                | ((adpcm[8] & 0xFF) << 8)
                | (adpcm[9] & 0xFF);
        int maxCount = (adpcm.length - 10) * 2;
        if (count <= 0 || count > maxCount) {
            count = maxCount;
        }
        if (count > MAX_SAMPLES) {
            count = MAX_SAMPLES;
        }

        int pcmBytes = count * 2;
        byte[] wav = new byte[44 + pcmBytes];
        writeWavHeader(wav, sampleRate, pcmBytes);

        int predictor = 0;
        int stepIndex = 0;
        int inPos = 10;
        int outPos = 44;
        boolean highNibble = false;
        int curByte = 0;

        for (int i = 0; i < count; ++i) {
            int nibble;
            if (!highNibble) {
                if (inPos >= adpcm.length) break;
                curByte = adpcm[inPos++] & 0xFF;
                nibble = curByte & 0x0F;
                highNibble = true;
            } else {
                nibble = (curByte >> 4) & 0x0F;
                highNibble = false;
            }

            int step = IMA_STEP_TABLE[stepIndex];
            int delta = step >> 3;
            if ((nibble & 4) != 0) delta += step;
            if ((nibble & 2) != 0) delta += (step >> 1);
            if ((nibble & 1) != 0) delta += (step >> 2);
            if ((nibble & 8) != 0) {
                predictor -= delta;
            } else {
                predictor += delta;
            }
            if (predictor > 32767) predictor = 32767;
            else if (predictor < -32768) predictor = -32768;

            stepIndex += IMA_INDEX_TABLE[nibble & 0x0F];
            if (stepIndex < 0) stepIndex = 0;
            else if (stepIndex > 88) stepIndex = 88;

            wav[outPos++] = (byte) (predictor & 0xFF);
            wav[outPos++] = (byte) ((predictor >> 8) & 0xFF);
        }
        return wav;
    }

    /** Chuyen WAV (8-bit/16-bit, mono/stereo, bat ky sample rate) -> IMA-ADPCM 8kHz mono. */
    public static byte[] encodeWavToAdpcm(byte[] wav) {
        if (!isWav(wav)) {
            return null;
        }
        int channels = 1;
        int srcRate = SAMPLE_RATE;
        int bitsPerSample = 16;
        int dataOffset = -1;
        int dataSize = 0;

        int pos = 12;
        while (pos + 8 <= wav.length) {
            int c0 = wav[pos] & 0xFF;
            int c1 = wav[pos + 1] & 0xFF;
            int c2 = wav[pos + 2] & 0xFF;
            int c3 = wav[pos + 3] & 0xFF;
            int chunkLen = readIntLE(wav, pos + 4);
            if (chunkLen < 0 || pos + 8 + chunkLen > wav.length) {
                chunkLen = wav.length - (pos + 8);
            }
            if (c0 == 'f' && c1 == 'm' && c2 == 't' && c3 == ' ' && chunkLen >= 16) {
                int audioFormat = readShortLE(wav, pos + 8);
                if (audioFormat != 1) {
                    return null; // Khong phai PCM thuan
                }
                channels = Math.max(1, readShortLE(wav, pos + 10));
                srcRate = readIntLE(wav, pos + 12);
                bitsPerSample = readShortLE(wav, pos + 22);
            } else if (c0 == 'd' && c1 == 'a' && c2 == 't' && c3 == 'a') {
                dataOffset = pos + 8;
                dataSize = chunkLen;
                break;
            }
            pos += 8 + chunkLen + (chunkLen & 1);
        }

        if (dataOffset < 0 || dataSize <= 0 || srcRate <= 0) {
            return null;
        }
        int bytesPerSample = (bitsPerSample == 8) ? 1 : 2;
        int frameBytes = bytesPerSample * channels;
        if (frameBytes <= 0) {
            return null;
        }
        int srcFrames = dataSize / frameBytes;
        if (srcFrames <= 0) {
            return null;
        }

        int dstFrames = (int) (((long) srcFrames * SAMPLE_RATE) / srcRate);
        if (dstFrames > MAX_SAMPLES) {
            dstFrames = MAX_SAMPLES;
        }
        if (dstFrames <= 0) {
            return null;
        }

        short[] pcm = new short[dstFrames];
        for (int i = 0; i < dstFrames; ++i) {
            int sf = (int) (((long) i * srcRate) / SAMPLE_RATE);
            if (sf >= srcFrames) sf = srcFrames - 1;
            int off = dataOffset + sf * frameBytes;
            int sum = 0;
            for (int ch = 0; ch < channels; ++ch) {
                int p = off + ch * bytesPerSample;
                if (bitsPerSample == 8) {
                    sum += ((wav[p] & 0xFF) - 128) << 8;
                } else {
                    int lo = wav[p] & 0xFF;
                    int hi = wav[p + 1];
                    sum += (short) ((hi << 8) | lo);
                }
            }
            pcm[i] = (short) (sum / channels);
        }
        return encodePcm16ToAdpcm(pcm, dstFrames, SAMPLE_RATE);
    }

    private static void writeWavHeader(byte[] wav, int sampleRate, int pcmDataBytes) {
        int byteRate = sampleRate * 2;
        int chunkSize = 36 + pcmDataBytes;
        wav[0] = 'R'; wav[1] = 'I'; wav[2] = 'F'; wav[3] = 'F';
        writeIntLE(wav, 4, chunkSize);
        wav[8] = 'W'; wav[9] = 'A'; wav[10] = 'V'; wav[11] = 'E';
        wav[12] = 'f'; wav[13] = 'm'; wav[14] = 't'; wav[15] = ' ';
        writeIntLE(wav, 16, 16);        // PCM fmt size
        writeShortLE(wav, 20, 1);       // PCM format
        writeShortLE(wav, 22, 1);       // Mono
        writeIntLE(wav, 24, sampleRate);
        writeIntLE(wav, 28, byteRate);
        writeShortLE(wav, 32, 2);       // Block align
        writeShortLE(wav, 34, 16);      // Bits per sample
        wav[36] = 'd'; wav[37] = 'a'; wav[38] = 't'; wav[39] = 'a';
        writeIntLE(wav, 40, pcmDataBytes);
    }

    private static int computeLevel(short[] buf, int len) {
        if (buf == null || len <= 0) return 0;
        long sum = 0L;
        for (int i = 0; i < len; ++i) {
            int v = buf[i];
            sum += (long) v * v;
        }
        int rms = (int) Math.sqrt((double) (sum / len));
        int lv = (rms * 100) / 8000;
        if (lv < 0) lv = 0;
        if (lv > 100) lv = 100;
        return lv;
    }

    private static int readShortLE(byte[] b, int off) {
        return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8);
    }

    private static int readIntLE(byte[] b, int off) {
        return (b[off] & 0xFF)
                | ((b[off + 1] & 0xFF) << 8)
                | ((b[off + 2] & 0xFF) << 16)
                | ((b[off + 3] & 0xFF) << 24);
    }

    private static void writeShortLE(byte[] b, int off, int val) {
        b[off] = (byte) (val & 0xFF);
        b[off + 1] = (byte) ((val >> 8) & 0xFF);
    }

    private static void writeIntLE(byte[] b, int off, int val) {
        b[off] = (byte) (val & 0xFF);
        b[off + 1] = (byte) ((val >> 8) & 0xFF);
        b[off + 2] = (byte) ((val >> 16) & 0xFF);
        b[off + 3] = (byte) ((val >> 24) & 0xFF);
    }
}
