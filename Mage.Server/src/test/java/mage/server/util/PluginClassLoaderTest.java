package mage.server.util;

import mage.game.GameImpl;
import mage.players.PlayerImpl;
import mage.server.Main;
import mage.server.managers.ConfigSettings;
import mage.server.util.config.GamePlugin;
import mage.server.util.config.Plugin;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.security.CodeSource;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that server plugins load and initialize cleanly when separated into
 * PluginClassLoader (plugins/) while base classes remain in the parent ClassLoader (lib/),
 * matching the packaged server layout (#13315).
 *
 * @author JayDi85
 */
public class PluginClassLoaderTest {

    private static final String COMPUTER_PLAYER_CLASS = "mage.player.ai.ComputerPlayer";
    private static final String COMPUTER_PLAYER_MAD_PROXY_CLASS = "mage.player.ai.ComputerPlayerControllableProxy";
    private static final String COMPUTER_PLAYER_6_CLASS = "mage.player.ai.ComputerPlayer6";

    @Test
    void test_LoadAllConfigPlugins_WithSeparatePluginClassLoader() throws Exception {
        ConfigSettings config = new ConfigWrapper(ConfigFactory.loadFromFile("config/config.xml"));
        Set<String> pluginClassNames = collectConfigPluginClassNames(config);
        assertThat(pluginClassNames)
                .isNotEmpty()
                .contains(COMPUTER_PLAYER_MAD_PROXY_CLASS);

        ClassLoader appClassLoader = getClass().getClassLoader();
        Set<URL> pluginUrls = new LinkedHashSet<>();
        for (String className : pluginClassNames) {
            Class<?> appLoaded = Class.forName(className, false, appClassLoader);
            CodeSource codeSource = appLoaded.getProtectionDomain().getCodeSource();
            assertThat(codeSource)
                    .as("CodeSource for plugin %s", className)
                    .isNotNull();
            pluginUrls.add(codeSource.getLocation());
        }

        // Base /lib/ modules must stay in the parent ClassLoader, never in PluginClassLoader
        Class<?> appComputerPlayer = Class.forName(COMPUTER_PLAYER_CLASS, false, appClassLoader);
        assertThat(pluginUrls).doesNotContain(
                appComputerPlayer.getProtectionDomain().getCodeSource().getLocation(),
                PlayerImpl.class.getProtectionDomain().getCodeSource().getLocation(),
                GameImpl.class.getProtectionDomain().getCodeSource().getLocation(),
                Main.class.getProtectionDomain().getCodeSource().getLocation()
        );

        try (PluginClassLoader pluginClassLoader = new PluginClassLoader()) {
            for (URL url : pluginUrls) {
                pluginClassLoader.addURL(url);
            }

            // Initialize every plugin class through the child-first PluginClassLoader
            for (String className : pluginClassNames) {
                Class<?> pluginClass = Class.forName(className, true, pluginClassLoader);
                assertThat(pluginClass.getClassLoader())
                        .as("Plugin %s must be loaded by PluginClassLoader", className)
                        .isSameAs(pluginClassLoader);
            }

            // Verify AI plugin hierarchy actually spans two different ClassLoaders in the same mage.player.ai package
            Class<?> madProxy = Class.forName(COMPUTER_PLAYER_MAD_PROXY_CLASS, true, pluginClassLoader);
            Class<?> computerPlayer6 = Class.forName(COMPUTER_PLAYER_6_CLASS, true, pluginClassLoader);
            assertThat(madProxy.getClassLoader()).isSameAs(pluginClassLoader);
            assertThat(computerPlayer6.getClassLoader()).isSameAs(pluginClassLoader);
            assertThat(computerPlayer6.getSuperclass())
                    .as("ComputerPlayer6 superclass must be parent-loaded ComputerPlayer")
                    .isSameAs(appComputerPlayer);
            assertThat(computerPlayer6.getSuperclass().getClassLoader())
                    .isNotSameAs(pluginClassLoader);
        }
    }

    @Test
    void test_ComputerPlayerSharedConstants_AccessibleAcrossPluginClassLoader() throws Exception {
        // ComputerPlayer lives in /lib/ (parent ClassLoader) while ComputerPlayer6 lives in /plugins/
        // (PluginClassLoader). Package-private members in mage.player.ai cause IllegalAccessError at runtime
        // whenever javac does not inline them as compile-time constants (#13315).
        Class<?> computerPlayerClass = Class.forName(COMPUTER_PLAYER_CLASS, false, getClass().getClassLoader());

        assertAccessibleToPluginSubclasses(computerPlayerClass.getDeclaredField("COMPUTER_MAX_THREADS_FOR_SIMULATIONS"));
        assertAccessibleToPluginSubclasses(computerPlayerClass.getDeclaredField("COMPUTER_DISABLE_TIMEOUT_IN_GAME_SIMULATIONS"));
    }

    private static void assertAccessibleToPluginSubclasses(Field field) {
        int modifiers = field.getModifiers();
        assertThat(Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers))
                .as("Field %s.%s must be public or protected for subclasses loaded by PluginClassLoader",
                        field.getDeclaringClass().getName(), field.getName())
                .isTrue();
    }

    private static Set<String> collectConfigPluginClassNames(ConfigSettings config) {
        Set<String> classNames = new LinkedHashSet<>();
        for (Plugin plugin : config.getPlayerTypes()) {
            classNames.add(plugin.getClassName());
        }
        for (GamePlugin plugin : config.getGameTypes()) {
            classNames.add(plugin.getClassName());
            classNames.add(plugin.getTypeName());
        }
        for (GamePlugin plugin : config.getTournamentTypes()) {
            classNames.add(plugin.getClassName());
            classNames.add(plugin.getTypeName());
        }
        for (Plugin plugin : config.getDraftCubes()) {
            classNames.add(plugin.getClassName());
        }
        for (Plugin plugin : config.getDeckTypes()) {
            classNames.add(plugin.getClassName());
        }
        return classNames;
    }
}
