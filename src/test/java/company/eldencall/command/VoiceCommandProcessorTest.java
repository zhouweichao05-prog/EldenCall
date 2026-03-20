package company.eldencall.command;

import company.eldencall.keyboard.KeyboardController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

/**
 * VoiceCommandProcessor 单元测试
 * <p>
 * 使用 Mockito 模拟 KeyboardController，验证语音命令到键盘操作的映射逻辑。
 * </p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("语音命令处理器测试")
class VoiceCommandProcessorTest {

    @Mock
    private KeyboardController keyboardController;

    @InjectMocks
    private VoiceCommandProcessor processor;

    @BeforeEach
    void setUp() {
        processor.initCommandMap();
    }

    @Test
    @DisplayName("识别「回车」应触发 pressEnter()")
    void testEnterCommand() {
        processor.process("回车");
        verify(keyboardController, times(1)).pressEnter();
        verifyNoMoreInteractions(keyboardController);
    }

    @Test
    @DisplayName("识别「换行」应触发 pressEnter()")
    void testNewlineCommand() {
        processor.process("换行");
        verify(keyboardController, times(1)).pressEnter();
    }

    @Test
    @DisplayName("识别「退格」应触发 pressBackspace()")
    void testBackspaceCommand() {
        processor.process("退格");
        verify(keyboardController, times(1)).pressBackspace();
    }

    @Test
    @DisplayName("识别「取消」应触发 pressEscape()")
    void testEscapeCommand() {
        processor.process("取消");
        verify(keyboardController, times(1)).pressEscape();
    }

    @Test
    @DisplayName("识别「全选」应触发 selectAll()")
    void testSelectAllCommand() {
        processor.process("全选");
        verify(keyboardController, times(1)).selectAll();
    }

    @Test
    @DisplayName("识别「复制」应触发 copy()")
    void testCopyCommand() {
        processor.process("复制");
        verify(keyboardController, times(1)).copy();
    }

    @Test
    @DisplayName("识别「粘贴」应触发 paste()")
    void testPasteCommand() {
        processor.process("粘贴");
        verify(keyboardController, times(1)).paste();
    }

    @Test
    @DisplayName("识别「撤销」应触发 undo()")
    void testUndoCommand() {
        processor.process("撤销");
        verify(keyboardController, times(1)).undo();
    }

    @Test
    @DisplayName("识别「保存」应触发 save()")
    void testSaveCommand() {
        processor.process("保存");
        verify(keyboardController, times(1)).save();
    }

    @Test
    @DisplayName("识别「切换窗口」应触发 switchWindow()")
    void testSwitchWindowCommand() {
        processor.process("切换窗口");
        verify(keyboardController, times(1)).switchWindow();
    }

    @Test
    @DisplayName("普通文本应触发 typeText()")
    void testPlainTextInput() {
        String text = "你好，世界！";
        processor.process(text);
        verify(keyboardController, times(1)).typeText(text);
    }

    @Test
    @DisplayName("包含命令关键词的句子应触发对应命令")
    void testCommandInSentence() {
        // 句子中包含「保存」关键词
        processor.process("请帮我保存文件");
        verify(keyboardController, times(1)).save();
    }

    @Test
    @DisplayName("空字符串不应触发任何操作")
    void testEmptyInput() {
        processor.process("");
        verifyNoInteractions(keyboardController);
    }

    @Test
    @DisplayName("null 不应触发任何操作")
    void testNullInput() {
        processor.process(null);
        verifyNoInteractions(keyboardController);
    }

    @Test
    @DisplayName("Whisper 幻觉输出应被过滤，不触发任何操作")
    void testBlankAudioFilter() {
        processor.process("[BLANK_AUDIO]");
        verifyNoInteractions(keyboardController);
    }
}
