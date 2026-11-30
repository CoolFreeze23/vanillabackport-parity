package com.coolfreeze23.vbparity.vui.chat;

/** Native ChatScreen's isDraft / exitReason on the 1.21.1 ChatScreen. */
public interface ChatDraftScreen {
    void vbp$restoreDraft(String text);

    boolean vbp$isDraft();

    void vbp$setExitReason(int reason);
}
