package com.leandro.recettes;

import android.graphics.Path;

/** Lecture des traces au format SVG vers un Path Android. */
final class SvgPath {
    private SvgPath() {
    }

    static void parse(String d, Path path) {
        Reader r = new Reader(d);
        char cmd = 0;
        float cx = 0, cy = 0, sx = 0, sy = 0;
        float lastCtrlX = 0, lastCtrlY = 0;
        char lastCmd = 0;
        while (r.has()) {
            if (Character.isLetter(r.peek())) {
                cmd = r.peek();
                r.i++;
            } else if (cmd == 0) {
                r.i++;
                continue;
            }
            boolean rel = Character.isLowerCase(cmd);
            char u = Character.toUpperCase(cmd);
            if (u == 'Z') {
                path.close();
                cx = sx;
                cy = sy;
                lastCmd = 'Z';
                cmd = 0;
                continue;
            }
            if (u == 'M') {
                float x = r.number(), y = r.number();
                if (rel) {
                    x += cx;
                    y += cy;
                }
                path.moveTo(x, y);
                cx = sx = x;
                cy = sy = y;
                lastCmd = 'M';
                cmd = rel ? 'l' : 'L';
            } else if (u == 'L') {
                float x = r.number(), y = r.number();
                if (rel) {
                    x += cx;
                    y += cy;
                }
                path.lineTo(x, y);
                cx = x;
                cy = y;
                lastCmd = 'L';
            } else if (u == 'H') {
                float x = r.number();
                if (rel) x += cx;
                path.lineTo(x, cy);
                cx = x;
                lastCmd = 'H';
            } else if (u == 'V') {
                float y = r.number();
                if (rel) y += cy;
                path.lineTo(cx, y);
                cy = y;
                lastCmd = 'V';
            } else if (u == 'C') {
                float x1 = r.number(), y1 = r.number(), x2 = r.number(), y2 = r.number(), x = r.number(), y = r.number();
                if (rel) {
                    x1 += cx;
                    y1 += cy;
                    x2 += cx;
                    y2 += cy;
                    x += cx;
                    y += cy;
                }
                path.cubicTo(x1, y1, x2, y2, x, y);
                lastCtrlX = x2;
                lastCtrlY = y2;
                cx = x;
                cy = y;
                lastCmd = 'C';
            } else if (u == 'S') {
                float x2 = r.number(), y2 = r.number(), x = r.number(), y = r.number();
                if (rel) {
                    x2 += cx;
                    y2 += cy;
                    x += cx;
                    y += cy;
                }
                float x1, y1;
                if (lastCmd == 'C' || lastCmd == 'S') {
                    x1 = 2 * cx - lastCtrlX;
                    y1 = 2 * cy - lastCtrlY;
                } else {
                    x1 = cx;
                    y1 = cy;
                }
                path.cubicTo(x1, y1, x2, y2, x, y);
                lastCtrlX = x2;
                lastCtrlY = y2;
                cx = x;
                cy = y;
                lastCmd = 'S';
            } else if (u == 'Q') {
                float x1 = r.number(), y1 = r.number(), x = r.number(), y = r.number();
                if (rel) {
                    x1 += cx;
                    y1 += cy;
                    x += cx;
                    y += cy;
                }
                path.quadTo(x1, y1, x, y);
                lastCtrlX = x1;
                lastCtrlY = y1;
                cx = x;
                cy = y;
                lastCmd = 'Q';
            } else if (u == 'T') {
                float x = r.number(), y = r.number();
                if (rel) {
                    x += cx;
                    y += cy;
                }
                float x1, y1;
                if (lastCmd == 'Q' || lastCmd == 'T') {
                    x1 = 2 * cx - lastCtrlX;
                    y1 = 2 * cy - lastCtrlY;
                } else {
                    x1 = cx;
                    y1 = cy;
                }
                path.quadTo(x1, y1, x, y);
                lastCtrlX = x1;
                lastCtrlY = y1;
                cx = x;
                cy = y;
                lastCmd = 'T';
            } else if (u == 'A') {
                float rx = r.number(), ry = r.number(), rot = r.number();
                float large = r.number(), sweep = r.number();
                float x = r.number(), y = r.number();
                if (rel) {
                    x += cx;
                    y += cy;
                }
                arcTo(path, cx, cy, rx, ry, rot, large != 0, sweep != 0, x, y);
                cx = x;
                cy = y;
                lastCmd = 'A';
            } else {
                r.i++;
            }
        }
    }

