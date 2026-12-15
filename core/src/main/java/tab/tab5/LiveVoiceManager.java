package tab.tab5;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;

/**
 * He thong noi chuyen truc tiep (Real-time Live Voice) trong Phong cho (BoardScreen) & Trong tran (BattleScreen).
 * - Thu am tung khung 60ms (480 samples @ 8kHz mono) -> loc im lang (VAD) -> nen IMA-ADPCM (~250 bytes/goi, ~4 KB/s).
 * - Phat streaming + tron nhieu nguoi noi cung luc (Audio Mixer + Jitter Buffer) qua:
 *     1) LibGDX AudioRecorder / AudioDevice (PC LWJGL / Android APK / iOS)
 *     2) JavaSound TargetDataLine / SourceDataLine (PC / AngelChipEmulator / KEmulator)
 *     3) J2ME MMAPI fallback (phat doan ngan cho may Java khong co JavaSound)
 * - Giao dien HUD sieu gon goc tren phai: [Loa] [Mic] [Phong/Doi] + hien ten nguoi dang noi.
 */
public final class LiveVoiceManager {
    public static final int CMD_LIVE_VOICE = -81;
    public static final int MAGIC = 0x4C56; // "LV"
    public static final int VERSION = 1;
    public static final byte SUB_AUDIO_FRAME = 1;

    public static final byte SCOPE_ROOM = 0;
    public static final byte SCOPE_TEAM = 1;

    private static final int SAMPLE_RATE = 8000;
    private static final int FRAME_SAMPLES = 480; // 60ms @ 8kHz
    private static final int FRAME_MS = 60;
    private static final int VAD_RMS_THRESHOLD = 360;
    private static final int VAD_HANGOVER_FRAMES = 4; // giu duoi 240ms gon tieng
    private static final long ECHO_TAIL_MS = 420L;    // cua so theo doi vong am sau khi loa phat
    private static final int SPEAKER_SILENCE_RMS = 90;
    private static final int REF_RING_SIZE = 4096;    // ~512ms lich su am thanh loa cho NLMS AEC
    private static final int REF_RING_MASK = REF_RING_SIZE - 1;
    private static final int AEC_TAPS = 96;           // 12ms bo loc khu vong thich ung
    private static final int AEC_MAX_LAG = 2600;      // ho tro do tre loa->mic toi da ~325ms
    private static final int MAX_SPEAKER_QUEUE = 6;   // toi da ~360ms, chong tre don
    private static final long SPEAKER_ACTIVE_TIMEOUT_MS = 700L;
    private static final long PLAY_IDLE_CLOSE_MS = 3000L;

    // Bang IMA-ADPCM chuan (khop 100% voi VoiceChatManager)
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

    private static final class SpeakerStream {
        int senderId;
        String senderName;
        byte scope;
        long lastPacketMs;
        final Vector queue = new Vector(); // Vector<short[]>
    }

    private static final Object CAP_LOCK = new Object();
    private static final Object PLAY_LOCK = new Object();
    private static final Hashtable SPEAKERS = new Hashtable(); // Integer(senderId) -> SpeakerStream

    private static volatile boolean speakerEnabled = true;
    private static volatile boolean micEnabled = false;
    private static volatile byte voiceScope = SCOPE_ROOM;
    private static volatile boolean selfTalking = false;
    private static volatile int selfLevel = 0;
    private static volatile short sendSeq = 0;
    private static volatile boolean playThreadRunning = false;
    private static volatile long lastAudioRecvMs = 0L;
    private static volatile long lastSpeakerSoundMs = 0L;
    private static volatile int peakSpeakerRms = 0;
    private static volatile boolean hardwareAecActive = false;
    private static final short[] refRing = new short[REF_RING_SIZE];
    private static volatile int refWritePos = 0;
    private static final float[] aecWeights = new float[AEC_TAPS];
    private static final short[] aecScratch = new short[FRAME_SAMPLES];
    private static int aecDelaySamples = 480;
    private static boolean aecDelayLocked = false;
    private static float residualEchoRatio = 0.22f;
    private static int noiseFloorRms = 120;
    private static int hpPrevIn = 0;
    private static int hpPrevOut = 0;
    private static Hashtable sysPropsCache = null;
    private static boolean sysPropsChecked = false;
    private static int hudAnimTick = 0;

    // Toa do HUD tinh dong
    private static int hudX, hudY, hudW, hudH;
    private static int spkBtnX, spkBtnY, spkBtnW, spkBtnH;
    private static int micBtnX, micBtnY, micBtnW, micBtnH;
    private static int scopeBtnX, scopeBtnY, scopeBtnW, scopeBtnH;

    private LiveVoiceManager() {
    }

    // ------------------------------------------------------------------
    // Trang thai & Dieu khien
    // ------------------------------------------------------------------

    public static boolean isInVoiceContext() {
        BaseScreen cur = GameCanvas.var_game_BaseScreen_a;
        return cur != null && (cur == BoardScreen.var_game_BoardScreen_a || cur == BattleScreen.var_game_BattleScreen_a);
    }

    public static boolean isMicEnabled() {
        return micEnabled;
    }

    public static boolean isSpeakerEnabled() {
        return speakerEnabled;
    }

    public static byte getScope() {
        return voiceScope;
    }

    public static void tick() {
        ++hudAnimTick;
        if (micEnabled && !isInVoiceContext()) {
            stopMic();
        }
    }

    public static void stopAll() {
        stopMic();
        synchronized (PLAY_LOCK) {
            SPEAKERS.clear();
            playThreadRunning = false;
            PLAY_LOCK.notifyAll();
        }
    }

    public static void resetSession() {
        stopAll();
        speakerEnabled = true;
        voiceScope = SCOPE_ROOM;
        sendSeq = 0;
        lastSpeakerSoundMs = 0L;
        peakSpeakerRms = 0;
        noiseFloorRms = 120;
        hpPrevIn = 0;
        hpPrevOut = 0;
        resetAecState();
    }

    private static void resetAecState() {
        for (int i = 0; i < AEC_TAPS; ++i) {
            aecWeights[i] = 0.0f;
        }
        aecDelaySamples = 480;
        aecDelayLocked = false;
        residualEchoRatio = 0.22f;
    }

    public static void toggleSpeaker() {
        speakerEnabled = !speakerEnabled;
        if (!speakerEnabled) {
            synchronized (PLAY_LOCK) {
                SPEAKERS.clear();
            }
        }
    }

