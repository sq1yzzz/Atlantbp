package world.atlant.quest.render;

import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import world.atlant.quest.AtlantQuestPro;
import world.atlant.quest.model.Cosmetic;
import world.atlant.quest.model.PlayerData;
import world.atlant.quest.model.Quest;
import world.atlant.quest.util.Text;
import java.util.*;

public final class RenderEngine implements Listener {
    private static final class Visual {
        final List<ItemDisplay> arrow = new ArrayList<>(), hat = new ArrayList<>(), pet = new ArrayList<>();
        ItemDisplay left, right, mHat, mPet, mArrow;
        TextDisplay label;
        Vector last, petPos;
    }

    /** Косметика с готовыми моделями antlant:cos/<id>; всё остальное рисуется по parts из cosmetics.yml */
    private static final Set<String> MODELS = Set.of(
            "hat_dragon", "hat_beacon", "hat_space", "hat_amethyst", "hat_skull", "hat_totem", "hat_lantern", "hat_cake",
            "hat_pumpkin", "hat_star", "hat_conduit", "hat_crown", "hat_santa", "hat_cylinder", "hat_halo", "hat_horns",
            "wings_fire", "wings_angel", "wings_dragon", "wings_soul", "wings_sakura", "wings_storm", "wings_crystal",
            "pet_star", "pet_slime", "pet_heart", "pet_skull", "pet_eye", "pet_bee", "pet_ghost",
            "arrow_default", "arrow_fire", "arrow_end", "arrow_trident");

    private final AtlantQuestPro pl;
    private final NamespacedKey key;
    private final Map<UUID, Visual> visuals = new HashMap<>();
    private long t;

    public RenderEngine(AtlantQuestPro pl) {
        this.pl = pl;
        key = new NamespacedKey(pl, "display");
        pl.getServer().getPluginManager().registerEvents(this, pl);
    }

    // пассажиры мешают переходу между мирами: снимаем заранее, tick() создаст заново
    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        if (e.getTo().getWorld() != e.getFrom().getWorld()) remove(e.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        remove(e.getPlayer());
    }

    public void tick() {
        t++;
        for (Player p : pl.getServer().getOnlinePlayers()) {
            PlayerData d = pl.data(p);
            if (d == null || p.isDead() || p.getGameMode() == GameMode.SPECTATOR || p.isInvisible()
                    || p.hasPotionEffect(PotionEffectType.INVISIBILITY)
                    || p.getMetadata("vanished").stream().anyMatch(m -> m.asBoolean())) {
                remove(p);
                continue;
            }
            Visual v = visuals.computeIfAbsent(p.getUniqueId(), k -> new Visual());
            Vector now = p.getLocation().toVector();
            Vector move = v.last == null ? new Vector() : now.clone().subtract(v.last);
            if (move.lengthSquared() > 4) move.zero();
            v.last = now;
            // упреждение компенсирует задержку интерполяции
            Location base = p.getLocation().add(move.clone().multiply(2));
            hat(p, d, v, base);
            pet(p, d, v, base);
            if (t % Math.max(1, pl.getConfig().getInt("render.period", 2)) == 0) arrow(p, d, v, base);
            wings(p, d, v, base);
            Cosmetic trail = pl.cosmetics().visible(p, d, Cosmetic.Type.TRAIL);
            if (trail != null && t % 3 == 0 && move.lengthSquared() > 0.005)
                particle(p, trail.particle(), p.getLocation().add(0, 0.15, 0), 2, 0.2);
        }
    }

    private void hat(Player p, PlayerData d, Visual v, Location base) {
        Cosmetic c = pl.cosmetics().visible(p, d, Cosmetic.Type.HAT);
        if (c == null || p.isGliding() || p.isSwimming()) { drop(v.hat); v.mHat = kill(v.mHat); return; }
        Location l = base.clone().add(0, p.getEyeHeight(), 0);
        l.setYaw(p.getLocation().getYaw());
        l.setPitch(Math.max(-60, Math.min(60, p.getLocation().getPitch())));
        if (MODELS.contains(c.id())) {
            drop(v.hat);
            // пассажир: клиент двигает шляпу вместе с игроком без отставания
            float y = (float) (p.getEyeHeight() + 0.12 - p.getHeight());
            v.mHat = model(v.mHat, c, c.id(), l, ItemDisplay.ItemDisplayTransform.HEAD, new Vector3f(0, y, 0), new Quaternionf(), 1f, 2, null);
            mount(p, v.mHat, l.getYaw(), l.getPitch());
            // шлем перекрывает лицо, поэтому владельцу не показываем
            if (c.id().equals("hat_space")) p.hideEntity(pl, v.mHat);
            return;
        }
        v.mHat = kill(v.mHat);
        Quaternionf turn = new Quaternionf().rotationY(c.spin() ? t * 0.08f : 0);
        rig(v.hat, c, l, turn, 1, null, c.spin() && t % 2 == 0);
    }

