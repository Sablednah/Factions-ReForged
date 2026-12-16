package com.sablednah.factions;

import com.mojang.logging.LogUtils;

import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import net.fabricmc.api.ModInitializer;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Factions ReForged — land, allegiance, and the people you hold it with.
 *
 * <p>Inspired by MassiveCraft's Factions, which is where most people's mental model of this comes
 * from. Not a port of it: the original is a decade of Bukkit, and the interesting parts of the
 * idea deserve a modern implementation rather than a faithful one.</p>
 *
 * <h2>What it borrows rather than rebuilds</h2>
 *
 * <p>Standards is a <b>hard dependency</b>, and that is the whole architecture. Factions supplies
 * the two things it actually knows — who is allied with whom, and who owns this chunk — through
 * Standards' groups and claims seams, and takes everything else back:</p>
 *
 * <ul>
 *   <li>chat tags, because a faction registered as a group kind renders through the decorator
 *       Standards already has;</li>
 *   <li>shared homes, warmups, safe landings and the cooldown, from its teleports;</li>
 *   <li>a faction bank, from its economy;</li>
 *   <li>every player-facing string, from its {@code messages.yml} catalogue — so a server that
 *       re-skins "faction" to "clan" changes one key and both mods follow.</li>
 * </ul>
 *
 * <p>The discipline that makes that honest is going through the published API rather than reaching
 * into Standards' internals. A required dependency still crosses a jar boundary, so the seam is
 * genuinely exercised — but only while nothing here picks the lock.</p>
 */
public final class Factions implements ModInitializer {

    public static final String MODID = "factions";
    public static final Logger LOGGER = LogUtils.getLogger();

    /**
     * FABRIC LINE: the common entrypoint, named in fabric.mod.json. It does what the NeoForge
     * constructor does, with Fabric API's callbacks where NeoForge has buses.
     *
     * <p>⚠ <b>Fabric runs this BEFORE Standards' own entrypoint</b>, dependency or not: entrypoints
     * go in mod order, and "factions" sorts first. So nothing here may expect Standards to have set
     * itself up, and the server callbacks that must follow Standards' are registered in a later
     * phase. See {@link FactionsEvents#AFTER_STANDARDS}.</p>
     */
    @Override
    public void onInitialize() {
        // Which bytes, not just which release — see BuildInfo. The only record of what actually ran.
        LOGGER.info("Factions ReForged {}", BuildInfo.describe());
        NeoForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.COMMON, FactionsConfig.SPEC);

        FactionsNetwork.register();

        // Before Standards writes messages.yml when the server starts, so these appear in the file
        // on this very start rather than the next one.
        FactionLang.contribute();
        LOGGER.info("Factions ReForged: strings contributed to the Standards catalogue");
        // After the strings, so a button's tooltip key exists by the time anything reads it.
        FactionActions.registerAll();

        FactionsEvents.register();
        FactionPermissions.register();
        FactionReputationLinks.register();
        // Dormant unless -Dstandards.selftest=true; see FactionsSelfTest.
        FactionsSelfTest.register();
    }
}
