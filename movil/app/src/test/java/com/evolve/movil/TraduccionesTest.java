package com.evolve.movil;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.Set;
import java.util.TreeSet;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * LC-I02 (spec 002): todo texto en español debe existir también en inglés y catalán. Si falta una
 * clave, este test falla para avisar (en la app se vería en español, el idioma de respaldo).
 */
public class TraduccionesTest {

    private static final File RES = new File("src/main/res");

    @Test
    public void everySpanishTextIsTranslatedToEnglishAndCatalan() throws Exception {
        Set<String> spanish = translatableKeys(new File(RES, "values/strings.xml"));
        for (String language : new String[]{"en", "ca"}) {
            Set<String> missing = new TreeSet<>(spanish);
            missing.removeAll(translatableKeys(new File(RES, "values-" + language + "/strings.xml")));
            assertTrue("Faltan en values-" + language + ": " + missing, missing.isEmpty());
        }
    }

    @Test
    public void translationsHaveNoKeysMissingInSpanish() throws Exception {
        Set<String> spanish = translatableKeys(new File(RES, "values/strings.xml"));
        for (String language : new String[]{"en", "ca"}) {
            Set<String> extra = translatableKeys(new File(RES, "values-" + language + "/strings.xml"));
            extra.removeAll(spanish);
            assertTrue("Claves de values-" + language + " que no están en español: " + extra, extra.isEmpty());
        }
    }

    private static Set<String> translatableKeys(File file) throws Exception {
        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        Set<String> keys = new TreeSet<>();
        for (String tag : new String[]{"string", "plurals", "string-array"}) {
            NodeList nodes = document.getElementsByTagName(tag);
            for (int i = 0; i < nodes.getLength(); i++) {
                Element element = (Element) nodes.item(i);
                if (!"false".equals(element.getAttribute("translatable"))) {
                    keys.add(element.getAttribute("name"));
                }
            }
        }
        return keys;
    }
}
