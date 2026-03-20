package company.eldencall;

import company.eldencall.audio.AudioRecorder;
import company.eldencall.command.VoiceCommandProcessor;
import company.eldencall.recognizer.WhisperRecognizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sound.sampled.LineUnavailableException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 语音监听服务
 * <p>
 * 整合 {@link AudioRecorder}、{@link WhisperRecognizer} 和 {@link VoiceCommandProcessor}，
 * 提供完整的"录音 → 识别 → 执行"流水线。
 * </p>
 *
 * <p>支持两种工作模式：</p>
 * <ul>
 *   <li><b>单次模式</b>：调用 {@link #listenOnce()} 录制一段音频并处理，适合按键触发场景。</li>
 *   <li><b>持续模式</b>：调用 {@link #startContinuousListening()} 循环录制，
 *       每段录音结束后立即识别并执行，适合免提语音控制场景。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VoiceListenerService {

    private final AudioRecorder audioRecorder;
    private final WhisperRecognizer whisperRecognizer;
    private final VoiceCommandProcessor commandProcessor;

    /**
     * 每次录音的时长（毫秒），可在 application.properties 中配置。
     * 默认 5000ms（5 秒）。
     */
    @Value("${eldencall.recording.duration-ms:5000}")
    private int recordingDurationMs;

    /**
     * 持续监听模式下，两次录音之间的间隔（毫秒）。
     * 默认 200ms，避免 CPU 空转。
     */
    @Value("${eldencall.recording.interval-ms:200}")
    private int recordingIntervalMs;

    private final AtomicBoolean continuousRunning = new AtomicBoolean(false);
    private Thread listeningThread;

    /**
     * 单次录音并处理。
     * <p>
     * 录制 {@code eldencall.recording.duration-ms} 毫秒的音频，
     * 然后进行识别并执行对应的键盘操作。
     * </p>
     *
     * @return 识别出的文本内容；若识别失败则返回空字符串
     */
    public String listenOnce() {
        if (!whisperRecognizer.isInitialized()) {
            log.error("Whisper 识别器未就绪，请先下载模型文件。");
            return "";
        }
        if (!audioRecorder.isMicrophoneAvailable()) {
            log.error("未检测到可用的麦克风设备。");
            return "";
        }

        try {
            log.info("开始单次录音（{}ms）...", recordingDurationMs);
            float[] samples = audioRecorder.recordAsFloat(recordingDurationMs);
            String text = whisperRecognizer.recognize(samples);
            if (!text.isEmpty()) {
                commandProcessor.process(text);
            }
            return text;
        } catch (LineUnavailableException e) {
            log.error("麦克风不可用：{}", e.getMessage());
            return "";
        }
    }

    /**
     * 启动持续监听模式，在后台线程中循环录音并处理。
     * <p>
     * 调用 {@link #stopContinuousListening()} 可停止监听。
     * 若已在运行，则此方法不做任何操作。
     * </p>
     */
    public void startContinuousListening() {
        if (continuousRunning.get()) {
            log.warn("持续监听已在运行中，忽略重复启动请求。");
            return;
        }
        if (!whisperRecognizer.isInitialized()) {
            log.error("Whisper 识别器未就绪，无法启动持续监听。");
            return;
        }
        if (!audioRecorder.isMicrophoneAvailable()) {
            log.error("未检测到可用的麦克风，无法启动持续监听。");
            return;
        }

        continuousRunning.set(true);
        listeningThread = new Thread(() -> {
            log.info("持续监听模式已启动，每段录音时长：{}ms，间隔：{}ms",
                    recordingDurationMs, recordingIntervalMs);
            log.info("按 Ctrl+C 或调用 stopContinuousListening() 可停止监听。");

            while (continuousRunning.get()) {
                try {
                    float[] samples = audioRecorder.recordAsFloat(recordingDurationMs);
                    String text = whisperRecognizer.recognize(samples);
                    if (!text.isEmpty()) {
                        commandProcessor.process(text);
                    }

                    if (recordingIntervalMs > 0) {
                        Thread.sleep(recordingIntervalMs);
                    }
                } catch (LineUnavailableException e) {
                    log.error("录音失败，停止持续监听：{}", e.getMessage());
                    continuousRunning.set(false);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.info("持续监听线程被中断。");
                    continuousRunning.set(false);
                }
            }
            log.info("持续监听已停止。");
        }, "voice-listener-thread");

        listeningThread.setDaemon(true);
        listeningThread.start();
    }

    /**
     * 停止持续监听模式。
     */
    public void stopContinuousListening() {
        if (!continuousRunning.get()) {
            log.debug("持续监听未在运行，无需停止。");
            return;
        }
        continuousRunning.set(false);
        audioRecorder.stopRecording();
        if (listeningThread != null) {
            listeningThread.interrupt();
        }
        log.info("持续监听停止请求已发送。");
    }

    /**
     * 判断持续监听是否正在运行。
     *
     * @return 若正在运行则返回 true
     */
    public boolean isContinuousListening() {
        return continuousRunning.get();
    }
}
