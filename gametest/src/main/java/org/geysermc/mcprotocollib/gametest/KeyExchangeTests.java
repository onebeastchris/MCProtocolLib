package org.geysermc.mcprotocollib.gametest;

import io.netty.channel.DefaultChannelId;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.SharedConstants;
import net.minecraft.gametest.framework.GameTestHelper;
import org.geysermc.mcprotocollib.network.crypt.PublicPeerInfo;
import org.geysermc.mcprotocollib.network.crypt.SessionKeyExchange;
import org.geysermc.mcprotocollib.network.crypt.SessionKeys;

import java.security.SecureRandom;
import java.util.Arrays;

/**
 * Runs the login key exchange between MCPL and the game's own classes, and checks that both sides
 * derive the same keys and digests. The server drops the login if the integrity digest differs.
 */
public class KeyExchangeTests {
    private static final String SERVER_NAME = "server";
    private static final String CLIENT_NAME = "Player";

    @GameTest
    public void mcplClientVanillaServer(final GameTestHelper helper) {
        int protocol = SharedConstants.getCurrentVersion().protocolVersion();
        var vanilla = new net.minecraft.util.crypto.SessionKeyExchange.ServerSideFactory(new SecureRandom(), 0)
            .createServerSide(DefaultChannelId.newInstance(), SERVER_NAME, protocol, true);
        var mcpl = SessionKeyExchange.createClientSide(CLIENT_NAME, protocol, vanilla.commonInfo().salt(), true);

        SessionKeys mcplKeys = mcpl.createSessionKeys(new PublicPeerInfo(vanilla.publicKey(), SERVER_NAME));
        var vanillaKeys = vanilla.createSessionKeys(new net.minecraft.util.crypto.PublicPeerInfo(mcpl.publicKey(), CLIENT_NAME));
        compare(mcplKeys, vanillaKeys);
        helper.succeed();
    }

    @GameTest
    public void vanillaClientMcplServer(final GameTestHelper helper) {
        int protocol = SharedConstants.getCurrentVersion().protocolVersion();
        var mcpl = new SessionKeyExchange.ServerSideFactory(new SecureRandom(), 0)
            .createServerSide(DefaultChannelId.newInstance(), SERVER_NAME, protocol, true);
        var vanilla = net.minecraft.util.crypto.SessionKeyExchange.createClientSide(CLIENT_NAME, protocol, mcpl.commonInfo().salt(), true);

        SessionKeys mcplKeys = mcpl.createSessionKeys(new PublicPeerInfo(vanilla.publicKey(), CLIENT_NAME));
        var vanillaKeys = vanilla.createSessionKeys(new net.minecraft.util.crypto.PublicPeerInfo(mcpl.publicKey(), SERVER_NAME));
        compare(mcplKeys, vanillaKeys);
        helper.succeed();
    }

    private static void compare(final SessionKeys mcpl, final net.minecraft.util.crypto.SessionKeys vanilla) {
        check("a to b stream key", mcpl.streamAToB().getEncoded(), vanilla.streamAToB().getEncoded());
        check("b to a stream key", mcpl.streamBToA().getEncoded(), vanilla.streamBToA().getEncoded());
        check("integrity digest", mcpl.computeIntegrityDigest(), vanilla.computeIntegrityDigest());
        if (!mcpl.computeKeysAuthenticationDigest().equals(vanilla.computeKeysAuthenticationDigest())) {
            throw new AssertionError("authentication digest differs from vanilla");
        }
    }

    private static void check(final String what, final byte[] mcpl, final byte[] vanilla) {
        if (!Arrays.equals(mcpl, vanilla)) {
            throw new AssertionError(what + " differs from vanilla");
        }
    }
}
