package io.github.nwrenger.disabledimensionsreimagined.config;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import org.jspecify.annotations.Nullable;

public class Dimension {

    public boolean disabled;
    public Message message;
    public Condition[] conditions;

    public Dimension(
        boolean disabled,
        Message message,
        Condition[] conditions
    ) {
        this.disabled = disabled;
        this.message = message;
        this.conditions = conditions;
    }

    public static void validate(@Nullable Dimension dimension) {
        if (dimension == null) {
            throw new IllegalStateException(
                "[Disable Dimensions Reimagined] `dimension` must not be null"
            );
        }

        Message.validate(dimension.message);

        if (dimension.conditions == null) {
            throw new IllegalStateException(
                "[Disable Dimensions Reimagined] `dimension.conditions` must not be null"
            );
        }

        for (Condition condition : dimension.conditions) {
            Condition.validate(condition);
        }
    }

    private static @Nullable Entity getOwner(Entity entity) {
        if (entity instanceof TraceableEntity ownable) {
            return ownable.getOwner();
        } else if (entity instanceof OwnableEntity ownable) {
            return ownable.getOwner();
        } else {
            return null;
        }
    }

    private static boolean isPlayer(@Nullable Entity entity) {
        return entity instanceof ServerPlayer;
    }

    private boolean isDisabledByRules(Entity entity) {
        for (Condition condition : this.conditions) {
            if (condition.check(entity)) {
                return condition.disabled;
            }
        }

        return this.disabled;
    }

    public boolean isDisabled(Entity entity) {
        // Check player owner, if allowed, let the entity pass
        Entity owner = getOwner(entity);
        if (owner != null && isPlayer(owner) && isDisabledByRules(owner)) {
            return true;
        }

        // Check all passengers, if they are all allowed, let the entity pass
        var passengers = entity.getPassengers();
        for (Entity passenger : passengers) {
            if (isDisabled(passenger)) {
                return true;
            }
        }

        if (!isPlayer(entity) && (isPlayer(owner) || !passengers.isEmpty())) {
            return false; // Everyone checked was allowed, let the non-player entity pass
        }

        // Otherwise, check the entity itself
        return isDisabledByRules(entity);
    }

    public void denyVfx(ServerPlayer player) {
        Message message = this.message;

        player.displayClientMessage(
            Component.literal(message.text).withColor(
                TextColor.parseColor(message.color).result().get().getValue()
            ),
            true
        );

        player.addEffect(
            new MobEffectInstance(
                MobEffects.MOVEMENT_SLOWDOWN,
                20,
                5,
                true,
                false,
                false
            )
        );

        player.connection.send(
            new ClientboundSoundEntityPacket(
                SoundEvents.NOTE_BLOCK_BASS,
                SoundSource.MASTER,
                player,
                1.0F,
                0.5F,
                player.getRandom().nextLong()
            )
        );
    }
}
