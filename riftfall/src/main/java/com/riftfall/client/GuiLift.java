package com.riftfall.client;

/** Asked at the gate, when somebody is still down there. Not a page to look at: only the question, with the lift behind it. */
final class GuiLift extends Page {
    private boolean asked;

    GuiLift() {
        super(null, null, null);
    }

    @Override
    void arrange() {
        if (!asked) {
            asked = true;
            GuiAltar.begin(this, "start", "");
        } else if (!Curtain.isDown()) mc.displayGuiScreen(null);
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
