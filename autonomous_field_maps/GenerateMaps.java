import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

/**
 * Generates nominal autonomous planning maps from the current field locations.
 * Run from the repository root: java autonomous_field_maps\GenerateMaps.java
 */
public class GenerateMaps {
    private static final Path OUTPUT = Path.of("autonomous_field_maps", "new_images");
    private static final Path OLD_IMAGES = Path.of("autonomous_field_maps", "old_images");
    private static final int OLD_FIELD_SIZE = 939;
    private static final int OLD_FIELD_TOP = 87;
    private static final int[] OLD_FIELD_LEFT = {123, 1139};
    private static final int WIDTH = 2550;
    private static final int HEIGHT = 3300;
    private static final int FIELD_SIZE = 1000;
    private static final int FIELD_TOP = 90;
    private static final int[] FIELD_LEFT = {160, 1400};
    private static final int[] ROW_TOP = {100, 1670};
    private static final Color RED = new Color(195, 25, 30);
    private static final Color BLUE = new Color(22, 65, 200);
    private static final Color ORANGE = new Color(187, 72, 0);
    private static final Font TITLE = new Font("SansSerif", Font.BOLD, 32);
    private static final Font SUBTITLE = new Font("SansSerif", Font.PLAIN, 25);
    private static final Font LABEL = new Font("SansSerif", Font.BOLD, 21);
    private static final Font LIST = new Font("SansSerif", Font.PLAIN, 26);
    private static final String[] COLLECTIONS = {"GARDEN", "PARK_SIDE_FLOWER", "HIVE_SIDE_FLOWER"};
    private static BufferedImage fieldArtwork;

    private record Point(double x, double y) {}
    // heading is the robot heading in degrees the code drives toward at this point.
    private record Step(Point point, double heading, String description, boolean shoot, double passTol) {}

    private static class Route {
        final List<Step> steps = new ArrayList<>();
        final boolean red;
        final boolean inner;
        int side; // 0 = audience, 1 = scoring
        int hiveSide;
        int roundsOnSide;
        int crossings;
        boolean noCross;
        boolean startActive;
        boolean parkMatchesStart;

        Route(boolean red, boolean active, boolean inner) {
            this.red = red;
            this.inner = inner;
            this.startActive = active;
            int gardenSide = red ? 0 : 1;
            side = active ? gardenSide : 1 - gardenSide;
            // An inactive start assumes the partner's preload tips the hive to our side.
            hiveSide = side;
            add(point(57.75, side == 0 ? 7 : 137, false), sideHeading(side),
                    "Start: " + sideName(side) + (active ? " (active)" : " (inactive)"), false);
        }

        // Mirrors FieldLocation symmetry: MIRROR_X points use 180 - h, ROTATE_180 points use h + 180.
        double heading(double redHeading, boolean rotate) {
            double h = red ? redHeading : rotate ? redHeading + 180 : 180 - redHeading;
            return ((h % 360) + 360) % 360;
        }

        double sideHeading(int s) {
            return s == 0 ? 90 : 270;
        }

        Point point(double x, double y, boolean rotate) {
            if (red) return new Point(x, y);
            return new Point(144 - x, rotate ? 144 - y : y);
        }

        String sideName(int s) {
            return s == 0 ? "audience side" : "scoring side";
        }

        void add(Point point, double heading, String text, boolean shoot) {
            steps.add(new Step(point, heading, text, shoot, 0));
        }

        // Pass-through stops finish within passTol inches of the point instead of settling on it.
        void addPassThrough(Point point, double heading, String text, double passTol) {
            steps.add(new Step(point, heading, text, false, passTol));
        }

        Point launch(int s) {
            return point(60, s == 0 ? 15 : 129, false);
        }

        Point waypoint(int s) {
            return point(inner ? 60 : 36, s == 0 ? (inner ? 30 : 42) : (inner ? 120 : 102), false);
        }

        void travelToSide(int target) {
            if (side == target || noCross) return;
            double tol = inner ? INNER_PASS_TOL : OUTER_PASS_TOL;
            // The crossing leg holds the leaving waypoint's heading (DriveToTargetFieldSide), which faces backward.
            double crossingHeading = (sideHeading(side) + 180) % 360;
            addPassThrough(waypoint(side), crossingHeading, "Waypoint: leave " + sideName(side) + " (no stop)", tol);
            addPassThrough(waypoint(target), crossingHeading, "Waypoint: enter " + sideName(target) + " (no stop)", tol);
            side = target;
            crossings++;
        }

        double distanceInches() {
            double distance = 0;
            for (int i = 1; i < steps.size(); i++) {
                Point from = steps.get(i - 1).point;
                Point to = steps.get(i).point;
                distance += Math.hypot(to.x - from.x, to.y - from.y);
            }
            return distance;
        }

