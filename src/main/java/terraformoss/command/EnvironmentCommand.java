package terraformoss.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.core.environment.EnvironmentCalculator.EnvironmentBreakdown;
import terraformoss.environment.EnvironmentSampler;
import terraformoss.environment.EnvironmentTexts;

/**
 * {@code /terraformoss environment [<x> <y> <z>]} — development / admin tool (permission level 2). Samples the
 * position freshly (no machine cache) and lists every contribution. Never loads chunks.
 */
@EventBusSubscriber(modid = Terraformoss.MOD_ID)
public final class EnvironmentCommand {
    private EnvironmentCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(Terraformoss.MOD_ID)
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("environment")
                        .executes(context -> report(context, BlockPos.containing(context.getSource().getPosition())))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(context -> report(context, BlockPosArgument.getBlockPos(context, "pos"))))));
    }

    private static int report(CommandContext<CommandSourceStack> context, BlockPos pos) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        if (!level.isLoaded(pos)) {
            source.sendFailure(Component.translatable(TranslationKeys.COMMAND_NOT_LOADED, pos.getX(), pos.getY(), pos.getZ()));
            return 0;
        }
        EnvironmentBreakdown env = EnvironmentSampler.sample(level, pos);
        send(source, Component.translatable(TranslationKeys.COMMAND_HEADER, pos.getX(), pos.getY(), pos.getZ()));
        String biome = level.getBiome(pos).unwrapKey().map(key -> key.location().toString()).orElse("?");
        send(source, Component.translatable(TranslationKeys.COMMAND_BIOME, biome));
        if (level.dimension() == Level.NETHER || level.dimension() == Level.END) {
            send(source, Component.translatable(TranslationKeys.COMMAND_DIMENSION_BASE, level.dimension().location().toString()));
        }
        send(source, Component.translatable(TranslationKeys.COMMAND_BASE_TEMPERATURE, EnvironmentTexts.name(env.baseTemperature())));
        send(source, Component.translatable(TranslationKeys.COMMAND_BASE_HUMIDITY, EnvironmentTexts.name(env.baseHumidity())));
        send(source, Component.translatable(TranslationKeys.COMMAND_HEATING, EnvironmentTexts.steps(env.heating())));
        send(source, Component.translatable(TranslationKeys.COMMAND_COOLING, EnvironmentTexts.steps(env.cooling())));
        send(source, Component.translatable(TranslationKeys.COMMAND_HUMIDIFYING, EnvironmentTexts.steps(env.humidifying())));
        send(source, Component.translatable(TranslationKeys.COMMAND_DRYING, EnvironmentTexts.steps(env.drying())));
        send(source, Component.translatable(TranslationKeys.COMMAND_WEATHER, EnvironmentTexts.steps(env.weather())));
        send(source, Component.translatable(TranslationKeys.COMMAND_RESULT,
                EnvironmentTexts.name(env.result().temperature()), EnvironmentTexts.name(env.result().humidity())));
        if (!env.complete()) {
            send(source, Component.translatable(TranslationKeys.COMMAND_INCOMPLETE));
        }
        return 1;
    }

    private static void send(CommandSourceStack source, Component line) {
        source.sendSuccess(() -> line, false);
    }
}
