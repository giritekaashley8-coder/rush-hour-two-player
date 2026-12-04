package hu.rushhour.io;

import hu.rushhour.model.Board;
import hu.rushhour.model.Orientation;
import hu.rushhour.model.Vehicle;
import hu.rushhour.model.VehicleType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Factory creating default Rush Hour boards or parsing level definitions from
 * {@code .txt}, {@code .json}, or {@code .xml} files.
 */
public class BoardFactory {

    /**
     * Creates a hardcoded default 6x12 two-player Rush Hour board configuration.
     *
     * @return default board instance
     */
    public Board createDefaultBoard() {
        Board board = new Board(6, 12, 1, 11, 4, 0);
        board.addVehicle(new Vehicle("HA", VehicleType.HERO_A, Orientation.HORIZONTAL, 2, 1, 2));
        board.addVehicle(new Vehicle("HB", VehicleType.HERO_B, Orientation.HORIZONTAL, 2, 4, 8));
        board.addVehicle(new Vehicle("V1", VehicleType.OBSTACLE, Orientation.VERTICAL, 3, 0, 5));
        board.addVehicle(new Vehicle("H1", VehicleType.OBSTACLE, Orientation.HORIZONTAL, 2, 3, 1));
        board.addVehicle(new Vehicle("V2", VehicleType.OBSTACLE, Orientation.VERTICAL, 2, 2, 7));
        return board;
    }

    /**
     * Loads a board from a level file ({@code .txt}, {@code .json}, or {@code .xml}),
     * falling back to the default board if no valid file exists.
     *
     * @param path path to the external level file
     * @return loaded or default board
     * @throws IOException if reading the file fails
     */
    public Board loadFromFile(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            return createDefaultBoard();
        }
        String name = path.getFileName().toString().toLowerCase();
        String content = Files.readString(path);
        if (name.endsWith(".txt")) {
            return parseTxt(content);
        }
        if (name.endsWith(".json")) {
            return parseJson(content);
        }
        if (name.endsWith(".xml")) {
            return parseXml(content);
        }
        throw new IllegalArgumentException("Unsupported level format: " + name);
    }

    /**
     * Parses a plain-text level layout (header line with rows, cols, exitRowA, exitColA, exitRowB, exitColB,
     * followed by vehicle lines: id type orientation length row col).
     *
     * @param content text file content
     * @return constructed board
     */
    private Board parseTxt(String content) {
        List<String> lines = content.lines()
                .map(String::trim)
                .filter(l -> !l.isEmpty() && !l.startsWith("#"))
                .toList();
        if (lines.isEmpty()) {
            return createDefaultBoard();
        }
        String[] header = lines.get(0).split("\\s+");
        int rows = Integer.parseInt(header[0]);
        int cols = Integer.parseInt(header[1]);
        int exitRowA = Integer.parseInt(header[2]);
        int exitColA = Integer.parseInt(header[3]);
        int exitRowB = Integer.parseInt(header[4]);
        int exitColB = Integer.parseInt(header[5]);

        Board board = new Board(rows, cols, exitRowA, exitColA, exitRowB, exitColB);
        for (int i = 1; i < lines.size(); i++) {
            String[] parts = lines.get(i).split("\\s+");
            String id = parts[0];
            VehicleType type = VehicleType.valueOf(parts[1]);
            Orientation orientation = Orientation.valueOf(parts[2]);
            int length = Integer.parseInt(parts[3]);
            int r = Integer.parseInt(parts[4]);
            int c = Integer.parseInt(parts[5]);
            board.addVehicle(new Vehicle(id, type, orientation, length, r, c));
        }
        return board;
    }

    /**
     * Parses a JSON level definition containing board dimensions, exits, and vehicle objects.
     *
     * @param json JSON text content
     * @return constructed board
     */
    private Board parseJson(String json) {
        int rows = extractInt(json, "\"rows\"\\s*:\\s*(\\d+)", 6);
        int cols = extractInt(json, "\"cols\"\\s*:\\s*(\\d+)", 12);
        int exitRowA = extractInt(json, "\"exitRowA\"\\s*:\\s*(\\d+)", 1);
        int exitColA = extractInt(json, "\"exitColA\"\\s*:\\s*(\\d+)", 11);
        int exitRowB = extractInt(json, "\"exitRowB\"\\s*:\\s*(\\d+)", 4);
        int exitColB = extractInt(json, "\"exitColB\"\\s*:\\s*(\\d+)", 0);

        Board board = new Board(rows, cols, exitRowA, exitColA, exitRowB, exitColB);
        Pattern itemPattern = Pattern.compile(
                "\\{\\s*\"id\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"type\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"orientation\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"length\"\\s*:\\s*(\\d+)\\s*,\\s*\"row\"\\s*:\\s*(\\d+)\\s*,\\s*\"col\"\\s*:\\s*(\\d+)\\s*\\}"
        );
        Matcher m = itemPattern.matcher(json);
        while (m.find()) {
            board.addVehicle(new Vehicle(
                    m.group(1),
                    VehicleType.valueOf(m.group(2)),
                    Orientation.valueOf(m.group(3)),
                    Integer.parseInt(m.group(4)),
                    Integer.parseInt(m.group(5)),
                    Integer.parseInt(m.group(6))
            ));
        }
        return board;
    }

    /**
     * Parses an XML level definition containing board dimensions, exits, and {@code <vehicle>} tags.
     *
     * @param xml XML text content
     * @return constructed board
     */
    private Board parseXml(String xml) {
        int rows = extractInt(xml, "<rows>(\\d+)</rows>", 6);
        int cols = extractInt(xml, "<cols>(\\d+)</cols>", 12);
        int exitRowA = extractInt(xml, "<exitRowA>(\\d+)</exitRowA>", 1);
        int exitColA = extractInt(xml, "<exitColA>(\\d+)</exitColA>", 11);
        int exitRowB = extractInt(xml, "<exitRowB>(\\d+)</exitRowB>", 4);
        int exitColB = extractInt(xml, "<exitColB>(\\d+)</exitColB>", 0);

        Board board = new Board(rows, cols, exitRowA, exitColA, exitRowB, exitColB);
        Pattern vPattern = Pattern.compile(
                "<vehicle\\s+id=\"([^\"]+)\"\\s+type=\"([^\"]+)\"\\s+orientation=\"([^\"]+)\"\\s+length=\"(\\d+)\"\\s+row=\"(\\d+)\"\\s+col=\"(\\d+)\"\\s*/>"
        );
        Matcher m = vPattern.matcher(xml);
        while (m.find()) {
            board.addVehicle(new Vehicle(
                    m.group(1),
                    VehicleType.valueOf(m.group(2)),
                    Orientation.valueOf(m.group(3)),
                    Integer.parseInt(m.group(4)),
                    Integer.parseInt(m.group(5)),
                    Integer.parseInt(m.group(6))
            ));
        }
        return board;
    }

    /**
     * Extracts an integer match from text using a regular expression, returning a fallback if absent.
     *
     * @param source   input text
     * @param regex    pattern containing one capturing group for the integer
     * @param fallback default integer when no match is found
     * @return matched integer or fallback
     */
    private int extractInt(String source, String regex, int fallback) {
        Matcher m = Pattern.compile(regex).matcher(source);
        return m.find() ? Integer.parseInt(m.group(1)) : fallback;
    }
}