        void shoot(String challenge, boolean activeStart, boolean preload) {
            // DriveToLaunchAndShoot first visits the launch point on the current side.
            if (side != hiveSide && !noCross) {
                add(launch(side), sideHeading(side), "Launch position: check hive, do not shoot", false);
                travelToSide(hiveSide);
            }
            String note = preload && !activeStart ? " (after partner tips hive)" : "";
            roundsOnSide++;
            boolean tips = activeStart && preload || roundsOnSide == 2;
            add(launch(side), sideHeading(side), "SHOOT " + challenge + note + (tips ? "; hive tips after shot" : ""), true);
            if (tips) {
                hiveSide = 1 - hiveSide;
                roundsOnSide = 0;
            }
        }

        void build(List<String> strategy, boolean active) {
            for (String challenge : strategy) {
                if (noCross && !challenge.equals("PARK")) {
                    int needed = switch (challenge) {
                        case "GARDEN", "PARK_SIDE_FLOWER" -> red ? 0 : 1;
                        case "HIVE_SIDE_FLOWER", "PARTNER_PRELOAD", "PARK" -> red ? 1 : 0;
                        default -> side;
                    };
                    if (needed != side) continue;
                }
                switch (challenge) {
                    case "PRELOAD" -> shoot("preload", active, true);
                    case "GARDEN" -> {
                        travelToSide(red ? 0 : 1);
                        add(point(22, 7, true), heading(180, true), "Garden start", false);
                        add(point(7, 7, true), heading(180, true), "Garden end; collect", false);
                        shoot("garden", active, false);
                    }
                    case "PARK_SIDE_FLOWER" -> {
                        travelToSide(red ? 0 : 1);
                        add(point(12, 47, true), heading(180, true), "Park-side flower; collect", false);
                        add(point(21, 47, true), heading(180, true), "Park-side flower backup (~0.75 ft)", false);
                        shoot("park-side flower", active, false);
                    }
                    case "HIVE_SIDE_FLOWER" -> {
                        travelToSide(red ? 1 : 0);
                        add(point(47, 110, true), heading(90, true), "Pre-hive-side flower", false);
                        add(point(47, 130, true), heading(90, true), "Hive-side flower; collect", false);
                        add(point(47, 121, true), heading(90, true), "Hive-side flower backup (~0.75 ft)", false);
                        shoot("hive-side flower", active, false);
                    }
                    case "PARTNER_PRELOAD" -> {
                        travelToSide(red ? 1 : 0);
                        addPassThrough(point(25, 125, true), heading(180, true), "Pre-partner preload (no stop)", DEFAULT_PASS_TOL);
                        add(point(25, 137, true), heading(180, true), "Partner preload start", false);
                        add(point(7, 137, true), heading(180, true), "Partner preload end; collect", false);
                        addPassThrough(point(25, 125, true), heading(180, true), "Return to pre-partner preload (no stop)", DEFAULT_PASS_TOL);
                        shoot("partner preload", active, false);
                    }
                    case "PARK" -> {
                        // The park override is the only crossing allowed in no-cross; park matches the start side.
                        boolean wasNoCross = noCross;
                        noCross = false;
                        travelToSide(red ? 1 : 0);
                        noCross = wasNoCross;
                        double parkY = !parkMatchesStart || startActive ? 92 : 123;
                        String parkName = !parkMatchesStart ? "Park"
                                : startActive ? "Park (active side location)" : "Park (inactive side location)";
                        addPassThrough(point(28, parkY, true), heading(0, true), "Pre-park (no stop)", DEFAULT_PASS_TOL);
                        add(point(10, parkY, true), heading(0, true), parkName, false);
                    }
                    default -> throw new IllegalArgumentException(challenge);
                }
            }
        }
    }

    private static int px(int left, double x) {
        return left + (int) Math.round(x * FIELD_SIZE / 144.0);
    }

    private static int py(double y) {
        return FIELD_TOP + FIELD_SIZE - (int) Math.round(y * FIELD_SIZE / 144.0);
    }

    private static int brightness(int rgb) {
        return ((rgb >>> 16) & 255) + ((rgb >>> 8) & 255) + (rgb & 255);
    }

    private static final Path ARTWORK_CACHE = Path.of("autonomous_field_maps", "field_artwork.png");

