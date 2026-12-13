package org.course.project.ui.styles;

import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.InputStream;

/**
 * Клас призначений для стилізації кнопок за допомогою бібліотеки FlatLaf: від форми, розміру та кольорів до тіней.
 */
public final class ButtonStyles {

    public static final Color GREEN = new Color(0x4C, 0xC4, 0x80);
    public static final Color RED = new Color(0xE4, 0x6F, 0x6B);
    public static final Color YELLOW = new Color(0xEB, 0xB9, 0x2D);
    public static final Color PURPLE = new Color(0xC6, 0x67, 0xD9);

    public static final int ARC = 20;
    private static final float FONT_SIZE = 14f;
    private static final int BLUR = 5;
    private static final int OFFSET_X = -2;
    private static final int OFFSET_Y = 2;
    private static final Font BASE_FONT = loadBaseFont();

    /**
     * Забороняє створення екземплярів.
     */
    private ButtonStyles() {
    }

    /**
     * Створює стилізовану кнопку з підказкою та обробником дії.
     * @param text текст кнопки
     * @param tooltip текст підказки
     * @param color колір кнопки
     * @param action дія при натисканні
     * @return створена кнопка
     */
    public static JButton createButton(String text, String tooltip, Color color, Runnable action) {
        JButton button = apply(new JButton(text), color);
        button.setToolTipText(tooltip);
        button.addActionListener(_ -> action.run());
        return button;
    }

    /**
     * Оформлює кнопку кольором зі стандартними розміром шрифту та заокругленням.
     * @param button кнопка
     * @param color колір кнопки
     * @return {@code apply}- стилізована кнопка
     */
    public static JButton apply(JButton button, Color color) {
        return apply(button, color, ARC, FONT_SIZE);
    }

    /**
     * Оформлює кнопку: колір, заокруглення, шрифт, відступи та реакція на наведення й натискання.
     * @param button кнопка
     * @param color колір кнопки
     * @param arc радіус заокруглення
     * @param fontSize розмір шрифту
     * @return {@code apply}- стилізована кнопка
     */
    public static JButton apply(JButton button, Color color, int arc, float fontSize) {
        button.setFont(loadFont(fontSize));
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setBorderPainted(true);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(9, 18, 9, 18));

        Color hover = darken(color, 0.10f);
        Color pressed = darken(color, 0.20f);
        Color focus = darken(color, 0.30f);

