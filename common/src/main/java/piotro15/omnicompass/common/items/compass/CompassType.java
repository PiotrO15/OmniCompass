package piotro15.omnicompass.common.items.compass;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import piotro15.omnicompass.common.items.compass.targets.CompassTarget;
import piotro15.omnicompass.common.items.compass.targets.MultiTarget;
import piotro15.omnicompass.common.items.compass.targets.SingleTarget;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public record CompassType(
        List<CompassTarget> entries,
        int needleColor,
        int needleShadeColor,
        Identifier model
) {
    private static final Map<CompassType, List<SingleTarget>> CACHED_TARGETS = new HashMap<>();

    public List<SingleTarget> getTargets(ServerLevel level) {
        if (!CACHED_TARGETS.containsKey(this)) {
            CACHED_TARGETS.put(this, entries.stream().flatMap(entry -> {
                if (entry instanceof SingleTarget singleTarget) {
                    return Stream.of(singleTarget);
                } else if (entry instanceof MultiTarget multiTarget) {
                    return multiTarget.processTargets(level).stream();
                } else {
                    return Stream.of();
                }
            }).toList());
        }
        return CACHED_TARGETS.get(this);
    }

    public List<SingleTarget> getUnlockedTargets(ServerLevel level, ServerPlayer player) {
        return getTargets(level).stream().filter(target -> target.isUnlocked(player)).toList();
    }

    public static final Codec<CompassType> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    CompassTargetRegistry.CODEC.listOf().fieldOf("entries").forGetter(CompassType::entries),
                    Codec.INT.optionalFieldOf("needle_color", 0xFFFFFF).forGetter(CompassType::needleColor),
                    Codec.INT.optionalFieldOf("needle_shade_color", 0xFFFFFF).forGetter(CompassType::needleShadeColor),
                    Identifier.CODEC.optionalFieldOf("model", Identifier.withDefaultNamespace("compass")).forGetter(CompassType::model)
            ).apply(instance, CompassType::new)
    );

    public static final Codec<CompassType> NETWORK_CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.INT.optionalFieldOf("needle_color", 0xFFFFFF).forGetter(CompassType::needleColor),
                    Codec.INT.optionalFieldOf("needle_shade_color", 0xFFFFFF).forGetter(CompassType::needleShadeColor),
                    Identifier.CODEC.optionalFieldOf("model", Identifier.withDefaultNamespace("compass")).forGetter(CompassType::model)
            ).apply(instance, (needleColor, needleShadeColor, model) -> new CompassType(List.of(), needleColor, needleShadeColor, model))
    );

    public static class CompassTypeBuilder {
        private List<CompassTarget> entries;
        private int needleColor = 0xFFFFFF;
        private int needleShadeColor = 0xFFFFFF;
        private Identifier model = Identifier.withDefaultNamespace("compass");

        public CompassTypeBuilder entries(List<CompassTarget> entries) {
            this.entries = entries;
            return this;
        }

        public CompassTypeBuilder needleColor(int needleColor) {
            this.needleColor = needleColor;
            return this;
        }

        public CompassTypeBuilder needleShadeColor(int needleShadeColor) {
            this.needleShadeColor = needleShadeColor;
            return this;
        }

        public CompassTypeBuilder model(Identifier model) {
            this.model = model;
            return this;
        }

        public CompassType build() {
            return new CompassType(entries, needleColor, needleShadeColor, model);
        }
    }

    public static void invalidateCache() {
        CACHED_TARGETS.clear();
    }
}
