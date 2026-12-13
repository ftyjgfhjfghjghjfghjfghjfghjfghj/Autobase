package org.course.project.util;

import org.course.project.exceptions.ValidationException;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Клас призначений для перевірки й розбору введених користувачем значень:
 * формати текстових полів, числа з обмеженням діапазону та кількості знаків після коми, дати, обов'язковість полів.
 * Усі помилки повідомляються через {@link ValidationException} з поясненням.
 */
public final class InputValidator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATE_PARSER =
            DateTimeFormatter.ofPattern("d.M.uuuu").withResolverStyle(ResolverStyle.STRICT);

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private static final String LETTERS = "A-Za-zА-ЩЬЮЯЄІЇҐа-щьюяєіїґ";
    private static final Pattern DECIMAL = Pattern.compile("[+-]?\\d{1,12}([.,]\\d+)?");
    private static final Pattern INTEGER = Pattern.compile("[+-]?\\d{1,9}");

    private static final int ELEVEN = 11;
    private static final int TWELVE = 12;
    private static final int FOURTEEN = 14;

    /**
     * Забороняє створення екземплярів.
     */
    private InputValidator() {
    }

    /**
     * Розбирає обов'язкову дату у форматі дд.мм.рррр.
     * @param text введений текст
     * @param fieldName назва поля для повідомлення
     * @return дата
     * @throws ValidationException якщо текст порожній, не є датою або дата раніша за мінімальну
     */
    public static LocalDate parseDate(String text, String fieldName) {
        requireNotBlank(text, fieldName);
        LocalDate date;
        try {
            date = LocalDate.parse(text.trim(), DATE_PARSER);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Значення поля '" + fieldName + "' має бути датою у форматі дд.мм.рррр.");
        }
        requireNotBeforeMinDate(date, fieldName);
        return date;
    }

    /**
     * Розбирає необов'язкову дату.
     * @param text введений текст
     * @param fieldName назва поля для повідомлення
     * @return дата або {@code null}, якщо текст порожній
     * @throws ValidationException якщо текст непорожній, але не є коректною датою
     */
    public static LocalDate parseOptionalDate(String text, String fieldName) {
        return text == null || text.isBlank() ? null : parseDate(text, fieldName);
    }

    /**
     * Форматує дату як дд.мм.рррр.
     * @param date дата або {@code null}
     * @return текст дати або порожній рядок
     */
    public static String formatDate(LocalDate date) {
        return date == null ? "" : date.format(DATE_FORMAT);
    }

    /**
     * Перевіряє, що дата не раніша за мінімально допустиму {@link Limits#MIN_DATE}.
     * @param date дата (null пропускається)
     * @param fieldName назва поля для повідомлення
     * @throws ValidationException якщо дата занадто рання
     */
    public static void requireNotBeforeMinDate(LocalDate date, String fieldName) {
        if (date != null && date.isBefore(Limits.MIN_DATE)) {
            throw new ValidationException(
                    "Дата в полі '" + fieldName + "' не може бути раніше за "
                    + Limits.MIN_DATE.format(DATE_FORMAT) + "."
            );
        }
    }

    /**
     * Розбирає час у форматі ГГ:ХХ.
     * @param text введений текст — значення часу
     * @param fieldName назва поля — використовується у повідомленні про помилку
     * @return час розібране значення LocalTime
     * @throws ValidationException якщо текст порожній або має неправильний формат
     */
    public static LocalTime parseTime(String text, String fieldName) {
        requireNotBlank(text, fieldName);

        try {
            return LocalTime.parse(text.trim(), TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new ValidationException(
                    "Значення поля '" + fieldName + "' має бути у форматі ГГ:ХХ, наприклад 08:30."
            );
        }
    }

    /**
     * Перевіряє, що дата не в майбутньому.
     * @param date дата
     * @param fieldName назва поля для повідомлення
     * @throws ValidationException якщо дата пізніша за сьогодні
     */
    public static void requireNotInFuture(LocalDate date, String fieldName) {
        if (date.isAfter(LocalDate.now())) {
            throw new ValidationException("Дата в полі '" + fieldName + "' не може перебувати в майбутньому.");
        }
    }

    /**
     * Перевіряє період дії запису: кінець обов'язковий,
     * не раніший за початок і не пізніший за вказану кількість років від дня створення запису.
     * @param from початок дії
     * @param to кінець дії
     * @param createdAt день створення запису
     * @param maxYears максимальний строк дії, років
     * @param subject назва об'єкта у родовому відмінку (наприклад, «договору», «коефіцієнта»)
     * @throws ValidationException якщо період некоректний
     */
    public static void requireValidityTerm(
            LocalDate from,
            LocalDate to,
            LocalDate createdAt,
            int maxYears,
            String subject
    ) {
        requireNotNull(from, "Діє з");
        requireNotBeforeMinDate(from, "Діє з");

        if (to == null) {
            throw new ValidationException(
                    "Вкажіть дату в полі 'Діє до': термін дії "
                            + subject
                            + " не може бути довшим за "
                            + yearsLabel(maxYears)
                            + "."
            );
        }

        requireNotBeforeMinDate(to, "Діє до");

        if (to.isBefore(from)) {
            throw new ValidationException("Дата завершення дії не може бути ранішою за дату початку.");
        }

        LocalDate latest = createdAt.plusYears(maxYears);

        if (to.isAfter(latest)) {
            throw new ValidationException(String.format(
                    "Термін дії %s не може бути довшим за %s з дня створення запису "
                            + "(створено %s, тож дата в полі 'Діє до' — не пізніше %s).",
                    subject,
                    yearsLabel(maxYears),
                    createdAt.format(DATE_FORMAT),
                    latest.format(DATE_FORMAT)
            ));
        }
    }

    /**
     * Порівнює два тексти без урахування регістру та зайвих пробілів.
     * @param a перший текст
     * @param b другий текст
     * @return {@code true}, якщо тексти збігаються після нормалізації
     */
    public static boolean sameText(String a, String b) {
        return normalizeText(a).equals(normalizeText(b));
    }

    /**
     * Видаляє зайві пробіли та переводить текст у нижній регістр.
     * @param value текст для нормалізації
     * @return нормалізований текст або порожній рядок для {@code null}
     */
    public static String normalizeText(String value) {
        return value == null
                ? ""
                : value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /**
     * Перевіряє, що значення задано.
     * @param value значення
     * @param fieldName назва поля для повідомлення
     * @throws ValidationException якщо значення {@code null}
     */
    public static void requireNotNull(Object value, String fieldName) {
        if (value == null) {
            throw new ValidationException("Значення поля '" + fieldName + "' обов'язкове.");
        }
    }

    /**
     * Перевіряє, що текст не порожній.
     * @param value текст
     * @param fieldName назва поля для повідомлення
     * @throws ValidationException якщо текст {@code null} або складається з пробілів
     */
    public static void requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Значення поля '" + fieldName + "' не може бути порожнім");
        }
    }

    /**
     * Перевіряє, що число більше за нуль.
     * @param value число
     * @param fieldName назва поля для повідомлення
     * @throws ValidationException якщо число не додатне
     */
    public static void requirePositive(double value, String fieldName) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new ValidationException("Значення поля '" + fieldName + "' має бути більшим за 0.");
        }
    }

    /**
     * Перевіряє, що число не від'ємне.
     * @param value число
     * @param fieldName назва поля для повідомлення
     * @throws ValidationException якщо число від'ємне
     */
    public static void requireNonNegative(double value, String fieldName) {
        if (!Double.isFinite(value) || value < 0) {
            throw new ValidationException("Значення поля '" + fieldName + "' не може бути від'ємним.");
        }
    }

    /**
     * Перевіряє максимальну довжину тексту.
     * @param value текст
     * @param max найбільша допустима довжина
     * @param fieldName назва поля для повідомлення
     * @throws ValidationException якщо текст задовгий
     */
    public static void requireMaxLength(String value, int max, String fieldName) {
        if (value != null && value.length() > max) {
            throw new ValidationException("Значення поля '" + fieldName
                    + "' не може бути довшим за " + max + " символів.");
        }
    }

    /**
     * Перевіряє, що рік у заданих межах.
     * @param year рік
     * @param min найменший допустимий рік
     * @param max найбільший допустимий рік
     * @param fieldName назва поля для повідомлення
     * @throws ValidationException якщо рік поза межами
     */
    public static void requireYearBetween(int year, int min, int max, String fieldName) {
        if (year < min || year > max) {
            throw new ValidationException("Рік у полі '" + fieldName + "' має бути від " + min + " до " + max + ".");
        }
    }

    /**
     * Перевіряє код ЄДРПОУ: рівно 8 цифр.
     * @param value код
     * @throws ValidationException якщо формат неправильний
     */
    public static void requireEDRPOU(String value) {
        requireMatches(value, FormatType.EDRPOU.pattern,
                "Значення поля 'ЄДРПОУ' має містити рівно 8 цифр.");
    }

    /**
     * Перевіряє IBAN: «UA» і 27 цифр (29 символів).
     * @param value IBAN
     * @throws ValidationException якщо формат неправильний
     */
    public static void requireIBAN(String value) {
        requireMatches(value, FormatType.IBAN.pattern,
                "Значення поля 'IBAN' має починатися з UA "
                        + "і містити 27 цифр (усього 29 символів).");
    }

    /**
     * Перевіряє телефон у форматі +380XXXXXXXXX.
     * @param value телефон
     * @throws ValidationException якщо формат неправильний
     */
    public static void requirePhone(String value) {
        requireMatches(value, FormatType.PHONE.pattern,
                "Значення поля 'Телефон' має бути "
                        + "у форматі +380XXXXXXXXX.");
    }

    /**
     * Перевіряє державний номер у форматі AA1234BB.
     * @param value державний номер
     * @throws ValidationException якщо формат неправильний
     */
    public static void requirePlate(String value) {
        requireMatches(value, FormatType.PLATE.pattern,
                "Значення поля 'Держномер' має бути у форматі AA1234BB "
                        + "(дві латинські літери, чотири цифри, "
                        + "дві латинські літери).");
    }

    /**
     * Перевіряє номер посвідчення водія у форматі ABC000001.
     * @param value номер посвідчення
     * @throws ValidationException якщо формат неправильний
     */
    public static void requireLicenseNumber(String value) {
        requireMatches(value, FormatType.LICENSE.pattern,
                "Значення поля 'Номер посвідчення' має бути "
                        + "у форматі ABC000001 "
                        + "(три латинські літери і шість цифр).");
    }

    /**
     * Перевіряє номер накладної у форматі BILL-00000.
     * @param value номер накладної
     * @throws ValidationException якщо формат неправильний
     */
    public static void requireBillNumber(String value) {
        requireMatches(value, FormatType.BILL_NUMBER.pattern,
                "Номер накладної має бути у форматі BILL-00000.");
    }

    /**
     * Перевіряє номер маршруту у форматі ROUTE-0000.
     * @param value номер маршруту
     * @throws ValidationException якщо формат неправильний
     */
    public static void requireRouteNumber(String value) {
        requireMatches(value, FormatType.ROUTE_NUMBER.pattern,
                "Номер маршруту має бути у форматі ROUTE-0000.");
    }

    /**
     * Розбирає дробове число (крапка або кома як роздільник).
     * @param text введений текст
     * @param fieldName назва поля для повідомлення
     * @return число
     * @throws ValidationException якщо текст не є числом
     */
    public static double parseDouble(String text, String fieldName) {
        requireNotBlank(text, fieldName);
        String trimmed = text.trim();
        if (!DECIMAL.matcher(trimmed).matches()) {
            throw new ValidationException("Значення поля '" + fieldName + "' має бути числом (цифри, за потреби з "
                    + "крапкою або комою).");
        }
        double value = Double.parseDouble(trimmed.replace(',', '.'));
        if (!Double.isFinite(value)) {
            throw new ValidationException("Значення поля '" + fieldName + "' має бути скінченним числом.");
        }
        return value;
    }

    /**
     * Розбирає ціле число.
     * @param text введений текст
     * @param fieldName назва поля для повідомлення
     * @return число
     * @throws ValidationException якщо текст не є цілим числом
     */
    public static int parseInt(String text, String fieldName) {
        requireNotBlank(text, fieldName);
        String trimmed = text.trim();
        if (!INTEGER.matcher(trimmed).matches()) {
            throw new ValidationException("Значення поля '" + fieldName + "' має бути цілим числом.");
        }
        return Integer.parseInt(trimmed);
    }

    /**
     * Розбирає ціле число із заданого діапазону.
     * @param text введений текст
     * @param fieldName назва поля для повідомлення
     * @param min найменше допустиме значення
     * @param max найбільше допустиме значення
     * @return число
     * @throws ValidationException якщо текст не є цілим числом із діапазону
     */
    public static int parseIntInRange(String text, String fieldName, int min, int max) {
        int value = parseInt(text, fieldName);
        if (value < min || value > max) {
            throw new ValidationException("Значення поля '" + fieldName + "' має бути цілим числом від " + min
                    + " до " + max + ".");
        }
        return value;
    }

    /**
     * Розбирає додатне число не більше за максимум і з обмеженою кількістю знаків після коми.
     * @param text введений текст
     * @param fieldName назва поля для повідомлення
     * @param max найбільше допустиме значення
     * @param unit одиниця виміру для повідомлення (може бути порожньою)
     * @return число
     * @throws ValidationException якщо значення некоректне
     */
    public static double parsePositive(String text, String fieldName, double max, String unit) {
        double value = parseDouble(text, fieldName);
        requireDecimals(text, fieldName);
        if (value <= 0 || value > max) {
            throw new ValidationException("Значення поля '" + fieldName + "' має бути більшим за 0 і не більшим за "
                    + formatLimit(max) + suffix(unit) + ".");
        }
        return value;
    }

    /**
     * Розбирає невід'ємне число не більше за максимум і з обмеженою кількістю знаків після коми.
     * @param text введений текст
     * @param fieldName назва поля для повідомлення
     * @param max найбільше допустиме значення
     * @param unit одиниця виміру для повідомлення (може бути порожньою)
     * @return число
     * @throws ValidationException якщо значення некоректне
     */
    public static double parseNonNegative(String text, String fieldName, double max, String unit) {
        double value = parseDouble(text, fieldName);
        requireDecimals(text, fieldName);
        if (value < 0 || value > max) {
            throw new ValidationException("Значення поля '" + fieldName + "' має бути від 0 до "
                    + formatLimit(max) + suffix(unit) + ".");
        }
        return value;
    }

    /**
     * Розбирає число із заданого діапазону й з обмеженою кількістю знаків після коми.
     * @param text введений текст
     * @param fieldName назва поля для повідомлення
     * @param min найменше допустиме значення
     * @param max найбільше допустиме значення
     * @param unit одиниця виміру для повідомлення (може бути порожньою)
     * @return число
     * @throws ValidationException якщо значення некоректне
     */
    public static double parseInRange(String text, String fieldName, double min, double max, String unit) {
        double value = parseDouble(text, fieldName);
        requireDecimals(text, fieldName);
        if (value < min || value > max) {
            throw new ValidationException("Значення поля '" + fieldName + "' має бути від " + formatLimit(min)
                    + " до " + formatLimit(max) + suffix(unit) + ".");
        }
        return value;
    }

    /**
     * Перевіряє, що число не перевищує максимум.
     * @param value число
     * @param max найбільше допустиме значення
     * @param fieldName назва поля для повідомлення
     * @param unit одиниця виміру для повідомлення (може бути порожньою)
     * @throws ValidationException якщо число перевищує максимум
     */
    public static void requireAtMost(double value, double max, String fieldName, String unit) {
        if (!Double.isFinite(value) || value > max) {
            throw new ValidationException("Значення поля '" + fieldName + "' не може перевищувати "
                    + formatLimit(max) + suffix(unit) + ".");
        }
    }

    /**
     * Нормалізує державний номер: прибирає пробіли й дефіси, переводить у верхній регістр.
     * @param value введений номер
     * @return нормалізований номер
     */
    public static String normalizePlate(String value) {
        return value == null ? "" : value.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    /**
     * Нормалізує номер посвідчення за тими самими правилами, що й державний номер.
     * @param value введений номер
     * @return нормалізований номер
     */
    public static String normalizeLicenseNumber(String value) {
        return normalizePlate(value);
    }

    /**
     * Нормалізує телефон: прибирає пробіли, дужки й дефіси.
     * @param value введений телефон
     * @return нормалізований телефон
     */
    public static String normalizePhone(String value) {
        return value == null ? "" : value.replaceAll("[\\s()-]", "");
    }

    /**
     * Нормалізує IBAN: прибирає пробіли, переводить у верхній регістр.
     * @param value введений IBAN
     * @return нормалізований IBAN
     */
    public static String normalizeIBAN(String value) {
        return value == null ? "" : value.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
    }

    /**
     * Перевіряє значення за RegEx.
     * @param value значення для обробки
     * @param pattern регулярний вираз для перевірки
     * @param message текст повідомлення про помилку
     * @throws ValidationException якщо значення не відповідає шаблону
     */
    private static void requireMatches(String value, Pattern pattern, String message) {
        if (value == null || !pattern.matcher(value).matches()) {
            throw new ValidationException(message);
        }
    }

    /**
     * Перевіряє кількість знаків після коми у введеному тексті.
     * @param text текст для обробки
     * @param fieldName назва поля в повідомленні про помилку
     * @throws ValidationException якщо перевищено допустиму кількість десяткових знаків
     */
    private static void requireDecimals(String text, String fieldName) {
        String t = text.trim().replace(',', '.');
        int dot = t.indexOf('.');
        if (dot >= 0 && t.length() - dot - 1 > Limits.MAX_DECIMALS) {
            throw new ValidationException("Значення поля '" + fieldName + "' може мати не більше "
                    + Limits.MAX_DECIMALS + " знаків після коми.");
        }
    }

    /**
     * Підбирає правильну форму слова «рік» для числа.
     * @param years кількість років
     * @return кількість із правильною формою слова «рік»
     */
    private static String yearsLabel(int years) {
        int mod10 = years % 10;
        int mod100 = years % 100;
        String word = mod10 == 1 && mod100 != ELEVEN ? "рік"
                : mod10 >= 2 && mod10 <= 4 && (mod100 < TWELVE || mod100 > FOURTEEN) ? "роки" : "років";
        return years + " " + word;
    }

    /**
     * Додає до одиниці виміру пробіл або повертає порожній рядок.
     * @param unit позначення одиниці вимірювання
     * @return одиниця з початковим пробілом або порожній рядок
     */
    private static String suffix(String unit) {
        return unit == null || unit.isBlank() ? "" : " " + unit;
    }

    /**
     * Форматує межу значення з пробілом у розрядах і комою.
     * @param value значення для обробки
     * @return число з групуванням розрядів і десятковою комою
     */
    private static String formatLimit(double value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('\u00A0');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.##", symbols).format(value);
    }

    /**
     * Перелічуваний тип призначений для визначення форматів текстових полів та допустимих символів.
     */
    public enum TextType {

        NAME(
                "(?=.*[" + LETTERS + "])[" + LETTERS + "0-9 ._'’\\-]+",
                "[" + LETTERS + "0-9 ._'’\\-]*",
                "назва повинна містити українські або англійські літери"
        ),

        PERSON_NAME(
                "[" + LETTERS + "]+(?:['’\\-][" + LETTERS + "]+)*"
                        + "(?: +[" + LETTERS + "]+(?:['’\\-]["
                        + LETTERS + "]+)*){1,2}",
                "[" + LETTERS + " '’\\-]*",
                "ПІБ повинно складатися з двох або трьох слів"
        ),

        LOCATION(
                "(?=.*[" + LETTERS + "])[" + LETTERS + "0-9 .,/'’()\\-]+",
                "[" + LETTERS + "0-9 .,/'’()\\-]*",
                "некоректна назва населеного пункту або адреси"
        ),

        ORGANIZATION(
                "(?=.*[" + LETTERS + "])[" + LETTERS
                        + "0-9 .,'’\"«»()&\\-]+",
                "[" + LETTERS + "0-9 .,'’\"«»()&\\-]*",
                "некоректна назва організації"
        ),

        DESCRIPTION(
                "(?=.*[" + LETTERS + "])[" + LETTERS
                        + "0-9 .,:;!?%+/'’\"«»()\\-]+",
                "[" + LETTERS + "0-9 .,:;!?%+/'’\"«»()\\-]*",
                "текст містить недопустимі символи або не містить літер"
        );

        private final Pattern pattern;
        private final Pattern inputPattern;
        private final String description;

        /**
         * Створює категорію текстового поля.
         * @param regex формат остаточного значення
         * @param inputRegex формат проміжного значення
         * @param description опис обмеження
         */
        TextType(String regex, String inputRegex, String description) {
            this.pattern = Pattern.compile(regex);
            this.inputPattern = Pattern.compile(inputRegex);
            this.description = description;
        }

        /**
         * Перевіряє допустимість тексту під час введення.
         * @param value текстове значення
         * @return true, якщо введення дозволено
         */
        public boolean acceptsInput(String value) {
            return value != null
                    && inputPattern.matcher(value).matches();
        }
    }

    /**
     * Перевіряє текстове значення відповідно до заданого формату та максимальної довжини.
     * @param value текстове значення
     * @param type категорія текстового поля
     * @param maxLength максимальна довжина
     * @param fieldName назва поля
     * @throws ValidationException якщо значення некоректне
     */
    public static void requireText(String value, TextType type, int maxLength, String fieldName) {
        requireNotBlank(value, fieldName);
        requireMaxLength(value, maxLength, fieldName);

        if (!type.pattern.matcher(value).matches()) {
            throw new ValidationException(
                    "Поле «" + fieldName + "»: " + type.description + ".");
        }
    }

    /**
     * Перелічуваний тип призначений для визначення форматів структурованих текстових полів.
     */
    public enum FormatType {
        EDRPOU("^[0-9]{8}$", "^[0-9]{0,8}$"),
        IBAN("UA\\d{27}", "(?i)U?A?\\d{0,27}"),
        PHONE("\\+380\\d{9}", "(?:\\+(?:3(?:8(?:0\\d{0,9})?)?)?)?"),
        PLATE("[A-Z]{2}\\d{4}[A-Z]{2}", "[A-Za-z0-9]{0,8}"),
        LICENSE("[A-Z]{3}\\d{6}", "[A-Za-z0-9]{0,9}"),
        BILL_NUMBER("BILL-\\d{5}", "(?i)(?:B(?:I(?:L(?:L(?:-\\d{0,5})?)?)?)?)?"),
        ROUTE_NUMBER("ROUTE-\\d{4}", "(?i)(?:R(?:O(?:U(?:T(?:E(?:-\\d{0,4})?)?)?)?)?)?");

        private final Pattern pattern;
        private final Pattern inputPattern;

        /**
         * Створює формат структурованого поля.
         * @param regex формат остаточного значення
         * @param inputRegex формат проміжного значення
         */
        FormatType(String regex, String inputRegex) {
            this.pattern = Pattern.compile(regex);
            this.inputPattern = Pattern.compile(inputRegex);
        }

        /**
         * Перевіряє допустимість проміжного значення.
         * @param value текстове значення
         * @return true, якщо введення дозволено
         */
        public boolean acceptsInput(String value) {
            return value != null && inputPattern.matcher(value).matches();
        }
    }
}