    private void pet(Player p, PlayerData d, Visual v, Location base) {
        Cosmetic c = pl.cosmetics().visible(p, d, Cosmetic.Type.PET);
        if (c == null) { drop(v.pet); v.mPet = kill(v.mPet); v.petPos = null; return; }
        if (MODELS.contains(c.id())) { // место у плеча задано display.head модели
            drop(v.pet);
            Location at = base.clone().add(0, p.isSneaking() ? 1.1 : 1.35, 0);
            at.setYaw(p.getBodyYaw());
            at.setPitch(0);
            v.mPet = model(v.mPet, c, c.id(), at, ItemDisplay.ItemDisplayTransform.HEAD,
                    new Vector3f(-0.35f, (float) Math.sin(t * 0.1) * 0.08f, -0.35f), new Quaternionf(), 1f, 3, null);
            return;
        }
        v.mPet = kill(v.mPet);
        double a = Math.toRadians(p.getLocation().getYaw());
        Vector goal = base.toVector().add(new Vector(-Math.cos(a) * 0.9, 1.5 + Math.sin(t * 0.1) * 0.12, -Math.sin(a) * 0.9));
        // питомец догоняет хозяина плавно, а не приклеен к плечу
        if (v.petPos == null || v.petPos.distanceSquared(goal) > 36) v.petPos = goal;
        else v.petPos.add(goal.subtract(v.petPos).multiply(0.2));
        Location l = v.petPos.toLocation(p.getWorld(), c.spin() ? (t * 5) % 360 : p.getLocation().getYaw(), 0);
        rig(v.pet, c, l, new Quaternionf(), 2, null, t % 2 == 0);
    }

    private void arrow(Player p, PlayerData d, Visual v, Location base) {
        var active = pl.quests().active(d);
        Quest q = active == null ? null : active.quest();
        Location target = q == null || d.arrowHidden ? null : q.point();
        Cosmetic c = pl.cosmetics().visible(p, d, Cosmetic.Type.ARROW);
        double reach = pl.getConfig().getDouble("render.reach-distance", 3.5);
        if (c == null || target == null || target.getWorld() != p.getWorld() || target.distance(p.getLocation()) < reach) {
            drop(v.arrow);
            v.mArrow = kill(v.mArrow);
            v.label = kill(v.label);
            return;
        }
        double yaw = Math.toRadians(p.getLocation().getYaw()), fwd = pl.getConfig().getDouble("render.arrow-forward", 1.8);
        Location l = base.clone().add(-Math.sin(yaw) * fwd, pl.getConfig().getDouble("render.arrow-height", 2.35), Math.cos(yaw) * fwd);
        l.setYaw(0);
        l.setPitch(0);
        Vector dv = target.toVector().add(new Vector(0, 1, 0)).subtract(l.toVector());
        if (dv.lengthSquared() < 0.01) dv = new Vector(0, -1, 0);
        Vector3f dir = dv.toVector3f().normalize();
        Quaternionf rot = new Quaternionf().rotationY((float) Math.atan2(dir.x, dir.z))
                .rotateX((float) -Math.asin(Math.max(-1, Math.min(1, dir.y))));
        // лёгкий «толчок» вперёд-назад, чтобы стрелка выглядела живой
        Location body = l.clone().add(Vector.fromJOML(dir).multiply(Math.sin(t * 0.2) * 0.08));
        if (MODELS.contains(c.id())) {
            drop(v.arrow);
            v.mArrow = model(v.mArrow, c, c.id(), body, ItemDisplay.ItemDisplayTransform.NONE, new Vector3f(), rot, 0.8f, 2, p);
        } else {
            v.mArrow = kill(v.mArrow);
            rig(v.arrow, c, body, rot, 2, p, true);
        }

        Location text = l.clone().add(0, 0.5, 0);
        if (v.label == null || !v.label.isValid() || v.label.getWorld() != text.getWorld() || v.label.getLocation().distanceSquared(text) > 64) {
            kill(v.label);
            v.label = text.getWorld().spawn(text, TextDisplay.class, e -> {
                setup(e, "label", 2);
                e.setVisibleByDefault(false);
                e.setBillboard(Display.Billboard.CENTER);
                e.setShadowed(true);
                e.setSeeThrough(true);
                transform(e, new Quaternionf(), 0.7f);
            });
            p.showEntity(pl, v.label);
        } else v.label.teleport(text);
        v.label.text(Text.c(q.name() + " <gray>[ <aqua>" + (int) target.distance(p.getLocation()) + "м <gray>]"));
        p.spawnParticle(c.particle(), l.clone().subtract(Vector.fromJOML(dir).multiply(0.45)), 1, 0, 0, 0, 0);
    }

