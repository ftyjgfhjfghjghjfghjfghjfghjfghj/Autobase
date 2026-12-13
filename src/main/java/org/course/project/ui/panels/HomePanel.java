package org.course.project.ui.panels;

import com.formdev.flatlaf.FlatClientProperties;
import org.course.project.ui.Screen;
import org.course.project.ui.styles.ButtonStyles;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.InputStream;

import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Клас призначений для показу головного меню з переходами до довідників,
 * оперативної та підсумкової інформації й кнопками роботи з базою.
 */
@SuppressWarnings("MagicConstant")
public class HomePanel extends JPanel {

    private static final String ITALIC_RESOURCE = "/static/Montserrat-Italic.ttf";
    private static final String BOLD_ITALIC_RESOURCE = "/static/Montserrat-BoldItalic.ttf";

    private static final Color CYAN_COLOR = new Color(0x45, 0xCB, 0xDC);
    private static final Color ORANGE_COLOR = new Color(0xEE, 0xA7, 0x38);
    private static final Color INDIGO_COLOR = new Color(0x8D, 0x97, 0xA8);
    private final List<JButton> screenButtons = new ArrayList<>();
    private final String activeFontFamily;
    private final Font panelTitleFont;
    private final Font buttonFont;
    private final Font smallButtonFont;

    /**
     * Створює головне меню.
     * @param onScreen дія відкриття екрана
     * @param onCreateDatabase дія створення бази даних
     * @param onLoadDatabase дія завантаження бази даних
     * @param onAbout дія показу відомостей про програму
     */
    public HomePanel(
            Consumer<Screen> onScreen,
            Runnable onCreateDatabase,
            Runnable onLoadDatabase,
            Runnable onAbout
    ) {
        super(new BorderLayout(14, 10));

        setBorder(new EmptyBorder(10, 18, 8, 18));
        setBackground(Color.WHITE);

        Font baseItalic = loadMontserrat(ITALIC_RESOURCE, Font.ITALIC, 13.5f);
        Font baseBoldItalic = loadMontserrat(BOLD_ITALIC_RESOURCE, Font.BOLD | Font.ITALIC, 18f);

        this.activeFontFamily = baseItalic.getFamily();

        Font menuTitleFont = baseBoldItalic.deriveFont(Font.BOLD | Font.ITALIC, 22f);

        this.panelTitleFont = baseBoldItalic.deriveFont(Font.BOLD | Font.ITALIC, 18f);
        this.buttonFont = baseItalic.deriveFont(Font.ITALIC, 14f);

        this.smallButtonFont = baseItalic.deriveFont(Font.ITALIC, 12.5f);

        JLabel title = new JLabel("Меню", SwingConstants.CENTER);
        title.setFont(menuTitleFont);
        add(title, BorderLayout.NORTH);

        JPanel groups = new JPanel(new GridLayout(1, 2, 18, 0));
        groups.setOpaque(false);
        groups.add(createReferencePanel(onScreen));
        groups.add(createRightColumnPanel(onScreen));

        add(groups, BorderLayout.CENTER);
        add(createFooter(onCreateDatabase, onLoadDatabase, onAbout), BorderLayout.SOUTH);

        installFocusClearHandlers(this);

        setDatabaseOpen(false);
    }

    /**
     * Вмикає або вимикає кнопки екранів залежно від того, чи відкрита база даних.
     * @param open {@code true}, якщо база відкрита
     */
    public final void setDatabaseOpen(boolean open) {
        screenButtons.forEach(b -> b.setEnabled(open));
    }

