package studio.modroll.critfall.api.event;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * A mod's fire touched a block without setting fire there, as a fire bolt that ends on a candle or a fuse. The mod
 * whose fire it was posts it through {@link CritfallEvents#postFireReachedBlock}; any mod can listen and light what
 * it owns. Posting changes nothing by itself. Since 0.2.27.
 *
 * @param cause the entity the fire came from, such as its caster, if any
 */
public record FireReachedBlockEvent(ServerLevel level, BlockPos pos, Optional<Entity> cause) {

    public FireReachedBlockEvent {
        Objects.requireNonNull(level, "level");
        pos = Objects.requireNonNull(pos, "pos").immutable();
        Objects.requireNonNull(cause, "cause");
    }
}
