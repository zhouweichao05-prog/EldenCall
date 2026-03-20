package company.eldencall.audio;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AudioRecorder 单元测试
 * <p>
 * 主要测试 PCM 字节数组到 float[] 的转换逻辑，
 * 不依赖真实麦克风设备，可在 CI 环境中运行。
 * </p>
 */
@DisplayName("音频录制器测试")
class AudioRecorderTest {

    private AudioRecorder audioRecorder;

    @BeforeEach
    void setUp() {
        audioRecorder = new AudioRecorder();
    }

    @Test
    @DisplayName("PCM 转 float：静音（全零）应转换为全零浮点数组")
    void testConvertSilencePcmToFloat() {
        byte[] silencePcm = new byte[16]; // 8 个 16bit 样本，全为 0
        float[] result = audioRecorder.convertPcmToFloat(silencePcm);

        assertEquals(8, result.length);
        for (float sample : result) {
            assertEquals(0.0f, sample, 1e-6f);
        }
    }

    @Test
    @DisplayName("PCM 转 float：最大正值（32767）应接近 1.0")
    void testConvertMaxPositivePcmToFloat() {
        ByteBuffer buffer = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putShort(Short.MAX_VALUE); // 32767
        float[] result = audioRecorder.convertPcmToFloat(buffer.array());

        assertEquals(1, result.length);
        assertEquals(32767.0f / 32768.0f, result[0], 1e-6f);
        assertTrue(result[0] < 1.0f);
        assertTrue(result[0] > 0.99f);
    }

    @Test
    @DisplayName("PCM 转 float：最小负值（-32768）应等于 -1.0")
    void testConvertMinNegativePcmToFloat() {
        ByteBuffer buffer = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putShort(Short.MIN_VALUE); // -32768
        float[] result = audioRecorder.convertPcmToFloat(buffer.array());

        assertEquals(1, result.length);
        assertEquals(-1.0f, result[0], 1e-6f);
    }

    @Test
    @DisplayName("PCM 转 float：字节数组长度应为样本数的 2 倍")
    void testConvertPcmLengthRelation() {
        byte[] pcm = new byte[100]; // 50 个样本
        float[] result = audioRecorder.convertPcmToFloat(pcm);
        assertEquals(50, result.length);
    }

    @Test
    @DisplayName("PCM 转 float：空数组应返回空浮点数组")
    void testConvertEmptyPcmToFloat() {
        float[] result = audioRecorder.convertPcmToFloat(new byte[0]);
        assertEquals(0, result.length);
    }

    @Test
    @DisplayName("初始状态：isRecording() 应返回 false")
    void testInitialRecordingState() {
        assertFalse(audioRecorder.isRecording());
    }
}