    /**
     * Завантажує шрифт Montserrat із ресурсів; за відсутності — шрифт за замовчуванням.
     * @param resourcePath шлях до файлу шрифту в ресурсах
     * @param style стиль шрифту
     * @param size розмір шрифту
     * @return шрифт заданого стилю та розміру
     */
    private Font loadMontserrat(String resourcePath, int style, float size) {

        try (InputStream is = HomePanel.class.getResourceAsStream(resourcePath)) {
            if (is != null) {
                Font loaded = Font.createFont(Font.TRUETYPE_FONT, is);
                java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(loaded);
                return loaded.deriveFont(style, size);
            }
        } catch (Exception ignored) {
        }

        Set<String> available = new HashSet<>(
                Arrays.asList(java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
        );

        for (String candidate : new String[]{"Montserrat", "Montserrat Italic", "SansSerif"}) {
            if (available.contains(candidate)) {
                return new Font(candidate, style, Math.round(size));
            }
        }
        return new Font(Font.SANS_SERIF, style, Math.round(size));
    }

    /**
     * Розбиває довгу назву екрана на два рядки для напису на кнопці.
     * @param rawTitle початковий текст кнопки
     * @return відформатований напис кнопки
     */
    private String formatButtonText(String rawTitle) {

        if (rawTitle.length() > 16 && rawTitle.contains(" ")) {
            int center = rawTitle.length() / 2;
            int leftSpace = rawTitle.lastIndexOf(' ', center);
            int rightSpace = rawTitle.indexOf(' ', center);
            int splitAt = leftSpace > 0 ? leftSpace : rightSpace;

            if (splitAt > 0 && splitAt < rawTitle.length() - 1) {
                String line1 = rawTitle.substring(0, splitAt);
                String line2 = rawTitle.substring(splitAt + 1);

                return "<html><div style='text-align: center; line-height: 1.15; color: #FFFFFF; font-family: \""
                        + activeFontFamily
                        + "\"; font-style: italic;'>"
                        + line1
                        + "<br>"
                        + line2
                        + "</div></html>";
            }
        }
        return rawTitle;
    }

    /**
     * Повертає екрани заданої групи головного меню.
     * @param group група екранів
     * @return список екранів заданої групи
     */
    private List<Screen> screensForGroup(Screen.Group group) {
        return Arrays.stream(Screen.values())
                .filter(screen -> screen.getGroup() == group)
                .toList();
    }

    /**
     * Будує групу довідників.
     * @param onScreen дія переходу до вибраного екрана
     * @return налаштована панель
     */
    private JPanel createReferencePanel(Consumer<Screen> onScreen) {

        JPanel panel = createCardPanel(Screen.Group.REFERENCE.getTitle());
        JPanel grid = new JPanel(new GridLayout(5, 2, 12, 6));

        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(2, 10, 2, 10));

        for (Screen screen : screensForGroup(Screen.Group.REFERENCE)) {
            grid.add(createScreenShadowButton(screen, CYAN_COLOR, buttonFont, onScreen, null));
        }
        panel.add(grid, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Будує праву колонку з оперативною й підсумковою інформацією.
     * @param onScreen дія переходу до вибраного екрана
     * @return налаштована панель
     */
    private JPanel createRightColumnPanel(Consumer<Screen> onScreen) {

        JPanel rightCol = new JPanel(new GridBagLayout());
        rightCol.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.BOTH;

        gbc.gridy = 0;
        gbc.weighty = 0.50;
        gbc.insets = new Insets(0, 0, 12, 0);

        rightCol.add(createOperationalPanel(onScreen), gbc);

        gbc.gridy = 1;
        gbc.weighty = 0.50;
        gbc.insets = new Insets(0, 0, 0, 0);

        rightCol.add(createSummaryPanel(onScreen), gbc);

        return rightCol;
    }

    /**
     * Будує групу оперативної інформації.
     * @param onScreen дія переходу до вибраного екрана
     * @return налаштована панель
     */
    private JPanel createOperationalPanel(Consumer<Screen> onScreen) {

        JPanel panel = createCardPanel(Screen.Group.OPERATIONAL.getTitle());
        JPanel rowsContainer = new JPanel();

        rowsContainer.setLayout(new BoxLayout(rowsContainer, BoxLayout.Y_AXIS));
        rowsContainer.setOpaque(false);
        rowsContainer.setBorder(new EmptyBorder(0, 6, 4, 6));

        Dimension pairButtonSize = new Dimension(188, 44);
        Dimension singleButtonSize = new Dimension(412, 44);

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));

        row1.setOpaque(false);

        addIfPresent(row1, Screen.FUEL_DELIVERIES, onScreen, pairButtonSize);
        addIfPresent(row1, Screen.FUEL_DISPENSES, onScreen, pairButtonSize);

        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, row1.getPreferredSize().height));

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));

        row2.setOpaque(false);

        addIfPresent(row2, Screen.TRIP_LOGS, onScreen, singleButtonSize);

        row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, row2.getPreferredSize().height));

        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));

        row3.setOpaque(false);

        addIfPresent(row3, Screen.WRITEOFF_REPORTS, onScreen, pairButtonSize);
        addIfPresent(row3, Screen.OVERSPEND_REPORTS, onScreen, pairButtonSize);

        row3.setMaximumSize(new Dimension(Integer.MAX_VALUE, row3.getPreferredSize().height));

        rowsContainer.add(row1);
        rowsContainer.add(Box.createVerticalStrut(4));
        rowsContainer.add(row2);
        rowsContainer.add(Box.createVerticalStrut(4));
        rowsContainer.add(row3);

        panel.add(rowsContainer, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Додає кнопку переходу, якщо екран належить до групи оперативної інформації.
     * @param target панель для кнопки
     * @param screen екран застосунку
     * @param onScreen дія переходу до вибраного екрана
     * @param size розмір компонента
     */
    private void addIfPresent(JPanel target, Screen screen, Consumer<Screen> onScreen, Dimension size) {
        if (screen != null && screen.getGroup() == Screen.Group.OPERATIONAL) {
            target.add(createScreenShadowButton(screen, ButtonStyles.PURPLE, buttonFont, onScreen, size));
        }
    }

    /**
     * Будує групу підсумкової інформації.
     * @param onScreen дія переходу до вибраного екрана
     * @return налаштована панель
     */
    private JPanel createSummaryPanel(Consumer<Screen> onScreen) {

        JPanel panel = createCardPanel(Screen.Group.SUMMARY.getTitle());
        JPanel container = new JPanel();

        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setOpaque(false);
        container.setBorder(new EmptyBorder(0, 8, 4, 8));

        List<Screen> summaryScreens = screensForGroup(Screen.Group.SUMMARY);

        Dimension summarySize = new Dimension(290, 48);

        for (int i = 0; i < summaryScreens.size(); i++) {
            if (i > 0) {
                container.add(Box.createVerticalStrut(4));
            }
            JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            row.setOpaque(false);
            row.add(createScreenShadowButton(
                    summaryScreens.get(i),
                    ButtonStyles.YELLOW,
                    buttonFont,
                    onScreen,
                    summarySize
            ));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            container.add(row);
        }

        panel.add(container, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Будує нижню панель кнопок створення, завантаження бази й відомостей про програму.
     * @param onCreate дія створення бази даних
     * @param onLoad дія відкриття бази даних
     * @param onAbout дія показу відомостей про програму
     * @return налаштована панель
     */
    private JPanel createFooter(Runnable onCreate, Runnable onLoad, Runnable onAbout) {

        Dimension dbSize = new Dimension(168, 44);
        Dimension aboutSize = new Dimension(196, 44);

        JComponent create = createActionShadowButton(
                "Створити БД",
                "Створити новий файл бази даних",
                ButtonStyles.GREEN,
                dbSize,
                smallButtonFont,
                onCreate
        );

        JComponent load = createActionShadowButton(
                "Завантажити БД",
                "Відкрити наявний файл бази даних",
                ORANGE_COLOR,
                dbSize,
                smallButtonFont,
                onLoad
        );

        JComponent about = createActionShadowButton(
                "Розробник проєкту",
                "Відомості про програму та розробника",
                INDIGO_COLOR,
                aboutSize,
                smallButtonFont,
                onAbout
        );

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(create);
        left.add(load);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(about);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(left, BorderLayout.WEST);
        footer.add(right, BorderLayout.EAST);

        return footer;
    }

    /**
     * Створює рамку із заголовком.
     * @param title заголовок для відображення
     * @return налаштована панель
     */
    private JPanel createCardPanel(String title) {

        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(10, 14, 12, 14));
        card.putClientProperty(
                FlatClientProperties.STYLE,
                "arc: 25; background: #FFFFFF; border: 10,1,1,1,#D7E0EA,1,25; "
        );

        JLabel header = new JLabel(title, SwingConstants.CENTER);
        header.setFont(panelTitleFont);
        card.add(header, BorderLayout.NORTH);

        return card;
    }

    /**
     * Створює кнопку з тінню для переходу до вказаного екрана.
     * @param screen екран застосунку
     * @param baseColor основний колір кнопки
     * @param font шрифт напису
     * @param onScreen дія переходу до вибраного екрана
     * @param size розмір компонента
     * @return налаштована кнопка
     */
    private JComponent createScreenShadowButton(
            Screen screen,
            Color baseColor,
            Font font,
            Consumer<Screen> onScreen,
            Dimension size
    ) {
        String label = formatButtonText(screen.getTitle());

        JButton button = createRawFilledButton(label, baseColor, 20, font);

        button.setToolTipText("Відкрити розділ «" + screen.getTitle() + "»");
        button.addActionListener(_ -> onScreen.accept(screen));

        screenButtons.add(button);

        return ButtonStyles.withShadow(button, size);
    }

    /**
     * Створює кнопку з тінню та прив’язує до неї передану дію.
     * @param text текст для обробки
     * @param tooltip текст спливної підказки
     * @param baseColor основний колір кнопки
     * @param size розмір компонента
     * @param font шрифт напису
     * @param action дія після натискання
     * @return налаштована кнопка
     */
    private JComponent createActionShadowButton(
            String text,
            String tooltip,
            Color baseColor,
            Dimension size,
            Font font,
            Runnable action
    ) {
        JButton button = createRawFilledButton(text, baseColor, ButtonStyles.ARC, font);
        button.setToolTipText(tooltip);
        button.addActionListener(_ -> action.run());
        return ButtonStyles.withShadow(button, size);
    }

    /**
     * Створює кольорову кнопку без тіні.
     * @param text текст для обробки
     * @param baseColor основний колір кнопки
     * @param arc ступінь заокруглення кутів кнопки
     * @param font шрифт напису
     * @return налаштована кнопка
     */
    private JButton createRawFilledButton(String text, Color baseColor, int arc, Font font) {
        JButton button = new JButton(text);
        ButtonStyles.apply(button, baseColor, arc, font.getSize2D());
        return button;
    }

    /**
     * Знімає фокус із полів при кліку поза кнопками, щоб виділення не лишалося на меню.
     * @param root панель, яка отримує фокус
     */
    private void installFocusClearHandlers(JComponent root) {

        MouseAdapter clearListener = new MouseAdapter() {
            /**
             * Передає фокус головній панелі після натискання поза кнопкою.
             * @param e – подія, яка викликала обробник
             */
            @Override
            public void mousePressed(MouseEvent e) {
                Component src = e.getComponent();

                if (!(src instanceof JButton)) {
                    root.requestFocusInWindow();
                }
            }
        };

        attachClearListenerRecursive(root, clearListener);

        InputMap inputMap = root.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap actionMap = root.getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "clearButtonFocus");
        actionMap.put("clearButtonFocus", new AbstractAction() {
            /**
             * Повертає фокус головній панелі.
             * @param e – подія, яка викликала обробник
             */
            @Override
            public void actionPerformed(ActionEvent e) {
                root.requestFocusInWindow();
            }
        });
    }

    /**
     * Рекурсивно підключає слухача кліків до компонента та вкладених.
     * @param comp компонент, з якого починається обхід
     * @param listener обробник натискань миші
     */
    private void attachClearListenerRecursive(Component comp, MouseAdapter listener) {

        if (!(comp instanceof JButton)) {
            comp.addMouseListener(listener);
        }

        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                attachClearListenerRecursive(child, listener);
            }
        }
    }
}