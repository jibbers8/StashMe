package com.hoard.engine.gl;

import org.lwjgl.opengl.ARBFramebufferObject;
import org.lwjgl.opengl.ARBTextureFloat;
import org.lwjgl.opengl.ContextCapabilities;
import org.lwjgl.opengl.EXTFramebufferObject;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GLContext;

/** A picture that can be drawn into: colour, depth, or both, each a texture that can be read afterwards. Works from GL 2.1 with extensions up. */
public final class Target {
    public enum Colour {
        NONE, BYTES, HALVES
    }

    private static int way = -1;
    /** How many times one of them has been drawn into, for counting. */
    static int passes;

    /** 3 for GL 3.0's own calls, 2 for the ARB ones, 1 for the old EXT ones, 0 if this card cannot do it at all. */
    static int way() {
        if (way >= 0) return way;
        ContextCapabilities c = GLContext.getCapabilities();
        return way = c.OpenGL30 ? 3 : c.GL_ARB_framebuffer_object ? 2 : c.GL_EXT_framebuffer_object ? 1 : 0;
    }

    public static boolean can() {
        return way() > 0;
    }

    /** Whether a picture can hold light brighter than white. */
    public static boolean canFloat() {
        ContextCapabilities c = GLContext.getCapabilities();
        return can() && (c.OpenGL30 || c.GL_ARB_texture_float);
    }

    public static boolean canSamples() {
        return way() >= 2;
    }

    public static int mostSamples() {
        return canSamples() ? GL11.glGetInteger(GL30.GL_MAX_SAMPLES) : 0;
    }

    public final int width, height;
    /** Textures, or 0. */
    public final int colour, depth;
    final int samples;
    private final int frame, colourStore, depthStore;

    public Target(int width, int height, Colour colour, boolean depth) {
        this(width, height, colour, depth, 0);
    }

