package ganymedes01.etfuturum.core.utils;

import org.apache.logging.log4j.LogManager;

import ganymedes01.etfuturum.lib.Reference;

/** EFR's lines in the game log. */
public class Logger {

    private static final org.apache.logging.log4j.Logger LOG = LogManager.getLogger(Reference.MOD_NAME);

    public static void error(Object message) {
        LOG.error(message);
    }

    public static void warn(Object message) {
        LOG.warn(message);
    }

    public static void info(Object message) {
        LOG.info(message);
    }

    /** Only written in the dev environment and in snapshot builds. */
    public static void debug(Object message) {
        if (Reference.DEV_ENVIRONMENT || Reference.SNAPSHOT_BUILD) {
            LOG.debug(message);
        }
    }

    public static void trace(Object message) {
        LOG.trace(message);
    }
}
