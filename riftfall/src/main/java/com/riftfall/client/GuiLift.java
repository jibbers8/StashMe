package com.riftfall.client;

/** Asked at the gate, when somebody is still down there. Not a page to look at: only the question, with the lift behind it. */
final class GuiLift extends Page {
    private boolean asked;

    GuiLift() {
        super(null, null, null);
    }

    @Override
    void arrange() {
        if (asked) return;
        asked = true;
        GuiAltar.begin(this, "start", "");
    }

    /** Answered one way or the other: "Not yet" is seen off at once, and the rest behind the curtain. */
    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!asking() && !Curtain.isDown() || !ClientState.inHub()) mc.displayGuiScreen(null);
    }

    @Override
    void back() {
        mc.displayGuiScreen(null);
    }

    @Override
    void backdrop(int mouseX, int mouseY) {}

    @Override
    void content(float mx, float my) {}
}
