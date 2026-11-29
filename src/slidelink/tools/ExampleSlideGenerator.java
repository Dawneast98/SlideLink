package slidelink.tools;

import slidelink.slides.SlideDeck;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;

/** Generates the five example PNG slides during the build. */
public final class ExampleSlideGenerator {
    public static void main(String[] args) throws IOException {
        File directory = new File(args.length == 0 ? "assets/example-slides" : args[0]);
        if (!directory.exists() && !directory.mkdirs()) throw new IOException("Cannot create " + directory);
        SlideDeck deck = new SlideDeck();
        for (int i = 1; i <= deck.size(); i++) ImageIO.write(deck.imageAt(i), "png", new File(directory, String.format("SlideLink-Example-%02d.png", i)));
        System.out.println("Generated " + deck.size() + " example PNG slides in " + directory.getPath());
    }
}
