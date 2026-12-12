/*
 * Turret: driven through the block it is fixed to, it looks round its
 * range for the nearest monster, or player not let off, that it can see
 * and can aim at, no more than 10 degrees below level (above, hung),
 * and swings toward a point a quarter of the way up it: two degrees a
 * tick round, one up or down.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class TurretBlockEntity extends DriveBlockEntity implements Ranged {
    static final float LOWEST = -10;
    static final float AIM_TOLERANCE = 5;
    private static final float SYNC_STEP = 0.5F;

    /* Round from south toward east, and up from level, in degrees */
    protected float yaw;
    protected float pitch;
    private float sentYaw;
    private float sentPitch;
    private boolean players = true;
    private @Nullable NameAndId placer;
    private final List<NameAndId> spared = new ArrayList<>();

    protected TurretBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    abstract long minPower();

    @Override
    public int maxRange() {
        return range();
    }

    /** Each tick it has power for, with the point it is swinging toward, if any. */
    abstract void act(ServerLevel level, Drive in, @Nullable Vec3 target);

    /** Each tick without enough power. */
    void idle(ServerLevel level) {
    }

    int minSpeed() {
        return 0;
    }

    int minTorque() {
        return 0;
    }

    /* How far off the point it aims at may wander, in blocks either way */
    double jitter() {
        return 0;
    }

    float swing() {
        return 1;
    }

    /* How far above its mark it holds its aim, in degrees */
    float lift() {
        return 0;
    }

    public boolean hanging() {
        return getBlockState().getValue(TurretBlock.HANGING);
    }

    public float yaw() {
        return yaw;
    }

    public float pitch() {
        return pitch;
    }

    void setPlacer(NameAndId who) {
        placer = who;
        setChanged();
    }

    public boolean placedBy(UUID id) {
        return placer != null && placer.id().equals(id);
    }

    public boolean placedBy(Player p) {
        return placedBy(p.getUUID());
    }

    /** Switches whether it shoots at players, true if it now does. */
    public boolean switchPlayers() {
        players = !players;
        setChanged();
        return players;
    }

    public void spare(NameAndId who) {
        if (spared.stream().noneMatch(s -> s.id().equals(who.id()))) {
            spared.add(who);
            setChanged();
        }
    }

    /** Lets the {@code i}-th spared player off the list. */
    void forgive(int i) {
        spared.remove(i);
        setChanged();
    }

    List<String> sparedNames() {
        return spared.stream().map(NameAndId::name).toList();
    }

    public boolean spares(Player p) {
        return p.isCreative() || p.isSpectator() || placedBy(p)
                || spared.stream().anyMatch(s -> s.id().equals(p.getUUID()));
    }

    /** Shows its placer the players it spares, each a button that lets them off. */
    public void openSpared(ServerPlayer p) {
        List<String> names = sparedNames();
        Component title = Component.translatable("gui.torsion.spared_players",
                placer == null ? "?" : placer.name(), getBlockState().getBlock().getName());
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new SparedPlayersMenu(id, this), title),
                buf -> buf.writeCollection(names, FriendlyByteBuf::writeUtf));
    }

    /** Its placer, while in this level. */
    @Nullable Player placer(ServerLevel level) {
        return placer == null ? null : level.getPlayerByUUID(placer.id());
    }

    /** Where shots leave: the middle of its head, high in the block standing, low in it hung. */
    public Vec3 muzzle() {
        return Vec3.atBottomCenterOf(worldPosition).add(0, hanging() ? 0.25 : 0.75, 0);
    }

    /** The way it points, a unit vector. */
    public Vec3 aim() {
        return aim(0);
    }

    /** The way it points, raised {@code raise} degrees more, a unit vector. */
    Vec3 aim(float raise) {
        float up = (pitch + raise) * Mth.DEG_TO_RAD;
        float round = yaw * Mth.DEG_TO_RAD;
        return new Vec3(Mth.cos(up) * Mth.sin(round), Mth.sin(up), Mth.cos(up) * Mth.cos(round));
    }

    @Override
    protected void tick(ServerLevel level) {
        Direction from = hanging() ? Direction.UP : Direction.DOWN;
        Drive in = DriveSource.read(level, worldPosition, from);
        setInput(in);
        if (in.power() < minPower() || in.omega() < minSpeed() || in.torque() < minTorque()) {
            idle(level);
            return;
        }
        LivingEntity mark = mark(level);
        Vec3 target = mark == null ? null : mark.position().add(scatter(level.getRandom()),
                mark.getEyeHeight() * 0.25 + scatter(level.getRandom()), scatter(level.getRandom()));
        if (target != null) {
            swingTo(target);
        }
        act(level, in, target);
        if (Math.abs(yaw - sentYaw) >= SYNC_STEP || Math.abs(pitch - sentPitch) >= SYNC_STEP) {
            sentYaw = yaw;
            sentPitch = pitch;
            sync();
        }
    }

    private double scatter(RandomSource rand) {
        return jitter() == 0 ? 0 : (rand.nextDouble() * 2 - 1) * jitter();
    }

    private @Nullable LivingEntity mark(ServerLevel level) {
        Vec3 c = Vec3.atCenterOf(worldPosition);
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(range()),
                this::targets)) {
            double d = e.position().distanceToSqr(c);
            if (d < nearest && reachable(e, c) && seen(level, e)) {
                nearest = d;
                best = e;
            }
        }
        return best;
    }

    /** Whether it would shoot at {@code e}, seen and in reach. */
    public boolean targets(LivingEntity e) {
        if (!e.isAlive() || e.getHealth() <= 0) {
            return false;
        }
        return e instanceof Enemy || players && e instanceof Player p && !spares(p);
    }

    /* Within its swing: no lower than 10 degrees below level standing, no higher than 10 above hung */
    private boolean reachable(LivingEntity e, Vec3 c) {
        Vec3 d = e.position().subtract(c);
        double up = Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        return hanging() ? up <= -LOWEST : up >= LOWEST;
    }

    /* From its head, which stands clear of its own block's shape */
    private boolean seen(ServerLevel level, LivingEntity e) {
        Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0);
        return level.clip(new ClipContext(muzzle(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e))
                .getType() == HitResult.Type.MISS;
    }

    private void swingTo(Vec3 target) {
        Vec3 d = target.subtract(Vec3.atCenterOf(worldPosition));
        float wantYaw = (float) Math.toDegrees(Math.atan2(d.x, d.z));
        float wantPitch = (float) Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())) + lift();
        float round = Mth.wrapDegrees(wantYaw - yaw);
        yaw = Mth.wrapDegrees(yaw + Math.clamp(round, -2 * swing(), 2 * swing()));
        pitch += Math.clamp(wantPitch - pitch, -swing(), swing());
        pitch = hanging() ? Math.min(pitch, -LOWEST) : Math.max(pitch, LOWEST);
    }

    /** Whether it points within 5 degrees of {@code target}. */
    boolean onTarget(Vec3 target) {
        Vec3 d = target.subtract(Vec3.atCenterOf(worldPosition));
        float wantYaw = (float) Math.toDegrees(Math.atan2(d.x, d.z));
        float wantPitch = (float) Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())) + lift();
        return Math.abs(Mth.wrapDegrees(wantYaw - yaw)) <= AIM_TOLERANCE
                && Math.abs(wantPitch - pitch) <= AIM_TOLERANCE;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putFloat("yaw", yaw);
        out.putFloat("pitch", pitch);
        out.putBoolean("players", players);
        out.storeNullable("placer", NameAndId.CODEC, placer);
        out.store("spared", NameAndId.CODEC.listOf(), spared);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        yaw = in.getFloatOr("yaw", 0);
        pitch = in.getFloatOr("pitch", 0);
        players = in.getBooleanOr("players", true);
        placer = in.read("placer", NameAndId.CODEC).orElse(null);
        spared.clear();
        in.read("spared", NameAndId.CODEC.listOf()).ifPresent(spared::addAll);
    }
}
