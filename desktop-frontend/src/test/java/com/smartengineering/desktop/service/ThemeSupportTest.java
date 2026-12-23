package com.smartengineering.desktop.service;

import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ThemeSupportTest {

    @Test
    void doesNotSetFontOnBoundTextNode() {
        Text text = new Text("Bound text");
        Font boundFont = Font.font("System", 12);
        text.fontProperty().bind(new SimpleObjectProperty<>(boundFont));

        assertDoesNotThrow(
                () -> ThemeSupport.setFont(text, Font.font("System", 18))
        );
        assertEquals(boundFont, text.getFont());
    }
}
