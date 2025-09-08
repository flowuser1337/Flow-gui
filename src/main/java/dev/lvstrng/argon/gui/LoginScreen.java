package dev.lvstrng.argon.gui;

import dev.lvstrng.argon.Argon;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class LoginScreen extends Screen {

    private TextFieldWidget keyField;
    private ButtonWidget loginButton;
    private String status = "";

    public LoginScreen() {
        super(Text.of("Flow Auth"));
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        this.keyField = new TextFieldWidget(this.textRenderer, centerX - 100, centerY - 10, 200, 20, Text.of("Enter your key"));
        this.loginButton = ButtonWidget.builder(Text.of("Login"), button -> onLogin())
                .dimensions(centerX - 100, centerY + 20, 200, 20)
                .build();

        this.addDrawableChild(keyField);
        this.addDrawableChild(loginButton);
        this.setInitialFocus(keyField);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Renderiza el fondo de tierra estándar de Minecraft, que es completamente opaco.
        this.renderBackground(context, mouseX, mouseY, delta);
        
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 50, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.of(status), this.width / 2, this.height / 2 + 50, 0xFF0000);
        
        this.keyField.render(context, mouseX, mouseY, delta);
        this.loginButton.render(context, mouseX, mouseY, delta);
    }

    private void onLogin() {
        String key = this.keyField.getText();
        if (key.trim().isEmpty()) {
            this.status = "Key cannot be empty.";
            return;
        }

        this.loginButton.active = false;
        this.status = "Authenticating...";

        new Thread(() -> {
            boolean success = Argon.INSTANCE.getAuthManager().validateKey(key, true);
            if (success) {
                // Tell the main game thread to close the screen
                client.execute(() -> client.setScreen(null));
            } else {
                client.execute(() -> {
                    this.status = Argon.INSTANCE.getAuthManager().getLastErrorMessage();
                    this.loginButton.active = true;
                });
            }
        }).start();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}