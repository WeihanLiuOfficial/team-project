package interface_adapter.mars_journal;

import java.awt.image.BufferedImage;
import java.io.IOException;

/** Image loading boundary used only by the presentation layer. */
public interface PhotoImageLoader {
    BufferedImage load(String url) throws IOException, InterruptedException;
}
