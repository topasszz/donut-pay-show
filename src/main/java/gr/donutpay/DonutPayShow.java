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
                                    String poso = StringArgumentType.getString(ctx, "poso");
                                    if (poso.equalsIgnoreCase("all")) {
                                        // Deixnei kai ta 50 me ti seira
                                        for (int i = 0; i < 50; i++) {
                                            read(me + " paid you $" + (i == 0 ? "50" : i * 100) + "M");
                                        }
                                    } else if (poso.equalsIgnoreCase("stop")) {
                                        queue.clear();
                                        current = null;
                                    } else {
                                        read(me + " paid you $" + poso);
                                    }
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
        if (queue.size() < 60) {
            queue.add(new Payment(m.group(1), amount, "$" + m.group(2) + suffix));
        }
    }

    /** 0 = mikro poso (1K), 1 = teratio (1B+). */
    private static float power(double amount) {
        return (float) Math.max(0, Math.min(1, (Math.log10(Math.max(amount, 1)) - 3) / 6));
    }

    private static long duration(float p) {
        return 4000 + (long) (p * 4000);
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
        Font font = Minecraft.getInstance().font;
        float p = power(current.amount());
        long age = System.currentTimeMillis() - start;
        float t = age / (float) duration(p);
        if (t >= 1) return;

        int level = Scenes.level(current.amount());
        float fade = t > 0.85f ? (1 - t) / 0.15f : 1;
        // Ola zografizontai se "eikoniki" othoni ypsous 270
        float unit = g.guiHeight() / 270f;
        int w = (int) (g.guiWidth() / unit);
        float crazy = level / 49f;
        float shake = level >= 20 ? (1 + crazy * 7) * fade : 0;

        g.pose().pushMatrix();
        g.pose().scale(unit, unit);
        g.pose().translate((random.nextFloat() - 0.5f) * shake, (random.nextFloat() - 0.5f) * shake);

        new Scenes(g, font, w, 270, age, t, fade, start).draw(level);

        // Karta: skin, onoma, poso
        float pop = Math.min(1, age / 350f);
        float scale = Math.max(0.01f, (1.1f + crazy * 0.3f) * pop);
        g.pose().pushMatrix();
        g.pose().translate(w / 2f, 190);
        g.pose().scale(scale, scale);
        g.fill(-70, -36, 70, 34, argb((int) (150 * fade), 0x000000));
        if (skin != null) {
            PlayerFaceExtractor.extractRenderState(g, skin.get().playerSkin(), -16, -32, 32);
        }
        int alpha = Math.max(8, (int) (255 * fade));
        g.centeredText(font, current.name(), 0, 4, argb(alpha, 0xFFFFFF));
        g.centeredText(font, "PAID YOU " + current.label(), 0, 15, argb(alpha, 0x55FF55));
        g.centeredText(font, "#" + (level + 1) + " " + Scenes.NAMES[level], 0, 25, argb(alpha, 0xFFD700));
        g.pose().popMatrix();
        g.pose().popMatrix();
    }

    private static int argb(int alpha, int rgb) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | rgb;
    }
}
