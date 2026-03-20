package company.eldencall.recognizer;

import io.github.givimad.whisperjni.WhisperContext;
import io.github.givimad.whisperjni.WhisperFullParams;
import io.github.givimad.whisperjni.WhisperJNI;
import io.github.givimad.whisperjni.WhisperSamplingStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 基于 Whisper.cpp 的本地离线语音识别器
 * <p>
 * 使用 whisper-jni 库调用本地 whisper.cpp 模型，实现无需网络的中文语音识别。
 * 支持的模型文件格式为 GGML（.bin），可从 HuggingFace 下载。
 * </p>
 *
 * <p>推荐模型（按精度/速度权衡排序）：</p>
 * <ul>
 *   <li>ggml-tiny.bin    (~75MB)  - 速度最快，精度较低</li>
 *   <li>ggml-base.bin    (~142MB) - 速度与精度均衡（推荐）</li>
 *   <li>ggml-small.bin   (~466MB) - 精度较高</li>
 *   <li>ggml-medium.bin  (~1.5GB) - 精度高，需要较多内存</li>
 *   <li>ggml-large-v3.bin (~3GB) - 精度最高，需要大量内存</li>
 * </ul>
 */
@Slf4j
@Component
public class WhisperRecognizer {

    /**
     * Whisper 模型文件路径，可在 application.properties 中配置。
     * 默认路径为当前目录下的 models/ggml-base.bin。
     */
    @Value("${eldencall.whisper.model-path:models/ggml-base.bin}")
    private String modelPath;

    /**
     * 识别语言，默认为中文（zh）。
     * 设置为 "auto" 可自动检测语言。
     */
    @Value("${eldencall.whisper.language:zh}")
    private String language;

    /**
     * 识别线程数，默认为 4。
     * 建议设置为 CPU 核心数的一半。
     */
    @Value("${eldencall.whisper.threads:4}")
    private int threads;

    private WhisperJNI whisper;
    private WhisperContext whisperContext;
    private boolean initialized = false;

    /**
     * 在 Spring 容器启动后初始化 Whisper 模型。
     * 若模型文件不存在，则打印下载说明并跳过初始化。
     */
    @PostConstruct
    public void init() {
        try {
            Path modelFile = Paths.get(modelPath);
            if (!Files.exists(modelFile)) {
                log.warn("Whisper 模型文件未找到：{}", modelFile.toAbsolutePath());
                log.warn("请按照 README 说明下载模型文件后重新启动。");
                log.warn("快速下载命令（需要 curl）：");
                log.warn("  mkdir -p models && curl -L -o models/ggml-base.bin " +
                        "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin");
                return;
            }

            log.info("正在加载 Whisper 模型：{}", modelFile.toAbsolutePath());
            WhisperJNI.loadLibrary();
            // 禁用 whisper.cpp 的控制台日志输出，避免干扰应用日志
            WhisperJNI.setLibraryLogger(null);

            whisper = new WhisperJNI();
            whisperContext = whisper.init(modelFile);

            if (whisperContext == null) {
                log.error("Whisper 模型加载失败，请检查模型文件是否完整。");
                return;
            }

            initialized = true;
            log.info("Whisper 模型加载成功，语言设置：{}，线程数：{}", language, threads);

        } catch (IOException e) {
            log.error("Whisper 库加载失败：{}", e.getMessage(), e);
        }
    }

    /**
     * 对给定的音频浮点数组进行语音识别，返回识别文本。
     * <p>
     * 输入音频必须为 16kHz 单声道 PCM，值域为 [-1.0, 1.0]。
     * </p>
     *
     * @param audioSamples 归一化的浮点音频采样数组（16kHz 单声道）
     * @return 识别出的文本字符串；若识别失败则返回空字符串
     */
    public String recognize(float[] audioSamples) {
        if (!initialized) {
            log.error("Whisper 识别器未初始化，请先确保模型文件存在并重启应用。");
            return "";
        }
        if (audioSamples == null || audioSamples.length == 0) {
            log.warn("输入音频数据为空，跳过识别。");
            return "";
        }

        try {
            WhisperFullParams params = new WhisperFullParams(WhisperSamplingStrategy.GREEDY);
            params.language = language;
            params.nThreads = threads;
            // 禁用时间戳，只获取纯文本
            params.printTimestamps = false;
            // 禁用进度打印
            params.printProgress = false;
            // 禁用特殊 token 打印（如 [BLANK_AUDIO]）
            params.printSpecial = false;
            // 禁用实时打印
            params.printRealtime = false;

            log.debug("开始识别，音频长度：{} 帧（约 {:.1f} 秒）",
                    audioSamples.length, audioSamples.length / 16000.0f);

            int result = whisper.full(whisperContext, params, audioSamples, audioSamples.length);
            if (result != 0) {
                log.error("Whisper 识别失败，错误码：{}", result);
                return "";
            }

            int segmentCount = whisper.fullNSegments(whisperContext);
            if (segmentCount == 0) {
                log.debug("未识别到任何语音内容。");
                return "";
            }

            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < segmentCount; i++) {
                String segmentText = whisper.fullGetSegmentText(whisperContext, i);
                if (segmentText != null) {
                    sb.append(segmentText.trim());
                }
            }

            String recognizedText = sb.toString().trim();
            log.info("识别结果：「{}」", recognizedText);
            return recognizedText;

        } catch (Exception e) {
            log.error("语音识别过程中发生异常：{}", e.getMessage(), e);
            return "";
        }
    }

    /**
     * 判断识别器是否已成功初始化。
     *
     * @return 若已初始化则返回 true
     */
    public boolean isInitialized() {
        return initialized;
    }

    /**
     * 在 Spring 容器关闭时释放 Whisper 上下文占用的本地内存。
     */
    @PreDestroy
    public void destroy() {
        if (whisperContext != null) {
            try {
                whisperContext.close();
                log.info("Whisper 上下文已释放。");
            } catch (Exception e) {
                log.warn("释放 Whisper 上下文时出现异常：{}", e.getMessage());
            }
        }
    }
}
