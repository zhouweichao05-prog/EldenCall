package company.eldencall;

import company.eldencall.command.VoiceCommandProcessor;
import company.eldencall.keyboard.KeyboardController;
import company.eldencall.recognizer.WhisperRecognizer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

import java.util.Scanner;

/**
 * EldenCall 主程序入口
 * <p>
 * 启动后提供一个交互式命令行界面（CLI），支持以下操作模式：
 * </p>
 * <ul>
 *   <li><b>1 - 单次录音</b>：录制一段固定时长的音频并立即识别执行</li>
 *   <li><b>2 - 持续监听</b>：循环录音识别，直到手动停止</li>
 *   <li><b>3 - 停止监听</b>：停止持续监听模式</li>
 *   <li><b>4 - 查看命令表</b>：显示当前所有语音命令关键词</li>
 *   <li><b>0 - 退出</b>：安全退出程序</li>
 * </ul>
 */
@Slf4j
@SpringBootApplication
public class EldenCallApplication {

    public static void main(String[] args) {
        // !! 必须在 Spring Boot 启动前设置，否则 Spring Boot 会将其强制设为 true
        // 导致 java.awt.Robot 抛出 "headless environment" 异常
        System.setProperty("java.awt.headless", "false");

        SpringApplication.run(EldenCallApplication.class, args);
    }

    @Bean
    public CommandLineRunner runner(ApplicationContext ctx) {
        return args -> {
            VoiceListenerService listenerService = ctx.getBean(VoiceListenerService.class);
            WhisperRecognizer recognizer = ctx.getBean(WhisperRecognizer.class);
            VoiceCommandProcessor commandProcessor = ctx.getBean(VoiceCommandProcessor.class);
            KeyboardController keyboardController = ctx.getBean(KeyboardController.class);

            printBanner();

            // 打印各模块就绪状态
            printStatus(recognizer, keyboardController);

            Scanner scanner = new Scanner(System.in);
            boolean running = true;

            while (running) {
                printMenu(listenerService.isContinuousListening());
                System.out.print("  请输入选项：");

                String input = scanner.nextLine().trim();

                switch (input) {
                    case "1":
                        if (!recognizer.isInitialized()) {
                            System.out.println("  [!] Whisper 模型未加载，请先按照提示下载模型文件。");
                            System.out.println();
                            break;
                        }
                        System.out.println();
                        System.out.println("  [*] 准备录音，请在提示后说话...");
                        System.out.println("  [*] 录音中（请说话）...");
                        String result = listenerService.listenOnce();
                        if (!result.isEmpty()) {
                            System.out.println("  [✓] 识别结果：「" + result + "」");
                        } else {
                            System.out.println("  [!] 未识别到有效内容。");
                        }
                        System.out.println();
                        break;

                    case "2":
                        if (!recognizer.isInitialized()) {
                            System.out.println("  [!] Whisper 模型未加载，请先按照提示下载模型文件。");
                            System.out.println();
                            break;
                        }
                        if (listenerService.isContinuousListening()) {
                            System.out.println("  [!] 持续监听已在运行中。");
                        } else {
                            System.out.println("  [*] 启动持续监听模式...");
                            listenerService.startContinuousListening();
                            System.out.println("  [✓] 持续监听已启动，选择「3」可停止。");
                        }
                        System.out.println();
                        break;

                    case "3":
                        if (listenerService.isContinuousListening()) {
                            listenerService.stopContinuousListening();
                            System.out.println("  [✓] 持续监听已停止。");
                        } else {
                            System.out.println("  [!] 持续监听未在运行。");
                        }
                        System.out.println();
                        break;

                    case "4":
                        System.out.println();
                        System.out.println("  ┌─────────────────────────────────────────┐");
                        System.out.println("  │           当前语音命令关键词表            │");
                        System.out.println("  ├──────────────────┬──────────────────────┤");
                        System.out.printf("  │ %-16s │ %-20s │%n", "关键词", "执行动作");
                        System.out.println("  ├──────────────────┼──────────────────────┤");
                        commandProcessor.getCommandMap().forEach((k, v) ->
                                System.out.printf("  │ %-16s │ %-20s │%n", k, v));
                        System.out.println("  └──────────────────┴──────────────────────┘");
                        System.out.println();
                        break;

                    case "0":
                        listenerService.stopContinuousListening();
                        System.out.println();
                        System.out.println("  再见！");
                        running = false;
                        break;

                    default:
                        System.out.println("  [!] 无效选项，请重新输入。");
                        System.out.println();
                }
            }

            scanner.close();
        };
    }

    private static void printBanner() {
        System.out.println();
        System.out.println("  ╔═══════════════════════════════════════════════╗");
        System.out.println("  ║         EldenCall - 中文语音键盘控制器          ║");
        System.out.println("  ║   本地 Whisper 模型 · 离线运行 · 无需网络      ║");
        System.out.println("  ╚═══════════════════════════════════════════════╝");
        System.out.println();
    }

    private static void printStatus(WhisperRecognizer recognizer, KeyboardController keyboard) {
        // Whisper 模型状态
        if (recognizer.isInitialized()) {
            System.out.println("  [OK] Whisper 模型已就绪");
        } else {
            System.out.println("  [!!] Whisper 模型未加载，请先下载模型文件：");
            System.out.println();
            System.out.println("       Windows（在项目根目录执行）：");
            System.out.println("         mkdir models");
            System.out.println("         curl -L -o models\\ggml-base.bin ^");
            System.out.println("           https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin");
            System.out.println();
            System.out.println("       Linux / macOS：");
            System.out.println("         bash download-model.sh base");
            System.out.println();
            System.out.println("       下载完成后重新运行本程序。");
        }

        // 键盘控制器状态
        if (keyboard.isAvailable()) {
            System.out.println("  [OK] 键盘控制器已就绪");
        } else {
            System.out.println("  [!!] 键盘控制器不可用（当前环境无图形显示）");
        }
        System.out.println();
    }

    private static void printMenu(boolean isListening) {
        System.out.println("  ─────────────────────────────────────────────────");
        System.out.println("  1. 单次录音识别");
        System.out.println("  2. 启动持续监听" + (isListening ? "  [运行中]" : ""));
        System.out.println("  3. 停止持续监听" + (!isListening ? "  [未运行]" : ""));
        System.out.println("  4. 查看命令关键词表");
        System.out.println("  0. 退出");
        System.out.println("  ─────────────────────────────────────────────────");
    }
}
