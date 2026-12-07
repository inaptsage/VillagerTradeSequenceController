package dev.codex.villagertradeseq;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.codex.villagertradeseq.mixin.AbstractVillagerInvoker;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;

import java.util.Comparator;
import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class VillagerTradeSequenceController implements ModInitializer {
    private static final List<String> TRADE_PROFESSIONS = List.of(
            "armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman",
            "fletcher", "leatherworker", "librarian", "mason", "shepherd", "toolsmith", "weaponsmith"
    );

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            var stepsArgument = argument("steps", IntegerArgumentType.integer(1, 1000))
                    .executes(context -> advance(
                            context.getSource().getPlayerOrException(),
                            StringArgumentType.getString(context, "profession"),
                            IntegerArgumentType.getInteger(context, "level"),
                            IntegerArgumentType.getInteger(context, "steps")
                    ));
            var levelArgument = argument("level", IntegerArgumentType.integer(1, 5))
                    .then(stepsArgument);
            var professionArgument = argument("profession", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(TRADE_PROFESSIONS, builder))
                    .then(levelArgument);
            dispatcher.register(literal("seq").then(literal("advance").then(professionArgument)));
        });
    }

    private static int advance(ServerPlayer player, String professionId, int levelNumber, int steps) {
        if (!TRADE_PROFESSIONS.contains(professionId)) {
            player.sendSystemMessage(Component.literal("Unknown or non-trading profession: " + professionId));
            return 0;
        }

        ServerLevel level = (ServerLevel) player.level();
        ResourceKey<VillagerProfession> professionKey = ResourceKey.create(
                Registries.VILLAGER_PROFESSION,
                Identifier.withDefaultNamespace(professionId)
        );
        Villager contextVillager = level.getEntitiesOfClass(
                        Villager.class,
                        player.getBoundingBox().inflate(16.0),
                        villager -> villager.getVillagerData().profession().is(professionKey)
                ).stream()
                .min(Comparator.comparingDouble(villager -> villager.distanceToSqr(player)))
                .orElse(null);

        if (contextVillager == null) {
            player.sendSystemMessage(Component.literal(
                    "Stand within 16 blocks of a " + professionId + "; no sequence was changed."
            ));
            return 0;
        }

        ResourceKey<TradeSet> tradeSet = ResourceKey.create(
                Registries.TRADE_SET,
                Identifier.withDefaultNamespace(professionId + "/level_" + levelNumber)
        );
        if (level.registryAccess().lookupOrThrow(Registries.TRADE_SET).getOptional(tradeSet).isEmpty()) {
            player.sendSystemMessage(Component.literal(
                    "No trade set exists for " + professionId + " level " + levelNumber + "; no sequence was changed."
            ));
            return 0;
        }

        AbstractVillagerInvoker invoker = (AbstractVillagerInvoker) (AbstractVillager) contextVillager;

        // Replay vanilla once per complete result. Generated offers go into discarded scratch lists.
        for (int i = 0; i < steps; i++) {
            invoker.tradeSequenceController$generateTradeSet(level, new MerchantOffers(), tradeSet);
        }

        player.sendSystemMessage(Component.literal(
                "Advanced " + professionId + " level " + levelNumber + " by " + steps
                        + " complete trade-generation result(s). Save the world to persist the sequence."
        ));
        return steps;
    }
}
