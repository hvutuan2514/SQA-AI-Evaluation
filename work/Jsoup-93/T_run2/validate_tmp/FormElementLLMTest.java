package org.jsoup.nodes;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.parser.Tag;
import org.jsoup.select.Elements;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class FormElementLLMTest {

    @Test
    public void testElementsInitialEmptyAndAddElementChaining() {
        Tag tag = Tag.valueOf("form");
        FormElement form = new FormElement(tag, "http://example.com", new Attributes());
        assertNotNull(form.elements());
        assertEquals(0, form.elements().size());

        Element input = new Element(Tag.valueOf("input"), "http://example.com");
        FormElement returned = form.addElement(input);
        assertSame(form, returned);
        assertEquals(1, form.elements().size());
        assertSame(input, form.elements().get(0));
    }

    @Test
    public void testRemoveChildAlsoRemovesFromElements() {
        Document doc = Jsoup.parse("<form><input name='one' value='1'><input name='two' value='2'></form>", "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);
        assertEquals(2, form.elements().size());

        Element inputOne = form.select("input[name=one]").first();
        assertNotNull(inputOne);

        inputOne.remove(); // calls parent removeChild
        assertEquals(1, form.elements().size());
        assertEquals("two", form.elements().get(0).attr("name"));
    }

    @Test
    public void testFormDataEmptyForm() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com", new Attributes());
        List<Connection.KeyVal> data = form.formData();
        assertNotNull(data);
        assertTrue(data.isEmpty());
    }

    @Test
    public void testFormDataFiltersNonSubmittableTags() {
        String html = "<form>" +
                "<div name='ignored' value='val'></div>" +
                "<p name='alsoIgnored' value='val'></p>" +
                "<input name='included' value='valid'>" +
                "</form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        // Manually add div to elements to verify tag().isFormSubmittable() filter
        Element div = form.select("div").first();
        form.addElement(div);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(1, data.size());
        assertEquals("included", data.get(0).key());
        assertEquals("valid", data.get(0).value());
    }

    @Test
    public void testFormDataFiltersDisabledInputs() {
        String html = "<form>" +
                "<input name='active' value='1'>" +
                "<input name='inactive' value='2' disabled>" +
                "<textarea name='inactiveText' disabled>text</textarea>" +
                "</form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(1, data.size());
        assertEquals("active", data.get(0).key());
        assertEquals("1", data.get(0).value());
    }

    @Test
    public void testFormDataFiltersEmptyName() {
        String html = "<form>" +
                "<input value='noName'>" +
                "<input name='' value='emptyName'>" +
                "<input name='valid' value='ok'>" +
                "</form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(1, data.size());
        assertEquals("valid", data.get(0).key());
        assertEquals("ok", data.get(0).value());
    }

    @Test
    public void testFormDataFiltersButtonType() {
        String html = "<form>" +
                "<input type='button' name='btn1' value='Btn1'>" +
                "<input type='BUTTON' name='btn2' value='Btn2'>" +
                "<input type='text' name='txt' value='textVal'>" +
                "</form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(1, data.size());
        assertEquals("txt", data.get(0).key());
        assertEquals("textVal", data.get(0).value());
    }

    @Test
    public void testFormDataSelectOptions() {
        String html = "<form>" +
                "<select name='multiSelect'>" +
                "  <option value='one' selected>One</option>" +
                "  <option value='two'>Two</option>" +
                "  <option value='three' selected>Three</option>" +
                "</select>" +
                "<select name='defaultFirst'>" +
                "  <option value='first'>First</option>" +
                "  <option value='second'>Second</option>" +
                "</select>" +
                "<select name='emptySelect'>" +
                "</select>" +
                "</form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(3, data.size());

        assertEquals("multiSelect", data.get(0).key());
        assertEquals("one", data.get(0).value());

        assertEquals("multiSelect", data.get(1).key());
        assertEquals("three", data.get(1).value());

        assertEquals("defaultFirst", data.get(2).key());
        assertEquals("first", data.get(2).value());
    }

    @Test
    public void testFormDataCheckboxesAndRadios() {
        String html = "<form>" +
                "<input type='checkbox' name='cbUnchecked' value='1'>" +
                "<input type='checkbox' name='cbCheckedVal' value='custom' checked>" +
                "<input type='checkbox' name='cbCheckedNoVal' checked>" +
                "<input type='radio' name='rUnchecked' value='r1'>" +
                "<input type='radio' name='rCheckedVal' value='rVal' checked>" +
                "<input type='radio' name='rCheckedNoVal' checked>" +
                "</form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(4, data.size());

        assertEquals("cbCheckedVal", data.get(0).key());
        assertEquals("custom", data.get(0).value());

        assertEquals("cbCheckedNoVal", data.get(1).key());
        assertEquals("on", data.get(1).value());

        assertEquals("rCheckedVal", data.get(2).key());
        assertEquals("rVal", data.get(2).value());

        assertEquals("rCheckedNoVal", data.get(3).key());
        assertEquals("on", data.get(3).value());
    }

    @Test
    public void testFormDataTextareaAndStandardInputs() {
        String html = "<form>" +
                "<input type='text' name='username' value='alice'>" +
                "<input type='password' name='pass' value='secret'>" +
                "<input type='hidden' name='csrf' value='token123'>" +
                "<textarea name='bio'>Hello World</textarea>" +
                "</form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(4, data.size());

        assertEquals("username", data.get(0).key());
        assertEquals("alice", data.get(0).value());

        assertEquals("pass", data.get(1).key());
        assertEquals("secret", data.get(1).value());

        assertEquals("csrf", data.get(2).key());
        assertEquals("token123", data.get(2).value());

        assertEquals("bio", data.get(3).key());
        assertEquals("Hello World", data.get(3).value());
    }

    @Test
    public void testFormDataIsIndependentList() {
        String html = "<form><input name='q' value='search'></form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        List<Connection.KeyVal> data1 = form.formData();
        List<Connection.KeyVal> data2 = form.formData();
        assertFalse(data1 == data2);
        data1.clear();
        assertEquals(1, form.formData().size());
    }

    @Test
    public void testSubmitWithExplicitActionAndPostMethod() {
        String html = "<form action='/submit' method='POST'><input name='field' value='value'></form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        Connection connection = form.submit();
        assertEquals("http://example.com/submit", connection.request().url().toString());
        assertEquals(Connection.Method.POST, connection.request().method());
        assertEquals(1, connection.request().data().size());
    }

    @Test
    public void testSubmitWithLowercasePostMethod() {
        String html = "<form action='http://example.com/post' method='post'></form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        Connection connection = form.submit();
        assertEquals(Connection.Method.POST, connection.request().method());
    }

    @Test
    public void testSubmitDefaultMethodIsGet() {
        String html = "<form action='/search'></form>";
        Document doc = Jsoup.parse(html, "http://example.com");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        Connection connection = form.submit();
        assertEquals(Connection.Method.GET, connection.request().method());
    }

    @Test
    public void testSubmitWithoutActionUsesBaseUri() {
        String html = "<form method='GET'></form>";
        Document doc = Jsoup.parse(html, "http://example.com/page.html");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        Connection connection = form.submit();
        assertEquals("http://example.com/page.html", connection.request().url().toString());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSubmitThrowsExceptionWhenActionCannotBeDetermined() {
        // Neither action nor baseUri set
        FormElement form = new FormElement(Tag.valueOf("form"), "", new Attributes());
        form.submit();
    }
}
