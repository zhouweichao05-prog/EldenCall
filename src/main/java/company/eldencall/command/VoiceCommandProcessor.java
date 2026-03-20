package company.eldencall.command;

import company.eldencall.keyboard.KeyboardController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 语音命令处理器
 * <p>
 * 负责将 Whisper 识别出的中文文本解析为具体的键盘操作。
 * 处理逻辑分为两个层次：
 * </p>
 * <ol>
 *   <li><b>命令匹配</b>：若识别文本与预定义的命令关键词完全匹配或包含关键词，
 *       则执行对应的快捷键操作（如"回车"→按下 Enter 键）。</li>
 *   <li><b>文本输入</b>：若识别文本不匹配任何命令，则将其作为普通文本输入到当前焦点窗口。</li>
 * </ol>
 *
 * <p>命令关键词表支持在此类中扩展，也可通过 {@code application.properties} 中的
 * {@code eldencall.commands.*} 属性进行自定义配置（详见 README）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VoiceCommandProcessor {

    private final KeyboardController keyboardController;

    /**
     * 命令关键词映射表：语音关键词 → 对应动作。
     * 使用 LinkedHashMap 保证匹配顺序，优先级从高到低。
     */
    private final Map<String, VoiceAction> commandMap = new LinkedHashMap<>();

    /**
     * 初始化内置命令关键词表。
     * 关键词匹配采用"包含"策略，即识别文本中只要包含关键词即可触发对应动作。
     */
    @PostConstruct
    public void initCommandMap() {
        // ── 编辑操作 ──────────────────────────────────────────────
        commandMap.put("回车", VoiceAction.PRESS_ENTER);
        commandMap.put("换行", VoiceAction.PRESS_ENTER);
        commandMap.put("确认", VoiceAction.PRESS_ENTER);
        commandMap.put("退格", VoiceAction.PRESS_BACKSPACE);
        commandMap.put("删除", VoiceAction.PRESS_BACKSPACE);
        commandMap.put("取消", VoiceAction.PRESS_ESCAPE);
        commandMap.put("退出", VoiceAction.PRESS_ESCAPE);

        // ── 剪贴板操作 ────────────────────────────────────────────
        commandMap.put("全选", VoiceAction.SELECT_ALL);
        commandMap.put("复制", VoiceAction.COPY);
        commandMap.put("粘贴", VoiceAction.PASTE);
        commandMap.put("撤销", VoiceAction.UNDO);
        commandMap.put("保存", VoiceAction.SAVE);

        // ── 窗口操作 ──────────────────────────────────────────────
        commandMap.put("切换窗口", VoiceAction.SWITCH_WINDOW);
        commandMap.put("切换应用", VoiceAction.SWITCH_WINDOW);

        // ── 过滤噪音 ──────────────────────────────────────────────
        // 以下内容通常是 Whisper 在静音或噪音时产生的幻觉输出，应忽略
        commandMap.put("[空白音频]", VoiceAction.NONE);
        commandMap.put("[BLANK_AUDIO]", VoiceAction.NONE);
        commandMap.put("(空)", VoiceAction.NONE);

        log.info("命令关键词表初始化完成，共 {} 条规则。", commandMap.size());
    }

    /**
     * 处理识别结果：解析文本并执行对应的键盘操作。
     *
     * @param recognizedText Whisper 识别出的原始文本
     */
    public void process(String recognizedText) {
        if (recognizedText == null || recognizedText.isBlank()) {
            log.debug("识别结果为空，跳过处理。");
            return;
        }

        String trimmed = recognizedText.trim();
        log.info("处理语音指令：「{}」", trimmed);

        // 遍历命令表，查找匹配的关键词
        for (Map.Entry<String, VoiceAction> entry : commandMap.entrySet()) {
            if (trimmed.contains(entry.getKey())) {
                VoiceAction action = entry.getValue();
                log.info("匹配到命令关键词「{}」→ 执行动作：{}", entry.getKey(), action);
                executeAction(action, trimmed);
                return;
            }
        }

        // 未匹配任何命令，作为普通文本输入
        log.info("未匹配命令，作为文本输入：「{}」", trimmed);
        keyboardController.typeText(trimmed);
    }

    /**
     * 根据动作枚举执行对应的键盘操作。
     *
     * @param action       要执行的动作
     * @param originalText 原始识别文本（TYPE_TEXT 动作时使用）
     */
    private void executeAction(VoiceAction action, String originalText) {
        switch (action) {
            case TYPE_TEXT:
                keyboardController.typeText(originalText);
                break;
            case PRESS_ENTER:
                keyboardController.pressEnter();
                break;
            case PRESS_BACKSPACE:
                keyboardController.pressBackspace();
                break;
            case PRESS_ESCAPE:
                keyboardController.pressEscape();
                break;
            case SELECT_ALL:
                keyboardController.selectAll();
                break;
            case COPY:
                keyboardController.copy();
                break;
            case PASTE:
                keyboardController.paste();
                break;
            case UNDO:
                keyboardController.undo();
                break;
            case SAVE:
                keyboardController.save();
                break;
            case SWITCH_WINDOW:
                keyboardController.switchWindow();
                break;
            case NONE:
                log.debug("动作为 NONE，不执行任何键盘操作。");
                break;
            default:
                log.warn("未知动作类型：{}，跳过执行。", action);
        }
    }

    /**
     * 动态添加自定义命令关键词。
     * 可在运行时通过此方法扩展命令表，无需重启应用。
     *
     * @param keyword 触发关键词（中文或英文）
     * @param action  对应的动作
     */
    public void addCommand(String keyword, VoiceAction action) {
        commandMap.put(keyword, action);
        log.info("已添加自定义命令：「{}」→ {}", keyword, action);
    }

    /**
     * 获取当前命令关键词表的只读视图。
     *
     * @return 命令映射表（不可修改）
     */
    public Map<String, VoiceAction> getCommandMap() {
        return java.util.Collections.unmodifiableMap(commandMap);
    }
}
