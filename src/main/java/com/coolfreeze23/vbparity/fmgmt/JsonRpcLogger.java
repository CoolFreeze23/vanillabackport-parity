package com.coolfreeze23.vbparity.fmgmt;

import com.coolfreeze23.vbparity.fmgmt.methods.ClientInfo;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;

public class JsonRpcLogger {
    private static final Logger LOGGER = LogUtils.getLogger();

    public void log(ClientInfo clientInfo, String message, Object... args) {
        if (args.length == 0) {
            LOGGER.info("RPC Connection #{}: " + message, clientInfo.connectionId());
        } else {
            List<Object> list = new ArrayList<>(Arrays.asList(args));
            list.addFirst(clientInfo.connectionId());
            LOGGER.info("RPC Connection #{}: " + message, list.toArray());
        }
    }
}
