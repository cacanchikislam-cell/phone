package kz.phone;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Клиентский мод "Телефон". Работает на любом сервере, т.к. использует
 * только обычную команду /msg. Мод должен стоять у обоих игроков.
 */
public class PhoneMod implements ClientModInitializer {
    public static final String TAG = "[PHONE]";

    /** Имя друга, который звонит нам прямо сейчас (или null). */
    public static String incoming = null;
    /** Имя друга, с которым мы сейчас в разговоре (или null). */
    public static String inCallWith = null;
    /** Группа Simple Voice Chat, в которую нас зовёт входящий звонок. */
    public static String incomingGroup = "";
    /** Название нашей группы (запоминается между открытиями телефона). */
    public static String myGroup = "";
    /** Избранный друг для быстрого звонка. */
    public static String favFriend = "";

    private static KeyBinding quickKey;

    private static java.nio.file.Path cfg() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("phonemod.properties");
    }

    public static void loadConfig() {
        try {
            java.util.Properties p = new java.util.Properties();
            try (var in = java.nio.file.Files.newInputStream(cfg())) { p.load(in); }
            favFriend = p.getProperty("friend", "");
            myGroup = p.getProperty("group", "");
        } catch (Exception ignored) {}
    }

    public static void saveConfig() {
        try {
            java.util.Properties p = new java.util.Properties();
            p.setProperty("friend", favFriend);
            p.setProperty("group", myGroup);
            try (var out = java.nio.file.Files.newOutputStream(cfg())) { p.store(out, "Phone mod"); }
        } catch (Exception ignored) {}
    }

    private static void info(String msg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal(msg), false);
    }

    /** Одна клавиша: ответить / завершить / позвонить избранному. */
    public static void quickAction() {
        if (incoming != null) {
            String f = incoming;
            send(f, "ACCEPT");
            if (!incomingGroup.isEmpty()) voicechat("join " + incomingGroup);
            inCallWith = f;
            incoming = null;
            info("§a☎ Разговор с " + f);
        } else if (inCallWith != null) {
            send(inCallWith, "END");
            voicechat("leave");
            info("§7☎ Звонок завершён.");
            inCallWith = null;
        } else if (!favFriend.isEmpty() && !myGroup.isEmpty()) {
            send(favFriend, "CALL " + myGroup);
            info("§7☎ Звоним " + favFriend + "...");
        } else {
            info("§e☎ Сначала настрой друга и группу в телефоне (P).");
        }
    }

    /** Выполнить команду Simple Voice Chat, например "join Name" / "leave". */
    public static void voicechat(String args) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.networkHandler.sendChatCommand("voicechat " + args);
    }

    private static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("phonemod", "main"));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.phonemod.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, category));

        quickKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.phonemod.quick", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, category));
        loadConfig();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) {
                client.setScreen(new PhoneScreen());
            }
            while (quickKey.wasPressed()) {
                if (client.currentScreen == null) quickAction();
            }
        });

        // Входящие сообщения (шепот приходит как "game"-сообщение)
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> handle(message.getString()));
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, ts) -> handle(message.getString()));
    }

    /** Отправить служебное сообщение другу через /msg. */
    public static void send(String friend, String payload) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        mc.player.networkHandler.sendChatCommand("msg " + friend + " " + TAG + " " + payload);
    }

    private static void handle(String text) {
        int i = text.indexOf(TAG);
        if (i < 0) return;
        String before = text.substring(0, i).trim();
        if (before.isEmpty()) return;
        // Ник отправителя — первое слово ("Steve whispers to you: ...")
        String from = before.split("[\\s:]+")[0];
        String payload = text.substring(i + TAG.length()).trim();

        MinecraftClient mc = MinecraftClient.getInstance();
        MinecraftClient.getInstance().execute(() -> {
            if (mc.player == null) return;
            if (payload.startsWith("CALL")) {
                incoming = from;
                incomingGroup = payload.length() > 4 ? payload.substring(4).trim() : "";
                mc.player.sendMessage(Text.literal("\u00a7a\u260e " + from + " \u0437\u0432\u043e\u043d\u0438\u0442 \u0432\u0430\u043c! \u041d\u0430\u0436\u043c\u0438\u0442\u0435 P, \u0447\u0442\u043e\u0431\u044b \u043e\u0442\u0432\u0435\u0442\u0438\u0442\u044c."), false);
            } else if (payload.startsWith("ACCEPT")) {
                inCallWith = from;
                mc.player.sendMessage(Text.literal("\u00a7a\u260e " + from + " \u043f\u0440\u0438\u043d\u044f\u043b(\u0430) \u0437\u0432\u043e\u043d\u043e\u043a."), false);
            } else if (payload.startsWith("DECLINE")) {
                mc.player.sendMessage(Text.literal("\u00a7c\u260e " + from + " \u043e\u0442\u043a\u043b\u043e\u043d\u0438\u043b(\u0430) \u0437\u0432\u043e\u043d\u043e\u043a."), false);
            } else if (payload.startsWith("END")) {
                inCallWith = null;
                voicechat("leave");
                mc.player.sendMessage(Text.literal("\u00a77\u260e \u0417\u0432\u043e\u043d\u043e\u043a \u0441 " + from + " \u0437\u0430\u0432\u0435\u0440\u0448\u0451\u043d."), false);
            } else if (payload.startsWith("SAY ")) {
                mc.player.sendMessage(Text.literal("\u00a7b\u260e " + from + ": \u00a7f" + payload.substring(4)), false);
            }
        });
    }
}
