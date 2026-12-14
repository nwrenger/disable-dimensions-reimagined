package io.github.nwrenger.disabledimensionsreimagined.mixin;

import io.github.nwrenger.disabledimensionsreimagined.Common;
import io.github.nwrenger.disabledimensionsreimagined.DimensionTravel;
import io.github.nwrenger.disabledimensionsreimagined.config.Dimension;
import java.util.Set;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin implements DimensionTravel {

    @Shadow
    private @Nullable Vec3 enteredNetherPosition;

    @Unique
    private boolean disabledimensionsreimagined$allowed = false;

    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void disabledimensionsreimagined$disableDimensionTravel(
        final DimensionTransition transition,
        CallbackInfoReturnable<Entity> callback
    ) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        ServerLevel currentLevel = player.serverLevel();
        ServerLevel newLevel = transition.newLevel();

        if (newLevel.dimension() == currentLevel.dimension()) {
            return;
        }

        if (this.disabledimensionsreimagined$allowed) {
            return;
        }

        Dimension dimension = Common.getConfig().getDimension(
            newLevel.dimension().location()
        );
        if (dimension == null) {
            return;
        }

        if (!dimension.isDisabled(player)) {
            return;
        }

        dimension.denyVfx(player);

        callback.setReturnValue(null);
    }

    public void disabledimensionsreimagined$checkTeleport(
        ResourceKey<Level> from,
        ResourceKey<Level> to
    ) {
        ServerPlayer player = (ServerPlayer) (Object) this;

        Dimension dimension = Common.getConfig().getDimension(to.location());
        if (dimension == null) {
            return;
        }

        if (!dimension.isDisabled(player)) {
            return;
        }

        if (to.equals(Level.NETHER) && this.enteredNetherPosition != null) {
            this.disabledimensionsreimagined$teleportBack(
                player,
                this.enteredNetherPosition,
                player.getYRot(),
                player.getXRot(),
                from,
                dimension
            );
        } else {
            DimensionTransition transition =
                player.findRespawnPositionAndUseSpawnBlock(
                    false,
                    DimensionTransition.DO_NOTHING
                );

            this.disabledimensionsreimagined$teleportBack(
                player,
                transition.pos(),
                transition.yRot(),
                transition.xRot(),
                transition.newLevel().dimension(),
                dimension
            );
        }
    }

    private void disabledimensionsreimagined$teleportBack(
        ServerPlayer player,
        Vec3 position,
        float yRot,
        float xRot,
        ResourceKey<Level> to,
        Dimension dimension
    ) {
        if (this.disabledimensionsreimagined$allowed) {
            return;
        }

        ServerLevel returnLevel = player.level().getServer().getLevel(to);
        if (returnLevel == null) {
            return;
        }

        this.disabledimensionsreimagined$allowed = true;

        try {
            player.teleportTo(
                returnLevel,
                position.x,
                position.y,
                position.z,
                Set.of(),
                yRot,
                xRot
            );
        } finally {
            this.disabledimensionsreimagined$allowed = false;
            dimension.denyVfx(player);
        }
    }
}
