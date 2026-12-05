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
    public void constructorPreservesKeyAndValue() {
        Attribute attr = new Attribute("href", "http://example.com");
        assertEquals("href", attr.getKey());
        assertEquals("http://example.com", attr.getValue());
    }

    @Test
    public void constructorTrimsKey() {
        Attribute attr = new Attribute("   title   ", "Example");
        assertEquals("title", attr.getKey());
        assertEquals("Example", attr.getValue());
    }

    @Test
    public void constructorAllowsNullValue() {
        Attribute attr = new Attribute("disabled", null);
        assertEquals("disabled", attr.getKey());
        assertEquals("", attr.getValue());
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructorRejectsNullKey() {
        new Attribute(null, "val");
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructorRejectsEmptyKey() {
        new Attribute("", "val");
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructorRejectsWhitespaceOnlyKey() {
        new Attribute("    ", "val");
    }

    @Test
    public void setKeyTrimsAndUpdatesKey() {
        Attribute attr = new Attribute("oldKey", "val");
        attr.setKey("  newKey  ");
        assertEquals("newKey", attr.getKey());
    }

    @Test(expected = IllegalArgumentException.class)
    public void setKeyRejectsNull() {
        Attribute attr = new Attribute("key", "val");
        attr.setKey(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void setKeyRejectsEmpty() {
        Attribute attr = new Attribute("key", "val");
        attr.setKey("");
    }

    @Test(expected = IllegalArgumentException.class)
    public void setKeyRejectsWhitespaceOnly() {
        Attribute attr = new Attribute("key", "val");
        attr.setKey("   ");
    }

    @Test
    public void setValueUpdatesValueAndReturnsOldValue() {
        Attribute attr = new Attribute("key", "firstVal");
        String oldVal = attr.setValue("secondVal");
        assertEquals("firstVal", oldVal);
        assertEquals("secondVal", attr.getValue());
    }

    @Test
    public void setValueReturnsEmptyStringWhenOldValueIsNull() {
        Attribute attr = new Attribute("key", null);
        String oldVal = attr.setValue("newVal");
        assertEquals("", oldVal);
        assertEquals("newVal", attr.getValue());
    }

    @Test
    public void parentUpdatedOnSetKey() {
        Attributes parent = new Attributes();
        parent.put("key1", "val1");
        parent.put("key2", "val2");

        Attribute attr = new Attribute("key1", "val1", parent);
        attr.setKey("renamedKey1");

        assertEquals("renamedKey1", attr.getKey());
        assertEquals("val1", parent.get("renamedKey1"));
        assertFalse(parent.hasKey("key1"));
    }

    @Test
    public void parentUpdatedOnSetValue() {
        Attributes parent = new Attributes();
        parent.put("key1", "val1");

        Attribute attr = new Attribute("key1", "val1", parent);
        String oldVal = attr.setValue("val2");

        assertEquals("val1", oldVal);
        assertEquals("val2", attr.getValue());
        assertEquals("val2", parent.get("key1"));
    }

    @Test
    public void parentUnmodifiedIfKeyNotFoundInParentOnSetKey() {
        Attributes parent = new Attributes();
        parent.put("existingKey", "existingVal");

        Attribute orphan = new Attribute("missingKey", "val", parent);
        orphan.setKey("newMissingKey");

        assertEquals("newMissingKey", orphan.getKey());
        assertFalse(parent.hasKey("newMissingKey"));
        assertEquals("existingVal", parent.get("existingKey"));
    }

    @Test
    public void parentUnmodifiedIfKeyNotFoundInParentOnSetValue() {
        Attributes parent = new Attributes();
        parent.put("existingKey", "existingVal");

        Attribute orphan = new Attribute("missingKey", "val", parent);
        String oldVal = orphan.setValue("newVal");

        assertEquals("", oldVal);
        assertEquals("newVal", orphan.getValue());
        assertFalse(parent.hasKey("missingKey"));
        assertEquals("existingVal", parent.get("existingKey"));
    }

    @Test
    public void htmlRendersStandardAttribute() {
        Attribute attr = new Attribute("href", "http://example.com");
        assertEquals("href=\"http://example.com\"", attr.html());
        assertEquals("href=\"http://example.com\"", attr.toString());
    }

    @Test
    public void htmlEscapesAttributeValue() {
        Attribute attr = new Attribute("title", "5 lt; 10 & \"quotes\" 'single'");
        assertEquals("title=\"5 lt; 10 &amp; &quot;quotes&quot; 'single'\"", attr.html());
    }

    @Test
    public void htmlCollapsesBooleanAttributeWithEmptyValue() {
        Attribute attr = new Attribute("required", "");
        assertEquals("required", attr.html());
    }

    @Test
    public void htmlCollapsesBooleanAttributeWithNullValue() {
        Attribute attr = new Attribute("required", null);
        assertEquals("required", attr.html());
    }

    @Test
    public void htmlCollapsesBooleanAttributeWithMatchingCaseInsensitiveValue() {
        Attribute attrLower = new Attribute("checked", "checked");
        assertEquals("checked", attrLower.html());

        Attribute attrUpper = new Attribute("checked", "CHECKED");
        assertEquals("checked", attrUpper.html());
    }

    @Test
    public void htmlDoesNotCollapseBooleanAttributeWithDifferentValue() {
        Attribute attr = new Attribute("checked", "true");
        assertEquals("checked=\"true\"", attr.html());
    }

    @Test
    public void htmlDoesNotCollapseNonBooleanAttributeWithEmptyValue() {
        Attribute attr = new Attribute("alt", "");
        assertEquals("alt=\"\"", attr.html());
    }

    @Test
    public void htmlRendersXmlSyntaxWithoutCollapsingBooleanAttributes() throws IOException {
        Attribute attr = new Attribute("disabled", "disabled");
        Document.OutputSettings xmlSettings = new Document("").outputSettings().syntax(Document.OutputSettings.Syntax.xml);

        StringBuilder sb = new StringBuilder();
        attr.html(sb, xmlSettings);
        assertEquals("disabled=\"disabled\"", sb.toString());
    }

    @Test
    public void htmlRendersXmlSyntaxWithEmptyValue() throws IOException {
        Attribute attr = new Attribute("disabled", "");
        Document.OutputSettings xmlSettings = new Document("").outputSettings().syntax(Document.OutputSettings.Syntax.xml);

        StringBuilder sb = new StringBuilder();
        attr.html(sb, xmlSettings);
        assertEquals("disabled=\"\"", sb.toString());
    }

    @Test(expected = IOException.class)
    public void htmlPropagatesIOExceptionFromAppendable() throws IOException {
        Appendable failingAppendable = new Appendable() {
            @Override
            public Appendable append(CharSequence csq) throws IOException {
                throw new IOException("Simulated append error");
            }

            @Override
            public Appendable append(CharSequence csq, int start, int end) throws IOException {
                throw new IOException("Simulated append error");
            }

            @Override
            public Appendable append(char c) throws IOException {
                throw new IOException("Simulated append error");
            }
        };

        Attribute attr = new Attribute("key", "value");
        attr.html(failingAppendable, new Document("").outputSettings());
    }

    @Test
    public void createFromEncodedUnescapesValue() {
        Attribute attr = Attribute.createFromEncoded("title", "Tom &amp; Jerry &quot;Show&quot;");
        assertEquals("title", attr.getKey());
        assertEquals("Tom & Jerry \"Show\"", attr.getValue());
    }

    @Test
    public void isDataAttributeRecognizesDataPrefix() {
        Attribute validDataAttr = new Attribute("data-user-id", "123");
        assertTrue(validDataAttr.isDataAttribute());
        assertTrue(Attribute.isDataAttribute("data-name"));

        Attribute nonDataAttr = new Attribute("href", "http://example.com");
        assertFalse(nonDataAttr.isDataAttribute());

        assertFalse(Attribute.isDataAttribute("data-"));
        assertFalse(Attribute.isDataAttribute("data"));
        assertFalse(Attribute.isDataAttribute("database"));
        assertFalse(Attribute.isDataAttribute("DATA-custom"));
    }

    @Test
    public void isBooleanAttributeChecksHtml5List() {
        assertTrue(Attribute.isBooleanAttribute("allowfullscreen"));
        assertTrue(Attribute.isBooleanAttribute("async"));
        assertTrue(Attribute.isBooleanAttribute("autofocus"));
        assertTrue(Attribute.isBooleanAttribute("checked"));
        assertTrue(Attribute.isBooleanAttribute("compact"));
        assertTrue(Attribute.isBooleanAttribute("declare"));
        assertTrue(Attribute.isBooleanAttribute("default"));
        assertTrue(Attribute.isBooleanAttribute("defer"));
        assertTrue(Attribute.isBooleanAttribute("disabled"));
        assertTrue(Attribute.isBooleanAttribute("formnovalidate"));
        assertTrue(Attribute.isBooleanAttribute("hidden"));
        assertTrue(Attribute.isBooleanAttribute("inert"));
        assertTrue(Attribute.isBooleanAttribute("ismap"));
        assertTrue(Attribute.isBooleanAttribute("itemscope"));
        assertTrue(Attribute.isBooleanAttribute("multiple"));
        assertTrue(Attribute.isBooleanAttribute("muted"));
        assertTrue(Attribute.isBooleanAttribute("nohref"));
        assertTrue(Attribute.isBooleanAttribute("noresize"));
        assertTrue(Attribute.isBooleanAttribute("noshade"));
        assertTrue(Attribute.isBooleanAttribute("novalidate"));
        assertTrue(Attribute.isBooleanAttribute("nowrap"));
        assertTrue(Attribute.isBooleanAttribute("open"));
        assertTrue(Attribute.isBooleanAttribute("readonly"));
        assertTrue(Attribute.isBooleanAttribute("required"));
        assertTrue(Attribute.isBooleanAttribute("reversed"));
        assertTrue(Attribute.isBooleanAttribute("seamless"));
        assertTrue(Attribute.isBooleanAttribute("selected"));
        assertTrue(Attribute.isBooleanAttribute("sortable"));
        assertTrue(Attribute.isBooleanAttribute("truespeed"));
        assertTrue(Attribute.isBooleanAttribute("typemustmatch"));

        assertFalse(Attribute.isBooleanAttribute("class"));
        assertFalse(Attribute.isBooleanAttribute("id"));
        assertFalse(Attribute.isBooleanAttribute("CHECKED"));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void instanceIsBooleanAttributeConsidersNullValue() {
        Attribute booleanKey = new Attribute("checked", "true");
        assertTrue(booleanKey.isBooleanAttribute());

        Attribute nonBooleanKeyWithNull = new Attribute("custom", null);
        assertTrue(nonBooleanKeyWithNull.isBooleanAttribute());

        Attribute nonBooleanKeyWithValue = new Attribute("custom", "val");
        assertFalse(nonBooleanKeyWithValue.isBooleanAttribute());
    }

    @Test
    public void shouldCollapseAttributeLogic() {
        Document.OutputSettings htmlOut = new Document("").outputSettings().syntax(Document.OutputSettings.Syntax.html);
        Document.OutputSettings xmlOut = new Document("").outputSettings().syntax(Document.OutputSettings.Syntax.xml);

        Attribute attrHtmlCollapsible = new Attribute("checked", "checked");
        assertTrue(attrHtmlCollapsible.shouldCollapseAttribute(htmlOut));
        assertFalse(attrHtmlCollapsible.shouldCollapseAttribute(xmlOut));

        Attribute attrHtmlCollapsibleEmpty = new Attribute("checked", "");
        assertTrue(attrHtmlCollapsibleEmpty.shouldCollapseAttribute(htmlOut));

        Attribute attrHtmlNonCollapsible = new Attribute("checked", "other");
        assertFalse(attrHtmlNonCollapsible.shouldCollapseAttribute(htmlOut));

        Attribute attrNonBooleanEmpty = new Attribute("class", "");
        assertFalse(attrNonBooleanEmpty.shouldCollapseAttribute(htmlOut));

        Attribute attrNonBooleanNull = new Attribute("class", null);
        assertTrue(attrNonBooleanNull.shouldCollapseAttribute(htmlOut));
    }

    @Test
    public void equalsAndHashCodeContract() {
        Attribute attr1 = new Attribute("key", "val");
        Attribute attr2 = new Attribute("key", "val");
        Attribute attr3 = new Attribute("diffKey", "val");
        Attribute attr4 = new Attribute("key", "diffVal");
        Attribute attrNull1 = new Attribute("key", null);
        Attribute attrNull2 = new Attribute("key", null);

        assertEquals(attr1, attr1);
        assertEquals(attr1, attr2);
        assertEquals(attr2, attr1);
        assertEquals(attr1.hashCode(), attr2.hashCode());

        assertNotEquals(attr1, attr3);
        assertNotEquals(attr1, attr4);
        assertNotEquals(attr1, null);
        assertNotEquals(attr1, "notAnAttribute");

        assertEquals(attrNull1, attrNull2);
        assertEquals(attrNull1.hashCode(), attrNull2.hashCode());
        assertNotEquals(attr1, attrNull1);
        assertNotEquals(attrNull1, attr1);

        Attributes parent = new Attributes();
        Attribute attrWithParent = new Attribute("key", "val", parent);
        assertEquals(attr1, attrWithParent);
        assertEquals(attr1.hashCode(), attrWithParent.hashCode());
    }

    @Test
    public void cloneCreatesIndependentCopy() {
        Attribute attr = new Attribute("key", "val");
        Attribute cloned = attr.clone();

        assertNotNull(cloned);
        assertNotSame(attr, cloned);
        assertEquals(attr, cloned);
        assertEquals(attr.getKey(), cloned.getKey());
        assertEquals(attr.getValue(), cloned.getValue());

        cloned.setKey("newKey");
        cloned.setValue("newVal");
        assertEquals("key", attr.getKey());
        assertEquals("val", attr.getValue());
        assertEquals("newKey", cloned.getKey());
        assertEquals("newVal", cloned.getValue());
    }
}