    private static BufferedImage extractFieldArtwork() throws IOException {
        if (Files.exists(ARTWORK_CACHE)) {
            return ImageIO.read(ARTWORK_CACHE.toFile());
        }
        if (!Files.isDirectory(OLD_IMAGES)) {
            BufferedImage art = extractFieldArtworkFromGeneratedMaps();
            ImageIO.write(art, "png", ARTWORK_CACHE.toFile());
            return art;
        }
        List<Path> paths;
        try (Stream<Path> files = Files.list(OLD_IMAGES)) {
            paths = files.filter(path -> path.getFileName().toString().endsWith(".png")).sorted().toList();
        }
        if (paths.size() != 12) {
            throw new IOException("Expected the 12 original maps in " + OLD_IMAGES + "; found " + paths.size());
        }
        List<int[]> panels = new ArrayList<>();
        for (Path path : paths) {
            BufferedImage image = ImageIO.read(path.toFile());
            if (image == null || image.getWidth() != 2200 || image.getHeight() != 1700) {
                throw new IOException("Unexpected original map dimensions: " + path);
            }
            for (int left : OLD_FIELD_LEFT) {
                panels.add(image.getRGB(left, OLD_FIELD_TOP, OLD_FIELD_SIZE, OLD_FIELD_SIZE, null, 0, OLD_FIELD_SIZE));
            }
        }
        int[] pixels = new int[OLD_FIELD_SIZE * OLD_FIELD_SIZE];
        int[] colors = new int[panels.size()];
        // The shared field pixel is normally the most frequent across the 24 overlaid panels.
        for (int i = 0; i < pixels.length; i++) {
            for (int j = 0; j < panels.size(); j++) colors[j] = panels.get(j)[i];
            Arrays.sort(colors);
            int best = colors[0], bestCount = 0;
            for (int start = 0; start < colors.length;) {
                int end = start + 1;
                while (end < colors.length && colors[end] == colors[start]) end++;
                int count = end - start;
                if (count > bestCount || count == bestCount && brightness(colors[start]) > brightness(best)) {
                    best = colors[start];
                    bestCount = count;
                }
                start = end;
            }
            pixels[i] = best;
        }
        BufferedImage artwork = new BufferedImage(OLD_FIELD_SIZE, OLD_FIELD_SIZE, BufferedImage.TYPE_INT_RGB);
        artwork.setRGB(0, 0, OLD_FIELD_SIZE, OLD_FIELD_SIZE, pixels, 0, OLD_FIELD_SIZE);
        return artwork;
    }

    // Fallback when old_images is absent: take the most common pixel across previously generated two-panel maps.
    private static BufferedImage extractFieldArtworkFromGeneratedMaps() throws IOException {
        List<int[]> panels = new ArrayList<>();
        try (Stream<Path> files = Files.list(OUTPUT)) {
            for (Path path : files.filter(p -> p.getFileName().toString().endsWith(".png")
                    && !p.getFileName().toString().startsWith("RED__")
                    && !p.getFileName().toString().startsWith("BLUE__")
                    && !p.getFileName().toString().contains("PARTNER_PRELOAD")
                    && !p.getFileName().toString().startsWith("NO_CROSS__")).sorted().toList()) {
                BufferedImage image = ImageIO.read(path.toFile());
                for (int top : ROW_TOP) {
                    for (int left : FIELD_LEFT) {
                        panels.add(image.getRGB(left, FIELD_TOP + top, FIELD_SIZE, FIELD_SIZE, null, 0, FIELD_SIZE));
                    }
                }
            }
        }
        if (panels.isEmpty()) {
            throw new IOException("No source maps found in " + OLD_IMAGES + " or " + OUTPUT);
        }
        int[] pixels = new int[FIELD_SIZE * FIELD_SIZE];
        int[] colors = new int[panels.size()];
        for (int i = 0; i < pixels.length; i++) {
            for (int j = 0; j < panels.size(); j++) colors[j] = panels.get(j)[i];
            Arrays.sort(colors);
            int best = colors[0], bestCount = 0;
            for (int start = 0; start < colors.length;) {
                int end = start + 1;
                while (end < colors.length && colors[end] == colors[start]) end++;
                int count = end - start;
                if (count > bestCount || count == bestCount && brightness(colors[start]) > brightness(best)) {
                    best = colors[start];
                    bestCount = count;
                }
                start = end;
            }
            pixels[i] = best;
        }
        BufferedImage artwork = new BufferedImage(FIELD_SIZE, FIELD_SIZE, BufferedImage.TYPE_INT_RGB);
        artwork.setRGB(0, 0, FIELD_SIZE, FIELD_SIZE, pixels, 0, FIELD_SIZE);
        return artwork;
    }

