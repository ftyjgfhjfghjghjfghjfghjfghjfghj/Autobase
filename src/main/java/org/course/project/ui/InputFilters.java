
package org.course.project.ui;
import org.course.project.util.InputValidator;
import org.course.project.util.InputValidator.TextType;
import org.course.project.util.Limits;

import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import java.util.regex.Pattern;
import java.util.function.Predicate;

/**
 * Клас призначений для обмеження введення тексту у полях
 * відповідно до заданих форматів і виконання дій після зміни вмісту текстового поля.
 */
public final class InputFilters {

    private static final Pattern DATE_PATTERN =
            Pattern.compile("\\d{0,2}(\\.\\d{0,2}(\\.\\d{0,4})?)?");
    private static final Pattern TIME_PATTERN =
            Pattern.compile("\\d{0,2}(:\\d{0,2})?");

    /**
     * Закриває доступ до конструктора класу статичних фільтрів.
     */
    private InputFilters() {
    }

    /**
     * Обмежує введення дробового числа зі стандартною кількістю десяткових знаків.
     * @param field текстове поле
     * @param maxIntegerDigits максимальна кількість цифр до коми
     * @param allowNegative ознака допустимості від'ємних чисел
     */
    public static void decimal(JTextField field, int maxIntegerDigits, boolean allowNegative) {
        decimal(field, maxIntegerDigits, Limits.MAX_DECIMALS, allowNegative);
    }

    /**
     * Обмежує введення дробового числа кількістю цифр до та після роздільника.
     * @param field текстове поле
     * @param intDigits кількість цифр до роздільника
     * @param fracDigits кількість цифр після роздільника
     * @param allowNegative дозвіл від'ємного значення
     * @throws IllegalArgumentException якщо параметри кількості цифр некоректні
     */
    public static void decimal(JTextField field, int intDigits, int fracDigits, boolean allowNegative) {
        if (intDigits < 1 || fracDigits < 0) {
            throw new IllegalArgumentException("Некоректне обмеження кількості цифр.");
        }

        String sign = allowNegative ? "-?" : "";
        Pattern pattern = Pattern.compile(
                sign + "\\d{0," + intDigits + "}([.,]\\d{0," + fracDigits + "})?"
        );
        install(field, pattern);
    }

    /**
     * Дозволяє вводити лише цифри й обмежує їхню кількість.
     * @param field текстове поле
     * @param maxDigits максимальна кількість цифр
     * @throws IllegalArgumentException якщо максимальна кількість цифр менша за один
     */
    public static void integer(JTextField field, int maxDigits) {
        if (maxDigits < 1) {
            throw new IllegalArgumentException("Кількість цифр має бути не меншою за 1.");
        }
        install(field, Pattern.compile("\\d{0," + maxDigits + "}"));
    }

    /**
     * Обмежує введення тексту відповідно до категорії поля та максимальної кількості символів.
     * @param field текстове поле
     * @param type категорія текстового поля
     * @param maxLength максимальна довжина тексту
     */
    public static void text(JTextComponent field, TextType type, int maxLength) {
        install(field, value ->
                value.length() <= maxLength && type.acceptsInput(value)
        );
    }

    /**
     * Обмежує введення символами дати у форматі дд.мм.рррр.
     * @param field текстове поле
     */
    public static void date(JTextField field) {
        install(field, DATE_PATTERN);
    }

    /**
     * Обмежує введення символами часу у форматі гг:хх.
     * @param field текстове поле
     */
    public static void time(JTextField field) {
        install(field, TIME_PATTERN);
    }

    /**
     * Обмежує введення відповідно до формату структурованого текстового поля.
     * @param field текстове поле
     * @param type формат текстового поля
     */
    public static void format(JTextField field, InputValidator.FormatType type) {
        install(field, type::acceptsInput);
    }

    /**
     * Реєструє дію, яка виконується після зміни тексту компонента.
     * @param field текстове поле
     * @param action дія, що виконується після вставлення, видалення або зміни тексту
     */
    public static void onTextChange(JTextComponent field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {

            /**
             * Виконує зареєстровану дію після вставлення тексту.
             * @param event подія зміни документа
             */
            @Override
            public void insertUpdate(DocumentEvent event) {
                action.run();
            }

            /**
             * Виконує зареєстровану дію після видалення тексту.
             * @param event подія зміни документа
             */
            @Override
            public void removeUpdate(DocumentEvent event) {
                action.run();
            }

            /**
             * Виконує зареєстровану дію після зміни атрибутів документа.
             * @param event подія зміни документа
             */
            @Override
            public void changedUpdate(DocumentEvent event) {
                action.run();
            }
        });
    }

    /**
     * Встановлює фільтр введення на основі регулярного виразу.
     * @param field текстове поле
     * @param allowed шаблон допустимого значення
     */
    private static void install(JTextField field, Pattern allowed) {
        install(field, value -> allowed.matcher(value).matches());
    }

    /**
     * Встановлює фільтр введення на основі заданої умови.
     * @param field текстове поле
     * @param allowed умова допустимості значення
     */
    private static void install(JTextComponent field, Predicate<String> allowed) {
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {

            /**
             * Передає вставлений текст на перевірку фільтра перед зміною документа.
             * @param fb доступ до документа для внесення дозволеної зміни
             * @param offset позиція початку зміни
             * @param text текст для обробки
             * @param attrs атрибути вставленого тексту
             * @throws BadLocationException якщо документ не може виконати вставлення у вказаній позиції
             */
            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                    throws BadLocationException {
                replace(fb, offset, 0, text, attrs);
            }

            /**
             * Замінює фрагмент лише тоді, коли весь отриманий текст відповідає умові фільтра.
             * @param fb доступ до документа для внесення дозволеної зміни
             * @param offset позиція початку зміни
             * @param length кількість символів, які потрібно замінити
             * @param text текст для обробки
             * @param attrs атрибути вставленого тексту
             * @throws BadLocationException якщо документ не може замінити вказаний фрагмент
             */
            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {

                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String insert = text == null ? "" : text;
                String result = current.substring(0, offset)
                        + insert
                        + current.substring(offset + length);

                if (allowed.test(result)) {
                    super.replace(fb, offset, length, insert, attrs);
                }
            }
        });
    }
}