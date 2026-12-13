package org.course.project.ui;

import org.course.project.AppContext;
import org.course.project.ui.dialogs.Dialogs;
import org.course.project.ui.panels.*;
import org.course.project.ui.styles.AppTheme;
import org.course.project.ui.styles.ButtonStyles;

import javax.imageio.ImageIO;
import javax.swing.*;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/**
 * Клас призначений для показу головного меню й екранів автобази та керування діями з файлом бази даних.
 */
@SuppressWarnings("MagicConstant")
public class MainFrame extends JFrame implements Screen.Navigator {

    private static final String HOME_CARD = "home";
    private static final int MENU_MASK = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    private static final Dimension FIXED_WINDOW_SIZE = new Dimension(1020, 740);

    private final AppContext context;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final Map<Screen, JPanel> screens = new EnumMap<>(Screen.class);
    private final HomePanel homePanel;

    /**
     * Створює головне вікно.
     * @param context контекст застосунку із сервісами
     */
    public MainFrame(AppContext context) {
        super("Облік витрат палива на автобазі");

        this.context = context;

        homePanel = new HomePanel(this::openScreen, this::createDatabase, this::loadDatabase, this::showAbout);

        cards.setBackground(Color.WHITE);
        cards.add(homePanel, HOME_CARD);

        setIconImage(AppTheme.applicationIcon());
        setJMenuBar(createMenuBar());
        setLayout(new BorderLayout());

        add(cards, BorderLayout.CENTER);
        add(createStatusBar(), BorderLayout.SOUTH);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            /**
             * Запускає процедуру виходу під час закриття головного вікна.
             * @param e подія, яка викликала обробник
             */
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });

        setSize(FIXED_WINDOW_SIZE);
        setPreferredSize(FIXED_WINDOW_SIZE);
        setMinimumSize(FIXED_WINDOW_SIZE);
        setMaximumSize(FIXED_WINDOW_SIZE);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    /**
     * Показує головне меню.
     */
    @Override
    public void showHome() {
        cardLayout.show(cards, HOME_CARD);
    }

    /**
     * Створює дію меню «Створити базу даних».
     * @return налаштована дія меню
     */
    private Action createDatabaseAction() {
        return action(
                "Створити БД",
                "Створити новий файл бази даних",
                KeyStroke.getKeyStroke(KeyEvent.VK_N, MENU_MASK),
                this::createDatabase
        );
    }

    /**
     * Створює дію меню «Завантажити базу даних».
     * @return налаштована дія меню
     */
    private Action loadDatabaseAction() {
        return action(
                "Завантажити БД",
                "Відкрити наявний файл бази даних",
                KeyStroke.getKeyStroke(KeyEvent.VK_O, MENU_MASK),
                this::loadDatabase
        );
    }

    /**
     * Створює дію меню «Вивантажити базу даних».
     * @return налаштована дія меню
     */
    private Action exportDatabaseAction() {
        return action(
                "Вивантажити БД",
                "Зберегти копію поточної бази даних у файл",
                KeyStroke.getKeyStroke(KeyEvent.VK_S, MENU_MASK),
                this::exportDatabase
        );
    }

    /**
     * Створює дію меню «Головне меню».
     * @return налаштована дія меню
     */
    private Action homeAction() {
        return action(
                "На головну",
                "Повернутися до головного меню",
                KeyStroke.getKeyStroke(KeyEvent.VK_H, MENU_MASK),
                this::showHome
        );
    }

    /**
     * Створює дію меню «Про програму».
     * @return налаштована дія меню
     */
    private Action aboutAction() {
        return action(
                "Про програму",
                "Відомості про програму та розробника",
                KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0),
                this::showAbout
        );
    }

    /**
     * Створює дію меню «Вихід».
     * @return налаштована дія меню
     */
    private Action exitAction() {
        return action(
                "Вихід",
                "Закрити застосунок",
                KeyStroke.getKeyStroke(KeyEvent.VK_Q, MENU_MASK),
                this::exit
        );
    }

    /**
     * Будує головне меню вікна.
     * @return рядок головного меню
     */
    private JMenuBar createMenuBar() {

        JMenu file = new JMenu("Файл");
        file.setMnemonic(KeyEvent.VK_F);
        file.add(new JMenuItem(createDatabaseAction()));
        file.add(new JMenuItem(loadDatabaseAction()));
        file.add(new JMenuItem(exportDatabaseAction()));
        file.addSeparator();
        file.add(new JMenuItem(exitAction()));

        JMenu navigation = new JMenu("Перехід");
        navigation.setMnemonic(KeyEvent.VK_P);
        navigation.add(new JMenuItem(homeAction()));

        JMenu help = new JMenu("Довідка");
        help.setMnemonic(KeyEvent.VK_D);
        help.add(new JMenuItem(aboutAction()));

        JMenuBar bar = new JMenuBar();
        bar.add(file);
        bar.add(navigation);
        bar.add(help);

        return bar;
    }

    /**
     * Будує нижній рядок вікна з написом про розробника й версію.
     * @return панель із відомостями про версію та розробника
     */
    private JPanel createStatusBar() {

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));

        JLabel supported = new JLabel("@supported by chuckchuck production, version 1.0.0");
        supported.setFont(supported.getFont().deriveFont(Font.ITALIC, 11f));
        supported.setForeground(new Color(0x8993A2));

        bar.add(supported, BorderLayout.CENTER);

        return bar;
    }

    /**
     * Створює дію меню з підказкою, гарячою клавішею й обробником.
     * @param name назва дії
     * @param tooltip текст спливної підказки
     * @param accelerator комбінація клавіш для виклику дії
     * @param body дія, яку потрібно виконати
     * @return налаштована дія меню
     */
    private Action action(String name, String tooltip, KeyStroke accelerator, Runnable body) {
        AbstractAction action = new AbstractAction(name) {
            /**
             * Виконує дію, прив’язану до команди меню.
             * @param e подія, яка викликала обробник
             */
            @Override
            public void actionPerformed(ActionEvent e) {
                body.run();
            }
        };

        action.putValue(Action.SHORT_DESCRIPTION, tooltip);
        action.putValue(Action.ACCELERATOR_KEY, accelerator);

        return action;
    }

    /**
     * Відкриває вибраний екран та оновлює його дані.
     * @param screen екран для відкриття
     */
    private void openScreen(Screen screen) {
        if (context.getDatabase().isClosed()) {
            Dialogs.warn(this, "Спершу створіть або завантажте базу даних.");
            return;
        }

        JPanel panel = screens.computeIfAbsent(screen, this::registerScreen);

        if (panel instanceof Screen.View view) {
            view.onShow();
        }
        cardLayout.show(cards, screen.name());
    }

    /**
     * Створює екран та додає його до контейнера навігації.
     * @param screen екран для створення
     * @return створена панель або null
     */
    private JPanel registerScreen(Screen screen) {
        JPanel panel = createScreenPanel(screen);
        cards.add(panel, screen.name());
        return panel;
    }

    /**
     * Створює екран і передає йому потрібні сервіси.
     * @param screen екран застосунку
     * @return панель вибраного екрана
     */
    private JPanel createScreenPanel(Screen screen) {
        return switch (screen) {
            case FUEL_TYPES -> new FuelTypeTablePanel(
                    this,
                    context.getFuelTypes()
            );
            case SUPPLY_CONTRACTS -> new SupplyContractTablePanel(
                    this,
                    context.getContracts(),
                    context.getSuppliers(),
                    context.getFuelTypes()
            );
            case SUPPLIERS -> new FuelSupplierTablePanel(
                    this,
                    context.getSuppliers()
            );
            case FUEL_STATEMENT -> new FuelStatementPanel(
                    this,
                    context.getTripLogs()
            );
            case ROUTES -> new RouteTablePanel(
                    this,
                    context.getRoutes()
            );
            case TRIP_LOGS -> new TripLogTablePanel(
                    this,
                    context.getTripLogs(),
                    context.getBuses(),
                    context.getDrivers(),
                    context.getRoutes(),
                    context.getCoefficients()
            );
            case COEFFICIENTS -> new AdjustmentCoefficientTablePanel(
                    this,
                    context.getCoefficients()
            );
            case FUEL_TANKS -> new FuelTankTablePanel(
                    this,
                    context.getTanks(),
                    context.getFuelTypes(),
                    context.getTankBalances()
            );
            case FUEL_DELIVERIES -> new FuelDeliveryTablePanel(
                    this,
                    context.getFuelOperations(),
                    context.getContracts(),
                    context.getTanks()
            );
            case FUEL_DISPENSES -> new FuelDispenseTablePanel(
                    this,
                    context.getFuelOperations(),
                    context.getTanks(),
                    context.getTripLogs()
            );
            case BUS_MODELS -> new BusModelTablePanel(
                    this,
                    context.getBusModels(),
                    context.getFuelTypes()
            );
            case BUSES -> new BusTablePanel(
                    this,
                    context.getBuses(),
                    context.getBusModels(),
                    context.getTripLogs()
            );
            case DRIVERS -> new DriverTablePanel(
                    this,
                    context.getDrivers(),
                    context.getBuses()
            );
            case INVENTORIES -> new TankInventoryTablePanel(
                    this,
                    context.getTanks(),
                    context.getTankInventories(),
                    context.getTankBalances()
            );
            case WRITEOFF_REPORTS -> new WriteoffReportTablePanel(
                    this,
                    context.getActs()
            );
            case OVERSPEND_REPORTS -> new OverspendReportTablePanel(
                    this,
                    context.getActs(),
                    context.getSettings()
            );
        };
    }

    /**
     * Виконує операцію відкриття бази даних та оновлює стан головного вікна.
     * @param operation операція з базою даних
     * @param message повідомлення про успішне виконання
     */
    private void executeDatabaseOpen(Runnable operation, String message) {
        try {
            operation.run();
            onDatabaseOpened();
            Dialogs.info(this, message);
        } catch (RuntimeException e) {
            Dialogs.showFailure(this, e);
        }
    }

    /**
     * Створює нову базу даних у вибраному файлі.
     */
    private void createDatabase() {
        Path path = Dialogs.chooseDatabaseToSave(this, "Створення бази даних");
        if (path == null) {
            return;
        }
        if (Files.exists(path)) {
            Dialogs.warn(this, "Файл «" + path.getFileName() + "» уже існує. Оберіть інше ім'я.");
            return;
        }
        executeDatabaseOpen(() -> context.getDatabase().create(path),
                "Базу даних створено: " + path.getFileName());
    }

    /**
     * Відкриває наявну базу даних.
     */
    private void loadDatabase() {
        Path path = Dialogs.chooseDatabaseToOpen(this);
        if (path == null) {
            return;
        }
        executeDatabaseOpen(() -> context.getDatabase().open(path),
                "Базу даних завантажено: " + path.getFileName());
    }

    /**
     * Копіює відкриту базу даних у файл, який обирає користувач.
     */
    private void exportDatabase() {
        if (context.getDatabase().isClosed()) {
            Dialogs.warn(this, "Немає відкритої бази даних для вивантаження.");
            return;
        }

        Path target = Dialogs.chooseDatabaseToSave(this, "Вивантаження бази даних");

        if (target == null) {
            return;
        }

        if (Files.exists(target) && Dialogs.confirm(
                this,
                "Файл «" + target.getFileName() + "» уже існує. Перезаписати його?")
        ) {
            return;
        }

        try {
            context.getDatabase().copyTo(target);
            Dialogs.info(this, "Копію бази даних збережено: " + target.getFileName());
        } catch (RuntimeException e) {
            Dialogs.showFailure(this, e);
        }
    }

    /**
     * Показує діалог «Про програму».
     */
    private void showAbout() {
        new AboutDialog(this).setVisible(true);
    }

    /**
     * Закриває підключення до бази й завершує застосунок.
     */
    private void exit() {
        context.close();
        dispose();
        System.exit(0);
    }

    /**
     * Вмикає кнопки головного меню й показує його після відкриття бази.
     */
    private void onDatabaseOpened() {
        homePanel.setDatabaseOpen(true);
        showHome();
    }

    /**
     * Клас призначений для показу відомостей про застосунок.
     */
    private static final class AboutDialog extends JDialog {

        private static final String PROGRAM_NAME = "Курсовий проєкт";
        private static final String VERSION = "Версія 1.0.0";
        private static final String DEVELOPER_NAME = "Тимченко Микита Сергійович";
        private static final String GROUP = "Група 6.04.122.010.24.1";
        private static final String TOPIC = "Розроблення програмної системи для роботи з даними про витрати "
                + "палива автобази (Тема №22)";
        private static final String PHOTO_RESOURCE = "/image.png";
        private static final int PHOTO_WIDTH = 150;
        private static final int PHOTO_HEIGHT = 190;

        /**
         * Створює діалог.
         * @param owner вікно-власник
         */
        public AboutDialog(Window owner) {

            super(owner, "Про розробника", ModalityType.APPLICATION_MODAL);

            JPanel info = new JPanel(new GridLayout(0, 1, 0, 6));
            JLabel title = new JLabel(PROGRAM_NAME);

            title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));

            info.add(title);
            info.add(new JLabel(VERSION));
            info.add(new JLabel("Розробник:"));

            JLabel name = new JLabel(DEVELOPER_NAME);

            name.setFont(name.getFont().deriveFont(Font.BOLD));

            info.add(name);
            info.add(new JLabel(GROUP));
            info.add(new JLabel(TOPIC));

            JPanel content = new JPanel(new BorderLayout(20, 0));

            content.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));
            content.add(createPhotoLabel(), BorderLayout.WEST);
            content.add(info, BorderLayout.CENTER);

            JButton close = ButtonStyles.apply(new JButton("Закрити"), ButtonStyles.PURPLE);

            close.setToolTipText("Закрити вікно");
            close.addActionListener(_ -> dispose());

            JPanel bottom = new JPanel();

            bottom.add(ButtonStyles.withShadow(close));

            setLayout(new BorderLayout());

            add(content, BorderLayout.CENTER);
            add(bottom, BorderLayout.SOUTH);

            getRootPane().setDefaultButton(close);

            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setResizable(false);
            setSize(new Dimension(900, 330));
            setLocationRelativeTo(owner);
        }

        /**
         * Завантажує фото з ресурсів; якщо його немає, показує напис «Фото».
         * @return компонент із фотографією або написом «Фото»
         */
        private JLabel createPhotoLabel() {

            JLabel label = new JLabel("Фото", SwingConstants.CENTER);
            label.setPreferredSize(new Dimension(PHOTO_WIDTH, PHOTO_HEIGHT));
            label.setBorder(BorderFactory.createLineBorder(Color.GRAY));

            try (InputStream in = AboutDialog.class.getResourceAsStream(PHOTO_RESOURCE)) {
                if (in != null) {
                    Image image = ImageIO.read(in);
                    if (image != null) {
                        label.setText(null);
                        label.setIcon(new ImageIcon(image.getScaledInstance(
                                PHOTO_WIDTH,
                                PHOTO_HEIGHT,
                                Image.SCALE_SMOOTH)
                        ));
                    }
                }
            } catch (IOException ignored) {
            }
            return label;
        }
    }
}