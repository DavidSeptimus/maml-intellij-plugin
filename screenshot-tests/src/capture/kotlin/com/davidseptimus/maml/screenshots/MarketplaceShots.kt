package com.davidseptimus.maml.screenshots

import org.junit.Assert.assertEquals
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runners.MethodSorters
import java.awt.event.KeyEvent

/**
 * One test per raw capture in docs/marketplace/screenshots/. docs/marketplace/shots.yaml composes them into slides.
 * Run a single capture with -Pshots=<test name>, for example -Pshots=overview.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class MarketplaceShots : MarketplaceShotBase() {

    /**
     * Opens gateway.maml as every capture of it expects, whatever an earlier test or run left: the sample text, the
     * folding outline always shown, `listen` folded, and the intention bulb as [showIntentionBulb] says.
     */
    private fun openGateway(showIntentionBulb: Boolean = true) {
        showFoldingOutline(showIntentionBulb)
        resetFile("gateway.maml")
        openFile("gateway.maml")
        collapseFoldAt("listen: {")
    }

    /** Slide 1: highlighting with coloured escapes, folding and the structure view. */
    @Test
    fun overview() {
        openGateway(showIntentionBulb = false)
        showOnlyToolWindow("Structure", width = 330)
        moveCaretTo("\$method", offsetInMatch = 3)
        scrollToTop()
        focusEditor()
        Thread.sleep(1500)
        capture("overview")
    }

    /** Slide 2: an invalid value, its message, and the Alt+Enter fixes. */
    @Test
    fun invalidValue() {
        showFoldingOutline()
        resetFile("alerts.maml")
        openFile("alerts.maml")
        showOnlyToolWindow(null)
        moveCaretTo("🚨")
        Thread.sleep(2500) // let the daemon mark the error
        runEditorAction("ShowErrorDescription")
        Thread.sleep(1500)
        capture("invalid-value-message")

        dismissPopups()
        focusEditor()
        runEditorAction("ShowIntentionActions")
        Thread.sleep(1500)
        capture("invalid-value-fix")
    }

    /** Slide 3: schema completion, and a schema warning with the schema's documentation. */
    @Test
    fun schema() {
        showFoldingOutline()
        resetFile("service.maml")
        openFile("service.maml")
        showOnlyToolWindow(null)
        Thread.sleep(3000) // let the schema inspection run

        hover("\"three\"")
        Thread.sleep(2500)
        capture("schema-warning")

        parkMouse()
        dismissPopups()
        // The sample has no trailing spaces, which an editor or a save could strip: indent the empty line here.
        insertAfter("health-check: {\n", "    ")
        moveCaretTo("health-check: {\n    ", offsetInMatch = "health-check: {\n    ".length)
        focusEditor()
        runEditorAction("CodeCompletion")
        Thread.sleep(2000)
        capture("schema-completion")
        dismissPopups()
        resetFile("service.maml")
    }

    /** Slide 4: in-place rename of a key in an array of objects. */
    @Test
    fun rename() {
        openGateway()
        showOnlyToolWindow(null)
        moveCaretTo("timeout", offsetInMatch = 2)
        scrollToLine(20)
        focusIdeWindow()
        focusEditor()
        runEditorAction("RenameElement")
        Thread.sleep(1200)
        // The rename selects the whole name; go to its end and add to it.
        pressKey(KeyEvent.VK_RIGHT)
        type("-seconds")
        Thread.sleep(1000)
        capture("rename")
        dismissPopups()
        resetFile("gateway.maml")
    }

    /** Slide 5: Copy Reference and Copy mx Query on the same key, and what each copies. */
    @Test
    fun copyPaths() {
        openGateway()
        showOnlyToolWindow(null)
        moveCaretTo("rate-limit", offsetInMatch = 2, occurrence = 1)
        scrollToLine(20)
        focusEditor()

        runEditorAction("CopyReference")
        Thread.sleep(500)
        val reference = clipboardText()
        runEditorAction("MamlCopyMxQuery")
        Thread.sleep(500)
        val mxQuery = clipboardText()
        println("Copy Reference: $reference")
        println("Copy mx Query:  $mxQuery")
        // docs/marketplace/shots.yaml quotes both; change it with them.
        assertEquals("routes[1].rate-limit", reference)
        assertEquals(".routes[1][\"rate-limit\"]", mxQuery)

        focusIdeWindow()
        rightClickAfter("rate-limit:", occurrence = 1)
        hoverMenuItem("Copy / Paste Special")
        capture("copy-menu")
        dismissPopups()
    }

    /** Slide 6: the MAML code style page and its preview. */
    @Test
    fun codeStyle() {
        openGateway()
        showOnlyToolWindow(null)
        // Indent detection is on by default, and the page then opens with a notice about it that has nothing to do
        // with MAML.
        runJs(
            """
            com.intellij.application.options.CodeStyle.getDefaultSettings().AUTODETECT_INDENTS = false;
            com.intellij.application.options.CodeStyle.getSettings($PROJECT).AUTODETECT_INDENTS = false;
            com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater(new java.lang.Runnable({
                run: function() {
                    com.intellij.ide.actions.ShowSettingsUtilImpl.showSettingsDialog($PROJECT, "preferences.sourceCode.MAML", null);
                }
            }));
            """,
        )
        Thread.sleep(3000)
        fitSettingsWindow()
        clickText("Wrapping and Braces")
        // The preview gets the width the options table leaves. Narrow the settings tree so the page is wider; Settings
        // remembers the proportion, so it is set every time.
        val split = callJs<String>(
            """
            var count = 0;
            function walk(c) {
                if (c instanceof com.intellij.openapi.ui.Splitter && c.getParent() != null
                        && c.getParent().getClass().getSimpleName() == "SettingsEditor") {
                    c.setProportion(0.15);
                    count++;
                }
                if (c instanceof java.awt.Container) {
                    var kids = c.getComponents();
                    for (var k = 0; k < kids.length; k++) walk(kids[k]);
                }
            }
            var windows = java.awt.Window.getWindows();
            for (var w = 0; w < windows.length; w++) if (windows[w].isShowing() && windows[w] instanceof javax.swing.JDialog) walk(windows[w]);
            "" + count;
            """,
            runInEdt = true,
        )
        check(split == "1") { "expected one settings splitter, found $split" }
        Thread.sleep(1500)
        capture("code-style")
        closeSettings()
    }

    private fun fitSettingsWindow() {
        val r = captureRect()
        runJs(
            """
            var windows = java.awt.Window.getWindows();
            for (var i = 0; i < windows.length; i++) {
                var w = windows[i];
                if (w.isShowing() && (w instanceof javax.swing.JDialog)) {
                    w.setBounds(${r.x + 40}, ${r.y + 30}, ${r.width - 80}, ${r.height - 50});
                    w.validate();
                }
            }
            """,
            runInEdt = true,
        )
    }

    private fun closeSettings() {
        runJs(
            """
            var windows = java.awt.Window.getWindows();
            for (var i = 0; i < windows.length; i++) {
                var w = windows[i];
                if (w.isShowing() && (w instanceof javax.swing.JDialog)) w.dispatchEvent(new java.awt.event.WindowEvent(w, java.awt.event.WindowEvent.WINDOW_CLOSING));
            }
            """,
            runInEdt = true,
        )
        Thread.sleep(500)
    }
}
