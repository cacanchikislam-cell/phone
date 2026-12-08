package kz.phone;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Экран телефона: ввод ника друга, кнопки звонка, ответа и сообщений. */
public class PhoneScreen extends Screen {
    private TextFieldWidget nameField;
    private TextFieldWidget msgField;
    private TextFieldWidget groupField;

    public PhoneScreen() {
        super(Text.literal("Телефон"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 70;

        nameField = new TextFieldWidget(this.textRenderer, cx - 80, top + 25, 160, 20, Text.literal("Ник"));
        nameField.setPlaceholder(Text.literal("Ник друга"));
        nameField.setMaxLength(32);
        if (PhoneMod.incoming != null) nameField.setText(PhoneMod.incoming);
        else if (PhoneMod.inCallWith != null) nameField.setText(PhoneMod.inCallWith);
        else nameField.setText(PhoneMod.favFriend);
        this.addDrawableChild(nameField);

        if (PhoneMod.incoming != null) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("§aОтветить"), b -> {
                String f = PhoneMod.incoming;
                PhoneMod.send(f, "ACCEPT");
                if (!PhoneMod.incomingGroup.isEmpty()) PhoneMod.voicechat("join " + PhoneMod.incomingGroup);
                PhoneMod.inCallWith = f;
                PhoneMod.incoming = null;
                this.client.setScreen(new PhoneScreen());
            }).dimensions(cx - 80, top + 52, 78, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("§cОтклонить"), b -> {
                PhoneMod.send(PhoneMod.incoming, "DECLINE");
                PhoneMod.incoming = null;
                this.client.setScreen(new PhoneScreen());
            }).dimensions(cx + 2, top + 52, 78, 20).build());
        } else if (PhoneMod.inCallWith != null) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("§cЗавершить звонок"), b -> {
                PhoneMod.send(PhoneMod.inCallWith, "END");
                PhoneMod.voicechat("leave");
                PhoneMod.inCallWith = null;
                this.client.setScreen(new PhoneScreen());
            }).dimensions(cx - 80, top + 52, 160, 20).build());

            msgField = new TextFieldWidget(this.textRenderer, cx - 80, top + 85, 160, 20, Text.literal("Сообщение"));
            msgField.setPlaceholder(Text.literal("Сказать в трубку..."));
            msgField.setMaxLength(200);
            this.addDrawableChild(msgField);
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Отправить"), b -> {
                String t = msgField.getText().trim();
                if (!t.isEmpty()) {
                    PhoneMod.send(PhoneMod.inCallWith, "SAY " + t);
                    this.client.player.sendMessage(Text.literal("§b☎ Вы: §f" + t), false);
                    msgField.setText("");
                }
            }).dimensions(cx - 80, top + 108, 160, 20).build());
        } else {
            groupField = new TextFieldWidget(this.textRenderer, cx - 80, top + 52, 160, 20, Text.literal("Группа"));
            groupField.setPlaceholder(Text.literal("Имя твоей группы (клавиша G)"));
            groupField.setMaxLength(32);
            groupField.setText(PhoneMod.myGroup);
            this.addDrawableChild(groupField);
            this.addDrawableChild(ButtonWidget.builder(Text.literal("§a☎ Позвонить"), b -> {
                String f = nameField.getText().trim();
                String g = groupField.getText().trim();
                PhoneMod.myGroup = g;
                PhoneMod.favFriend = f;
                PhoneMod.saveConfig();
                if (!f.isEmpty() && !g.isEmpty()) {
                    PhoneMod.send(f, "CALL " + g);
                    this.client.player.sendMessage(Text.literal("§7☎ Звоним " + f + "..."), false);
                    this.close();
                }
            }).dimensions(cx - 80, top + 79, 160, 20).build());
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int top = this.height / 2 - 70;
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("☎ Телефон"), cx, top + 8, 0xFFFFFFFF);
        String status = PhoneMod.incoming != null ? "§eВходящий: " + PhoneMod.incoming
                : PhoneMod.inCallWith != null ? "§aРазговор с " + PhoneMod.inCallWith
                : "§7Свободен";
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(status), cx, top - 6, 0xFFFFFFFF);
    }
}
