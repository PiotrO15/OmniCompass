package piotro15.omnicompass.common.items;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import piotro15.omnicompass.common.items.compass.CompassType;
import piotro15.omnicompass.common.items.compass.targets.SingleTarget;
import piotro15.omnicompass.common.network.CompassScreenPacket;
import piotro15.omnicompass.common.registry.CompassTargetType;
import piotro15.omnicompass.common.registry.ModDataComponents;
import piotro15.omnicompass.common.registry.ModRegistries;
import piotro15.omnicompass.util.Platform;

import java.util.List;

public class CompassItem extends Item {
    public CompassItem() {
        super(new Properties());
    }

    @Override
    public @NotNull Component getName(ItemStack stack) {
        ResourceLocation compassType = stack.get(ModDataComponents.COMPASS_TYPE.get());
        if (compassType != null) {
            return Component.translatable(Util.makeDescriptionId("compass_type", compassType));
        }
        return super.getName(stack);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand interactionHand) {
        ItemStack itemStack = player.getItemInHand(interactionHand);

        if (level.isClientSide) {
            return InteractionResultHolder.fail(itemStack);
        }

        ResourceLocation typeComponent = itemStack.get(ModDataComponents.COMPASS_TYPE.get());

        if (typeComponent != null) {
            Registry<CompassType> registry = level.registryAccess().registryOrThrow(ModRegistries.COMPASS_TYPE);
            CompassType compassType = registry.get(typeComponent);

            if (compassType == null) {
                player.displayClientMessage(Component.translatable("omnicompass.compass.invalid_compass"), true);
                return InteractionResultHolder.fail(itemStack);
            }

            if (compassType.entries().isEmpty()) {
                player.displayClientMessage(Component.translatable("omnicompass.compass.no_targets"), true);
                return InteractionResultHolder.fail(itemStack);
            }

            List<CompassTargetType> targets = compassType.getUnlockedTargets((ServerLevel) level, (ServerPlayer) player).stream()
                    .map(t -> new CompassTargetType(t.targetType(), t.entryId(), t.isTag()))
                    .toList();

            if (targets.isEmpty()) {
                player.displayClientMessage(Component.translatable("omnicompass.compass.no_unlocked_targets"), true);
                return InteractionResultHolder.fail(itemStack);
            }

            Platform.getInstance().sendToPlayer((ServerPlayer) player, new CompassScreenPacket(typeComponent, targets));
            return InteractionResultHolder.success(itemStack);
        }

        return InteractionResultHolder.pass(itemStack);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, TooltipContext tooltipContext, List<Component> list, TooltipFlag tooltipFlag) {
        CompassTargetType targetType = itemStack.get(ModDataComponents.TARGET_TYPE.get());
        if (targetType != null) {
            list.add(targetType.getTargetType().append(Component.literal(": ")).append(targetType.getTargetName()).withStyle(ChatFormatting.GRAY));
        }

        super.appendHoverText(itemStack, tooltipContext, list, tooltipFlag);
    }

    public static void setTarget(ItemStack itemStack, SingleTarget target, ResourceKey<Level> dimension, BlockPos blockPos) {
        itemStack.set(ModDataComponents.TARGET_TYPE.get(), new CompassTargetType(target.targetType(), target.entryId(), target.isTag()));
        itemStack.set(ModDataComponents.TARGET_POSITION.get(), new GlobalPos(dimension, blockPos));
    }
}
