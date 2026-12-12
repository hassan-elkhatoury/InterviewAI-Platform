package com.interviewai.client.main;

import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.StdCallLibrary;

final class WindowsTitleBar {
    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE = 20;
    private static final int DWMWA_CAPTION_COLOR = 35;
    private static final int DWMWA_TEXT_COLOR = 36;

    private WindowsTitleBar() {}

    private interface Dwm extends StdCallLibrary {
        int DwmSetWindowAttribute(HWND window, int attribute, IntByReference value, int size);
    }

    static void apply(String title) {
        if (!Platform.isWindows()) return;
        try {
            User32 windows = User32.INSTANCE;
            long processId = ProcessHandle.current().pid();
            IntByReference owner = new IntByReference();
            windows.EnumWindows((window, data) -> {
                windows.GetWindowThreadProcessId(window, owner);
                if (Integer.toUnsignedLong(owner.getValue()) != processId) return true;
                char[] caption = new char[title.length() + 2];
                windows.GetWindowText(window, caption, caption.length);
                if (!title.equals(Native.toString(caption))) return true;

                Dwm dwm = Native.load("dwmapi", Dwm.class);
                dwm.DwmSetWindowAttribute(window, DWMWA_USE_IMMERSIVE_DARK_MODE, new IntByReference(1), Integer.BYTES);
                // Windows COLORREF uses BGR byte order. Match the sidebar and light foreground.
                dwm.DwmSetWindowAttribute(window, DWMWA_CAPTION_COLOR, new IntByReference(0x19140F), Integer.BYTES);
                dwm.DwmSetWindowAttribute(window, DWMWA_TEXT_COLOR, new IntByReference(0xF9F5F1), Integer.BYTES);
                return false;
            }, null);
        } catch (LinkageError | RuntimeException failure) {
            System.err.println("Windows title bar styling unavailable: " + failure.getMessage());
        }
    }
}
