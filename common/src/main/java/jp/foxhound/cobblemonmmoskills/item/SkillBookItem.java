package jp.foxhound.cobblemonmmoskills.item;

import java.util.List;
import jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Right-click to open the skill tree. */
public final class SkillBookItem extends Item {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cobblemonmmoskills", "skill_book");

    public SkillBookItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            SkillTreeNetwork.open(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.cobblemonmmoskills.skill_book.desc").withStyle(ChatFormatting.GRAY));
    }
}
