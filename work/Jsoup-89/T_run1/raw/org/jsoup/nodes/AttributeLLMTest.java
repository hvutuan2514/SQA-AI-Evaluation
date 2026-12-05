package org.jsoup.nodes;

import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

public class AttributeLLMTest {

    @Test
    public void testConstructorAndGetters() {
        Attribute attr = new Attribute("href", "http://example.com");
        assertEquals("href", attr.getKey());
        assertEquals("http://example.com", attr.getValue());
    }

    @Test
    public void testConstructorTrimsKey() {
        Attribute attr = new Attribute("  href  ", "http://example.com");
        assertEquals("href", attr.getKey());
        assertEquals("http://example.com", attr.getValue());
    }

    @Test
    public void testConstructorWithNullValue() {
        Attribute attr = new Attribute("disabled", null);
        assertEquals("disabled", attr.getKey());
        assertEquals("", attr.getValue());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorRejectsNullKey() {
        new Attribute(null, "val");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorRejectsEmptyKey() {
        new Attribute("", "val");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorRejectsWhitespaceKey() {
        new Attribute("    ", "val");
    }

    @Test
    public void testSetKey() {
        Attribute attr = new Attribute("oldKey", "val");
        attr.setKey("newKey");
        assertEquals("newKey", attr.getKey());
    }

    @Test
    public void testSetKeyTrimsWhitespace() {
        Attribute attr = new Attribute("oldKey", "val");
        attr.setKey("   newKey   ");
        assertEquals("newKey", attr.getKey());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetKeyRejectsNull() {
        Attribute attr = new Attribute("key", "val");
        attr.setKey(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetKeyRejectsEmpty() {
        Attribute attr = new Attribute("key", "val");
        attr.setKey("");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetKeyRejectsWhitespace() {
        Attribute attr = new Attribute("key", "val");
        attr.setKey("   ");
    }

    @Test
    public void testSetKeyUpdatesParent() {
        Attributes parent = new Attributes();
        parent.put("k1", "v1");
        Attribute attr = new Attribute("k1", "v1", parent);

        attr.setKey("k2");
        assertEquals("k2", attr.getKey());
        assertTrue(parent.hasKey("k2"));
        assertFalse(parent.hasKey("k1"));
        assertEquals("v1", parent.get("k2"));
    }

    @Test
    public void testSetKeyWithParentWhenKeyNotInParent() {
        Attributes parent = new Attributes();
        Attribute attr = new Attribute("missing", "val", parent);
        attr.setKey("updatedMissing");
        assertEquals("updatedMissing", attr.getKey());
    }

    @Test
    public void testSetValue() {
        Attribute attr = new Attribute("key", "oldVal");
        String old = attr.setValue("newVal");
        assertEquals("oldVal", old);
        assertEquals("newVal", attr.getValue());
    }

    @Test
    public void testSetValueWhenOldValueNull() {
        Attribute attr = new Attribute("key", null);
        String old = attr.setValue("newVal");
        assertEquals("", old);
        assertEquals("newVal", attr.getValue());
    }

    @Test
    public void testSetValueUpdatesParent() {
        Attributes parent = new Attributes();
        parent.put("key", "oldVal");
        Attribute attr = new Attribute("key", "oldVal", parent);

        String old = attr.setValue("newVal");
        assertEquals("oldVal", old);
        assertEquals("newVal", attr.getValue());
        assertEquals("newVal", parent.get("key"));
    }

    @Test
    public void testHtmlNormalAttribute() {
        Attribute attr = new Attribute("href", "http://example.com");
        assertEquals("href=\"http://example.com\"", attr.html());
        assertEquals(attr.html(), attr.toString());
    }

    @Test
    public void testHtmlEscapesValue() {
        Attribute attr = new Attribute("title", "\"hello\" & <world>");
        assertEquals("title=\"&quot;hello&quot; &amp; &lt;world&gt;\"", attr.html());
    }

    @Test
    public void testHtmlBooleanAttributeCollapses() {
        Attribute attr = new Attribute("required", "");
        assertEquals("required", attr.html());

        Attribute attrCaseMatch = new Attribute("required", "REQUIRED");
        assertEquals("required", attrCaseMatch.html());

        Attribute attrNull = new Attribute("required", null);
        assertEquals("required", attrNull.html());
    }

    @Test
    public void testHtmlBooleanAttributeDoesNotCollapseWhenValueDiffers() {
        Attribute attr = new Attribute("required", "custom");
        assertEquals("required=\"custom\"", attr.html());
    }

    @Test
    public void testHtmlNonBooleanWithNullValueCollapses() {
        Attribute attr = new Attribute("foo", null);
        assertEquals("foo", attr.html());
    }

    @Test
    public void testHtmlInXmlSyntaxDoesNotCollapse() throws IOException {
        Document doc = new Document("");
        doc.outputSettings().syntax(Document.OutputSettings.Syntax.xml);

        Attribute boolAttr = new Attribute("required", "");
        StringBuilder sb = new StringBuilder();
        boolAttr.html(sb, doc.outputSettings());
        assertEquals("required=\"\"", sb.toString());

        sb.setLength(0);
        Attribute nullValAttr = new Attribute("required", null);
        nullValAttr.html(sb, doc.outputSettings());
        assertEquals("required=\"\"", sb.toString());
    }

    @Test(expected = IOException.class)
    public void testHtmlPropagatesIOException() throws IOException {
        Appendable throwingAppendable = new Appendable() {
            @Override
            public Appendable append(CharSequence csq) throws IOException {
                throw new IOException("error");
            }

            @Override
            public Appendable append(CharSequence csq, int start, int end) throws IOException {
                throw new IOException("error");
            }

            @Override
            public Appendable append(char c) throws IOException {
                throw new IOException("error");
            }
        };

        Attribute attr = new Attribute("key", "val");
        attr.html(throwingAppendable, new Document("").outputSettings());
    }

    @Test
    public void testCreateFromEncoded() {
        Attribute attr = Attribute.createFromEncoded("title", "&quot;hello&amp;world&quot;");
        assertEquals("title", attr.getKey());
        assertEquals("\"hello&world\"", attr.getValue());
    }

    @Test
    public void testIsDataAttributeInstance() {
        assertTrue(new Attribute("data-name", "val").isDataAttribute());
        assertTrue(new Attribute("data-foo-bar", "val").isDataAttribute());
        assertFalse(new Attribute("data-", "val").isDataAttribute());
        assertFalse(new Attribute("data", "val").isDataAttribute());
        assertFalse(new Attribute("custom", "val").isDataAttribute());
    }

    @Test
    public void testIsDataAttributeStatic() {
        assertTrue(Attribute.isDataAttribute("data-name"));
        assertFalse(Attribute.isDataAttribute("data-"));
        assertFalse(Attribute.isDataAttribute("data"));
        assertFalse(Attribute.isDataAttribute("name"));
    }

    @Test
    public void testIsBooleanAttributeStatic() {
        assertTrue(Attribute.isBooleanAttribute("allowfullscreen"));
        assertTrue(Attribute.isBooleanAttribute("checked"));
        assertTrue(Attribute.isBooleanAttribute("disabled"));
        assertTrue(Attribute.isBooleanAttribute("required"));
        assertTrue(Attribute.isBooleanAttribute("typemustmatch"));

        assertFalse(Attribute.isBooleanAttribute("href"));
        assertFalse(Attribute.isBooleanAttribute("id"));
        assertFalse(Attribute.isBooleanAttribute("CHECKED"));
        assertFalse(Attribute.isBooleanAttribute(""));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void testIsBooleanAttributeInstance() {
        Attribute checked = new Attribute("checked", "checked");
        assertTrue(checked.isBooleanAttribute());

        Attribute nullValNonBoolean = new Attribute("href", null);
        assertTrue(nullValNonBoolean.isBooleanAttribute());

        Attribute nonBooleanWithVal = new Attribute("href", "http://example.com");
        assertFalse(nonBooleanWithVal.isBooleanAttribute());
    }

    @Test
    public void testShouldCollapseAttribute() {
        Document doc = new Document("");
        Document.OutputSettings htmlOut = doc.outputSettings();
        Document.OutputSettings xmlOut = (new Document("")).outputSettings().syntax(Document.OutputSettings.Syntax.xml);

        Attribute boolAttr = new Attribute("checked", "");
        assertTrue(boolAttr.shouldCollapseAttribute(htmlOut));
        assertFalse(boolAttr.shouldCollapseAttribute(xmlOut));

        Attribute boolSameVal = new Attribute("checked", "CHECKED");
        assertTrue(boolSameVal.shouldCollapseAttribute(htmlOut));

        Attribute boolDifferentVal = new Attribute("checked", "true");
        assertFalse(boolDifferentVal.shouldCollapseAttribute(htmlOut));

        Attribute nonBoolEmpty = new Attribute("href", "");
        assertFalse(nonBoolEmpty.shouldCollapseAttribute(htmlOut));

        Attribute nonBoolNull = new Attribute("href", null);
        assertTrue(nonBoolNull.shouldCollapseAttribute(htmlOut));
    }

    @Test
    public void testEqualsAndHashCode() {
        Attribute a1 = new Attribute("key", "val");
        Attribute a2 = new Attribute("key", "val");
        Attribute diffKey = new Attribute("diffKey", "val");
        Attribute diffVal = new Attribute("key", "diffVal");
        Attribute nullVal1 = new Attribute("key", null);
        Attribute nullVal2 = new Attribute("key", null);

        assertEquals(a1, a1);
        assertEquals(a1, a2);
        assertEquals(a1.hashCode(), a2.hashCode());

        assertEquals(nullVal1, nullVal2);
        assertEquals(nullVal1.hashCode(), nullVal2.hashCode());

        assertNotEquals(a1, diffKey);
        assertNotEquals(a1, diffVal);
        assertNotEquals(a1, nullVal1);
        assertNotEquals(nullVal1, a1);

        assertNotEquals(a1, null);
        assertNotEquals(a1, "some string");
    }

    @Test
    public void testEqualsIgnoresParent() {
        Attributes parent = new Attributes();
        Attribute a1 = new Attribute("key", "val", parent);
        Attribute a2 = new Attribute("key", "val", null);

        assertEquals(a1, a2);
        assertEquals(a1.hashCode(), a2.hashCode());
    }

    @Test
    public void testClone() {
        Attribute original = new Attribute("key", "val");
        Attribute clone = original.clone();

        assertNotNull(clone);
        assertNotSame(original, clone);
        assertEquals(original, clone);
        assertEquals(original.getKey(), clone.getKey());
        assertEquals(original.getValue(), clone.getValue());

        clone.setKey("newKey");
        clone.setValue("newVal");
        assertEquals("key", original.getKey());
        assertEquals("val", original.getValue());
    }
}