    private void wings(Player p, PlayerData d, Visual v, Location base) {
        Cosmetic c = pl.cosmetics().visible(p, d, Cosmetic.Type.WINGS);
        if (c == null || p.isGliding() || p.isSwimming()) {
            v.left = kill(v.left);
            v.right = kill(v.right);
            return;
        }
        if (MODELS.contains(c.id())) {
            Location at = p.getLocation().add(0, p.isSneaking() ? 0.95 : 1.2, 0);
            float yaw = p.getBodyYaw(), wave = 0.2f + 0.18f * (float) Math.sin(t * 0.15);
            at.setYaw(yaw);
            at.setPitch(0);
            // высота относительно точки посадки пассажира; pitch всегда 0
            Vector3f off = new Vector3f(0, (float) ((p.isSneaking() ? 1.35 : 1.6) - p.getHeight()), 0.05f);
            v.left = model(v.left, c, c.id() + "_l", at, ItemDisplay.ItemDisplayTransform.HEAD, off, new Quaternionf().rotationY(-wave), 1f, 2, null);
            v.right = model(v.right, c, c.id() + "_r", at, ItemDisplay.ItemDisplayTransform.HEAD, off, new Quaternionf().rotationY(wave), 1f, 2, null);
            mount(p, v.left, yaw, 0);
            mount(p, v.right, yaw, 0);
            if (t % 6 == 0) {
                double a = Math.toRadians(p.getBodyYaw());
                for (int side = -1; side <= 1; side += 2)
                    particle(p, c.particle(), at.clone().add(side * Math.cos(a) + Math.sin(a) * 0.3, 0.3, side * Math.sin(a) - Math.cos(a) * 0.3), 1, 0.05);
            }
            return;
        }
        if (t % 3 != 0) return;
        float yaw = (float) Math.toRadians(-p.getBodyYaw());
        float flap = 0.35f + 0.25f * (float) Math.sin(t * 0.13);
        Location origin = base.clone().add(0, p.isSneaking() ? 0.95 : 1.2, 0);
        double range = Math.pow(pl.getConfig().getDouble("render.view-range", 48), 2);
        List<Player> viewers = origin.getWorld().getPlayers().stream()
                .filter(o -> o.canSee(p) && o.getLocation().distanceSquared(origin) < range).toList();

        for (int side = -1; side <= 1; side += 2) {
            Wing w = new Wing(origin, yaw, flap, side, c, viewers);
            if (c.dragon()) dragon(w); else feathers(w);
            particle(p, c.particle(), w.at(1.6, 0.35), 1, 0.02);

            if (c.item() == null || !c.item().isItem()) continue;
            Location tip = w.at(1.7, 0.45);
            tip.setYaw(p.getBodyYaw());
            ItemDisplay e = single(side < 0 ? v.left : v.right, c, tip);
            if (side < 0) v.left = e; else v.right = e;
        }
        if (c.item() == null) { v.left = kill(v.left); v.right = kill(v.right); }
    }

