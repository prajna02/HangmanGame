import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import javax.sound.sampled.*;
import javax.swing.*;
import javax.swing.border.Border;

public class HangmanGame extends JFrame {
    private static final String[] WORDS = {
        "algorithm", "binary", "table", "debug", "encryption",
        "function", "loop", "needle", "rain", "boolean",
        "elephant", "giraffe", "piano", "ocean", "sunshine",
        "keyboard", "sponge", "bicycle", "rainbow", "waterfall",
        "adventure", "birthday", "chocolate", "dolphin", "promise"
    };
    
    private static final String[] HINTS = {
        "Step-by-step procedure", "Base-2 number system", "It has four legs but can't walk", "Fixing errors",
        "Securing data", "Reusable code block", "Repeating structure", "It has one eye but can't see",
        "It comes down but never goes up", "True/False value",
        "Large land mammal with trunk", "Tall African animal with long neck", "It has many keys but can't open locks",
        "Vast body of salt water", "Light and warmth from the sun",
        "Input device for computers", "Full of holes but still holds water", "Two-wheeled vehicle",
        "Multicolored arc in the sky", "Steep descent of water from height",
        "Exciting experience", "Annual celebration", "Sweet brown treat", "Intelligent marine mammal",
        "Can we break without touching it"
    };
    
    // Modern Color Palette
    private static final Color PRIMARY_DARK = new Color(25, 25, 40);
    private static final Color PRIMARY_LIGHT = new Color(45, 45, 70);
    private static final Color ACCENT_BLUE = new Color(64, 158, 255);
    private static final Color ACCENT_PURPLE = new Color(138, 43, 226);
    private static final Color SUCCESS_GREEN = new Color(76, 175, 80);
    private static final Color ERROR_RED = new Color(244, 67, 54);
    private static final Color WARNING_ORANGE = new Color(255, 152, 0);
    private static final Color TEXT_WHITE = new Color(255, 255, 255);
    private static final Color TEXT_GRAY = new Color(189, 189, 189);
    private static final Color CARD_BG = new Color(55, 55, 85);
    
    private String secretWord;
    private String hint;
    private Set<Character> guessedLetters;
    private int incorrectGuesses;
    private int score;
    private static final int MAX_INCORRECT_GUESSES = 6;
    private static final int POINTS_PER_CORRECT_GUESS = 10;
    private static final int POINTS_PER_WORD = 50;
    private static final int POINTS_LOST_PER_INCORRECT = 5;
    
    // UI Components
    private JLabel titleLabel;
    private JLabel hintLabel;
    private JLabel guessesLabel;
    private JLabel scoreLabel;
    private JLabel wordLabel;
    private JPanel alphabetPanel;
    private JButton[] letterButtons;
    private EnhancedHangmanDrawing hangmanDrawing;
    private JButton newGameButton;
    private JButton restartButton;
    private JButton quitButton;
    private JButton hintButton;
    private Timer animationTimer;
    private boolean hintVisible = false;
    
    // Sound-related variables
    private boolean soundEnabled = true;
    private Clip correctSound;
    private Clip wrongSound;
    private Clip winSound;
    private Clip loseSound;
    private Clip buttonClickSound;
    private JButton soundToggleButton;

    public HangmanGame() {
        loadSounds();
        initializeGame();
        createUI();
        setLocationRelativeTo(null);
    }
    
    private void loadSounds() {
        try {
            // Try to load from files first
            correctSound = loadSoundFromFile("correct.wav");
            wrongSound = loadSoundFromFile("wrong.wav");
            winSound = loadSoundFromFile("win.wav");
            loseSound = loadSoundFromFile("lose.wav");
            buttonClickSound = loadSoundFromFile("click.wav");
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException e) {
            // If files not found, create simple tones
            System.out.println("Sound files not found, using generated tones instead");
            correctSound = generateTone(800, 1000, 0.3);
            wrongSound = generateTone(300, 500, 0.3);
            winSound = generateTone(1000, 1500, 0.5);
            loseSound = generateTone(200, 400, 0.5);
            buttonClickSound = generateTone(500, 600, 0.1);
        }
    }
    