    private static void parkBox(Graphics2D g, int left, int x1, int y2) {
        g.setColor(new Color(0, 125, 62));
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{9, 6}, 0));
        g.drawRect(px(left, x1), py(y2), px(left, x1 + 16) - px(left, x1), py(y2 - 16) - py(y2));
        g.setFont(LABEL);
        g.drawString("PARK", px(left, x1 + 5), py(y2 - 16) + 24);
    }

    // Game manual 9.6.1: frame is 49.46 in. wide and 38.95 in. deep, centered on the field.
    private static void hiveFrameOutline(Graphics2D g, int left) {
        g.setColor(new Color(60, 60, 60));
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{6, 5}, 0));
        double x1 = 72 - 49.46 / 2, x2 = 72 + 49.46 / 2, y1 = 72 - 38.95 / 2, y2 = 72 + 38.95 / 2;
        g.drawRect(px(left, x1), py(y2), px(left, x2) - px(left, x1), py(y1) - py(y2));
    }

    private static boolean showActivePark = true;

    private static void field(Graphics2D g, int left, boolean red) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(fieldArtwork, left, FIELD_TOP, FIELD_SIZE, FIELD_SIZE, null);
        hiveFrameOutline(g, left);
        // The original diagrams show only the corresponding alliance's park zone.
        if (showActivePark) parkBox(g, left, red ? 4 : 124, red ? 100 : 60);
        g.setStroke(new BasicStroke(1));
        g.setFont(LABEL);
        g.setColor(new Color(100, 100, 100));
        for (int i = 0; i <= 144; i += 24) {
            g.drawString(Integer.toString(i / 12), px(left, i) - 9, FIELD_TOP + FIELD_SIZE + 24);
            g.drawString(Integer.toString(i / 12), left - 48, py(i) + 7);
        }
    }

    private static void arrow(Graphics2D g, int left, Point from, Point to, Color color, int index) {
        double x1 = px(left, from.x), y1 = py(from.y);
        double x2 = px(left, to.x), y2 = py(to.y);
        double dx = x2 - x1, dy = y2 - y1, len = Math.hypot(dx, dy);
        if (len < 1) return;
        // Slight offsets keep successive outbound and return legs distinguishable.
        double offset = (index % 5 - 2) * 3;
        double ox = -dy / len * offset, oy = dx / len * offset;
        x1 += ox; y1 += oy; x2 += ox; y2 += oy;
        g.setColor(color);
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine((int) x1, (int) y1, (int) x2, (int) y2);
        double t = 0.60, ax = x1 + t * dx, ay = y1 + t * dy;
        double ux = dx / len, uy = dy / len;
        Path2D head = new Path2D.Double();
        head.moveTo(ax + 11 * ux, ay + 11 * uy);
        head.lineTo(ax - 9 * ux - 7 * uy, ay - 9 * uy + 7 * ux);
        head.lineTo(ax - 9 * ux + 7 * uy, ay - 9 * uy - 7 * ux);
        head.closePath();
        g.fill(head);
    }

    private static final double ROBOT_SIZE_INCHES = 14;
    // Mirrors Constants.java pass-through tolerances.
    private static final double OUTER_PASS_TOL = 2;
    private static final double INNER_PASS_TOL = 6;
    private static final double DEFAULT_PASS_TOL = 6;

    private static List<double[]> convexHull(List<double[]> points) {
        List<double[]> sorted = new ArrayList<>(points);
        sorted.sort((a, b) -> a[0] != b[0] ? Double.compare(a[0], b[0]) : Double.compare(a[1], b[1]));
        List<double[]> hull = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            int start = hull.size();
            for (double[] p : sorted) {
                while (hull.size() >= start + 2 && cross(hull.get(hull.size() - 2), hull.get(hull.size() - 1), p) <= 0) {
                    hull.remove(hull.size() - 1);
                }
                hull.add(p);
            }
            hull.remove(hull.size() - 1);
            java.util.Collections.reverse(sorted);
        }
        return hull;
    }

    private static double cross(double[] o, double[] a, double[] b) {
        return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
    }

    // Point `tol` inches before `to` on the line from `from`; where a pass-through stop is considered reached.
    private static Point passPoint(Point from, Point to, double tol) {
        double len = Math.hypot(to.x - from.x, to.y - from.y);
        if (len <= tol) return from;
        return new Point(to.x - (to.x - from.x) / len * tol, to.y - (to.y - from.y) / len * tol);
    }

    // Swept footprint of a square robot (headings are multiples of 90 degrees) centered on each leg.
    private static Area sweptFootprint(int left, Route route) {
        double half = ROBOT_SIZE_INCHES / 2 * FIELD_SIZE / 144.0;
        Area area = new Area();
        for (int i = 1; i < route.steps.size(); i++) {
            Step fromStep = route.steps.get(i - 1), toStep = route.steps.get(i);
            Point from = fromStep.point, to = toStep.point;
            if (fromStep.passTol > 0 && i >= 2) {
                from = passPoint(route.steps.get(i - 2).point, fromStep.point, fromStep.passTol);
            }
            if (toStep.passTol > 0) {
                to = passPoint(fromStep.point, toStep.point, toStep.passTol);
            }
            List<double[]> corners = new ArrayList<>();
            for (Point p : new Point[]{from, to}) {
                double cx = px(left, p.x), cy = py(p.y);
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) corners.add(new double[]{cx + sx * half, cy + sy * half});
                }
            }
            Path2D hull = new Path2D.Double();
            List<double[]> points = convexHull(corners);
            hull.moveTo(points.get(0)[0], points.get(0)[1]);
            for (int j = 1; j < points.size(); j++) hull.lineTo(points.get(j)[0], points.get(j)[1]);
            hull.closePath();
            area.add(new Area(hull));
        }
        return area;
    }

    private static void drawRoute(Graphics2D g, int left, Route route, Color color) {
        Area footprint = sweptFootprint(left, route);
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 70));
        g.fill(footprint);
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 200));
        g.setStroke(new BasicStroke(2));
        g.draw(footprint);
        for (int i = 1; i < route.steps.size(); i++) {
            arrow(g, left, route.steps.get(i - 1).point, route.steps.get(i).point, color, i);
        }
        Map<Point, List<Integer>> markers = new LinkedHashMap<>();
        for (int i = 0; i < route.steps.size(); i++) {
            markers.computeIfAbsent(route.steps.get(i).point, key -> new ArrayList<>()).add(i);
        }
        g.setFont(LABEL);
        for (Map.Entry<Point, List<Integer>> entry : markers.entrySet()) {
            String label = String.join(",", entry.getValue().stream()
                    .map(i -> i == 0 ? "S" : Integer.toString(i)).toList());
            int x = px(left, entry.getKey().x), y = py(entry.getKey().y);
            int w = Math.max(38, g.getFontMetrics().stringWidth(label) + 16);
            boolean shoot = entry.getValue().stream().anyMatch(i -> route.steps.get(i).shoot);
            if (shoot) {
                g.setColor(ORANGE);
                g.setStroke(new BasicStroke(4));
                g.draw(new Ellipse2D.Double(x - w / 2.0 - 5, y - 24, w + 10, 48));
            }
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(x - w / 2.0, y - 18, w, 36));
            g.setColor(color);
            g.setStroke(new BasicStroke(3));
            g.draw(new Ellipse2D.Double(x - w / 2.0, y - 18, w, 36));
            g.setColor(Color.BLACK);
            g.drawString(label, x - g.getFontMetrics().stringWidth(label) / 2, y + 7);
        }
    }

    private static String sharedDescription(String red, String blue) {
        if (red.equals(blue)) return red;
        String normalizedRed = red.replace("audience side", "<side>").replace("scoring side", "<side>");
        String normalizedBlue = blue.replace("audience side", "<side>").replace("scoring side", "<side>");
        if (!normalizedRed.equals(normalizedBlue)) {
            throw new IllegalStateException("Alliance routes do not share a legend: " + red + " / " + blue);
        }
        String sides = red.contains("audience side") ? "audience/scoring" : "scoring/audience";
        return red.replace("audience side", sides).replace("scoring side", sides);
    }

    private static void legend(Graphics2D g, Route red, Route blue) {
        if (red.steps.size() != blue.steps.size()) throw new IllegalStateException("Alliance route lengths differ");
        int rows = (red.steps.size() + 1) / 2;
        int firstY = FIELD_TOP + FIELD_SIZE + 67;
        if (firstY + (rows - 1) * 31 > 1640) {
            throw new IllegalStateException("Route legend does not fit: " + red.steps.size() + " stops");
        }
        for (int i = 0; i < red.steps.size(); i++) {
            Step step = red.steps.get(i);
            if (step.shoot != blue.steps.get(i).shoot) throw new IllegalStateException("Alliance shots differ");
            String text = (i == 0 ? "S" : Integer.toString(i)) + ". "
                    + sharedDescription(step.description, blue.steps.get(i).description);
            int x = i < rows ? 100 : 1300;
            int y = firstY + (i % rows) * 31;
            g.setFont(LIST);
            if (g.getFontMetrics().stringWidth(text) > 1150) {
                throw new IllegalStateException("Legend entry too wide: " + text);
            }
            g.setColor(step.shoot ? ORANGE : Color.BLACK);
            g.drawString(text, x, y);
        }
    }

    private static void writePng(BufferedImage image, Path output) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("png").next();
        try (ImageOutputStream stream = ImageIO.createImageOutputStream(output.toFile())) {
            writer.setOutput(stream);
            IIOMetadata metadata = writer.getDefaultImageMetadata(
                    javax.imageio.ImageTypeSpecifier.createFromRenderedImage(image), writer.getDefaultWriteParam());
            String format = "javax_imageio_png_1.0";
            IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(format);
            IIOMetadataNode density = new IIOMetadataNode("pHYs");
            density.setAttribute("pixelsPerUnitXAxis", "11811");
            density.setAttribute("pixelsPerUnitYAxis", "11811");
            density.setAttribute("unitSpecifier", "meter");
            root.appendChild(density);
            metadata.setFromTree(format, root);
            writer.write(null, new javax.imageio.IIOImage(image, null, metadata), writer.getDefaultWriteParam());
        } finally {
            writer.dispose();
        }
    }

    private static void render(List<String> strategy, boolean inner) throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);
        String sequence = String.join(" > ", strategy);
        g.setFont(TITLE);
        g.setColor(Color.BLACK);
        g.drawString(sequence + "  |  " + (inner ? "INNER" : "OUTER") + " waypoints", 100, 55);
        g.setFont(SUBTITLE);
        for (int row = 0; row < 2; row++) {
            boolean active = row == 0;
            Graphics2D section = (Graphics2D) g.create();
            section.translate(0, ROW_TOP[row]);
            section.setFont(TITLE);
            section.setColor(Color.BLACK);
            section.drawString(active ? "ACTIVE START" : "INACTIVE START", 100, 5);
            section.setFont(SUBTITLE);
            section.drawString(active
                    ? "Our preload tips the hive; then two shooting rounds per tip."
                    : "Partner preload tips hive to us; then two of our shooting rounds per tip.", 100, 35);
            Route red = new Route(true, active, inner);
            Route blue = new Route(false, active, inner);
            red.build(strategy, active);
            blue.build(strategy, active);
            double distance = red.distanceInches();
            if (red.crossings != blue.crossings || Math.abs(distance - blue.distanceInches()) > 1e-6) {
                throw new IllegalStateException("Alliance route metrics differ");
            }
            section.setFont(TITLE);
            section.setColor(Color.BLACK);
            section.drawString(String.format(Locale.ROOT, "Side crossings: %d    Distance: ~%.1f ft",
                    red.crossings, distance / 12.0), 1100, 5);
            for (int i = 0; i < 2; i++) {
                boolean isRed = i == 0;
                section.setFont(TITLE);
                section.setColor(isRed ? RED : BLUE);
                section.drawString(isRed ? "RED" : "BLUE", FIELD_LEFT[i], 76);
                field(section, FIELD_LEFT[i], isRed);
                drawRoute(section, FIELD_LEFT[i], isRed ? red : blue, isRed ? RED : BLUE);
            }
            legend(section, red, blue);
            section.dispose();
        }
        g.setFont(new Font("SansSerif", Font.PLAIN, 22));
        g.setColor(Color.DARK_GRAY);
        g.drawString("Field axes in feet. Side names are red/blue. Orange ring = shoot; shared numbers = revisits.", 100, HEIGHT - 62);
        g.drawString("Nominal straight-line routes only; live detection, timeouts and the 25-second park override can change execution.", 100, HEIGHT - 33);
        g.dispose();
        String name = String.join("__", strategy);
        name += "__" + (inner ? "INNER" : "OUTER") + ".png";
        writePng(image, OUTPUT.resolve(name));
    }

    private static void renderRedActive(List<String> strategy, boolean inner) throws IOException {
        renderRedActive(strategy, inner, true);
    }

    private static void renderRedActive(List<String> strategy, boolean inner, boolean active) throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, 1700, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, 1700);
        g.setFont(TITLE);
        g.setColor(Color.BLACK);
        g.drawString(String.join(" > ", strategy) + "  |  " + (inner ? "INNER" : "OUTER") + " waypoints", 100, 55);
        Route red = new Route(true, active, inner);
        Route blue = new Route(false, active, inner);
        for (Route route : List.of(red, blue)) {
            route.parkMatchesStart = true;
            route.build(strategy, active);
        }
        g.setFont(SUBTITLE);
        g.drawString((active ? "RED (audience start) and BLUE (scoring start)" : "RED and BLUE inactive-side starts") + " shown together. " + (active ? "Preload tips the hive;" : "Partner preload tips the hive to us;") + " then every 2 shots tip it. \"No stop\" points are passed within 2 in. (outer) / 6 in. (inner). Side crossings: "
                + red.crossings + "    Distance: ~" + String.format(Locale.ROOT, "%.1f", red.distanceInches() / 12.0) + " ft", 100, 95);
        Graphics2D section = (Graphics2D) g.create();
        section.translate(0, 30);
        showActivePark = active;
        field(section, FIELD_LEFT[0], true);
        showActivePark = true;
        if (active) parkBox(section, FIELD_LEFT[0], 124, 60);
        if (!active) {
            parkBox(section, FIELD_LEFT[0], 4, 131);
            parkBox(section, FIELD_LEFT[0], 124, 29);
        }
        drawRoute(section, FIELD_LEFT[0], red, RED);
        drawRoute(section, FIELD_LEFT[0], blue, BLUE);
        legend(section, red, blue);
        section.dispose();
        g.dispose();
        // File names intentionally omit the trailing PARK so existing names stay stable.
        List<String> nameParts = new ArrayList<>(strategy);
        nameParts.remove("PARK");
        writePng(image, OUTPUT.resolve((active ? "" : "INACTIVE_START__") + String.join("__", nameParts) + (active ? "__" + (inner ? "INNER" : "OUTER") : "") + ".png"));
    }

    private static void renderRedNoCross(List<String> strategy, boolean inner) throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, 1700, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, 1700);
        g.setFont(TITLE);
        g.setColor(Color.BLACK);
        g.drawString("AUTO NO CROSS  |  " + (inner ? "INNER" : "OUTER") + " waypoints  |  Red and blue, active and inactive starts", 100, 55);
        g.setFont(SUBTITLE);
        g.drawString(String.join(" > ", strategy)
                + ". Preload tips the hive; then every 2 shots tip it. \"No stop\" points are passed within 2 in. (outer) / 6 in. (inner).", 100, 95);
        // Index 0 = active-side start (red audience / blue scoring), 1 = inactive-side start.
        Route[] reds = new Route[2];
        Route[] blues = new Route[2];
        for (int i = 0; i < 2; i++) {
            for (boolean red : new boolean[]{true, false}) {
                Route r = new Route(red, i == 0, inner);
                r.noCross = true;
                r.parkMatchesStart = true;
                r.steps.set(0, new Step(r.steps.get(0).point, r.steps.get(0).heading,
                        "Start: " + r.sideName(r.side) + " (no cross)", false, 0));
                r.build(strategy, true);
                if (red) reds[i] = r;
                else blues[i] = r;
            }
        }
        Color[] redColors = {RED, new Color(120, 40, 160)};
        Color[] blueColors = {BLUE, new Color(0, 140, 140)};
        Graphics2D section = (Graphics2D) g.create();
        section.translate(0, 30);
        field(section, FIELD_LEFT[0], true);
        parkBox(section, FIELD_LEFT[0], 124, 60);
        parkBox(section, FIELD_LEFT[0], 4, 131);
        parkBox(section, FIELD_LEFT[0], 124, 29);
        section.setStroke(new BasicStroke(1));
        for (int i = 0; i < 2; i++) {
            drawRoute(section, FIELD_LEFT[0], reds[i], redColors[i]);
            drawRoute(section, FIELD_LEFT[0], blues[i], blueColors[i]);
        }
        int firstY = FIELD_TOP + FIELD_SIZE + 67;
        for (int i = 0; i < 2; i++) {
            int x = i == 0 ? 100 : 1300;
            section.setFont(TITLE);
            section.setColor(redColors[i]);
            section.drawString((i == 0 ? "ACTIVE START" : "INACTIVE START") + String.format(Locale.ROOT,
                    "  (~%.1f ft)", reds[i].distanceInches() / 12.0), x, firstY);
            section.setFont(LIST);
            section.setColor(Color.DARK_GRAY);
            section.drawString(i == 0 ? "Red: audience side. Blue: scoring side." : "Red: scoring side. Blue: audience side.",
                    x, firstY + 31);
            for (int j = 0; j < reds[i].steps.size(); j++) {
                Step step = reds[i].steps.get(j);
                section.setColor(step.shoot ? ORANGE : Color.BLACK);
                section.drawString((j == 0 ? "S" : Integer.toString(j)) + ". "
                                + sharedDescription(step.description, blues[i].steps.get(j).description),
                        x, firstY + 67 + j * 31);
            }
        }
        section.dispose();
        g.dispose();
        writePng(image, OUTPUT.resolve("NO_CROSS__" + (inner ? "INNER" : "OUTER") + ".png"));
    }

    private static void addPermutations(List<List<String>> permutations, List<String> current, List<String> remaining) {
        permutations.add(new ArrayList<>(current));
        for (String item : remaining) {
            List<String> next = new ArrayList<>(remaining);
            next.remove(item);
            current.add(item);
            addPermutations(permutations, current, next);
            current.remove(current.size() - 1);
        }
    }

    private static String ppPoint(Step step) {
        return String.format(Locale.ROOT, "{\"x\":%.2f,\"y\":%.2f,\"heading\":\"constant\",\"degrees\":%.1f}",
                step.point.x, step.point.y, step.heading);
    }

    // Writes a Pedro Pathing Visualizer project (.pp) with one path per leg; legs after a pass-through
    // waypoint are chained so they run without stopping, and each shot gets a wait. With several routes they
    // play back to back, joined by a grey repositioning leg from the end of one route to the start of the next.
    private static void writeVisualizerFile(List<Route> routes, List<String> labels, Path file) throws IOException {
        StringBuilder lines = new StringBuilder();
        StringBuilder sequence = new StringBuilder();
        for (int r = 0; r < routes.size(); r++) {
            Route route = routes.get(r);
            String color = route.red ? (route.startActive ? "#c3191e" : "#ee8a8d") : (route.startActive ? "#1641c8" : "#7d9cf0");
            String prefix = routes.size() > 1 ? labels.get(r) + ": " : "";
            int first = 1;
            if (r > 0) {
                String id = "r" + r + "-move";
                appendLeg(lines, sequence, id, "Reposition to " + labels.get(r) + " start",
                        ppPoint(route.steps.get(0)), "#808080", false);
                first = 1;
            }
            for (int i = first; i < route.steps.size(); i++) {
                Step step = route.steps.get(i);
                boolean chained = route.steps.get(i - 1).passTol > 0;
                String id = "r" + r + "-line-" + i;
                String name = prefix + i + ". " + step.description.replace("\"", "'");
                appendLeg(lines, sequence, id, name, ppPoint(step), color, chained);
                if (step.shoot) {
                    sequence.append(String.format(Locale.ROOT,
                            ",{\"kind\":\"wait\",\"id\":\"r%d-shoot-%d\",\"name\":\"Shoot\",\"durationMs\":1500}", r, i));
                }
            }
        }
        String json = "{\"startPoint\":" + ppPoint(routes.get(0).steps.get(0)) + ",\"lines\":[" + lines
                + "],\"shapes\":[],\"sequence\":[" + sequence + "]}";
        Files.writeString(file, json);
    }

    private static void appendLeg(StringBuilder lines, StringBuilder sequence, String id, String name,
                                  String endPoint, String color, boolean chained) {
        if (lines.length() > 0) {
            lines.append(',');
            sequence.append(',');
        }
        lines.append(String.format(Locale.ROOT,
                "{\"id\":\"%s\",\"name\":\"%s\",\"endPoint\":%s,\"controlPoints\":[],\"color\":\"%s\"%s}",
                id, name, endPoint, color, chained ? ",\"isChain\":true" : ""));
        sequence.append(String.format(Locale.ROOT, "{\"kind\":\"path\",\"lineId\":\"%s\"%s}",
                id, chained ? ",\"isChain\":true" : ""));
    }

    private static void writeVisualizerFile(Route route, Path file) throws IOException {
        writeVisualizerFile(Arrays.asList(route), Arrays.asList(""), file);
    }

    private static void writeVisualizerFiles() throws IOException {
        Path dir = Path.of("autonomous_field_maps", "pedro_visualizer");
        if (Files.exists(dir)) {
            try (var paths = Files.walk(dir)) {
                for (Path p : (Iterable<Path>) paths.sorted(java.util.Comparator.reverseOrder())::iterator) Files.delete(p);
            }
        }
        Files.createDirectories(dir);
        List<String> all = Arrays.asList("PRELOAD", "GARDEN", "HIVE_SIDE_FLOWER", "PARK_SIDE_FLOWER", "PARK");
        List<String> partner = Arrays.asList(
                "PRELOAD", "GARDEN", "HIVE_SIDE_FLOWER", "PARTNER_PRELOAD", "PARK_SIDE_FLOWER", "PARK");
        List<String> noParkFlower = Arrays.asList("PRELOAD", "GARDEN", "HIVE_SIDE_FLOWER", "PARK");
        for (boolean red : new boolean[]{true, false}) {
            Route route = new Route(red, false, true);
            route.parkMatchesStart = true;
            route.build(Arrays.asList("PRELOAD", "HIVE_SIDE_FLOWER", "PARK"), false);
            writeVisualizerFile(route, dir.resolve(
                    "INACTIVE_START__PRELOAD__HIVE_SIDE_FLOWER__" + (red ? "RED" : "BLUE") + ".pp"));
        }
        // File names match the map PNGs; no-cross also has active/inactive start variants.
        for (boolean inner : new boolean[]{true, false}) {
            String series = inner ? "INNER" : "OUTER";
            for (boolean red : new boolean[]{true, false}) {
                String alliance = red ? "RED" : "BLUE";
                for (boolean active : new boolean[]{true, false}) {
                    Route route = new Route(red, active, inner);
                    route.noCross = true;
                    route.parkMatchesStart = true;
                    route.build(all, active);
                    writeVisualizerFile(route, dir.resolve(
                            "NO_CROSS__" + series + "__" + alliance + "__" + (active ? "ACTIVE" : "INACTIVE") + ".pp"));
                }
                String[] names = {
                    "PRELOAD__GARDEN__HIVE_SIDE_FLOWER__PARTNER_PRELOAD__PARK_SIDE_FLOWER",
                    "PRELOAD__GARDEN__HIVE_SIDE_FLOWER__PARK_SIDE_FLOWER",
                    "PRELOAD__GARDEN__HIVE_SIDE_FLOWER"};
                List<List<String>> strategies = Arrays.asList(partner, all, noParkFlower);
                for (int i = 0; i < names.length; i++) {
                    Route route = new Route(red, true, inner);
                    route.parkMatchesStart = true;
                    route.build(strategies.get(i), true);
                    writeVisualizerFile(route, dir.resolve(names[i] + "__" + series + "__" + alliance + ".pp"));
                }
            }
        }
    }
    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("visualizer")) {
            writeVisualizerFiles();
            return;
        }
        Files.createDirectories(OUTPUT);
        fieldArtwork = extractFieldArtwork();
        if (args.length > 0 && args[0].equals("red-nocross")) {
            List<String> s = Arrays.asList("PRELOAD", "GARDEN", "HIVE_SIDE_FLOWER", "PARK_SIDE_FLOWER", "PARK");
            renderRedNoCross(s, false);
            renderRedNoCross(s, true);
            return;
        }
        if (args.length > 0 && args[0].equals("red-nopark-flower")) {
            List<String> s = Arrays.asList("PRELOAD", "GARDEN", "HIVE_SIDE_FLOWER", "PARK");
            renderRedActive(s, true);
            renderRedActive(s, false);
            return;
        }
        if (args.length > 0 && args[0].equals("inactive-hive-flower")) {
            List<String> s = Arrays.asList("PRELOAD", "HIVE_SIDE_FLOWER", "PARK");
            renderRedActive(s, true, false);
            return;
        }
        if (args.length > 0 && args[0].equals("red-nopartner")) {
            List<String> s = Arrays.asList("PRELOAD", "GARDEN", "HIVE_SIDE_FLOWER", "PARK_SIDE_FLOWER", "PARK");
            renderRedActive(s, true);
            renderRedActive(s, false);
            return;
        }
        if (args.length > 0 && args[0].equals("red-partner")) {
            List<String> s = Arrays.asList("PRELOAD", "GARDEN", "HIVE_SIDE_FLOWER", "PARTNER_PRELOAD", "PARK_SIDE_FLOWER", "PARK");
            renderRedActive(s, true);
            renderRedActive(s, false);
            return;
        }
        List<List<String>> collections = new ArrayList<>();
        addPermutations(collections, new ArrayList<>(), Arrays.asList(COLLECTIONS));
        List<List<String>> strategies = new ArrayList<>();
        for (List<String> selection : collections) {
            List<String> strategy = new ArrayList<>();
            strategy.add("PRELOAD");
            strategy.addAll(selection);
            strategy.add("PARK");
            strategies.add(strategy);
        }
        if (strategies.size() != 16) throw new IllegalStateException("Expected 16 strategies");
        int count = 0;
        for (List<String> strategy : strategies) {
            for (boolean inner : new boolean[]{true, false}) {
                render(strategy, inner);
                count++;
            }
        }
        System.out.println("Generated " + count + " maps in " + OUTPUT);
    }
}