    /** Одно крыло в плоских координатах: u — от спины в сторону, h — вверх */
    private record Wing(Location origin, float yaw, float flap, int side, Cosmetic c, List<Player> viewers) {
        Location at(double u, double h) {
            Vector3f point = new Vector3f((float) (side * u), 0, 0).rotateY(side * flap).add(0, (float) h, -0.28f).rotateY(yaw);
            return origin.clone().add(point.x, point.y, point.z);
        }
        void dot(double u, double h, double fade) {
            var dust = new Particle.DustOptions(mix(c.from(), c.to(), fade), 0.65f);
            Location l = at(u, h);
            for (Player o : viewers) o.spawnParticle(Particle.DUST, l, 1, 0, 0, 0, 0, dust);
        }
        void line(double u1, double h1, double u2, double h2, int steps, double fadeFrom, double fadeTo) {
            for (int i = 0; i <= steps; i++) {
                double k = (double) i / steps;
                dot(u1 + (u2 - u1) * k, h1 + (h2 - h1) * k, fadeFrom + (fadeTo - fadeFrom) * k);
            }
        }
        private static Color mix(Color a, Color b, double k) {
            return Color.fromRGB((int) (a.getRed() + (b.getRed() - a.getRed()) * k),
                    (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * k),
                    (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * k));
        }
    }

    // верхняя кромка — кривая Безье, от неё вниз растут перья разной длины
    private void feathers(Wing w) {
        for (int i = 0; i <= 11; i++) {
            double s = i / 11.0, r = 1 - s;
            double u = r * r * 0.12 + 2 * r * s * 0.7 + s * s * 1.65;
            double h = r * r * 0.1 + 2 * r * s * 0.95 + s * s * 0.35;
            w.dot(u, h, 0);
            double length = 0.3 + 0.65 * Math.sin(s * 2.4);
            w.line(u, h - 0.07, u + length * s * 0.5, h - length, 4, 0.2, 1);
        }
    }

    // кости-пальцы из запястья и перепонка «волной» между их кончиками
    private void dragon(Wing w) {
        double[][] tips = {{1.75, 0.45}, {1.5, -0.25}, {1.05, -0.55}, {0.5, -0.55}};
        w.line(0.12, 0.05, 0.75, 0.7, 7, 0, 0);
        for (int i = 0; i < tips.length; i++) {
            w.line(0.75, 0.7, tips[i][0], tips[i][1], 8, 0, 0.3);
            double[] next = i + 1 < tips.length ? tips[i + 1] : new double[]{0.12, -0.1};
            for (int j = 1; j < 6; j++) {
                double k = j / 6.0;
                w.dot(tips[i][0] + (next[0] - tips[i][0]) * k,
                        tips[i][1] + (next[1] - tips[i][1]) * k + Math.sin(k * Math.PI) * 0.18, 1);
            }
        }
    }

    /** Ставит модель из деталей; пересоздаёт, только если сменился предмет или мир */
    private void rig(List<ItemDisplay> list, Cosmetic c, Location l, Quaternionf base, int smooth, Player owner, boolean animate) {
        boolean fresh = list.size() != c.parts().size() || !list.stream().allMatch(e -> e.isValid()
                && e.getWorld() == l.getWorld() && e.getLocation().distanceSquared(l) < 64
                && c.id().equals(e.getPersistentDataContainer().get(key, PersistentDataType.STRING)));
        if (fresh) {
            drop(list);
            for (var part : c.parts()) {
                ItemDisplay e = l.getWorld().spawn(l, ItemDisplay.class, x -> {
                    setup(x, c.id(), smooth);
                    x.setItemStack(new ItemStack(part.material()));
                    if (c.glow()) x.setBrightness(new Display.Brightness(15, 15));
                    if (owner != null) x.setVisibleByDefault(false); // стрелку видит только владелец
                });
                if (owner != null) owner.showEntity(pl, e);
                list.add(e);
            }
        }
        for (int i = 0; i < list.size(); i++) {
            ItemDisplay e = list.get(i);
            if (!fresh) e.teleport(l);
            if (!fresh && !animate) continue;
            var part = c.parts().get(i);
            Vector3f offset = base.transform(new Vector3f(part.x(), part.y(), part.z()));
            float wave = (float) Math.toRadians(part.flap() * Math.sin(t * 0.9));
            Quaternionf rot = new Quaternionf(base).rotateY((float) Math.toRadians(part.ry())).rotateZ(wave);
            e.setInterpolationDelay(0);
            e.setInterpolationDuration(2);
            e.setTransformation(new Transformation(offset, rot, new Vector3f(part.sx(), part.sy(), part.sz()), new Quaternionf()));
        }
    }

