package org.geysermc.mcprotocollib.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.network.protocol.handshake.HandshakeProtocols;
import net.minecraft.network.protocol.login.LoginProtocols;
import net.minecraft.network.protocol.status.StatusProtocols;
import org.geysermc.mcprotocollib.network.codec.PacketDefinition;
import org.geysermc.mcprotocollib.protocol.codec.MinecraftCodec;
import org.geysermc.mcprotocollib.protocol.data.ProtocolState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Checks that MCPL registers every packet of every protocol state under the id the game uses.
 *
 * <p>Packets are matched by name: the MCPL class name without its direction prefix and {@code Packet} suffix,
 * in snake case, against the path of the vanilla {@code PacketType} ({@code debug/event} as {@code debug_event}).
 */
public class PacketIdTests {

    /**
     * MCPL class names that don't follow the vanilla packet name, mapped to the vanilla name.
     */
    private static final Map<String, String> RENAMED = Map.of(
        "ClientIntentionPacket", "intention",
        "ServerboundSelectBundleItemPacket", "bundle_item_selected",
        "ClientboundDelimiterPacket", "bundle_delimiter",
        "ClientboundMoveMinecartPacket", "move_minecart_along_track",
        "ClientboundTrackedWaypointPacket", "waypoint",
        "ClientboundShowDialogConfigurationPacket", "show_dialog",
        "ClientboundShowDialogGamePacket", "show_dialog"
    );

    @GameTest
    public void handshake(final GameTestHelper helper) {
        check(helper, ProtocolState.HANDSHAKE, HandshakeProtocols.SERVERBOUND_TEMPLATE.details(), null);
    }

    @GameTest
    public void status(final GameTestHelper helper) {
        check(helper, ProtocolState.STATUS, StatusProtocols.SERVERBOUND_TEMPLATE.details(),
            StatusProtocols.CLIENTBOUND_TEMPLATE.details());
    }

    @GameTest
    public void login(final GameTestHelper helper) {
        check(helper, ProtocolState.LOGIN, LoginProtocols.SERVERBOUND_TEMPLATE.details(),
            LoginProtocols.CLIENTBOUND_TEMPLATE.details());
    }

    @GameTest
    public void configuration(final GameTestHelper helper) {
        check(helper, ProtocolState.CONFIGURATION, ConfigurationProtocols.SERVERBOUND_TEMPLATE.details(),
            ConfigurationProtocols.CLIENTBOUND_TEMPLATE.details());
    }

    @GameTest
    public void game(final GameTestHelper helper) {
        check(helper, ProtocolState.GAME, GameProtocols.SERVERBOUND_TEMPLATE.details(),
            GameProtocols.CLIENTBOUND_TEMPLATE.details());
    }

    private static void check(final GameTestHelper helper, final ProtocolState state,
                              final ProtocolInfo.Details serverbound, final ProtocolInfo.Details clientbound) {
        var registry = MinecraftCodec.CODEC.getCodec(state);
        List<String> errors = new ArrayList<>();
        compare("serverbound", serverbound, registry.getAllServerboundPackets(), errors);
        if (clientbound != null) {
            compare("clientbound", clientbound, registry.getAllClientboundPackets(), errors);
        }
        if (!errors.isEmpty()) {
            throw new AssertionError(state + " packet ids differ from vanilla:\n  " + String.join("\n  ", errors));
        }
        helper.succeed();
    }

    private static void compare(final String flow, final ProtocolInfo.Details vanilla,
                                final Collection<? extends PacketDefinition<?>> mcpl, final List<String> errors) {
        Map<Integer, String> expected = new TreeMap<>();
        vanilla.listPackets((type, id) -> expected.put(id, type.id().getPath().replace('/', '_')));
        Map<Integer, String> actual = new TreeMap<>();
        for (PacketDefinition<?> definition : mcpl) {
            actual.put(definition.getId(), name(definition.getPacketClass()));
        }

        var ids = new TreeSet<>(expected.keySet());
        ids.addAll(actual.keySet());
        for (int id : ids) {
            String want = expected.get(id);
            String got = actual.get(id);
            if (want == null || !want.equals(got)) {
                errors.add("%s 0x%02x: vanilla %s, MCPL %s".formatted(flow, id, want, got));
            }
        }
    }

    /**
     * {@code ClientboundSetEntityDataPacket} becomes {@code set_entity_data}.
     */
    static String name(final Class<?> packetClass) {
        String simple = packetClass.getSimpleName();
        String renamed = RENAMED.get(simple);
        if (renamed != null) {
            return renamed;
        }
        String trimmed = simple.replaceFirst("^(Clientbound|Serverbound)", "").replaceFirst("Packet$", "");
        return trimmed.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
    }
}