    public static void toggleScope() {
        voiceScope = (voiceScope == SCOPE_ROOM) ? SCOPE_TEAM : SCOPE_ROOM;
    }

    public static void toggleMic() {
        if (micEnabled) {
            stopMic();
        } else {
            startMic();
        }
    }

    public static void startMic() {
        synchronized (CAP_LOCK) {
            if (micEnabled) {
                return;
            }
            if (!isInVoiceContext()) {
                return;
            }
            micEnabled = true;
            selfTalking = false;
            selfLevel = 0;
            Thread t = new Thread(new Runnable() {
                public void run() {
                    runCaptureLoop();
                }
            });
            t.start();
        }
    }

    public static void stopMic() {
        micEnabled = false;
        selfTalking = false;
        selfLevel = 0;
    }

    // ------------------------------------------------------------------
    // Nhan goi tin am thanh tu Server (Cmd = -81)
    // ------------------------------------------------------------------

    public static void handleMessage(Message msg) {
        if (msg == null) {
            return;
        }
        try {
            DataInputStream in = msg.java_io_DataInputStream_a();
            if (in == null) {
                return;
            }
            int magic = in.readUnsignedShort();
            if (magic != MAGIC) {
                return;
            }
            int version = in.readUnsignedByte();
            if (version != VERSION) {
                return;
            }
            byte sub = in.readByte();
            if (sub != SUB_AUDIO_FRAME) {
                return;
            }
            int senderId = in.readInt();
            String senderName = in.readUTF();
            byte scope = in.readByte();
            in.readShort(); // seq
            int byteLen = in.readUnsignedShort();
            if (byteLen < 10 || byteLen > 2048) {
                return;
            }
            byte[] adpcm = new byte[byteLen];
            in.readFully(adpcm);

            if (!speakerEnabled || !isInVoiceContext()) {
                return;
            }

            short[] pcm = decodeAdpcmToPcm16(adpcm);
            if (pcm == null || pcm.length == 0) {
                return;
            }

            long now = System.currentTimeMillis();
            lastAudioRecvMs = now;
            // Danh dau som de echo gate khoa ngay truoc khi loa kip phat
            if (lastSpeakerSoundMs < now) {
                lastSpeakerSoundMs = now;
            }
            synchronized (PLAY_LOCK) {
                Integer key = Integer.valueOf(senderId);
                SpeakerStream st = (SpeakerStream) SPEAKERS.get(key);
                if (st == null) {
                    if (SPEAKERS.size() >= 8) {
                        pruneStaleSpeakersLocked(now);
                    }
                    st = new SpeakerStream();
                    st.senderId = senderId;
                    SPEAKERS.put(key, st);
                }
                st.senderName = (senderName != null && senderName.length() > 0) ? senderName : ("ID " + senderId);
                st.scope = scope;
                st.lastPacketMs = now;
                st.queue.addElement(pcm);
                while (st.queue.size() > MAX_SPEAKER_QUEUE) {
                    st.queue.removeElementAt(0);
                }
                if (!playThreadRunning) {
                    playThreadRunning = true;
                    Thread pt = new Thread(new Runnable() {
                        public void run() {
                            runPlaybackMixerLoop();
                        }
                    });
                    pt.start();
                }
                PLAY_LOCK.notifyAll();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void pruneStaleSpeakersLocked(long now) {
        Vector toRemove = new Vector();
        Enumeration en = SPEAKERS.keys();
        while (en.hasMoreElements()) {
            Object k = en.nextElement();
            SpeakerStream st = (SpeakerStream) SPEAKERS.get(k);
            if (st == null || (now - st.lastPacketMs > 2500L && st.queue.size() == 0)) {
                toRemove.addElement(k);
            }
        }
        for (int i = 0; i < toRemove.size(); ++i) {
            SPEAKERS.remove(toRemove.elementAt(i));
        }
    }

    // ------------------------------------------------------------------
    // Luong thu am streaming (Android AEC -> LibGDX AudioRecorder -> JavaSound TargetDataLine)
    // ------------------------------------------------------------------

    private static void runCaptureLoop() {
        hpPrevIn = 0;
        hpPrevOut = 0;
        noiseFloorRms = 120;
        hardwareAecActive = false;
        resetAecState();
        try {
            if (!checkAndroidMicPermission()) {
                micEnabled = false;
                GameCanvas.void_a("Vui l\u00f2ng c\u1ea5p quy\u1ec1n Micro r\u1ed3i b\u1eadt Mic l\u1ea1i.");
                return;
            }
            if (tryStreamCaptureAndroidAec()) {
                return;
            }
            if (!micEnabled) {
                return;
            }
            if (tryStreamCaptureLibGdx()) {
                return;
            }
            if (!micEnabled) {
                return;
            }
            if (tryStreamCaptureJavaSound()) {
                return;
            }
            if (micEnabled) {
                micEnabled = false;
                GameCanvas.void_a("Thi\u1ebft b\u1ecb/gi\u1ea3 l\u1eadp kh\u00f4ng h\u1ed7 tr\u1ee3 Mic tr\u1ef1c ti\u1ebfp (v\u1eabn nghe \u0111\u01b0\u1ee3c \u0111\u1ed3ng \u0111\u1ed9i).");
            }
        } catch (Throwable ignored) {
        } finally {
            hardwareAecActive = false;
            micEnabled = false;
            selfTalking = false;
            selfLevel = 0;
        }
    }

    private static boolean tryStreamCaptureAndroidAec() {
        Object handle = null;
        Class launcherCls = null;
        try {
            launcherCls = Class.forName("screen.AndroidLauncher");
            Method openM = launcherCls.getMethod("openVoiceRecorder", new Class[]{Integer.TYPE, Integer.TYPE});
            handle = openM.invoke(null, new Object[]{Integer.valueOf(SAMPLE_RATE), Integer.valueOf(FRAME_SAMPLES)});
            if (handle == null) {
                return false;
            }
            boolean hwAec = false;
            try {
                Method aecM = launcherCls.getMethod("hasHardwareAec", new Class[]{Object.class});
                Object res = aecM.invoke(null, new Object[]{handle});
                hwAec = (res instanceof Boolean) && ((Boolean) res).booleanValue();
            } catch (Throwable ignored) {
            }
            hardwareAecActive = hwAec;

            Method readM = launcherCls.getMethod("readVoiceRecorder", new Class[]{Object.class, short[].class, Integer.TYPE, Integer.TYPE});
            short[] frame = new short[FRAME_SAMPLES];
            int hangover = 0;
            while (micEnabled && isInVoiceContext()) {
                int read = ((Integer) readM.invoke(null, new Object[]{
                    handle, frame, Integer.valueOf(0), Integer.valueOf(FRAME_SAMPLES)
                })).intValue();
                if (read <= 0) {
                    break;
                }
                hangover = processCapturedFrame(frame, read, hangover, hwAec);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            hardwareAecActive = false;
            if (handle != null && launcherCls != null) {
                try {
                    Method closeM = launcherCls.getMethod("closeVoiceRecorder", new Class[]{Object.class});
                    closeM.invoke(null, new Object[]{handle});
                } catch (Throwable ignored) {
                }
            }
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
        }
        return true;
    }

    private static boolean tryStreamCaptureLibGdx() {
        Object recorder = null;
        Method disposeM = null;
        try {
            Class gdxCls = Class.forName("com.badlogic.gdx.Gdx");
            Field audioField = gdxCls.getField("audio");
            Object audio = audioField.get(null);
            if (audio == null) {
                return false;
            }
            Method newRec = audio.getClass().getMethod("newAudioRecorder", new Class[]{Integer.TYPE, Boolean.TYPE});
            recorder = newRec.invoke(audio, new Object[]{Integer.valueOf(SAMPLE_RATE), Boolean.TRUE});
            if (recorder == null) {
                return false;
            }
            Method readM = recorder.getClass().getMethod("read", new Class[]{short[].class, Integer.TYPE, Integer.TYPE});
            disposeM = recorder.getClass().getMethod("dispose", new Class[0]);

            short[] frame = new short[FRAME_SAMPLES];
            int hangover = 0;
            while (micEnabled && isInVoiceContext()) {
                readM.invoke(recorder, new Object[]{frame, Integer.valueOf(0), Integer.valueOf(FRAME_SAMPLES)});
                hangover = processCapturedFrame(frame, FRAME_SAMPLES, hangover, false);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (recorder != null && disposeM != null) {
                try {
                    disposeM.invoke(recorder, new Object[0]);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static boolean tryStreamCaptureJavaSound() {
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
                Float.valueOf((float) SAMPLE_RATE),
                Integer.valueOf(16),
                Integer.valueOf(1),
                Boolean.TRUE,
                Boolean.FALSE
            });
            Constructor infoCtor = infoCls.getConstructor(new Class[]{Class.class, fmtCls});
            Object dataLineInfo = infoCtor.newInstance(new Object[]{tdlCls, format});

            Boolean ok = (Boolean) sysCls.getMethod("isLineSupported", new Class[]{lineInfoCls})
                    .invoke(null, new Object[]{dataLineInfo});
            if (ok == null || !ok.booleanValue()) {
                return false;
            }
            line = sysCls.getMethod("getLine", new Class[]{lineInfoCls}).invoke(null, new Object[]{dataLineInfo});
            if (line == null) {
                return false;
            }
            tdlCls.getMethod("open", new Class[]{fmtCls, Integer.TYPE})
                    .invoke(line, new Object[]{format, Integer.valueOf(FRAME_SAMPLES * 4)});
            tdlCls.getMethod("start", new Class[0]).invoke(line, new Object[0]);
            Method readM = tdlCls.getMethod("read", new Class[]{byte[].class, Integer.TYPE, Integer.TYPE});

            byte[] raw = new byte[FRAME_SAMPLES * 2];
            short[] frame = new short[FRAME_SAMPLES];
            int hangover = 0;
            while (micEnabled && isInVoiceContext()) {
                int bytesRead = 0;
                while (bytesRead < raw.length && micEnabled && isInVoiceContext()) {
                    int n = ((Integer) readM.invoke(line, new Object[]{
                        raw, Integer.valueOf(bytesRead), Integer.valueOf(raw.length - bytesRead)
                    })).intValue();
                    if (n <= 0) break;
                    bytesRead += n;
                }
                if (bytesRead < raw.length) {
                    break;
                }
                for (int i = 0; i < FRAME_SAMPLES; ++i) {
                    int lo = raw[i * 2] & 0xFF;
                    int hi = raw[i * 2 + 1];
                    frame[i] = (short) ((hi << 8) | lo);
                }
                hangover = processCapturedFrame(frame, FRAME_SAMPLES, hangover, false);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (line != null) {
                try {
                    Class tdlCls = Class.forName("javax.sound.sampled.TargetDataLine");
                    tdlCls.getMethod("stop", new Class[0]).invoke(line, new Object[0]);
                    tdlCls.getMethod("close", new Class[0]).invoke(line, new Object[0]);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static int processCapturedFrame(short[] frame, int count, int hangover, boolean hwAec) {
        // 1. Loc thong cao (High-pass) khu DC offset & tieng u quat/nen
        int prevIn = hpPrevIn;
        int prevOut = hpPrevOut;
        for (int i = 0; i < count; ++i) {
            int cur = frame[i];
            int y = (cur - prevIn) + ((prevOut * 19) / 20);
            prevIn = cur;
            prevOut = y;
            if (y > 32767) y = 32767;
            else if (y < -32768) y = -32768;
            frame[i] = (short) y;
        }
        hpPrevIn = prevIn;
        hpPrevOut = prevOut;

        int rmsBefore = computeRms(frame, count);
        int rms = rmsBefore;
        long now = System.currentTimeMillis();
        long localAgo = now - lastSpeakerSoundMs;
        boolean localSpeakerBusy = speakerEnabled && localAgo >= 0L && localAgo <= ECHO_TAIL_MS;
        long globalAgo = now - getGlobalPlaybackMs();
        boolean otherTabSpeakerBusy = !localSpeakerBusy && globalAgo >= 0L && globalAgo <= ECHO_TAIL_MS;

        if (!localSpeakerBusy) {
            peakSpeakerRms = (peakSpeakerRms * 2) / 3;
        }

        // 2. Cap nhat muc on nen (adaptive noise floor) khi phong yen tinh
        if (!localSpeakerBusy && !otherTabSpeakerBusy && hangover == 0) {
            int capped = rmsBefore < 550 ? rmsBefore : 550;
            noiseFloorRms = (noiseFloorRms * 15 + capped) / 16;
        }
        int baseThresh = Math.max(VAD_RMS_THRESHOLD, noiseFloorRms * 2 + 160);

        // 3. Full-Duplex NLMS AEC: tru truc tiep song loa khoi mic ma KHONG chan giong noi song song
        float echoCorr = 0.0f;
        if (localSpeakerBusy && !hwAec && rmsBefore >= 120) {
            int wPos = refWritePos;
            echoCorr = runNlmsEchoCancel(frame, count, wPos);
            rms = computeRms(frame, count);
        }

        // 4. Tinh nguong VAD thich ung (cho phep 2+ nguoi noi cung luc thoai mai, chi loc du vong)
        int effectiveThresh = baseThresh;
        if (localSpeakerBusy) {
            int spkPeak = peakSpeakerRms;
            if (hwAec) {
                // Android da co AEC phan cung: nguong rat nhe de noi song song 2 chieu muot ma
                effectiveThresh = Math.max(baseThresh + 60, (int) (spkPeak * 0.14f) + 120);
            } else {
                if (echoCorr >= 0.30f) {
                    // Phat hien tuong quan song vong loa -> hoc ti le du vong sau NLMS
                    if (spkPeak > 200) {
                        float curRatio = (float) rms / (float) spkPeak;
                        if (curRatio < 0.65f) {
                            residualEchoRatio = residualEchoRatio * 0.82f + curRatio * 0.18f;
                            if (residualEchoRatio < 0.04f) residualEchoRatio = 0.04f;
                            else if (residualEchoRatio > 0.45f) residualEchoRatio = 0.45f;
                        }
                    }
                    effectiveThresh = Math.max(baseThresh + 100, (int) (spkPeak * residualEchoRatio * 1.35f) + 200);
                } else if (echoCorr < 0.20f) {
                    // Khong co song vong (deo tai nghe hoac dang noi de song song)
                    if (rmsBefore < baseThresh + 100) {
                        residualEchoRatio = residualEchoRatio * 0.80f + 0.03f * 0.20f;
                        if (residualEchoRatio < 0.03f) residualEchoRatio = 0.03f;
                    }
                    effectiveThresh = Math.max(baseThresh + 60, (int) (spkPeak * residualEchoRatio * 0.90f) + 120);
                } else {
                    effectiveThresh = Math.max(baseThresh + 80, (int) (spkPeak * residualEchoRatio * 1.15f) + 160);
                }
            }
        } else if (otherTabSpeakerBusy && hangover == 0) {
            // Test 2 tab tren cung 1 PC: nguong vua phai, van cho noi chong khi can
            int gPeak = getGlobalPlaybackRms();
            effectiveThresh = Math.max(baseThresh + 120, (int) (gPeak * 0.38f) + 200);
        }

        int lv = (rms * 100) / 6000;
        if (lv > 100) lv = 100;
        selfLevel = lv;

        if (rms >= effectiveThresh) {
            hangover = VAD_HANGOVER_FRAMES;
        } else if (hangover > 0) {
            --hangover;
        }

        if (hangover > 0) {
            selfTalking = true;
            byte[] encoded = VoiceChatManager.encodePcm16ToAdpcm(frame, count, SAMPLE_RATE);
            if (encoded != null && encoded.length >= 10) {
                ConnectionWatchdog cw = ConnectionWatchdog.game_ConnectionWatchdog_a();
                if (cw != null) {
                    cw.sendLiveVoiceFrame(voiceScope, sendSeq++, encoded);
                }
            }
        } else {
            selfTalking = false;
        }
        return hangover;
    }

    /**
     * Bo khu vong thich ung NLMS co tu dong tim do tre loa->mic (Delay-Aligned NLMS).
     * Tra ve he so tuong quan vong (0.0..1.0) giua mic va am thanh loa vua phat.
     */
    private static float runNlmsEchoCancel(short[] frame, int count, int wPos) {
        if (count <= 0 || count > FRAME_SAMPLES) {
            return 0.0f;
        }
        // 1. Tim do tre vong (coarse step 8 samples, sau do tinh chinh +/-8)
        double micEnergy = 1.0;
        for (int i = 0; i < count; i += 4) {
            double v = frame[i];
            micEnergy += v * v;
        }
        int bestLag = aecDelaySamples;
        float bestCorr = 0.0f;

        for (int lag = 0; lag <= AEC_MAX_LAG; lag += 8) {
            int base = wPos - count - lag;
            double dot = 0.0;
            double refE = 1.0;
            for (int i = 0; i < count; i += 4) {
                double m = frame[i];
                double r = refRing[(base + i) & REF_RING_MASK];
                dot += m * r;
                refE += r * r;
            }
            if (refE < 50000.0) {
                continue;
            }
            float corr = (float) (Math.abs(dot) / Math.sqrt(micEnergy * refE));
            if (corr > bestCorr) {
                bestCorr = corr;
                bestLag = lag;
            }
        }

        // Tinh chinh do tre quanh bestLag
        if (bestCorr >= 0.22f) {
            int lo = Math.max(0, bestLag - 8);
            int hi = Math.min(AEC_MAX_LAG, bestLag + 8);
            for (int lag = lo; lag <= hi; lag += 2) {
                int base = wPos - count - lag;
                double dot = 0.0;
                double refE = 1.0;
                for (int i = 0; i < count; i += 2) {
                    double m = frame[i];
                    double r = refRing[(base + i) & REF_RING_MASK];
                    dot += m * r;
                    refE += r * r;
                }
                if (refE < 50000.0) {
                    continue;
                }
                float corr = (float) (Math.abs(dot) / Math.sqrt(micEnergy * refE * 2.0));
                if (corr > bestCorr) {
                    bestCorr = corr;
                    bestLag = lag;
                }
            }
        }

        if (bestCorr >= 0.28f) {
            if (!aecDelayLocked || Math.abs(bestLag - aecDelaySamples) > 40) {
                for (int k = 0; k < AEC_TAPS; ++k) {
                    aecWeights[k] = 0.0f;
                }
                aecDelaySamples = bestLag;
                aecDelayLocked = true;
            } else {
                aecDelaySamples = (aecDelaySamples * 3 + bestLag) / 4;
            }
        }

        if (!aecDelayLocked) {
            return bestCorr;
        }

        // 2. Chay bo loc NLMS 96-tap quanh aecDelaySamples de tru song vong khoi mic
        int refBase = wPos - count - aecDelaySamples + 16;
        // Double-talk safe step: hoc nhanh khi ro vong, hoc cuc cham khi co giong noi song song
        float mu = (bestCorr >= 0.30f) ? 0.22f : 0.04f;
        long beforeSq = 0L;
        long afterSq = 0L;

        for (int n = 0; n < count; ++n) {
            float yHat = 0.0f;
            float norm = 4000000.0f;
            int idx0 = refBase + n;
            for (int k = 0; k < AEC_TAPS; ++k) {
                float xk = refRing[(idx0 - k) & REF_RING_MASK];
                yHat += aecWeights[k] * xk;
                norm += xk * xk;
            }
            float micS = frame[n];
            float err = micS - yHat;
            beforeSq += (long) (micS * micS);
            afterSq += (long) (err * err);

            float step = (mu * err) / norm;
            for (int k = 0; k < AEC_TAPS; ++k) {
                float xk = refRing[(idx0 - k) & REF_RING_MASK];
                float wk = aecWeights[k] + step * xk;
                if (wk > 1.5f) wk = 1.5f;
                else if (wk < -1.5f) wk = -1.5f;
                aecWeights[k] = wk;
            }

            int outS = (int) err;
            if (outS > 32767) outS = 32767;
            else if (outS < -32768) outS = -32768;
            aecScratch[n] = (short) outS;
        }

        // Chi ap dung ket qua loc neu thuc su giam nang luong vong (tranh nhieu khi moi khoi dong)
        if (afterSq < beforeSq) {
            System.arraycopy(aecScratch, 0, frame, 0, count);
        }
        return bestCorr;
    }

    private static Hashtable getSysProps() {
        if (!sysPropsChecked) {
            sysPropsChecked = true;
            try {
                Method m = System.class.getMethod("getProperties", new Class[0]);
                Object res = m.invoke(null, new Object[0]);
                if (res instanceof Hashtable) {
                    sysPropsCache = (Hashtable) res;
                }
            } catch (Throwable ignored) {
            }
        }
        return sysPropsCache;
    }

    private static void markGlobalPlayback(long now, int rms) {
        Hashtable props = getSysProps();
        if (props != null) {
            try {
                props.put("army2.lv.playMs", Long.valueOf(now));
                props.put("army2.lv.playRms", Integer.valueOf(rms));
            } catch (Throwable ignored) {
            }
        }
    }

    private static long getGlobalPlaybackMs() {
        Hashtable props = getSysProps();
        if (props != null) {
            try {
                Object v = props.get("army2.lv.playMs");
                if (v instanceof Long) {
                    return ((Long) v).longValue();
                }
            } catch (Throwable ignored) {
            }
        }
        return 0L;
    }

    private static int getGlobalPlaybackRms() {
        Hashtable props = getSysProps();
        if (props != null) {
            try {
                Object v = props.get("army2.lv.playRms");
                if (v instanceof Integer) {
                    return ((Integer) v).intValue();
                }
            } catch (Throwable ignored) {
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------
    // Luong phat & tron am thanh streaming (Android VoiceTrack -> LibGDX -> JavaSound -> MMAPI)
    // ------------------------------------------------------------------

    private static void runPlaybackMixerLoop() {
        Object androidPlayer = null;
        Class androidCls = null;
        Method androidWrite = null;
        Method androidClose = null;

        Object gdxDev = null;
        Method gdxWrite = null;
        Method gdxDispose = null;

        Object jsLine = null;
        Method jsWrite = null;
        byte[] jsBuf = null;

        // 0. Thu mo Android AudioTrack kenh VOICE_COMMUNICATION (khop voi AEC phan cung)
        try {
            androidCls = Class.forName("screen.AndroidLauncher");
            Method openP = androidCls.getMethod("openVoicePlayer", new Class[]{Integer.TYPE, Integer.TYPE});
            androidPlayer = openP.invoke(null, new Object[]{Integer.valueOf(SAMPLE_RATE), Integer.valueOf(FRAME_SAMPLES)});
            if (androidPlayer != null) {
                androidWrite = androidCls.getMethod("writeVoicePlayer", new Class[]{Object.class, short[].class, Integer.TYPE, Integer.TYPE});
                androidClose = androidCls.getMethod("closeVoicePlayer", new Class[]{Object.class});
            }
        } catch (Throwable ignored) {
            androidPlayer = null;
        }

        // 1. Thu mo LibGDX AudioDevice (PC LWJGL / Android fallback / iOS)
        if (androidPlayer == null) {
            try {
                Class gdxCls = Class.forName("com.badlogic.gdx.Gdx");
                Object audio = gdxCls.getField("audio").get(null);
                if (audio != null) {
                    Method newDev = audio.getClass().getMethod("newAudioDevice", new Class[]{Integer.TYPE, Boolean.TYPE});
                    gdxDev = newDev.invoke(audio, new Object[]{Integer.valueOf(SAMPLE_RATE), Boolean.TRUE});
                    if (gdxDev != null) {
                        gdxWrite = gdxDev.getClass().getMethod("writeSamples", new Class[]{short[].class, Integer.TYPE, Integer.TYPE});
                        gdxDispose = gdxDev.getClass().getMethod("dispose", new Class[0]);
                    }
                }
            } catch (Throwable ignored) {
                gdxDev = null;
            }
        }

        // 2. Neu khong co LibGDX -> thu mo JavaSound SourceDataLine (PC / AngelChipEmulator / KEmulator)
        if (androidPlayer == null && gdxDev == null) {
            try {
                Class fmtCls = Class.forName("javax.sound.sampled.AudioFormat");
                Class sysCls = Class.forName("javax.sound.sampled.AudioSystem");
                Class sdlCls = Class.forName("javax.sound.sampled.SourceDataLine");
                Class infoCls = Class.forName("javax.sound.sampled.DataLine$Info");
                Class lineInfoCls = Class.forName("javax.sound.sampled.Line$Info");

                Constructor fmtCtor = fmtCls.getConstructor(new Class[]{
                    Float.TYPE, Integer.TYPE, Integer.TYPE, Boolean.TYPE, Boolean.TYPE
                });
                Object format = fmtCtor.newInstance(new Object[]{
                    Float.valueOf((float) SAMPLE_RATE),
                    Integer.valueOf(16),
                    Integer.valueOf(1),
                    Boolean.TRUE,
                    Boolean.FALSE
                });
                Constructor infoCtor = infoCls.getConstructor(new Class[]{Class.class, fmtCls});
                Object dataLineInfo = infoCtor.newInstance(new Object[]{sdlCls, format});
                Boolean ok = (Boolean) sysCls.getMethod("isLineSupported", new Class[]{lineInfoCls})
                        .invoke(null, new Object[]{dataLineInfo});
                if (ok != null && ok.booleanValue()) {
                    jsLine = sysCls.getMethod("getLine", new Class[]{lineInfoCls}).invoke(null, new Object[]{dataLineInfo});
                    if (jsLine != null) {
                        sdlCls.getMethod("open", new Class[]{fmtCls, Integer.TYPE})
                                .invoke(jsLine, new Object[]{format, Integer.valueOf(FRAME_SAMPLES * 8)});
                        sdlCls.getMethod("start", new Class[0]).invoke(jsLine, new Object[0]);
                        jsWrite = sdlCls.getMethod("write", new Class[]{byte[].class, Integer.TYPE, Integer.TYPE});
                        jsBuf = new byte[FRAME_SAMPLES * 2];
                    }
                }
            } catch (Throwable ignored) {
                jsLine = null;
            }
        }

        // Bo dem gom doan cho fallback MMAPI (may Java khong co JavaSound)
        short[] mmapiAcc = (androidPlayer == null && gdxDev == null && jsLine == null) ? new short[FRAME_SAMPLES * 6] : null;
        int mmapiAccLen = 0;

        int[] mixAccum = new int[FRAME_SAMPLES];
        short[] outFrame = new short[FRAME_SAMPLES];

        try {
            while (playThreadRunning) {
                boolean hasAudio = false;
                for (int i = 0; i < FRAME_SAMPLES; ++i) {
                    mixAccum[i] = 0;
                }

                synchronized (PLAY_LOCK) {
                    long now = System.currentTimeMillis();
                    if (!speakerEnabled || !isInVoiceContext()) {
                        SPEAKERS.clear();
                        playThreadRunning = false;
                        break;
                    }
                    Enumeration en = SPEAKERS.elements();
                    while (en.hasMoreElements()) {
                        SpeakerStream st = (SpeakerStream) en.nextElement();
                        if (st != null && st.queue.size() > 0) {
                            short[] chunk = (short[]) st.queue.elementAt(0);
                            st.queue.removeElementAt(0);
                            int len = Math.min(FRAME_SAMPLES, chunk.length);
                            for (int i = 0; i < len; ++i) {
                                mixAccum[i] += chunk[i];
                            }
                            hasAudio = true;
                        }
                    }
                    if (!hasAudio) {
                        pruneStaleSpeakersLocked(now);
                        if (now - lastAudioRecvMs >= PLAY_IDLE_CLOSE_MS) {
                            if (mmapiAcc != null && mmapiAccLen > 0) {
                                playMmapiChunk(mmapiAcc, mmapiAccLen);
                                mmapiAccLen = 0;
                            }
                            playThreadRunning = false;
                            break;
                        }
                        try {
                            PLAY_LOCK.wait(30L);
                        } catch (InterruptedException ie) {
                            break;
                        }
                        continue;
                    }
                }

                // Kep bien 16-bit (giu nguyen am luong de noi song song 2 chieu ro & NLMS hoi tu nhanh)
                for (int i = 0; i < FRAME_SAMPLES; ++i) {
                    int s = mixAccum[i];
                    if (s > 32767) s = 32767;
                    else if (s < -32768) s = -32768;
                    outFrame[i] = (short) s;
                }

                // Luu tin hieu tham chieu loa vao refRing cho bo khu vong NLMS
                int wp = refWritePos;
                for (int i = 0; i < FRAME_SAMPLES; ++i) {
                    refRing[(wp + i) & REF_RING_MASK] = outFrame[i];
                }
                refWritePos = wp + FRAME_SAMPLES;

                int playRms = computeRms(outFrame, FRAME_SAMPLES);
                if (playRms >= SPEAKER_SILENCE_RMS) {
                    long tNow = System.currentTimeMillis();
                    lastSpeakerSoundMs = tNow;
                    int prevPeak = (peakSpeakerRms * 3) / 4;
                    peakSpeakerRms = playRms > prevPeak ? playRms : prevPeak;
                    markGlobalPlayback(tNow, peakSpeakerRms);
                }

                if (androidPlayer != null && androidWrite != null) {
                    androidWrite.invoke(null, new Object[]{androidPlayer, outFrame, Integer.valueOf(0), Integer.valueOf(FRAME_SAMPLES)});
                } else if (gdxDev != null && gdxWrite != null) {
                    gdxWrite.invoke(gdxDev, new Object[]{outFrame, Integer.valueOf(0), Integer.valueOf(FRAME_SAMPLES)});
                } else if (jsLine != null && jsWrite != null && jsBuf != null) {
                    for (int i = 0; i < FRAME_SAMPLES; ++i) {
                        short s = outFrame[i];
                        jsBuf[i * 2] = (byte) (s & 0xFF);
                        jsBuf[i * 2 + 1] = (byte) ((s >> 8) & 0xFF);
                    }
                    jsWrite.invoke(jsLine, new Object[]{jsBuf, Integer.valueOf(0), Integer.valueOf(jsBuf.length)});
                } else if (mmapiAcc != null) {
                    System.arraycopy(outFrame, 0, mmapiAcc, mmapiAccLen, FRAME_SAMPLES);
                    mmapiAccLen += FRAME_SAMPLES;
                    if (mmapiAccLen >= mmapiAcc.length) {
                        playMmapiChunk(mmapiAcc, mmapiAccLen);
                        mmapiAccLen = 0;
                    }
                    try {
                        Thread.sleep(FRAME_MS - 5);
                    } catch (InterruptedException ie) {
                        break;
                    }
                }

                if (playRms >= SPEAKER_SILENCE_RMS) {
                    long tDone = System.currentTimeMillis();
                    lastSpeakerSoundMs = tDone;
                    markGlobalPlayback(tDone, peakSpeakerRms);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            synchronized (PLAY_LOCK) {
                playThreadRunning = false;
            }
            if (androidPlayer != null && androidClose != null) {
                try {
                    androidClose.invoke(null, new Object[]{androidPlayer});
                } catch (Throwable ignored) {
                }
            }
            if (gdxDev != null && gdxDispose != null) {
                try {
                    gdxDispose.invoke(gdxDev, new Object[0]);
                } catch (Throwable ignored) {
                }
            }
            if (jsLine != null) {
                try {
                    Class sdlCls = Class.forName("javax.sound.sampled.SourceDataLine");
                    sdlCls.getMethod("stop", new Class[0]).invoke(jsLine, new Object[0]);
                    sdlCls.getMethod("close", new Class[0]).invoke(jsLine, new Object[0]);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static void playMmapiChunk(short[] pcm, int count) {
        try {
            byte[] adpcm = VoiceChatManager.encodePcm16ToAdpcm(pcm, count, SAMPLE_RATE);
            byte[] wav = VoiceChatManager.decodeAdpcmToWav(adpcm);
            if (wav == null || wav.length < 44) return;
            final Player p = Manager.createPlayer(new ByteArrayInputStream(wav), "audio/x-wav");
            if (p != null) {
                p.realize();
                p.prefetch();
                p.start();
            }
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------------
    // Giao dien HUD sieu gon trong Phong cho & Trong tran
    // ------------------------------------------------------------------

    private static void computeHudLayout(boolean isBattle) {
        int sw = GameCanvas.var_int_b;
        int hudShift = GameCanvas.iosHudShift();
        spkBtnW = 18;
        spkBtnH = 17;
        micBtnW = 18;
        micBtnH = 17;
        scopeBtnW = 36;
        scopeBtnH = 17;
        hudW = spkBtnW + micBtnW + scopeBtnW + 8;
        hudH = 19;

        int chatW = (BoardScreen.var_javax_microedition_lcdui_Image_c != null)
                ? BoardScreen.var_javax_microedition_lcdui_Image_c.getWidth()
                : 18;
        if (isBattle) {
            // Trong tran: dat ngay ben phai icon chat (x=65, y=5+hudShift)
            hudX = GameCanvas.var_boolean_d ? (65 + chatW + 6) : 6;
            hudY = 4 + hudShift;
            // Neu man hinh qua hep cham la ban gio o giua thi tu dong lui sang phai
            if (hudX + hudW > (sw >> 1) - 18) {
                hudX = Math.max(4, sw - hudW - 24);
            }
        } else {
            // Trong phong cho: dat ngay ben phai icon chat (x=30, y=10+hudShift)
            hudX = GameCanvas.var_boolean_d ? (30 + chatW + 6) : 6;
            hudY = (GameCanvas.var_boolean_d ? 9 : 6) + hudShift;
        }
        if (hudX + hudW > sw - 4) {
            hudX = Math.max(4, sw - hudW - 4);
        }

        spkBtnX = hudX + 2;
        spkBtnY = hudY + 1;
        micBtnX = spkBtnX + spkBtnW + 2;
        micBtnY = hudY + 1;
        scopeBtnX = micBtnX + micBtnW + 2;
        scopeBtnY = hudY + 1;
    }

    public static void paintHud(Graphics g, boolean isBattle) {
        if (ArenaDuelHandler.isSpectating) {
            return;
        }
        computeHudLayout(isBattle);
        int tx = g.getTranslateX();
        int ty = g.getTranslateY();
        g.translate(-tx, -ty);
        g.setClip(0, 0, GameCanvas.var_int_b, GameCanvas.var_int_c);

        // Thanh nen bo goc phong cach Army 2
        g.setColor(0x102845);
        g.fillRoundRect(hudX, hudY, hudW, hudH, 5, 5);
        g.setColor(0x6A95BD);
        g.drawRoundRect(hudX, hudY, hudW - 1, hudH - 1, 5, 5);

        // 1. Nut Loa (Bat/Tat nghe)
        g.setColor(speakerEnabled ? 0x1D5C7A : 0x4A2228);
        g.fillRoundRect(spkBtnX, spkBtnY, spkBtnW, spkBtnH, 4, 4);
        g.setColor(speakerEnabled ? 0x4FC3F7 : 0xEF5350);
        g.drawRoundRect(spkBtnX, spkBtnY, spkBtnW - 1, spkBtnH - 1, 4, 4);
        paintSpeakerIcon(g, spkBtnX + spkBtnW / 2, spkBtnY + spkBtnH / 2, speakerEnabled);

        // 2. Nut Mic (Bat/Tat noi truc tiep)
        boolean pulse = micEnabled && selfTalking && ((hudAnimTick / 4) % 2 == 0);
        g.setColor(micEnabled ? (pulse ? 0x00C853 : 0x1E6B42) : 0x24496D);
        g.fillRoundRect(micBtnX, micBtnY, micBtnW, micBtnH, 4, 4);
        g.setColor(micEnabled ? 0x69F0AE : 0x90A4AE);
        g.drawRoundRect(micBtnX, micBtnY, micBtnW - 1, micBtnH - 1, 4, 4);
        paintMicIcon(g, micBtnX + micBtnW / 2, micBtnY + micBtnH / 2, micEnabled);

        // 3. Nut Chon kenh: Phong / Doi
        boolean isTeam = (voiceScope == SCOPE_TEAM);
        g.setColor(isTeam ? 0x1B5E20 : 0x2A537E);
        g.fillRoundRect(scopeBtnX, scopeBtnY, scopeBtnW, scopeBtnH, 4, 4);
        g.setColor(0xFFD889);
        g.drawRoundRect(scopeBtnX, scopeBtnY, scopeBtnW - 1, scopeBtnH - 1, 4, 4);
        FontRenderer.b.a(g, isTeam ? "\u0110\u1ed9i" : "Ph\u00f2ng", scopeBtnX + scopeBtnW / 2, scopeBtnY + 2, 2);

        // 4. Hien danh sach nguoi dang noi ngay ben duoi thanh Voice
        paintActiveSpeakers(g);

        g.translate(tx, ty);
    }

    private static void paintActiveSpeakers(Graphics g) {
        long now = System.currentTimeMillis();
        Vector names = new Vector();
        Vector isTeamFlags = new Vector();
        Vector isSelfFlags = new Vector();

        if (micEnabled && selfTalking) {
            String me = (TerrainMidlet.myInfo != null && TerrainMidlet.myInfo.var_java_lang_String_a != null)
                    ? TerrainMidlet.myInfo.var_java_lang_String_a
                    : "B\u1ea1n";
            names.addElement(me);
            isTeamFlags.addElement(voiceScope == SCOPE_TEAM ? Boolean.TRUE : Boolean.FALSE);
            isSelfFlags.addElement(Boolean.TRUE);
        }

        if (speakerEnabled) {
            synchronized (PLAY_LOCK) {
                Enumeration en = SPEAKERS.elements();
                while (en.hasMoreElements() && names.size() < 3) {
                    SpeakerStream st = (SpeakerStream) en.nextElement();
                    if (st != null && (now - st.lastPacketMs) <= SPEAKER_ACTIVE_TIMEOUT_MS) {
                        names.addElement(st.senderName);
                        isTeamFlags.addElement(st.scope == SCOPE_TEAM ? Boolean.TRUE : Boolean.FALSE);
                        isSelfFlags.addElement(Boolean.FALSE);
                    }
                }
            }
        }

        int py = hudY + hudH + 3;
        boolean alignRight = hudX > (GameCanvas.var_int_b >> 1);
        int rightEdge = hudX + hudW;
        for (int i = 0; i < names.size(); ++i) {
            String nm = (String) names.elementAt(i);
            boolean team = ((Boolean) isTeamFlags.elementAt(i)).booleanValue();
            boolean self = ((Boolean) isSelfFlags.elementAt(i)).booleanValue();
            String label = nm;
            if (label.length() > 11) {
                label = label.substring(0, 10) + "..";
            }
            int tw = FontRenderer.e.a(label);
            int pw = tw + 18;
            int px = alignRight ? Math.max(4, rightEdge - pw) : hudX;
            g.setColor(0x0D2138);
            g.fillRoundRect(px, py, pw, 14, 4, 4);
            g.setColor(self ? 0xFFD889 : (team ? 0x69F0AE : 0x4FC3F7));
            g.drawRoundRect(px, py, pw - 1, 13, 4, 4);

            // Song am dong nho ben trai ten
            int wcx = px + 6;
            int wcy = py + 7;
            int activeWave = 1 + ((hudAnimTick / 4 + i) % 2);
            g.fillRect(wcx - 1, wcy - 1, 2, 2);
            g.drawArc(wcx - 3, wcy - 3, 6, 6, -45, 90);
            if (activeWave >= 2) {
                g.drawArc(wcx - 5, wcy - 5, 10, 10, -45, 90);
            }
            (self ? FontRenderer.c : FontRenderer.e).a(g, label, px + 14, py + 1, 0);
            py += 16;
        }
    }

    private static void paintSpeakerIcon(Graphics g, int cx, int cy, boolean on) {
        g.setColor(0xFFFFFF);
        g.fillRect(cx - 5, cy - 2, 3, 5);
        g.fillRect(cx - 2, cy - 4, 2, 9);
        if (on) {
            g.setColor(0x4FC3F7);
            g.drawArc(cx - 1, cy - 3, 5, 6, -50, 100);
            g.drawArc(cx + 1, cy - 5, 6, 10, -50, 100);
        } else {
            g.setColor(0xFF5252);
            g.drawLine(cx + 1, cy - 3, cx + 6, cy + 3);
            g.drawLine(cx + 6, cy - 3, cx + 1, cy + 3);
        }
    }

    private static void paintMicIcon(Graphics g, int cx, int cy, boolean on) {
        g.setColor(0xFFFFFF);
        g.fillRoundRect(cx - 2, cy - 5, 5, 7, 3, 3);
        g.drawArc(cx - 4, cy - 3, 8, 7, 180, 180);
        g.drawLine(cx, cy + 4, cx, cy + 6);
        g.drawLine(cx - 2, cy + 6, cx + 2, cy + 6);
        if (!on) {
            g.setColor(0xFF5252);
            g.drawLine(cx - 5, cy - 5, cx + 5, cy + 5);
        }
    }

    /** Xu ly cham nut Loa / Mic / Phong-Doi. Tra ve true neu da an su kien cham. */
    public static boolean handleTouch(boolean isBattle) {
        if (ArenaDuelHandler.isSpectating) {
            return false;
        }
        computeHudLayout(isBattle);
        int px = GameCanvas.f;
        int py = GameCanvas.g;
        boolean insideHud = px >= hudX - 3 && px < hudX + hudW + 3 && py >= hudY - 3 && py < hudY + hudH + 3;
        if (!insideHud) {
            return false;
        }
        if (GameCanvas.var_boolean_c) {
            GameCanvas.var_boolean_c = false;
            if (px >= spkBtnX - 2 && px < spkBtnX + spkBtnW + 2) {
                toggleSpeaker();
                return true;
            }
            if (px >= micBtnX - 2 && px < micBtnX + micBtnW + 2) {
                toggleMic();
                return true;
            }
            if (px >= scopeBtnX - 2 && px < scopeBtnX + scopeBtnW + 2) {
                toggleScope();
                return true;
            }
            return true;
        }
        // Chan cham giu tren HUD de khong bi tinh la keo ngam ban trong tran
        return GameCanvas.var_boolean_b;
    }

    // ------------------------------------------------------------------
    // Giai nen IMA-ADPCM 4-bit -> PCM 16-bit (khong qua WAV header)
    // ------------------------------------------------------------------

    public static short[] decodeAdpcmToPcm16(byte[] adpcm) {
        if (adpcm == null || adpcm.length < 10
                || adpcm[0] != 'A' || adpcm[1] != 'D' || adpcm[2] != 'P' || adpcm[3] != '1') {
            return null;
        }
        int count = ((adpcm[6] & 0xFF) << 24)
                | ((adpcm[7] & 0xFF) << 16)
                | ((adpcm[8] & 0xFF) << 8)
                | (adpcm[9] & 0xFF);
        int maxCount = (adpcm.length - 10) * 2;
        if (count <= 0 || count > maxCount) {
            count = maxCount;
        }
        if (count > SAMPLE_RATE * 2) {
            count = SAMPLE_RATE * 2;
        }

        short[] pcm = new short[count];
        int predictor = 0;
        int stepIndex = 0;
        int inPos = 10;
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

            pcm[i] = (short) predictor;
        }
        return pcm;
    }

    private static int computeRms(short[] buf, int len) {
        if (buf == null || len <= 0) return 0;
        long sum = 0L;
        for (int i = 0; i < len; ++i) {
            int v = buf[i];
            sum += (long) v * v;
        }
        return (int) Math.sqrt((double) (sum / len));
    }
}
