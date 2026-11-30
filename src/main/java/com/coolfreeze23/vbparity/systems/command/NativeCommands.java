package com.coolfreeze23.vbparity.systems.command;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.command.dialog.Dialog;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogArgument;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogNetwork;
import com.coolfreeze23.vbparity.systems.command.mixin.AttributeMapAccessor;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.WorldVersion;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ComponentArgument;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.Holder;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * SYS-20: the current game's new commands (rotate, swing, stopwatch, version, fetchprofile, dialog) and subcommands
 * ({@code attribute ... base reset}, {@code datapack create}), as ports of the native classes. Every node is
 * registered always and gated by {@code requires}, so with the switch off the command is unknown, as in 1.21.1.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID)
public final class NativeCommands {
    /** GameTests only: the game test server has no singleplayer host, so a test names the player that counts as one. */
    public static volatile Object testOwner;

    private NativeCommands() {
    }

    static boolean on() {
        return ParityConfig.NATIVE_COMMANDS.get();
    }

    static Predicate<CommandSourceStack> gm() {
        return s -> on() && s.hasPermission(Commands.LEVEL_GAMEMASTERS);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        CommandBuildContext context = event.getBuildContext();
        registerRotate(dispatcher);
        registerSwing(dispatcher);
        StopwatchCommand.register(dispatcher);
        registerVersion(dispatcher, event.getCommandSelection() != Commands.CommandSelection.INTEGRATED);
        registerFetchProfile(dispatcher);
        registerDialog(dispatcher, context);
        registerAttributeReset(dispatcher);
        registerDatapackCreate(dispatcher, context);
        SpawnCommands.register(dispatcher);
    }

    // ---- rotate ----

