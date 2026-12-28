package com.hyperion;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

public class Hyperion implements ModInitializer {
    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) Abilities.tick(p);
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof ServerPlayer p && Armor.LEGGINGS.worn(p)
                    && source.getEntity() instanceof LivingEntity attacker && attacker != p
                    && p.getRandom().nextFloat() < 0.04f) {
                attacker.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) -> {
            LiteralArgumentBuilder<CommandSourceStack> give = Commands.literal("give");
            LiteralArgumentBuilder<CommandSourceStack> reset = Commands.literal("reset");
            for (Armor a : Armor.values()) {
                give.then(Commands.literal(a.id()).then(Commands.argument("player", EntityArgument.player())
                    .executes(c -> give(c.getSource(), a, EntityArgument.getPlayer(c, "player")))));
                reset.then(Commands.literal(a.id()).executes(c -> {
                    Set<String> claimed = load(c.getSource().getServer());
                    claimed.remove(a.id());
                    save(c.getSource().getServer(), claimed);
                    c.getSource().sendSuccess(() -> Component.literal("Hyperion " + a.title + " can be given again."), true);
                    return 1;
                }));
            }
            dispatcher.register(Commands.literal("hyperion")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(give).then(reset));
        });
    }

    private static int give(CommandSourceStack src, Armor a, ServerPlayer p) {
        Set<String> claimed = load(src.getServer());
        if (claimed.contains(a.id())) {
            src.sendFailure(Component.literal("That piece already exists. Use /hyperion reset " + a.id() + " if it was destroyed."));
            return 0;
        }
        claimed.add(a.id());
        save(src.getServer(), claimed);
        ItemStack stack = a.create(src.getServer());
        if (!p.getInventory().add(stack)) p.drop(stack, false, false);
        src.sendSuccess(() -> Component.literal("Gave Hyperion " + a.title), true);
        return 1;
    }

    private static Path file(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("hyperion_claimed.txt");
    }

    private static Set<String> load(MinecraftServer s) {
        try {
            return Files.exists(file(s)) ? new HashSet<>(Files.readAllLines(file(s))) : new HashSet<>();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void save(MinecraftServer s, Set<String> claimed) {
        try {
            Files.write(file(s), claimed);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
