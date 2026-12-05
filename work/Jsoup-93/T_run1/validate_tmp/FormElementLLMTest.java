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
    public void testElementsInitialStateAndAddElement() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());
        Elements elements = form.elements();
        assertNotNull(elements);
        assertTrue(elements.isEmpty());

        Element input = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "username")
                .val("testuser");

        FormElement returned = form.addElement(input);
        assertSame("addElement should support method chaining", form, returned);
        assertEquals(1, form.elements().size());
        assertSame(input, form.elements().get(0));
    }

    @Test
    public void testRemoveChildRemovesFromElements() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());
        Element input = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "q")
                .val("jsoup");

        form.appendChild(input);
        form.addElement(input);
        assertEquals(1, form.elements().size());

        form.removeChild(input);
        assertEquals(0, form.elements().size());
    }

    @Test
    public void testSubmitDefaultGetAndRelativeAction() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com/search/", new Attributes());
        form.attr("action", "results.html");

        Connection connection = form.submit();
        assertNotNull(connection);
        assertEquals("http://example.com/search/results.html", connection.request().url().toString());
        assertEquals(Connection.Method.GET, connection.request().method());
    }

    @Test
    public void testSubmitUsesBaseUriWhenNoActionAttribute() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com/post-here", new Attributes());
        Connection connection = form.submit();
        assertEquals("http://example.com/post-here", connection.request().url().toString());
    }

    @Test
    public void testSubmitPostMethodCaseInsensitive() {
        FormElement formPostLower = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());
        formPostLower.attr("method", "post");
        assertEquals(Connection.Method.POST, formPostLower.submit().request().method());

        FormElement formPostUpper = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());
        formPostUpper.attr("method", "POST");
        assertEquals(Connection.Method.POST, formPostUpper.submit().request().method());

        FormElement formPostMixed = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());
        formPostMixed.attr("method", "pOsT");
        assertEquals(Connection.Method.POST, formPostMixed.submit().request().method());

        FormElement formOtherMethod = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());
        formOtherMethod.attr("method", "put");
        assertEquals(Connection.Method.GET, formOtherMethod.submit().request().method());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSubmitThrowsWhenActionAndBaseUriAreEmpty() {
        FormElement form = new FormElement(Tag.valueOf("form"), "", new Attributes());
        form.submit();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSubmitThrowsWhenActionCannotBeResolved() {
        FormElement form = new FormElement(Tag.valueOf("form"), "", new Attributes());
        form.attr("action", "relative/path");
        form.submit();
    }

    @Test
    public void testSubmitIncludesFormDataInConnection() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com/action", new Attributes());
        form.attr("method", "POST");

        Element input = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "query")
                .val("jsoup test");
        form.addElement(input);

        Connection connection = form.submit();
        List<Connection.KeyVal> data = (List<Connection.KeyVal>) connection.request().data();
        assertEquals(1, data.size());
        assertEquals("query", data.get(0).key());
        assertEquals("jsoup test", data.get(0).value());
    }

    @Test
    public void testFormDataFiltersNonSubmittableAndDisabledElements() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());

        // Div is not form submittable
        Element div = new Element(Tag.valueOf("div"), "http://example.com/")
                .attr("name", "divField")
                .val("divValue");

        // Disabled input should be skipped
        Element disabledInput = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "disabledField")
                .attr("disabled", "disabled")
                .val("disabledValue");

        // Empty name should be skipped
        Element noNameInput = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "")
                .val("noNameValue");

        // Input with no name attribute at all
        Element missingNameInput = new Element(Tag.valueOf("input"), "http://example.com/")
                .val("missingName");

        // Button type inputs are not submitted
        Element buttonInput = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "btn")
                .attr("type", "button")
                .val("submitButton");

        Element buttonInputUpper = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "btnUpper")
                .attr("type", "BUTTON")
                .val("submitUpper");

        form.addElement(div)
            .addElement(disabledInput)
            .addElement(noNameInput)
            .addElement(missingNameInput)
            .addElement(buttonInput)
            .addElement(buttonInputUpper);

        List<Connection.KeyVal> data = form.formData();
        assertTrue("All non-submittable/disabled/unnamed/button elements should be ignored", data.isEmpty());
    }

    @Test
    public void testFormDataStandardInputsAndTextarea() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());

        Element textInput = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "user")
                .attr("type", "text")
                .val("alice");

        Element passwordInput = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "pass")
                .attr("type", "password")
                .val("secret");

        Element hiddenInput = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("name", "token")
                .attr("type", "hidden")
                .val("xyz123");

        Element textarea = new Element(Tag.valueOf("textarea"), "http://example.com/")
                .attr("name", "comment")
                .text("A simple comment");

        form.addElement(textInput)
            .addElement(passwordInput)
            .addElement(hiddenInput)
            .addElement(textarea);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(4, data.size());

        assertEquals("user", data.get(0).key());
        assertEquals("alice", data.get(0).value());

        assertEquals("pass", data.get(1).key());
        assertEquals("secret", data.get(1).value());

        assertEquals("token", data.get(2).key());
        assertEquals("xyz123", data.get(2).value());

        assertEquals("comment", data.get(3).key());
        assertEquals("A simple comment", data.get(3).value());
    }

    @Test
    public void testFormDataCheckboxesAndRadios() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());

        Element uncheckedBox = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("type", "checkbox")
                .attr("name", "cbUnchecked")
                .val("1");

        Element checkedBoxWithValue = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("type", "checkbox")
                .attr("name", "cbWithValue")
                .attr("checked", "checked")
                .val("customVal");

        Element checkedBoxWithoutValue = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("type", "CHECKBOX")
                .attr("name", "cbNoVal")
                .attr("checked", "");

        Element uncheckedRadio = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("type", "radio")
                .attr("name", "gender")
                .val("female");

        Element checkedRadio = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("type", "RADIO")
                .attr("name", "gender")
                .attr("checked", "")
                .val("male");

        Element checkedRadioNoVal = new Element(Tag.valueOf("input"), "http://example.com/")
                .attr("type", "radio")
                .attr("name", "agree")
                .attr("checked", "checked");

        form.addElement(uncheckedBox)
            .addElement(checkedBoxWithValue)
            .addElement(checkedBoxWithoutValue)
            .addElement(uncheckedRadio)
            .addElement(checkedRadio)
            .addElement(checkedRadioNoVal);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(4, data.size());

        assertEquals("cbWithValue", data.get(0).key());
        assertEquals("customVal", data.get(0).value());

        assertEquals("cbNoVal", data.get(1).key());
        assertEquals("on", data.get(1).value());

        assertEquals("gender", data.get(2).key());
        assertEquals("male", data.get(2).value());

        assertEquals("agree", data.get(3).key());
        assertEquals("on", data.get(3).value());
    }

    @Test
    public void testFormDataSelectExplicitSelection() {
        String html = "<form action='/submit'>" +
                "<select name='single'>" +
                "  <option value='a'>A</option>" +
                "  <option value='b' selected>B</option>" +
                "  <option value='c'>C</option>" +
                "</select>" +
                "<select name='multiple' multiple>" +
                "  <option value='1' selected>One</option>" +
                "  <option value='2'>Two</option>" +
                "  <option value='3' selected>Three</option>" +
                "</select>" +
                "</form>";

        Document doc = Jsoup.parse(html, "http://example.com/");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(3, data.size());

        assertEquals("single", data.get(0).key());
        assertEquals("b", data.get(0).value());

        assertEquals("multiple", data.get(1).key());
        assertEquals("1", data.get(1).value());

        assertEquals("multiple", data.get(2).key());
        assertEquals("3", data.get(2).value());
    }

    @Test
    public void testFormDataSelectImplicitSelectionFirstOption() {
        String html = "<form action='/submit'>" +
                "<select name='choose'>" +
                "  <option value='first'>First</option>" +
                "  <option value='second'>Second</option>" +
                "</select>" +
                "<select name='emptySelect'></select>" +
                "</form>";

        Document doc = Jsoup.parse(html, "http://example.com/");
        FormElement form = (FormElement) doc.select("form").first();
        assertNotNull(form);

        List<Connection.KeyVal> data = form.formData();
        assertEquals(1, data.size());

        assertEquals("choose", data.get(0).key());
        assertEquals("first", data.get(0).value());
    }

    @Test
    public void testFormDataReturnsNewCopy() {
        FormElement form = new FormElement(Tag.valueOf("form"), "http://example.com/", new Attributes());
        form.addElement(new Element(Tag.valueOf("input"), "http://example.com/").attr("name", "k").val("v"));

        List<Connection.KeyVal> data1 = form.formData();
        List<Connection.KeyVal> data2 = form.formData();

        assertEquals(1, data1.size());
        assertEquals(1, data2.size());
        assertFalse("formData() must return a new list instance", data1 == data2);

        data1.clear();
        assertEquals(1, form.formData().size());
    }
}
