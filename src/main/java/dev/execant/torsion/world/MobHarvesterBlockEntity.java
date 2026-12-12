/*
 * Mob harvester: a beam over its top that holds mobs still and cuts them
 * down as if its owner had, so that they drop what a player's kill does.
 * Sharpness on it adds 2 damage a level, Fire Aspect sets them alight
 * for 2 seconds a level, Silk Touch takes a head one blow in 20, Looting
 * works as on a sword, and with Infinity they drop all they wear.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.mojang.authlib.GameProfile;

import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

public final class MobHarvesterBlockEntity extends DriveBlockEntity {
    static final long MIN_POWER = 4096;
    /* The beam is this many blocks tall, a block more for each STEP watts, up to TALLEST */
    static final int HEIGHT = 2;
    static final long STEP = 524288;
    static final int TALLEST = 6;
    private static final DustParticleOptions BEAM = new DustParticleOptions(0xFF2020, 0.6F);
    static final int SHARPNESS_DAMAGE = 2;
    static final int FIRE_SECONDS = 2;
    static final int HEAD_ODDS = 20;
    private static final Map<EntityType<?>, Item> HEADS = Map.of(
            EntityTypes.ZOMBIE, Items.ZOMBIE_HEAD,
            EntityTypes.SKELETON, Items.SKELETON_SKULL,
            EntityTypes.WITHER_SKELETON, Items.WITHER_SKELETON_SKULL,
            EntityTypes.CREEPER, Items.CREEPER_HEAD,
            EntityTypes.PIGLIN, Items.PIGLIN_HEAD);

    private final MachineEnchantments enchantments = new MachineEnchantments(Set.of(Enchantments.INFINITY,
            Enchantments.SHARPNESS, Enchantments.FIRE_ASPECT, Enchantments.SILK_TOUCH, Enchantments.LOOTING));
    private @Nullable GameProfile owner;

    public MobHarvesterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.MOB_HARVESTER.get(), pos, state);
    }

    void owner(GameProfile profile) {
        owner = profile;
        setChanged();
    }

    static int height(long power) {
        return (int) Math.min(TALLEST, HEIGHT + power / STEP);
    }

    /* Six times the doublings of 2 + P / 8192 */
    static int damage(long power) {
        return (int) (6 * Math.log(2 + 0.5 * power / MIN_POWER) / Math.log(2));
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.power() < MIN_POWER) {
            return;
        }
        int height = height(in.power());
        AABB beam = new AABB(worldPosition.above()).expandTowards(0, height - 1, 0);
        boolean caught = false;
        int damage = damage(in.power()) + SHARPNESS_DAMAGE * enchantments.level(Enchantments.SHARPNESS);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, beam, e -> e.isAlive() && !(e instanceof Villager))) {
            caught = true;
            strike(level, mob, damage);
            /* Cancels the knockback too, which would carry it out of the beam */
            mob.setDeltaMovement(Vec3.ZERO);
            mob.hurtMarked = true;
        }
        if (caught && level.getGameTime() % 4 == 0) {
            level.sendParticles(BEAM, worldPosition.getX() + 0.5, worldPosition.getY() + 1 + height / 2.0,
                    worldPosition.getZ() + 0.5, 4 * height, 0.05, height / 4.0, 0.05, 0);
        }
    }

    private void strike(ServerLevel level, Mob mob, int damage) {
        if (enchantments.level(Enchantments.INFINITY) > 0) {
            for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                mob.setGuaranteedDrop(slot);
            }
        }
        Player killer = killer(level);
        boolean armed = killer instanceof FakePlayer && enchantments.level(Enchantments.LOOTING) > 0;
        if (armed) {
            killer.setItemInHand(InteractionHand.MAIN_HAND, enchantments.onto(new ItemStack(getBlockState()
                    .getBlock())));
        }
        mob.hurtServer(level, level.damageSources().playerAttack(killer), damage);
        if (armed) {
            killer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        int fire = enchantments.level(Enchantments.FIRE_ASPECT);
        if (fire > 0) {
            mob.igniteForSeconds(FIRE_SECONDS * fire);
        }
        Item head = HEADS.get(mob.getType());
        if (head != null && enchantments.level(Enchantments.SILK_TOUCH) > 0
                && level.getRandom().nextInt(HEAD_ODDS) == 0) {
            mob.spawnAtLocation(level, head);
        }
    }

    /*
     * The owner if about, else a stand-in under the owner's name, so the kill is a player's either way. With
     * Looting it is always the stand-in, which holds the harvester's enchantments for the blow.
     */
    private Player killer(ServerLevel level) {
        if (owner == null) {
            return FakePlayerFactory.getMinecraft(level);
        }
        Player online = level.getPlayerByUUID(owner.id());
        if (online != null && enchantments.level(Enchantments.LOOTING) == 0) {
            return online;
        }
        return FakePlayerFactory.get(level, owner);
    }

    @Override
    public MachineEnchantments enchantments() {
        return enchantments;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 1;
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (owner != null) {
            out.store("owner", UUIDUtil.CODEC, owner.id());
            out.putString("owner_name", owner.name());
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        Optional<UUID> id = in.read("owner", UUIDUtil.CODEC);
        owner = id.map(u -> new GameProfile(u, in.getStringOr("owner_name", ""))).orElse(null);
    }
}