    private Clip loadSoundFromFile(String filename) throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        File soundFile = new File(filename);
        if (!soundFile.exists()) {
            throw new FileNotFoundException("Sound file not found: " + filename);
        }
        AudioInputStream audioIn = AudioSystem.getAudioInputStream(soundFile);
        Clip clip = AudioSystem.getClip();
        clip.open(audioIn);
        return clip;
    }
    
    private Clip generateTone(int startHz, int endHz, double duration) {
        try {
            AudioFormat af = new AudioFormat(44100, 8, 1, true, false);
            Clip clip = AudioSystem.getClip();
            byte[] buffer = new byte[(int)(duration * 44100)];
            
            for (int i = 0; i < buffer.length; i++) {
                double progress = (double)i / buffer.length;
                double hz = startHz + (endHz - startHz) * progress;
                double angle = 2.0 * Math.PI * i * hz / 44100;
                buffer[i] = (byte)(Math.sin(angle) * 127.0);
            }
            
            clip.open(af, buffer, 0, buffer.length);
            return clip;
        } catch (LineUnavailableException e) {
            e.printStackTrace();
            return null;
        }
    }
    
    private void playSound(Clip sound) {
        if (soundEnabled && sound != null) {
            sound.setFramePosition(0);
            sound.start();
        }
    }
    
    private void toggleSound() {
        soundEnabled = !soundEnabled;
        soundToggleButton.setText(soundEnabled ? "Sound On" : "Sound Off");
        soundToggleButton.repaint();
        if (soundEnabled) {
            playSound(buttonClickSound);
        }
    }
    
    private void initializeGame() {
        int randomIndex = new Random().nextInt(WORDS.length);
        secretWord = WORDS[randomIndex];
        hint = HINTS[randomIndex];
        guessedLetters = new HashSet<>();
        incorrectGuesses = 0;
        score = 0;
    }
    
    private void createUI() {
        setTitle("Beautiful Hangman Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 800);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(PRIMARY_DARK);
        
        // Add modern look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | UnsupportedLookAndFeelException e) {
            e.printStackTrace();
        }
        
        createTitlePanel();
        createMainGamePanel();
        createButtonPanel();
        
        // Add subtle animation
        startBackgroundAnimation();
    }
    
    private void createTitlePanel() {
        JPanel titlePanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Gradient background
                GradientPaint gradient = new GradientPaint(0, 0, ACCENT_BLUE, getWidth(), getHeight(), ACCENT_PURPLE);
                g2d.setPaint(gradient);
                g2d.fillRect(0, 0, getWidth(), getHeight());
                
                // Add subtle pattern
                g2d.setColor(new Color(255, 255, 255, 20));
                for (int i = 0; i < getWidth(); i += 40) {
                    g2d.drawLine(i, 0, i + 20, getHeight());
                }
                
                // Add floating particles animation
                if (animationTimer != null) {
                    long time = System.currentTimeMillis();
                    g2d.setColor(new Color(255, 255, 255, 30));
                    for (int i = 0; i < 15; i++) {
                        float x = (float) ((getWidth() * 0.5) + (getWidth() * 0.4 * Math.sin(time * 0.001 + i * 0.4)));
                        float y = (float) ((getHeight() * 0.5) + (getHeight() * 0.4 * Math.cos(time * 0.0013 + i * 0.3)));
                        float size = (float) (5 + 3 * Math.sin(time * 0.002 + i));
                        g2d.fillOval((int)x, (int)y, (int)size, (int)size);
                    }
                }
            }
        };
        titlePanel.setLayout(new BorderLayout());
        titlePanel.setPreferredSize(new Dimension(0, 100));
        
        titleLabel = new JLabel("HANGMAN GAME", JLabel.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 36));
        titleLabel.setForeground(TEXT_WHITE);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(30, 0, 30, 0));
        
        // Add shadow effect
        titleLabel.setOpaque(false);
        titlePanel.add(titleLabel, BorderLayout.CENTER);
        
        // Add sound toggle button to title panel
        soundToggleButton = new JButton("Sound On");
        soundToggleButton.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        soundToggleButton.setForeground(TEXT_WHITE);
        soundToggleButton.setBackground(new Color(0, 0, 0, 0));
        soundToggleButton.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        soundToggleButton.setFocusPainted(false);
        soundToggleButton.setContentAreaFilled(false);
        soundToggleButton.addActionListener(e -> toggleSound());
        
        JPanel soundPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        soundPanel.setOpaque(false);
        soundPanel.add(soundToggleButton);
        titlePanel.add(soundPanel, BorderLayout.EAST);
        
        add(titlePanel, BorderLayout.NORTH);
    }
    
    private void createMainGamePanel() {
        JPanel gamePanel = new JPanel();
        gamePanel.setLayout(new BorderLayout(20, 20));
        gamePanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        gamePanel.setBackground(PRIMARY_DARK);
        
        createInfoPanel(gamePanel);
        createCenterPanel(gamePanel);
        createAlphabetPanel(gamePanel);
        
        add(gamePanel, BorderLayout.CENTER);
    }
    
    private void createInfoPanel(JPanel parent) {
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBackground(CARD_BG);
        infoPanel.setBorder(createModernBorder());
        
        // Hint section
        JPanel hintPanel = new JPanel(new BorderLayout());
        hintPanel.setBackground(new Color(255,182,193));
        hintPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 10, 20));
        
        JLabel hintIcon = new JLabel("HINT : ");
        hintIcon.setFont(new Font("Segoe UI", Font.BOLD, 24));
        hintIcon.setForeground(ACCENT_BLUE);
        
        hintLabel = new JLabel(" " + (hintVisible ? hint : "Click 'Show Hint' to reveal"));
        hintLabel.setFont(new Font("Segoe UI", Font.ITALIC, 24));
        hintLabel.setForeground(Color.BLACK);
        
        hintPanel.add(hintIcon, BorderLayout.WEST);
        hintPanel.add(hintLabel, BorderLayout.CENTER);
        
        // Add hint button
        hintButton = createHintButton();
        hintPanel.add(hintButton, BorderLayout.EAST);
        
        // Guesses section
        JPanel guessPanel = new JPanel(new BorderLayout());
        guessPanel.setBackground(CARD_BG);
        guessPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        
        JLabel guessIcon = new JLabel("WRONG : ");
        guessIcon.setFont(new Font("Segoe UI", Font.BOLD, 24));
        guessIcon.setForeground(ERROR_RED);
        
        guessesLabel = new JLabel("" + incorrectGuesses + " / " + MAX_INCORRECT_GUESSES);
        guessesLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        guessesLabel.setForeground(getGuessColor());
        
        guessPanel.add(guessIcon, BorderLayout.WEST);
        guessPanel.add(guessesLabel, BorderLayout.CENTER);
        
        // Score section
        JPanel scorePanel = new JPanel(new BorderLayout());
        scorePanel.setBackground(CARD_BG);
        scorePanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 15, 20));
        
        JLabel scoreIcon = new JLabel("SCORE : ");
        scoreIcon.setFont(new Font("Segoe UI", Font.BOLD, 24));
        scoreIcon.setForeground(SUCCESS_GREEN);
        
        scoreLabel = new JLabel(" " + score);
        scoreLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        scoreLabel.setForeground(SUCCESS_GREEN);
        
        scorePanel.add(scoreIcon, BorderLayout.WEST);
        scorePanel.add(scoreLabel, BorderLayout.CENTER);
        
        infoPanel.add(hintPanel);
        infoPanel.add(guessPanel);
        infoPanel.add(scorePanel);
        
        parent.add(infoPanel, BorderLayout.NORTH);
    }
    
    private void createCenterPanel(JPanel parent) {
        JPanel centerPanel = new JPanel(new BorderLayout(20, 20));
        centerPanel.setBackground(PRIMARY_DARK);
        
        // Hangman Drawing Panel
        JPanel hangmanPanel = new JPanel();
        hangmanPanel.setBackground(CARD_BG);
        hangmanPanel.setBorder(createModernBorder());
        hangmanPanel.setLayout(new BorderLayout());
        
        hangmanDrawing = new EnhancedHangmanDrawing();
        hangmanDrawing.setPreferredSize(new Dimension(400, 350));
        hangmanPanel.add(hangmanDrawing, BorderLayout.CENTER);
        
        // Word Display Panel
        JPanel wordPanel = new JPanel();
        wordPanel.setBackground(CARD_BG);
        wordPanel.setBorder(createModernBorder());
        wordPanel.setLayout(new FlowLayout(FlowLayout.CENTER));
        
        wordLabel = new JLabel("", JLabel.CENTER);
        wordLabel.setFont(new Font("Consolas", Font.BOLD, 32));
        wordLabel.setForeground(TEXT_WHITE);
        wordLabel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        updateWordDisplay();
        
        wordPanel.add(wordLabel);
        
        centerPanel.add(hangmanPanel, BorderLayout.CENTER);
        centerPanel.add(wordPanel, BorderLayout.SOUTH);
        
        parent.add(centerPanel, BorderLayout.CENTER);
    }
    
    private void createAlphabetPanel(JPanel parent) {
        JPanel alphabetContainer = new JPanel(new BorderLayout());
        alphabetContainer.setBackground(CARD_BG);
        alphabetContainer.setBorder(createModernBorder());
        
        JLabel alphabetTitle = new JLabel("Select a Letter", JLabel.CENTER);
        alphabetTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        alphabetTitle.setForeground(TEXT_GRAY);
        alphabetTitle.setBorder(BorderFactory.createEmptyBorder(15, 0, 10, 0));
        alphabetContainer.add(alphabetTitle, BorderLayout.NORTH);
        
        // Create a wrapper panel for better sizing control
        JPanel wrapperPanel = new JPanel(new GridBagLayout());
        wrapperPanel.setBackground(CARD_BG);
        
        alphabetPanel = new JPanel();
        alphabetPanel.setLayout(new GridLayout(7, 4, 15, 15));
        alphabetPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 20, 20));
        alphabetPanel.setBackground(CARD_BG);
        letterButtons = new JButton[26];
        
        for (char c = 'A'; c <= 'Z'; c++) {
            JButton button = createLetterButton(c);
            letterButtons[c - 'A'] = button;
            alphabetPanel.add(button);
        }
        
        // Fill remaining cells with transparent panels
        for (int i = 0; i < 2; i++) {
            JPanel emptyPanel = new JPanel();
            emptyPanel.setOpaque(false);
            alphabetPanel.add(emptyPanel);
        }
        
        // Add the alphabet panel to the wrapper with constraints
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        wrapperPanel.add(alphabetPanel, gbc);
        
        alphabetContainer.add(wrapperPanel, BorderLayout.CENTER);
        parent.add(alphabetContainer, BorderLayout.EAST);
    }
    
    private JButton createLetterButton(char c) {
        JButton button = new JButton(String.valueOf(c)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                if (getModel().isPressed()) {
                    g2d.setColor(ACCENT_BLUE.darker());
                } else if (getModel().isRollover() && isEnabled()) {
                    GradientPaint gradient = new GradientPaint(0, 0, ACCENT_BLUE, 0, getHeight(), ACCENT_PURPLE);
                    g2d.setPaint(gradient);
                } else if (isEnabled()) {
                    g2d.setColor(PRIMARY_LIGHT);
                } else {
                    g2d.setColor(new Color(80, 80, 80));
                }
                
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 16);
                
                // Text
                g2d.setColor(isEnabled() ? TEXT_WHITE : TEXT_GRAY);
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - fm.getDescent();
                g2d.drawString(getText(), x, y);
            }
        };
        
        button.setFont(new Font("Segoe UI", Font.BOLD, 20)); // Increased font size
        Dimension buttonSize = new Dimension(40, 2000); // Larger button size
        button.setPreferredSize(buttonSize);
        button.setMinimumSize(buttonSize);
        button.setMaximumSize(buttonSize);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addActionListener(new LetterButtonListener(c));
        
        // Add hover animation
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (button.isEnabled()) {
                    animateButton(button, true);
                }
            }
            
            @Override
            public void mouseExited(MouseEvent e) {
                if (button.isEnabled()) {
                    animateButton(button, false);
                }
            }
        });
        
        return button;
    }
    
    private void toggleHint() {
        hintVisible = !hintVisible;
        hintLabel.setText(" " + (hintVisible ? hint : "Click 'Show Hint' to reveal"));
        hintLabel.setForeground(Color.BLACK);
        hintButton.setText(hintVisible ? "Hide Hint" : "Show Hint");
        hintButton.repaint();
        playSound(buttonClickSound);
    }
    
    private JButton createHintButton() {
        JButton button = new JButton(hintVisible ? "Hide Hint" : "Show Hint") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                Color buttonColor = hintVisible ? WARNING_ORANGE : ACCENT_BLUE;
                if (getModel().isPressed()) {
                    buttonColor = buttonColor.darker();
                } else if (getModel().isRollover()) {
                    buttonColor = buttonColor.brighter();
                }
                
                g2d.setColor(buttonColor);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                
                // Text
                g2d.setColor(TEXT_WHITE);
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - fm.getDescent();
                g2d.drawString(getText(), x, y);
            }
        };
        
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(90, 25));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> toggleHint());
        
        return button;
    }
    
    private void createButtonPanel() {
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(new Color(255,253,208));
        buttonPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 25, 25));
        
        newGameButton = createActionButton("New Game", SUCCESS_GREEN);
        newGameButton.addActionListener(e -> newGame());
        
        restartButton = createActionButton("Restart", WARNING_ORANGE);
        restartButton.addActionListener(e -> resetGame());
        
        quitButton = createActionButton("Quit", ERROR_RED);
        quitButton.addActionListener(e -> quitGame());
        
        buttonPanel.add(newGameButton);
        buttonPanel.add(restartButton);
        buttonPanel.add(quitButton);
        
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private JButton createActionButton(String text, Color color) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                Color baseColor = color;
                if (getModel().isPressed()) {
                    baseColor = color.darker();
                } else if (getModel().isRollover()) {
                    baseColor = color.brighter();
                }
                
                GradientPaint gradient = new GradientPaint(0, 0, baseColor, 0, getHeight(), baseColor.darker());
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                
                // Text with shadow
                g2d.setColor(new Color(0, 0, 0, 50));
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - fm.getDescent();
                g2d.drawString(getText(), x + 1, y + 1);
                
                g2d.setColor(TEXT_WHITE);
                g2d.drawString(getText(), x, y);
            }
        };
        
        button.setFont(new Font("Segoe UI", Font.BOLD, 24));
        button.setPreferredSize(new Dimension(140, 45));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> playSound(buttonClickSound));
        
        return button;
    }
    
    private Border createModernBorder() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(80, 80, 120), 1),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        );
    }
    
    private Color getGuessColor() {
        if (incorrectGuesses == 0) return SUCCESS_GREEN;
        if (incorrectGuesses < MAX_INCORRECT_GUESSES / 2) return WARNING_ORANGE;
        return ERROR_RED;
    }
    
    private void animateButton(JButton button, boolean hover) {
        Timer timer = new Timer(10, null);
        final int[] scale = {hover ? 100 : 110};
        final int target = hover ? 110 : 100;
        
        timer.addActionListener(e -> {
            if (hover) {
                scale[0] += 2;
                if (scale[0] >= target) {
                    timer.stop();
                }
            } else {
                scale[0] -= 2;
                if (scale[0] <= target) {
                    timer.stop();
                }
            }
            button.repaint();
        });
        timer.start();
    }
    
    private void startBackgroundAnimation() {
        animationTimer = new Timer(50, e -> {
            // Animate the title panel
            titleLabel.repaint();
            
            // Add subtle pulsing effect to the hangman drawing
            if (hangmanDrawing != null) {
                hangmanDrawing.repaint();
            }
        });
        animationTimer.start();
    }
    
    private void updateWordDisplay() {
        StringBuilder display = new StringBuilder();
        for (int i = 0; i < secretWord.length(); i++) {
            char c = secretWord.charAt(i);
            if (guessedLetters.contains(c)) {
                display.append(c).append(" ");
            } else {
                display.append("_ ");
            }
        }
        wordLabel.setText(display.toString().trim());
    }
    
    private void updateGameState(char guess) {
        if (guessedLetters.contains(guess)) {
            showStyledMessage("Already Guessed!", "You already guessed that letter!", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        playSound(buttonClickSound);
        guessedLetters.add(guess);
        
        if (secretWord.indexOf(guess) == -1) {
            incorrectGuesses++;
            score = Math.max(0, score - POINTS_LOST_PER_INCORRECT);
            guessesLabel.setText("" + incorrectGuesses + " / " + MAX_INCORRECT_GUESSES);
            guessesLabel.setForeground(getGuessColor());
            hangmanDrawing.setStage(incorrectGuesses);
            playSound(wrongSound);
        } else {
            score += POINTS_PER_CORRECT_GUESS;
            playSound(correctSound);
        }
        
        scoreLabel.setText(" " + score);
        updateWordDisplay();
        disableLetterButton(guess);
        
        if (isGameOver()) {
            if (isWordGuessed()) {
                score += POINTS_PER_WORD;
                scoreLabel.setText(" " + score);
                playSound(winSound);
            } else {
                playSound(loseSound);
            }
            
            Timer delayTimer = new Timer(500, e -> {
                showGameResult();
                ((Timer) e.getSource()).stop();
            });
            delayTimer.setRepeats(false);
            delayTimer.start();
        }
    }
    
    private void disableLetterButton(char letter) {
        JButton button = letterButtons[Character.toUpperCase(letter) - 'A'];
        button.setEnabled(false);
        button.repaint();
    }
    
    private boolean isGameOver() {
        return isWordGuessed() || incorrectGuesses >= MAX_INCORRECT_GUESSES;
    }
    
    private boolean isWordGuessed() {
        for (char c : secretWord.toCharArray()) {
            if (!guessedLetters.contains(c)) {
                return false;
            }
        }
        return true;
    }
    
    private void showGameResult() {
        for (JButton button : letterButtons) {
            button.setEnabled(false);
        }
        
        if (isWordGuessed()) {
            showStyledMessage("Congratulations!", 
                "You guessed the word: " + secretWord.toUpperCase() + 
                "<br>Your score: " + score, 
                JOptionPane.INFORMATION_MESSAGE);
        } else {
            showStyledMessage("Game Over!", 
                "The word was: " + secretWord.toUpperCase() + 
                "<br>Your score: " + score, 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void showStyledMessage(String title, String message, int messageType) {
        createCustomDialog(title, message, messageType).setVisible(true);
    }
    
    private JDialog createCustomDialog(String title, String message, int messageType) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setSize(600, 300);
        dialog.setLocationRelativeTo(this);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout());
        
        // Main panel with gradient background
        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                Color startColor, endColor;
                if (messageType == JOptionPane.INFORMATION_MESSAGE) {
                    startColor = new Color(76, 175, 80, 200);
                    endColor = new Color(56, 142, 60, 200);
                } else if (messageType == JOptionPane.ERROR_MESSAGE) {
                    startColor = new Color(244, 67, 54, 200);
                    endColor = new Color(198, 40, 40, 200);
                } else {
                    startColor = new Color(255, 152, 0, 200);
                    endColor = new Color(245, 124, 0, 200);
                }
                
                GradientPaint gradient = new GradientPaint(0, 0, startColor, 0, getHeight(), endColor);
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                
                // Add subtle pattern
                g2d.setColor(new Color(255, 255, 255, 30));
                for (int i = 0; i < getWidth(); i += 20) {
                    g2d.drawLine(i, 0, i + 10, getHeight());
                }
            }
        };
        mainPanel.setOpaque(false);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Title panel
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        titlePanel.setOpaque(false);
        
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titleLabel.setForeground(TEXT_WHITE);
        titlePanel.add(titleLabel);
        
        // Message panel
        JPanel messagePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        messagePanel.setOpaque(false);
        
        JLabel messageLabel = new JLabel("<html><div style='text-align: center;'>" + message + "</div></html>");
        messageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 24));
        messageLabel.setForeground(TEXT_WHITE);
        messageLabel.setHorizontalAlignment(JLabel.CENTER);
        messagePanel.add(messageLabel);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonPanel.setOpaque(false);
        
        JButton okButton = new JButton("OK") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                Color buttonColor = TEXT_WHITE;
                if (getModel().isPressed()) {
                    buttonColor = new Color(230, 230, 230);
                } else if (getModel().isRollover()) {
                    buttonColor = new Color(245, 245, 245);
                }
                
                g2d.setColor(buttonColor);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                
                // Border
                g2d.setColor(new Color(200, 200, 200));
                g2d.setStroke(new BasicStroke(2));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                
                // Text
                g2d.setColor(PRIMARY_DARK);
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - fm.getDescent();
                g2d.drawString(getText(), x, y);
            }
        };
        
        okButton.setFont(new Font("Segoe UI", Font.BOLD, 24));
        okButton.setPreferredSize(new Dimension(100, 45));
        okButton.setFocusPainted(false);
        okButton.setBorderPainted(false);
        okButton.setContentAreaFilled(false);
        okButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        okButton.addActionListener(e -> {
            playSound(buttonClickSound);
            dialog.dispose();
        });
        
        buttonPanel.add(okButton);
        
        mainPanel.add(titlePanel, BorderLayout.NORTH);
        mainPanel.add(messagePanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        dialog.add(mainPanel);
        dialog.setUndecorated(true);
        dialog.getRootPane().setWindowDecorationStyle(JRootPane.NONE);
        
        // Add subtle shadow effect
        dialog.getRootPane().setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0, 0, 0, 100), 3),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        
        return dialog;
    }
    
    private void resetGame() {
        guessedLetters.clear();
        incorrectGuesses = 0;
        hintVisible = false;
        for (JButton button : letterButtons) {
            button.setEnabled(true);
            button.repaint();
        }
        guessesLabel.setText("" + incorrectGuesses + " / " + MAX_INCORRECT_GUESSES);
        guessesLabel.setForeground(getGuessColor());
        updateWordDisplay();
        hangmanDrawing.setStage(0);
        
        hintLabel.setText(" " + (hintVisible ? hint : "Click 'Show Hint' to reveal"));
        hintLabel.setForeground(Color.BLACK);
        hintButton.setText(hintVisible ? "Hide Hint" : "Show Hint");
        hintButton.repaint();
        
        playSound(buttonClickSound);
    }
    
    private void newGame() {
        initializeGame();
        resetGame();
        score = 0;
        scoreLabel.setText(" " + score);
        playSound(buttonClickSound);
    }
    
    private void quitGame() {
        playSound(buttonClickSound);
        JDialog confirmDialog = createConfirmDialog("Quit Game", "Are you sure you want to quit?");
        confirmDialog.setVisible(true);
    }
    
    private JDialog createConfirmDialog(String title, String message) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setSize(600, 300);
        dialog.setLocationRelativeTo(this);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout());
        
        // Main panel with gradient background
        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                GradientPaint gradient = new GradientPaint(0, 0, PRIMARY_LIGHT, 0, getHeight(), PRIMARY_DARK);
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                
                // Add subtle pattern
                g2d.setColor(new Color(255, 255, 255, 20));
                for (int i = 0; i < getWidth(); i += 25) {
                    g2d.drawLine(i, 0, i + 12, getHeight());
                }
            }
        };
        mainPanel.setOpaque(false);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Title panel
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        titlePanel.setOpaque(false);
        
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titleLabel.setForeground(TEXT_WHITE);
        titlePanel.add(titleLabel);
        
        // Message panel
        JPanel messagePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        messagePanel.setOpaque(false);
        
        JLabel messageLabel = new JLabel(message);
        messageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 24));
        messageLabel.setForeground(TEXT_GRAY);
        messagePanel.add(messageLabel);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setOpaque(false);
        
        JButton yesButton = createDialogButton("Yes", ERROR_RED);
        yesButton.addActionListener(e -> {
            playSound(buttonClickSound);
            dialog.dispose();
            if (animationTimer != null) {
                animationTimer.stop();
            }
            System.exit(0);
        });
        
        JButton noButton = createDialogButton("No", SUCCESS_GREEN);
        noButton.addActionListener(e -> {
            playSound(buttonClickSound);
            dialog.dispose();
        });
        
        buttonPanel.add(yesButton);
        buttonPanel.add(noButton);
        
        mainPanel.add(titlePanel, BorderLayout.NORTH);
        mainPanel.add(messagePanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        dialog.add(mainPanel);
        dialog.setUndecorated(true);
        dialog.getRootPane().setWindowDecorationStyle(JRootPane.NONE);
        
        // Add subtle shadow effect
        dialog.getRootPane().setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0, 0, 0, 100), 3),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        
        return dialog;
    }
    
    private JButton createDialogButton(String text, Color color) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                Color buttonColor = color;
                if (getModel().isPressed()) {
                    buttonColor = color.darker();
                } else if (getModel().isRollover()) {
                    buttonColor = color.brighter();
                }
                
                g2d.setColor(buttonColor);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                
                // Text
                g2d.setColor(TEXT_WHITE);
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - fm.getDescent();
                g2d.drawString(getText(), x, y);
            }
        };
        
        button.setFont(new Font("Segoe UI", Font.BOLD, 24));
        button.setPreferredSize(new Dimension(100, 45));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        return button;
    }
    
    private class LetterButtonListener implements ActionListener {
        private final char letter;
        
        public LetterButtonListener(char letter) {
            this.letter = Character.toLowerCase(letter);
        }
        
        @Override
        public void actionPerformed(ActionEvent e) {
            updateGameState(letter);
        }
    }
    
    private class EnhancedHangmanDrawing extends JPanel {
        private int stage = 0;
        
        public void setStage(int stage) {
            this.stage = stage;
            repaint();
        }
        
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            setBackground(CARD_BG);
            
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            
            int centerX = getWidth() / 2;
            int centerY = getHeight() / 2;
            
            // Draw enhanced gallows with gradient
            g2d.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            
            // Base
            GradientPaint baseGradient = new GradientPaint(0, 0, new Color(139, 69, 19), 0, 20, new Color(160, 82, 45));
            g2d.setPaint(baseGradient);
            g2d.fillRoundRect(centerX - 60, centerY + 80, 120, 15, 10, 10);
            
            // Pole
            g2d.setPaint(baseGradient);
            g2d.fillRoundRect(centerX - 5, centerY - 80, 10, 160, 5, 5);
            
            // Top beam
            g2d.fillRoundRect(centerX - 5, centerY - 85, 70, 10, 5, 5);
            
            // Rope
            g2d.setColor(new Color(139, 69, 19));
            g2d.setStroke(new BasicStroke(3));
            g2d.drawLine(centerX + 55, centerY - 80, centerX + 55, centerY - 60);
            
            // Draw hangman parts with enhanced styling
            g2d.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            
            if (stage >= 1) {
                // Head with gradient
                GradientPaint headGradient = new GradientPaint(centerX + 45, centerY - 60, new Color(255, 220, 177), 
                                                           centerX + 65, centerY - 40, new Color(255, 204, 153));
                g2d.setPaint(headGradient);
                g2d.fillOval(centerX + 45, centerY - 60, 20, 20);
                
                // Face details
                g2d.setColor(Color.BLACK);
                g2d.setStroke(new BasicStroke(2));
                if (stage >= 6) {
                    // Dead eyes (X)
                    g2d.drawLine(centerX + 50, centerY - 55, centerX + 53, centerY - 52);
                    g2d.drawLine(centerX + 53, centerY - 55, centerX + 50, centerY - 52);
                    g2d.drawLine(centerX + 57, centerY - 55, centerX + 60, centerY - 52);
                    g2d.drawLine(centerX + 60, centerY - 55, centerX + 57, centerY - 52);
                    // Frown
                    g2d.drawArc(centerX + 50, centerY - 48, 10, 5, 0, -180);
                } else {
                    // Alive eyes
                    g2d.fillOval(centerX + 50, centerY - 55, 3, 3);
                    g2d.fillOval(centerX + 57, centerY - 55, 3, 3);
                    // Neutral mouth
                    g2d.drawLine(centerX + 52, centerY - 47, centerX + 58, centerY - 47);
                }
            }
            
            if (stage >= 2) {
                // Body with gradient
                g2d.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                GradientPaint bodyGradient = new GradientPaint(centerX + 55, centerY - 40, ACCENT_BLUE.darker(), 
                                                           centerX + 55, centerY + 20, ACCENT_PURPLE.darker());
                g2d.setPaint(bodyGradient);
                g2d.drawLine(centerX + 55, centerY - 40, centerX + 55, centerY + 20);
            }
            
            if (stage >= 3) {
                // Left arm
                g2d.setColor(new Color(139, 69, 19));
                g2d.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2d.drawLine(centerX + 55, centerY - 25, centerX + 35, centerY - 10);
            }
            
            if (stage >= 4) {
                // Right arm
                g2d.drawLine(centerX + 55, centerY - 25, centerX + 75, centerY - 10);
            }
            
            if (stage >= 5) {
                // Left leg
                g2d.drawLine(centerX + 55, centerY + 20, centerX + 35, centerY + 45);
            }
            
            if (stage >= 6) {
                // Right leg
                g2d.drawLine(centerX + 55, centerY + 20, centerX + 75, centerY + 45);
                
                // Add dramatic effect for game over
                g2d.setColor(new Color(244, 67, 54, 100));
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Set system look and feel for better integration
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | UnsupportedLookAndFeelException e) {
                e.printStackTrace();
            }

            HangmanGame game = new HangmanGame();
            game.setVisible(true);
        });
    }
}