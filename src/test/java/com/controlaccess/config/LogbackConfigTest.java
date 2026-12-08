package com.controlaccess.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class LogbackConfigTest {

    @Test
    @DisplayName("logback-spring.xml deve configurar maxFileSize=10MB e maxHistory=7 de forma fixa")
    void shouldConfigureFixed10MBMaxFileSizeAnd7DaysMaxHistory() throws Exception {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("logback-spring.xml")) {
            assertNotNull(is, "logback-spring.xml deve existir no classpath");

            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(is);
            doc.getDocumentElement().normalize();

            assertEquals("10MB", doc.getElementsByTagName("maxFileSize").item(0).getTextContent().trim());
            assertEquals("7", doc.getElementsByTagName("maxHistory").item(0).getTextContent().trim());
        }
    }
}
