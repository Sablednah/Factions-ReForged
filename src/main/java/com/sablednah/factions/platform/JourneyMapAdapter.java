package com.sablednah.factions.platform;

import net.fabricmc.loader.api.LanguageAdapter;
import net.fabricmc.loader.api.LanguageAdapterException;
import net.fabricmc.loader.api.ModContainer;

/**
 * FABRIC 1.20.1 ONLY: gives our map plugin to JourneyMap 6 and nothing to JourneyMap 5.
 *
 * <p>Both versions read the {@code journeymap} entrypoint, each expecting its own interface, and both
 * are in use on this Minecraft. Ours is the version 6 one, which cannot even be loaded under
 * version 5. ⚠ That is not our problem alone: version 5 asks for every mod's plugin in one call, so
 * one that fails loses all of them, and the rest of its setup with them.</p>
 *
 * <p>Returning null leaves us out of the list, which Fabric Loader checks for. Named in
 * {@code fabric.mod.json}, and loaded very early: keep it free of anything but the loader's API.</p>
 */
public final class JourneyMapAdapter implements LanguageAdapter {

    @Override
    public <T> T create(ModContainer mod, String value, Class<T> type) throws LanguageAdapterException {
        if (!type.getName().startsWith("journeymap.api.v2.")) {
            return null;
        }
        return LanguageAdapter.getDefault().create(mod, value, type);
    }
}
