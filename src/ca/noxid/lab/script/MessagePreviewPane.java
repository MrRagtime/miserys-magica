package ca.noxid.lab.script;

import ca.noxid.lab.ThemeDialog;
import ca.noxid.lab.gameinfo.GameInfo;

import javax.imageio.ImageIO;

import javax.swing.*;

import java.awt.*;
import java.awt.image.BufferedImage;

import java.io.File;
import java.io.IOException;

import java.nio.file.*;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.List;



public class MessagePreviewPane extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int FACE_SIZE = 48;
    private static final int FACE_COLUMNS = 6;
    private BufferedImage faceSheet;
    private BufferedImage textBoxSheet;
    private GameInfo.MOD_TYPE gameType;
    private int faceSourceSize = 48;
    private int faceDisplaySize = 48;
    private String scriptText = "";
    private int caretPosition = 0;
    private File dataDirectory;
    private WatchService watchService;
    private Thread watcherThread;
    private int faceIndex = -1;
    private String previewText = "";

    private static final Map<String, Integer> TSC_ARGUMENT_COUNTS =
            createTscArgumentCounts();

    private static final Pattern TSC_COMMAND_START =
            Pattern.compile("<([A-Z0-9+\\-]{3})");

    private static final Set<String> PAGE_BOUNDARY_COMMANDS =
            Set.of("NOD", "CLR", "CLO", "END", "ESC", "YNJ");

    private BufferedImage getTextBoxFrame() {
        if (textBoxSheet == null) {
            return null;
        }
        int scale = textBoxSheet.getWidth() >= 488 ? 2 : 1;
        int x = 0;
        int y = 0;
        int width = 244 * scale;
        int height = 24 * scale;
        if (textBoxSheet.getWidth() < x + width || textBoxSheet.getHeight() < y + height) {
            return null;
        }
        BufferedImage frame = textBoxSheet.getSubimage(
                x, y, width, height
        );
        return removeBlackBackground(frame);
    }

    private static Map<String, Integer> createTscArgumentCounts() {
        Map<String, Integer> commands = new HashMap<>();
        addTscCommands(commands, 0, // If I get these wrong find me - Dr. Ragtime
                "0CE 0CS 0SA 0SC MIM AE+ ARJ CAT CIL CLO CLR CPS CRE CSS DIJ END ESC FLA FMU "
                        + "FR2 FRE HM2 HMC INI KEY LDP MLP MM0 MNA MS2 MS3 MSG "
                        + "NOD POP PRI RFW RMU RSP SAT SLP SMC SPS STC SVP TUR "
                        + "WAS ZAM");
        addTscCommands(commands, 1,
                "2MV 2PJ ACH AM- BOA BSL CMU DNA DNP EQ+ EQ- EVE FAC "
                        + "FAI FAO FL+ FL- FOM GIT IT+ IT- LI+ ML+ MP+ MPJ MYB "
                        + "MYC MYD NUM PSH QUA SIL SK+ SK- SOU SSS UNI WAI XX1 "
                        + "XX2 YNJ");
        addTscCommands(commands, 2,
                "AM+ AMJ ECJ FF- FLJ FOB FON I+N ITJ MOV NCJ PS+ SKJ "
                        + "SMP UNJ");
        addTscCommands(commands, 3,
                "ANP CMP CNP INJ INP TAM");
        addTscCommands(commands, 4,
                "CML MNP SNP TRA");
        return Map.copyOf(commands);
        // I should prob come back and make this all one big thing if i can -rag
    }

    private static void addTscCommands(
            Map<String, Integer> commands,
            int argumentCount,
            String names) {
        for (String name : names.split("\\s+")) {
            commands.put(name, argumentCount);
        }
    }

    private static int findTscCommandEnd(String text, int start) {
        if (start < 0 || start + 4 > text.length()
                || text.charAt(start) != '<') {
            return -1;
        }
        String command = text.substring(start + 1, start + 4);
        Integer argumentCount = TSC_ARGUMENT_COUNTS.get(command);
        if (argumentCount == null) {
            return -1;
        }
        int position = start + 4;
        for (int i = 0; i < argumentCount; i++) {
            if (i > 0) {
                if (position >= text.length()
                        || text.charAt(position) != ':') {
                    return -1;
                }
                position++;
            }
            int argumentStart = position;
            while (position < text.length()
                    && Character.isDigit(text.charAt(position))) {
                position++;
            }
            if (position == argumentStart) {
                return -1;
            }
        }
        return position;
    }

    private static String stripTscCommands(String text) {
        StringBuilder result = new StringBuilder(text.length());
        int position = 0;
        while (position < text.length()) {
            if (text.charAt(position) == '<') {
                int commandEnd = findTscCommandEnd(text, position);
                if (commandEnd > position) {
                    position = commandEnd;
                    continue;
                }
            }
            result.append(text.charAt(position));
            position++;
        }
        return result.toString();
    }

    public MessagePreviewPane() {
        setPreferredSize(new Dimension(550, 150));
        setMinimumSize(new Dimension(300, 125));
        setBackground(new Color(25, 30, 55));
        setOpaque(true);
    }

    public void setDataDirectory(File dataDir, GameInfo.MOD_TYPE type) {
        closeAssetWatcher();
        dataDirectory = dataDir;
        gameType = type;
        faceSheet = null;
        textBoxSheet = null;
        if (dataDirectory == null) {
            repaint();
            return;
        }
        reloadAssets();
        startAssetWatcher();
    }

    private void reloadAssets() {
        if (dataDirectory == null)
            return;
        faceSheet = loadFaceSheet();
        textBoxSheet = loadImage("TextBox");
        if (textBoxSheet != null) {
            //System.out.println(
                    //"[MessagePreview] TextBox dimensions: "
                            //+ textBoxSheet.getWidth() + "x"
                            //+ textBoxSheet.getHeight()    we don't need this anymore. -rag
            //);
        } else {
            System.err.println(
                    "[MessagePreview] TextBox texture not found!"
            );
        }
        faceDisplaySize =
                gameType == GameInfo.MOD_TYPE.MOD_CS_PLUS_2026
                        ? 96 : 48;
        repaint();
    }

    private BufferedImage loadImage(String textureName) {
        if (dataDirectory == null)
            return null;
        if (gameType == GameInfo.MOD_TYPE.MOD_CS_PLUS_2026) {
            BufferedImage scaled = findTexture(textureName + ".0");
            if (scaled == null)
                scaled = findTexture(textureName + ".1"); // CS+26 whatever you call these .1/.0 support. -rag
            if (scaled != null) {
                if (textureName.equalsIgnoreCase("Face"))
                    faceSourceSize = 96;
                return scaled;
            }
        }
        else if (gameType == GameInfo.MOD_TYPE.MOD_CS_PLUS_2011) {  // CS+2011/2012 & encore support
            File nicalisFile = new File(dataDirectory, "Nicalis.bmp");
            File csdhorencoreFile = new File(dataDirectory, "texture_sizes.json");
            if (nicalisFile.exists()) {
                faceSourceSize = 96;
            } else if (csdhorencoreFile.exists()) {
                faceSourceSize = 96;
            }
        }
        if (textureName.equalsIgnoreCase("Face"))   // Freeware
            faceSourceSize = 48;
        return findTexture(textureName);
    }

    private BufferedImage findTexture(String baseName) {
        if (dataDirectory == null)
            return null;
        File[] files = dataDirectory.listFiles();
        if (files == null)
            return null;
        for (File file : files) {
            if (!file.isFile())
                continue;
            String filename = file.getName();
            int dot = filename.lastIndexOf('.');
            if (dot <= 0)
                continue;
            String actualName = filename.substring(0, dot);
            if (!actualName.equalsIgnoreCase(baseName))
                continue;
            try {
                BufferedImage image = ImageIO.read(file);

                if (image != null) {
                    return image;
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    private void startAssetWatcher() {
        if (dataDirectory == null || !dataDirectory.isDirectory())
            return;
        try {
            watchService = FileSystems.getDefault().newWatchService();
            dataDirectory.toPath().register(
                    watchService,
                    StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_MODIFY,
                    StandardWatchEventKinds.ENTRY_DELETE
            );
            watcherThread = new Thread(() -> {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        WatchKey key = watchService.take();
                        boolean reload = false;
                        for (WatchEvent<?> event : key.pollEvents()) {
                            Object context = event.context();
                            if (context instanceof Path) {
                                String filename =
                                        ((Path) context).getFileName().toString();
                                String lower = filename.toLowerCase();
                                if (lower.matches("^(face|textbox)(\\.[01])?\\.[^.]+$")) {      // I think this is old code where I originally planned for the textbox to be pulled from the mod? -rag
                                    reload = true;
                                }
                            }
                        }
                        if (reload) {
                            SwingUtilities.invokeLater(this::reloadAssets);
                        }
                        if (!key.reset())
                            break;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    } catch (ClosedWatchServiceException e) {
                        break;
                    }
                }
            }, "MessagePreview-AssetWatcher");
            watcherThread.setDaemon(true);
            watcherThread.start();
        } catch (IOException e) {
            System.err.println(
                    "Unable to watch game assets: " + e.getMessage()
            );
        }
    }

    private void closeAssetWatcher() {
        if (watchService != null) {
            try {
                watchService.close();
            } catch (IOException ignored) {
            }
            watchService = null;
        }
        if (watcherThread != null) {
            watcherThread.interrupt();
            watcherThread = null;
        }
    }

    public void setScript(String script, int caretPosition) {
        scriptText = script != null ? script : "";
        this.caretPosition = Math.max(
                0,
                Math.min(caretPosition, scriptText.length())
        );
        updatePreview();
    }
    private int currentEventStart = 0;
    private int getEventStart() {
        return currentEventStart;
    }

    private String getCurrentEvent() {
        Pattern eventPattern =
                Pattern.compile("(?m)^\\s*#(\\d{4})\\b");
        Matcher matcher = eventPattern.matcher(scriptText);
        int eventStart = -1;
        int eventEnd = scriptText.length();
        while (matcher.find()) {
            if (matcher.start() <= caretPosition) {
                eventStart = matcher.start();
            } else {
                eventEnd = matcher.start();
                break;
            }
        }
        if (eventStart == -1) {
            currentEventStart = 0;
            return scriptText;
        }
        currentEventStart = eventStart;
        return scriptText.substring(eventStart, eventEnd);
    }

    private void updatePreview() {
        String event = getCurrentEvent();
        if (event == null || event.isEmpty()) {
            faceIndex = -1;
            previewText = "";
            repaint();
            return;
        }
        faceIndex = -1;
        previewText = "";
        int eventCaret = caretPosition - getEventStart();
        eventCaret = Math.max(0, Math.min(eventCaret, event.length()));
        Matcher messageMatcher =
                Pattern.compile("<(?:MSG|MS2|MS3)").matcher(event);
        int messageStart = -1;
        while (messageMatcher.find()) {
            if (messageMatcher.end() <= eventCaret) {
                messageStart = messageMatcher.end();
            } else {
                break;
            }
        }
        if (messageStart == -1) {
            repaint();
            return;
        }
        String message = event.substring(messageStart);
        int relativeCaret = eventCaret - messageStart;
        //System.out.println("\n========== PREVIEW TRACE ==========");  not needed anymore
        //System.out.println("Event caret: " + eventCaret);
        //System.out.println("Message start: " + messageStart);
        //System.out.println("Relative caret: " + relativeCaret);
        //System.out.println("Message: [" + message.substring(
                //0, Math.min(80, message.length())
        //) + "]");
        Matcher pageMatcher = TSC_COMMAND_START.matcher(message);
        int pageStart = 0;
        int pageEnd = message.length();
        while (pageMatcher.find()) {
            String command = pageMatcher.group(1);
            int commandEnd = findTscCommandEnd(
                    message,
                    pageMatcher.start()
            );
            if (commandEnd == -1) {
                continue;
            }
            if (command.equals("MSG")
                    || command.equals("MS2")
                    || command.equals("MS3")) {

                if (pageMatcher.start() >= relativeCaret) {
                    pageEnd = pageMatcher.start();
                    break;
                }
                continue;
            }
            if (!PAGE_BOUNDARY_COMMANDS.contains(command)) {
                continue;
            }
            if (commandEnd <= relativeCaret) {
                pageStart = commandEnd;
            } else {
                pageEnd = pageMatcher.start();
                break;
            }
        }
        if (pageEnd < pageStart) {
            pageEnd = pageStart;
        }
        String page = message.substring(pageStart, pageEnd);
        //System.out.println("Page start: " + pageStart);
        //System.out.println("Page end: " + pageEnd);
        //System.out.println("Page: [" + message.substring(pageStart, pageEnd) + "]");
        //System.out.println("==================================");
        Matcher faceMatcher =
                Pattern.compile("<FAC(\\d{4})")
                        .matcher(message.substring(0, pageStart));
        while (faceMatcher.find()) {
            String facValue = faceMatcher.group(1);
            faceIndex = Integer.parseInt(facValue.substring(2));
        }
        faceMatcher =
                Pattern.compile("<FAC(\\d{4})").matcher(page);
        while (faceMatcher.find()) {
            String facValue = faceMatcher.group(1);
            faceIndex = Integer.parseInt(facValue.substring(2));
        }
        page = stripTscCommands(page);
        previewText = page;
        repaint();
    }

    // I'm getting sick of this... - Dr. Ragtime

    private static final String TSC_COMMAND =
            "<[A-Z]{2,3}[A-Z+\\-]?\\d*(?::\\d+)*";  // please dont touch unless you know what youre doing -rag

    private BufferedImage loadFaceSheet() {
        faceSourceSize = 48;
        if (gameType == GameInfo.MOD_TYPE.MOD_CS_PLUS_2026) {
            BufferedImage image = findTexture("Face.1");
            if (image == null)
                image = findTexture("Face.0");
            if (image != null) {
                faceSourceSize = 96;
                return image;
            }
            System.err.println(
                    "[MessagePreview] CS+2026 Face.1 or Face.0 not found!"
            );
        }
        BufferedImage image = findTexture("Face");
        if (image != null) {
        }
        return image;
    }

    private BufferedImage getFace(int index) {
        if (faceSheet == null || index < 0)
            return null;
        int columns = faceSheet.getWidth() / faceSourceSize;
        int rows = faceSheet.getHeight() / faceSourceSize;
        if (columns <= 0 || index >= columns * rows) {
            System.err.println(
                    "[MessagePreview] Invalid face index: " + index
                            + " | Grid: " + columns + "x" + rows
                            + " | Cell size: " + faceSourceSize
            );
            return null;
        }
        int x = (index % columns) * faceSourceSize;
        int y = (index / columns) * faceSourceSize;

        return faceSheet.getSubimage(
                x, y,
                faceSourceSize,
                faceSourceSize
        );
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
            );
            int width = getWidth();
            int height = getHeight();
            // Dialogue Box
            int boxX = 8;
            int boxY = 8;
            int boxWidth = width - 16;
            int boxHeight = Math.min(138, height - 16);
            // Theme Color Settings
            g.setColor(ThemeDialog.getCurrentMsgPreviewBackground());
            g.fillRect(0, 0, width, height);
            g.setColor(ThemeDialog.getCurrentMsgPreviewCol());
            g.fillRect(boxX, boxY, boxWidth, boxHeight);
            g.setColor(ThemeDialog.getCurrentMsgPreviewBorder());
            g.setStroke(new BasicStroke(3));
            g.drawRect(boxX, boxY, boxWidth, boxHeight);
            // Character Portrait       (ohhhh I just realized theres no support for the bigger face images hack......... pls i dont wanna code this anymore)
            BufferedImage face = getFace(faceIndex);
            boolean hasFace = face != null;
            int maxCharacters = hasFace ? 28 : 35;
            int textX = 25;
            if (hasFace) {
                int faceSize = 96;
                g.drawImage(
                        face,
                        20,
                        20,
                        faceSize,
                        faceSize,
                        null
                );
                textX = 135;
            }
            // Dialogue Text
            g.setColor(Color.WHITE);
            g.setFont(new Font("Courier New", Font.PLAIN, 18));     // I forgot... does CS+26 use the same font as Freeware? -rag
            FontMetrics metrics = g.getFontMetrics();
            drawWrappedText(
                    g,
                    previewText,
                    textX,
                    42,
                    width - textX - 25,
                    maxCharacters,
                    metrics.getHeight()
            );

        } finally {
            g.dispose();
        }
    }

    private BufferedImage removeBlackBackground(BufferedImage source) {
        if (source == null) {
            return null;
        }
        BufferedImage result = new BufferedImage(
                source.getWidth(),
                source.getHeight(),
                BufferedImage.TYPE_INT_ARGB
        );
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int pixel = source.getRGB(x, y);
                int rgb = pixel & 0x00FFFFFF;
                if (rgb == 0x000000) {
                    result.setRGB(x, y, 0x00000000);
                } else {
                    result.setRGB(x, y, pixel | 0xFF000000);
                }
            }
        }
        return result;
    }

    private List<String> wrapMessageText(String text, int maxCharacters) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return lines;
        }
        String[] paragraphs = text.split("\\R", -1);
        for (String paragraph : paragraphs) {
            String remaining = paragraph;
            if (remaining.isEmpty()) {
                lines.add("");
                continue;
            }
            while (remaining.length() > maxCharacters) {
                int breakAt = remaining.lastIndexOf(
                        ' ',
                        maxCharacters
                );
                if (breakAt <= 0) {
                    breakAt = maxCharacters;
                }
                lines.add(remaining.substring(0, breakAt).stripTrailing());

                remaining = remaining.substring(breakAt).stripLeading();
            }
            lines.add(remaining);
        }
        return lines;
    }

    private void drawWrappedText(
            Graphics2D g,
            String text,
            int x,
            int y,
            int maxWidth,
            int maxCharacters,
            int lineHeight) {
        if (text == null || text.isEmpty())
            return;
        FontMetrics metrics = g.getFontMetrics();
        int currentY = y;
        for (String paragraph : text.split("\\R")) {
            StringBuilder line = new StringBuilder();

            for (String word : paragraph.split("\\s+")) {
                String candidate = line.length() == 0
                        ? word
                        : line + " " + word;
                if ((candidate.length() > maxCharacters
                        || metrics.stringWidth(candidate) > maxWidth)
                        && line.length() > 0) {
                    g.drawString(line.toString(), x, currentY);
                    currentY += lineHeight;

                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(candidate);
                }
            }
            if (line.length() > 0) {
                g.drawString(line.toString(), x, currentY);
                currentY += lineHeight;
            }
        }
    }
}
