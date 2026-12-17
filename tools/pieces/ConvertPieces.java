import com.android.ide.common.vectordrawable.Svg2Vector;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Converts the SVG piece sets of the iOS app into Android vector drawables, with the same converter
 * Android Studio uses ("New > Vector Asset"). Started by convert_pieces.sh.
 *
 * Pieces/cburnett/wK.imageset/wK.svg becomes res/drawable/piece_cburnett_wk.xml
 */
public final class ConvertPieces {
    public static void main(String[] args) throws Exception {
        Path pieces = Path.of(args[0]);
        Path drawable = Path.of(args[1]);
        List<Path> files;
        try (Stream<Path> walk = Files.walk(pieces)) {
            files = walk.filter(p -> p.toString().endsWith(".svg")).sorted().toList();
        }
        int problems = 0;
        for (Path svg : files) {
            String set = pieces.relativize(svg).getName(0).toString().toLowerCase(Locale.ROOT);
            String piece = svg.getFileName().toString().replace(".svg", "").toLowerCase(Locale.ROOT);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            String message = Svg2Vector.parseSvgToXml(svg, out);
            if (message != null && !message.isBlank()) {
                System.out.println(set + "/" + piece + ": " + message.strip());
                problems++;
            }
            // The artwork is scaled to the size of a square anyway; keep the intrinsic size small.
            String xml = out.toString(StandardCharsets.UTF_8)
                .replaceFirst("android:width=\"[^\"]+\"", "android:width=\"48dp\"")
                .replaceFirst("android:height=\"[^\"]+\"", "android:height=\"48dp\"");
            Files.writeString(drawable.resolve("piece_" + set + "_" + piece + ".xml"), xml);
        }
        System.out.println(files.size() + " pieces converted, " + problems + " with remarks");
    }
}