    /** With samples, it cannot be read, only copied to one that can with {@link #give}. */
    public Target(int width, int height, Colour kind, boolean deep, int samples) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.samples = samples;
        int before = bound();
        int format = kind == Colour.HALVES && canFloat() ? ARBTextureFloat.GL_RGBA16F_ARB : GL11.GL_RGBA8;
        frame = way() == 3 ? GL30.glGenFramebuffers() : way() == 2 ? ARBFramebufferObject.glGenFramebuffers() : EXTFramebufferObject.glGenFramebuffersEXT();
        bind(frame);
        if (samples > 0) {
            colour = depth = 0;
            colourStore = store(format, GL30.GL_COLOR_ATTACHMENT0);
            depthStore = deep ? store(GL14.GL_DEPTH_COMPONENT24, GL30.GL_DEPTH_ATTACHMENT) : 0;
        } else {
            colourStore = depthStore = 0;
            colour = kind == Colour.NONE ? 0 : texture(format, GL11.GL_RGBA, GL11.GL_LINEAR, GL30.GL_COLOR_ATTACHMENT0);
            depth = deep ? texture(GL14.GL_DEPTH_COMPONENT24, GL11.GL_DEPTH_COMPONENT, GL11.GL_NEAREST, GL30.GL_DEPTH_ATTACHMENT) : 0;
            if (kind == Colour.NONE) {
                GL11.glDrawBuffer(GL11.GL_NONE);
                GL11.glReadBuffer(GL11.GL_NONE);
            }
        }
        int state = way() == 3 ? GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) : way() == 2 ? ARBFramebufferObject.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER)
                : EXTFramebufferObject.glCheckFramebufferStatusEXT(GL30.GL_FRAMEBUFFER);
        bind(before);
        if (state != GL30.GL_FRAMEBUFFER_COMPLETE) {
            close();
            throw new IllegalStateException("cannot draw into " + kind + (deep ? " with depth " : " ") + width + " x " + height + (samples > 0 ? " x " + samples : "") + ": 0x" + Integer.toHexString(state));
        }
    }

    private int texture(int format, int layout, int filter, int place) {
        int t = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, t);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, format, width, height, 0, layout, layout == GL11.GL_RGBA ? GL11.GL_UNSIGNED_BYTE : GL11.GL_UNSIGNED_INT, (java.nio.ByteBuffer) null);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        if (way() == 3) GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, place, GL11.GL_TEXTURE_2D, t, 0);
        else if (way() == 2) ARBFramebufferObject.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, place, GL11.GL_TEXTURE_2D, t, 0);
        else EXTFramebufferObject.glFramebufferTexture2DEXT(GL30.GL_FRAMEBUFFER, place, GL11.GL_TEXTURE_2D, t, 0);
        return t;
    }

    private int store(int format, int place) {
        int r;
        if (way() == 3) {
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, r = GL30.glGenRenderbuffers());
            GL30.glRenderbufferStorageMultisample(GL30.GL_RENDERBUFFER, samples, format, width, height);
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, 0);
            GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, place, GL30.GL_RENDERBUFFER, r);
        } else {
            ARBFramebufferObject.glBindRenderbuffer(GL30.GL_RENDERBUFFER, r = ARBFramebufferObject.glGenRenderbuffers());
            ARBFramebufferObject.glRenderbufferStorageMultisample(GL30.GL_RENDERBUFFER, samples, format, width, height);
            ARBFramebufferObject.glBindRenderbuffer(GL30.GL_RENDERBUFFER, 0);
            ARBFramebufferObject.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, place, GL30.GL_RENDERBUFFER, r);
        }
        return r;
    }

    /** What is being drawn into now, to go back to. */
    public static int bound() {
        return can() ? GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING) : 0;
    }

    public static void bind(int frame) {
        if (way() == 3) GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
        else if (way() == 2) ARBFramebufferObject.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
        else if (way() == 1) EXTFramebufferObject.glBindFramebufferEXT(GL30.GL_FRAMEBUFFER, frame);
    }

    /** Draws go into this from now on. */
    public Target into() {
        passes++;
        bind(frame);
        GL11.glViewport(0, 0, width, height);
        return this;
    }

    /** Copies everything across. The two must be the same size if either has samples. Leaves this one bound. */
    public void give(Target to, boolean colour, boolean depth) {
        int what = (colour ? GL11.GL_COLOR_BUFFER_BIT : 0) | (depth ? GL11.GL_DEPTH_BUFFER_BIT : 0);
        if (way() == 3) {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, frame);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frame);
            GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, to.width, to.height, what, GL11.GL_NEAREST);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
        } else if (way() == 2) {
            ARBFramebufferObject.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, frame);
            ARBFramebufferObject.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frame);
            ARBFramebufferObject.glBlitFramebuffer(0, 0, width, height, 0, 0, to.width, to.height, what, GL11.GL_NEAREST);
            ARBFramebufferObject.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
        } else {
            // The old calls cannot copy between two of them, but any texture can be filled from whatever is bound.
            bind(frame);
            if (colour) copy(to.colour);
            if (depth) copy(to.depth);
        }
    }

    private void copy(int texture) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    public Target smooth(boolean linear) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, colour);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, linear ? GL11.GL_LINEAR : GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, linear ? GL11.GL_LINEAR : GL11.GL_NEAREST);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        return this;
    }

    public void close() {
        if (colour != 0) GL11.glDeleteTextures(colour);
        if (depth != 0) GL11.glDeleteTextures(depth);
        for (int r : new int[]{colourStore, depthStore})
            if (r != 0) {
                if (way() == 3) GL30.glDeleteRenderbuffers(r);
                else ARBFramebufferObject.glDeleteRenderbuffers(r);
            }
        if (way() == 3) GL30.glDeleteFramebuffers(frame);
        else if (way() == 2) ARBFramebufferObject.glDeleteFramebuffers(frame);
        else EXTFramebufferObject.glDeleteFramebuffersEXT(frame);
    }
}
