package gr.donutpay;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayDeque;
import java.util.Random;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.component.ResolvableProfile;

public class DonutPayShow implements ClientModInitializer {

    // An to minima tou server einai diaforetiko, allazeis MONO afti ti grammi.
    private static final Pattern PAY = Pattern.compile(
            "^\\s*(\\.?[A-Za-z0-9_]{3,16}) paid you \\$\\s?([0-9][0-9,]*(?:\\.[0-9]+)?)\\s?([KMBT])?",
            Pattern.CASE_INSENSITIVE);

    private record Payment(String name, double amount, String label) {}

    private final ArrayDeque<Payment> queue = new ArrayDeque<>();
    private final Random random = new Random();
    private Payment current;
    private Supplier<PlayerSkinRenderCache.RenderInfo> skin;
    private long start;

    @Override
    public void onInitializeClient() {
        // Mono minimata tou server (GAME), oxi chat paikton, gia na min se kseelane.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) read(message.getString());
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("donutpayshow", "show"),
                (graphics, delta) -> render(graphics));

        // Dokimi xoris pragmatika lefta: /paytest 5M
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommands.literal("paytest")
                        .then(ClientCommands.argument("poso", StringArgumentType.word())
                                .executes(ctx -> {
                                    String me = Minecraft.getInstance().getUser().getName();
                                    read(me + " paid you $" + StringArgumentType.getString(ctx, "poso"));
                                    return 1;
                                }))));
    }

    private void read(String text) {
        Matcher m = PAY.matcher(text.replaceAll("\u00a7.", ""));
        if (!m.find()) return;
        double amount = Double.parseDouble(m.group(2).replace(",", ""));
        String suffix = m.group(3) == null ? "" : m.group(3).toUpperCase();
        switch (suffix) {
            case "K" -> amount *= 1e3;
            case "M" -> amount *= 1e6;
            case "B" -> amount *= 1e9;
            case "T" -> amount *= 1e12;
            default -> { }
        }
        if (queue.size() < 20) {
            queue.add(new Payment(m.group(1), amount, "$" + m.group(2) + suffix));
        }
    }

    /** 0 = mikro poso (1K), 1 = teratio (1B+). */
    private static float power(double amount) {
        return (float) Math.max(0, Math.min(1, (Math.log10(Math.max(amount, 1)) - 3) / 6));
    }

    private static long duration(float p) {
        return 3000 + (long) (p * 5000);
    }

    private void tick(Minecraft client) {
        if (current != null && System.currentTimeMillis() - start > duration(power(current.amount()))) {
            current = null;
        }
        if (current != null || queue.isEmpty() || client.player == null) return;

        current = queue.poll();
        start = System.currentTimeMillis();

        PlayerInfo info = client.player.connection.getPlayerInfo(current.name());
        ResolvableProfile profile = info != null
                ? ResolvableProfile.createResolved(info.getProfile())
                : ResolvableProfile.createUnresolved(current.name());
        skin = client.playerSkinRenderCache().createLookup(profile);

        float p = power(current.amount());
        play(client, SoundEvents.PLAYER_LEVELUP, 1.0f);
        if (p >= 0.5f) play(client, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
        if (p >= 0.8f) play(client, SoundEvents.TOTEM_USE, 1.0f);
        if (p >= 1.0f) play(client, SoundEvents.ENDER_DRAGON_GROWL, 1.0f);
    }

    private static void play(Minecraft client, SoundEvent sound, float pitch) {
        client.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    private void render(GuiGraphicsExtractor g) {
        if (current == null) return;
        Minecraft client = Minecraft.getInstance();
        Font font = client.font;
        float p = power(current.amount());
        long age = System.currentTimeMillis() - start;
        float t = age / (float) duration(p);
        if (t >= 1) return;

        int w = g.guiWidth();
        int h = g.guiHeight();
        float fade = t > 0.85f ? (1 - t) / 0.15f : 1;
        float pop = Math.min(1, age / 350f);
        pop = 1 + 2.7f * (float) Math.pow(pop - 1, 3) + 1.7f * (float) Math.pow(pop - 1, 2);

        int color = p < 0.5f ? 0x55FF55
                : p < 0.8f ? 0xFFD700
                : java.awt.Color.HSBtoRGB((age % 1500) / 1500f, 0.8f, 1f) & 0xFFFFFF;

        // Apalo xroma sto fonto gia megala posa
        if (p >= 0.5f) {
            int a = (int) (fade * p * (40 + 20 * Math.sin(age / 250.0)));
            g.fill(0, 0, w, h, argb(a, color));
        }

        // Konfeti / lefta pou peftoun
        int count = (int) (20 + p * p * 280);
        Random fixed = new Random(start);
        for (int i = 0; i < count; i++) {
            int x = fixed.nextInt(Math.max(1, w));
            float speed = 0.04f + fixed.nextFloat() * (0.08f + p * 0.2f);
            int y = (int) ((fixed.nextInt(Math.max(1, h)) + age * speed) % h);
            int c = java.awt.Color.HSBtoRGB(fixed.nextFloat(), 0.8f, 1f) & 0xFFFFFF;
            if (p >= 0.5f && i % 6 == 0) {
                g.text(font, "$", x, y, argb((int) (255 * fade), 0x55FF55));
            } else {
                g.fill(x, y, x + 3, y + 3, argb((int) (220 * fade), c));
            }
        }

        // Kentriki karta: skin, onoma, poso. Megalonei kai trantazetai me to poso.
        float shake = p >= 0.5f ? (p - 0.4f) * 8 * fade : 0;
        float scale = Math.max(0.01f, (1 + p * 1.2f) * pop);
        scale = Math.min(scale, h / 140f);

        g.pose().pushMatrix();
        g.pose().translate(w / 2f + (random.nextFloat() - 0.5f) * shake,
                h / 3f + (random.nextFloat() - 0.5f) * shake);
        g.pose().scale(scale, scale);

        if (skin != null) {
            PlayerFaceExtractor.extractRenderState(g, skin.get().playerSkin(), -20, -42, 40);
        }
        int alpha = Math.max(8, (int) (255 * fade));
        g.centeredText(font, current.name(), 0, 4, argb(alpha, 0xFFFFFF));
        g.centeredText(font, "se ekane pay " + current.label(), 0, 16, argb(alpha, color));
        g.pose().popMatrix();
    }

    private static int argb(int alpha, int rgb) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | rgb;
    }
}
