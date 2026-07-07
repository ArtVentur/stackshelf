package com.kw.zonestrobe;

import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

public class NodeUtils {
    public static List<String> collectTexts(AccessibilityNodeInfo root) {
        List<String> out = new ArrayList<>();
        collect(root, out);
        return out;
    }

    private static void collect(AccessibilityNodeInfo node, List<String> out) {
        if (node == null) return;
        CharSequence text = node.getText();
        if (text != null && text.length() > 0) out.add(text.toString());
        int n = node.getChildCount();
        for (int i = 0; i < n; i++) {
            AccessibilityNodeInfo c = node.getChild(i);
            if (c != null) { collect(c, out); c.recycle(); }
        }
    }

    public static String dumpTree(AccessibilityNodeInfo root) {
        StringBuilder sb = new StringBuilder();
        dump(root, 0, sb);
        return sb.toString();
    }

    private static void dump(AccessibilityNodeInfo node, int depth, StringBuilder sb) {
        if (node == null || depth > 25) return;
        CharSequence text = node.getText();
        CharSequence desc = node.getContentDescription();
        CharSequence cls = node.getClassName();
        if ((text != null && text.length() > 0) || (desc != null && desc.length() > 0)) {
            for (int i = 0; i < depth; i++) sb.append(' ');
            sb.append('[').append(cls == null ? "?" : shortCls(cls.toString())).append("] ");
            if (text != null && text.length() > 0) sb.append("txt=\"").append(text).append("\" ");
            if (desc != null && desc.length() > 0) sb.append("desc=\"").append(desc).append("\"");
            sb.append('\n');
        }
        int n = node.getChildCount();
        for (int i = 0; i < n; i++) {
            AccessibilityNodeInfo c = node.getChild(i);
            if (c != null) { dump(c, depth + 1, sb); c.recycle(); }
        }
    }

    private static String shortCls(String c) {
        int i = c.lastIndexOf('.');
        return i >= 0 ? c.substring(i + 1) : c;
    }
}