    private ItemDisplay single(ItemDisplay e, Cosmetic c, Location l) {
        if (e != null && e.isValid() && e.getWorld() == l.getWorld() && e.getLocation().distanceSquared(l) < 64
                && c.id().equals(e.getPersistentDataContainer().get(key, PersistentDataType.STRING))) {
            e.teleport(l);
            return e;
        }
        kill(e);
        return l.getWorld().spawn(l, ItemDisplay.class, x -> {
            setup(x, c.id(), 3);
            x.setItemStack(new ItemStack(c.item()));
            transform(x, new Quaternionf(), 0.3f);
        });
    }

    /** Одна сущность с моделью из ресурс-пака; пересоздаётся только при смене модели или мира */
    private ItemDisplay model(ItemDisplay e, Cosmetic c, String name, Location l, ItemDisplay.ItemDisplayTransform mode,
                              Vector3f offset, Quaternionf rot, float scale, int smooth, Player owner) {
        if (e == null || !e.isValid() || e.getWorld() != l.getWorld() || e.getLocation().distanceSquared(l) >= 64
                || !name.equals(e.getPersistentDataContainer().get(key, PersistentDataType.STRING))) {
            kill(e);
            ItemStack item = new ItemStack(Material.PAPER);
            item.editMeta(m -> m.setItemModel(new NamespacedKey("antlant", "cos/" + name)));
            e = l.getWorld().spawn(l, ItemDisplay.class, x -> {
                setup(x, name, smooth);
                x.setItemStack(item);
                x.setItemDisplayTransform(mode);
                if (c.glow()) x.setBrightness(new Display.Brightness(15, 15));
                if (owner != null) x.setVisibleByDefault(false);
            });
            if (owner != null) owner.showEntity(pl, e);
        } else if (!e.isInsideVehicle()) e.teleport(l);
        e.setInterpolationDelay(0);
        e.setInterpolationDuration(smooth);
        e.setTransformation(new Transformation(offset, rot, new Vector3f(scale), new Quaternionf()));
        return e;
    }

    private void mount(Player p, ItemDisplay e, float yaw, float pitch) {
        if (!p.equals(e.getVehicle())) p.addPassenger(e);
        e.setRotation(yaw, pitch);
    }

    private void drop(List<ItemDisplay> list) {
        list.forEach(Entity::remove);
        list.clear();
    }

    private void particle(Player owner, Particle type, Location l, int count, double spread) {
        double r = pl.getConfig().getDouble("render.view-range", 48);
        for (Player o : l.getWorld().getPlayers())
            if (o.canSee(owner) && o.getLocation().distanceSquared(l) < r * r)
                o.spawnParticle(type, l, count, spread, 0.05, spread, 0);
    }

    private void setup(Display e, String id, int smooth) {
        e.setPersistent(false);
        e.setTeleportDuration(smooth);
        e.setViewRange((float) pl.getConfig().getDouble("render.view-range", 48) / 64f);
        e.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
    }
    private void transform(Display e, Quaternionf rot, float scale) {
        e.setInterpolationDelay(0);
        e.setInterpolationDuration(2);
        e.setTransformation(new Transformation(new Vector3f(), rot, new Vector3f(scale), new Quaternionf()));
    }
    private static <T extends Entity> T kill(T e) {
        if (e != null) e.remove();
        return null;
    }
    public void remove(Player p) {
        Visual v = visuals.remove(p.getUniqueId());
        if (v == null) return;
        drop(v.arrow); drop(v.hat); drop(v.pet); kill(v.left); kill(v.right); kill(v.label);
        kill(v.mHat); kill(v.mPet); kill(v.mArrow);
    }
    public void clear() {
        pl.getServer().getOnlinePlayers().forEach(this::remove);
        for (var w : pl.getServer().getWorlds())
            for (Display e : w.getEntitiesByClass(Display.class))
                if (e.getPersistentDataContainer().has(key)) e.remove();
    }
}
