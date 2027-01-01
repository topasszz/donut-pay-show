package gr.donutpay;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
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

    // Oria (allaxe ta opos theleis)
    private static final double TOP_RIGHT = 10e6;   // kato apo afto: mikro toast pano aristera
    private static final double PARTY = 50e6;       // trelo party
    private static final double BIG = 100e6;        // apo do kai pano: ta 50 animations

    private record Payment(String name, double amount, String label) {}
    private record Toast(Payment pay, Supplier<PlayerSkinRenderCache.RenderInfo> skin, long born) {}
    private record Note(long at, SoundEvent sound, float pitch, float volume) {}

    private final ArrayDeque<Payment> queue = new ArrayDeque<>();
    private final List<Toast> toasts = new ArrayList<>();
    private final List<Note> notes = new ArrayList<>();
    private final Random random = new Random();
    private Payment current;
    private Supplier<PlayerSkinRenderCache.RenderInfo> skin;
    private long start;
    private boolean lights = true;

    @Override
    public void onInitializeClient() {
        // Mono minimata tou server (GAME), oxi chat paikton, gia na min se kseelane.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) read(message.getString());
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("donutpayshow", "show"),
                (graphics, delta) -> render(graphics));

        // /paytest 5M | demo | all | stop | lights
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommands.literal("paytest")
                        .then(ClientCommands.argument("poso", StringArgumentType.word())
                                .executes(ctx -> {
                                    command(StringArgumentType.getString(ctx, "poso"));
                                    return 1;
                                }))));
    }

    private void command(String arg) {
        String me = Minecraft.getInstance().getUser().getName();
        switch (arg.toLowerCase()) {
            case "stop" -> {
                queue.clear();
                toasts.clear();
                notes.clear();
                current = null;
            }
            case "lights" -> lights = !lights;
            case "demo" -> {
                for (String s : new String[] {"1K", "250K", "5M", "20M", "75M", "100M", "500M", "1B"}) {
                    read(me + " paid you $" + s);
                }
            }
            case "all" -> {
                for (int i = 1; i <= 50; i++) {
                    read(me + " paid you $" + i * 100 + "M");
                }
            }
            default -> read(me + " paid you $" + arg);
        }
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
        Payment pay = new Payment(m.group(1), amount, "$" + m.group(2) + suffix);
        Minecraft client = Minecraft.getInstance();
        if (amount < TOP_RIGHT) {
            if (client.player == null) return;
            toasts.add(0, new Toast(pay, skinOf(client, pay.name()), System.currentTimeMillis()));
            if (toasts.size() > 8) toasts.remove(toasts.size() - 1);
            play(client, SoundEvents.EXPERIENCE_ORB_PICKUP, amount >= 1e6 ? 1.4f : 1.0f, 0.6f);
        } else if (queue.size() < 60) {
            queue.add(pay);
        }
    }

    private static Supplier<PlayerSkinRenderCache.RenderInfo> skinOf(Minecraft client, String name) {
        PlayerInfo info = client.player.connection.getPlayerInfo(name);
        ResolvableProfile profile = info != null
                ? ResolvableProfile.createResolved(info.getProfile())
                : ResolvableProfile.createUnresolved(name);
        return client.playerSkinRenderCache().createLookup(profile);
    }

    private static long duration(double amount) {
        if (amount < PARTY) return 4500;
        if (amount < BIG) return 6000;
        return 7000 + (long) Math.min(3000, amount / 1e6);
    }

    private void tick(Minecraft client) {
        long now = System.currentTimeMillis();
        toasts.removeIf(t -> now - t.born() > 6000);
        for (int i = notes.size() - 1; i >= 0; i--) {
            Note n = notes.get(i);
            if (now >= n.at()) {
                play(client, n.sound(), n.pitch(), n.volume());
                notes.remove(i);
            }
        }
        if (current != null && now - start > duration(current.amount())) current = null;
        if (current != null || queue.isEmpty() || client.player == null) return;

        current = queue.poll();
        start = now;
        skin = skinOf(client, current.name());
        sounds(current.amount());
    }

    private void note(int delay, SoundEvent sound, float pitch) {
        notes.add(new Note(start + delay, sound, pitch, 1.0f));
    }

    /** Diaforetiki "melodia" gia kathe epipedo. */
    private void sounds(double amount) {
        notes.clear();
        if (amount < PARTY) {
            for (int i = 0; i < 4; i++) note(i * 140, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f + i * 0.3f);
            note(600, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f);
        } else if (amount < BIG) {
            note(0, SoundEvents.PLAYER_LEVELUP, 1.0f);
            note(300, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0f);
            note(1200, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0f);
            note(1700, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.0f);
            note(2500, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
        } else if (Scenes.tier(amount) == 4) { // jackpot
            for (int i = 0; i < 20; i++) note(i * 130, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f + (i % 5) * 0.2f);
            note(1400, SoundEvents.ANVIL_LAND, 1.6f);
            note(2200, SoundEvents.ANVIL_LAND, 1.7f);
            note(3000, SoundEvents.ANVIL_LAND, 1.8f);
            note(3100, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
            note(3200, SoundEvents.TOTEM_USE, 1.0f);
        } else if (Scenes.tier(amount) == 9) { // nuke
            note(0, SoundEvents.TNT_PRIMED, 0.8f);
            note(500, SoundEvents.WITHER_SPAWN, 1.0f);
            note(1800, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f);
            note(1850, SoundEvents.DRAGON_FIREBALL_EXPLODE, 0.5f);
            note(2100, SoundEvents.WARDEN_SONIC_BOOM, 0.7f);
            note(3000, SoundEvents.ENDER_DRAGON_DEATH, 1.0f);
        } else {
            int tier = Scenes.tier(amount);
            SoundEvent[] intro = {SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundEvents.BEACON_ACTIVATE,
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundEvents.END_PORTAL_SPAWN, SoundEvents.ENDER_DRAGON_GROWL};
            note(0, intro[tier % intro.length], 1.0f);
            note(500, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
            note(1000, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0f);
            note(2000, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.9f);
            note(2400, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.0f);
            if (tier > 9) note(1500, SoundEvents.ENDER_DRAGON_GROWL, 1.0f);
            if (tier > 20) note(3500, SoundEvents.TOTEM_USE, 1.0f);
        }
    }

    private static void play(Minecraft client, SoundEvent sound, float pitch, float volume) {
        client.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private void render(GuiGraphicsExtractor g) {
        Font font = Minecraft.getInstance().font;
        if (current != null) renderCurrent(g, font);
        renderToasts(g, font);
    }

    /** Mikra pay: pano aristera, to neo mpainei pano kai ta palia pane kato. */
    private void renderToasts(GuiGraphicsExtractor g, Font font) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < toasts.size(); i++) {
            Toast t = toasts.get(i);
            long age = now - t.born();
            float in = Math.min(1, age / 250f);
            float out = age > 5500 ? Math.max(0, (6000 - age) / 500f) : 1;
            String line = t.pay().name() + " paid you " + t.pay().label();
            int width = 28 + font.width(line);
            int x = (int) (4 - (1 - Math.min(in, out)) * (width + 8));
            // To proto katevainei apala ta palia kato
            float push = toasts.isEmpty() ? 0 : Math.min(1, (now - toasts.get(0).born()) / 200f);
            int y = 4 + (int) ((i == 0 ? 0 : i - 1 + push) * 22);
            g.fill(x, y, x + width, y + 20, 0xB0000000);
            g.fill(x, y, x + 2, y + 20, t.pay().amount() >= 1e6 ? 0xFFFFD700 : 0xFF55FF55);
            PlayerFaceExtractor.extractRenderState(g, t.skin().get().playerSkin(), x + 5, y + 2, 16);
            g.text(font, line, x + 25, y + 6, 0xFFFFFFFF);
        }
    }

    private void renderCurrent(GuiGraphicsExtractor g, Font font) {
        long age = System.currentTimeMillis() - start;
        float t = age / (float) duration(current.amount());
        if (t >= 1) return;
        float fade = t > 0.85f ? (1 - t) / 0.15f : 1;
        int alpha = Math.max(8, (int) (255 * fade));
        // Ola se "eikoniki" othoni ypsous 270
        float unit = g.guiHeight() / 270f;
        int w = (int) (g.guiWidth() / unit);

        g.pose().pushMatrix();
        g.pose().scale(unit, unit);

        if (current.amount() < PARTY) {
            // 10M - 50M: karta pano deksia
            float in = Math.min(1, age / 300f);
            int x = (int) (w - 164 * Math.min(in, fade));
            g.fill(x, 8, x + 160, 52, argb((int) (200 * fade), 0x101018));
            g.fill(x, 8, x + 160, 10, argb(alpha, 0xFFD700));
            PlayerFaceExtractor.extractRenderState(g, skin.get().playerSkin(), x + 6, 15, 32);
            g.text(font, current.name(), x + 44, 17, argb(alpha, 0xFFFFFF));
            g.text(font, "PAID YOU " + current.label(), x + 44, 31, argb(alpha, 0x55FF55));
            Random r = new Random(start);
            for (int i = 0; i < 30; i++) {
                float k = ((age / 900f) + r.nextFloat()) % 1;
                int px = x + r.nextInt(160);
                int py = 52 + (int) (k * 40);
                g.fill(px, py, px + 2, py + 2, argb((int) (255 * fade * (1 - k)), 0xFFDD22));
            }
            g.pose().popMatrix();
            return;
        }

        boolean party = current.amount() < BIG;
        int tier = party ? -1 : Scenes.tier(current.amount());
        float shake = tier >= 9 ? (2 + tier / 10f) * fade : 0;

        g.pose().pushMatrix();
        g.pose().translate((random.nextFloat() - 0.5f) * shake, (random.nextFloat() - 0.5f) * shake);
        Scenes scenes = new Scenes(g, font, w, 270, age, t, fade, start);
        String title;
        if (party) {
            scenes.party();
            title = "BIG PAY!";
        } else {
            scenes.show(tier);
            title = Scenes.title(tier);
        }
        if (lights && (party || tier >= 3)) scenes.lights();
        g.pose().popMatrix();

        // Megalos titlos pano
        float pop = Math.min(1, age / 400f);
        float size = (2.6f + (float) Math.sin(age / 200.0) * 0.15f) * Math.max(0.05f, pop);
        g.pose().pushMatrix();
        g.pose().translate(w / 2f, 30);
        g.pose().scale(size, size);
        g.centeredText(font, title, 0, -4, argb(alpha, 0xFFD700));
        g.pose().popMatrix();

        // Kefali kai onoma gyrnane giro giro, xoris karta mprosta
        double a = age / 900.0;
        g.pose().pushMatrix();
        g.pose().translate(w / 2f + (float) Math.cos(a) * w * 0.3f, 155 + (float) Math.sin(a) * 60);
        PlayerFaceExtractor.extractRenderState(g, skin.get().playerSkin(), -20, -40, 40);
        g.centeredText(font, current.name(), 0, 4, argb(alpha, 0xFFFFFF));
        g.centeredText(font, current.label(), 0, 15, argb(alpha, 0x55FF55));
        g.pose().popMatrix();

        g.pose().popMatrix();
    }

    private static int argb(int alpha, int rgb) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | rgb;
    }
}