    private static void registerRotate(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rotate").requires(gm())
            .then(Commands.argument("target", EntityArgument.entity())
                .then(Commands.argument("rotation", RotationArgument.rotation())
                    .executes(c -> rotate(c.getSource(), EntityArgument.getEntity(c, "target"), RotationArgument.getRotation(c, "rotation"))))
                .then(Commands.literal("facing")
                    .then(Commands.literal("entity")
                        .then(Commands.argument("facingEntity", EntityArgument.entity())
                            .executes(c -> rotateFacingEntity(c.getSource(), EntityArgument.getEntity(c, "target"),
                                EntityArgument.getEntity(c, "facingEntity"), EntityAnchorArgument.Anchor.FEET))
                            .then(Commands.argument("facingAnchor", EntityAnchorArgument.anchor())
                                .executes(c -> rotateFacingEntity(c.getSource(), EntityArgument.getEntity(c, "target"),
                                    EntityArgument.getEntity(c, "facingEntity"), EntityAnchorArgument.getAnchor(c, "facingAnchor"))))))
                    .then(Commands.argument("facingLocation", Vec3Argument.vec3())
                        .executes(c -> rotateFacingPos(c.getSource(), EntityArgument.getEntity(c, "target"), Vec3Argument.getVec3(c, "facingLocation")))))));
    }

    private static int rotate(CommandSourceStack source, Entity entity, Coordinates rotation) {
        Vec2 rot = rotation.getRotation(source);
        float yRot = rotation.isYRelative() ? rot.y - entity.getYRot() : rot.y;
        float xRot = rotation.isXRelative() ? rot.x - entity.getXRot() : rot.x;
        forceSetRotation(entity, yRot, rotation.isYRelative(), xRot, rotation.isXRelative());
        source.sendSuccess(() -> Component.translatable("commands.rotate.success", entity.getDisplayName()), true);
        return 1;
    }

    private static int rotateFacingEntity(CommandSourceStack source, Entity target, Entity facing, EntityAnchorArgument.Anchor anchor) {
        if (target instanceof ServerPlayer player) {
            player.lookAt(source.getAnchor(), facing, anchor);
        } else {
            target.lookAt(source.getAnchor(), anchor.apply(facing));
        }
        source.sendSuccess(() -> Component.translatable("commands.rotate.success", target.getDisplayName()), true);
        return 1;
    }

    private static int rotateFacingPos(CommandSourceStack source, Entity target, Vec3 pos) {
        target.lookAt(source.getAnchor(), pos);
        source.sendSuccess(() -> Component.translatable("commands.rotate.success", target.getDisplayName()), true);
        return 1;
    }

    /** Native {@code Entity.forceSetRotation} (+ the {@code ServerPlayer} override that sends the rotation to the client). */
    public static void forceSetRotation(Entity entity, float yRot, boolean relativeY, float xRot, boolean relativeX) {
        float absoluteY = (relativeY ? entity.getYRot() : 0.0F) + yRot;
        float absoluteX = Mth.clamp((relativeX ? entity.getXRot() : 0.0F) + xRot, -90.0F, 90.0F);
        if (entity instanceof ServerPlayer player && player.connection != null) {
            java.util.EnumSet<RelativeMovement> relatives = java.util.EnumSet.of(RelativeMovement.X, RelativeMovement.Y, RelativeMovement.Z);
            if (relativeY) {
                relatives.add(RelativeMovement.Y_ROT);
            }
            if (relativeX) {
                relatives.add(RelativeMovement.X_ROT);
            }
            player.connection.teleport(0.0, 0.0, 0.0, yRot, xRot, relatives);
        }
        entity.setYRot(absoluteY);
        entity.setYHeadRot(absoluteY);
        entity.setXRot(absoluteX);
        entity.yRotO = entity.getYRot();
        entity.xRotO = entity.getXRot();
    }

    // ---- swing ----

    private static final SimpleCommandExceptionType ERROR_NO_LIVING_ENTITY = new SimpleCommandExceptionType(
        Component.translatable("commands.swing.failed.notliving"));

    private static void registerSwing(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("swing").requires(gm())
            .executes(c -> swing(c.getSource(), List.of(c.getSource().getEntityOrException()), InteractionHand.MAIN_HAND))
            .then(Commands.argument("targets", EntityArgument.entities())
                .executes(c -> swing(c.getSource(), EntityArgument.getEntities(c, "targets"), InteractionHand.MAIN_HAND))
                .then(Commands.literal("mainhand").executes(c -> swing(c.getSource(), EntityArgument.getEntities(c, "targets"), InteractionHand.MAIN_HAND)))
                .then(Commands.literal("offhand").executes(c -> swing(c.getSource(), EntityArgument.getEntities(c, "targets"), InteractionHand.OFF_HAND)))));
    }

    private static int swing(CommandSourceStack source, Collection<? extends Entity> targets, InteractionHand hand) throws CommandSyntaxException {
        int count = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                living.swing(hand, true);
                count++;
            }
        }
        if (count == 0) {
            throw ERROR_NO_LIVING_ENTITY.create();
        }
        if (count == 1) {
            source.sendSuccess(() -> Component.translatable("commands.swing.success.single", targets.iterator().next().getDisplayName()), true);
        } else {
            int c = count;
            source.sendSuccess(() -> Component.translatable("commands.swing.success.multiple", c), true);
        }
        return count;
    }

    // ---- version ----

    private static void registerVersion(CommandDispatcher<CommandSourceStack> dispatcher, boolean checkPermissions) {
        dispatcher.register(Commands.literal("version")
            .requires(s -> on() && s.hasPermission(checkPermissions ? Commands.LEVEL_GAMEMASTERS : Commands.LEVEL_ALL))
            .executes(c -> {
                CommandSourceStack source = c.getSource();
                source.sendSystemMessage(Component.translatable("commands.version.header"));
                dumpVersion(source::sendSystemMessage);
                return 1;
            }));
    }

    public static void dumpVersion(java.util.function.Consumer<Component> output) {
        WorldVersion version = SharedConstants.getCurrentVersion();
        output.accept(Component.translatable("commands.version.id", version.getId()));
        output.accept(Component.translatable("commands.version.name", version.getName()));
        output.accept(Component.translatable("commands.version.data", version.getDataVersion().getVersion()));
        output.accept(Component.translatable("commands.version.series", version.getDataVersion().getSeries()));
        output.accept(Component.translatable("commands.version.protocol", version.getProtocolVersion(), "0x" + Integer.toHexString(version.getProtocolVersion())));
        output.accept(Component.translatable("commands.version.build_time", Component.translationArg(version.getBuildTime())));
        output.accept(Component.translatable("commands.version.pack.resource", Integer.toString(version.getPackVersion(PackType.CLIENT_RESOURCES))));
        output.accept(Component.translatable("commands.version.pack.data", Integer.toString(version.getPackVersion(PackType.SERVER_DATA))));
        output.accept(Component.translatable(version.isStable() ? "commands.version.stable.yes" : "commands.version.stable.no"));
    }

    // ---- fetchprofile ----

    private static final DynamicCommandExceptionType NO_PROFILE = new DynamicCommandExceptionType(
        id -> Component.translatableEscape("commands.fetchprofile.no_profile", id));

    private static void registerFetchProfile(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("fetchprofile").requires(gm())
            .then(Commands.literal("name").then(Commands.argument("name", StringArgumentType.greedyString())
                .executes(c -> resolveName(c.getSource(), StringArgumentType.getString(c, "name")))))
            .then(Commands.literal("id").then(Commands.argument("id", UuidArgument.uuid())
                .executes(c -> resolveId(c.getSource(), UuidArgument.getUuid(c, "id")))))
            .then(Commands.literal("entity").then(Commands.argument("entity", EntityArgument.entity())
                .executes(c -> printForEntity(c.getSource(), EntityArgument.getEntity(c, "entity"))))));
    }

    static void reportResolvedProfile(CommandSourceStack sender, String messageId, Component argument, ResolvableProfile profile) {
        ResolvableProfile.CODEC.encodeStart(NbtOps.INSTANCE, profile).ifSuccess(encodedProfile -> {
            String encodedProfileAsString = encodedProfile.toString();
            // Native player-sprite object text: a head drawn by clients with this add-on, "[name head]" for others
            // (vui/head/ProfileHead); the copied text is native's encoded object component.
            boolean nativeHead = com.coolfreeze23.vbparity.vui.head.ProfileHead.on();
            Component head = nativeHead ? com.coolfreeze23.vbparity.vui.head.ProfileHead.headFor(sender, profile)
                : Component.literal(profile.name().orElse("?"));
            ComponentSerialization.CODEC.encodeStart(NbtOps.INSTANCE, head).ifSuccess(encodedComponent -> {
                String encodedComponentAsString = nativeHead
                    ? com.coolfreeze23.vbparity.vui.head.ProfileHead.encodedObjectComponent(encodedProfile) : encodedComponent.toString();
                sender.sendSuccess(() -> {
                    Component clickable = ComponentUtils.formatList(
                        List.of(
                            Component.translatable("commands.fetchprofile.copy_component")
                                .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, encodedProfileAsString))),
                            Component.translatable("commands.fetchprofile.give_item")
                                .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                    "/give @s minecraft:player_head[profile=" + encodedProfileAsString + "]"))),
                            Component.translatable("commands.fetchprofile.summon_mannequin")
                                .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                    "/summon minecraft:mannequin ~ ~ ~ {profile:" + encodedProfileAsString + "}"))),
                            Component.translatable("commands.fetchprofile.copy_text", head.copy().withStyle(ChatFormatting.WHITE))
                                .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, encodedComponentAsString)))),
                        CommonComponents.SPACE,
                        c -> ComponentUtils.wrapInSquareBrackets(c.copy().withStyle(ChatFormatting.GREEN)));
                    return Component.translatable(messageId, argument, clickable);
                }, false);
            }).ifError(e -> sender.sendFailure(Component.translatable("commands.fetchprofile.failed_to_serialize", e.message())));
        }).ifError(e -> sender.sendFailure(Component.translatable("commands.fetchprofile.failed_to_serialize", e.message())));
    }

    private static int resolveName(CommandSourceStack source, String name) {
        MinecraftServer server = source.getServer();
        Util.nonCriticalIoPool().execute(() -> {
            Component nameComponent = Component.literal(name);
            Optional<GameProfile> result = server.getProfileCache() != null ? server.getProfileCache().get(name) : Optional.empty();
            server.execute(() -> result.ifPresentOrElse(
                profile -> reportResolvedProfile(source, "commands.fetchprofile.name.success", nameComponent, new ResolvableProfile(profile)),
                () -> source.sendFailure(Component.translatable("commands.fetchprofile.name.failure", nameComponent))));
        });
        return 1;
    }

    private static int resolveId(CommandSourceStack source, UUID id) {
        MinecraftServer server = source.getServer();
        Util.nonCriticalIoPool().execute(() -> {
            Component idComponent = Component.translationArg(id);
            Optional<GameProfile> result = Optional.empty();
            try {
                var fetched = server.getSessionService().fetchProfile(id, true);
                if (fetched != null) {
                    result = Optional.of(fetched.profile());
                }
            } catch (RuntimeException e) {
                VBParity.LOG.debug("Profile lookup for {} failed", id, e);
            }
            if (result.isEmpty() && server.getProfileCache() != null) {
                result = server.getProfileCache().get(id);
            }
            Optional<GameProfile> found = result;
            server.execute(() -> found.ifPresentOrElse(
                profile -> reportResolvedProfile(source, "commands.fetchprofile.id.success", idComponent, new ResolvableProfile(profile)),
                () -> source.sendFailure(Component.translatable("commands.fetchprofile.id.failure", idComponent))));
        });
        return 1;
    }

    private static int printForEntity(CommandSourceStack source, Entity entity) throws CommandSyntaxException {
        if (entity instanceof Player player) {
            reportResolvedProfile(source, "commands.fetchprofile.entity.success", player.getDisplayName(), new ResolvableProfile(player.getGameProfile()));
            return 1;
        }
        throw NO_PROFILE.create(entity.getDisplayName());
    }

    // ---- dialog ----

    private static void registerDialog(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("dialog").requires(s -> ParityConfig.NATIVE_DIALOGS.get() && s.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("show").then(Commands.argument("targets", EntityArgument.players())
                .then(Commands.argument("dialog", DialogArgument.dialog(context))
                    .executes(c -> showDialog(c.getSource(), EntityArgument.getPlayers(c, "targets"), DialogArgument.getDialog(c, "dialog"))))))
            .then(Commands.literal("clear").then(Commands.argument("targets", EntityArgument.players())
                .executes(c -> clearDialog(c.getSource(), EntityArgument.getPlayers(c, "targets"))))));
    }

    private static int showDialog(CommandSourceStack sender, Collection<ServerPlayer> targets, Holder<Dialog> dialog) {
        for (ServerPlayer target : targets) {
            DialogNetwork.openDialog(target, dialog);
        }
        if (targets.size() == 1) {
            sender.sendSuccess(() -> Component.translatable("commands.dialog.show.single", targets.iterator().next().getDisplayName()), true);
        } else {
            sender.sendSuccess(() -> Component.translatable("commands.dialog.show.multiple", targets.size()), true);
        }
        return targets.size();
    }

    private static int clearDialog(CommandSourceStack sender, Collection<ServerPlayer> targets) {
        for (ServerPlayer target : targets) {
            DialogNetwork.clearDialog(target);
        }
        if (targets.size() == 1) {
            sender.sendSuccess(() -> Component.translatable("commands.dialog.clear.single", targets.iterator().next().getDisplayName()), true);
        } else {
            sender.sendSuccess(() -> Component.translatable("commands.dialog.clear.multiple", targets.size()), true);
        }
        return targets.size();
    }

    // ---- attribute ... base reset ----

    private static final DynamicCommandExceptionType ERROR_NOT_LIVING_ENTITY = new DynamicCommandExceptionType(
        name -> Component.translatableEscape("commands.attribute.failed.entity", name));
    private static final Dynamic2CommandExceptionType ERROR_NO_SUCH_ATTRIBUTE = new Dynamic2CommandExceptionType(
        (entity, attribute) -> Component.translatableEscape("commands.attribute.failed.no_attribute", entity, attribute));

    private static void registerAttributeReset(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandNode<CommandSourceStack> base = child(dispatcher.getRoot(), "attribute", "target", "attribute", "base");
        if (base == null) {
            VBParity.LOG.warn("No /attribute ... base node; attribute base reset is not available");
            return;
        }
        base.addChild(Commands.literal("reset").requires(s -> on())
            .executes(c -> resetAttributeBase(c.getSource(), EntityArgument.getEntity(c, "target"), ResourceArgument.getAttribute(c, "attribute")))
            .build());
    }

    static int resetAttributeBase(CommandSourceStack source, Entity target, Holder<Attribute> attribute) throws CommandSyntaxException {
        if (!(target instanceof LivingEntity living)) {
            throw ERROR_NOT_LIVING_ENTITY.create(target.getName());
        }
        if (!resetBaseValue(living.getAttributes(), attribute)) {
            throw ERROR_NO_SUCH_ATTRIBUTE.create(target.getName(), Component.translatable(attribute.value().getDescriptionId()));
        }
        double value = living.getAttributeBaseValue(attribute);
        source.sendSuccess(() -> Component.translatable("commands.attribute.base_value.reset.success",
            Component.translatable(attribute.value().getDescriptionId()), target.getName(), value), false);
        return 1;
    }

    /** Native {@code AttributeMap.resetBaseValue}. */
    public static boolean resetBaseValue(AttributeMap map, Holder<Attribute> attribute) {
        AttributeSupplier supplier = ((AttributeMapAccessor) map).vbp$supplier();
        if (!supplier.hasAttribute(attribute)) {
            return false;
        }
        AttributeInstance instance = map.getInstance(attribute);
        if (instance != null) {
            instance.setBaseValue(supplier.getBaseValue(attribute));
        }
        return true;
    }

    // ---- datapack create ----

    private static final DynamicCommandExceptionType ERROR_PACK_INVALID_NAME = new DynamicCommandExceptionType(
        id -> Component.translatableEscape("commands.datapack.create.invalid_name", id));
    private static final DynamicCommandExceptionType ERROR_PACK_INVALID_FULL_NAME = new DynamicCommandExceptionType(
        id -> Component.translatableEscape("commands.datapack.create.invalid_full_name", id));
    private static final DynamicCommandExceptionType ERROR_PACK_ALREADY_EXISTS = new DynamicCommandExceptionType(
        id -> Component.translatableEscape("commands.datapack.create.already_exists", id));
    private static final Dynamic2CommandExceptionType ERROR_PACK_METADATA_ENCODE_FAILURE = new Dynamic2CommandExceptionType(
        (id, error) -> Component.translatableEscape("commands.datapack.create.metadata_encode_failure", id, error));
    private static final DynamicCommandExceptionType ERROR_PACK_IO_FAILURE = new DynamicCommandExceptionType(
        id -> Component.translatableEscape("commands.datapack.create.io_failure", id));
    private static final Pattern RESERVED_WINDOWS_FILENAMES = Pattern.compile(".*\\.|(?:COM|CLOCK\\$|CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\\..*)?", 2);
    private static final Pattern STRICT_PATH_SEGMENT_CHECK = Pattern.compile("[-._a-z0-9]+");

    private static void registerDatapackCreate(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        CommandNode<CommandSourceStack> datapack = dispatcher.getRoot().getChild("datapack");
        if (datapack == null) {
            return;
        }
        datapack.addChild(Commands.literal("create").requires(s -> on() && s.hasPermission(Commands.LEVEL_OWNERS))
            .then(Commands.argument("id", StringArgumentType.string())
                .then(Commands.argument("description", ComponentArgument.textComponent(context))
                    .executes(c -> createPack(c.getSource(), StringArgumentType.getString(c, "id"),
                        ComponentUtils.updateForEntity(c.getSource(), ComponentArgument.getComponent(c, "description"), null, 0)))))
            .build());
    }

    static int createPack(CommandSourceStack source, String id, Component description) throws CommandSyntaxException {
        Path datapackDir = source.getServer().getWorldPath(LevelResource.DATAPACK_DIR);
        boolean validSegment = !id.equals("..") && !id.equals(".") && STRICT_PATH_SEGMENT_CHECK.matcher(id).matches();
        if (!validSegment) {
            throw ERROR_PACK_INVALID_NAME.create(id);
        }
        if (RESERVED_WINDOWS_FILENAMES.matcher(id).matches()) {
            throw ERROR_PACK_INVALID_FULL_NAME.create(id);
        }
        Path packDir = datapackDir.resolve(id);
        if (Files.exists(packDir)) {
            throw ERROR_PACK_ALREADY_EXISTS.create(id);
        }
        // The pack format of this engine, so the new pack loads here.
        net.minecraft.server.packs.metadata.pack.PackMetadataSection meta = new net.minecraft.server.packs.metadata.pack.PackMetadataSection(
            description, SharedConstants.getCurrentVersion().getPackVersion(PackType.SERVER_DATA), Optional.empty());
        DataResult<JsonElement> encoded = net.minecraft.server.packs.metadata.pack.PackMetadataSection.CODEC.encodeStart(JsonOps.INSTANCE, meta);
        Optional<DataResult.Error<JsonElement>> error = encoded.error();
        if (error.isPresent()) {
            throw ERROR_PACK_METADATA_ENCODE_FAILURE.create(id, error.get().message());
        }
        JsonObject top = new JsonObject();
        top.add(net.minecraft.server.packs.metadata.pack.PackMetadataSection.TYPE.getMetadataSectionName(), encoded.getOrThrow());
        try {
            Files.createDirectories(datapackDir);
            Files.createDirectory(packDir);
            Files.createDirectory(packDir.resolve(PackType.SERVER_DATA.getDirectory()));
            try (BufferedWriter writer = Files.newBufferedWriter(packDir.resolve("pack.mcmeta"), StandardCharsets.UTF_8);
                 JsonWriter json = new JsonWriter(writer)) {
                json.setSerializeNulls(false);
                json.setIndent("  ");
                GsonHelper.writeValue(json, top, null);
            }
        } catch (IOException e) {
            VBParity.LOG.warn("Failed to create pack at {}", datapackDir.toAbsolutePath(), e);
            throw ERROR_PACK_IO_FAILURE.create(id);
        }
        source.sendSuccess(() -> Component.translatable("commands.datapack.create.success", id), true);
        return 1;
    }

    // ---- helpers ----

    static CommandNode<CommandSourceStack> child(CommandNode<CommandSourceStack> node, String... path) {
        CommandNode<CommandSourceStack> current = node;
        for (String name : path) {
            if (current == null) {
                return null;
            }
            current = current.getChild(name);
        }
        return current;
    }
}
