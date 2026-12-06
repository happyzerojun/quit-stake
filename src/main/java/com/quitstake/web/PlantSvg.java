package com.quitstake.web;

import java.util.Locale;

import org.springframework.stereotype.Component;

import com.quitstake.challenge.GrowthStage;

/**
 * 성장 단계를 화분 SVG로 그린다. 입력은 enum과 boolean뿐이라 사용자 문자열이 섞이지 않는다(th:utext로 안전하게 출력).
 * 템플릿에서 ${@plantSvg.render(stage, wilted)}로 부른다.
 */
@Component("plantSvg")
public class PlantSvg {

    public String render(GrowthStage stage, boolean wilted) {
        int si = stage.ordinal();
        String leaf = wilted ? "#9a9b7a" : "var(--leaf)";
        String leaf2 = wilted ? "#b5b48f" : "var(--leaf2)";
        int droop = wilted ? 18 : 0;
        StringBuilder g = new StringBuilder();
        if (si == 0) {
            g.append("<ellipse cx=\"100\" cy=\"138\" rx=\"9\" ry=\"6\" fill=\"#8b6a43\"/>")
             .append("<path d=\"M100 132 q2 -6 6 -8\" stroke=\"var(--leaf2)\" stroke-width=\"3\" fill=\"none\" stroke-linecap=\"round\"/>");
        } else if (si <= 3) {
            int h = new int[]{0, 30, 52, 80}[si];
            g.append(fmt("<path d=\"M100 140 C 98 %.1f 103 %.1f 100 %d\" stroke=\"%s\" stroke-width=\"5\" fill=\"none\" stroke-linecap=\"round\"/>",
                    140 - h * .4, 140 - h * .7, 140 - h, leaf));
            for (int i = 0; i < si; i++) {
                double y = 140 - h + i * (h / (si + 0.5)) + 4;
                int len = 26 - i * 2;
                g.append(leafPath(100, y, -150 + i * 8 - droop, len, i % 2 == 1 ? leaf : leaf2));
                g.append(leafPath(100, y + 6, -30 - i * 8 + droop, len, i % 2 == 1 ? leaf2 : leaf));
            }
        } else {
            double[][] trees = si == 5 ? new double[][]{{60, .7}, {140, .7}, {100, 1}} : new double[][]{{100, 1}};
            for (double[] t : trees) {
                double x = t[0], s = t[1], top = 140 - 100 * s;
                g.append(fmt("<path d=\"M%.1f 140 L%.1f %.1f L%.1f %.1f L%.1f 140 Z\" fill=\"#6b4a2e\"/>",
                        x - 6 * s, x - 4 * s, top + 40 * s, x + 4 * s, top + 40 * s, x + 6 * s));
                g.append(fmt("<circle cx=\"%.1f\" cy=\"%.1f\" r=\"%.1f\" fill=\"%s\"/>", x, top + 20 * s, 32 * s, leaf));
                g.append(fmt("<circle cx=\"%.1f\" cy=\"%.1f\" r=\"%.1f\" fill=\"%s\"/>", x - 20 * s, top + 34 * s, 22 * s, leaf2));
                g.append(fmt("<circle cx=\"%.1f\" cy=\"%.1f\" r=\"%.1f\" fill=\"%s\"/>", x + 20 * s, top + 30 * s, 24 * s, leaf2));
            }
        }
        String mouth = wilted
                ? "<path d=\"M80 172 q20 -10 40 0\" stroke=\"#fff\" stroke-width=\"3\" fill=\"none\" stroke-linecap=\"round\"/>"
                : "<path d=\"M80 166 q20 12 40 0\" stroke=\"#fff\" stroke-width=\"3\" fill=\"none\" stroke-linecap=\"round\"/>";
        return "<svg viewBox=\"0 0 200 200\" role=\"img\" aria-label=\"" + stage.getLabel() + (wilted ? " (시듦)" : "") + "\">"
                + "<path d=\"M40 150 L160 150 L148 196 L52 196 Z\" fill=\"var(--pot)\"/>"
                + "<rect x=\"34\" y=\"140\" width=\"132\" height=\"14\" rx=\"4\" fill=\"var(--pot)\"/>"
                + "<ellipse cx=\"100\" cy=\"142\" rx=\"60\" ry=\"6\" fill=\"var(--soil)\"/>"
                + g
                + "<circle cx=\"84\" cy=\"160\" r=\"3\" fill=\"#fff\"/><circle cx=\"116\" cy=\"160\" r=\"3\" fill=\"#fff\"/>"
                + mouth + "</svg>";
    }

    private static String leafPath(double x, double y, double angle, int len, String color) {
        return fmt("<g transform=\"translate(%.1f %.1f) rotate(%.1f)\"><path d=\"M0 0 C %.1f %.1f %.1f %.1f %d 0 C %.1f %.1f %.1f %.1f 0 0 Z\" fill=\"%s\"/></g>",
                x, y, angle, len * .35, -len * .45, len * .85, -len * .35, len, len * .8, len * .3, len * .3, len * .25, color);
    }

    private static String fmt(String f, Object... args) {
        return String.format(Locale.ROOT, f, args);
    }
}
