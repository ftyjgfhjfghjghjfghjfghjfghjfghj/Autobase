package org.course.project.ui;

/**
 * Екрани застосунку: назва в меню, група меню та контракти навігації між головним вікном і екранами.
 */
public enum Screen {

    BUSES("Автобуси", Group.REFERENCE),
    BUS_MODELS("Характеристики автобусів", Group.REFERENCE),
    COEFFICIENTS("Коригуючі коефіцієнти", Group.REFERENCE),
    DRIVERS("Водії", Group.REFERENCE),
    FUEL_DELIVERIES("Надходження палива", Group.OPERATIONAL),
    FUEL_DISPENSES("Видачі палива", Group.OPERATIONAL),
    FUEL_STATEMENT("Відомість по витратах палива автобази", Group.SUMMARY),
    FUEL_TANKS("Резервуари палива", Group.REFERENCE),
    FUEL_TYPES("Паливо", Group.REFERENCE),
    INVENTORIES("Інвентаризація резервуарів", Group.SUMMARY),
    OVERSPEND_REPORTS("Акти перевитрат палива", Group.OPERATIONAL),
    ROUTES("Маршрути", Group.REFERENCE),
    SUPPLIERS("Постачальники", Group.REFERENCE),
    SUPPLY_CONTRACTS("Договори на постачання", Group.REFERENCE),
    TRIP_LOGS("Подорожні листи", Group.OPERATIONAL),
    WRITEOFF_REPORTS("Акти списання палива", Group.OPERATIONAL);

    private final String title;
    private final Group group;
    /**
     * Задає назву екрана та групу меню.
     * @param title заголовок для відображення
     * @param group група екранів у меню
     */
    Screen(String title, Group group) {
        this.title = title;
        this.group = group;
    }
    /**
     * Повертає назву для показу в меню.
     * @return назва екрана в меню та заголовку
     */
    public String getTitle() {
        return title;
    }
    /**
     * Повертає групу екрана в головному меню.
     * @return група, до якої належить екран
     */
    public Group getGroup() {
        return group;
    }
    /**
     * Група екранів у головному меню.
     */
    public enum Group {

        REFERENCE("Довідники"),
        OPERATIONAL("Оперативна інформація"),
        SUMMARY("Підсумкова інформація");

        private final String title;
        /**
         * Задає назву групи меню.
         * @param title заголовок для відображення
         */
        Group(String title) {
            this.title = title;
        }

        /**
         * Повертає назву для показу в меню.
         * @return назва для меню
         */
        public String getTitle() {
            return title;
        }
    }

    /**
     * Інтерфейс призначений для оновлення даних екрана перед його відображенням.
     */
    @FunctionalInterface
    public interface View {
        /**
         * Оновлює дані перед показом екрана.
         */
        void onShow();
    }

    /**
     * Інтерфейс призначений для навігації між екраном та головним меню.
     */
    @FunctionalInterface
    public interface Navigator {
        /**
         * Показує головне меню.
         */
        void showHome();
    }
}