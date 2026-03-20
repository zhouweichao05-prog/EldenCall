package company.eldencall.keyboard;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;

/**
 * 键盘控制器
 * <p>
 * 基于 {@link java.awt.Robot} 实现系统级键盘事件模拟。
 * 支持两种操作模式：
 * <ol>
 *   <li><b>文本输入模式</b>：将识别的中文文本通过系统剪贴板粘贴到当前焦点窗口。
 *       这是支持中文输入的唯一可靠方式，因为 Robot.keyPress() 无法直接输入 Unicode 字符。</li>
 *   <li><b>快捷键模式</b>：模拟组合键（如 Ctrl+C、Alt+F4 等），用于控制应用程序。</li>
 * </ol>
 * </p>
 *
 * <p><b>关于 headless 问题</b>：Spring Boot 默认将 {@code java.awt.headless} 设为 {@code true}，
 * 导致 {@link Robot} 无法初始化。本类在 {@link PostConstruct} 阶段主动将其重置为 {@code false}，
 * 确保在 Windows/macOS/Linux 桌面环境下均可正常使用。</p>
 */
@Slf4j
@Component
public class KeyboardController {

    /**
     * 每次按键事件之间的延迟（毫秒），避免事件发送过快导致丢失。
     */
    @Value("${eldencall.keyboard.key-delay-ms:50}")
    private int keyDelayMs;

    /**
     * 粘贴操作前的等待时间（毫秒），确保剪贴板内容已就绪。
     */
    @Value("${eldencall.keyboard.paste-delay-ms:100}")
    private int pasteDelayMs;

    private Robot robot;

    @PostConstruct
    public void init() {
        // Spring Boot 会将 java.awt.headless 设为 true，导致 Robot 初始化失败。
        // 本项目运行在桌面环境，需要主动将其设为 false。
        System.setProperty("java.awt.headless", "false");

        try {
            robot = new Robot();
            robot.setAutoDelay(keyDelayMs);
            robot.setAutoWaitForIdle(true);
            log.info("键盘控制器初始化成功，按键延迟：{} ms", keyDelayMs);
        } catch (AWTException e) {
            log.error("Robot 初始化失败：{}。请确认当前运行环境有图形显示（非纯服务器/SSH无桌面环境）。", e.getMessage());
        }
    }

    /**
     * 将文本内容输入到当前焦点窗口。
     * <p>
     * 实现原理：先将文本写入系统剪贴板，再模拟 Ctrl+V 粘贴。
     * 此方法支持任意 Unicode 字符，包括中文、日文、特殊符号等。
     * </p>
     *
     * @param text 要输入的文本内容
     */
    public void typeText(String text) {
        if (robot == null) {
            log.error("Robot 未初始化，无法执行文本输入。");
            return;
        }
        if (text == null || text.isEmpty()) {
            log.warn("输入文本为空，跳过操作。");
            return;
        }

        try {
            // 将文本写入系统剪贴板
            StringSelection selection = new StringSelection(text);
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
            log.debug("已将文本写入剪贴板：「{}」", text);

            // 等待剪贴板就绪
            Thread.sleep(pasteDelayMs);

            // 模拟 Ctrl+V 粘贴
            robot.keyPress(KeyEvent.VK_CONTROL);
            robot.keyPress(KeyEvent.VK_V);
            robot.keyRelease(KeyEvent.VK_V);
            robot.keyRelease(KeyEvent.VK_CONTROL);

            log.info("文本输入完成：「{}」", text);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("文本输入被中断。");
        }
    }

    /**
     * 模拟按下并释放单个按键。
     *
     * @param keyCode {@link KeyEvent} 中定义的虚拟键码，例如 {@code KeyEvent.VK_ENTER}
     */
    public void pressKey(int keyCode) {
        if (robot == null) {
            log.error("Robot 未初始化，无法执行按键操作。");
            return;
        }
        robot.keyPress(keyCode);
        robot.keyRelease(keyCode);
        log.debug("按键：{}", KeyEvent.getKeyText(keyCode));
    }

    /**
     * 模拟组合键（最多支持 4 个修饰键 + 1 个主键）。
     * <p>
     * 示例：{@code pressCombo(KeyEvent.VK_CONTROL, KeyEvent.VK_C)} 模拟 Ctrl+C。
     * </p>
     *
     * @param keyCodes 按键码数组，按顺序按下，再逆序释放
     */
    public void pressCombo(int... keyCodes) {
        if (robot == null) {
            log.error("Robot 未初始化，无法执行组合键操作。");
            return;
        }
        // 按顺序按下所有键
        for (int keyCode : keyCodes) {
            robot.keyPress(keyCode);
        }
        // 逆序释放所有键
        for (int i = keyCodes.length - 1; i >= 0; i--) {
            robot.keyRelease(keyCodes[i]);
        }
        log.debug("组合键执行完成，按键数：{}", keyCodes.length);
    }

    /** 模拟按下回车键。 */
    public void pressEnter() {
        pressKey(KeyEvent.VK_ENTER);
    }

    /** 模拟按下退格键（删除光标前一个字符）。 */
    public void pressBackspace() {
        pressKey(KeyEvent.VK_BACK_SPACE);
    }

    /** 模拟按下 Escape 键。 */
    public void pressEscape() {
        pressKey(KeyEvent.VK_ESCAPE);
    }

    /** 模拟全选操作（Ctrl+A）。 */
    public void selectAll() {
        pressCombo(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
        log.debug("执行全选（Ctrl+A）");
    }

    /** 模拟复制操作（Ctrl+C）。 */
    public void copy() {
        pressCombo(KeyEvent.VK_CONTROL, KeyEvent.VK_C);
        log.debug("执行复制（Ctrl+C）");
    }

    /** 模拟粘贴操作（Ctrl+V）。 */
    public void paste() {
        pressCombo(KeyEvent.VK_CONTROL, KeyEvent.VK_V);
        log.debug("执行粘贴（Ctrl+V）");
    }

    /** 模拟撤销操作（Ctrl+Z）。 */
    public void undo() {
        pressCombo(KeyEvent.VK_CONTROL, KeyEvent.VK_Z);
        log.debug("执行撤销（Ctrl+Z）");
    }

    /** 模拟保存操作（Ctrl+S）。 */
    public void save() {
        pressCombo(KeyEvent.VK_CONTROL, KeyEvent.VK_S);
        log.debug("执行保存（Ctrl+S）");
    }

    /** 模拟切换窗口操作（Alt+Tab）。 */
    public void switchWindow() {
        pressCombo(KeyEvent.VK_ALT, KeyEvent.VK_TAB);
        log.debug("执行切换窗口（Alt+Tab）");
    }

    /**
     * 判断 Robot 是否可用（在无头环境下可能不可用）。
     *
     * @return 若 Robot 已初始化则返回 true
     */
    public boolean isAvailable() {
        return robot != null;
    }
}
