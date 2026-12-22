import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ThreadLocalRandom;

public class SmashRandomizer {
    private static final Path ROSTER_FILE = Paths.get("roster.txt");
    private static final Path ASSETS_FOLDER = Paths.get("assets");

    private final JFrame frame = new JFrame("Smash Ultimate Randomizer");
    private final JPanel cardsPanel = new JPanel(new GridLayout(0, 2, 14, 14));
    private final JLabel statusLabel = new JLabel("Loading roster...");
    private final List<PlayerCard> playerCards = new ArrayList<>();
    private final Map<String, ImageIcon> imageCache = new HashMap<>();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SmashRandomizer().showWindow());
    }

    private void showWindow() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        root.setBackground(new Color(22, 26, 36));

        JLabel title = new JLabel("SMASH RANDOMIZER");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 25));

        JLabel subtitle = new JLabel("Weighted character selection");
        subtitle.setForeground(new Color(180, 190, 210));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel titlePanel = new JPanel();
        titlePanel.setOpaque(false);
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.add(title);
        titlePanel.add(subtitle);

        JButton rollAllButton = new JButton("ROLL ALL");
        styleButton(rollAllButton);
        rollAllButton.addActionListener(event -> rollAllPlayers());

        JButton reloadButton = new JButton("RELOAD ROSTER");
        styleButton(reloadButton);
        reloadButton.addActionListener(event -> reloadRoster());

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonsPanel.setOpaque(false);
        buttonsPanel.add(reloadButton);
        buttonsPanel.add(rollAllButton);

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.add(titlePanel, BorderLayout.WEST);
        header.add(buttonsPanel, BorderLayout.EAST);

        cardsPanel.setBackground(new Color(22, 26, 36));

        JScrollPane scrollPane = new JScrollPane(cardsPanel);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(new Color(22, 26, 36));
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        statusLabel.setForeground(new Color(180, 190, 210));

        root.add(header, BorderLayout.NORTH);
        root.add(scrollPane, BorderLayout.CENTER);
        root.add(statusLabel, BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1050, 780);
        frame.setMinimumSize(new Dimension(780, 560));
        frame.setLocationRelativeTo(null);

        reloadRoster();
        frame.setVisible(true);
    }

    private void reloadRoster() {
        for (PlayerCard card : playerCards) {
            card.stopAnimation();
        }

        cardsPanel.removeAll();
        playerCards.clear();
        imageCache.clear();

        try {
            Map<String, List<CharacterEntry>> roster = readRoster(ROSTER_FILE);
            // Preload all character images before anyone starts rolling.
            for (List<CharacterEntry> entries : roster.values()) {
                for (CharacterEntry entry : entries) {
                    getCharacterImage(entry.imageFile);
                }
            }
            int totalCharacters = 0;

            for (Map.Entry<String, List<CharacterEntry>> player : roster.entrySet()) {
                PlayerCard card = new PlayerCard(player.getKey(), player.getValue());
                playerCards.add(card);
                cardsPanel.add(card);
                totalCharacters += player.getValue().size();
            }

            statusLabel.setText("Loaded " + roster.size() + " players and "
                    + totalCharacters + " character entries.");
        } catch (IOException | IllegalArgumentException exception) {
            statusLabel.setText("Could not load roster.txt");
            JOptionPane.showMessageDialog(
                    frame,
                    exception.getMessage(),
                    "Roster loading error",
                    JOptionPane.ERROR_MESSAGE
            );
        }

        cardsPanel.revalidate();
        cardsPanel.repaint();
    }

    private Map<String, List<CharacterEntry>> readRoster(Path file) throws IOException {
        if (!Files.exists(file)) {
            throw new IOException("Couldn't find roster.txt. Put it in the main SmashRandomizer folder.");
        }

        Map<String, List<CharacterEntry>> players = new LinkedHashMap<>();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();

            // Ignore blank lines and lines beginning with #.
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            String[] parts = line.split("\\|", -1);
            if (parts.length != 5) {
                throw new IOException("Line " + (i + 1)
                        + " must have 5 fields separated by | characters.");
            }

            String player = parts[0].trim();
            String character = parts[1].trim();
            String imageFile = parts[2].trim();
            String weightText = parts[3].trim();
            String nickname = parts[4].trim();

            if (player.isEmpty() || character.isEmpty() || imageFile.isEmpty()
                    || weightText.isEmpty() || nickname.isEmpty()) {
                throw new IOException("Line " + (i + 1) + " has an empty field.");
            }

            int weight;
            try {
                weight = Integer.parseInt(weightText);
            } catch (NumberFormatException exception) {
                throw new IOException("The weight on line " + (i + 1) + " must be a whole number.");
            }

            if (weight <= 0) {
                throw new IOException("The weight on line " + (i + 1) + " must be greater than zero.");
            }

            CharacterEntry entry = new CharacterEntry(player, character, imageFile, weight, nickname);
            players.computeIfAbsent(player, name -> new ArrayList<>()).add(entry);
        }

        if (players.isEmpty()) {
            throw new IOException("roster.txt doesn't contain any character entries yet.");
        }

        return players;
    }

    private void rollAllPlayers() {
        for (PlayerCard card : playerCards) {
            card.roll();
        }
    }

    private CharacterEntry chooseWeightedCharacter(List<CharacterEntry> entries) {
        long totalWeight = 0;
        for (CharacterEntry entry : entries) {
            totalWeight += entry.weight;
        }

        long randomNumber = ThreadLocalRandom.current().nextLong(totalWeight);
        for (CharacterEntry entry : entries) {
            randomNumber -= entry.weight;
            if (randomNumber < 0) {
                return entry;
            }
        }

        // This line is only a fallback; normally the loop returns a character.
        return entries.get(entries.size() - 1);
    }
  
    private ImageIcon getCharacterImage(String fileName) {
        if (imageCache.containsKey(fileName)) {
            return imageCache.get(fileName);
        }

        ImageIcon icon = null;
        Path imagePath = ASSETS_FOLDER.resolve(fileName);

        try {
            if (Files.isRegularFile(imagePath)) {
                BufferedImage original = ImageIO.read(imagePath.toFile());

                if (original != null) {
                    // Store the original image without resizing.
                    icon = new ImageIcon(original);
                }
            }
        } catch (IOException exception) {
            // Display a missing-image message if loading fails.
        }

        imageCache.put(fileName, icon);
        return icon;
    }

    private void styleButton(JButton button) {
        button.setFocusPainted(false);
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(190, 55, 65));
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setBorder(new EmptyBorder(10, 14, 10, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private class PlayerCard extends JPanel {
        private final List<CharacterEntry> characters;
        private final JLabel imageLabel = new JLabel("Press ROLL to choose", SwingConstants.CENTER);
        private final JLabel characterNameLabel = new JLabel("No character selected", SwingConstants.CENTER);
        private final JLabel nicknameLabel = new JLabel(" ", SwingConstants.CENTER);
        private final JButton rollButton = new JButton("REROLL");
        private Timer animationTimer;
        private CharacterEntry currentEntry;

        private PlayerCard(String playerName, List<CharacterEntry> characters) {
            this.characters = characters;
            setLayout(new BorderLayout(8, 8));
            setBackground(new Color(39, 46, 61));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(65, 76, 98)),
                    new EmptyBorder(12, 12, 12, 12)
            ));

            JLabel playerLabel = new JLabel(playerName.toUpperCase());
            playerLabel.setForeground(new Color(225, 231, 242));
            playerLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

            imageLabel.setPreferredSize(new Dimension(400, 300));

            imageLabel.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentResized(java.awt.event.ComponentEvent event) {
                    if (currentEntry != null) {
                        displayCharacter(currentEntry);
                    }
                }
            });

            imageLabel.setOpaque(true);
            imageLabel.setBackground(new Color(29, 35, 47));
            imageLabel.setForeground(new Color(180, 190, 210));
            imageLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));

            characterNameLabel.setForeground(Color.WHITE);
            characterNameLabel.setFont(new Font("SansSerif", Font.BOLD, 21));
            nicknameLabel.setForeground(new Color(185, 197, 216));
            nicknameLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));

            JPanel detailsPanel = new JPanel(new GridLayout(2, 1, 2, 2));
            detailsPanel.setOpaque(false);
            detailsPanel.add(characterNameLabel);
            detailsPanel.add(nicknameLabel);

            JPanel bottomPanel = new JPanel(new BorderLayout(8, 8));
            bottomPanel.setOpaque(false);
            bottomPanel.add(detailsPanel, BorderLayout.CENTER);
            styleButton(rollButton);
            rollButton.addActionListener(event -> roll());
            bottomPanel.add(rollButton, BorderLayout.SOUTH);

            add(playerLabel, BorderLayout.NORTH);
            add(imageLabel, BorderLayout.CENTER);
            add(bottomPanel, BorderLayout.SOUTH);
        }

        private void roll() {
            if (characters.isEmpty()) {
                return;
            }

            if (animationTimer != null && animationTimer.isRunning()) {
                animationTimer.stop();
            }

            // Decide the winner first. The animation is only visual.
            CharacterEntry winner = chooseWeightedCharacter(characters);
            int numberOfFrames = 20 + ThreadLocalRandom.current().nextInt(10);
            final int[] framesShown = {0};

            rollButton.setEnabled(false);
            animationTimer = new Timer(40, event -> {
                if (framesShown[0] < numberOfFrames) {
                    CharacterEntry preview = characters.get(
                            ThreadLocalRandom.current().nextInt(characters.size())
                    );
                    displayCharacter(preview);
                    framesShown[0]++;
                } else {
                    animationTimer.stop();
                    displayCharacter(winner);
                    rollButton.setEnabled(true);
                }
            });
            animationTimer.start();
        }

        private void displayCharacter(CharacterEntry entry) {
            currentEntry = entry;

            ImageIcon originalIcon = getCharacterImage(entry.imageFile);

            if (originalIcon == null) {
                imageLabel.setIcon(null);
                imageLabel.setText("<html><center>Image not found:<br>"
                        + entry.imageFile
                        + "<br>Put it in the assets folder.</center></html>");
            } else {
                imageLabel.setText("");

                // Get the available space inside the image label.
                int availableWidth = imageLabel.getWidth();
                int availableHeight = imageLabel.getHeight();

                // Only resize once the component has a valid size.
                if (availableWidth > 0 && availableHeight > 0) {

                    Image original = originalIcon.getImage();

                    int originalWidth = original.getWidth(null);
                    int originalHeight = original.getHeight(null);

                    // Find the scale that fits without stretching.
                    double scale = Math.min(
                            (double) availableWidth / originalWidth,
                            (double) availableHeight / originalHeight
                    );

                    int newWidth = (int) (originalWidth * scale);
                    int newHeight = (int) (originalHeight * scale);

                    Image scaled = original.getScaledInstance(
                            newWidth,
                            newHeight,
                            Image.SCALE_SMOOTH
                    );

                    imageLabel.setIcon(new ImageIcon(scaled));
                }
            }

            characterNameLabel.setText(entry.characterName);
            nicknameLabel.setText("\"" + entry.nickname + "\"");
        }

        private void stopAnimation() {
            if (animationTimer != null && animationTimer.isRunning()) {
                animationTimer.stop();
            }
        }
    }

    private static class CharacterEntry {
        private final String playerName;
        private final String characterName;
        private final String imageFile;
        private final int weight;
        private final String nickname;

        private CharacterEntry(String playerName, String characterName,
                               String imageFile, int weight, String nickname) {
            this.playerName = playerName;
            this.characterName = characterName;
            this.imageFile = imageFile;
            this.weight = weight;
            this.nickname = nickname;
        }
    }
}