    private static final class Reader {
        final String s;
        int i;

        Reader(String s) {
            this.s = s;
        }

        void skip() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == ',' || c == '\n' || c == '\r' || c == '\t') i++;
                else break;
            }
        }

        boolean has() {
            skip();
            return i < s.length();
        }

        char peek() {
            skip();
            return i < s.length() ? s.charAt(i) : 0;
        }

        float number() {
            skip();
            int start = i;
            if (i < s.length() && (s.charAt(i) == '-' || s.charAt(i) == '+')) i++;
            boolean dot = false;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c >= '0' && c <= '9') i++;
                else if (c == '.' && !dot) {
                    dot = true;
                    i++;
                } else break;
            }
            if (i == start) {
                i++;
                return 0;
            }
            try {
                return Float.parseFloat(s.substring(start, i));
            } catch (Exception e) {
                return 0;
            }
        }
    }

    private static void arcTo(Path path, float x0, float y0, float rx, float ry, float rotation,
                              boolean largeArc, boolean sweep, float x1, float y1) {
        if (rx == 0 || ry == 0 || (x0 == x1 && y0 == y1)) {
            path.lineTo(x1, y1);
            return;
        }
        double rxAbs = Math.abs(rx), ryAbs = Math.abs(ry);
        double phi = Math.toRadians(rotation % 360.0);
        double sinPhi = Math.sin(phi), cosPhi = Math.cos(phi);
        double dx = (x0 - x1) / 2.0, dy = (y0 - y1) / 2.0;
        double xp = cosPhi * dx + sinPhi * dy;
        double yp = -sinPhi * dx + cosPhi * dy;
        double rx2 = rxAbs * rxAbs, ry2 = ryAbs * ryAbs;
        double lambda = xp * xp / rx2 + yp * yp / ry2;
        if (lambda > 1) {
            double scale = Math.sqrt(lambda);
            rxAbs *= scale;
            ryAbs *= scale;
            rx2 = rxAbs * rxAbs;
            ry2 = ryAbs * ryAbs;
        }
        double num = rx2 * ry2 - rx2 * yp * yp - ry2 * xp * xp;
        double den = rx2 * yp * yp + ry2 * xp * xp;
        double factor = den == 0 ? 0 : Math.sqrt(Math.max(0, num / den));
        if (largeArc == sweep) factor = -factor;
        double cxp = factor * (rxAbs * yp / ryAbs);
        double cyp = -factor * (ryAbs * xp / rxAbs);
        double cx = cosPhi * cxp - sinPhi * cyp + (x0 + x1) / 2.0;
        double cy = sinPhi * cxp + cosPhi * cyp + (y0 + y1) / 2.0;
        double ux = (xp - cxp) / rxAbs, uy = (yp - cyp) / ryAbs;
        double vx = (-xp - cxp) / rxAbs, vy = (-yp - cyp) / ryAbs;
        double start = Math.atan2(uy, ux);
        double delta = Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy);
        if (!sweep && delta > 0) delta -= 2 * Math.PI;
        else if (sweep && delta < 0) delta += 2 * Math.PI;
        int segments = (int) Math.ceil(Math.abs(delta) / (Math.PI / 2));
        if (segments < 1) segments = 1;
        double step = delta / segments;
        double alpha = Math.sin(step) * (Math.sqrt(4 + 3 * Math.tan(step / 2) * Math.tan(step / 2)) - 1) / 3;
        double t = start;
        for (int s = 0; s < segments; s++) {
            double t2 = t + step;
            double c1 = Math.cos(t), s1 = Math.sin(t);
            double c2 = Math.cos(t2), s2 = Math.sin(t2);
            double px1 = c1 - alpha * s1, py1 = s1 + alpha * c1;
            double px2 = c2 + alpha * s2, py2 = s2 - alpha * c2;
            path.cubicTo(
                    (float) (cx + cosPhi * rxAbs * px1 - sinPhi * ryAbs * py1),
                    (float) (cy + sinPhi * rxAbs * px1 + cosPhi * ryAbs * py1),
                    (float) (cx + cosPhi * rxAbs * px2 - sinPhi * ryAbs * py2),
                    (float) (cy + sinPhi * rxAbs * px2 + cosPhi * ryAbs * py2),
                    (float) (cx + cosPhi * rxAbs * c2 - sinPhi * ryAbs * s2),
                    (float) (cy + sinPhi * rxAbs * c2 + cosPhi * ryAbs * s2));
            t = t2;
        }
    }
}
