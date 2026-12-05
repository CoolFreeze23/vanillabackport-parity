package com.coolfreeze23.vbparity.fnet;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.common.collect.ImmutableMap;
import io.netty.buffer.ByteBuf;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.util.StringUtil;
import net.neoforged.neoforge.network.configuration.ICustomConfigurationTask;

/**
 * FIN-SERVER-20 / FIN-CLIENTUI-12: the current game's server Code of Conduct. A dedicated server with
 * {@code enable-code-of-conduct=true} reads every {@code codeofconduct/<language>.txt} at start-up (a missing folder or a
 * file linking out of it stops the server, as natively). During configuration, a client with this mod gets the text in
 * its own language (else {@code en_us}, else any) as {@code vbparity:code_of_conduct}; it shows the native Code of
 * Conduct screen (or accepts at once when the player ticked "do not notify again" for this exact text) and answers with
 * {@code vbparity:accept_code_of_conduct}, which ends the task. Declining disconnects. Clients without the channel
 * skip the task: they cannot show it.
 */
public final class CodeOfConduct {
    public static final ConfigurationTask.Type TASK_TYPE = new ConfigurationTask.Type(VBParity.MOD_ID + ":server_code_of_conduct");

    private CodeOfConduct() {
    }

    /** Implemented by {@code DedicatedServerProperties}: the {@code enable-code-of-conduct} property. */
    public interface Properties {
        boolean vbp$codeOfConduct();
    }

    /** Implemented by {@code DedicatedServer}: the texts read at start-up, by lower-case language code. */
    public interface Host {
        Map<String, String> vbp$codeOfConducts();
    }

    public record Payload(String text) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Payload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "code_of_conduct"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(Payload::new, Payload::text);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Accept() implements CustomPacketPayload {
        public static final Accept INSTANCE = new Accept();
        public static final CustomPacketPayload.Type<Accept> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "accept_code_of_conduct"));
        public static final StreamCodec<FriendlyByteBuf, Accept> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Native {@code ServerCodeOfConductConfigurationTask}: sends the text, finished by the client's acceptance. */
    public record Task(Supplier<String> text) implements ICustomConfigurationTask {
        @Override
        public void run(Consumer<CustomPacketPayload> sender) {
            sender.accept(new Payload(this.text.get()));
        }

        @Override
        public ConfigurationTask.Type type() {
            return TASK_TYPE;
        }
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_CODE_OF_CONDUCT);
    }

    /** Native {@code ServerConfigurationPacketListenerImpl.addOptionalTasks}: the player's language, else en_us, else the first text. */
    public static String pick(Map<String, String> texts, String language) {
        String text = texts.get(language.toLowerCase(Locale.ROOT));
        if (text == null) {
            text = texts.get("en_us");
        }
        if (text == null) {
            text = texts.values().iterator().next();
        }
        return text;
    }

    /** Native {@code DedicatedServer.readCodeOfConducts} (the folder is {@code codeofconduct} in the server directory). */
    public static Map<String, String> read(Path path) {
        if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Code of Conduct folder does not exist: " + path);
        }
        try {
            ImmutableMap.Builder<String, String> builder = ImmutableMap.builder();
            try (Stream<Path> files = Files.list(path)) {
                for (Path file : files.toList()) {
                    String filename = file.getFileName().toString();
                    if (filename.endsWith(".txt")) {
                        String language = filename.substring(0, filename.length() - 4).toLowerCase(Locale.ROOT);
                        if (!file.toRealPath().getParent().equals(path.toAbsolutePath())) {
                            throw new IllegalArgumentException(
                                "Failed to read Code of Conduct file \"" + filename + "\" because it links to a file outside the allowed directory");
                        }
                        try {
                            String text = String.join("\n", Files.readAllLines(file, StandardCharsets.UTF_8));
                            builder.put(language, StringUtil.stripColor(text));
                        } catch (IOException e) {
                            throw new IllegalArgumentException("Failed to read Code of Conduct file " + filename, e);
                        }
                    }
                }
            }
            return builder.build();
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read Code of Conduct folder", e);
        }
    }
}
