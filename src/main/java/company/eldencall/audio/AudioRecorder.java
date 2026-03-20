package company.eldencall.audio;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sound.sampled.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 音频录制器
 * <p>
 * 使用 Java Sound API 从系统默认麦克风录制音频。
 * Whisper 模型要求输入为 16kHz、单声道、32位浮点 PCM 格式。
 * 本类录制 16kHz 单声道 16bit PCM，再转换为 float[] 供 Whisper 使用。
 * </p>
 */
@Slf4j
@Component
public class AudioRecorder {

    /** Whisper 要求的采样率：16000 Hz */
    private static final float SAMPLE_RATE = 16000f;
    /** 采样位深：16 bit */
    private static final int SAMPLE_SIZE_BITS = 16;
    /** 单声道 */
    private static final int CHANNELS = 1;
    /** 有符号 PCM */
    private static final boolean SIGNED = true;
    /** 小端字节序 */
    private static final boolean BIG_ENDIAN = false;

    private final AudioFormat audioFormat;
    private TargetDataLine targetDataLine;
    private final AtomicBoolean recording = new AtomicBoolean(false);

    public AudioRecorder() {
        this.audioFormat = new AudioFormat(
                SAMPLE_RATE, SAMPLE_SIZE_BITS, CHANNELS, SIGNED, BIG_ENDIAN
        );
    }

    /**
     * 检查当前系统是否有可用的麦克风输入设备。
     *
     * @return 若有可用麦克风则返回 true
     */
    public boolean isMicrophoneAvailable() {
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, audioFormat);
        return AudioSystem.isLineSupported(info);
    }

    /**
     * 开始录音，并在后台线程中持续采集音频数据。
     * 录音结果通过回调接口 {@link AudioDataCallback} 返回。
     *
     * @param durationMs 录音时长（毫秒），超过该时长后自动停止
     * @return 录制的原始 PCM 字节数组
     * @throws LineUnavailableException 若麦克风不可用
     */
    public byte[] recordPcmBytes(int durationMs) throws LineUnavailableException {
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, audioFormat);
        if (!AudioSystem.isLineSupported(info)) {
            throw new LineUnavailableException("当前系统不支持所需的音频输入格式（16kHz 单声道）");
        }

        targetDataLine = (TargetDataLine) AudioSystem.getLine(info);
        targetDataLine.open(audioFormat);
        targetDataLine.start();
        recording.set(true);

        log.info("开始录音，时长 {} 毫秒...", durationMs);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        long startTime = System.currentTimeMillis();

        try {
            while (recording.get() && (System.currentTimeMillis() - startTime) < durationMs) {
                int bytesRead = targetDataLine.read(buffer, 0, buffer.length);
                if (bytesRead > 0) {
                    out.write(buffer, 0, bytesRead);
                }
            }
        } finally {
            stopRecording();
        }

        log.info("录音结束，共采集 {} 字节", out.size());
        return out.toByteArray();
    }

    /**
     * 停止当前正在进行的录音。
     */
    public void stopRecording() {
        recording.set(false);
        if (targetDataLine != null && targetDataLine.isOpen()) {
            targetDataLine.stop();
            targetDataLine.close();
            log.debug("麦克风已关闭");
        }
    }

    /**
     * 将 16bit 有符号小端 PCM 字节数组转换为 Whisper 所需的 float[] 格式。
     * <p>
     * 转换公式：float_sample = short_sample / 32768.0f，将值归一化到 [-1.0, 1.0]。
     * </p>
     *
     * @param pcmBytes 原始 PCM 字节数组
     * @return 归一化的浮点采样数组
     */
    public float[] convertPcmToFloat(byte[] pcmBytes) {
        int sampleCount = pcmBytes.length / 2; // 每个 16bit 样本占 2 字节
        float[] samples = new float[sampleCount];
        ByteBuffer buffer = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < sampleCount; i++) {
            samples[i] = buffer.getShort() / 32768.0f;
        }
        return samples;
    }

    /**
     * 录音并直接返回 Whisper 所需的 float[] 格式音频数据。
     *
     * @param durationMs 录音时长（毫秒）
     * @return 归一化的浮点采样数组
     * @throws LineUnavailableException 若麦克风不可用
     */
    public float[] recordAsFloat(int durationMs) throws LineUnavailableException {
        byte[] pcmBytes = recordPcmBytes(durationMs);
        return convertPcmToFloat(pcmBytes);
    }

    /**
     * 判断当前是否正在录音。
     *
     * @return 若正在录音则返回 true
     */
    public boolean isRecording() {
        return recording.get();
    }
}
