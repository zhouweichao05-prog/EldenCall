package company.eldencall.command;

/**
 * 语音命令动作枚举
 * <p>
 * 定义所有可通过语音触发的键盘操作类型。
 * 每个枚举值对应一种具体的键盘行为，由 {@link VoiceCommandProcessor} 负责执行。
 * </p>
 */
public enum VoiceAction {

    /**
     * 将识别的文本内容直接输入到当前焦点窗口（通过剪贴板粘贴）。
     * 这是默认动作，当语音内容不匹配任何命令关键词时触发。
     */
    TYPE_TEXT,

    /** 按下回车键 */
    PRESS_ENTER,

    /** 按下退格键（删除一个字符） */
    PRESS_BACKSPACE,

    /** 按下 Escape 键 */
    PRESS_ESCAPE,

    /** 全选（Ctrl+A） */
    SELECT_ALL,

    /** 复制（Ctrl+C） */
    COPY,

    /** 粘贴（Ctrl+V） */
    PASTE,

    /** 撤销（Ctrl+Z） */
    UNDO,

    /** 保存（Ctrl+S） */
    SAVE,

    /** 切换窗口（Alt+Tab） */
    SWITCH_WINDOW,

    /** 不执行任何操作（用于过滤噪音或无效识别结果） */
    NONE
}
