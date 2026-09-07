package piotro15.omnicompass.common.items.compass.conditions;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import piotro15.omnicompass.OmniCompass;

public record AdvancementCondition(
        Identifier name
) implements CompassTargetCondition {
    public static final Identifier id = Identifier.fromNamespaceAndPath(OmniCompass.MOD_ID, "advancement");

    public static final MapCodec<AdvancementCondition> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    Identifier.CODEC.fieldOf("name").forGetter(AdvancementCondition::name)
            ).apply(instance, AdvancementCondition::new)
    );

    @Override
    public Identifier id() {
        return id;
    }

    @Override
    public boolean isMet(ServerPlayer player) {
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(name);
        if (holder == null) return false;

        return player.getAdvancements().getOrStartProgress(holder).isDone();
    }
}