        button.putClientProperty(FlatClientProperties.STYLE, String.format(
                "arc: %d; "
                        + "foreground: #FFFFFF; "
                        + "background: %s; "
                        + "hoverBackground: %s; "
                        + "pressedBackground: %s; "
                        + "focusedBackground: %s; "
                        + "borderColor: %s; "
                        + "hoverBorderColor: %s; "
                        + "focusedBorderColor: %s; "
                        + "borderWidth: 2; "
                        + "focusWidth: 2; "
                        + "innerFocusWidth: 0",
                arc,
                toHex(color),
                toHex(hover),
                toHex(pressed),
                toHex(color),
                toHex(color),
                toHex(hover),
                toHex(focus)
        ));
        return button;
    }

    /**
     * Обгортає кнопку компонентом із тінню фіксованого розміру.
     * @param button кнопка
     * @param fixedSize розмір обгортки
     * @return компонент із кнопкою та тінню
     */
    public static JComponent withShadow(JButton button, Dimension fixedSize) {
        if (fixedSize != null) {
            button.setPreferredSize(fixedSize);
            button.setMinimumSize(fixedSize);
            button.setMaximumSize(fixedSize);
        }
        JComponent wrapper = withShadow(button);
        if (fixedSize != null) {
            final int padding = BLUR + 7;
            Dimension outer = new Dimension(
                    fixedSize.width + padding * 2 + Math.abs(OFFSET_X),
                    fixedSize.height + padding * 2 + Math.abs(OFFSET_Y)
            );
            wrapper.setPreferredSize(outer);
            wrapper.setMinimumSize(outer);
            wrapper.setMaximumSize(outer);
        }
        return wrapper;
    }

    /**
     * Обгортає кнопку компонентом із тінню, розмір якого підлаштовується під кнопку.
     * @param button кнопка
     * @return компонент із кнопкою та тінню
     */
    public static JComponent withShadow(JButton button) {
        final int padding = BLUR + 5;

        JPanel wrapper = new JPanel(new BorderLayout()) {
            private BufferedImage shadow;
            private int lastWidth = -1;
            private int lastHeight = -1;

            {
                setOpaque(false);
            }

            /**
             * Малює тінь кнопки з урахуванням розмірів компонента.
             * @param g графічний контекст компонента
             */
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                int w = getWidth();
                int h = getHeight();

                if (w <= 0 || h <= 0) {
                    return;
                }
                if (shadow == null || w != lastWidth || h != lastHeight) {
                    shadow = createShadow(w, h);
                    lastWidth = w;
                    lastHeight = h;
                }
                g.drawImage(shadow, -2, 0, null);
            }

            /**
             * Малює розмиту тінь потрібного розміру.
             * @param w ширина зображення
             * @param h висота зображення
             * @return зображення тіні
             */
            private BufferedImage createShadow(int w, int h) {
                BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

                Graphics2D g2 = image.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                float y = padding + OFFSET_Y;
                float width = Math.max(1, w - padding * 2);
                float height = Math.max(1, h - padding * 2);

                g2.setColor(new Color(35, 45, 65, 35));
                g2.fill(new RoundRectangle2D.Float((float) padding, y, width, height, ARC, ARC));
                g2.dispose();

                int size = BLUR * 2 + 1;
                float sigma = BLUR / 2.2f;
                float[] kernel = new float[size * size];
                float sum = 0;

                for (int ky = -BLUR; ky <= BLUR; ky++) {
                    for (int kx = -BLUR; kx <= BLUR; kx++) {
                        float value = (float) Math.exp(
                                -(kx * kx + ky * ky) / (2 * sigma * sigma)
                        );

                        kernel[(ky + BLUR) * size + kx + BLUR] = value;
                        sum += value;
                    }
                }

                for (int i = 0; i < kernel.length; i++) {
                    kernel[i] /= sum;
                }

                return new ConvolveOp(new Kernel(size, size, kernel), ConvolveOp.EDGE_NO_OP, null)
                        .filter(image, null);
            }
        };

        wrapper.setBorder(new EmptyBorder(
                padding,
                padding,
                padding + OFFSET_Y,
                padding
        ));

        wrapper.add(button, BorderLayout.CENTER);

        Dimension preferred = button.getPreferredSize();
        wrapper.setPreferredSize(new Dimension(
                preferred.width + padding * 2,
                preferred.height + padding * 2 + OFFSET_Y
        ));
        return wrapper;
    }

    /**
     * Завантажує вбудований шрифт заголовків; за його відсутності повертає стандартний.
     * @return базовий шрифт кнопок
     */
    private static Font loadBaseFont() {
        try (InputStream in = ButtonStyles.class.getResourceAsStream(
                "/static/Montserrat-Italic.ttf")) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            }
        } catch (Exception ignored) {
        }
        return new Font("SansSerif", Font.ITALIC, 12);
    }

    /**
     * Створює курсивний шрифт заданого розміру на основі базового.
     * @param size розмір шрифту
     * @return шрифт заданого розміру
     */
    private static Font loadFont(float size) {
        return BASE_FONT.deriveFont(Font.ITALIC, size);
    }

    /**
     * Повертає шрифт заголовків застосунку (вбудований, а за його відсутності — стандартний).
     * @param size розмір шрифту
     * @return шрифт заголовків
     */
    public static Font titleFont(float size) {
        return BASE_FONT.deriveFont(
                Font.BOLD | Font.ITALIC,
                size
        );
    }

    /**
     * Повертає затемнений колір.
     * @param color початковий колір
     * @param factor коефіцієнт зміни яскравості
     * @return колір зі скоригованою яскравістю
     */
    private static Color darken(Color color, float factor) {
        return new Color(
                Math.max(0, (int) (color.getRed() * (1 - factor))),
                Math.max(0, (int) (color.getGreen() * (1 - factor))),
                Math.max(0, (int) (color.getBlue() * (1 - factor)))
        );
    }

    /**
     * Перетворює колір на текст виду #RRGGBB.
     * @param color початковий колір
     * @return колір у шістнадцятковому форматі
     */
    private static String toHex(Color color) {
        return String.format(
                "#%02X%02X%02X",
                color.getRed(),
                color.getGreen(),
                color.getBlue()
        );
    }
}