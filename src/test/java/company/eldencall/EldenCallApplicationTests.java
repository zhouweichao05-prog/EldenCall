package company.eldencall;

import company.eldencall.keyboard.KeyboardController;
import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

/**
 * Spring Boot 集成测试
 * <p>
 * 在 CI / 无头环境（无 X11 / 无图形显示）中需要两项 Mock：
 * <ol>
 *   <li>{@link KeyboardController}：其 @PostConstruct 会调用 java.awt.Robot，
 *       在无头环境下抛出 AWTError。</li>
 *   <li>{@link CommandLineRunner}：主程序的 runner Bean 含有 Scanner.nextLine()，
 *       在测试中会永久阻塞等待标准输入。</li>
 * </ol>
 * </p>
 */
@SpringBootTest
class EldenCallApplicationTests {

    /**
     * Mock KeyboardController：避免 java.awt.Robot 在无头环境中初始化失败。
     */
    @MockBean
    private KeyboardController keyboardController;

    /**
     * Mock CommandLineRunner：避免主程序的交互式菜单（Scanner.nextLine）在测试中阻塞。
     */
    @MockBean
    private CommandLineRunner commandLineRunner;

    @Test
    void contextLoads() {
        // 验证 Spring 上下文可以正常加载（所有 Bean 可以正确注入）
    }
}
