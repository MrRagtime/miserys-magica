
package ca.noxid.lab.tile;

import ca.noxid.lab.mapdata.MapInfo;
import ca.noxid.lab.mapdata.MapInfo.PxeEntry;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.ImageIO;

public final class MapExporter {

    private MapExporter() {
    }

    public static BufferedImage render(
            MapInfo mapInfo,
            MapExportDialog.Options options) throws IOException {
        if (mapInfo == null) {
            throw new IllegalArgumentException("No map was supplied.");
        }
        int tileSize = mapInfo.getConfig().getTileSize();
        int width = mapInfo.getMapX() * tileSize;
        int height = mapInfo.getMapY() * tileSize;
        if (tileSize <= 0 || width <= 0 || height <= 0) {
            throw new IOException("The map has invalid dimensions...");
        }
        BufferedImage output = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = output.createGraphics();
        try {
            g.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            if (options.background) {
                BufferedImage background =
                        mapInfo.getExportBackgroundImage();
                if (background != null
                        && background.getWidth() > 0
                        && background.getHeight() > 0) {
                    for (int y = 0; y < height; y += background.getHeight()) {
                        for (int x = 0; x < width; x += background.getWidth()) {
                            g.drawImage(background, x, y, null);
                        }
                    }
                }
            }
            if (options.tiles) {
                BufferedImage tileset = mapInfo.getExportTilesetImage();
                int[][][] layers = mapInfo.getMap();
                if (tileset != null && layers != null) {
                    int tilesetWidth = mapInfo.getConfig().getTilesetWidth();
                    if (tilesetWidth <= 0) {
                        tilesetWidth = tileset.getWidth() / tileSize;
                    }
                    if (tilesetWidth > 0) {
                        for (int layer = 0; layer < layers.length; layer++) {
                            int[][] layerData = layers[layer];
                            if (layerData == null) {
                                continue;
                            }
                            for (int y = 0; y < mapInfo.getMapY(); y++) {
                                if (y >= layerData.length) {
                                    break;
                                }
                                for (int x = 0; x < mapInfo.getMapX(); x++) {
                                    if (x >= layerData[y].length) {
                                        break;
                                    }
                                    int tileNum = layerData[y][x];
                                    int srcX = (tileNum % tilesetWidth) * tileSize;
                                    int srcY = (tileNum / tilesetWidth) * tileSize;
                                    if (srcX < 0 || srcY < 0
                                            || srcX + tileSize > tileset.getWidth()
                                            || srcY + tileSize > tileset.getHeight()) {
                                        continue;
                                    }
                                    int destX = x * tileSize;
                                    int destY = y * tileSize;
                                    g.drawImage(
                                            tileset,
                                            destX, destY,
                                            destX + tileSize, destY + tileSize,
                                            srcX, srcY,
                                            srcX + tileSize, srcY + tileSize,
                                            null);
                                }
                            }
                        }
                    }
                }
            }
            if (options.entities) {
                Iterator<PxeEntry> entities = mapInfo.getPxeIterator();
                while (entities.hasNext()) {
                    PxeEntry entity = entities.next();
                    if (entity != null) {
                        entity.drawSpriteForExport(g);
                    }
                }
            }
        } finally {
            g.dispose();
        }
        return output;
    }
    public static void export(
            MapInfo mapInfo,
            File outputFile,
            MapExportDialog.Options options) throws IOException {
        BufferedImage output = render(mapInfo, options);
        if (!ImageIO.write(output, "png", outputFile)) {
            throw new IOException("No PNG writer is available..."); // I might come back and add other format support. - Dr. Ragtime
        }
    }
}
